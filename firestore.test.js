const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "teacher_alice_01";
const BOB_UID = "teacher_bob_02";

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

test("Unauthenticated users cannot read or write any teacher collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("classrooms").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("classrooms")
      .doc("class_1")
      .set({
        userId: ALICE_UID,
        name: "الصف الخامس أ",
        subject: "الرياضيات",
        colorKey: "ROYAL",
        studentCount: 0,
        createdAt: past,
        updatedAt: past,
      })
  );
});

test("Teacher owner can create, update, list, and delete classroom with valid schema", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 10000);

  const classRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("classrooms")
    .doc("class_1");

  await assertSucceeds(
    classRef.set({
      userId: ALICE_UID,
      name: "الصف الخامس أ",
      subject: "الرياضيات",
      gradeLevel: "ابتدائي",
      colorKey: "ROYAL",
      studentCount: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // List works even on owned collection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("classrooms").get()
  );

  // Partial update preserving createdAt succeeds
  await assertSucceeds(
    classRef.update({
      name: "الصف الخامس متميز",
      studentCount: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    classRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject @DocumentId `id` field in body
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("classrooms")
      .doc("class_2")
      .set({
        id: "class_2",
        userId: ALICE_UID,
        name: "مرفوض",
        subject: "علوم",
        colorKey: "AZURE",
        studentCount: 0,
        createdAt: past,
        updatedAt: past,
      })
  );

  // Reject immutable createdAt modification
  await assertFails(
    classRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("classrooms")
      .doc("class_future")
      .set({
        userId: ALICE_UID,
        name: "مستقبل",
        subject: "علوم",
        colorKey: "AZURE",
        studentCount: 0,
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );
});

test("Cross-teacher isolation blocks Bob from Alice's data", async () => {
  const past = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .collection("classrooms")
      .doc("class_1")
      .set({
        userId: ALICE_UID,
        name: "فصل أ",
        subject: "عربي",
        colorKey: "GOLD",
        studentCount: 1,
        createdAt: past,
        updatedAt: past,
      });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("classrooms")
      .doc("class_1")
      .get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("classrooms").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("classrooms")
      .doc("class_1")
      .update({
        name: "اختراق",
        updatedAt: new Date(Date.now() - 1000),
      })
  );
});

test("Students, point logs, attendance, and questions enforce parent classroom and bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 10000);

  // Orphan student fails when parent classroom does not exist
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("students")
      .doc("stu_orphan")
      .set({
        userId: ALICE_UID,
        classroomId: "missing_class",
        name: "طالب",
        points: 0,
        stars: 0,
        avatarColorKey: "ROYAL",
        createdAt: past,
        updatedAt: past,
      })
  );

  // Create classroom first
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("classrooms")
      .doc("class_1")
      .set({
        userId: ALICE_UID,
        name: "الصف السادس أ",
        subject: "العلوم",
        colorKey: "EMERALD",
        studentCount: 0,
        createdAt: past,
        updatedAt: past,
      })
  );

  // Valid student create + partial points update
  const stuRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("students")
    .doc("stu_1");

  await assertSucceeds(
    stuRef.set({
      userId: ALICE_UID,
      classroomId: "class_1",
      name: "أحمد محمد",
      points: 5,
      stars: 1,
      avatarColorKey: "GOLD",
      lastReason: "مشاركة متميزة",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    stuRef.update({
      points: 10,
      stars: 2,
      lastReason: "إجابة نموذجية",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Valid point log (immutable after create)
  const logRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("point_logs")
    .doc("log_1");

  await assertSucceeds(
    logRef.set({
      userId: ALICE_UID,
      classroomId: "class_1",
      studentId: "stu_1",
      studentName: "أحمد محمد",
      delta: 5,
      reason: "إجابة نموذجية",
      createdAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(logRef.update({ delta: 50 }));

  // Valid attendance record
  const attRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("attendance")
    .doc("class_1_2026-12-20");

  await assertSucceeds(
    attRef.set({
      userId: ALICE_UID,
      classroomId: "class_1",
      dateKey: "2026-12-20",
      statuses: { stu_1: "PRESENT" },
      presentCount: 1,
      absentCount: 0,
      lateCount: 0,
      excusedCount: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Valid quiz question
  const qRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("questions")
    .doc("q_1");

  await assertSucceeds(
    qRef.set({
      userId: ALICE_UID,
      prompt: "ما عاصمة المملكة العربية السعودية؟",
      subject: "اجتماعيات",
      options: ["الرياض", "جدة", "الدمام", "مكة"],
      correctIndex: 0,
      points: 5,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Invalid correctIndex out of range fails
  await assertFails(
    qRef.update({
      correctIndex: 4,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("User role profile, student tasks, flashcards, and focus sessions enforce schema and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 10000);

  // Valid role profile create & update
  const profileRef = aliceDb.collection("users").doc(ALICE_UID).collection("profile").doc("main");
  await assertSucceeds(
    profileRef.set({
      userId: ALICE_UID,
      role: "STUDENT",
      displayName: "سارة",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    profileRef.update({
      role: "TEACHER",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Invalid role fails
  await assertFails(
    profileRef.update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  // Cross-user read denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("profile").doc("main").get()
  );

  // Student task CRUD
  const taskRef = aliceDb.collection("users").doc(ALICE_UID).collection("student_tasks").doc("task_1");
  await assertSucceeds(
    taskRef.set({
      userId: ALICE_UID,
      title: "حل تمارين الكسور",
      subject: "الرياضيات",
      dueDate: "2026-12-22",
      priority: "HIGH",
      completed: false,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    taskRef.update({
      completed: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("student_tasks").get());

  // Flashcard CRUD
  const cardRef = aliceDb.collection("users").doc(ALICE_UID).collection("student_cards").doc("card_1");
  await assertSucceeds(
    cardRef.set({
      userId: ALICE_UID,
      front: "ما ناتج 7 × 8؟",
      back: "56",
      subject: "الرياضيات",
      mastered: false,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    cardRef.update({
      mastered: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Focus session (immutable)
  const sessionRef = aliceDb.collection("users").doc(ALICE_UID).collection("student_focus_sessions").doc("ses_1");
  await assertSucceeds(
    sessionRef.set({
      userId: ALICE_UID,
      minutes: 25,
      subject: "العلوم",
      createdAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(sessionRef.update({ minutes: 100 }));
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("student_focus_sessions").doc("ses_bad").set({
      userId: ALICE_UID,
      minutes: 999,
      createdAt: new Date(Date.now() - 500),
    })
  );
});

test("Primary /users/{userId} account doc enforces create-once schema, role values, immutability, and isolation", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 10000);

  const aliceUserRef = aliceDb.collection("users").doc(ALICE_UID);

  // Unauthenticated read/write denied
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      name: "أحمد",
      email: "ahmed@example.com",
      role: "",
      photoUrl: "",
      createdAt: past,
      isActive: true,
    })
  );

  // List on /users denied to prevent user enumeration
  await assertFails(aliceDb.collection("users").get());

  // Creating with isActive false fails
  await assertFails(
    aliceUserRef.set({
      name: "أحمد",
      email: "ahmed@example.com",
      role: "",
      photoUrl: "",
      createdAt: past,
      isActive: false,
    })
  );

  // Creating with invalid role fails
  await assertFails(
    aliceUserRef.set({
      name: "أحمد",
      email: "ahmed@example.com",
      role: "admin",
      photoUrl: "",
      createdAt: past,
      isActive: true,
    })
  );

  // Valid initial create with empty role succeeds
  await assertSucceeds(
    aliceUserRef.set({
      name: "أحمد علي",
      email: "ahmed@example.com",
      role: "",
      photoUrl: "https://example.com/photo.png",
      createdAt: past,
      isActive: true,
    })
  );

  // Owner can read own document
  await assertSucceeds(aliceUserRef.get());

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ role: "teacher" }));

  // Owner can update role to teacher or student
  await assertSucceeds(aliceUserRef.update({ role: "teacher" }));
  await assertSucceeds(aliceUserRef.update({ role: "student" }));

  // Immutable fields cannot be changed by client
  await assertFails(aliceUserRef.update({ createdAt: new Date(Date.now() - 500) }));
  await assertFails(aliceUserRef.update({ email: "other@example.com" }));
  await assertFails(aliceUserRef.update({ isActive: false }));

  // Ghost field and delete denied
  await assertFails(aliceUserRef.update({ isAdmin: true }));
  await assertFails(aliceUserRef.delete());
});


