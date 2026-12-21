const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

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

test("Unauthenticated users cannot read or write memories or conversations", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection(`users/${ALICE_UID}/memories`).get());
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/memories/mem_1`).set({
      userId: ALICE_UID,
      content: "Prefers concise British replies",
      category: "preference",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/conversations`).get());
});

test("Owner can create, list, partially update, and delete memory items", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/memories/mem_1`).set({
      userId: ALICE_UID,
      content: "Call me Alex and keep replies concise.",
      category: "preference",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/memories`).get());

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/memories/mem_1`).update({
      content: "Call me Alex and speak in British English.",
      category: "profile",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field on create
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/memories/mem_2`).set({
      id: "mem_2",
      userId: ALICE_UID,
      content: "Should fail because of @DocumentId key",
      category: "note",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid category
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/memories/mem_3`).set({
      userId: ALICE_UID,
      content: "Invalid category",
      category: "password",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject immutable createdAt change
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/memories/mem_1`).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/memories/mem_future`).set({
      userId: ALICE_UID,
      content: "Future timestamp",
      category: "note",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}/memories/mem_1`).delete());
});

test("Cross-user access to memories and conversations is denied", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().doc(`users/${BOB_UID}/memories/bob_mem`).set({
      userId: BOB_UID,
      content: "Bob private preference",
      category: "preference",
      createdAt: past,
      updatedAt: past,
    });
    await context.firestore().doc(`users/${BOB_UID}/conversations/conv_1`).set({
      userId: BOB_UID,
      title: "Bob briefing",
      languageCode: "en-GB",
      lastMessagePreview: "Hello",
      messageCount: 1,
      createdAt: past,
      updatedAt: past,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.doc(`users/${BOB_UID}/memories/bob_mem`).get());
  await assertFails(aliceDb.collection(`users/${BOB_UID}/memories`).get());
  await assertFails(
    aliceDb.doc(`users/${BOB_UID}/memories/bob_mem`).update({
      content: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(aliceDb.doc(`users/${BOB_UID}/conversations/conv_1`).get());
});

test("Owner can sync conversations and immutable messages", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/conversations/conv_1`).set({
      userId: ALICE_UID,
      title: "Quantum briefing",
      languageCode: "en-GB",
      lastMessagePreview: "Explain superposition",
      messageCount: 1,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/conversations`).orderBy("updatedAt", "desc").get()
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/conversations/conv_1/messages/msg_1`).set({
      userId: ALICE_UID,
      conversationId: "conv_1",
      role: "user",
      content: "Explain superposition simply.",
      languageCode: "en-GB",
      voiceInput: true,
      engineId: "gemini_ai",
      createdAt: past,
    })
  );

  // Messages are immutable (updates forbidden)
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/conversations/conv_1/messages/msg_1`).update({
      content: "Tampered message",
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/conversations/conv_1/messages`).orderBy("createdAt", "asc").get()
  );
});
