package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.db.ChatBubble
import com.example.data.db.GitFile
import com.example.ui.components.*
import com.example.ui.viewmodel.WorkstationViewModel
import kotlinx.coroutines.launch

@Composable
fun WorkstationDashboard(
    modifier: Modifier = Modifier,
    viewModel: WorkstationViewModel = viewModel()
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(TerminalBg) // Modern Bento Light BG
    ) {
        val isWideScreen = maxWidth > 600.dp

        if (isWideScreen) {
            // Adaptive Grid - Row partition for expanded landscape devices
            Row(modifier = Modifier.fillMaxSize()) {
                // Sidebar Navigator Panel
                NavigationSidebar(
                    currentTab = viewModel.activeTab,
                    onTabSelected = { viewModel.activeTab = it },
                    modifier = Modifier
                        .width(220.dp)
                        .fillMaxHeight()
                        .background(Color.White)
                )

                Divider(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight(),
                    color = LightPanel
                )

                // Main body column
                Column(modifier = Modifier.weight(1f)) {
                    TerminalHeader(activeTabName = viewModel.activeTab)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .padding(16.dp),
                        color = Color.Transparent
                    ) {
                        TabContentSelector(viewModel = viewModel)
                    }
                }
            }
        } else {
            // Mobile standard layout (column with bottom navigation bar)
            Scaffold(
                containerColor = TerminalBg,
                bottomBar = {
                    Column {
                        Divider(color = LightPanel)
                        NavigationBar(
                            containerColor = Color.White,
                            tonalElevation = 8.dp
                        ) {
                            val tabs = listOf(
                                Triple("CHAT", "Chat", Icons.Default.Email),
                                Triple("GIT", "Git Studio", Icons.Default.Build),
                                Triple("MCP", "MCP Router", Icons.Default.Share),
                                Triple("PERFORMANCE", "Perf Lab", Icons.Default.PlayArrow),
                                Triple("SETTINGS", "Models", Icons.Default.Settings)
                            )
                            tabs.forEach { (tabId, label, icon) ->
                                NavigationBarItem(
                                    selected = viewModel.activeTab == tabId,
                                    onClick = { viewModel.activeTab = tabId },
                                    label = { Text(label, fontSize = 11.sp, fontFamily = FontFamily.Monospace) },
                                    icon = { Icon(icon, contentDescription = label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = PrimaryCyan,
                                        selectedTextColor = PrimaryCyan,
                                        indicatorColor = Color(0xFFF1F5F9),
                                        unselectedIconColor = GraySystem,
                                        unselectedTextColor = GraySystem
                                    )
                                )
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
                    TerminalHeader(activeTabName = viewModel.activeTab)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        TabContentSelector(viewModel = viewModel)
                    }
                }
            }
        }
    }
}

@Composable
fun TabContentSelector(viewModel: WorkstationViewModel) {
    AnimatedContent(
        targetState = viewModel.activeTab,
        transitionSpec = {
            fadeIn(animationSpec = tween(150)) togetherWith fadeOut(animationSpec = tween(150))
        },
        label = "tab_transition"
    ) { targetTab ->
        when (targetTab) {
            "CHAT" -> AgentChatTab(viewModel)
            "GIT" -> GitStudioTab(viewModel)
            "MCP" -> McpRouterTab(viewModel)
            "PERFORMANCE" -> PerformanceLabTab(viewModel)
            "SETTINGS" -> SettingsTab(viewModel)
        }
    }
}

// === COMPONENT: Sidebar navigator for wider viewports ===
@Composable
fun NavigationSidebar(
    currentTab: String,
    onTabSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = "KMP COMPOSER",
                color = Color(0xFF0F172A),
                fontSize = 14.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 24.dp)
            )

            val menuItems = listOf(
                Triple("CHAT", "AI Chat Hub", Icons.Default.Email),
                Triple("GIT", "Local Git Studio", Icons.Default.Build),
                Triple("MCP", "MCP RPC Tools", Icons.Default.Share),
                Triple("PERFORMANCE", "Recomposition Lab", Icons.Default.PlayArrow),
                Triple("SETTINGS", "Model Setup", Icons.Default.Settings)
            )

            menuItems.forEach { (tabId, label, icon) ->
                val isSelected = currentTab == tabId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) Color(0xFFEEF2FF) else Color.Transparent)
                        .clickable { onTabSelected(tabId) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        icon,
                        contentDescription = label,
                        tint = if (isSelected) AccentTeal else GraySystem,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = label,
                        color = if (isSelected) Color(0xFF4F46E5) else GraySystem,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        // Sidebar Footer status
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
            border = BorderStroke(1.dp, LightPanel),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "STATUS: SECURE",
                    color = Color(0xFF10B981),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "LOG ENGINE: ACTIVE",
                    color = GraySystem,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

// === TAB: AGENT CHAT HUB ===
@Composable
fun AgentChatTab(viewModel: WorkstationViewModel) {
    var chatSubTab by remember { mutableStateOf("CHAT") } // "CHAT", "SESSIONS", "MARKET", "DELEGATION"

    Column(modifier = Modifier.fillMaxSize()) {
        // Horizontal secondary navigation bar for Chat system modes
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F5F9)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, LightPanel)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "CHAT" to "Chat Console",
                    "SESSIONS" to "Threads Engine",
                    "MARKET" to "Skills Market",
                    "DELEGATION" to "Subagents Lab"
                ).forEach { (tabId, label) ->
                    val isSelected = chatSubTab == tabId
                    Button(
                        onClick = { chatSubTab = tabId },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSelected) Color.White else Color.Transparent,
                            contentColor = if (isSelected) Color(0xFF4F46E5) else Color(0xFF475569)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        shape = RoundedCornerShape(12.dp),
                        elevation = ButtonDefaults.buttonElevation(
                            defaultElevation = if (isSelected) 1.dp else 0.dp
                        )
                    ) {
                        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }

        // Switcher between Sub-Tabs
        Box(modifier = Modifier.weight(1f)) {
            when (chatSubTab) {
                "CHAT" -> AgentChatConsolePanel(viewModel)
                "SESSIONS" -> SessionEnginePanel(viewModel)
                "MARKET" -> SkillsMarketPanel(viewModel)
                "DELEGATION" -> SubAgentDelegationPanel(viewModel)
            }
        }
    }
}

