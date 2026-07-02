package com.example

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    isDarkTheme: Boolean,
    onThemeToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalComicColors.current
    var versionTapCount by remember { mutableStateOf(0) }
    var isDevModeEnabled by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = colors.background
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item { HeaderProfileSection() }
            
            item { ProUpgradeBanner() }

            item { ApiStatusDashboard() }

            item { GenerationQualitySettings() }

            item { WorkflowPreferences() }

            item { AppearanceSettings(isDarkTheme, onThemeToggle) }

            item { StorageAndDataSection() }

            item { NotificationSettings() }

            item {
                AboutAndCreditsSection(
                    onVersionClick = {
                        versionTapCount++
                        if (versionTapCount >= 7) {
                            isDevModeEnabled = true
                        }
                    }
                )
            }

            if (isDevModeEnabled) {
                item { DeveloperOptionsSection() }
            }
            
            item {
                Spacer(modifier = Modifier.height(32.dp))
                MadeWithLoveAnimation()
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
fun HeaderProfileSection() {
    val colors = LocalComicColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(colors.primary.copy(alpha = 0.1f), colors.background)
                )
            )
            .statusBarsPadding()
            .padding(24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(colors.primary),
                contentAlignment = Alignment.Center
            ) {
                Text("A", style = ComicTypography.ComicFont.copy(fontSize = 40.sp, color = Color.White))
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Alex Creator", style = ComicTypography.ComicFont.copy(fontSize = 24.sp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = Color(0xFFFFD700).copy(alpha = 0.2f),
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, Color(0xFFFFD700).copy(alpha = 0.5f))
                    ) {
                        Text(
                            "Pro Plan ⭐",
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFB8860B),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text("Member since Dec 2024", style = MaterialTheme.typography.bodySmall, color = colors.panelBorder.copy(alpha = 0.6f))
            }
            IconButton(onClick = {}) {
                Icon(Icons.Default.Edit, contentDescription = "Edit Profile", tint = colors.primary)
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            ProfileStat("12", "Comics")
            ProfileStat("156", "Panels")
            ProfileStat("892", "Dialogues")
        }
    }
}

@Composable
fun ProfileStat(value: String, label: String) {
    val colors = LocalComicColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = ComicTypography.ComicFont.copy(fontSize = 20.sp, color = colors.primary))
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.panelBorder.copy(alpha = 0.6f))
    }
}

@Composable
fun ProUpgradeBanner() {
    val colors = LocalComicColors.current
    // User is already pro in mock, but let's show it as a "Manage Pro" or something similar if needed, 
    // but the prompt says "(If user on free plan)". Since I added a "Pro" badge in header, 
    // I'll skip this or make it a "Pro Benefits" card.
}

@Composable
fun ApiStatusDashboard() {
    val colors = LocalComicColors.current
    SettingsCard(title = "🔑 AI Services") {
        ApiServiceCard(
            name = "OpenAI GPT-4",
            status = "Connected",
            statusColor = Color(0xFF4CAF50),
            key = "sk-••••••••••1234",
            usage = "1,247 / 10,000 tokens",
            usageProgress = 0.12f
        )
        Spacer(modifier = Modifier.height(12.dp))
        ApiServiceCard(
            name = "Stability AI",
            status = "Connected",
            statusColor = Color(0xFF4CAF50),
            key = "st-••••••••••5678",
            usage = "423 / 1,000 images",
            usageProgress = 0.42f
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = {},
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.surfaceVariant,
                contentColor = colors.primary
            )
        ) {
            Icon(Icons.Default.Cable, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Test All Connections")
        }
        TextButton(onClick = {}, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.ContentPaste, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Paste API Key from Clipboard")
        }
    }
}

