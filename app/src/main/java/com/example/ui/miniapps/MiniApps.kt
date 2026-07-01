package com.example.ui.miniapps

import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

// ==========================================
// 1. RETRO PIXEL RUNNER
// ==========================================
@Composable
fun RetroPixelRunnerGame() {
    var isPlaying by remember { mutableStateOf(false) }
    var gameOver by remember { mutableStateOf(false) }
    var score by remember { mutableStateOf(0) }
    var highScore by remember { mutableStateOf(0) }

    // Physics
    var playerY by remember { mutableStateOf(200f) }
    var playerVelocityY by remember { mutableStateOf(0f) }
    val gravity = 1.2f
    val jumpStrength = -18f
    val floorY = 320f

    // Obstacle state
    var obstacleX by remember { mutableStateOf(800f) }
    var obstacleSpeed by remember { mutableStateOf(10f) }
    var obstacleWidth = 35f
    var obstacleHeight = 45f

    val scope = rememberCoroutineScope()

    // Game loop
    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            score = 0
            obstacleX = 800f
            obstacleSpeed = 10f
            playerY = floorY
            playerVelocityY = 0f
            gameOver = false

            while (isPlaying && !gameOver) {
                delay(16) // ~60 FPS

                // Apply gravity
                playerVelocityY += gravity
                playerY += playerVelocityY

                if (playerY >= floorY) {
                    playerY = floorY
                    playerVelocityY = 0f
                }

                // Move obstacle
                obstacleX -= obstacleSpeed
                if (obstacleX < -obstacleWidth) {
                    obstacleX = 800f
                    score += 10
                    if (score > highScore) {
                        highScore = score
                    }
                    // Speed up slightly over time
                    if (score % 50 == 0) {
                        obstacleSpeed += 1.5f
                    }
                }

                // Check collision
                // Player box: X is approx 100 to 140, Y is playerY to playerY + 40
                val playerLeft = 100f
                val playerRight = 140f
                val playerTop = playerY
                val playerBottom = playerY + 40f

                val obsLeft = obstacleX
                val obsRight = obstacleX + obstacleWidth
                val obsTop = floorY + 40f - obstacleHeight
                val obsBottom = floorY + 40f

                val isColliding = playerRight > obsLeft && playerLeft < obsRight &&
                        playerBottom > obsTop && playerTop < obsBottom

                if (isColliding) {
                    gameOver = true
                    isPlaying = false
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF212121))
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        if (isPlaying && playerY >= floorY) {
                            playerVelocityY = jumpStrength
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "SCORE: $score",
                    color = Color.White,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
                Text(
                    text = "HI-SCORE: $highScore",
                    color = Color(0xFFFF9800),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
            }

            // Canvas Game World
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .border(2.dp, Color(0xFF444444))
            ) {
                val width = size.width
                val height = size.height

                // Draw sky background lines
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF0D47A1), Color(0xFF1976D2), Color(0xFF42A5F5))
                    ),
                    size = size
                )

                // Floor line
                drawLine(
                    color = Color.White,
                    start = Offset(0f, floorY + 40f),
                    end = Offset(width, floorY + 40f),
                    strokeWidth = 6f
                )

                // Draw Player (Retro Square Hero)
                drawRect(
                    color = Color(0xFFFF5722),
                    topLeft = Offset(100f, playerY),
                    size = Size(40f, 40f)
                )
                // Eye for the hero
                drawRect(
                    color = Color.White,
                    topLeft = Offset(125f, playerY + 8f),
                    size = Size(10f, 10f)
                )
                drawRect(
                    color = Color.Black,
                    topLeft = Offset(131f, playerY + 11f),
                    size = Size(4f, 4f)
                )

                // Draw Obstacle (Retro spikes or block)
                if (isPlaying || gameOver) {
                    drawRect(
                        color = Color(0xFFFFEB3B),
                        topLeft = Offset(obstacleX, floorY + 40f - obstacleHeight),
                        size = Size(obstacleWidth, obstacleHeight)
                    )
                    // Draw skull details inside obstacle
                    drawRect(
                        color = Color.Black,
                        topLeft = Offset(obstacleX + 8f, floorY + 40f - obstacleHeight + 12f),
                        size = Size(6f, 6f)
                    )
                    drawRect(
                        color = Color.Black,
                        topLeft = Offset(obstacleX + 20f, floorY + 40f - obstacleHeight + 12f),
                        size = Size(6f, 6f)
                    )
                }
            }

            // Controls overlay / Play button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .background(Color(0xFF1A1A1A)),
                contentAlignment = Alignment.Center
            ) {
                if (!isPlaying) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (gameOver) {
                            Text(
                                text = "CRASHED! GAME OVER",
                                color = Color.Red,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 22.sp,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        } else {
                            Text(
                                text = "TAP JUMP TO ESCAPE SPIKES",
                                color = Color.Gray,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )
                        }

                        Button(
                            onClick = { isPlaying = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5722)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Play")
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (gameOver) "RESTART GAME" else "START RUNNER",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    Text(
                        text = "TAP SCREEN TO JUMP!",
                        color = Color(0xFF00E5FF),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}


// ==========================================
// 2. ZEN SYNTHWAVE RADIO & SYNTH
// ==========================================
@Composable
fun ZenSynthWaveAudio() {
    var waveType by remember { mutableStateOf("SINE") } // SINE, SQUARE, TRIANGLE
    var activeNoteIndex by remember { mutableStateOf(-1) }
    var delayFilterMs by remember { mutableStateOf(150) }
    var visualizerPulse by remember { mutableStateOf(0f) }

    val synthNotes = listOf(
        "C4" to 261.63,
        "D4" to 293.66,
        "E4" to 329.63,
        "F4" to 349.23,
        "G4" to 392.00,
        "A4" to 440.00,
        "B4" to 493.88,
        "C5" to 523.25
    )

    val scope = rememberCoroutineScope()

    // Smooth animation pulse
    val infiniteTransition = rememberInfiniteTransition()
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        )
    )

    fun triggerTone(freq: Double, index: Int) {
        activeNoteIndex = index
        visualizerPulse = 1.0f
        scope.launch(Dispatchers.Default) {
            // Native tone generation using AudioTrack
            val sampleRate = 8000
            val numSamples = (sampleRate * delayFilterMs) / 1000
            val sample = DoubleArray(numSamples)
            val generatedSnd = ByteArray(2 * numSamples)

            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                sample[i] = when (waveType) {
                    "SQUARE" -> if (Math.sin(2.0 * Math.PI * freq * t) >= 0.0) 0.5 else -0.5
                    "TRIANGLE" -> {
                        val period = 1.0 / freq
                        val phase = (t % period) / period
                        if (phase < 0.5) {
                            -1.0 + 4.0 * phase
                        } else {
                            3.0 - 4.0 * phase
                        }
                    }
                    else -> Math.sin(2.0 * Math.PI * freq * t) // SINE
                }
            }

            var idx = 0
            for (dVal in sample) {
                val valInt = (dVal * 32767).toInt().toShort()
                generatedSnd[idx++] = (valInt.toInt() and 0x00ff).toByte()
                generatedSnd[idx++] = ((valInt.toInt() and 0xff00) ushr 8).toByte()
            }

            try {
                val audioTrack = AudioTrack(
                    AudioManager.STREAM_MUSIC,
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    generatedSnd.size,
                    AudioTrack.MODE_STATIC
                )
                audioTrack.write(generatedSnd, 0, generatedSnd.size)
                audioTrack.play()
            } catch (e: Exception) {
                e.printStackTrace()
            }

            // Decay visualizer pulse
            for (i in 1..10) {
                delay(20)
                visualizerPulse -= 0.1f
            }
            activeNoteIndex = -1
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0117))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // App Title
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "ZEN SYNTHWAVE",
                color = Color(0xFFE040FB),
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.SansSerif
            )
            Text(
                text = "Interactive Cyberpunk Tone Synthesizer",
                color = Color(0xFF00E5FF),
                fontSize = 12.sp,
                fontWeight = FontWeight.Light
            )
        }

        // Live Canvas Pulse Visualizer
        Box(
            modifier = Modifier
                .size(200.dp)
                .clip(CircleShape)
                .background(Color(0xFF130126)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2, size.height / 2)
                val baseRadius = 80f * pulseScale

                // Draw retro grid sun lines
                drawCircle(
                    color = Color(0xFFFF007F).copy(alpha = 0.2f),
                    center = center,
                    radius = baseRadius + 40f
                )

                drawCircle(
                    color = Color(0xFF00E5FF).copy(alpha = 0.4f),
                    center = center,
                    radius = baseRadius + (visualizerPulse * 60f)
                )

                drawCircle(
                    color = Color(0xFFE040FB),
                    center = center,
                    radius = baseRadius,
                    style = Stroke(width = 4f)
                )

                // Sun horizontal slices
                for (i in -5..5) {
                    val y = center.y + (i * 12)
                    if (y > center.y - baseRadius && y < center.y + baseRadius) {
                        drawLine(
                            color = Color(0xFF0B0117),
                            start = Offset(center.x - baseRadius, y),
                            end = Offset(center.x + baseRadius, y),
                            strokeWidth = 3f
                        )
                    }
                }
            }
            Text(
                text = if (activeNoteIndex != -1) synthNotes[activeNoteIndex].first else "AMBIENT",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }

        // Oscillator wave type selection
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "SELECT OSCILLATOR WAVE",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("SINE", "SQUARE", "TRIANGLE").forEach { type ->
                    val isSelected = waveType == type
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) Color(0xFFE040FB) else Color(0xFF210C35))
                            .border(1.dp, if (isSelected) Color(0xFF00E5FF) else Color.Transparent, RoundedCornerShape(8.dp))
                            .clickable { waveType = type }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = type,
                            color = if (isSelected) Color.White else Color.White.copy(alpha = 0.6f),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // Delay slider filter
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "DECAY / DURATION FILTER",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${delayFilterMs}ms",
                    color = Color(0xFF00E5FF),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Slider(
                value = delayFilterMs.toFloat(),
                onValueChange = { delayFilterMs = it.toInt() },
                valueRange = 80f..500f,
                colors = SliderDefaults.colors(
                    activeTrackColor = Color(0xFFE040FB),
                    thumbColor = Color(0xFF00E5FF)
                )
            )
        }

        // Keyboard pads
        Column {
            Text(
                text = "TAP NEON SYNTH PADS TO PLAY",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
            ) {
                items(synthNotes.size) { index ->
                    val note = synthNotes[index]
                    val isPlayingNote = activeNoteIndex == index
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isPlayingNote) Color(0xFF00E5FF) else Color(0xFF1B033A))
                            .border(2.dp, if (isPlayingNote) Color.White else Color(0xFFE040FB).copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .clickable { triggerTone(note.second, index) }
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = note.first,
                            color = if (isPlayingNote) Color.Black else Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }
    }
}


