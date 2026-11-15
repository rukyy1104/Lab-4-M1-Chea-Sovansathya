package com.example.lab3

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.lab3.ui.theme.LabExpenseTheme
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

private const val LOG_TAG = "PocketLedger"

data class Expense(
    val id: String,
    val amount: Double,
    val currency: String,
    val category: String,
    val date: LocalDate,
    val remark: String? = null
)

private data class DeletedExpense(val expense: Expense, val oldIndex: Int)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        android.util.Log.d(LOG_TAG, "onCreate")
        setContent { LabExpenseTheme { ExpenseApp() } }
    }

    override fun onStart() {
        super.onStart()
        android.util.Log.d(LOG_TAG, "onStart")
    }

    override fun onResume() {
        super.onResume()
        android.util.Log.d(LOG_TAG, "onResume")
    }

    override fun onPause() {
        android.util.Log.d(LOG_TAG, "onPause")
        super.onPause()
    }

    override fun onStop() {
        android.util.Log.d(LOG_TAG, "onStop")
        super.onStop()
    }

    override fun onDestroy() {
        android.util.Log.d(LOG_TAG, "onDestroy")
        super.onDestroy()
    }
}

/* This parent holds the state. DashboardScreen below receives data and callbacks. */
@Composable
private fun ExpenseApp() {
    val expenses = remember {
        mutableStateListOf<Expense>().apply { addAll(sampleExpenses()) }
    }
    var pendingDelete by remember { mutableStateOf<DeletedExpense?>(null) }

    DashboardScreen(
        expenses = expenses.toList(),
        hasUndo = pendingDelete != null,
        onAddExpense = {
            val newExpense = Expense(
                id = UUID.randomUUID().toString(),
                amount = 12500.0,
                currency = "KHR",
                category = "food",
                date = LocalDate.now()
            )
            expenses.add(0, newExpense)
            android.util.Log.d(LOG_TAG, "Added expense ${newExpense.id}")
        },
        onDeleteExpense = { expense ->
            val index = expenses.indexOfFirst { it.id == expense.id }
            if (index >= 0) {
                val removed = expenses.removeAt(index)
                pendingDelete = DeletedExpense(removed, index)
                android.util.Log.d(LOG_TAG, "Deleted expense ${removed.id}")
            }
        },
        onUndoDelete = {
            val deleted = pendingDelete
            if (deleted != null) {
                expenses.add(deleted.oldIndex.coerceIn(0, expenses.size), deleted.expense)
                pendingDelete = null
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DashboardScreen(
    expenses: List<Expense>,
    hasUndo: Boolean,
    onAddExpense: () -> Unit,
    onDeleteExpense: (Expense) -> Unit,
    onUndoDelete: () -> Unit
) {
    val addDescription = stringResource(R.string.add_expense)

    Scaffold(
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.app_name)) })
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddExpense,
                modifier = Modifier.semantics {
                    contentDescription = addDescription
                }
            ) {
                Text(stringResource(R.string.add_expense_short))
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(dimensionResource(R.dimen.space_medium)),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.space_medium))
        ) {
            item {
                val thisMonth = YearMonth.now()
                val total = expenses
                    .filter { YearMonth.from(it.date) == thisMonth }
                    .sumOf { it.amount }

                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(dimensionResource(R.dimen.space_large))) {
                        Text(
                            stringResource(R.string.this_month_total),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            amountText(total, "KHR"),
                            style = MaterialTheme.typography.headlineMedium
                        )
                    }
                }
            }

            item { CategorySummary(expenses) }

            if (hasUndo) {
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(dimensionResource(R.dimen.space_medium)),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(stringResource(R.string.expense_deleted))
                            TextButton(onClick = onUndoDelete) {
                                Text(stringResource(R.string.undo))
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    stringResource(R.string.recent_expenses),
                    style = MaterialTheme.typography.titleLarge
                )
            }

            if (expenses.isEmpty()) {
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(dimensionResource(R.dimen.space_medium))) {
                            Text(
                                stringResource(R.string.empty_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(stringResource(R.string.empty_message))
                        }
                    }
                }
            } else {
                items(expenses, key = { it.id }) { expense ->
                    ExpenseRow(expense, onDelete = { onDeleteExpense(expense) })
                }
            }
        }
    }
}

@Composable
private fun CategorySummary(expenses: List<Expense>) {
    val totals = expenses
        .groupBy { it.category }
        .mapValues { entry -> entry.value.sumOf { it.amount } }
        .toList()
        .sortedByDescending { it.second }

    Card(Modifier.fillMaxWidth()) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(dimensionResource(R.dimen.space_medium)),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.space_small))
        ) {
            Text(
                stringResource(R.string.category_spending),
                style = MaterialTheme.typography.titleMedium
            )

            val largest = (totals.maxOfOrNull { it.second } ?: 1.0).coerceAtLeast(1.0)
            totals.forEach { (category, total) ->
                Text(
                    stringResource(
                        R.string.category_amount,
                        categoryName(category),
                        amountText(total, "KHR")
                    )
                )
                LinearProgressIndicator(
                    progress = (total / largest).toFloat(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(dimensionResource(R.dimen.bar_height))
                )
            }
        }
    }
}

@Composable
private fun ExpenseRow(expense: Expense, onDelete: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(dimensionResource(R.dimen.space_medium)),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    amountText(expense.amount, expense.currency),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    stringResource(
                        R.string.expense_details,
                        categoryName(expense.category),
                        expense.date.format(
                            DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.getDefault())
                        )
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            TextButton(onClick = onDelete) {
                Text(stringResource(R.string.delete))
            }
        }
    }
}

@Composable
private fun categoryName(category: String): String = when (category) {
    "food" -> stringResource(R.string.category_food)
    "transport" -> stringResource(R.string.category_transport)
    "bills" -> stringResource(R.string.category_bills)
    "shopping" -> stringResource(R.string.category_shopping)
    else -> stringResource(R.string.category_other)
}

@Composable
private fun amountText(amount: Double, currency: String): String =
    stringResource(
        R.string.amount_format,
        String.format(Locale.getDefault(), "%.2f", amount),
        currency
    )

private fun sampleExpenses() = listOf(
    Expense(UUID.randomUUID().toString(), 18000.0, "KHR", "food", LocalDate.now().minusDays(1)),
    Expense(UUID.randomUUID().toString(), 8000.0, "KHR", "transport", LocalDate.now().minusDays(2)),
    Expense(UUID.randomUUID().toString(), 45000.0, "KHR", "bills", LocalDate.now().minusDays(3)),
    Expense(UUID.randomUUID().toString(), 22000.0, "KHR", "shopping", LocalDate.now().minusDays(4))
)

@Preview(showBackground = true)
@Composable
private fun ExpenseRowPreview() {
    LabExpenseTheme {
        ExpenseRow(
            Expense("preview", 18000.0, "KHR", "food", LocalDate.now()),
            onDelete = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun DashboardPreview() {
    LabExpenseTheme {
        DashboardScreen(
            expenses = sampleExpenses(),
            hasUndo = true,
            onAddExpense = {},
            onDeleteExpense = {},
            onUndoDelete = {}
        )
    }
}