@Composable
fun ApiServiceCard(
    name: String,
    status: String,
    statusColor: Color,
    key: String,
    usage: String,
    usageProgress: Float
) {
    val colors = LocalComicColors.current
    Surface(
        color = colors.background,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, colors.panelBorder.copy(alpha = 0.1f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(24.dp).background(colors.primary.copy(alpha = 0.1f), CircleShape))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(name, fontWeight = FontWeight.Bold)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(8.dp).background(statusColor, CircleShape))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(status, style = MaterialTheme.typography.labelSmall, color = statusColor)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(key, style = MaterialTheme.typography.bodySmall, color = colors.panelBorder.copy(alpha = 0.5f))
                TextButton(onClick = {}, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                    Text("Edit", style = MaterialTheme.typography.labelSmall)
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { usageProgress },
                modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                color = if (usageProgress > 0.8f) Color.Red else if (usageProgress > 0.5f) Color.Yellow else Color.Green,
                trackColor = colors.panelBorder.copy(alpha = 0.1f)
            )
            Text(usage, style = MaterialTheme.typography.labelSmall, color = colors.panelBorder.copy(alpha = 0.4f), modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
fun GenerationQualitySettings() {
    val colors = LocalComicColors.current
    var selectedQuality by remember { mutableStateOf("High") }
    
    SettingsCard(title = "🎨 Generation Quality") {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QualityOptionCard("Draft", "Fast", "2-5s", "512px", "⚡", selectedQuality == "Draft") { selectedQuality = "Draft" }
            QualityOptionCard("Standard", "Balanced", "5-10s", "768px", "⚡⚡", selectedQuality == "Standard") { selectedQuality = "Standard" }
            QualityOptionCard("High", "Quality", "10-20s", "1024px", "⚡⚡⚡", selectedQuality == "High") { selectedQuality = "High" }
            QualityOptionCard("Ultra", "Maximum", "20-40s", "2048px", "🔒", false, isPro = true) { }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Text("AI Model", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(8.dp)).background(colors.surfaceVariant.copy(alpha = 0.5f)).padding(4.dp)
        ) {
            val models = listOf("GPT-3.5", "GPT-4", "GPT-4 Turbo")
            models.forEach { model ->
                Box(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(6.dp)).background(if (model == "GPT-4") colors.primary else Color.Transparent).clickable {}.padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(model, color = if (model == "GPT-4") Color.White else colors.panelBorder.copy(alpha = 0.6f), style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        SettingDropdownRow("Image Style Engine", "SDXL")
        SettingToggleRow("Consistency Mode", true) { }
    }
}

@Composable
fun RowScope.QualityOptionCard(
    title: String,
    desc: String,
    time: String,
    res: String,
    icon: String,
    isSelected: Boolean,
    isPro: Boolean = false,
    onClick: () -> Unit
) {
    val colors = LocalComicColors.current
    Surface(
        modifier = Modifier.weight(1f).aspectRatio(0.7f).clickable { if (!isPro) onClick() },
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) colors.primary.copy(alpha = 0.1f) else colors.background,
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) colors.primary else colors.panelBorder.copy(alpha = 0.1f))
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (isSelected) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = colors.primary, modifier = Modifier.size(16.dp).align(Alignment.End))
            } else if (isPro) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = colors.panelBorder.copy(alpha = 0.3f), modifier = Modifier.size(16.dp).align(Alignment.End))
            } else {
                Spacer(modifier = Modifier.height(16.dp))
            }
            
            Text(icon, fontSize = 20.sp)
            Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(desc, style = MaterialTheme.typography.labelSmall, color = colors.panelBorder.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(4.dp))
            Text(time, style = MaterialTheme.typography.labelSmall, color = colors.primary, fontSize = 9.sp)
            Text(res, style = MaterialTheme.typography.labelSmall, color = colors.panelBorder.copy(alpha = 0.4f), fontSize = 9.sp)
        }
    }
}

