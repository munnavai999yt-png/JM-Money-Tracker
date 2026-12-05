const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_jm_123";
const BOB_UID = "bob_jm_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validLoanPayload(uid, overrides = {}) {
  const now = Date.now();
  const sentAt = now - 10000;
  const dueAt = sentAt + 180 * 24 * 60 * 60 * 1000;
  return {
    userId: uid,
    receiptNumber: "JM-2026-10001",
    recipientName: "Rahim Uddin",
    recipientPhone: "01712345678",
    sentAmount: 15000.0,
    expectedReceiveAmount: 15000.0,
    receivedAmount: 0.0,
    paymentMethod: "BKASH",
    transactionRef: "TRX982341A",
    note: "6 months personal loan",
    sentAtMillis: sentAt,
    durationMonths: 6,
    durationDays: 0,
    dueAtMillis: dueAt,
    status: "ACTIVE",
    receivedAtMillis: 0,
    createdAt: new Date(now - 2000),
    updatedAt: new Date(now - 2000),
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

test("Unauthenticated user cannot read or write loans", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("loans").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("loans")
      .doc("loan_1")
      .set(validLoanPayload(ALICE_UID))
  );
});

test("Owner can create, list, edit active, confirm received, reopen, and delete loan", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const loanRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("loans")
    .doc("loan_1");

  await assertSucceeds(loanRef.set(validLoanPayload(ALICE_UID)));

  // List collection succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("loans").get()
  );

  // Edit active loan succeeds
  await assertSucceeds(
    loanRef.update({
      recipientName: "Karim Rahman",
      expectedReceiveAmount: 16000.0,
      paymentMethod: "NAGAD",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Confirm received succeeds
  await assertSucceeds(
    loanRef.update({
      status: "RECEIVED",
      receivedAmount: 16000.0,
      receivedAtMillis: Date.now() - 500,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Editing recipientName while RECEIVED is blocked (action gate)
  await assertFails(
    loanRef.update({
      recipientName: "Tampered Name",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Reopen received loan succeeds
  await assertSucceeds(
    loanRef.update({
      status: "ACTIVE",
      receivedAmount: 0.0,
      receivedAtMillis: 0,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Delete succeeds
  await assertSucceeds(loanRef.delete());
});

test("Cross-user isolation: Bob cannot read, create, update, or delete Alice's loan", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .collection("loans")
      .doc("loan_alice")
      .set(validLoanPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceLoans = bobDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("loans");

  await assertFails(aliceLoans.get());
  await assertFails(aliceLoans.doc("loan_alice").get());
  await assertFails(
    aliceLoans.doc("loan_alice").update({
      status: "RECEIVED",
      receivedAmount: 15000,
      receivedAtMillis: Date.now(),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceLoans.doc("loan_bob_inject").set(validLoanPayload(BOB_UID)));
  await assertFails(aliceLoans.doc("loan_alice").delete());
});

test("Schema & Red-Team hardening: rejects ghost fields, invalid amounts, future timestamps, immutable edits, and @DocumentId id", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const loans = aliceDb.collection("users").doc(ALICE_UID).collection("loans");

  // Ghost field rejected
  await assertFails(
    loans.doc("ghost_1").set(validLoanPayload(ALICE_UID, { isAdmin: true }))
  );

  // @DocumentId `id` field in body rejected
  await assertFails(
    loans.doc("with_id").set(validLoanPayload(ALICE_UID, { id: "with_id" }))
  );

  // Negative/zero sentAmount rejected
  await assertFails(
    loans.doc("bad_amt").set(validLoanPayload(ALICE_UID, { sentAmount: 0 }))
  );

  // Invalid payment method rejected
  await assertFails(
    loans
      .doc("bad_method")
      .set(validLoanPayload(ALICE_UID, { paymentMethod: "CRYPTO" }))
  );

  // Future timestamp rejected
  await assertFails(
    loans
      .doc("future_ts")
      .set(
        validLoanPayload(ALICE_UID, {
          createdAt: new Date(Date.now() + 60000),
        })
      )
  );

  // Immutable receiptNumber / createdAt / userId update rejected
  await assertSucceeds(loans.doc("immut_1").set(validLoanPayload(ALICE_UID)));
  await assertFails(
    loans.doc("immut_1").update({
      receiptNumber: "JM-HACKED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    loans.doc("immut_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
