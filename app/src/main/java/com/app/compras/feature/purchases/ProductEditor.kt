package com.app.compras.feature.purchases

import androidx.activity.compose.BackHandler
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.res.stringResource
import com.app.compras.R
import com.app.compras.core.designsystem.*
import com.app.compras.data.local.PurchaseLine
import com.app.compras.data.local.amount
import com.app.compras.domain.shopping.*
import java.math.BigDecimal

/** Full-screen form for one product, new or being corrected. */
@Composable
internal fun ProductEditor(existing: DraftLine?, known: List<PurchaseLine>, close: () -> Unit, save: (DraftLine) -> Unit) {
    var product by rememberSaveable { mutableStateOf(existing?.product.orEmpty()) }
    var quantity by rememberSaveable { mutableStateOf(existing?.quantity ?: "1") }
    var price by rememberSaveable { mutableStateOf(existing?.let { BigDecimal.valueOf(it.cents, 2).toPlainString() }.orEmpty()) }
    var category by rememberSaveable { mutableStateOf(existing?.category ?: unclassified) }
    var checked by rememberSaveable { mutableStateOf(false) }
    val validQuantity = validQuantity(quantity)
    val cents = amount(price)
    BackHandler(onBack = close)
    FormPage(bottom = {
        PrimaryButton(stringResource(R.string.guardar_producto), {
            checked = true
            if (product.isNotBlank() && validQuantity != null && cents != null) {
                val renamed = existing != null && productKey(existing.product) != productKey(product)
                save((if (existing == null || renamed) DraftLine(product.trim(), validQuantity, cents) else existing)
                    .copy(product = product.trim(), quantity = validQuantity, cents = cents, category = category))
            }
        })
        SecondaryButton(stringResource(R.string.cancelar), close)
    }) {
        PageHeading(stringResource(if (existing == null) R.string.anadir_otro_producto else R.string.corregir_producto))
        Field(stringResource(R.string.producto), product, error = if (checked && product.isBlank()) stringResource(R.string.escribe_el_producto) else "") { product = it }
        Suggestions(known.map { it.product }.filterNot(::isOtherProducts), product) { selected ->
            product = selected
            category = known.first { it.product == selected }.category
        }
        Field(stringResource(R.string.cuantos_compraste), quantity, number = true,
            error = if (checked && validQuantity == null) stringResource(R.string.escribe_una_cantidad) else "") { quantity = it }
        Field(stringResource(R.string.precio_de_cada_uno), price, number = true,
            error = if (checked && cents == null) stringResource(R.string.escribe_un_precio) else "") { price = it }
        SelectValue(stringResource(R.string.categoria_del_producto), category, categories) { category = it }
    }
}

/** Up to four names already used, as buttons, so they do not have to be typed again. */
@Composable
internal fun Suggestions(names: List<String>, query: String, select: (String) -> Unit) {
    val options = names.distinctBy(::productKey)
    if (options.any { productKey(it) == productKey(query) }) return
    options.filter { productKey(query) in productKey(it) }.take(4).forEach { SecondaryButton(it, { select(it) }) }
}
