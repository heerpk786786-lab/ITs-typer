const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const USER_A = "user_abc12345";
const USER_B = "user_03001234567";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validAppConfigPayload(overrides = {}) {
  return {
    weeklyPrice: 150,
    monthlyPrice: 450,
    yearlyPrice: 3500,
    secretCode: "1122",
    appNotice: "Welcome to ITS TYPER",
    updatedAt: new Date(Date.now() - 2000),
    ...overrides,
  };
}

function validUserPayload(userId, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId,
    displayName: "Yalla Player",
    phoneOrId: userId,
    planType: "FREE_TRIAL",
    planActive: true,
    blocked: false,
    planExpiresAtMillis: Date.now() + 86400000,
    paymentMethod: "Free Trial (1 Day)",
    onlyForYallaLudo: true,
    typingSpeed: "FAST",
    autoWordsCount: 1,
    autoAlphaCount: 3,
    autoNumbersCount: 1,
    autoNamesCount: 1,
    createdAt: now,
    updatedAt: now,
    ...overrides,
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

test("AppConfig main doc allows valid create, read, and price/secretCode/appNotice update", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const cfgRef = db.collection("app_config").doc("main");

  await assertSucceeds(cfgRef.set(validAppConfigPayload()));
  await assertSucceeds(cfgRef.get());

  await assertSucceeds(
    cfgRef.update({
      weeklyPrice: 200,
      monthlyPrice: 500,
      yearlyPrice: 4000,
      secretCode: "2233",
      appNotice: "New Discount Live",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid non-main config id creation and negative prices
  await assertFails(db.collection("app_config").doc("other").set(validAppConfigPayload()));
  await assertFails(
    cfgRef.update({
      weeklyPrice: -10,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Users collection allows no-login creation, listing, plan updates, and admin block toggle", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const userRef = db.collection("users").doc(USER_A);

  await assertSucceeds(userRef.set(validUserPayload(USER_A)));
  await assertSucceeds(userRef.get());
  await assertSucceeds(db.collection("users").get());

  await assertSucceeds(
    userRef.update({
      planType: "MONTHLY",
      planActive: true,
      blocked: false,
      paymentMethod: "JazzCash",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin toggles plan OFF and blocks user
  await assertSucceeds(
    userRef.update({
      planActive: false,
      blocked: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Rejects invalid plan types, out-of-range counts, ghost fields, and createdAt tampering", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const userRef = db.collection("users").doc(USER_B);
  await assertSucceeds(userRef.set(validUserPayload(USER_B)));

  await assertFails(
    userRef.update({
      planType: "LIFETIME_HACK",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    userRef.update({
      autoWordsCount: 99,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    userRef.update({
      extraField: "bad",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    userRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Allows valid custom phrase CRUD under users/{userId}/phrases", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const phrasesCol = db.collection("users").doc(USER_A).collection("phrases");
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    phrasesCol.doc("phrase_1").set({
      userId: USER_A,
      text: "Imran Khan",
      category: "NAME",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(phrasesCol.get());
  await assertSucceeds(phrasesCol.doc("phrase_1").delete());
});
