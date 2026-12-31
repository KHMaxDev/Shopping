package com.app.compras.domain.repository

import com.app.compras.data.local.*
import kotlinx.coroutines.flow.Flow

interface ShoppingRepository {
    val receipts: Flow<List<Receipt>>
    val budgets: Flow<List<Budget>>
    val movements: Flow<List<Movement>>
    val lists: Flow<List<ShoppingList>>
    val allEntries: Flow<List<ListEntry>>
    fun entries(listId: String): Flow<List<ListEntry>>
    /** Also marks the [bought] list entries, in the same operation. */
    suspend fun addPurchase(purchase: Purchase,lines: List<PurchaseLine>,bought: List<String> = emptyList())
    suspend fun replacePurchase(purchase: Purchase,lines: List<PurchaseLine>)
    suspend fun removePurchase(id: String)
    suspend fun saveBudgets(values: List<Budget>)
    suspend fun saveMovement(value: Movement)
    suspend fun removeMovement(id: String)
    suspend fun createList(value: ShoppingList)
    suspend fun addEntries(values: List<ListEntry>)
    suspend fun editEntry(id: String,product: String,quantity: String)
    suspend fun markEntry(id: String,bought: Boolean)
}
