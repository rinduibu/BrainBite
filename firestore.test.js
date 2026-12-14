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

function validReviewerPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    userId: uid,
    lessonTitle: "Cell Structure and Organelles",
    subject: "General Biology",
    sourceNotes: "The cell is the basic structural unit of all living organisms.",
    languageCode: "en",
    difficultyCode: "medium",
    summary: "Cells are divided into prokaryotic and eukaryotic types.",
    simplifiedExplanation: "Think of a cell like a busy city with power plants.",
    keyConcepts: [{ term: "Mitochondria", definition: "Produces ATP energy." }],
    flashcards: [{ cardId: 1, question: "What produces ATP?", answer: "Mitochondria", status: "UNSEEN" }],
    quizQuestions: [
      {
        question: "Which organelle produces ATP?",
        options: ["Mitochondria", "Ribosome", "Nucleus", "Cell wall"],
        correctAnswerIndex: 0,
        explanation: "Mitochondria generate ATP.",
      },
    ],
    demoContent: false,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validQuizAttemptPayload(uid, reviewerId = "rev_1", overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    reviewerId,
    reviewerTitle: "Cell Structure and Organelles",
    subject: "General Biology",
    score: 4,
    totalQuestions: 5,
    percentage: 80,
    attemptedAt: now,
    createdAt: now,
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

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("reviewers").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("reviewers").doc("rev_1").set(
      validReviewerPayload(ALICE_UID)
    )
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("quizAttempts").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("quizAttempts").doc("att_1").set(
      validQuizAttemptPayload(ALICE_UID)
    )
  );
});

test("Authenticated owner: valid Reviewer create, ordered list, partial updates, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const revRef = aliceDb.collection("users").doc(ALICE_UID).collection("reviewers").doc("rev_1");

  await assertSucceeds(
    revRef.set(validReviewerPayload(ALICE_UID, { missingInfoNote: "Diagram omitted from raw text." }))
  );

  await assertSucceeds(revRef.get());

  // Mirror Kotlin query: users/{uid}/reviewers ordered by createdAt DESC
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reviewers")
      .orderBy("createdAt", "desc")
      .get()
  );

  // Partial update: flashcards mastery / +5 cards
  await assertSucceeds(
    revRef.update({
      flashcards: [
        { cardId: 1, question: "What produces ATP?", answer: "Mitochondria", status: "KNOW_IT" },
      ],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Partial update: latestQuizScore & latestQuizTotal
  await assertSucceeds(
    revRef.update({
      latestQuizScore: 4,
      latestQuizTotal: 5,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(revRef.delete());
});

test("Reviewer security bounds: reject ghost fields, @DocumentId id, future timestamps, invalid enums, and immutable tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const revCol = aliceDb.collection("users").doc(ALICE_UID).collection("reviewers");

  // Reject unexpected @DocumentId 'id' or ghost field
  await assertFails(revCol.doc("rev_bad_id").set(validReviewerPayload(ALICE_UID, { id: "rev_bad_id" })));
  await assertFails(revCol.doc("rev_ghost").set(validReviewerPayload(ALICE_UID, { isAdmin: true })));

  // Reject future timestamp
  await assertFails(
    revCol.doc("rev_future").set(
      validReviewerPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) })
    )
  );

  // Reject invalid languageCode enum
  await assertFails(
    revCol.doc("rev_lang").set(validReviewerPayload(ALICE_UID, { languageCode: "es" }))
  );

  // Reject spoofed userId
  await assertFails(
    revCol.doc("rev_spoof").set(validReviewerPayload(BOB_UID))
  );

  // Reject oversized title (>200 chars)
  await assertFails(
    revCol.doc("rev_big").set(validReviewerPayload(ALICE_UID, { lessonTitle: "A".repeat(201) }))
  );

  // Create valid doc then test immutable & non-allowlisted update failures
  const revRef = revCol.doc("rev_valid");
  await assertSucceeds(revRef.set(validReviewerPayload(ALICE_UID)));

  await assertFails(
    revRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    revRef.update({
      lessonTitle: "Renamed Outside Allowlist",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Authenticated owner: valid QuizAttempt create, ordered list, filtered delete query, immutable update block, and delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const attCol = aliceDb.collection("users").doc(ALICE_UID).collection("quizAttempts");
  const attRef = attCol.doc("att_1");

  await assertSucceeds(attRef.set(validQuizAttemptPayload(ALICE_UID, "rev_1")));

  // Mirror Kotlin queries: ordered list and deleteReviewer cascade query
  await assertSucceeds(attCol.orderBy("attemptedAt", "desc").get());
  await assertSucceeds(attCol.where("reviewerId", "==", "rev_1").get());

  // Quiz attempts are immutable
  await assertFails(attRef.update({ score: 5 }));

  // Score cannot exceed totalQuestions
  await assertFails(
    attCol.doc("att_bad").set(validQuizAttemptPayload(ALICE_UID, "rev_1", { score: 10, totalQuestions: 5 }))
  );

  await assertSucceeds(attRef.delete());
});

test("Cross-user isolation: Alice cannot read, list, create, update, or delete Bob's data", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const bobDb = context.firestore();
    await bobDb.collection("users").doc(BOB_UID).collection("reviewers").doc("bob_rev").set(
      validReviewerPayload(BOB_UID)
    );
    await bobDb.collection("users").doc(BOB_UID).collection("quizAttempts").doc("bob_att").set(
      validQuizAttemptPayload(BOB_UID, "bob_rev")
    );
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("reviewers").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("reviewers").doc("bob_rev").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("reviewers").doc("bob_rev").update({
      latestQuizScore: 5,
      latestQuizTotal: 5,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("reviewers").doc("bob_rev").delete());

  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("quizAttempts").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("quizAttempts").doc("alice_att").set(
      validQuizAttemptPayload(ALICE_UID, "bob_rev")
    )
  );
});
