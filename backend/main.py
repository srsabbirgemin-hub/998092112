import os
import sys
import time
import uuid
from pathlib import Path
from typing import Dict, List, Optional

sys.path.insert(0, str(Path(__file__).resolve().parent))

import httpx
from dotenv import load_dotenv
from fastapi import Depends, FastAPI, Header, HTTPException, WebSocket, WebSocketDisconnect
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import FileResponse
from fastapi.staticfiles import StaticFiles

from ai_router import analyze_incoming_message, generate_chat_reply
from livekit_service import create_livekit_jwt, livekit_server_url
from models import (
    AgentToggles,
    ChatPromptRequest,
    ConversationItem,
    DispatchMessageRequest,
    EventSyncRequest,
    IncomingMessageRequest,
    MemoryCreateRequest,
    MemoryItem,
    PendingApprovalItem,
    VoiceTokenRequest,
)

load_dotenv()

app = FastAPI(
    title="SRS AI Personal Agent Backend",
    description="No-login FastAPI backend + WebSocket voice/auto-reply control plane",
    version="1.0.0",
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)


class AgentRuntimeState:
    def __init__(self) -> None:
        self.toggles = AgentToggles()
        self.conversations: List[ConversationItem] = []
        self.pending_approvals: List[PendingApprovalItem] = []
        self.call_history: List[dict] = []
        self.memories: List[MemoryItem] = []
        self.sockets: Dict[str, WebSocket] = {}

    async def broadcast(self, event_type: str, data: dict) -> None:
        dead: List[str] = []
        for client_id, ws in self.sockets.items():
            try:
                await ws.send_json({"event_type": event_type, "payload": data})
            except Exception:
                dead.append(client_id)
        for cid in dead:
            self.sockets.pop(cid, None)


state = AgentRuntimeState()


def verify_optional_token(authorization: Optional[str] = Header(default=None)) -> None:
    expected = os.getenv("BACKEND_AUTH_TOKEN", "").strip()
    if not expected:
        return
    if not authorization or not authorization.startswith("Bearer "):
        raise HTTPException(status_code=401, detail="Missing Bearer token")
    provided = authorization.removeprefix("Bearer ").strip()
    if provided != expected:
        raise HTTPException(status_code=403, detail="Invalid backend auth token")


@app.get("/health")
async def health() -> dict:
    return {
        "status": "ok",
        "gemini_configured": bool(os.getenv("GEMINI_API_KEY", "").strip()),
        "groq_configured": bool(os.getenv("GROQ_API_KEY", "").strip()),
        "livekit_configured": bool(os.getenv("LIVEKIT_URL", "").strip() and os.getenv("LIVEKIT_API_KEY", "").strip()),
        "telegram_configured": bool(os.getenv("TELEGRAM_BOT_TOKEN", "").strip()),
        "discord_configured": bool(os.getenv("DISCORD_BOT_TOKEN", "").strip()),
        "login_required": False,
    }


@app.get("/api/state", dependencies=[Depends(verify_optional_token)])
async def get_dashboard_state() -> dict:
    return {
        "toggles": state.toggles.model_dump(),
        "conversations": [c.model_dump() for c in state.conversations[:100]],
        "pending_approvals": [p.model_dump() for p in state.pending_approvals],
        "call_history": state.call_history[:50],
        "memories": [m.model_dump() for m in state.memories],
        "providers": {
            "gemini": bool(os.getenv("GEMINI_API_KEY", "").strip()),
            "groq": bool(os.getenv("GROQ_API_KEY", "").strip()),
            "livekit": bool(os.getenv("LIVEKIT_URL", "").strip()),
            "telegram": bool(os.getenv("TELEGRAM_BOT_TOKEN", "").strip()),
            "discord": bool(os.getenv("DISCORD_BOT_TOKEN", "").strip()),
        },
    }


@app.post("/api/toggles", dependencies=[Depends(verify_optional_token)])
async def update_toggles(toggles: AgentToggles) -> dict:
    state.toggles = toggles
    await state.broadcast("TOGGLES_UPDATED", toggles.model_dump())
    return toggles.model_dump()


@app.post("/api/chat", dependencies=[Depends(verify_optional_token)])
async def direct_ai_chat(req: ChatPromptRequest) -> dict:
    if not req.message.strip():
        raise HTTPException(status_code=400, detail="Message cannot be empty.")
    try:
        reply, provider = await generate_chat_reply(req.message.strip(), req.language, req.provider)
        return {"reply": reply, "provider_used": provider}
    except Exception as exc:
        raise HTTPException(status_code=503, detail=str(exc)) from exc


