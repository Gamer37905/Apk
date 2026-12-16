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

function validProfilePayload(uid, now) {
  return {
    userId: uid,
    displayName: "Alice Tech",
    coins: 550,
    xp: 0,
    level: 1,
    workshopTier: 1,
    totalSold: 0,
    totalEarned: 0,
    playerX: 800,
    playerY: 660,
    ownedVehicles: [],
    activeVehicle: "",
    ownedProperties: [],
    homeProperty: "",
    completedMissions: [],
    avatarSkin: 1,
    avatarHair: 0,
    avatarHairColor: 0,
    avatarOutfit: 0,
    avatarOutfitColor: 0,
    avatarAccessory: 0,
    createdAt: now,
    updatedAt: now,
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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("inventory").get()
  );
  await assertFails(
    unauthDb.collection("market_listings").where("status", "==", "OPEN").get()
  );
});

test("Player profile save/resume, avatar, vehicle, property updates & cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, now))
  );

  // Partial update: save position, equip vehicle & outfit
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      playerX: 1120.5,
      playerY: 440.25,
      ownedVehicles: ["cyber_scooter"],
      activeVehicle: "cyber_scooter",
      ownedProperties: ["studio_loft"],
      homeProperty: "studio_loft",
      completedMissions: ["secret_scrap_vault"],
      avatarOutfit: 2,
      avatarOutfitColor: 3,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Shadow update with ghost field fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 999,
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Out-of-bounds player coordinates fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      playerX: 9999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Mutating immutable createdAt fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read & write fails
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      coins: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Inventory subcollection ownership, create, update, and list", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("inventory")
      .doc("gaming_pc")
      .set({
        itemId: "gaming_pc",
        quantity: 2,
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory").get()
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("inventory")
      .doc("gaming_pc")
      .update({
        quantity: 3,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("inventory").get()
  );
});

test("Global market_listings lifecycle, filtered list queries, and terminal state locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("market_listings").doc("listing_1").set({
      sellerId: ALICE_UID,
      sellerName: "Alice Tech",
      itemId: "gpu_card",
      itemName: "RTX Cyber GPU",
      quantity: 1,
      price: 420,
      status: "OPEN",
      payoutClaimed: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("market_listings").where("status", "==", "OPEN").get()
  );
  await assertSucceeds(
    aliceDb
      .collection("market_listings")
      .where("sellerId", "==", ALICE_UID)
      .get()
  );
  await assertFails(bobDb.collection("market_listings").get());

  await assertSucceeds(
    bobDb.collection("market_listings").doc("listing_1").update({
      status: "SOLD",
      buyerId: BOB_UID,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("market_listings").doc("listing_1").update({
      payoutClaimed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("market_listings").doc("listing_1").update({
      payoutClaimed: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
