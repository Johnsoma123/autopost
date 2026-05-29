package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ScheduledPost
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import com.example.ui.theme.Gray500
import com.example.data.SocialAccount
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val allPosts by viewModel.allPosts.collectAsStateWithLifecycle()
    val allAccounts by viewModel.allAccounts.collectAsStateWithLifecycle()
    
    val focusManager = LocalFocusManager.current

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SocialPilot",
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("app_title")
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF10B981)) // Green active dot
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "AI-Powered",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                },
                actions = {
                    // Seed helper floating button of mock analytics
                    IconButton(
                        onClick = { viewModel.forceSeedSampleData() },
                        modifier = Modifier.testTag("seed_analytics_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Inject Demo Analytics Data",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            NavigationBar(
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp
            ) {
                val tabs = listOf(
                    NavigationItem("Compose", Icons.Default.Edit, "compose_tab"),
                    NavigationItem("Queue", Icons.Default.List, "queue_tab"),
                    NavigationItem("Analytics", Icons.Default.Home, "analytics_tab"),
                    NavigationItem("Accounts", Icons.Default.AccountCircle, "accounts_tab")
                )
                
                tabs.forEach { item ->
                    val isSelected = currentTab == item.title
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { 
                            viewModel.selectTab(item.title)
                            focusManager.clearFocus()
                        },
                        icon = {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.title
                            )
                        },
                        label = {
                            Text(
                                text = item.title,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        modifier = Modifier.testTag(item.tag)
                    )
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .clickable { focusManager.clearFocus() }
        ) {
            when (currentTab) {
                "Compose" -> ComposeTab(viewModel, allAccounts)
                "Queue" -> QueueTab(viewModel, allPosts)
                "Analytics" -> AnalyticsTab(viewModel, allPosts)
                "Accounts" -> AccountsTab(viewModel, allAccounts)
            }
        }
    }
}

data class NavigationItem(
    val title: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val tag: String
)

// ==========================================
// 1. COMPOSE TAB (CO-CREATOR & AI PILOT)
// ==========================================
@Composable
fun ComposeTab(
    viewModel: MainViewModel,
    accounts: List<SocialAccount>,
    modifier: Modifier = Modifier
) {
    var contentText by remember { mutableStateOf("") }
    
    // Accounts toggles
    var twToggled by remember { mutableStateOf(true) }
    var liToggled by remember { mutableStateOf(true) }
    var igToggled by remember { mutableStateOf(false) }
    var fbToggled by remember { mutableStateOf(false) }
    
    // Quick schedule presets: 0 = 1 hour, 1 = 4 hours, 2 = Tomorrow morning, 3 = Custom day
    var selectedPresetIndex by remember { mutableStateOf(0) }
    var customDelayHours by remember { mutableStateOf(1) }
    
    val aiState by viewModel.aiGenState.collectAsStateWithLifecycle()
    val aiTopic by viewModel.aiTopic.collectAsStateWithLifecycle()
    val aiPlatform by viewModel.aiPlatform.collectAsStateWithLifecycle()
    val aiTone by viewModel.aiTone.collectAsStateWithLifecycle()
    val aiLength by viewModel.aiLength.collectAsStateWithLifecycle()
    
    var showAiAssistantDialog by remember { mutableStateOf(false) }
    
    val calculatedScheduledTime = remember(selectedPresetIndex, customDelayHours) {
        val cal = Calendar.getInstance()
        when (selectedPresetIndex) {
            0 -> cal.add(Calendar.HOUR_OF_DAY, 1)
            1 -> cal.add(Calendar.HOUR_OF_DAY, 4)
            2 -> {
                cal.add(Calendar.DAY_OF_YEAR, 1)
                cal.set(Calendar.HOUR_OF_DAY, 9)
                cal.set(Calendar.MINUTE, 0)
            }
            3 -> {
                cal.add(Calendar.DAY_OF_YEAR, 3)
                cal.set(Calendar.HOUR_OF_DAY, 12)
                cal.set(Calendar.MINUTE, 0)
            }
        }
        cal.timeInMillis
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        // AI Copilot promotional card
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                ),
                shape = RoundedCornerShape(16.dp),
                border = CardDefaults.outlinedCardBorder().copy(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary,
                            Color(0xFF14B8A6)
                        )
                    ),
                    width = 1.dp
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_sparkle_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "AI Copilot",
                            tint = Color(0xFFFBBF24),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Cap-Gen Copilot Active",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Out of content ideas? Ask our serverless Gemini model to optimize tags, formatting, and tones for Twitter, LinkedIn, and more.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                        lineHeight = 16.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { showAiAssistantDialog = true },
                        modifier = Modifier
                            .align(Alignment.End)
                            .testTag("open_ai_copilot_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open AI Assistant", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Composition workspace
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Draft Post Caption",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    OutlinedTextField(
                        value = contentText,
                        onValueChange = { contentText = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .testTag("post_content_input"),
                        placeholder = {
                            Text(
                                "What would you like to share on social networks?",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )
                    
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${contentText.length} chars",
                            fontSize = 11.sp,
                            color = if (contentText.length > 280) Color(0xFFF87171) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                        if (contentText.isNotEmpty()) {
                            Text(
                                text = "Clear",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clickable { contentText = "" }
                                    .testTag("clear_text_btn")
                            )
                        }
                    }
                }
            }
        }

        // Platforms list selection
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Target Social Channels",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        PlatformSelectionItem(
                            name = "Twitter/X",
                            toggled = twToggled,
                            onToggle = { twToggled = it },
                            activeColor = Color(0xFF0EA5E9),
                            modifier = Modifier.testTag("toggle_twitter_target")
                        )
                        PlatformSelectionItem(
                            name = "LinkedIn",
                            toggled = liToggled,
                            onToggle = { liToggled = it },
                            activeColor = Color(0xFF0284C7),
                            modifier = Modifier.testTag("toggle_linkedin_target")
                        )
                        PlatformSelectionItem(
                            name = "Instagram",
                            toggled = igToggled,
                            onToggle = { igToggled = it },
                            activeColor = Color(0xFFEC4899),
                            modifier = Modifier.testTag("toggle_instagram_target")
                        )
                        PlatformSelectionItem(
                            name = "Facebook",
                            toggled = fbToggled,
                            onToggle = { fbToggled = it },
                            activeColor = Color(0xFF3B82F6),
                            modifier = Modifier.testTag("toggle_facebook_target")
                        )
                    }
                }
            }
        }

        // Custom Scheduling Preset Card
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Customized Post Time",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Configure queue placement for this item:",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val presets = listOf("1 Hour", "4 Hours", "Tomorrow", "In 3 Days")
                        presets.forEachIndexed { idx, label ->
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (selectedPresetIndex == idx) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                    )
                                    .clickable { selectedPresetIndex = idx }
                                    .padding(vertical = 10.dp)
                                    .testTag("preset_$idx")
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selectedPresetIndex == idx) Color.White else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // Display calculated date in local timezone
                    val sdf = SimpleDateFormat("EEEE, MMM dd 'at' hh:mm a", Locale.getDefault())
                    val calendarString = sdf.format(Date(calculatedScheduledTime))
                    
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Home,
                            contentDescription = "Clock",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Publishing Target Time",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                            Text(
                                text = calendarString,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Save & Schedule Button
        item {
            Button(
                onClick = {
                    if (contentText.isBlank()) return@Button
                    viewModel.schedulePost(
                        content = contentText,
                        scheduledTime = calculatedScheduledTime,
                        twitter = twToggled,
                        linkedIn = liToggled,
                        instagram = igToggled,
                        facebook = fbToggled
                    ) {
                        contentText = ""
                        viewModel.selectTab("Queue")
                    }
                },
                enabled = contentText.isNotBlank() && (twToggled || liToggled || igToggled || fbToggled),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("schedule_post_btn"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Add to Automated Queue",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }
    }

    // ==========================================
    // GEMINI AI ASSISTANT DIALOG
    // ==========================================
    if (showAiAssistantDialog) {
        Dialog(onDismissRequest = { 
            viewModel.dismissAiDialog()
            showAiAssistantDialog = false 
        }) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp)
                    .testTag("ai_assistant_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "AI Optimizer",
                                tint = Color(0xFFFBBF24),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Gemini AI Copywriter",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = { 
                                viewModel.dismissAiDialog()
                                showAiAssistantDialog = false 
                            },
                            modifier = Modifier.testTag("close_ai_dialog_btn")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Text(
                        text = "1. Post Topic or Initial Thought",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = aiTopic,
                        onValueChange = { viewModel.updateAiTopic(it) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                            .testTag("ai_topic_field"),
                        placeholder = {
                            Text(
                                "e.g., Launching a social scheduling dashboard app called SocialPilot built with Jetpack Compose.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                            )
                        },
                        shape = RoundedCornerShape(10.dp)
                    )
                    
                    Spacer(modifier = Modifier.height(14.dp))
                    
                    // Style attributes
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Platform target
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Platform Target",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                    .padding(8.dp)
                            ) {
                                DropdownOptionsSelector(
                                    currentValue = aiPlatform,
                                    options = listOf("Twitter/X", "LinkedIn", "Instagram", "Facebook"),
                                    onSelected = { viewModel.updateAiPlatform(it) }
                                )
                            }
                        }
                        
                        // Copy style
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Copy Style",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                    .padding(8.dp)
                            ) {
                                DropdownOptionsSelector(
                                    currentValue = aiTone,
                                    options = listOf("Professional", "Casual", "Punchy Emojis", "Informative"),
                                    onSelected = { viewModel.updateAiTone(it) }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // State feedback of generation
                    when (val st = aiState) {
                        is MainViewModel.AiState.Generating -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(32.dp))
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Gemini is analyzing copy structures...",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        is MainViewModel.AiState.Success -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF0F172A))
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = "Generated Draft:",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF14B8A6)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = st.response,
                                    fontSize = 12.sp,
                                    color = Color(0xFFE2E8F0),
                                    maxLines = 6,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = {
                                        contentText = st.response
                                        viewModel.dismissAiDialog()
                                        showAiAssistantDialog = false
                                    },
                                    modifier = Modifier.align(Alignment.End).testTag("apply_ai_text_btn"),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF14B8A6))
                                ) {
                                    Text("Apply to Caption Workspace", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        is MainViewModel.AiState.Error -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.1f))
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = st.message,
                                    color = MaterialTheme.colorScheme.error,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        else -> { /* IDLE */ }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    
                    if (aiState !is MainViewModel.AiState.Generating) {
                        Button(
                            onClick = {
                                viewModel.generateAiCaption { text ->
                                    // Callback
                                }
                            },
                            enabled = aiTopic.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("trigger_ai_draft_btn"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Text("Generate Platform Caption", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DropdownOptionsSelector(
    currentValue: String,
    options: List<String>,
    onSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = true }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(currentValue, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
        }
        
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = { Text(opt, fontSize = 12.sp) },
                    onClick = {
                        onSelected(opt)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun PlatformSelectionItem(
    name: String,
    toggled: Boolean,
    onToggle: (Boolean) -> Unit,
    activeColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (toggled) activeColor.copy(alpha = 0.12f)
                else Color.Transparent
            )
            .clickable { onToggle(!toggled) }
            .padding(8.dp)
            .width(64.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(
                    if (toggled) activeColor
                    else Color(0xFF64748B).copy(alpha = 0.15f)
                )
        ) {
            Text(
                text = name.take(2).uppercase(),
                color = if (toggled) Color.White else Color(0xFF64748B),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = name.split("/").first(),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = if (toggled) activeColor else Color(0xFF64748B),
            maxLines = 1
        )
    }
}


// ==========================================
// 2. QUEUE TAB (AUTOMATED SCHEDULING QUEUE)
// ==========================================
@Composable
fun QueueTab(
    viewModel: MainViewModel,
    posts: List<ScheduledPost>,
    modifier: Modifier = Modifier
) {
    var selectedTabItem by remember { mutableStateOf(0) } // 0 = Planned / Pending, 1 = Published / Posted

    val pendingPosts = remember(posts) { posts.filter { it.status == "PENDING" } }
    val postedPosts = remember(posts) { posts.filter { it.status == "POSTED" }.sortedByDescending { it.actualPostedTimeMillis ?: 0L } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        
        // Tab Headers Selector
        TabRow(
            selectedTabIndex = selectedTabItem,
            containerColor = Color.Transparent,
            divider = {},
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTabItem]),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        ) {
            Tab(
                selected = selectedTabItem == 0,
                onClick = { selectedTabItem = 0 },
                modifier = Modifier.testTag("on_pending_tab")
            ) {
                Column(modifier = Modifier.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "Pending Queue",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = if (selectedTabItem == 0) MaterialTheme.colorScheme.primary else Color(0xFF64748B)
                    )
                    Text(
                        "${pendingPosts.size} scheduled",
                        fontSize = 10.sp,
                        color = if (selectedTabItem == 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f) else Color(0xFF94A3B8)
                    )
                }
            }
            
            Tab(
                selected = selectedTabItem == 1,
                onClick = { selectedTabItem = 1 },
                modifier = Modifier.testTag("on_posted_tab")
            ) {
                Column(modifier = Modifier.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "History Ledger",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = if (selectedTabItem == 1) MaterialTheme.colorScheme.primary else Color(0xFF64748B)
                    )
                    Text(
                        "${postedPosts.size} published",
                        fontSize = 10.sp,
                        color = if (selectedTabItem == 1) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f) else Color(0xFF94A3B8)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Display List
        val currentItems = if (selectedTabItem == 0) pendingPosts else postedPosts

        if (currentItems.isEmpty()) {
            EmptyQueueState(isHistory = selectedTabItem == 1) {
                viewModel.selectTab("Compose")
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(currentItems, key = { it.id }) { post ->
                    QueuePostCard(
                        post = post,
                        isHistory = selectedTabItem == 1,
                        onDelete = { viewModel.deletePost(post) },
                        onForcePublish = { viewModel.forcePublishNow(post) }
                    )
                }
            }
        }
    }
}

@Composable
fun QueuePostCard(
    post: ScheduledPost,
    isHistory: Boolean,
    onDelete: () -> Unit,
    onForcePublish: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("post_card_${post.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Channel Badges Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (post.postToTwitter) ChannelBadge(name = "X", color = Color(0xFF0EA5E9))
                    if (post.postToLinkedIn) ChannelBadge(name = "IN", color = Color(0xFF0284C7))
                    if (post.postToInstagram) ChannelBadge(name = "IG", color = Color(0xFFEC4899))
                    if (post.postToFacebook) ChannelBadge(name = "FB", color = Color(0xFF3B82F6))
                }
                
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(28.dp)
                        .testTag("delete_post_btn_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete from Queue",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Post text body
            Text(
                text = post.content,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Footer Info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Time
                val targetTime = if (isHistory) (post.actualPostedTimeMillis ?: post.scheduledTimeMillis) else post.scheduledTimeMillis
                val sdf = SimpleDateFormat("MMM d, yyyy 'at' hh:mm a", Locale.getDefault())
                val formattedTime = sdf.format(Date(targetTime))
                
                Column {
                    Text(
                        text = if (isHistory) "Published on" else "Scheduled for",
                        fontSize = 9.sp,
                        color = Color(0xFF64748B)
                    )
                    Text(
                        text = formattedTime,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                    )
                }

                if (!isHistory) {
                    // Force simulated posting button
                    TextButton(
                        onClick = onForcePublish,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.textButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                            contentColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .height(28.dp)
                            .testTag("force_publish_btn_${post.id}"),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Done, contentDescription = null, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Post Now", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    // Analytics preview row
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MiniStat(label = "👀", value = post.viewsCount)
                        MiniStat(label = "❤️", value = post.engagementsCount)
                        MiniStat(label = "🔗", value = post.clicksCount)
                    }
                }
            }
        }
    }
}

@Composable
fun ChannelBadge(name: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(color.copy(alpha = 0.15f))
            .padding(horizontal = 5.dp, vertical = 2.dp)
    ) {
        Text(
            text = name,
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            color = color
        )
    }
}

@Composable
fun MiniStat(label: String, value: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 10.sp)
        Spacer(modifier = Modifier.width(2.dp))
        Text(
            text = if (value >= 1000) String.format("%.1fk", value / 1000f) else value.toString(),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
        )
    }
}

