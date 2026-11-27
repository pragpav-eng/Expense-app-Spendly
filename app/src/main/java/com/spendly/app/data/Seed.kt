package com.spendly.app.data

object Seed {
    private fun c(hex: Long) = hex.toInt()

    val palette = listOf(
        0xFF4FD1C5, 0xFFC6F36B, 0xFFFF7A6B, 0xFF8AB4FF, 0xFFFFC46B, 0xFFB69CFF,
        0xFFFF8FC7, 0xFF6BE3FF, 0xFF7CE3B1, 0xFFFFA26B, 0xFFA3B8C2, 0xFFE8E36B,
    ).map { it.toInt() }

    suspend fun insert(dao: SpendlyDao) {
        dao.upsertAccount(Account(name = "Bank", type = AccountType.BANK, color = c(0xFF1F6FEB), sortOrder = 0))
        dao.upsertAccount(Account(name = "Cash", type = AccountType.CASH, color = c(0xFF2E9E6A), sortOrder = 1))

        listOf(
            "Bills" to "receipt", "Food" to "restaurant", "Groceries" to "cart", "Transport" to "car",
            "Petrol" to "fuel", "Shopping" to "bag", "Entertainment" to "game", "Health" to "health",
            "Education" to "school", "Rent" to "home", "Travel" to "flight", "Utilities" to "bulb",
            "Subscriptions" to "sub", "Others" to "info",
        ).forEachIndexed { i, (name, icon) ->
            dao.upsertCategory(Category(name = name, icon = icon, color = palette[i % palette.size], type = TxType.EXPENSE))
        }
        listOf("Salary" to "work", "Interest" to "savings", "Gifts" to "gift", "Refund" to "refund")
            .forEachIndexed { i, (name, icon) ->
                dao.upsertCategory(Category(name = name, icon = icon, color = palette[(i + 1) % palette.size], type = TxType.INCOME))
            }
    }
}