// ==========================================
// 3. TASKFLOW KANBAN APP
// ==========================================
data class KanbanTask(
    val id: String = Random.nextInt(100000).toString(),
    val text: String,
    val column: String // TODO, PROGRESS, DONE
)

@Composable
fun TaskflowKanbanApp() {
    var textInput by remember { mutableStateOf("") }
    var currentColumnTab by remember { mutableStateOf("TODO") } // TODO, PROGRESS, DONE

    var tasks by remember {
        mutableStateOf(
            listOf(
                KanbanTask(text = "Finalize PlayMarket layout", column = "TODO"),
                KanbanTask(text = "Enable Room persistence", column = "PROGRESS"),
                KanbanTask(text = "Integrate retro sound waves", column = "DONE")
            )
        )
    }

    fun addTask() {
        if (textInput.isBlank()) return
        tasks = tasks + KanbanTask(text = textInput, column = "TODO")
        textInput = ""
    }

    fun advanceTask(id: String) {
        tasks = tasks.map { task ->
            if (task.id == id) {
                when (task.column) {
                    "TODO" -> task.copy(column = "PROGRESS")
                    "PROGRESS" -> task.copy(column = "DONE")
                    else -> task
                }
            } else task
        }
    }

    fun deleteTask(id: String) {
        tasks = tasks.filter { it.id != id }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFAFAFA))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "TASKFLOW KANBAN",
            color = Color(0xFF1E88E5),
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold
        )

        // Add task input field
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = textInput,
                onValueChange = { textInput = it },
                label = { Text("Add new task...") },
                modifier = Modifier.weight(1f),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF1E88E5),
                    focusedLabelColor = Color(0xFF1E88E5)
                )
            )
            IconButton(
                onClick = ::addTask,
                modifier = Modifier
                    .size(54.dp)
                    .background(Color(0xFF1E88E5), CircleShape)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add", tint = Color.White)
            }
        }

        // Kanban Board Tabs
        TabRow(
            selectedTabIndex = when (currentColumnTab) {
                "TODO" -> 0
                "PROGRESS" -> 1
                else -> 2
            },
            containerColor = Color.Transparent,
            contentColor = Color(0xFF1E88E5)
        ) {
            Tab(
                selected = currentColumnTab == "TODO",
                onClick = { currentColumnTab = "TODO" },
                text = { Text("To Do (${tasks.count { it.column == "TODO" }})") }
            )
            Tab(
                selected = currentColumnTab == "PROGRESS",
                onClick = { currentColumnTab = "PROGRESS" },
                text = { Text("Active (${tasks.count { it.column == "PROGRESS" }})") }
            )
            Tab(
                selected = currentColumnTab == "DONE",
                onClick = { currentColumnTab = "DONE" },
                text = { Text("Done (${tasks.count { it.column == "DONE" }})") }
            )
        }

        // Tasks list in current column
        val filteredTasks = tasks.filter { it.column == currentColumnTab }
        if (filteredTasks.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = "Empty",
                        tint = Color.LightGray,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "No tasks in this column!",
                        color = Color.Gray,
                        fontSize = 14.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredTasks, key = { it.id }) { task ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.text,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.Black
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (task.column != "DONE") {
                                    IconButton(
                                        onClick = { advanceTask(task.id) },
                                        modifier = Modifier.background(Color(0xFFE8F5E9), CircleShape)
                                    ) {
                                        Icon(
                                            Icons.Default.ArrowForward,
                                            contentDescription = "Advance",
                                            tint = Color(0xFF2E7D32)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { deleteTask(task.id) },
                                    modifier = Modifier.background(Color(0xFFFFEBEE), CircleShape)
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Delete",
                                        tint = Color.Red
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


// ==========================================
// 4. SECUREVAULT PASSWORD GENERATOR
// ==========================================
@Composable
fun SecureVaultPassApp() {
    var length by remember { mutableStateOf(12f) }
    var includeUpper by remember { mutableStateOf(true) }
    var includeLower by remember { mutableStateOf(true) }
    var includeNumbers by remember { mutableStateOf(true) }
    var includeSymbols by remember { mutableStateOf(false) }

    var generatedPass by remember { mutableStateOf("") }
    var savedPasswords by remember { mutableStateOf(listOf<String>()) }

    fun generatePassword() {
        val upper = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        val lower = "abcdefghijklmnopqrstuvwxyz"
        val digits = "0123456789"
        val symbols = "!@#$%^&*()-_=+[]{}|;:,.<>?"

        val charPool = StringBuilder()
        if (includeUpper) charPool.append(upper)
        if (includeLower) charPool.append(lower)
        if (includeNumbers) charPool.append(digits)
        if (includeSymbols) charPool.append(symbols)

        if (charPool.isEmpty()) {
            generatedPass = "Select a rule!"
            return
        }

        val pass = StringBuilder()
        for (i in 0 until length.toInt()) {
            val idx = Random.nextInt(charPool.length)
            pass.append(charPool[idx])
        }
        generatedPass = pass.toString()
    }

    LaunchedEffect(length, includeUpper, includeLower, includeNumbers, includeSymbols) {
        generatePassword()
    }

    // Password strength logic
    val strengthScore = remember(generatedPass) {
        var score = 0
        if (generatedPass.length >= 8) score++
        if (generatedPass.length >= 14) score++
        if (includeUpper && generatedPass.any { it.isUpperCase() }) score++
        if (includeLower && generatedPass.any { it.isLowerCase() }) score++
        if (includeNumbers && generatedPass.any { it.isDigit() }) score++
        if (includeSymbols && generatedPass.any { !it.isLetterOrDigit() }) score++
        score.coerceAtMost(5)
    }

    val (strengthLabel, strengthColor) = when (strengthScore) {
        0, 1 -> "Weak / Unsafe" to Color.Red
        2, 3 -> "Medium Security" to Color(0xFFFF9800)
        4 -> "Strong Password" to Color(0xFF4CAF50)
        else -> "Military Grade Vault Security" to Color(0xFF00E676)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "SECUREVAULT PASS",
            color = Color(0xFF00E676),
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FontFamily.SansSerif
        )

        // Display Generated Password Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = generatedPass,
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strengthLabel,
                        color = strengthColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Button(
                        onClick = {
                            if (generatedPass.isNotBlank() && generatedPass != "Select a rule!") {
                                savedPasswords = listOf(generatedPass) + savedPasswords
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E676))
                    ) {
                        Text("Save to Vault", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }

                // Strength bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (i in 1..5) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(if (i <= strengthScore) strengthColor else Color.White.copy(alpha = 0.2f))
                        )
                    }
                }
            }
        }

        // Controls
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Password Length", color = Color.White)
                    Text("${length.toInt()} chars", color = Color(0xFF00E676), fontWeight = FontWeight.Bold)
                }

                Slider(
                    value = length,
                    onValueChange = { length = it },
                    valueRange = 8f..32f,
                    colors = SliderDefaults.colors(
                        activeTrackColor = Color(0xFF00E676),
                        thumbColor = Color(0xFF00E676)
                    )
                )

                Divider(color = Color.White.copy(alpha = 0.1f))

                // Rule Toggles
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Uppercase Letters (A-Z)", color = Color.White, fontSize = 14.sp)
                    Switch(checked = includeUpper, onCheckedChange = { includeUpper = it }, colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF00E676)))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Lowercase Letters (a-z)", color = Color.White, fontSize = 14.sp)
                    Switch(checked = includeLower, onCheckedChange = { includeLower = it }, colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF00E676)))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Numbers (0-9)", color = Color.White, fontSize = 14.sp)
                    Switch(checked = includeNumbers, onCheckedChange = { includeNumbers = it }, colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF00E676)))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Symbols (!@#$)", color = Color.White, fontSize = 14.sp)
                    Switch(checked = includeSymbols, onCheckedChange = { includeSymbols = it }, colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF00E676)))
                }
            }
        }

        // Vault list
        Text("SECURED LOGINS", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(savedPasswords) { pass ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF1E293B))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = "Lock", tint = Color(0xFF00E676), modifier = Modifier.size(16.dp))
                        Text(pass, color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 14.sp)
                    }
                    IconButton(onClick = { savedPasswords = savedPasswords - pass }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red.copy(alpha = 0.8f))
                    }
                }
            }
        }
    }
}


