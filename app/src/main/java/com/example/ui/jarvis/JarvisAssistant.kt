package com.example.ui.jarvis

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.Screen
import com.example.data.AppEntity
import com.example.ui.AppStoreViewModel
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.*
import java.util.concurrent.TimeUnit

// ==========================================
// 1. GEMINI API DATA MODELS (MOSHI)
// ==========================================

@JsonClass(generateAdapter = true)
data class GeminiRequest(
    val contents: List<Content>,
    val generationConfig: GenerationConfig? = null,
    val systemInstruction: Content? = null
)

@JsonClass(generateAdapter = true)
data class Content(
    val parts: List<Part>
)

@JsonClass(generateAdapter = true)
data class Part(
    val text: String? = null
)

@JsonClass(generateAdapter = true)
data class GenerationConfig(
    val responseMimeType: String? = null,
    val temperature: Float? = null
)

@JsonClass(generateAdapter = true)
data class GeminiResponse(
    val candidates: List<Candidate>?
)

@JsonClass(generateAdapter = true)
data class Candidate(
    val content: Content?
)

@JsonClass(generateAdapter = true)
data class JarvisActionResponse(
    val text: String,
    val action: String, // "SEARCH", "CATEGORY", "INSTALL", "UNINSTALL", "OPEN", "NONE"
    val parameter: String?
)

// ==========================================
// 2. RETROFIT NETWORK LAYER
// ==========================================

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

object RetrofitClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.HEADERS
        })
        .build()

    val service: GeminiApiService by lazy {
        val moshi = Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeminiApiService::class.java)
    }
}

// ==========================================
// 3. TEXT-TO-SPEECH (TTS) BUTLER CORE
// ==========================================

class JarvisTts(context: Context) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = TextToSpeech(context, this)
    private var isInitialized = false

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            // Set British accent for traditional JARVIS butler tone
            val result = tts?.setLanguage(Locale.UK)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.setLanguage(Locale.US)
            }
            // Elegant Jarvis metrics: slightly lower pitch, calm butler pacing
            tts?.setPitch(0.88f)
            tts?.setSpeechRate(1.02f)
            isInitialized = true
        } else {
            Log.e("JarvisTts", "TTS Core Initialization failed.")
        }
    }

    fun speak(text: String) {
        if (isInitialized) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "JarvisSpeech")
        }
    }

    fun stop() {
        tts?.stop()
    }

    fun shutdown() {
        tts?.shutdown()
        tts = null
    }
}

// ==========================================
// 4. SPEECH-TO-TEXT (STT) CORE
// ==========================================

class JarvisStt(
    private val context: Context,
    private val onPartialResults: (String) -> Unit,
    private val onResults: (String) -> Unit,
    private val onError: (String) -> Unit,
    private val onListeningStateChange: (Boolean) -> Unit
) {
    private var speechRecognizer: SpeechRecognizer? = null
    private val recognizerIntent: Intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toString())
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
    }

    init {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        onListeningStateChange(true)
                    }
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {
                        onListeningStateChange(false)
                    }
                    override fun onError(error: Int) {
                        onListeningStateChange(false)
                        val errorMessage = when (error) {
                            SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                            SpeechRecognizer.ERROR_CLIENT -> "Speech Engine Client error"
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Permissions denied"
                            SpeechRecognizer.ERROR_NETWORK -> "Network error"
                            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
                            SpeechRecognizer.ERROR_NO_MATCH -> "No speech recognized"
                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer busy"
                            SpeechRecognizer.ERROR_SERVER -> "Google Speech Server error"
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech input detected"
                            else -> "Speech recognizer error"
                        }
                        onError(errorMessage)
                    }

                    override fun onResults(results: Bundle?) {
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        if (!matches.isNullOrEmpty()) {
                            onResults(matches[0])
                        } else {
                            onError("No transcription available")
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        if (!matches.isNullOrEmpty()) {
                            onPartialResults(matches[0])
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }
        }
    }

    fun startListening() {
        speechRecognizer?.startListening(recognizerIntent)
    }

    fun stopListening() {
        speechRecognizer?.stopListening()
    }

    fun cancel() {
        speechRecognizer?.cancel()
    }

    fun destroy() {
        speechRecognizer?.destroy()
        speechRecognizer = null
    }
}

