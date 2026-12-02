const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const FACULTY_UID = "faculty_001";
const STUDENT_UID = "student_001";
const OTHER_STUDENT_UID = "student_002";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function ts(offsetMs = -2000) {
  return new Date(Date.now() + offsetMs);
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("courses").where("published", "==", true).get());
  await assertFails(unauth.collection("users").doc(STUDENT_UID).get());
  await assertFails(unauth.collection("exams").where("status", "==", "LIVE").get());
  await assertFails(unauth.collection("certificates").where("studentId", "==", STUDENT_UID).get());
});

test("User profile enforces role immutability and PII isolation", async () => {
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_STUDENT_UID).firestore();
  const now = ts();

  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_UID).set({
      userId: STUDENT_UID,
      fullName: "Aarav Sharma",
      email: "aarav@school.edu",
      role: "SCHOOL_STUDENT",
      institution: "Greenfield High",
      academicLevel: "Grade 10",
      department: "Science",
      facultyVerified: false,
      bio: "Curious learner",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Another user cannot read Aarav's PII profile
  await assertFails(otherDb.collection("users").doc(STUDENT_UID).get());

  // Student cannot escalate their own role to FACULTY
  await assertFails(
    studentDb.collection("users").doc(STUDENT_UID).update({
      role: "FACULTY",
      facultyVerified: true,
      updatedAt: ts(-500),
    })
  );

  // Student can update allowed profile fields
  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_UID).update({
      bio: "Interested in AI and Robotics",
      updatedAt: ts(-500),
    })
  );
});

test("Private AI documents, conversations, and notifications are strictly user-scoped", async () => {
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_STUDENT_UID).firestore();
  const now = ts();

  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_UID).collection("documents").doc("doc_1").set({
      userId: STUDENT_UID,
      title: "Physics Notes",
      fileName: "physics.txt",
      mimeType: "text/plain",
      textPreview: "Newton's second law states F = ma.",
      chunkCount: 1,
      chunks: ["Newton's second law states F = ma."],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(otherDb.collection("users").doc(STUDENT_UID).collection("documents").get());
  await assertFails(otherDb.collection("users").doc(STUDENT_UID).collection("documents").doc("doc_1").get());
  await assertSucceeds(studentDb.collection("users").doc(STUDENT_UID).collection("documents").get());
});