// ==========================================
// 5. RETRO PIXEL CANVAS (CREATIVITY)
// ==========================================
@Composable
fun PixelCanvasApp() {
    val gridSize = 16
    var activeBrushColor by remember { mutableStateOf(Color(0xFF00FFFF)) } // Cyan default

    // Maintain grid as 16x16 1D list (256 entries) of colors
    var pixelColorsMap by remember {
        mutableStateOf(List(256) { Color.Transparent })
    }

    val palette = listOf(
        Color(0xFFFF007F), // Neon Pink
        Color(0xFF00FFFF), // Neon Cyan
        Color(0xFF39FF14), // Neon Green
        Color(0xFFFFE700), // Yellow
        Color(0xFFFF5722), // Red Orange
        Color(0xFF9D00FF), // Violet Purple
        Color.White,
        Color.Transparent // Erase brush
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "PIXEL CANVAS",
                    color = Color(0xFF9C27B0),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text("Retro 16x16 Game Art Grid", color = Color.Gray, fontSize = 12.sp)
            }
            Button(
                onClick = { pixelColorsMap = List(256) { Color.Transparent } },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF222222))
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Clear", fontSize = 12.sp)
            }
        }

        // Draw Canvas Grid
        Box(
            modifier = Modifier
                .aspectRatio(1f)
                .fillMaxWidth()
                .border(2.dp, Color(0xFF333333))
                .background(Color(0xFF1E1E1E))
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        val cellW = size.width / gridSize
                        val cellH = size.height / gridSize
                        val x = change.position.x
                        val y = change.position.y
                        val col = (x / cellW).toInt().coerceIn(0, gridSize - 1)
                        val row = (y / cellH).toInt().coerceIn(0, gridSize - 1)
                        val index = row * gridSize + col

                        // Draw color on pixel
                        pixelColorsMap = pixelColorsMap.toMutableList().also {
                            it[index] = activeBrushColor
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val cellW = size.width / gridSize
                        val cellH = size.height / gridSize
                        val col = (offset.x / cellW).toInt().coerceIn(0, gridSize - 1)
                        val row = (offset.y / cellH).toInt().coerceIn(0, gridSize - 1)
                        val index = row * gridSize + col

                        // Draw color on pixel
                        pixelColorsMap = pixelColorsMap.toMutableList().also {
                            it[index] = activeBrushColor
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cellW = size.width / gridSize
                val cellH = size.height / gridSize

                // Draw filled pixels
                for (row in 0 until gridSize) {
                    for (col in 0 until gridSize) {
                        val index = row * gridSize + col
                        val color = pixelColorsMap[index]
                        if (color != Color.Transparent) {
                            drawRect(
                                color = color,
                                topLeft = Offset(col * cellW, row * cellH),
                                size = Size(cellW, cellH)
                            )
                        }
                    }
                }

                // Draw background grid lines
                for (i in 0..gridSize) {
                    // Vertical
                    drawLine(
                        color = Color(0xFF2A2A2A),
                        start = Offset(i * cellW, 0f),
                        end = Offset(i * cellW, size.height),
                        strokeWidth = 1f
                    )
                    // Horizontal
                    drawLine(
                        color = Color(0xFF2A2A2A),
                        start = Offset(0f, i * cellH),
                        end = Offset(size.width, i * cellH),
                        strokeWidth = 1f
                    )
                }
            }
        }

        // Color Picker Palette
        Column(modifier = Modifier.fillMaxWidth()) {
            Text("BRUSH COLOR PALETTE", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                palette.forEach { color ->
                    val isBrush = activeBrushColor == color
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(if (color == Color.Transparent) Color.Black else color)
                            .border(
                                width = 3.dp,
                                color = if (isBrush) Color.White else Color(0xFF333333),
                                shape = CircleShape
                            )
                            .clickable { activeBrushColor = color },
                        contentAlignment = Alignment.Center
                    ) {
                        if (color == Color.Transparent) {
                            Icon(Icons.Default.Clear, contentDescription = "Eraser", tint = Color.Red, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = "Tip: Tap or Drag your finger across the grid to paint!",
            color = Color.Gray,
            fontSize = 11.sp,
            textAlign = TextAlign.Center
        )
    }
}
