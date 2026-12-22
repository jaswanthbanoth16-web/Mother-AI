package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.BudgetAdjustmentSuggestion
import com.example.data.model.ExpenseCategory
import com.example.data.model.ExpenseEntry
import com.example.data.model.PocketMoneyPlan
import com.example.data.model.safeEnum
import com.example.domain.FinancialInsights
import com.example.ui.components.ChartBarItem
import com.example.ui.components.EmeraldSecondaryButton
import com.example.ui.components.GlassBarChart
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.StatusAlert
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusWarning
import kotlin.math.roundToInt

@Composable
fun PocketMoneyDashboardScreen(
    plan: PocketMoneyPlan?,
    expenses: List<ExpenseEntry>,
    insights: FinancialInsights,
    dismissedSuggestion: Boolean,
    onSetupBudget: (allowance: Double, startingBalance: Double, goals: String) -> Unit,
    onUpdatePlan: (PocketMoneyPlan) -> Unit,
    onAcceptAdjustment: (BudgetAdjustmentSuggestion) -> Unit,
    onRejectAdjustment: () -> Unit,
    onAddExpense: () -> Unit,
    onEditExpense: (ExpenseEntry) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onBack: () -> Unit
) {
    var showBudgetEditor by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            if (plan != null) {
                FloatingActionButton(
                    onClick = onAddExpense,
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.testTag("add_expense_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Expense")
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("pocket_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Text("Pocket Money", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.secondary)
                }
                if (plan != null) {
                    OutlinedButton(onClick = { showBudgetEditor = !showBudgetEditor }) {
                        Text(if (showBudgetEditor) "Close Edit" else "Edit Plan")
                    }
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (plan == null || showBudgetEditor) {
                    item {
                        BudgetSetupCard(
                            existing = plan,
                            onCreateDefault = { a, s, g ->
                                onSetupBudget(a, s, g)
                                showBudgetEditor = false
                            },
                            onSaveCustom = { custom ->
                                onUpdatePlan(custom)
                                showBudgetEditor = false
                            }
                        )
                    }
                }

                if (plan != null) {
                    // Balance Overview
                    item {
                        GlassCard(highlightGold = true) {
                            Text("Remaining Monthly Balance", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "₹${insights.remainingBalance.roundToInt()}",
                                style = MaterialTheme.typography.displayLarge,
                                color = if (insights.remainingBalance < 0) StatusAlert else StatusPresent
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Allowance: ₹${plan.monthlyAllowance.roundToInt()}", style = MaterialTheme.typography.bodyMedium)
                                Text("Spent: ₹${insights.totalSpent.roundToInt()}", style = MaterialTheme.typography.bodyMedium)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Predicted Month-End: ₹${insights.predictedMonthEndBalance.roundToInt()} • Unnecessary Spend: ₹${insights.unnecessarySpendTotal.roundToInt()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (insights.predictedMonthEndBalance < 0) StatusWarning else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Intelligent Budget Adjustment Suggestion (Require Explicit Student Approval)
                    val suggestion = insights.adjustmentSuggestion
                    if (suggestion != null && !dismissedSuggestion) {
                        item {
                            GlassCard(highlightGold = true) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = StatusWarning)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Mother AI Budget Adjustment", style = MaterialTheme.typography.titleMedium, color = StatusWarning)
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(suggestion.motherMessage, style = MaterialTheme.typography.bodyMedium)
                                Spacer(Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    GoldPrimaryButton(
                                        text = "Accept",
                                        onClick = { onAcceptAdjustment(suggestion) },
                                        modifier = Modifier.weight(1f).testTag("accept_budget_adjustment")
                                    )
                                    EmeraldSecondaryButton(
                                        text = "Edit",
                                        onClick = { showBudgetEditor = true },
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedButton(
                                        onClick = onRejectAdjustment,
                                        modifier = Modifier.weight(1f).height(50.dp)
                                    ) {
                                        Text("Reject")
                                    }
                                }
                            }
                        }
                    }

                    // Category Breakdown & Chart
                    item {
                        GlassCard {
                            Text("Category Budgets", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.height(10.dp))
                            val chartItems = ExpenseCategory.entries.filter { plan.budgetFor(it) > 0.0 || (insights.spendingByCategory[it] ?: 0.0) > 0.0 }
                            if (chartItems.isNotEmpty()) {
                                val maxVal = chartItems.maxOf { maxOf(plan.budgetFor(it), insights.spendingByCategory[it] ?: 0.0) }.toFloat().coerceAtLeast(1f)
                                GlassBarChart(
                                    items = chartItems.take(6).map { cat ->
                                        val spent = insights.spendingByCategory[cat] ?: 0.0
                                        val budget = plan.budgetFor(cat)
                                        ChartBarItem(
                                            label = cat.label.take(5),
                                            value = spent.toFloat(),
                                            maxValue = maxVal,
                                            color = if (budget > 0 && spent > budget) StatusAlert else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                )
                                Spacer(Modifier.height(12.dp))
                            }
                            ExpenseCategory.entries.forEach { cat ->
                                val limit = plan.budgetFor(cat)
                                val spent = insights.spendingByCategory[cat] ?: 0.0
                                if (limit > 0.0 || spent > 0.0) {
                                    val ratio = if (limit > 0.0) (spent / limit).toFloat().coerceIn(0f, 1f) else 1f
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(cat.label, style = MaterialTheme.typography.bodyMedium)
                                        Text("₹${spent.roundToInt()} / ₹${limit.roundToInt()}", style = MaterialTheme.typography.labelMedium, color = if (limit > 0 && spent > limit) StatusAlert else MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    LinearProgressIndicator(
                                        progress = { ratio },
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).height(6.dp),
                                        color = if (limit > 0 && spent > limit) StatusAlert else MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    // Expense History
                    item {
                        Text("Recent Expenses", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
                    }
                    if (expenses.isEmpty()) {
                        item {
                            GlassCard {
                                Text("No expenses logged this month. Tap + to add an expense.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    } else {
                        items(expenses, key = { it.id }) { exp ->
                            val cat = safeEnum(exp.category, ExpenseCategory.OTHER)
                            GlassCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(exp.title, style = MaterialTheme.typography.titleMedium)
                                        Text("${cat.label} • ${exp.dateKey}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("₹${exp.amount.roundToInt()}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                                        if (exp.unnecessaryFlag) {
                                            StatusPill("OPTIONAL", StatusWarning)
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                    IconButton(onClick = { onEditExpense(exp) }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit expense", tint = MaterialTheme.colorScheme.secondary)
                                    }
                                    IconButton(onClick = { onDeleteExpense(exp.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete expense", tint = StatusAlert)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BudgetSetupCard(
    existing: PocketMoneyPlan?,
    onCreateDefault: (Double, Double, String) -> Unit,
    onSaveCustom: (PocketMoneyPlan) -> Unit
) {
    var allowance by remember(existing) { mutableStateOf(existing?.monthlyAllowance?.roundToInt()?.toString() ?: "5000") }
    var startingBal by remember(existing) { mutableStateOf(existing?.startingBalance?.roundToInt()?.toString() ?: "0") }
    var goals by remember(existing) { mutableStateOf(existing?.financialGoals ?: "Save ₹1000 monthly") }
    var food by remember(existing) { mutableStateOf(existing?.foodBudget?.roundToInt()?.toString() ?: "1500") }
    var transport by remember(existing) { mutableStateOf(existing?.transportBudget?.roundToInt()?.toString() ?: "1000") }
    var college by remember(existing) { mutableStateOf(existing?.collegeBudget?.roundToInt()?.toString() ?: "1000") }
    var entertainment by remember(existing) { mutableStateOf(existing?.entertainmentBudget?.roundToInt()?.toString() ?: "250") }
    var shopping by remember(existing) { mutableStateOf(existing?.shoppingBudget?.roundToInt()?.toString() ?: "250") }

    GlassCard(highlightGold = true) {
        Text(
            text = if (existing == null) "Setup Monthly Pocket Money" else "Edit Category Budgets",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.secondary
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = allowance,
                onValueChange = { allowance = it },
                label = { Text("Monthly Allowance (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("allowance_input")
            )
            OutlinedTextField(
                value = startingBal,
                onValueChange = { startingBal = it },
                label = { Text("Starting Bal (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = goals,
            onValueChange = { goals = it },
            label = { Text("Financial Goal") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (existing != null) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = food, onValueChange = { food = it }, label = { Text("Food") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = transport, onValueChange = { transport = it }, label = { Text("Transport") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = college, onValueChange = { college = it }, label = { Text("College") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = entertainment, onValueChange = { entertainment = it }, label = { Text("Fun") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = shopping, onValueChange = { shopping = it }, label = { Text("Shop") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(14.dp))
        if (existing == null) {
            GoldPrimaryButton(
                text = "Generate Mother AI Budget Plan",
                onClick = {
                    onCreateDefault(
                        allowance.toDoubleOrNull() ?: 0.0,
                        startingBal.toDoubleOrNull() ?: 0.0,
                        goals
                    )
                },
                modifier = Modifier.fillMaxWidth().testTag("create_budget_button")
            )
        } else {
            GoldPrimaryButton(
                text = "Save Custom Budgets",
                onClick = {
                    onSaveCustom(
                        existing.copy(
                            monthlyAllowance = allowance.toDoubleOrNull() ?: existing.monthlyAllowance,
                            startingBalance = startingBal.toDoubleOrNull() ?: existing.startingBalance,
                            financialGoals = goals,
                            foodBudget = food.toDoubleOrNull() ?: existing.foodBudget,
                            transportBudget = transport.toDoubleOrNull() ?: existing.transportBudget,
                            collegeBudget = college.toDoubleOrNull() ?: existing.collegeBudget,
                            entertainmentBudget = entertainment.toDoubleOrNull() ?: existing.entertainmentBudget,
                            shoppingBudget = shopping.toDoubleOrNull() ?: existing.shoppingBudget
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun ExpenseEntryScreen(
    existing: ExpenseEntry?,
    onSave: (id: String, category: ExpenseCategory, title: String, amount: Double, unnecessary: Boolean) -> Unit,
    onBack: () -> Unit
) {
    var category by remember(existing) {
        mutableStateOf(safeEnum(existing?.category, ExpenseCategory.FOOD))
    }
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var amountText by remember(existing) { mutableStateOf(existing?.amount?.toString().orEmpty()) }
    var unnecessary by remember(existing) { mutableStateOf(existing?.unnecessaryFlag ?: false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = if (existing == null) "Add Daily Expense" else "Edit Expense",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }
        Spacer(Modifier.height(12.dp))
        GlassCard {
            Text("Category", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ExpenseCategory.entries) { cat ->
                    val selected = cat == category
                    Surface(
                        onClick = { category = cat },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                        modifier = Modifier.height(48.dp)
                    ) {
                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(cat.label, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Description (e.g. Lunch, Bus Pass, Textbook)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("expense_title_input")
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Amount (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("expense_amount_input")
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = unnecessary, onCheckedChange = { unnecessary = it })
                Text("Mark as optional / avoidable spend", style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(16.dp))
            GoldPrimaryButton(
                text = "Save Expense",
                onClick = {
                    onSave(
                        existing?.id.orEmpty(),
                        category,
                        title,
                        amountText.toDoubleOrNull() ?: 0.0,
                        unnecessary
                    )
                },
                modifier = Modifier.fillMaxWidth().testTag("save_expense_button")
            )
        }
    }
}
