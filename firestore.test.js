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
const ADMIN_EMAIL = "samimhassan963@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowPast(offsetMs = 5000) {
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

test("Unauthenticated users cannot read or write protected collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("app_config").doc("main").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("ad_campaigns").where("status", "==", "ACTIVE").get());
  await assertFails(unauthDb.collection("jobs").where("status", "==", "ACTIVE").get());
  await assertFails(unauthDb.collection("withdraw_requests").get());
});

test("User profile creation blocks self-assigned admin or fake starting balance", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();
  const ts = nowPast();

  // Valid new user profile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@test.com",
      coinBalance: 0,
      cashBalance: 0.0,
      totalEarnedCoins: 0,
      totalWithdrawn: 0.0,
      adsWatchedToday: 0,
      lastAdDate: "2026-12-22",
      role: "USER",
      banned: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob tries self-assigned ADMIN
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@test.com", email_verified: true }).firestore();
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      email: "bob@test.com",
      coinBalance: 0,
      cashBalance: 0.0,
      totalEarnedCoins: 0,
      totalWithdrawn: 0.0,
      adsWatchedToday: 0,
      lastAdDate: "2026-12-22",
      role: "ADMIN",
      banned: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice cannot read Bob's private profile
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());

  // Unverified spoofed admin email cannot write app_config
  const spoofDb = testEnv.authenticatedContext("spoof_1", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  await assertFails(
    spoofDb.collection("app_config").doc("main").set({
      adsterraRewardCoins: 50,
      monetagRewardCoins: 50,
      adDurationSeconds: 15,
      dailyAdLimit: 25,
      coinsPerUnit: 100,
      currencySymbol: "৳",
      minWithdrawAmount: 50,
      withdrawCommissionPercent: 10,
      minTopUpAmount: 20,
      costPerAdView: 0.5,
      jobPlatformFeePercent: 10,
      maintenanceMode: false,
      updatedAt: ts,
    })
  );
});

test("Verified admin can configure Adsterra/Monetag & withdraw commission", async () => {
  const adminDb = testEnv.authenticatedContext("admin_uid", { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const ts = nowPast();

  await assertSucceeds(
    adminDb.collection("app_config").doc("main").set({
      adsterraDirectUrl: "https://example.com/adsterra",
      adsterraBannerUrl: "https://example.com/banner",
      monetagSmartlinkUrl: "https://example.com/monetag",
      monetagZoneId: "123456",
      adsterraRewardCoins: 20,
      monetagRewardCoins: 25,
      adDurationSeconds: 15,
      dailyAdLimit: 30,
      coinsPerUnit: 100,
      currencySymbol: "৳",
      minWithdrawAmount: 50,
      withdrawCommissionPercent: 10,
      minTopUpAmount: 20,
      costPerAdView: 0.5,
      jobPlatformFeePercent: 10,
      noticeText: "Welcome!",
      maintenanceMode: false,
      updatedAt: ts,
    })
  );

  // Regular user can read app_config/main but cannot modify it
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();
  await assertSucceeds(aliceDb.collection("app_config").doc("main").get());
  await assertFails(
    aliceDb.collection("app_config").doc("main").update({ withdrawCommissionPercent: 0, updatedAt: ts })
  );
});

test("User ad campaigns, jobs, top-ups, and withdraw commission flows align with rules", async () => {
  const ts = nowPast();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@test.com",
      coinBalance: 200,
      cashBalance: 100.0,
      totalEarnedCoins: 200,
      totalWithdrawn: 0.0,
      adsWatchedToday: 0,
      lastAdDate: "2026-12-22",
      role: "USER",
      banned: false,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@test.com", email_verified: true }).firestore();

  // Alice creates an ad campaign
  await assertSucceeds(
    aliceDb.collection("ad_campaigns").doc("ad_1").set({
      ownerId: ALICE_UID,
      ownerName: "Alice",
      title: "Visit My Site",
      description: "Check out our helpful Android blog",
      targetUrl: "https://example.com/blog",
      networkTag: "USER_AD",
      rewardCoins: 10,
      durationSeconds: 15,
      totalViews: 10,
      completedViews: 0,
      costPerView: 0.5,
      status: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered query matches rule
  await assertSucceeds(bobDb.collection("ad_campaigns").where("status", "==", "ACTIVE").get());
  // Unfiltered query rejected
  await assertFails(bobDb.collection("ad_campaigns").get());

  // Bob completes 1 ad view
  await assertSucceeds(
    bobDb.collection("ad_campaigns").doc("ad_1").update({
      completedViews: 1,
      status: "ACTIVE",
      updatedAt: nowPast(1000),
    })
  );

  // Alice requests withdrawal with commission
  await assertSucceeds(
    aliceDb.collection("withdraw_requests").doc("w_1").set({
      userId: ALICE_UID,
      userName: "Alice",
      methodId: "m_1",
      methodName: "bKash",
      accountNumber: "01700000000",
      grossAmount: 50,
      commissionPercent: 10,
      commissionAmount: 5,
      netAmount: 45,
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice cannot approve her own withdrawal
  await assertFails(
    aliceDb.collection("withdraw_requests").doc("w_1").update({
      status: "APPROVED",
      updatedAt: nowPast(1000),
    })
  );

  // Admin can approve withdrawal
  const adminDb = testEnv.authenticatedContext("admin_uid", { email: ADMIN_EMAIL, email_verified: true }).firestore();
  await assertSucceeds(
    adminDb.collection("withdraw_requests").doc("w_1").update({
      status: "APPROVED",
      adminNote: "Paid",
      updatedAt: nowPast(1000),
    })
  );

  // Alice can read her own transactions subcollection; Bob cannot
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("transactions").get());

  // Alice can update her own name and phone number; invalid phone string is rejected
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Rahman",
      phoneNumber: "01712345678",
      updatedAt: nowPast(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      phoneNumber: "abc",
      updatedAt: nowPast(400),
    })
  );
});
