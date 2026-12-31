package com.app.compras.data.repository

import com.app.compras.data.local.*
import com.app.compras.domain.repository.ShoppingRepository
import javax.inject.Inject

class LocalShoppingRepository @Inject constructor(private val dao: ShoppingDao) : ShoppingRepository {
    override val receipts = dao.receipts()
    override val budgets = dao.budgets()
    override val movements = dao.movements()
    override val lists = dao.shoppingLists()
    override val allEntries = dao.allEntries()
    override fun entries(listId: String) = dao.listEntries(listId)
    override suspend fun addPurchase(purchase: Purchase,lines: List<PurchaseLine>,bought: List<String>) = dao.saveAndMark(purchase,lines,bought)
    override suspend fun replacePurchase(purchase: Purchase,lines: List<PurchaseLine>) = dao.replace(purchase,lines)
    override suspend fun removePurchase(id: String) { dao.delete(id) }
    override suspend fun saveBudgets(values: List<Budget>) = dao.saveBudgets(values)
    override suspend fun saveMovement(value: Movement) = dao.putMovement(value)
    override suspend fun removeMovement(id: String) = dao.removeMovement(id)
    override suspend fun createList(value: ShoppingList) = dao.createList(value)
    override suspend fun addEntries(values: List<ListEntry>) = dao.addEntries(values)
    override suspend fun editEntry(id: String,product: String,quantity: String) = dao.editEntry(id,product,quantity)
    override suspend fun markEntry(id: String,bought: Boolean) = dao.markEntry(id,bought)
}