@Composable
fun EmptyQueueState(
    isHistory: Boolean,
    onComposeClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
            ) {
                Icon(
                    imageVector = if (isHistory) Icons.Default.List else Icons.Default.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = if (isHistory) "No Publishing Records" else "Your Buffer is Empty",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isHistory) "Once your scheduled social posts reach their scheduled time, analytics and history logs will gather here."
                else "Automate your feeds! Schedule tailored posts with our AI caption assistant to begin scheduling.",
                fontSize = 12.sp,
                color = Color(0xFF64748B),
                lineHeight = 16.sp
            )
            if (!isHistory) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onComposeClick,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.testTag("empty_go_compose_btn")
                ) {
                    Text("Craft First Post", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}


// ==========================================
// 3. ANALYTICS PREVIEW TAB (DASHBOARD CHARTS)
// ==========================================
@Composable
fun AnalyticsTab(
    viewModel: MainViewModel,
    posts: List<ScheduledPost>,
    modifier: Modifier = Modifier
) {
    val postedPosts = remember(posts) { posts.filter { it.status == "POSTED" }.sortedBy { it.actualPostedTimeMillis ?: 0L } }

    val totalViews = remember(postedPosts) { postedPosts.sumOf { it.viewsCount } }
    val totalEngagements = remember(postedPosts) { postedPosts.sumOf { it.engagementsCount } }
    val totalClicks = remember(postedPosts) { postedPosts.sumOf { it.clicksCount } }
    
    val ctr = remember(totalViews, totalClicks) {
        if (totalViews > 0) (totalClicks.toFloat() / totalViews * 100f) else 0.0f
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp)
    ) {
        // Core Statistics Grid in Card rows
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Consolidated Brand Metrics",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        title = "Reach Views",
                        value = if (totalViews >= 1000) String.format("%.1fk", totalViews / 1000f) else totalViews.toString(),
                        subtitle = "total impressions",
                        emoji = "👀",
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        title = "Engagement",
                        value = if (totalEngagements >= 1000) String.format("%.1fk", totalEngagements / 1000f) else totalEngagements.toString(),
                        subtitle = "likes, shares, tags",
                        emoji = "❤️",
                        modifier = Modifier.weight(1f)
                    )
                }
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        title = "Target Clicks",
                        value = totalClicks.toString(),
                        subtitle = "URL redirects",
                        emoji = "🔗",
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        title = "Avg CTR Rate",
                        value = String.format(Locale.US, "%.1f%%", ctr),
                        subtitle = "views to clicks",
                        emoji = "🎯",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Custom drawn graphical trends chart card
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("analytics_chart_card")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Audience Traffic Timeline",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Publishing reach over time",
                                fontSize = 11.sp,
                                color = Color(0xFF64748B)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF10B981).copy(alpha = 0.15f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                "+18.4% WoW",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF10B981)
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    // The dynamic canvas drawing line chart
                    if (postedPosts.size < 2) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.05f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Accumulating history milestones...\n(Need 2+ published posts for continuous trend)",
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                color = Color(0xFF64748B)
                            )
                        }
                    } else {
                        LineChartDrawing(posts = postedPosts)
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }

        // Leaderboard posts list
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "High Performing Posts",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                
                if (postedPosts.isEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.padding(16.dp), contentAlignment = Alignment.Center) {
                            Text(
                                "Your posted publications ledger is currently empty. Head to Compose tab!",
                                fontSize = 11.sp,
                                color = Color(0xFF64748B)
                            )
                        }
                    }
                } else {
                    postedPosts.sortedByDescending { it.viewsCount }.take(3).forEach { p ->
                        LeaderboardItem(post = p)
                    }
                }
            }
        }
    }
}

