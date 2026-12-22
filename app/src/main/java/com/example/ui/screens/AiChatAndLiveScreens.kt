package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.AiConversationMessage
import com.example.data.model.AppLanguage
import com.example.data.model.LiveSessionMode
import com.example.service.VoiceSpeechManager
import com.example.ui.AiChatUiState
import com.example.ui.components.EmeraldSecondaryButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.LanguageToggleChip
import com.example.ui.components.MotherEmblemAvatar
import com.example.ui.components.StatusPill
import com.example.ui.theme.StatusAlert
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusWarning
import kotlin.math.max

@Composable
fun AiMotherChatScreen(
    messages: List<AiConversationMessage>,
    chatState: AiChatUiState,
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
    onSendMessage: (String) -> Unit,
    onOpenLiveMother: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val voiceManager = remember(context) { VoiceSpeechManager(context) }
    val isListening by voiceManager.isListening.collectAsState()
    val isSpeaking by voiceManager.isSpeaking.collectAsState()
    val partialTranscript by voiceManager.partialTranscript.collectAsState()

    var inputText by remember { mutableStateOf("") }
    var autoSpeak by remember { mutableStateOf(false) }
    var voiceError by remember { mutableStateOf<String?>(null) }
    var lastSpokenMsgId by remember { mutableStateOf("") }

    val listState = rememberLazyListState()

    DisposableEffect(Unit) {
        onDispose { voiceManager.release() }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceManager.startListening(
                language = language,
                onFinalResult = { spoken ->
                    inputText = spoken
                    onSendMessage(spoken)
                },
                onError = { msg -> voiceError = msg }
            )
        } else {
            voiceError = "Microphone permission is needed for voice input."
        }
    }

    LaunchedEffect(messages.size, chatState) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
            val latest = messages.last()
            if (autoSpeak && latest.sender == "MOTHER_AI" && latest.id != lastSpokenMsgId && chatState is AiChatUiState.Idle) {
                lastSpokenMsgId = latest.id
                voiceManager.speak(latest.text, language)
            }
        }
    }

    val quickPrompts = if (language == AppLanguage.TE) {
        listOf(
            "నా మార్కులు ఎలా ఉన్నాయి?",
            "నా పాకెట్ మనీ బడ్జెట్ చూడు",
            "ఈరోజు చదువు ప్లాన్ చెప్పు",
            "నాకు కాస్త ధైర్యం చెప్పు అమ్మా"
        )
    } else {
        listOf(
            "How are my exam marks looking?",
            "Review my pocket money budget",
            "Help me finish today's tasks",
            "I feel stressed about exams"
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
                MotherEmblemAvatar(size = 38.dp)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = if (language == AppLanguage.TE) "అమ్మ AI" else "Mother AI",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = if (language == AppLanguage.TE) "తెలుగు & English సహచరి" else "Caring Bilingual Mentor",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    if (isSpeaking) voiceManager.stopSpeaking()
                    autoSpeak = !autoSpeak
                }) {
                    Icon(
                        imageVector = if (autoSpeak || isSpeaking) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = "Toggle Mother Voice Output",
                        tint = if (autoSpeak || isSpeaking) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LanguageToggleChip(isTelugu = language == AppLanguage.TE, onToggle = onToggleLanguage)
                IconButton(onClick = onOpenLiveMother, modifier = Modifier.testTag("chat_open_live_button")) {
                    Icon(Icons.Default.Videocam, contentDescription = "Open Live Mother Mode", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        // Messages
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    GlassCard(highlightGold = true) {
                        Text(
                            text = if (language == AppLanguage.TE)
                                "హలో నాన్నా! నేను నీ మదర్ AI. నీ మార్కులు, హాజరు, పాకెట్ మనీ, స్క్రీన్ టైమ్ లేదా మనసులోని మాట ఏదైనా నన్ను అడగవచ్చు."
                            else
                                "Hello dear! I am Mother AI. Ask me anything about your exam marks, college attendance, pocket money, 5-hour screen time, daily routine, or simply talk when you need support.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                val isUser = msg.sender == "USER"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        modifier = Modifier.widthIn(max = 310.dp),
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (isUser) 18.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 18.dp
                        ),
                        color = if (isUser) MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                        else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                        border = BorderStroke(
                            1.dp,
                            if (isUser) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = if (isUser) "You" else "Mother AI",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }

            if (chatState is AiChatUiState.Loading || chatState is AiChatUiState.Streaming) {
                item {
                    GlassCard(highlightGold = true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Mother AI is thinking...", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                        }
                        if (chatState is AiChatUiState.Streaming && chatState.text.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(chatState.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground)
                        }
                    }
                }
            }

            if (chatState is AiChatUiState.Error) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = chatState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

        if (voiceError != null) {
            Text(
                text = voiceError.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = StatusWarning,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            )
        }

        if (isListening) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
            ) {
                Text(
                    text = if (partialTranscript.isBlank()) "Listening (${language.displayName})..." else partialTranscript,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        // Quick prompt chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(quickPrompts) { prompt ->
                Surface(
                    onClick = { onSendMessage(prompt) },
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = prompt,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Input Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = {
                    Text(if (language == AppLanguage.TE) "అమ్మను అడగండి..." else "Ask Mother AI...")
                },
                maxLines = 3,
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_message_input")
            )
            IconButton(
                onClick = {
                    voiceError = null
                    if (isListening) {
                        voiceManager.stopListening()
                    } else {
                        val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                        if (hasMic) {
                            voiceManager.startListening(
                                language = language,
                                onFinalResult = { spoken ->
                                    inputText = ""
                                    onSendMessage(spoken)
                                },
                                onError = { voiceError = it }
                            )
                        } else {
                            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                },
                modifier = Modifier.testTag("chat_mic_button")
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                    contentDescription = "Voice Input",
                    tint = if (isListening) StatusAlert else MaterialTheme.colorScheme.secondary
                )
            }
            IconButton(
                onClick = {
                    if (inputText.isNotBlank()) {
                        val msg = inputText
                        inputText = ""
                        onSendMessage(msg)
                    }
                },
                enabled = inputText.isNotBlank() && chatState !is AiChatUiState.Loading,
                modifier = Modifier.testTag("chat_send_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
fun LiveMotherModeScreen(
    language: AppLanguage,
    liveReplyState: AiChatUiState,
    onToggleLanguage: () -> Unit,
    onStartSession: (mode: String) -> Unit,
    onEndSession: (summary: String) -> Unit,
    onAskLiveMother: (frameBitmap: Bitmap?, question: String, onAnswer: (String) -> Unit) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val voiceManager = remember(context) { VoiceSpeechManager(context) }

    val isListening by voiceManager.isListening.collectAsState()
    val isSpeaking by voiceManager.isSpeaking.collectAsState()
    val rmsLevel by voiceManager.rmsLevel.collectAsState()
    val partialTranscript by voiceManager.partialTranscript.collectAsState()

    var sessionActive by remember { mutableStateOf(false) }
    var selectedMode by remember { mutableStateOf(LiveSessionMode.CAMERA_MIC) }
    var useFrontCamera by remember { mutableStateOf(false) }
    var typedQuestion by remember { mutableStateOf("") }
    var lastQuestion by remember { mutableStateOf("") }
    var lastAnswer by remember { mutableStateOf("") }
    var statusError by remember { mutableStateOf<String?>(null) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

    val endAndCleanup = {
        voiceManager.stopListening()
        voiceManager.stopSpeaking()
        if (sessionActive) {
            sessionActive = false
            onEndSession("Ended by user")
        }
    }

    BackHandler {
        endAndCleanup()
        onBack()
    }

    DisposableEffect(Unit) {
        onDispose {
            voiceManager.release()
            if (sessionActive) {
                onEndSession("Exited Live Mother Mode")
            }
        }
    }

    var hasCameraPerm by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var hasMicPerm by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasCameraPerm = result[Manifest.permission.CAMERA] ?: hasCameraPerm
        hasMicPerm = result[Manifest.permission.RECORD_AUDIO] ?: hasMicPerm
        val camOk = selectedMode == LiveSessionMode.MIC_ONLY || hasCameraPerm
        val micOk = selectedMode == LiveSessionMode.CAMERA_ONLY || hasMicPerm
        if (camOk && micOk) {
            sessionActive = true
            onStartSession(selectedMode.name)
        } else {
            statusError = "Required Camera/Microphone permissions were not granted."
        }
    }

    val captureScaledFrame: () -> Bitmap? = {
        if (selectedMode == LiveSessionMode.MIC_ONLY) {
            null
        } else {
            previewViewRef?.bitmap?.let { bmp ->
                val maxSide = max(bmp.width, bmp.height)
                if (maxSide > 1024) {
                    val scale = 1024f / maxSide
                    Bitmap.createScaledBitmap(
                        bmp,
                        (bmp.width * scale).toInt().coerceAtLeast(1),
                        (bmp.height * scale).toInt().coerceAtLeast(1),
                        true
                    )
                } else bmp
            }
        }
    }

    // Bind CameraX ONLY when sessionActive == true and mode includes camera
    if (sessionActive && selectedMode != LiveSessionMode.MIC_ONLY && hasCameraPerm) {
        DisposableEffect(sessionActive, useFrontCamera, previewViewRef) {
            val view = previewViewRef
            var provider: ProcessCameraProvider? = null
            if (view != null) {
                val future = ProcessCameraProvider.getInstance(context)
                future.addListener({
                    try {
                        provider = future.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = view.surfaceProvider
                        }
                        val selector = if (useFrontCamera) {
                            CameraSelector.DEFAULT_FRONT_CAMERA
                        } else {
                            CameraSelector.DEFAULT_BACK_CAMERA
                        }
                        provider?.unbindAll()
                        provider?.bindToLifecycle(lifecycleOwner, selector, preview)
                    } catch (e: Exception) {
                        Log.e("LiveMotherMode", "CameraX bind failed", e)
                        statusError = "Camera preview unavailable on this device."
                    }
                }, ContextCompat.getMainExecutor(context))
            }
            onDispose {
                provider?.unbindAll()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        endAndCleanup()
                        onBack()
                    },
                    modifier = Modifier.testTag("live_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = if (language == AppLanguage.TE) "లైవ్ మదర్ మోడ్" else "Live Mother Mode",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            LanguageToggleChip(isTelugu = language == AppLanguage.TE, onToggle = onToggleLanguage)
        }

        if (!sessionActive) {
            // Explicit Consent & Privacy Gate BEFORE Camera/Mic Ever Activate
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    GlassCard(highlightGold = true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MotherEmblemAvatar(size = 52.dp)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Interactive Vision & Voice Care", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.secondary)
                                Text("Explicit Consent Required", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Show textbooks, handwritten doubts, daily routines, or speak directly in Telugu or English. Camera and microphone NEVER run silently—they turn on only after you tap Start and stop immediately when you tap End Session.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                item {
                    GlassCard {
                        Text("Choose Live Session Mode", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.height(10.dp))
                        LiveSessionMode.entries.forEach { mode ->
                            val selected = selectedMode == mode
                            val label = when (mode) {
                                LiveSessionMode.CAMERA_MIC -> "Camera + Microphone (Full Live Care)"
                                LiveSessionMode.CAMERA_ONLY -> "Camera + Typed Questions"
                                LiveSessionMode.MIC_ONLY -> "Voice Microphone Only"
                            }
                            Surface(
                                onClick = { selectedMode = mode },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }

                        if (statusError != null) {
                            Spacer(Modifier.height(8.dp))
                            Text(statusError.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = StatusAlert)
                        }

                        Spacer(Modifier.height(14.dp))
                        GoldPrimaryButton(
                            text = if (language == AppLanguage.TE) "లైవ్ సెషన్ ప్రారంభించు" else "Start Live Mother Session",
                            icon = Icons.Default.Security,
                            onClick = {
                                statusError = null
                                val needed = buildList {
                                    if (selectedMode != LiveSessionMode.MIC_ONLY && !hasCameraPerm) add(Manifest.permission.CAMERA)
                                    if (selectedMode != LiveSessionMode.CAMERA_ONLY && !hasMicPerm) add(Manifest.permission.RECORD_AUDIO)
                                }
                                if (needed.isEmpty()) {
                                    sessionActive = true
                                    onStartSession(selectedMode.name)
                                } else {
                                    permLauncher.launch(needed.toTypedArray())
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("start_live_session_button")
                        )
                    }
                }
            }
        } else {
            // ACTIVE LIVE MOTHER SESSION
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live hardware status indicators
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (selectedMode != LiveSessionMode.MIC_ONLY) {
                            StatusPill("CAMERA ACTIVE", StatusPresent)
                        }
                        if (isListening) {
                            StatusPill("MIC LISTENING", StatusAlert)
                        }
                        if (isSpeaking) {
                            StatusPill("MOTHER SPEAKING", MaterialTheme.colorScheme.secondary)
                        }
                    }
                }

                // Live CameraX Preview
                if (selectedMode != LiveSessionMode.MIC_ONLY) {
                    item {
                        GlassCard(contentPadding = PaddingValues(6.dp), highlightGold = true) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(250.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.Black)
                            ) {
                                AndroidView(
                                    factory = { ctx ->
                                        PreviewView(ctx).apply {
                                            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                                        }.also { previewViewRef = it }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                                IconButton(
                                    onClick = { useFrontCamera = !useFrontCamera },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                        .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                                ) {
                                    Icon(Icons.Default.Cameraswitch, contentDescription = "Switch Camera", tint = Color.White)
                                }
                            }
                        }
                    }
                }

                // Audio Waveform + Voice Controls
                item {
                    GlassCard {
                        if (isListening) {
                            VoiceWaveformBar(rmsLevel = rmsLevel, barColor = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (partialTranscript.isBlank()) "Listening in ${language.displayName}..." else partialTranscript,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(8.dp))
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            if (selectedMode != LiveSessionMode.CAMERA_ONLY) {
                                GoldPrimaryButton(
                                    text = if (isListening) "Stop Mic" else "Speak to Mother",
                                    icon = if (isListening) Icons.Default.MicOff else Icons.Default.Mic,
                                    onClick = {
                                        statusError = null
                                        if (isListening) {
                                            voiceManager.stopListening()
                                        } else {
                                            voiceManager.startListening(
                                                language = language,
                                                onFinalResult = { spoken ->
                                                    lastQuestion = spoken
                                                    val frame = captureScaledFrame()
                                                    onAskLiveMother(frame, spoken) { answer ->
                                                        lastAnswer = answer
                                                        voiceManager.speak(answer, language)
                                                    }
                                                },
                                                onError = { statusError = it }
                                            )
                                        }
                                    },
                                    modifier = Modifier.weight(1f).testTag("live_mic_button")
                                )
                            }
                            if (selectedMode != LiveSessionMode.MIC_ONLY) {
                                EmeraldSecondaryButton(
                                    text = "Capture & Ask",
                                    icon = Icons.Default.CameraAlt,
                                    onClick = {
                                        val q = typedQuestion.ifBlank { "Look at this frame and guide me gently like a mother." }
                                        lastQuestion = q
                                        val frame = captureScaledFrame()
                                        onAskLiveMother(frame, q) { answer ->
                                            lastAnswer = answer
                                            voiceManager.speak(answer, language)
                                        }
                                    },
                                    modifier = Modifier.weight(1f).testTag("live_capture_button")
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = typedQuestion,
                                onValueChange = { typedQuestion = it },
                                placeholder = { Text("Or type a question about what you're showing...") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    if (typedQuestion.isNotBlank()) {
                                        val q = typedQuestion
                                        typedQuestion = ""
                                        lastQuestion = q
                                        onAskLiveMother(captureScaledFrame(), q) { answer ->
                                            lastAnswer = answer
                                            voiceManager.speak(answer, language)
                                        }
                                    }
                                }
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send Live Question", tint = MaterialTheme.colorScheme.secondary)
                            }
                        }

                        if (isSpeaking) {
                            Spacer(Modifier.height(8.dp))
                            EmeraldSecondaryButton(
                                text = "Interrupt / Stop Speaking",
                                icon = Icons.Default.Stop,
                                onClick = { voiceManager.stopSpeaking() },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (statusError != null) {
                            Spacer(Modifier.height(6.dp))
                            Text(statusError.orEmpty(), style = MaterialTheme.typography.labelMedium, color = StatusWarning)
                        }
                    }
                }

                // Live Transcript / Streaming Reply
                if (liveReplyState !is AiChatUiState.Idle || lastAnswer.isNotBlank()) {
                    item {
                        GlassCard(highlightGold = true) {
                            if (lastQuestion.isNotBlank()) {
                                Text("You: $lastQuestion", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.height(6.dp))
                            }
                            when (liveReplyState) {
                                is AiChatUiState.Loading -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Mother AI is analyzing...", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
                                    }
                                }
                                is AiChatUiState.Streaming -> {
                                    Text(liveReplyState.text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
                                }
                                is AiChatUiState.Error -> {
                                    Text(liveReplyState.message, style = MaterialTheme.typography.bodyMedium, color = StatusAlert)
                                }
                                is AiChatUiState.Idle -> {
                                    Text(lastAnswer, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
                                }
                            }
                        }
                    }
                }

                // End Session Immediately
                item {
                    Surface(
                        onClick = {
                            endAndCleanup()
                            onBack()
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = StatusAlert.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, StatusAlert.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("end_live_session_button")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = "End Live Session", tint = StatusAlert)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "End Live Session (Turn Off Camera & Mic)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = StatusAlert
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceWaveformBar(rmsLevel: Float, barColor: Color) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
    ) {
        val bars = 24
        val gap = size.width / (bars * 2f + 1f)
        val barWidth = gap
        for (i in 0 until bars) {
            val weight = 1f - kotlin.math.abs(i - bars / 2f) / (bars / 2f)
            val amplitude = (0.15f + rmsLevel * 0.85f * weight).coerceIn(0.12f, 1f)
            val h = size.height * amplitude
            val left = gap + i * (barWidth + gap)
            drawRoundRect(
                color = barColor,
                topLeft = Offset(left, (size.height - h) / 2f),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
        }
    }
}
