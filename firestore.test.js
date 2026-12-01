const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_customer_123";
const BOB_UID = "bob_customer_456";
const ADMIN_UID = "sonu_admin_789";
const ADMIN_EMAIL = "sonuwadingphotography@gmail.com";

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

function createValidBookingPayload(uid, created, overrides = {}) {
  return {
    userId: uid,
    customerName: "Priya Patel",
    phoneNumber: "9876543210",
    eventType: "Wedding",
    packageName: "Royal Gold Wedding",
    eventDate: "15 Dec 2026",
    eventDateMillis: 1797292800000,
    details: "Ahmedabad Palace Mandap",
    totalAmount: 75000,
    advancePayment: 0,
    remainingBalance: 75000,
    status: "PENDING",
    createdAt: created,
    updatedAt: created,
    ...overrides,
  };
}

// --- UNAUTHENTICATED DENIAL ---

test("Unauthenticated users cannot read or write profiles or bookings", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("bookings").get());
  await assertFails(
    unauthDb
      .collection("bookings")
      .doc("bk_unauth")
      .set(createValidBookingPayload(ALICE_UID, past))
  );
});

// --- CUSTOMER BOOKING ISOLATION & PAYLOAD PARITY ---

test("Customer can create, list own filtered bookings, and self-cancel PENDING booking; cannot see others or self-confirm", async () => {
  const past = new Date(Date.now() - 10000);
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "alice@example.com",
      email_verified: true,
    })
    .firestore();

  // Seed Bob's booking directly
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("bookings")
      .doc("bob_booking")
      .set(
        createValidBookingPayload(BOB_UID, past, {
          customerName: "Bob Shah",
          phoneNumber: "9999988888",
        })
      );
  });

  // Alice creates her own valid PENDING booking
  await assertSucceeds(
    aliceDb
      .collection("bookings")
      .doc("alice_booking")
      .set(createValidBookingPayload(ALICE_UID, past))
  );

  // Alice queries her own bookings with where("userId", "==", ALICE_UID)
  await assertSucceeds(
    aliceDb.collection("bookings").where("userId", "==", ALICE_UID).get()
  );

  // Customer unfiltered list query MUST fail
  await assertFails(aliceDb.collection("bookings").get());

  // Customer querying Bob's bookings MUST fail
  await assertFails(
    aliceDb.collection("bookings").where("userId", "==", BOB_UID).get()
  );
  await assertFails(aliceDb.collection("bookings").doc("bob_booking").get());

  // Customer CANNOT self-confirm their own booking
  await assertFails(
    aliceDb.collection("bookings").doc("alice_booking").update({
      status: "CONFIRMED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Customer CANNOT spoof advancePayment on create or update
  await assertFails(
    aliceDb
      .collection("bookings")
      .doc("alice_spoof_pay")
      .set(
        createValidBookingPayload(ALICE_UID, past, {
          advancePayment: 20000,
          remainingBalance: 55000,
        })
      )
  );
  await assertFails(
    aliceDb.collection("bookings").doc("alice_booking").update({
      totalAmount: 75000,
      advancePayment: 25000,
      remainingBalance: 50000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Customer CAN self-cancel their own PENDING booking
  await assertSucceeds(
    aliceDb.collection("bookings").doc("alice_booking").update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Once cancelled, customer cannot revert status
  await assertFails(
    aliceDb.collection("bookings").doc("alice_booking").update({
      status: "PENDING",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

// --- EMAIL SPOOFING PROTECTION (RED TEAM) ---

test("Unverified admin email spoof is strictly rejected from admin list and updates", async () => {
  const past = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("bookings")
      .doc("alice_booking")
      .set(createValidBookingPayload(ALICE_UID, past));
  });

  // Spoofed token: matching email string, but email_verified is FALSE
  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();

  await assertFails(spoofedAdminDb.collection("bookings").get());
  await assertFails(
    spoofedAdminDb.collection("bookings").doc("alice_booking").get()
  );
  await assertFails(
    spoofedAdminDb.collection("bookings").doc("alice_booking").update({
      status: "CONFIRMED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

// --- VERIFIED ADMIN DASHBOARD OPERATIONS ---

test("Verified admin can list all bookings in real time, confirm/reject/cancel, and update payments with math integrity", async () => {
  const past = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("bookings")
      .doc("bk_1")
      .set(createValidBookingPayload(ALICE_UID, past));
    await ctx
      .firestore()
      .collection("bookings")
      .doc("bk_2")
      .set(
        createValidBookingPayload(BOB_UID, past, {
          customerName: "Bob Shah",
          eventType: "Pre-Wedding",
          packageName: "Golden Hour Story",
          totalAmount: 35000,
          remainingBalance: 35000,
        })
      );
  });

  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  // Mirror Kotlin Admin query: collection("bookings").orderBy("createdAt", DESC)
  await assertSucceeds(
    adminDb.collection("bookings").orderBy("createdAt", "desc").get()
  );

  // Admin confirms booking 1
  await assertSucceeds(
    adminDb.collection("bookings").doc("bk_1").update({
      status: "CONFIRMED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin updates advance payment and remaining balance cleanly
  await assertSucceeds(
    adminDb.collection("bookings").doc("bk_1").update({
      totalAmount: 75000,
      advancePayment: 25000,
      remainingBalance: 50000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject broken payment math (remainingBalance != totalAmount - advancePayment)
  await assertFails(
    adminDb.collection("bookings").doc("bk_1").update({
      totalAmount: 75000,
      advancePayment: 25000,
      remainingBalance: 10000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject advancePayment > totalAmount
  await assertFails(
    adminDb.collection("bookings").doc("bk_1").update({
      totalAmount: 50000,
      advancePayment: 60000,
      remainingBalance: -10000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin rejects booking 2
  await assertSucceeds(
    adminDb.collection("bookings").doc("bk_2").update({
      status: "REJECTED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin cancels booking 1
  await assertSucceeds(
    adminDb.collection("bookings").doc("bk_1").update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Shadow update with ghost field rejected even for admin
  await assertFails(
    adminDb.collection("bookings").doc("bk_1").update({
      ghostField: "hack",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Future timestamp tampering rejected
  await assertFails(
    adminDb.collection("bookings").doc("bk_1").update({
      status: "CONFIRMED",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

// --- USER PROFILE ISOLATION ---

test("User profile stays strictly isolated to owner", async () => {
  const past = new Date(Date.now() - 10000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Priya Patel",
      email: "priya@example.com",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());
});
