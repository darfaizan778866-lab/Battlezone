const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_admin_001";
const OWNER_EMAIL = "darfaizan778866@gmail.com";
const ALICE_UID = "alice_gamer_123";
const BOB_UID = "bob_gamer_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

function validCafeConfig() {
  return {
    cafeName: "Nexus Arena",
    ps5HourlyRate: 150,
    pcHourlyRate: 100,
    racingHourlyRate: 200,
    vrHourlyRate: 250,
    tekkenCoinPackPrice: 10,
    tekkenCoinsPerPack: 4,
    boardGamePrice: 20,
    upiId: "nexusarena@okicici",
    upiPayeeName: "Nexus Arena Gaming Cafe",
    gpayQrBase64: "",
    paytmQrBase64: "",
    googleMapsReviewUrl: "https://maps.google.com/?q=Nexus+Arena",
    cafeMenuEnabled: false,
    updatedAt: pastDate(),
  };
}

function validStation(code = "PS5-1") {
  return {
    code,
    name: "PlayStation 5 Unit 1",
    category: "PS5",
    specs: "4K 120Hz OLED • DualSense",
    status: "AVAILABLE",
    hourlyRate: 150,
    sessionEndEpochMs: 0,
    activeBookingId: "",
    displayOrder: 1,
    publicCatalog: true,
    updatedAt: pastDate(),
  };
}

function validBooking(userId = ALICE_UID, email = "alice@gmail.com") {
  const created = pastDate(10000);
  return {
    userId,
    customerName: "Alice Gamer",
    customerEmail: email,
    stationId: "ps5_1",
    stationCode: "PS5-1",
    category: "PS5",
    slotLabel: "Today • 6:00 PM - 7:00 PM",
    durationHours: 1,
    quantity: 1,
    amountInr: 150,
    paymentMethod: "GPAY",
    utrReference: "428910394812",
    paymentStatus: "SUBMITTED",
    bookingStatus: "PENDING",
    reviewPrompted: false,
    sessionEndEpochMs: 0,
    createdAt: created,
    updatedAt: created,
  };
}

function validActivityLog(uid = OWNER_UID) {
  return {
    loggedByUid: uid,
    category: "ARCADE",
    itemLabel: "Tekken 3 • 4 Coins Pack",
    quantity: 4,
    amountInr: 10,
    paymentMethod: "CASH",
    note: "Walk-in player",
    createdAt: pastDate(),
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

// 1. Unauthenticated user denied everywhere
test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("cafe_config").doc("main").get());
  await assertFails(
    unauthDb.collection("stations").where("publicCatalog", "==", true).get()
  );
  await assertFails(unauthDb.collection("bookings").get());
  await assertFails(unauthDb.collection("activity_logs").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
});

// 2. Email Spoofing Test (unverified owner email MUST fail admin checks)
test("Spoofed unverified owner email is denied admin writes and list queries", async () => {
  const spoofDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: OWNER_EMAIL,
      email_verified: false,
    })
    .firestore();

  await assertFails(
    spoofDb.collection("cafe_config").doc("main").set(validCafeConfig())
  );
  await assertFails(
    spoofDb.collection("stations").doc("ps5_1").set(validStation())
  );
  await assertFails(spoofDb.collection("activity_logs").get());
  await assertFails(spoofDb.collection("bookings").get());
});

// 3. Cafe Config & Station Inventory Access
test("Verified owner admin can configure cafe & stations; customers can read but not write", async () => {
  const ownerDb = testEnv
    .authenticatedContext(OWNER_UID, {
      email: OWNER_EMAIL,
      email_verified: true,
    })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "alice@gmail.com",
      email_verified: true,
    })
    .firestore();

  await assertSucceeds(
    ownerDb.collection("cafe_config").doc("main").set(validCafeConfig())
  );
  await assertSucceeds(
    ownerDb.collection("stations").doc("ps5_1").set(validStation("PS5-1"))
  );

  // Customer can read cafe_config/main and query stations with publicCatalog == true
  await assertSucceeds(aliceDb.collection("cafe_config").doc("main").get());
  await assertSucceeds(
    aliceDb.collection("stations").where("publicCatalog", "==", true).get()
  );

  // Customer cannot list cafe_config or run unfiltered stations query or mutate stations
  await assertFails(aliceDb.collection("cafe_config").get());
  await assertFails(aliceDb.collection("stations").get());
  await assertFails(
    aliceDb.collection("stations").doc("ps5_1").update({
      status: "MAINTENANCE",
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    aliceDb.collection("cafe_config").doc("main").update({
      ps5HourlyRate: 10,
      updatedAt: pastDate(),
    })
  );
});

