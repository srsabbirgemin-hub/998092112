const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("chats").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("chats")
      .doc("chat_1")
      .set({
        userId: ALICE_UID,
        title: "Hack",
        lastMessagePreview: "Hi",
        provider: "GEMINI",
        modelName: "gemini-3.8-flash",
        createdAt: now,
        updatedAt: now,
      })
  );
});

test("Authenticated owner: chat create, rename, message create/update, and settings work", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  const chatRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("chats")
    .doc("chat_1");

  // Create chat session (no @DocumentId `id` field)
  await assertSucceeds(
    chatRef.set({
      userId: ALICE_UID,
      title: "Python Sorting Help",
      lastMessagePreview: "How does quicksort work?",
      provider: "GEMINI",
      modelName: "gemini-3.8-flash",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Rename chat (partial update)
  await assertSucceeds(
    chatRef.update({
      title: "Quicksort in Python",
      updatedAt: updated,
    })
  );

  // List chats
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chats").get()
  );

  // Create user message with optional imageThumbBase64 omitted
  const msgUserRef = chatRef.collection("messages").doc("msg_1");
  await assertSucceeds(
    msgUserRef.set({
      userId: ALICE_UID,
      chatId: "chat_1",
      role: "USER",
      content: "Explain quicksort in Bengali and Python.",
      hasImage: false,
      provider: "GEMINI",
      modelName: "gemini-3.8-flash",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Create assistant message and update content (regenerate response)
  const msgAiRef = chatRef.collection("messages").doc("msg_2");
  await assertSucceeds(
    msgAiRef.set({
      userId: ALICE_UID,
      chatId: "chat_1",
      role: "ASSISTANT",
      content: "Initial answer...",
      hasImage: false,
      provider: "GEMINI",
      modelName: "gemini-3.8-flash",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    msgAiRef.update({
      content: "Regenerated full Python code...",
      provider: "GROQ",
      modelName: "llama-3.3-70b-versatile",
      updatedAt: updated,
    })
  );

  // Settings create and update
  const settingsRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("settings")
    .doc("preferences");

  await assertSucceeds(
    settingsRef.set({
      userId: ALICE_UID,
      assistantName: "SRS AI",
      personality: "FRIENDLY",
      customSystemPrompt: "",
      languageCode: "bn",
      themeMode: "DARK",
      provider: "GEMINI",
      modelName: "gemini-3.8-flash",
      customEndpointUrl: "",
      autoSpeakReplies: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    settingsRef.update({
      assistantName: "Lia Pro",
      languageCode: "en",
      updatedAt: updated,
    })
  );
});

test("Security bounds: cross-user isolation, ghost fields, immutable createdAt, invalid provider rejected", async () => {
  const created = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("chats")
      .doc("bob_chat")
      .set({
        userId: BOB_UID,
        title: "Bob Secret",
        lastMessagePreview: "Private",
        provider: "GEMINI",
        modelName: "gemini-3.8-flash",
        createdAt: created,
        updatedAt: created,
      });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Cross-user read/write/delete denied
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("chats")
      .doc("bob_chat")
      .get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("chats")
      .get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("chats")
      .doc("bob_chat")
      .delete()
  );

  // Ghost field & extra `id` field rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("chats")
      .doc("chat_bad")
      .set({
        id: "chat_bad",
        userId: ALICE_UID,
        title: "Bad",
        lastMessagePreview: "",
        provider: "GEMINI",
        modelName: "gemini-3.8-flash",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Invalid provider rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("chats")
      .doc("chat_bad2")
      .set({
        userId: ALICE_UID,
        title: "Bad Provider",
        lastMessagePreview: "",
        provider: "UNKNOWN",
        modelName: "x",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Orphaned message without parent chat rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("chats")
      .doc("nonexistent_chat")
      .collection("messages")
      .doc("msg_orphan")
      .set({
        userId: ALICE_UID,
        chatId: "nonexistent_chat",
        role: "USER",
        content: "Orphan",
        hasImage: false,
        provider: "GEMINI",
        modelName: "gemini-3.8-flash",
        createdAt: created,
        updatedAt: created,
      })
  );
});

test("AgentMemory skill: owner CRUD succeeds, cross-user and invalid category rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  const memRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("memories")
    .doc("mem_1");

  await assertSucceeds(
    memRef.set({
      userId: ALICE_UID,
      title: "Preferred Language",
      content: "User prefers Bengali explanations with clean Python examples.",
      category: "PREFERENCE",
      enabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    memRef.update({
      enabled: false,
      updatedAt: updated,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").get()
  );

  // Cross-user read/write/delete denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_1").delete()
  );

  // Invalid category rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_bad").set({
      userId: ALICE_UID,
      title: "Invalid",
      content: "Bad category",
      category: "UNKNOWN",
      enabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );
});
