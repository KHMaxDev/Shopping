package com.app.compras

import com.app.compras.domain.repository.ShoppingRepository
import com.app.compras.feature.expenses.ExpensesViewModel
import com.app.compras.feature.lists.ListsViewModel
import com.app.compras.feature.purchases.PurchasesViewModel

/** The real view models over the repository chosen by a test. */
class TestModels(repository: ShoppingRepository) {
    val purchases = PurchasesViewModel(repository)
    val expenses = ExpensesViewModel(repository)
    val lists = ListsViewModel(repository)
}
