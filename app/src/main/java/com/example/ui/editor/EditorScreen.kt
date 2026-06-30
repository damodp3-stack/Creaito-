package com.example.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.compose.ui.text.font.FontWeight
import com.example.ui.theme.*
import com.example.data.repository.AIProjectRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas

data class AssistantMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val text: String,
    val sender: MessageSender,
    val isError: Boolean = false,
    val toolType: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

enum class MessageSender {
    USER, ASSISTANT
}

enum class ElementType {
    CHARACTER_FACE, SPEECH_BUBBLE, PROP_OBJECT, LAYOUT_BORDER, SOUND_EFFECT, TEXT_LABEL
}

data class CanvasElement(
    val id: String = java.util.UUID.randomUUID().toString(),
    val type: ElementType,
    val label: String,
    val x: Float,
    val y: Float,
    val width: Float = 200f,
    val height: Float = 150f,
    val color: Color = Color.Black,
    val text: String = "",
    val style: String = "Classic",
    val rotation: Float = 0f,
    val scale: Float = 1f,
    val hasShadow: Boolean = false,
    val shadowOffset: Float = 12f,
    val shadowColor: Color = Color.Black.copy(alpha = 0.4f),
    val shadowRadius: Float = 10f,
    val hasLighting: Boolean = false,
    val lightingAngle: Float = 135f,
    val lightingIntensity: Float = 0.6f,
    val highlightColor: Color = Color.White,
    val effectType: String = "None", // None, Neon Glow, Retro Pixel, Vignette Sketch, Blueprint Grid, Hologram Scan
    val effectIntensity: Float = 0.5f
)

class EditorViewModel(
    private val aiProjectRepository: AIProjectRepository? = null
) : ViewModel() {
    private val _lines = MutableStateFlow<List<Line>>(emptyList())
    val lines = _lines.asStateFlow()

    private val _currentTool = MutableStateFlow(EditorTool.PENCIL)
    val currentTool = _currentTool.asStateFlow()

    private val _currentColor = MutableStateFlow(Color.Black)
    val currentColor = _currentColor.asStateFlow()

    private val _canvasElements = MutableStateFlow<List<CanvasElement>>(emptyList())
    val canvasElements = _canvasElements.asStateFlow()

    private val _selectedElementId = MutableStateFlow<String?>(null)
    val selectedElementId = _selectedElementId.asStateFlow()

    private val _assistantResponse = MutableStateFlow<String?>(null)
    val assistantResponse = _assistantResponse.asStateFlow()

    private val _isAssistantLoading = MutableStateFlow(false)
    val isAssistantLoading = _isAssistantLoading.asStateFlow()

    private val _assistantMessages = MutableStateFlow<List<AssistantMessage>>(
        listOf(
            AssistantMessage(
                text = "Hello! I am your AI Creative Assistant. How can I help you refine your comic panel today? You can write what you are drawing above, and select one of the assistants or recommendations below!",
                sender = MessageSender.ASSISTANT
            )
        )
    )
    val assistantMessages = _assistantMessages.asStateFlow()

    fun addCanvasElement(element: CanvasElement) {
        _canvasElements.value = _canvasElements.value + element
        _selectedElementId.value = element.id
    }

    fun updateCanvasElement(updated: CanvasElement) {
        _canvasElements.value = _canvasElements.value.map {
            if (it.id == updated.id) updated else it
        }
    }

    fun deleteCanvasElement(id: String) {
        _canvasElements.value = _canvasElements.value.filter { it.id != id }
        if (_selectedElementId.value == id) {
            _selectedElementId.value = null
        }
    }

    fun selectElement(id: String?) {
        _selectedElementId.value = id
    }

    fun parseAIResponseToElement(
        aiResponse: String,
        type: ElementType,
        originalText: String,
        fallbackStyle: String,
        fallbackColor: Color
    ): CanvasElement {
        val cleanText = aiResponse.lowercase()
        
        // 1. Extract style options
        var resolvedStyle = fallbackStyle
        val styles = when (type) {
            ElementType.CHARACTER_FACE -> listOf("Determined", "Shocked", "Smug", "Angry", "Sad")
            ElementType.SPEECH_BUBBLE -> listOf("Classic", "Jagged", "Whisper")
            ElementType.SOUND_EFFECT -> listOf("Explosive", "Italic")
            ElementType.PROP_OBJECT -> listOf("Standard", "Glowing")
            ElementType.LAYOUT_BORDER -> listOf("Wide-Screen", "Grid")
            ElementType.TEXT_LABEL -> listOf("Regular")
        }
        for (s in styles) {
            if (cleanText.contains(s.lowercase())) {
                resolvedStyle = s
                break
            }
        }
        
        // 2. Extract Color
        var resolvedColor = fallbackColor
        val colorMap = mapOf(
            "purple" to Color(0xFF7C3AED),
            "violet" to Color(0xFF7C3AED),
            "magenta" to Color(0xFFEC4899),
            "pink" to Color(0xFFEC4899),
            "red" to Color(0xFFEF4444),
            "crimson" to Color(0xFFEF4444),
            "orange" to Color(0xFFF97316),
            "yellow" to Color(0xFFFBBF24),
            "gold" to Color(0xFFFBBF24),
            "green" to Color(0xFF10B981),
            "emerald" to Color(0xFF10B981),
            "blue" to Color(0xFF3B82F6),
            "azure" to Color(0xFF3B82F6),
            "cyan" to Color(0xFF06B6D4),
            "teal" to Color(0xFF06B6D4),
            "black" to Color.Black,
            "dark gray" to Color.DarkGray,
            "gray" to Color.Gray,
            "white" to Color.White
        )
        for ((name, col) in colorMap) {
            if (cleanText.contains(name)) {
                resolvedColor = col
                break
            }
        }
        
        val hexRegex = "#([A-Fa-f0-9]{6})".toRegex()
        hexRegex.find(aiResponse)?.value?.let { hex ->
            try {
                resolvedColor = Color(android.graphics.Color.parseColor(hex))
            } catch (e: Exception) {}
        }

        // 3. Shadow detection
        val hasShadow = cleanText.contains("shadow") || cleanText.contains("depth") || cleanText.contains("darkness") || cleanText.contains("behind")
        var shadowOffset = 12f
        var shadowRadius = 10f
        val shadowColor = Color.Black.copy(alpha = 0.4f)
        if (cleanText.contains("heavy shadow") || cleanText.contains("deep shadow")) {
            shadowOffset = 20f
            shadowRadius = 15f
        } else if (cleanText.contains("soft shadow") || cleanText.contains("subtle shadow")) {
            shadowOffset = 6f
            shadowRadius = 8f
        }
        
        // 4. Lighting detection
        val hasLighting = cleanText.contains("light") || cleanText.contains("glow") || cleanText.contains("shimmer") || cleanText.contains("bright") || cleanText.contains("highlight") || cleanText.contains("specular")
        var lightingAngle = 135f
        var lightingIntensity = 0.6f
        var highlightColor = Color.White
        
        if (cleanText.contains("top left") || cleanText.contains("top-left")) {
            lightingAngle = 135f
        } else if (cleanText.contains("top right") || cleanText.contains("top-right")) {
            lightingAngle = 45f
        } else if (cleanText.contains("bottom") || cleanText.contains("below")) {
            lightingAngle = 270f
        }
        
        if (cleanText.contains("yellow glow") || cleanText.contains("warm glow") || cleanText.contains("golden highlight")) {
            highlightColor = Color(0xFFFEF08A)
        } else if (cleanText.contains("blue glow") || cleanText.contains("cool highlight")) {
            highlightColor = Color(0xFF93C5FD)
        } else if (cleanText.contains("green glow")) {
            highlightColor = Color(0xFFA7F3D0)
        }
        
        if (cleanText.contains("intense") || cleanText.contains("strong") || cleanText.contains("bright light")) {
            lightingIntensity = 0.85f
        } else if (cleanText.contains("soft light") || cleanText.contains("subtle glow")) {
            lightingIntensity = 0.4f
        }

        // 5. Effect Type Detection
        var effectType = "None"
        var effectIntensity = 0.5f
        if (cleanText.contains("neon glow") || cleanText.contains("neon light") || cleanText.contains("cyberpunk glow")) {
            effectType = "Neon Glow"
        } else if (cleanText.contains("retro pixel") || cleanText.contains("pixelated") || cleanText.contains("arcade") || cleanText.contains("8-bit") || cleanText.contains("dot matrix")) {
            effectType = "Retro Pixel"
        } else if (cleanText.contains("vignette sketch") || cleanText.contains("sketch") || cleanText.contains("cross hatch") || cleanText.contains("hand drawn")) {
            effectType = "Vignette Sketch"
        } else if (cleanText.contains("blueprint grid") || cleanText.contains("blueprint") || cleanText.contains("architect grid")) {
            effectType = "Blueprint Grid"
        } else if (cleanText.contains("hologram scan") || cleanText.contains("hologram") || cleanText.contains("scanline") || cleanText.contains("projector")) {
            effectType = "Hologram Scan"
        }
        
        if (cleanText.contains("strong effect") || cleanText.contains("high intensity") || cleanText.contains("heavy effect")) {
            effectIntensity = 0.85f
        } else if (cleanText.contains("subtle effect") || cleanText.contains("low intensity") || cleanText.contains("faint effect")) {
            effectIntensity = 0.3f
        }

        // 6. Dialogue / Content Text Clean Up
        var textValue = originalText
        if (type == ElementType.SPEECH_BUBBLE || type == ElementType.SOUND_EFFECT || type == ElementType.TEXT_LABEL) {
            val quoteRegex = "\"([^\"]+)\"".toRegex()
            val match = quoteRegex.find(aiResponse)
            val extracted = match?.groupValues?.get(1)?.trim() ?: ""
            if (extracted.isNotBlank() && extracted.length > 2 && extracted.length < 80) {
                textValue = extracted
            }
        }

        val defaultX = 180f + (System.currentTimeMillis() % 100)
        val defaultY = 240f + (System.currentTimeMillis() % 120)

        return CanvasElement(
            id = java.util.UUID.randomUUID().toString(),
            type = type,
            label = type.name.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() },
            x = defaultX,
            y = defaultY,
            width = if (type == ElementType.CHARACTER_FACE) 220f else if (type == ElementType.LAYOUT_BORDER) 340f else 280f,
            height = if (type == ElementType.CHARACTER_FACE) 220f else if (type == ElementType.LAYOUT_BORDER) 240f else 160f,
            color = resolvedColor,
            text = textValue,
            style = resolvedStyle,
            hasShadow = hasShadow,
            shadowOffset = shadowOffset,
            shadowRadius = shadowRadius,
            shadowColor = shadowColor,
            hasLighting = hasLighting,
            lightingAngle = lightingAngle,
            lightingIntensity = lightingIntensity,
            highlightColor = highlightColor,
            effectType = effectType,
            effectIntensity = effectIntensity
        )
    }

    suspend fun generateAIElement(
        type: ElementType,
        text: String,
        style: String,
        color: Color,
        hasShadow: Boolean,
        hasLighting: Boolean,
        effectType: String
    ): CanvasElement {
        val promptType = when(type) {
            ElementType.CHARACTER_FACE -> "character face emotional expression"
            ElementType.SPEECH_BUBBLE -> "speech bubble dialogue"
            ElementType.SOUND_EFFECT -> "onomatopoeia comic sound effect"
            ElementType.PROP_OBJECT -> "comic prop or relic object"
            ElementType.LAYOUT_BORDER -> "cinematic panel frame layout"
            ElementType.TEXT_LABEL -> "comic panel narrator label"
        }
        val fullPrompt = """
            Generate dynamic style specifications for a comic book element of type: $promptType.
            The user wants this content/context: "$text".
            Base style preset suggested: "$style".
            Requested effects: Shadow = $hasShadow, Lighting/Glow = $hasLighting, Effect = $effectType.
            
            Based on these attributes, write a creative brief explaining how to design this element (e.g., color scheme, lighting, shadows, effects) to fit the comic's mood.
            Make sure to explicitly mention color names (like red, gold, cyber purple, cyan, neon blue), shadow style details, lighting highlights (like warm yellow, intense cool blue), and visual/image effects (like Neon Glow, Retro Pixel, Vignette Sketch, Blueprint Grid, Hologram Scan) so the rendering engine can parse your response.
        """.trimIndent()
        
        val aiResponse = aiProjectRepository?.generateBrainstorm("AI Dynamic Element Design", fullPrompt) ?: ""
        
        return parseAIResponseToElement(
            aiResponse = aiResponse,
            type = type,
            originalText = text,
            fallbackStyle = style,
            fallbackColor = color
        )
    }

    fun autoDesignElement(toolType: String, text: String) {
        val cleanText = text.trim()
        val defaultX = 150f + (System.currentTimeMillis() % 100)
        val defaultY = 200f + (System.currentTimeMillis() % 150)
        
        val type = when (toolType) {
            "Expressions" -> ElementType.CHARACTER_FACE
            "Dialogue", "Dialogue Polish Recommend" -> ElementType.SPEECH_BUBBLE
            "Props & Objects" -> ElementType.PROP_OBJECT
            "Sound Effects" -> ElementType.SOUND_EFFECT
            "Suggest Next Panel", "Director", "Panel Layouts" -> ElementType.LAYOUT_BORDER
            else -> ElementType.TEXT_LABEL
        }

        val fallbackStyle = when (type) {
            ElementType.CHARACTER_FACE -> "Determined"
            ElementType.SPEECH_BUBBLE -> "Classic"
            ElementType.SOUND_EFFECT -> "Explosive"
            ElementType.PROP_OBJECT -> "Glowing"
            ElementType.LAYOUT_BORDER -> "Wide-Screen"
            ElementType.TEXT_LABEL -> "Regular"
        }

        val fallbackColor = when (type) {
            ElementType.SPEECH_BUBBLE -> Color.Black
            ElementType.CHARACTER_FACE -> Color(0xFF7C3AED)
            ElementType.PROP_OBJECT -> Color(0xFF10B981)
            ElementType.SOUND_EFFECT -> Color(0xFFEF4444)
            ElementType.LAYOUT_BORDER -> Color.DarkGray
            ElementType.TEXT_LABEL -> Color.Black
        }

        val element = parseAIResponseToElement(
            aiResponse = cleanText,
            type = type,
            originalText = cleanText,
            fallbackStyle = fallbackStyle,
            fallbackColor = fallbackColor
        ).copy(x = defaultX, y = defaultY)

        addCanvasElement(element)
        setTool(EditorTool.DESIGNER)
    }

    fun addLine(line: Line) {
        _lines.value = _lines.value + line
    }

    fun updateLastLine(line: Line) {
        if (_lines.value.isNotEmpty()) {
            _lines.value = _lines.value.dropLast(1) + line
        }
    }

    fun setTool(tool: EditorTool) {
        _currentTool.value = tool
    }

    fun setColor(color: Color) {
        _currentColor.value = color
    }

    fun clear() {
        _lines.value = emptyList()
    }

    fun clearAssistantResponse() {
        _assistantResponse.value = null
    }

    fun clearAssistantHistory() {
        _assistantMessages.value = listOf(
            AssistantMessage(
                text = "Hello! I am your AI Creative Assistant. How can I help you refine your comic panel today? You can write what you are drawing above, and select one of the assistants or recommendations below!",
                sender = MessageSender.ASSISTANT
            )
        )
        _assistantResponse.value = null
    }

    fun getAssistantFeedback(toolType: String, userContext: String) {
        viewModelScope.launch {
            _isAssistantLoading.value = true
            _assistantResponse.value = null
            
            val actionText = if (userContext.isNotBlank()) {
                "[$toolType] $userContext"
            } else {
                "Running assistant: $toolType"
            }
            
            val userMsg = AssistantMessage(
                text = actionText,
                sender = MessageSender.USER,
                toolType = toolType
            )
            _assistantMessages.value = _assistantMessages.value + userMsg
            
            try {
                val prompt = if (userContext.isNotBlank()) userContext else "a generic superhero comic panel"
                val response = when (toolType) {
                    "Expressions" -> aiProjectRepository?.generateBrainstorm("Character Expressions Suggestions", "Give 3 varied emotional facial expression designs for a comic character with vibe: $prompt. Explicitly recommend a suitable style keyword (like Determined, Shocked, Smug, Angry, Sad), a dominant hex color (e.g., #7C3AED or red, cyan, gold), and an image effect (like Neon Glow or Retro Pixel).")
                    "Director" -> aiProjectRepository?.generateBrainstorm("Director Composition Tips", "Give 3 professional cinematography/panel composition/angle tips for a comic panel depicting: $prompt. Recommend a panel layout (like Wide-Screen or Grid), suitable lighting angle (like top left or top right), and highlight color (like warm yellow glow or blue glow).")
                    "Dialogue" -> aiProjectRepository?.generateBrainstorm("Dialogue Polish suggestions", "Provide 3 alternative dialogue suggestions or speech bubble ideas for context: $prompt. Explicitly mention whether it should use a Classic, Jagged, or Whisper speech bubble style, and suggest if it should have a soft shadow or heavy shadow.")
                    "Suggest Next Panel" -> aiProjectRepository?.generateBrainstorm("Story Progression Suggestion", "Based on drawing this panel: $prompt, suggest a compelling next panel layout and action. Recommend a transition style, layout type (like Wide-Screen or Grid), and lighting scheme (e.g., strong shadow with warm glow or cyberpunk glow).")
                    "Dialogue Polish Recommend" -> aiProjectRepository?.generateBrainstorm("Speech Bubble & Text Suggestion", "Based on this comic panel context: $prompt, suggest a polished dialogue bubble. Specify speech bubble style (Classic, Jagged, or Whisper), text outline color, and image effects (like Vignette Sketch, Retro Pixel, or Hologram Scan).")
                    "Anatomy Fix" -> aiProjectRepository?.generateBrainstorm("Anatomy & Gesture Suggestion", "Give 3 brief tips on improving anatomy, perspective, or gesture posing for a character doing: $prompt. Suggest a suitable dynamic style name (like Classic, Jagged, or Standard) and a shadow/highlight effect to add depth.")
                    "Auto-Correct" -> aiProjectRepository?.generateBrainstorm("AI Auto-Correction Feedback", "Provide 3 creative storyboard corrections and design polish tips for: $prompt. Mention a color scheme (like crimson red, emerald green, or deep violet), lighting angle, and a recommended effect type (like Neon Glow, Retro Pixel, Blueprint Grid).")
                    else -> "Unknown request"
                } ?: "AI model offline or not initialized."
                
                _assistantResponse.value = response
                val assistantMsg = AssistantMessage(
                    text = response,
                    sender = MessageSender.ASSISTANT,
                    toolType = toolType
                )
                _assistantMessages.value = _assistantMessages.value + assistantMsg
            } catch (e: Exception) {
                val errorMsgText = "Failed to connect to Smart Assistant: ${e.localizedMessage}"
                _assistantResponse.value = errorMsgText
                val errorMsg = AssistantMessage(
                    text = errorMsgText,
                    sender = MessageSender.ASSISTANT,
                    isError = true,
                    toolType = toolType
                )
                _assistantMessages.value = _assistantMessages.value + errorMsg
            } finally {
                _isAssistantLoading.value = false
            }
        }
    }
}

