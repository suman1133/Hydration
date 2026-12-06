const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_1";
const BOB_UID = "bob_uid_2";
const CHARLIE_UID = "charlie_uid_3";
const ALICE_BOB_PAIR_ID = "alice_uid_1_bob_uid_2";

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

function makeUserPayload(uid, displayName, pairCode, now = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    displayName,
    pairCode,
    dailyGoalMl: 2250,
    todayEpochDay: 20427,
    todayTotalMl: 750,
    currentStreak: 3,
    lastDrinkAmountMl: 250,
    lastDrinkType: "WATER",
    lastDrinkAtMillis: Date.now() - 5000,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("pairCodes").doc("ABC123").get());
  await assertFails(unauth.collection("pairings").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID, "Alice", "ALC123"))
  );
});

test("User can create and partially update own hydration profile, but rejects shadow fields or future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID, "Alice", "ALC123", created))
  );

  // Partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      todayTotalMl: 1250,
      lastDrinkAmountMl: 500,
      lastDrinkType: "SPARKLING",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject shadow field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      todayTotalMl: 1500,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject @DocumentId 'id' leakage on create
  await assertFails(
    aliceDb.collection("users").doc("alice_other").set({
      ...makeUserPayload("alice_other", "Alice", "ALC123", created),
      id: "alice_other",
    })
  );
});

test("PairCodes allow exact-code lookup only and block listing or cross-user tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    bobDb.collection("pairCodes").doc("BOB789").set({
      userId: BOB_UID,
      displayName: "Bob",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice can look up exact code
  await assertSucceeds(aliceDb.collection("pairCodes").doc("BOB789").get());

  // Listing all pairCodes is forbidden
  await assertFails(aliceDb.collection("pairCodes").get());

  // Alice cannot overwrite Bob's code
  await assertFails(
    aliceDb.collection("pairCodes").doc("BOB789").set({
      userId: ALICE_UID,
      displayName: "Hijack",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Pairing grants mutual read access to hydration profiles and shared intake_logs, and unpairing revokes access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 4000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID, "Alice", "ALC123", now))
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set(makeUserPayload(BOB_UID, "Bob", "BOB789", now))
  );

  // Before pairing, Alice cannot read Bob's profile
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());

  // Alice pairs with Bob using deterministic pairId
  await assertSucceeds(
    aliceDb.collection("pairings").doc(ALICE_BOB_PAIR_ID).set({
      memberUids: [ALICE_UID, BOB_UID],
      createdBy: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Paired partners can read each other's profiles (single-doc get)
  await assertSucceeds(aliceDb.collection("users").doc(BOB_UID).get());
  await assertSucceeds(bobDb.collection("users").doc(ALICE_UID).get());

  // Third party Charlie cannot read Bob's profile or Alice-Bob pairing
  await assertFails(charlieDb.collection("users").doc(BOB_UID).get());
  await assertFails(charlieDb.collection("pairings").doc(ALICE_BOB_PAIR_ID).get());

  // Unfiltered list on users or pairings fails; filtered queries succeed
  await assertFails(aliceDb.collection("users").get());
  await assertFails(aliceDb.collection("pairings").get());
  await assertSucceeds(
    aliceDb.collection("pairings").where("memberUids", "array-contains", ALICE_UID).get()
  );

  // Shared intake log creation & partner read
  await assertSucceeds(
    bobDb
      .collection("pairings")
      .doc(ALICE_BOB_PAIR_ID)
      .collection("intake_logs")
      .doc("log_1")
      .set({
        userId: BOB_UID,
        memberUids: [ALICE_UID, BOB_UID],
        amountMl: 500,
        drinkType: "WATER",
        dateEpochDay: 20427,
        loggedAtMillis: Date.now() - 1000,
        createdAt: now,
      })
  );

  // Alice can list shared logs filtered by memberUids
  await assertSucceeds(
    aliceDb
      .collection("pairings")
      .doc(ALICE_BOB_PAIR_ID)
      .collection("intake_logs")
      .where("memberUids", "array-contains", ALICE_UID)
      .where("dateEpochDay", "==", 20427)
      .get()
  );

  // Alice cannot delete Bob's log, and Charlie cannot read or query Alice-Bob's shared logs
  await assertFails(
    aliceDb.collection("pairings").doc(ALICE_BOB_PAIR_ID).collection("intake_logs").doc("log_1").delete()
  );
  await assertFails(
    charlieDb.collection("pairings").doc(ALICE_BOB_PAIR_ID).collection("intake_logs").doc("log_1").get()
  );
  await assertFails(
    charlieDb
      .collection("pairings")
      .doc(ALICE_BOB_PAIR_ID)
      .collection("intake_logs")
      .where("memberUids", "array-contains", ALICE_UID)
      .get()
  );
  await assertFails(
    charlieDb
      .collection("pairings")
      .doc(ALICE_BOB_PAIR_ID)
      .collection("intake_logs")
      .get()
  );

  // Bob unpairs -> Alice immediately loses read access to Bob's profile
  await assertSucceeds(bobDb.collection("pairings").doc(ALICE_BOB_PAIR_ID).delete());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
});