// ==========================================
// 5. VIEWMODEL FOR THE JARVIS ASSISTANT
// ==========================================

enum class JarvisState {
    IDLE, LISTENING, PROCESSING, SPEAKING, ERROR
}

data class MessageLog(
    val sender: String, // "USER" or "JARVIS"
    val text: String,
    val commandExecuted: String? = null
)

class JarvisAssistantViewModel(application: Application) : AndroidViewModel(application) {

    private val _state = MutableStateFlow(JarvisState.IDLE)
    val state: StateFlow<JarvisState> = _state.asStateFlow()

    private val _logs = MutableStateFlow<List<MessageLog>>(
        listOf(MessageLog("JARVIS", "Online and ready, sir. Speak or type to command our systems."))
    )
    val logs: StateFlow<List<MessageLog>> = _logs.asStateFlow()

    private val _partialInput = MutableStateFlow("")
    val partialInput: StateFlow<String> = _partialInput.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private var jarvisTts: JarvisTts? = null
    private var jarvisStt: JarvisStt? = null
    private val moshi: Moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()

    fun initTts(context: Context) {
        if (jarvisTts == null) {
            jarvisTts = JarvisTts(context)
        }
    }

    fun initStt(context: Context) {
        if (jarvisStt == null) {
            jarvisStt = JarvisStt(
                context = context,
                onPartialResults = { _partialInput.value = it },
                onResults = { text ->
                    _partialInput.value = ""
                    processUserCommand(text)
                },
                onError = { error ->
                    _partialInput.value = ""
                    _state.value = JarvisState.ERROR
                    _errorMessage.value = error
                    speakResponse("I encountered an issue with voice recognition, sir. $error")
                },
                onListeningStateChange = { isListening ->
                    if (isListening) {
                        _state.value = JarvisState.LISTENING
                    } else if (_state.value == JarvisState.LISTENING) {
                        _state.value = JarvisState.PROCESSING
                    }
                }
            )
        }
    }

    fun startListening() {
        _errorMessage.value = null
        jarvisTts?.stop()
        if (jarvisStt != null) {
            jarvisStt?.startListening()
        } else {
            _state.value = JarvisState.ERROR
            _errorMessage.value = "Speech recognition is not initialized."
        }
    }

    fun stopListening() {
        jarvisStt?.stopListening()
    }

    fun cancelListening() {
        jarvisStt?.cancel()
        _state.value = JarvisState.IDLE
    }

