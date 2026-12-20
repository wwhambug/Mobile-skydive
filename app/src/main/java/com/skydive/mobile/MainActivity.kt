package com.skydive.mobile

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

private data class ChatMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val tps: Float? = null
)

private val SkyBg = Color(0xFF0A101D)
private val SkySurface = Color(0xFF131D31)
private val SkyAccent = Color(0xFF38BDF8)
private val SkyFastGreen = Color(0xFF34D399)
private val SkyUserBubble = Color(0xFF1D4ED8)

class MainActivity : ComponentActivity() {
    private lateinit var engine: SkyDiveEngine

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        engine = SkyDiveEngine(applicationContext)

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = SkyBg,
                    surface = SkySurface,
                    primary = SkyAccent
                )
            ) {
                SkyDiveApp(engine = engine)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        engine.close()
    }
}

@Composable
private fun SkyDiveApp(engine: SkyDiveEngine) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var modelPath by remember { mutableStateOf<String?>(null) }
    var modelStatus by remember { mutableStateOf("No model loaded — tap 'Load .task'") }
    var useGpu by remember { mutableStateOf(true) }
    var isLoadingModel by remember { mutableStateOf(false) }
    var isGenerating by remember { mutableStateOf(false) }
    var liveTps by remember { mutableStateOf(0f) }
    var inputText by remember { mutableStateOf("") }
    var messages by remember { mutableStateOf(listOf<ChatMessage>()) }

    // Copy selected .task file into app-internal storage so MediaPipe can open it by path
    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isLoadingModel = true
            modelStatus = "Importing & warming up model..."
            try {
                val destFile = File(context.filesDir, "skydive_model.task")
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(destFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                    engine.loadModel(destFile.absolutePath, useGpu = useGpu)
                }
                modelPath = destFile.absolutePath
                modelStatus = "Ready (${if (useGpu) "GPU" else "CPU"})"
            } catch (e: Exception) {
                modelStatus = "Load failed: ${e.message ?: "unknown error"}"
            } finally {
                isLoadingModel = false
            }
        }
    }

    Scaffold(
        containerColor = SkyBg,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SkySurface)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "MOBILE SKYDIVE",
                            color = SkyAccent,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            text = modelStatus,
                            color = Color(0xFF94A3B8),
                            fontSize = 12.sp
                        )
                    }

                    // Live tok/s Speedometer Badge
                    val badgeColor = if (liveTps >= 50f) SkyFastGreen else SkyAccent
                    Surface(
                        color = badgeColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.1f tok/s", liveTps),
                            color = badgeColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { filePicker.launch(arrayOf("*/*")) },
                        enabled = !isLoadingModel && !isGenerating,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Load .task", fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = {
                            useGpu = !useGpu
                            val path = modelPath
                            if (path != null) {
                                scope.launch {
                                    isLoadingModel = true
                                    modelStatus = "Switching to ${if (useGpu) "GPU" else "CPU"}..."
                                    try {
                                        withContext(Dispatchers.IO) {
                                            engine.loadModel(path, useGpu = useGpu)
                                        }
                                        modelStatus = "Ready (${if (useGpu) "GPU" else "CPU"})"
                                    } catch (e: Exception) {
                                        modelStatus = "Switch failed: ${e.message}"
                                    } finally {
                                        isLoadingModel = false
                                    }
                                }
                            }
                        },
                        enabled = !isLoadingModel && !isGenerating,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(if (useGpu) "Backend: GPU" else "Backend: CPU", fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = {
                            engine.resetSession()
                            messages = emptyList()
                            liveTps = 0f
                        },
                        enabled = !isGenerating,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Reset", fontSize = 12.sp)
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            color = if (msg.isUser) SkyUserBubble else SkySurface,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.widthIn(max = 310.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = msg.text.ifEmpty { "..." },
                                    color = Color.White,
                                    fontSize = 15.sp
                                )
                                if (!msg.isUser && msg.tps != null && msg.tps > 0f) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = String.format(Locale.US, "%.1f tok/s", msg.tps),
                                        color = if (msg.tps >= 50f) SkyFastGreen else Color(0xFF94A3B8),
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SkySurface)
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Ask SkyDive anything...") },
                    modifier = Modifier.weight(1f),
                    singleLine = false,
                    maxLines = 4
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    enabled = engine.isLoaded && !isGenerating && inputText.isNotBlank(),
                    onClick = {
                        val prompt = inputText.trim()
                        inputText = ""
                        val userMsgId = System.nanoTime()
                        val botMsgId = userMsgId + 1
                        messages = messages + ChatMessage(userMsgId, true, prompt) +
                            ChatMessage(botMsgId, false, "")
                        isGenerating = true

                        scope.launch(Dispatchers.IO) {
                            var acc = ""
                            engine.generateStream(
                                prompt = prompt,
                                onPartial = { chunk, metrics ->
                                    acc += chunk
                                    scope.launch(Dispatchers.Main) {
                                        liveTps = metrics.tokensPerSecond
                                        messages = messages.map {
                                            if (it.id == botMsgId) it.copy(text = acc, tps = metrics.tokensPerSecond)
                                            else it
                                        }
                                    }
                                },
                                onComplete = { metrics ->
                                    scope.launch(Dispatchers.Main) {
                                        liveTps = metrics.tokensPerSecond
                                        isGenerating = false
                                    }
                                },
                                onError = { err ->
                                    scope.launch(Dispatchers.Main) {
                                        messages = messages.map {
                                            if (it.id == botMsgId) it.copy(text = "Error: ${err.message}")
                                            else it
                                        }
                                        isGenerating = false
                                    }
                                }
                            )
                        }
                    }
                ) {
                    Text(if (isGenerating) "..." else "Drop")
                }
            }
        }
    }
}
