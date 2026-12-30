package com.app.compras.feature.lists

import com.app.compras.feature.purchases.PurchasesViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import com.app.compras.core.designsystem.*
import com.app.compras.core.speech.SpeechInputButton
import com.app.compras.data.local.*
import com.app.compras.domain.shopping.*
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.*

private fun id() = UUID.randomUUID().toString()
@Composable
internal fun ShoppingLists(model: ListsViewModel, purchases: PurchasesViewModel) {
    val lists by model.lists.collectAsStateWithLifecycle()
    var error by rememberSaveable { mutableStateOf("") }
    var selected by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    val current = lists.find { it.id == selected }
    Page {
        Text("Listas de compras", style = MaterialTheme.typography.headlineMedium)
        if (current == null) {
            OutlinedTextField(name, { name = it }, singleLine = true, label = { Text("Nombre de la lista") })
            Button(enabled = name.isNotBlank(), onClick = {
                val list = ShoppingList(id(), name.trim())
                model.create(list) { saved ->
                    if (saved) { name = ""; error = ""; selected = list.id } else error = "No se pudo crear la lista."
                }
            }) { Text("Crear lista") }
            if (error.isNotEmpty()) Text(error,color = MaterialTheme.colorScheme.error)
            lists.forEach { TextButton(onClick = { selected = it.id }) { Text(it.name) } }
        } else key(current.id) {
            Text(current.name, style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = { selected = "" }) { Text("Ver todas las listas") }
            ListContents(current.id, model, purchases)
        }
    }
}

@Composable
private fun ListContents(listId: String, model: ListsViewModel, purchases: PurchasesViewModel) {
    val entries by remember(model,listId) { model.entries(listId) }.collectAsStateWithLifecycle(emptyList())
    val receipts by purchases.receipts.collectAsStateWithLifecycle()
    var busy by remember { mutableStateOf(false) }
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
        Row(Modifier.toggleable(entry.bought, role = Role.Checkbox) { bought ->
            model.mark(entry.id,bought) { saved -> error = if (saved) "" else "No se pudo actualizar el artículo." }
        }) {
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
    Button(enabled = !busy && draft.isNotBlank() && source.isEmpty(), onClick = {
        val rows = draft.lines().filter(String::isNotBlank).map(::parseListRow)
        val target = editing
        if (rows.any { it == null } || (target != null && rows.size != 1)) {
            error = "Revisa el nombre y la cantidad de cada artículo."
        } else {
            val values = rows.filterNotNull()
            val submitted = draft
            busy = true
            val result = { saved: Boolean ->
                busy = false
                if (saved) {
                    // Text added while saving stays in the draft.
                    draft = draft.removePrefix(submitted).trimStart()
                    editing = null; error = ""
                } else error = "No se pudieron guardar los artículos. El borrador sigue aquí."
            }
            if (target == null) model.add(values.map { (product, qty) -> ListEntry(id(),listId,product,qty) },result)
            else model.edit(target,values.single().first,values.single().second,result)
        }
    }) { Text(if (editing == null) "Agregar artículos" else "Guardar corrección") }
    if (editing != null) TextButton(onClick = { editing = null; draft = ""; error = "" }) { Text("Cancelar edición") }
}

@Composable
internal fun DictateListButton(onText: (String) -> Unit, onError: (String) -> Unit) {
    SpeechInputButton("Dictar artículos", "Por ejemplo: dos panes, siguiente artículo, tres manzanas", { transcript ->
        val rows = dictatedRows(transcript)
        if (rows.isNotBlank()) onText(rows) else onError("No se entendió el dictado. Intenta otra vez.")
    }, onError)
}
