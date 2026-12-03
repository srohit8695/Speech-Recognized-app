package com.example.speechrecognitionapp

import android.Manifest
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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeechToTextScreen() {
    val context = LocalContext.current

    // Base text accumulated from previous listening sessions
    var baseText by remember { mutableStateOf("") }
    // Real-time partial text currently being spoken
    var partialText by remember { mutableStateOf("") }

    var statusText by remember { mutableStateOf("Ready") }
    var isListening by remember { mutableStateOf(false) }

    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

    // Combined text to display in UI
    val displayText = remember(baseText, partialText) {
        if (baseText.isEmpty()) partialText
        else if (partialText.isEmpty()) baseText
        else "$baseText $partialText"
    }

    // Permission launcher for runtime RECORD_AUDIO permission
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

    // Clean up SpeechRecognizer when Composable leaves composition
    DisposableEffect(Unit) {
        onDispose {
            Log.d(TAG, "DisposableEffect: Destroying SpeechRecognizer")
            speechRecognizer?.destroy()
            speechRecognizer = null
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Speech-to-Text POC", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Microphone Visual Indicator
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(CircleShape)
                    .background(
                        if (isListening) MaterialTheme.colorScheme.errorContainer
                        else MaterialTheme.colorScheme.primaryContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Default.Mic else Icons.Default.MicOff,
                    contentDescription = "Microphone Status Icon",
                    modifier = Modifier.size(48.dp),
                    tint = if (isListening) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary
                )
            }

            // Listening Status Text Indicator
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Status: $statusText",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Display area for recognized speech
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 200.dp),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recognized Speech:",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (displayText.isNotEmpty()) {
                            IconButton(onClick = {
                                Log.d(TAG, "Clear Text clicked")
                                baseText = ""
                                partialText = ""
                            }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear Recognized Text",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 120.dp),
                        contentAlignment = Alignment.TopStart
                    ) {
                        if (displayText.isEmpty()) {
                            Text(
                                text = "Your spoken words will appear here...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.outline,
                                textAlign = TextAlign.Start
                            )
                        } else {
                            Text(
                                text = displayText,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        Log.d(TAG, "Start Listening button clicked")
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
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    enabled = !isListening,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Mic, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Start Listening", fontSize = 15.sp)
                }

                OutlinedButton(
                    onClick = {
                        Log.d(TAG, "Stop Listening button clicked")
                        speechRecognizer?.stopListening()
                        isListening = false
                        statusText = "Ready"
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    enabled = isListening,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Stop Listening", fontSize = 15.sp)
                }
            }

            // Clear Button
            OutlinedButton(
                onClick = {
                    Log.d(TAG, "Clear Text button clicked")
                    baseText = ""
                    partialText = ""
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                enabled = displayText.isNotEmpty(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(imageVector = Icons.Default.Clear, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Clear Text", fontSize = 15.sp)
            }
        }
    }
}

private fun startListening(
    context: android.content.Context,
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

        override fun onRmsChanged(rmsdB: Float) {
            // Uncomment if detailed audio level logs are required:
//             Log.v(TAG, "RecognitionListener -> onRmsChanged: rmsdB=$rmsdB")
        }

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

@Preview(showBackground = true)
@Composable
fun SpeechToTextScreenPreview() {
    SpeechRecognitionAppTheme {
        SpeechToTextScreen()
    }
}
