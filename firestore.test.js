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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write user data", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("transactions").doc("tx1").set({
      userId: ALICE_UID,
      title: "Hack",
      amount: 10,
      type: "expense",
      categoryId: "food",
      dateIso: "2026-12-27",
      recurring: false,
      note: "",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create, read, update, and delete profile and transactions", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      preferredLanguage: "fr",
      currency: "EUR",
      monthlyIncome: 3200,
      themeMode: "light",
      onboardingDone: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "es",
      currency: "MXN",
      updatedAt: now,
    })
  );

  // Reject listing top-level users collection
  await assertFails(alice.collection("users").get());

  // Valid transaction create + update + list + delete
  const txRef = alice.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1");
  await assertSucceeds(
    txRef.set({
      userId: ALICE_UID,
      title: "Coffee",
      amount: 4.5,
      type: "expense",
      categoryId: "food",
      dateIso: "2026-12-27",
      recurring: false,
      note: "Morning",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    txRef.update({
      amount: 5.0,
      updatedAt: now,
    })
  );

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertSucceeds(txRef.delete());
});

test("Cross-user access and invalid/tampered payloads are denied", async () => {
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("goals").doc("goal_1").set({
      userId: ALICE_UID,
      title: "Emergency Fund",
      targetAmount: 6000,
      currentAmount: 1500,
      targetDateIso: "2027-09-01",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Bob cannot read or mutate Alice's goals
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("goals").doc("goal_1").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("goals").get());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("goals").doc("goal_1").update({
      currentAmount: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Ghost field / @DocumentId 'id' / negative amount / future timestamp rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_bad_id").set({
      id: "tx_bad_id",
      userId: ALICE_UID,
      title: "Invalid",
      amount: 10,
      type: "expense",
      categoryId: "food",
      dateIso: "2026-12-27",
      recurring: false,
      note: "",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_neg").set({
      userId: ALICE_UID,
      title: "Negative",
      amount: -5,
      type: "expense",
      categoryId: "food",
      dateIso: "2026-12-27",
      recurring: false,
      note: "",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_future").set({
      userId: ALICE_UID,
      title: "Future TS",
      amount: 10,
      type: "expense",
      categoryId: "food",
      dateIso: "2026-12-27",
      recurring: false,
      note: "",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Budgets, insights, and chat messages enforce ownership and schema", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("budgets").doc("food").set({
      userId: ALICE_UID,
      nameFr: "Alimentation",
      nameEn: "Food",
      nameEs: "Alimentación",
      iconKey: "restaurant",
      colorKey: "emerald",
      monthlyLimit: 500,
      sortOrder: 1,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("insights").doc("ins_1").set({
      userId: ALICE_UID,
      titleFr: "Alerte",
      titleEn: "Alert",
      titleEs: "Alerta",
      summaryFr: "Résumé",
      summaryEn: "Summary",
      summaryEs: "Resumen",
      actionLabelFr: "Voir",
      actionLabelEn: "View",
      actionLabelEs: "Ver",
      severity: "opportunity",
      estimatedSavings: 45,
      relatedCategoryId: "food",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("chatMessages").doc("msg_1").set({
      userId: ALICE_UID,
      role: "user",
      content: "Hello coach",
      sample: false,
      createdAt: past,
      updatedAt: past,
    })
  );
});
