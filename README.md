# SRS AI — Personal AI Auto-Reply & In-App Internet Voice Call Agent

Production-ready Android Studio (Kotlin + Jetpack Compose + Material 3) application, Python FastAPI WebSocket backend, Modern Web Dashboard, and GitHub Actions APK pipeline.

- **No Login / No Signup / No Registration / No Subscription**: Opens directly into AI Chat & Agent Control Center.
- **Bilingual**: Full **Bengali (বাংলা)** and **English** UI + voice speech recognition (`bn-BD` / `en-US`) + Text-to-Speech.
- **Zero-Guessing Safety**: When AI confidence is below threshold or context is missing, the AI **never guesses**—it calls the owner inside the app via Internet voice calling (`LiveKit / WebRTC + STT/TTS`) and requires explicit approval before sending.

---

## 1. Project Structure

```
.
├── app/                                  # Android Kotlin + Jetpack Compose application
│   ├── src/main/java/com/example/
│   │   ├── agent/
│   │   │   ├── AiCallForegroundService.kt      # CallStyle + FullScreenIntent FGS
│   │   │   ├── AiMessagingNotificationListener.kt # User-authorized notification capture
│   │   │   ├── AuthorizedReplyBridge.kt        # RemoteInput, Telegram Bot, Discord API, FastAPI sync
│   │   │   ├── AutoReplyEngine.kt              # Gemini primary + Groq fallback + deduplication + voice cmds
│   │   │   ├── LiveKitCallClient.kt            # WebRTC/LiveKit room signaling + AudioManager
│   │   │   └── VoiceCallSessionManager.kt      # 14-step In-App voice call state machine
│   │   ├── data/
│   │   │   ├── local/                          # Room DB v3, DataStore preferences
│   │   │   ├── model/                          # Domain & Agent config models
│   │   │   └── repository/                     # ChatRepository (chats, memories, approvals, calls, rules)
│   │   ├── security/SecureKeystoreCipher.kt    # Android Keystore AES-256-GCM encryption
│   │   └── ui/
│   │       ├── call/                           # IncomingAiCallActivity + AiVoiceCallScreen
│   │       ├── dashboard/                      # AgentDashboardScreen (Control, Approvals, Memory/Calls, API)
│   │       ├── chat/                           # ChatScreen, Sidebar, Settings, ViewModel
│   │       └── social/                         # Universal Social Media Dashboard
├── backend/                              # Python FastAPI + WebSocket server
│   ├── main.py                           # REST API + WebSocket (/ws/agent/{client_id}) + static web hosting
│   ├── ai_router.py                      # Gemini primary + Groq backup/fallback analyzer
│   ├── livekit_service.py                # HS256 LiveKit JWT token generator
│   ├── models.py                         # Pydantic schemas
│   ├── requirements.txt
│   └── test_backend.py                   # Pytest API & WebSocket verification suite
├── web-dashboard/                        # Modern No-Login Web Control Panel (served at /)
│   ├── index.html
│   ├── styles.css
│   └── app.js
└── .github/workflows/android-apk.yml     # CI tests + Debug & Release APK build
```

---

## 2. Installation Instructions

### A. Android App (Android Studio / Gradle)
1. Open the root directory in **Android Studio** (or build via Gradle CLI).
2. Ensure JDK 17 and Android SDK 36 are installed.
3. Build Debug APK:
   ```bash
   gradle :app:assembleDebug
   ```
4. Install `app/build/outputs/apk/debug/app-debug.apk` on an Android 8.0+ device.

### B. Python FastAPI Backend & Web Dashboard
1. Create a virtual environment and install dependencies:
   ```bash
   cd backend
   python3 -m venv .venv
   source .venv/bin/activate
   pip install -r requirements.txt
   ```
2. Copy `.env.example` to `.env` in the repo root (or `backend/.env`) and populate keys as needed.
3. Start the server:
   ```bash
   uvicorn main:app --host 0.0.0.0 --port 8000 --reload
   ```
4. Open the Web Dashboard in any browser at `http://localhost:8000/`.

---

## 3. API Configuration Guide

All sensitive keys are kept out of source control:
- **Android Client**: Keys entered in **Agent Dashboard → API & Setup** are encrypted at rest using **Android Keystore (`AES/GCM/NoPadding`)**.
- **Backend Server**: Read strictly from environment variables / `.env`:
  - `GEMINI_API_KEY`: Primary Gemini reasoning model key (optional if using Firebase AI Logic on Android).
  - `GROQ_API_KEY`: Fast Groq (`llama-3.3-70b-versatile`) backup & automatic fallback key.
  - `BACKEND_AUTH_TOKEN`: Optional Bearer token to secure REST calls between Android and FastAPI.
  - Never hardcode keys in Kotlin, JavaScript, or `.env.example`.

