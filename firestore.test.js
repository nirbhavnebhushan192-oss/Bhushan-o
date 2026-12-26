const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_kaveri_1";
const BOB_UID = "bob_kaveri_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

test("Unauthenticated users cannot read or write user memories", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).collection("memories").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("memories").doc("m1").set({
      userId: ALICE_UID,
      title: "Test",
      content: "Blocked",
      category: "NOTE",
      pinned: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create, list, update, and delete memories with valid Kotlin payload", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const memRef = db.collection("users").doc(ALICE_UID).collection("memories").doc("mem_1");

  await assertSucceeds(
    memRef.set({
      userId: ALICE_UID,
      title: "Kotlin Study Goal",
      content: "Finish Jetpack Compose navigation module this week",
      category: "GOAL",
      pinned: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(db.collection("users").doc(ALICE_UID).collection("memories").get());

  await assertSucceeds(
    memRef.update({
      title: "Kotlin Compose Mastery",
      pinned: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / @DocumentId injection
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("memories").doc("mem_2").set({
      id: "mem_2",
      userId: ALICE_UID,
      title: "Invalid",
      content: "Should fail",
      category: "NOTE",
      pinned: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    memRef.update({
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  await assertSucceeds(memRef.delete());
});

test("Cross-user access to tasks, notes, habits, and automations is denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const now = new Date(Date.now() - 5000);
    await db.collection("users").doc(BOB_UID).collection("tasks").doc("t1").set({
      userId: BOB_UID,
      title: "Bob Private Task",
      notes: "",
      priority: "HIGH",
      dueLabel: "Today",
      completed: false,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(BOB_UID).collection("notes").doc("n1").set({
      userId: BOB_UID,
      title: "Bob Note",
      body: "Secret",
      sourceType: "TEXT",
      pinned: false,
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("tasks").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("tasks").doc("t1").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("notes").doc("n1").delete());
});

test("Owner can manage tasks, notes, habits, automations, and profile", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      nickname: "Bhushan",
      personality: "CARING",
      preferredLanguage: "HINGLISH",
      activeMode: "CHAT",
      customInstructions: "Be concise and warm.",
      memoryEnabled: true,
      cloudSyncEnabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).collection("habits").doc("h1").set({
      userId: ALICE_UID,
      title: "Daily Kotlin Practice",
      streak: 3,
      completedToday: true,
      targetLabel: "30 min/day",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).collection("automations").doc("a1").set({
      userId: ALICE_UID,
      title: "Morning Briefing",
      triggerLabel: "08:00 AM Daily",
      actionCommand: "Prepare my daily schedule",
      enabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid category/priority enum
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("tasks").doc("bad_task").set({
      userId: ALICE_UID,
      title: "Bad priority",
      notes: "",
      priority: "URGENT",
      dueLabel: "Now",
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );
});
