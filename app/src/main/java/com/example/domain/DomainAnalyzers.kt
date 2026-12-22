package com.example.domain

import com.example.data.model.AcademicRecord
import com.example.data.model.AppLanguage
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.BudgetAdjustmentSuggestion
import com.example.data.model.DailyTask
import com.example.data.model.ExpenseCategory
import com.example.data.model.ExpenseEntry
import com.example.data.model.PocketMoneyPlan
import com.example.data.model.ScreenTimeSummary
import com.example.data.model.safeEnum
import java.util.Calendar
import kotlin.math.roundToInt

data class AcademicInsights(
    val overallPercentage: Double,
    val totalMarks: Double,
    val totalMaxMarks: Double,
    val weakSubjects: List<String>,
    val strongSubjects: List<String>,
    val decliningSubjects: List<String>,
    val subjectAverages: Map<String, Double>
)

object AcademicAnalysisService {
    fun analyze(records: List<AcademicRecord>): AcademicInsights {
        if (records.isEmpty()) {
            return AcademicInsights(0.0, 0.0, 0.0, emptyList(), emptyList(), emptyList(), emptyMap())
        }
        val totalMarks = records.sumOf { it.marks }
        val totalMax = records.sumOf { it.maximumMarks }.coerceAtLeast(1.0)
        val overallPct = (totalMarks / totalMax) * 100.0

        val bySubject = records.groupBy { it.subject.trim() }
        val subjectAvgs = bySubject.mapValues { (_, list) ->
            val m = list.sumOf { it.marks }
            val mx = list.sumOf { it.maximumMarks }.coerceAtLeast(1.0)
            (m / mx) * 100.0
        }

        val weak = subjectAvgs.filterValues { it < 60.0 }.keys.sorted()
        val strong = subjectAvgs.filterValues { it >= 75.0 }.keys.sorted()

        val declining = bySubject.mapNotNull { (subject, list) ->
            val sorted = list.sortedBy { it.examDate }
            if (sorted.size >= 2) {
                val prev = sorted[sorted.size - 2].percentage
                val latest = sorted.last().percentage
                if (latest < prev - 5.0) subject else null
            } else null
        }

        return AcademicInsights(
            overallPercentage = overallPct,
            totalMarks = totalMarks,
            totalMaxMarks = totalMax,
            weakSubjects = weak,
            strongSubjects = strong,
            decliningSubjects = declining,
            subjectAverages = subjectAvgs
        )
    }
}

data class AttendanceInsights(
    val latestStatus: AttendanceStatus,
    val presentDaysCount: Int,
    val totalChecksCount: Int,
    val attendanceRatePercent: Double
)

object AttendanceAnalysisService {
    fun analyze(records: List<AttendanceRecord>): AttendanceInsights {
        val latest = records.firstOrNull()?.let { safeEnum(it.status, AttendanceStatus.LOCATION_UNAVAILABLE) }
            ?: AttendanceStatus.LOCATION_UNAVAILABLE
        val presentDays = records.filter { it.status == AttendanceStatus.PRESENT.name }.map { it.dateKey }.distinct().size
        val checkedDays = records.filter { it.status != AttendanceStatus.LOCATION_UNAVAILABLE.name }.map { it.dateKey }.distinct().size
        val rate = if (checkedDays > 0) (presentDays.toDouble() / checkedDays) * 100.0 else 0.0
        return AttendanceInsights(latest, presentDays, records.size, rate)
    }
}

data class FinancialInsights(
    val totalSpent: Double,
    val remainingBalance: Double,
    val predictedMonthEndBalance: Double,
    val unnecessarySpendTotal: Double,
    val spendingByCategory: Map<ExpenseCategory, Double>,
    val adjustmentSuggestion: BudgetAdjustmentSuggestion?
)

object FinancialAnalysisService {
    fun defaultPlan(userId: String, monthKey: String, allowance: Double, startingBalance: Double, goals: String): PocketMoneyPlan {
        // Smart Mother AI allocation preserving essentials and 20% combined savings/emergency
        return PocketMoneyPlan(
            userId = userId,
            monthKey = monthKey,
            monthlyAllowance = allowance,
            startingBalance = startingBalance,
            financialGoals = goals,
            foodBudget = (allowance * 0.30).roundToInt().toDouble(),
            transportBudget = (allowance * 0.20).roundToInt().toDouble(),
            collegeBudget = (allowance * 0.20).roundToInt().toDouble(),
            shoppingBudget = (allowance * 0.05).roundToInt().toDouble(),
            entertainmentBudget = (allowance * 0.05).roundToInt().toDouble(),
            emergencyBudget = (allowance * 0.10).roundToInt().toDouble(),
            savingsTarget = (allowance * 0.10).roundToInt().toDouble(),
            otherBudget = 0.0
        )
    }

