package com.example.speechrecognitionapp

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.core.content.ContextCompat
import com.example.speechrecognitionapp.ui.theme.SpeechRecognitionAppTheme
import java.util.Locale

private const val TAG = "SpeechRecognizer"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SpeechRecognitionAppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SpeechToTextScreen()
                }
            }
        }
    }
}

/**
 * Stateful Composable managing SpeechRecognizer state, permissions, and lifecycle.
 */
@Composable
fun SpeechToTextScreen() {
    val context = LocalContext.current
    val isInspection = LocalInspectionMode.current

    var baseText by remember { mutableStateOf("") }
    var partialText by remember { mutableStateOf("") }
    var statusText by remember { mutableStateOf("Ready") }
    var isListening by remember { mutableStateOf(false) }

    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

    val displayText = remember(baseText, partialText) {
        if (baseText.isEmpty()) partialText
        else if (partialText.isEmpty()) baseText
        else "$baseText $partialText"
    }

    // Permission launcher for RECORD_AUDIO
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        Log.d(TAG, "Permission result: isGranted=$isGranted")
        if (isGranted) {
            startListening(
                context = context,
                speechRecognizer = speechRecognizer,
                onRecognizerCreated = { speechRecognizer = it },
                onStatusChanged = { statusText = it },
                onListeningChanged = { isListening = it },
                onPartialResult = { partialText = it },
                onFinalResult = { finalSentence ->
                    baseText = if (baseText.isEmpty()) finalSentence else "$baseText $finalSentence"
                    partialText = ""
                },
                onError = { errorMsg ->
                    statusText = errorMsg
                    isListening = false
                    partialText = ""
                }
            )
        } else {
            Toast.makeText(
                context,
                "Microphone permission is required for speech recognition",
                Toast.LENGTH_SHORT
            ).show()
            statusText = "Error: Permission Denied"
        }
    }

    // Destroy SpeechRecognizer on disposal
    if (!isInspection) {
        DisposableEffect(Unit) {
            onDispose {
                Log.d(TAG, "DisposableEffect: Destroying SpeechRecognizer")
                speechRecognizer?.destroy()
                speechRecognizer = null
            }
        }
    }

    SpeechToTextContent(
        displayText = displayText,
        statusText = statusText,
        isListening = isListening,
        onStartListening = {
            if (isInspection) return@SpeechToTextContent
            val permissionCheck = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            )
            if (permissionCheck == PackageManager.PERMISSION_GRANTED) {
                startListening(
                    context = context,
                    speechRecognizer = speechRecognizer,
                    onRecognizerCreated = { speechRecognizer = it },
                    onStatusChanged = { statusText = it },
                    onListeningChanged = { isListening = it },
                    onPartialResult = { partialText = it },
                    onFinalResult = { finalSentence ->
                        baseText = if (baseText.isEmpty()) finalSentence else "$baseText $finalSentence"
                        partialText = ""
                    },
                    onError = { errorMsg ->
                        statusText = errorMsg
                        isListening = false
                        partialText = ""
                    }
                )
            } else {
                Log.d(TAG, "Requesting RECORD_AUDIO permission")
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        },
        onStopListening = {
            if (isInspection) return@SpeechToTextContent
            Log.d(TAG, "Stop Listening button clicked")
            speechRecognizer?.stopListening()
            isListening = false
            statusText = "Ready"
        },
        onClearText = {
            Log.d(TAG, "Clear Text button clicked")
            baseText = ""
            partialText = ""
        }
    )
}

private fun startListening(
    context: Context,
    speechRecognizer: SpeechRecognizer?,
    onRecognizerCreated: (SpeechRecognizer) -> Unit,
    onStatusChanged: (String) -> Unit,
    onListeningChanged: (Boolean) -> Unit,
    onPartialResult: (String) -> Unit,
    onFinalResult: (String) -> Unit,
    onError: (String) -> Unit
) {
    if (!SpeechRecognizer.isRecognitionAvailable(context)) {
        Log.e(TAG, "Speech Recognition is NOT available on this device")
        Toast.makeText(
            context,
            "Speech Recognition is not available on this device",
            Toast.LENGTH_LONG
        ).show()
        onError("Error: Not Available")
        return
    }

    val recognizer = speechRecognizer ?: SpeechRecognizer.createSpeechRecognizer(context).also {
        Log.d(TAG, "Created new SpeechRecognizer instance")
        onRecognizerCreated(it)
    }

    recognizer.setRecognitionListener(object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            Log.d(TAG, "RecognitionListener -> onReadyForSpeech")
            onStatusChanged("Ready for speech")
            onListeningChanged(true)
        }

        override fun onBeginningOfSpeech() {
            Log.d(TAG, "RecognitionListener -> onBeginningOfSpeech")
            onStatusChanged("Listening...")
            onListeningChanged(true)
        }

        override fun onRmsChanged(rmsdB: Float) {}

        override fun onBufferReceived(buffer: ByteArray?) {
            Log.d(TAG, "RecognitionListener -> onBufferReceived: bufferSize=${buffer?.size ?: 0}")
        }

        override fun onEndOfSpeech() {
            Log.d(TAG, "RecognitionListener -> onEndOfSpeech")
            onStatusChanged("Processing speech...")
            onListeningChanged(false)
        }

        override fun onError(error: Int) {
            val errorMessage = getErrorText(error)
            Log.e(TAG, "RecognitionListener -> onError: code=$error ($errorMessage)")
            onError("Error: $errorMessage")
            onListeningChanged(false)
        }

        override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            Log.d(TAG, "RecognitionListener -> onResults: matches=$matches")
            if (!matches.isNullOrEmpty()) {
                onFinalResult(matches[0])
            }
            onStatusChanged("Speech Recognized")
            onListeningChanged(false)
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            Log.d(TAG, "RecognitionListener -> onPartialResults: matches=$matches")
            if (!matches.isNullOrEmpty()) {
                onPartialResult(matches[0])
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) {
            Log.d(TAG, "RecognitionListener -> onEvent: eventType=$eventType")
        }
    })

    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(
            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
        )
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toString())
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
    }

    Log.d(TAG, "Calling recognizer.startListening(intent)")
    recognizer.startListening(intent)
    onStatusChanged("Listening...")
    onListeningChanged(true)
}

private fun getErrorText(errorCode: Int): String {
    return when (errorCode) {
        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
        SpeechRecognizer.ERROR_CLIENT -> "Client side error"
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Insufficient permissions"
        SpeechRecognizer.ERROR_NETWORK -> "Network error"
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
        SpeechRecognizer.ERROR_NO_MATCH -> "No speech match found"
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognition service busy"
        SpeechRecognizer.ERROR_SERVER -> "Server error"
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech input"
        else -> "Error code $errorCode"
    }
}
