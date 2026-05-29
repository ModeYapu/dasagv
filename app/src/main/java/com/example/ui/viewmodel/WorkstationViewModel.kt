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

data class DelegationStep(
    val index: Int,
    val agentName: String,
    val avatar: String,
    val roleColor: Long, // Hex color representing their role
    val text: String,
    val status: String // "thinking", "done"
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

    // MCP Systems
    private val _mcpLogs = MutableStateFlow<List<String>>(listOf("MCP Client online: listening for local provider."))
    val mcpLogs: StateFlow<List<String>> = _mcpLogs.asStateFlow()

    // Performance & Throttling Lab
    var isCpuTestRunning by mutableStateOf(false)
    var isThrottleModeEnabled by mutableStateOf(true) // Aggregation mode enabled
    var recompositionCount by mutableIntStateOf(0)
    var simulatedCpuTemp by mutableStateOf(37.0f) // Celsius
    var tokenStreamDisplay by mutableStateOf("")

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
    val availableSkills = listOf(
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

    init {
        // Read saved skills from prefs
        val savedInstalled = prefs.getStringSet("installed_skills_set", null)
        if (savedInstalled != null) {
            installedSkills = savedInstalled
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureMemoryFilesExist()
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
            val all = repository.getAllSessions().first()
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

    private fun logGitConsole(msg: String) {
        gitConsoleLogs = "KMP_git: ${System.currentTimeMillis() % 100000} - $msg\n$gitConsoleLogs"
    }

    // --- AI Chat Logic ---

    fun sendMessage() {
        val prompt = chatInput
        if (prompt.isBlank() || isGenerating) return

        chatInput = ""
        isGenerating = true

        viewModelScope.launch {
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

            // Dynamic thinking simulation feedback
            delay(1200)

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
            val activeAgentInstructions = subagent?.roleInstructions ?: "You are a professional Android and Kotlin software coordinator."

            val baseSystemInstruction = """
                $activeAgentInstructions
                
                Maintain logical structures and formatting. Use clear visual designs.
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

            isGenerating = false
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
                val history = repository.getChatBubblesForSession(activeSessionId).first()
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
                val history = repository.getChatBubblesForSession(activeSessionId).first()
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
            else -> "\"status\": \"unsupported\""
        }

        val requestRpc = "--> RPC CLIENT: {\"jsonrpc\": \"2.0\", \"method\": \"tools/call\", \"params\": {\"name\": \"$toolName\"}, \"id\": $timestamp}"
        val responseRpc = "<-- RPC REACTOR: {\"jsonrpc\": \"2.0\", \"result\": {$payload}, \"id\": $timestamp}"

        _mcpLogs.value = listOf(requestRpc, responseRpc) + _mcpLogs.value
    }

    fun clearMcpLogs() {
        _mcpLogs.value = listOf("Logs cleared. Waiting for JSON-RPC events.")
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
