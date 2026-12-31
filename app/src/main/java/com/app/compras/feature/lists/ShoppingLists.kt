package com.app.compras.feature.lists

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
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
/** All the lists, or the one with the id [selected]. */
@Composable
internal fun ShoppingLists(model: ListsViewModel, purchases: PurchasesViewModel, selected: String, select: (String) -> Unit, record: (String) -> Unit) {
    val res = LocalResources.current
    val lists by model.lists.collectAsStateWithLifecycle()
    var error by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    val current = lists.find { it.id == selected }
    BackHandler(current != null) { select("") }
    Page {
        if (current == null) {
            PageHeading(stringResource(R.string.listas_de_compras))
            lists.forEach { SecondaryButton(it.name, { select(it.id) }) }
            if (lists.isNotEmpty()) PageSection(stringResource(R.string.nueva_lista))
            Field(stringResource(R.string.nombre_de_la_lista), name, hint = stringResource(R.string.nombre_de_lista_ayuda)) { name = it }
            PrimaryButton(stringResource(R.string.crear_lista), {
                val list = ShoppingList(id(), name.trim().ifEmpty { res.getString(R.string.mi_lista) })
                model.create(list) { saved ->
                    if (saved) { name = ""; error = ""; select(list.id) } else error = res.getString(R.string.no_se_pudo_crear_la_lista)
                }
            })
            ErrorText(error)
        } else key(current.id) {
            BackButton({ select("") }, text = stringResource(R.string.ver_todas_las_listas))
            PageHeading(current.name)
            ListContents(current.id, model, purchases) { record(current.id) }
        }
    }
}

