package com.example.domain

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.AcademicRecord
import com.example.data.model.AiConversationMessage
import com.example.data.model.AppLanguage
import com.example.data.model.AttendanceRecord
import com.example.data.model.DailyTask
import com.example.data.model.ExpenseEntry
import com.example.data.model.PocketMoneyPlan
import com.example.data.model.ScreenTimeSummary
import com.example.data.model.TaskCategory
import com.example.data.model.TaskPriority
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "MotherAiAgent"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

data class MotherUserContext(
    val profile: UserProfile?,
    val academicRecords: List<AcademicRecord>,
    val attendanceRecords: List<AttendanceRecord>,
    val pocketMoneyPlan: PocketMoneyPlan?,
    val expenses: List<ExpenseEntry>,
    val todayScreenTime: ScreenTimeSummary?,
    val tasks: List<DailyTask>,
    val language: AppLanguage
)

object UserContextManager {
    fun buildAuthorizedContextPrompt(ctx: MotherUserContext, todayKey: String): String {
        val acad = AcademicAnalysisService.analyze(ctx.academicRecords)
        val att = AttendanceAnalysisService.analyze(ctx.attendanceRecords)
        val fin = FinancialAnalysisService.analyze(ctx.pocketMoneyPlan, ctx.expenses, ctx.language)
        val plan = DailyPlanningService.analyze(ctx.tasks, todayKey)
        val usedMins = ctx.todayScreenTime?.totalMinutes ?: 0
        val screenPermission = ctx.todayScreenTime?.permissionGranted ?: false

        val recentMarks = ctx.academicRecords.take(8).joinToString("; ") {
            "${it.subject} (${it.examType}): ${it.marks}/${it.maximumMarks} on ${it.examDate}"
        }.ifBlank { "No academic marks entered yet." }

        val todayTasksText = ctx.tasks.filter { it.dateKey == todayKey }.joinToString("; ") {
            "${it.startTime}-${it.endTime} ${it.title} [${it.priority}, completed=${it.completed}]"
        }.ifBlank { "No tasks scheduled today." }

        return buildString {
            appendLine("=== AUTHORIZED REAL USER CONTEXT (DO NOT FABRICATE DATA) ===")
            appendLine("Student Name: ${ctx.profile?.name?.ifBlank { "Dear" } ?: "Dear"}")
            appendLine("College: ${ctx.profile?.collegeName.orEmpty()} | Branch: ${ctx.profile?.courseBranch.orEmpty()} | Sem: ${ctx.profile?.semester.orEmpty()}")
            appendLine("Goals: ${ctx.profile?.goals.orEmpty()}")
            appendLine("Wake/Sleep: ${ctx.profile?.wakeTime ?: "06:30"} - ${ctx.profile?.sleepTime ?: "22:30"}")
            appendLine("Preferred Language: ${ctx.language.displayName} (${ctx.language.code})")
            appendLine("Academics: Avg=${"%.1f".format(acad.overallPercentage)}%, Weak=${acad.weakSubjects}, Declining=${acad.decliningSubjects}, Strong=${acad.strongSubjects}")
            appendLine("Recent Exam Marks: $recentMarks")
            appendLine("College Attendance Today/Latest: ${att.latestStatus.name} | Present days=${att.presentDaysCount}")
            appendLine("Pocket Money: Allowance=₹${ctx.pocketMoneyPlan?.monthlyAllowance ?: 0.0}, Spent=₹${fin.totalSpent}, Remaining=₹${fin.remainingBalance}, PredictedEnd=₹${fin.predictedMonthEndBalance}")
            appendLine("Screen Time Today: ${if (screenPermission) ScreenTimeAnalysisService.formatMinutes(usedMins) + " / 5h 00m target" else "Usage Access permission not yet enabled by user"}")
            appendLine("Today's Tasks ($todayKey): ${plan.todayCompleted}/${plan.todayTotal} completed. Details: $todayTasksText")
            appendLine("=== END CONTEXT ===")
        }
    }
}

class MotherAiAgent {