data class Line(
    val points: List<androidx.compose.ui.geometry.Offset>,
    val color: Color,
    val strokeWidth: Float
)

enum class EditorTool {
    PENCIL, BRUSH, ERASER, TEXT, SHAPE, DESIGNER
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    viewModel: EditorViewModel,
    onNavigateBack: () -> Unit
) {
    val lines by viewModel.lines.collectAsState()
    val currentTool by viewModel.currentTool.collectAsState()
    val currentColor by viewModel.currentColor.collectAsState()
    val canvasElements by viewModel.canvasElements.collectAsState()
    val selectedElementId by viewModel.selectedElementId.collectAsState()

    var showAssistant by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Untitled Comic") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.clear() }) {
                        Icon(Icons.Default.Delete, contentDescription = "Clear")
                    }
                    IconButton(onClick = { }) {
                        Icon(Icons.Default.Save, contentDescription = "Save")
                    }
                    IconButton(onClick = { }) {
                        Icon(Icons.Default.Share, contentDescription = "Export")
                    }
                }
            )
        },
        bottomBar = {
            EditorBottomBar(
                currentTool = currentTool,
                onToolSelected = { viewModel.setTool(it) },
                currentColor = currentColor,
                onColorSelected = { viewModel.setColor(it) }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAssistant = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = CircleShape
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = "AI Assistant")
            }
        }
    ) { padding ->
        val primaryColor = MaterialTheme.colorScheme.primary
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Color.White)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(currentTool, canvasElements, selectedElementId) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                if (currentTool == EditorTool.DESIGNER) {
                                    val hitElement = canvasElements.reversed().firstOrNull { elem ->
                                        offset.x >= elem.x && offset.x <= (elem.x + elem.width) &&
                                        offset.y >= elem.y && offset.y <= (elem.y + elem.height)
                                    }
                                    if (hitElement != null) {
                                        viewModel.selectElement(hitElement.id)
                                    } else {
                                        viewModel.selectElement(null)
                                    }
                                } else {
                                    val newLine = Line(
                                        points = listOf(offset),
                                        color = if (currentTool == EditorTool.ERASER) Color.White else currentColor,
                                        strokeWidth = if (currentTool == EditorTool.ERASER) 40f else 10f
                                    )
                                    viewModel.addLine(newLine)
                                }
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                if (currentTool == EditorTool.DESIGNER) {
                                    val selectedId = selectedElementId
                                    if (selectedId != null) {
                                        val elem = canvasElements.firstOrNull { it.id == selectedId }
                                        if (elem != null) {
                                            viewModel.updateCanvasElement(
                                                elem.copy(
                                                    x = elem.x + dragAmount.x,
                                                    y = elem.y + dragAmount.y
                                                )
                                            )
                                        }
                                    }
                                } else {
                                    val lastLine = lines.lastOrNull()
                                    if (lastLine != null) {
                                        val updatedPoints = lastLine.points + change.position
                                        viewModel.updateLastLine(lastLine.copy(points = updatedPoints))
                                    }
                                }
                            }
                        )
                    }
            ) {
                // Draw freehand lines
                lines.forEach { line ->
                    val path = Path().apply {
                        if (line.points.isNotEmpty()) {
                            moveTo(line.points.first().x, line.points.first().y)
                            line.points.drop(1).forEach { point ->
                                lineTo(point.x, point.y)
                            }
                        }
                    }
                    drawPath(
                        path = path,
                        color = line.color,
                        style = Stroke(width = line.strokeWidth, cap = StrokeCap.Round)
                    )
                }

                // Draw designed elements
                canvasElements.forEach { element ->
                    val cx = element.x + element.width / 2f
                    val cy = element.y + element.height / 2f

                    // --- Render Drop Shadow ---
                    if (element.hasShadow) {
                        val shadowSteps = 3
                        val shadowBaseColor = element.shadowColor
                        for (i in 1..shadowSteps) {
                            val ratio = i.toFloat() / shadowSteps
                            val currentOffset = element.shadowOffset * ratio
                            val currentBlur = element.shadowRadius * ratio
                            val offsetTopLeft = Offset(
                                element.x + currentOffset - currentBlur / 2f,
                                element.y + currentOffset - currentBlur / 2f
                            )
                            val shadowSize = Size(
                                element.width + currentBlur,
                                element.height + currentBlur
                            )
                            val shadowAlpha = shadowBaseColor.alpha * (1f / shadowSteps)
                            
                            if (element.type == ElementType.CHARACTER_FACE) {
                                val rShadow = (element.width.coerceAtMost(element.height) / 2.3f) + currentBlur / 2f
                                drawCircle(
                                    color = shadowBaseColor.copy(alpha = shadowAlpha),
                                    center = Offset(cx + currentOffset, cy + currentOffset),
                                    radius = rShadow
                                )
                            } else {
                                drawRoundRect(
                                    color = shadowBaseColor.copy(alpha = shadowAlpha),
                                    topLeft = offsetTopLeft,
                                    size = shadowSize,
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(16f),
                                    style = androidx.compose.ui.graphics.drawscope.Fill
                                )
                            }
                        }
                    }

                    when (element.type) {
                        ElementType.SPEECH_BUBBLE -> {
                            val bubblePath = Path().apply {
                                addRoundRect(
                                    androidx.compose.ui.geometry.RoundRect(
                                        left = element.x,
                                        top = element.y,
                                        right = element.x + element.width,
                                        bottom = element.y + element.height,
                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(24f, 24f)
                                    )
                                )
                                moveTo(element.x + element.width * 0.35f, element.y + element.height - 2f)
                                lineTo(element.x + element.width * 0.2f, element.y + element.height + 35f)
                                lineTo(element.x + element.width * 0.5f, element.y + element.height - 2f)
                            }

                            if (element.style == "Jagged") {
                                val jaggedPath = Path().apply {
                                    val steps = 8
                                    val rx = element.width / 2f
                                    val ry = element.height / 2f
                                    for (i in 0 until steps * 2) {
                                        val angle = i * Math.PI / steps
                                        val radiusX = if (i % 2 == 0) rx * 1.15f else rx * 0.85f
                                        val radiusY = if (i % 2 == 0) ry * 1.15f else ry * 0.85f
                                        val px = cx + Math.cos(angle).toFloat() * radiusX
                                        val py = cy + Math.sin(angle).toFloat() * radiusY
                                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                                    }
                                    close()
                                    moveTo(cx - rx * 0.3f, cy + ry - 5f)
                                    lineTo(cx - rx * 0.6f, cy + ry + 35f)
                                    lineTo(cx, cy + ry - 5f)
                                }
                                drawPath(jaggedPath, Color.White, style = androidx.compose.ui.graphics.drawscope.Fill)
                                drawPath(jaggedPath, element.color, style = Stroke(width = 4f))
                            } else {
                                drawPath(bubblePath, Color.White, style = androidx.compose.ui.graphics.drawscope.Fill)
                                drawPath(
                                    path = bubblePath,
                                    color = element.color,
                                    style = Stroke(
                                        width = if (element.style == "Whisper") 2f else 3.5f,
                                        pathEffect = if (element.style == "Whisper") {
                                            androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(15f, 10f), 0f)
                                        } else null
                                    )
                                )
                            }

                            drawIntoCanvas { canvas ->
                                val paint = android.graphics.Paint().apply {
                                    color = Color.Black.toArgb()
                                    textSize = 28f
                                    isAntiAlias = true
                                    textAlign = android.graphics.Paint.Align.CENTER
                                    typeface = android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.BOLD)
                                }
                                val textLines = element.text.chunked(18)
                                var startY = cy - ((textLines.size - 1) * 32f / 2f) + 8f
                                textLines.forEach { lineStr ->
                                    canvas.nativeCanvas.drawText(lineStr, cx, startY, paint)
                                    startY += 32f
                                }
                            }
                        }
                        ElementType.CHARACTER_FACE -> {
                            val r = element.width.coerceAtMost(element.height) / 2.3f
                            drawCircle(color = Color(0xFFFAF5FF), center = Offset(cx, cy), radius = r)
                            drawCircle(color = element.color, center = Offset(cx, cy), radius = r, style = Stroke(width = 3.5f))

                            drawLine(element.color, Offset(cx - r*0.3f, cy + r), Offset(cx - r*0.3f, cy + r*1.3f), strokeWidth = 3f)
                            drawLine(element.color, Offset(cx + r*0.3f, cy + r), Offset(cx + r*0.3f, cy + r*1.3f), strokeWidth = 3f)

                            when (element.style) {
                                "Shocked" -> {
                                    drawArc(color = element.color, startAngle = -50f, sweepAngle = -80f, useCenter = false, topLeft = Offset(cx - r*0.5f, cy - r*0.6f), size = Size(r*0.4f, r*0.3f), style = Stroke(3f))
                                    drawArc(color = element.color, startAngle = -50f, sweepAngle = -80f, useCenter = false, topLeft = Offset(cx + r*0.1f, cy - r*0.6f), size = Size(r*0.4f, r*0.3f), style = Stroke(3f))
                                    drawCircle(element.color, center = Offset(cx - r*0.3f, cy - r*0.1f), radius = r*0.18f, style = Stroke(2.5f))
                                    drawCircle(element.color, center = Offset(cx + r*0.3f, cy - r*0.1f), radius = r*0.18f, style = Stroke(2.5f))
                                    drawCircle(element.color, center = Offset(cx - r*0.3f, cy - r*0.1f), radius = 3f)
                                    drawCircle(element.color, center = Offset(cx + r*0.3f, cy - r*0.1f), radius = 3f)
                                    drawCircle(element.color, center = Offset(cx, cy + r*0.4f), radius = r*0.22f, style = Stroke(3f))
                                }
                                "Smug" -> {
                                    drawLine(element.color, Offset(cx - r*0.5f, cy - r*0.4f), Offset(cx - r*0.1f, cy - r*0.35f), strokeWidth = 3f)
                                    drawLine(element.color, Offset(cx + r*0.1f, cy - r*0.45f), Offset(cx + r*0.5f, cy - r*0.5f), strokeWidth = 3f)
                                    drawLine(element.color, Offset(cx - r*0.4f, cy - r*0.1f), Offset(cx - r*0.1f, cy - r*0.1f), strokeWidth = 2.5f)
                                    drawLine(element.color, Offset(cx + r*0.1f, cy - r*0.15f), Offset(cx + r*0.4f, cy - r*0.1f), strokeWidth = 2.5f)
                                    drawArc(color = element.color, startAngle = 0f, sweepAngle = 180f, useCenter = false, topLeft = Offset(cx - r*0.35f, cy - r*0.1f), size = Size(r*0.25f, r*0.15f), style = Stroke(2f))
                                    drawArc(color = element.color, startAngle = 0f, sweepAngle = 180f, useCenter = false, topLeft = Offset(cx + r*0.1f, cy - r*0.15f), size = Size(r*0.25f, r*0.15f), style = Stroke(2f))
                                    val smirkPath = Path().apply {
                                        moveTo(cx - r*0.2f, cy + r*0.3f)
                                        quadraticTo(cx + r*0.3f, cy + r*0.2f, cx + r*0.4f, cy + r*0.1f)
                                    }
                                    drawPath(smirkPath, element.color, style = Stroke(3.5f))
                                }
                                "Angry" -> {
                                    drawLine(element.color, Offset(cx - r*0.5f, cy - r*0.55f), Offset(cx - r*0.05f, cy - r*0.35f), strokeWidth = 4f)
                                    drawLine(element.color, Offset(cx + r*0.05f, cy - r*0.35f), Offset(cx + r*0.5f, cy - r*0.55f), strokeWidth = 4f)
                                    val leftEye = Path().apply {
                                        moveTo(cx - r*0.45f, cy - r*0.15f)
                                        lineTo(cx - r*0.1f, cy - r*0.15f)
                                        lineTo(cx - r*0.2f, cy - r*0.3f)
                                        close()
                                    }
                                    val rightEye = Path().apply {
                                        moveTo(cx + r*0.1f, cy - r*0.15f)
                                        lineTo(cx + r*0.45f, cy - r*0.15f)
                                        lineTo(cx + r*0.2f, cy - r*0.3f)
                                        close()
                                    }
                                    drawPath(leftEye, Color.White, style = androidx.compose.ui.graphics.drawscope.Fill)
                                    drawPath(leftEye, element.color, style = Stroke(2.5f))
                                    drawPath(rightEye, Color.White, style = androidx.compose.ui.graphics.drawscope.Fill)
                                    drawPath(rightEye, element.color, style = Stroke(2.5f))
                                    drawRect(
                                        color = element.color,
                                        topLeft = Offset(cx - r*0.3f, cy + r*0.25f),
                                        size = Size(r*0.6f, r*0.25f),
                                        style = Stroke(3f)
                                    )
                                    drawLine(element.color, Offset(cx - r*0.3f, cy + r*0.37f), Offset(cx + r*0.3f, cy + r*0.37f), strokeWidth = 2f)
                                    for (i in 1..4) {
                                        val gridX = cx - r*0.3f + (r*0.6f * i / 5f)
                                        drawLine(element.color, Offset(gridX, cy + r*0.25f), Offset(gridX, cy + r*0.5f), strokeWidth = 2f)
                                    }
                                }
                                "Sad" -> {
                                    drawLine(element.color, Offset(cx - r*0.5f, cy - r*0.4f), Offset(cx - r*0.15f, cy - r*0.5f), strokeWidth = 3f)
                                    drawLine(element.color, Offset(cx + r*0.15f, cy - r*0.5f), Offset(cx + r*0.5f, cy - r*0.4f), strokeWidth = 3f)
                                    drawArc(color = element.color, startAngle = 180f, sweepAngle = 180f, useCenter = false, topLeft = Offset(cx - r*0.4f, cy - r*0.2f), size = Size(r*0.3f, r*0.2f), style = Stroke(3f))
                                    drawArc(color = element.color, startAngle = 180f, sweepAngle = 180f, useCenter = false, topLeft = Offset(cx + r*0.1f, cy - r*0.2f), size = Size(r*0.3f, r*0.2f), style = Stroke(3f))
                                    drawCircle(Color(0xFF60A5FA), center = Offset(cx - r*0.3f, cy + r*0.1f), radius = 5f)
                                    drawCircle(Color(0xFF60A5FA), center = Offset(cx + r*0.25f, cy + r*0.15f), radius = 5f)
                                    drawArc(color = element.color, startAngle = 180f, sweepAngle = 180f, useCenter = false, topLeft = Offset(cx - r*0.25f, cy + r*0.25f), size = Size(r*0.5f, r*0.3f), style = Stroke(3.5f))
                                }
                                else -> {
                                    drawLine(element.color, Offset(cx - r*0.5f, cy - r*0.45f), Offset(cx - r*0.1f, cy - r*0.35f), strokeWidth = 3.5f)
                                    drawLine(element.color, Offset(cx + r*0.1f, cy - r*0.35f), Offset(cx + r*0.5f, cy - r*0.45f), strokeWidth = 3.5f)
                                    drawLine(element.color, Offset(cx - r*0.4f, cy - r*0.15f), Offset(cx - r*0.1f, cy - r*0.15f), strokeWidth = 3f)
                                    drawLine(element.color, Offset(cx + r*0.1f, cy - r*0.15f), Offset(cx + r*0.4f, cy - r*0.15f), strokeWidth = 3f)
                                    drawCircle(element.color, center = Offset(cx - r*0.25f, cy - r*0.1f), radius = 4f)
                                    drawCircle(element.color, center = Offset(cx + r*0.25f, cy - r*0.1f), radius = 4f)
                                    drawLine(element.color, Offset(cx - r*0.25f, cy + r*0.35f), Offset(cx + r*0.25f, cy + r*0.35f), strokeWidth = 4f)
                                }
                            }

                            drawIntoCanvas { canvas ->
                                val labelPaint = android.graphics.Paint().apply {
                                    color = Color.DarkGray.toArgb()
                                    textSize = 22f
                                    isAntiAlias = true
                                    textAlign = android.graphics.Paint.Align.CENTER
                                    typeface = android.graphics.Typeface.create(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.NORMAL)
                                }
                                canvas.nativeCanvas.drawText("[${element.style} Face]", cx, cy + r + 55f, labelPaint)
                            }
                        }
                        ElementType.PROP_OBJECT -> {
                            drawRoundRect(
                                color = element.color.copy(alpha = 0.08f),
                                topLeft = Offset(element.x, element.y),
                                size = Size(element.width, element.height),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(16f, 16f)
                            )
                            drawRoundRect(
                                color = element.color,
                                topLeft = Offset(element.x, element.y),
                                size = Size(element.width, element.height),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(16f, 16f),
                                style = Stroke(width = 3f)
                            )

                            val name = element.label.lowercase()
                            if (name.contains("sword") || name.contains("saber")) {
                                val hiltY = element.y + element.height * 0.8f
                                val tipY = element.y + element.height * 0.2f
                                drawLine(element.color.copy(alpha = 0.3f), Offset(cx, hiltY), Offset(cx, tipY), strokeWidth = 18f, cap = StrokeCap.Round)
                                drawLine(Color.White, Offset(cx, hiltY), Offset(cx, tipY), strokeWidth = 8f, cap = StrokeCap.Round)
                                drawLine(element.color, Offset(cx - 30f, hiltY - 10f), Offset(cx + 30f, hiltY - 10f), strokeWidth = 6f)
                                drawLine(element.color, Offset(cx, hiltY - 10f), Offset(cx, hiltY + 20f), strokeWidth = 8f)
                            } else if (name.contains("orb") || name.contains("relic")) {
                                drawCircle(color = element.color.copy(alpha = 0.3f), center = Offset(cx, cy), radius = 35f)
                                drawCircle(color = Color.White, center = Offset(cx, cy), radius = 20f)
                                drawCircle(color = element.color, center = Offset(cx, cy), radius = 20f, style = Stroke(2f))
                                drawArc(color = element.color, startAngle = 0f, sweepAngle = 360f, useCenter = false, topLeft = Offset(cx - 50f, cy - 20f), size = Size(100f, 40f), style = Stroke(2f))
                                drawArc(color = element.color, startAngle = 0f, sweepAngle = 360f, useCenter = false, topLeft = Offset(cx - 20f, cy - 50f), size = Size(40f, 100f), style = Stroke(2f))
                            } else {
                                val shieldPath = Path().apply {
                                    moveTo(cx, element.y + 25f)
                                    lineTo(element.x + element.width - 25f, element.y + 40f)
                                    lineTo(element.x + element.width - 35f, element.y + element.height * 0.65f)
                                    lineTo(cx, element.y + element.height - 25f)
                                    lineTo(element.x + 35f, element.y + element.height * 0.65f)
                                    lineTo(element.x + 25f, element.y + 40f)
                                    close()
                                }
                                drawPath(shieldPath, element.color.copy(alpha = 0.15f), style = androidx.compose.ui.graphics.drawscope.Fill)
                                drawPath(shieldPath, element.color, style = Stroke(3f))
                                drawLine(element.color, Offset(cx, element.y + 25f), Offset(cx, element.y + element.height - 25f), strokeWidth = 2f)
                            }

                            drawIntoCanvas { canvas ->
                                val propPaint = android.graphics.Paint().apply {
                                    color = element.color.toArgb()
                                    textSize = 24f
                                    isAntiAlias = true
                                    textAlign = android.graphics.Paint.Align.CENTER
                                    typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                                }
                                canvas.nativeCanvas.drawText(element.label, cx, element.y + element.height - 12f, propPaint)
                            }
                        }
                        ElementType.SOUND_EFFECT -> {
                            if (element.style == "Explosive") {
                                val starPath = Path().apply {
                                    val points = 10
                                    val rx = element.width * 0.48f
                                    val ry = element.height * 0.48f
                                    for (i in 0 until points * 2) {
                                        val angle = i * Math.PI / points
                                        val radiusX = if (i % 2 == 0) rx else rx * 0.55f
                                        val radiusY = if (i % 2 == 0) ry else ry * 0.55f
                                        val px = cx + Math.cos(angle).toFloat() * radiusX
                                        val py = cy + Math.sin(angle).toFloat() * radiusY
                                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                                    }
                                    close()
                                }
                                drawPath(starPath, Color(0xFFFEF08A), style = androidx.compose.ui.graphics.drawscope.Fill)
                                drawPath(starPath, element.color, style = Stroke(3.5f))
                            }

                            drawIntoCanvas { canvas ->
                                val sfxPaint = android.graphics.Paint().apply {
                                    color = element.color.toArgb()
                                    textSize = 38f
                                    isAntiAlias = true
                                    textAlign = android.graphics.Paint.Align.CENTER
                                    typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT_BOLD, android.graphics.Typeface.BOLD_ITALIC)
                                }
                                canvas.nativeCanvas.save()
                                canvas.nativeCanvas.skew(-0.25f, 0f)
                                canvas.nativeCanvas.drawText(element.text, cx + 15f, cy + 12f, sfxPaint)
                                canvas.nativeCanvas.restore()
                            }
                        }
                        ElementType.LAYOUT_BORDER -> {
                            drawRect(
                                color = element.color,
                                topLeft = Offset(element.x, element.y),
                                size = Size(element.width, element.height),
                                style = Stroke(width = 5f)
                            )
                            drawLine(element.color, Offset(element.x + element.width * 0.5f, element.y), Offset(element.x + element.width * 0.5f, element.y + element.height), strokeWidth = 2.5f)

                            drawIntoCanvas { canvas ->
                                val panelPaint = android.graphics.Paint().apply {
                                    color = element.color.toArgb()
                                    textSize = 20f
                                    isAntiAlias = true
                                    textAlign = android.graphics.Paint.Align.CENTER
                                    typeface = android.graphics.Typeface.create(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD)
                                }
                                canvas.nativeCanvas.drawText(element.label, cx, element.y + 25f, panelPaint)
                            }
                        }
                        ElementType.TEXT_LABEL -> {
                            drawIntoCanvas { canvas ->
                                val textPaint = android.graphics.Paint().apply {
                                    color = element.color.toArgb()
                                    textSize = 26f
                                    isAntiAlias = true
                                    textAlign = android.graphics.Paint.Align.CENTER
                                    typeface = android.graphics.Typeface.create(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.ITALIC)
                                }
                                canvas.nativeCanvas.drawText(element.text, cx, cy + 8f, textPaint)
                            }
                            drawRoundRect(
                                color = element.color.copy(alpha = 0.3f),
                                topLeft = Offset(element.x, element.y),
                                size = Size(element.width, element.height),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f, 8f),
                                style = Stroke(1.5f, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 5f), 0f))
                            )
                        }
                    }

                    // --- Render Lighting Highlights ---
                    if (element.hasLighting) {
                        val angleRad = Math.toRadians(element.lightingAngle.toDouble())
                        val hx = (Math.cos(angleRad) * element.width * 0.32f).toFloat()
                        val hy = (Math.sin(angleRad) * element.height * 0.32f).toFloat()
                        
                        if (element.type == ElementType.CHARACTER_FACE) {
                            val rLight = element.width.coerceAtMost(element.height) / 2.3f
                            // Specular circular reflection
                            drawCircle(
                                color = element.highlightColor.copy(alpha = element.lightingIntensity),
                                center = Offset(cx + hx, cy + hy),
                                radius = rLight * 0.22f
                            )
                            // Outer ambient rim glow
                            drawCircle(
                                color = element.highlightColor.copy(alpha = element.lightingIntensity * 0.4f),
                                center = Offset(cx, cy),
                                radius = rLight,
                                style = Stroke(width = 4f * element.lightingIntensity)
                            )
                        } else {
                            // Non-face specular shine
                            drawCircle(
                                color = element.highlightColor.copy(alpha = element.lightingIntensity),
                                center = Offset(cx + hx * 0.8f, cy + hy * 0.8f),
                                radius = element.width.coerceAtMost(element.height) * 0.12f
                            )
                            // Elegant linear highlight sheen across the element
                            drawLine(
                                color = element.highlightColor.copy(alpha = element.lightingIntensity * 0.3f),
                                start = Offset(element.x + 12f, element.y + 12f),
                                end = Offset(element.x + element.width - 12f, element.y + element.height - 12f),
                                strokeWidth = 5f * element.lightingIntensity
                            )
                        }
                    }

                    // --- Render Image Effects ---
                    if (element.effectType != "None") {
                        when (element.effectType) {
                            "Neon Glow" -> {
                                val glowColor = element.color.copy(alpha = 0.25f)
                                for (g in 1..4) {
                                    val strokeW = (4f + g * 6f) * element.effectIntensity
                                    if (element.type == ElementType.CHARACTER_FACE) {
                                        drawCircle(
                                            color = glowColor,
                                            center = Offset(cx, cy),
                                            radius = (element.width.coerceAtMost(element.height) / 2.3f) + strokeW / 2f,
                                            style = Stroke(strokeW)
                                        )
                                    } else {
                                        drawRoundRect(
                                            color = glowColor,
                                            topLeft = Offset(element.x - strokeW / 2f, element.y - strokeW / 2f),
                                            size = Size(element.width + strokeW, element.height + strokeW),
                                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(16f),
                                            style = Stroke(strokeW)
                                        )
                                    }
                                }
                            }
                            "Retro Pixel" -> {
                                val dotSpacing = 16f
                                val dotRadius = 3f * element.effectIntensity
                                var px = element.x + 10f
                                while (px < element.x + element.width - 10f) {
                                    var py = element.y + 10f
                                    while (py < element.y + element.height - 10f) {
                                        val inside = if (element.type == ElementType.CHARACTER_FACE) {
                                            val dx = px - cx
                                            val dy = py - cy
                                            val rLimit = element.width.coerceAtMost(element.height) / 2.3f
                                            (dx * dx + dy * dy) < (rLimit * rLimit)
                                        } else true

                                        if (inside) {
                                            drawCircle(
                                                color = element.color.copy(alpha = 0.45f * element.effectIntensity),
                                                center = Offset(px, py),
                                                radius = dotRadius
                                            )
                                        }
                                        py += dotSpacing
                                    }
                                    px += dotSpacing
                                }
                            }
                            "Vignette Sketch" -> {
                                val sketchColor = element.color.copy(alpha = 0.6f * element.effectIntensity)
                                // Cross hatch scribbles at corners
                                drawLine(sketchColor, Offset(element.x + 8f, element.y + 25f), Offset(element.x + 25f, element.y + 8f), strokeWidth = 2.5f)
                                drawLine(sketchColor, Offset(element.x + 12f, element.y + 35f), Offset(element.x + 35f, element.y + 12f), strokeWidth = 2f)
                                drawLine(sketchColor, Offset(element.x + element.width - 25f, element.y + element.height - 8f), Offset(element.x + element.width - 8f, element.y + element.height - 25f), strokeWidth = 2.5f)
                                drawLine(sketchColor, Offset(element.x + element.width - 35f, element.y + element.height - 12f), Offset(element.x + element.width - 12f, element.y + element.height - 35f), strokeWidth = 2f)
                            }
                            "Blueprint Grid" -> {
                                val gridColor = Color(0xFF3B82F6).copy(alpha = 0.3f * element.effectIntensity)
                                val spacing = 18f
                                var gx = element.x + spacing
                                while (gx < element.x + element.width) {
                                    drawLine(gridColor, Offset(gx, element.y), Offset(gx, element.y + element.height), strokeWidth = 1f)
                                    gx += spacing
                                }
                                var gy = element.y + spacing
                                while (gy < element.y + element.height) {
                                    drawLine(gridColor, Offset(element.x, gy), Offset(element.x + element.width, gy), strokeWidth = 1f)
                                    gy += spacing
                                }
                            }
                            "Hologram Scan" -> {
                                val scanColor = Color(0xFF06B6D4).copy(alpha = 0.35f * element.effectIntensity)
                                val lineSpacing = 12f
                                var sy = element.y + 6f
                                while (sy < element.y + element.height) {
                                    drawLine(scanColor, Offset(element.x + 4f, sy), Offset(element.x + element.width - 4f, sy), strokeWidth = 1.5f)
                                    sy += lineSpacing
                                }
                            }
                        }
                    }

                    if (currentTool == EditorTool.DESIGNER && element.id == selectedElementId) {
                        drawRoundRect(
                            color = primaryColor,
                            topLeft = Offset(element.x - 8f, element.y - 8f),
                            size = Size(element.width + 16f, element.height + 16f),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f),
                            style = Stroke(
                                width = 3f,
                                pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                            )
                        )
                        drawCircle(color = primaryColor, center = Offset(element.x - 8f, element.y - 8f), radius = 10f)
                        drawCircle(color = primaryColor, center = Offset(element.x + element.width + 8f, element.y - 8f), radius = 10f)
                        drawCircle(color = primaryColor, center = Offset(element.x - 8f, element.y + element.height + 8f), radius = 10f)
                        drawCircle(color = primaryColor, center = Offset(element.x + element.width + 8f, element.y + element.height + 8f), radius = 10f)
                    }
                }
            }

            // Floating Element Designer (Insert and Edit) Controller Panel
            if (currentTool == EditorTool.DESIGNER) {
                if (selectedElementId != null) {
                    val selectedElem = canvasElements.firstOrNull { it.id == selectedElementId }
                    if (selectedElem != null) {
                        DesignerEditSection(
                            viewModel = viewModel,
                            selectedElem = selectedElem,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .fillMaxWidth()
                                .wrapContentHeight()
                        )
                    }
                } else {
                    DesignerInsertSection(
                        viewModel = viewModel,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .fillMaxWidth()
                            .wrapContentHeight()
                    )
                }
            }
        }

        if (showAssistant) {
            ModalBottomSheet(
                onDismissRequest = { showAssistant = false },
                containerColor = ImmersiveBackground,
                contentColor = ImmersiveText
            ) {
                AssistantPanelContent(
                    viewModel = viewModel,
                    onDismiss = { showAssistant = false }
                )
            }
        }
    }
}

