package com.example.lab3

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.lab3.ui.theme.LabExpenseTheme
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import java.util.UUID

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LabExpenseTheme {
                ExpenseTrackerApp()
            }
        }
    }
}

private sealed interface Screen {
    data object Dashboard : Screen
    data class Detail(val expenseId: String) : Screen
    data class Form(val expenseId: String? = null) : Screen
}

@Stable
private class ExpenseFormState(initialExpense: Expense?) {
    private val originalId: String? = initialExpense?.id
    private val initialAmountText: String = initialExpense?.amount?.let {
        if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
    } ?: ""
    private val initialCurrency: Currency = initialExpense?.currency ?: Currency.KHR
    private val initialCategory: String = initialExpense?.category ?: ""
    private val initialDate: LocalDate = initialExpense?.date ?: LocalDate.now()
    private val initialRemark: String = initialExpense?.remark ?: ""

    var amountText by mutableStateOf(initialAmountText)
        private set
    var currency by mutableStateOf(initialCurrency)
        private set
    var category by mutableStateOf(initialCategory)
        private set
    var date by mutableStateOf(initialDate)
        private set
    var remark by mutableStateOf(initialRemark)
        private set

    var amountTouched by mutableStateOf(false)
        private set
    var remarkTouched by mutableStateOf(false)
        private set

    var showDiscardDialog by mutableStateOf(false)
    var showDatePicker by mutableStateOf(false)

    val parsedAmount: Double?
        get() = amountText.trim().toDoubleOrNull()

    val isAmountValid: Boolean
        get() = (parsedAmount ?: 0.0) > 0.0

    val isCategoryValid: Boolean
        get() = category.isNotBlank()

    val isRemarkValid: Boolean
        get() = remark.length <= 60

    val showAmountError: Boolean
        get() = amountTouched && !isAmountValid

    val showRemarkError: Boolean
        get() = remarkTouched && !isRemarkValid

    val isFormValid: Boolean
        get() = isAmountValid && isCategoryValid && isRemarkValid

    val hasChanges: Boolean
        get() = amountText != initialAmountText ||
                currency != initialCurrency ||
                category != initialCategory ||
                date != initialDate ||
                remark != initialRemark

    fun onAmountChange(input: String) {
        val filtered = input.filter { it.isDigit() || it == '.' }
        if (filtered.count { it == '.' } <= 1) {
            amountText = filtered
            amountTouched = true
        }
    }

    fun onCurrencyChange(newCurrency: Currency) {
        currency = newCurrency
    }

    fun onCategoryChange(newCategory: String) {
        category = newCategory
    }

    fun onDateChange(newDate: LocalDate) {
        date = newDate
    }

    fun onRemarkChange(input: String) {
        remark = input
        remarkTouched = true
    }

    fun buildExpense(): Expense {
        val validAmount = requireNotNull(parsedAmount)
        return Expense(
            id = originalId ?: UUID.randomUUID().toString(),
            amount = validAmount,
            currency = currency,
            category = category,
            date = date,
            remark = remark.trim()
        )
    }
}