@Composable
fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    emoji: String,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF64748B))
                Text(emoji, fontSize = 16.sp)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, fontSize = 10.sp, color = Color(0xFF94A3B8))
        }
    }
}

@Composable
fun LineChartDrawing(
    posts: List<ScheduledPost>,
    modifier: Modifier = Modifier
) {
    val scores = remember(posts) { posts.map { it.viewsCount.toFloat() } }
    val maxScore = remember(scores) { (scores.maxOrNull() ?: 100f).coerceAtLeast(10f) }
    
    val primaryColor = MaterialTheme.colorScheme.primary
    val tealColor = Color(0xFF14B8A6)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(150.dp)
            .padding(horizontal = 8.dp)
    ) {
        val width = size.width
        val height = size.height
        val sizeCount = scores.size
        
        // Draw standard background gridlines
        val gridYParts = 4
        for (i in 0..gridYParts) {
            val y = height * (i.toFloat() / gridYParts)
            drawLine(
                color = Gray500.copy(alpha = 0.12f),
                start = Offset(0f, y),
                end = Offset(width, y),
                strokeWidth = 1.dp.toPx()
            )
        }
        
        // Construct coordinates point lists
        val pts = mutableListOf<Offset>()
        for (i in 0 until sizeCount) {
            val ratioX = i.toFloat() / (sizeCount - 1).coerceAtLeast(1)
            val ratioY = scores[i] / maxScore
            val ptX = ratioX * width
            val ptY = height - (ratioY * height * 0.82f) - (height * 0.08f) // padding margins
            pts.add(Offset(ptX, ptY))
        }

        // Draw bezier curves or smooth straight lines path
        if (pts.size > 1) {
            val strokePath = Path()
            strokePath.moveTo(pts[0].x, pts[0].y)
            for (i in 1 until pts.size) {
                val pPrev = pts[i - 1]
                val pCurr = pts[i]
                val midX = (pPrev.x + pCurr.x) / 2
                strokePath.quadraticTo(pPrev.x, pPrev.y, midX, (pPrev.y + pCurr.y) / 2)
                strokePath.lineTo(pCurr.x, pCurr.y)
            }
            
            // Render path thread
            drawPath(
                path = strokePath,
                brush = Brush.horizontalGradient(colors = listOf(primaryColor, tealColor)),
                style = Stroke(width = 3.dp.toPx())
            )
            
            // Render vertical coordinate node handles
            pts.forEachIndexed { index, opt ->
                drawCircle(
                    color = primaryColor,
                    radius = 4.dp.toPx(),
                    center = opt
                )
                drawCircle(
                    color = Color.White,
                    radius = 2.dp.toPx(),
                    center = opt
                )
            }
        }
    }
}