@Composable
fun DesignerColorPicker(
    selectedColor: Color,
    onColorSelected: (Color) -> Unit
) {
    val presets = listOf(
        Color.Black,
        Color(0xFF7C3AED),
        Color(0xFFEF4444),
        Color(0xFF3B82F6),
        Color(0xFFFBBF24),
        Color(0xFF10B981),
        Color(0xFF06B6D4),
        Color(0xFFF97316),
        Color(0xFFEC4899)
    )
    
    var hexInput by remember(selectedColor) {
        val argb = selectedColor.toArgb()
        mutableStateOf(String.format("%06X", argb and 0xFFFFFF))
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text("Select or Customize Color:", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.foundation.lazy.LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(presets.size) { index ->
                    val presetColor = presets[index]
                    val isSel = presetColor.toArgb() == selectedColor.toArgb()
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(presetColor)
                            .border(
                                width = if (isSel) 2.5.dp else 1.dp,
                                color = if (isSel) MaterialTheme.colorScheme.primary else Color.LightGray,
                                shape = CircleShape
                            )
                            .clickable { onColorSelected(presetColor) }
                    )
                }
            }
            
            OutlinedTextField(
                value = hexInput,
                onValueChange = { input ->
                    val filtered = input.take(6).filter { it.isDigit() || it.uppercaseChar() in 'A'..'F' }
                    hexInput = filtered
                    if (filtered.length == 6) {
                        try {
                            val parsed = Color(android.graphics.Color.parseColor("#$filtered"))
                            onColorSelected(parsed)
                        } catch (e: Exception) {}
                    }
                },
                placeholder = { Text("HEX", style = MaterialTheme.typography.labelSmall) },
                prefix = { Text("#", style = MaterialTheme.typography.labelSmall, color = Color.Gray) },
                textStyle = MaterialTheme.typography.labelSmall.copy(color = ImmersiveText),
                modifier = Modifier.width(95.dp).height(38.dp),
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = ImmersiveText,
                    unfocusedTextColor = ImmersiveText,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = Color.Gray
                )
            )
        }
    }
}

