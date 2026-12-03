package com.example.lab3

import java.time.LocalDate
import java.util.UUID

const val USD_TO_KHR_RATE = 4_000.0

enum class Currency {
    KHR,
    USD
}

data class Expense(
    val id: String = UUID.randomUUID().toString(),
    val amount: Double,
    val currency: Currency,
    val category: String,
    val date: LocalDate,
    val remark: String = ""
) {
    fun toKhr(): Double = when (currency) {
        Currency.KHR -> amount
        Currency.USD -> amount * USD_TO_KHR_RATE
    }
}