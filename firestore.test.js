const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");
const crypto = require("node:crypto");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";

const ADMIN_UID = "admin_uid_001";
const TEACHER_UID = "teacher_uid_001";
const OTHER_TEACHER_UID = "teacher_uid_002";
const PARENT_UID = "parent_uid_001";
const OTHER_PARENT_UID = "parent_uid_002";
const ATTACKER_UID = "attacker_uid_999";

const ACADEMY_ID = "hqa_main";
const CLASS_1_ID = "cls_hifz_1";
const CLASS_2_ID = "cls_nazra_1";
const STUDENT_1_ID = "std_bilal_01";
const STUDENT_2_ID = "std_zayd_02";
const CHALLAN_1_ID = "ch_bilal_oct26";

function sha256Hex(input) {
  return crypto.createHash("sha256").update(input, "utf8").digest("hex");
}

const ADMIN_TICKET_HASH = sha256Hex("admin:Admin@123");
const TEACHER_TICKET_HASH = sha256Hex("qari.abdullah:Tchr@101");
const PARENT_TICKET_HASH = sha256Hex("p.farooq:Prnt@101");
const OTHER_PARENT_TICKET_HASH = sha256Hex("p.asad:Prnt@102");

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

async function seedAcademyFixture() {
  const now = new Date("2026-10-01T08:00:00Z");
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("academies").doc(ACADEMY_ID).set({
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      academyName: "Hafiz Quran Academy",
      easyPaisaNumber: "03493895409",
      jazzCashNumber: "03707304820",
      onlineAccountTitle: "MUHAMMAD RIZWAN",
      easyPaisaIban: "PK23TMFB0000000095651623",
      classIds: [CLASS_1_ID, CLASS_2_ID],
      teacherIds: ["tchr_1"],
      studentIds: [STUDENT_1_ID, STUDENT_2_ID],
      announcementIds: [],
      createdAt: now,
      updatedAt: now,
    });

    await db.collection("auth_tickets").doc(ADMIN_TICKET_HASH).set({
      ticketHash: ADMIN_TICKET_HASH,
      accountId: "acc_admin",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      displayName: "Nazim-e-Aala",
      role: "ADMIN",
      teacherId: "",
      assignedClassIds: [],
      linkedStudentIds: [],
      isActive: true,
      createdAt: now,
      updatedAt: now,
    });

    await db.collection("auth_tickets").doc(TEACHER_TICKET_HASH).set({
      ticketHash: TEACHER_TICKET_HASH,
      accountId: "acc_tchr_1",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      displayName: "Qari Abdullah",
      role: "TEACHER",
      teacherId: "tchr_1",
      assignedClassIds: [CLASS_1_ID],
      linkedStudentIds: [],
      isActive: true,
      createdAt: now,
      updatedAt: now,
    });

    await db.collection("auth_tickets").doc(PARENT_TICKET_HASH).set({
      ticketHash: PARENT_TICKET_HASH,
      accountId: "acc_prnt_1",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      displayName: "Farooq Ahmed",
      role: "PARENT",
      teacherId: "",
      assignedClassIds: [],
      linkedStudentIds: [STUDENT_1_ID],
      isActive: true,
      createdAt: now,
      updatedAt: now,
    });

    await db.collection("auth_tickets").doc(OTHER_PARENT_TICKET_HASH).set({
      ticketHash: OTHER_PARENT_TICKET_HASH,
      accountId: "acc_prnt_2",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      displayName: "Asadullah Khan",
      role: "PARENT",
      teacherId: "",
      assignedClassIds: [],
      linkedStudentIds: [STUDENT_2_ID],
      isActive: true,
      createdAt: now,
      updatedAt: now,
    });

    await db.collection("users").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      displayName: "Nazim-e-Aala",
      role: "ADMIN",
      ticketHash: ADMIN_TICKET_HASH,
      academyId: ACADEMY_ID,
      teacherId: "",
      assignedClassIds: [],
      linkedStudentIds: [],
      createdAt: now,
      updatedAt: now,
    });

    await db.collection("users").doc(TEACHER_UID).set({
      userId: TEACHER_UID,
      displayName: "Qari Abdullah",
      role: "TEACHER",
      ticketHash: TEACHER_TICKET_HASH,
      academyId: ACADEMY_ID,
      teacherId: "tchr_1",
      assignedClassIds: [CLASS_1_ID],
      linkedStudentIds: [],
      createdAt: now,
      updatedAt: now,
    });

    await db.collection("users").doc(PARENT_UID).set({
      userId: PARENT_UID,
      displayName: "Farooq Ahmed",
      role: "PARENT",
      ticketHash: PARENT_TICKET_HASH,
      academyId: ACADEMY_ID,
      teacherId: "",
      assignedClassIds: [],
      linkedStudentIds: [STUDENT_1_ID],
      createdAt: now,
      updatedAt: now,
    });

    await db.collection("users").doc(OTHER_PARENT_UID).set({
      userId: OTHER_PARENT_UID,
      displayName: "Asadullah Khan",
      role: "PARENT",
      ticketHash: OTHER_PARENT_TICKET_HASH,
      academyId: ACADEMY_ID,
      teacherId: "",
      assignedClassIds: [],
      linkedStudentIds: [STUDENT_2_ID],
      createdAt: now,
      updatedAt: now,
    });

    await db.collection("admin_vault").doc("acc_prnt_1").set({
      accountId: "acc_prnt_1",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      name: "Farooq Ahmed",
      username: "p.farooq",
      password: "Prnt@101",
      email: "",
      phone: "03004455667",
      role: "PARENT",
      teacherId: "",
      assignedClassIds: "",
      linkedStudentIds: STUDENT_1_ID,
      ticketHash: PARENT_TICKET_HASH,
      isActive: true,
      createdAt: now,
      updatedAt: now,
    });

    await db.collection("classes").doc(CLASS_1_ID).set({
      classId: CLASS_1_ID,
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      name: "Hifz Halaqah 1",
      section: "Morning",
      roomNumber: "Room A",
      capacity: 15,
      assignedTeacherId: "tchr_1",
      assignedTeacherName: "Qari Abdullah",
      scheduleInfo: "Mon-Sat",
      isActive: true,
      studentIds: [STUDENT_1_ID],
      createdAt: now,
      updatedAt: now,
    });

    await db.collection("students").doc(STUDENT_1_ID).set({
      studentId: STUDENT_1_ID,
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      admissionNumber: "HQA-26-0101",
      fullName: "Muhammad Bilal Farooq",
      guardianName: "Farooq Ahmed",
      dateOfBirth: "2013-05-14",
      admissionDate: "2025-01-10",
      gender: "Male",
      contactNumber: "03004455667",
      alternateContact: "",
      address: "Model Town Lahore",
      classId: CLASS_1_ID,
      className: "Hifz Halaqah 1",
      teacherId: "tchr_1",
      teacherName: "Qari Abdullah",
      quranLevel: "Hifz",
      monthlyFee: 4500,
      feeCategory: "Regular",
      isFsEligible: false,
      fsStatus: "None",
      status: "ACTIVE",
      notes: "",
      recentAttendanceIds: [],
      recentProgressIds: [],
      recentChallanIds: [CHALLAN_1_ID],
      recentPaymentIds: [],
      createdAt: now,
      updatedAt: now,
    });

    await db.collection("fee_challans").doc(CHALLAN_1_ID).set({
      challanId: CHALLAN_1_ID,
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      challanNumber: "HQA-2026-10-0101-789",
      studentId: STUDENT_1_ID,
      admissionNumber: "HQA-26-0101",
      studentName: "Muhammad Bilal Farooq",
      classId: CLASS_1_ID,
      className: "Hifz Halaqah 1",
      billingMonth: "October",
      billingYear: 2026,
      issueDate: "2026-10-01",
      dueDate: "2026-10-10",
      monthlyTuitionFee: 4500,
      additionalCharges: 200,
      discountAmount: 0,
      fsAssistanceAmount: 0,
      previousBalance: 0,
      totalPayable: 4700,
      amountPaid: 0,
      remainingBalance: 4700,
      status: "UNPAID",
      paymentDate: "",
      paymentMethod: "",
      transactionRef: "",
      remarks: "",
      createdAt: now,
      updatedAt: now,
    });
  });
}

// 1. Unauthenticated Denials
test("Unauthenticated user: denied reading students, challans, and admin_vault", async () => {
  await seedAcademyFixture();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("students").doc(STUDENT_1_ID).get());
  await assertFails(unauthDb.collection("fee_challans").doc(CHALLAN_1_ID).get());
  await assertFails(unauthDb.collection("admin_vault").doc("acc_prnt_1").get());
});

