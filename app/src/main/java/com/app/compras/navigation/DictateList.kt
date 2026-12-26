package com.app.compras.navigation

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.SpeechRecognizer
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext

private val spokenQuantities = mapOf(
    "un" to "1", "una" to "1", "uno" to "1", "dos" to "2", "tres" to "3",
    "cuatro" to "4", "cinco" to "5", "seis" to "6", "siete" to "7",
    "ocho" to "8", "nueve" to "9", "diez" to "10"
)
private val nextQuantity = spokenQuantities.keys.joinToString("|")
private val itemSeparator = Regex(
    """[;\n]+|,(?!\d)|\bsiguiente art[íi]culo\b|\s+y\s+(?=(?:$nextQuantity|\d+(?:[.,]\d+)?)\s+\S)""",
    RegexOption.IGNORE_CASE
)

internal fun dictatedRows(text: String): String = itemSeparator.split(text)
    .map { it.trim().trimEnd('.').trim() }
    .filter { it.isNotEmpty() }
    .joinToString("\n") { row ->
        val parts = row.split(Regex("""\s+"""), limit = 2)
        val quantity = spokenQuantities[parts.first().lowercase()]
        if (quantity != null && parts.size == 2) "$quantity x ${parts.last()}" else row
    }

@Composable
internal fun DictateListButton(onText: (String) -> Unit, onError: (String) -> Unit) {
    SpeechInputButton("Dictar artículos", "Por ejemplo: dos panes, siguiente artículo, tres manzanas", { transcript ->
        val rows = dictatedRows(transcript)
        if (rows.isNotBlank()) onText(rows) else onError("No se entendió el dictado. Intenta otra vez.")
    }, onError)
}

@Composable
internal fun SpeechInputButton(label: String, prompt: String, onText: (String) -> Unit, onError: (String) -> Unit) {
    val context = LocalContext.current
    val latestText by rememberUpdatedState(onText)
    val latestError by rememberUpdatedState(onError)
    var recognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }
    var systemOption by remember { mutableStateOf(false) }
    var waiting by remember { mutableStateOf(false) }

    fun request() = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
    }

    fun closeLocal() {
        val previous = recognizer
        recognizer = null
        previous?.destroy()
    }

    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) closeLocal()
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); closeLocal() }
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        waiting = false
        if (result.resultCode == Activity.RESULT_OK) {
            val text = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull { it.isNotBlank() }
            if (text != null) latestText(text)
            else latestError("No se recibió texto. Puedes dictar con el micrófono de tu teclado.")
        } else if (result.resultCode != Activity.RESULT_CANCELED) {
            latestError("El servicio de voz no está disponible. Puedes usar el micrófono de tu teclado.")
        }
    }

    fun launchSystem() {
        try {
            waiting = true
            launcher.launch(request())
        } catch (e: ActivityNotFoundException) {
            waiting = false
            latestError("El servicio de voz no está disponible. Puedes usar el micrófono de tu teclado.")
        } catch (e: SecurityException) {
            waiting = false
            latestError("Android bloqueó el servicio de voz. Puedes usar el micrófono de tu teclado.")
        }
    }

    fun startLocal() {
        if (Build.VERSION.SDK_INT < 31) return
        try {
            val local = SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            recognizer = local
            local.setRecognitionListener(object : RecognitionListener {
                override fun onResults(results: Bundle?) {
                    if (recognizer !== local) return
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull { it.isNotBlank() }
                    closeLocal()
                    if (text != null) latestText(text) else latestError("No se entendió el dictado. Intenta otra vez.")
                }
                override fun onError(error: Int) {
                    if (recognizer !== local) return
                    closeLocal()
                    if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                        latestError("No se entendió el dictado. Intenta otra vez.")
                    } else {
                        systemOption = true
                        latestError("El dictado local no está disponible. Puedes usar el servicio de voz del teléfono o el micrófono del teclado.")
                    }
                }
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            local.startListening(request().putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-MX"))
        } catch (e: RuntimeException) {
            closeLocal()
            systemOption = true
            latestError("No se pudo iniciar el dictado local. Puedes usar el servicio de voz del teléfono.")
        }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        waiting = false
        if (granted) startLocal() else {
            systemOption = true
            latestError("El dictado local requiere acceso al micrófono. Puedes usar el servicio de voz del teléfono.")
        }
    }
    OutlinedButton(enabled = !waiting, onClick = {
        if (recognizer != null) closeLocal()
        else if (!systemOption && Build.VERSION.SDK_INT >= 31 && SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) {
            if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) startLocal()
            else { waiting = true; permission.launch(Manifest.permission.RECORD_AUDIO) }
        } else launchSystem()
    }) {
        Text(when {
            recognizer != null -> "Escuchando… Cancelar"
            systemOption -> "Usar servicio de voz del teléfono"
            else -> label
        })
    }
}

