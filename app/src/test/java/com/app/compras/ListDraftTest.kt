package com.app.compras

import android.app.Application
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.app.compras.core.designsystem.ComprasTheme
import com.app.compras.data.local.*
import com.app.compras.data.repository.LocalShoppingRepository
import com.app.compras.domain.repository.ShoppingRepository
import com.app.compras.feature.lists.ShoppingLists
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w360dp-h800dp-mdpi")
class ListDraftTest {
    @get:Rule val compose = createComposeRule()

    @Test fun draftStaysWhenSavingFailsAndIsClearedOnceSaved() {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(),ComprasDatabase::class.java).build()
        try {
            runBlocking { db.shoppingDao().createList(ShoppingList("l","Casa")) }
            var failing = true
            val local = LocalShoppingRepository(db.shoppingDao())
            val models = TestModels(object : ShoppingRepository by local {
                override suspend fun addEntries(values: List<ListEntry>) {
                    if (failing) throw android.database.sqlite.SQLiteFullException()
                    local.addEntries(values)
                }
            })
            compose.setContent { ComprasTheme { var selected by remember { mutableStateOf("") }; ShoppingLists(models.lists,models.purchases,selected,{ selected = it }) {} } }
            waitFor("Casa")
            compose.onNodeWithText("Casa").performClick()
            compose.onNodeWithText("Cantidad y producto").performScrollTo().performTextInput("2 x Arroz")
            compose.onNodeWithText("Agregar artículos").performScrollTo().performClick()
            waitFor("No se pudieron guardar los artículos. El borrador sigue aquí.")
            compose.onNodeWithText("2 x Arroz").performScrollTo().assertIsDisplayed()
            assertTrue(runBlocking { db.shoppingDao().listEntries("l").first() }.isEmpty())
            failing = false
            compose.onNodeWithText("Agregar artículos").performScrollTo().performClick()
            waitFor("2 × Arroz")
            compose.onNodeWithText("2 x Arroz").assertDoesNotExist()
        } finally { db.close() }
    }

    private fun waitFor(text: String) = compose.waitUntil(10_000) {
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
    }
}
