const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_uid_001";
const BOB = "bob_uid_002";
const ADMIN = "admin_uid_999";
const ADMIN_EMAIL = "ayyappaswamy0028@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const past = (ms = 5000) => new Date(Date.now() - ms);
const future = (ms = 60000) => new Date(Date.now() + ms);

function aliceProfilePayload(overrides = {}) {
  return {
    userId: ALICE,
    displayName: "Alice Sharma",
    email: "alice@example.com",
    referralCode: "ALICE50",
    availableBalance: 0,
    pendingBalance: 0,
    totalEarnings: 0,
    referralBonus: 0,
    videosWatched: 0,
    kycStatus: "NOT_SUBMITTED",
    role: "USER",
    blocked: false,
    createdAt: past(10000),
    updatedAt: past(5000),
    ...overrides,
  };
}

function sampleVideoPayload(overrides = {}) {
  return {
    title: "5 Smartphone Camera Tricks",
    description: "Shoot cinematic reels on any phone in 30 seconds.",
    creatorName: "Arjun Rao",
    creatorHandle: "arjun_tech",
    category: "Tech",
    assetKey: "reel_tech",
    durationSeconds: 15,
    rewardAmount: 10,
    baseLikes: 1240,
    baseShares: 310,
    active: true,
    createdBy: ADMIN,
    createdAt: past(20000),
    updatedAt: past(10000),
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function adminDb() {
  return testEnv.authenticatedContext(ADMIN, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
}

function spoofAdminDb() {
  return testEnv.authenticatedContext("spoof_001", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
}

test("Unauthenticated users are denied across all collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("videos").get());
  await assertFails(db.collection("users").doc(ALICE).get());
  await assertFails(db.collection("users").doc(ALICE).set(aliceProfilePayload()));
  await assertFails(db.collection("appConfig").doc("rewards").get());
  await assertFails(db.collection("withdrawals").where("userId", "==", ALICE).get());
});

test("User profile registration, safe edits, and strict balance/role protection", async () => {
  const alice = testEnv.authenticatedContext(ALICE).firestore();
  const bob = testEnv.authenticatedContext(BOB).firestore();

  // Valid zero-balance USER registration
  await assertSucceeds(alice.collection("users").doc(ALICE).set(aliceProfilePayload()));

  // Forged starting balance must fail
  await assertFails(bob.collection("users").doc(BOB).set(aliceProfilePayload({
    userId: BOB,
    availableBalance: 500,
    referralCode: "BOB500",
  })));

  // Self-assigned ADMIN role must fail
  await assertFails(bob.collection("users").doc(BOB).set(aliceProfilePayload({
    userId: BOB,
    role: "ADMIN",
    referralCode: "BOBADM",
  })));

  // Owner can edit safe profile fields
  await assertSucceeds(alice.collection("users").doc(ALICE).update({
    displayName: "Alice S.",
    upiId: "alice@okaxis",
    updatedAt: past(1000),
  }));

  // Owner CANNOT edit wallet balance, kycStatus, role, or blocked
  await assertFails(alice.collection("users").doc(ALICE).update({
    availableBalance: 9999,
    updatedAt: past(500),
  }));
  await assertFails(alice.collection("users").doc(ALICE).update({
    kycStatus: "VERIFIED",
    updatedAt: past(500),
  }));
  await assertFails(alice.collection("users").doc(ALICE).update({
    role: "ADMIN",
    updatedAt: past(500),
  }));

  // Owner CANNOT read another user's profile or list all users
  await assertFails(bob.collection("users").doc(ALICE).get());
  await assertFails(alice.collection("users").get());

  // Unverified email spoof CANNOT act as admin
  await assertFails(spoofAdminDb().collection("users").get());

  // Verified admin CAN list users and update wallet balances
  await assertSucceeds(adminDb().collection("users").get());
  await assertSucceeds(adminDb().collection("users").doc(ALICE).update({
    availableBalance: 10,
    totalEarnings: 10,
    videosWatched: 1,
    updatedAt: past(500),
  }));
});

test("Future timestamp and extra @DocumentId field rejected", async () => {
  const alice = testEnv.authenticatedContext(ALICE).firestore();
  await assertFails(alice.collection("users").doc(ALICE).set(aliceProfilePayload({
    createdAt: future(),
  })));
  await assertFails(alice.collection("users").doc(ALICE).set(aliceProfilePayload({
    id: ALICE,
  })));
});

test("Videos catalog, likes, follows, and anti-duplicate watchClaims", async () => {
  const adm = adminDb();
  const alice = testEnv.authenticatedContext(ALICE).firestore();
  const bob = testEnv.authenticatedContext(BOB).firestore();

  // Normal user cannot create video
  await assertFails(alice.collection("videos").doc("vid_1").set(sampleVideoPayload()));
  // Admin can create video
  await assertSucceeds(adm.collection("videos").doc("vid_1").set(sampleVideoPayload()));
  // Signed-in users can list videos
  await assertSucceeds(alice.collection("videos").get());

  // Likes
  await assertSucceeds(
    alice.collection("videos").doc("vid_1").collection("likes").doc(ALICE).set({
      userId: ALICE,
      videoId: "vid_1",
      createdAt: past(2000),
    })
  );
  await assertFails(
    alice.collection("videos").doc("vid_1").collection("likes").doc(BOB).set({
      userId: BOB,
      videoId: "vid_1",
      createdAt: past(2000),
    })
  );
  await assertSucceeds(alice.collection("videos").doc("vid_1").collection("likes").doc(ALICE).delete());

  // Follows
  await assertSucceeds(
    alice.collection("follows").doc(`${ALICE}_arjun_tech`).set({
      followerId: ALICE,
      creatorHandle: "arjun_tech",
      creatorName: "Arjun Rao",
      createdAt: past(2000),
    })
  );
  await assertSucceeds(alice.collection("follows").where("followerId", "==", ALICE).get());
  await assertFails(alice.collection("follows").get());

  // Valid watchClaim (deterministic ID, >=95%, elapsed >= required, PENDING_VERIFICATION)
  await assertSucceeds(
    alice.collection("watchClaims").doc(`${ALICE}_vid_1`).set({
      userId: ALICE,
      videoId: "vid_1",
      videoTitle: "5 Smartphone Camera Tricks",
      watchedPercent: 100,
      elapsedSeconds: 15,
      requiredSeconds: 15,
      rewardAmount: 10,
      status: "PENDING_VERIFICATION",
      deviceFingerprint: "android_dev_abc123",
      createdAt: past(1000),
      updatedAt: past(1000),
    })
  );

  // Self-crediting status VERIFIED rejected
  await assertFails(
    bob.collection("watchClaims").doc(`${BOB}_vid_1`).set({
      userId: BOB,
      videoId: "vid_1",
      videoTitle: "5 Smartphone Camera Tricks",
      watchedPercent: 100,
      elapsedSeconds: 15,
      requiredSeconds: 15,
      rewardAmount: 10,
      status: "VERIFIED",
      deviceFingerprint: "android_dev_bob123",
      createdAt: past(1000),
      updatedAt: past(1000),
    })
  );

  // Incomplete watch (<95%) rejected
  await assertFails(
    bob.collection("watchClaims").doc(`${BOB}_vid_1`).set({
      userId: BOB,
      videoId: "vid_1",
      videoTitle: "5 Smartphone Camera Tricks",
      watchedPercent: 70,
      elapsedSeconds: 10,
      requiredSeconds: 15,
      rewardAmount: 10,
      status: "PENDING_VERIFICATION",
      deviceFingerprint: "android_dev_bob123",
      createdAt: past(1000),
      updatedAt: past(1000),
    })
  );

  // User cannot approve own claim or read Bob's claims
  await assertFails(
    alice.collection("watchClaims").doc(`${ALICE}_vid_1`).update({
      status: "VERIFIED",
      updatedAt: past(500),
    })
  );
  await assertFails(bob.collection("watchClaims").doc(`${ALICE}_vid_1`).get());
  await assertSucceeds(alice.collection("watchClaims").where("userId", "==", ALICE).get());
  await assertFails(alice.collection("watchClaims").get());

  // Admin can verify claim
  await assertSucceeds(
    adm.collection("watchClaims").doc(`${ALICE}_vid_1`).update({
      status: "VERIFIED",
      reviewNote: "Verified watch duration",
      updatedAt: past(500),
    })
  );
});

test("Referrals enforce 1-per-user doc ID and block self-referral", async () => {
  const alice = testEnv.authenticatedContext(ALICE).firestore();
  const adm = adminDb();

  await assertFails(
    alice.collection("referrals").doc(ALICE).set({
      referredUserId: ALICE,
      referredName: "Alice",
      referrerCode: "ALICE50",
      referrerUid: ALICE,
      bonusAmount: 50,
      status: "PENDING_REVIEW",
      createdAt: past(2000),
      updatedAt: past(2000),
    })
  );

  await assertSucceeds(
    alice.collection("referrals").doc(ALICE).set({
      referredUserId: ALICE,
      referredName: "Alice",
      referrerCode: "BOB50",
      bonusAmount: 50,
      status: "PENDING_REVIEW",
      createdAt: past(2000),
      updatedAt: past(2000),
    })
  );

  await assertSucceeds(
    adm.collection("referrals").doc(ALICE).update({
      referrerUid: BOB,
      status: "VERIFIED",
      reviewNote: "Unique device & account verified",
      updatedAt: past(1000),
    })
  );
});

test("Withdrawals strictly enforce 10% fee math and SIMULATED_DEMO mode", async () => {
  const alice = testEnv.authenticatedContext(ALICE).firestore();
  const adm = adminDb();

  // Valid withdrawal request with 10% fee (₹200 -> ₹20 fee -> ₹180 net)
  await assertSucceeds(
    alice.collection("withdrawals").doc("wd_1").set({
      userId: ALICE,
      method: "UPI",
      maskedDestination: "al***@okaxis",
      accountHolderName: "Alice Sharma",
      grossAmount: 200,
      feePercent: 10,
      feeAmount: 20,
      netAmount: 180,
      status: "PENDING_REVIEW",
      providerStatus: "AWAITING_PROVIDER_CONFIRMATION",
      payoutMode: "SIMULATED_DEMO",
      createdAt: past(2000),
      updatedAt: past(2000),
    })
  );

  // Tampered fee (0% fee) must FAIL
  await assertFails(
    alice.collection("withdrawals").doc("wd_2").set({
      userId: ALICE,
      method: "UPI",
      maskedDestination: "al***@okaxis",
      accountHolderName: "Alice Sharma",
      grossAmount: 200,
      feePercent: 10,
      feeAmount: 0,
      netAmount: 200,
      status: "PENDING_REVIEW",
      providerStatus: "AWAITING_PROVIDER_CONFIRMATION",
      payoutMode: "SIMULATED_DEMO",
      createdAt: past(2000),
      updatedAt: past(2000),
    })
  );

  // Trying to self-mark completed or claim real provider mode must FAIL
  await assertFails(
    alice.collection("withdrawals").doc("wd_3").set({
      userId: ALICE,
      method: "UPI",
      maskedDestination: "al***@okaxis",
      accountHolderName: "Alice Sharma",
      grossAmount: 200,
      feePercent: 10,
      feeAmount: 20,
      netAmount: 180,
      status: "SIMULATED_PAYOUT_COMPLETED",
      providerStatus: "DEMO_SIMULATED",
      payoutMode: "SIMULATED_DEMO",
      createdAt: past(2000),
      updatedAt: past(2000),
    })
  );

  await assertSucceeds(alice.collection("withdrawals").where("userId", "==", ALICE).get());
  await assertSucceeds(
    adm.collection("withdrawals").doc("wd_1").update({
      status: "SIMULATED_PAYOUT_COMPLETED",
      providerStatus: "DEMO_SIMULATED",
      reviewNote: "Simulated payout processed in demo mode",
      updatedAt: past(500),
    })
  );
});

test("Transactions are immutable and admin-created only; KYC & support isolated", async () => {
  const alice = testEnv.authenticatedContext(ALICE).firestore();
  const bob = testEnv.authenticatedContext(BOB).firestore();
  const adm = adminDb();

  await assertFails(
    alice.collection("transactions").doc("tx_1").set({
      userId: ALICE,
      type: "VIDEO_REWARD",
      title: "Fake reward",
      subtitle: "Injected",
      amount: 1000,
      creditFlag: true,
      referenceId: "ref_1",
      status: "VERIFIED",
      createdAt: past(1000),
    })
  );

  await assertSucceeds(
    adm.collection("transactions").doc("tx_1").set({
      userId: ALICE,
      type: "VIDEO_REWARD",
      title: "Verified Watch Reward",
      subtitle: "5 Smartphone Camera Tricks",
      amount: 10,
      creditFlag: true,
      referenceId: `${ALICE}_vid_1`,
      status: "VERIFIED",
      createdAt: past(1000),
    })
  );

  await assertSucceeds(alice.collection("transactions").where("userId", "==", ALICE).get());
  await assertFails(bob.collection("transactions").doc("tx_1").get());
  await assertFails(adm.collection("transactions").doc("tx_1").delete());

  // KYC
  await assertSucceeds(
    alice.collection("kycSubmissions").doc(ALICE).set({
      userId: ALICE,
      legalName: "Alice Sharma",
      documentType: "PAN",
      maskedIdLast4: "4821",
      status: "PENDING_VERIFICATION",
      createdAt: past(2000),
      updatedAt: past(2000),
    })
  );
  await assertFails(bob.collection("kycSubmissions").doc(ALICE).get());
  await assertFails(alice.collection("kycSubmissions").get());
  await assertSucceeds(adm.collection("kycSubmissions").get());

  // Support ticket
  await assertSucceeds(
    alice.collection("supportTickets").doc("tkt_1").set({
      userId: ALICE,
      userEmail: "alice@example.com",
      subject: "Question about KYC",
      message: "How long does KYC verification take in demo mode?",
      status: "OPEN",
      createdAt: past(2000),
      updatedAt: past(2000),
    })
  );
  await assertFails(bob.collection("supportTickets").doc("tkt_1").get());
});
