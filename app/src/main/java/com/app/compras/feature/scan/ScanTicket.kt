package com.app.compras.feature.scan

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.core.content.FileProvider
import com.app.compras.R
import com.app.compras.core.designsystem.*
import com.app.compras.domain.shopping.*
import com.app.compras.feature.lists.ListsViewModel
import com.app.compras.feature.purchases.*
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.*

/** Deletes camera photos left by an interrupted scan. Files created after [before] may still be in use. */
internal fun removeStaleTicketPhotos(directory: File,keep: String,before: Long) {
    directory.listFiles().orEmpty().filter { it.absolutePath != keep && it.lastModified() < before }.forEach { it.delete() }
}

@Composable
internal fun ScanTicket(purchases: PurchasesViewModel,lists: ListsViewModel,listId: String,back: () -> Unit,done: (String) -> Unit) {
    val context = LocalContext.current
    val res = LocalResources.current
    val activity = androidx.activity.compose.LocalActivity.current as? androidx.activity.ComponentActivity
    var region by rememberSaveable { mutableStateOf("Completa") }
    var source by rememberSaveable { mutableStateOf("") }
    var cameraPath by rememberSaveable { mutableStateOf("") }
    var raw by rememberSaveable { mutableStateOf("") }
    var hash by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf("") }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val photo = cameraPath.takeIf { it.isNotBlank() }?.let(::File)
        if (ok && photo != null && photo.isFile && photo.length() > 0) {
            error = ""
            source = FileProvider.getUriForFile(context,context.packageName + ".ticketimages",photo).toString()
        } else {
            if (ok) error = res.getString(R.string.la_camara_no_entrego_la_foto)
            photo?.delete()
            cameraPath = ""
        }
    }
    val opened = remember { System.currentTimeMillis() }
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { removeStaleTicketPhotos(File(context.cacheDir,"ticket-camera"),cameraPath,opened) }
    }
    DisposableEffect(activity) {
        onDispose {
            // A stopped or recreated activity still needs the photo; leaving the screen does not.
            if (activity?.lifecycle?.currentState?.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED) == true && cameraPath.isNotEmpty())
                File(cameraPath).delete()
        }
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> if (uri != null) source = uri.toString() }
    LaunchedEffect(source) {
        if (source.isEmpty() || raw.isNotEmpty()) return@LaunchedEffect
        try {
            val result = withContext(Dispatchers.IO) {
                val uri = Uri.parse(source)
                val digest = MessageDigest.getInstance("SHA-256")
                requireNotNull(context.contentResolver.openInputStream(uri)).use { stream ->
                    val buffer = ByteArray(16384)
                    while (true) {
                        val count = stream.read(buffer)
                        if (count < 0) break
                        digest.update(buffer,0,count)
                    }
                }
                val text = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS).use {
                    val image = InputImage.fromFilePath(context,uri)
                    readTicketImage(it,image,region)
                }
                require(text.isNotBlank() && text.length <= 40000)
                if (region != "Completa") digest.update(region.toByteArray())
                text to digest.digest().joinToString("") { "%02x".format(it) }
            }
            hash = result.second
            raw = result.first
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { error = res.getString(R.string.no_se_pudo_leer_el_ticket) }
        if (cameraPath.isNotEmpty()) { File(cameraPath).delete(); cameraPath = "" }
        source = ""
    }
    if (raw.isNotEmpty()) {
        val scan = remember(raw,hash) { parseTicket(raw,hash) }
        PurchaseForm(purchases,lists,scan = scan,listId = listId,back = back,done = done)
    } else Page {
        BackButton(back)
        PageHeading(stringResource(R.string.escanear_ticket))
        ErrorText(error)
        if (source.isNotEmpty()) { CircularProgressIndicator(); Text(stringResource(R.string.leyendo_ticket)) }
        else {
            Text(stringResource(R.string.foto_ayuda))
            PrimaryButton(stringResource(R.string.tomar_foto),drawable = R.drawable.ic_camera,onClick = {
                try {
                    val directory = File(context.cacheDir,"ticket-camera").apply { mkdirs() }
                    val file = File.createTempFile("foto-", ".jpg",directory)
                    cameraPath = file.absolutePath
                    camera.launch(FileProvider.getUriForFile(context,context.packageName + ".ticketimages",file))
                } catch (e: Exception) { error = res.getString(R.string.no_se_pudo_abrir_la_camara) }
            })
            SecondaryButton(stringResource(R.string.importar_foto),{ gallery.launch("image/*") })
            SelectValue(stringResource(R.string.zona_de_la_foto),region,listOf("Completa","Ticket izquierdo","Ticket derecho")) { region = it }
        }
    }
}

