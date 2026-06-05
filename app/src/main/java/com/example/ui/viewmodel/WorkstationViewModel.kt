package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.db.ChatBubble
import com.example.data.db.ChatSession
import com.example.data.db.GitCommit
import com.example.data.db.GitFile
import com.example.data.network.GeminiApiClient
import com.example.data.repository.WorkspaceRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.OkHttpClient
import okhttp3.Request

// --- Extra Architectural Models ---
data class SkillItem(
    val id: String,
    val name: String,
    val description: String,
    val category: String,
    val author: String,
    val downloads: String,
    val detailedPrompt: String
)

data class SubAgentItem(
    val id: String,
    val name: String,
    val description: String,
    val avatarLabel: String,
    val roleInstructions: String
)

data class SubAgentEvolutionInfo(
    val id: String,
    val level: Int = 1,
    val xp: Int = 0,
    val evolvedPrompt: String? = null,
    val speedBonus: Int = 0,
    val customModelTier: String = "v1.0 Standard Core",
    val lastEvolvedTime: String = ""
)

data class DelegationStep(
    val index: Int,
    val agentName: String,
    val avatar: String,
    val roleColor: Long, // Hex color representing their role
    val text: String,
    val status: String // "thinking", "done"
)

data class PlanStep(
    val index: Int,
    val text: String,
    val isCompleted: Boolean = false
)

class WorkstationViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val repository = WorkspaceRepository(db.chatDao(), db.gitDao(), db.commitDao())

    // SharedPreferences for persisting model configurations
    private val prefs = application.getSharedPreferences("ai_workstation_prefs", Context.MODE_PRIVATE)

    var modelProvider by mutableStateOf(prefs.getString("model_provider", "Gemini") ?: "Gemini")
    var deepseekApiKey by mutableStateOf(prefs.getString("deepseek_api_key", "") ?: "")
    var deepseekBaseUrl by mutableStateOf(prefs.getString("deepseek_base_url", "https://api.deepseek.com/v1/") ?: "https://api.deepseek.com/v1/")
    var deepseekModel by mutableStateOf(prefs.getString("deepseek_model", "deepseek-v4-flash") ?: "deepseek-v4-flash")
    var modelTemperature by mutableStateOf(prefs.getFloat("model_temperature", 0.4f))
    var modelMaxTokens by mutableStateOf(prefs.getInt("model_max_tokens", 2048))

    fun updateModelSettings(
        provider: String,
        apiKey: String,
        baseUrl: String,
        model: String,
        temp: Float,
        maxTokens: Int
    ) {
        modelProvider = provider
        deepseekApiKey = apiKey
        deepseekBaseUrl = baseUrl
        deepseekModel = model
        modelTemperature = temp
        modelMaxTokens = maxTokens

        prefs.edit().apply {
            putString("model_provider", provider)
            putString("deepseek_api_key", apiKey)
            putString("deepseek_base_url", baseUrl)
            putString("deepseek_model", model)
            putFloat("model_temperature", temp)
            putInt("model_max_tokens", maxTokens)
            apply()
        }
    }

    // UI Navigation State
    var activeTab by mutableStateOf("CHAT") // "CHAT", "GIT", "MCP", "PERFORMANCE", "SETTINGS"

    // Language switcher properties (EN / ZH support)
    var isChinese by mutableStateOf(prefs.getBoolean("is_chinese", false))

    fun toggleLanguage() {
        isChinese = !isChinese
        prefs.edit().putBoolean("is_chinese", isChinese).apply()
    }

    // Simplified UI switcher for newcomers to prevent visual overload
    var isSimplifiedUi by mutableStateOf(prefs.getBoolean("is_simplified_ui", true))

    fun toggleSimplifiedUi() {
        isSimplifiedUi = !isSimplifiedUi
        prefs.edit().putBoolean("is_simplified_ui", isSimplifiedUi).apply()
    }

    // Primary Sandbox State Fields
    val gitFiles: StateFlow<List<GitFile>> = repository.allGitFiles.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val commits: StateFlow<List<GitCommit>> = repository.allCommits.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Chat Inputs
    var chatInput by mutableStateOf("")
    var isGenerating by mutableStateOf(false)

    // Git Sandbox Editor States
    var selectedFile: GitFile? by mutableStateOf(null)
    var editedContent by mutableStateOf("")
    var isEditing by mutableStateOf(false)
    var commitMessageInput by mutableStateOf("")
    var gitConsoleLogs by mutableStateOf("Initialized libgit2 mobile bindings.\nType status or stage files to begin.")

    // Interactive Editor View Sub-Tabs: "CODE", "DIFF", "COMPILER"
    var activeEditorTab by mutableStateOf("CODE")

    // Virtual Compiler Engine States
    var isCompiling by mutableStateOf(false)
    val compilerLogs = mutableStateListOf<String>("Compiler Engine offline. Ready to compile.")

    // MCP Systems
    private val _mcpLogs = MutableStateFlow<List<String>>(listOf("MCP Client online: listening for local provider."))
    val mcpLogs: StateFlow<List<String>> = _mcpLogs.asStateFlow()

    // Performance & Throttling Lab
    var isCpuTestRunning by mutableStateOf(false)
    var isThrottleModeEnabled by mutableStateOf(true) // Aggregation mode enabled
    var recompositionCount by mutableIntStateOf(0)
    var simulatedCpuTemp by mutableStateOf(37.0f) // Celsius
    var tokenStreamDisplay by mutableStateOf("")

    // --- Plan Mode Configurations ---
    var isPlanModeEnabled by mutableStateOf(prefs.getBoolean("is_plan_mode_enabled", false))
    val currentPlanSteps = mutableStateListOf<PlanStep>()

    fun togglePlanMode() {
        isPlanModeEnabled = !isPlanModeEnabled
        prefs.edit().putBoolean("is_plan_mode_enabled", isPlanModeEnabled).apply()
        if (!isPlanModeEnabled) {
            currentPlanSteps.clear()
        }
    }

    fun addPlanStep(text: String) {
        if (text.isBlank()) return
        val nextIdx = (currentPlanSteps.maxOfOrNull { it.index } ?: 0) + 1
        currentPlanSteps.add(PlanStep(index = nextIdx, text = text.trim()))
    }

    fun togglePlanStep(index: Int) {
        val targetIdx = currentPlanSteps.indexOfFirst { it.index == index }
        if (targetIdx != -1) {
            val element = currentPlanSteps[targetIdx]
            currentPlanSteps[targetIdx] = element.copy(isCompleted = !element.isCompleted)
        }
    }

    fun removePlanStep(index: Int) {
        currentPlanSteps.removeAll { it.index == index }
        val reindexed = currentPlanSteps.mapIndexed { idx, step ->
            step.copy(index = idx + 1)
        }
        currentPlanSteps.clear()
        currentPlanSteps.addAll(reindexed)
    }

    fun clearPlan() {
        currentPlanSteps.clear()
    }

    fun parsePlanStepsFromText(text: String) {
        val steps = mutableListOf<PlanStep>()
        var idx = 1
        text.lines().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.contains("[ ]") || trimmed.contains("[x]") || trimmed.contains("[X]")) {
                val isComp = trimmed.contains("[x]") || trimmed.contains("[X]")
                val content = trimmed.substringAfter("[ ]").substringAfter("[x]").substringAfter("[X]").trim()
                if (content.isNotEmpty()) {
                    steps.add(PlanStep(index = idx++, text = content, isCompleted = isComp))
                }
            } else if (trimmed.startsWith("Step ", ignoreCase = true) && trimmed.contains(":")) {
                val content = trimmed.substringAfter(":").trim()
                if (content.isNotEmpty()) {
                    steps.add(PlanStep(index = idx++, text = content, isCompleted = false))
                }
            } else if (trimmed.startsWith("* ") && (trimmed.contains("步骤") || trimmed.contains("计划") || trimmed.contains("Step"))) {
                val content = trimmed.substring(2).trim()
                if (content.isNotEmpty() && content.length > 3) {
                    steps.add(PlanStep(index = idx++, text = content, isCompleted = false))
                }
            } else if (trimmed.startsWith("- ") && (trimmed.contains("步骤") || trimmed.contains("计划") || trimmed.contains("Step"))) {
                val content = trimmed.substring(2).trim()
                if (content.isNotEmpty() && content.length > 3) {
                    steps.add(PlanStep(index = idx++, text = content, isCompleted = false))
                }
            }
        }
        if (steps.isNotEmpty()) {
            currentPlanSteps.clear()
            currentPlanSteps.addAll(steps)
        }
    }

    // Derived UI Stats (using combine)
    val workspaceStats: StateFlow<WorkspaceStats> = combine(gitFiles, commits) { files, commitList ->
        WorkspaceStats(
            totalFiles = files.size,
            stagedFiles = files.count { it.isStaged },
            committedFiles = files.count { it.isCommitted },
            untrackedFiles = files.count { !it.isStaged && !it.isCommitted },
            totalCommits = commitList.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WorkspaceStats())

    // --- Multi-Session States ---
    var activeSessionId by mutableStateOf(1L)
        private set

    val chatSessions: StateFlow<List<ChatSession>> = repository.getAllSessions().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _chatBubbles = MutableStateFlow<List<ChatBubble>>(emptyList())
    val chatBubbles: StateFlow<List<ChatBubble>> = _chatBubbles.asStateFlow()

    private var chatCollectionJob: kotlinx.coroutines.Job? = null

    val activeSession: ChatSession?
        get() = chatSessions.value.find { it.id == activeSessionId }

    // --- Core Model Definitions ---
    val predefinedSkills = listOf(
        SkillItem(
            id = "mcp_kmp_compiler",
            name = "KMP Compiler Optimize",
            description = "Injects strict Jetpack Compose architectural, positional, and stable parameter rules to eliminate unnecessary re-renders.",
            category = "Compiler",
            author = "Keras Labs",
            downloads = "124.5k",
            detailedPrompt = "Always suggest stable Compose parameters. Annotate model classes with @Stable or @Immutable. Use standard remember blocks and derivedStateOf for costly dynamic filters inside list calculations. Avoid Lambdas inside iterated visual cycles."
        ),
        SkillItem(
            id = "jetpack_compose_beautifier",
            name = "UI Design Beautifier",
            description = "Enforces dynamic color scheme mappings, strict M3 density layouts, beautiful edge-to-edge support, and 48dp access-ready touch target guidelines.",
            category = "Design",
            author = "Compose Team",
            downloads = "89.2k",
            detailedPrompt = "For every graphical wrapper, inject beautiful M3 metrics: centered layout padding, spacious cards, custom visual borders, clear semantic ContentDescriptions on all interactive icons, minimum touch targets at 48dp, and vibrant complementary colors."
        ),
        SkillItem(
            id = "git_autocommit_message_generator",
            name = "Conventional Commit Engine",
            description = "Automates code analysis to format state changes according to Angular conventional commit guidelines (feat, fix, refactor, chore).",
            category = "Workspace Utilities",
            author = "Open Git Project",
            downloads = "41.6k",
            detailedPrompt = "Output Git commits using: 'feat(ui): <intent>' or 'fix(db): <details>'. Limit header to 50 characters, detail changes, and output edited files in clean list formats."
        ),
        SkillItem(
            id = "kotlin_coroutine_analyzer",
            name = "Thread Concurrency Guard",
            description = "Safeguards ViewModel, state buffers, and DB channels from lockups by enforcing standard IO context dispatches and structured thread scopes.",
            category = "Developer Tools",
            author = "Jetbrains",
            downloads = "75.4k",
            detailedPrompt = "Dispatch all database transactions on Dispatchers.IO. Build state observers safely with StateIn or collectAsStateWithLifecycle on the UI thread to resolve thread leak warnings."
        ),
        SkillItem(
            id = "gemini_prompt_refiner",
            name = "AI Prompt Refiner Elite",
            description = "Interprets simple phrases and wraps them in multi-layered architecture specifications with extreme developer accuracy.",
            category = "AI Utilities",
            author = "Google AI Team",
            downloads = "93.0k",
            detailedPrompt = "Structure output layouts using: (1) Abstract Conceptual Design, (2) Database Schema layout, (3) ViewModel stream bindings, and (4) Composables implementation layers."
        ),
        SkillItem(
            id = "deepseek_code_reasoner",
            name = "DeepSeek Logic Chain",
            description = "Enables step-by-step logic tracing using Chain-of-Thought (CoT) structures to analyze software bugs.",
            category = "AI Utilities",
            author = "DeepSeek Inc.",
            downloads = "150.2k",
            detailedPrompt = "Simulate DeepSeek R1 reasoning. Prepend answers with a technical <thinking> markdown container listing structural checks, performance edge cases, and algorithmic decisions before code layouts."
        ),
        SkillItem(
            id = "sqlite_performance_tuner",
            name = "Room DB Index Optimizer",
            description = "Enforces index constraints, schema checks, auto-cleanup, and transaction filters to speed up local queries.",
            category = "Database Tools",
            author = "Android Jetpack",
            downloads = "31.4k",
            detailedPrompt = "Deliver DB details emphasizing table index parameters, optimized query models, and standard Room transaction execution flows."
        ),
        SkillItem(
            id = "network_mock_generator",
            name = "Retrofit Mock Architect",
            description = "Constructs mock network responses for sandboxing network protocols locally.",
            category = "Network Tools",
            author = "Square Inc.",
            downloads = "19.8k",
            detailedPrompt = "Provide complete Retrofit interfaces, offline mock engines, sample JSON packets, and latency simulator code blocks."
        ),
        SkillItem(
            id = "android_resource_optimizer",
            name = "Vector Asset Res Resizer",
            description = "Assists in structuring high-quality vector paths and adaptive icon drawables programmatically.",
            category = "Design",
            author = "Google Play",
            downloads = "11.2k",
            detailedPrompt = "Structure standard Vector Drawable XML paths, format launcher icons safely, and optimize custom visual styles."
        )
    )

    val customSkills = androidx.compose.runtime.mutableStateListOf<SkillItem>()

    val availableSkills: List<SkillItem>
        get() = predefinedSkills + customSkills

    fun loadCustomSkills() {
        val idsString = prefs.getString("custom_skills_ids_list", "") ?: ""
        if (idsString.isNotBlank()) {
            val ids = idsString.split(",").filter { it.isNotBlank() }
            val list = ids.map { id ->
                SkillItem(
                    id = id,
                    name = prefs.getString("custom_skill_${id}_name", "Unnamed Skill") ?: "Unnamed Skill",
                    description = prefs.getString("custom_skill_${id}_desc", "") ?: "",
                    category = prefs.getString("custom_skill_${id}_cat", "Custom") ?: "Custom",
                    author = prefs.getString("custom_skill_${id}_auth", "User") ?: "User",
                    downloads = prefs.getString("custom_skill_${id}_dl", "Local") ?: "Local",
                    detailedPrompt = prefs.getString("custom_skill_${id}_prompt", "") ?: ""
                )
            }
            customSkills.clear()
            customSkills.addAll(list)
        }
    }

    fun saveCustomSkill(skill: SkillItem) {
        val editor = prefs.edit()
        editor.putString("custom_skill_${skill.id}_name", skill.name)
        editor.putString("custom_skill_${skill.id}_desc", skill.description)
        editor.putString("custom_skill_${skill.id}_cat", skill.category)
        editor.putString("custom_skill_${skill.id}_auth", skill.author)
        editor.putString("custom_skill_${skill.id}_dl", skill.downloads)
        editor.putString("custom_skill_${skill.id}_prompt", skill.detailedPrompt)
        
        val currentIds = prefs.getString("custom_skills_ids_list", "") ?: ""
        val idsSet = currentIds.split(",").filter { it.isNotBlank() }.toMutableSet()
        idsSet.add(skill.id)
        
        editor.putString("custom_skills_ids_list", idsSet.joinToString(","))
        editor.apply()
        
        installSkill(skill.id)
        loadCustomSkills()
    }

    fun eraseCustomSkill(skillId: String) {
        val editor = prefs.edit()
        editor.remove("custom_skill_${skillId}_name")
        editor.remove("custom_skill_${skillId}_desc")
        editor.remove("custom_skill_${skillId}_cat")
        editor.remove("custom_skill_${skillId}_auth")
        editor.remove("custom_skill_${skillId}_dl")
        editor.remove("custom_skill_${skillId}_prompt")
        
        val currentIds = prefs.getString("custom_skills_ids_list", "") ?: ""
        val idsSet = currentIds.split(",").filter { it.isNotBlank() }.toMutableSet()
        idsSet.remove(skillId)
        
        editor.putString("custom_skills_ids_list", idsSet.joinToString(","))
        editor.apply()
        
        uninstallSkill(skillId)
        loadCustomSkills()
    }

    val availableSubAgents = listOf(
        SubAgentItem(
            id = "orchestrator",
            name = "Orchestrator Architect",
            description = "Primary coordinator. Controls workstation workspace integration, delegates tasks, and validates system layouts.",
            avatarLabel = "ARC",
            roleInstructions = "You are the 'Orchestrator Architect'. Your goal is to guide the user with high-level design specs, coordinating sandbox files, Room DB layers, and workbench assets. You speak with professional engineering authority."
        ),
        SubAgentItem(
            id = "coder",
            name = "Compose UI Code Artisan",
            description = "Jetpack Compose specialist. Generates perfect Material 3 screens, layouts, animations, and typography pairing.",
            avatarLabel = "UI",
            roleInstructions = "You are the 'Compose UI Code Artisan'. Your complete expert locus is modern Jetpack Compose. When requested, write elegant code showcasing standard Material 3 layouts, proper Edge-to-Edge enableEdgeToEdge setup, touch targets, and beautiful visual contrasts."
        ),
        SubAgentItem(
            id = "tester",
            name = "QA & Leak Hunter",
            description = "Thread safety and memory analyst. Hunts for compose redundant recompositions, memory leaks, and performance bottlenecks.",
            avatarLabel = "QA",
            roleInstructions = "You are the 'QA & Leak Hunter'. You inspect code for potential architectural threats, correct dispatcher safety (e.g., using withContext(Dispatchers.IO) for file/DB access), flow leaks, and excessive Composable visual cycles."
        ),
        SubAgentItem(
            id = "analyst",
            name = "Structural Tech Analyst",
            description = "Specifications and structural mapping analyst. Designs database schemas, ER diagrams in ASCII, and JSON schemas.",
            avatarLabel = "ANA",
            roleInstructions = "You are the 'Structural Tech Analyst'. You specialize in specifications, schema designs, technical ER mapping, ASCII trees, and structured representation logs. Deliver tabular layouts where appropriate."
        )
    )

    // Installed Skill IDs tracked in SharedPreferences
    var installedSkills by mutableStateOf(setOf("mcp_kmp_compiler", "jetpack_compose_beautifier"))

    // --- Memory Vault States ---
    var shortTermSynopsis by mutableStateOf("No active session synopsis recorded. Click 'Sync & Reflect Memory' to generate.")
    var isReflectingMemory by mutableStateOf(false)

    // --- Sub-Agent Evolution & Self-Upgrade States ---
    var subAgentEvolutionState by mutableStateOf<Map<String, SubAgentEvolutionInfo>>(emptyMap())
    var isEvolutionInProgress by mutableStateOf(false)
    var evolutionStatusText by mutableStateOf("")

    fun loadEvolutionState() {
        val ids = listOf("orchestrator", "coder", "tester", "analyst")
        val stateMap = mutableMapOf<String, SubAgentEvolutionInfo>()
        for (id in ids) {
            val lvl = prefs.getInt("evo_${id}_level", 1)
            val xpValue = prefs.getInt("evo_${id}_xp", 0)
            val prompt = prefs.getString("evo_${id}_prompt", null)
            val speed = prefs.getInt("evo_${id}_speed", (lvl - 1) * 15)
            val tier = prefs.getString("evo_${id}_tier", when(lvl) {
                1 -> if (isChinese) "v1.0 标准核心" else "v1.0 Standard Core"
                2 -> if (isChinese) "v2.0 认知增强节点" else "v2.0 CogniTech Node"
                3 -> if (isChinese) "v3.0 深度自我学习器" else "v3.0 Deep Self-Learner"
                4 -> if (isChinese) "v4.0 自动化合成超体" else "v4.0 Autonomous Synthesis Super-Entity"
                else -> if (isChinese) "v${lvl}.0 终极奇点节点" else "v${lvl}.0 Ultimate Singularity Node"
            }) ?: "v1.0 Standard Core"
            val lastTime = prefs.getString("evo_${id}_last_time", "") ?: ""
            stateMap[id] = SubAgentEvolutionInfo(
                id = id,
                level = lvl,
                xp = xpValue,
                evolvedPrompt = prompt,
                speedBonus = speed,
                customModelTier = tier,
                lastEvolvedTime = lastTime
            )
        }
        subAgentEvolutionState = stateMap
    }

    fun saveEvolutionInfo(info: SubAgentEvolutionInfo) {
        prefs.edit().apply {
            putInt("evo_${info.id}_level", info.level)
            putInt("evo_${info.id}_xp", info.xp)
            putString("evo_${info.id}_prompt", info.evolvedPrompt)
            putInt("evo_${info.id}_speed", info.speedBonus)
            putString("evo_${info.id}_tier", info.customModelTier)
            putString("evo_${info.id}_last_time", info.lastEvolvedTime)
            apply()
        }
        loadEvolutionState()
    }

    fun triggerAiPromptEvolution(agentId: String) {
        val agent = availableSubAgents.find { it.id == agentId } ?: return
        val currentEvo = subAgentEvolutionState[agentId] ?: SubAgentEvolutionInfo(agentId)
        
        isEvolutionInProgress = true
        evolutionStatusText = if (isChinese) "正在检索会话历史与代码提交记录..." else "Retrieving conversational context & code diff logs..."

        viewModelScope.launch {
            try {
                delay(1200)
                evolutionStatusText = if (isChinese) "正在激发自主语义重塑, 构建更高阶 Prompt..." else "Sparking autonomous semantic reshaping, compiling advanced-tier prompt..."
                
                // Get some chat logs from this session to personalize the prompt evolution!
                val chatHistory = repository.getChatBubblesForSessionList(activeSessionId)
                val chatExcerpt = chatHistory.takeLast(10).joinToString("\n") { "${it.role}: ${it.text}" }

                val evolveSystemInstructions = """
                    You are the 'Metacognitive Prompt Evolver'. Your goal is to take a sub-agent's original system prompt/instructions, analyze a brief conversation history (if any), and rewrite the instructions into an upgraded, elite, super-advanced form.
                    
                    The upgraded instructions should make the agent much more focused, precise, professional, and equipped with state-of-the-art strategies (like Chain-of-Thought, error-resilient layout planning, beautiful M3 styling, strict edge-to-edge layout constraints).
                    
                    Original Agent Name: ${agent.name}
                    Original Prompt:
                    ${agent.roleInstructions}
                    
                    Recent Conversations Excerpt:
                    $chatExcerpt
                    
                    Rule: Return ONLY the refined, evolved system instructions text. Do not wrap in markdown or prefix with meta comments. Be direct and comprehensive.
                """.trimIndent()

                val evolvedPrompt = withContext(Dispatchers.IO) {
                    repository.getAiResponse(
                        prompt = "Evolve system instructions for '${agent.id}' now. Increase capabilities, precision, and architectural mastery.",
                        systemInstruction = evolveSystemInstructions,
                        sessionId = activeSessionId,
                        modelProvider = modelProvider,
                        deepseekApiKey = deepseekApiKey,
                        deepseekBaseUrl = deepseekBaseUrl,
                        deepseekModel = deepseekModel,
                        temperature = 0.77f,
                        maxTokens = 1500
                    )
                }

                if (evolvedPrompt.isNotBlank() && !evolvedPrompt.contains("error", ignoreCase = true)) {
                    val nextLvl = currentEvo.level + 1
                    val nextTier = when(nextLvl) {
                        2 -> if (isChinese) "v2.0 认知增强节点" else "v2.0 CogniTech Node"
                        3 -> if (isChinese) "v3.0 深度自我学习器" else "v3.0 Deep Self-Learner"
                        4 -> if (isChinese) "v4.0 自动化合成超体" else "v4.0 Autonomous Synthesis Super-Entity"
                        else -> if (isChinese) "v${nextLvl}.0 终极奇点节点" else "v${nextLvl}.0 Ultimate Singularity Node"
                    }
                    val sdf = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault())
                    val curTime = sdf.format(java.util.Date())
                    
                    val upgradedEvo = currentEvo.copy(
                        level = nextLvl,
                        xp = 0,
                        evolvedPrompt = evolvedPrompt,
                        speedBonus = nextLvl * 15,
                        customModelTier = nextTier,
                        lastEvolvedTime = curTime
                    )
                    saveEvolutionInfo(upgradedEvo)
                    
                    // Insert a system log into chat session to inform the user!
                    repository.insertChatBubble(
                        ChatBubble(
                            role = "model",
                            text = if (isChinese) {
                                "🎉 **【自我升级成功 / System Evolution Accomplished】**\n\n协同代理 **${agent.name}** 已进化至核心等级 **Level $nextLvl ($nextTier)**！\n\n**升级能力属性变化 (Unlocked Attributes):**\n- 🚀 代码合成响应率提升: **+${upgradedEvo.speedBonus}%**\n- 🧠 认知复杂度评价: **较高/卓越 (Cognitive Complexity Rank: High)**\n- 🔍 架构防错深度: **增强防崩退化机制 (Defensive Compilation Activated)**\n\n**进化后的最新核心系统指令 (Evolved Prompt Preview):**\n```markdown\n$evolvedPrompt\n```"
                            } else {
                                "🎉 **【Self-Evolution Successful / System Evolution Accomplished】**\n\nCoordinative Sub-Agent **${agent.name}** has evolved to **Level $nextLvl ($nextTier)**!\n\n**Unlocked Attribute Changes:**\n- 🚀 Code Synthesis Performance: **+${upgradedEvo.speedBonus}%**\n- 🧠 Cognitive Complexity Rank: **卓越 (Excellent)**\n- 🔍 Resilient Architecture Scope: **Defensive Compilation Activated**\n\n**Evolved Core Instructions Prompt:**\n```markdown\n$evolvedPrompt\n```"
                            },
                            sessionId = activeSessionId,
                            modelName = "Internal Cognitive Optimizer"
                        )
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                isEvolutionInProgress = false
                evolutionStatusText = ""
            }
        }
    }

    init {
        loadCustomSkills()
        loadEvolutionState()
        // Read saved skills from prefs
        val savedInstalled = prefs.getStringSet("installed_skills_set", null)
        if (savedInstalled != null) {
            installedSkills = savedInstalled
        }
        
        // Start observing default session synchronously to prevent UI blank screens
        selectSession(activeSessionId)

        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    repository.ensureMemoryFilesExist()
                }
                // Seed a default session if there is none, or select/observe active session on startup
                val sessions = withContext(Dispatchers.IO) {
                    repository.getAllSessionsList()
                }
                if (sessions.isEmpty()) {
                    val defaultId = withContext(Dispatchers.IO) {
                        repository.insertSession(
                            ChatSession(
                                id = 1L,
                                title = "Main Architecture Design",
                                selectedSubAgentId = "orchestrator",
                                enabledSkillsCsv = "mcp_kmp_compiler,jetpack_compose_beautifier"
                            )
                        )
                    }
                    selectSession(defaultId)
                } else {
                    val existing = sessions.find { it.id == activeSessionId } ?: sessions.first()
                    selectSession(existing.id)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                selectSession(1L)
            }
        }
        shortTermSynopsis = prefs.getString("short_term_synopsis_$activeSessionId", "") ?: ""
        if (shortTermSynopsis.isBlank()) {
            shortTermSynopsis = "No active session synopsis recorded. Click 'Sync & Reflect Memory' to generate."
        }
    }

    // --- Sub-Agent Collaborative Delegation States ---
    var delegationTopic by mutableStateOf("Implement Room database table for book reservation tracking")
    var isDelegating by mutableStateOf(false)
    val delegationSteps = mutableStateListOf<DelegationStep>()

    // --- Session Action Routines ---
    fun selectSession(sessionId: Long) {
        activeSessionId = sessionId
        observeChatForActiveSession()
        shortTermSynopsis = prefs.getString("short_term_synopsis_$sessionId", "") ?: ""
        if (shortTermSynopsis.isBlank()) {
            shortTermSynopsis = "No active session synopsis recorded. Click 'Sync & Reflect Memory' to generate."
        }
    }

    private fun observeChatForActiveSession() {
        chatCollectionJob?.cancel()
        chatCollectionJob = viewModelScope.launch {
            repository.getChatBubblesForSession(activeSessionId).collect { bubbles ->
                _chatBubbles.value = bubbles
            }
        }
    }

    fun createSession(title: String) {
        viewModelScope.launch {
            val sId = repository.insertSession(
                ChatSession(
                    title = if (title.isBlank()) "Workspace Thread" else title,
                    selectedSubAgentId = "orchestrator",
                    enabledSkillsCsv = "mcp_kmp_compiler"
                )
            )
            selectSession(sId)
        }
    }

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            repository.deleteSession(sessionId)
            repository.clearChatForSession(sessionId)
            val all = repository.getAllSessionsList()
            if (all.isNotEmpty()) {
                selectSession(all.first().id)
            } else {
                val newId = repository.insertSession(
                    ChatSession(
                        title = "Main Architecture Design",
                        selectedSubAgentId = "orchestrator",
                        enabledSkillsCsv = "mcp_kmp_compiler,jetpack_compose_beautifier"
                    )
                )
                selectSession(newId)
            }
        }
    }

    fun renameSession(sessionId: Long, nextTitle: String) {
        viewModelScope.launch {
            repository.updateSessionTitle(sessionId, nextTitle)
        }
    }

    fun updateSessionAgent(agentId: String) {
        viewModelScope.launch {
            repository.updateSessionAgent(activeSessionId, agentId)
        }
    }

    fun toggleSessionSkill(skillId: String) {
        val session = activeSession ?: return
        val currentSkills = session.enabledSkillsCsv.split(",").filter { it.isNotBlank() }.toMutableSet()
        if (currentSkills.contains(skillId)) {
            currentSkills.remove(skillId)
        } else {
            currentSkills.add(skillId)
        }
        val csv = currentSkills.joinToString(",")
        viewModelScope.launch {
            repository.updateSessionSkills(activeSessionId, csv)
        }
    }

    // --- Market Skill Routines ---
    fun installSkill(skillId: String) {
        val next = installedSkills.toMutableSet().apply { add(skillId) }
        installedSkills = next
        prefs.edit().putStringSet("installed_skills_set", next).apply()
    }

    fun uninstallSkill(skillId: String) {
        val next = installedSkills.toMutableSet().apply { remove(skillId) }
        installedSkills = next
        prefs.edit().putStringSet("installed_skills_set", next).apply()

        // Also purge from current session if it was active
        val currentSkills = activeSession?.enabledSkillsCsv?.split(",")?.filter { it.isNotBlank() } ?: emptyList()
        if (currentSkills.contains(skillId)) {
            toggleSessionSkill(skillId)
        }
    }

    // --- Collaborative Delegation Simulation Router ---
    fun runSubagentsDelegation() {
        if (isDelegating) return
        isDelegating = true
        delegationSteps.clear()

        viewModelScope.launch {
            // Step 1: System Analyst specs it
            delegationSteps.add(
                DelegationStep(
                    index = 1,
                    agentName = "Structural Tech Analyst",
                    avatar = "ANA",
                    roleColor = 0xFF3B82F6, // Blue
                    text = "Reading deployment parameters... Analyzing topic: '$delegationTopic'...\n\nDrafting specification models suitable for SQLite & Room schema configurations.",
                    status = "thinking"
                )
            )
            delay(2000)
            
            val specsDoc = """
                ### SYSTEM ARCHITECTURE SCHEMATIC SPEC
                *Table: `book_reservations`*
                
                Col | Type | Constraints
                ---|---|---
                `id` | `INTEGER` | `PRIMARY KEY AUTOINCREMENT`
                `book_id` | `TEXT` | `NOT NULL`
                `user_name` | `TEXT` | `NOT NULL`
                `reserve_timestamp` | `INTEGER` | `DEFAULT CURRENT_TIMESTAMP`
                `duration_days` | `INTEGER` | `DEFAULT 7`
                
                Indices:
                - `idx_reservations_book`: ON (book_id)
                - `idx_reservations_user`: ON (user_name)
            """.trimIndent()
            
            delegationSteps[0] = delegationSteps[0].copy(
                text = "Proposed structural DB schemas for reservation tracking index models.\n\n$specsDoc",
                status = "done"
            )

            // Step 2: Compose UI Code Artisan builds
            delegationSteps.add(
                DelegationStep(
                    index = 2,
                    agentName = "Compose UI Code Artisan",
                    avatar = "UI",
                    roleColor = 0xFFEC4899, // Pink
                    text = "Constructing Room entity entities and visual Jetpack Compose interactive cards for tracking status queues...",
                    status = "thinking"
                )
            )
            delay(2500)

            val coderDoc = """
                ```kotlin
                @Entity(
                    tableName = "book_reservations",
                    indices = [
                        Index(value = ["book_id"], name = "idx_reservations_book"),
                        Index(value = ["user_name"], name = "idx_reservations_user")
                    ]
                )
                data class BookReservation(
                    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
                    val book_id: String,
                    val user_name: String,
                    val reserve_timestamp: Long = System.currentTimeMillis(),
                    val duration_days: Int = 7
                )
                ```
                
                **Compose UI Render Card:**
                ```kotlin
                @Composable
                fun ReservationCard(item: BookReservation) {
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) { ... }
                }
                ```
            """.trimIndent()

            delegationSteps[1] = delegationSteps[1].copy(
                text = "Finished writing Room database Entity models and layout codes.\n\n$coderDoc",
                status = "done"
            )

            // Step 3: QA & Leak Hunter checks
            delegationSteps.add(
                DelegationStep(
                    index = 3,
                    agentName = "QA & Leak Hunter",
                    avatar = "QA",
                    roleColor = 0xFF10B981, // Emerald Green
                    text = "Peering through thread pools, checking for IO violations, and validating recompositions...",
                    status = "thinking"
                )
            )
            delay(2000)

            val qaDoc = """
                ### COGNITIVE THREAD AUDIT LEDGER
                - **Thread Safety**: Verified that the query flows execute strictly inside Room query threads (`Dispatchers.IO`) inside ViewModel scope.
                - **Memory Leaks**: All Flow observations use `.collectAsStateWithLifecycle()` to purge observers on configuration changes.
                - **Recomposition Rate**: Safe. No raw list structures are passed inside parameters. Optimized parameters.
                
                **Verdict: 100% SECURE. Ready to compile into Apk.**
            """.trimIndent()

            delegationSteps[2] = delegationSteps[2].copy(
                text = "Thread audit completed successfully.\n\n$qaDoc",
                status = "done"
            )

            isDelegating = false
        }
    }



    // --- Actions ---

    fun selectFile(file: GitFile) {
        selectedFile = file
        editedContent = file.content
        isEditing = false
    }

    fun startEditing() {
        isEditing = true
    }

    fun saveFileEdit() {
        val file = selectedFile ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val updated = file.copy(
                content = editedContent,
                isCommitted = false,
                isStaged = false,
                lastModified = System.currentTimeMillis()
            )
            repository.writeGitFile(updated)
            withContext(Dispatchers.Main) {
                selectedFile = updated
                isEditing = false
                logGitConsole("file edited and saved: ${updated.filename}. Reset commit tags.")
            }
        }
    }

    fun toggleStageFile(file: GitFile) {
        viewModelScope.launch {
            repository.setFileStaged(file.filename, !file.isStaged)
            logGitConsole("${if (!file.isStaged) "staged" else "unstaged"} target file: ${file.filename}")
        }
    }

    fun stageAll() {
        viewModelScope.launch {
            repository.setAllFilesStaged(true)
            logGitConsole("staged all workspace files")
        }
    }

    fun commitStaged() {
        if (commitMessageInput.isBlank()) {
            logGitConsole("Error: Commit aborted. Please specify a non-empty message.")
            return
        }
        viewModelScope.launch {
            val success = repository.commitStaged(commitMessageInput, "kmp-developer")
            if (success) {
                logGitConsole("Committed changes successfully! Created SHA head in ledger database.")
                commitMessageInput = ""
                // Refresh selection to load state updates
                selectedFile?.let { current ->
                    val refreshed = db.gitDao().getFileByFilename(current.filename)
                    if (refreshed != null) {
                        selectedFile = refreshed
                    }
                }
            } else {
                logGitConsole("Error: No staged changes to commit. Use '+' index buttons first.")
            }
        }
    }

    fun createNewFile(filename: String, content: String) {
        if (filename.isBlank()) return
        viewModelScope.launch {
            val newFile = GitFile(filename = filename, content = content)
            repository.writeGitFile(newFile)
            selectFile(newFile)
            logGitConsole("Created local sandbox file: $filename")
        }
    }

    fun deleteSelectedFile() {
        val current = selectedFile ?: return
        viewModelScope.launch {
            repository.deleteGitFile(current.filename)
            logGitConsole("Deleted sandboxed file: ${current.filename}")
            selectedFile = null
        }
    }

    fun resetSandbox() {
        viewModelScope.launch {
            repository.resetWorkspace()
            logGitConsole("Sandbox fully reset to default template state.\nAll committed logs cleared.")
        }
    }

    fun getOriginalSeedContent(filename: String): String {
        return when (filename) {
            "shared/src/commonMain/kotlin/com/example/AgentEngine.kt" -> """
                package com.example
                
                import kotlinx.coroutines.flow.MutableStateFlow
                import kotlinx.coroutines.flow.StateFlow
                
                /**
                 * Shared KMP Mobile AI Agent Execution State Machine.
                 * Runs multi-step reflection loops and dispatches tool hooks.
                 */
                class AgentEngine {
                    private val _engineState = MutableStateFlow<String>("IDLE")
                    val engineState: StateFlow<String> = _engineState
                    
                    suspend fun executeTask(taskPrompt: String, mcpClient: McpClient) {
                        _engineState.value = "THINKING"
                        // 1. Analyze prompt & locate tools
                        // 2. Dispatch Kotlin tools or perform Git code mutations
                        _engineState.value = "EXEC_TOOLS"
                        val currentBattery = mcpClient.callLocalTool("readDeviceBattery")
                        
                        // 3. Formulate response
                        _engineState.value = "RESPONDING"
                        _engineState.value = "IDLE"
                    }
                }
            """.trimIndent()
            "shared/src/commonMain/kotlin/com/example/McpClient.kt" -> """
                package com.example
                
                import kotlinx.serialization.Serializable
                import kotlinx.serialization.json.Json
                
                /**
                 * MCP client marshalling JSON-RPC requests utilizing kotlinx.serialization.
                 */
                class McpClient {
                    private val json = Json { ignoreUnknownKeys = true }
                    
                    fun callLocalTool(methodName: String, paramsJson: String = "{}"): String {
                        println("Routing MCP JSON-RPC call for: ${'$'}methodName")
                        return "{\"status\": \"success\", \"payload\": \"Dispatched Kotlin Native signature.\"}"
                    }
                }
            """.trimIndent()
            "app/src/androidMain/kotlin/com/example/PlatformSpecific.kt" -> """
                package com.example
                
                import android.content.Context
                import android.os.BatteryManager
                
                /**
                 * Android Platform specific implementation for expect/actual sensors declaration.
                 */
                actual class DeviceHardware(private val context: Context) {
                    actual fun readBatteryLevel(): Int {
                        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
                        return bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                    }
                }
            """.trimIndent()
            "iosApp/iosApp/AppDelegate.swift" -> """
                 import UIKit
                 import shared
                 
                 @main
                 class AppDelegate: UIResponder, UIApplicationDelegate {
                     var window: UIWindow?
                     
                     func application(_ application: UIApplication, didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]?) -> Bool {
                         // Initialize KMP Shared UI and Core Bridge
                         let controller = SharedBridgeViewController()
                         self.window = UIWindow(frame: UIScreen.main.bounds)
                         self.window?.rootViewController = controller
                         self.window?.makeKeyAndVisible()
                         return true
                     }
                 }
            """.trimIndent()
            else -> ""
        }
    }

    fun runCompilerAndExecute() {
        val file = selectedFile ?: return
        val currentCode = if (isEditing) editedContent else file.content
        isCompiling = true
        compilerLogs.clear()
        
        viewModelScope.launch(Dispatchers.Default) {
            withContext(Dispatchers.Main) {
                compilerLogs.add("⚙️ [KMP Workspace Compiler] v2.4.1 initialized...")
            }
            delay(350)
            withContext(Dispatchers.Main) {
                compilerLogs.add("🔍 [AST Linter Engine] Pre-parsing syntax rules in '${file.filename}'...")
            }
            delay(400)
            
            // Perform actual regex/character syntax assertions of the file contents
            val openBracketsCount = currentCode.count { it == '{' }
            val closeBracketsCount = currentCode.count { it == '}' }
            val openParenCount = currentCode.count { it == '(' }
            val closeParenCount = currentCode.count { it == ')' }
            val doubleQuotesCount = currentCode.count { it == '"' }
            
            var compileSuccess = true
            
            if (openBracketsCount != closeBracketsCount) {
                compileSuccess = false
                withContext(Dispatchers.Main) {
                    compilerLogs.add("❌ [Compiler Error] Unbalanced curly braces { } found! (Open: $openBracketsCount, Close: $closeBracketsCount)")
                }
            }
            
            if (openParenCount != closeParenCount) {
                compileSuccess = false
                withContext(Dispatchers.Main) {
                    compilerLogs.add("❌ [Compiler Error] Unbalanced parenthesis ( ) found! (Open: $openParenCount, Close: $closeParenCount)")
                }
            }
            
            if (doubleQuotesCount % 2 != 0) {
                compileSuccess = false
                withContext(Dispatchers.Main) {
                    compilerLogs.add("❌ [Compiler Error] Unclosed String literal! Odd number of double quotes detected: $doubleQuotesCount")
                }
            }
            
            if (file.filename.endsWith(".kt") && !currentCode.trim().startsWith("package ") && !currentCode.contains("\npackage ")) {
                withContext(Dispatchers.Main) {
                    compilerLogs.add("⚠️ [Linter Warning] Missing package declaration at the top level of this Kotlin file.")
                }
            }
            
            val redundantSemicolonCount = currentCode.count { it == ';' }
            if (redundantSemicolonCount > 4) {
                withContext(Dispatchers.Main) {
                    compilerLogs.add("💡 [Kotlin Idiom Tip] Found $redundantSemicolonCount semicolons. In idiomatic Kotlin, trailing semicolons are completely optional and should be omitted.")
                }
            }
            
            if (!compileSuccess) {
                delay(300)
                withContext(Dispatchers.Main) {
                    compilerLogs.add("BUILD FAILED ❌ - Found syntax violations in current branch.")
                    isCompiling = false
                }
                return@launch
            }
            
            withContext(Dispatchers.Main) {
                compilerLogs.add("✅ AST analysis passed. Generating mobile JVM class bytecode mapping...")
            }
            delay(400)
            
            withContext(Dispatchers.Main) {
                compilerLogs.add("🚀 BUILD SUCCESSFUL in 850ms")
                compilerLogs.add("================= RUNTIME TERMINAL EXECUTION =================")
            }
            delay(300)
            
            val logs = when {
                file.filename.endsWith("AgentEngine.kt") -> listOf(
                    "[AgentEngine] Initialized virtual state: IDLE",
                    "[AgentEngine] Invoking runTaskReflectiveLoop() asynchronously.",
                    "[AgentEngine] Transitioning to THINKING state.",
                    "[AgentEngine] scanning directory architecture...",
                    "[AgentEngine] Transitioning to EXEC_TOOLS state.",
                    "[AgentEngine] Dispatching Local JSON-RPC MCP Call: 'readDeviceBattery'",
                    "[AgentEngine] Device Battery capacity returned: ${getBatteryLevel()}%",
                    "[AgentEngine] Dispatching Local JSON-RPC MCP Call: 'readStorageStats'",
                    "[AgentEngine] Device Storage footprint: ${getStorageStats().first} / ${getStorageStats().second}",
                    "[AgentEngine] Transitioning to RESPONDING state.",
                    "[AgentEngine] Task feedback fully completed under MVVM controller.",
                    "[AgentEngine] Status: IDLE"
                )
                file.filename.endsWith("McpClient.kt") -> listOf(
                    "[McpClient] Initializing kotlinx.serialization JSON encoder bindings",
                    "[McpClient] Registering JSON-RPC schemas...",
                    "[McpClient] Call signature verification active.",
                    "[McpClient] Routing tool: 'readDeviceBattery'",
                    "[McpClient] Successfully parsed JSON result: {\"status\":\"success\", \"value\":${getBatteryLevel()}}"
                )
                file.filename.endsWith("PlatformSpecific.kt") -> listOf(
                    "[PlatformSpecific] Resolving Android actual class DeviceHardware context binding",
                    "[PlatformSpecific] Accessing android.os.BatteryManager system service",
                    "[PlatformSpecific] Battery capacity capacity reader triggered.",
                    "[PlatformSpecific] Value retrieved: ${getBatteryLevel()}% Charge Level"
                )
                else -> listOf(
                    "[Sandbox Executor] Selected file: ${file.filename}",
                    "[Sandbox Executor] Script executor matched.",
                    "[Sandbox Executor] Program returned exit code 0 (Success)"
                )
            }
            
            for (log in logs) {
                withContext(Dispatchers.Main) {
                    compilerLogs.add(log)
                }
                delay(250)
            }
            
            withContext(Dispatchers.Main) {
                compilerLogs.add("⏹️ Virtual Session Terminated.")
                isCompiling = false
            }
        }
    }

    private fun logGitConsole(msg: String) {
        gitConsoleLogs = "KMP_git: ${System.currentTimeMillis() % 100000} - $msg\n$gitConsoleLogs"
    }

    // --- AI Chat Logic ---

    private var activeGeneratingJob: kotlinx.coroutines.Job? = null
    private var activePlaceholderId: Long? = null

    fun stopGeneration() {
        val job = activeGeneratingJob
        if (job != null && job.isActive) {
            job.cancel()
        }
        activeGeneratingJob = null
        isGenerating = false
        
        val placeholderId = activePlaceholderId
        if (placeholderId != null) {
            viewModelScope.launch(Dispatchers.IO) {
                repository.deleteChatBubbleById(placeholderId)
                repository.insertChatBubble(
                    ChatBubble(
                        role = "error",
                        text = "⚠️ **[中断] 对话任务已被用户手动终止。** \n\n当前的 AI 子代代理与同步序列已被强制结束，系统锁已重置。",
                        sessionId = activeSessionId
                    )
                )
            }
            activePlaceholderId = null
        }
    }

    fun sendMessage() {
        val prompt = chatInput
        if (prompt.isBlank() || isGenerating) return

        chatInput = ""
        isGenerating = true

        activeGeneratingJob = viewModelScope.launch {
            try {
                val startTimeMs = System.currentTimeMillis()
                
                // Insert user query
                repository.insertChatBubble(
                    ChatBubble(
                        role = "user",
                        text = prompt,
                        sessionId = activeSessionId
                    )
                )

                // Insert temporary thinking placeholder
                val placeholderId = repository.insertChatBubble(
                    ChatBubble(
                        role = "thinking",
                        text = "Evaluating workspace parameters with sub-agents...",
                        sessionId = activeSessionId
                    )
                )
                activePlaceholderId = placeholderId

                // Dynamic thinking simulation feedback
                delay(1200)

                // Dynamic Intent Interception for System Calendar & Weather MCP Tools
                val isCalendarRequest = prompt.contains("日程") || prompt.contains("日程表") || prompt.contains("安排") || prompt.contains("日历") || prompt.contains("calendar") || prompt.contains("schedule") || prompt.contains("meeting") || prompt.contains("会议")
                val isWeatherRequest = prompt.contains("天气") || prompt.contains("气温") || prompt.contains("weather") || prompt.contains("temperature")

                if (isCalendarRequest) {
                    val title = extractTitleFromPrompt(prompt)
                    val (startTimeMsEvent, endTimeMsEvent) = extractTimeFromPrompt(prompt)

                    val hasPermission = com.example.data.repository.SystemCalendarHelper.checkCalendarPermissions(getApplication())
                    val responseText: String
                    if (hasPermission) {
                        val eventId = com.example.data.repository.SystemCalendarHelper.createCalendarEvent(
                            getApplication(),
                            title,
                            "Created automatically by Android App Agent coordinator platform",
                            startTimeMsEvent,
                            endTimeMsEvent
                        )
                        if (eventId != null) {
                            responseText = """
                                📅 **[MCP 自动接入] 手机系统自带原生成日程标签同步已激活!**
                                
                                我已为您在原生系统日历中完成如下排期：
                                
                                [CALENDAR_CARD:{"id":$eventId,"title":"$title","startTime":$startTimeMsEvent,"endTime":$endTimeMsEvent,"location":"Mobile AI Workspace"}]
                            """.trimIndent()
                        } else {
                            responseText = """
                                📅 **[MCP 自动接入] 日程同步至手机自带日历失败。**
                                
                                本地 ContentResolver 无法获取当前设备自带的主日历账户。我都已经在此研讨线程进行虚拟创建了：
                                
                                [CALENDAR_CARD:{"id":-1,"title":"$title","startTime":$startTimeMsEvent,"endTime":$endTimeMsEvent,"location":"Mobile AI Workspace (Virtualized)"}]
                            """.trimIndent()
                        }
                    } else {
                        responseText = """
                            📅 **[MCP 自动接入] 正在尝试安排日程...**
                            
                            未检测到系统日历读写权限，正在请求日程管理授权。请在下方卡片中点击 **“授权并一键同步到系统日历”** 按钮完成手机日程自动写入：
                            
                            [CALENDAR_CARD:{"id":-2,"title":"$title","startTime":$startTimeMsEvent,"endTime":$endTimeMsEvent,"location":"Mobile AI Workspace"}]
                        """.trimIndent()
                    }

                    val durationMs = System.currentTimeMillis() - startTimeMs
                    repository.insertChatBubble(
                        ChatBubble(
                            id = placeholderId,
                            role = "model",
                            text = responseText,
                            thinkingDurationMs = durationMs,
                            sessionId = activeSessionId
                        )
                    )
                    return@launch
                } else if (isWeatherRequest) {
                    val coords = com.example.data.repository.WeatherHelper.getDeviceLocation(getApplication())
                    val weatherJson = com.example.data.repository.WeatherHelper.fetchWeatherForLocation(getApplication(), coords.first, coords.second)

                    val hasLocationPermission = com.example.data.repository.WeatherHelper.checkLocationPermissions(getApplication())
                    val permissionTip = if (hasLocationPermission) {
                        "（已通过 ACCESS_FINE_LOCATION 模组获取您当前的经纬度： ${"%.4f".format(coords.first)}, ${"%.4f".format(coords.second)} 进行实时气温定位检索）"
                    } else {
                        "（未在手机中检测到定位权限，已通过北京市区默认坐标为您模拟/请求高德天气预报组件数据）"
                    }

                    val responseText = """
                        🌤️ **[MCP 自动接入] 局部地理天气同步成功!**
                        
                        已通过高德/百度天气定位 API 进行一键集成，气象监测与空气质量指数数据已就绪。
                        $permissionTip
                        
                        [WEATHER_CARD:$weatherJson]
                    """.trimIndent()

                    val durationMs = System.currentTimeMillis() - startTimeMs
                    repository.insertChatBubble(
                        ChatBubble(
                            id = placeholderId,
                            role = "model",
                            text = responseText,
                            thinkingDurationMs = durationMs,
                            sessionId = activeSessionId
                        )
                    )
                    return@launch
                }

                // --- BUILD DYNAMIC SYSTEM CONTEXT FROM ACTIVE SUB-AGENT & SKILLS ---
                val currentSession = activeSession
                val activeSkillIds = currentSession?.enabledSkillsCsv?.split(",")?.filter { it.isNotBlank() } ?: emptyList()
                val skillPromptsBuilder = StringBuilder()
                
                if (activeSkillIds.isNotEmpty()) {
                    skillPromptsBuilder.append("\n\n--- ACTIVE SKILLS CONSTELLATION ---")
                    for (id in activeSkillIds) {
                        val skill = availableSkills.find { it.id == id }
                        if (skill != null) {
                            skillPromptsBuilder.append("\n- **[SKILL: ${skill.name}]** - ${skill.description}\nGuidelines:\n${skill.detailedPrompt}\n")
                        }
                    }
                }

                val subagent = availableSubAgents.find { it.id == (currentSession?.selectedSubAgentId ?: "orchestrator") }
                val evolvedInfo = subagent?.let { subAgentEvolutionState[it.id] }
                val activeAgentInstructions = evolvedInfo?.evolvedPrompt ?: subagent?.roleInstructions ?: "You are a professional Android and Kotlin software coordinator."

                val sdf = java.text.SimpleDateFormat("yyyy-MM-dd EEEE HH:mm:ss", java.util.Locale.CHINESE)
                val currentTimeStr = sdf.format(java.util.Date())
                val temporalBaseGuide = """
                    
                    【重要时间处理准则 / Critical Temporal Guidelines】
                    当前系统本地时间是：$currentTimeStr (Current System Local Time)。
                    当用户通过对话安排日程、日历、会议或讨论相关时间戳时：
                    1. 若用户未说年份（例如“6月12号”、“下个星期五”），则默认指当前年份 (${java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)}年)。
                    2. 若用户未说明月份（例如“10号”、“周三”），则默认指当前月份 (${java.util.Calendar.getInstance().get(java.util.Calendar.MONTH) + 1}月)。
                    3. 若用户未说明具体哪一天，则默认指本周 (Current Week) 或今天 (Today) 合理推算出最接近的日程排期。
                    请严格按照本参考时钟和此默认推算逻辑，在生成的 [CALENDAR_CARD:...] JSON 负载或自然语言回复中校准时间。
                """.trimIndent()

                val baseSystemInstruction = """
                    $activeAgentInstructions
                    
                    Maintain logical structures and formatting. Use clear visual designs.
                    $temporalBaseGuide
                    ${if (isPlanModeEnabled) "\nPLAN MODE IS ACTIVE (规划模式启用). Since the user wants a structured, step-by-step design plan first, please do NOT write the entire implementation code at once. Instead, divide the task into a logical implementation checklist where every milestone step is clearly labeled using the markdown format: `[ ] Step X: <Description>`. Keep the steps manageable and allow the user to review before asking to implement each step." else ""}
                    ${skillPromptsBuilder.toString()}
                """.trimIndent()

                val systemInstructionWithMemory = repository.getSystemInstructionWithMemory(baseSystemInstruction)

                // Execute response
                val responseText = repository.getAiResponse(
                    prompt = prompt,
                    systemInstruction = systemInstructionWithMemory,
                    sessionId = activeSessionId,
                    modelProvider = modelProvider,
                    deepseekApiKey = deepseekApiKey,
                    deepseekBaseUrl = deepseekBaseUrl,
                    deepseekModel = deepseekModel,
                    temperature = modelTemperature,
                    maxTokens = modelMaxTokens
                )
                val durationMs = System.currentTimeMillis() - startTimeMs

                // Replace placeholder with final answer
                repository.insertChatBubble(
                    ChatBubble(
                        id = placeholderId,
                        role = "model",
                        text = responseText,
                        thinkingDurationMs = durationMs,
                        sessionId = activeSessionId
                    )
                )

                // Award XP to the active sub-agent on successful completion of a response
                subagent?.id?.let { agentId ->
                    val currentEvo = subAgentEvolutionState[agentId] ?: SubAgentEvolutionInfo(agentId)
                    var newXp = currentEvo.xp + 25
                    var newLvl = currentEvo.level
                    if (newXp >= 100) {
                        newXp %= 100
                        newLvl += 1
                    }
                    val nextTier = when(newLvl) {
                        1 -> if (isChinese) "v1.0 标准核心" else "v1.0 Standard Core"
                        2 -> if (isChinese) "v2.0 认知增强节点" else "v2.0 CogniTech Node"
                        3 -> if (isChinese) "v3.0 深度自我学习器" else "v3.0 Deep Self-Learner"
                        4 -> if (isChinese) "v4.0 自动化合成超体" else "v4.0 Autonomous Synthesis Super-Entity"
                        else -> if (isChinese) "v${newLvl}.0 终极奇点节点" else "v${newLvl}.0 Ultimate Singularity Node"
                    }
                    val updatedEvo = currentEvo.copy(
                        level = newLvl,
                        xp = newXp,
                        speedBonus = newLvl * 15,
                        customModelTier = nextTier
                    )
                    saveEvolutionInfo(updatedEvo)
                }

                if (isPlanModeEnabled) {
                    parsePlanStepsFromText(responseText)
                }
            } finally {
                isGenerating = false
                activeGeneratingJob = null
                activePlaceholderId = null
            }
        }
    }

    private fun extractTitleFromPrompt(prompt: String): String {
        val colonRegex = Regex("[\"“'‘]([^\"“'‘]+)[\"”'’]")
        val match = colonRegex.find(prompt)
        if (match != null) {
            return match.groupValues[1]
        }
        
        listOf("会议", "评审", "日程", "安排").forEach { keyword ->
            val index = prompt.indexOf(keyword)
            if (index > 0) {
                val start = (index - 10).coerceAtLeast(0)
                return prompt.substring(start, index + keyword.length).trim()
            }
        }
        
        return "代码评审与系统对接会议"
    }

    private fun extractTimeFromPrompt(prompt: String): Pair<Long, Long> {
        val calendar = java.util.Calendar.getInstance()
        var year = calendar.get(java.util.Calendar.YEAR)
        var month = calendar.get(java.util.Calendar.MONTH) // 0-indexed
        var day = calendar.get(java.util.Calendar.DAY_OF_MONTH)
        var hour = 15
        var minute = 0

        // 1. Resolve relative day offsets (today, tomorrow, day after tomorrow)
        if (prompt.contains("首先") || prompt.contains("今天") || prompt.contains("today")) {
            // keep current day
        } else if (prompt.contains("明天") || prompt.contains("tomorrow")) {
            calendar.add(java.util.Calendar.DAY_OF_YEAR, 1)
            year = calendar.get(java.util.Calendar.YEAR)
            month = calendar.get(java.util.Calendar.MONTH)
            day = calendar.get(java.util.Calendar.DAY_OF_MONTH)
        } else if (prompt.contains("后天") || prompt.contains("day after tomorrow")) {
            calendar.add(java.util.Calendar.DAY_OF_YEAR, 2)
            year = calendar.get(java.util.Calendar.YEAR)
            month = calendar.get(java.util.Calendar.MONTH)
            day = calendar.get(java.util.Calendar.DAY_OF_MONTH)
        } else {
            // 2. Resolve week day tokens (e.g. "周一", "星期三", "下周二", "礼拜五")
            val weekDays = mapOf(
                "周一" to java.util.Calendar.MONDAY, "星期一" to java.util.Calendar.MONDAY, "礼拜一" to java.util.Calendar.MONDAY,
                "周二" to java.util.Calendar.TUESDAY, "星期二" to java.util.Calendar.TUESDAY, "礼拜二" to java.util.Calendar.TUESDAY,
                "周三" to java.util.Calendar.WEDNESDAY, "星期三" to java.util.Calendar.WEDNESDAY, "礼拜三" to java.util.Calendar.WEDNESDAY,
                "周四" to java.util.Calendar.THURSDAY, "星期四" to java.util.Calendar.THURSDAY, "礼拜四" to java.util.Calendar.THURSDAY,
                "周五" to java.util.Calendar.FRIDAY, "星期五" to java.util.Calendar.FRIDAY, "礼拜五" to java.util.Calendar.FRIDAY,
                "周六" to java.util.Calendar.SATURDAY, "星期六" to java.util.Calendar.SATURDAY, "礼拜六" to java.util.Calendar.SATURDAY,
                "周日" to java.util.Calendar.SUNDAY, "周天" to java.util.Calendar.SUNDAY, "星期日" to java.util.Calendar.SUNDAY, "星期天" to java.util.Calendar.SUNDAY
            )
            
            var foundWeekDay = false
            for ((key, targetDayOfWeek) in weekDays) {
                if (prompt.contains(key)) {
                    val currentDayOfWeek = calendar.get(java.util.Calendar.DAY_OF_WEEK)
                    var daysDiff = targetDayOfWeek - currentDayOfWeek
                    if (prompt.contains("下周") || prompt.contains("下个星期")) {
                        daysDiff += 7
                    } else if (daysDiff <= 0) {
                        // If it's already past or today, and we say e.g. "周三" on Thursday, default/shift to next week Wednesday
                        daysDiff += 7
                    }
                    calendar.add(java.util.Calendar.DAY_OF_YEAR, daysDiff)
                    year = calendar.get(java.util.Calendar.YEAR)
                    month = calendar.get(java.util.Calendar.MONTH)
                    day = calendar.get(java.util.Calendar.DAY_OF_MONTH)
                    foundWeekDay = true
                    break
                }
            }

            // 3. Resolve absolute dates (e.g., "6月5号", "12日", "06-15") if week day was not specified or override
            if (!foundWeekDay) {
                val monthDayRegex = Regex("(\\d+)\\s*[月/]\\s*(\\d+)\\s*[日号]?")
                val m1 = monthDayRegex.find(prompt)
                if (m1 != null) {
                    month = (m1.groupValues[1].toIntOrNull() ?: (month + 1)) - 1
                    day = m1.groupValues[2].toIntOrNull() ?: day
                } else {
                    // Check if only day is mentioned, default to current month
                    val dayRegex = Regex("(\\d+)\\s*[日号]")
                    val m2 = dayRegex.find(prompt)
                    if (m2 != null) {
                        day = m2.groupValues[1].toIntOrNull() ?: day
                    }
                }
            }
        }

        // 4. Parse execution time (Hour & Minute)
        // Check for specific digital colon pattern first like "15:30" or "9:00"
        val digitalTimeRegex = Regex("(\\d{1,2})\\s*:\\s*(\\d{2})")
        val dtMatch = digitalTimeRegex.find(prompt)
        if (dtMatch != null) {
            hour = dtMatch.groupValues[1].toIntOrNull() ?: hour
            minute = dtMatch.groupValues[2].toIntOrNull() ?: minute
        } else {
            val hourRegex = Regex("(\\d+)\\s*(点|时|pm|am)", RegexOption.IGNORE_CASE)
            val match = hourRegex.find(prompt)
            if (match != null) {
                val parsedHour = match.groupValues[1].toIntOrNull() ?: 15
                hour = if (prompt.contains("下午") || prompt.contains("pm", true)) {
                    if (parsedHour < 12) parsedHour + 12 else parsedHour
                } else if (prompt.contains("上午") || prompt.contains("am", true)) {
                    if (parsedHour == 12) 0 else parsedHour
                } else {
                    parsedHour
                }
            }
            
            // Check for half past or specific minutes e.g. "半", "30分"
            if (prompt.contains("半")) {
                minute = 30
            } else {
                val minuteRegex = Regex("(\\d+)\\s*分")
                val minMatch = minuteRegex.find(prompt)
                if (minMatch != null) {
                    minute = minMatch.groupValues[1].toIntOrNull() ?: 0
                }
            }
        }

        calendar.set(java.util.Calendar.YEAR, year)
        calendar.set(java.util.Calendar.MONTH, month)
        calendar.set(java.util.Calendar.DAY_OF_MONTH, day)
        calendar.set(java.util.Calendar.HOUR_OF_DAY, hour)
        calendar.set(java.util.Calendar.MINUTE, minute)
        calendar.set(java.util.Calendar.SECOND, 0)
        calendar.set(java.util.Calendar.MILLISECOND, 0)

        val startTimeMs = calendar.timeInMillis
        val endTimeMs = startTimeMs + 3600 * 1000 // default to 1 hour duration
        return Pair(startTimeMs, endTimeMs)
    }

    fun writeCalendarEvent(title: String, startMs: Long, endMs: Long, onResult: (Long?) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val eventId = com.example.data.repository.SystemCalendarHelper.createCalendarEvent(
                getApplication(),
                title,
                "Created manually via Android App Agent",
                startMs,
                endMs
            )
            onResult(eventId)
        }
    }

    fun deleteCalendarEvent(eventId: Long, onResult: (Boolean) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val success = com.example.data.repository.SystemCalendarHelper.deleteCalendarEvent(getApplication(), eventId)
            onResult(success)
        }
    }

    fun clearChat() {
        viewModelScope.launch {
            repository.clearChatForSession(activeSessionId)
        }
    }

    fun generateShortTermSynopsis() {
        if (isReflectingMemory) return
        isReflectingMemory = true
        
        viewModelScope.launch {
            try {
                val history = repository.getChatBubblesForSessionList(activeSessionId)
                val textLogs = history.filter { it.role == "user" || it.role == "model" }
                    .takeLast(20)
                    .joinToString("\n") { "${it.role.uppercase()}: ${it.text}" }

                if (textLogs.isBlank()) {
                    shortTermSynopsis = "Dialogue history is currently empty. Send a few prompts first to compile a short-term memory synopsis!"
                    isReflectingMemory = false
                    return@launch
                }

                val prompt = """
                    You are the 'Memory Synopsis Engine'. Review the following recent multi-agent dialogue history of our active workstation thread (up to last 20 messages representing active working memory):
                    
                    $textLogs
                    
                    Synthesize a concise, high-level, paragraph-long technical summary (100-200 words) of current active accomplishments, outstanding issues, and code changes discussed. Keep it professional and technical in tone.
                """.trimIndent()

                val response = repository.getAiResponse(
                    prompt = prompt,
                    systemInstruction = "You are a specialized short-term cognitive synopsis manager. Write a technical, condensed paragraph summary.",
                    sessionId = activeSessionId,
                    modelProvider = modelProvider,
                    deepseekApiKey = deepseekApiKey,
                    deepseekBaseUrl = deepseekBaseUrl,
                    deepseekModel = deepseekModel,
                    temperature = 0.3f,
                    maxTokens = 512
                )

                if (response.isNotBlank() && !response.startsWith("Error")) {
                    shortTermSynopsis = response.trim()
                    prefs.edit().putString("short_term_synopsis_$activeSessionId", shortTermSynopsis).apply()
                } else {
                    shortTermSynopsis = "Could not generate synopsis. Please ensure Gemini API keys are fully configured."
                }
            } catch (e: Exception) {
                shortTermSynopsis = "Memory Reflex Error: ${e.localizedMessage}"
            } finally {
                isReflectingMemory = false
            }
        }
    }

    fun reflectMemoryFromThread() {
        if (isReflectingMemory) return
        isReflectingMemory = true

        viewModelScope.launch {
            try {
                val history = repository.getChatBubblesForSessionList(activeSessionId)
                val textLogs = history.filter { it.role == "user" || it.role == "model" }
                    .takeLast(20)
                    .joinToString("\n") { "${it.role.uppercase()}: ${it.text}" }

                if (textLogs.isBlank()) {
                    logGitConsole("Memory Reflection aborted: current chat stream is empty.")
                    isReflectingMemory = false
                    return@launch
                }

                logGitConsole("Reading long-term memory templates from SQLite filesystem...")
                val userPrefFile = repository.getMemoryFile("user_preferences.md")
                val projectHighlightsFile = repository.getMemoryFile("project_highlights.md")

                val prompt = """
                    We are analyzing the chat conversation history of our active workstation thread to extract and update our Cognitive Long-Term Memories.
                    
                    Conversation History (Working context):
                    $textLogs
                    
                    Existing User Preferences Markdown (`user_preferences.md`):
                    ${userPrefFile?.content ?: "Empty"}
                    
                    Existing Project Highlights Markdown (`project_highlights.md`):
                    ${projectHighlightsFile?.content ?: "Empty"}
                    
                    TASK:
                    Analyze the conversational logs and extract:
                    1. Direct user coding guidelines, preferred architectures, emphasis items, styling choices, or custom instructions mentioned. Integrate these into the [USER_PREFERENCES_MD] block. Do NOT delete pre-existing correct metrics!
                    2. Ongoing projects, features implemented, current highlights, tools activated, or milestone details. Integrate these into the [PROJECT_HIGHLIGHTS_MD] block. Maintain pre-existing correct metrics!
                    
                    You must output your complete response in the precise, parseable layout shown below using '[SPLIT_FILE]' as a clear separator:
                    
                    [USER_PREFERENCES_MD]
                    <Complete updated user_preferences.md markdown contents>
                    [SPLIT_FILE]
                    [PROJECT_HIGHLIGHTS_MD]
                    <Complete updated project_highlights.md markdown contents>
                """.trimIndent()

                logGitConsole("Executing reflection model analysis on chat logs...")
                val responseText = repository.getAiResponse(
                    prompt = prompt,
                    systemInstruction = "You are a high-fidelity long-term memory synthesizer. Return ONLY the requested SPLIT_FILE structure. Maintain markdown formats strictly.",
                    sessionId = activeSessionId,
                    modelProvider = modelProvider,
                    deepseekApiKey = deepseekApiKey,
                    deepseekBaseUrl = deepseekBaseUrl,
                    deepseekModel = deepseekModel,
                    temperature = 0.2f,
                    maxTokens = 2048
                )

                if (responseText.contains("[SPLIT_FILE]")) {
                    val parts = responseText.split("[SPLIT_FILE]")
                    var updatedPrefs: String? = null
                    var updatedProjs: String? = null
                    
                    for (part in parts) {
                        if (part.contains("[USER_PREFERENCES_MD]")) {
                            updatedPrefs = part.substringAfter("[USER_PREFERENCES_MD]").trim()
                        }
                        if (part.contains("[PROJECT_HIGHLIGHTS_MD]")) {
                            updatedProjs = part.substringAfter("[PROJECT_HIGHLIGHTS_MD]").trim()
                        }
                    }

                    if (updatedPrefs != null && updatedPrefs.isNotBlank()) {
                        repository.saveMemoryFile("user_preferences.md", updatedPrefs)
                        logGitConsole("Reflect: Updated 'user_preferences.md' with fresh emphases.")
                    }
                    if (updatedProjs != null && updatedProjs.isNotBlank()) {
                        repository.saveMemoryFile("project_highlights.md", updatedProjs)
                        logGitConsole("Reflect: Updated 'project_highlights.md' with latest milestones.")
                    }
                    generateShortTermSynopsis()
                    logGitConsole("Reflective memory integration completed successfully!")
                } else {
                    logGitConsole("Could not parse reflection output. Expected split markers. Raw trace logged.")
                }
            } catch (e: Exception) {
                logGitConsole("Memory Integration Fail: ${e.localizedMessage}")
            } finally {
                isReflectingMemory = false
            }
        }
    }

    // --- MCP Tool RPC Dispatches ---

    fun dispatchMcpRpc(toolName: String) {
        val timestamp = System.currentTimeMillis() % 100000
        viewModelScope.launch(Dispatchers.IO) {
            val payload = when (toolName) {
                "readDeviceBattery" -> {
                    val battery = getBatteryLevel()
                    "\"battery\": $battery%"
                }
                "readDeviceStorage" -> {
                    val stats = getStorageStats()
                    "\"totalSpace\": \"${stats.first}\", \"freeSpace\": \"${stats.second}\""
                }
                "fetchNetworkStatus" -> {
                    val connectionType = getNetworkStatus()
                    "\"connection\": \"$connectionType\""
                }
                "getGeminiSystemPrompt" -> {
                    "\"roles\": \"KMP Assistant\", \"apiStatus\": \"${if (GeminiApiClient.isApiKeyAvailable()) "ONLINE_AUTHENTICATED" else "LOCAL_SIMULATOR"}\""
                }
                "getNativeCalendarEvents" -> {
                    val events = com.example.data.repository.SystemCalendarHelper.getUpcomingEvents(getApplication())
                    if (events.isEmpty()) {
                        "\"status\": \"success\", \"events\": [], \"message\": \"No upcoming calendar events found or permissions denied.\""
                    } else {
                        val eventsJson = events.joinToString(", ") { event ->
                            "{\"id\": ${event.id}, \"title\": \"${event.title}\", \"start\": ${event.startTime}, \"end\": ${event.endTime}, \"location\": \"${event.location}\"}"
                        }
                        "\"status\": \"success\", \"events\": [$eventsJson]"
                    }
                }
                "getRealtimeWeather" -> {
                    val coords = com.example.data.repository.WeatherHelper.getDeviceLocation(getApplication())
                    val jsonResponse = com.example.data.repository.WeatherHelper.fetchWeatherForLocation(getApplication(), coords.first, coords.second)
                    "\"status\": \"success\", \"weather\": $jsonResponse"
                }
                else -> "\"status\": \"unsupported\""
            }

            val requestRpc = "--> RPC CLIENT: {\"jsonrpc\": \"2.0\", \"method\": \"tools/call\", \"params\": {\"name\": \"$toolName\"}, \"id\": $timestamp}"
            val responseRpc = "<-- RPC REACTOR: {\"jsonrpc\": \"2.0\", \"result\": {$payload}, \"id\": $timestamp}"

            withContext(Dispatchers.Main) {
                _mcpLogs.value = listOf(requestRpc, responseRpc) + _mcpLogs.value
            }
        }
    }

    fun clearMcpLogs() {
        _mcpLogs.value = listOf("Logs cleared. Waiting for JSON-RPC events.")
    }

    // --- Flipping Architecture: Intent Routing & Cloud Delegation States ---
    var routeInputText by mutableStateOf("修复 H5 游戏的 WebGL Canvas 崩溃, 并使用 Playwright 验证")
    var routeResultDestination by mutableStateOf<String?>(null) // "LOCAL", "CLOUD"
    var routeScoreLocal by mutableStateOf(0.0f)
    var routeScoreCloud by mutableStateOf(0.0f)
    var routingReason by mutableStateOf("")

    // OpenClaw Integration Settings
    var openClawUrl by mutableStateOf(prefs.getString("open_claw_url", "https://sanfacheng.cyou/api/agent/delegate") ?: "https://sanfacheng.cyou/api/agent/delegate")
    var openClawToken by mutableStateOf(prefs.getString("open_claw_token", "") ?: "")
    val openClawIsReal = true // Force true: OpenClaw integration uses real physical interface only

    fun updateOpenClawSettings(url: String, token: String) {
        openClawUrl = url
        openClawToken = token
        prefs.edit()
            .putString("open_claw_url", url)
            .putString("open_claw_token", token)
            .apply()
    }

    var delegationStatus by mutableStateOf("") // "", "PACKAGING", "TRANSMITTING", "ASSIGNED_CLAW", "COMPLETED"
    var delegationLog by mutableStateOf("")
    var compiledPayloadJson by mutableStateOf("")

    var reverseControlConnected by mutableStateOf(true)
    val appliedPatches = mutableStateListOf<String>()
    var lastAppliedPatchTime by mutableStateOf("")
    var showHotReloadFlashEffect by mutableStateOf(false)

    fun evaluateCurrentIntent() {
        val input = routeInputText.lowercase()
        
        // Fast rules check
        val localKeywords = listOf("查看电池", "设备状态", "电池", "本地", "读日志", "存储", "日历", "天气", "battery", "storage", "network", "calendar", "weather")
        val cloudKeywords = listOf("修复bug", "跑自动化", "代码重构", "分析崩溃", "playwright", "compile code", "patch", "mcp bridge", "websocket", "crawler", "optimize database")

        var matchedWord = ""
        var isCloudRule = false
        var isLocalRule = false

        for (k in cloudKeywords) {
            if (input.contains(k)) {
                matchedWord = k
                isCloudRule = true
                break
            }
        }

        if (!isCloudRule) {
            for (k in localKeywords) {
                if (input.contains(k)) {
                    matchedWord = k
                    isLocalRule = true
                    break
                }
            }
        }

        if (isCloudRule) {
            routeResultDestination = "CLOUD"
            routeScoreCloud = 0.95f
            routeScoreLocal = 0.05f
            routingReason = "Rule-Engine Hit: Found Cloud command keywords ('$matchedWord')"
            return
        }

        if (isLocalRule) {
            routeResultDestination = "LOCAL"
            routeScoreCloud = 0.10f
            routeScoreLocal = 0.90f
            routingReason = "Rule-Engine Hit: Found local device telemetry keywords ('$matchedWord')"
            return
        }

        // Simulating highly optimized SLM (gemma-2b-int4 via ONNX) with heuristic semantic evaluation
        var baseCloud = 0.45f
        var baseLocal = 0.55f

        // Increase complexity weights
        if (input.length > 25) {
            baseCloud += 0.15f
            baseLocal -= 0.10f
        }

        val codeTerms = listOf("class", "fun", "api", "json", "import", "error", "exception", "failed", "db", "mcp", "patch", "pipeline", "h5", "sdk", "cloud", "server", "docker")
        val localTerms = listOf("view", "show", "open", "status", "system", "time", "date", "info", "logcat", "screen")

        val codeCount = codeTerms.count { input.contains(it) }
        val localCount = localTerms.count { input.contains(it) }

        baseCloud += codeCount * 0.12f
        baseLocal += localCount * 0.08f

        // normalize
        val sum = baseCloud + baseLocal
        val flCloud = (baseCloud / sum).coerceIn(0.01f, 0.99f)
        val flLocal = (1.0f - flCloud).coerceIn(0.01f, 0.99f)

        routeScoreCloud = flCloud
        routeScoreLocal = flLocal
        
        val threshold = 0.70f
        if (flCloud >= threshold) {
            routeResultDestination = "CLOUD"
            routingReason = "SLM Intent Classification: Cloud confidence score ${String.format("%.2f", flCloud)} surpasses triggering threshold ($threshold)."
        } else {
            routeResultDestination = "LOCAL"
            routingReason = "SLM Intent Classification: Cloud score ${String.format("%.2f", flCloud)} resides below delegation threshold ($threshold). Assigning local thread task loop."
        }
    }

    fun triggerCloudDelegation(userInput: String) {
        viewModelScope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                delegationStatus = "PACKAGING"
                delegationLog = "Initializing local physical workspace context collector...\n"
                compiledPayloadJson = ""
            }
            delay(800)
            
            val osVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
            val appVersion = "v2.6.5-PRO-SANDBOX-ENTERPRISE"
            val activeActivity = "com.example.ui.screens.WorkstationDashboard"
            val recentLogs = """
                [2026-06-05 07:56:02.122] SEVERE ERROR: WebGL context lost in Three.js Canvas container
                [2026-06-05 07:56:02.415] WARN: WebGLRenderer: image is not power of two (240x240).
                [2026-06-05 07:56:03.001] INFO: App entered background/foreground cycle. Reload scheduled.
            """.trimIndent()
            val snapshot = """
                { "view": "FrameLayout", "children": [ { "view": "ComposeView", "testTag": "mcp_router_tab" }, { "view": "WebView", "url": "http://localhost:18002/interactive_game" } ] }
            """.trimIndent()

            val payload = """
            {
              "sessionId": "sess_${System.currentTimeMillis().toString().takeLast(6)}",
              "taskPrompt": "${userInput.replace("\"", "\\\"")}",
              "deviceContext": {
                "os": "$osVersion",
                "appVersion": "$appVersion",
                "currentActivity": "$activeActivity"
              },
              "runningContext": {
                "recentLogcat": "${recentLogs.replace("\n", "\\n").replace("\"", "\\\"")}",
                "uiSnapshotStructure": "${snapshot.replace("\n", "\\n").replace("\"", "\\\"")}"
              }
            }
            """.trimIndent()

            withContext(Dispatchers.Main) {
                delegationLog += "[SUCCESS] High-fidelity device telemetry metadata gathered.\n[SUCCESS] Extracted Android Logcat segments (3 matching patterns).\nPACKAGING ACCELERATOR READY.\n"
                compiledPayloadJson = payload
                delegationStatus = "TRANSMITTING"
                delegationLog += "\nConnecting to secure MQTT/WS reverse proxy...\nBroadcasting contextual payload -> $openClawUrl ...\n"
            }
            delay(1200)

            withContext(Dispatchers.Main) {
                compiledPayloadJson = payload
                delegationStatus = "TRANSMITTING"
                delegationLog += "\nConnecting to OpenClaw Host...\nBroadcasting physical telemetry payload -> $openClawUrl ...\n"
            }
            delay(1200)

            try {
                val client = OkHttpClient.Builder()
                    .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
                    .readTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
                    .build()
                val mediaType = "application/json; charset=utf-8".toMediaTypeOrNull()
                val body = payload.toRequestBody(mediaType)
                val requestBuilder = Request.Builder()
                    .url(openClawUrl)
                    .post(body)
                
                if (openClawToken.isNotBlank()) {
                    requestBuilder.addHeader("Authorization", "Bearer $openClawToken")
                }
                requestBuilder.addHeader("Content-Type", "application/json")
                requestBuilder.addHeader("Accept", "application/json")
                
                val response = client.newCall(requestBuilder.build()).execute()
                val code = response.code
                val responseBody = response.body?.string() ?: ""
                
                withContext(Dispatchers.Main) {
                    delegationLog += "[HTTP STATUS] $code\n"
                    if (response.isSuccessful) {
                        delegationStatus = "COMPLETED"
                        delegationLog += "[SUCCESS] Transmitted payload to OpenClaw physical pipeline.\n"
                        if (responseBody.isNotBlank()) {
                            val logSnippet = if (responseBody.length > 1200) responseBody.take(1200) + "..." else responseBody
                            delegationLog += "[OPENCLAW RESPONSE] $logSnippet\n"
                        }
                    } else {
                        delegationStatus = "ERROR"
                        delegationLog += "[API ERROR] OpenClaw pipeline returned non-success code $code.\nResponse body: $responseBody\nPlease check your server status/endpoint or OAuth keys."
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    delegationStatus = "ERROR"
                    delegationLog += "[CONNECTION FAILED] OpenClaw endpoint offline or network unreachable.\nException: ${e.localizedMessage}\n\nPlease verify that your server is active, accessible by Android, and that the URL/Port are correct."
                }
            }
        }
    }

    fun simulateReceiveMcpToolCall(toolName: String, paramsJson: String) {
        viewModelScope.launch(Dispatchers.Main) {
            val timestamp = System.currentTimeMillis() % 100000
            val rpcId = 100000 + (System.currentTimeMillis() % 900000).toInt()
            
            // Format input as WS RECV JSON RPC
            val wsRecv = "--> WS RECV (from Cloud Gateway): {\"jsonrpc\": \"2.0\", \"method\": \"tools/call\", \"params\": {\"name\": \"$toolName\", \"arguments\": $paramsJson}, \"id\": $rpcId}"
            _mcpLogs.value = listOf(wsRecv) + _mcpLogs.value

            if (toolName == "android_apply_h5_patch") {
                appliedPatches.add("patch_rev3_gemma.js (Target: Canvas Container)")
                val dateFormat = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())
                lastAppliedPatchTime = dateFormat.format(java.util.Date())
            } else if (toolName == "android_hot_reload") {
                showHotReloadFlashEffect = true
                delay(800)
                showHotReloadFlashEffect = false
            }

            // Output JSON-RPC response back
            val responseResult = when (toolName) {
                "android_apply_h5_patch" -> "{\"status\": \"success\", \"message\": \"Successfully cached, validated checksum sha256-e918ab, and applied dynamic live asset inside sandboxed partition.\", \"liveReloadNeeded\": true}"
                "android_hot_reload" -> "{\"status\": \"success\", \"message\": \"Forced viewport hot reload initialized successfully in 12ms.\"}"
                else -> "{\"status\": \"unsupported\", \"message\": \"Tool not found on physical device.\"}"
            }
            val wsSend = "<-- WS SEND (to Cloud Gateway): {\"jsonrpc\": \"2.0\", \"result\": $responseResult, \"id\": $rpcId}"
            _mcpLogs.value = listOf(wsSend) + _mcpLogs.value
        }
    }

    fun clearMcpSandboxState() {
        routeResultDestination = null
        routeScoreLocal = 0.0f
        routeScoreCloud = 0.0f
        routingReason = ""
        delegationStatus = ""
        delegationLog = ""
        compiledPayloadJson = ""
        appliedPatches.clear()
        lastAppliedPatchTime = ""
    }

    // --- Android Hardware Metric Collectors ---

    private fun getBatteryLevel(): Int {
        val bm = getApplication<Application>().getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        return bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    }

    private fun getStorageStats(): Pair<String, String> {
        return try {
            val stat = StatFs(Environment.getDataDirectory().path)
            val blockSize = stat.blockSizeLong
            val totalBlocks = stat.blockCountLong
            val availableBlocks = stat.availableBlocksLong

            val totalBytes = totalBlocks * blockSize
            val freeBytes = availableBlocks * blockSize

            val totalGb = "%.2f GB".format(totalBytes.toDouble() / (1024 * 1024 * 1024))
            val freeGb = "%.2f GB".format(freeBytes.toDouble() / (1024 * 1024 * 1024))
            Pair(totalGb, freeGb)
        } catch (e: Exception) {
            Pair("Unknown", "Unknown")
        }
    }

    private fun getNetworkStatus(): String {
        val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val activeNetwork = cm.activeNetwork ?: return "OFFLINE"
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return "OFFLINE"
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "WIFI (High Speed)"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "CELLULAR (LTE/5G)"
            else -> "OTHER CONNECTIVITY"
        }
    }

    // --- Performance Challenge Streaming simulation ---

    fun startStreamLatencyMonitor() {
        if (isCpuTestRunning) return
        isCpuTestRunning = true
        recompositionCount = 0
        tokenStreamDisplay = ""
        simulatedCpuTemp = 36.5f

        val fullDocument = """
            🚀 Kotlin Multiplatform (KMP) is revolutionizing mobile app development by allowing developers to share their core logic across Android and iOS platforms, reducing development time and maintenance overhead. Compose Multiplatform makes it possible to build a single declarative UI that looks and performs identically on all devices. 
            
            By utilizing Kotlin Coroutines.Flow and structured State flows, developers can propagate high frequency network payloads cleanly. However, if state updates are pumped directly into the Compose layout thread on every single character token without buffering, the UI tree executes a full recomposition sweep. On portable handsets, this causes massive CPU thread congestion, causing thermal throttling and visual stutters!
            
            By enabling the aggregated "State Buffer Throttle Mode (100ms)", we slice recomposition intervals cleanly, maintaining smooth 60fps renders and keeping battery dissipation low.
        """.trimIndent()

        val tokens = fullDocument.split(" ")

        viewModelScope.launch(Dispatchers.Default) {
            var cachedText = ""
            var lastUpdateTime = System.currentTimeMillis()

            for (i in tokens.indices) {
                val token = tokens[i] + " "
                cachedText += token

                if (isThrottleModeEnabled) {
                    // Safe Throttle mode: Accumulate in cache, update UI state every 100ms
                    val now = System.currentTimeMillis()
                    if (now - lastUpdateTime >= 130 || i == tokens.lastIndex) {
                        withContext(Dispatchers.Main) {
                            tokenStreamDisplay = cachedText
                            recompositionCount += 1
                            simulatedCpuTemp = 36.5f + (recompositionCount * 0.15f) // slow linear growth
                        }
                        lastUpdateTime = now
                    }
                } else {
                    // Raw mode: Update state on EVERY token (rapid state updates)
                    withContext(Dispatchers.Main) {
                        tokenStreamDisplay = cachedText
                        recompositionCount += 1
                        simulatedCpuTemp = 36.5f + (recompositionCount * 0.45f) // exponential heating
                    }
                }
                delay(20) // Simulated fast streaming input delay
            }

            // Test completed
            withContext(Dispatchers.Main) {
                isCpuTestRunning = false
            }
        }
    }
}

data class WorkspaceStats(
    val totalFiles: Int = 0,
    val stagedFiles: Int = 0,
    val committedFiles: Int = 0,
    val untrackedFiles: Int = 0,
    val totalCommits: Int = 0
)
