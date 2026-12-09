const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_EMAIL = "malik.iismat87@gmail.com";
const SECOND_ADMIN_EMAIL = "rayanitawfiq@gmail.com";
const ADMIN_UID = "admin_uid_001";
const SECOND_ADMIN_UID = "admin_uid_002";
const ALICE_UID = "donor_alice_001";
const BOB_UID = "donor_bob_002";

const VALID_BASE64 = "A".repeat(250);

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext(email = ADMIN_EMAIL, uid = ADMIN_UID) {
  return testEnv.authenticatedContext(uid, {
    email,
    email_verified: true,
  });
}

function unverifiedAdminContext(email = ADMIN_EMAIL) {
  return testEnv.authenticatedContext("spoof_uid", {
    email,
    email_verified: false,
  });
}

function donorContext(uid, email = "donor@example.com") {
  return testEnv.authenticatedContext(uid, {
    email,
    email_verified: true,
  });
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

test("Unauthenticated users can get zakat_fund/summary only, and cannot list/write zakat_fund or read/write zakat_submissions", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("zakat_fund").doc("summary").set({
      totalAmountIqd: 120000,
      approvedCount: 3,
      ramadanNote: "Distributed in Ramadan",
      updatedAt: new Date(Date.now() - 5000),
      updatedByUid: ADMIN_UID,
    });
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(unauthDb.collection("zakat_fund").doc("summary").get());
  await assertFails(unauthDb.collection("zakat_fund").get());
  await assertFails(
    unauthDb.collection("zakat_fund").doc("summary").update({
      totalAmountIqd: 999999,
    })
  );
  await assertFails(unauthDb.collection("zakat_submissions").get());
  await assertFails(
    unauthDb.collection("zakat_submissions").doc("sub_1").set({
      userId: ALICE_UID,
      donorName: "Alice",
      amountIqd: 25000,
      screenshotBase64: VALID_BASE64,
      status: "PENDING",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Donor can submit valid PENDING receipt, read own receipts, and delete own PENDING receipt", async () => {
  const aliceDb = donorContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Valid create (matches Kotlin toCreateMap() without @DocumentId "id")
  await assertSucceeds(
    aliceDb.collection("zakat_submissions").doc("sub_alice_1").set({
      userId: ALICE_UID,
      donorName: "Ahmed",
      amountIqd: 50000,
      note: "Ramadan Zakat",
      screenshotBase64: VALID_BASE64,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered list query matching Kotlin repository succeeds
  await assertSucceeds(
    aliceDb.collection("zakat_submissions").where("userId", "==", ALICE_UID).get()
  );

  // Unfiltered list query by donor fails (rules are not filters)
  await assertFails(aliceDb.collection("zakat_submissions").get());

  // Donor can delete own PENDING receipt
  await assertSucceeds(
    aliceDb.collection("zakat_submissions").doc("sub_alice_1").delete()
  );
});

test("Security bounds: reject status spoofing, @DocumentId id injection, ghost fields, future timestamps, oversized payload", async () => {
  const aliceDb = donorContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Self-approve rejected
  await assertFails(
    aliceDb.collection("zakat_submissions").doc("sub_spoof").set({
      userId: ALICE_UID,
      donorName: "Ahmed",
      amountIqd: 50000,
      screenshotBase64: VALID_BASE64,
      status: "APPROVED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Redundant @DocumentId 'id' field rejected
  await assertFails(
    aliceDb.collection("zakat_submissions").doc("sub_id_field").set({
      id: "sub_id_field",
      userId: ALICE_UID,
      donorName: "Ahmed",
      amountIqd: 50000,
      screenshotBase64: VALID_BASE64,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Shadow/ghost field rejected
  await assertFails(
    aliceDb.collection("zakat_submissions").doc("sub_ghost").set({
      userId: ALICE_UID,
      donorName: "Ahmed",
      amountIqd: 50000,
      screenshotBase64: VALID_BASE64,
      status: "PENDING",
      isVerified: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user userId spoofing rejected
  await assertFails(
    aliceDb.collection("zakat_submissions").doc("sub_other_uid").set({
      userId: BOB_UID,
      donorName: "Bob",
      amountIqd: 50000,
      screenshotBase64: VALID_BASE64,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("zakat_submissions").doc("sub_future").set({
      userId: ALICE_UID,
      donorName: "Ahmed",
      amountIqd: 50000,
      screenshotBase64: VALID_BASE64,
      status: "PENDING",
      createdAt: new Date(Date.now() + 120000),
      updatedAt: new Date(Date.now() + 120000),
    })
  );

  // Oversized screenshot rejected (> 600,000 chars)
  await assertFails(
    aliceDb.collection("zakat_submissions").doc("sub_big").set({
      userId: ALICE_UID,
      donorName: "Ahmed",
      amountIqd: 50000,
      screenshotBase64: "A".repeat(600050),
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Cross-user isolation: Bob cannot read, update, or delete Alice's submission", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("zakat_submissions").doc("alice_sub").set({
      userId: ALICE_UID,
      donorName: "Alice",
      amountIqd: 25000,
      screenshotBase64: VALID_BASE64,
      status: "PENDING",
      createdAt: new Date(Date.now() - 5000),
      updatedAt: new Date(Date.now() - 5000),
    });
  });

  const bobDb = donorContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("zakat_submissions").doc("alice_sub").get());
  await assertFails(
    bobDb.collection("zakat_submissions").doc("alice_sub").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("zakat_submissions").doc("alice_sub").delete());
});

test("Email spoofing test: unverified admin email cannot access admin operations or write zakat_fund", async () => {
  const spoofDb = unverifiedAdminContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(
    spoofDb.collection("zakat_fund").doc("summary").set({
      totalAmountIqd: 120000,
      approvedCount: 1,
      updatedAt: now,
      updatedByUid: "spoof_uid",
    })
  );
  await assertFails(spoofDb.collection("zakat_submissions").get());
});

test("Non-admin signed-in user can read summary but cannot modify zakat_fund or review submissions", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("zakat_fund").doc("summary").set({
      totalAmountIqd: 120000,
      approvedCount: 3,
      ramadanNote: "Distributes in Ramadan",
      updatedAt: new Date(Date.now() - 5000),
      updatedByUid: ADMIN_UID,
    });
    await context.firestore().collection("zakat_submissions").doc("sub_1").set({
      userId: ALICE_UID,
      donorName: "Alice",
      amountIqd: 25000,
      screenshotBase64: VALID_BASE64,
      status: "PENDING",
      createdAt: new Date(Date.now() - 5000),
      updatedAt: new Date(Date.now() - 5000),
    });
  });

  const bobDb = donorContext(BOB_UID).firestore();
  await assertSucceeds(bobDb.collection("zakat_fund").doc("summary").get());
  await assertFails(
    bobDb.collection("zakat_fund").doc("summary").update({
      totalAmountIqd: 999999,
      updatedByUid: BOB_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("zakat_submissions").doc("sub_1").update({
      status: "APPROVED",
      reviewedByUid: BOB_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Verified admin can manage zakat_fund summary, list all submissions, approve, and reject", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = donorContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("zakat_submissions").doc("sub_for_admin").set({
      userId: ALICE_UID,
      donorName: "Alice",
      amountIqd: 120000,
      screenshotBase64: VALID_BASE64,
      status: "PENDING",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Admin creates/sets summary
  await assertSucceeds(
    adminDb.collection("zakat_fund").doc("summary").set({
      totalAmountIqd: 120000,
      approvedCount: 1,
      ramadanNote: "Will be distributed to needy families in Ramadan",
      updatedAt: new Date(Date.now() - 2000),
      updatedByUid: ADMIN_UID,
    })
  );

  // Admin can list all submissions
  await assertSucceeds(adminDb.collection("zakat_submissions").get());

  // Admin approves submission while preserving immutable userId & createdAt
  await assertSucceeds(
    adminDb.collection("zakat_submissions").doc("sub_for_admin").update({
      status: "APPROVED",
      reviewedByUid: ADMIN_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Donor can no longer delete an APPROVED submission
  await assertFails(
    aliceDb.collection("zakat_submissions").doc("sub_for_admin").delete()
  );

  // Admin cannot tamper with immutable createdAt
  await assertFails(
    adminDb.collection("zakat_submissions").doc("sub_for_admin").update({
      createdAt: new Date(Date.now() - 500),
      status: "REJECTED",
      reviewedByUid: ADMIN_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Second verified admin (rayanitawfiq@gmail.com) can manage zakat_fund and review submissions while unverified is blocked", async () => {
  const secondAdminDb = adminContext(SECOND_ADMIN_EMAIL, SECOND_ADMIN_UID).firestore();
  const spoofSecondAdminDb = unverifiedAdminContext(SECOND_ADMIN_EMAIL).firestore();
  const aliceDb = donorContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("zakat_submissions").doc("sub_for_admin2").set({
      userId: ALICE_UID,
      donorName: "Alice",
      amountIqd: 75000,
      screenshotBase64: VALID_BASE64,
      status: "PENDING",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Unverified second admin email is denied
  await assertFails(spoofSecondAdminDb.collection("zakat_submissions").get());

  // Verified second admin can update zakat_fund, list submissions, and approve
  await assertSucceeds(
    secondAdminDb.collection("zakat_fund").doc("summary").set({
      totalAmountIqd: 195000,
      approvedCount: 2,
      ramadanNote: "Ramadan Distribution",
      updatedAt: new Date(Date.now() - 1000),
      updatedByUid: SECOND_ADMIN_UID,
    })
  );
  await assertSucceeds(secondAdminDb.collection("zakat_submissions").get());
  await assertSucceeds(
    secondAdminDb.collection("zakat_submissions").doc("sub_for_admin2").update({
      status: "APPROVED",
      reviewedByUid: SECOND_ADMIN_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
