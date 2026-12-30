package com.app.compras.feature.lists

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
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.compras.R
import com.app.compras.core.designsystem.*
import com.app.compras.core.speech.SpeechInputButton
import com.app.compras.data.local.*
import com.app.compras.domain.shopping.*
import com.app.compras.feature.purchases.PurchasesViewModel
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
    val res = LocalResources.current
    val lists by model.lists.collectAsStateWithLifecycle()
    var error by rememberSaveable { mutableStateOf("") }
    var selected by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    val current = lists.find { it.id == selected }
    Page {
        Text(stringResource(R.string.listas_de_compras), style = MaterialTheme.typography.headlineMedium)
        if (current == null) {
            OutlinedTextField(name, { name = it }, singleLine = true, label = { Text(stringResource(R.string.nombre_de_la_lista)) })
            Button(enabled = name.isNotBlank(), onClick = {
                val list = ShoppingList(id(), name.trim())
                model.create(list) { saved ->
                    if (saved) { name = ""; error = ""; selected = list.id } else error = res.getString(R.string.no_se_pudo_crear_la_lista)
                }
            }) { Text(stringResource(R.string.crear_lista)) }
            if (error.isNotEmpty()) Text(error,color = MaterialTheme.colorScheme.error)
            lists.forEach { TextButton(onClick = { selected = it.id }) { Text(it.name) } }
        } else key(current.id) {
            Text(current.name, style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = { selected = "" }) { Text(stringResource(R.string.ver_todas_las_listas)) }
            ListContents(current.id, model, purchases)
        }
    }
}

@Composable
private fun ListContents(listId: String, model: ListsViewModel, purchases: PurchasesViewModel) {
    val entries by remember(model,listId) { model.entries(listId) }.collectAsStateWithLifecycle(emptyList())
    val receipts by purchases.receipts.collectAsStateWithLifecycle()
    val res = LocalResources.current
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
        catch (e: Exception) { error = res.getString(R.string.no_se_pudo_leer_la_foto) }
        source = ""
    }
    val date = today()
    val estimates = remember(entries,receipts,date) { estimateEntries(entries,receipts,date) }
    if (entries.isNotEmpty()) {
        val complete = estimates.size == entries.size
        if (estimates.isEmpty()) Text(stringResource(R.string.aun_no_hay_precios_para_esta))
        else Text(if (complete) stringResource(R.string.costo_estimado,money(estimates.sum())) else stringResource(R.string.subtotal_conocido,money(estimates.sum())))
        Text(stringResource(R.string.precio_conocido_para_de_articulos_ultima,estimates.size,entries.size))
    }
    if (entries.isNotEmpty()) CompareBasket(entries, receipts, date)
    if (entries.any { !it.bought }) StoreSuggestions(entries, receipts, date)
    entries.forEach { entry ->
        Row(Modifier.toggleable(entry.bought, role = Role.Checkbox) { bought ->
            model.mark(entry.id,bought) { saved -> error = if (saved) "" else res.getString(R.string.no_se_pudo_actualizar_el_articulo) }
        }) {
            Checkbox(entry.bought,null)
            Text("${entry.quantity} × ${entry.product}")
        }
        TextButton(enabled = source.isEmpty(),onClick = { editing = entry.id; draft = "${entry.quantity} x ${entry.product}"; error = "" }) { Text(stringResource(R.string.editar_2,entry.product)) }
    }
    if (editing == null) OutlinedButton(enabled = source.isEmpty(),onClick = { gallery.launch("image/*") }) { Text(stringResource(R.string.importar_foto_de_lista)) }
    if (editing == null && source.isEmpty()) {
        DictateListButton(onText = { rows ->
            draft = listOf(draft.trimEnd(), rows).filter { it.isNotBlank() }.joinToString("\n")
            error = ""
        }, onError = { error = it })
        var showFrequent by rememberSaveable { mutableStateOf(false) }
        TextButton(onClick = { showFrequent = !showFrequent }) {
            Text(if (showFrequent) stringResource(R.string.ocultar_sugerencias) else stringResource(R.string.ver_productos_frecuentes))
        }
        if (showFrequent) {
            val suggestions = remember(entries,receipts,date) { frequentProducts(entries,receipts,date) }
            if (suggestions.isEmpty()) Text(stringResource(R.string.apareceran_aqui_los_productos_que_falten))
            suggestions.forEach { product ->
                val inDraft = draft.lineSequence().filter { it.isNotBlank() }
                    .any { parseListRow(it)?.first.equals(product.name, ignoreCase = true) }
                TextButton(enabled = !inDraft, onClick = {
                    draft = listOf(draft.trimEnd(), "1 x ${product.name}").filter { it.isNotBlank() }.joinToString("\n")
                    error = ""
                }) { Text(if (inDraft) stringResource(R.string.en_borrador,product.name) else stringResource(R.string.anadir_al_borrador,product.name)) }
                Text(stringResource(R.string.compras_en_los_ultimos_90_dias,product.purchases,product.lastDate))
            }
        }
    }
    if (source.isNotEmpty()) Text(stringResource(R.string.leyendo_foto))
    OutlinedTextField(draft,{ draft = it; error = "" }, label = { Text(stringResource(R.string.cantidad_y_producto)) }, supportingText = { Text(stringResource(R.string.un_articulo_por_linea_ejemplo_2)) })
    if (error.isNotEmpty()) Text(error)
    Button(enabled = !busy && draft.isNotBlank() && source.isEmpty(), onClick = {
        val rows = draft.lines().filter(String::isNotBlank).map(::parseListRow)
        val target = editing
        if (rows.any { it == null } || (target != null && rows.size != 1)) {
            error = res.getString(R.string.revisa_el_nombre_y_la_cantidad)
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
                } else error = res.getString(R.string.no_se_pudieron_guardar_los_articulos)
            }
            if (target == null) model.add(values.map { (product, qty) -> ListEntry(id(),listId,product,qty) },result)
            else model.edit(target,values.single().first,values.single().second,result)
        }
    }) { Text(if (editing == null) stringResource(R.string.agregar_articulos) else stringResource(R.string.guardar_correccion)) }
    if (editing != null) TextButton(onClick = { editing = null; draft = ""; error = "" }) { Text(stringResource(R.string.cancelar_edicion)) }
}

@Composable
internal fun DictateListButton(onText: (String) -> Unit, onError: (String) -> Unit) {
    val res = LocalResources.current
    SpeechInputButton(stringResource(R.string.dictar_articulos), stringResource(R.string.por_ejemplo_dos_panes_siguiente_articulo), { transcript ->
        val rows = dictatedRows(transcript)
        if (rows.isNotBlank()) onText(rows) else onError(res.getString(R.string.no_se_entendio_el_dictado_intenta))
    }, onError)
}