@Composable
private fun ExpenseTrackerApp() {
    val categories = remember {
        listOf("Food & Drink", "Transport", "Shopping", "Utilities", "Entertainment")
    }

    var expenses by remember {
        mutableStateOf(
            listOf(
                Expense(
                    amount = 18000.0,
                    currency = Currency.KHR,
                    category = "Food & Drink",
                    date = LocalDate.now(),
                    remark = "Noodles / គុយទាវ"
                ),
                Expense(
                    amount = 5.0,
                    currency = Currency.USD,
                    category = "Transport",
                    date = LocalDate.now(),
                    remark = "Ride / ធ្វើដំណើរ"
                )
            )
        )
    }

    var currentScreen by remember { mutableStateOf<Screen>(Screen.Dashboard) }
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val filterOptions = remember(categories) { listOf("All") + categories }

    val filteredExpenses = if (selectedCategory == "All") {
        expenses
    } else {
        expenses.filter { it.category == selectedCategory }
    }

    val isEmpty by remember(filteredExpenses) {
        derivedStateOf { filteredExpenses.isEmpty() }
    }

    val targetTotalKhr = filteredExpenses.sumOf { it.toKhr() }.toFloat()
    val animatedTotalKhr by animateFloatAsState(
        targetValue = targetTotalKhr,
        animationSpec = tween(durationMillis = 500),
        label = "totalKhrAnimation"
    )

    val formattedTotal = remember(animatedTotalKhr) {
        val formatter = NumberFormat.getNumberInstance(Locale.US)
        "${formatter.format(animatedTotalKhr.toLong())} KHR"
    }

    when (val screen = currentScreen) {
        is Screen.Dashboard -> {
            DashboardScreen(
                totalText = formattedTotal,
                filterOptions = filterOptions,
                selectedCategory = selectedCategory,
                onSelectCategory = { selectedCategory = it },
                filteredExpenses = filteredExpenses,
                isEmpty = isEmpty,
                snackbarHostState = snackbarHostState,
                onAddClick = { currentScreen = Screen.Form(expenseId = null) },
                onExpenseClick = { id -> currentScreen = Screen.Detail(expenseId = id) },
                onDeleteWithUndo = { target ->
                    val index = expenses.indexOfFirst { it.id == target.id }
                    if (index >= 0) {
                        expenses = expenses.filterNot { it.id == target.id }
                        scope.launch {
                            val result = snackbarHostState.showSnackbar(
                                message = "Expense deleted / បានលុបចំណាយ",
                                actionLabel = "Undo / មិនធ្វើវិញ",
                                duration = SnackbarDuration.Short
                            )
                            if (result == SnackbarResult.ActionPerformed) {
                                val mutable = expenses.toMutableList()
                                mutable.add(index.coerceIn(0, mutable.size), target)
                                expenses = mutable
                            }
                        }
                    }
                }
            )
        }

        is Screen.Detail -> {
            val expense = expenses.find { it.id == screen.expenseId }
            ExpenseDetailScreen(
                expense = expense,
                onNavigateBack = { currentScreen = Screen.Dashboard },
                onEditClick = { id -> currentScreen = Screen.Form(expenseId = id) },
                onConfirmDelete = { id ->
                    expenses = expenses.filterNot { it.id == id }
                    currentScreen = Screen.Dashboard
                }
            )
        }

        is Screen.Form -> {
            val existing = screen.expenseId?.let { id -> expenses.find { it.id == id } }
            ExpenseFormScreen(
                existingExpense = existing,
                categories = categories,
                snackbarHostState = snackbarHostState,
                onNavigateBack = { currentScreen = Screen.Dashboard },
                onSaveExpense = { saved, isEdit ->
                    expenses = if (isEdit) {
                        expenses.map { if (it.id == saved.id) saved else it }
                    } else {
                        expenses + saved
                    }
                    currentScreen = Screen.Dashboard
                    scope.launch {
                        snackbarHostState.showSnackbar("Expense saved")
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DashboardScreen(
    totalText: String,
    filterOptions: List<String>,
    selectedCategory: String,
    onSelectCategory: (String) -> Unit,
    filteredExpenses: List<Expense>,
    isEmpty: Boolean,
    snackbarHostState: SnackbarHostState,
    onAddClick: () -> Unit,
    onExpenseClick: (String) -> Unit,
    onDeleteWithUndo: (Expense) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Expenses / ចំណាយ") }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddClick) {
                Text("+")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Total / សរុប",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = totalText,
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                filterOptions.forEach { option ->
                    FilterChip(
                        selected = selectedCategory == option,
                        onClick = { onSelectCategory(option) },
                        label = { Text(option) }
                    )
                }
            }

            if (isEmpty) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "No expenses yet / មិនទាន់មានចំណាយ",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredExpenses, key = { it.id }) { item ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onExpenseClick(item.id) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.category,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = item.date.toString(),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    if (item.remark.isNotBlank()) {
                                        Text(
                                            text = item.remark,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "${item.amount} ${item.currency.name}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    TextButton(onClick = { onDeleteWithUndo(item) }) {
                                        Text("Delete / លុប")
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpenseFormScreen(
    existingExpense: Expense?,
    categories: List<String>,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onSaveExpense: (Expense, isEdit: Boolean) -> Unit
) {
    val formState = remember(existingExpense?.id) { ExpenseFormState(existingExpense) }

    val attemptBack = {
        if (formState.hasChanges) {
            formState.showDiscardDialog = true
        } else {
            onNavigateBack()
        }
    }

    BackHandler(enabled = true) {
        attemptBack()
    }

    if (formState.showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { formState.showDiscardDialog = false },
            title = { Text("Discard changes?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        formState.showDiscardDialog = false
                        onNavigateBack()
                    }
                ) {
                    Text("Discard")
                }
            },
            dismissButton = {
                TextButton(onClick = { formState.showDiscardDialog = false }) {
                    Text("Keep editing")
                }
            }
        )
    }

    if (formState.showDatePicker) {
        val initialMillis = formState.date
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

        DatePickerDialog(
            onDismissRequest = { formState.showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis)
                                .atZone(ZoneId.systemDefault())
                                .toLocalDate()
                            formState.onDateChange(picked)
                        }
                        formState.showDatePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { formState.showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (existingExpense == null) "Add Expense" else "Edit Expense")
                },
                navigationIcon = {
                    TextButton(onClick = attemptBack) {
                        Text("Back")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = formState.amountText,
                        onValueChange = { formState.onAmountChange(it) },
                        label = { Text("Amount") },
                        singleLine = true,
                        isError = formState.showAmountError,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    AnimatedVisibility(visible = formState.showAmountError) {
                        Text(
                            text = "Enter an amount more than 0",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(start = 12.dp, top = 4.dp)
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    Currency.entries.forEach { curr ->
                        FilterChip(
                            selected = formState.currency == curr,
                            onClick = { formState.onCurrencyChange(curr) },
                            label = { Text(curr.name) }
                        )
                    }
                }
            }

            Text(
                text = "Category / ប្រភេទ",
                style = MaterialTheme.typography.labelLarge
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = formState.category == cat,
                        onClick = { formState.onCategoryChange(cat) },
                        label = { Text(cat) }
                    )
                }
            }
            if (!formState.isCategoryValid) {
                Text(
                    text = "Choose a category",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }

            OutlinedTextField(
                value = formState.date.toString(),
                onValueChange = {},
                readOnly = true,
                label = { Text("Date") },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { formState.showDatePicker = true }
            )

            OutlinedTextField(
                value = formState.remark,
                onValueChange = { formState.onRemarkChange(it) },
                label = { Text("Remark (optional)") },
                supportingText = { Text("${formState.remark.length}/60") },
                isError = formState.showRemarkError,
                modifier = Modifier.fillMaxWidth()
            )
            AnimatedVisibility(visible = formState.showRemarkError) {
                Text(
                    text = "Use 60 characters or fewer",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = {
                    if (formState.isFormValid) {
                        onSaveExpense(formState.buildExpense(), existingExpense != null)
                    }
                },
                enabled = formState.isFormValid,
                colors = ButtonDefaults.buttonColors(
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save")
            }
        }
    }
}