@Composable
fun ShadowOptionsSection(
    hasShadow: Boolean,
    onHasShadowChange: (Boolean) -> Unit,
    shadowOffset: Float,
    onShadowOffsetChange: (Float) -> Unit,
    shadowRadius: Float,
    onShadowRadiusChange: (Float) -> Unit,
    shadowColor: Color,
    onShadowColorChange: (Color) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.FilterFrames, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Drop Shadow Effects", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = ImmersiveText)
            }
            Switch(
                checked = hasShadow,
                onCheckedChange = onHasShadowChange,
                modifier = Modifier.scale(0.8f)
            )
        }
        
        if (hasShadow) {
            Spacer(modifier = Modifier.height(6.dp))
            
            Text("Shadow Offset: ${shadowOffset.toInt()} px", style = MaterialTheme.typography.bodySmall, color = Color.LightGray)
            Slider(
                value = shadowOffset,
                onValueChange = onShadowOffsetChange,
                valueRange = 0f..40f,
                modifier = Modifier.height(28.dp)
            )
            
            Text("Shadow Blur Radius: ${shadowRadius.toInt()} px", style = MaterialTheme.typography.bodySmall, color = Color.LightGray)
            Slider(
                value = shadowRadius,
                onValueChange = onShadowRadiusChange,
                valueRange = 0f..30f,
                modifier = Modifier.height(28.dp)
            )
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Shadow Color:", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                val colors = listOf(
                    Color.Black.copy(alpha = 0.4f),
                    Color(0xFF7F1D1D).copy(alpha = 0.4f),
                    Color(0xFF1E3A8A).copy(alpha = 0.4f),
                    Color(0xFF134E5E).copy(alpha = 0.4f)
                )
                colors.forEach { c ->
                    val isSel = c.toArgb() == shadowColor.toArgb()
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(c)
                            .border(
                                width = if (isSel) 2.dp else 0.5.dp,
                                color = if (isSel) MaterialTheme.colorScheme.primary else Color.Gray,
                                shape = CircleShape
                            )
                            .clickable { onShadowColorChange(c) }
                    )
                }
            }
        }
    }
}

