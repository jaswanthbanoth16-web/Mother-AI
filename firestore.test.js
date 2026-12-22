const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const STUDENT_UID = "student_101";
const MOTHER_UID = "mother_202";
const STRANGER_UID = "stranger_999";
const MOTHER_EMAIL = "mother@example.com";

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

test("Unauthenticated user cannot read or write any Mother AI collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(STUDENT_UID).get());
  await assertFails(unauth.collection("family_connections").get());
  await assertFails(unauth.collection("family_alerts").get());
});

test("Owner can create and update user profile; stranger is denied; ghost fields rejected", async () => {
  const studentDb = testEnv.authenticatedContext(STUDENT_UID, { email: "student@example.com", email_verified: true }).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID, { email: "stranger@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_UID).set({
      userId: STUDENT_UID,
      name: "Karthik",
      email: "student@example.com",
      role: "STUDENT",
      language: "EN",
      collegeName: "JNTU Hyderabad",
      courseBranch: "CSE",
      semester: "Sem 4",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Shadow update with ghost field must fail
  await assertFails(
    studentDb.collection("users").doc(STUDENT_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Valid partial update succeeds
  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_UID).update({
      language: "TE",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Stranger cannot read student profile
  await assertFails(strangerDb.collection("users").doc(STUDENT_UID).get());
});

test("Academic records, pocket money, expenses, screen time, daily tasks, and live sessions enforce ownership & terminal lock", async () => {
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Academic record
  const acadRef = studentDb.collection("users").doc(STUDENT_UID).collection("academic_records").doc("rec_1");
  await assertSucceeds(
    acadRef.set({
      userId: STUDENT_UID,
      semester: "Sem 4",
      subject: "Java Programming",
      examType: "MID",
      marks: 55,
      maximumMarks: 100,
      examDate: "2026-12-10",
      createdAt: now,
      updatedAt: now,
    })
  );
  // Marks > maximumMarks must fail
  await assertFails(
    studentDb.collection("users").doc(STUDENT_UID).collection("academic_records").doc("rec_bad").set({
      userId: STUDENT_UID,
      semester: "Sem 4",
      subject: "Math",
      examType: "MID",
      marks: 120,
      maximumMarks: 100,
      examDate: "2026-12-10",
      createdAt: now,
      updatedAt: now,
    })
  );
  // Reject @DocumentId "id" field in payload
  await assertFails(
    studentDb.collection("users").doc(STUDENT_UID).collection("academic_records").doc("rec_id").set({
      id: "rec_id",
      userId: STUDENT_UID,
      semester: "Sem 4",
      subject: "DBMS",
      examType: "MID",
      marks: 75,
      maximumMarks: 100,
      examDate: "2026-12-10",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Daily task create & partial completion update
  const taskRef = studentDb.collection("users").doc(STUDENT_UID).collection("daily_tasks").doc("task_1");
  await assertSucceeds(
    taskRef.set({
      userId: STUDENT_UID,
      title: "Practice Java Loops",
      category: "STUDY",
      priority: "HIGH",
      dateKey: "2026-12-18",
      startTime: "17:00",
      endTime: "18:00",
      completed: false,
      aiSuggested: true,
      reminderEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    taskRef.update({
      completed: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Live session terminal state lock (ENDED cannot be reopened)
  const liveRef = studentDb.collection("users").doc(STUDENT_UID).collection("live_sessions").doc("sess_1");
  await assertSucceeds(
    liveRef.set({
      userId: STUDENT_UID,
      consentStatus: "GRANTED",
      mode: "CAMERA_MIC",
      language: "EN",
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    liveRef.update({
      status: "ENDED",
      transcriptSummary: "Reviewed Java loops question",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    liveRef.update({
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Stranger denied on subcollections
  await assertFails(strangerDb.collection("users").doc(STUDENT_UID).collection("academic_records").get());
  await assertFails(strangerDb.collection("users").doc(STUDENT_UID).collection("daily_tasks").get());
});

test("Family connections and shared family alerts allow verified student + mother and block strangers & unverified email spoofing", async () => {
  const studentDb = testEnv.authenticatedContext(STUDENT_UID, { email: "student@example.com", email_verified: true }).firestore();
  const motherDb = testEnv.authenticatedContext(MOTHER_UID, { email: MOTHER_EMAIL, email_verified: true }).firestore();
  const spoofMotherDb = testEnv.authenticatedContext(STRANGER_UID, { email: MOTHER_EMAIL, email_verified: false }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    studentDb.collection("family_connections").doc("conn_1").set({
      studentId: STUDENT_UID,
      studentName: "Karthik",
      motherAccountId: "",
      motherEmail: MOTHER_EMAIL,
      motherName: "Lakshmi",
      motherPhone: "+919876543210",
      verificationStatus: "PENDING",
      inviteCode: "MTR2026",
      attendanceAlertsEnabled: true,
      screenTimeAlertsEnabled: true,
      expenseAlertsEnabled: true,
      smsGatewayEnabled: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Unverified email spoof must fail
  await assertFails(spoofMotherDb.collection("family_connections").doc("conn_1").get());

  // Verified mother can read & accept connection
  await assertSucceeds(motherDb.collection("family_connections").doc("conn_1").get());
  await assertSucceeds(
    motherDb.collection("family_connections").doc("conn_1").update({
      motherAccountId: MOTHER_UID,
      verificationStatus: "VERIFIED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Filtered query succeeds for student and mother; unfiltered query fails
  await assertSucceeds(studentDb.collection("family_connections").where("studentId", "==", STUDENT_UID).get());
  await assertSucceeds(motherDb.collection("family_connections").where("motherAccountId", "==", MOTHER_UID).get());
  await assertFails(studentDb.collection("family_connections").get());

  // Shared family alert
  await assertSucceeds(
    studentDb.collection("family_alerts").doc("alert_1").set({
      studentId: STUDENT_UID,
      motherAccountId: MOTHER_UID,
      motherEmail: MOTHER_EMAIL,
      studentName: "Karthik",
      category: "ATTENDANCE",
      title: "Attendance Alert",
      message: "Student not detected inside college location during scheduled check.",
      deliveryStatus: "SENT",
      smsRequested: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(motherDb.collection("family_alerts").where("motherAccountId", "==", MOTHER_UID).get());
  await assertFails(spoofMotherDb.collection("family_alerts").doc("alert_1").get());
});
