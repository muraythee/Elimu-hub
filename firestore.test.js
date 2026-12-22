const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_teacher_123";
const BOB_UID = "bob_other_456";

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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

const pastTs = (offsetMs = 5000) => new Date(Date.now() - offsetMs);

test("Unauthenticated users cannot read or write any workspace data", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("students").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("assessments").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Hacker",
      schoolName: "Fake School",
      workspaceRole: "ADMIN",
      currentTerm: "Term 1",
      academicYear: "2026",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );
});

test("UserProfile: owner create, partial update, immutable fields, and cross-user denial", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTs(10000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Principal Wanjiku",
      schoolName: "Rift Valley Comprehensive School",
      schoolCode: "RV-2041",
      county: "Nakuru",
      schoolCategory: "COMPREHENSIVE",
      contactPhone: "+254712345678",
      contactEmail: "wanjiku@riftvalley.sc.ke",
      workspaceRole: "PRINCIPAL",
      currentTerm: "Term 1",
      academicYear: "2026",
      seeded: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      workspaceRole: "DEPUTY_PRINCIPAL_JSS",
      schoolCategory: "SENIOR_SECONDARY",
      seeded: true,
      updatedAt: pastTs(1000),
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      workspaceRole: "DEAN_OF_STUDENTS",
      updatedAt: pastTs(900),
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      workspaceRole: "ICT_TEACHER",
      updatedAt: pastTs(800),
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      workspaceRole: "PRINCIPAL",
      secondaryRoles: ["CLASS_TEACHER", "TEACHER"],
      updatedAt: pastTs(750),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      secondaryRoles: ["CLASS_TEACHER", "BOGUS_ROLE"],
      updatedAt: pastTs(720),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      secondaryRoles: ["TEACHER", "CLASS_TEACHER", "ICT_TEACHER", "SENIOR_TEACHER", "HOD_SENIOR_MASTER", "DEAN_OF_STUDENTS"],
      updatedAt: pastTs(710),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      schoolCategory: "INVALID_TYPE",
      updatedAt: pastTs(700),
    })
  );

  // Reject immutable createdAt edit & ghost field
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      createdAt: pastTs(500),
      updatedAt: pastTs(500),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isSuperAdmin: true,
      updatedAt: pastTs(500),
    })
  );

  // Reject cross-user read & write
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).update({
      workspaceRole: "STUDENT",
      updatedAt: pastTs(500),
    })
  );
});

test("Students & Assessments: Kotlin-aligned CRUD, CBC bounds, and ID poisoning guards", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTs(10000);

  // Valid student create (no `id` key)
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("students").doc("stu_01").set({
      userId: ALICE_UID,
      fullName: "Amani Ochieng",
      upiNumber: "UPI-KE-482910",
      gradeLevel: "Grade 7",
      stream: "East",
      pathway: "Junior School",
      parentName: "Grace Ochieng",
      parentPhone: "+254712345678",
      feeBalanceKes: 4500,
      gender: "F",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid `id` field inside body
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("students").doc("stu_02").set({
      id: "stu_02",
      userId: ALICE_UID,
      fullName: "Bad Student",
      upiNumber: "UPI-KE-000111",
      gradeLevel: "Grade 7",
      stream: "East",
      pathway: "Junior School",
      parentName: "Parent",
      feeBalanceKes: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid CBC Assessment create
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("assessments").doc("asm_01").set({
      userId: ALICE_UID,
      studentId: "stu_01",
      studentName: "Amani Ochieng",
      gradeLevel: "Grade 7",
      learningArea: "Mathematics",
      strand: "Algebra & Patterns",
      subStrand: "Linear Expressions",
      competencyLevel: "EE",
      numericScore: 88,
      term: "Term 1",
      academicYear: "2026",
      coreCompetency: "Critical Thinking",
      evidenceNote: "Solved real-world farm fencing equations accurately.",
      teacherRemark: "Consistently excels in abstract reasoning.",
      assessedBy: "Mwalimu Wanjiku",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid competency level & out-of-range score
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("assessments").doc("asm_bad_lvl").set({
      userId: ALICE_UID,
      studentId: "stu_01",
      studentName: "Amani Ochieng",
      gradeLevel: "Grade 7",
      learningArea: "Mathematics",
      strand: "Algebra & Patterns",
      competencyLevel: "A+",
      numericScore: 95,
      term: "Term 1",
      academicYear: "2026",
      assessedBy: "Mwalimu Wanjiku",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("assessments").doc("asm_future").set({
      userId: ALICE_UID,
      studentId: "stu_01",
      studentName: "Amani Ochieng",
      gradeLevel: "Grade 7",
      learningArea: "Mathematics",
      strand: "Numbers",
      competencyLevel: "ME",
      numericScore: 74,
      term: "Term 1",
      academicYear: "2026",
      assessedBy: "Mwalimu Wanjiku",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // List queries succeed for owner, fail for another user
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("students").get());
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("assessments").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("assessments").get());
});

test("Attendance, Assignments, Resources, and Announcements: full lifecycle & isolation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTs(8000);

  // Attendance
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("attendance").doc("att_01").set({
      userId: ALICE_UID,
      studentId: "stu_01",
      studentName: "Amani Ochieng",
      gradeLevel: "Grade 7",
      dateKey: "2026-03-10",
      status: "PRESENT",
      term: "Term 1",
      recordedBy: "Mwalimu Wanjiku",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("attendance").doc("att_01").update({
      status: "LATE",
      updatedAt: pastTs(1000),
    })
  );
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("attendance").get());

  // Assignments
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("assignments").doc("asg_01").set({
      userId: ALICE_UID,
      title: "Kitchen Garden Moisture Log",
      learningArea: "Agriculture & Nutrition",
      strand: "Conservation of Resources",
      gradeLevel: "Grade 7",
      dueDate: "2026-03-20",
      assignmentType: "PROJECT",
      status: "ACTIVE",
      description: "Track soil moisture over 7 days and sketch drip irrigation setup.",
      maxScore: 40,
      createdBy: "Mwalimu Wanjiku",
      submittedCount: 12,
      totalCount: 28,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("assignments").doc("asg_01").update({
      status: "SUBMITTED",
      submittedCount: 13,
      updatedAt: pastTs(1000),
    })
  );

  // Learning Resources
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("resources").doc("res_01").set({
      userId: ALICE_UID,
      title: "Junior School Integrated Science Reader",
      learningArea: "Integrated Science",
      gradeLevel: "Grade 7",
      strand: "Scientific Investigation",
      resourceType: "TEXTBOOK",
      summary: "Foundations of lab safety, SI units, and simple field observations.",
      contentBody: "Chapter 1 covers safe observation, measuring mass and volume, and recording data accurately.",
      chapterCount: 5,
      readingTimeMin: 25,
      offlinePinned: true,
      authorName: "KICD Open Press",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("resources").doc("res_01").update({
      offlinePinned: false,
      updatedAt: pastTs(1000),
    })
  );

  // Announcements
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("announcements").doc("ann_01").set({
      userId: ALICE_UID,
      title: "Mid-Term CBC Showcase",
      body: "Parents are warmly invited to review learner portfolios this Friday.",
      category: "CBC",
      targetAudience: "PARENTS",
      authorName: "Head Teacher",
      pinned: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user list denial across all collections
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("assignments").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("resources").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("announcements").get());
});