@Composable
fun WorkflowPreferences() {
    val colors = LocalComicColors.current
    SettingsCard(title = "⚙️ Workflow") {
        SettingStepperRow("Default Pages", 4)
        SettingStepperRow("Default Panels/Page", 6)
        SettingToggleRow("Auto-save", true) { }
        
        Spacer(modifier = Modifier.height(16.dp))
        Text("Human Review Mode", style = MaterialTheme.typography.labelLarge)
        LazyRow(modifier = Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val modes = listOf("Every Step", "Key Steps", "End Only", "None")
            items(modes) { mode ->
                FilterChip(selected = mode == "Key Steps", onClick = {}, label = { Text(mode) })
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        Text("Auto-Continue timeout: 30s", style = MaterialTheme.typography.labelLarge)
        Slider(value = 0.5f, onValueChange = {}, colors = SliderDefaults.colors(thumbColor = colors.primary, activeTrackColor = colors.primary))
        Text("If no action in 30 seconds, auto-approve and continue", style = MaterialTheme.typography.bodySmall, color = colors.panelBorder.copy(alpha = 0.5f))
        
        Spacer(modifier = Modifier.height(16.dp))
        SettingDropdownRow("Generation Language", "English")
        SettingDropdownRow("Default Genre", "Manga")
        SettingDropdownRow("Default Style", "Ink Wash")
    }
}

@Composable
fun AppearanceSettings(isDarkTheme: Boolean, onThemeToggle: () -> Unit) {
    val colors = LocalComicColors.current
    SettingsCard(title = "🌈 Appearance") {
        Text("Theme", style = MaterialTheme.typography.labelLarge)
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ThemeOptionCard("Light", Icons.Default.LightMode, !isDarkTheme) { if (isDarkTheme) onThemeToggle() }
            ThemeOptionCard("Dark", Icons.Default.DarkMode, isDarkTheme) { if (!isDarkTheme) onThemeToggle() }
            ThemeOptionCard("System", Icons.Default.PhoneAndroid, false) { }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        Text("Accent Color", style = MaterialTheme.typography.labelLarge)
        Text("Your comic's theme color", style = MaterialTheme.typography.bodySmall, color = colors.panelBorder.copy(alpha = 0.5f))
        LazyRow(modifier = Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val accentColors = listOf(Color(0xFFFF5722), Color(0xFF2196F3), Color(0xFF4CAF50), Color(0xFF9C27B0), Color(0xFFFFEB3B), Color(0xFFE91E63), Color(0xFF00BCD4), Color(0xFF795548))
            items(accentColors) { color ->
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(if (color == colors.primary) 3.dp else 0.dp, colors.background, CircleShape)
                        .clickable {}
                )
            }
            item {
                Box(
                    modifier = Modifier.size(32.dp).clip(CircleShape).background(colors.surfaceVariant).clickable {},
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Palette, contentDescription = null, size = 16.dp, tint = colors.panelBorder.copy(alpha = 0.5f))
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        Text("Typography", style = MaterialTheme.typography.labelLarge)
        SettingToggleRow("Comic Style Font", true) { }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Text Size", style = MaterialTheme.typography.bodyLarge)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(colors.surfaceVariant.copy(alpha = 0.5f)).padding(4.dp)) {
                Text("A-", modifier = Modifier.padding(horizontal = 12.dp).clickable {})
                Text("A", modifier = Modifier.padding(horizontal = 12.dp).clip(RoundedCornerShape(4.dp)).background(colors.primary).padding(horizontal = 8.dp), color = Color.White)
                Text("A+", modifier = Modifier.padding(horizontal = 12.dp).clickable {})
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        Text("Panel Display", style = MaterialTheme.typography.labelLarge)
        SettingSliderRow("Default Panel Border", "2dp", 0.4f)
        SettingSliderRow("Panel Corner Radius", "8dp", 0.7f)
        SettingToggleRow("Show Panel Numbers", true) { }
    }
}

@Composable
fun RowScope.ThemeOptionCard(label: String, icon: ImageVector, isSelected: Boolean, onClick: () -> Unit) {
    val colors = LocalComicColors.current
    Surface(
        modifier = Modifier.weight(1f).height(60.dp).clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) colors.primary.copy(alpha = 0.1f) else colors.surfaceVariant.copy(alpha = 0.3f),
        border = BorderStroke(if (isSelected) 2.dp else 0.dp, colors.primary)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(icon, contentDescription = null, tint = if (isSelected) colors.primary else colors.panelBorder.copy(alpha = 0.4f))
            Text(label, style = MaterialTheme.typography.labelSmall, color = if (isSelected) colors.primary else colors.panelBorder.copy(alpha = 0.6f))
        }
    }
}

@Composable
fun StorageAndDataSection() {
    val colors = LocalComicColors.current
    SettingsCard(title = "💾 Storage") {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(100.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 20.dp.toPx()
                    drawArc(Color.LightGray.copy(alpha = 0.2f), 0f, 360f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
                    drawArc(colors.primary, -90f, 210f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                    drawArc(Color.Red, 120f, 60f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                    drawArc(Color.Green, 180f, 30f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("57", style = ComicTypography.ComicFont.copy(fontSize = 18.sp))
                    Text("MB", style = MaterialTheme.typography.labelSmall)
                }
            }
            Spacer(modifier = Modifier.width(24.dp))
            Column {
                StorageItem("Comics", "32MB", colors.primary)
                StorageItem("Art Cache", "18MB", Color.Red)
                StorageItem("Templates", "5MB", Color.Green)
                StorageItem("Other", "2MB", Color.Gray)
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        SettingActionRow("Clear Art Cache", Icons.Default.DeleteSweep)
        SettingActionRow("Compress All Comics", Icons.Default.Compress)
        SettingActionRow("Export All Comics (ZIP)", Icons.Default.FileDownload)
        SettingActionRow("Import Comics", Icons.Default.FileUpload)
        SettingActionRow("Backup to Google Drive", Icons.Default.CloudUpload)
        SettingActionRow("Delete All Data", Icons.Default.DeleteForever, color = Color.Red)
    }
}

@Composable
fun StorageItem(label: String, size: String, color: Color) {
    val colors = LocalComicColors.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(modifier = Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
        Text(size, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun NotificationSettings() {
    SettingsCard(title = "🔔 Notifications") {
        SettingToggleRow("Generation Complete", true) { }
        SettingToggleRow("Daily Creative Reminder", true) { }
        SettingToggleRow("New Tips & Tricks", true) { }
        SettingToggleRow("App Updates", true) { }
        SettingToggleRow("Weekly Creator Stats", false) { }
    }
}

@Composable
fun AboutAndCreditsSection(onVersionClick: () -> Unit) {
    val colors = LocalComicColors.current
    SettingsCard(title = "ℹ️ About") {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { onVersionClick() }.padding(vertical = 8.dp)) {
            Text("AI Comic Creator Pro", style = ComicTypography.ComicFont.copy(fontSize = 18.sp, color = colors.primary))
            Spacer(modifier = Modifier.width(8.dp))
            Text("v2.0.0 🎨", style = MaterialTheme.typography.bodyMedium)
        }
        Text("Build 2024.12.15", style = MaterialTheme.typography.labelSmall, color = colors.panelBorder.copy(alpha = 0.4f))
        
        Spacer(modifier = Modifier.height(16.dp))
        
        SettingLinkRow("Rate on Play Store", Icons.Default.Star)
        SettingLinkRow("Join Community Discord", Icons.Default.Chat)
        SettingLinkRow("Report a Bug", Icons.Default.BugReport)
        SettingLinkRow("Help & Documentation", Icons.Default.MenuBook)
        SettingLinkRow("Privacy Policy", Icons.Default.Security)
        SettingLinkRow("Terms of Service", Icons.Default.Description)
        SettingLinkRow("Open Source Credits", Icons.Default.History)
    }
}

@Composable
fun DeveloperOptionsSection() {
    val colors = LocalComicColors.current
    SettingsCard(title = "🛠️ Developer Options", containerColor = Color.Red.copy(alpha = 0.05f)) {
        SettingActionRow("Clear All Preferences", Icons.Default.Refresh)
        SettingToggleRow("Simulate API Responses", false) { }
        SettingActionRow("Reset Onboarding", Icons.Default.RestartAlt)
        SettingToggleRow("Show Recomposition Highlights", false) { }
    }
}

@Composable
fun MadeWithLoveAnimation() {
    val colors = LocalComicColors.current
    val infiniteTransition = rememberInfiniteTransition()
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(10000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .drawBehind {
                    rotate(rotation) {
                        drawCircle(
                            Brush.sweepGradient(listOf(colors.primary, colors.secondary, colors.primary)),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(4.dp.toPx())
                        )
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = colors.primary)
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text("Made with ❤️ and ✨ AI", style = ComicTypography.ComicFont.copy(fontSize = 14.sp, color = colors.panelBorder.copy(alpha = 0.6f)))
    }
}

@Composable
fun SettingsCard(title: String, containerColor: Color = Color.Unspecified, content: @Composable ColumnScope.() -> Unit) {
    val colors = LocalComicColors.current
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(title.uppercase(), style = ComicTypography.ComicFont.copy(fontSize = 14.sp, color = colors.primary), modifier = Modifier.padding(start = 8.dp, bottom = 8.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = if (containerColor != Color.Unspecified) containerColor else colors.surfaceVariant.copy(alpha = 0.3f),
            border = BorderStroke(1.dp, colors.panelBorder.copy(alpha = 0.05f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                content()
            }
        }
    }
}

@Composable
fun SettingToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val colors = LocalComicColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onCheckedChange, colors = SwitchDefaults.colors(checkedThumbColor = colors.primary, checkedTrackColor = colors.primary.copy(alpha = 0.5f)))
    }
}

@Composable
fun SettingStepperRow(label: String, value: Int) {
    val colors = LocalComicColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {}) { Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(20.dp)) }
            Text(value.toString(), style = ComicTypography.ComicFont.copy(fontSize = 18.sp), modifier = Modifier.padding(horizontal = 8.dp))
            IconButton(onClick = {}) { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp)) }
        }
    }
}

