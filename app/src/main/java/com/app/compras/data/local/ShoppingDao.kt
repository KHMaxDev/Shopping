package com.app.compras.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

@Entity
data class Purchase(@PrimaryKey val id: String, val store: String, val date: String, val cents: Long,
    @ColumnInfo(defaultValue = "''") val branch: String = "",
    @ColumnInfo(defaultValue = "'Sin clasificar'") val storeType: String = "Sin clasificar")
@Entity(primaryKeys = ["purchaseId","position"], foreignKeys = [ForeignKey(entity = Purchase::class, parentColumns = ["id"], childColumns = ["purchaseId"], onDelete = ForeignKey.CASCADE)])
data class PurchaseLine(val purchaseId: String, val position: Int, val product: String, val quantity: String, val unitCents: Long,
    @ColumnInfo(defaultValue = "'Sin clasificar'") val category: String = "Sin clasificar")
data class Receipt(@Embedded val purchase: Purchase, @Relation(parentColumn="id", entityColumn="purchaseId") val lines: List<PurchaseLine>)
@Entity
data class Budget(@PrimaryKey val period: String, val cents: Long)

fun amount(text: String): Long? = runCatching {
    val value = text.trim().replace(',', '.')
    require(value.matches(Regex("""\d{1,9}(\.\d{1,2})?""")))
    BigDecimal(value).movePointRight(2).longValueExact()
}.getOrNull()

fun subtotal(quantity: String, unitCents: Long): Long {
    require(quantity.matches(Regex("""\d{1,5}(\.\d{1,3})?""")) && quantity.toBigDecimal().signum() > 0 && unitCents >= 0)
    return quantity.toBigDecimal().multiply(BigDecimal.valueOf(unitCents)).setScale(0, RoundingMode.HALF_UP).longValueExact()
}

@Entity
data class Movement(@PrimaryKey val id: String, val date: String, val income: Boolean, val cents: Long, val note: String)

@Dao
abstract class ShoppingDao {
    @Query("SELECT * FROM Movement ORDER BY date DESC, rowid DESC") abstract fun movements(): Flow<List<Movement>>
    @Upsert abstract suspend fun putMovement(value: Movement)
    @Query("DELETE FROM Movement WHERE id = :id") abstract suspend fun removeMovement(id: String)
    @Transaction @Query("SELECT * FROM Purchase ORDER BY date DESC, rowid DESC")
    abstract fun receipts(): Flow<List<Receipt>>
    @Query("SELECT * FROM Budget") abstract fun budgets(): Flow<List<Budget>>
    @Upsert abstract suspend fun budget(value: Budget)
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
}