@Composable
private fun ListContents(listId: String, model: ListsViewModel, purchases: PurchasesViewModel, record: () -> Unit) {
    val entries by remember(model,listId) { model.entries(listId) }.collectAsStateWithLifecycle(emptyList())
    val receipts by purchases.receipts.collectAsStateWithLifecycle()
    val res = LocalResources.current
    var busy by remember { mutableStateOf(false) }
    var draft by rememberSaveable { mutableStateOf("") }
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var correction by rememberSaveable { mutableStateOf("") }
    var correctionError by rememberSaveable { mutableStateOf("") }
    var otherWays by rememberSaveable { mutableStateOf(false) }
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
    fun correct(entry: ListEntry) {
        val row = correction.lines().filter(String::isNotBlank).singleOrNull()?.let(::parseListRow)
        if (row == null) { correctionError = res.getString(R.string.revisa_el_nombre_y_la_cantidad); return }
        busy = true
        model.edit(entry.id,row.first,row.second) { saved ->
            busy = false
            if (saved) { editing = null; correctionError = "" } else correctionError = res.getString(R.string.no_se_pudo_actualizar_el_articulo)
        }
    }
    fun add() {
        val rows = draft.lines().filter(String::isNotBlank).map(::parseListRow)
        if (rows.any { it == null }) { error = res.getString(R.string.revisa_el_nombre_y_la_cantidad); return }
        val submitted = draft
        busy = true
        model.add(rows.filterNotNull().map { (product, qty) -> ListEntry(id(),listId,product,qty) }) { saved ->
            busy = false
            if (saved) {
                // Text added while saving stays in the draft.
                draft = draft.removePrefix(submitted).trimStart()
                error = ""
            } else error = res.getString(R.string.no_se_pudieron_guardar_los_articulos)
        }
    }
    if (entries.isEmpty()) Text(stringResource(R.string.lista_vacia))
    entries.forEach { entry ->
        Panel {
            if (editing == entry.id) {
                Field(stringResource(R.string.cantidad_y_producto),correction,error = correctionError) { correction = it; correctionError = "" }
                PrimaryButton(stringResource(R.string.guardar_correccion),{ correct(entry) },enabled = !busy && correction.isNotBlank())
                SecondaryButton(stringResource(R.string.cancelar_edicion),{ editing = null; correctionError = "" })
            } else WithAction({ modifier ->
                Row(modifier.heightIn(min = touchHeight).toggleable(entry.bought, role = Role.Checkbox) { bought ->
                    model.mark(entry.id,bought) { saved -> error = if (saved) "" else res.getString(R.string.no_se_pudo_actualizar_el_articulo) }
                },horizontalArrangement = Arrangement.spacedBy(12.dp),verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(entry.bought,null)
                    Text("${entry.quantity} × ${entry.product}",textDecoration = if (entry.bought) TextDecoration.LineThrough else null)
                }
            }) { modifier ->
                val label = stringResource(R.string.editar_2,entry.product)
                SecondaryButton(stringResource(R.string.editar),{ editing = entry.id; correction = "${entry.quantity} x ${entry.product}"; correctionError = "" },
                    modifier.semantics { contentDescription = label })
            }
        }
    }
    if (estimates.isNotEmpty()) Text(if (estimates.size == entries.size) stringResource(R.string.costo_estimado,money(estimates.sum()))
        else stringResource(R.string.costo_conocido,money(estimates.sum()),estimates.size,entries.size))
    if (entries.isNotEmpty()) PrimaryButton(stringResource(R.string.ya_compre),record,icon = Icons.Outlined.Check)
    PageSection(stringResource(R.string.anadir_a_la_lista))
    if (source.isNotEmpty()) Text(stringResource(R.string.leyendo_foto))
    OutlinedTextField(draft,{ draft = it; error = "" }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.cantidad_y_producto)) },
        supportingText = { Text(stringResource(R.string.un_articulo_por_linea_ejemplo_2)) }, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
    ErrorText(error)
    val canAdd = !busy && draft.isNotBlank() && source.isEmpty()
    if (entries.isEmpty()) PrimaryButton(stringResource(R.string.agregar_articulos),::add,enabled = canAdd,icon = Icons.Outlined.Add)
    else SecondaryButton(stringResource(R.string.agregar_articulos),::add,enabled = canAdd,icon = Icons.Outlined.Add)
    SecondaryButton(stringResource(if (otherWays) R.string.ocultar_otras_formas else R.string.otras_formas),{ otherWays = !otherWays })
    if (otherWays && source.isEmpty()) {
        DictateListButton(onText = { rows ->
            draft = listOf(draft.trimEnd(), rows).filter { it.isNotBlank() }.joinToString("\n")
            error = ""
        }, onError = { error = it })
        SecondaryButton(stringResource(R.string.importar_foto_de_lista),{ gallery.launch("image/*") },drawable = R.drawable.ic_camera)
        val suggestions = remember(entries,receipts,date) { frequentProducts(entries,receipts,date) }
        Text(stringResource(R.string.productos_frecuentes),style = MaterialTheme.typography.titleMedium)
        if (suggestions.isEmpty()) Text(stringResource(R.string.apareceran_aqui_los_productos_que_falten))
        suggestions.forEach { product ->
            val inDraft = draft.lineSequence().filter { it.isNotBlank() }
                .any { row -> parseListRow(row)?.let { productKey(it.first) == productKey(product.name) } == true }
            SecondaryButton(if (inDraft) stringResource(R.string.en_borrador,product.name) else stringResource(R.string.anadir_al_borrador,product.name),{
                draft = listOf(draft.trimEnd(), "1 x ${product.name}").filter { it.isNotBlank() }.joinToString("\n")
                error = ""
            },enabled = !inDraft)
        }
    }
    if (entries.isNotEmpty()) {
        PageSection(stringResource(R.string.comparar_precios))
        CompareBasket(entries, receipts, date)
        if (entries.any { !it.bought }) StoreSuggestions(entries, receipts, date)
    }
}

@Composable
internal fun DictateListButton(onText: (String) -> Unit, onError: (String) -> Unit) {
    val res = LocalResources.current
    SpeechInputButton(stringResource(R.string.dictar_articulos), stringResource(R.string.por_ejemplo_dos_panes_siguiente_articulo), { transcript ->
        val rows = dictatedRows(transcript)
        if (rows.isNotBlank()) onText(rows) else onError(res.getString(R.string.no_se_entendio_el_dictado_intenta))
    }, onError)
}