---

## 4. LiveKit WebRTC Voice Setup Guide

The app supports **In-App Internet Voice Calling** (never cellular SIM calling):
1. Self-host **LiveKit Server** or create a LiveKit Cloud project.
2. Set environment variables on the FastAPI backend:
   - `LIVEKIT_URL=wss://your-livekit-host.livekit.cloud`
   - `LIVEKIT_API_KEY=...`
   - `LIVEKIT_API_SECRET=...`
3. In the Android app **Agent Dashboard → API & Setup**, enter your **FastAPI Backend URL** and/or **LiveKit WebSocket URL** and tap **Test All Connections**.
4. When LiveKit is unreachable or offline, `LiveKitCallClient` automatically transitions cleanly to **Local In-App AI Duplex Voice Mode** (Android `AudioManager.MODE_IN_COMMUNICATION` + streaming `SpeechRecognizer` + `TextToSpeech`).

---

## 5. Platform Integration Setup (Authorized Only)

Supported platforms: **WhatsApp**, **Facebook Messenger**, **Telegram**, **Instagram**, **Discord**.

1. **Telegram (Official Bot API + Listener)**:
   - Create a bot via `@BotFather` and paste the token in `TELEGRAM_BOT_TOKEN` (or Android **API & Setup**).
2. **Discord (Official Bot API / Webhook + Listener)**:
   - Create an app at `discord.com/developers` or configure a Channel Webhook URL in `DISCORD_BOT_TOKEN` / **API & Setup**.
3. **WhatsApp, Facebook Messenger & Instagram**:
   - Grant **Notification Access** in **Agent Dashboard → Control → Enable Access** (`AiMessagingNotificationListener`).
   - Only explicitly checked platforms in **Connected Messaging Platforms** are processed.
   - Replies use Android's official notification inline `RemoteInput` action captured from authorized notifications—never encryption bypasses.

---

## 6. Voice Call Commands & Consent Policy

During an incoming In-App AI Call (`IncomingAiCallActivity`):
- **Answer / Reject / End Call**, **Mute / Unmute**, **Speaker Toggle**, and **Live Call Timer**.
- Spoken Bengali or English commands recognized:
  - *"Tell him I will come tomorrow."*
  - *"Reply in Bengali."* / *"বাংলায় উত্তর দাও"*
  - *"Ask him what he means."*
  - *"Don't send this message."* / *"পাঠাবে না"*
  - *"Remember this information."* / *"মনে রেখো ..."*
  - *"End the call."* / *"কল কাটো"*
- **Privacy**: Call recording/notes consent defaults to **OFF (`false`)** and requires explicit opt-in checkbox consent.
- **Unanswered Calls**: Automatically stop after `maxCallRetries` and save safely under **Pending Approvals** without sending any guessed reply.

---

## 7. GitHub Actions APK Build

Push to `main` (or trigger `workflow_dispatch` in GitHub Actions):
- Workflow `.github/workflows/android-apk.yml` automatically:
  1. Runs `pytest backend/test_backend.py`
  2. Runs `gradle :app:testDebugUnitTest`
  3. Builds `app-debug.apk` and uploads it as a downloadable artifact (`srs-ai-agent-debug-apk`)
  4. Builds `app-release.apk` if `RELEASE_KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD` GitHub Secrets are set.

---

## 8. Testing Instructions

- **Android Unit & Robolectric Tests**:
  ```bash
  gradle :app:testDebugUnitTest
  ```
- **Python Backend Tests**:
  ```bash
  pytest backend/test_backend.py -v
  ```
- **End-to-End Voice Call & Approval Flow Verification (In-App)**:
  1. Open **AI Auto-Reply & Voice Agent** dashboard → **Control** tab.
  2. Ensure **In-App Internet Voice Call** is ON.
  3. Under **Live Auto-Reply & Call Evaluator**, enter a friend's message with an uncertain commitment (e.g., `"Kal ki 5 tay asba?"`) and tap **Evaluate & Route Message**.
  4. Verify the full-screen **Incoming In-App AI Call** wakes up with ringtone, answer the call, test Mute/Speaker/Voice Command, edit or approve the proposed reply, and confirm delivery status in **Approvals & Chats** and **Calls & Memory**.
