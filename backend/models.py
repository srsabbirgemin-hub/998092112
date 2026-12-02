from typing import List, Optional
from pydantic import BaseModel, Field


class AgentToggles(BaseModel):
    agent_enabled: bool = True
    auto_reply_enabled: bool = False
    voice_call_enabled: bool = True
    confidence_threshold: float = Field(default=0.78, ge=0.4, le=0.95)
    max_call_retries: int = Field(default=2, ge=0, le=5)


class IncomingMessageRequest(BaseModel):
    platform: str = "WHATSAPP"
    sender_name: str
    sender_key: Optional[str] = None
    message_text: str


class AnalyzeDecision(BaseModel):
    is_reliable: bool
    confidence: float
    proposed_reply: str
    reason_for_help: str
    language: str = "auto"
    provider_used: str = "Safe Fallback"


class PendingApprovalItem(BaseModel):
    id: str
    platform: str
    sender_name: str
    sender_key: str
    original_message: str
    reason_for_help: str
    proposed_reply: str
    confidence: float
    status: str
    updated_at: int


class ConversationItem(BaseModel):
    id: str
    platform: str
    sender_name: str
    incoming_message: str
    reply_message: str
    confidence: float
    delivery_status: str
    error_detail: str = ""
    timestamp: int


class MemoryCreateRequest(BaseModel):
    title: str
    content: str
    category: str = "PREFERENCE"


class MemoryItem(BaseModel):
    id: str
    title: str
    content: str
    category: str
    enabled: bool = True
    updated_at: int


class VoiceTokenRequest(BaseModel):
    room_name: str
    identity: str = "owner-android"


class DispatchMessageRequest(BaseModel):
    platform: str
    sender_key: str
    text: str
    channel_id: Optional[str] = None


class ChatPromptRequest(BaseModel):
    message: str
    language: str = "bn"
    provider: str = "auto"


class EventSyncRequest(BaseModel):
    event_type: str
    payload: dict = Field(default_factory=dict)
