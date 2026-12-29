const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_owner_123";
const BOB_UID = "bob_other_456";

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

test("Unauthenticated user cannot read or write products, history, or preferences", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("products").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("products").doc("prod_1").set({
      userId: ALICE_UID,
      name: "سجق بلدي",
      category: "SAUSAGE",
      unit: "كيلو",
      price: 380,
      available: true,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("priceHistory").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").get()
  );
});

test("Owner can create, read, list, update (full/price/availability), and delete products", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);
  const productsCol = aliceDb.collection("users").doc(ALICE_UID).collection("products");

  // Empty list allowed on user-scoped subcollection
  await assertSucceeds(productsCol.get());

  // Valid create matching Kotlin payload (no @DocumentId `id` field)
  await assertSucceeds(
    productsCol.doc("prod_sujuk").set({
      userId: ALICE_UID,
      name: "سجق بلدي مخصوص",
      category: "SAUSAGE",
      unit: "كيلو",
      price: 380.0,
      wholesalePrice: 350.0,
      sku: "AG-001",
      notes: "تتبيلة أبو غالي الأصلية",
      available: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Quick price update
  await assertSucceeds(
    productsCol.doc("prod_sujuk").update({
      price: 400.0,
      updatedAt: updated,
    })
  );

  // Quick availability toggle
  await assertSucceeds(
    productsCol.doc("prod_sujuk").update({
      available: false,
      updatedAt: updated,
    })
  );

  // Full product edit
  await assertSucceeds(
    productsCol.doc("prod_sujuk").update({
      name: "سجق بلدي ممتاز",
      category: "SAUSAGE",
      unit: "نصف كيلو",
      price: 210.0,
      wholesalePrice: 195.0,
      sku: "AG-001B",
      notes: "عبوة نصف كيلو",
      available: true,
      updatedAt: updated,
    })
  );

  await assertSucceeds(productsCol.doc("prod_sujuk").get());
  await assertSucceeds(productsCol.get());
  await assertSucceeds(productsCol.doc("prod_sujuk").delete());
});

test("Product rules reject invalid payloads, ghost fields, immutable mutation, future timestamps, and extra id", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const future = new Date(Date.now() + 60000);
  const productsCol = aliceDb.collection("users").doc(ALICE_UID).collection("products");

  // Extra @DocumentId `id` field forbidden
  await assertFails(
    productsCol.doc("prod_bad_id").set({
      id: "prod_bad_id",
      userId: ALICE_UID,
      name: "برجر",
      category: "BURGER_KOFTA",
      unit: "كيلو",
      price: 360,
      available: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Shadow ghost field forbidden
  await assertFails(
    productsCol.doc("prod_ghost").set({
      userId: ALICE_UID,
      name: "برجر",
      category: "BURGER_KOFTA",
      unit: "كيلو",
      price: 360,
      available: true,
      isVerified: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Invalid price (<= 0)
  await assertFails(
    productsCol.doc("prod_zero").set({
      userId: ALICE_UID,
      name: "برجر",
      category: "BURGER_KOFTA",
      unit: "كيلو",
      price: 0,
      available: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Invalid category enum
  await assertFails(
    productsCol.doc("prod_bad_cat").set({
      userId: ALICE_UID,
      name: "برجر",
      category: "UNKNOWN",
      unit: "كيلو",
      price: 300,
      available: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Future timestamp rejected
  await assertFails(
    productsCol.doc("prod_future").set({
      userId: ALICE_UID,
      name: "برجر",
      category: "BURGER_KOFTA",
      unit: "كيلو",
      price: 300,
      available: true,
      createdAt: future,
      updatedAt: future,
    })
  );

  // Valid seed for immutable field check
  await assertSucceeds(
    productsCol.doc("prod_valid").set({
      userId: ALICE_UID,
      name: "بسطرمة",
      category: "COLD_CUTS",
      unit: "كيلو",
      price: 680,
      available: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject mutating createdAt
  await assertFails(
    productsCol.doc("prod_valid").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject mutating userId
  await assertFails(
    productsCol.doc("prod_valid").update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user isolation blocks reading, modifying, and deleting another user's data", async () => {
  const past = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).collection("products").doc("p1").set({
      userId: BOB_UID,
      name: "لانشون بوب",
      category: "COLD_CUTS",
      unit: "كيلو",
      price: 320,
      available: true,
      createdAt: past,
      updatedAt: past,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobProducts = aliceDb.collection("users").doc(BOB_UID).collection("products");

  await assertFails(bobProducts.get());
  await assertFails(bobProducts.doc("p1").get());
  await assertFails(bobProducts.doc("p1").update({ price: 1, updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(bobProducts.doc("p1").delete());
});

test("PriceHistory is append-only (create/list/delete allowed for owner, update denied)", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);
  const histCol = aliceDb.collection("users").doc(ALICE_UID).collection("priceHistory");

  await assertSucceeds(histCol.get());
  await assertSucceeds(
    histCol.doc("entry_1").set({
      userId: ALICE_UID,
      productId: "prod_sujuk",
      productName: "سجق بلدي مخصوص",
      oldPrice: 380,
      newPrice: 400,
      changeType: "MANUAL",
      note: "تعديل سريع",
      createdAt: now,
    })
  );

  // Update forbidden on audit log
  await assertFails(histCol.doc("entry_1").update({ newPrice: 999 }));
  // Owner can delete history entry
  await assertSucceeds(histCol.doc("entry_1").delete());
});

test("ShopPreferences enforces fixed document ID 'preferences' and valid fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);
  const settingsCol = aliceDb.collection("users").doc(ALICE_UID).collection("settings");

  await assertSucceeds(
    settingsCol.doc("preferences").set({
      userId: ALICE_UID,
      shopName: "أبو غالي للحوم المصنعة",
      currency: "ج.م",
      phone: "01000000000",
      darkTheme: false,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    settingsCol.doc("preferences").update({
      darkTheme: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Arbitrary document ID rejected
  await assertFails(
    settingsCol.doc("other_doc").set({
      userId: ALICE_UID,
      shopName: "test",
      currency: "ج.م",
      updatedAt: now,
    })
  );
});
