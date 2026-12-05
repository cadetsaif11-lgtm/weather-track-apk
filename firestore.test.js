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

test("Unauthenticated user cannot read or write user profiles or saved locations", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("locations").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      useCelsius: true,
      themeMode: "DARK",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner can create and partially update profile with valid fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      useCelsius: true,
      themeMode: "SYSTEM",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      useCelsius: false,
      themeMode: "DARK",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid themeMode or immutable createdAt change
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      themeMode: "NEON",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Authenticated owner can create, list, update, and delete saved global locations", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("locations").doc("city_35_676_139_650").set({
      userId: ALICE_UID,
      name: "Tokyo",
      country: "Japan",
      countryCode: "JP",
      region: "Asia",
      latitude: 35.6762,
      longitude: 139.6503,
      pinned: true,
      sortOrder: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("locations").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("locations").doc("city_35_676_139_650").update({
      pinned: false,
      sortOrder: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / @DocumentId 'id' inside document body
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("locations").doc("city_48_856_2_352").set({
      id: "city_48_856_2_352",
      userId: ALICE_UID,
      name: "Paris",
      country: "France",
      latitude: 48.8566,
      longitude: 2.3522,
      pinned: false,
      sortOrder: 2,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject out-of-range coordinates
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("locations").doc("city_bad_coords").set({
      userId: ALICE_UID,
      name: "Nowhere",
      country: "Test",
      latitude: 120.0,
      longitude: 0.0,
      pinned: false,
      sortOrder: 3,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("locations").doc("city_35_676_139_650").delete()
  );
});

test("Cross-user access to profiles and locations is denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const now = new Date(Date.now() - 10000);
    await context.firestore().collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      useCelsius: true,
      themeMode: "LIGHT",
      createdAt: now,
      updatedAt: now,
    });
    await context.firestore().collection("users").doc(BOB_UID).collection("locations").doc("city_51_507_m0_127").set({
      userId: BOB_UID,
      name: "London",
      country: "United Kingdom",
      latitude: 51.5072,
      longitude: -0.1276,
      pinned: true,
      sortOrder: 0,
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("locations").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("locations").doc("city_51_507_m0_127").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("locations").doc("city_51_507_m0_127").update({
      pinned: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
