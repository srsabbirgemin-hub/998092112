import base64
import hashlib
import hmac
import json
import os
import time


def _b64url(data: bytes) -> str:
    return base64.urlsafe_b64encode(data).rstrip(b"=").decode("ascii")


def create_livekit_jwt(
    room_name: str,
    identity: str,
    api_key: str,
    api_secret: str,
    ttl_seconds: int = 3600,
) -> str:
    """
    Generates a standard HS256 LiveKit Access Token without requiring heavy native binary wheels.
    """
    if not api_key.strip() or not api_secret.strip():
        raise ValueError("LIVEKIT_API_KEY and LIVEKIT_API_SECRET must be set to mint LiveKit tokens.")

    now = int(time.time())
    header = {"alg": "HS256", "typ": "JWT"}
    payload = {
        "exp": now + ttl_seconds,
        "iss": api_key.strip(),
        "nbf": now - 5,
        "sub": identity.strip(),
        "video": {
            "room": room_name.strip(),
            "roomJoin": True,
            "canPublish": True,
            "canSubscribe": True,
            "canPublishData": True,
        },
    }
    encoded_header = _b64url(json.dumps(header, separators=(",", ":")).encode("utf-8"))
    encoded_payload = _b64url(json.dumps(payload, separators=(",", ":")).encode("utf-8"))
    signing_input = f"{encoded_header}.{encoded_payload}".encode("ascii")
    signature = hmac.new(api_secret.strip().encode("utf-8"), signing_input, hashlib.sha256).digest()
    return f"{encoded_header}.{encoded_payload}.{_b64url(signature)}"


def livekit_server_url() -> str:
    return os.getenv("LIVEKIT_URL", "").strip()