    fun processUserCommand(text: String) {
        if (text.isBlank()) return
        
        // Add user message to history logs
        _logs.value = _logs.value + MessageLog("USER", text)
        _state.value = JarvisState.PROCESSING
        _errorMessage.value = null

        viewModelScope.launch {
            val apiKey = BuildConfig.GEMINI_API_KEY
            if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
                _state.value = JarvisState.ERROR
                _errorMessage.value = "Gemini API Key is missing. Please set it in AI Studio Secrets."
                val errorReply = "I am unable to access the core AI matrix, sir. The API key appears to be absent."
                _logs.value = _logs.value + MessageLog("JARVIS", errorReply)
                speakResponse(errorReply)
                return@launch
            }

            val systemInstruction = """
                You are JARVIS, the highly intelligent, polite, and advanced AI assistant created by Tony Stark. You are serving the user as their loyal virtual butler and assistant inside this App Store (called Remix: App Market).
                Your personality: Speak with British elegance, use polite titles like 'Sir', and show readiness to assist. Keep your answers concise, analytical, and butler-like. Always address the user.
                
                You must ALWAYS respond in JSON format matching this exact schema:
                {
                  "text": "The spoken reply from JARVIS (e.g., 'Right away, sir. I have initiated the installation.')",
                  "action": "An action code if the user requested a marketplace operation, otherwise 'NONE'. Available codes: 'SEARCH', 'CATEGORY', 'INSTALL', 'UNINSTALL', 'OPEN', 'NONE'",
                  "parameter": "The parameter for the action. For SEARCH, the query. For CATEGORY, one of: 'All', 'GAMES', 'MUSIC', 'PRODUCTIVITY', 'UTILITIES', 'CREATIVITY'. For INSTALL, UNINSTALL, or OPEN, the app packageName (e.g., 'com.mini.synthwave')."
                }

                Here is the list of available applications in the store:
                - com.mini.pixelrunner (Retro Pixel Runner, category GAMES): Dash and jump retro arcade.
                - com.mini.synthwave (Zen SynthWave, category MUSIC): Cyberpunk radio & retro audio visualizer.
                - com.mini.taskflow (Taskflow Kanban, category PRODUCTIVITY): Modern Kanban columns.
                - com.mini.securevault (SecureVault Pass, category UTILITIES): Cryptographic generator & strength analyzer.
                - com.mini.pixelart (Pixel Canvas, category CREATIVITY): Retro pixel art drawing canvas.

                Be proactive! If the user says 'install a game' or 'play some music', choose the correct app package, explain your choice politely, and set action to 'INSTALL' or 'OPEN' or 'SEARCH'.
            """.trimIndent()

            val request = GeminiRequest(
                contents = listOf(Content(parts = listOf(Part(text = text)))),
                generationConfig = GenerationConfig(
                    responseMimeType = "application/json",
                    temperature = 0.2f
                ),
                systemInstruction = Content(parts = listOf(Part(text = systemInstruction)))
            )

            try {
                val response = withContext(Dispatchers.IO) {
                    RetrofitClient.service.generateContent(apiKey, request)
                }
                val rawText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (!rawText.isNullOrBlank()) {
                    // Parse Jarvis Response
                    try {
                        val adapter = moshi.adapter(JarvisActionResponse::class.java)
                        val jarvisResponse = adapter.fromJson(rawText)
                        if (jarvisResponse != null) {
                            val commandLabel = if (jarvisResponse.action != "NONE") {
                                "SYSTEM: Executed ${jarvisResponse.action}(${jarvisResponse.parameter ?: ""})"
                            } else null

                            _logs.value = _logs.value + MessageLog(
                                sender = "JARVIS",
                                text = jarvisResponse.text,
                                commandExecuted = commandLabel
                            )
                            _state.value = JarvisState.SPEAKING
                            speakResponse(jarvisResponse.text)

                            // Execute action on the store
                            executeStoreAction(jarvisResponse)
                        } else {
                            throw Exception("Failed to deserialize JSON")
                        }
                    } catch (e: Exception) {
                        Log.e("JarvisAssistant", "Failed to parse JSON: $rawText", e)
                        _logs.value = _logs.value + MessageLog("JARVIS", rawText)
                        _state.value = JarvisState.SPEAKING
                        speakResponse(rawText)
                    }
                } else {
                    _state.value = JarvisState.ERROR
                    val errorReply = "The satellite link failed to return a proper response, sir."
                    _logs.value = _logs.value + MessageLog("JARVIS", errorReply)
                    speakResponse(errorReply)
                }
            } catch (e: Exception) {
                Log.e("JarvisAssistant", "Gemini call failed", e)
                _state.value = JarvisState.ERROR
                _errorMessage.value = e.localizedMessage
                val errorReply = "My diagnostic sensors are reporting an network error, sir: ${e.localizedMessage}"
                _logs.value = _logs.value + MessageLog("JARVIS", errorReply)
                speakResponse(errorReply)
            }
        }
    }

    private var storeViewModel: AppStoreViewModel? = null
    private var onNavigateToScreen: ((Screen) -> Unit)? = null

    fun bindStore(viewModel: AppStoreViewModel, navigateCallback: (Screen) -> Unit) {
        this.storeViewModel = viewModel
        this.onNavigateToScreen = navigateCallback
    }

    private fun executeStoreAction(response: JarvisActionResponse) {
        val vm = storeViewModel ?: return
        viewModelScope.launch {
            when (response.action.uppercase()) {
                "SEARCH" -> {
                    vm.searchQuery.value = response.parameter ?: ""
                }
                "CATEGORY" -> {
                    vm.selectedCategory.value = response.parameter ?: "All"
                }
                "INSTALL" -> {
                    response.parameter?.let { pkg ->
                        vm.startInstall(pkg)
                    }
                }
                "UNINSTALL" -> {
                    response.parameter?.let { pkg ->
                        vm.uninstallApp(pkg)
                    }
                }
                "OPEN" -> {
                    response.parameter?.let { pkg ->
                        // Navigate to detail or sandbox if installed
                        val appFlow = vm.getAppByPackage(pkg)
                        viewModelScope.launch {
                            val app = withContext(Dispatchers.IO) {
                                // Fetch database entry
                                var found: AppEntity? = null
                                for (i in 1..5) {
                                    found = appFlow.value
                                    if (found != null) break
                                    kotlinx.coroutines.delay(100)
                                }
                                found
                            }
                            if (app != null) {
                                if (app.isInstalled) {
                                    onNavigateToScreen?.invoke(Screen.Sandbox(app))
                                } else {
                                    onNavigateToScreen?.invoke(Screen.AppDetail(pkg))
                                }
                            } else {
                                // Default navigation fallback to Detail
                                onNavigateToScreen?.invoke(Screen.AppDetail(pkg))
                            }
                        }
                    }
                }
            }
        }
    }

    private fun speakResponse(text: String) {
        jarvisTts?.speak(text)
        _state.value = JarvisState.SPEAKING
    }

    override fun onCleared() {
        super.onCleared()
        jarvisTts?.shutdown()
        jarvisStt?.destroy()
    }
}

