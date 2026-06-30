package com.example.ui.generator

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.animation.animateContentSize
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.AIProjectRepository
import com.example.ui.theme.DeepPurple
import com.example.ui.theme.ImmersiveBackground
import com.example.ui.theme.LightPurple
import com.example.ui.theme.SurfaceLight
import com.example.ui.theme.ImmersiveText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.example.data.repository.ComicRepository
import com.example.domain.model.Comic

class GeneratorViewModel(
    private val repository: AIProjectRepository,
    private val comicRepository: ComicRepository? = null
) : ViewModel() {
    private val _uiState = MutableStateFlow<GeneratorUiState>(GeneratorUiState.Idle)
    val uiState = _uiState.asStateFlow()

    fun generateStory(prompt: String) = generateBrainstorm("Story Idea", prompt)

    fun generateBrainstorm(type: String, prompt: String) {
        if (prompt.isBlank()) return
        
        viewModelScope.launch {
            _uiState.value = GeneratorUiState.Loading
            val result = repository.generateBrainstorm(type, prompt)
            _uiState.value = GeneratorUiState.Success(result)
        }
    }

    fun startProject(title: String, description: String, onComplete: () -> Unit) {
        viewModelScope.launch {
            comicRepository?.saveComic(
                Comic(
                    id = java.util.UUID.randomUUID().toString(),
                    title = title,
                    description = description,
                    lastModified = System.currentTimeMillis()
                )
            )
            onComplete()
        }
    }
}

sealed interface GeneratorUiState {
    data object Idle : GeneratorUiState
    data object Loading : GeneratorUiState
    data class Success(val idea: String) : GeneratorUiState
    data class Error(val message: String) : GeneratorUiState
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryGeneratorScreen(
    viewModel: GeneratorViewModel,
    onNavigateBack: () -> Unit,
    onProjectCreated: () -> Unit = {}
) {
    var selectedTab by remember { mutableStateOf(0) }
    var prompt by remember { mutableStateOf("") }
    val uiState by viewModel.uiState.collectAsState()
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("AI Lab Studio", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ImmersiveBackground,
                    titleContentColor = ImmersiveText
                )
            )
        },
        containerColor = ImmersiveBackground
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = ImmersiveBackground,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Story Creator", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) },
                    icon = { Icon(Icons.Default.AutoAwesome, contentDescription = "Story") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Character Forger", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) },
                    icon = { Icon(Icons.Default.Person, contentDescription = "Character") }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Element Designer", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) },
                    icon = { Icon(Icons.Default.GridOn, contentDescription = "Elements") }
                )
            }

            Box(modifier = Modifier.weight(1f)) {
                when (selectedTab) {
                    0 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            Text(
                                text = "What's your story about?",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = ImmersiveText
                            )
                            Text(
                                text = "Describe your vision, and AI will build the foundation.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            
                            Spacer(modifier = Modifier.height(24.dp))
                            
                            OutlinedTextField(
                                value = prompt,
                                onValueChange = { prompt = it },
                                label = { Text("Describe characters, setting, or genre...") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 3,
                                shape = RoundedCornerShape(16.dp)
                            )
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            Button(
                                onClick = { viewModel.generateStory(prompt) },
                                modifier = Modifier.fillMaxWidth().height(56.dp),
                                shape = RoundedCornerShape(20.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                enabled = uiState !is GeneratorUiState.Loading
                            ) {
                                if (uiState is GeneratorUiState.Loading) {
                                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                                } else {
                                    Icon(androidx.compose.material.icons.Icons.Default.AutoAwesome, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Generate Idea")
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(32.dp))
                            
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateContentSize()
                            ) {
                                when (uiState) {
                                    is GeneratorUiState.Success -> {
                                        val idea = (uiState as GeneratorUiState.Success).idea
                                        ResultCard(
                                            idea = idea,
                                            onCopy = {
                                                clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(idea))
                                            },
                                            onStartProject = {
                                                val cleanTitle = if (prompt.length > 25) prompt.take(25) + "..." else prompt
                                                val finalTitle = if (cleanTitle.isNotBlank()) cleanTitle else "AI Story Idea"
                                                viewModel.startProject(finalTitle, idea, onProjectCreated)
                                            }
                                        )
                                    }
                                    is GeneratorUiState.Loading -> {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                            Spacer(modifier = Modifier.height(16.dp))
                                            Text(
                                                text = "Architecting your universe...",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    else -> {}
                                }
                            }
                        }
                    }
                    1 -> {
                        CharacterGeneratorScreen(
                            viewModel = viewModel,
                            onProjectCreated = onProjectCreated,
                            showScaffold = false
                        )
                    }
                    2 -> {
                        ElementsGeneratorScreen(
                            viewModel = viewModel,
                            onProjectCreated = onProjectCreated,
                            showScaffold = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ResultCard(
    idea: String,
    onCopy: () -> Unit,
    onStartProject: () -> Unit
) {
    val accentColor = MaterialTheme.colorScheme.primary
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = SurfaceLight,
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Text(
                text = "AI Generated Concept",
                style = MaterialTheme.typography.labelLarge,
                color = accentColor
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = idea,
                style = MaterialTheme.typography.bodyLarge,
                color = ImmersiveText
            )
            Spacer(modifier = Modifier.height(24.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onCopy) {
                    Text("Copy to Clipboard")
                }
                Button(onClick = onStartProject) {
                    Text("Start Project")
                }
            }
        }
    }
}
