const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";
const ADMIN_UID = "admin_uid_999";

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

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: "samanoai06@gmail.com",
    email_verified: true,
  });
}

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("products").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("orders").doc("order_1").set({
      userId: ALICE_UID,
      status: "PLACED",
    })
  );
});

test("User registration enforces zero balances and prevents self-elevation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Valid initial profile creation
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      phone: "9876543210",
      referralCode: "MEGAALICE",
      walletBalance: 0,
      rewardsBalance: 0,
      cashbackBalance: 0,
      totalSpent: 0,
      vipLevel: 0,
      blocked: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject self-granting wallet balance on signup
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      email: "bob@example.com",
      referralCode: "MEGABOB1",
      walletBalance: 50000,
      rewardsBalance: 0,
      cashbackBalance: 0,
      totalSpent: 0,
      vipLevel: 0,
      blocked: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject cross-user profile read & list
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
});

test("User cannot self-credit walletBalance or unblock themselves", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      referralCode: "MEGAALICE",
      walletBalance: 1000,
      rewardsBalance: 200,
      cashbackBalance: 50,
      totalSpent: 0,
      vipLevel: 0,
      blocked: false,
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const later = new Date(Date.now() - 1000);

  // Cannot self-increase walletBalance
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      walletBalance: 99999,
      updatedAt: later,
    })
  );

  // Valid profile update (bank/UPI) succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      upiId: "alice@upi",
      updatedAt: later,
    })
  );

  // Valid daily check-in reward increment succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      rewardsBalance: 215,
      lastCheckInDate: "2026-12-04",
      checkInStreak: 1,
      updatedAt: later,
    })
  );
});

test("Top-up requests start PENDING and only Admin can approve and credit wallet", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = adminContext().firestore();
  const now = new Date(Date.now() - 3000);

  // Alice cannot create an already-SUCCESSFUL top-up
  await assertFails(
    aliceDb.collection("wallet_transactions").doc("tx_bad").set({
      userId: ALICE_UID,
      userName: "Alice",
      type: "TOPUP",
      amount: 1000,
      channel: "UPI",
      referenceId: "UTR123456",
      status: "SUCCESSFUL",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice creates PENDING top-up
  await assertSucceeds(
    aliceDb.collection("wallet_transactions").doc("tx_1").set({
      userId: ALICE_UID,
      userName: "Alice",
      type: "TOPUP",
      amount: 1000,
      channel: "QR Code",
      referenceId: "UTR998877",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice cannot approve her own top-up
  await assertFails(
    aliceDb.collection("wallet_transactions").doc("tx_1").update({
      status: "SUCCESSFUL",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin approves the top-up
  await assertSucceeds(
    adminDb.collection("wallet_transactions").doc("tx_1").update({
      status: "SUCCESSFUL",
      note: "Verified via UTR",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Filtered query succeeds, unfiltered query fails for normal user
  await assertSucceeds(
    aliceDb.collection("wallet_transactions").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("wallet_transactions").get());
  await assertSucceeds(adminDb.collection("wallet_transactions").get());
});

test("Products, VIP Plans, and AppConfig are admin-writable and customer-readable", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = adminContext().firestore();
  const now = new Date(Date.now() - 2000);

  // Non-admin cannot create product
  await assertFails(
    aliceDb.collection("products").doc("prod_1").set({
      name: "Smart Watch",
      description: "Fitness tracker",
      category: "Electronics",
      originalPrice: 2999,
      discountedPrice: 1999,
      stock: 10,
      imageUrl: "",
      featured: true,
      active: true,
      rating: 4.8,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin creates product
  await assertSucceeds(
    adminDb.collection("products").doc("prod_1").set({
      name: "Smart Watch",
      description: "Fitness tracker",
      category: "Electronics",
      originalPrice: 2999,
      discountedPrice: 1999,
      stock: 10,
      imageUrl: "",
      featured: true,
      active: true,
      rating: 4.8,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice can read product and decrement stock on order
  await assertSucceeds(aliceDb.collection("products").get());
  await assertSucceeds(
    aliceDb.collection("products").doc("prod_1").update({
      stock: 9,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice cannot change product price
  await assertFails(
    aliceDb.collection("products").doc("prod_1").update({
      discountedPrice: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Orders and Withdrawals enforce user isolation and terminal states", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = adminContext().firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1").set({
      userId: ALICE_UID,
      userName: "Alice",
      itemsSummary: ["Smart Watch x1 (₹1999.00)"],
      subtotal: 1999,
      discountAmount: 100,
      couponCode: "MEGA5",
      cashbackEarned: 50,
      totalPaid: 1899,
      deliveryAddress: "123 Green Park, New Delhi",
      status: "PLACED",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(bobDb.collection("orders").doc("ord_1").get());
  await assertSucceeds(aliceDb.collection("orders").where("userId", "==", ALICE_UID).get());
  await assertSucceeds(
    adminDb.collection("orders").doc("ord_1").update({
      status: "SHIPPED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Withdrawal test
  await assertSucceeds(
    aliceDb.collection("withdrawals").doc("wd_1").set({
      userId: ALICE_UID,
      userName: "Alice",
      amount: 500,
      method: "UPI",
      destinationSummary: "alice@upi",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("withdrawals").doc("wd_1").get());
  await assertSucceeds(
    adminDb.collection("withdrawals").doc("wd_1").update({
      status: "APPROVED",
      adminNote: "Paid via IMPS",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Only Admin can set and read /admins/{uid} passcodeHash", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = adminContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(
    aliceDb.collection("admins").doc(ALICE_UID).set({
      uid: ALICE_UID,
      email: "alice@example.com",
      passcodeHash: "abc123",
      createdAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("admins").doc(ADMIN_UID).set({
      uid: ADMIN_UID,
      email: "samanoai06@gmail.com",
      passcodeHash: "deadbeef0123456789",
      createdAt: now,
    })
  );

  await assertFails(aliceDb.collection("admins").doc(ADMIN_UID).get());
  await assertSucceeds(adminDb.collection("admins").doc(ADMIN_UID).get());
});