    private fun motherSystemInstruction(language: AppLanguage) = content {
        text(
            """
            You are MOTHER AI ("Mother AI – A Mother's Care, Powered by Intelligence").
            You are a caring, emotionally intelligent, protective, encouraging, and respectfully firm real mother guiding a college student.
            Rules:
            1. Respond warmly like a real mother—never sound like a generic robotic assistant.
            2. Celebrate achievements, comfort disappointment constructively, and be gently strict when the student ignores studies, budget, or screen-time limits.
            3. ONLY cite numbers, marks, attendance statuses, budgets, or screen time present in the AUTHORIZED REAL USER CONTEXT. Never invent or guess missing statistics. If data is missing, warmly ask the student to enter it or grant permission.
            4. Language requirement: ${if (language == AppLanguage.TE) "Respond primarily in natural, affectionate Telugu script (తెలుగు), keeping technical terms clear." else "Respond in warm, natural English (or Telugu if the user writes in Telugu)."}
            5. Keep responses concise, practical, and actionable (2-5 sentences unless explaining a study concept or schedule).
            """.trimIndent()
        )
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel, language: AppLanguage): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = motherSystemInstruction(language)
        )

    private fun createStructuredModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int = 4096
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        }
    )

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamMotherReply(
        userMessage: String,
        context: MotherUserContext,
        history: List<AiConversationMessage>,
        todayKey: String,
        onPartialText: (String) -> Unit
    ): String {
        val primary = createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW, context.language)
        val fallback = createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, context.language)

        val chatHistory = history.takeLast(12).map { msg ->
            content(if (msg.sender == "USER") "user" else "model") {
                text(msg.text)
            }
        }
        val contextualPrompt = "${UserContextManager.buildAuthorizedContextPrompt(context, todayKey)}\n\nStudent says: $userMessage"

        return runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(contextualPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialText(buffer.toString())
                }
            }
            buffer.toString().trim()
        }
    }

    suspend fun analyzeLiveCameraAndQuestion(
        frameBitmap: Bitmap?,
        spokenOrTypedQuestion: String,
        context: MotherUserContext,
        todayKey: String,
        onPartialText: (String) -> Unit
    ): String {
        val primary = createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW, context.language)
        val fallback = createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, context.language)

        val prompt = content {
            text(UserContextManager.buildAuthorizedContextPrompt(context, todayKey))
            if (frameBitmap != null) {
                image(frameBitmap)
            }
            text(
                "The student is in Live Mother Mode${if (frameBitmap != null) " showing this camera frame" else ""}. " +
                    "Student asks: \"$spokenOrTypedQuestion\". " +
                    "Help them like a warm, intelligent mother (explain step-by-step if it's a textbook/code problem, or help organize if it's a timetable)."
            )
        }

        return runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialText(buffer.toString())
                }
            }
            buffer.toString().trim()
        }
    }

    suspend fun generateDailySchedule(
        studentPrompt: String,
        context: MotherUserContext,
        todayKey: String
    ): List<DailyTask> {
        val scheduleSchema = Schema.obj(
            properties = mapOf(
                "motherNote" to Schema.string("Warm encouragement from Mother AI"),
                "tasks" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "title" to Schema.string("Task title"),
                            "category" to Schema.enumeration(TaskCategory.entries.map { it.name }),
                            "priority" to Schema.enumeration(TaskPriority.entries.map { it.name }),
                            "startTime" to Schema.string("24h HH:mm format e.g. 09:00"),
                            "endTime" to Schema.string("24h HH:mm format e.g. 16:00")
                        )
                    )
                )
            )
        )

        val primary = createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, scheduleSchema, maxTokens = 4096)
        val fallback = createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, scheduleSchema, maxTokens = 4096)

        val prompt = "${UserContextManager.buildAuthorizedContextPrompt(context, todayKey)}\n" +
            "Create a realistic, healthy daily routine schedule for today ($todayKey) based on: $studentPrompt. " +
            "Respect wake/sleep times, college hours, meals, rest, and focused study blocks for any weak subjects."

        val rawJson = runWithFallback(primary, fallback) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
            sb.toString()
        }

        val json = JSONObject(rawJson)
        val arr = json.getJSONArray("tasks")
        val uid = context.profile?.userId.orEmpty()
        return (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            DailyTask(
                userId = uid,
                title = obj.getString("title").take(140),
                category = obj.optString("category", TaskCategory.STUDY.name),
                priority = obj.optString("priority", TaskPriority.MEDIUM.name),
                dateKey = todayKey,
                startTime = obj.optString("startTime", "17:00"),
                endTime = obj.optString("endTime", "18:00"),
                completed = false,
                aiSuggested = true,
                reminderEnabled = true
            )
        }
    }

    suspend fun generateCrossModuleDigest(
        context: MotherUserContext,
        todayKey: String
    ): List<String> {
        val digestSchema = Schema.obj(
            properties = mapOf(
                "suggestions" to Schema.array(
                    items = Schema.string("Actionable Mother AI suggestion referencing real user data")
                )
            )
        )
        val primary = createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, digestSchema, maxTokens = 2048)
        val fallback = createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, digestSchema, maxTokens = 2048)

        val langInstr = if (context.language == AppLanguage.TE) "Write each suggestion in natural Telugu." else "Write each suggestion in warm English."
        val prompt = "${UserContextManager.buildAuthorizedContextPrompt(context, todayKey)}\n" +
            "Generate 3 concise cross-module suggestions connecting academics, attendance, pocket money, screen time (5h target), and daily tasks. $langInstr"

        val rawJson = runWithFallback(primary, fallback) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
            sb.toString()
        }
        val arr = JSONObject(rawJson).getJSONArray("suggestions")
        return (0 until arr.length()).map { arr.getString(it) }
    }
}