@app.post("/api/analyze-message", dependencies=[Depends(verify_optional_token)])
async def analyze_message(req: IncomingMessageRequest) -> dict:
    now_ms = int(time.time() * 1000)
    sender_key = req.sender_key or f"{req.platform.upper()}:{req.sender_name.strip().lower()}"
    decision = await analyze_incoming_message(
        platform=req.platform.upper(),
        sender_name=req.sender_name,
        message_text=req.message_text,
        memories=state.memories,
    )

    confident_enough = decision.is_reliable and decision.confidence >= state.toggles.confidence_threshold
    needs_approval = not (state.toggles.auto_reply_enabled and confident_enough)

    status = "WAITING_OWNER_CALL" if (needs_approval and state.toggles.voice_call_enabled) else (
        "READY_FOR_APPROVAL" if needs_approval else "SENT_AUTO"
    )

    conv = ConversationItem(
        id=str(uuid.uuid4()),
        platform=req.platform.upper(),
        sender_name=req.sender_name,
        incoming_message=req.message_text,
        reply_message=decision.proposed_reply,
        confidence=decision.confidence,
        delivery_status=status,
        timestamp=now_ms,
    )
    state.conversations.insert(0, conv)

    approval_obj: Optional[PendingApprovalItem] = None
    if needs_approval:
        approval_obj = PendingApprovalItem(
            id=str(uuid.uuid4()),
            platform=req.platform.upper(),
            sender_name=req.sender_name,
            sender_key=sender_key,
            original_message=req.message_text,
            reason_for_help=decision.reason_for_help,
            proposed_reply=decision.proposed_reply,
            confidence=decision.confidence,
            status=status,
            updated_at=now_ms,
        )
        state.pending_approvals.insert(0, approval_obj)
        await state.broadcast("VOICE_CALL_REQUEST", approval_obj.model_dump())

    return {
        "is_reliable": decision.is_reliable,
        "confidence": decision.confidence,
        "proposed_reply": decision.proposed_reply,
        "reason_for_help": decision.reason_for_help,
        "language": decision.language,
        "provider_used": decision.provider_used,
        "approval_required": needs_approval,
        "approval_id": approval_obj.id if approval_obj else None,
    }


@app.post("/api/approvals/{approval_id}/approve", dependencies=[Depends(verify_optional_token)])
async def approve_pending(approval_id: str, body: dict) -> dict:
    item = next((p for p in state.pending_approvals if p.id == approval_id), None)
    if item is None:
        raise HTTPException(status_code=404, detail="Pending approval not found.")
    final_reply = str(body.get("reply", item.proposed_reply)).strip()
    if not final_reply:
        raise HTTPException(status_code=400, detail="Reply cannot be empty.")
    item.proposed_reply = final_reply
    item.status = "SENT_APPROVED"
    item.updated_at = int(time.time() * 1000)
    await state.broadcast("APPROVAL_SENT", item.model_dump())
    return item.model_dump()


@app.post("/api/approvals/{approval_id}/dismiss", dependencies=[Depends(verify_optional_token)])
async def dismiss_pending(approval_id: str) -> dict:
    before = len(state.pending_approvals)
    state.pending_approvals = [p for p in state.pending_approvals if p.id != approval_id]
    if len(state.pending_approvals) == before:
        raise HTTPException(status_code=404, detail="Pending approval not found.")
    return {"dismissed": True}


@app.get("/api/memories", dependencies=[Depends(verify_optional_token)])
async def list_memories(q: str = "") -> List[dict]:
    clean = q.strip().lower()
    items = [
        m for m in state.memories
        if not clean or clean in m.title.lower() or clean in m.content.lower() or clean in m.category.lower()
    ]
    return [m.model_dump() for m in items]


@app.post("/api/memories", dependencies=[Depends(verify_optional_token)])
async def create_memory(req: MemoryCreateRequest) -> dict:
    if not req.content.strip():
        raise HTTPException(status_code=400, detail="Memory content cannot be empty.")
    mem = MemoryItem(
        id=str(uuid.uuid4()),
        title=req.title.strip() or "Memory",
        content=req.content.strip(),
        category=req.category.strip() or "PREFERENCE",
        enabled=True,
        updated_at=int(time.time() * 1000),
    )
    state.memories.insert(0, mem)
    return mem.model_dump()