internal fun orderedTicketText(result: com.google.mlkit.vision.text.Text,width: Int,region: String): String {
    val elements = result.textBlocks.flatMap { block -> block.lines.flatMap { it.elements } }
        .filter { word ->
            val x = word.boundingBox?.centerX() ?: return@filter false
            when (region) {
                "Ticket izquierdo" -> x < width / 2
                "Ticket derecho" -> x >= width / 2
                else -> true
            }
        }
    if (elements.isEmpty()) return if (region == "Completa") result.text else ""
    val slopes = elements.mapNotNull { word ->
        val points = word.cornerPoints ?: return@mapNotNull null
        val dx = points[1].x - points[0].x
        if (dx < 20) null else ((points[1].y - points[0].y).toDouble()/dx).takeIf { kotlin.math.abs(it) < 0.35 }
    }.sorted()
    val slope = slopes.getOrNull(slopes.size / 2) ?: 0.0
    fun baseline(word: com.google.mlkit.vision.text.Text.Element): Double {
        val box = word.boundingBox!!
        return box.centerY() - slope * box.centerX()
    }
    val rows = mutableListOf<MutableList<com.google.mlkit.vision.text.Text.Element>>()
    for (word in elements.sortedBy(::baseline)) {
        val row = rows.lastOrNull()
        if (row != null && baseline(word) - baseline(row.first()) <
            minOf(row.first().boundingBox!!.height(),word.boundingBox!!.height()) * 0.67) row.add(word)
        else rows.add(mutableListOf(word))
    }
    return rows.joinToString("\n") { row -> row.sortedBy { it.boundingBox!!.left }.joinToString(" ") { it.text } }
}

internal fun readTicketImage(reader: com.google.mlkit.vision.text.TextRecognizer,image: InputImage,region: String): String {
    if (region == "Completa") return orderedTicketText(Tasks.await(reader.process(image)),image.width,region)
    val bitmap = requireNotNull(image.bitmapInternal)
    val middle = bitmap.width / 2
    val left = if (region == "Ticket izquierdo") 0 else middle
    val width = if (left == 0) middle else bitmap.width - middle
    val cropped = android.graphics.Bitmap.createBitmap(bitmap,left,0,width,bitmap.height)
    val scale = minOf(1.0,400.0 / width)
    val sample = android.graphics.Bitmap.createScaledBitmap(cropped,(width*scale).toInt().coerceAtLeast(1),(cropped.height*scale).toInt().coerceAtLeast(1),true)
    val pixels = IntArray(sample.width * sample.height)
    sample.getPixels(pixels,0,sample.width,0,0,sample.width,sample.height)
    // Text lines produce the strongest horizontal ink bands when level.
    val bandSize = 70
    val slopes = (0..(sample.height / bandSize + 1)).map { band ->
        val center = band * bandSize
        val dots = mutableListOf<Pair<Int,Int>>()
        for (y in maxOf(0,center-50) until minOf(sample.height,center+50)) {
            for (x in sample.width/8 until sample.width*7/8) {
                if ((pixels[y*sample.width+x] shr 8 and 255) < 115) dots.add(x to y-center+50)
            }
        }
        if (dots.size < 60) 0.0 else (-32..32).map { kotlin.math.tan(Math.toRadians(it * 0.25)) }.maxByOrNull { slope ->
            val counts = IntArray(101 + sample.width*2)
            dots.forEach { (x,y) -> counts[y - Math.round(x*slope).toInt() + sample.width]++ }
            counts.sumOf { it.toLong()*it }
        } ?: 0.0
    }
    val factor = minOf(1.65,2800.0/maxOf(width,cropped.height))
    val input = android.graphics.Bitmap.createScaledBitmap(cropped,maxOf(1,(width*factor).toInt()),maxOf(1,(cropped.height*factor).toInt()),true)
    val w = input.width
    val h = input.height
    val source = IntArray(w*h)
    input.getPixels(source,0,w,0,0,w,h)
    val aligned = IntArray(w*h)
    for (y in 0 until h) {
        val band = y.toDouble()*sample.height/h/bandSize
        val index = band.toInt()
        val slope = slopes[index] + (slopes[index+1]-slopes[index])*(band-index)
        for (x in 0 until w) {
            val sy = y + Math.round((x-w/2)*slope).toInt()
            aligned[y*w+x] = if (sy in 0 until h) source[sy*w+x] else android.graphics.Color.WHITE
        }
    }
    val upright = android.graphics.Bitmap.createBitmap(aligned,w,h,android.graphics.Bitmap.Config.ARGB_8888)
    try {
        return orderedTicketText(Tasks.await(reader.process(InputImage.fromBitmap(upright,0))),w,"Completa")
    } finally {
        upright.recycle()
        if (input !== cropped) input.recycle()
        if (sample !== cropped) sample.recycle()
        cropped.recycle()
    }
}
