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
import androidx.compose.foundation.horizontalScroll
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
                    isChinese = viewModel.isChinese,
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
                    TerminalHeader(
                        activeTabName = viewModel.activeTab,
                        isChinese = viewModel.isChinese,
                        onToggleLanguage = { viewModel.toggleLanguage() }
                    )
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
                                Triple("CHAT", t(viewModel.isChinese, "Chat Console", "智能对话控制台"), Icons.Default.Email),
                                Triple("GIT", t(viewModel.isChinese, "Git Studio", "本地 Git 仓库"), Icons.Default.Build),
                                Triple("MCP", t(viewModel.isChinese, "MCP Router", "MCP 工具箱"), Icons.Default.Share),
                                Triple("PERFORMANCE", t(viewModel.isChinese, "Perf Lab", "性能试验场"), Icons.Default.PlayArrow),
                                Triple("SETTINGS", t(viewModel.isChinese, "Models", "关于与设置"), Icons.Default.Settings)
                            )
                            tabs.forEach { (tabId, label, icon) ->
                                NavigationBarItem(
                                    selected = viewModel.activeTab == tabId,
                                    onClick = { viewModel.activeTab = tabId },
                                    label = { Text(label, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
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
                    TerminalHeader(
                        activeTabName = viewModel.activeTab,
                        isChinese = viewModel.isChinese,
                        onToggleLanguage = { viewModel.toggleLanguage() }
                    )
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
    isChinese: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = t(isChinese, "KMP COMPOSER", "KMP 智能工作空间"),
                color = Color(0xFF0F172A),
                fontSize = 14.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 24.dp)
            )

            val menuItems = listOf(
                Triple("CHAT", t(isChinese, "AI Chat Hub", "智能对话中心"), Icons.Default.Email),
                Triple("GIT", t(isChinese, "Local Git Studio", "本地 Git 开发室"), Icons.Default.Build),
                Triple("MCP", t(isChinese, "MCP RPC Tools", "MCP 协同工具"), Icons.Default.Share),
                Triple("PERFORMANCE", t(isChinese, "Recomposition Lab", "渲染帧检测室"), Icons.Default.PlayArrow),
                Triple("SETTINGS", t(isChinese, "Model Setup", "大语言模型设置"), Icons.Default.Settings)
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
                    text = t(isChinese, "STATUS: SECURE", "系统状态：安全可靠"),
                    color = Color(0xFF10B981),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = t(isChinese, "LOG ENGINE: ACTIVE", "日志引擎：运行中"),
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
    var chatSubTab by remember { mutableStateOf("CHAT") } // "CHAT", "SESSIONS", "MARKET", "DELEGATION", "MEMORY"
    val scrollState = rememberScrollState()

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
                    .horizontalScroll(scrollState)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "CHAT" to t(viewModel.isChinese, "Console", "控制台"),
                    "SESSIONS" to t(viewModel.isChinese, "Threads", "会话线程"),
                    "MARKET" to t(viewModel.isChinese, "Skills", "工具市场"),
                    "DELEGATION" to t(viewModel.isChinese, "Sprints", "智能冲刺"),
                    "MEMORY" to t(viewModel.isChinese, "Memory Vault", "记忆仓库")
                ).forEach { (tabId, label) ->
                    val isSelected = chatSubTab == tabId
                    Button(
                        onClick = { chatSubTab = tabId },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSelected) Color.White else Color.Transparent,
                            contentColor = if (isSelected) Color(0xFF4F46E5) else Color(0xFF475569)
                        ),
                        modifier = Modifier
                            .height(36.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp),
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
                "MEMORY" -> MemoryVaultPanel(viewModel)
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
                        Text(activeSession?.title ?: t(viewModel.isChinese, "Main Flow Thread", "全局开发主线程"), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = t(viewModel.isChinese, "Active Agent: ", "当前协同代理: ") + (currentAgent?.name ?: t(viewModel.isChinese, "Orchestrator", "全局协调器")),
                            fontSize = 11.sp, 
                            color = GraySystem
                        )
                    }
                }
                
                // Show installed or configured skills count
                val skillCount = activeSession?.enabledSkillsCsv?.split(",")?.filter { it.isNotBlank() }?.size ?: 0
                Text(
                    text = t(viewModel.isChinese, "$skillCount Skills Armed", "已加载 $skillCount 项工具"),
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
                        text = t(viewModel.isChinese, 
                            "KMP Workspace Thread Connected.\nAsk models using configured sub-agents & specialized skills.",
                            "KMP 工作站协同线程已连接。\n使用已配置的子代理和专业技能进行提问或生成代码。"
                        ),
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
                placeholder = { 
                    Text(
                        text = t(viewModel.isChinese, "Ask deepseek-v4/gemini to compile code...", "发送消息给大模型..."),
                        fontSize = 13.sp,
                        color = GraySystem
                    ) 
                },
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
                Text(t(viewModel.isChinese, "Create Multi-Session Thread", "创建多会话协同线程"), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newSessionTitle,
                        onValueChange = { newSessionTitle = it },
                        placeholder = { Text(t(viewModel.isChinese, "Thread Name (e.g. Navigation)", "线程名称 (如：工作台导航)"), fontSize = 12.sp) },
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
                        Text(t(viewModel.isChinese, "Add", "添加"), fontSize = 12.sp)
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
                    Text(t(viewModel.isChinese, "Session Parameters: '${activeSession.title}'", "会话参数规则设定: '${activeSession.title}'"), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    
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
                            Text(t(viewModel.isChinese, "Rename", "重命名"), fontSize = 11.sp)
                        }
                    }

                    // Selected sub-agent selector
                    Divider(color = LightPanel.copy(alpha = 0.5f))
                    Text(t(viewModel.isChinese, "Active Session Coordinator", "当前会话主协同代理"), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF334155))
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
                    Text(t(viewModel.isChinese, "Arm Sandbox Skills for Current Session", "为此会话赋能沙盒工具"), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF334155))
                    val sessionActiveSkillIds = activeSession.enabledSkillsCsv.split(",").filter { it.isNotBlank() }.toSet()
                    
                    val installedSkillItems = viewModel.availableSkills.filter { viewModel.installedSkills.contains(it.id) }
                    if (installedSkillItems.isEmpty()) {
                        Text(t(viewModel.isChinese, "No skills installed in sandbox. Please download skills in the Market tab!", "沙盒内未装载工具。请先前往工具商城（Market）下载。"), fontSize = 11.sp, color = Color.Red, fontFamily = FontFamily.Monospace)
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
        Text(t(viewModel.isChinese, "Active Concurrent Threads", "活动并发工作流线程树"), fontSize = 14.sp, fontWeight = FontWeight.Bold)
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
        Text(t(viewModel.isChinese, "Sandbox Open-Source Skills Mart", "打开沙盒开源工具市场"), fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Text(t(viewModel.isChinese, "Download advanced developer tool plugins to upgrade active sub-agents capability rules dynamically.", "下载开发者工具模组插件，以动态升级激活的协同子代理的处理规约与算法权限。"), fontSize = 11.sp, color = GraySystem)
        
        // Search
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(t(viewModel.isChinese, "Filter open skills market...", "搜索或筛选公共工具库插件..."), fontSize = 12.sp) },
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
                                Text(t(viewModel.isChinese, "Author: ${skill.author}", "开发者: ${skill.author}"), fontSize = 10.sp, color = GraySystem)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(t(viewModel.isChinese, "Downloads: ${skill.downloads}", "下载热度: ${skill.downloads}"), fontSize = 10.sp, color = AccentTeal, fontWeight = FontWeight.Bold)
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
                                Text(
                                    text = if (isInstalled) t(viewModel.isChinese, "Uninstall", "卸载模组") else t(viewModel.isChinese, "Download", "立即下载"),
                                    fontSize = 10.sp, 
                                    fontWeight = FontWeight.Bold
                                )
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
        Text(t(viewModel.isChinese, "Sub-Agent Collaborative Workspace Lab", "子代理多层架构协同实验室"), fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Text(t(viewModel.isChinese, "Trigger simulated active sprint sequences. Sub-agents coordinate requirements, write code, run thread safety diagnostics, and report output ledger summaries.", "模拟并诊断多端敏捷迭代周期。不同子代理对齐规则与约束条件，自行编写编译单元、检索并发死锁并撰写最终生产总账汇报。"), fontSize = 11.sp, color = GraySystem)

        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, LightPanel),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(t(viewModel.isChinese, "Sprint Backlog Topic Input", "待办迭代任务主题输入"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = viewModel.delegationTopic,
                    onValueChange = { viewModel.delegationTopic = it },
                    placeholder = { Text(t(viewModel.isChinese, "Task topic description...", "输入待开发或待分析的主题内容..."), fontSize = 12.sp) },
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
                        Text(t(viewModel.isChinese, "Agents collaborating...", "代理节点协同中..."), fontSize = 12.sp)
                    } else {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Run", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(t(viewModel.isChinese, "Run Multi-Agent Collaboration", "开启多代理级联协同"), fontSize = 12.sp)
                    }
                }
            }
        }

        if (steps.isNotEmpty() || isDelegating) {
            Text(t(viewModel.isChinese, "Simulated Agent-Pipeline Output", "多端协同代理装配线实时产出"), fontSize = 13.sp, fontWeight = FontWeight.Bold)
            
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
                                    t(viewModel.isChinese, "Processed", "已处理"),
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
            StatusStatCard(t(viewModel.isChinese, "Repo Files", "仓库文件"), "${stats.totalFiles}", Color(0xFFD1E1FF), Color(0xFF001D35), Modifier.weight(1f))
            StatusStatCard(t(viewModel.isChinese, "Staged", "暂存文件"), "${stats.stagedFiles}", Color(0xFFEADDFF), Color(0xFF21005D), Modifier.weight(1f))
            StatusStatCard(t(viewModel.isChinese, "Commits", "提交日志"), "${stats.totalCommits}", Color(0xFFFCE7F3), Color(0xFF9D174D), Modifier.weight(1f))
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
            .padding(12.dp),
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
                            text = t(viewModel.isChinese, "ACTIVE ARCHITECTURE ENGINE", "当前处于活动的架构引擎"),
                            color = GraySystem,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (viewModel.modelProvider == "DeepSeek") t(viewModel.isChinese, "DeepSeek Core Router", "DeepSeek 核心路由处理器") else t(viewModel.isChinese, "Gemini Shared Engine", "Gemini 共享混合引擎"),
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
                            text = if (viewModel.modelProvider == "DeepSeek" && viewModel.deepseekApiKey.isBlank()) t(viewModel.isChinese, "CONFIG REQUIRED", "核心配置未完成") else t(viewModel.isChinese, "ENGINE READY", "后端引擎已就绪"),
                            color = if (viewModel.modelProvider == "DeepSeek" && viewModel.deepseekApiKey.isBlank()) Color(0xFFEF4444) else Color(0xFF10B981),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = t(viewModel.isChinese, "Configure parameters to route high-frequency LLM tokens. The core engine is built with Kotlin Coroutines State-Buffers to ensure smooth real-time execution loops.", "配置各项底层接口参数以路由高频 LLM 词元令牌。核心多端并发逻辑由 Kotlin Coroutines 设计，保证安全并大幅优化前后台通讯效率。"),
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
                    text = t(viewModel.isChinese, "SELECT INTELLIGENT ROUTER PROVIDER", "选择底层智能路由器模型服务商"),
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
                            Text(t(viewModel.isChinese, "Server Key Built-in", "服务器内置密钥"), fontSize = 9.sp, color = GraySystem)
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
                            Text(t(viewModel.isChinese, "OpenAI Endpoint", "标准 OpenAI 端点"), fontSize = 9.sp, color = GraySystem)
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
                        text = t(viewModel.isChinese, "GEMINI ROUTER STATUS", "GEMINI 核心引擎路由状态"),
                        color = Color(0xFF0F172A),
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Text(
                        text = t(viewModel.isChinese, "The integrated Gemini client routes queries directly to Google AI Studio server endpoints. Background state-reflection loops execute on the Kotlin Multiplatform Client.", "内建 Google Gemini 路由方案直接对接 Google AI Studio 专业服务器终点，协同背景计算服务自适应优化执行客户端环境。"),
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
                                    t(viewModel.isChinese, "System Key: Loaded from project Secrets. (Ready for direct requests).", "系统主密钥：已从 Secrets 面板安全加载，可以直接正常请求对话服务。")
                                } else {
                                    t(viewModel.isChinese, "System Key: Unavailable. Switched to offline simulation mockup.", "系统主密钥：未加载。系统降级为本地大模型拟真沙盒模式，正常生成优质多端代码。")
                                },
                                color = Color(0xFF334155),
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                } else {
                    Text(
                        text = t(viewModel.isChinese, "DEEPSEEK API CONFIGURATION", "DEEPSEEK 核心 API 配置"),
                        color = Color(0xFF0F172A),
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    // Base URL Option
                    Text(
                        text = t(viewModel.isChinese, "OpenAI Base Url", "OpenAI 基础端点 (Base URL)"),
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
                        text = t(viewModel.isChinese, "DeepSeek API Key (Sensitive)", "DeepSeek 接口密钥 (Sensitive API Key)"),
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
                        text = t(viewModel.isChinese, "DeepSeek LLM Model", "DeepSeek 大语言模型 (LLM Model)"),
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
                            onClick = { selectedDeepseekModel = "deepseek-v4-flash" },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (selectedDeepseekModel == "deepseek-v4-flash") Color(0xFFEEF2FF) else Color.Transparent,
                                contentColor = if (selectedDeepseekModel == "deepseek-v4-flash") AccentTeal else GraySystem
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (selectedDeepseekModel == "deepseek-v4-flash") AccentTeal else LightPanel
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("deepseek-v4-flash", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = { selectedDeepseekModel = "deepseek-v4-pro" },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (selectedDeepseekModel == "deepseek-v4-pro") Color(0xFFEEF2FF) else Color.Transparent,
                                contentColor = if (selectedDeepseekModel == "deepseek-v4-pro") AccentTeal else GraySystem
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (selectedDeepseekModel == "deepseek-v4-pro") AccentTeal else LightPanel
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("deepseek-v4-pro", fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
                    text = t(viewModel.isChinese, "ADVANCED MODEL HYPERPARAMETERS", "大模型高级超参数 (Hyperparameters)"),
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
                    Text(t(viewModel.isChinese, "Creativity Temperature", "核采样创造性温度 (Temperature)"), color = Color(0xFF334155), fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
                    text = t(viewModel.isChinese, "Maximum Generation Length (Tokens)", "单次生成词元字符上限 (Max Tokens limit)"),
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
                    Text(t(viewModel.isChinese, "SAVE & ACTIVATE LLM ROUTER configs", "保存并激活大模型路由器配置"), color = Color.White, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = { viewModel.clearChat() },
                    modifier = Modifier.fillMaxWidth().height(46.dp).testTag("clear_chat_history_button"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF4444)),
                    border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(t(viewModel.isChinese, "CLEAR ACTIVE CHAT HISTORY", "清空活动对话历史记录"), fontWeight = FontWeight.Bold)
                }
            }
        }

        if (showSuccessToast) {
            AlertDialog(
                onDismissRequest = { showSuccessToast = false },
                confirmButton = {
                    TextButton(onClick = { showSuccessToast = false }) {
                        Text(t(viewModel.isChinese, "Acknowledge", "我已知晓 / 确认"), color = AccentTeal)
                    }
                },
                title = { Text(t(viewModel.isChinese, "Configuration Active", "配置已成功激活"), fontWeight = FontWeight.Bold) },
                text = { Text(t(viewModel.isChinese, "The intelligent model router configurations are successfully prioritized and persisted in device local storage database.", "大模型路由器接口参数与超参数已完成编译优化，并成功持久化保存在设备本地数据库中。")) },
                shape = RoundedCornerShape(20.dp),
                containerColor = Color.White
            )
        }
    }
}

@Composable
fun MemoryVaultPanel(viewModel: WorkstationViewModel) {
    val bubbles by viewModel.chatBubbles.collectAsStateWithLifecycle()
    val gitFiles by viewModel.gitFiles.collectAsStateWithLifecycle()

    val userPrefFile = gitFiles.find { it.filename == "user_preferences.md" }
    val projectHighlightsFile = gitFiles.find { it.filename == "project_highlights.md" }

    var selectedMemoryFile by remember { mutableStateOf("user_preferences.md") }
    var inlineContentToEdit by remember(selectedMemoryFile, gitFiles) {
        val target = gitFiles.find { it.filename == selectedMemoryFile }
        mutableStateOf(target?.content ?: "")
    }

    var editMode by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("memory_vault_panel"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Topic Title Node
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = AccentTeal.copy(alpha = 0.08f)),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, AccentTeal.copy(alpha = 0.2f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(AccentTeal.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Face,
                            contentDescription = "Memory Vault Icon",
                            tint = AccentTeal
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = t(viewModel.isChinese, "Cognitive Memory Workspace", "高级认知系统与长期记忆底座"),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E293B)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = t(viewModel.isChinese, "Dual-loop memory system syncing brief working thread history buffers with long-term persistent database rules.", "双循环记忆机制：实现会话工作状态缓冲区与长期安全持久化账本规范文件的智能更新与同步。"),
                            fontSize = 11.sp,
                            color = GraySystem,
                            lineHeight = 15.sp
                        )
                    }
                }
            }
        }

        // Section: Reflect Loop Trigger Action
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, LightPanel)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = t(viewModel.isChinese, "⚡ Cognitive Active Reflection Loop", "⚡ 认知主控主动增量反思回路"),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF334155)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = t(viewModel.isChinese, "Triggering reflection forces the AI coordinator model to analyze the working session, extract newly declared coding guidelines or active project milestones, and automatically write persistent commits into user_preferences.md and project_highlights.md.", "增量主动反思：主协调代理对齐并剖析会话语境，梳理并提炼全新的软件架构处理规约与迭代成果，并自动合并记入持久化偏好与项目底座。"),
                        fontSize = 11.sp,
                        color = GraySystem,
                        lineHeight = 15.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    if (viewModel.isReflectingMemory) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .background(Color(0xFFF8FAFC), RoundedCornerShape(12.dp))
                                .padding(horizontal = 16.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = AccentTeal,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                t(viewModel.isChinese, "Distilling workspace thread state. Refactoring files...", "正在剖析会话增量并同步记忆底盘..."),
                                fontSize = 11.sp,
                                color = Color(0xFF475569),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    } else {
                        Button(
                            onClick = { viewModel.reflectMemoryFromThread() },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentTeal),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .testTag("sync_memory_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Sync icon", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(t(viewModel.isChinese, "REFLECT CURRENT THREAD INTO MEMORY", "立即进行增量主动反思语义提炼"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Section 1: Working Memory (Short-term Context buffer)
        item {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .background(Color(0xFFFEF3C7), RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🧠", fontSize = 12.sp)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        t(viewModel.isChinese, "Short-Term Working Memory", "短期工作缓存空间 (Context)"),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E293B)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, LightPanel)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = t(viewModel.isChinese, "Active Session Synopsis", "当前会话实时摘要 (Synopsis)"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF64748B)
                            )
                            Box(
                                modifier = Modifier
                                    .background(Color(0xFFECEFFE), RoundedCornerShape(6.dp))
                                    .clickable { viewModel.generateShortTermSynopsis() }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(t(viewModel.isChinese, "REGEN SYNOPSIS", "更新会话摘要"), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = AccentTeal)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFF8FAFC), RoundedCornerShape(10.dp))
                                .border(1.dp, LightPanel.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = viewModel.shortTermSynopsis,
                                fontSize = 11.sp,
                                color = Color(0xFF334155),
                                lineHeight = 16.sp,
                                style = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Divider(color = LightPanel.copy(alpha = 0.6f))

                        Spacer(modifier = Modifier.height(12.dp))

                        val activeBubbles = bubbles.filter { it.role == "user" || it.role == "model" }
                        val last20Bubbles = activeBubbles.takeLast(20)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = t(viewModel.isChinese, "Dialogue Tokens Buffer (${last20Bubbles.size} bubbles / ~ up to 20 window cap)", "滑动追踪缓存 (${last20Bubbles.size} 条对话卡片 / 上限 20 条)"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF64748B)
                            )
                            Text(
                                text = t(viewModel.isChinese, "ACTIVE BUFFER", "运行缓存正常"),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF10B981)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        if (last20Bubbles.isEmpty()) {
                            Text(
                                text = t(viewModel.isChinese, "Dialogue token track buffer is currently empty. Bubbles will populate as you exchange messages.", "对话池词元为空。当你与机器人消息互动时，缓冲窗口将实时追踪并更新。"),
                                fontSize = 11.sp,
                                color = GraySystem,
                                style = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace)
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                last20Bubbles.forEachIndexed { idx, bubble ->
                                    val rowBg = if (bubble.role == "user") Color(0xFFEDF4FC) else Color(0xFFF5EDFC)
                                    val rowLabel = if (bubble.role == "user") "USER" else "MODEL"
                                    val textSnip = if (bubble.text.length > 70) bubble.text.take(70) + "..." else bubble.text

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(rowBg, RoundedCornerShape(6.dp))
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "[Token ${idx + 1}]",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.LightGray
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "$rowLabel:",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (bubble.role == "user") Color(0xFF2563EB) else Color(0xFF9333EA)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = textSnip.replace("\n", " "),
                                            fontSize = 10.sp,
                                            color = Color(0xFF1E293B),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 3: Long-Term Memory (Persistent storage)
        item {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .background(Color(0xFFE0F2FE), RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("💾", fontSize = 12.sp)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        t(viewModel.isChinese, "Long-Term Memory Storage Files (SQLite)", "长期持久记忆账本档案件库 (SQLite)"),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E293B)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, LightPanel)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = t(viewModel.isChinese, "Direct Memory Ledger Editor", "原生长久偏好账本编辑器 (Direct Editor)"),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF64748B)
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        // File Selector Tabs
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val isPrefsSelected = selectedMemoryFile == "user_preferences.md"
                            Button(
                                onClick = { selectedMemoryFile = "user_preferences.md" },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isPrefsSelected) AccentTeal else Color(0xFFF1F5F9),
                                    contentColor = if (isPrefsSelected) Color.White else Color(0xFF475569)
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f).height(38.dp),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("用户的偏好行为.md", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }

                            val isProjsSelected = selectedMemoryFile == "project_highlights.md"
                            Button(
                                onClick = { selectedMemoryFile = "project_highlights.md" },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isProjsSelected) AccentTeal else Color(0xFFF1F5F9),
                                    contentColor = if (isProjsSelected) Color.White else Color(0xFF475569)
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f).height(38.dp),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("全局项目重点.md", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (editMode) {
                            OutlinedTextField(
                                value = inlineContentToEdit,
                                onValueChange = { inlineContentToEdit = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(260.dp)
                                    .testTag("memory_edit_box"),
                                textStyle = androidx.compose.ui.text.TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = Color(0xFF0F172A)
                                ),
                                shape = RoundedCornerShape(10.dp),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color(0xFFFCFDFE),
                                    unfocusedContainerColor = Color(0xFFFCFDFE),
                                    focusedIndicatorColor = AccentTeal
                                )
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { editMode = false },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).height(38.dp)
                                ) {
                                    Text(t(viewModel.isChinese, "Discard Changes", "放弃修改并清退"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }

                                Button(
                                    onClick = {
                                        viewModel.createNewFile(selectedMemoryFile, inlineContentToEdit)
                                        editMode = false
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = AccentTeal),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).height(38.dp).testTag("save_memory_file_btn")
                                ) {
                                    Text(t(viewModel.isChinese, "Save Ledger File", "保存修改并写入账本"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            val currentFileContent = if (selectedMemoryFile == "user_preferences.md") {
                                userPrefFile?.content ?: "Empty"
                            } else {
                                projectHighlightsFile?.content ?: "Empty"
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(200.dp)
                                    .background(Color(0xFFF8FAFC), RoundedCornerShape(10.dp))
                                    .border(1.dp, LightPanel.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                    .verticalScroll(rememberScrollState())
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = currentFileContent,
                                    fontSize = 10.sp,
                                    color = Color(0xFF334155),
                                    style = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace),
                                    lineHeight = 15.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedButton(
                                onClick = {
                                    inlineContentToEdit = currentFileContent
                                    editMode = true
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().height(38.dp).testTag("edit_memory_button"),
                                border = BorderStroke(1.dp, AccentTeal.copy(alpha = 0.6f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentTeal)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit file", modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(t(viewModel.isChinese, "EDIT MEMORY LEDGER FILE DIRECTLY", "手动直连编辑重构偏好账本文件"), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