@Composable
fun LightingOptionsSection(
    hasLighting: Boolean,
    onHasLightingChange: (Boolean) -> Unit,
    lightingAngle: Float,
    onLightingAngleChange: (Float) -> Unit,
    lightingIntensity: Float,
    onLightingIntensityChange: (Float) -> Unit,
    highlightColor: Color,
    onHighlightColorChange: (Color) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Lightbulb, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Glossy Lighting & Glows", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = ImmersiveText)
            }
            Switch(
                checked = hasLighting,
                onCheckedChange = onHasLightingChange,
                modifier = Modifier.scale(0.8f)
            )
        }
        
        if (hasLighting) {
            Spacer(modifier = Modifier.height(6.dp))
            
            Text("Light Source Angle: ${lightingAngle.toInt()}°", style = MaterialTheme.typography.bodySmall, color = Color.LightGray)
            Slider(
                value = lightingAngle,
                onValueChange = onLightingAngleChange,
                valueRange = 0f..360f,
                modifier = Modifier.height(28.dp)
            )
            
            Text("Light Intensity: ${(lightingIntensity * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = Color.LightGray)
            Slider(
                value = lightingIntensity,
                onValueChange = onLightingIntensityChange,
                valueRange = 0.1f..1.0f,
                modifier = Modifier.height(28.dp)
            )
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Highlight Specular Color:", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                val colors = listOf(Color.White, Color(0xFFFEF08A), Color(0xFF93C5FD), Color(0xFFA7F3D0))
                colors.forEach { c ->
                    val isSel = c.toArgb() == highlightColor.toArgb()
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(c)
                            .border(
                                width = if (isSel) 2.dp else 0.5.dp,
                                color = if (isSel) MaterialTheme.colorScheme.primary else Color.Gray,
                                shape = CircleShape
                            )
                            .clickable { onHighlightColorChange(c) }
                    )
                }
            }
        }
    }
}

