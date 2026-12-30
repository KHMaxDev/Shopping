package com.app.compras

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.app.compras.data.local.*
import com.app.compras.domain.shopping.parseListRow
import com.app.compras.domain.shopping.unitQuote
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class ShoppingListsTest {
    @Test fun compareCompatiblePresentations() {
        val kilo = unitQuote("Arroz 1 kg",2800)!!
        val half = unitQuote("Arroz 500 g",1600)!!
        assertEquals(kilo.unit,half.unit)
        assertEquals(2800,kilo.cents.toInt())
        assertEquals(3200,half.cents.toInt())
        assertNotEquals(kilo.unit,unitQuote("Arroz 1 L",1600)!!.unit)
        assertNull(unitQuote("Arroz",1600))
        assertNull(unitQuote("Arroz 0 kg",1600))
    }

    @Test fun estimateUsesMatchingPresentationAndKnownPricesOnly() {
        val receipt = Receipt(Purchase("p","Tienda","2026-12-01",4400),listOf(
            PurchaseLine("p",0,"Arroz 1 kg","1",2800),PurchaseLine("p",1,"Arroz 500 g","1",1600)))
        val entries = listOf("Arroz 1 kg","Arroz 500 g","Pan").map { ListEntry(it,"a",it,"1") }
        val known = com.app.compras.domain.shopping.estimateEntries(entries,listOf(receipt),java.time.LocalDate.parse("2026-12-02"))
        assertEquals(2,known.size)
        assertEquals(4400L,known.sum())
    }

    @Test fun frequentSuggestionsUseSeparateRecentReceiptsAndExcludeListedProducts() {
        val today = java.time.LocalDate.parse("2026-12-07")
        fun receipt(id: String, daysAgo: Long, vararg names: String) = Receipt(
            Purchase(id,"Centro",today.minusDays(daysAgo).toString(),names.size * 100L),
            names.mapIndexed { index,name -> PurchaseLine(id,index,name,"1",100) }
        )
        val receipts = listOf(
            receipt("a",89,"PAN","Leche","Sal","Arroz"),
            receipt("b",0,"Pan","Pan","Leche","Arroz","Café","Café"),
            receipt("c",90,"Sal"), receipt("d",-1,"Sal"), receipt("e",1,"Leche")
        )
        val listed = listOf(ListEntry("1","a"," arroz ","1",true))
        val result = com.app.compras.domain.shopping.frequentProducts(listed,receipts,today)
        assertEquals(listOf("Leche","Pan"),result.map { it.name })
        assertEquals(listOf(3,2),result.map { it.purchases })
        assertEquals(today.toString(),result.first().lastDate)
    }
    @Test fun storeChoicesUseLatestMatchingPricePerBranchAndPreserveTies() {
        val date = java.time.LocalDate.parse("2026-12-07")
        fun receipt(branch: String, age: Long, cents: Long, product: String = "Arroz 1 kg"): Receipt {
            val id = "$branch-$age-$product"
            return Receipt(Purchase(id,"Mercado",date.minusDays(age).toString(),cents,branch),
                listOf(PurchaseLine(id,0,product,"1",cents)))
        }
        val history = listOf(receipt("Centro",4,500),receipt("Centro",1,3100),receipt("Norte",7,2800),
            receipt("Vieja",8,100),receipt("Futura",-1,100),receipt("Sur",1,500,"Arroz 500 g"))
        val pending = ListEntry("a","lista"," arroz 1 kg ","2")
        val entries = listOf(pending,pending.copy(id="b",product="Café"),pending.copy(id="c",bought=true))
        val choices = com.app.compras.domain.shopping.storeChoices(entries,history,date)
        assertEquals(2,choices.size)
        assertEquals(2,choices.first().storeCount)
        assertEquals("Norte",choices.first().lowest.single().purchase.branch)
        assertEquals(5600L,subtotal(pending.quantity,choices.first().lowest.single().unitCents))
        assertTrue(choices.last().lowest.isEmpty())
        val tied = com.app.compras.domain.shopping.storeChoices(entries,history + receipt("Centro",0,2800),date)
        assertEquals(listOf("Centro","Norte"),tied.first().lowest.map { it.purchase.branch })
    }

    @Test fun completeBasketIncludesQuantitiesAndBoughtItemsAndRanksOnlyFullCoverageFirst() {
        val date = java.time.LocalDate.parse("2026-12-07")
        val entries = listOf(ListEntry("1","a","Arroz","1.5"),ListEntry("2","a","Pan","2",true))
        fun receipt(branch: String, age: Long, vararg products: Pair<String,Long>): Receipt {
            val purchase = Purchase(branch + age,"Mercado",date.minusDays(age).toString(),0,branch)
            return Receipt(purchase, products.mapIndexed { i,(name,price) -> PurchaseLine(purchase.id,i,name,"1",price) })
        }
        val receipts = listOf(receipt("Centro",5,"Arroz" to 400L,"Pan" to 200L),
            receipt("Centro",0,"Arroz" to 101L),receipt("Sur",1,"Arroz" to 101L,"Pan" to 200L),
            receipt("Norte",0,"Arroz" to 50L),receipt("Norte",8,"Pan" to 10L))
        val baskets = com.app.compras.domain.shopping.basketPrices(entries,receipts,date)
        assertEquals(listOf(552L,552L,75L),baskets.map { it.knownCents })
        assertEquals(listOf("Mercado · Centro","Mercado · Sur","Mercado · Norte"),baskets.map { it.label })
        assertEquals(listOf(entries.last()),baskets.last().missing)
        assertTrue(com.app.compras.domain.shopping.basketPrices(entries,emptyList(),date).isEmpty())
    }

    @Test fun dictationPreservesProductNamesAndDecimalQuantities() {
        val rows = com.app.compras.domain.shopping.dictatedRows("Dos panes, siguiente artículo, 1,5 litros de leche y tres manzanas.")
        assertEquals(listOf("panes" to "2", "litros de leche" to "1.5", "manzanas" to "3"),
            rows.lines().map(::parseListRow))
        assertEquals("sal y pimienta",com.app.compras.domain.shopping.dictatedRows("sal y pimienta"))
        assertEquals("",com.app.compras.domain.shopping.dictatedRows(" , ; "))
    }

    @Test fun importedRowsCanBeCorrectedBeforeSaving() {
        assertEquals("Arroz 1 kg" to "2",parseListRow("2 x Arroz 1 kg"))
        assertEquals("Leche" to "1.5",parseListRow("1,5 Leche"))
        assertEquals("Pan" to "1",parseListRow("Pan"))
        assertEquals("Pan" to "2",parseListRow("2xPan"))
        assertEquals("Arroz" to "3",parseListRow("3 ×Arroz"))
        assertNull(parseListRow("0 Leche"))
    }

    @Test fun listChangesStayInTheirListAndCreateNoPurchase() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(),ComprasDatabase::class.java).build()
        try {
            val dao = db.shoppingDao()
            dao.createList(ShoppingList("a","Casa"))
            dao.createList(ShoppingList("b","Oficina"))
            dao.addEntries(listOf(ListEntry("1","a","Arroz","1"),ListEntry("2","b","Pan","1")))
            dao.editEntry("1","Arroz 1 kg","2")
            dao.markEntry("1",true)
            assertEquals(ListEntry("1","a","Arroz 1 kg","2",true),dao.listEntries("a").first().single())
            assertEquals("Pan",dao.listEntries("b").first().single().product)
            assertTrue(dao.receipts().first().isEmpty())
        } finally { db.close() }
    }
}







