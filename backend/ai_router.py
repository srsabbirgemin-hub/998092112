import json
import os
from typing import List, Optional, Tuple
import httpx

from models import AnalyzeDecision, MemoryItem

GEMINI_MODEL = os.getenv("GEMINI_MODEL", "gemini-2.5-flash")
GROQ_MODEL = os.getenv("GROQ_MODEL", "llama-3.3-70b-versatile")


def _extract_json_slice(raw: str) -> Optional[dict]:
    cleaned = raw.strip()
    if cleaned.startswith("```json"):
        cleaned = cleaned[7:]
    if cleaned.startswith("```"):
        cleaned = cleaned[3:]
    if cleaned.endswith("```"):
        cleaned = cleaned[:-3]
    cleaned = cleaned.strip()
    start = cleaned.find("{")
    end = cleaned.rfind("}")
    if start == -1 or end <= start:
        return None
    try:
        return json.loads(cleaned[start : end + 1])
    except Exception:
        return None


async def _call_gemini_text(prompt: str, api_key: str) -> str:
    url = f"https://generativelanguage.googleapis.com/v1beta/models/{GEMINI_MODEL}:generateContent?key={api_key}"
    payload = {"contents": [{"parts": [{"text": prompt}]}]}
    async with httpx.AsyncClient(timeout=20.0) as client:
        resp = await client.post(url, json=payload)
        resp.raise_for_status()
        data = resp.json()
    return (
        data.get("candidates", [{}])[0]
        .get("content", {})
        .get("parts", [{}])[0]
        .get("text", "")
        .strip()
    )


async def _call_groq_text(prompt: str, api_key: str) -> str:
    url = "https://api.groq.com/openai/v1/chat/completions"
    headers = {"Authorization": f"Bearer {api_key}", "Content-Type": "application/json"}
    payload = {
        "model": GROQ_MODEL,
        "messages": [{"role": "user", "content": prompt}],
        "temperature": 0.25,
    }
    async with httpx.AsyncClient(timeout=20.0) as client:
        resp = await client.post(url, headers=headers, json=payload)
        resp.raise_for_status()
        data = resp.json()
    return data["choices"][0]["message"]["content"].strip()


async def analyze_incoming_message(
    platform: str,
    sender_name: str,
    message_text: str,
    memories: List[MemoryItem],
) -> AnalyzeDecision:
    mem_lines = [f"- {m.title}: {m.content}" for m in memories if m.enabled][:15]
    mem_context = "\n".join(mem_lines) if mem_lines else "None saved."

    prompt = f"""
You are the owner's Personal AI Auto-Reply Evaluator.
Platform: {platform}
Sender: {sender_name}
Owner Approved Memories:
{mem_context}

Incoming message:
"{message_text}"

Rules:
- Only set "is_reliable": true if the reply can be answered with high certainty from Owner Approved Memories or standard polite greeting.
- If uncertain about plans, commitments, money, or unknown facts, set "is_reliable": false and confidence < 0.55 so the AI calls the owner.
- Respond ONLY with JSON keys: is_reliable, confidence, proposed_reply, reason_for_help, language.
""".strip()

    gemini_key = os.getenv("GEMINI_API_KEY", "").strip()
    groq_key = os.getenv("GROQ_API_KEY", "").strip()

    if gemini_key:
        try:
            raw = await _call_gemini_text(prompt, gemini_key)
            parsed = _extract_json_slice(raw)
            if parsed:
                conf = max(0.0, min(1.0, float(parsed.get("confidence", 0.0))))
                reply = str(parsed.get("proposed_reply", "")).strip()
                return AnalyzeDecision(
                    is_reliable=bool(parsed.get("is_reliable")) and bool(reply),
                    confidence=conf,
                    proposed_reply=reply,
                    reason_for_help=str(parsed.get("reason_for_help", "Evaluated by Gemini")),
                    language=str(parsed.get("language", "auto")),
                    provider_used="Gemini",
                )
        except Exception:
            pass

    if groq_key:
        try:
            raw = await _call_groq_text(prompt, groq_key)
            parsed = _extract_json_slice(raw)
            if parsed:
                conf = max(0.0, min(1.0, float(parsed.get("confidence", 0.0))))
                reply = str(parsed.get("proposed_reply", "")).strip()
                return AnalyzeDecision(
                    is_reliable=bool(parsed.get("is_reliable")) and bool(reply),
                    confidence=conf,
                    proposed_reply=reply,
                    reason_for_help=str(parsed.get("reason_for_help", "Evaluated by Groq fallback")),
                    language=str(parsed.get("language", "auto")),
                    provider_used="Groq (Fallback)",
                )
        except Exception:
            pass

    return AnalyzeDecision(
        is_reliable=False,
        confidence=0.0,
        proposed_reply="",
        reason_for_help="Neither GEMINI_API_KEY nor GROQ_API_KEY is configured on server. Escalating to owner approval / voice call instead of guessing.",
        language="auto",
        provider_used="Safe Fallback",
    )


async def generate_chat_reply(message: str, language: str = "bn", provider: str = "auto") -> Tuple[str, str]:
    gemini_key = os.getenv("GEMINI_API_KEY", "").strip()
    groq_key = os.getenv("GROQ_API_KEY", "").strip()
    lang_hint = "Bengali (বাংলা)" if language == "bn" else "English"
    prompt = f"Reply naturally and helpfully in {lang_hint} (matching the user's message language):\n\n{message}"

    if provider in ("auto", "gemini") and gemini_key:
        try:
            text = await _call_gemini_text(prompt, gemini_key)
            if text:
                return text, f"Gemini ({GEMINI_MODEL})"
        except Exception:
            if provider == "gemini":
                raise

    if groq_key:
        text = await _call_groq_text(prompt, groq_key)
        if text:
            return text, f"Groq ({GROQ_MODEL})"

    raise RuntimeError("No server AI API key configured in .env (set GEMINI_API_KEY or GROQ_API_KEY).")
