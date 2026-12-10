const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_warrior_01";
const BOB_UID = "bob_sniper_02";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, timestamp) {
  return {
    userId: uid,
    callsign: "Vikram_IND",
    coins: 100,
    selectedCharacter: 0,
    unlockedCharacters: [0],
    totalKills: 0,
    totalMatches: 0,
    wins: 0,
    bestPlacement: 50,
    createdAt: timestamp,
    updatedAt: timestamp,
  };
}

function validMatchPayload(timestamp) {
  return {
    characterId: 0,
    characterName: "Vikram Rathore",
    placement: 1,
    kills: 7,
    damageDealt: 950,
    coinsEarned: 420,
    survivalSeconds: 185,
    victory: true,
    createdAt: timestamp,
  };
}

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

test("Unauthenticated user cannot read or write profiles or matches", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, ts))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("matches").get()
  );
});

test("Authenticated owner can create and partially update profile with Kotlin-aligned payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );

  // Action: Update Callsign
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      callsign: "Raja_Alpha",
      updatedAt: updated,
    })
  );

  // Action: Unlock Character + Equip
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 50,
      unlockedCharacters: [0, 1],
      selectedCharacter: 1,
      updatedAt: updated,
    })
  );

  // Action: Record Match Outcome
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 470,
      totalKills: 7,
      totalMatches: 1,
      wins: 1,
      bestPlacement: 1,
      updatedAt: updated,
    })
  );

  // Action: Equip Character
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      selectedCharacter: 0,
      updatedAt: updated,
    })
  );
});

test("Profile rejects shadow fields, immutable changes, future timestamps, and out-of-bounds characters", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const futureTs = new Date(Date.now() + 60000);

  // Reject ghost/id field on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validProfilePayload(ALICE_UID, created),
      id: ALICE_UID,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, futureTs))
  );

  // Reject out-of-bounds character ID (>= 50)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validProfilePayload(ALICE_UID, created),
      selectedCharacter: 50,
    })
  );

  // Seed valid profile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );

  // Reject mutating createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject shadow field on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject negative coins
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: -10,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's profile and matches", async () => {
  const ts = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, ts));
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("matches")
      .doc("match_01")
      .set(validMatchPayload(ts));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      coins: 99999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("matches").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("matches").doc("match_01").get()
  );
});

test("User-scoped matches subcollection supports create, list, orderBy, and enforces immutability", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  // Empty subcollection list query succeeds (no existing() reference in allow list)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("matches")
      .orderBy("createdAt", "desc")
      .limit(20)
      .get()
  );

  // Create valid match record
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("matches")
      .doc("match_1001")
      .set(validMatchPayload(ts))
  );

  // Reject updates to immutable match record
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("matches")
      .doc("match_1001")
      .update({ kills: 49 })
  );

  // Reject invalid kills > 49
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("matches")
      .doc("match_1002")
      .set({
        ...validMatchPayload(ts),
        kills: 60,
      })
  );

  // List matches succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("matches")
      .orderBy("createdAt", "desc")
      .limit(20)
      .get()
  );
});
