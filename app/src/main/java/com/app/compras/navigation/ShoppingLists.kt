package com.app.compras.navigation

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import com.app.compras.core.designsystem.Page
import com.app.compras.data.local.*
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.*
import java.time.LocalDate
import java.util.UUID

private fun id() = UUID.randomUUID().toString()
private val quantityPrefix = Regex("""^(\d+(?:[.,]\d+)?)(?:[x×]\s*|\s+×\s*|\s+x\s+|\s+)(.+)$""", RegexOption.IGNORE_CASE)

internal fun parseListRow(row: String): Pair<String,String>? {
    val text = row.trim().trimStart('•').trim()
    if (text.isEmpty() || Regex("""^[+-]\d""").containsMatchIn(text)) return null
    val match = quantityPrefix.matchEntire(text)
    val quantity = match?.groupValues?.get(1)?.replace(',', '.') ?: "1"
    val product = match?.groupValues?.get(2)?.trim() ?: text
    return if (runCatching { subtotal(quantity, 0) }.isSuccess && product.any(Char::isLetter)) product to quantity else null
}

internal fun estimateEntries(entries: List<ListEntry>, receipts: List<Receipt>, date: LocalDate): List<Long> {
    val prices = receipts.filter { it.purchase.date <= date.toString() }.sortedByDescending { it.purchase.date }
        .flatMap { it.lines.sortedBy { line -> line.position } }.distinctBy { it.product.trim().lowercase() }
        .associate { it.product.trim().lowercase() to it.unitCents }
    return entries.mapNotNull { entry -> prices[entry.product.trim().lowercase()]?.let { subtotal(entry.quantity,it) } }
}
internal data class FrequentProduct(val name: String, val purchases: Int, val lastDate: String)

internal fun frequentProducts(entries: List<ListEntry>, receipts: List<Receipt>, date: LocalDate): List<FrequentProduct> {
    val listed = entries.map { it.product.trim().lowercase() }.toSet()
    val period = date.minusDays(89).toString()..date.toString()
    val products = mutableMapOf<String, FrequentProduct>()
    for (receipt in receipts.filter { it.purchase.date in period }.sortedByDescending { it.purchase.date }) {
        val names = receipt.lines.map { it.product.trim() }.distinctBy { it.lowercase() }
        for (name in names) {
            val key = name.lowercase()
            if (key in listed || key.isEmpty()) continue
            val existing = products[key]
            products[key] = existing?.copy(purchases = existing.purchases + 1)
                ?: FrequentProduct(name, 1, receipt.purchase.date)
        }
    }
    return products.values.filter { it.purchases >= 2 }
        .sortedWith(compareByDescending<FrequentProduct> { it.purchases }.thenByDescending { it.lastDate }.thenBy { it.name })
        .take(5)
}
@Composable
internal fun ShoppingLists() {
    val dao = LocalShopping.current
    val lists by remember(dao) { dao.shoppingLists() }.collectAsState(emptyList())
    val scope = rememberCoroutineScope()
    var selected by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    val current = lists.find { it.id == selected }
    Page {
        Text("Listas de compras", style = MaterialTheme.typography.headlineMedium)
        if (current == null) {
            OutlinedTextField(name, { name = it }, singleLine = true, label = { Text("Nombre de la lista") })
            Button(enabled = name.isNotBlank(), onClick = {
                val list = ShoppingList(id(), name.trim())
                name = ""
                scope.launch { dao.createList(list); selected = list.id }
            }) { Text("Crear lista") }
            lists.forEach { TextButton(onClick = { selected = it.id }) { Text(it.name) } }
        } else key(current.id) {
            Text(current.name, style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = { selected = "" }) { Text("Ver todas las listas") }
            ListContents(current.id, dao)
        }
    }
}

