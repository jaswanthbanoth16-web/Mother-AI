package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.AcademicRecord
import com.example.data.model.AiConversationMessage
import com.example.data.model.AppLanguage
import com.example.data.model.AppNotification
import com.example.data.model.AttendanceRecord
import com.example.data.model.CollegeConfig
import com.example.data.model.ConnectionStatus
import com.example.data.model.DailyTask
import com.example.data.model.ExpenseEntry
import com.example.data.model.FamilyAlert
import com.example.data.model.FamilyConnection
import com.example.data.model.LiveSessionRecord
import com.example.data.model.PocketMoneyPlan
import com.example.data.model.ScreenTimeSummary
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MotherFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in with Google.")

    private fun checkUserMatch(userId: String) {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated user mismatch." }
    }

    private fun <T> Flow<T>.handleSnapshotErrors(uid: String, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, OperationType.LIST, path)
            }
            throw error
        }

    // --- USER PROFILE ---
    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                else null
            }
            .handleSnapshotErrors(userId, "users/$userId")

    suspend fun upsertUserProfile(profile: UserProfile): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            checkUserMatch(profile.userId.ifBlank { uid })
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            val cleanName = profile.name.trim().ifBlank { auth.currentUser?.displayName ?: "Student" }.take(100)
            val cleanEmail = profile.email.trim().ifBlank { auth.currentUser?.email ?: "user@motherai.app" }.take(150)
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "email" to cleanEmail,
                    "role" to profile.role,
                    "language" to profile.language,
                    "collegeName" to profile.collegeName.take(150),
                    "courseBranch" to profile.courseBranch.take(120),
                    "semester" to profile.semester.take(40),
                    "wakeTime" to profile.wakeTime.take(20),
                    "sleepTime" to profile.sleepTime.take(20),
                    "goals" to profile.goals.take(400),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "name" to cleanName,
                        "role" to profile.role,
                        "language" to profile.language,
                        "collegeName" to profile.collegeName.take(150),
                        "courseBranch" to profile.courseBranch.take(120),
                        "semester" to profile.semester.take(40),
                        "wakeTime" to profile.wakeTime.take(20),
                        "sleepTime" to profile.sleepTime.take(20),
                        "goals" to profile.goals.take(400),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLanguage(userId: String, language: AppLanguage): Result<Unit> =
        try {
            checkUserMatch(userId)
            val docRef = db.collection("users").document(userId)
            if (docRef.get().await().exists()) {
                docRef.update(mapOf("language" to language.name, "updatedAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$userId")
            Result.failure(e)
        }

    // --- FAMILY CONNECTIONS & ALERTS ---
    fun observeStudentConnections(studentId: String): Flow<List<FamilyConnection>> =
        db.collection("family_connections")
            .whereEqualTo("studentId", studentId)
            .snapshots()
            .map { it.toObjects(FamilyConnection::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .handleSnapshotErrors(studentId, "family_connections")

    fun observeMotherConnections(motherId: String, motherEmail: String): Flow<List<FamilyConnection>> =
        db.collection("family_connections")
            .whereEqualTo("motherAccountId", motherId)
            .snapshots()
            .map { it.toObjects(FamilyConnection::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .handleSnapshotErrors(motherId, "family_connections")

    fun observePendingInvitesForEmail(motherEmail: String): Flow<List<FamilyConnection>> =
        db.collection("family_connections")
            .whereEqualTo("motherEmail", motherEmail.trim().lowercase())
            .snapshots()
            .map { it.toObjects(FamilyConnection::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .handleSnapshotErrors(auth.currentUser?.uid ?: "", "family_connections")

    suspend fun saveFamilyConnection(connection: FamilyConnection): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            checkUserMatch(connection.studentId.ifBlank { uid })
            val col = db.collection("family_connections")
            val docRef = if (connection.id.isNotBlank()) col.document(connection.id) else col.document()
            if (connection.id.isBlank() || !docRef.get().await().exists()) {
                val payload = mapOf(
                    "studentId" to uid,
                    "studentName" to connection.studentName.trim().ifBlank { "Student" }.take(100),
                    "motherAccountId" to connection.motherAccountId.take(128),
                    "motherEmail" to connection.motherEmail.trim().lowercase().take(150),
                    "motherName" to connection.motherName.trim().ifBlank { "Mother" }.take(100),
                    "motherPhone" to connection.motherPhone.trim().take(30),
                    "verificationStatus" to connection.verificationStatus,
                    "inviteCode" to connection.inviteCode.ifBlank { "MTR${uid.take(5).uppercase()}" }.take(20),
                    "attendanceAlertsEnabled" to connection.attendanceAlertsEnabled,
                    "screenTimeAlertsEnabled" to connection.screenTimeAlertsEnabled,
                    "expenseAlertsEnabled" to connection.expenseAlertsEnabled,
                    "smsGatewayEnabled" to connection.smsGatewayEnabled,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "motherName" to connection.motherName.trim().take(100),
                        "motherEmail" to connection.motherEmail.trim().lowercase().take(150),
                        "motherPhone" to connection.motherPhone.trim().take(30),
                        "verificationStatus" to connection.verificationStatus,
                        "attendanceAlertsEnabled" to connection.attendanceAlertsEnabled,
                        "screenTimeAlertsEnabled" to connection.screenTimeAlertsEnabled,
                        "expenseAlertsEnabled" to connection.expenseAlertsEnabled,
                        "smsGatewayEnabled" to connection.smsGatewayEnabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "family_connections")
            Result.failure(e)
        }
    }

    suspend fun acceptMotherInvite(connectionId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            db.collection("family_connections").document(connectionId)
                .update(
                    mapOf(
                        "motherAccountId" to uid,
                        "verificationStatus" to ConnectionStatus.VERIFIED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "family_connections/$connectionId")
            Result.failure(e)
        }
    }

    fun observeFamilyAlertsForStudent(studentId: String): Flow<List<FamilyAlert>> =
        db.collection("family_alerts")
            .whereEqualTo("studentId", studentId)
            .snapshots()
            .map { snap ->
                snap.toObjects(FamilyAlert::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .handleSnapshotErrors(studentId, "family_alerts")

    fun observeFamilyAlertsForMother(motherId: String): Flow<List<FamilyAlert>> =
        db.collection("family_alerts")
            .whereEqualTo("motherAccountId", motherId)
            .snapshots()
            .map { snap ->
                snap.toObjects(FamilyAlert::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .handleSnapshotErrors(motherId, "family_alerts")

    suspend fun sendFamilyAlert(alert: FamilyAlert): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            checkUserMatch(alert.studentId.ifBlank { uid })
            val payload = mapOf(
                "studentId" to uid,
                "motherAccountId" to alert.motherAccountId.take(128),
                "motherEmail" to alert.motherEmail.trim().lowercase().take(150),
                "studentName" to alert.studentName.trim().ifBlank { "Student" }.take(100),
                "category" to alert.category,
                "title" to alert.title.trim().take(120),
                "message" to alert.message.trim().take(500),
                "deliveryStatus" to "SENT",
                "smsRequested" to alert.smsRequested,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("family_alerts").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "family_alerts")
            Result.failure(e)
        }
    }

    // --- ACADEMIC RECORDS ---
    fun observeAcademicRecords(userId: String): Flow<List<AcademicRecord>> =
        db.collection("users").document(userId).collection("academic_records")
            .snapshots()
            .map { snap ->
                snap.toObjects(AcademicRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.examDate }
            }
            .handleSnapshotErrors(userId, "users/$userId/academic_records")

    suspend fun saveAcademicRecord(record: AcademicRecord): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            require(record.subject.isNotBlank()) { "Subject name is required" }
            require(record.semester.isNotBlank()) { "Semester is required" }
            require(record.maximumMarks > 0.0 && record.maximumMarks <= 1000.0) { "Max marks must be 1..1000" }
            require(record.marks in 0.0..record.maximumMarks) { "Marks cannot exceed maximum marks" }

            val col = db.collection("users").document(uid).collection("academic_records")
            if (record.id.isBlank()) {
                val payload = mapOf(
                    "userId" to uid,
                    "collegeName" to record.collegeName.trim().take(150),
                    "courseBranch" to record.courseBranch.trim().take(100),
                    "semester" to record.semester.trim().take(40),
                    "subject" to record.subject.trim().take(100),
                    "examType" to record.examType,
                    "marks" to record.marks,
                    "maximumMarks" to record.maximumMarks,
                    "examDate" to record.examDate.ifBlank { todayDateKey() }.take(30),
                    "notes" to record.notes.trim().take(300),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                col.document().set(payload).await()
            } else {
                col.document(record.id).update(
                    mapOf(
                        "collegeName" to record.collegeName.trim().take(150),
                        "courseBranch" to record.courseBranch.trim().take(100),
                        "semester" to record.semester.trim().take(40),
                        "subject" to record.subject.trim().take(100),
                        "examType" to record.examType,
                        "marks" to record.marks,
                        "maximumMarks" to record.maximumMarks,
                        "examDate" to record.examDate.ifBlank { todayDateKey() }.take(30),
                        "notes" to record.notes.trim().take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/academic_records")
            Result.failure(e)
        }
    }

    suspend fun deleteAcademicRecord(userId: String, recordId: String): Result<Unit> =
        try {
            checkUserMatch(userId)
            db.collection("users").document(userId).collection("academic_records").document(recordId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$userId/academic_records/$recordId")
            Result.failure(e)
        }

    // --- COLLEGE CONFIG & ATTENDANCE ---
    fun observeCollegeConfig(userId: String): Flow<CollegeConfig?> =
        db.collection("users").document(userId).collection("college_configs").document("main")
            .snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(CollegeConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                else null
            }
            .handleSnapshotErrors(userId, "users/$userId/college_configs/main")

    suspend fun saveCollegeConfig(config: CollegeConfig): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            require(config.collegeName.isNotBlank()) { "College name is required" }
            val docRef = db.collection("users").document(uid).collection("college_configs").document("main")
            val exists = docRef.get().await().exists()
            val radius = config.radiusMeters.coerceIn(50.0, 5000.0)
            val interval = config.checkIntervalMinutes.coerceIn(15, 240)
            val days = config.workingDays.take(7)
            if (!exists) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "collegeName" to config.collegeName.trim().take(150),
                        "latitude" to config.latitude.coerceIn(-90.0, 90.0),
                        "longitude" to config.longitude.coerceIn(-180.0, 180.0),
                        "radiusMeters" to radius,
                        "startTime" to config.startTime.take(20),
                        "endTime" to config.endTime.take(20),
                        "workingDays" to days,
                        "checkIntervalMinutes" to interval,
                        "monitoringEnabled" to config.monitoringEnabled,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "collegeName" to config.collegeName.trim().take(150),
                        "latitude" to config.latitude.coerceIn(-90.0, 90.0),
                        "longitude" to config.longitude.coerceIn(-180.0, 180.0),
                        "radiusMeters" to radius,
                        "startTime" to config.startTime.take(20),
                        "endTime" to config.endTime.take(20),
                        "workingDays" to days,
                        "checkIntervalMinutes" to interval,
                        "monitoringEnabled" to config.monitoringEnabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/college_configs/main")
            Result.failure(e)
        }
    }

    fun observeAttendanceRecords(userId: String): Flow<List<AttendanceRecord>> =
        db.collection("users").document(userId).collection("attendance")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(60)
            .snapshots()
            .map { it.toObjects(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .handleSnapshotErrors(userId, "users/$userId/attendance")

    suspend fun logAttendanceRecord(record: AttendanceRecord): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "collegeName" to record.collegeName.ifBlank { "College Campus" }.take(150),
                "status" to record.status,
                "eventType" to record.eventType,
                "dateKey" to record.dateKey.ifBlank { todayDateKey() }.take(20),
                "latitude" to record.latitude,
                "longitude" to record.longitude,
                "accuracyMeters" to record.accuracyMeters,
                "note" to record.note.take(300),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("users").document(uid).collection("attendance").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid/attendance")
            Result.failure(e)
        }
    }

    // --- POCKET MONEY & EXPENSES ---
    fun observePocketMoneyPlan(userId: String, monthKey: String = currentMonthKey()): Flow<PocketMoneyPlan?> =
        db.collection("users").document(userId).collection("pocket_money").document(monthKey)
            .snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(PocketMoneyPlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                else null
            }
            .handleSnapshotErrors(userId, "users/$userId/pocket_money/$monthKey")

    suspend fun savePocketMoneyPlan(plan: PocketMoneyPlan): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val mKey = plan.monthKey.ifBlank { currentMonthKey() }
        return try {
            val docRef = db.collection("users").document(uid).collection("pocket_money").document(mKey)
            val exists = docRef.get().await().exists()
            if (!exists) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "monthKey" to mKey,
                        "monthlyAllowance" to plan.monthlyAllowance.coerceAtLeast(0.0),
                        "startingBalance" to plan.startingBalance.coerceAtLeast(0.0),
                        "financialGoals" to plan.financialGoals.take(300),
                        "foodBudget" to plan.foodBudget.coerceAtLeast(0.0),
                        "transportBudget" to plan.transportBudget.coerceAtLeast(0.0),
                        "collegeBudget" to plan.collegeBudget.coerceAtLeast(0.0),
                        "shoppingBudget" to plan.shoppingBudget.coerceAtLeast(0.0),
                        "entertainmentBudget" to plan.entertainmentBudget.coerceAtLeast(0.0),
                        "emergencyBudget" to plan.emergencyBudget.coerceAtLeast(0.0),
                        "savingsTarget" to plan.savingsTarget.coerceAtLeast(0.0),
                        "otherBudget" to plan.otherBudget.coerceAtLeast(0.0),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "monthlyAllowance" to plan.monthlyAllowance.coerceAtLeast(0.0),
                        "startingBalance" to plan.startingBalance.coerceAtLeast(0.0),
                        "financialGoals" to plan.financialGoals.take(300),
                        "foodBudget" to plan.foodBudget.coerceAtLeast(0.0),
                        "transportBudget" to plan.transportBudget.coerceAtLeast(0.0),
                        "collegeBudget" to plan.collegeBudget.coerceAtLeast(0.0),
                        "shoppingBudget" to plan.shoppingBudget.coerceAtLeast(0.0),
                        "entertainmentBudget" to plan.entertainmentBudget.coerceAtLeast(0.0),
                        "emergencyBudget" to plan.emergencyBudget.coerceAtLeast(0.0),
                        "savingsTarget" to plan.savingsTarget.coerceAtLeast(0.0),
                        "otherBudget" to plan.otherBudget.coerceAtLeast(0.0),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/pocket_money/$mKey")
            Result.failure(e)
        }
    }

    fun observeExpenses(userId: String, monthKey: String = currentMonthKey()): Flow<List<ExpenseEntry>> =
        db.collection("users").document(userId).collection("expenses")
            .whereEqualTo("monthKey", monthKey)
            .snapshots()
            .map { snap ->
                snap.toObjects(ExpenseEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .handleSnapshotErrors(userId, "users/$userId/expenses")

    suspend fun saveExpense(expense: ExpenseEntry): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            require(expense.title.isNotBlank()) { "Expense description is required" }
            require(expense.amount > 0.0 && expense.amount <= 1_000_000.0) { "Amount must be positive" }
            val col = db.collection("users").document(uid).collection("expenses")
            if (expense.id.isBlank()) {
                col.document().set(
                    mapOf(
                        "userId" to uid,
                        "monthKey" to expense.monthKey.ifBlank { currentMonthKey() },
                        "category" to expense.category,
                        "title" to expense.title.trim().take(120),
                        "amount" to expense.amount,
                        "dateKey" to expense.dateKey.ifBlank { todayDateKey() },
                        "unnecessaryFlag" to expense.unnecessaryFlag,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                col.document(expense.id).update(
                    mapOf(
                        "category" to expense.category,
                        "title" to expense.title.trim().take(120),
                        "amount" to expense.amount,
                        "dateKey" to expense.dateKey.ifBlank { todayDateKey() },
                        "unnecessaryFlag" to expense.unnecessaryFlag,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/expenses")
            Result.failure(e)
        }
    }

    suspend fun deleteExpense(userId: String, expenseId: String): Result<Unit> =
        try {
            checkUserMatch(userId)
            db.collection("users").document(userId).collection("expenses").document(expenseId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$userId/expenses/$expenseId")
            Result.failure(e)
        }

    // --- SCREEN TIME ---
    fun observeScreenTimeHistory(userId: String): Flow<List<ScreenTimeSummary>> =
        db.collection("users").document(userId).collection("screen_time")
            .snapshots()
            .map { snap ->
                snap.toObjects(ScreenTimeSummary::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.dateKey }
            }
            .handleSnapshotErrors(userId, "users/$userId/screen_time")

    suspend fun upsertScreenTimeSummary(summary: ScreenTimeSummary): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val dKey = summary.dateKey.ifBlank { todayDateKey() }
        return try {
            val docRef = db.collection("users").document(uid).collection("screen_time").document(dKey)
            val exists = docRef.get().await().exists()
            if (!exists) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to dKey,
                        "totalMinutes" to summary.totalMinutes.coerceIn(0, 1440),
                        "targetMinutes" to summary.targetMinutes.coerceIn(30, 1440),
                        "topAppsSummary" to summary.topAppsSummary.take(1000),
                        "permissionGranted" to summary.permissionGranted,
                        "alertLevelReached" to summary.alertLevelReached.coerceIn(0, 3),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "totalMinutes" to summary.totalMinutes.coerceIn(0, 1440),
                        "targetMinutes" to summary.targetMinutes.coerceIn(30, 1440),
                        "topAppsSummary" to summary.topAppsSummary.take(1000),
                        "permissionGranted" to summary.permissionGranted,
                        "alertLevelReached" to summary.alertLevelReached.coerceIn(0, 3),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/screen_time/$dKey")
            Result.failure(e)
        }
    }

    // --- DAILY TASKS ---
    fun observeDailyTasks(userId: String): Flow<List<DailyTask>> =
        db.collection("users").document(userId).collection("daily_tasks")
            .snapshots()
            .map { snap ->
                snap.toObjects(DailyTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy<DailyTask> { it.dateKey }.thenBy { it.startTime })
            }
            .handleSnapshotErrors(userId, "users/$userId/daily_tasks")

    suspend fun saveDailyTask(task: DailyTask): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            require(task.title.isNotBlank()) { "Task title cannot be empty" }
            val col = db.collection("users").document(uid).collection("daily_tasks")
            if (task.id.isBlank()) {
                col.document().set(
                    mapOf(
                        "userId" to uid,
                        "title" to task.title.trim().take(150),
                        "category" to task.category,
                        "priority" to task.priority,
                        "dateKey" to task.dateKey.ifBlank { todayDateKey() }.take(20),
                        "startTime" to task.startTime.ifBlank { "17:00" }.take(20),
                        "endTime" to task.endTime.ifBlank { "18:00" }.take(20),
                        "completed" to task.completed,
                        "aiSuggested" to task.aiSuggested,
                        "reminderEnabled" to task.reminderEnabled,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                col.document(task.id).update(
                    mapOf(
                        "title" to task.title.trim().take(150),
                        "category" to task.category,
                        "priority" to task.priority,
                        "dateKey" to task.dateKey.ifBlank { todayDateKey() }.take(20),
                        "startTime" to task.startTime.ifBlank { "17:00" }.take(20),
                        "endTime" to task.endTime.ifBlank { "18:00" }.take(20),
                        "completed" to task.completed,
                        "reminderEnabled" to task.reminderEnabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/daily_tasks")
            Result.failure(e)
        }
    }

    suspend fun toggleTaskCompleted(userId: String, taskId: String, completed: Boolean): Result<Unit> =
        try {
            checkUserMatch(userId)
            db.collection("users").document(userId).collection("daily_tasks").document(taskId)
                .update(mapOf("completed" to completed, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$userId/daily_tasks/$taskId")
            Result.failure(e)
        }

    suspend fun deleteDailyTask(userId: String, taskId: String): Result<Unit> =
        try {
            checkUserMatch(userId)
            db.collection("users").document(userId).collection("daily_tasks").document(taskId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$userId/daily_tasks/$taskId")
            Result.failure(e)
        }

    // --- AI CONVERSATIONS ---
    fun observeConversation(userId: String): Flow<List<AiConversationMessage>> =
        db.collection("users").document(userId).collection("ai_conversations")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .snapshots()
            .map { it.toObjects(AiConversationMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .handleSnapshotErrors(userId, "users/$userId/ai_conversations")

    suspend fun saveConversationMessage(msg: AiConversationMessage): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val payload = mapOf(
                "userId" to uid,
                "sender" to msg.sender,
                "text" to msg.text.take(4000),
                "language" to msg.language,
                "contextSummary" to msg.contextSummary.take(500),
                "memoryTag" to msg.memoryTag.take(100),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("ai_conversations").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid/ai_conversations")
            Result.failure(e)
        }
    }

    // --- NOTIFICATIONS ---
    fun observeNotifications(userId: String): Flow<List<AppNotification>> =
        db.collection("users").document(userId).collection("notifications")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(80)
            .snapshots()
            .map { it.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .handleSnapshotErrors(userId, "users/$userId/notifications")

    suspend fun createNotification(notif: AppNotification): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val payload = mapOf(
                "userId" to uid,
                "category" to notif.category,
                "title" to notif.title.take(120),
                "message" to notif.message.take(500),
                "read" to notif.read,
                "deliveryStatus" to notif.deliveryStatus,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("notifications").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid/notifications")
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(userId: String, notifId: String): Result<Unit> =
        try {
            checkUserMatch(userId)
            db.collection("users").document(userId).collection("notifications").document(notifId)
                .update(mapOf("read" to true, "deliveryStatus" to "READ", "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$userId/notifications/$notifId")
            Result.failure(e)
        }

    // --- LIVE SESSIONS ---
    suspend fun startLiveSession(mode: String, language: String): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val docRef = db.collection("users").document(uid).collection("live_sessions").document()
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "consentStatus" to "GRANTED",
                    "mode" to mode,
                    "language" to language,
                    "transcriptSummary" to "",
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid/live_sessions")
            Result.failure(e)
        }
    }

    suspend fun endLiveSession(sessionId: String, transcriptSummary: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            db.collection("users").document(uid).collection("live_sessions").document(sessionId)
                .update(
                    mapOf(
                        "status" to "ENDED",
                        "transcriptSummary" to transcriptSummary.take(2000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/live_sessions/$sessionId")
            Result.failure(e)
        }
    }

    // --- FULL ACCOUNT & DATA DELETION ---
    suspend fun deleteAllUserData(userId: String): Result<Unit> =
        try {
            checkUserMatch(userId)
            val subcollections = listOf(
                "academic_records", "college_configs", "attendance", "pocket_money",
                "expenses", "screen_time", "daily_tasks", "ai_conversations",
                "notifications", "live_sessions"
            )
            for (sub in subcollections) {
                val snap = db.collection("users").document(userId).collection(sub).get().await()
                for (doc in snap.documents) {
                    doc.reference.delete().await()
                }
            }
            val conns = db.collection("family_connections").whereEqualTo("studentId", userId).get().await()
            for (doc in conns.documents) doc.reference.delete().await()
            val alerts = db.collection("family_alerts").whereEqualTo("studentId", userId).get().await()
            for (doc in alerts.documents) doc.reference.delete().await()

            db.collection("users").document(userId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$userId")
            Result.failure(e)
        }

    companion object {
        fun todayDateKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        fun currentMonthKey(): String = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
    }
}