@Composable
fun AgentChatConsolePanel(viewModel: WorkstationViewModel) {
    val bubbles by viewModel.chatBubbles.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val activeSession = viewModel.activeSession
    
    LaunchedEffect(bubbles.size) {
        if (bubbles.isNotEmpty()) {
            listState.animateScrollToItem(bubbles.lastIndex)
        }
    }
    
    Column(modifier = Modifier.fillMaxSize()) {
        // Status Row (Current subagent name and skills indicators)
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            border = BorderStroke(1.dp, LightPanel),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val currentAgent = viewModel.availableSubAgents.find { it.id == (activeSession?.selectedSubAgentId ?: "orchestrator") }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(Color(0xFFE0E7FF), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(currentAgent?.avatarLabel ?: "ARC", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4F46E5))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(activeSession?.title ?: "Main Flow Thread", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("Active Agent: ${currentAgent?.name ?: "Orchestrator"}", fontSize = 11.sp, color = GraySystem)
                    }
                }
                
                // Show installed or configured skills count
                val skillCount = activeSession?.enabledSkillsCsv?.split(",")?.filter { it.isNotBlank() }?.size ?: 0
                Text(
                    text = "$skillCount Skills Armed",
                    color = AccentTeal,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier
                        .background(Color(0xFFECFDF5), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // Chat Bubble Scroll Pane
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .border(1.dp, LightPanel, RoundedCornerShape(24.dp))
                .background(Color.White)
                .padding(12.dp)
        ) {
            if (bubbles.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.Build,
                        contentDescription = "Empty",
                        tint = GraySystem.copy(alpha = 0.5f),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "KMP Workspace Thread Connected.\nAsk models using configured sub-agents & specialized skills.",
                        color = GraySystem,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(bubbles) { bubble ->
                        ChatBubbleRow(bubble)
                    }
                }
            }
        }

        // Chat Input Bar
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White, RoundedCornerShape(28.dp))
                .border(1.dp, LightPanel, RoundedCornerShape(28.dp))
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextField(
                value = viewModel.chatInput,
                onValueChange = { viewModel.chatInput = it },
                placeholder = { Text("Ask deepseek-v4/gemini to compile code...", fontSize = 13.sp, color = GraySystem) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_input"),
                colors = TextFieldDefaults.colors(
                    focusedTextColor = Color(0xFF0F172A),
                    unfocusedTextColor = Color(0xFF0F172A),
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send)
            )
            IconButton(
                onClick = { viewModel.sendMessage() },
                modifier = Modifier
                    .size(44.dp)
                    .background(PrimaryCyan, CircleShape)
                    .testTag("submit_button"),
                enabled = !viewModel.isGenerating
            ) {
                if (viewModel.isGenerating) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                } else {
                    Icon(Icons.Default.Send, contentDescription = "Send", tint = Color.White)
                }
            }
        }
    }
}

