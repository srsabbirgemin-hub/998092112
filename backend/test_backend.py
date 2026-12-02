import os
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

from fastapi.testclient import TestClient

from livekit_service import create_livekit_jwt
from main import app, state

client = TestClient(app)


def setup_function():
    state.conversations.clear()
    state.pending_approvals.clear()
    state.memories.clear()
    state.toggles.agent_enabled = True
    state.toggles.auto_reply_enabled = False
    state.toggles.voice_call_enabled = True


def test_health_and_no_login_policy():
    resp = client.get("/health")
    assert resp.status_code == 200
    body = resp.json()
    assert body["status"] == "ok"
    assert body["login_required"] is False


def test_toggles_and_analyze_fallback_requires_owner_approval():
    toggles_resp = client.post(
        "/api/toggles",
        json={
            "agent_enabled": True,
            "auto_reply_enabled": False,
            "voice_call_enabled": True,
            "confidence_threshold": 0.80,
            "max_call_retries": 2,
        },
    )
    assert toggles_resp.status_code == 200

    analyze_resp = client.post(
        "/api/analyze-message",
        json={
            "platform": "WHATSAPP",
            "sender_name": "Arif",
            "message_text": "Kal ki amra dekha korbo?",
        },
    )
    assert analyze_resp.status_code == 200
    data = analyze_resp.json()
    assert data["approval_required"] is True
    assert data["approval_id"] is not None

    approve_resp = client.post(
        f"/api/approvals/{data['approval_id']}/approve",
        json={"reply": "Hya, bikal 5 tay dekha hobe."},
    )
    assert approve_resp.status_code == 200
    assert approve_resp.json()["status"] == "SENT_APPROVED"


def test_memory_crud_and_search():
    create_resp = client.post(
        "/api/memories",
        json={"title": "Preferred Language", "content": "Always reply to Hasan in Bengali"},
    )
    assert create_resp.status_code == 200
    mem_id = create_resp.json()["id"]

    search_resp = client.get("/api/memories?q=Bengali")
    assert search_resp.status_code == 200
    assert len(search_resp.json()) == 1

    del_resp = client.delete(f"/api/memories/{mem_id}")
    assert del_resp.status_code == 200


def test_livekit_jwt_and_dispatch_validation():
    token = create_livekit_jwt(
        room_name="call-101",
        identity="owner-android",
        api_key="devkey",
        api_secret="devsecret",
    )
    assert token.count(".") == 2

    os.environ["TELEGRAM_BOT_TOKEN"] = ""
    tg_resp = client.post(
        "/api/dispatch/telegram",
        json={"platform": "TELEGRAM", "sender_key": "TELEGRAM:12345", "text": "Hello"},
    )
    assert tg_resp.status_code == 400


def test_websocket_connection():
    with client.websocket_connect("/ws/agent/test-client") as ws:
        msg = ws.receive_json()
        assert msg["event_type"] == "CONNECTED"