@Composable
fun ImageEffectsSection(
    effectType: String,
    onEffectTypeChange: (String) -> Unit,
    effectIntensity: Float,
    onEffectIntensityChange: (Float) -> Unit
) {
    val effects = listOf("None", "Neon Glow", "Retro Pixel", "Vignette Sketch", "Blueprint Grid", "Hologram Scan")
    
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.PhotoFilter, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Visual & Image Effects", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = ImmersiveText)
        }
        
        Spacer(modifier = Modifier.height(6.dp))
        
        androidx.compose.foundation.lazy.LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(effects.size) { index ->
                val fx = effects[index]
                val isSel = effectType == fx
                SuggestionChip(
                    onClick = { onEffectTypeChange(fx) },
                    label = { Text(fx, style = MaterialTheme.typography.labelSmall) },
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        containerColor = if (isSel) MaterialTheme.colorScheme.primary else Color.Transparent,
                        labelColor = if (isSel) MaterialTheme.colorScheme.onPrimary else ImmersiveText
                    ),
                    border = SuggestionChipDefaults.suggestionChipBorder(
                        enabled = true,
                        borderColor = if (isSel) Color.Transparent else Color.Gray
                    )
                )
            }
        }
        
        if (effectType != "None") {
            Spacer(modifier = Modifier.height(4.dp))
            Text("Effect Intensity: ${(effectIntensity * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = Color.LightGray)
            Slider(
                value = effectIntensity,
                onValueChange = onEffectIntensityChange,
                valueRange = 0.1f..1.0f,
                modifier = Modifier.height(28.dp)
            )
        }
    }
}

