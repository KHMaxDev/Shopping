package com.app.compras.core.speech

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import com.app.compras.R

@Composable
internal fun SpeechInputButton(label: String, prompt: String, onText: (String) -> Unit, onError: (String) -> Unit) {
    val context = LocalContext.current
    val res = LocalResources.current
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
            else latestError(res.getString(R.string.no_se_recibio_texto_puedes_dictar))
        } else if (result.resultCode != Activity.RESULT_CANCELED) {
            latestError(res.getString(R.string.el_servicio_de_voz_no_esta))
        }
    }

    fun launchSystem() {
        try {
            waiting = true
            launcher.launch(request())
        } catch (e: ActivityNotFoundException) {
            waiting = false
            latestError(res.getString(R.string.el_servicio_de_voz_no_esta))
        } catch (e: SecurityException) {
            waiting = false
            latestError(res.getString(R.string.android_bloqueo_el_servicio_de_voz))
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
                    if (text != null) latestText(text) else latestError(res.getString(R.string.no_se_entendio_el_dictado_intenta))
                }
                override fun onError(error: Int) {
                    if (recognizer !== local) return
                    closeLocal()
                    if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                        latestError(res.getString(R.string.no_se_entendio_el_dictado_intenta))
                    } else {
                        systemOption = true
                        latestError(res.getString(R.string.el_dictado_local_no_esta_disponible))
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
            latestError(res.getString(R.string.no_se_pudo_iniciar_el_dictado))
        }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        waiting = false
        if (granted) startLocal() else {
            systemOption = true
            latestError(res.getString(R.string.el_dictado_local_requiere_acceso_al))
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
            recognizer != null -> stringResource(R.string.escuchando_cancelar)
            systemOption -> stringResource(R.string.usar_servicio_de_voz_del_telefono)
            else -> label
        })
    }
}