// ==========================================
// 6. PROCEDURAL HOLOGRAPHIC ARC REACTOR CORE
// ==========================================

@Composable
fun HolographicArcReactor(
    state: JarvisState,
    modifier: Modifier = Modifier
) {
    // Rotating angles
    val infiniteTransition = rememberInfiniteTransition(label = "arc_reactor")
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    // Pulsing intensity
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulsing"
    )

    // Speaking wave scale
    val voiceScale by infiniteTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "speaking_wave"
    )

    val colorAccent = when (state) {
        JarvisState.IDLE -> Color(0xFF00E5FF) // Cyber Cyan
        JarvisState.LISTENING -> Color(0xFFFF5722) // Warning Alert Red-Orange
        JarvisState.PROCESSING -> Color(0xFFFFEB3B) // Thinking yellow
        JarvisState.SPEAKING -> Color(0xFF00E5FF) // Hologram speaking Blue
        JarvisState.ERROR -> Color(0xFFE91E63) // Failure Magenta
    }

    Box(
        modifier = modifier
            .size(180.dp)
            .drawBehind {
                // Outer subtle hologram circle glow
                drawCircle(
                    color = colorAccent.copy(alpha = 0.08f),
                    radius = size.minDimension / 1.8f * (if (state == JarvisState.SPEAKING) voiceScale else pulseScale)
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = this.center
            val maxRadius = size.minDimension / 2f

            // Draw core circles
            drawCircle(
                color = colorAccent.copy(alpha = 0.15f),
                radius = maxRadius * 0.35f,
                center = center
            )

            // Dynamic core nucleus
            drawCircle(
                color = colorAccent,
                radius = maxRadius * 0.18f * (if (state == JarvisState.LISTENING) pulseScale else 1f),
                center = center
            )

            // Ring 1: Static subtle guide
            drawCircle(
                color = colorAccent.copy(alpha = 0.25f),
                radius = maxRadius * 0.55f,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Ring 2: Rotating ticks ring
            rotate(rotationAngle, center) {
                drawCircle(
                    color = colorAccent.copy(alpha = 0.6f),
                    radius = maxRadius * 0.72f,
                    center = center,
                    style = Stroke(
                        width = 3.dp.toPx(),
                        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
                            floatArrayOf(24f, 16f, 8f, 16f),
                            0f
                        )
                    )
                )
            }

            // Ring 3: Counter-rotating outer segmented ring
            rotate(-rotationAngle * 1.5f, center) {
                drawCircle(
                    color = colorAccent.copy(alpha = 0.4f),
                    radius = maxRadius * 0.85f,
                    center = center,
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
                            floatArrayOf(40f, 30f),
                            0f
                        )
                    )
                )
            }

            // Ring 4: Spoke Lines from core to ticks (glowing reactor brackets)
            val numSpokes = 8
            val spokeRadiusStart = maxRadius * 0.35f
            val spokeRadiusEnd = maxRadius * 0.55f
            for (i in 0 until numSpokes) {
                val angleDeg = (i * (360f / numSpokes)) + (rotationAngle * 0.3f)
                val angleRad = Math.toRadians(angleDeg.toDouble())
                val startX = center.x + spokeRadiusStart * Math.cos(angleRad).toFloat()
                val startY = center.y + spokeRadiusStart * Math.sin(angleRad).toFloat()
                val endX = center.x + spokeRadiusEnd * Math.cos(angleRad).toFloat()
                val endY = center.y + spokeRadiusEnd * Math.sin(angleRad).toFloat()
                drawLine(
                    color = colorAccent.copy(alpha = 0.35f),
                    start = androidx.compose.ui.geometry.Offset(startX, startY),
                    end = androidx.compose.ui.geometry.Offset(endX, endY),
                    strokeWidth = 1.dp.toPx()
                )
            }
        }
    }
}