@Composable
fun SessionEnginePanel(viewModel: WorkstationViewModel) {
    val sessions by viewModel.chatSessions.collectAsStateWithLifecycle()
    var newSessionTitle by remember { mutableStateOf("") }
    val activeSession = viewModel.activeSession

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Create Section
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, LightPanel),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Create Multi-Session Thread", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newSessionTitle,
                        onValueChange = { newSessionTitle = it },
                        placeholder = { Text("Thread Name (e.g. Navigation)", fontSize = 12.sp) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                    Button(
                        onClick = {
                            viewModel.createSession(newSessionTitle)
                            newSessionTitle = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryCyan),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Add", fontSize = 12.sp)
                    }
                }
            }
        }

        // Active Session Settings (Sub-agent Selector & Armed Skills Checklist)
        if (activeSession != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, LightPanel),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Session Parameters: '${activeSession.title}'", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    
                    // Rename box
                    var editTitle by remember(activeSession.id) { mutableStateOf(activeSession.title) }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = editTitle,
                            onValueChange = { editTitle = it },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true
                        )
                        Button(
                            onClick = { viewModel.renameSession(activeSession.id, editTitle) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Rename", fontSize = 11.sp)
                        }
                    }

                    // Selected sub-agent selector
                    Divider(color = LightPanel.copy(alpha = 0.5f))
                    Text("Active Session Coordinator", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF334155))
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(viewModel.availableSubAgents) { agent ->
                            val isAgentSelected = activeSession.selectedSubAgentId == agent.id
                            Card(
                                onClick = { viewModel.updateSessionAgent(agent.id) },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isAgentSelected) Color(0xFFEEF2FF) else Color(0xFFF8FAFC)
                                ),
                                border = BorderStroke(1.dp, if (isAgentSelected) Color(0xFF818CF8) else LightPanel),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.width(160.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(agent.name, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (isAgentSelected) Color(0xFF4F46E5) else Color(0xFF0F172A))
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(agent.description, fontSize = 9.sp, color = GraySystem, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }

                    // Session armed skills checklist
                    Divider(color = LightPanel.copy(alpha = 0.5f))
                    Text("Arm Sandbox Skills for Current Session", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF334155))
                    val sessionActiveSkillIds = activeSession.enabledSkillsCsv.split(",").filter { it.isNotBlank() }.toSet()
                    
                    val installedSkillItems = viewModel.availableSkills.filter { viewModel.installedSkills.contains(it.id) }
                    if (installedSkillItems.isEmpty()) {
                        Text("No skills installed in sandbox. Please download skills in the Market tab!", fontSize = 11.sp, color = Color.Red, fontFamily = FontFamily.Monospace)
                    } else {
                        installedSkillItems.forEach { skill ->
                            val isArmed = sessionActiveSkillIds.contains(skill.id)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { viewModel.toggleSessionSkill(skill.id) }
                                    .background(if (isArmed) Color(0xFFECFDF5) else Color.Transparent)
                                    .padding(vertical = 4.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isArmed,
                                    onCheckedChange = { viewModel.toggleSessionSkill(skill.id) }
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Column {
                                    Text(skill.name, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text(skill.description, fontSize = 9.sp, color = GraySystem)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Active Sessions List
        Text("Active Concurrent Threads", fontSize = 14.sp, fontWeight = FontWeight.Bold)
        sessions.forEach { sess ->
            val isActive = sess.id == viewModel.activeSessionId
            Card(
                onClick = { viewModel.selectSession(sess.id) },
                colors = CardDefaults.cardColors(
                    containerColor = if (isActive) Color(0xFFEEF2FF) else Color.White
                ),
                border = BorderStroke(1.dp, if (isActive) Color(0xFF818CF8) else LightPanel),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .background(if (isActive) Color(0xFF4F46E5) else Color(0xFFF1F5F9), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Thread", tint = if (isActive) Color.White else Color(0xFF475569), modifier = Modifier.size(16.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(sess.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (isActive) Color(0xFF4F46E5) else Color(0xFF0F172A))
                            Text("Agent: ${sess.selectedSubAgentId.replaceFirstChar { it.uppercase() }}", fontSize = 11.sp, color = GraySystem)
                        }
                    }
                    IconButton(
                        onClick = { viewModel.deleteSession(sess.id) }
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Thread", tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun SkillsMarketPanel(viewModel: WorkstationViewModel) {
    var searchQuery by remember { mutableStateOf("") }
    
    val filteredSkills = remember(searchQuery) {
        viewModel.availableSkills.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
            it.description.contains(searchQuery, ignoreCase = true) ||
            it.category.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Sandbox Open-Source Skills Mart", fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Text("Download advanced developer tool plugins to upgrade active sub-agents capability rules dynamically.", fontSize = 11.sp, color = GraySystem)
        
        // Search
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Filter open skills market...", fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", modifier = Modifier.size(16.dp)) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )

        // Lazy list of market skills
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filteredSkills) { skill ->
                val isInstalled = viewModel.installedSkills.contains(skill.id)
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, if (isInstalled) AccentTeal else LightPanel),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(skill.name, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = skill.category,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier
                                    .background(Color(0xFFF1F5F9), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(skill.description, fontSize = 11.sp, color = GraySystem)
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Author: ${skill.author}", fontSize = 10.sp, color = GraySystem)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Downloads: ${skill.downloads}", fontSize = 10.sp, color = AccentTeal, fontWeight = FontWeight.Bold)
                            }
                            
                            Button(
                                onClick = {
                                    if (isInstalled) {
                                        viewModel.uninstallSkill(skill.id)
                                    } else {
                                        viewModel.installSkill(skill.id)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isInstalled) Color(0xFFFEE2E2) else Color(0xFFEEF2FF),
                                    contentColor = if (isInstalled) Color(0xFFEF4444) else Color(0xFF4F46E5)
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(if (isInstalled) "Uninstall" else "Download", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SubAgentDelegationPanel(viewModel: WorkstationViewModel) {
    val steps = viewModel.delegationSteps
    val isDelegating = viewModel.isDelegating

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Sub-Agent Collaborative Workspace Lab", fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Text("Trigger simulated active sprint sequences. Sub-agents coordinate requirements, write code, run thread safety diagnostics, and report output ledger summaries.", fontSize = 11.sp, color = GraySystem)

        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, LightPanel),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Sprint Backlog Topic Input", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = viewModel.delegationTopic,
                    onValueChange = { viewModel.delegationTopic = it },
                    placeholder = { Text("Task topic description...", fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                Button(
                    onClick = { viewModel.runSubagentsDelegation() },
                    colors = ButtonDefaults.buttonColors(containerColor = if (isDelegating) GraySystem else PrimaryCyan),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    enabled = !isDelegating
                ) {
                    if (isDelegating) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Agents collaborating...", fontSize = 12.sp)
                    } else {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Run", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Run Multi-Agent Collaboration", fontSize = 12.sp)
                    }
                }
            }
        }

        if (steps.isNotEmpty() || isDelegating) {
            Text("Simulated Agent-Pipeline Output", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            
            steps.forEach { step ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, if (step.status == "thinking") Color(0xFF6366F1) else LightPanel),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .background(Color(step.roleColor), RoundedCornerShape(6.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(step.avatar, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(step.agentName, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            
                            if (step.status == "thinking") {
                                CircularProgressIndicator(modifier = Modifier.size(12.dp), color = Color(0xFF6366F1), strokeWidth = 1.5.dp)
                            } else {
                                Text(
                                    "Processed",
                                    color = Color(0xFF10B981),
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Divider(color = LightPanel.copy(alpha = 0.5f))
                        RichMarkdownViewer(text = step.text)
                    }
                }
            }
        }
    }
}

@Composable
fun ChatBubbleRow(bubble: ChatBubble) {
    val isUser = bubble.role == "user"
    val isThinking = bubble.role == "thinking"

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (!isUser) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(if (isThinking) AccentTeal else PrimaryCyan, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isThinking) Icons.Default.Refresh else Icons.Default.Settings,
                    contentDescription = "Avatar",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(
            modifier = Modifier.weight(1f, fill = false),
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
        ) {
            // Model attribution tag
            if (!isUser) {
                Text(
                    text = if (isThinking) "Core Routing Engine" else bubble.modelName,
                    color = GraySystem,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
                )
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = when {
                        isUser -> Color(0xFFEADDFF)     // Pastel Lavender background
                        isThinking -> Color(0xFFF1F5F9) // Light Slate background
                        else -> Color(0xFFD1E1FF)       // Pastel Sky Blue background
                    }
                ),
                shape = RoundedCornerShape(
                    topStart = if (isUser) 16.dp else 0.dp,
                    topEnd = if (isUser) 0.dp else 16.dp,
                    bottomStart = 16.dp,
                    bottomEnd = 16.dp
                ),
                border = BorderStroke(1.dp, when {
                    isUser -> Color(0xFFD0BCFF)
                    isThinking -> LightPanel
                    else -> Color(0xFFADC8FF)
                })
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    if (isThinking) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val infiniteTransition = rememberInfiniteTransition(label = "pulse")
                            val alpha by infiniteTransition.animateFloat(
                                initialValue = 0.3f,
                                targetValue = 1f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(1000),
                                    repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
                                ),
                                label = "pulse_alpha"
                            )
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .size(12.dp)
                                    .alpha(alpha),
                                color = AccentTeal,
                                strokeWidth = 1.5.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Shared Core is working...",
                                color = AccentTeal,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    } else {
                        RichMarkdownViewer(text = bubble.text)
                    }

                    if (bubble.thinkingDurationMs > 0L) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Engine processed in ${bubble.thinkingDurationMs}ms",
                            color = GraySystem,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        if (isUser) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(Color(0xFF38BDF8), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = "User",
                    tint = TerminalBg,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

// === TAB: GIT STUDIO ===
@Composable
fun GitStudioTab(viewModel: WorkstationViewModel) {
    val stats by viewModel.workspaceStats.collectAsStateWithLifecycle()
    val files by viewModel.gitFiles.collectAsStateWithLifecycle()
    val commitsList by viewModel.commits.collectAsStateWithLifecycle()

    var showCreateDialog by remember { mutableStateOf(false) }
    var newFileName by remember { mutableStateOf("") }
    var newFileContent by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        // Stats Overview cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatusStatCard("Repo Files", "${stats.totalFiles}", Color(0xFFD1E1FF), Color(0xFF001D35), Modifier.weight(1f))
            StatusStatCard("Staged", "${stats.stagedFiles}", Color(0xFFEADDFF), Color(0xFF21005D), Modifier.weight(1f))
            StatusStatCard("Commits", "${stats.totalCommits}", Color(0xFFFCE7F3), Color(0xFF9D174D), Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Split view representing file navigation + editor sandbox
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // File Explorer List Pane
            Card(
                modifier = Modifier
                    .width(160.dp)
                    .fillMaxHeight(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, LightPanel),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "WORKSPACE",
                        color = GraySystem,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                    Divider(color = LightPanel)
                    Spacer(modifier = Modifier.height(6.dp))

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(files) { file ->
                            val isSelected = viewModel.selectedFile?.filename == file.filename
                            val fileColor = when {
                                file.isStaged -> AccentTeal
                                file.isCommitted -> Color(0xFF0F172A)
                                else -> OrangeFlame
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) Color(0xFFF1F5F9) else Color.Transparent)
                                    .clickable { viewModel.selectFile(file) }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.List,
                                        contentDescription = "CodeFile",
                                        tint = fileColor,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = file.filename.split("/").last(),
                                        color = fileColor,
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(
                                            if (file.isStaged) AccentTeal else if (file.isCommitted) Color(0xFF22C55E) else OrangeFlame,
                                            CircleShape
                                        )
                                )
                            }
                        }
                    }

                    // Bottom creator trigger
                    Button(
                        onClick = {
                            newFileName = "shared/src/commonMain/kotlin/com/example/"
                            newFileContent = ""
                            showCreateDialog = true
                        },
                        modifier = Modifier.fillMaxWidth().testTag("add_file_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEEF2FF)),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add", tint = Color(0xFF4F46E5), modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add File", fontSize = 10.sp, color = Color(0xFF4F46E5), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Sandbox Editor
            Card(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, LightPanel),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    val current = viewModel.selectedFile
                    if (current == null) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No file selected in active workspace branch", color = GraySystem, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                        }
                    } else {
                        // Title header
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "FILE: ${current.filename}",
                                color = Color(0xFF0F172A),
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Row {
                                if (viewModel.isEditing) {
                                    IconButton(onClick = { viewModel.saveFileEdit() }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Default.Check, contentDescription = "Save edit", tint = Color(0xFF10B981))
                                    }
                                } else {
                                    IconButton(onClick = { viewModel.startEditing() }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit code", tint = AccentTeal)
                                    }
                                }
                                IconButton(onClick = { viewModel.deleteSelectedFile() }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFEF4444))
                                }
                            }
                        }

                        // Sandbox Editing Form
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .border(1.dp, LightPanel, RoundedCornerShape(16.dp))
                                .background(Color(0xFF0B1120))
                                .padding(8.dp)
                        ) {
                            if (viewModel.isEditing) {
                                TextField(
                                    value = viewModel.editedContent,
                                    onValueChange = { viewModel.editedContent = it },
                                    modifier = Modifier.fillMaxSize().testTag("editor_text_input"),
                                    colors = TextFieldDefaults.colors(
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        focusedContainerColor = Color.Transparent,
                                        unfocusedContainerColor = Color.Transparent,
                                        focusedIndicatorColor = Color.Transparent,
                                        unfocusedIndicatorColor = Color.Transparent
                                    ),
                                    textStyle = androidx.compose.ui.text.TextStyle(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp
                                    )
                                )
                            } else {
                                Box(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                                    Text(
                                        text = buildHighlightedCode(current.content),
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                        }

                        // Code staging logic representing `git add`
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (current.isStaged) Icons.Default.Check else Icons.Default.Info,
                                    contentDescription = "Status",
                                    tint = if (current.isStaged) AccentTeal else OrangeFlame,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (current.isStaged) "Staged for commit" else "Untracked changes",
                                    color = if (current.isStaged) AccentTeal else OrangeFlame,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            TextButton(
                                onClick = { viewModel.toggleStageFile(current) },
                                colors = ButtonDefaults.textButtonColors(contentColor = PrimaryCyan),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text(
                                    text = if (current.isStaged) "UNSTAGE" else "+ STAGE",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Commit studio trigger card and terminal outputs
        Card(
            modifier = Modifier.fillMaxWidth().testTag("commit_card"),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, LightPanel),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextField(
                        value = viewModel.commitMessageInput,
                        onValueChange = { viewModel.commitMessageInput = it },
                        placeholder = { Text("Enter commit message...", fontSize = 12.sp, color = GraySystem) },
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .testTag("commit_message_input"),
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = Color(0xFF0F172A),
                            unfocusedTextColor = Color(0xFF0F172A),
                            focusedContainerColor = Color(0xFFF1F5F9),
                            unfocusedContainerColor = Color(0xFFF1F5F9),
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        singleLine = true
                    )
                    Button(
                        onClick = { viewModel.commitStaged() },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryCyan),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("commit_button")
                    ) {
                        Text("Commit", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Git Commit Tree (Persisted Ledger)",
                        color = Color(0xFF0F172A),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    TextButton(
                        onClick = { viewModel.resetSandbox() },
                        colors = ButtonDefaults.textButtonColors(contentColor = Color.Red),
                        modifier = Modifier.testTag("reset_sandbox_button")
                    ) {
                        Text("Reset Sandbox", fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                InteractiveGitTree(commits = commitsList)
            }
        }
    }

    // --- File Creator Dialog panel ---
    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create Sandbox File", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace) },
            text = {
                Column {
                    OutlinedTextField(
                        value = newFileName,
                        onValueChange = { newFileName = it },
                        label = { Text("File path") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = PrimaryCyan,
                            unfocusedBorderColor = GraySystem
                        ),
                        textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("new_filename_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newFileContent,
                        onValueChange = { newFileContent = it },
                        label = { Text("Initial Kotlin Content") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = PrimaryCyan,
                            unfocusedBorderColor = GraySystem
                        ),
                        textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.createNewFile(newFileName, newFileContent)
                        showCreateDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryCyan),
                    modifier = Modifier.testTag("confirm_create_file")
                ) {
                    Text("Create", color = TerminalBg, fontFamily = FontFamily.Monospace)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel", color = GraySystem)
                }
            },
            containerColor = TerminalCardBg,
            shape = RoundedCornerShape(12.dp)
        )
    }
}

@Composable
fun StatusStatCard(
    title: String, 
    score: String, 
    containerColor: Color, 
    contentColor: Color, 
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .height(72.dp)
            .clip(RoundedCornerShape(20.dp)),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.15f))
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(10.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title.uppercase(), 
                color = contentColor.copy(alpha = 0.8f), 
                fontSize = 10.sp, 
                fontWeight = FontWeight.Bold, 
                fontFamily = FontFamily.Monospace
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = score, 
                color = contentColor, 
                fontSize = 18.sp, 
                fontWeight = FontWeight.Bold, 
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

// === TAB: MCP ROUTER ===
@Composable
fun McpRouterTab(viewModel: WorkstationViewModel) {
    val mcpLogsList by viewModel.mcpLogs.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, LightPanel),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Model Context Protocol (MCP) Sandbox Core",
                    color = Color(0xFF0F172A),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Allows LLM agents to declare custom tool definitions in standard JSON schema, dynamically executing hardware transactions in local Kotlin platform boundaries.",
                    color = GraySystem,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Tool Trigger Options Row
        Text(
            text = "ACTIVE TOOLS",
            color = PrimaryCyan,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 6.dp)
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().testTag("mcp_tools_row")
        ) {
            val tools = listOf(
                Pair("Battery Status", "readDeviceBattery"),
                Pair("Storage Metrics", "readDeviceStorage"),
                Pair("Network Core", "fetchNetworkStatus"),
                Pair("System Prompt", "getGeminiSystemPrompt")
            )
            items(tools) { (toolLabel, toolId) ->
                Card(
                    modifier = Modifier
                        .width(140.dp)
                        .height(84.dp)
                        .clickable { viewModel.dispatchMcpRpc(toolId) }
                        .testTag("tool_$toolId"),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, LightPanel),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Icon(
                            Icons.Default.Share,
                            contentDescription = "Tool",
                            tint = PrimaryCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Column {
                            Text(text = toolLabel, color = Color(0xFF0F172A), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(text = "Tools Schema", color = GraySystem, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Live JSON-RPC Stream logs console
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "JSON-RPC 2.0 PROTOCOL PACKET TRANSMISSIONS",
                color = AccentTeal,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
            TextButton(
                onClick = { viewModel.clearMcpLogs() },
                colors = ButtonDefaults.textButtonColors(contentColor = Color.Red),
                modifier = Modifier.testTag("clear_mcp_logs")
            ) {
                Text("Clear logs", fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .border(1.dp, LightPanel, RoundedCornerShape(24.dp))
                .background(Color(0xFF0B1120))
                .padding(10.dp)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(mcpLogsList) { log ->
                    val isRequest = log.startsWith("-->")
                    val textColor = if (isRequest) OrangeFlame else Color(0xFF34D399)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
                        border = BorderStroke(1.dp, Color(0xFF1E293B))
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                            Text(
                                text = if (isRequest) "RPC CLIENT -> SERVER TASK" else "RPC CORE WORKER EXECUTION STATUS",
                                color = textColor,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = log.substring(4),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.9f),
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

// === TAB: PERFORMANCE LAB ===
@Composable
fun PerformanceLabTab(viewModel: WorkstationViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TerminalBg)
            .padding(10.dp)
            .verticalScroll(androidx.compose.foundation.rememberScrollState())
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, LightPanel),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "High Frequency Token Recomposition Lab",
                    color = Color(0xFF0F172A),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Section 4.2: Millions of raw context tokens flowing rapidly can trigger full compose recompositions, heating devices and creating stutters. Toggle the aggregation throttle mode, run the stream, and evaluate recompositions & thermal metrics in real-time.",
                    color = GraySystem,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Lab controls
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, LightPanel),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "INTELLIGENT THROTTLING CONFIGURATION",
                    color = Color(0xFF0F172A),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (viewModel.isThrottleModeEnabled) "AGGREGATION STATE THROTTLE ENABLED" else "UNBUFFERED DIRECT INJECTION STREAM",
                            color = if (viewModel.isThrottleModeEnabled) PrimaryCyan else Color(0xFFFB7185),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (viewModel.isThrottleModeEnabled) "Aggregates stream chunks, updating the Compose state once every 130ms. Extremely CPU friendly." else "Direct updates on every character token. Sparks immediate heavy layout recompositions.",
                            color = GraySystem,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    Switch(
                        checked = viewModel.isThrottleModeEnabled,
                        onCheckedChange = { viewModel.isThrottleModeEnabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = PrimaryCyan,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = Color(0xFFFB7185)
                        ),
                        modifier = Modifier.testTag("throttle_toggle"),
                        enabled = !viewModel.isCpuTestRunning
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = { viewModel.startStreamLatencyMonitor() },
                    modifier = Modifier.fillMaxWidth().testTag("run_perf_test_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = if (viewModel.isCpuTestRunning) Color.Gray else AccentTeal),
                    enabled = !viewModel.isCpuTestRunning,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (viewModel.isCpuTestRunning) "COMPUTES IN PROGRESS..." else "START HIGH-FREQUENCY VECTOR STREAM",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Hardware Simulator graphs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            HardwardStatDial(
                value = viewModel.recompositionCount.toFloat(),
                maxLimit = if (viewModel.isThrottleModeEnabled) 15f else 180f,
                title = "Recompositions",
                unit = "counts",
                accentColor = if (viewModel.isThrottleModeEnabled) AccordionSafeColor else AccordionUrgentColor,
                modifier = Modifier.weight(1f)
            )
            HardwardStatDial(
                value = viewModel.simulatedCpuTemp,
                maxLimit = 85.0f,
                title = "Thermal Index",
                unit = "°C",
                accentColor = if (viewModel.simulatedCpuTemp < 42.0f) AccordionSafeColor else Color(0xFFEF4444),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Live stream displaying panel
        Text(
            text = "LIVE RENDER STREAM OUTPUT",
            color = Color(0xFF0F172A),
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 6.dp)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .border(1.dp, LightPanel, RoundedCornerShape(24.dp))
                .background(Color(0xFF0B1120))
                .padding(12.dp)
        ) {
            if (viewModel.tokenStreamDisplay.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Press button above to begin token simulation...",
                        color = GraySystem,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            } else {
                Text(
                    text = viewModel.tokenStreamDisplay,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Serif,
                    lineHeight = 18.sp,
                    modifier = Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())
                )
            }
        }
    }
}

val AccordionSafeColor = Color(0xFF10B981)
val AccordionUrgentColor = Color(0xFFF59E0B)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsTab(viewModel: WorkstationViewModel) {
    var selectedProvider by remember { mutableStateOf(viewModel.modelProvider) }
    var deepseekKeyInput by remember { mutableStateOf(viewModel.deepseekApiKey) }
    var deepseekUrlInput by remember { mutableStateOf(viewModel.deepseekBaseUrl) }
    var selectedDeepseekModel by remember { mutableStateOf(viewModel.deepseekModel) }
    var sliderTemp by remember { mutableStateOf(viewModel.modelTemperature) }
    var maxTokensChoice by remember { mutableStateOf(viewModel.modelMaxTokens) }
    var passwordVisible by remember { mutableStateOf(false) }
    var showSuccessToast by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // State Summary Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, LightPanel),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "ACTIVE ARCHITECTURE ENGINE",
                            color = GraySystem,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (viewModel.modelProvider == "DeepSeek") "DeepSeek Core Router" else "Gemini Shared Engine",
                            color = Color(0xFF0F172A),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (viewModel.modelProvider == "DeepSeek" && viewModel.deepseekApiKey.isBlank()) Color(0xFFFEF2F2) else Color(0xFFECFDF5))
                            .border(
                                1.dp, 
                                if (viewModel.modelProvider == "DeepSeek" && viewModel.deepseekApiKey.isBlank()) Color(0xFFFCA5A5) else Color(0xFF6EE7B7),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(vertical = 4.dp, horizontal = 10.dp)
                    ) {
                        Text(
                            text = if (viewModel.modelProvider == "DeepSeek" && viewModel.deepseekApiKey.isBlank()) "CONFIG REQUIRED" else "ENGINE READY",
                            color = if (viewModel.modelProvider == "DeepSeek" && viewModel.deepseekApiKey.isBlank()) Color(0xFFEF4444) else Color(0xFF10B981),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Configure parameters to route high-frequency LLM tokens. The core engine is built with Kotlin Coroutines State-Buffers to ensure smooth real-time execution loops.",
                    color = GraySystem,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }
        }

        // Provider Selector Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, LightPanel),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "SELECT INTELLIGENT ROUTER PROVIDER",
                    color = Color(0xFF0F172A),
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Gemini Option
                    OutlinedButton(
                        onClick = { selectedProvider = "Gemini" },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (selectedProvider == "Gemini") Color(0xFFEEF2FF) else Color.Transparent,
                            contentColor = if (selectedProvider == "Gemini") AccentTeal else GraySystem
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (selectedProvider == "Gemini") AccentTeal else LightPanel
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            Text("Gemini", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Server Key Built-in", fontSize = 9.sp, color = GraySystem)
                        }
                    }

                    // DeepSeek Option
                    OutlinedButton(
                        onClick = { selectedProvider = "DeepSeek" },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (selectedProvider == "DeepSeek") Color(0xFFEEF2FF) else Color.Transparent,
                            contentColor = if (selectedProvider == "DeepSeek") AccentTeal else GraySystem
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (selectedProvider == "DeepSeek") AccentTeal else LightPanel
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            Text("DeepSeek", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("OpenAI Endpoint", fontSize = 9.sp, color = GraySystem)
                        }
                    }
                }
            }
        }

        // Provider Configuration Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, LightPanel),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                if (selectedProvider == "Gemini") {
                    Text(
                        text = "GEMINI ROUTER STATUS",
                        color = Color(0xFF0F172A),
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Text(
                        text = "The integrated Gemini client routes queries directly to Google AI Studio server endpoints. Background state-reflection loops execute on the Kotlin Multiplatform Client.",
                        color = GraySystem,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFF1F5F9))
                            .padding(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Info Status",
                                tint = AccentTeal,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (com.example.data.network.GeminiApiClient.isApiKeyAvailable()) {
                                    "System Key: Loaded from project Secrets. (Ready for direct requests)."
                                } else {
                                    "System Key: Unavailable. Switched to high-fidelity offline mockup simulation."
                                },
                                color = Color(0xFF334155),
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                } else {
                    Text(
                        text = "DEEPSEEK API CONFIGURATION",
                        color = Color(0xFF0F172A),
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    // Base URL Option
                    Text(
                        text = "OpenAI Base Url",
                        color = Color(0xFF334155),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    OutlinedTextField(
                        value = deepseekUrlInput,
                        onValueChange = { deepseekUrlInput = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .testTag("deepseek_url_input"),
                        placeholder = { Text("https://api.deepseek.com/v1/") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentTeal,
                            unfocusedBorderColor = LightPanel
                        ),
                        shape = RoundedCornerShape(12.dp),
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                    )

                    // Key Option
                    Text(
                        text = "DeepSeek API Key (Sensitive)",
                        color = Color(0xFF334155),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    OutlinedTextField(
                        value = deepseekKeyInput,
                        onValueChange = { deepseekKeyInput = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp)
                            .testTag("deepseek_key_input"),
                        placeholder = { Text("sk-...") },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Default.Lock else Icons.Default.PlayArrow, // Fallback to accessible icons safely
                                    contentDescription = "Toggle visibility",
                                    tint = GraySystem,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentTeal,
                            unfocusedBorderColor = LightPanel
                        ),
                        shape = RoundedCornerShape(12.dp),
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                    )

                    // Model Selection
                    Text(
                        text = "DeepSeek LLM Model",
                        color = Color(0xFF334155),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { selectedDeepseekModel = "deepseek-chat" },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (selectedDeepseekModel == "deepseek-chat") Color(0xFFEEF2FF) else Color.Transparent,
                                contentColor = if (selectedDeepseekModel == "deepseek-chat") AccentTeal else GraySystem
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (selectedDeepseekModel == "deepseek-chat") AccentTeal else LightPanel
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("deepseek-chat (V3)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = { selectedDeepseekModel = "deepseek-reasoner" },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (selectedDeepseekModel == "deepseek-reasoner") Color(0xFFEEF2FF) else Color.Transparent,
                                contentColor = if (selectedDeepseekModel == "deepseek-reasoner") AccentTeal else GraySystem
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (selectedDeepseekModel == "deepseek-reasoner") AccentTeal else LightPanel
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("deepseek-reasoner (R1)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Common Hyperparameters Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, LightPanel),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "ADVANCED MODEL HYPERPARAMETERS",
                    color = Color(0xFF0F172A),
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Temperature Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Creativity Temperature", color = Color(0xFF334155), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("%.2f".format(sliderTemp), color = AccentTeal, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                }
                Slider(
                    value = sliderTemp,
                    onValueChange = { sliderTemp = it },
                    valueRange = 0.1f..1.2f,
                    colors = SliderDefaults.colors(
                        thumbColor = AccentTeal,
                        activeTrackColor = AccentTeal,
                        inactiveTrackColor = Color(0xFFE2E8F0)
                    ),
                    modifier = Modifier.padding(vertical = 4.dp).testTag("temp_slider")
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Max Output Limit
                Text(
                    text = "Maximum Generation Length (Tokens)",
                    color = Color(0xFF334155),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val tokenPresets = listOf(1024, 2048, 4096)
                    tokenPresets.forEach { preset ->
                        OutlinedButton(
                            onClick = { maxTokensChoice = preset },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (maxTokensChoice == preset) Color(0xFFEEF2FF) else Color.Transparent,
                                contentColor = if (maxTokensChoice == preset) AccentTeal else GraySystem
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (maxTokensChoice == preset) AccentTeal else LightPanel
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("$preset Tkn", fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }

        // Action Buttons Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, LightPanel),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        viewModel.updateModelSettings(
                            provider = selectedProvider,
                            apiKey = deepseekKeyInput,
                            baseUrl = deepseekUrlInput,
                            model = selectedDeepseekModel,
                            temp = sliderTemp,
                            maxTokens = maxTokensChoice
                        )
                        showSuccessToast = true
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_settings_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentTeal),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("SAVE & ACTIVATE LLM ROUTER configs", color = Color.White, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = { viewModel.clearChat() },
                    modifier = Modifier.fillMaxWidth().height(46.dp).testTag("clear_chat_history_button"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF4444)),
                    border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("CLEAR ACTIVE CHAT HISTORY", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (showSuccessToast) {
            AlertDialog(
                onDismissRequest = { showSuccessToast = false },
                confirmButton = {
                    TextButton(onClick = { showSuccessToast = false }) {
                        Text("Acknowledge", color = AccentTeal)
                    }
                },
                title = { Text("Configuration Active", fontWeight = FontWeight.Bold) },
                text = { Text("The intelligent model router configurations are successfully prioritized and persisted in device local storage database.") },
                shape = RoundedCornerShape(20.dp),
                containerColor = Color.White
            )
        }
    }
}