@app.put("/api/memories/{memory_id}", dependencies=[Depends(verify_optional_token)])
async def update_memory(memory_id: str, req: MemoryCreateRequest) -> dict:
    mem = next((m for m in state.memories if m.id == memory_id), None)
    if mem is None:
        raise HTTPException(status_code=404, detail="Memory not found.")
    mem.title = req.title.strip() or mem.title
    mem.content = req.content.strip() or mem.content
    mem.category = req.category.strip() or mem.category
    mem.updated_at = int(time.time() * 1000)
    return mem.model_dump()


@app.delete("/api/memories/{memory_id}", dependencies=[Depends(verify_optional_token)])
async def delete_memory(memory_id: str) -> dict:
    before = len(state.memories)
    state.memories = [m for m in state.memories if m.id != memory_id]
    if len(state.memories) == before:
        raise HTTPException(status_code=404, detail="Memory not found.")
    return {"deleted": True}


@app.post("/api/voice/token", dependencies=[Depends(verify_optional_token)])
async def issue_voice_token(req: VoiceTokenRequest) -> dict:
    api_key = os.getenv("LIVEKIT_API_KEY", "").strip()
    api_secret = os.getenv("LIVEKIT_API_SECRET", "").strip()
    try:
        token = create_livekit_jwt(
            room_name=req.room_name,
            identity=req.identity,
            api_key=api_key,
            api_secret=api_secret,
        )
    except ValueError as exc:
        raise HTTPException(status_code=400, detail=str(exc)) from exc
    return {
        "token": token,
        "room_name": req.room_name,
        "identity": req.identity,
        "livekit_url": livekit_server_url(),
    }


@app.post("/api/dispatch/telegram", dependencies=[Depends(verify_optional_token)])
async def dispatch_telegram(req: DispatchMessageRequest) -> dict:
    token = os.getenv("TELEGRAM_BOT_TOKEN", "").strip()
    chat_id = req.channel_id or req.sender_key.replace("TELEGRAM:", "").strip()
    if not token or not chat_id:
        raise HTTPException(status_code=400, detail="TELEGRAM_BOT_TOKEN or chat_id missing.")
    async with httpx.AsyncClient(timeout=15.0) as client:
        resp = await client.post(
            f"https://api.telegram.org/bot{token}/sendMessage",
            json={"chat_id": chat_id, "text": req.text},
        )
        if not resp.is_success:
            raise HTTPException(status_code=502, detail=f"Telegram error HTTP {resp.status_code}")
    return {"delivered": True, "platform": "TELEGRAM"}


@app.post("/api/dispatch/discord", dependencies=[Depends(verify_optional_token)])
async def dispatch_discord(req: DispatchMessageRequest) -> dict:
    token = os.getenv("DISCORD_BOT_TOKEN", "").strip()
    channel_id = (req.channel_id or req.sender_key.replace("DISCORD:", "")).strip()
    if not token or not channel_id:
        raise HTTPException(status_code=400, detail="DISCORD_BOT_TOKEN or channel_id missing.")
    async with httpx.AsyncClient(timeout=15.0) as client:
        resp = await client.post(
            f"https://discord.com/api/v10/channels/{channel_id}/messages",
            headers={"Authorization": f"Bot {token}"},
            json={"content": req.text[:2000]},
        )
        if not resp.is_success:
            raise HTTPException(status_code=502, detail=f"Discord error HTTP {resp.status_code}")
    return {"delivered": True, "platform": "DISCORD"}


@app.post("/api/events", dependencies=[Depends(verify_optional_token)])
async def ingest_event(event: EventSyncRequest) -> dict:
    await state.broadcast(event.event_type, event.payload)
    return {"ok": True}


@app.websocket("/ws/agent/{client_id}")
async def agent_websocket(websocket: WebSocket, client_id: str) -> None:
    await websocket.accept()
    state.sockets[client_id] = websocket
    try:
        await websocket.send_json({"event_type": "CONNECTED", "payload": {"client_id": client_id}})
        while True:
            msg = await websocket.receive_json()
            await state.broadcast("CLIENT_MESSAGE", {"from": client_id, "data": msg})
    except WebSocketDisconnect:
        state.sockets.pop(client_id, None)


WEB_DIR = Path(__file__).resolve().parent.parent / "web-dashboard"
if WEB_DIR.exists():
    app.mount("/static", StaticFiles(directory=str(WEB_DIR)), name="static")

    @app.get("/")
    async def serve_dashboard():
        return FileResponse(str(WEB_DIR / "index.html"))