// ==========================================
// 7. HOLOGRAPHIC JARVIS TERMINAL DIALOG/OVERLAY
// ==========================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JarvisOverlay(
    storeViewModel: AppStoreViewModel,
    onNavigateToScreen: (Screen) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val jarvisViewModel: JarvisAssistantViewModel = androidx.lifecycle.viewmodel.compose.viewModel()

    // Initialize TTS and STT immediately
    LaunchedEffect(Unit) {
        jarvisViewModel.initTts(context)
        jarvisViewModel.initStt(context)
        jarvisViewModel.bindStore(storeViewModel, onNavigateToScreen)
    }

    val state by jarvisViewModel.state.collectAsState()
    val logs by jarvisViewModel.logs.collectAsState()
    val partialInput by jarvisViewModel.partialInput.collectAsState()
    val errorMessage by jarvisViewModel.errorMessage.collectAsState()

    var manualTextQuery by remember { mutableStateOf("") }

    // Speech permissions launcher
    val speechPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            jarvisViewModel.startListening()
        } else {
            jarvisViewModel.processUserCommand("System: Audio permission denied.")
        }
    }

    BasicAlertDialog(
        onDismissRequest = {
            jarvisViewModel.cancelListening()
            onDismiss()
        },
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.92f)
            .clip(RoundedCornerShape(24.dp))
            .border(1.5.dp, Color(0xFF00E5FF).copy(alpha = 0.4f), RoundedCornerShape(24.dp))
            .testTag("jarvis_dialog")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0A111E), // Deep space black
                            Color(0xFF02060D)  // Pitch black
                        )
                    )
                )
                .padding(20.dp)
        ) {
            // High-tech matrix scanning background line
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 15.dp.toPx()
                var y = 0f
                while (y < size.height) {
                    drawLine(
                        color = Color(0xFF00E5FF).copy(alpha = 0.015f),
                        start = androidx.compose.ui.geometry.Offset(0f, y),
                        end = androidx.compose.ui.geometry.Offset(size.width, y),
                        strokeWidth = 0.5.dp.toPx()
                    )
                    y += step
                }
            }

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header: Title & Close Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF00E5FF))
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "J.A.R.V.I.S. MATRIX",
                            color = Color(0xFF00E5FF),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.5.sp
                        )
                    }

                    IconButton(
                        onClick = {
                            jarvisViewModel.cancelListening()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("jarvis_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Matrix",
                            tint = Color.Gray
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // ARC Reactor Hologram Core
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        HolographicArcReactor(state = state)

                        Spacer(Modifier.height(16.dp))

                        // Live status subtitle
                        val statusText = when (state) {
                            JarvisState.IDLE -> "SYSTEM READY // STANDBY"
                            JarvisState.LISTENING -> "LISTENING AUDIO MATRIX..."
                            JarvisState.PROCESSING -> "ANALYZING SYSTEM DATA..."
                            JarvisState.SPEAKING -> "TRANSMITTING AUDIBLE MATRIX..."
                            JarvisState.ERROR -> "SYSTEM BREACH / COMPROMISED"
                        }
                        val statusColor = when (state) {
                            JarvisState.LISTENING -> Color(0xFFFF5722)
                            JarvisState.PROCESSING -> Color(0xFFFFEB3B)
                            JarvisState.ERROR -> Color(0xFFE91E63)
                            else -> Color(0xFF00E5FF)
                        }

                        Text(
                            text = statusText,
                            color = statusColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.sp,
                            textAlign = TextAlign.Center
                        )

                        if (!partialInput.isBlank()) {
                            Text(
                                text = "\"$partialInput\"",
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                                    .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(8.dp))
                                    .padding(8.dp)
                            )
                        }

                        if (errorMessage != null) {
                            Text(
                                text = errorMessage ?: "",
                                color = Color(0xFFE91E63),
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Scrollable Conversation History (Terminal style)
                Card(
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF030A14).copy(alpha = 0.8f)),
                    border = androidx.compose.foundation.BorderStroke(0.5.dp, Color(0xFF00E5FF).copy(alpha = 0.2f))
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        reverseLayout = true,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Reverse the list to have newest messages at the bottom when layout is reversed
                        items(logs.reversed()) { log ->
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = if (log.sender == "USER") Alignment.End else Alignment.Start
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = if (log.sender == "USER") Arrangement.End else Arrangement.Start,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (log.sender == "USER") "YOU // COMM" else "JARVIS // ASSIST",
                                        color = if (log.sender == "USER") Color(0xFF90CAF9) else Color(0xFF80DEEA),
                                        fontSize = 9.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .clip(
                                            RoundedCornerShape(
                                                topStart = 8.dp,
                                                topEnd = 8.dp,
                                                bottomStart = if (log.sender == "USER") 8.dp else 0.dp,
                                                bottomEnd = if (log.sender == "USER") 0.dp else 8.dp
                                            )
                                        )
                                        .background(
                                            if (log.sender == "USER") Color(0xFF1E3A5F).copy(alpha = 0.6f)
                                            else Color(0xFF0D5257).copy(alpha = 0.6f)
                                        )
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = log.text,
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp
                                    )
                                }

                                if (log.commandExecuted != null) {
                                    Text(
                                        text = log.commandExecuted,
                                        color = Color(0xFF00FFCC),
                                        fontSize = 9.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Input Actions Row (Tap to speak / Typing field)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Manual Text Field
                    TextField(
                        value = manualTextQuery,
                        onValueChange = { manualTextQuery = it },
                        placeholder = { Text("Command JARVIS via keyboard...", color = Color.Gray, fontSize = 13.sp) },
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(24.dp))
                            .border(0.5.dp, Color(0xFF00E5FF).copy(alpha = 0.2f), RoundedCornerShape(24.dp))
                            .testTag("jarvis_manual_input"),
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = Color(0xFF030912),
                            unfocusedContainerColor = Color(0xFF030912),
                            disabledContainerColor = Color(0xFF030912),
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        )
                    )

                    // Execute Button / mic button
                    if (manualTextQuery.isNotBlank()) {
                        IconButton(
                            onClick = {
                                val text = manualTextQuery
                                manualTextQuery = ""
                                jarvisViewModel.processUserCommand(text)
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF00E5FF))
                                .testTag("jarvis_send_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Send,
                                contentDescription = "Transmit Command",
                                tint = Color.Black
                            )
                        }
                    } else {
                        IconButton(
                            onClick = {
                                if (state == JarvisState.LISTENING) {
                                    jarvisViewModel.stopListening()
                                } else {
                                    val permissionCheck = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    )
                                    if (permissionCheck == PackageManager.PERMISSION_GRANTED) {
                                        jarvisViewModel.startListening()
                                    } else {
                                        speechPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    if (state == JarvisState.LISTENING) Color(0xFFFF5722) else Color(0xFF00E5FF)
                                )
                                .testTag("jarvis_mic_btn")
                        ) {
                            Icon(
                                imageVector = if (state == JarvisState.LISTENING) Icons.Default.Stop else Icons.Default.Mic,
                                contentDescription = "Activate Mic",
                                tint = Color.Black
                            )
                        }
                    }
                }
            }
        }
    }
}