    fun analyze(plan: PocketMoneyPlan?, expenses: List<ExpenseEntry>, language: AppLanguage): FinancialInsights {
        val spendingByCat = ExpenseCategory.entries.associateWith { cat ->
            expenses.filter { safeEnum(it.category, ExpenseCategory.OTHER) == cat }.sumOf { it.amount }
        }
        val totalSpent = expenses.sumOf { it.amount }
        val availablePool = (plan?.monthlyAllowance ?: 0.0) + (plan?.startingBalance ?: 0.0)
        val remaining = availablePool - totalSpent
        val unnecessaryTotal = expenses.filter { it.unnecessaryFlag || it.category == ExpenseCategory.ENTERTAINMENT.name || it.category == ExpenseCategory.SHOPPING.name }.sumOf { it.amount }

        val cal = Calendar.getInstance()
        val dayOfMonth = cal.get(Calendar.DAY_OF_MONTH).coerceAtLeast(1)
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH).coerceAtLeast(28)
        val dailyBurnRate = totalSpent / dayOfMonth
        val predictedEnd = availablePool - (dailyBurnRate * daysInMonth)

        var suggestion: BudgetAdjustmentSuggestion? = null
        if (plan != null) {
            // Check if any essential or discretionary budget is exceeded
            val exceededCat = ExpenseCategory.entries
                .filter { it != ExpenseCategory.SAVINGS && it != ExpenseCategory.EMERGENCY }
                .firstOrNull { cat ->
                    val budget = plan.budgetFor(cat)
                    budget > 0.0 && (spendingByCat[cat] ?: 0.0) > budget
                }

            if (exceededCat != null) {
                val excess = (spendingByCat[exceededCat] ?: 0.0) - plan.budgetFor(exceededCat)
                val optionalCandidates = listOf(ExpenseCategory.ENTERTAINMENT, ExpenseCategory.SHOPPING, ExpenseCategory.OTHER)
                    .filter { it != exceededCat }
                var toRecover = excess
                val reductions = mutableMapOf<ExpenseCategory, Double>()
                for (opt in optionalCandidates) {
                    if (toRecover <= 0.0) break
                    val remainingOpt = (plan.budgetFor(opt) - (spendingByCat[opt] ?: 0.0)).coerceAtLeast(0.0)
                    if (remainingOpt > 0.0) {
                        val cut = minOf(remainingOpt, toRecover)
                        reductions[opt] = cut
                        toRecover -= cut
                    }
                }
                if (reductions.isNotEmpty()) {
                    val cutsText = reductions.entries.joinToString(", ") { "${it.key.label} by ₹${it.value.roundToInt()}" }
                    val msg = if (language == AppLanguage.TE) {
                        "${exceededCat.teluguLabel} బడ్జెట్ ₹${excess.roundToInt()} దాటింది. $cutsText తగ్గించి బ్యాలెన్స్ చేద్దాం."
                    } else {
                        "You have exceeded your ${exceededCat.label} budget by ₹${excess.roundToInt()}. Let's reduce $cutsText to balance your remaining monthly expenses while protecting emergency savings."
                    }
                    suggestion = BudgetAdjustmentSuggestion(exceededCat, excess, reductions, msg)
                }
            }
        }

        return FinancialInsights(
            totalSpent = totalSpent,
            remainingBalance = remaining,
            predictedMonthEndBalance = predictedEnd,
            unnecessarySpendTotal = unnecessaryTotal,
            spendingByCategory = spendingByCat,
            adjustmentSuggestion = suggestion
        )
    }
}

object ScreenTimeAnalysisService {
    const val DAILY_TARGET_MINUTES = 300 // 5 hours
    const val WARNING_4H_MINUTES = 240
    const val WARNING_4H30M_MINUTES = 270

    fun evaluateAlertLevel(totalMinutes: Int): Int = when {
        totalMinutes >= DAILY_TARGET_MINUTES -> 3
        totalMinutes >= WARNING_4H30M_MINUTES -> 2
        totalMinutes >= WARNING_4H_MINUTES -> 1
        else -> 0
    }

    fun remainingMinutes(totalMinutes: Int): Int = (DAILY_TARGET_MINUTES - totalMinutes).coerceAtLeast(0)

    fun formatMinutes(minutes: Int): String {
        val h = minutes / 60
        val m = minutes % 60
        return "${h}h ${m}m"
    }
}

data class DailyPlanningInsights(
    val todayTotal: Int,
    val todayCompleted: Int,
    val incompleteHighPriority: List<DailyTask>,
    val completionRate: Float
)

object DailyPlanningService {
    fun analyze(tasks: List<DailyTask>, todayKey: String): DailyPlanningInsights {
        val todayTasks = tasks.filter { it.dateKey == todayKey }
        val completed = todayTasks.count { it.completed }
        val rate = if (todayTasks.isNotEmpty()) completed.toFloat() / todayTasks.size else 0f
        val incompleteHigh = todayTasks.filter { !it.completed && it.priority == "HIGH" }
        return DailyPlanningInsights(todayTasks.size, completed, incompleteHigh, rate)
    }
}
