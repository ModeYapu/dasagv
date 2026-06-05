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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.StrokeCap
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
    var showCreateSessionDialog by remember { mutableStateOf(false) }
    var showHistorySidebar by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(TerminalBg) // Modern Bento Light BG
    ) {
        val isWideScreen = maxWidth > 600.dp

        if (isWideScreen) {
            // Adaptive Grid - Row partition for expanded landscape devices
            Row(modifier = Modifier.fillMaxSize()) {
                if (!viewModel.isSimplifiedUi) {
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
                }

                // Main body column
                Column(modifier = Modifier.weight(1f).imePadding()) {
                    if (!viewModel.isSimplifiedUi) {
                        TerminalHeader(
                            activeTabName = viewModel.activeTab,
                            isChinese = viewModel.isChinese,
                            onToggleLanguage = { viewModel.toggleLanguage() },
                            onHeaderClick = { showHistorySidebar = true }
                        )
                    }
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
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (!viewModel.isSimplifiedUi) {
                        Column {
                            Divider(color = LightPanel)
                            NavigationBar(
                                containerColor = Color.White,
                                tonalElevation = 8.dp
                            ) {
                                // Chat Item
                                NavigationBarItem(
                                    selected = viewModel.activeTab == "CHAT",
                                    onClick = { viewModel.activeTab = "CHAT" },
                                    label = { Text(t(viewModel.isChinese, "Chat", "智能对话"), fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                                    icon = { Icon(Icons.Default.Email, contentDescription = "Chat") },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = PrimaryCyan,
                                        selectedTextColor = PrimaryCyan,
                                        indicatorColor = Color(0xFFF1F5F9),
                                        unselectedIconColor = GraySystem,
                                        unselectedTextColor = GraySystem
                                    )
                                )


                                // Evolution Item
                                NavigationBarItem(
                                    selected = viewModel.activeTab == "EVOLUTION",
                                    onClick = { viewModel.activeTab = "EVOLUTION" },
                                    label = { Text(t(viewModel.isChinese, "Evolve", "智能进化"), fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                                    icon = { Icon(Icons.Default.Star, contentDescription = "Evolution") },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = PrimaryCyan,
                                        selectedTextColor = PrimaryCyan,
                                        indicatorColor = Color(0xFFF1F5F9),
                                        unselectedIconColor = GraySystem,
                                        unselectedTextColor = GraySystem
                                    )
                                )

                                // Settings Item
                                NavigationBarItem(
                                    selected = viewModel.activeTab == "SETTINGS",
                                    onClick = { viewModel.activeTab = "SETTINGS" },
                                    label = { Text(t(viewModel.isChinese, "Settings", "关于与设置"), fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                                    icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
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
                val density = androidx.compose.ui.platform.LocalDensity.current
                val isKeyboardOpen = WindowInsets.ime.getBottom(density) > 0

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .then(
                            if (isKeyboardOpen) {
                                Modifier.imePadding()
                            } else {
                                Modifier
                                    .navigationBarsPadding()
                                    .padding(bottom = innerPadding.calculateBottomPadding())
                            }
                        )
                ) {
                    if (!viewModel.isSimplifiedUi) {
                        TerminalHeader(
                            activeTabName = viewModel.activeTab,
                            isChinese = viewModel.isChinese,
                            onToggleLanguage = { viewModel.toggleLanguage() },
                            onHeaderClick = { showHistorySidebar = true }
                        )
                    }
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

        // New Chat Thread Dialog popup
        if (showCreateSessionDialog) {
            var newSessionTitle by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showCreateSessionDialog = false },
                title = {
                    Text(
                        text = t(viewModel.isChinese, "Start New Chat Thread", "开启新会话线程"),
                        color = Color(0xFF0F172A),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = t(viewModel.isChinese, "Enter a title for the new collaborative chat thread:", "请输入新协同对话线程的主题名称："),
                            color = GraySystem,
                            fontSize = 12.sp
                        )
                        OutlinedTextField(
                            value = newSessionTitle,
                            onValueChange = { newSessionTitle = it },
                            placeholder = { Text(t(viewModel.isChinese, "e.g. Kotlin Jetpack Compose tutorial", "智能协整项目方案开发..."), fontSize = 12.sp) },
                            modifier = Modifier.fillMaxWidth().testTag("new_session_title_input"),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.createSession(newSessionTitle)
                            viewModel.activeTab = "CHAT"
                            showCreateSessionDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryCyan),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("confirm_create_session")
                    ) {
                        Text(t(viewModel.isChinese, "Create", "开启"), color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCreateSessionDialog = false }) {
                        Text(t(viewModel.isChinese, "Cancel", "取消"), color = GraySystem)
                    }
                },
                containerColor = Color.White,
                shape = RoundedCornerShape(24.dp)
            )
        }

        // Animated Slide-Out Sidebar Drawer for Historical Sessions (triggered by clicking header title)
        AnimatedVisibility(
            visible = showHistorySidebar,
            enter = fadeIn(animationSpec = tween(250)) + slideInHorizontally(
                animationSpec = tween(250),
                initialOffsetX = { -it }
            ),
            exit = fadeOut(animationSpec = tween(200)) + slideOutHorizontally(
                animationSpec = tween(200),
                targetOffsetX = { -it }
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.4f))
                    .clickable { showHistorySidebar = false }
            ) {
                // Main drawer sheet
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(300.dp)
                        .background(Color.White, RoundedCornerShape(0.dp, 24.dp, 24.dp, 0.dp))
                        .clickable(enabled = false, onClick = {}) // prevent dismiss click through
                        .padding(bottom = 16.dp)
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Header info of historical drawer
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(Color(0xFFE0F2FE), RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.List,
                                        contentDescription = "Threads List",
                                        tint = Color(0xFF0284C7),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = t(viewModel.isChinese, "Collaborative Threads", "协同对话历史线程"),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1E293B)
                                )
                            }
                            IconButton(onClick = { showHistorySidebar = false }) {
                                Icon(Icons.Default.Close, contentDescription = "Close Drawer", tint = GraySystem, modifier = Modifier.size(18.dp))
                            }
                        }

                        Divider(color = LightPanel.copy(alpha = 0.5f))


                        val sessions by viewModel.chatSessions.collectAsStateWithLifecycle()
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(sessions) { s ->
                                val isActive = s.id == viewModel.activeSessionId
                                Card(
                                    onClick = {
                                        viewModel.selectSession(s.id)
                                        showHistorySidebar = false
                                    },
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isActive) Color(0xFFF0F9FF) else Color(0xFFF8FAFC)
                                    ),
                                    border = BorderStroke(1.dp, if (isActive) Color(0xFF0EA5E9) else LightPanel),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .background(if (isActive) Color(0xFF0284C7) else Color(0xFFE2E8F0), RoundedCornerShape(6.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Refresh,
                                                    contentDescription = "Session",
                                                    tint = if (isActive) Color.White else Color(0xFF64748B),
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = s.title,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isActive) Color(0xFF0284C7) else Color(0xFF1E293B),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${t(viewModel.isChinese, "Agent", "代理")}: ${s.selectedSubAgentId.replaceFirstChar { it.uppercase() }}",
                                                    fontSize = 10.sp,
                                                    color = GraySystem
                                                )
                                            }
                                        }

                                        IconButton(
                                            onClick = { viewModel.deleteSession(s.id) },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete Thread",
                                                tint = Color(0xFFEF4444).copy(alpha = 0.8f),
                                                modifier = Modifier.size(14.dp)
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
            "EVOLUTION" -> EvolutionTab(viewModel)
            "SETTINGS" -> SettingsTab(viewModel)
            else -> AgentChatTab(viewModel)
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
                modifier = Modifier.padding(bottom = 12.dp)
            )

            val menuItems = listOf(
                Triple("CHAT", t(isChinese, "AI Chat Hub", "智能对话中心"), Icons.Default.Email),
                Triple("EVOLUTION", t(isChinese, "Agent Evolution", "智能升级进化"), Icons.Default.Star),
                Triple("SETTINGS", t(isChinese, "Model Setup", "大语言模型设置"), Icons.Default.Settings)
            )

            menuItems.forEach { (tabId, label, icon) ->
                val isSelected = currentTab == tabId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) Color(0xFFE0F2FE) else Color.Transparent)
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
                        color = if (isSelected) Color(0xFF0284C7) else GraySystem,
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
    var chatSubTab by remember { mutableStateOf("CHAT") } // "CHAT", "GIT", "MCP", "PERFORMANCE", "SESSIONS", ...
    val scrollState = rememberScrollState()

    val allTabs = listOf(
        "CHAT" to t(viewModel.isChinese, "Console", "控制台"),
        "GIT" to t(viewModel.isChinese, "Git Sandbox", "沙盒与 Git"),
        "MCP" to t(viewModel.isChinese, "MCP Engine", "MCP 协同"),
        "PERFORMANCE" to t(viewModel.isChinese, "Perf Lab", "性能实验室"),
        "SESSIONS" to t(viewModel.isChinese, "Threads", "会话线程"),
        "MARKET" to t(viewModel.isChinese, "Skills", "工具市场"),
        "DELEGATION" to t(viewModel.isChinese, "Sprints", "智能冲刺"),
        "MEMORY" to t(viewModel.isChinese, "Memory", "记忆仓库")
    )

    val visibleTabs = if (viewModel.isSimplifiedUi) {
        allTabs.filter { it.first == "CHAT" }
    } else {
        allTabs
    }

    // Fallback safe routing
    LaunchedEffect(viewModel.isSimplifiedUi) {
        if (viewModel.isSimplifiedUi) {
            chatSubTab = "CHAT"
        } else if (visibleTabs.none { it.first == chatSubTab }) {
            chatSubTab = "CHAT"
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Mode control top bar switcher (Only visible in Expert Mode to maintain ultimate minimalism)
        if (!viewModel.isSimplifiedUi) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = t(viewModel.isChinese, "AI Workshop Studio", "AI 智能极简工作室"),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    Text(
                        text = t(viewModel.isChinese, "Expert Sandbox View (Unlocks advanced subsystems)", "专家全功能开发沙盒模式（展示深入日志底板）"),
                        fontSize = 11.sp,
                        color = Color(0xFF0D9488)
                    )
                }

                // Simple segment switcher pill
                Row(
                    modifier = Modifier
                        .background(Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                        .padding(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { if (!viewModel.isSimplifiedUi) viewModel.toggleSimplifiedUi() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (viewModel.isSimplifiedUi) Color.White else Color.Transparent,
                            contentColor = if (viewModel.isSimplifiedUi) Color(0xFF0284C7) else Color(0xFF475569)
                        ),
                        modifier = Modifier.height(28.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        shape = RoundedCornerShape(10.dp),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = if (viewModel.isSimplifiedUi) 1.dp else 0.dp)
                    ) {
                        Text(t(viewModel.isChinese, "Simplified", "精简模式"), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = { if (viewModel.isSimplifiedUi) viewModel.toggleSimplifiedUi() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (!viewModel.isSimplifiedUi) Color.White else Color.Transparent,
                            contentColor = if (!viewModel.isSimplifiedUi) Color(0xFF0D9488) else Color(0xFF475569)
                        ),
                        modifier = Modifier.height(28.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        shape = RoundedCornerShape(10.dp),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = if (!viewModel.isSimplifiedUi) 1.dp else 0.dp)
                    ) {
                        Text(t(viewModel.isChinese, "Expert", "专家面板"), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Horizontal secondary navigation bar for Chat system modes (only visible in Expert Mode)
        if (!viewModel.isSimplifiedUi) {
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
                    visibleTabs.forEach { (tabId, label) ->
                        val isSelected = chatSubTab == tabId
                        Button(
                            onClick = { chatSubTab = tabId },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSelected) Color.White else Color.Transparent,
                                contentColor = if (isSelected) Color(0xFF0284C7) else Color(0xFF475569)
                            ),
                            modifier = Modifier
                                .height(36.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            shape = RoundedCornerShape(12.dp),
                            elevation = ButtonDefaults.buttonElevation(
                                defaultElevation = if (isSelected) 1.dp else 0.dp
                            )
                        ) {
                            val icon = when (tabId) {
                                "CHAT" -> Icons.Default.Build
                                "GIT" -> Icons.Default.Share
                                "MCP" -> Icons.Default.Refresh
                                "PERFORMANCE" -> Icons.Default.Star
                                "SESSIONS" -> Icons.Default.List
                                "MARKET" -> Icons.Default.ShoppingCart
                                "DELEGATION" -> Icons.Default.Send
                                else -> Icons.Default.Info
                            }
                            Icon(icon, contentDescription = tabId, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Switcher between Sub-Tabs
        Box(modifier = Modifier.weight(1f)) {
            when (chatSubTab) {
                "CHAT" -> AgentChatConsolePanel(viewModel, onNavigateToTab = { chatSubTab = it })
                "GIT" -> GitStudioTab(viewModel)
                "MCP" -> McpRouterTab(viewModel)
                "PERFORMANCE" -> PerformanceLabTab(viewModel)
                "SESSIONS" -> SessionEnginePanel(viewModel)
                "MARKET" -> SkillsMarketPanel(viewModel)
                "DELEGATION" -> SubAgentDelegationPanel(viewModel)
                "MEMORY" -> MemoryVaultPanel(viewModel)
            }
        }
    }
}

@Composable
fun InteractivePlanBoard(viewModel: WorkstationViewModel) {
    var showBoardDetails by remember(viewModel.isSimplifiedUi) { mutableStateOf(!viewModel.isSimplifiedUi) }
    var newStepInput by remember { mutableStateOf("") }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (viewModel.isPlanModeEnabled) Color(0xFFF0F9FF) else Color(0xFFF8FAFC)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (viewModel.isPlanModeEnabled) Color(0xFF0EA5E9) else LightPanel
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.List,
                        contentDescription = "Plan Mode",
                        tint = if (viewModel.isPlanModeEnabled) Color(0xFF0284C7) else GraySystem,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = t(viewModel.isChinese, "Developer Planning Board", "智能开发规划看板"),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (viewModel.isPlanModeEnabled) Color(0xFF0369A1) else Color(0xFF1E293B)
                    )
                    if (viewModel.isPlanModeEnabled) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .background(Color(0xFF0EA5E9), RoundedCornerShape(4.dp))
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = t(viewModel.isChinese, "PLAN MODE", "规划模式"),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Plan Mode Activation Toggle
                    Text(
                        text = t(viewModel.isChinese, "Active", "开启规划"),
                        fontSize = 10.sp,
                        color = GraySystem,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                    Switch(
                        checked = viewModel.isPlanModeEnabled,
                        onCheckedChange = { viewModel.togglePlanMode() },
                        modifier = Modifier.scale(0.6f).testTag("plan_mode_switch")
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(
                        onClick = { showBoardDetails = !showBoardDetails },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = if (showBoardDetails) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = "Toggle Details",
                            tint = GraySystem,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Expandable details section
            AnimatedVisibility(visible = showBoardDetails) {
                Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    if (viewModel.isPlanModeEnabled) {
                        val steps = viewModel.currentPlanSteps
                        val total = steps.size
                        val completed = steps.count { it.isCompleted }
                        val progress = if (total > 0) completed.toFloat() / total else 0f

                        // Progress Row
                        if (total > 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = t(viewModel.isChinese, "Milestone Progress ($completed/$total)", "里程碑进度 ($completed/$total)"),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0369A1)
                                )
                                Text(
                                    text = "${(progress * 100).toInt()}%",
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = Color(0xFF0369A1)
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                                    .height(4.dp),
                                color = Color(0xFF0EA5E9),
                                trackColor = Color(0xFFE0F2FE),
                                strokeCap = StrokeCap.Round
                            )
                        }

                        if (steps.isEmpty()) {
                            Text(
                                text = t(
                                    viewModel.isChinese,
                                    "No plan steps generated yet. Describe what you'd like to code and send it, and the Agent will build a custom milestone checklist for you here, or add steps manually below.",
                                    "暂无已生成的开发规划步骤。请在下方输入框描述你的开发目标并发送，Agent 将在此为你生成可交互的里程碑规划，你也可以在下方手动创建。"
                                ),
                                fontSize = 11.sp,
                                color = GraySystem,
                                style = androidx.compose.ui.text.TextStyle(lineHeight = 16.sp),
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        } else {
                            // Step checklist
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                steps.forEach { step ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                color = if (step.isCompleted) Color(0xFFF1F5F9).copy(alpha = 0.5f) else Color.White,
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = step.isCompleted,
                                            onCheckedChange = { viewModel.togglePlanStep(step.index) },
                                            modifier = Modifier.size(24.dp).scale(0.85f)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "${step.index}. ${step.text}",
                                            fontSize = 11.sp,
                                            fontWeight = if (step.isCompleted) FontWeight.Normal else FontWeight.Medium,
                                            color = if (step.isCompleted) GraySystem else Color(0xFF1E293B),
                                            style = androidx.compose.ui.text.TextStyle(
                                                textDecoration = if (step.isCompleted) androidx.compose.ui.text.style.TextDecoration.LineThrough else null
                                            ),
                                            modifier = Modifier.weight(1f)
                                        )
                                        
                                        // Execute step developer actions
                                        IconButton(
                                            onClick = {
                                                viewModel.chatInput = t(
                                                    viewModel.isChinese,
                                                    "Please implement Step ${step.index}: ${step.text}",
                                                    "请帮我开发完成 步骤 ${step.index}: ${step.text}"
                                                )
                                                viewModel.sendMessage()
                                            },
                                            modifier = Modifier.size(24.dp),
                                            enabled = !viewModel.isGenerating
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PlayArrow,
                                                contentDescription = "Execute Step",
                                                tint = Color(0xFF0284C7),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        
                                        IconButton(
                                            onClick = { viewModel.removePlanStep(step.index) },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Remove Step",
                                                tint = Color(0xFFEF4444).copy(alpha = 0.7f),
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Add manual custom step fields
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .background(Color.White, RoundedCornerShape(10.dp))
                                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextField(
                                value = newStepInput,
                                onValueChange = { newStepInput = it },
                                placeholder = {
                                    Text(
                                        text = t(viewModel.isChinese, "Add custom step...", "手动添加规划步骤..."),
                                        fontSize = 11.sp,
                                        color = GraySystem
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                colors = TextFieldDefaults.colors(
                                    focusedTextColor = Color(0xFF1E293B),
                                    unfocusedTextColor = Color(0xFF1E293B),
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent
                                ),
                                singleLine = true
                            )
                            IconButton(
                                onClick = {
                                    if (newStepInput.isNotBlank()) {
                                        viewModel.addPlanStep(newStepInput)
                                        newStepInput = ""
                                    }
                                },
                                modifier = Modifier
                                    .size(28.dp)
                                    .background(Color(0xFFE0F2FE), CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add Step",
                                    tint = Color(0xFF0284C7),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        // Toolbar
                        if (total > 0) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { viewModel.clearPlan() },
                                    modifier = Modifier.height(28.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) {
                                    Text(
                                        text = t(viewModel.isChinese, "Clear Plan", "清空规划"),
                                        fontSize = 11.sp,
                                        color = Color(0xFFEF4444)
                                    )
                                }
                                
                                val allCompleted = steps.all { it.isCompleted }
                                if (allCompleted) {
                                    Text(
                                        text = t(viewModel.isChinese, "🎉 All Steps Done!", "🎉 所有里程碑全部开发完成！"),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF10B981)
                                    )
                                }
                            }
                        }

                    } else {
                        Text(
                            text = t(
                                viewModel.isChinese,
                                "Planning Mode is currently disabled. Toggle the switch to activate full step-by-step programming structure.",
                                "当前已禁用开发规划模式。开启右上角开关，即可让 AI 辅助设计完整的阶段性开发计划并逐步执行。"
                            ),
                            fontSize = 11.sp,
                            color = GraySystem,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AgentChatConsolePanel(viewModel: WorkstationViewModel, onNavigateToTab: (String) -> Unit = {}) {
    val bubbles by viewModel.chatBubbles.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val activeSession = viewModel.activeSession
    
    LaunchedEffect(bubbles, viewModel.isGenerating) {
        if (bubbles.isNotEmpty()) {
            listState.animateScrollToItem(bubbles.lastIndex)
        }
    }
    
    Column(modifier = Modifier.fillMaxSize()) {
        // Status Row (Current subagent name and skills indicators)
        if (!viewModel.isSimplifiedUi) {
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
                                .background(Color(0xFFE0F2FE), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(currentAgent?.avatarLabel ?: "ARC", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0284C7))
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
                    
                    // Show installed or configured skills count and turn counter
                    val skillCount = activeSession?.enabledSkillsCsv?.split(",")?.filter { it.isNotBlank() }?.size ?: 0
                    val turnsCount = bubbles.count { it.role == "user" }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = t(viewModel.isChinese, "$turnsCount Turns", "$turnsCount 轮会话"),
                            color = Color(0xFF0369A1),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier
                                .background(Color(0xFFE0F2FE), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
        
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .border(1.dp, LightPanel, RoundedCornerShape(24.dp))
                .background(Color.White)
                .padding(12.dp)
        ) {
            if (bubbles.isEmpty()) {
                if (viewModel.isSimplifiedUi) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .background(Color(0xFFF1F5F9), RoundedCornerShape(16.dp))
                                .clickable { viewModel.toggleSimplifiedUi() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Email,
                                contentDescription = "AILogo",
                                tint = PrimaryCyan,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = t(viewModel.isChinese, "AI Workshop Chat", "AI 智能简易对话区"),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E293B)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = t(
                                viewModel.isChinese,
                                "Type your message below to start instant communication with the AI companion.",
                                "在下方直接键入任何问题，系统将迅速开启极简智能对话状态。"
                            ),
                            fontSize = 11.sp,
                            color = GraySystem,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(max = 280.dp)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .background(Color(0xFFE0F2FE), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Build,
                                contentDescription = "Welcome Logo",
                                tint = Color(0xFF0284C7),
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = t(viewModel.isChinese, "Welcome to AI Studio Workshop!", "欢迎来到 AI 智能协同开发工坊！"),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = t(viewModel.isChinese, 
                                    "Interact with professional sub-agents specialized via your tool plugins.",
                                    "结合协同子代理与加载的系统特定知识模组插件，开展高效开发。"
                                ),
                                fontSize = 11.sp,
                                color = GraySystem,
                                textAlign = TextAlign.Center
                            )
                        }

                        // Onboarding interactive instructions checklist
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = t(viewModel.isChinese, "⚡ INTERACTIVE FIRST-RUN COFACTOR MAP", "⚡ 极速新手探险地图（点击直接开始）"),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0284C7)
                                )
                                
                                // Item 1: Navigate to SESSIONS (only shown in Expert mode)
                                if (!viewModel.isSimplifiedUi) {
                                    Card(
                                        onClick = { onNavigateToTab("SESSIONS") },
                                        colors = CardDefaults.cardColors(containerColor = Color.White),
                                        border = BorderStroke(1.dp, Color(0xFFF1F5F9)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(20.dp)
                                                        .background(Color(0xFFE0F2FE), CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text("1", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0284C7))
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Column {
                                                    Text(
                                                        text = t(viewModel.isChinese, "Spawn specialized sub-agents", "查看/激活多线程子代理"),
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFF1E293B)
                                                    )
                                                    Text(text = t(viewModel.isChinese, "Create chat sessions with models", "点击翻页至 Threads 选项卡以自选模型架构"), fontSize = 9.sp, color = GraySystem)
                                                }
                                            }
                                            Icon(Icons.Default.PlayArrow, contentDescription = "Go", modifier = Modifier.size(12.dp), tint = Color(0xFF0284C7))
                                        }
                                    }
                                }

                                // Item 2: Navigate to MARKET
                                Card(
                                    onClick = { onNavigateToTab("MARKET") },
                                    colors = CardDefaults.cardColors(containerColor = Color.White),
                                    border = BorderStroke(1.dp, Color(0xFFF1F5F9)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .background(Color(0xFFECFDF5), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("2", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = AccentTeal)
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text(
                                                    text = t(viewModel.isChinese, "Load guidelines in Market tab", "装载特定提示词规约"),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF1E293B)
                                                )
                                                Text(text = t(viewModel.isChinese, "Inject custom tools & skill libraries", "点击翻页至 Skills 载入安全和格式约束插件"), fontSize = 9.sp, color = GraySystem)
                                            }
                                        }
                                        Icon(Icons.Default.PlayArrow, contentDescription = "Go", modifier = Modifier.size(12.dp), tint = AccentTeal)
                                    }
                                }

                                // Item 3: Direct to Presets
                                Card(
                                    onClick = { /* Direct to scroll presets below */ },
                                    colors = CardDefaults.cardColors(containerColor = Color.White),
                                    border = BorderStroke(1.dp, Color(0xFFF1F5F9)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .background(Color(0xFFFFF7ED), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("3", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFEA580C))
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text(
                                                    text = t(viewModel.isChinese, "Tap presets down below to start", "一键装填快速开发咒语"),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF1E293B)
                                                )
                                                Text(text = t(viewModel.isChinese, "Ready to submit your first test", "立即点击下方预设一键填入输入框，开箱即用"), fontSize = 9.sp, color = GraySystem)
                                            }
                                        }
                                        Icon(Icons.Default.Check, contentDescription = "Action Ready", modifier = Modifier.size(12.dp), tint = Color(0xFFEA580C))
                                    }
                                }
                            }
                        }

                        // Interactive quick starter prompt cards
                        Text(
                            text = t(viewModel.isChinese, "💡 TAP QUICK PRESETS", "💡 快速预设指令（点击一键载入）"),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = GraySystem,
                            modifier = Modifier.align(Alignment.Start)
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val presets = listOf(
                                Triple(
                                    t(viewModel.isChinese, "🎨 Design Beautiful UI Card", "🎨 编写卡片式 Compose 布局"),
                                    "Create a stylish Material Design 3 card layout with energetic gradient background, high-contrast title typography, stateful touch counters, and smooth item entering transitions.",
                                    Color(0xFFEFF6FF)
                                ),
                                Triple(
                                    t(viewModel.isChinese, "🛠️ Setup Local Storage System", "🛠️ 初始化本地数据库存储"),
                                    "Deploy a standardized clean Jetpack Compose persistence layer using local state flow, showing me how code-isolation handles write operations.",
                                    Color(0xFFECFDF5)
                                ),
                                Triple(
                                    t(viewModel.isChinese, "🚀 Audit App Bottlenecks", "🚀 大数据与算法性能调优"),
                                    "Analyze current Kotlin workstation codes to identify performance hot spots, rendering overhead, or memory consumption cycles with concrete optimization steps.",
                                    Color(0xFFFFF7ED)
                                )
                            )

                            presets.forEach { (title, prompt, color) ->
                                Card(
                                    onClick = {
                                        viewModel.chatInput = prompt
                                    },
                                    colors = CardDefaults.cardColors(containerColor = color),
                                    border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.5f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("preset_" + title.take(6))
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(prompt, fontSize = 10.sp, color = Color(0xFF475569), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(bubbles) { bubble ->
                        ChatBubbleRow(bubble, viewModel)
                    }
                }
            }

            // Floating Expert Mode switcher in Simplified view (stacked on top of LazyColumn/Empty onboarding)
            if (viewModel.isSimplifiedUi) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .zIndex(10f)
                        .padding(top = 8.dp, end = 8.dp)
                        .background(Color(0xFFF1F5F9).copy(alpha = 0.95f), RoundedCornerShape(12.dp))
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                        .clickable { viewModel.toggleSimplifiedUi() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("floating_expert_toggle"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Switch to Expert Mode",
                            tint = Color(0xFF64748B),
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = t(viewModel.isChinese, "Expert Mode", "专家模式"),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF475569)
                        )
                    }
                }
            }
        }

        if (!viewModel.isSimplifiedUi) {
            // Chat Input Bar Fast Action Toolbar
            Spacer(modifier = Modifier.height(10.dp))
            
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Horizontal scrollable quick preset guide tags
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val fastPrompts = listOf(
                        t(viewModel.isChinese, "🔍 Audit Code", "🔍 智能审核") to "Standardized secure audit. Please check my active workbench for performance hot spots or hidden memory leaks.",
                        t(viewModel.isChinese, "🏗️ Compose Style", "🏗️ 样式重构") to "Let us refine this Jetpack Compose layout using dynamic Material 3 design tokens, clean edge-to-edge structural margins, and elegant custom borders.",
                        t(viewModel.isChinese, "⚡ Fast Test", "⚡ JVM 测试") to "Generate targeted local unit tests using Robolectric and Roborazzi to verify correct rendering outputs.",
                        t(viewModel.isChinese, "🐛 Fix syntax", "🐛 语法修复") to "Explain current workstation error lists and write a robust, modular correction solution."
                    )
                    
                    fastPrompts.forEach { (label, prompt) ->
                        AssistChip(
                            onClick = { viewModel.chatInput = prompt },
                            label = { Text(label, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF334155)) },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = Color(0xFFF1F5F9),
                                labelColor = Color(0xFF334155)
                            ),
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(24.dp)
                        )
                    }
                }
                
                Spacer(modifier = Modifier.width(8.dp))
                
                // Clear history button with confirmation dialog
                var showClearDialog by remember { mutableStateOf(false) }
                
                if (showClearDialog) {
                    AlertDialog(
                        onDismissRequest = { showClearDialog = false },
                        title = {
                            Text(
                                text = t(viewModel.isChinese, "Reset Conversation Thread?", "清除当前控制台对话历史？"),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                        },
                        text = {
                            Text(
                                text = t(viewModel.isChinese, 
                                    "All active logs, context archives, and model outputs under this thread will be permanently cleared from local SQLite.", 
                                    "此工作区开发线程的所有消息记录将永久从本地 SQLite 数据库抹除（此操作不可逆）。"
                                ),
                                fontSize = 12.sp,
                                color = Color(0xFF475569)
                            )
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    viewModel.clearChat()
                                    showClearDialog = false
                                }
                            ) {
                                Text(
                                    text = t(viewModel.isChinese, "Wipe Workspace Chat", "彻底清空"),
                                    color = Color(0xFFEF4444),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showClearDialog = false }) {
                                Text(t(viewModel.isChinese, "Cancel", "放弃"), fontSize = 12.sp)
                            }
                        },
                        containerColor = Color.White,
                        shape = RoundedCornerShape(16.dp)
                    )
                }
                
                IconButton(
                    onClick = { showClearDialog = true },
                    modifier = Modifier
                        .size(26.dp)
                        .background(Color(0xFFFEE2E2), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Clear Chat history",
                        tint = Color(0xFFEF4444),
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            // Live pipelines status indicator line
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val currentAgent = viewModel.availableSubAgents.find { it.id == (activeSession?.selectedSubAgentId ?: "orchestrator") }
                val isGenerating = viewModel.isGenerating
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val dotColor = if (isGenerating) Color(0xFFF59E0B) else Color(0xFF10B981)
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(dotColor, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isGenerating) {
                            t(viewModel.isChinese, 
                                "Subagent pipeline: ${currentAgent?.name ?: "Orchestrator"} is thinking & auditing code...", 
                                "协同子代理管线: [${currentAgent?.name ?: t(viewModel.isChinese, "Orchestrator", "全局协调器")}] 正在处理审计中..."
                            )
                        } else {
                            t(viewModel.isChinese, 
                                "Subagent pipeline: ${currentAgent?.name ?: "Orchestrator"} is active", 
                                "协同子代理管线: [${currentAgent?.name ?: t(viewModel.isChinese, "Orchestrator", "全局协调器")}] 已就绪"
                            )
                        },
                        fontSize = 10.sp,
                        color = if (isGenerating) Color(0xFFD97706) else GraySystem,
                        fontWeight = FontWeight.Bold
                    )
                }
                
                if (activeSession != null && activeSession.enabledSkillsCsv.isNotBlank()) {
                    val numSkills = activeSession.enabledSkillsCsv.split(",").filter { it.isNotBlank() }.size
                    Text(
                        text = t(viewModel.isChinese, "⏱️ $numSkills Skill Rules Active", "⏱️ $numSkills 组开发规约生效中"),
                        fontSize = 9.sp,
                        color = AccentTeal,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Chat Input Bar
        Spacer(modifier = Modifier.height(4.dp))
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
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (viewModel.chatInput.isNotBlank() && !viewModel.isGenerating) {
                            viewModel.sendMessage()
                        }
                    }
                )
            )
            if (viewModel.isGenerating) {
                IconButton(
                    onClick = { viewModel.stopGeneration() },
                    modifier = Modifier
                        .size(44.dp)
                        .background(Color(0xFFEF4444), CircleShape)
                        .testTag("stop_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Stop Generation",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                IconButton(
                    onClick = { viewModel.sendMessage() },
                    modifier = Modifier
                        .size(44.dp)
                        .background(PrimaryCyan, CircleShape)
                        .testTag("submit_button"),
                    enabled = !viewModel.isGenerating
                ) {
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
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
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
                                    containerColor = if (isAgentSelected) Color(0xFFE0F2FE) else Color(0xFFF8FAFC)
                                ),
                                border = BorderStroke(1.dp, if (isAgentSelected) Color(0xFF0EA5E9) else LightPanel),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.width(160.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(agent.name, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (isAgentSelected) Color(0xFF0284C7) else Color(0xFF0F172A))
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
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(skill.name, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        if (skill.id.startsWith("custom_skill_")) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = t(viewModel.isChinese, "CUSTOM", "自定义"),
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF0369A1),
                                                modifier = Modifier
                                                    .background(Color(0xFFE0F2FE), RoundedCornerShape(4.dp))
                                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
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
                    containerColor = if (isActive) Color(0xFFE0F2FE) else Color.White
                ),
                border = BorderStroke(1.dp, if (isActive) Color(0xFF0EA5E9) else LightPanel),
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
                                .background(if (isActive) Color(0xFF0284C7) else Color(0xFFF1F5F9), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Thread", tint = if (isActive) Color.White else Color(0xFF475569), modifier = Modifier.size(16.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(sess.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (isActive) Color(0xFF0284C7) else Color(0xFF0F172A))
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
    var marketTab by remember { mutableStateOf("PUBLIC") } // "PUBLIC", "CUSTOM"
    var searchQuery by remember { mutableStateOf("") }
    
    // Dialog States for Custom Skills
    var showCreateDialog by remember { mutableStateOf(false) }
    val editingSkillState = remember { mutableStateOf<com.example.ui.viewmodel.SkillItem?>(null) }
    
    var skillIdInput by remember { mutableStateOf("") }
    var skillNameInput by remember { mutableStateOf("") }
    var skillCategoryInput by remember { mutableStateOf("") }
    var skillDescInput by remember { mutableStateOf("") }
    var skillPromptInput by remember { mutableStateOf("") }

    // Pre-fill form on show edit dialog
    val currentEditing = editingSkillState.value
    LaunchedEffect(currentEditing) {
        if (currentEditing != null) {
            skillIdInput = currentEditing.id
            skillNameInput = currentEditing.name
            skillCategoryInput = currentEditing.category
            skillDescInput = currentEditing.description
            skillPromptInput = currentEditing.detailedPrompt
        } else {
            skillIdInput = "custom_skill_" + System.currentTimeMillis().toString().takeLast(6)
            skillNameInput = ""
            skillCategoryInput = "Custom"
            skillDescInput = ""
            skillPromptInput = ""
        }
    }

    val filteredPredefined = remember(searchQuery, viewModel.availableSkills) {
        viewModel.availableSkills.filter { !it.id.startsWith("custom_skill_") }.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
            it.description.contains(searchQuery, ignoreCase = true) ||
            it.category.contains(searchQuery, ignoreCase = true)
        }
    }

    val customSkillsList = viewModel.customSkills

    Column(modifier = Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Upper Title Header Card
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, LightPanel),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (marketTab == "PUBLIC") t(viewModel.isChinese, "Official Sandbox Skills Mart", "官方开源沙盒模组市场") else t(viewModel.isChinese, "Developer Custom Skill Workshop", "本地自定义设计工坊"),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (marketTab == "PUBLIC") 
                                t(viewModel.isChinese, "Download plugins to upgrade sub-agents capability rules dynamically.", "装载公共模组插件，赋予各协同子代理深度语言处理与软件重构开发规约。") 
                            else 
                                t(viewModel.isChinese, "Formulate custom guidelines and compile system prompt injections for the agent.", "自行编制自定义算法规约与指令，以注入核心协调大模型，完美对齐特定开发流。"),
                            fontSize = 11.sp,
                            color = GraySystem
                        )
                    }
                }
            }
        }

        // Sub-Tab Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                "PUBLIC" to t(viewModel.isChinese, "Public Market (官方公共模组)", "官方公共模组"),
                "CUSTOM" to t(viewModel.isChinese, "Custom Studio (自定义工坊)", "自定义工坊")
            ).forEach { (tabId, label) ->
                val isSelected = marketTab == tabId
                Button(
                    onClick = { marketTab = tabId },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) Color.White else Color.Transparent,
                        contentColor = if (isSelected) Color(0xFF0284C7) else Color(0xFF475569)
                    ),
                    modifier = Modifier.weight(1f).height(32.dp),
                    contentPadding = PaddingValues(0.dp),
                    shape = RoundedCornerShape(10.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = if (isSelected) 1.dp else 0.dp)
                ) {
                    Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (marketTab == "PUBLIC") {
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
                items(filteredPredefined) { skill ->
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
                            
                            // Guideline injection preview
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFF8FAFC), RoundedCornerShape(8.dp))
                                    .padding(8.dp)
                            ) {
                                Column {
                                    Text(
                                        text = t(viewModel.isChinese, "SYSTEM PROMPT INJECTION RULES:", "注入大语言模型指令系统规约："),
                                        fontSize = 8.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF475569)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = skill.detailedPrompt,
                                        fontSize = 10.sp,
                                        color = Color(0xFF334155),
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(4.dp))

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
                                        containerColor = if (isInstalled) Color(0xFFFEE2E2) else Color(0xFFE0F2FE),
                                        contentColor = if (isInstalled) Color(0xFFEF4444) else Color(0xFF0284C7)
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
        } else {
            // CUSTOM STUDIO
            
            // "Create Custom Developer Skill" trigger button
            Card(
                onClick = {
                    editingSkillState.value = null
                    showCreateDialog = true
                },
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE0F2FE)),
                border = BorderStroke(1.dp, Color(0xFF0EA5E9)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("btn_trigger_custom_skill")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add Skill",
                        tint = Color(0xFF0369A1),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = t(viewModel.isChinese, "Design & Embed New Custom AI Skill", "规划并创建自定义 AI 技能插件"),
                        color = Color(0xFF0369A1),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (customSkillsList.isEmpty()) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(32.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Empty Custom",
                            tint = Color.LightGray,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = t(viewModel.isChinese, "Custom Skill Workshop Empty", "自定义开发技能库暂无数据"),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF475569)
                        )
                        Text(
                            text = t(
                                viewModel.isChinese,
                                "In the customizable programming sandbox, you can define your own rules (e.g. logging scopes, lint strictness, architectural patterns) and inject them directly into the core AI's brain context stream.",
                                "在这里设计你的敏捷开发模组（如专有调试器、个性化编程日志注释器等），你录入的规约指令将在运行时即时注入后台大模型，成为特定工作流的编译约束条件。"
                            ),
                            fontSize = 11.sp,
                            color = GraySystem,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            style = androidx.compose.ui.text.TextStyle(lineHeight = 16.sp)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(customSkillsList) { skill ->
                        val isSessionArmed = viewModel.activeSession?.enabledSkillsCsv?.split(",")?.contains(skill.id) == true
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.dp, if (isSessionArmed) Color(0xFF0EA5E9) else LightPanel),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(skill.name, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
                                        Text(
                                            text = "ID: ${skill.id}",
                                            fontSize = 9.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = GraySystem
                                        )
                                    }
                                    Text(
                                        text = skill.category,
                                        fontSize = 9.sp,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier
                                            .background(Color(0xFFEBF8FF), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                            .align(Alignment.Top)
                                    )
                                }
                                Text(skill.description, fontSize = 11.sp, color = Color(0xFF475569))
                                
                                // SYSTEM INSTRUCTION PREVIEW
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFFF8FAFC), RoundedCornerShape(8.dp))
                                        .padding(10.dp)
                                ) {
                                    Column {
                                        Text(
                                            text = t(viewModel.isChinese, "INJECTED GUIDELINE INSTRUCTIONS:", "大语言模型注入指示核心规约："),
                                            fontSize = 8.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF64748B)
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = skill.detailedPrompt,
                                            fontSize = 11.sp,
                                            color = Color(0xFF334155),
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    // Session State switch (Instantly arm/disarm)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Switch(
                                            checked = isSessionArmed,
                                            onCheckedChange = { viewModel.toggleSessionSkill(skill.id) },
                                            modifier = Modifier.scale(0.7f)
                                        )
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Text(
                                            text = if (isSessionArmed) t(viewModel.isChinese, "ACTIVE IN THREAD", "此工作流会话已赋能") else t(viewModel.isChinese, "NOT ACTIVE", "此会话未赋能"),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSessionArmed) Color(0xFF10B981) else GraySystem
                                        )
                                    }

                                    // Action bar
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        IconButton(
                                            onClick = {
                                                editingSkillState.value = skill
                                                showCreateDialog = true
                                            },
                                            modifier = Modifier
                                                .size(28.dp)
                                                .background(Color(0xFFF1F5F9), RoundedCornerShape(6.dp))
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Edit Custom",
                                                tint = Color(0xFF475569),
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { viewModel.eraseCustomSkill(skill.id) },
                                            modifier = Modifier
                                                .size(28.dp)
                                                .background(Color(0xFFFEE2E2), RoundedCornerShape(6.dp))
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete Custom",
                                                tint = Color(0xFFEF4444),
                                                modifier = Modifier.size(14.dp)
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
    }

    // Modal dialogue container for Creating/Editing dynamic skills
    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = {
                Text(
                    text = if (editingSkillState.value != null) t(viewModel.isChinese, "Edit Custom AI Skill Definition", "修改自定义 AI 规约技能参数") else t(viewModel.isChinese, "Formulate New Custom AI Skill", "编制全新自定义 AI 安全规约技能"),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(t(viewModel.isChinese, "Skill Custom Identifier (Unique ID)", "技能安全代码标识符 (必须英文/唯一标识)"), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    OutlinedTextField(
                        value = skillIdInput,
                        onValueChange = { skillIdInput = it.filter { c -> c.isLetterOrDigit() || c == '_' }.lowercase() },
                        placeholder = { Text("e.g. logger_booster") },
                        enabled = editingSkillState.value == null, // ID cannot be updated after provisioning
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp)
                    )

                    Text(t(viewModel.isChinese, "Skill Descriptive Label (Name)", "工具模组对外显示名称"), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    OutlinedTextField(
                        value = skillNameInput,
                        onValueChange = { skillNameInput = it },
                        placeholder = { Text("e.g. Custom Log Decorator") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp)
                    )

                    Text(t(viewModel.isChinese, "Category", "工具门类分组"), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    OutlinedTextField(
                        value = skillCategoryInput,
                        onValueChange = { skillCategoryInput = it },
                        placeholder = { Text("e.g. Logging, Framework") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp)
                    )

                    Text(t(viewModel.isChinese, "Brief Description", "一句话效能摘要描述"), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    OutlinedTextField(
                        value = skillDescInput,
                        onValueChange = { skillDescInput = it },
                        placeholder = { Text("Describe what this prompt guideline enforces...") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 2,
                        shape = RoundedCornerShape(10.dp)
                    )

                    Text(t(viewModel.isChinese, "LLM Instruction Prompt (Rule List)", "注入大模型的系统提示词规约 (Rules List)"), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    OutlinedTextField(
                        value = skillPromptInput,
                        onValueChange = { skillPromptInput = it },
                        placeholder = { Text("Instruct the LLM what it must enforce when this skill is armed...") },
                        modifier = Modifier.fillMaxWidth().height(120.dp),
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (skillIdInput.isNotBlank() && skillNameInput.isNotBlank() && skillPromptInput.isNotBlank()) {
                            viewModel.saveCustomSkill(
                                com.example.ui.viewmodel.SkillItem(
                                    id = skillIdInput,
                                    name = skillNameInput,
                                    description = skillDescInput,
                                    category = skillCategoryInput,
                                    author = "Local User",
                                    downloads = "Active Workspace",
                                    detailedPrompt = skillPromptInput
                                )
                            )
                            showCreateDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(t(viewModel.isChinese, "Deploy Skill", "测试并部署到沙盒"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text(t(viewModel.isChinese, "Cancel", "取消"), color = GraySystem)
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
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
fun ChatBubbleRow(bubble: ChatBubble, viewModel: WorkstationViewModel) {
    val bubbles by viewModel.chatBubbles.collectAsStateWithLifecycle()
    val isChinese = viewModel.isChinese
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
            // Model attribution tag (hidden in simplified mode for cleaner layout)
            if (!isUser && !viewModel.isSimplifiedUi) {
                Text(
                    text = if (isThinking) t(isChinese, "Core Routing Engine", "主协调路由核心") else bubble.modelName,
                    color = GraySystem,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
                )
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = when {
                        isUser -> Color(0xFFE0F2FE)     // Pastel Sky Blue background
                        isThinking -> Color(0xFFF1F5F9) // Light Slate background
                        else -> Color(0xFFD1E1FF)       // Pastel Azure Blue background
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
                            val thinkingMsg = if (isChinese) {
                                when (bubble.text) {
                                    "Evaluating workspace parameters with sub-agents..." -> "正在评估并分析工作区子代理环境..."
                                    else -> bubble.text
                                }
                            } else {
                                bubble.text
                            }
                            Text(
                                text = thinkingMsg,
                                color = AccentTeal,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    } else {
                        var isCollapsed by remember(bubble.id, viewModel.isSimplifiedUi, bubbles.size) {
                            mutableStateOf(
                                viewModel.isSimplifiedUi && 
                                bubble.text.length > 350 && 
                                bubble.id != bubbles.lastOrNull()?.id
                            )
                        }
                        val displayedText = if (isCollapsed) bubble.text.take(250) + "..." else bubble.text
                        Column {
                            androidx.compose.foundation.text.selection.SelectionContainer {
                                RichMarkdownViewer(text = displayedText)
                            }
                            
                            if (!isThinking) {
                                if (bubble.text.contains("[CALENDAR_CARD:")) {
                                    val jsonStart = bubble.text.indexOf("[CALENDAR_CARD:") + 15
                                    val jsonEnd = bubble.text.indexOf("]", jsonStart)
                                    if (jsonEnd > jsonStart) {
                                        val jsonStr = bubble.text.substring(jsonStart, jsonEnd)
                                        CalendarEventCard(jsonStr = jsonStr, viewModel = viewModel)
                                    }
                                }
                                if (bubble.text.contains("[WEATHER_CARD:")) {
                                    val jsonStart = bubble.text.indexOf("[WEATHER_CARD:") + 14
                                    val jsonEnd = bubble.text.indexOf("]", jsonStart)
                                    if (jsonEnd > jsonStart) {
                                        val jsonStr = bubble.text.substring(jsonStart, jsonEnd)
                                        WeatherResultCard(jsonStr = jsonStr, viewModel = viewModel)
                                    }
                                }
                            }

                            if (isCollapsed) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { isCollapsed = false }
                                        .background(Color(0xFFEFF6FF), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = "Expand",
                                        tint = Color(0xFF0284C7),
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = t(isChinese, "Show Full Solution & Code Log (Show Details) 🔍", "点击展开底层技术细节与代码方案 🔍"),
                                        fontSize = 10.sp,
                                        color = Color(0xFF0284C7),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            if (!isThinking) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val context = androidx.compose.ui.platform.LocalContext.current
                                    TextButton(
                                        onClick = {
                                            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                            val clip = android.content.ClipData.newPlainText("Copied Chat Content", bubble.text)
                                            clipboard.setPrimaryClip(clip)
                                            android.widget.Toast.makeText(context, if (isChinese) "已复制内容到剪贴板！" else "Content copied to clipboard!", android.widget.Toast.LENGTH_SHORT).show()
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.height(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Share,
                                            contentDescription = "Copy Content",
                                            tint = if (isUser) Color(0xFF0284C7) else Color(0xFF0D9488),
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = t(isChinese, "Copy Text", "复制文本"),
                                            color = if (isUser) Color(0xFF0284C7) else Color(0xFF0D9488),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (bubble.thinkingDurationMs > 0L && !viewModel.isSimplifiedUi) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = t(isChinese, "Engine processed in ${bubble.thinkingDurationMs}ms", "主协调器于 ${bubble.thinkingDurationMs} 毫秒内归集完毕"),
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
            StatusStatCard(t(viewModel.isChinese, "Staged", "暂存文件"), "${stats.stagedFiles}", Color(0xFFCCFBF1), Color(0xFF0F766E), Modifier.weight(1f))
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
                        text = t(viewModel.isChinese, "WORKSPACE", "敏捷分支工作流"),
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
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE0F2FE)),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add", tint = Color(0xFF0284C7), modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(t(viewModel.isChinese, "Add File", "增加沙盒代码"), fontSize = 10.sp, color = Color(0xFF0284C7), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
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
                            Text(t(viewModel.isChinese, "No file selected in active workspace branch", "沙盒活动工作流分支未选中任何文件"), color = GraySystem, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        }
                    } else {
                        // Title header
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = t(viewModel.isChinese, "FILE: ${current.filename}", "文件：${current.filename}"),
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

                        // Tab selectors for the editor sandbox
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "CODE" to t(viewModel.isChinese, "💻 Code Editor", "💻 代码编辑器"),
                                "DIFF" to t(viewModel.isChinese, "🌿 Git Diff", "🌿 本地 Git 差异"),
                                "COMPILER" to t(viewModel.isChinese, "⚙️ Sandbox Compiler", "⚙️ 沙盒编译器")
                            ).forEach { (tabId, label) ->
                                val isSelected = viewModel.activeEditorTab == tabId
                                Button(
                                    onClick = { viewModel.activeEditorTab = tabId },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isSelected) PrimaryCyan else Color(0xFFF1F5F9),
                                        contentColor = if (isSelected) Color.White else Color(0xFF475569)
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.height(28.dp)
                                ) {
                                    Text(label, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }

                        // Sandbox Editor Views
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            when (viewModel.activeEditorTab) {
                                "CODE" -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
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
                                }
                                "DIFF" -> {
                                    val originalCode = viewModel.getOriginalSeedContent(current.filename)
                                    val localCode = if (viewModel.isEditing) viewModel.editedContent else current.content
                                    val diffs = remember(originalCode, localCode) { diffLines(originalCode, localCode) }
                                    
                                    LazyColumn(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .border(1.dp, LightPanel, RoundedCornerShape(16.dp))
                                            .background(Color(0xFF0B1120))
                                            .padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        if (diffs.isEmpty() || (originalCode.isEmpty() && localCode.isEmpty())) {
                                            item {
                                                Box(modifier = Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                                                    Text(
                                                        t(viewModel.isChinese, "No branch differences detected.", "未检测到任何代码分支版本差异。"),
                                                        color = Color.Gray,
                                                        fontSize = 11.sp,
                                                        fontFamily = FontFamily.Monospace
                                                    )
                                                }
                                            }
                                        } else {
                                            items(diffs) { diff ->
                                                val (bgColor, textColor, prefix) = when (diff.type) {
                                                    DiffType.ADD -> Triple(Color(0xFF16A34A).copy(alpha = 0.25f), Color(0xFF4ADE80), "+ ")
                                                    DiffType.DELETE -> Triple(Color(0xFFDC2626).copy(alpha = 0.25f), Color(0xFFFCA5A5), "- ")
                                                    DiffType.EQUAL -> Triple(Color.Transparent, Color(0xFF94A3B8), "  ")
                                                }
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .background(bgColor)
                                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                                ) {
                                                    Text(
                                                        text = "$prefix${diff.text}",
                                                        color = textColor,
                                                        fontSize = 10.sp,
                                                        fontFamily = FontFamily.Monospace,
                                                        lineHeight = 14.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                "COMPILER" -> {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .border(1.dp, LightPanel, RoundedCornerShape(16.dp))
                                            .background(Color(0xFF0B1120))
                                            .padding(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = t(viewModel.isChinese, "VIRTUAL SYSTEM PROCESSOR", "虚拟硬件系统处理器"),
                                                color = AccentTeal,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = FontFamily.Monospace
                                            )
                                            Button(
                                                onClick = { viewModel.runCompilerAndExecute() },
                                                enabled = !viewModel.isCompiling,
                                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryCyan),
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier.height(26.dp)
                                            ) {
                                                if (viewModel.isCompiling) {
                                                    CircularProgressIndicator(modifier = Modifier.size(10.dp), strokeWidth = 1.dp, color = Color.White)
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(t(viewModel.isChinese, "Compiling...", "编译中..."), fontSize = 9.sp, color = Color.White, fontFamily = FontFamily.Monospace)
                                                } else {
                                                    Icon(Icons.Default.PlayArrow, contentDescription = "Run", tint = Color.White, modifier = Modifier.size(10.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(t(viewModel.isChinese, "Build & Run", "编译并执行"), fontSize = 9.sp, color = Color.White, fontFamily = FontFamily.Monospace)
                                                }
                                            }
                                        }
                                        
                                        Divider(color = Color(0xFF1E293B), modifier = Modifier.padding(bottom = 6.dp))
                                        
                                        LazyColumn(
                                            modifier = Modifier.weight(1f).fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            items(viewModel.compilerLogs) { log ->
                                                val color = when {
                                                    log.contains("❌") || log.contains("[Compiler Error]") -> Color(0xFFEF4444)
                                                    log.contains("⚠️") || log.contains("[Linter Warning]") -> Color(0xFFF59E0B)
                                                    log.contains("💡") -> Color(0xFF3B82F6)
                                                    log.contains("🚀") || log.contains("✅") || log.contains("SUCCESSFUL") -> Color(0xFF10B981)
                                                    log.contains("=====") -> Color(0xFFE2E8F0)
                                                    else -> Color(0xFF94A3B8)
                                                }
                                                Text(
                                                    text = log,
                                                    color = color,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 11.sp,
                                                    lineHeight = 15.sp
                                                )
                                            }
                                        }
                                    }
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
                                    text = if (current.isStaged) t(viewModel.isChinese, "Staged for commit", "已暂存，等待最终提交") else t(viewModel.isChinese, "Untracked changes", "处于工作副本(有改变)"),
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
                                    text = if (current.isStaged) t(viewModel.isChinese, "UNSTAGE", "取消暂存") else t(viewModel.isChinese, "+ STAGE", "+ 暂存此项"),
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
                        placeholder = { Text(t(viewModel.isChinese, "Enter commit message...", "输入提交变更审计说明..."), fontSize = 12.sp, color = GraySystem) },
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
                        Text(t(viewModel.isChinese, "Commit", "安全提交"), fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = t(viewModel.isChinese, "Git Commit Tree (Persisted Ledger)", "变更审计日志树 (本地持久记录账本)"),
                        color = Color(0xFF0F172A),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    TextButton(
                        onClick = { viewModel.resetSandbox() },
                        colors = ButtonDefaults.textButtonColors(contentColor = Color.Red),
                        modifier = Modifier.testTag("reset_sandbox_button")
                    ) {
                        Text(t(viewModel.isChinese, "Reset Sandbox", "归零沙盒空间"), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                InteractiveGitTree(commits = commitsList, isChinese = viewModel.isChinese)
            }
        }
    }

    // --- File Creator Dialog panel ---
    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(t(viewModel.isChinese, "Create Sandbox File", "创建全新沙盒代码文件"), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace) },
            text = {
                Column {
                    OutlinedTextField(
                        value = newFileName,
                        onValueChange = { newFileName = it },
                        label = { Text(t(viewModel.isChinese, "File path", "绝对/相对目录路径")) },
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
                        label = { Text(t(viewModel.isChinese, "Initial Kotlin Content", "Kotlin 初始模版源码")) },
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
                    Text(t(viewModel.isChinese, "Create", "立即生成"), color = TerminalBg, fontFamily = FontFamily.Monospace)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text(t(viewModel.isChinese, "Cancel", "放弃"), color = GraySystem)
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
    val isChinese = viewModel.isChinese
    val context = androidx.compose.ui.platform.LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(androidx.compose.foundation.rememberScrollState())
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Core Intro Card
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, LightPanel),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = t(isChinese, "Edge-Cloud Flipping Architecture Hub", "端云反转高能重构架构调度核"),
                    color = Color(0xFF0F172A),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = t(isChinese, 
                        "Enables local intent triaging (Regex + Edge SLM Gemma-2B) to decide whether to process tasks locally or package full device context (Android logs + state) to delegate to OpenClaw's heavy cloud orchestrator.", 
                        "支持端侧极低能耗意图分流 (正则规则组合 + Gemma-2B 本地小型语言模型)；本地无法应对的重度编码任务将一键打包运行日志与上下文沙盒，通过长连接网关远程委派云端执行反向调试。"
                    ),
                    color = GraySystem,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 4.dp),
                    lineHeight = 16.sp
                )
            }
        }

        // SECTION 1: Dual-Track Intent Router Classifier
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, LightPanel),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(modifier = Modifier.size(6.dp).background(AccentTeal, CircleShape))
                    Text(
                        text = t(isChinese, "1. EDGE-SIDE INTENT ROUTER (GEMMA-2B SLM)", "1. 端侧意图倾向评估与分流器 (Gemma-2B SLM)"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A),
                        fontFamily = FontFamily.Monospace
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Input Field
                OutlinedTextField(
                    value = viewModel.routeInputText,
                    onValueChange = { viewModel.routeInputText = it },
                    label = { Text(t(isChinese, "User Prompt / Local Event Trace", "用户输入指令/设备事件追踪")) },
                    modifier = Modifier.fillMaxWidth().testTag("route_input_txt"),
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, fontFamily = FontFamily.Monospace),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Preset Pills
                Text(
                    text = t(isChinese, "PRESET SCENARIOS:", "选择预设场景测试本地分流："),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = GraySystem
                )
                Spacer(modifier = Modifier.height(4.dp))
                
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val presets = listOf(
                        Pair(t(isChinese, "Device Battery", "本地电池/存储"), "查看设备电池与系统沙盒空闲空间"),
                        Pair(t(isChinese, "WebGL Bug Fix", "Canvas崩溃远程补丁"), "WebGL Canvas WebGL context lost 游戏白屏崩溃, 编译补丁并用 Playwright 验证")
                    )
                    presets.forEach { (label, prompt) ->
                        Card(
                            onClick = { 
                                viewModel.routeInputText = prompt 
                                viewModel.evaluateCurrentIntent()
                            },
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F5F9)),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(0.5.dp, Color(0xFFE2E8F0))
                        ) {
                            Text(
                                text = label,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                color = Color(0xFF334155),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Trigger Button
                Button(
                    onClick = { viewModel.evaluateCurrentIntent() },
                    modifier = Modifier.fillMaxWidth().height(36.dp).testTag("evaluate_intent_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentTeal),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Run SLM", modifier = Modifier.size(14.dp), tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(t(isChinese, "Run Dynamic Classifier", "激发端侧意图决策引擎"), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }

                viewModel.routeResultDestination?.let { destination ->
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    // Display Confidence Graphs
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                        border = BorderStroke(1.dp, LightPanel),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = t(isChinese, "ROUTING RESULT:", "意图分流分配至："),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF334155)
                                )
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (destination == "CLOUD") Color(0xFFFFF7ED) else Color(0xFFECFDF5)
                                    ),
                                    border = BorderStroke(1.dp, if (destination == "CLOUD") Color(0xFFFED7AA) else Color(0xFFA7F3D0)),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = if (destination == "CLOUD") "☁️ CLOUD DELEGATE (云端委派)" else "📱 LOCAL SANDBOX (端侧处理)",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        color = if (destination == "CLOUD") Color(0xFFC2410C) else Color(0xFF047857)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Local Confidence
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Local Thread Scope:", fontSize = 10.sp, color = GraySystem, modifier = Modifier.width(110.dp), fontFamily = FontFamily.Monospace)
                                LinearProgressIndicator(
                                    progress = viewModel.routeScoreLocal,
                                    modifier = Modifier.weight(1f).height(6.dp).clip(CircleShape),
                                    color = Color(0xFF10B981),
                                    trackColor = Color(0xFFE2E8F0)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("${(viewModel.routeScoreLocal * 100).toInt()}%", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF10B981), fontFamily = FontFamily.Monospace)
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            // Cloud Confidence
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Cloud Orchestration:", fontSize = 10.sp, color = GraySystem, modifier = Modifier.width(110.dp), fontFamily = FontFamily.Monospace)
                                LinearProgressIndicator(
                                    progress = viewModel.routeScoreCloud,
                                    modifier = Modifier.weight(1f).height(6.dp).clip(CircleShape),
                                    color = Color(0xFFF59E0B),
                                    trackColor = Color(0xFFE2E8F0)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("${(viewModel.routeScoreCloud * 100).toInt()}%", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF59E0B), fontFamily = FontFamily.Monospace)
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Logic explain Text
                            Text(
                                text = viewModel.routingReason,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = Color(0xFF475569)
                            )
                        }
                    }
                }
            }
        }

        // SECTION 2: Dynamic Context Packager & Delegation Services
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, LightPanel),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(modifier = Modifier.size(6.dp).background(Color(0xFF0284C7), CircleShape))
                    Text(
                        text = t(isChinese, "2. TELEMETRY PACKAGER & CLOUD DELEGATE", "2. 端侧上下文深度序列化与云端委派机制"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A),
                        fontFamily = FontFamily.Monospace
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Real-time Pipeline Sync Settings Panel (Strict Physical Integration Mode)
                Card(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "Config",
                                    tint = Color(0xFF0D9488),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = t(isChinese, "OpenClaw Physical Settings", "OpenClaw 物理接口配置"),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF334155),
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            
                            // Visual Green Badge
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .background(Color(0xFFECFDF5), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(Color(0xFF10B981), CircleShape)
                                )
                                Text(
                                    text = t(isChinese, "STRICT PHYSICAL", "物理直连"),
                                    fontSize = 8.sp,
                                    color = Color(0xFF065F46),
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = viewModel.openClawUrl,
                            onValueChange = { url ->
                                viewModel.updateOpenClawSettings(url, viewModel.openClawToken)
                            },
                            label = { Text(t(isChinese, "API Endpoint / Chat Router Destination", "API 终点 / WebSocket 转发代理地址"), fontSize = 9.sp) },
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 10.sp, fontFamily = FontFamily.Monospace),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(8.dp),
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        OutlinedTextField(
                            value = viewModel.openClawToken,
                            onValueChange = { token ->
                                viewModel.updateOpenClawSettings(viewModel.openClawUrl, token)
                            },
                            label = { Text(t(isChinese, "OAuth / Authorization Bearer Key (Optional)", "鉴权 Authorization 令牌（选填）"), fontSize = 9.sp) },
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 10.sp, fontFamily = FontFamily.Monospace),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(8.dp),
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = t(isChinese, 
                                "Strict Physical Mode: All compiled workspace contexts (logs, UI snapshots, telemetry) are dispatched purely to the real service endpoint. No mock fallbacks are allowed.",
                                "已开启物理直连模式。所有的工作区核心上下文（系统日志、层级快照、指令参数）都将通过真实的 HTTP POST 网络协议直接投递至物理端点，彻底摒弃任何本地模拟器或虚假 fallback 流程。"
                            ),
                            fontSize = 8.5.sp,
                            color = Color(0xFF64748B),
                            lineHeight = 12.sp,
                            fontFamily = FontFamily.SansSerif
                        )
                    }
                }

                // Action Call
                Button(
                    onClick = { viewModel.triggerCloudDelegation(viewModel.routeInputText) },
                    modifier = Modifier.fillMaxWidth().height(36.dp).testTag("delegate_cloud_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = "Delegate", modifier = Modifier.size(14.dp), tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(t(isChinese, "Compile Context & Delegate Task", "序列化现场快照并全息推送委派"), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }

                if (viewModel.delegationStatus.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))

                    // 4-Stage Visual Map Pipeline
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val stages = listOf(
                            Triple("PACKAGING", t(isChinese, "打包", "PACK"), Color(0xFF0284C7)),
                            Triple("TRANSMITTING", t(isChinese, "传送", "TX"), Color(0xFFF59E0B)),
                            Triple("ASSIGNED_CLAW", t(isChinese, "编排", "MCP"), Color(0xFF8B5CF6)),
                            Triple("COMPLETED", t(isChinese, "部署", "DONE"), Color(0xFF10B981))
                        )

                        stages.forEachIndexed { idx, (statusKey, label, color) ->
                            val isActive = viewModel.delegationStatus == statusKey || 
                                (viewModel.delegationStatus == "COMPLETED") ||
                                (viewModel.delegationStatus == "ASSIGNED_CLAW" && (statusKey == "PACKAGING" || statusKey == "TRANSMITTING")) ||
                                (viewModel.delegationStatus == "TRANSMITTING" && statusKey == "PACKAGING")

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .background(if (isActive) color else Color(0xFFE2E8F0), CircleShape)
                                        .border(2.dp, if (viewModel.delegationStatus == statusKey) color.copy(alpha = 0.4f) else Color.Transparent, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (viewModel.delegationStatus == "COMPLETED" || (isActive && viewModel.delegationStatus != statusKey)) {
                                        Icon(Icons.Default.Check, contentDescription = "Checked", tint = Color.White, modifier = Modifier.size(12.dp))
                                    } else {
                                        Text("${idx + 1}", color = if (isActive) Color.White else Color(0xFF64748B), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(label, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = if (isActive) Color(0xFF0F172A) else Color(0xFF64748B))
                            }
                            if (idx < 3) {
                                Spacer(modifier = Modifier.width(2.dp))
                                Box(modifier = Modifier.weight(0.2f).height(2.dp).background(if (isActive) color else Color(0xFFE2E8F0)))
                                Spacer(modifier = Modifier.width(2.dp))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Text-based logs trace box
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(115.dp)
                            .background(Color(0xFF0B1120), RoundedCornerShape(12.dp))
                            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(12.dp))
                            .padding(8.dp)
                    ) {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            item {
                                Text(
                                    text = viewModel.delegationLog,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    color = Color(0xFF38BDF8),
                                    lineHeight = 14.sp
                                )
                            }
                        }
                    }

                    if (viewModel.compiledPayloadJson.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = t(isChinese, "PACKAGED METADATA SNAPSHOT (JSON):", "端侧打包抓取到的现场完整 Context Payload："),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF475569)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .background(Color(0xFF1E293B), RoundedCornerShape(12.dp))
                                .padding(8.dp)
                        ) {
                            LazyColumn(modifier = Modifier.fillMaxSize()) {
                                item {
                                    Text(
                                        text = viewModel.compiledPayloadJson,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 9.sp,
                                        color = Color(0xFF34D399),
                                        lineHeight = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // SECTION 3: Reversed Control Bridge over WebSocket Connection
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, LightPanel),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(if (viewModel.reverseControlConnected) Color(0xFF10B981) else Color.Red, CircleShape)
                        )
                        Text(
                            text = t(isChinese, "3. CLOUD REVERSE CONTROL GATEWAY (WS MCP)", "3. 云端逆向控制通道 (WebSocket MCP Server)"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A),
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Switch(
                        checked = viewModel.reverseControlConnected,
                        onCheckedChange = { viewModel.reverseControlConnected = it },
                        modifier = Modifier.scale(0.7f).height(20.dp)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Endpoint: wss://gateway.openclaw-relay.io:18002/mcp (Connected)",
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    color = GraySystem
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Test Triggers simulating remote cloud tool actions
                Text(
                    text = t(isChinese, "SIMULATE CLOUD-ORIGINATED REVERSE TOOLS CALL:", "触发模拟云端下达的反向工具命令 (穿透内网调试)："),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF475569)
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Trigger android_apply_h5_patch
                    Button(
                        onClick = {
                            if (viewModel.reverseControlConnected) {
                                viewModel.simulateReceiveMcpToolCall(
                                    "android_apply_h5_patch",
                                    "{\"patchUrl\": \"https://gateway.openclaw-relay.io/patch_manual_rev4.js\", \"checksum\": \"sha256-a9f8b7b6\", \"targetContainer\": \"mobile_game_surface_v2\"}"
                                )
                                android.widget.Toast.makeText(context, if (isChinese) "模拟收到 H5 补丁逆向部署命令！" else "Simulating remote apply_h5_patch call received!", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B5CF6)),
                        modifier = Modifier.weight(1f).height(32.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        enabled = viewModel.reverseControlConnected,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(text = "apply_h5_patch", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }

                    // Trigger android_hot_reload
                    Button(
                        onClick = {
                            if (viewModel.reverseControlConnected) {
                                viewModel.simulateReceiveMcpToolCall("android_hot_reload", "{}")
                                android.widget.Toast.makeText(context, if (isChinese) "模拟收到热重载强制刷新命令！" else "Simulating remote hot_reload call received!", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF43F5E)),
                        modifier = Modifier.weight(1f).height(32.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        enabled = viewModel.reverseControlConnected,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(text = "hot_reload", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }

                // Hot reload flash showcase indicator
                if (viewModel.showHotReloadFlashEffect) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)),
                        border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.size(8.dp).background(Color.Red, CircleShape))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "⚡ [WEBVIEW CONTAINER FLUSH] hot_reload trigger invoked!",
                                color = Color.Red,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                if (viewModel.appliedPatches.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = t(isChinese, "ACTIVE DEVICE LIVE HOT PATCHES:", "设备内当前生效的动态热补丁映像："),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF334155)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                        border = BorderStroke(0.5.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            viewModel.appliedPatches.forEach { patch ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(4.dp).background(Color(0xFF8B5CF6), CircleShape))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(patch, fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color(0xFF334155))
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = t(isChinese, "Last injection sync: ${viewModel.lastAppliedPatchTime}", "最后注入同步：${viewModel.lastAppliedPatchTime}"),
                                fontSize = 9.sp,
                                color = GraySystem,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }

        // Active Tools Title
        Text(
            text = t(isChinese, "ACTIVE TOOLS CATALOG (MCP ROUTER CONTRACT)", "端侧活动的底层能力工具库契约"),
            color = PrimaryCyan,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().testTag("mcp_tools_row")
        ) {
            val tools = listOf(
                Pair(t(isChinese, "Battery Status", "设备电池状态"), "readDeviceBattery"),
                Pair(t(isChinese, "Storage Metrics", "沙盒存储参数"), "readDeviceStorage"),
                Pair(t(isChinese, "Network Core", "本地网络内核"), "fetchNetworkStatus"),
                Pair(t(isChinese, "System Prompt", "协调模型设定"), "getGeminiSystemPrompt"),
                Pair(t(isChinese, "Native Calendar", "手机原生日程"), "getNativeCalendarEvents"),
                Pair(t(isChinese, "Local Weather API", "定位气压天气预报"), "getRealtimeWeather")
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
                            Text(text = t(isChinese, "Tools Schema", "工具模型契约 Rule"), color = GraySystem, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }

        // Live JSON-RPC Stream logs console
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = t(isChinese, "JSON-RPC 2.0 PROTOCOL STREAM PACKETS", "JSON-RPC 通道双向长连接数据报文流"),
                color = AccentTeal,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
            val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
            TextButton(
                onClick = { 
                    viewModel.clearMcpLogs() 
                    focusManager.clearFocus()
                },
                colors = ButtonDefaults.textButtonColors(contentColor = Color.Red),
                modifier = Modifier.testTag("clear_mcp_logs")
            ) {
                Text(t(isChinese, "Clear logs", "清除报文历史"), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .border(2.dp, Color(0xFF1E293B), RoundedCornerShape(24.dp))
                .background(Color(0xFF010816))
                .padding(10.dp)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(mcpLogsList) { log ->
                    val isWsRecv = log.contains("WS RECV")
                    val isWsSend = log.contains("WS SEND")
                    val isRpcRequest = log.startsWith("-->") && !isWsRecv
                    
                    val tagText = when {
                        isWsRecv -> "☁️ WS WEBSOCKET INCOMING FRAME"
                        isWsSend -> "📱 WS WEBSOCKET OUTGOING RESPONSE"
                        isRpcRequest -> "--> RPC CLIENT DIRECT REQUEST"
                        else -> "<-- RPC WORKER RESPONSE"
                    }
                    val textColor = when {
                        isWsRecv -> Color(0xFFA78BFA)
                        isWsSend -> Color(0xFFF472B6)
                        isRpcRequest -> OrangeFlame
                        else -> Color(0xFF34D399)
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF030F26)),
                        border = BorderStroke(1.dp, Color(0xFF1E293B))
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                            Text(
                                text = tagText,
                                color = textColor,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = log,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = Color.White.copy(alpha = 0.95f),
                                lineHeight = 14.sp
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
                    text = t(viewModel.isChinese, "High Frequency Token Recomposition Lab", "高频词元并发非缓冲状态重绘实验室"),
                    color = Color(0xFF0F172A),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = t(viewModel.isChinese, "Section 4.2: Millions of raw context tokens flowing rapidly can trigger full compose recompositions, heating devices and creating stutters. Toggle the aggregation throttle mode, run the stream, and evaluate recompositions & thermal metrics in real-time.", "第 4.2 节：千万级高流速的 Token 元字符如果不经状态拦截直接更新，会瞬间引起高频 Compose 状态重构与芯片严重积热。请拨动下方的状态截流开关，开启流量检测，并评估重绘帧数与核心温度变化。"),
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
                    text = t(viewModel.isChinese, "INTELLIGENT THROTTLING CONFIGURATION", "智能缓冲状态限流过滤器参数 (Throttling)"),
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
                            text = if (viewModel.isThrottleModeEnabled) t(viewModel.isChinese, "AGGREGATION STATE THROTTLE ENABLED", "智能异步状态限流已启动") else t(viewModel.isChinese, "UNBUFFERED DIRECT INJECTION STREAM", "未经截流的直接注入流 (高积热高负载)"),
                            color = if (viewModel.isThrottleModeEnabled) PrimaryCyan else Color(0xFFFB7185),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (viewModel.isThrottleModeEnabled) t(viewModel.isChinese, "Aggregates stream chunks, updating the Compose state once every 130ms. Extremely CPU friendly.", "在协程流中合并状态，固定每 130 毫秒一次更新 Compose，帧率平滑且极度节省功耗芯片。") else t(viewModel.isChinese, "Direct updates on every character token. Sparks immediate heavy layout recompositions.", "直接触发状态同步。随着接收到每一个字符立即触发 Compose 重新演算重构，带来大量无用开销。"),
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
                        text = if (viewModel.isCpuTestRunning) t(viewModel.isChinese, "COMPUTES IN PROGRESS...", "高负载词元模拟计算中...") else t(viewModel.isChinese, "START HIGH-FREQUENCY VECTOR STREAM", "启动高频向量文本流注入"),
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
                title = t(viewModel.isChinese, "Recompositions", "Compose重绘率 Counts"),
                unit = "counts",
                accentColor = if (viewModel.isThrottleModeEnabled) AccordionSafeColor else AccordionUrgentColor,
                modifier = Modifier.weight(1f)
            )
            HardwardStatDial(
                value = viewModel.simulatedCpuTemp,
                maxLimit = 85.0f,
                title = t(viewModel.isChinese, "Thermal Index", "模拟核心温度感应"),
                unit = "°C",
                accentColor = if (viewModel.simulatedCpuTemp < 42.0f) AccordionSafeColor else Color(0xFFEF4444),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Live stream displaying panel
        Text(
            text = t(viewModel.isChinese, "LIVE RENDER STREAM OUTPUT", "高频流量模拟渲染控制台端"),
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
                        text = t(viewModel.isChinese, "Press button above to begin token simulation...", "请点击上方按钮开启仿真词元高流速数据流..."),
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

        // Language Picker Card (Moved from Chat Header for ultimate minimalism)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, LightPanel),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = t(viewModel.isChinese, "UI LANGUAGE & LOCALIZATION", "系统界面语言与本地化配准"),
                    color = Color(0xFF0F172A),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // English Option
                    OutlinedButton(
                        onClick = { if (viewModel.isChinese) viewModel.toggleLanguage() },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (!viewModel.isChinese) Color(0xFFE0F2FE) else Color.Transparent,
                            contentColor = if (!viewModel.isChinese) AccentTeal else GraySystem
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (!viewModel.isChinese) AccentTeal else LightPanel
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("English (US)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }

                    // Chinese Option
                    OutlinedButton(
                        onClick = { if (!viewModel.isChinese) viewModel.toggleLanguage() },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (viewModel.isChinese) Color(0xFFE0F2FE) else Color.Transparent,
                            contentColor = if (viewModel.isChinese) AccentTeal else GraySystem
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (viewModel.isChinese) AccentTeal else LightPanel
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("中文 (简体)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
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
                            containerColor = if (selectedProvider == "Gemini") Color(0xFFE0F2FE) else Color.Transparent,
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
                            containerColor = if (selectedProvider == "DeepSeek") Color(0xFFE0F2FE) else Color.Transparent,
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
                                containerColor = if (selectedDeepseekModel == "deepseek-v4-flash") Color(0xFFE0F2FE) else Color.Transparent,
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
                                containerColor = if (selectedDeepseekModel == "deepseek-v4-pro") Color(0xFFE0F2FE) else Color.Transparent,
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
                                containerColor = if (maxTokensChoice == preset) Color(0xFFE0F2FE) else Color.Transparent,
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
                                    .background(Color(0xFFE0F2FE), RoundedCornerShape(6.dp))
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
                                    val rowBg = if (bubble.role == "user") Color(0xFFEDF4FC) else Color(0xFFF1F5F9)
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
                                            color = if (bubble.role == "user") Color(0xFF2563EB) else Color(0xFF0D9488)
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

enum class DiffType { EQUAL, ADD, DELETE }
data class DiffLine(val type: DiffType, val text: String)

fun diffLines(original: String, current: String): List<DiffLine> {
    val origLines = original.split("\n")
    val currLines = current.split("\n")
    val m = origLines.size
    val n = currLines.size
    val dp = Array(m + 1) { IntArray(n + 1) }
    
    for (i in 1..m) {
        for (j in 1..n) {
            if (origLines[i - 1] == currLines[j - 1]) {
                dp[i][j] = dp[i - 1][j - 1] + 1
            } else {
                dp[i][j] = maxOf(dp[i - 1][j], dp[i][j - 1])
            }
        }
    }
    
    val diff = mutableListOf<DiffLine>()
    var i = m
    var j = n
    while (i > 0 || j > 0) {
        if (i > 0 && j > 0 && origLines[i - 1] == currLines[j - 1]) {
            diff.add(0, DiffLine(DiffType.EQUAL, origLines[i - 1]))
            i--
            j--
        } else if (j > 0 && (i == 0 || dp[i][j - 1] >= dp[i - 1][j])) {
            diff.add(0, DiffLine(DiffType.ADD, currLines[j - 1]))
            j--
        } else if (i > 0 && (j == 0 || dp[i][j - 1] < dp[i - 1][j])) {
            diff.add(0, DiffLine(DiffType.DELETE, origLines[i - 1]))
            i--
        }
    }
    return diff
}

@Composable
fun CalendarEventCard(jsonStr: String, viewModel: WorkstationViewModel) {
    var eventState by remember { mutableStateOf<org.json.JSONObject?>(null) }
    var actionStatusText by remember { mutableStateOf<String?>(null) }
    var currentEventId by remember { mutableStateOf(-1L) }

    LaunchedEffect(jsonStr) {
        try {
            val json = org.json.JSONObject(jsonStr)
            eventState = json
            currentEventId = json.optLong("id", -1L)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    val event = eventState ?: return
    val title = event.optString("title", "系统协调研讨会")
    val startTime = event.optLong("startTime", 0L)
    val endTime = event.optLong("endTime", 0L)
    val location = event.optString("location", "Mobile AI Workspace")

    val dateFormat = remember { java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()) }
    val dateStr = if (startTime > 0) dateFormat.format(java.util.Date(startTime)) else "明天下午 15:00"

    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val readGranted = permissions[android.Manifest.permission.READ_CALENDAR] ?: false
        val writeGranted = permissions[android.Manifest.permission.WRITE_CALENDAR] ?: false
        if (readGranted && writeGranted) {
            actionStatusText = "系统原生日历权限已获取，正在同步..."
            viewModel.writeCalendarEvent(title, startTime, endTime) { newId ->
                if (newId != null) {
                    currentEventId = newId
                    actionStatusText = "成功导入原生日历 (事件 ID: $newId)"
                } else {
                    actionStatusText = "同步冲突或未发现系统主账户"
                }
            }
        } else {
            actionStatusText = "拒绝了日历读写授权"
        }
    }

    Card(
        modifier = Modifier
            .padding(vertical = 10.dp)
            .fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(Color(0xFFEFF6FF), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.DateRange,
                        contentDescription = "Calendar",
                        tint = Color(0xFF2563EB),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = title,
                        color = Color(0xFF1E293B),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "手机原生日程排期 (System Calendar)",
                        color = Color(0xFF64748B),
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Divider(color = Color(0xFFF1F5F9))
            Spacer(modifier = Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Time",
                    tint = Color(0xFF64748B),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "起止时间: $dateStr",
                    color = Color(0xFF475569),
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = "Location",
                    tint = Color(0xFF64748B),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "安排地点: $location",
                    color = Color(0xFF475569),
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            when {
                currentEventId == -2L -> {
                    Button(
                        onClick = {
                            permissionLauncher.launch(
                                arrayOf(
                                    android.Manifest.permission.READ_CALENDAR,
                                    android.Manifest.permission.WRITE_CALENDAR
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(40.dp)
                    ) {
                        Text(
                            text = "授权并一键同步到系统日历",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                currentEventId >= 0L -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFF0FDF4), RoundedCornerShape(8.dp))
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Synced",
                                tint = Color(0xFF16A34A),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = actionStatusText ?: "系统原生日程已在后台成功激活!",
                                color = Color(0xFF15803D),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        
                        IconButton(
                            onClick = {
                                viewModel.deleteCalendarEvent(currentEventId) { success ->
                                    if (success) {
                                        currentEventId = -2L
                                        actionStatusText = "已同步从手机自带日历库中清除"
                                    }
                                }
                            },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete",
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                else -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFF8FAFC), RoundedCornerShape(8.dp))
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Simulated",
                            tint = Color(0xFF64748B),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "已在此研讨线程进行事务注册（虚拟日历记录中）",
                            color = Color(0xFF475569),
                            fontSize = 11.sp
                        )
                    }
                }
            }
            
            if (actionStatusText != null && currentEventId == -2L) {
                Text(
                    text = actionStatusText!!,
                    color = Color(0xFFEF4444),
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

@Composable
fun WeatherResultCard(jsonStr: String, viewModel: WorkstationViewModel) {
    var weatherState by remember { mutableStateOf<org.json.JSONObject?>(null) }

    LaunchedEffect(jsonStr) {
        try {
            weatherState = org.json.JSONObject(jsonStr)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    val weather = weatherState ?: return
    val cityName = weather.optString("cityName", "北京市")
    val temperature = weather.optString("temperature", "23.5°C")
    val symbol = weather.optString("symbol", "☀️")
    val condition = weather.optString("condition_phrase", "晴间多云 (Clear skies)")
    val source = weather.optString("source", "Amap Location Weather Client")
    val humidity = weather.optString("humidity", "45%")
    val aqi = weather.optInt("aqi", 35)

    Card(
        modifier = Modifier
            .padding(vertical = 10.dp)
            .fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "高德/百度天气定位预报 (Dynamic Location Sync)",
                color = Color(0xFF64748B),
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "Location",
                            tint = Color(0xFFEF4444),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = cityName,
                            color = Color(0xFF0F172A),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = condition,
                        color = Color(0xFF475569),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 4.dp, start = 2.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = symbol,
                        fontSize = 28.sp,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text(
                        text = temperature,
                        color = Color(0xFF0F172A),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Divider(color = Color(0xFFE2E8F0))
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color(0xFFF1F5F9)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("空气 AQI", color = Color(0xFF64748B), fontSize = 9.sp)
                        Text(
                            text = if (aqi > 0) "$aqi 优" else "Good (35)",
                            color = Color(0xFF16A34A),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color(0xFFF1F5F9)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("环境湿度", color = Color(0xFF64748B), fontSize = 9.sp)
                        Text(
                            text = humidity,
                            color = Color(0xFF2563EB),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color(0xFFF1F5F9)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("服务信源", color = Color(0xFF64748B), fontSize = 9.sp)
                        Text(
                            text = "百度/高德",
                            color = Color(0xFF475569),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun EvolutionTab(viewModel: WorkstationViewModel) {
    val isChinese = viewModel.isChinese
    val evolutionState = viewModel.subAgentEvolutionState
    val isEvolving = viewModel.isEvolutionInProgress
    val statusText = viewModel.evolutionStatusText

    val evoAccent = Color(0xFF8B5CF6) // Royal Violet

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Banner card outlining Autonomous Cognitive Evolution
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, LightPanel),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(evoAccent.copy(alpha = 0.1f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Evolution Hub",
                            tint = evoAccent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column {
                        Text(
                            text = t(isChinese, "AGENCY COGNITIVE EVOLUTION HUB", "智能体认知突变与自习中心"),
                            color = evoAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = t(isChinese, "Autonomous Prompt Expansion System", "自主系统提示词重构与高级自演进模型"),
                            color = Color(0xFF1E293B),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = t(
                        isChinese,
                        "Every chat turn contributes 25 XP to your currently selected Sub-Agent. Upon accumulating XP or via instant trigger, you can initiate a cognitive mutation where Gemini/DeepSeek synthesizes your conversation logs and architecture parameters to write a reinforced, upgraded system instructions prompt for that agent.",
                        "每个对话交互回合都会为当前选中的子代代理增加 25点 认知经验值(XP)。当经验值累积或通过即时激发，Gemini/DeepSeek 协同核会将当前项目的对话历史、代码日志及架构设计范式，进行深度推理，重组出性能更高、更加严谨的全新高级系统级 Prompt 提示指令，赋予代理更多策略性能力！"
                    ),
                    color = GraySystem,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }
        }

        if (isEvolving) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, evoAccent)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CircularProgressIndicator(
                        color = evoAccent,
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 3.dp
                    )
                    Column {
                        Text(
                            text = t(isChinese, "SELF-UPGRADE IN PROGRESS...", "正在进行智能体自主升级演化..."),
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = statusText,
                            color = evoAccent,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // List of Sub-Agents to upgrade
        viewModel.availableSubAgents.forEach { agent ->
            val evoInfo = evolutionState[agent.id] ?: com.example.ui.viewmodel.SubAgentEvolutionInfo(agent.id)
            val isSelectedForChat = viewModel.activeSession?.selectedSubAgentId == agent.id

            var isExpanded by remember { mutableStateOf(false) }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, if (isSelectedForChat) evoAccent.copy(alpha = 0.5f) else LightPanel),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(
                                        if (isSelectedForChat) evoAccent.copy(alpha = 0.15f) else Color(0xFFF1F5F9),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = agent.avatarLabel,
                                    color = if (isSelectedForChat) evoAccent else Color(0xFF1E293B),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = agent.name,
                                        color = Color(0xFF0F172A),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (isSelectedForChat) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .background(evoAccent.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = t(isChinese, "ACTIVE", "当前会话主控"),
                                                color = evoAccent,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = evoInfo.customModelTier,
                                    color = Color(0xFF475569),
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .background(evoAccent, RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = t(isChinese, "Level ${evoInfo.level}", "核心等级 ${evoInfo.level}"),
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = agent.description,
                        color = GraySystem,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = t(isChinese, "COGNITIVE EVOLUTION XP", "智能体认知进化进度 (XP)"),
                            color = GraySystem,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "${evoInfo.xp} / 100",
                            color = evoAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    LinearProgressIndicator(
                        progress = { evoInfo.xp.toFloat() / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = evoAccent,
                        trackColor = Color(0xFFF1F5F9)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = t(isChinese, "📊 Dynamic Ability Tuning:", "📊 当前核心属性加成及调优项："),
                                color = Color(0xFF334155),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = t(isChinese, "• Reasoning Expansion & Prompt Rigor", "• 推理能力覆盖率 & 提示词精度"),
                                    color = GraySystem,
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = "+${evoInfo.speedBonus}%",
                                    color = evoAccent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = t(isChinese, "• Defensive Compilation Mode", "• 编译安全防御机制级"),
                                    color = GraySystem,
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = if (evoInfo.level > 1) t(isChinese, "ACTIVATED", "已启用") else t(isChinese, "LOCKED", "LV.2 解锁"),
                                    color = if (evoInfo.level > 1) AccentTeal else GraySystem,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (evoInfo.lastEvolvedTime.isNotBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = t(isChinese, "• Last Self-Mutation Record", "• 上次自主认知演入时间"),
                                        color = GraySystem,
                                        fontSize = 11.sp
                                    )
                                    Text(
                                        text = evoInfo.lastEvolvedTime,
                                        color = Color(0xFF475569),
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { isExpanded = !isExpanded },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, LightPanel)
                        ) {
                            Text(
                                text = if (isExpanded) t(isChinese, "Hide Instructions", "隐藏核心提示词") else t(isChinese, "View Instructions", "查看运行提示词"),
                                color = Color(0xFF475569),
                                fontSize = 12.sp
                            )
                        }

                        Button(
                            onClick = { viewModel.triggerAiPromptEvolution(agent.id) },
                            enabled = !isEvolving,
                            modifier = Modifier.weight(1.2f),
                            colors = ButtonDefaults.buttonColors(containerColor = evoAccent),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Build,
                                contentDescription = "Evolve",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = t(isChinese, "Trigger Evolution", "激发认知进化"),
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (isExpanded) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = t(isChinese, "🎛️ Prompt Comparison Panel", "🎛️ 本地指令与进化指令对比"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1E293B)
                            )

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F5F9)),
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = t(isChinese, "Original Instructions:", "原生系统硬编码指令："),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF475569)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = agent.roleInstructions,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = Color(0xFF334155),
                                        lineHeight = 14.sp
                                    )
                                }
                            }

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = if (evoInfo.evolvedPrompt != null) Color(0xFFF5F3FF) else Color(0xFFF8FAFC)),
                                border = BorderStroke(1.dp, if (evoInfo.evolvedPrompt != null) evoAccent.copy(alpha = 0.3f) else Color(0xFFE2E8F0)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = t(isChinese, "Evolved System Prompt:", "高阶突破指令 (Gemini/DeepSeek 重组)："),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (evoInfo.evolvedPrompt != null) evoAccent else Color(0xFF475569)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = evoInfo.evolvedPrompt ?: t(
                                            isChinese,
                                            "No evolved instructions found yet. Earn XP by sending messages to this sub-agent or click 'Trigger Evolution' to synthesize one!",
                                            "尚未生成重合后的系统指令。通过选择并与该子代理交互增加经验值，或直接点击“激发认知进化”来进行语义重编发！"
                                        ),
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = if (evoInfo.evolvedPrompt != null) Color(0xFF1E1B4B) else GraySystem,
                                        lineHeight = 14.sp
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
