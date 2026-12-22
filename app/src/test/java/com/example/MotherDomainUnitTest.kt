package com.example

import com.example.data.model.AcademicRecord
import com.example.data.model.AppLanguage
import com.example.data.model.AttendanceStatus
import com.example.data.model.CollegeConfig
import com.example.data.model.DailyTask
import com.example.data.model.ExpenseCategory
import com.example.data.model.ExpenseEntry
import com.example.domain.AcademicAnalysisService
import com.example.domain.DailyPlanningService
import com.example.domain.FinancialAnalysisService
import com.example.domain.ScreenTimeAnalysisService
import com.example.service.CollegeLocationManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MotherDomainUnitTest {

    @Test
    fun `academic analysis detects weak strong and declining subjects`() {
        val records = listOf(
            AcademicRecord(id = "1", subject = "Mathematics", marks = 45.0, maximumMarks = 100.0, examDate = "2026-09-01"),
            AcademicRecord(id = "2", subject = "Java", marks = 85.0, maximumMarks = 100.0, examDate = "2026-09-01"),
            AcademicRecord(id = "3", subject = "Java", marks = 72.0, maximumMarks = 100.0, examDate = "2026-10-01")
        )
        val insights = AcademicAnalysisService.analyze(records)
        assertTrue(insights.weakSubjects.contains("Mathematics"))
        assertTrue(insights.strongSubjects.contains("Java"))
        assertTrue(insights.decliningSubjects.contains("Java"))
    }

    @Test
    fun `financial analysis proposes rebalancing when food exceeds budget`() {
        val plan = FinancialAnalysisService.defaultPlan("u1", "2026-10", 5000.0, 500.0, "Save for exam fees")
        val expenses = listOf(
            ExpenseEntry(id = "e1", category = ExpenseCategory.FOOD.name, title = "Mess & Canteen", amount = 1800.0),
            ExpenseEntry(id = "e2", category = ExpenseCategory.ENTERTAINMENT.name, title = "Movie", amount = 100.0)
        )
        val insights = FinancialAnalysisService.analyze(plan, expenses, AppLanguage.EN)
        assertEquals(1900.0, insights.totalSpent, 0.01)
        assertEquals(3600.0, insights.remainingBalance, 0.01)
        assertNotNull(insights.adjustmentSuggestion)
        assertEquals(ExpenseCategory.FOOD, insights.adjustmentSuggestion?.exceededCategory)
        assertEquals(300.0, insights.adjustmentSuggestion?.exceededAmount ?: 0.0, 0.01)
    }

    @Test
    fun `screen time alert levels trigger at 4h 4h30m and 5h thresholds`() {
        assertEquals(0, ScreenTimeAnalysisService.evaluateAlertLevel(120))
        assertEquals(1, ScreenTimeAnalysisService.evaluateAlertLevel(240))
        assertEquals(2, ScreenTimeAnalysisService.evaluateAlertLevel(270))
        assertEquals(3, ScreenTimeAnalysisService.evaluateAlertLevel(300))
        assertEquals(60, ScreenTimeAnalysisService.remainingMinutes(240))
        assertEquals(0, ScreenTimeAnalysisService.remainingMinutes(340))
    }

    @Test
    fun `college attendance evaluates PRESENT NOT_DETECTED and LOCATION_UNAVAILABLE`() {
        val config = CollegeConfig(
            collegeName = "JNTU Hyderabad",
            latitude = 17.4933,
            longitude = 78.3914,
            radiusMeters = 250.0
        )

        assertEquals(
            AttendanceStatus.PRESENT,
            CollegeLocationManager.evaluatePresenceCoords(17.4934, 78.3915, 15f, config).first
        )
        assertEquals(
            AttendanceStatus.NOT_DETECTED,
            CollegeLocationManager.evaluatePresenceCoords(17.5200, 78.4200, 15f, config).first
        )
        assertEquals(
            AttendanceStatus.LOCATION_UNAVAILABLE,
            CollegeLocationManager.evaluatePresenceCoords(null, null, 0f, config).first
        )
    }

    @Test
    fun `daily planning insights compute completion and high priority remaining`() {
        val tasks = listOf(
            DailyTask(id = "t1", title = "Math Revision", priority = "HIGH", dateKey = "2026-10-18", completed = false),
            DailyTask(id = "t2", title = "Lab Record", priority = "MEDIUM", dateKey = "2026-10-18", completed = true)
        )
        val insights = DailyPlanningService.analyze(tasks, "2026-10-18")
        assertEquals(2, insights.todayTotal)
        assertEquals(1, insights.todayCompleted)
        assertEquals(0.5f, insights.completionRate, 0.01f)
        assertEquals(1, insights.incompleteHighPriority.size)
    }
}