// 4. Customer Booking Creation, Isolation, Query Alignment, and State Guards
test("Customer can create own PENDING booking, submit UTR, cancel, and read only own bookings", async () => {
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "alice@gmail.com",
      email_verified: true,
    })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, {
      email: "bob@gmail.com",
      email_verified: true,
    })
    .firestore();
  const ownerDb = testEnv
    .authenticatedContext(OWNER_UID, {
      email: OWNER_EMAIL,
      email_verified: true,
    })
    .firestore();

  // Valid create (no @DocumentId `id` key)
  await assertSucceeds(
    aliceDb.collection("bookings").doc("bk_001").set(validBooking())
  );

  // Reject ghost field / @DocumentId `id` key (Shadow Update / Create test)
  await assertFails(
    aliceDb.collection("bookings").doc("bk_ghost").set({
      ...validBooking(),
      id: "bk_ghost",
    })
  );

  // Reject self-verifying payment or skipping to ACTIVE on create
  await assertFails(
    aliceDb.collection("bookings").doc("bk_cheat").set({
      ...validBooking(),
      paymentStatus: "VERIFIED",
      bookingStatus: "ACTIVE",
    })
  );

  // Reject future tampered timestamp
  await assertFails(
    aliceDb.collection("bookings").doc("bk_future").set({
      ...validBooking(),
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Customer filtered query succeeds; unfiltered query fails
  await assertSucceeds(
    aliceDb.collection("bookings").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("bookings").get());

  // Cross-user PII isolation: Bob cannot read or mutate Alice's booking
  await assertFails(bobDb.collection("bookings").doc("bk_001").get());
  await assertFails(
    bobDb.collection("bookings").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(
    bobDb.collection("bookings").doc("bk_001").update({
      bookingStatus: "CANCELLED",
      updatedAt: pastDate(1000),
    })
  );

  // Customer can update UTR reference on own pending booking
  await assertSucceeds(
    aliceDb.collection("bookings").doc("bk_001").update({
      utrReference: "998877665544",
      paymentMethod: "PAYTM",
      paymentStatus: "SUBMITTED",
      updatedAt: pastDate(1000),
    })
  );

  // Customer cannot self-verify payment on update
  await assertFails(
    aliceDb.collection("bookings").doc("bk_001").update({
      paymentStatus: "VERIFIED",
      bookingStatus: "ACTIVE",
      updatedAt: pastDate(500),
    })
  );

  // Owner Admin can list all bookings, verify payment, activate, and complete
  await assertSucceeds(ownerDb.collection("bookings").get());
  await assertSucceeds(
    ownerDb.collection("bookings").doc("bk_001").update({
      paymentStatus: "VERIFIED",
      bookingStatus: "ACTIVE",
      sessionEndEpochMs: Date.now() + 3600000,
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    ownerDb.collection("bookings").doc("bk_001").update({
      bookingStatus: "COMPLETED",
      sessionEndEpochMs: 0,
      updatedAt: pastDate(200),
    })
  );

  // Terminal state lock: customer cannot mutate completed booking back to PENDING
  await assertFails(
    aliceDb.collection("bookings").doc("bk_001").update({
      utrReference: "111111111111",
      paymentMethod: "GPAY",
      paymentStatus: "SUBMITTED",
      updatedAt: pastDate(100),
    })
  );

  // Customer CAN acknowledge Google Maps review prompt on own completed booking
  await assertSucceeds(
    aliceDb.collection("bookings").doc("bk_001").update({
      reviewPrompted: true,
      updatedAt: pastDate(100),
    })
  );
});

// 5. Activity Logs (Admin-only Tekken 3 Coin & Board Game Logger)
test("Only admin can log and read walk-in arcade and board game revenue logs", async () => {
  const ownerDb = testEnv
    .authenticatedContext(OWNER_UID, {
      email: OWNER_EMAIL,
      email_verified: true,
    })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "alice@gmail.com",
      email_verified: true,
    })
    .firestore();

  await assertSucceeds(
    ownerDb.collection("activity_logs").doc("log_1").set(validActivityLog())
  );
  await assertSucceeds(ownerDb.collection("activity_logs").get());

  // Append-only: updates rejected even for admin
  await assertFails(
    ownerDb.collection("activity_logs").doc("log_1").update({
      amountInr: 999,
    })
  );

  // Customer cannot read or create activity logs
  await assertFails(aliceDb.collection("activity_logs").get());
  await assertFails(
    aliceDb
      .collection("activity_logs")
      .doc("log_2")
      .set(validActivityLog(ALICE_UID))
  );
});

// 6. User Profile PII Isolation & Anti-Privilege-Escalation
test("User profile is private and blocks self-assigned role or admin fields", async () => {
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "alice@gmail.com",
      email_verified: true,
    })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, {
      email: "bob@gmail.com",
      email_verified: true,
    })
    .firestore();

  const created = pastDate(10000);
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Gamer",
      email: "alice@gmail.com",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Block self-assigned role escalation on create
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      email: "bob@gmail.com",
      role: "admin",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Block cross-user PII read
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  // Block non-owner from writing to /admins
  await assertFails(
    aliceDb.collection("admins").doc(ALICE_UID).set({
      email: "alice@gmail.com",
      label: "Self Admin",
      createdAt: created,
    })
  );
});
