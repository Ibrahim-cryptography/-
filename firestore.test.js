const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_owner";
const BOB_UID = "bob_relative";
const EVE_UID = "eve_outsider";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("trees").where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(db.collection("invites").doc("SHJ-1234").get());
  await assertFails(
    db.collection("trees").doc("tree_1").set({
      ownerId: ALICE_UID,
      name: "آل باري",
      memberUids: [ALICE_UID],
      editorUids: [ALICE_UID],
      memberCount: 0,
      generationCount: 0,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("User profile PII is strictly isolated to the owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "إبراهيم",
      email: "ibrahim@example.com",
      phone: "+966500000000",
      calendarType: "gregorian",
      notificationsEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked", updatedAt: pastDate(1000) }));
  // Reject unexpected extra key
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(1000),
    })
  );
});

test("Collaborative tree creation, member/news CRUD, and outsider denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();
  const now = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("trees").doc("tree_bari").set({
      ownerId: ALICE_UID,
      name: "آل باري",
      description: "شجرة عائلة آل باري",
      memberUids: [ALICE_UID],
      editorUids: [ALICE_UID],
      memberCount: 1,
      generationCount: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered query succeeds, unfiltered fails
  await assertSucceeds(
    aliceDb.collection("trees").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("trees").get());

  // Outsider cannot read tree
  await assertFails(eveDb.collection("trees").doc("tree_bari").get());

  // Owner adds a family member (NO @DocumentId `id` field)
  await assertSucceeds(
    aliceDb.collection("trees").doc("tree_bari").collection("members").doc("m_1").set({
      treeId: "tree_bari",
      createdBy: ALICE_UID,
      name: "عيسى",
      gender: "MALE",
      alive: false,
      generation: 0,
      spouseIds: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject extra `id` field
  await assertFails(
    aliceDb.collection("trees").doc("tree_bari").collection("members").doc("m_bad").set({
      id: "m_bad",
      treeId: "tree_bari",
      createdBy: ALICE_UID,
      name: "خطأ",
      gender: "MALE",
      alive: true,
      generation: 0,
      spouseIds: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial member update preserves createdAt
  await assertSucceeds(
    aliceDb.collection("trees").doc("tree_bari").collection("members").doc("m_1").update({
      birthCity: "الرياض",
      updatedAt: pastDate(1000),
    })
  );

  // Immutable createdAt mutation fails
  await assertFails(
    aliceDb.collection("trees").doc("tree_bari").collection("members").doc("m_1").update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Owner posts family news
  await assertSucceeds(
    aliceDb.collection("trees").doc("tree_bari").collection("news").doc("n_1").set({
      treeId: "tree_bari",
      authorId: ALICE_UID,
      authorName: "إبراهيم",
      category: "BIRTH",
      title: "مولود جديد",
      body: "رُزقنا بمولود مبارك",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Outsider cannot read members or news
  await assertFails(eveDb.collection("trees").doc("tree_bari").collection("members").get());
  await assertFails(eveDb.collection("trees").doc("tree_bari").collection("news").get());
});

test("Invite code creation and verified join flow", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("trees").doc("tree_bari").set({
      ownerId: ALICE_UID,
      name: "آل باري",
      memberUids: [ALICE_UID],
      editorUids: [ALICE_UID],
      memberCount: 1,
      generationCount: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("invites").doc("SHJ-ABCD").set({
      treeId: "tree_bari",
      treeName: "آل باري",
      ownerId: ALICE_UID,
      role: "editor",
      active: true,
      usesCount: 0,
      maxUses: 10,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot list all invites
  await assertFails(bobDb.collection("invites").get());
  // Bob CAN fetch the exact code he received
  await assertSucceeds(bobDb.collection("invites").doc("SHJ-ABCD").get());

  // Bob cannot join without a valid invite code
  await assertFails(
    bobDb.collection("trees").doc("tree_bari").update({
      memberUids: [ALICE_UID, BOB_UID],
      editorUids: [ALICE_UID, BOB_UID],
      lastInviteCode: "FAKE-CODE",
      updatedAt: pastDate(1000),
    })
  );

  // Bob joins with batch updating both tree and invite
  const batch = bobDb.batch();
  batch.update(bobDb.collection("trees").doc("tree_bari"), {
    memberUids: [ALICE_UID, BOB_UID],
    editorUids: [ALICE_UID, BOB_UID],
    lastInviteCode: "SHJ-ABCD",
    updatedAt: pastDate(1000),
  });
  batch.update(bobDb.collection("invites").doc("SHJ-ABCD"), {
    usesCount: 1,
    updatedAt: pastDate(1000),
  });
  await assertSucceeds(batch.commit());

  // Bob can now add a family member
  await assertSucceeds(
    bobDb.collection("trees").doc("tree_bari").collection("members").doc("m_bob").set({
      treeId: "tree_bari",
      createdBy: BOB_UID,
      name: "أحمد",
      gender: "MALE",
      alive: true,
      generation: 1,
      spouseIds: [],
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
});