@Composable
private fun ListContents(listId: String, dao: ShoppingDao) {
    val entries by remember(dao,listId) { dao.listEntries(listId) }.collectAsState(emptyList())
    val receipts by remember(dao) { dao.receipts() }.collectAsState(emptyList())
    val scope = rememberCoroutineScope()
    var draft by rememberSaveable { mutableStateOf("") }
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var source by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> if (uri != null) source = uri.toString() }
    LaunchedEffect(source) {
        if (source.isEmpty()) return@LaunchedEffect
        try {
            val text = withContext(Dispatchers.IO) {
                TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS).use { reader ->
                    Tasks.await(reader.process(InputImage.fromFilePath(context, Uri.parse(source)))).text
                }
            }
            require(text.isNotBlank() && text.length <= 40000)
            draft = listOf(draft,text).filter(String::isNotBlank).joinToString("\n")
            error = ""
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { error = "No se pudo leer la foto. Puedes escribir los artículos." }
        source = ""
    }
    val date = today()
    val estimates = remember(entries,receipts,date) { estimateEntries(entries,receipts,date) }
    if (entries.isNotEmpty()) {
        val complete = estimates.size == entries.size
        if (estimates.isEmpty()) Text("Aún no hay precios para esta lista.")
        else Text((if (complete) "Costo estimado" else "Subtotal conocido") + " · " + money(estimates.sum()))
        Text("Precio conocido para ${estimates.size} de ${entries.size} artículos · Última compra de la misma presentación")
    }
    if (entries.isNotEmpty()) CompareBasket(entries, receipts, date)
    if (entries.any { !it.bought }) StoreSuggestions(entries, receipts, date)
    entries.forEach { entry ->
        Row(Modifier.toggleable(entry.bought, role = Role.Checkbox) { scope.launch { dao.markEntry(entry.id,it) } }) {
            Checkbox(entry.bought,null)
            Text("${entry.quantity} × ${entry.product}")
        }
        TextButton(enabled = source.isEmpty(),onClick = { editing = entry.id; draft = "${entry.quantity} x ${entry.product}"; error = "" }) { Text("Editar ${entry.product}") }
    }
    if (editing == null) OutlinedButton(enabled = source.isEmpty(),onClick = { gallery.launch("image/*") }) { Text("Importar foto de lista") }
    if (editing == null && source.isEmpty()) {
        DictateListButton(onText = { rows ->
            draft = listOf(draft.trimEnd(), rows).filter { it.isNotBlank() }.joinToString("\n")
            error = ""
        }, onError = { error = it })
        var showFrequent by rememberSaveable { mutableStateOf(false) }
        TextButton(onClick = { showFrequent = !showFrequent }) {
            Text(if (showFrequent) "Ocultar sugerencias" else "Ver productos frecuentes")
        }
        if (showFrequent) {
            val suggestions = remember(entries,receipts,date) { frequentProducts(entries,receipts,date) }
            if (suggestions.isEmpty()) Text("Aparecerán aquí los productos que falten en tu lista y que hayas comprado al menos dos veces en los últimos 90 días.")
            suggestions.forEach { product ->
                val inDraft = draft.lineSequence().filter { it.isNotBlank() }
                    .any { parseListRow(it)?.first.equals(product.name, ignoreCase = true) }
                TextButton(enabled = !inDraft, onClick = {
                    draft = listOf(draft.trimEnd(), "1 x ${product.name}").filter { it.isNotBlank() }.joinToString("\n")
                    error = ""
                }) { Text(if (inDraft) "${product.name} · En borrador" else "Añadir ${product.name} al borrador") }
                Text("${product.purchases} compras en los últimos 90 días · Última compra: ${product.lastDate}")
            }
        }
    }
    if (source.isNotEmpty()) Text("Leyendo foto…")
    OutlinedTextField(draft,{ draft = it; error = "" }, label = { Text("Cantidad y producto") }, supportingText = { Text("Un artículo por línea. Ejemplo: 2 x Arroz 1 kg") })
    if (error.isNotEmpty()) Text(error)
    Button(enabled = draft.isNotBlank() && source.isEmpty(), onClick = {
        val rows = draft.lines().filter(String::isNotBlank).map(::parseListRow)
        val target = editing
        if (rows.any { it == null } || (target != null && rows.size != 1)) {
            error = "Revisa el nombre y la cantidad de cada artículo."
        } else {
            val values = rows.filterNotNull()
            scope.launch {
                if (target == null) dao.addEntries(values.map { (product, qty) -> ListEntry(id(),listId,product,qty) })
                else dao.editEntry(target,values.single().first,values.single().second)
            }
            editing = null; draft = ""; error = ""
        }
    }) { Text(if (editing == null) "Agregar artículos" else "Guardar corrección") }
    if (editing != null) TextButton(onClick = { editing = null; draft = ""; error = "" }) { Text("Cancelar edición") }
}









