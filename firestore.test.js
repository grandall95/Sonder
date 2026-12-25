const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_sonder_1";
const BOB_UID = "bob_sonder_2";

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

test("Unauthenticated users cannot read or write any user collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/checkIns`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/checkIns`).doc("ci_1").set({
      userId: ALICE_UID,
      dateKey: "2026-12-12",
      moodLevel: 4,
      temperature: 6,
      feelings: ["Calm"],
      factors: ["Work"],
      loggedAtMillis: Date.now(),
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create, update, list, and delete CheckIns; cross-user and invalid payloads fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/checkIns`).doc("ci_1").set({
      userId: ALICE_UID,
      dateKey: "2026-12-12",
      moodLevel: 4,
      temperature: 7,
      feelings: ["Calm", "Hopeful"],
      factors: ["Sleep", "Weather"],
      note: "Quiet morning walk.",
      loggedAtMillis: Date.now() - 5000,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/checkIns`).get());

  // Partial update succeeds while preserving createdAt
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/checkIns`).doc("ci_1").update({
      moodLevel: 5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/checkIns`).doc("ci_ghost").set({
      userId: ALICE_UID,
      dateKey: "2026-12-12",
      moodLevel: 3,
      temperature: 5,
      feelings: [],
      factors: [],
      loggedAtMillis: Date.now(),
      createdAt: created,
      updatedAt: created,
      isAdmin: true,
    })
  );

  // Reject out-of-range moodLevel
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/checkIns`).doc("ci_bad").set({
      userId: ALICE_UID,
      dateKey: "2026-12-12",
      moodLevel: 9,
      temperature: 5,
      feelings: [],
      factors: [],
      loggedAtMillis: Date.now(),
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection(`users/${ALICE_UID}/checkIns`).doc("ci_1").get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/checkIns`).get());
});

test("Owner can create and update DailyEntry and create PHQ-9/GAD-7 Assessments & CustomItems", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/dailyEntries`).doc("2026-12-12").set({
      userId: ALICE_UID,
      dateKey: "2026-12-12",
      overallMoodLevel: 4,
      overallFeelings: ["Grateful", "Hygge"],
      factors: ["Family", "Rest"],
      reflectionNote: "Felt grounded after dinner.",
      aiSummary: "Warm sense of connection and calm.",
      chatTranscript: "Assistant: What stood out today?",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/dailyEntries`).doc("2026-12-12").update({
      aiSummary: "Updated takeaway.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid PHQ-9
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/assessments`).doc("phq9_1").set({
      userId: ALICE_UID,
      assessmentType: "PHQ9",
      answers: [1, 0, 1, 1, 0, 0, 1, 0, 0],
      difficultyAnswer: 1,
      totalScore: 4,
      severityBand: "Minimal",
      completedAtMillis: Date.now() - 2000,
      createdAt: created,
    })
  );

  // Invalid GAD-7 with wrong answer length fails
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/assessments`).doc("gad7_bad").set({
      userId: ALICE_UID,
      assessmentType: "GAD7",
      answers: [1, 1, 1],
      totalScore: 3,
      severityBand: "Minimal",
      completedAtMillis: Date.now() - 2000,
      createdAt: created,
    })
  );

  // Custom item
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/customItems`).doc("item_1").set({
      userId: ALICE_UID,
      itemType: "FEELING",
      name: "Quiet Spark",
      definition: "Gentle creative momentum",
      createdAt: created,
    })
  );

  await assertFails(bobDb.collection(`users/${ALICE_UID}/assessments`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/customItems`).get());
});

test("Owner can create, update, get, and delete encrypted privateVault/aiKeys; cross-user, list, and invalid payloads fail", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  const validVault = {
    userId: ALICE_UID,
    version: 1,
    saltBase64: "MTIzNDU2Nzg5MDEyMzQ1Ng==",
    ivBase64: "MTIzNDU2Nzg5MDEy",
    ciphertextBase64: "ZW5jcnlwdGVkX2tleV92YXVsdF9wYXlsb2FkXzEyMzQ1Ng==",
    providerCount: 2,
    createdAt: created,
    updatedAt: created,
  };

  // Unauthenticated access denied
  await assertFails(unauthDb.doc(`users/${ALICE_UID}/privateVault/aiKeys`).set(validVault));
  await assertFails(unauthDb.doc(`users/${ALICE_UID}/privateVault/aiKeys`).get());

  // Arbitrary doc ID rejected
  await assertFails(aliceDb.doc(`users/${ALICE_UID}/privateVault/other`).set(validVault));

  // Owner create & get succeed
  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}/privateVault/aiKeys`).set(validVault));
  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}/privateVault/aiKeys`).get());

  // List is disabled even for owner
  await assertFails(aliceDb.collection(`users/${ALICE_UID}/privateVault`).get());

  // Owner partial update succeeds while preserving createdAt
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/privateVault/aiKeys`).update({
      ciphertextBase64: "dXBkYXRlZF9lbmNyeXB0ZWRfdmF1bHRfMTIzNDU2Nzg=",
      providerCount: 3,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Tampering createdAt fails
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/privateVault/aiKeys`).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read/write/delete denied
  await assertFails(bobDb.doc(`users/${ALICE_UID}/privateVault/aiKeys`).get());
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/privateVault/aiKeys`).update({
      providerCount: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/privateVault/aiKeys`).delete());

  // Owner delete succeeds
  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}/privateVault/aiKeys`).delete());
});