@Composable
fun LeaderboardItem(post: ScheduledPost) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = post.content,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (post.postToTwitter) ChannelBadge(name = "X", color = Color(0xFF0EA5E9))
                    if (post.postToLinkedIn) ChannelBadge(name = "IN", color = Color(0xFF0284C7))
                    if (post.postToInstagram) ChannelBadge(name = "IG", color = Color(0xFFEC4899))
                    if (post.postToFacebook) ChannelBadge(name = "FB", color = Color(0xFF3B82F6))
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${post.viewsCount}",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "views",
                    fontSize = 9.sp,
                    color = Color(0xFF64748B)
                )
            }
        }
    }
}


// ==========================================
// 4. ACCOUNTS TAB (LINKED SOCIAL CHANNELS)
// ==========================================
@Composable
fun AccountsTab(
    viewModel: MainViewModel,
    accounts: List<SocialAccount>,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Connected Integrations",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Manage credentials and channels linked to SocialPilot's automation scheduler.",
                    fontSize = 11.sp,
                    color = Color(0xFF64748B)
                )
            }
        }

        items(accounts, key = { it.platformName }) { account ->
            SocialAccountCard(
                account = account,
                onToggleConnection = { viewModel.toggleAccountConnection(account) }
            )
        }
        
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
                ),
                shape = RoundedCornerShape(12.dp),
                border = CardDefaults.outlinedCardBorder().copy(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f),
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                        )
                    )
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Request Custom Enterprise API Channel",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Link custom Mastodon, BlueSky, or Slack groups.",
                            fontSize = 10.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SocialAccountCard(
    account: SocialAccount,
    onToggleConnection: () -> Unit
) {
    val platformColor = remember(account.platformName) {
        when (account.platformName) {
            "Twitter/X" -> Color(0xFF0EA5E9)
            "LinkedIn" -> Color(0xFF0284C7)
            "Instagram" -> Color(0xFFEC4899)
            "Facebook" -> Color(0xFF3B82F6)
            else -> Color(0xFF64748B)
        }
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("account_card_${account.platformName}")
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Circular Platform Avatar
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(platformColor)
                ) {
                    Text(
                        text = account.platformName.take(2).uppercase(),
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        fontSize = 16.sp
                    )
                }
                
                Spacer(modifier = Modifier.width(12.dp))
                
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = account.displayName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    if (account.isConnected) Color(0xFF10B981).copy(alpha = 0.15f)
                                    else Color(0xFF64748B).copy(alpha = 0.15f)
                                )
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (account.isConnected) "Linked" else "Offline",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (account.isConnected) Color(0xFF10B981) else Color(0xFF64748B)
                            )
                        }
                    }
                    Text(
                        text = "@${account.username}",
                        fontSize = 11.sp,
                        color = Color(0xFF64748B)
                    )
                    if (account.isConnected) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${account.followersCount} automatic audience pool",
                            fontSize = 10.sp,
                            color = platformColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            
            Button(
                onClick = onToggleConnection,
                modifier = Modifier.testTag("connect_btn_${account.platformName}"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (account.isConnected) MaterialTheme.colorScheme.error.copy(alpha = 0.1f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                    contentColor = if (account.isConnected) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (account.isConnected) "Disconnect" else "Simulate Link",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