@Composable
fun SettingDropdownRow(label: String, value: String) {
    val colors = LocalComicColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).clickable {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(value, style = MaterialTheme.typography.bodyMedium, color = colors.primary)
            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
        }
    }
}

@Composable
fun SettingSliderRow(label: String, valueText: String, progress: Float) {
    val colors = LocalComicColors.current
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Text(valueText, style = MaterialTheme.typography.labelSmall, color = colors.primary)
        }
        Slider(value = progress, onValueChange = {}, colors = SliderDefaults.colors(thumbColor = colors.primary, activeTrackColor = colors.primary))
    }
}

@Composable
fun SettingActionRow(label: String, icon: ImageVector, color: Color = Color.Unspecified) {
    val colors = LocalComicColors.current
    Row(
        modifier = Modifier.fillMaxWidth().clickable {}.padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = if (color != Color.Unspecified) color else colors.panelBorder.copy(alpha = 0.5f), modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = if (color != Color.Unspecified) color else MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun SettingLinkRow(label: String, icon: ImageVector) {
    val colors = LocalComicColors.current
    Row(
        modifier = Modifier.fillMaxWidth().clickable {}.padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = colors.panelBorder.copy(alpha = 0.3f), modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium)
        }
        Icon(Icons.Default.OpenInNew, contentDescription = null, tint = colors.panelBorder.copy(alpha = 0.2f), modifier = Modifier.size(14.dp))
    }
}

private fun Modifier.drawRotate(rotation: Float) = this.drawBehind {
    rotate(rotation) {
        // Handled via DrawScope.rotate
    }
}

@Composable
fun Icon(imageVector: ImageVector, contentDescription: String?, size: androidx.compose.ui.unit.Dp, tint: Color) {
    Icon(imageVector, contentDescription, Modifier.size(size), tint)
}
