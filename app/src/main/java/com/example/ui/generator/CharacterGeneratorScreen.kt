package com.example.ui.generator

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.animation.animateContentSize
import com.example.ui.theme.ImmersiveText
import com.example.ui.theme.ImmersiveBackground

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CharacterGeneratorScreen(
    viewModel: GeneratorViewModel,
    onNavigateBack: () -> Unit = {},
    onProjectCreated: () -> Unit = {},
    showScaffold: Boolean = true
) {
    var characterPrompt by remember { mutableStateOf("") }
    val uiState by viewModel.uiState.collectAsState()
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current

    val mainContent = @Composable { padding: PaddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = "Describe your character",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = ImmersiveText
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            OutlinedTextField(
                value = characterPrompt,
                onValueChange = { characterPrompt = it },
                label = { Text("E.g. A space pirate with a mechanical arm and a red cape...") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                shape = RoundedCornerShape(20.dp)
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Button(
                onClick = { viewModel.generateBrainstorm("Character Profile", characterPrompt) },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                enabled = uiState !is GeneratorUiState.Loading
            ) {
                if (uiState is GeneratorUiState.Loading) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(24.dp))
                } else {
                    Icon(Icons.Default.PersonAdd, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Generate Profile")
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
                                val cleanTitle = if (characterPrompt.length > 25) characterPrompt.take(25) + "..." else characterPrompt
                                val finalTitle = if (cleanTitle.isNotBlank()) cleanTitle else "AI Character Profile"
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
                                text = "Forging a legend...",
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

    if (showScaffold) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("AI Character Generator", fontWeight = FontWeight.Bold) },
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
            mainContent(padding)
        }
    } else {
        mainContent(PaddingValues(0.dp))
    }
}