// 2. Role Escalation & Ticket Spoofing Prevention
test("Attacker: cannot self-assign ADMIN role once academy exists without valid admin ticketHash", async () => {
  await seedAcademyFixture();
  const attackerDb = testEnv.authenticatedContext(ATTACKER_UID).firestore();
  const now = new Date();
  await assertFails(
    attackerDb.collection("users").doc(ATTACKER_UID).set({
      userId: ATTACKER_UID,
      displayName: "Rogue Admin",
      role: "ADMIN",
      ticketHash: sha256Hex("rogue:guess123"),
      academyId: ACADEMY_ID,
      teacherId: "",
      assignedClassIds: [],
      linkedStudentIds: [],
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Valid Parent: can claim PARENT session using exact Admin-issued ticketHash", async () => {
  await seedAcademyFixture();
  const newParentUid = "parent_device_uid_77";
  const parentDb = testEnv.authenticatedContext(newParentUid).firestore();
  const now = new Date();
  await assertSucceeds(
    parentDb.collection("users").doc(newParentUid).set({
      userId: newParentUid,
      displayName: "Farooq Ahmed",
      role: "PARENT",
      ticketHash: PARENT_TICKET_HASH,
      academyId: ACADEMY_ID,
      teacherId: "",
      assignedClassIds: [],
      linkedStudentIds: [STUDENT_1_ID],
      createdAt: now,
      updatedAt: now,
    })
  );
});

// 3. Confidential PII Isolation (Admin Vault, Cross-Parent Student & Challan Isolation)
test("Teacher and Parent: strictly denied reading Admin Credential Vault", async () => {
  await seedAcademyFixture();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();
  await assertFails(teacherDb.collection("admin_vault").doc("acc_prnt_1").get());
  await assertFails(parentDb.collection("admin_vault").doc("acc_prnt_1").get());
});

test("Cross-Parent Isolation: Parent 2 cannot read Parent 1's child or fee challan", async () => {
  await seedAcademyFixture();
  const otherParentDb = testEnv.authenticatedContext(OTHER_PARENT_UID).firestore();
  await assertFails(otherParentDb.collection("students").doc(STUDENT_1_ID).get());
  await assertFails(otherParentDb.collection("fee_challans").doc(CHALLAN_1_ID).get());
});

test("Linked Parent: can read their own child and fee challan", async () => {
  await seedAcademyFixture();
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();
  await assertSucceeds(parentDb.collection("students").doc(STUDENT_1_ID).get());
  await assertSucceeds(parentDb.collection("fee_challans").doc(CHALLAN_1_ID).get());
});

// 4. Shadow Field Injection Rejection
test("Shadow field injection: extra unexpected field on attendance create is rejected", async () => {
  await seedAcademyFixture();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const now = new Date();
  await assertFails(
    teacherDb.collection("attendance").doc("att_shadow_1").set({
      attendanceId: "att_shadow_1",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      date: "2026-10-24",
      classId: CLASS_1_ID,
      className: "Hifz Halaqah 1",
      studentId: STUDENT_1_ID,
      studentName: "Muhammad Bilal Farooq",
      admissionNumber: "HQA-26-0101",
      status: "PRESENT",
      remarks: "",
      markedByTeacherId: "tchr_1",
      isAdminOverride: true, // Forbidden shadow field
      createdAt: now,
      updatedAt: now,
    })
  );
});

// 5. Teacher Workflow: Can mark attendance & Quran progress for assigned class, blocked from unassigned class
test("Assigned Teacher: can create attendance & update student recentAttendanceIds", async () => {
  await seedAcademyFixture();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const now = new Date();
  await assertSucceeds(
    teacherDb.collection("attendance").doc("att_std1_20261024").set({
      attendanceId: "att_std1_20261024",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      date: "2026-10-24",
      classId: CLASS_1_ID,
      className: "Hifz Halaqah 1",
      studentId: STUDENT_1_ID,
      studentName: "Muhammad Bilal Farooq",
      admissionNumber: "HQA-26-0101",
      status: "PRESENT",
      remarks: "On time",
      markedByTeacherId: "tchr_1",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    teacherDb.collection("students").doc(STUDENT_1_ID).update({
      recentAttendanceIds: ["att_std1_20261024"],
      updatedAt: now,
    })
  );
});

test("Assigned Teacher: cannot modify student monthlyFee or status", async () => {
  await seedAcademyFixture();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  await assertFails(
    teacherDb.collection("students").doc(STUDENT_1_ID).update({
      monthlyFee: 0,
      updatedAt: new Date(),
    })
  );
});

// 6. Parent Online Payment & Terminal PAID State Locking
test("Linked Parent: can submit online QR payment with TID, but cannot lower totalPayable or mutate after PAID", async () => {
  await seedAcademyFixture();
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();
  const now = new Date();

  // Attempt to tamper with totalPayable -> must FAIL
  await assertFails(
    parentDb.collection("fee_challans").doc(CHALLAN_1_ID).update({
      totalPayable: 100,
      amountPaid: 100,
      remainingBalance: 0,
      status: "PAID",
      paymentDate: "2026-10-24 10:00",
      paymentMethod: "EasyPaisa (03493895409)",
      transactionRef: "TID-99887766",
      remarks: "Tampered",
      updatedAt: now,
    })
  );

  // Legitimate full payment with valid TID -> must SUCCEED
  await assertSucceeds(
    parentDb.collection("fee_payments").doc("pay_oct26_01").set({
      paymentId: "pay_oct26_01",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      challanId: CHALLAN_1_ID,
      challanNumber: "HQA-2026-10-0101-789",
      studentId: STUDENT_1_ID,
      studentName: "Muhammad Bilal Farooq",
      amount: 4700,
      paymentDate: "2026-10-24 10:05",
      paymentMethod: "EasyPaisa (03493895409)",
      receiptNumber: "TID-99887766",
      receivedBy: "Online QR Portal (Farooq Ahmed)",
      remarks: "Paid via EasyPaisa QR",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    parentDb.collection("fee_challans").doc(CHALLAN_1_ID).update({
      amountPaid: 4700,
      remainingBalance: 0,
      status: "PAID",
      paymentDate: "2026-10-24 10:05",
      paymentMethod: "EasyPaisa (03493895409)",
      transactionRef: "TID-99887766",
      remarks: "Paid via EasyPaisa QR",
      updatedAt: now,
    })
  );

  // Terminal state lock: once PAID, Parent cannot revert or edit challan again -> must FAIL
  await assertFails(
    parentDb.collection("fee_challans").doc(CHALLAN_1_ID).update({
      transactionRef: "TID-CHANGED-999",
      updatedAt: new Date(),
    })
  );
});

// 7. Client Query Alignment Tests (Admin list queries)
test("Admin: can list students and challans filtered by adminUid, fails unfiltered query", async () => {
  await seedAcademyFixture();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();

  await assertSucceeds(
    adminDb.collection("students").where("adminUid", "==", ADMIN_UID).get()
  );
  await assertSucceeds(
    adminDb.collection("fee_challans").where("adminUid", "==", ADMIN_UID).get()
  );
  await assertSucceeds(
    adminDb.collection("admin_vault").where("adminUid", "==", ADMIN_UID).get()
  );

  // Rules are not filters: Parent cannot list students collection
  await assertFails(parentDb.collection("students").get());
  await assertFails(
    parentDb.collection("students").where("adminUid", "==", ADMIN_UID).get()
  );
});

test("Admin: can create, update, and permanently delete withdrawn student", async () => {
  await seedAcademyFixture();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const now = new Date();

  await assertSucceeds(
    adminDb.collection("students").doc("std_new_05").set({
      studentId: "std_new_05",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      admissionNumber: "HQA-26-0105",
      fullName: "Umar Farooq",
      guardianName: "Farooq Ahmed",
      dateOfBirth: "2014-01-01",
      admissionDate: "2026-10-01",
      gender: "Male",
      contactNumber: "03004455667",
      alternateContact: "",
      address: "Model Town Lahore",
      classId: CLASS_1_ID,
      className: "Hifz Halaqah 1",
      teacherId: "tchr_1",
      teacherName: "Qari Abdullah",
      quranLevel: "Qaida",
      monthlyFee: 4000,
      feeCategory: "Regular",
      isFsEligible: false,
      fsStatus: "None",
      status: "ACTIVE",
      notes: "New admission",
      completedCourse: "",
      completionDate: "",
      certificateNumber: "",
      finalGrade: "",
      certificateRemarks: "",
      recentAttendanceIds: [],
      recentProgressIds: [],
      recentChallanIds: [],
      recentPaymentIds: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("students").doc("std_new_05").update({
      monthlyFee: 4200,
      notes: "Updated fee",
      updatedAt: new Date(),
    })
  );

  await assertSucceeds(adminDb.collection("students").doc("std_new_05").delete());
});

// 8. Teacher assigned via classes.assignedTeacherId (even when users.assignedClassIds is empty)
test("Teacher assigned via classes.assignedTeacherId: can read class students and create/update/delete attendance & Quran progress", async () => {
  await seedAcademyFixture();
  const now = new Date("2026-10-02T08:00:00Z");
  const newTeacherHash = sha256Hex("qari.hamza:Tchr@202");

  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    // Create Teacher 2 whose auth_ticket / users doc initially has empty assignedClassIds [],
    // while Class 2 has assignedTeacherId == "tchr_2" (reproducing Admin -> Add Teacher -> Assign Class flow)
    await db.collection("auth_tickets").doc(newTeacherHash).set({
      ticketHash: newTeacherHash,
      accountId: "acc_tchr_2",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      displayName: "Qari Hamza",
      role: "TEACHER",
      teacherId: "tchr_2",
      assignedClassIds: [],
      linkedStudentIds: [],
      isActive: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(OTHER_TEACHER_UID).set({
      userId: OTHER_TEACHER_UID,
      displayName: "Qari Hamza",
      role: "TEACHER",
      ticketHash: newTeacherHash,
      academyId: ACADEMY_ID,
      teacherId: "tchr_2",
      assignedClassIds: [],
      linkedStudentIds: [],
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("classes").doc(CLASS_2_ID).set({
      classId: CLASS_2_ID,
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      name: "Nazra Halaqah 1",
      section: "Morning",
      roomNumber: "Room B",
      capacity: 20,
      assignedTeacherId: "tchr_2",
      assignedTeacherName: "Qari Hamza",
      scheduleInfo: "Mon-Sat",
      isActive: true,
      studentIds: [STUDENT_2_ID],
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("students").doc(STUDENT_2_ID).set({
      studentId: STUDENT_2_ID,
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      admissionNumber: "HQA-26-0102",
      fullName: "Zayd Asadullah",
      guardianName: "Asadullah Khan",
      dateOfBirth: "2014-03-12",
      admissionDate: "2025-02-01",
      gender: "Male",
      contactNumber: "03001122334",
      alternateContact: "",
      address: "Johar Town Lahore",
      classId: CLASS_2_ID,
      className: "Nazra Halaqah 1",
      teacherId: "",
      teacherName: "",
      quranLevel: "Nazra",
      monthlyFee: 3500,
      feeCategory: "Regular",
      isFsEligible: false,
      fsStatus: "None",
      status: "ACTIVE",
      notes: "",
      recentAttendanceIds: [],
      recentProgressIds: [],
      recentChallanIds: [],
      recentPaymentIds: [],
      createdAt: now,
      updatedAt: now,
    });
  });

  const teacher2Db = testEnv.authenticatedContext(OTHER_TEACHER_UID).firestore();

  // Can read student in Class 2 via checkTeacherClassSession fallback to classes/CLASS_2_ID.assignedTeacherId == "tchr_2"
  await assertSucceeds(teacher2Db.collection("students").doc(STUDENT_2_ID).get());
  // Still blocked from reading Student 1 in Class 1 (assigned to tchr_1)
  await assertFails(teacher2Db.collection("students").doc(STUDENT_1_ID).get());

  // Can create, update, and delete Quran progress & attendance for Class 2
  const writeTime = new Date();
  await assertSucceeds(
    teacher2Db.collection("quran_progress").doc("prog_zayd_1").set({
      progressId: "prog_zayd_1",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      date: "2026-10-25",
      classId: CLASS_2_ID,
      studentId: STUDENT_2_ID,
      studentName: "Zayd Asadullah",
      admissionNumber: "HQA-26-0102",
      teacherId: "tchr_2",
      teacherName: "Qari Hamza",
      surahName: "Al-Mulk",
      surahNumber: 67,
      juzNumber: 29,
      sabaqAyatStart: 1,
      sabaqAyatEnd: 15,
      sabaqRating: "VERY_GOOD",
      sabqiSummary: "Para 29",
      manzilSummary: "Juz 30",
      mistakesCount: 1,
      teacherRemarks: "MashaAllah",
      nextTarget: "Ayat 16-30",
      createdAt: writeTime,
      updatedAt: writeTime,
    })
  );

  await assertSucceeds(
    teacher2Db.collection("quran_progress").doc("prog_zayd_1").update({
      sabaqAyatEnd: 20,
      sabaqRating: "EXCELLENT",
      updatedAt: new Date(),
    })
  );

  await assertSucceeds(
    teacher2Db.collection("quran_progress").doc("prog_zayd_1").delete()
  );
});

// 9. Admin Full Edit & Remove (Teachers, Classes, Challans, Payments, FS Records, Announcements) while Parent cannot edit/delete Payments
test("Admin: can edit and delete teachers, classes, challans, payments, FS records, and announcements; Parent denied payment edit/delete", async () => {
  await seedAcademyFixture();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();
  const now = new Date();

  // Admin creates, updates, deletes Teacher
  await assertSucceeds(
    adminDb.collection("teachers").doc("tchr_temp").set({
      teacherId: "tchr_temp",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      fullName: "Qari Usman",
      contactNumber: "03121234567",
      email: "usman@hqa.edu",
      address: "Lahore",
      assignedClasses: "Hifz Halaqah 1",
      assignedClassIds: CLASS_1_ID,
      joiningDate: "2026-10-01",
      isActive: true,
      notes: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("teachers").doc("tchr_temp").update({
      fullName: "Qari Muhammad Usman",
      updatedAt: new Date(),
    })
  );
  await assertSucceeds(adminDb.collection("teachers").doc("tchr_temp").delete());

  // Admin creates & updates Payment; Parent denied update & delete; Admin deletes Payment & Challan
  await assertSucceeds(
    adminDb.collection("fee_payments").doc("pay_admin_1").set({
      paymentId: "pay_admin_1",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      challanId: CHALLAN_1_ID,
      challanNumber: "HQA-2026-10-0101-789",
      studentId: STUDENT_1_ID,
      studentName: "Muhammad Bilal Farooq",
      amount: 2000,
      paymentDate: "2026-10-25 11:00",
      paymentMethod: "Cash at Counter",
      receiptNumber: "REC-1001",
      receivedBy: "Admin",
      remarks: "Partial cash",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    parentDb.collection("fee_payments").doc("pay_admin_1").update({
      amount: 4700,
      updatedAt: new Date(),
    })
  );
  await assertFails(parentDb.collection("fee_payments").doc("pay_admin_1").delete());

  await assertSucceeds(
    adminDb.collection("fee_payments").doc("pay_admin_1").update({
      amount: 2500,
      remarks: "Corrected partial cash",
      updatedAt: new Date(),
    })
  );
  await assertSucceeds(adminDb.collection("fee_payments").doc("pay_admin_1").delete());
  await assertSucceeds(adminDb.collection("fee_challans").doc(CHALLAN_1_ID).delete());
});

// 10. Course Completion Sanad Upgrade (27-key -> 32-key) & Locked-Out Academy Owner Recovery
test("Admin: can upgrade legacy 27-key student to 32-key COMPLETED Sanad; Teacher denied status/certificate tampering", async () => {
  await seedAcademyFixture();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const now = new Date("2026-10-01T08:00:00Z");

  // Teacher cannot mark student COMPLETED
  await assertFails(
    teacherDb.collection("students").doc(STUDENT_1_ID).update({
      status: "COMPLETED",
      certificateNumber: "FAKE-001",
      updatedAt: new Date(),
    })
  );

  // Admin upgrades legacy 27-key STUDENT_1_ID to full 32-key COMPLETED Sanad record
  await assertSucceeds(
    adminDb.collection("students").doc(STUDENT_1_ID).set({
      studentId: STUDENT_1_ID,
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      admissionNumber: "HQA-26-0101",
      fullName: "Muhammad Bilal Farooq",
      guardianName: "Farooq Ahmed",
      dateOfBirth: "2013-05-14",
      admissionDate: "2025-01-10",
      gender: "Male",
      contactNumber: "03004455667",
      alternateContact: "",
      address: "Model Town Lahore",
      classId: CLASS_1_ID,
      className: "Hifz Halaqah 1",
      teacherId: "tchr_1",
      teacherName: "Qari Abdullah",
      quranLevel: "Hifz",
      monthlyFee: 4500,
      feeCategory: "Regular",
      isFsEligible: false,
      fsStatus: "None",
      status: "COMPLETED",
      notes: "Graduated Hifz",
      completedCourse: "Hifz-ul-Quran Al-Kareem (Complete 30 Juz)",
      completionDate: "2026-11-01",
      certificateNumber: "HQA-SANAD-2026-0101",
      finalGrade: "Mumtaz (A+ Distinction)",
      certificateRemarks: "Completed 30 Juz with Tajweed",
      recentAttendanceIds: [],
      recentProgressIds: [],
      recentChallanIds: [CHALLAN_1_ID],
      recentPaymentIds: [],
      createdAt: now,
      updatedAt: new Date(),
    })
  );
});

test("Academy Owner (academies.adminUid): can recover/reset Admin auth_ticket and admin_vault when locked out; Attacker denied", async () => {
  await seedAcademyFixture();
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("auth_tickets").doc(ADMIN_TICKET_HASH).delete();
    await db.collection("users").doc(ADMIN_UID).delete();
  });

  const ownerDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const attackerDb = testEnv.authenticatedContext(ATTACKER_UID).firestore();
  const newAdminHash = sha256Hex("rizwan.admin:Rizwan@786");
  const now = new Date();

  await assertFails(
    attackerDb.collection("auth_tickets").doc(newAdminHash).set({
      ticketHash: newAdminHash,
      accountId: "acc_admin_main",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      displayName: "Rogue",
      role: "ADMIN",
      teacherId: "",
      assignedClassIds: [],
      linkedStudentIds: [],
      isActive: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    ownerDb.collection("auth_tickets").doc(newAdminHash).set({
      ticketHash: newAdminHash,
      accountId: "acc_admin_main",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      displayName: "Nazim-e-Aala",
      role: "ADMIN",
      teacherId: "",
      assignedClassIds: [],
      linkedStudentIds: [],
      isActive: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    ownerDb.collection("admin_vault").doc("acc_admin_main").set({
      accountId: "acc_admin_main",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      name: "Nazim-e-Aala",
      username: "rizwan.admin",
      password: "Rizwan@786",
      email: "admin@hafizquranacademy.edu",
      phone: "03707304820",
      role: "ADMIN",
      teacherId: "",
      assignedClassIds: "",
      linkedStudentIds: "",
      ticketHash: newAdminHash,
      isActive: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    ownerDb.collection("users").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      displayName: "Nazim-e-Aala",
      role: "ADMIN",
      ticketHash: newAdminHash,
      academyId: ACADEMY_ID,
      teacherId: "",
      assignedClassIds: [],
      linkedStudentIds: [],
      createdAt: now,
      updatedAt: now,
    })
  );
});

// 11. Namaz Logs & Madni Qaida Logs CRUD (Admin & Assigned Teacher write; Parent read-only; Cross-Teacher & Parent write denied)
test("Assigned Teacher & Admin: full CRUD on namaz_logs and madni_qaida_logs; Parent read-only & cross-teacher denied", async () => {
  await seedAcademyFixture();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();
  const otherParentDb = testEnv.authenticatedContext(OTHER_PARENT_UID).firestore();
  const now = new Date();

  // Teacher creates Namaz log + updates student.recentNamazIds
  await assertSucceeds(
    teacherDb.collection("namaz_logs").doc("namaz_01").set({
      logId: "namaz_01",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      date: "2026-10-26",
      classId: CLASS_1_ID,
      studentId: STUDENT_1_ID,
      studentName: "Muhammad Bilal Farooq",
      admissionNumber: "HQA-26-0101",
      teacherId: "tchr_1",
      teacherName: "Qari Abdullah",
      prayerName: "Zuhr",
      duaOrSurahTopic: "Sana & Tashahhud",
      rating: "EXCELLENT",
      wuduAndPostureNotes: "Proper Wudu & Qiyam",
      teacherRemarks: "Very attentive",
      nextTarget: "Dua-e-Qunoot",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    teacherDb.collection("students").doc(STUDENT_1_ID).update({
      recentNamazIds: ["namaz_01"],
      updatedAt: now,
    })
  );

  // Linked Parent can read child's Namaz log, Other Parent denied, Parent cannot write
  await assertSucceeds(parentDb.collection("namaz_logs").doc("namaz_01").get());
  await assertFails(otherParentDb.collection("namaz_logs").doc("namaz_01").get());
  await assertFails(
    parentDb.collection("namaz_logs").doc("namaz_01").update({
      rating: "MISSED",
      updatedAt: new Date(),
    })
  );

  // Teacher creates Madni Qaida log + updates student.recentQaidaIds, edits it, Admin can delete
  await assertSucceeds(
    teacherDb.collection("madni_qaida_logs").doc("qaida_01").set({
      logId: "qaida_01",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      date: "2026-10-26",
      classId: CLASS_1_ID,
      studentId: STUDENT_1_ID,
      studentName: "Muhammad Bilal Farooq",
      admissionNumber: "HQA-26-0101",
      teacherId: "tchr_1",
      teacherName: "Qari Abdullah",
      lessonNumber: 6,
      lessonTitle: "Lesson 6: Harkat & Tanween",
      pageNumber: 14,
      linesCovered: "Lines 1-6",
      rating: "VERY_GOOD",
      revisionSummary: "Lesson 5 good",
      mistakesCount: 1,
      teacherRemarks: "Makharij clear",
      nextTarget: "Page 15 full",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    teacherDb.collection("students").doc(STUDENT_1_ID).update({
      recentQaidaIds: ["qaida_01"],
      updatedAt: now,
    })
  );

  await assertSucceeds(
    teacherDb.collection("madni_qaida_logs").doc("qaida_01").update({
      mistakesCount: 0,
      rating: "EXCELLENT",
      updatedAt: new Date(),
    })
  );

  await assertSucceeds(parentDb.collection("madni_qaida_logs").doc("qaida_01").get());
  await assertFails(otherParentDb.collection("madni_qaida_logs").doc("qaida_01").get());

  await assertSucceeds(teacherDb.collection("namaz_logs").doc("namaz_01").delete());
  await assertSucceeds(adminDb.collection("madni_qaida_logs").doc("qaida_01").delete());
});

// 12. Leave Requests: Parent Submit -> Teacher/Admin Approve/Reject -> Terminal State Lock
test("Leave Requests: Parent can submit PENDING leave; Teacher/Admin can approve; self-approve and cross-parent denied", async () => {
  await seedAcademyFixture();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();
  const otherParentDb = testEnv.authenticatedContext(OTHER_PARENT_UID).firestore();
  const now = new Date();

  // Parent CANNOT self-approve on create
  await assertFails(
    parentDb.collection("leave_requests").doc("leave_forged_1").set({
      leaveId: "leave_forged_1",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      studentId: STUDENT_1_ID,
      studentName: "Muhammad Bilal Farooq",
      admissionNumber: "HQA-26-0101",
      classId: CLASS_1_ID,
      className: "Hifz Halaqah 1",
      teacherId: "tchr_1",
      parentUid: PARENT_UID,
      parentName: "Farooq Ahmed",
      leaveType: "Sick / Medical",
      fromDate: "2026-10-27",
      toDate: "2026-10-28",
      reason: "Fever",
      status: "APPROVED",
      reviewerName: "Fake",
      reviewerRole: "TEACHER",
      reviewedDate: "2026-10-27",
      reviewerRemarks: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Parent submits valid PENDING leave request & attaches ID to student.recentLeaveIds
  await assertSucceeds(
    parentDb.collection("leave_requests").doc("leave_01").set({
      leaveId: "leave_01",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      studentId: STUDENT_1_ID,
      studentName: "Muhammad Bilal Farooq",
      admissionNumber: "HQA-26-0101",
      classId: CLASS_1_ID,
      className: "Hifz Halaqah 1",
      teacherId: "tchr_1",
      parentUid: PARENT_UID,
      parentName: "Farooq Ahmed",
      leaveType: "Sick / Medical",
      fromDate: "2026-10-27",
      toDate: "2026-10-28",
      reason: "High fever and doctor visit",
      status: "PENDING",
      reviewerName: "",
      reviewerRole: "",
      reviewedDate: "",
      reviewerRemarks: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    parentDb.collection("students").doc(STUDENT_1_ID).update({
      recentLeaveIds: ["leave_01"],
      updatedAt: now,
    })
  );

  // Parent can list own leave requests; Other Parent cannot read
  await assertSucceeds(
    parentDb.collection("leave_requests").where("parentUid", "==", PARENT_UID).get()
  );
  await assertFails(otherParentDb.collection("leave_requests").doc("leave_01").get());

  // Teacher approves PENDING leave
  await assertSucceeds(
    teacherDb.collection("leave_requests").doc("leave_01").update({
      status: "APPROVED",
      reviewerName: "Qari Abdullah",
      reviewerRole: "TEACHER",
      reviewedDate: "2026-10-27",
      reviewerRemarks: "Get well soon InshaAllah",
      updatedAt: new Date(),
    })
  );

  // Terminal state lock: Teacher cannot mutate once APPROVED, and Parent cannot delete once APPROVED
  await assertFails(
    teacherDb.collection("leave_requests").doc("leave_01").update({
      status: "REJECTED",
      updatedAt: new Date(),
    })
  );
  await assertFails(parentDb.collection("leave_requests").doc("leave_01").delete());

  // Admin can delete any leave request, and Parent can cancel a PENDING one
  await assertSucceeds(
    parentDb.collection("leave_requests").doc("leave_02").set({
      leaveId: "leave_02",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      studentId: STUDENT_1_ID,
      studentName: "Muhammad Bilal Farooq",
      admissionNumber: "HQA-26-0101",
      classId: CLASS_1_ID,
      className: "Hifz Halaqah 1",
      teacherId: "tchr_1",
      parentUid: PARENT_UID,
      parentName: "Farooq Ahmed",
      leaveType: "Family Emergency",
      fromDate: "2026-10-29",
      toDate: "2026-10-29",
      reason: "Urgent family travel",
      status: "PENDING",
      reviewerName: "",
      reviewerRole: "",
      reviewedDate: "",
      reviewerRemarks: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(parentDb.collection("leave_requests").doc("leave_02").delete());
  await assertSucceeds(adminDb.collection("leave_requests").doc("leave_01").delete());
});

test("Exams management: Admin full CRUD; Assigned Teacher create/edit exams & upload marks for assigned class ONLY (no delete/cross-class); Parent read own child only", async () => {
  await seedAcademyFixture();

  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "mra788915@gmail.com", email_verified: true }).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();
  const otherParentDb = testEnv.authenticatedContext(OTHER_PARENT_UID).firestore();
  const now = new Date();

  const validExam = {
    examId: "exm_final_1",
    academyId: ACADEMY_ID,
    adminUid: ADMIN_UID,
    title: "Annual Final Hifz Exam",
    examType: "FINAL_EXAM",
    subjectName: "Complete Hifz & Tajweed",
    classId: CLASS_1_ID,
    className: "Hifz Halaqah 1",
    academicTerm: "2026-2027",
    examDate: "2026-12-15",
    totalMarks: 100,
    passingMarks: 40,
    instructions: "Oral & Tajweed final evaluation.",
    createdByAdminName: "Nazim-e-Aala",
    createdAt: now,
    updatedAt: now,
  };

  // Parent CANNOT create exams; Teacher CANNOT create exams for unassigned CLASS_2_ID or with forged adminUid
  await assertFails(parentDb.collection("exams").doc("exm_parent_fake").set({ ...validExam, examId: "exm_parent_fake" }));
  await assertFails(
    teacherDb.collection("exams").doc("exm_teacher_unassigned").set({
      ...validExam,
      examId: "exm_teacher_unassigned",
      classId: CLASS_2_ID,
      className: "Nazra Basic",
    })
  );
  await assertFails(
    teacherDb.collection("exams").doc("exm_teacher_rogue_uid").set({
      ...validExam,
      examId: "exm_teacher_rogue_uid",
      adminUid: TEACHER_UID,
    })
  );

  // Admin creates exam & links to directory
  await assertSucceeds(adminDb.collection("exams").doc("exm_final_1").set(validExam));
  await assertSucceeds(adminDb.collection("academies").doc(ACADEMY_ID).update({ examIds: ["exm_final_1"], updatedAt: now }));

  // Assigned Teacher CAN create Test/Mid/Final Exam for CLASS_1_ID and append to academies.examIds
  const teacherCreatedTest = {
    ...validExam,
    examId: "exm_teacher_test_1",
    title: "Weekly Tajweed Quiz",
    examType: "TEST",
    totalMarks: 50,
    passingMarks: 20,
    createdByAdminName: "Qari Abdullah (Ustadh)",
  };
  await assertSucceeds(teacherDb.collection("exams").doc("exm_teacher_test_1").set(teacherCreatedTest));
  await assertSucceeds(
    teacherDb.collection("academies").doc(ACADEMY_ID).update({
      examIds: ["exm_teacher_test_1", "exm_final_1"],
      updatedAt: new Date(),
    })
  );

  // Teacher CANNOT drop existing examIds or modify bank/payment fields on academy directory
  await assertFails(
    teacherDb.collection("academies").doc(ACADEMY_ID).update({
      examIds: ["exm_teacher_test_1"],
      updatedAt: new Date(),
    })
  );
  await assertFails(
    teacherDb.collection("academies").doc(ACADEMY_ID).update({
      easyPaisaNumber: "03999999999",
      updatedAt: new Date(),
    })
  );

  // Teacher & Parent CAN read exam
  await assertSucceeds(teacherDb.collection("exams").doc("exm_final_1").get());
  await assertSucceeds(parentDb.collection("exams").doc("exm_final_1").get());

  // Assigned Teacher CAN update exam details in CLASS_1_ID, CANNOT move exam to CLASS_2_ID or delete any exam
  await assertSucceeds(
    teacherDb.collection("exams").doc("exm_teacher_test_1").update({
      title: "Weekly Tajweed & Makharij Test",
      totalMarks: 60,
      updatedAt: new Date(),
    })
  );
  await assertFails(
    teacherDb.collection("exams").doc("exm_teacher_test_1").update({
      classId: CLASS_2_ID,
      updatedAt: new Date(),
    })
  );
  await assertFails(teacherDb.collection("exams").doc("exm_final_1").delete());
  await assertFails(teacherDb.collection("exams").doc("exm_teacher_test_1").delete());

  const validMark = {
    markId: "mark_exm_final_1_std_1",
    academyId: ACADEMY_ID,
    adminUid: ADMIN_UID,
    examId: "exm_final_1",
    examTitle: "Annual Final Hifz Exam",
    examType: "FINAL_EXAM",
    subjectName: "Complete Hifz & Tajweed",
    examDate: "2026-12-15",
    academicTerm: "2026-2027",
    classId: CLASS_1_ID,
    className: "Hifz Halaqah 1",
    studentId: STUDENT_1_ID,
    studentName: "Muhammad Bilal Farooq",
    admissionNumber: "HQA-26-0101",
    obtainedMarks: 94,
    totalMarks: 100,
    passingMarks: 40,
    grade: "A+ (Mumtaz)",
    isAbsent: false,
    remarks: "MashaAllah top position.",
    gradedByTeacherId: "tchr_1",
    gradedByTeacherName: "Qari Abdullah",
    createdAt: now,
    updatedAt: now,
  };

  // Teacher CANNOT upload mark for unassigned class
  await assertFails(
    teacherDb.collection("exam_marks").doc("mark_exm_final_1_std_2").set({
      ...validMark,
      markId: "mark_exm_final_1_std_2",
      classId: CLASS_2_ID,
      studentId: STUDENT_2_ID,
    })
  );

  // Assigned Teacher CAN upload mark for CLASS_1_ID & attach ID to student.recentExamMarkIds
  await assertSucceeds(teacherDb.collection("exam_marks").doc("mark_exm_final_1_std_1").set(validMark));
  await assertSucceeds(
    teacherDb.collection("students").doc(STUDENT_1_ID).update({
      recentExamMarkIds: ["mark_exm_final_1_std_1"],
      updatedAt: now,
    })
  );

  // Assigned Teacher CAN update marks fields ONLY
  await assertSucceeds(
    teacherDb.collection("exam_marks").doc("mark_exm_final_1_std_1").update({
      obtainedMarks: 96,
      grade: "A+ (Mumtaz)",
      remarks: "Revised after Tajweed verification",
      updatedAt: new Date(),
    })
  );

  // Teacher CANNOT exceed totalMarks, alter totalMarks, or delete exam_marks
  await assertFails(
    teacherDb.collection("exam_marks").doc("mark_exm_final_1_std_1").update({
      obtainedMarks: 150,
      updatedAt: new Date(),
    })
  );
  await assertFails(
    teacherDb.collection("exam_marks").doc("mark_exm_final_1_std_1").update({
      totalMarks: 200,
      updatedAt: new Date(),
    })
  );
  await assertFails(teacherDb.collection("exam_marks").doc("mark_exm_final_1_std_1").delete());

  // Linked Parent CAN read own child mark, CANNOT read other child mark, CANNOT write marks
  await assertSucceeds(parentDb.collection("exam_marks").doc("mark_exm_final_1_std_1").get());
  await assertFails(otherParentDb.collection("exam_marks").doc("mark_exm_final_1_std_1").get());
  await assertFails(
    parentDb.collection("exam_marks").doc("mark_exm_final_1_std_1").update({
      obtainedMarks: 100,
      updatedAt: new Date(),
    })
  );

  // Admin CAN update exam and delete mark & both exams
  await assertSucceeds(adminDb.collection("exams").doc("exm_final_1").update({ title: "Annual Final Hifz Exam (Updated)", updatedAt: new Date() }));
  await assertSucceeds(adminDb.collection("exam_marks").doc("mark_exm_final_1_std_1").delete());
  await assertSucceeds(adminDb.collection("exams").doc("exm_final_1").delete());
  await assertSucceeds(adminDb.collection("exams").doc("exm_teacher_test_1").delete());
});

// 20. Real-Time Cross-Portal Notifications (Strict Role, Class & Child Privacy Isolation)
test("Notifications: Parent leave alert notifies Admin & Teacher; Teacher notifies assigned class only; cross-child & tampering denied", async () => {
  await seedAcademyFixture();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "mra788915@gmail.com", email_verified: true }).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();
  const otherParentDb = testEnv.authenticatedContext(OTHER_PARENT_UID).firestore();
  const now = new Date();

  const parentLeaveNotif = {
    notificationId: "notif_leave_req_1",
    academyId: ACADEMY_ID,
    adminUid: ADMIN_UID,
    title: "New Leave Request: Muhammad Bilal Farooq",
    message: "Sick / Medical (2026-11-22 to 2026-11-23)",
    category: "LEAVE_REQUEST",
    targetRoles: ["ADMIN", "TEACHER"],
    targetStudentId: STUDENT_1_ID,
    targetClassId: CLASS_1_ID,
    targetTeacherId: "tchr_1",
    actorRole: "PARENT",
    actorName: "Farooq Ahmed",
    actorUid: PARENT_UID,
    createdAt: now,
    updatedAt: now,
  };

  // Linked Parent CAN emit leave request notification for own child -> Admin & Teacher
  await assertSucceeds(adminDb.collection("notifications").doc("notif_bootstrap_check").get());
  await assertSucceeds(parentDb.collection("notifications").doc("notif_leave_req_1").set(parentLeaveNotif));

  // Parent CANNOT emit notification for another family's child or forge actorRole
  await assertFails(
    parentDb.collection("notifications").doc("notif_forged_child").set({
      ...parentLeaveNotif,
      notificationId: "notif_forged_child",
      targetStudentId: STUDENT_2_ID,
    })
  );
  await assertFails(
    parentDb.collection("notifications").doc("notif_forged_role").set({
      ...parentLeaveNotif,
      notificationId: "notif_forged_role",
      actorRole: "ADMIN",
    })
  );

  // Admin & Assigned Teacher can list and read Leave Notification; Other Parent denied
  await assertSucceeds(adminDb.collection("notifications").where("adminUid", "==", ADMIN_UID).get());
  await assertSucceeds(
    teacherDb.collection("notifications")
      .where("academyId", "==", ACADEMY_ID)
      .where("targetClassId", "==", CLASS_1_ID)
      .where("targetRoles", "array-contains", "TEACHER")
      .get()
  );
  await assertSucceeds(
    teacherDb.collection("notifications")
      .where("academyId", "==", ACADEMY_ID)
      .where("targetTeacherId", "==", "tchr_1")
      .where("targetRoles", "array-contains", "TEACHER")
      .get()
  );
  await assertFails(otherParentDb.collection("notifications").doc("notif_leave_req_1").get());

  // Teacher marks attendance / daily log -> notifies Admin & Parent for assigned CLASS_1_ID
  const teacherAttendanceNotif = {
    notificationId: "notif_att_std_1",
    academyId: ACADEMY_ID,
    adminUid: ADMIN_UID,
    title: "Attendance Marked: PRESENT",
    message: "Muhammad Bilal Farooq marked PRESENT for 2026-11-22",
    category: "ATTENDANCE",
    targetRoles: ["ADMIN", "PARENT"],
    targetStudentId: STUDENT_1_ID,
    targetClassId: CLASS_1_ID,
    targetTeacherId: "tchr_1",
    actorRole: "TEACHER",
    actorName: "Qari Abdullah",
    actorUid: TEACHER_UID,
    createdAt: now,
    updatedAt: now,
  };
  await assertSucceeds(teacherDb.collection("notifications").doc("notif_att_std_1").set(teacherAttendanceNotif));

  // Teacher CANNOT emit notification for unassigned class CLASS_2_ID
  await assertFails(
    teacherDb.collection("notifications").doc("notif_unassigned_cls").set({
      ...teacherAttendanceNotif,
      notificationId: "notif_unassigned_cls",
      targetClassId: CLASS_2_ID,
      targetStudentId: STUDENT_2_ID,
    })
  );

  // Linked Parent CAN list own child notifications & Academy broadcasts; Other Parent CANNOT list STUDENT_1_ID notifications
  await assertSucceeds(
    parentDb.collection("notifications")
      .where("academyId", "==", ACADEMY_ID)
      .where("targetStudentId", "==", STUDENT_1_ID)
      .where("targetRoles", "array-contains", "PARENT")
      .get()
  );
  await assertSucceeds(
    parentDb.collection("notifications")
      .where("academyId", "==", ACADEMY_ID)
      .where("targetClassId", "==", "")
      .where("targetTeacherId", "==", "")
      .where("targetStudentId", "==", "")
      .where("targetRoles", "array-contains", "PARENT")
      .get()
  );
  await assertFails(
    otherParentDb.collection("notifications")
      .where("academyId", "==", ACADEMY_ID)
      .where("targetStudentId", "==", STUDENT_1_ID)
      .where("targetRoles", "array-contains", "PARENT")
      .get()
  );

  // Notifications are immutable (no update) and cannot be deleted by Teacher or Parent
  await assertFails(
    teacherDb.collection("notifications").doc("notif_att_std_1").update({ title: "Tampered" })
  );
  await assertFails(teacherDb.collection("notifications").doc("notif_att_std_1").delete());
  await assertFails(parentDb.collection("notifications").doc("notif_leave_req_1").delete());

  // Admin can post academy-wide broadcast and clean up notifications
  await assertSucceeds(
    adminDb.collection("notifications").doc("notif_broadcast_1").set({
      notificationId: "notif_broadcast_1",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      title: "Academy Holiday Notice",
      message: "Friday Jummah special program at 10 AM.",
      category: "ANNOUNCEMENT",
      targetRoles: ["ADMIN", "TEACHER", "PARENT"],
      targetStudentId: "",
      targetClassId: "",
      targetTeacherId: "",
      actorRole: "ADMIN",
      actorName: "Nazim-e-Aala",
      actorUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(adminDb.collection("notifications").doc("notif_leave_req_1").delete());
  await assertSucceeds(adminDb.collection("notifications").doc("notif_att_std_1").delete());
  await assertSucceeds(adminDb.collection("notifications").doc("notif_broadcast_1").delete());
});

// 21. Single-Field Notification Scopes (Zero Composite Index Push Sync)
test("Notifications recipientScopes: single-field broadcast queries succeed and forged scopes are denied", async () => {
  await seedAcademyFixture();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "mra788915@gmail.com", email_verified: true }).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();
  const otherParentDb = testEnv.authenticatedContext(OTHER_PARENT_UID).firestore();
  const now = new Date();

  const validBroadcast = {
    notificationId: "notif_scope_broadcast",
    academyId: ACADEMY_ID,
    adminUid: ADMIN_UID,
    title: "Notice: Academy Ramzan Schedule",
    message: "Morning Halaqah starts at 7:30 AM.",
    category: "ANNOUNCEMENT",
    targetRoles: ["ADMIN", "TEACHER", "PARENT"],
    targetStudentId: "",
    targetClassId: "",
    targetTeacherId: "",
    recipientScopes: [
      `${ACADEMY_ID}_ADMIN`,
      `${ACADEMY_ID}_BROADCAST_TEACHER`,
      `${ACADEMY_ID}_BROADCAST_PARENT`,
    ],
    actorRole: "ADMIN",
    actorName: "Nazim-e-Aala",
    actorUid: ADMIN_UID,
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(adminDb.collection("notifications").doc("notif_scope_broadcast").set(validBroadcast));

  // Teacher & Parent can run single-field array-contains queries (zero composite index required)
  await assertSucceeds(
    teacherDb.collection("notifications")
      .where("recipientScopes", "array-contains", `${ACADEMY_ID}_BROADCAST_TEACHER`)
      .get()
  );
  await assertSucceeds(
    parentDb.collection("notifications")
      .where("recipientScopes", "array-contains", `${ACADEMY_ID}_BROADCAST_PARENT`)
      .get()
  );
  await assertSucceeds(
    otherParentDb.collection("notifications")
      .where("recipientScopes", "array-contains", `${ACADEMY_ID}_BROADCAST_PARENT`)
      .get()
  );

  // Forged broadcast scope on a student-targeted notification MUST fail
  await assertFails(
    adminDb.collection("notifications").doc("notif_forged_scope").set({
      ...validBroadcast,
      notificationId: "notif_forged_scope",
      targetStudentId: STUDENT_1_ID,
      recipientScopes: [`${ACADEMY_ID}_BROADCAST_PARENT`],
    })
  );

  // Clean up
  await assertSucceeds(adminDb.collection("notifications").doc("notif_scope_broadcast").delete());
});

// 22. Online Classes (Role & Class-Scoped CRUD + Parent Join Access)
test("Online Classes: Admin & Assigned Teacher manage own class sessions; Enrolled Parent reads; Unassigned Teacher & Other Parent denied", async () => {
  await seedAcademyFixture();
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("classes").doc(CLASS_2_ID).set({
      classId: CLASS_2_ID,
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      name: "Hifz Halaqah 2",
      section: "Evening",
      roomNumber: "Room B",
      capacity: 15,
      assignedTeacherId: "tchr_2",
      assignedTeacherName: "Hafiz Usman",
      scheduleInfo: "Mon-Sat",
      isActive: true,
      studentIds: [STUDENT_2_ID],
      createdAt: new Date("2026-10-01T08:00:00Z"),
      updatedAt: new Date("2026-10-01T08:00:00Z"),
    });
  });
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "mra788915@gmail.com", email_verified: true }).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();
  const otherParentDb = testEnv.authenticatedContext(OTHER_PARENT_UID).firestore();
  const now = new Date();

  const teacherSession = {
    sessionId: "oc_teacher_live_1",
    academyId: ACADEMY_ID,
    adminUid: ADMIN_UID,
    title: "Live Morning Hifz Revision",
    classId: CLASS_1_ID,
    className: "Hifz Halaqah 1",
    teacherId: "tchr_1",
    teacherName: "Qari Abdullah",
    platform: "GOOGLE_MEET",
    meetingLink: "https://meet.google.com/hqa-live-one",
    meetingCode: "hqa-live-one",
    scheduledDate: "2026-11-23",
    startTime: "08:00 AM",
    endTime: "09:15 AM",
    topicDescription: "Sabaq & Sabqi hearing",
    status: "SCHEDULED",
    createdByRole: "TEACHER",
    createdByName: "Qari Abdullah",
    createdAt: now,
    updatedAt: now,
  };

  // Assigned Teacher CAN create online class for assigned CLASS_1_ID
  await assertSucceeds(teacherDb.collection("online_classes").doc("oc_teacher_live_1").set(teacherSession));

  // Teacher CANNOT create online class for unassigned CLASS_2_ID
  await assertFails(
    teacherDb.collection("online_classes").doc("oc_unassigned_2").set({
      ...teacherSession,
      sessionId: "oc_unassigned_2",
      classId: CLASS_2_ID,
    })
  );

  // Assigned Teacher CAN update status to LIVE_NOW for own class
  await assertSucceeds(
    teacherDb.collection("online_classes").doc("oc_teacher_live_1").update({
      status: "LIVE_NOW",
      updatedAt: new Date(),
    })
  );

  // Teacher CANNOT tamper immutable classId or adminUid
  await assertFails(
    teacherDb.collection("online_classes").doc("oc_teacher_live_1").update({
      classId: CLASS_2_ID,
      updatedAt: new Date(),
    })
  );

  // Enrolled Parent CAN read & list CLASS_1_ID online classes, CANNOT edit or delete
  await assertSucceeds(parentDb.collection("online_classes").doc("oc_teacher_live_1").get());
  await assertSucceeds(parentDb.collection("online_classes").where("classId", "==", CLASS_1_ID).get());
  await assertFails(
    parentDb.collection("online_classes").doc("oc_teacher_live_1").update({
      status: "CANCELLED",
      updatedAt: new Date(),
    })
  );
  await assertFails(parentDb.collection("online_classes").doc("oc_teacher_live_1").delete());

  // Other Parent (enrolled only in CLASS_2_ID) CANNOT read or list CLASS_1_ID online classes
  await assertFails(otherParentDb.collection("online_classes").doc("oc_teacher_live_1").get());
  await assertFails(otherParentDb.collection("online_classes").where("classId", "==", CLASS_1_ID).get());

  // Admin CAN create for CLASS_2_ID and delete sessions
  await assertSucceeds(
    adminDb.collection("online_classes").doc("oc_admin_cls2").set({
      ...teacherSession,
      sessionId: "oc_admin_cls2",
      classId: CLASS_2_ID,
      className: "Hifz Halaqah 2",
      createdByRole: "ADMIN",
      createdByName: "Nazim-e-Aala",
    })
  );
  await assertSucceeds(adminDb.collection("online_classes").doc("oc_admin_cls2").get());
  await assertSucceeds(teacherDb.collection("online_classes").doc("oc_teacher_live_1").delete());
  await assertSucceeds(adminDb.collection("online_classes").doc("oc_admin_cls2").delete());
});

// 23. In-App Live Classroom (HQA Live Room): Room State, Participants, Chat, Whiteboard & WebRTC Signals
test("In-App Live Classroom: class members collaborate securely; Host controls board/state; Cross-class users denied", async () => {
  await seedAcademyFixture();
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("classes").doc(CLASS_2_ID).set({
      classId: CLASS_2_ID,
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      name: "Hifz Halaqah 2",
      section: "Evening",
      roomNumber: "Room B",
      capacity: 15,
      assignedTeacherId: "tchr_2",
      assignedTeacherName: "Hafiz Usman",
      scheduleInfo: "Mon-Sat",
      isActive: true,
      studentIds: [STUDENT_2_ID],
      createdAt: new Date("2026-10-01T08:00:00Z"),
      updatedAt: new Date("2026-10-01T08:00:00Z"),
    });
  });

  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();
  const otherParentDb = testEnv.authenticatedContext(OTHER_PARENT_UID).firestore();
  const now = new Date();
  const sessionId = "oc_inapp_hifz_1";

  // Teacher creates IN_APP_LIVE session for CLASS_1_ID
  await assertSucceeds(
    teacherDb.collection("online_classes").doc(sessionId).set({
      sessionId,
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      title: "HQA Live Hifz Circle",
      classId: CLASS_1_ID,
      className: "Hifz Halaqah 1",
      teacherId: "tchr_1",
      teacherName: "Qari Abdullah",
      platform: "IN_APP_LIVE",
      meetingLink: `https://live.hafizquranacademy.edu/room/${sessionId}`,
      meetingCode: "HQA-HIFZ01",
      scheduledDate: "2026-11-26",
      startTime: "04:00 PM",
      endTime: "05:00 PM",
      topicDescription: "Built-in live video Halaqah",
      status: "LIVE_NOW",
      createdByRole: "TEACHER",
      createdByName: "Qari Abdullah",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Teacher (Host) sets Room State (Sabaq Spotlight); Enrolled Parent CANNOT overwrite Room State
  const roomRef = (db) => db.collection("online_classes").doc(sessionId).collection("room_state").doc("current");
  await assertSucceeds(
    roomRef(teacherDb).set({
      sessionId,
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      classId: CLASS_1_ID,
      sabaqTitle: "Surah Maryam • Ayat 1-15",
      sabaqFocusText: "Focus on Madd-e-Mutassil and Tafkheem.",
      recitationMode: "SABAQ",
      activeSpeakerUid: TEACHER_UID,
      activeSpeakerName: "Qari Abdullah",
      teacherMuteEpoch: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    roomRef(parentDb).update({
      sabaqTitle: "Hijacked",
      updatedAt: new Date(),
    })
  );
  await assertSucceeds(roomRef(parentDb).get());
  await assertFails(roomRef(otherParentDb).get());

  // Teacher and Enrolled Parent join Participants; Parent CANNOT spoof another UID or cross-class join
  await assertSucceeds(
    teacherDb.collection("online_classes").doc(sessionId).collection("participants").doc(TEACHER_UID).set({
      participantUid: TEACHER_UID,
      sessionId,
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      classId: CLASS_1_ID,
      displayName: "Qari Abdullah",
      role: "TEACHER",
      linkedStudentIds: [],
      isMicOn: true,
      isCamOn: true,
      isHandRaised: false,
      isPresentInRoom: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    parentDb.collection("online_classes").doc(sessionId).collection("participants").doc(PARENT_UID).set({
      participantUid: PARENT_UID,
      sessionId,
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      classId: CLASS_1_ID,
      displayName: "Farooq Ahmed",
      role: "PARENT",
      linkedStudentIds: [STUDENT_1_ID],
      isMicOn: false,
      isCamOn: true,
      isHandRaised: true,
      isPresentInRoom: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    otherParentDb.collection("online_classes").doc(sessionId).collection("participants").doc(OTHER_PARENT_UID).set({
      participantUid: OTHER_PARENT_UID,
      sessionId,
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      classId: CLASS_1_ID,
      displayName: "Asadullah Khan",
      role: "PARENT",
      linkedStudentIds: [STUDENT_2_ID],
      isMicOn: false,
      isCamOn: false,
      isHandRaised: false,
      isPresentInRoom: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    parentDb.collection("online_classes").doc(sessionId).collection("participants").where("classId", "==", CLASS_1_ID).get()
  );

  // Live Chat Messages: Enrolled Parent & Teacher can post; Other Parent denied
  await assertSucceeds(
    parentDb.collection("online_classes").doc(sessionId).collection("messages").doc("msg_1").set({
      msgId: "msg_1",
      sessionId,
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      classId: CLASS_1_ID,
      senderUid: PARENT_UID,
      senderName: "Farooq Ahmed",
      senderRole: "PARENT",
      messageText: "Assalamu Alaikum Ustadh ji, Bilal is ready.",
      messageType: "CHAT",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    otherParentDb.collection("online_classes").doc(sessionId).collection("messages").doc("msg_bad").set({
      msgId: "msg_bad",
      sessionId,
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      classId: CLASS_1_ID,
      senderUid: OTHER_PARENT_UID,
      senderName: "Intruder",
      senderRole: "PARENT",
      messageText: "Hello",
      messageType: "CHAT",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Whiteboard Chalkboard: Teacher draws stroke; Parent can read/list but CANNOT draw
  await assertSucceeds(
    teacherDb.collection("online_classes").doc(sessionId).collection("whiteboard").doc("stk_1").set({
      strokeId: "stk_1",
      sessionId,
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      classId: CLASS_1_ID,
      authorUid: TEACHER_UID,
      colorHex: "#FDE68A",
      strokeWidth: 6,
      points: "0.10,0.20;0.40,0.50;0.75,0.65",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    parentDb.collection("online_classes").doc(sessionId).collection("whiteboard").where("classId", "==", CLASS_1_ID).get()
  );
  await assertFails(
    parentDb.collection("online_classes").doc(sessionId).collection("whiteboard").doc("stk_parent").set({
      strokeId: "stk_parent",
      sessionId,
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      classId: CLASS_1_ID,
      authorUid: PARENT_UID,
      colorHex: "#FFFFFF",
      strokeWidth: 4,
      points: "0.1,0.1;0.9,0.9",
      createdAt: now,
      updatedAt: now,
    })
  );

  // WebRTC Signals: Teacher sends OFFER to Parent; Parent queries own `toUid`; Other Parent denied
  await assertSucceeds(
    teacherDb.collection("online_classes").doc(sessionId).collection("signals").doc("sig_1").set({
      signalId: "sig_1",
      sessionId,
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      classId: CLASS_1_ID,
      fromUid: TEACHER_UID,
      toUid: PARENT_UID,
      signalType: "OFFER",
      sdp: "v=0\r\no=- 123 2 IN IP4 127.0.0.1\r\n",
      sdpMid: "",
      sdpMLineIndex: -1,
      candidate: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    parentDb.collection("online_classes").doc(sessionId).collection("signals").where("toUid", "==", PARENT_UID).get()
  );
  await assertFails(
    otherParentDb.collection("online_classes").doc(sessionId).collection("signals").doc("sig_1").get()
  );
  await assertFails(
    otherParentDb.collection("online_classes").doc(sessionId).collection("signals").where("toUid", "==", PARENT_UID).get()
  );

  // Clean up
  await assertSucceeds(teacherDb.collection("online_classes").doc(sessionId).collection("signals").doc("sig_1").delete());
  await assertSucceeds(teacherDb.collection("online_classes").doc(sessionId).collection("whiteboard").doc("stk_1").delete());
  await assertSucceeds(teacherDb.collection("online_classes").doc(sessionId).collection("messages").doc("msg_1").delete());
  await assertSucceeds(parentDb.collection("online_classes").doc(sessionId).collection("participants").doc(PARENT_UID).delete());
  await assertSucceeds(teacherDb.collection("online_classes").doc(sessionId).collection("participants").doc(TEACHER_UID).delete());
  await assertSucceeds(roomRef(teacherDb).delete());
  await assertSucceeds(teacherDb.collection("online_classes").doc(sessionId).delete());
});

// 24. Academy Holidays (Admin full CRUD; Enrolled Teachers & Parents read/list within Academy; Non-Admin writes & Outsiders denied)
test("Academy Holidays: Admin CRUD allowed; Enrolled Teacher & Parent read; Non-Admin write & Outsider denied", async () => {
  await seedAcademyFixture();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext("outsider_uid_999").firestore();
  const now = new Date();
  const holidayId = "hol_eid_milad_1";

  // Admin creates Academy Holiday
  await assertSucceeds(
    adminDb.collection("holidays").doc(holidayId).set({
      holidayId,
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      date: "2026-12-05",
      title: "Annual Seerat Conference Break",
      reason: "Academy closed for annual Seerat-un-Nabi conference and Tarbiyah gathering.",
      holidayType: "ISLAMIC_FESTIVAL",
      createdByName: "Principal",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Teacher & Parent can get and list within academy
  await assertSucceeds(teacherDb.collection("holidays").doc(holidayId).get());
  await assertSucceeds(teacherDb.collection("holidays").where("academyId", "==", ACADEMY_ID).get());
  await assertSucceeds(parentDb.collection("holidays").doc(holidayId).get());
  await assertSucceeds(parentDb.collection("holidays").where("academyId", "==", ACADEMY_ID).get());

  // Outsider denied read/list
  await assertFails(outsiderDb.collection("holidays").doc(holidayId).get());
  await assertFails(outsiderDb.collection("holidays").where("academyId", "==", ACADEMY_ID).get());

  // Teacher & Parent cannot create, update, or delete holidays
  await assertFails(
    teacherDb.collection("holidays").doc("hol_teacher_bad").set({
      holidayId: "hol_teacher_bad",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      date: "2026-12-06",
      title: "Fake Break",
      reason: "Unauthorized teacher break",
      holidayType: "ACADEMY_BREAK",
      createdByName: "Teacher",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    parentDb.collection("holidays").doc(holidayId).update({
      reason: "Modified by parent",
      updatedAt: new Date(),
    })
  );
  await assertFails(parentDb.collection("holidays").doc(holidayId).delete());

  // Admin updates and deletes holiday
  await assertSucceeds(
    adminDb.collection("holidays").doc(holidayId).update({
      reason: "Updated: Academy closed for full day Seerat program.",
      updatedAt: new Date(),
    })
  );
  await assertSucceeds(adminDb.collection("holidays").doc(holidayId).delete());
});

// 25. AI Islamic Quiz: Parent & Teacher auto-upload marks (aiq_/mark_aiq_) + ai_quiz_attempts; cannot tamper Admin exams/marks
test("AI Islamic Quiz: Parent & Teacher auto-upload marks (aiq_/mark_aiq_) + ai_quiz_attempts; cannot tamper Admin exams/marks", async () => {
  await seedAcademyFixture();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();
  const otherParentDb = testEnv.authenticatedContext(OTHER_PARENT_UID).firestore();
  const now = new Date();
  const examId = "aiq_quran_20261201_cls_hifz_1";
  const markId = `mark_${examId}_${STUDENT_1_ID}`;
  const attemptId = "aiqa_1001";

  // Parent creates AI Quiz exam (`aiq_*`) for their child's class and uploads `mark_aiq_*` mark
  await assertSucceeds(
    parentDb.collection("exams").doc(examId).set({
      examId,
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      title: "AI Islamic Quiz: Quran & Surah Knowledge (2026-12-01)",
      examType: "TEST",
      subjectName: "Quran & Surah Knowledge",
      classId: CLASS_1_ID,
      className: "Hifz Halaqah 1",
      academicTerm: "AI Quiz Auto-Grade",
      examDate: "2026-12-01",
      totalMarks: 50,
      passingMarks: 25,
      instructions: "Auto-generated AI Islamic Quiz marks uploaded from Student Portal.",
      createdByAdminName: "AI Islamic Quiz",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Parent attaches `aiq_*` exam ID to academy directory & uploads deterministic mark
  await assertSucceeds(
    parentDb.collection("academies").doc(ACADEMY_ID).update({
      examIds: [examId],
      updatedAt: new Date(),
    })
  );
  await assertSucceeds(
    parentDb.collection("exam_marks").doc(markId).set({
      markId,
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      examId,
      examTitle: "AI Islamic Quiz: Quran & Surah Knowledge (2026-12-01)",
      examType: "TEST",
      subjectName: "Quran & Surah Knowledge",
      examDate: "2026-12-01",
      academicTerm: "AI Quiz Auto-Grade",
      classId: CLASS_1_ID,
      className: "Hifz Halaqah 1",
      studentId: STUDENT_1_ID,
      studentName: "Muhammad Bilal Farooq",
      admissionNumber: "HQA-26-0101",
      obtainedMarks: 40,
      totalMarks: 50,
      passingMarks: 25,
      grade: "A",
      isAbsent: false,
      remarks: "AI Quiz (MEDIUM): 4/5 correct",
      gradedByTeacherId: "ai_quiz_bot",
      gradedByTeacherName: "AI Islamic Quiz",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    parentDb.collection("students").doc(STUDENT_1_ID).update({
      recentExamMarkIds: [markId],
      updatedAt: new Date(),
    })
  );

  // Parent records AI Quiz attempt
  await assertSucceeds(
    parentDb.collection("ai_quiz_attempts").doc(attemptId).set({
      attemptId,
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      studentId: STUDENT_1_ID,
      studentName: "Muhammad Bilal Farooq",
      admissionNumber: "HQA-26-0101",
      classId: CLASS_1_ID,
      className: "Hifz Halaqah 1",
      topic: "Quran & Surah Knowledge",
      difficulty: "MEDIUM",
      totalQuestions: 5,
      correctAnswers: 4,
      obtainedMarks: 40,
      totalMarks: 50,
      grade: "A",
      quizTitle: "AI Islamic Quiz: Quran & Surah Knowledge (2026-12-01)",
      examId,
      markId,
      submittedByRole: "PARENT",
      submittedByName: "Farooq Ahmed",
      submittedByUid: PARENT_UID,
      isGeneratedByAi: true,
      attemptedDate: "2026-12-01",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin & Assigned Teacher can read; Other Parent denied
  await assertSucceeds(adminDb.collection("exam_marks").doc(markId).get());
  await assertSucceeds(teacherDb.collection("exam_marks").doc(markId).get());
  await assertSucceeds(teacherDb.collection("ai_quiz_attempts").doc(attemptId).get());
  await assertSucceeds(parentDb.collection("ai_quiz_attempts").where("studentId", "==", STUDENT_1_ID).get());
  await assertFails(otherParentDb.collection("ai_quiz_attempts").doc(attemptId).get());

  // Parent CANNOT spoof non-aiq exam or overwrite another student's mark or delete attempts
  await assertFails(
    parentDb.collection("exams").doc("exm_forged_1").set({
      examId: "exm_forged_1",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      title: "Forged Final Exam",
      examType: "FINAL_EXAM",
      subjectName: "Hifz",
      classId: CLASS_1_ID,
      className: "Hifz Halaqah 1",
      academicTerm: "Final",
      examDate: "2026-12-01",
      totalMarks: 100,
      passingMarks: 40,
      instructions: "",
      createdByAdminName: "Principal",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    parentDb.collection("exam_marks").doc(`mark_${examId}_${STUDENT_2_ID}`).set({
      markId: `mark_${examId}_${STUDENT_2_ID}`,
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      examId,
      examTitle: "AI Quiz",
      examType: "TEST",
      subjectName: "Quran",
      examDate: "2026-12-01",
      academicTerm: "AI Quiz Auto-Grade",
      classId: CLASS_2_ID,
      className: "Nazra Class",
      studentId: STUDENT_2_ID,
      studentName: "Ayesha",
      admissionNumber: "HQA-26-0102",
      obtainedMarks: 50,
      totalMarks: 50,
      passingMarks: 25,
      grade: "A+",
      isAbsent: false,
      remarks: "",
      gradedByTeacherId: "ai_quiz_bot",
      gradedByTeacherName: "AI Islamic Quiz",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(parentDb.collection("ai_quiz_attempts").doc(attemptId).delete());

  // Admin cleanup succeeds
  await assertSucceeds(adminDb.collection("ai_quiz_attempts").doc(attemptId).delete());
  await assertSucceeds(adminDb.collection("exam_marks").doc(markId).delete());
  await assertSucceeds(adminDb.collection("exams").doc(examId).delete());
});

// 26. Multi-Tenant Per-Admin Academy Isolation (`acad_<uid>` creates own empty academy; strict isolation from `hqa_main`)
test("Multi-Tenant Per-Admin Academy Isolation: new Google Admin gets isolated academy and cannot read hqa_main", async () => {
  await seedAcademyFixture();
  const secondAdminUid = "second_admin_uid_777";
  const secondAcademyId = `acad_${secondAdminUid}`;
  const secondVaultId = `acc_admin_${secondAcademyId}`;
  const secondTicketHash = sha256Hex(`${secondAcademyId}:owner2:Pass@777`);
  const secondAdminDb = testEnv.authenticatedContext(secondAdminUid, {
    email: "new.academy@gmail.com",
    email_verified: true,
  }).firestore();
  const ownerEmailDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "mra788915@gmail.com",
    email_verified: true,
  }).firestore();
  const now = new Date();

  // 1. New Admin checks if own academy doc exists (resource == null -> allowed)
  await assertSucceeds(secondAdminDb.collection("academies").doc(secondAcademyId).get());

  // 2. New Admin creates own empty academy directory
  await assertSucceeds(
    secondAdminDb.collection("academies").doc(secondAcademyId).set({
      academyId: secondAcademyId,
      adminUid: secondAdminUid,
      academyName: "New Academy Quran Center",
      easyPaisaNumber: "03000000000",
      jazzCashNumber: "03000000000",
      onlineAccountTitle: "New Academy Quran Center",
      easyPaisaIban: "PK00HQA0000000000000000",
      classIds: [],
      teacherIds: [],
      studentIds: [],
      announcementIds: [],
      examIds: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // 3. New Admin creates scoped auth_ticket, admin_vault, and user session for own academy
  await assertSucceeds(
    secondAdminDb.collection("auth_tickets").doc(secondTicketHash).set({
      ticketHash: secondTicketHash,
      accountId: secondVaultId,
      academyId: secondAcademyId,
      adminUid: secondAdminUid,
      displayName: "Nazim-e-Aala (Admin)",
      role: "ADMIN",
      teacherId: "",
      assignedClassIds: [],
      linkedStudentIds: [],
      isActive: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    secondAdminDb.collection("admin_vault").doc(secondVaultId).set({
      accountId: secondVaultId,
      academyId: secondAcademyId,
      adminUid: secondAdminUid,
      name: "Nazim-e-Aala (Admin)",
      username: "owner2",
      password: "Pass@777",
      email: "new.academy@gmail.com",
      phone: "",
      role: "ADMIN",
      teacherId: "",
      assignedClassIds: "",
      linkedStudentIds: "",
      ticketHash: secondTicketHash,
      isActive: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    secondAdminDb.collection("users").doc(secondAdminUid).set({
      userId: secondAdminUid,
      displayName: "Nazim-e-Aala (Admin)",
      role: "ADMIN",
      ticketHash: secondTicketHash,
      academyId: secondAcademyId,
      teacherId: "",
      assignedClassIds: [],
      linkedStudentIds: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // 4. New Admin can manage their own classes & students cleanly
  const ownClassId = "cls_acad2_1";
  const ownStudentId = "std_acad2_1";
  await assertSucceeds(
    secondAdminDb.collection("classes").doc(ownClassId).set({
      classId: ownClassId,
      academyId: secondAcademyId,
      adminUid: secondAdminUid,
      name: "Qaida Morning",
      section: "A",
      roomNumber: "Room 1",
      capacity: 25,
      assignedTeacherId: "",
      assignedTeacherName: "",
      scheduleInfo: "8:00 AM",
      isActive: true,
      studentIds: [ownStudentId],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    secondAdminDb.collection("students").doc(ownStudentId).set({
      studentId: ownStudentId,
      academyId: secondAcademyId,
      adminUid: secondAdminUid,
      admissionNumber: "NQA-26-001",
      fullName: "Hamza Tariq",
      guardianName: "Tariq Mehmood",
      dateOfBirth: "2016-05-01",
      admissionDate: "2026-12-01",
      gender: "MALE",
      contactNumber: "03001112233",
      alternateContact: "",
      address: "Lahore",
      classId: ownClassId,
      className: "Qaida Morning",
      teacherId: "",
      teacherName: "",
      quranLevel: "Madni Qaida",
      monthlyFee: 2000,
      feeCategory: "REGULAR",
      isFsEligible: false,
      fsStatus: "NONE",
      status: "ACTIVE",
      notes: "",
      completedCourse: "",
      completionDate: "",
      certificateNumber: "",
      finalGrade: "",
      certificateRemarks: "",
      recentAttendanceIds: [],
      recentProgressIds: [],
      recentNamazIds: [],
      recentQaidaIds: [],
      recentLeaveIds: [],
      recentChallanIds: [],
      recentPaymentIds: [],
      recentExamMarkIds: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // 5. Isolation assertions: secondAdmin CANNOT read hqa_main data or claim hqa_main session
  await assertFails(secondAdminDb.collection("academies").doc(ACADEMY_ID).get());
  await assertFails(secondAdminDb.collection("students").doc(STUDENT_1_ID).get());
  await assertFails(secondAdminDb.collection("students").where("adminUid", "==", ADMIN_UID).get());
  await assertFails(secondAdminDb.collection("admin_vault").doc("acc_prnt_1").get());
  await assertFails(
    secondAdminDb.collection("academies").doc("acad_other_uid_spoof").set({
      academyId: "acad_other_uid_spoof",
      adminUid: secondAdminUid,
      academyName: "Spoof",
      easyPaisaNumber: "03000000000",
      jazzCashNumber: "03000000000",
      onlineAccountTitle: "Spoof",
      easyPaisaIban: "PK00HQA0000000000000000",
      classIds: [],
      teacherIds: [],
      studentIds: [],
      announcementIds: [],
      examIds: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // 6. HQA main owner CANNOT access secondAdmin's private tenant academy either
  await assertFails(ownerEmailDb.collection("academies").doc(secondAcademyId).get());
  await assertFails(ownerEmailDb.collection("students").doc(ownStudentId).get());
  await assertFails(ownerEmailDb.collection("admin_vault").doc(secondVaultId).get());
});

// 27. Online BISE-Style Roll No. Board Results (`get` lookup allowed signed-in; `list` denied; cross-tenant write denied)
test("Online BISE Board Results: signed-in get by roll resultId allowed, list denied, cross-tenant write denied", async () => {
  await seedAcademyFixture();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(ATTACKER_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date();
  const resultId = "res_hqa_main_HQA_26_0101";

  // Admin writes BISE-style board result card
  await assertSucceeds(
    adminDb.collection("board_results").doc(resultId).set({
      resultId,
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      academyName: "Hafiz Quran Academy",
      rollNumber: "HQA-26-0101",
      studentId: STUDENT_1_ID,
      studentName: "Muhammad Bilal Farooq",
      guardianName: "Farooq Ahmed",
      classId: CLASS_1_ID,
      className: "Hifz Halaqah 1",
      quranLevel: "Juz 12 Hifz",
      academicTerm: "Annual Board Exam 2026",
      totalObtained: 270,
      totalMax: 300,
      percentage: 90,
      overallGrade: "A+ (Mumtaz)",
      resultStatus: "PASS",
      subjectEntriesJson: '[{"examId":"ex1","examTitle":"Hifz Annual","subjectName":"Hifz-ul-Quran","examType":"FINAL_EXAM","examDate":"2026-11-30","obtainedMarks":90,"totalMarks":100,"passingMarks":40,"grade":"A+","isAbsent":false}]',
      createdAt: now,
      updatedAt: now,
    })
  );

  // Any signed-in user can get a single result card by exact roll resultId (BISE Roll No. search)
  await assertSucceeds(adminDb.collection("board_results").doc(resultId).get());
  await assertSucceeds(teacherDb.collection("board_results").doc(resultId).get());
  await assertSucceeds(parentDb.collection("board_results").doc(resultId).get());
  await assertSucceeds(outsiderDb.collection("board_results").doc(resultId).get());

  // Unauthenticated reads & ALL collection list queries are strictly denied
  await assertFails(unauthDb.collection("board_results").doc(resultId).get());
  await assertFails(adminDb.collection("board_results").get());
  await assertFails(outsiderDb.collection("board_results").where("academyId", "==", ACADEMY_ID).get());

  // Parent & Teacher of that student/class can update board result card; outsider CANNOT modify or delete
  await assertSucceeds(
    parentDb.collection("board_results").doc(resultId).update({
      totalObtained: 280,
      totalMax: 300,
      percentage: 93.3,
      updatedAt: new Date(),
    })
  );
  await assertFails(
    outsiderDb.collection("board_results").doc(resultId).update({
      totalObtained: 300,
      updatedAt: new Date(),
    })
  );
  await assertFails(outsiderDb.collection("board_results").doc(resultId).delete());
  await assertSucceeds(adminDb.collection("board_results").doc(resultId).delete());
});

// 28. Per-Admin Customizable Payment Options & Strict Multi-Tenant Isolation
test("Per-Admin Custom Payment Options: each Admin customizes own academy payment accounts; Teacher/Parent/Other Admin blocked", async () => {
  await seedAcademyFixture();
  const secondAdminUid = "admin_payment_custom_uid";
  const secondAcademyId = `acad_${secondAdminUid}`;
  const secondTeacherUid = "teacher_custom_uid";
  const secondAdminDb = testEnv.authenticatedContext(secondAdminUid, {
    email: "custom.nazim@gmail.com",
    email_verified: true,
  }).firestore();
  const secondTeacherDb = testEnv.authenticatedContext(secondTeacherUid).firestore();
  const ownerDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "mra788915@gmail.com",
    email_verified: true,
  }).firestore();
  const now = new Date();
  const adminTicketHash = sha256Hex(`${secondAcademyId}|owner:Pass@2026`);
  const teacherTicketHash = sha256Hex(`${secondAcademyId}|ustad2:Pass@2026`);

  await assertSucceeds(
    secondAdminDb.collection("academies").doc(secondAcademyId).set({
      academyId: secondAcademyId,
      adminUid: secondAdminUid,
      academyName: "Madrasa Noor-ul-Quran",
      easyPaisaNumber: "03119998877",
      jazzCashNumber: "03001112233",
      onlineAccountTitle: "QARI SALMAN AHMAD",
      easyPaisaIban: "PK12MEZN0002310104567890",
      tagline: "Tahfiz & Nazra Institute",
      phone: "03119998877",
      email: "noor@academy.pk",
      address: "Model Town, Lahore",
      bankAccountTitle: "QARI SALMAN AHMAD",
      bankName: "Meezan Bank",
      bankAccountNumber: "02310104567890",
      paymentInstructions: "Pay via Meezan Bank or EasyPaisa 03119998877",
      authorizedSignatory: "Nazim Qari Salman",
      easyPaisaRaastQrPayload: "",
      classIds: [],
      teacherIds: ["tchr_200"],
      studentIds: [],
      announcementIds: [],
      examIds: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Claim Admin & enroll Teacher in secondAcademyId
  await assertSucceeds(
    secondAdminDb.collection("auth_tickets").doc(adminTicketHash).set({
      ticketHash: adminTicketHash,
      accountId: "acc_admin_2",
      academyId: secondAcademyId,
      adminUid: secondAdminUid,
      displayName: "Qari Salman",
      role: "ADMIN",
      teacherId: "",
      assignedClassIds: [],
      linkedStudentIds: [],
      isActive: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    secondAdminDb.collection("auth_tickets").doc(teacherTicketHash).set({
      ticketHash: teacherTicketHash,
      accountId: "acc_teacher_2",
      academyId: secondAcademyId,
      adminUid: secondAdminUid,
      displayName: "Ustad Bilal",
      role: "TEACHER",
      teacherId: "tchr_200",
      assignedClassIds: [],
      linkedStudentIds: [],
      isActive: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    secondAdminDb.collection("users").doc(secondAdminUid).set({
      userId: secondAdminUid,
      displayName: "Qari Salman",
      role: "ADMIN",
      ticketHash: adminTicketHash,
      academyId: secondAcademyId,
      teacherId: "",
      assignedClassIds: [],
      linkedStudentIds: [],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    secondTeacherDb.collection("users").doc(secondTeacherUid).set({
      userId: secondTeacherUid,
      displayName: "Ustad Bilal",
      role: "TEACHER",
      ticketHash: teacherTicketHash,
      academyId: secondAcademyId,
      teacherId: "tchr_200",
      assignedClassIds: [],
      linkedStudentIds: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin 2 updates own custom payment options
  await assertSucceeds(
    secondAdminDb.collection("academies").doc(secondAcademyId).update({
      easyPaisaNumber: "03127776655",
      jazzCashNumber: "03018889900",
      bankName: "HBL Islamic",
      updatedAt: new Date(),
    })
  );

  // Enrolled Teacher can read academy directory (so challan/cards display custom details), CANNOT alter payment numbers
  await assertSucceeds(secondTeacherDb.collection("academies").doc(secondAcademyId).get());
  await assertFails(
    secondTeacherDb.collection("academies").doc(secondAcademyId).update({
      easyPaisaNumber: "03440001122",
      updatedAt: new Date(),
    })
  );

  // Cross-tenant isolation: Admin 2 cannot touch hqa_main, HQA owner cannot touch secondAcademyId
  await assertFails(secondAdminDb.collection("academies").doc(ACADEMY_ID).get());
  await assertFails(
    secondAdminDb.collection("academies").doc(ACADEMY_ID).update({
      easyPaisaNumber: "03127776655",
      updatedAt: new Date(),
    })
  );
  await assertFails(ownerDb.collection("academies").doc(secondAcademyId).get());
});

// 29. Extended Fields (Academy Settings, Student Hifaz/Branch/Photo, Quran isLessonCompleted, Challan FatherName & AdmissionFee, Holiday Types)
test("Extended Sec 1-20 Fields: Admin & Assigned Teacher Hifaz tracking, Quran completion, Challan admissionFee, and Holiday Event types", async () => {
  await seedAcademyFixture();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();
  const now = new Date();

  await assertSucceeds(
    adminDb.collection("academies").doc(ACADEMY_ID).update({
      academicSession: "2026-2027",
      challanDueDay: 12,
      defaultAdmissionFee: 1500,
      challanPrefix: "HQA",
      certificateHeaderNote: "Accredited Sanad",
      teacherSignatureLabel: "Halaqah Ustadh",
      languageCode: "BI",
      updatedAt: now,
    })
  );

  // Teacher can update student's Hifaz dates & completedParasCsv, cannot tamper monthlyFee
  await assertSucceeds(
    teacherDb.collection("students").doc(STUDENT_1_ID).update({
      hifazStartDate: "2025-02-01",
      completedParasCsv: "1,2,3,29,30",
      updatedAt: now,
    })
  );
  await assertFails(
    teacherDb.collection("students").doc(STUDENT_1_ID).update({
      branchName: "Hijacked Branch",
      updatedAt: now,
    })
  );

  // Quran progress with isLessonCompleted bool
  await assertSucceeds(
    teacherDb.collection("quran_progress").doc("prog_comp_1").set({
      progressId: "prog_comp_1",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      date: "2026-12-01",
      classId: CLASS_1_ID,
      studentId: STUDENT_1_ID,
      studentName: "Muhammad Bilal Farooq",
      admissionNumber: "HQA-26-0101",
      teacherId: "tchr_1",
      teacherName: "Qari Abdullah",
      surahName: "Al-Baqarah",
      surahNumber: 2,
      juzNumber: 1,
      sabaqAyatStart: 1,
      sabaqAyatEnd: 10,
      sabaqRating: "EXCELLENT",
      sabqiSummary: "Para 30",
      manzilSummary: "Para 29",
      mistakesCount: 0,
      teacherRemarks: "Completed",
      nextTarget: "Ayat 11-20",
      isLessonCompleted: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin creates challan with guardianName & admissionFee
  await assertSucceeds(
    adminDb.collection("fee_challans").doc("ch_adm_01").set({
      challanId: "ch_adm_01",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      challanNumber: "HQA-202612-0101-01",
      studentId: STUDENT_1_ID,
      admissionNumber: "HQA-26-0101",
      studentName: "Muhammad Bilal Farooq",
      guardianName: "Farooq Ahmed",
      classId: CLASS_1_ID,
      className: "Hifz Halaqah 1",
      billingMonth: "December",
      billingYear: 2026,
      issueDate: "2026-12-01",
      dueDate: "2026-12-10",
      monthlyTuitionFee: 4500,
      admissionFee: 1500,
      additionalCharges: 0,
      discountAmount: 0,
      fsAssistanceAmount: 0,
      previousBalance: 0,
      totalPayable: 6000,
      amountPaid: 0,
      remainingBalance: 6000,
      status: "UNPAID",
      paymentDate: "",
      paymentMethod: "",
      transactionRef: "",
      remarks: "Admission + Tuition",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(parentDb.collection("fee_challans").doc("ch_adm_01").get());

  // Admin creates MEHFIL_EVENT holiday
  await assertSucceeds(
    adminDb.collection("holidays").doc("hol_mehfil_1").set({
      holidayId: "hol_mehfil_1",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      date: "2026-12-12",
      title: "Annual Mehfil-e-Milad",
      reason: "Quran Khuwani & Naat Program",
      holidayType: "MEHFIL_EVENT",
      createdByName: "Principal",
      createdAt: now,
      updatedAt: now,
    })
  );
});

// 30. Self-Password Rotation (Parent rotates own auth_ticket, updates vault password without reading vault, updates users/{uid}, deletes old ticket)
test("Self-Password Rotation: Signed-in Parent rotates own password securely; cross-account rotation denied", async () => {
  await seedAcademyFixture();
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();
  const otherParentDb = testEnv.authenticatedContext(OTHER_PARENT_UID).firestore();
  const newParentHash = sha256Hex("p.farooq:NewSecret@786");
  const now = new Date();

  // Parent creates new auth_ticket for own accountId
  await assertSucceeds(
    parentDb.collection("auth_tickets").doc(newParentHash).set({
      ticketHash: newParentHash,
      accountId: "acc_prnt_1",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      displayName: "Farooq Ahmed",
      role: "PARENT",
      teacherId: "",
      assignedClassIds: [],
      linkedStudentIds: [STUDENT_1_ID],
      isActive: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Other Parent CANNOT hijack Parent 1's vault account
  await assertFails(
    otherParentDb.collection("admin_vault").doc("acc_prnt_1").update({
      password: "Hacked@123",
      ticketHash: sha256Hex("p.farooq:Hacked@123"),
      updatedAt: now,
    })
  );

  // Parent updates own password + ticketHash in admin_vault (still cannot read admin_vault)
  await assertFails(parentDb.collection("admin_vault").doc("acc_prnt_1").get());
  await assertSucceeds(
    parentDb.collection("admin_vault").doc("acc_prnt_1").update({
      password: "NewSecret@786",
      ticketHash: newParentHash,
      updatedAt: now,
    })
  );

  // Parent claims new ticket on users/{uid} and deletes old ticket
  await assertSucceeds(
    parentDb.collection("users").doc(PARENT_UID).update({
      ticketHash: newParentHash,
      updatedAt: new Date(),
    })
  );
  await assertSucceeds(
    parentDb.collection("auth_tickets").doc(PARENT_TICKET_HASH).delete()
  );
});

// 31. Courses, Branches, Schedules, & Teacher Attendance
test("Enterprise Collections: Courses, Branches, Schedules (teacher reschedule), & Teacher Attendance permissions", async () => {
  await seedAcademyFixture();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();
  const now = new Date();

  // Courses: Admin CRUD, Teacher/Parent read-only
  await assertSucceeds(
    adminDb.collection("courses").doc("crs_hifz").set({
      courseId: "crs_hifz",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      name: "Hifz-ul-Quran",
      description: "Complete 30 Juz memorization with Tajweed",
      durationMonths: 36,
      courseFee: 4500,
      assignedTeacherId: "tchr_1",
      assignedTeacherName: "Qari Abdullah",
      isActive: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(parentDb.collection("courses").where("academyId", "==", ACADEMY_ID).get());
  await assertFails(
    teacherDb.collection("courses").doc("crs_bad").set({
      courseId: "crs_bad",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      name: "Fake",
      description: "",
      durationMonths: 1,
      courseFee: 0,
      assignedTeacherId: "",
      assignedTeacherName: "",
      isActive: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Branches: Admin CRUD, Parent read-only
  await assertSucceeds(
    adminDb.collection("branches").doc("br_main").set({
      branchId: "br_main",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      name: "Main Campus",
      code: "MAIN",
      address: "Ali Pur Sharqi, Gujrat",
      phone: "03707304820",
      inChargeName: "Nazim-e-Aala",
      isMainBranch: true,
      isActive: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(teacherDb.collection("branches").where("academyId", "==", ACADEMY_ID).get());
  await assertFails(parentDb.collection("branches").doc("br_main").delete());

  // Schedules: Admin CRUD, Assigned Teacher can reschedule own class, Parent read-only
  await assertSucceeds(
    adminDb.collection("schedules").doc("sch_1").set({
      scheduleId: "sch_1",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      classId: CLASS_1_ID,
      className: "Hifz Halaqah 1",
      dayOfWeek: "Monday",
      startTime: "08:00 AM",
      endTime: "10:00 AM",
      subjectOrHalaqah: "Sabaq & Sabqi",
      teacherName: "Qari Abdullah",
      teacherId: "tchr_1",
      isRescheduled: false,
      rescheduleNote: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    teacherDb.collection("schedules").doc("sch_1").update({
      startTime: "08:30 AM",
      isRescheduled: true,
      rescheduleNote: "Winter timing",
      updatedAt: new Date(),
    })
  );
  await assertSucceeds(parentDb.collection("schedules").where("academyId", "==", ACADEMY_ID).get());
  await assertFails(parentDb.collection("schedules").doc("sch_1").delete());

  // Teacher Attendance: Admin CRUD, Teacher reads own records, Parent denied
  await assertSucceeds(
    adminDb.collection("teacher_attendance").doc("ta_1").set({
      recordId: "ta_1",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      date: "2026-12-01",
      teacherId: "tchr_1",
      teacherName: "Qari Abdullah",
      status: "PRESENT",
      remarks: "Punctual",
      markedByName: "Principal",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    teacherDb.collection("teacher_attendance").where("teacherId", "==", "tchr_1").get()
  );
  await assertFails(parentDb.collection("teacher_attendance").doc("ta_1").get());
});

// 32. Digital Homework & Quran Recitation Submissions (Sec 20)
test("Sec 20 Homework & Recitations: Teacher assigns/grades, Parent submits homework & audio recitation, cross-family denied", async () => {
  await seedAcademyFixture();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();
  const otherParentDb = testEnv.authenticatedContext(OTHER_PARENT_UID).firestore();
  const now = new Date();

  // Teacher assigns Digital Homework for CLASS_1_ID
  await assertSucceeds(
    teacherDb.collection("digital_homework").doc("hw_1").set({
      homeworkId: "hw_1",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      title: "Memorize Surah Al-Mulk 1-10",
      description: "Practice with Ghunnah & Qalqalah",
      homeworkType: "Quran Sabaq",
      classId: CLASS_1_ID,
      className: "Hifz Halaqah 1",
      teacherId: "tchr_1",
      teacherName: "Qari Abdullah",
      dueDate: "2026-12-05",
      assignedDate: "2026-12-01",
      status: "ASSIGNED",
      parentSubmitted: false,
      parentSubmissionNote: "",
      submittedByStudentId: "",
      submittedByStudentName: "",
      teacherFeedback: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Linked Parent submits homework; Other Parent cannot read or submit
  await assertSucceeds(
    parentDb.collection("digital_homework").doc("hw_1").update({
      status: "SUBMITTED",
      parentSubmitted: true,
      parentSubmissionNote: "Bilal revised 5 times.",
      submittedByStudentId: STUDENT_1_ID,
      submittedByStudentName: "Muhammad Bilal Farooq",
      updatedAt: new Date(),
    })
  );
  await assertFails(otherParentDb.collection("digital_homework").doc("hw_1").get());

  // Teacher grades homework
  await assertSucceeds(
    teacherDb.collection("digital_homework").doc("hw_1").update({
      status: "GRADED",
      teacherFeedback: "MashaAllah well prepared!",
      updatedAt: new Date(),
    })
  );

  // Parent submits Quran Recitation recording; cannot self-grade
  await assertFails(
    parentDb.collection("recitations").doc("rec_bad").set({
      recitationId: "rec_bad",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      studentId: STUDENT_1_ID,
      studentName: "Muhammad Bilal Farooq",
      admissionNumber: "HQA-26-0101",
      classId: CLASS_1_ID,
      className: "Hifz Halaqah 1",
      surahName: "Al-Mulk",
      juzNumber: 29,
      ayatRange: "1-5",
      durationSeconds: 30,
      localAudioPath: "/data/rec_1.m4a",
      notes: "Self graded fake",
      status: "REVIEWED",
      score: 10,
      maxScore: 10,
      rating: "EXCELLENT",
      teacherFeedback: "",
      reviewedByName: "",
      submittedDate: "2026-12-01",
      submittedAt: 1700000000000,
      reviewedAt: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    parentDb.collection("recitations").doc("rec_1").set({
      recitationId: "rec_1",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      studentId: STUDENT_1_ID,
      studentName: "Muhammad Bilal Farooq",
      admissionNumber: "HQA-26-0101",
      classId: CLASS_1_ID,
      className: "Hifz Halaqah 1",
      surahName: "Al-Mulk",
      juzNumber: 29,
      ayatRange: "1-5",
      durationSeconds: 42,
      localAudioPath: "/data/rec_1.m4a",
      notes: "Recited cleanly",
      status: "SUBMITTED",
      score: 0,
      maxScore: 10,
      rating: "GOOD",
      teacherFeedback: "",
      reviewedByName: "",
      submittedDate: "2026-12-01",
      submittedAt: 1700000000000,
      reviewedAt: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(otherParentDb.collection("recitations").doc("rec_1").get());

  // Teacher reviews recitation
  await assertSucceeds(
    teacherDb.collection("recitations").doc("rec_1").update({
      status: "REVIEWED",
      score: 9.5,
      rating: "EXCELLENT",
      teacherFeedback: "Beautiful Tajweed",
      reviewedByName: "Qari Abdullah",
      reviewedAt: 1700000500000,
      updatedAt: new Date(),
    })
  );
  await assertSucceeds(adminDb.collection("recitations").doc("rec_1").delete());
});

// 33. Security Activity Logs
test("Activity Logs: Enrolled users create own actor log; Admin reads/lists/cleans up; Non-Admin read/update denied", async () => {
  await seedAcademyFixture();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();
  const now = new Date();

  await assertSucceeds(
    teacherDb.collection("activity_logs").doc("log_t_1").set({
      logId: "log_t_1",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      actorUid: TEACHER_UID,
      actorName: "Qari Abdullah",
      actorRole: "TEACHER",
      actionType: "HOMEWORK_ASSIGNED",
      targetEntity: "hw_1",
      details: "Assigned Surah Al-Mulk",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Teacher/Parent cannot spoof role or list audit logs
  await assertFails(
    parentDb.collection("activity_logs").doc("log_bad").set({
      logId: "log_bad",
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      actorUid: PARENT_UID,
      actorName: "Spoof",
      actorRole: "ADMIN",
      actionType: "DELETE",
      targetEntity: "all",
      details: "Bad",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(teacherDb.collection("activity_logs").doc("log_t_1").get());
  await assertFails(parentDb.collection("activity_logs").where("adminUid", "==", ADMIN_UID).get());

  // Admin can list, get, and delete
  await assertSucceeds(adminDb.collection("activity_logs").where("adminUid", "==", ADMIN_UID).get());
  await assertSucceeds(adminDb.collection("activity_logs").doc("log_t_1").delete());
});

// 34. One-Time Daily Student 5-Namaz Check-Ins (Parent marks once; immutable; Teacher/Admin reports; Admin cleanup)
test("One-Time Student Namaz Check-In: Parent marks Fajr once & locks; update/overwrite/delete denied; Teacher & Admin read reports", async () => {
  await seedAcademyFixture();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();
  const otherParentDb = testEnv.authenticatedContext(OTHER_PARENT_UID).firestore();
  const now = new Date();
  const docId = `spc_${STUDENT_1_ID}_2026-12-04_FAJR`;

  // Parent marks Fajr once for linked student -> SUCCEEDS
  await assertSucceeds(
    parentDb.collection("student_prayer_checkins").doc(docId).set({
      checkInId: docId,
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      studentId: STUDENT_1_ID,
      studentName: "Muhammad Bilal Farooq",
      admissionNumber: "HQA-26-0101",
      classId: CLASS_1_ID,
      className: "Hifz Halaqah 1",
      date: "2026-12-04",
      prayerKey: "FAJR",
      status: "PRAYED",
      markedByUid: PARENT_UID,
      markedByName: "Farooq Ahmed",
      timestamp: 1700000100000,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Parent CANNOT modify or overwrite locked entry once marked
  await assertFails(
    parentDb.collection("student_prayer_checkins").doc(docId).update({
      prayerKey: "DHUHR",
      updatedAt: new Date(),
    })
  );
  await assertFails(
    parentDb.collection("student_prayer_checkins").doc(docId).set({
      checkInId: docId,
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      studentId: STUDENT_1_ID,
      studentName: "Muhammad Bilal Farooq",
      admissionNumber: "HQA-26-0101",
      classId: CLASS_1_ID,
      className: "Hifz Halaqah 1",
      date: "2026-12-04",
      prayerKey: "FAJR",
      status: "PRAYED",
      markedByUid: PARENT_UID,
      markedByName: "Farooq Ahmed",
      timestamp: 1700000200000,
      createdAt: new Date(),
      updatedAt: new Date(),
    })
  );
  await assertFails(parentDb.collection("student_prayer_checkins").doc(docId).delete());

  // Cross-family Parent CANNOT mark or read Student 1's Namaz check-in
  await assertFails(
    otherParentDb.collection("student_prayer_checkins").doc(`spc_${STUDENT_1_ID}_2026-12-04_DHUHR`).set({
      checkInId: `spc_${STUDENT_1_ID}_2026-12-04_DHUHR`,
      academyId: ACADEMY_ID,
      adminUid: ADMIN_UID,
      studentId: STUDENT_1_ID,
      studentName: "Muhammad Bilal Farooq",
      admissionNumber: "HQA-26-0101",
      classId: CLASS_1_ID,
      className: "Hifz Halaqah 1",
      date: "2026-12-04",
      prayerKey: "DHUHR",
      status: "PRAYED",
      markedByUid: OTHER_PARENT_UID,
      markedByName: "Intruder",
      timestamp: 1700000300000,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(otherParentDb.collection("student_prayer_checkins").doc(docId).get());

  // Linked Parent, Assigned Teacher, and Admin read report collections
  await assertSucceeds(parentDb.collection("student_prayer_checkins").where("studentId", "==", STUDENT_1_ID).get());
  await assertSucceeds(teacherDb.collection("student_prayer_checkins").where("classId", "==", CLASS_1_ID).get());
  await assertSucceeds(adminDb.collection("student_prayer_checkins").where("adminUid", "==", ADMIN_UID).get());

  // Admin cleanup on student withdrawal succeeds
  await assertSucceeds(adminDb.collection("student_prayer_checkins").doc(docId).delete());
});