test("Verified faculty can create courses, units, lessons; students cannot create courses", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const now = ts(-10000);
    await db.collection("users").doc(FACULTY_UID).set({
      userId: FACULTY_UID,
      fullName: "Dr. Elena Vance",
      email: "elena@uni.edu",
      role: "FACULTY",
      institution: "Tech University",
      academicLevel: "Faculty",
      department: "Computer Science",
      facultyVerified: true,
      bio: "AI Professor",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(STUDENT_UID).set({
      userId: STUDENT_UID,
      fullName: "Aarav Sharma",
      email: "aarav@uni.edu",
      role: "UNIVERSITY_STUDENT",
      institution: "Tech University",
      academicLevel: "Undergraduate",
      department: "CS",
      facultyVerified: false,
      bio: "",
      createdAt: now,
      updatedAt: now,
    });
  });

  const facultyDb = testEnv.authenticatedContext(FACULTY_UID).firestore();
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const now = ts();

  // Student cannot create a course
  await assertFails(
    studentDb.collection("courses").doc("course_hack").set({
      facultyId: STUDENT_UID,
      facultyName: "Aarav",
      title: "Unauthorized Course",
      description: "Should fail",
      subject: "CS",
      academicLevel: "UNIVERSITY",
      classCode: "HACK01",
      published: true,
      requireAllLessons: true,
      requireAssignments: false,
      minQuizScore: 70,
      requireFinalExam: false,
      unitCount: 0,
      lessonCount: 0,
      enrolledCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Verified faculty creates course, unit, lesson
  await assertSucceeds(
    facultyDb.collection("courses").doc("course_1").set({
      facultyId: FACULTY_UID,
      facultyName: "Dr. Elena Vance",
      title: "Foundations of AI",
      description: "Learn search, reasoning, and neural networks.",
      subject: "Artificial Intelligence",
      academicLevel: "UNIVERSITY",
      classCode: "AI2026",
      published: true,
      requireAllLessons: true,
      requireAssignments: false,
      minQuizScore: 60,
      requireFinalExam: false,
      unitCount: 1,
      lessonCount: 1,
      enrolledCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    facultyDb.collection("courses").doc("course_1").collection("units").doc("unit_1").set({
      courseId: "course_1",
      facultyId: FACULTY_UID,
      published: true,
      title: "Unit 1: Search",
      description: "Informed and uninformed search",
      orderIndex: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    facultyDb.collection("courses").doc("course_1").collection("lessons").doc("lesson_1").set({
      courseId: "course_1",
      unitId: "unit_1",
      facultyId: FACULTY_UID,
      published: true,
      title: "BFS and DFS",
      summary: "Graph traversal basics",
      content: "Breadth-First Search explores level by level.",
      simpleAnalogies: "Like ripples in a pond.",
      codeSnippet: "fun bfs(start: Int) { /* queue */ }",
      resourceUrl: "https://example.org/bfs",
      activityPrompt: "Trace BFS on a 4-node tree.",
      quizQuestion: "Which data structure does BFS use?",
      quizOptions: ["Stack", "Queue", "Heap", "Trie"],
      quizCorrectIndex: 1,
      orderIndex: 0,
      durationMinutes: 15,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered query succeeds, unfiltered query fails
  await assertSucceeds(studentDb.collection("courses").where("published", "==", true).get());
  await assertFails(studentDb.collection("courses").get());
});

test("ExamFlow protects answer keys from students and guards attempt scores", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const now = ts(-10000);
    await db.collection("users").doc(FACULTY_UID).set({
      userId: FACULTY_UID,
      fullName: "Dr. Elena Vance",
      email: "elena@uni.edu",
      role: "FACULTY",
      institution: "Tech University",
      academicLevel: "Faculty",
      department: "CS",
      facultyVerified: true,
      bio: "",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("exams").doc("exam_1").set({
      courseId: "course_1",
      courseTitle: "Foundations of AI",
      facultyId: FACULTY_UID,
      facultyName: "Dr. Elena Vance",
      title: "Midterm Exam",
      description: "Core AI concepts",
      instructions: "Complete within 30 minutes.",
      accessToken: "EXAMTOKEN123",
      status: "LIVE",
      startTimeMillis: Date.now() - 60000,
      endTimeMillis: Date.now() + 3600000,
      durationMinutes: 30,
      totalMarks: 10,
      passingMarks: 6,
      maxAttempts: 1,
      negativeMarking: false,
      negativeMarksPerWrong: 0,
      randomizeQuestions: false,
      randomizeOptions: false,
      resultsPublished: true,
      questions: [
        {
          questionId: "q1",
          prompt: "Which search is optimal for unweighted graphs?",
          type: "MCQ",
          options: ["DFS", "BFS"],
          marks: 10,
        },
      ],
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("exam_answer_keys").doc("exam_1").set({
      examId: "exam_1",
      facultyId: FACULTY_UID,
      answers: { q1: { correctIndices: [1], expectedText: "" } },
      createdAt: now,
      updatedAt: now,
    });
  });

  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const facultyDb = testEnv.authenticatedContext(FACULTY_UID).firestore();
  const now = ts();

  // Student CANNOT read answer keys
  await assertFails(studentDb.collection("exam_answer_keys").doc("exam_1").get());
  await assertFails(studentDb.collection("exam_answer_keys").where("examId", "==", "exam_1").get());

  // Faculty CAN read answer keys
  await assertSucceeds(facultyDb.collection("exam_answer_keys").doc("exam_1").get());

  // Student starts attempt
  await assertSucceeds(
    studentDb.collection("exam_attempts").doc("attempt_1").set({
      examId: "exam_1",
      examTitle: "Midterm Exam",
      courseId: "course_1",
      facultyId: FACULTY_UID,
      studentId: STUDENT_UID,
      studentName: "Aarav Sharma",
      attemptNumber: 1,
      status: "IN_PROGRESS",
      startedAtMillis: Date.now() - 1000,
      expiresAtMillis: Date.now() + 1800000,
      submittedAtMillis: 0,
      answers: {},
      questionScores: {},
      score: 0,
      totalMarks: 10,
      passed: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student CANNOT inflate their own score
  await assertFails(
    studentDb.collection("exam_attempts").doc("attempt_1").update({
      score: 10,
      passed: true,
      status: "EVALUATED",
      updatedAt: ts(-200),
    })
  );

  // Student CAN autosave answers and submit
  await assertSucceeds(
    studentDb.collection("exam_attempts").doc("attempt_1").update({
      answers: { q1: { selectedIndices: [1], textAnswer: "" } },
      status: "SUBMITTED",
      submittedAtMillis: Date.now(),
      updatedAt: ts(-200),
    })
  );

  // Faculty CAN evaluate attempt
  await assertSucceeds(
    facultyDb.collection("exam_attempts").doc("attempt_1").update({
      questionScores: { q1: 10 },
      score: 10,
      passed: true,
      status: "EVALUATED",
      updatedAt: ts(-100),
    })
  );
});

test("Certificates require completed enrollment, cannot be forged/edited by student, and support faculty revocation", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const now = ts(-10000);
    await db.collection("courses").doc("course_1").set({
      facultyId: FACULTY_UID,
      facultyName: "Dr. Elena Vance",
      title: "Foundations of AI",
      description: "Learn AI",
      subject: "AI",
      academicLevel: "UNIVERSITY",
      classCode: "AI2026",
      published: true,
      requireAllLessons: true,
      requireAssignments: false,
      minQuizScore: 60,
      requireFinalExam: false,
      unitCount: 1,
      lessonCount: 1,
      enrolledCount: 1,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("enrollments").doc("course_1_" + STUDENT_UID).set({
      courseId: "course_1",
      courseTitle: "Foundations of AI",
      courseSubject: "AI",
      academicLevel: "UNIVERSITY",
      facultyId: FACULTY_UID,
      facultyName: "Dr. Elena Vance",
      studentId: STUDENT_UID,
      studentName: "Aarav Sharma",
      completedLessonIds: [],
      completedActivityIds: [],
      quizScores: {},
      averageQuizScore: 0,
      progressPercent: 0,
      courseCompleted: false,
      createdAt: now,
      updatedAt: now,
    });
  });

  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const facultyDb = testEnv.authenticatedContext(FACULTY_UID).firestore();
  const now = ts();

  // Cannot create certificate while courseCompleted == false
  await assertFails(
    studentDb.collection("certificates").doc("course_1_" + STUDENT_UID).set({
      certificateNumber: "A2AI-2026-0001",
      verificationToken: "VERTOKEN_0001",
      studentId: STUDENT_UID,
      studentName: "Aarav Sharma",
      courseId: "course_1",
      courseName: "Foundations of AI",
      courseSubject: "AI",
      facultyId: FACULTY_UID,
      facultyName: "Dr. Elena Vance",
      completionDateMillis: Date.now(),
      status: "VALID",
      revocationReason: "",
      revokedBy: "",
      revokedAtMillis: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Batch: mark enrollment completed + issue certificate + create verification record
  const batch = studentDb.batch();
  batch.update(studentDb.collection("enrollments").doc("course_1_" + STUDENT_UID), {
    completedLessonIds: ["lesson_1"],
    averageQuizScore: 100,
    progressPercent: 100,
    courseCompleted: true,
    completedAt: now,
    updatedAt: now,
  });
  batch.set(studentDb.collection("certificates").doc("course_1_" + STUDENT_UID), {
    certificateNumber: "A2AI-2026-0001",
    verificationToken: "VERTOKEN_0001",
    studentId: STUDENT_UID,
    studentName: "Aarav Sharma",
    courseId: "course_1",
    courseName: "Foundations of AI",
    courseSubject: "AI",
    facultyId: FACULTY_UID,
    facultyName: "Dr. Elena Vance",
    completionDateMillis: Date.now(),
    status: "VALID",
    revocationReason: "",
    revokedBy: "",
    revokedAtMillis: 0,
    createdAt: now,
    updatedAt: now,
  });
  batch.set(studentDb.collection("certificate_verifications").doc("VERTOKEN_0001"), {
    certificateNumber: "A2AI-2026-0001",
    verificationToken: "VERTOKEN_0001",
    studentName: "Aarav Sharma",
    courseId: "course_1",
    courseName: "Foundations of AI",
    facultyId: FACULTY_UID,
    issuingPlatform: "A to AI",
    completionDateMillis: Date.now(),
    status: "VALID",
    revocationReason: "",
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());

  // Student cannot edit or delete certificate
  await assertFails(
    studentDb.collection("certificates").doc("course_1_" + STUDENT_UID).delete()
  );

  // Verification record supports get by token, rejects list scraping
  const otherDb = testEnv.authenticatedContext(OTHER_STUDENT_UID).firestore();
  await assertSucceeds(otherDb.collection("certificate_verifications").doc("VERTOKEN_0001").get());
  await assertFails(otherDb.collection("certificate_verifications").get());

  // Faculty revokes certificate with reason
  await assertSucceeds(
    facultyDb.collection("certificates").doc("course_1_" + STUDENT_UID).update({
      status: "REVOKED",
      revocationReason: "Academic integrity review",
      revokedBy: FACULTY_UID,
      revokedAtMillis: Date.now(),
      updatedAt: ts(-100),
    })
  );
  await assertSucceeds(
    facultyDb.collection("certificate_verifications").doc("VERTOKEN_0001").update({
      status: "REVOKED",
      revocationReason: "Academic integrity review",
      updatedAt: ts(-100),
    })
  );
});