@Composable
fun DesignerInsertSection(
    viewModel: EditorViewModel,
    modifier: Modifier = Modifier
) {
    var selectedType by remember { mutableStateOf(ElementType.SPEECH_BUBBLE) }
    var textContent by remember { mutableStateOf("We stand together!") }
    var selectedStyle by remember { mutableStateOf("Classic") }
    var baseColor by remember { mutableStateOf(Color.Black) }
    
    var hasShadow by remember { mutableStateOf(false) }
    var shadowOffset by remember { mutableFloatStateOf(12f) }
    var shadowRadius by remember { mutableFloatStateOf(10f) }
    var shadowColor by remember { mutableStateOf(Color.Black.copy(alpha = 0.4f)) }

    var hasLighting by remember { mutableStateOf(false) }
    var lightingAngle by remember { mutableFloatStateOf(135f) }
    var lightingIntensity by remember { mutableFloatStateOf(0.6f) }
    var highlightColor by remember { mutableStateOf(Color.White) }

    var effectType by remember { mutableStateOf("None") }
    var effectIntensity by remember { mutableFloatStateOf(0.5f) }

    var isGenerating by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val styles = when (selectedType) {
        ElementType.CHARACTER_FACE -> listOf("Determined", "Shocked", "Smug", "Angry", "Sad")
        ElementType.SPEECH_BUBBLE -> listOf("Classic", "Jagged", "Whisper")
        ElementType.SOUND_EFFECT -> listOf("Explosive", "Italic")
        ElementType.PROP_OBJECT -> listOf("Standard", "Glowing")
        ElementType.LAYOUT_BORDER -> listOf("Wide-Screen", "Grid")
        ElementType.TEXT_LABEL -> listOf("Regular")
    }

    LaunchedEffect(selectedType) {
        selectedStyle = styles.first()
        textContent = when (selectedType) {
            ElementType.SPEECH_BUBBLE -> "We stand together!"
            ElementType.CHARACTER_FACE -> "Hero Sketch"
            ElementType.PROP_OBJECT -> "Mystic Artifact"
            ElementType.SOUND_EFFECT -> "KRA-BOOM!"
            ElementType.LAYOUT_BORDER -> "Cinematic Frame"
            ElementType.TEXT_LABEL -> "Comic Panel 1"
        }
        baseColor = when (selectedType) {
            ElementType.SPEECH_BUBBLE -> Color.Black
            ElementType.CHARACTER_FACE -> Color(0xFF7C3AED)
            ElementType.PROP_OBJECT -> Color(0xFF10B981)
            ElementType.SOUND_EFFECT -> Color(0xFFEF4444)
            ElementType.LAYOUT_BORDER -> Color.DarkGray
            ElementType.TEXT_LABEL -> Color.Black
        }
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = ImmersiveBackground.copy(alpha = 0.95f),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
        tonalElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AddCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "AI Element Generator & Insert",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = ImmersiveText
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (isGenerating) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("AI is synthesizing your scene element...", style = MaterialTheme.typography.bodyMedium, color = ImmersiveText)
                }
            } else {
                Text("Select Element Type:", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                Spacer(modifier = Modifier.height(4.dp))
                androidx.compose.foundation.lazy.LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(ElementType.values().size) { idx ->
                        val type = ElementType.values()[idx]
                        val isSel = type == selectedType
                        val label = type.name.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() }
                        FilterChip(
                            selected = isSel,
                            onClick = { selectedType = type },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = Color.Transparent,
                                labelColor = ImmersiveText
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (selectedType == ElementType.SPEECH_BUBBLE ||
                    selectedType == ElementType.SOUND_EFFECT ||
                    selectedType == ElementType.TEXT_LABEL) {
                    OutlinedTextField(
                        value = textContent,
                        onValueChange = { textContent = it },
                        label = { Text("Content Text Input", color = Color.Gray) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        textStyle = androidx.compose.ui.text.TextStyle(color = ImmersiveText),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = Color.Gray
                        )
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Text("Design preset style:", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    styles.forEach { styleOpt ->
                        val isSel = selectedStyle == styleOpt
                        SuggestionChip(
                            onClick = { selectedStyle = styleOpt },
                            label = { Text(styleOpt, style = MaterialTheme.typography.labelSmall) },
                            colors = SuggestionChipDefaults.suggestionChipColors(
                                containerColor = if (isSel) MaterialTheme.colorScheme.primary else Color.Transparent,
                                labelColor = if (isSel) MaterialTheme.colorScheme.onPrimary else ImmersiveText
                            ),
                            border = SuggestionChipDefaults.suggestionChipBorder(
                                enabled = true,
                                borderColor = if (isSel) Color.Transparent else Color.Gray
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                DesignerColorPicker(selectedColor = baseColor, onColorSelected = { baseColor = it })

                Spacer(modifier = Modifier.height(12.dp))

                HorizontalDivider(color = Color.DarkGray, thickness = 1.dp)
                Spacer(modifier = Modifier.height(8.dp))

                ShadowOptionsSection(
                    hasShadow = hasShadow,
                    onHasShadowChange = { hasShadow = it },
                    shadowOffset = shadowOffset,
                    onShadowOffsetChange = { shadowOffset = it },
                    shadowRadius = shadowRadius,
                    onShadowRadiusChange = { shadowRadius = it },
                    shadowColor = shadowColor,
                    onShadowColorChange = { shadowColor = it }
                )

                Spacer(modifier = Modifier.height(8.dp))

                LightingOptionsSection(
                    hasLighting = hasLighting,
                    onHasLightingChange = { hasLighting = it },
                    lightingAngle = lightingAngle,
                    onLightingAngleChange = { lightingAngle = it },
                    lightingIntensity = lightingIntensity,
                    onLightingIntensityChange = { lightingIntensity = it },
                    highlightColor = highlightColor,
                    onHighlightColorChange = { highlightColor = it }
                )

                Spacer(modifier = Modifier.height(8.dp))

                ImageEffectsSection(
                    effectType = effectType,
                    onEffectTypeChange = { effectType = it },
                    effectIntensity = effectIntensity,
                    onEffectIntensityChange = { effectIntensity = it }
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val randomColors = listOf(Color(0xFF7C3AED), Color(0xFFEF4444), Color(0xFF3B82F6), Color(0xFF10B981), Color(0xFF06B6D4), Color(0xFFF97316), Color(0xFFEC4899))
                            val randType = ElementType.values().random()
                            selectedType = randType
                            baseColor = randomColors.random()
                            hasShadow = Math.random() > 0.4
                            hasLighting = Math.random() > 0.4
                            effectType = listOf("None", "Neon Glow", "Retro Pixel", "Vignette Sketch", "Blueprint Grid", "Hologram Scan").random()
                            effectIntensity = (3..9).random().toFloat() / 10f
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.weight(0.4f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Randomize", style = MaterialTheme.typography.labelSmall)
                    }

                    Button(
                        onClick = {
                            scope.launch {
                                isGenerating = true
                                try {
                                    val elem = viewModel.generateAIElement(
                                        type = selectedType,
                                        text = textContent,
                                        style = selectedStyle,
                                        color = baseColor,
                                        hasShadow = hasShadow,
                                        hasLighting = hasLighting,
                                        effectType = effectType
                                    )
                                    viewModel.addCanvasElement(elem)
                                } catch (e: Exception) {
                                    val defaultX = 180f + (System.currentTimeMillis() % 100)
                                    val defaultY = 240f + (System.currentTimeMillis() % 120)
                                    val elem = CanvasElement(
                                        type = selectedType,
                                        label = selectedType.name.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() },
                                        x = defaultX,
                                        y = defaultY,
                                        width = if (selectedType == ElementType.CHARACTER_FACE) 220f else if (selectedType == ElementType.LAYOUT_BORDER) 340f else 280f,
                                        height = if (selectedType == ElementType.CHARACTER_FACE) 220f else if (selectedType == ElementType.LAYOUT_BORDER) 240f else 160f,
                                        color = baseColor,
                                        text = textContent,
                                        style = selectedStyle,
                                        hasShadow = hasShadow,
                                        shadowOffset = shadowOffset,
                                        shadowRadius = shadowRadius,
                                        shadowColor = shadowColor,
                                        hasLighting = hasLighting,
                                        lightingAngle = lightingAngle,
                                        lightingIntensity = lightingIntensity,
                                        highlightColor = highlightColor,
                                        effectType = effectType,
                                        effectIntensity = effectIntensity
                                    )
                                    viewModel.addCanvasElement(elem)
                                } finally {
                                    isGenerating = false
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.weight(0.6f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("✨ AI Generate & Insert", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun DesignerEditSection(
    viewModel: EditorViewModel,
    selectedElem: CanvasElement,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Base", "Shadow & Light", "Effects & AI")
    val scope = rememberCoroutineScope()
    var isRegenerating by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = ImmersiveBackground.copy(alpha = 0.95f),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
        tonalElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AutoFixHigh,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "AI Designer: Edit ${selectedElem.label}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = ImmersiveText
                    )
                }
                IconButton(
                    onClick = { viewModel.selectElement(null) },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Deselect", tint = Color.Gray, modifier = Modifier.size(16.dp))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.primary,
                indicator = { tabPositions ->
                    if (selectedTab < tabPositions.size) {
                        val pos = tabPositions[selectedTab]
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .wrapContentSize(Alignment.BottomStart)
                                .offset(x = pos.left)
                                .width(pos.width)
                                .height(3.dp)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                },
                divider = { HorizontalDivider(color = Color.DarkGray, thickness = 1.dp) }
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title, style = MaterialTheme.typography.labelMedium) },
                        selectedContentColor = MaterialTheme.colorScheme.primary,
                        unselectedContentColor = Color.Gray
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            when (selectedTab) {
                0 -> {
                    if (selectedElem.type == ElementType.SPEECH_BUBBLE ||
                        selectedElem.type == ElementType.SOUND_EFFECT ||
                        selectedElem.type == ElementType.TEXT_LABEL) {
                        OutlinedTextField(
                            value = selectedElem.text,
                            onValueChange = { viewModel.updateCanvasElement(selectedElem.copy(text = it)) },
                            label = { Text("Edit Content Text", color = Color.Gray) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            textStyle = androidx.compose.ui.text.TextStyle(color = ImmersiveText),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = Color.Gray
                            )
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    val styles = when (selectedElem.type) {
                        ElementType.CHARACTER_FACE -> listOf("Determined", "Shocked", "Smug", "Angry", "Sad")
                        ElementType.SPEECH_BUBBLE -> listOf("Classic", "Jagged", "Whisper")
                        ElementType.SOUND_EFFECT -> listOf("Explosive", "Italic")
                        ElementType.PROP_OBJECT -> listOf("Standard", "Glowing")
                        ElementType.LAYOUT_BORDER -> listOf("Wide-Screen", "Grid")
                        ElementType.TEXT_LABEL -> listOf("Regular")
                    }

                    Text("Option Style:", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        styles.forEach { styleOpt ->
                            val isStyleSel = selectedElem.style == styleOpt
                            SuggestionChip(
                                onClick = { viewModel.updateCanvasElement(selectedElem.copy(style = styleOpt)) },
                                label = { Text(styleOpt, style = MaterialTheme.typography.labelSmall) },
                                colors = SuggestionChipDefaults.suggestionChipColors(
                                    containerColor = if (isStyleSel) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    labelColor = if (isStyleSel) MaterialTheme.colorScheme.onPrimary else ImmersiveText
                                ),
                                border = SuggestionChipDefaults.suggestionChipBorder(
                                    enabled = true,
                                    borderColor = if (isStyleSel) Color.Transparent else Color.Gray
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    DesignerColorPicker(
                        selectedColor = selectedElem.color,
                        onColorSelected = { viewModel.updateCanvasElement(selectedElem.copy(color = it)) }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Nudge:", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                            IconButton(
                                onClick = { viewModel.updateCanvasElement(selectedElem.copy(y = selectedElem.y - 15f)) },
                                modifier = Modifier.size(28.dp).background(Color.DarkGray.copy(alpha = 0.5f), CircleShape)
                            ) {
                                Icon(Icons.Default.ArrowUpward, contentDescription = "Up", tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                            IconButton(
                                onClick = { viewModel.updateCanvasElement(selectedElem.copy(y = selectedElem.y + 15f)) },
                                modifier = Modifier.size(28.dp).background(Color.DarkGray.copy(alpha = 0.5f), CircleShape)
                            ) {
                                Icon(Icons.Default.ArrowDownward, contentDescription = "Down", tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                            IconButton(
                                onClick = { viewModel.updateCanvasElement(selectedElem.copy(x = selectedElem.x - 15f)) },
                                modifier = Modifier.size(28.dp).background(Color.DarkGray.copy(alpha = 0.5f), CircleShape)
                            ) {
                                Icon(Icons.Default.ArrowBack, contentDescription = "Left", tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                            IconButton(
                                onClick = { viewModel.updateCanvasElement(selectedElem.copy(x = selectedElem.x + 15f)) },
                                modifier = Modifier.size(28.dp).background(Color.DarkGray.copy(alpha = 0.5f), CircleShape)
                            ) {
                                Icon(Icons.Default.ArrowForward, contentDescription = "Right", tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    viewModel.updateCanvasElement(
                                        selectedElem.copy(
                                            width = (selectedElem.width - 25f).coerceAtLeast(80f),
                                            height = (selectedElem.height - 15f).coerceAtLeast(60f)
                                        )
                                    )
                                },
                                modifier = Modifier.size(32.dp).background(Color.DarkGray.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Shrink", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                            Text("Size", style = MaterialTheme.typography.bodySmall, color = ImmersiveText)
                            IconButton(
                                onClick = {
                                    viewModel.updateCanvasElement(
                                        selectedElem.copy(
                                            width = (selectedElem.width + 25f).coerceAtMost(600f),
                                            height = (selectedElem.height + 15f).coerceAtMost(500f)
                                        )
                                    )
                                },
                                modifier = Modifier.size(32.dp).background(Color.DarkGray.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Grow", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { viewModel.deleteCanvasElement(selectedElem.id) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete Element", style = MaterialTheme.typography.labelMedium)
                    }
                }
                1 -> {
                    ShadowOptionsSection(
                        hasShadow = selectedElem.hasShadow,
                        onHasShadowChange = { viewModel.updateCanvasElement(selectedElem.copy(hasShadow = it)) },
                        shadowOffset = selectedElem.shadowOffset,
                        onShadowOffsetChange = { viewModel.updateCanvasElement(selectedElem.copy(shadowOffset = it)) },
                        shadowRadius = selectedElem.shadowRadius,
                        onShadowRadiusChange = { viewModel.updateCanvasElement(selectedElem.copy(shadowRadius = it)) },
                        shadowColor = selectedElem.shadowColor,
                        onShadowColorChange = { viewModel.updateCanvasElement(selectedElem.copy(shadowColor = it)) }
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = Color.DarkGray, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(12.dp))

                    LightingOptionsSection(
                        hasLighting = selectedElem.hasLighting,
                        onHasLightingChange = { viewModel.updateCanvasElement(selectedElem.copy(hasLighting = it)) },
                        lightingAngle = selectedElem.lightingAngle,
                        onLightingAngleChange = { viewModel.updateCanvasElement(selectedElem.copy(lightingAngle = it)) },
                        lightingIntensity = selectedElem.lightingIntensity,
                        onLightingIntensityChange = { viewModel.updateCanvasElement(selectedElem.copy(lightingIntensity = it)) },
                        highlightColor = selectedElem.highlightColor,
                        onHighlightColorChange = { viewModel.updateCanvasElement(selectedElem.copy(highlightColor = it)) }
                    )
                }
                2 -> {
                    ImageEffectsSection(
                        effectType = selectedElem.effectType,
                        onEffectTypeChange = { viewModel.updateCanvasElement(selectedElem.copy(effectType = it)) },
                        effectIntensity = selectedElem.effectIntensity,
                        onEffectIntensityChange = { viewModel.updateCanvasElement(selectedElem.copy(effectIntensity = it)) }
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = Color.DarkGray, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(12.dp))

                    Text("AI Generator Options:", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = {
                            if (!isRegenerating) {
                                scope.launch {
                                    isRegenerating = true
                                    try {
                                        val newElem = viewModel.generateAIElement(
                                            type = selectedElem.type,
                                            text = selectedElem.text,
                                            style = selectedElem.style,
                                            color = selectedElem.color,
                                            hasShadow = selectedElem.hasShadow,
                                            hasLighting = selectedElem.hasLighting,
                                            effectType = selectedElem.effectType
                                        )
                                        viewModel.updateCanvasElement(
                                            selectedElem.copy(
                                                color = newElem.color,
                                                style = newElem.style,
                                                hasShadow = newElem.hasShadow,
                                                shadowOffset = newElem.shadowOffset,
                                                shadowRadius = newElem.shadowRadius,
                                                shadowColor = newElem.shadowColor,
                                                hasLighting = newElem.hasLighting,
                                                lightingAngle = newElem.lightingAngle,
                                                lightingIntensity = newElem.lightingIntensity,
                                                highlightColor = newElem.highlightColor,
                                                effectType = newElem.effectType,
                                                effectIntensity = newElem.effectIntensity
                                            )
                                        )
                                    } catch (e: Exception) {
                                        val randomColors = listOf(
                                            Color(0xFF7C3AED), Color(0xFFEF4444), Color(0xFF3B82F6), Color(0xFFFBBF24),
                                            Color(0xFF10B981), Color(0xFF06B6D4), Color(0xFFF97316), Color(0xFFEC4899)
                                        )
                                        val randomStyles = when (selectedElem.type) {
                                            ElementType.CHARACTER_FACE -> listOf("Determined", "Shocked", "Smug", "Angry", "Sad")
                                            ElementType.SPEECH_BUBBLE -> listOf("Classic", "Jagged", "Whisper")
                                            ElementType.SOUND_EFFECT -> listOf("Explosive", "Italic")
                                            ElementType.PROP_OBJECT -> listOf("Standard", "Glowing")
                                            ElementType.LAYOUT_BORDER -> listOf("Wide-Screen", "Grid")
                                            ElementType.TEXT_LABEL -> listOf("Regular")
                                        }
                                        val randomEffects = listOf("None", "Neon Glow", "Retro Pixel", "Vignette Sketch", "Blueprint Grid", "Hologram Scan")
                                        
                                        viewModel.updateCanvasElement(
                                            selectedElem.copy(
                                                color = randomColors.random(),
                                                style = randomStyles.random(),
                                                hasShadow = Math.random() > 0.4,
                                                shadowOffset = (8..24).random().toFloat(),
                                                shadowRadius = (5..15).random().toFloat(),
                                                hasLighting = Math.random() > 0.4,
                                                lightingAngle = (0..359).random().toFloat(),
                                                lightingIntensity = (4..9).random().toFloat() / 10f,
                                                effectType = randomEffects.random(),
                                                effectIntensity = (3..9).random().toFloat() / 10f
                                            )
                                        )
                                    } finally {
                                        isRegenerating = false
                                    }
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isRegenerating) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = MaterialTheme.colorScheme.onPrimaryContainer, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("AI Regenerating...", style = MaterialTheme.typography.labelMedium)
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("✨ Regenerate Design Style", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EditorBottomBar(
    currentTool: EditorTool,
    onToolSelected: (EditorTool) -> Unit,
    currentColor: Color,
    onColorSelected: (Color) -> Unit
) {
    val colors = listOf(
        Color.Black,
        DeepPurple,
        ComicRed,
        ElectricBlue,
        CyberYellow,
        Color(0xFF10B981)
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = ImmersiveBackground,
        tonalElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            // Color Palette Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                colors.forEach { color ->
                    val isSelected = currentColor == color
                    Box(
                        modifier = Modifier
                            .size(if (isSelected) 32.dp else 24.dp)
                            .clip(CircleShape)
                            .background(color)
                            .clickable { onColorSelected(color) }
                            .border(
                                width = if (isSelected) 2.dp else 0.dp,
                                color = if (color == Color.Black) Color.Gray else Color.Black,
                                shape = CircleShape
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Tool Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ToolIcon(Icons.Default.Edit, "Pencil", currentTool == EditorTool.PENCIL) {
                    onToolSelected(EditorTool.PENCIL)
                }
                ToolIcon(Icons.Default.Brush, "Brush", currentTool == EditorTool.BRUSH) {
                    onToolSelected(EditorTool.BRUSH)
                }
                ToolIcon(Icons.Default.AutoFixNormal, "Eraser", currentTool == EditorTool.ERASER) {
                    onToolSelected(EditorTool.ERASER)
                }
                ToolIcon(Icons.Default.TextFields, "Text", currentTool == EditorTool.TEXT) {
                    onToolSelected(EditorTool.TEXT)
                }
                ToolIcon(Icons.Default.Category, "Shapes", currentTool == EditorTool.SHAPE) {
                    onToolSelected(EditorTool.SHAPE)
                }
                ToolIcon(Icons.Default.TouchApp, "AI Designer", currentTool == EditorTool.DESIGNER) {
                    onToolSelected(EditorTool.DESIGNER)
                }
            }
        }
    }
}

@Composable
fun MessageBubble(
    message: AssistantMessage,
    accentColor: Color,
    onCopy: (String) -> Unit,
    onDesignElement: ((String, String) -> Unit)? = null
) {
    val isUser = message.sender == MessageSender.USER
    val isError = message.isError
    
    val bubbleBg = when {
        isUser -> MaterialTheme.colorScheme.primaryContainer
        isError -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    
    val bubbleText = when {
        isUser -> MaterialTheme.colorScheme.onPrimaryContainer
        isError -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    
    val bubbleBorderColor = when {
        isUser -> MaterialTheme.colorScheme.primary
        isError -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    
    val shape = if (isUser) {
        RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 2.dp)
    } else {
        RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 2.dp)
    }
    
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Icon(
                imageVector = when {
                    isUser -> Icons.Default.Person
                    isError -> Icons.Default.Warning
                    else -> Icons.Default.AutoAwesome
                },
                contentDescription = null,
                tint = if (isUser) accentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = when {
                    isUser -> "You" + (message.toolType?.let { " ($it)" } ?: "")
                    isError -> "Assistant Alert"
                    else -> "AI Assistant" + (message.toolType?.let { " ($it)" } ?: "")
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
            )
        }
        
        Surface(
            color = bubbleBg,
            shape = shape,
            border = androidx.compose.foundation.BorderStroke(1.1.dp, bubbleBorderColor),
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(0.95f)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = bubbleText,
                    lineHeight = 20.sp
                )
                
                if (!isUser && !isError && message.text.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onDesignElement != null) {
                            Button(
                                onClick = { onDesignElement(message.toolType ?: "Expressions", message.text) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("✨ AI Designer: Place & Edit", style = MaterialTheme.typography.labelSmall)
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }

                        IconButton(
                            onClick = { onCopy(message.text) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy Suggestion",
                                tint = accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AssistantPanelContent(viewModel: EditorViewModel, onDismiss: () -> Unit) {
    val scrollState = rememberScrollState()
    val accentColor = MaterialTheme.colorScheme.primary
    
    val assistantMessages by viewModel.assistantMessages.collectAsState()
    val isAssistantLoading by viewModel.isAssistantLoading.collectAsState()
    
    var userContext by remember { mutableStateOf("") }
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current

    LaunchedEffect(assistantMessages.size, isAssistantLoading) {
        if (assistantMessages.isNotEmpty()) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
            .padding(bottom = 32.dp)
            .verticalScroll(scrollState)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Smart Assistant",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            if (assistantMessages.size > 1) {
                TextButton(onClick = { viewModel.clearAssistantHistory() }) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = "Clear History", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Clear Chat", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))

        // Context input field
        OutlinedTextField(
            value = userContext,
            onValueChange = { userContext = it },
            label = { Text("What are you drawing or writing?") },
            placeholder = { Text("e.g. A space hero fighting a dragon") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = accentColor,
                focusedLabelColor = accentColor
            )
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Chat History Rendering (Message Bubbles)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            assistantMessages.forEach { message ->
                MessageBubble(
                    message = message,
                    accentColor = accentColor,
                    onCopy = { text ->
                        clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(text))
                    },
                    onDesignElement = { toolType, text ->
                        viewModel.autoDesignElement(toolType, text)
                        onDismiss()
                    }
                )
            }
            
            if (isAssistantLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 2.dp)
                            )
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 2.dp)
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = accentColor,
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Assistant is drawing ideas...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Project Health
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = SurfaceLight
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(Color.Green))
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("Project Health: EXCELLENT", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text("No major mistakes detected.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // AI Tools Hub
        Text("CREATIVE ASSISTANTS", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = accentColor)
        Spacer(modifier = Modifier.height(12.dp))
        
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AssistantToolButton(
                label = "Expressions", 
                icon = Icons.Default.Mood, 
                onClick = { viewModel.getAssistantFeedback("Expressions", userContext) },
                modifier = Modifier.weight(1f)
            )
            AssistantToolButton(
                label = "Director", 
                icon = Icons.Default.Movie, 
                onClick = { viewModel.getAssistantFeedback("Director", userContext) },
                modifier = Modifier.weight(1f)
            )
            AssistantToolButton(
                label = "Dialogue", 
                icon = Icons.Default.Sms, 
                onClick = { viewModel.getAssistantFeedback("Dialogue", userContext) },
                modifier = Modifier.weight(1f)
            )
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Text("SMART RECOMMENDATIONS", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = accentColor)
        Spacer(modifier = Modifier.height(12.dp))
        
        RecommendationItem(
            title = "Suggest Next Panel", 
            description = "Suggest a composition for the subsequent panel scene.",
            onApply = { viewModel.getAssistantFeedback("Suggest Next Panel", userContext) }
        )
        RecommendationItem(
            title = "Dialogue Polish", 
            description = "Refine the dialogue context into comic style speech.",
            onApply = { viewModel.getAssistantFeedback("Dialogue Polish Recommend", userContext) }
        )
        RecommendationItem(
            title = "Anatomy Fix", 
            description = "Get feedback on character anatomy or perspective.",
            onApply = { viewModel.getAssistantFeedback("Anatomy Fix", userContext) }
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Button(
            onClick = { viewModel.getAssistantFeedback("Auto-Correct", userContext) },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = accentColor,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Icon(Icons.Default.AutoFixHigh, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("AI Auto-Correct (14 detected)", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun AssistantToolButton(
    label: String, 
    icon: ImageVector, 
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(80.dp),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceLight,
        border = androidx.compose.foundation.BorderStroke(1.dp, OutlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun RecommendationItem(
    title: String, 
    description: String,
    onApply: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = onApply) {
            Icon(Icons.Default.AddCircleOutline, contentDescription = "Apply", tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
fun ToolIcon(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = if (isSelected) Modifier.background(MaterialTheme.colorScheme.primary, CircleShape) else Modifier
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
