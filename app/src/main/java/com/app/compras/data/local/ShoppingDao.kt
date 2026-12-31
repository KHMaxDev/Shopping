package com.app.compras.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

@Entity
data class Purchase(@PrimaryKey val id: String, val store: String, val date: String, val cents: Long,
    @ColumnInfo(defaultValue = "''") val branch: String = "",
    @ColumnInfo(defaultValue = "'Sin clasificar'") val storeType: String = "Sin clasificar", val ticketHash: String? = null)
@Entity(primaryKeys = ["purchaseId","position"], foreignKeys = [ForeignKey(entity = Purchase::class, parentColumns = ["id"], childColumns = ["purchaseId"], onDelete = ForeignKey.CASCADE)])
data class PurchaseLine(val purchaseId: String, val position: Int, val product: String, val quantity: String, val unitCents: Long,
    @ColumnInfo(defaultValue = "'Sin clasificar'") val category: String = "Sin clasificar")
data class Receipt(@Embedded val purchase: Purchase, @Relation(parentColumn="id", entityColumn="purchaseId") val lines: List<PurchaseLine>)
@Entity
data class Budget(@PrimaryKey val period: String, val cents: Long)

private val groupedAmount = Regex("""[1-9]\d{0,2}(,\d{3}){1,2}(\.\d{1,2})?""")

/** Cents for an amount typed or printed in Mexico: 1,234.50 groups thousands, 12,50 uses a decimal comma. */
fun amount(text: String): Long? = runCatching {
    val typed = text.trim()
    val value = if (groupedAmount.matches(typed)) typed.replace(",", "") else typed.replace(',', '.')
    require(value.matches(Regex("""\d{1,9}(\.\d{1,2})?""")))
    BigDecimal(value).movePointRight(2).longValueExact()
}.getOrNull()

fun subtotal(quantity: String, unitCents: Long): Long {
    require(quantity.matches(Regex("""\d{1,5}(\.\d{1,3})?""")) && quantity.toBigDecimal().signum() > 0 && unitCents >= 0)
    return quantity.toBigDecimal().multiply(BigDecimal.valueOf(unitCents)).setScale(0, RoundingMode.HALF_UP).longValueExact()
}

@Entity
data class Movement(@PrimaryKey val id: String, val date: String, val income: Boolean, val cents: Long, val note: String)

@Entity
data class ShoppingList(@PrimaryKey val id: String, val name: String)

@Entity(foreignKeys = [ForeignKey(entity = ShoppingList::class, parentColumns = ["id"], childColumns = ["listId"], onDelete = ForeignKey.CASCADE)], indices = [Index("listId")])
data class ListEntry(@PrimaryKey val id: String, val listId: String, val product: String, val quantity: String, val bought: Boolean = false)

@Dao
abstract class ShoppingDao {
    @Query("SELECT * FROM ShoppingList ORDER BY rowid DESC") abstract fun shoppingLists(): Flow<List<ShoppingList>>
    @Query("SELECT * FROM ListEntry WHERE listId = :listId ORDER BY rowid") abstract fun listEntries(listId: String): Flow<List<ListEntry>>
    @Query("SELECT * FROM ListEntry ORDER BY rowid") abstract fun allEntries(): Flow<List<ListEntry>>
    @Insert abstract suspend fun createList(value: ShoppingList)
    @Insert abstract suspend fun addEntries(values: List<ListEntry>)
    @Query("UPDATE ListEntry SET bought = :bought WHERE id = :id") abstract suspend fun markEntry(id: String, bought: Boolean)
    @Query("UPDATE ListEntry SET product = :product, quantity = :quantity WHERE id = :id") abstract suspend fun editEntry(id: String, product: String, quantity: String)
    @Query("SELECT * FROM Movement ORDER BY date DESC, rowid DESC") abstract fun movements(): Flow<List<Movement>>
    @Upsert abstract suspend fun putMovement(value: Movement)
    @Query("DELETE FROM Movement WHERE id = :id") abstract suspend fun removeMovement(id: String)
    @Transaction @Query("SELECT * FROM Purchase ORDER BY date DESC, rowid DESC")
    abstract fun receipts(): Flow<List<Receipt>>
    @Query("SELECT * FROM Budget") abstract fun budgets(): Flow<List<Budget>>
    @Upsert abstract suspend fun budget(value: Budget)
    @Upsert abstract suspend fun saveBudgets(values: List<Budget>)
    @Query("DELETE FROM Purchase WHERE id = :id") abstract suspend fun delete(id: String): Int
    @Transaction open suspend fun replace(value: Purchase, lines: List<PurchaseLine>) {
        check(delete(value.id) == 1)
        save(value, lines)
    }
    @Insert abstract suspend fun insertPurchase(value: Purchase)
    @Insert abstract suspend fun insertLines(values: List<PurchaseLine>)
    @Transaction open suspend fun save(value: Purchase, lines: List<PurchaseLine>) {
        require(value.store.isNotBlank() && value.cents >= 0)
        LocalDate.parse(value.date)
        require(lines.all { it.purchaseId == value.id && it.product.isNotBlank() })
        require(lines.isEmpty() || lines.sumOf { subtotal(it.quantity,it.unitCents) } == value.cents)
        insertPurchase(value)
        insertLines(lines)
    }
    /** Saves the purchase and marks its list entries, or does neither. */
    @Transaction open suspend fun saveAndMark(value: Purchase, lines: List<PurchaseLine>, bought: List<String>) {
        save(value, lines)
        bought.forEach { markEntry(it, true) }
    }
}





