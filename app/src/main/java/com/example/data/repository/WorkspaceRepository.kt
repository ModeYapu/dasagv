package com.example.data.repository

import com.example.data.db.ChatBubble
import com.example.data.db.ChatDao
import com.example.data.db.ChatSession
import com.example.data.db.CommitDao
import com.example.data.db.GitCommit
import com.example.data.db.GitDao
import com.example.data.db.GitFile
import com.example.data.network.GeminiApiClient
import com.example.data.network.GeminiContent
import com.example.data.network.GeminiPart
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.security.MessageDigest
import java.util.UUID

class WorkspaceRepository(
    private val chatDao: ChatDao,
    private val gitDao: GitDao,
    private val commitDao: CommitDao
) {
    // Reactive streams for state observation
    val allChatBubbles: Flow<List<ChatBubble>> = chatDao.getChatBubblesForSession(1L) // fallback/legacy flow
    val allGitFiles: Flow<List<GitFile>> = gitDao.getAllFiles()
    val allCommits: Flow<List<GitCommit>> = commitDao.getAllCommits()

    fun getChatBubblesForSession(sessionId: Long): Flow<List<ChatBubble>> {
        return chatDao.getChatBubblesForSession(sessionId)
    }

    suspend fun getChatBubblesForSessionList(sessionId: Long): List<ChatBubble> {
        return chatDao.getChatBubblesForSessionList(sessionId)
    }

    fun getAllSessions(): Flow<List<ChatSession>> = chatDao.getAllSessions()

    suspend fun getAllSessionsList(): List<ChatSession> = chatDao.getAllSessionsList()

    suspend fun insertSession(session: ChatSession): Long = chatDao.insertSession(session)

    suspend fun deleteSession(sessionId: Long) = chatDao.deleteSession(sessionId)

    suspend fun updateSessionTitle(sessionId: Long, newTitle: String) = chatDao.updateSessionTitle(sessionId, newTitle)

    suspend fun updateSessionAgent(sessionId: Long, agentId: String) = chatDao.updateSessionAgent(sessionId, agentId)

    suspend fun updateSessionSkills(sessionId: Long, skillsCsv: String) = chatDao.updateSessionSkills(sessionId, skillsCsv)

    suspend fun clearChatForSession(sessionId: Long) = chatDao.clearChatForSession(sessionId)

    suspend fun insertChatBubble(bubble: ChatBubble): Long {
        return chatDao.insertChatBubble(bubble)
    }

    suspend fun deleteChatBubbleById(id: Long) {
        chatDao.deleteChatBubbleById(id)
    }

    suspend fun clearChat() {
        chatDao.clearAllChats()
    }

    suspend fun writeGitFile(file: GitFile) {
        gitDao.insertFile(file)
    }

    suspend fun deleteGitFile(filename: String) {
        gitDao.deleteFile(filename)
    }

    suspend fun setFileStaged(filename: String, staged: Boolean) {
        gitDao.updateFileStageStatus(filename, staged)
    }

    suspend fun setAllFilesStaged(staged: Boolean) {
        gitDao.updateAllFilesStageStatus(staged)
    }

    /**
     * Commits all currently staged files. Updates their status and registers a GitCommit in the ledger database.
     */
    suspend fun commitStaged(message: String, author: String): Boolean {
        val files = allGitFiles.first()
        val stagedFiles = files.filter { it.isStaged }
        if (stagedFiles.isEmpty()) return false

        val fileSummary = stagedFiles.joinToString(", ") { it.filename }
        
        // Compute pseudo SHA-1 hash for the commit
        val timestamp = System.currentTimeMillis()
        val rawSeed = "$message-$author-$timestamp-$fileSummary"
        val digest = MessageDigest.getInstance("SHA-1")
        val hashBytes = digest.digest(rawSeed.toByteArray())
        val hash = hashBytes.joinToString("") { "%02x".format(it) }.take(8)

        val commit = GitCommit(
            hash = hash,
            message = message,
            author = author,
            timestamp = timestamp,
            affectedFiles = fileSummary
        )

        // DB Transactions
        commitDao.insertCommit(commit)
        gitDao.markStagedAsCommitted()

        // Update changed files modified status to reflects git commit integration
        stagedFiles.forEach { file ->
            gitDao.insertFile(
                file.copy(isStaged = false, isCommitted = true, lastModified = System.currentTimeMillis())
            )
        }

        return true
    }

    suspend fun resetWorkspace() {
        gitDao.clearWorkspace()
        commitDao.clearCommits()
        seedWorkspace()
    }

    /**
     * Pre-populates the workspace with sample KMP Kotlin codes as defined in the request outline.
     */
    suspend fun seedWorkspace() {
        val currentFiles = allGitFiles.first()
        if (currentFiles.isNotEmpty()) return

        val seeds = listOf(
            GitFile(
                filename = "shared/src/commonMain/kotlin/com/example/AgentEngine.kt",
                content = """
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
            ),
            GitFile(
                filename = "shared/src/commonMain/kotlin/com/example/McpClient.kt",
                content = """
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
            ),
            GitFile(
                filename = "app/src/androidMain/kotlin/com/example/PlatformSpecific.kt",
                content = """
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
            ),
            GitFile(
                filename = "iosApp/iosApp/AppDelegate.swift",
                content = """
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
            )
        )

        for (file in seeds) {
            gitDao.insertFile(file)
        }
    }

    suspend fun getMemoryFile(filename: String): GitFile? {
        return gitDao.getFileByFilename(filename)
    }

    suspend fun saveMemoryFile(filename: String, content: String) {
        val existing = gitDao.getFileByFilename(filename)
        val file = existing?.copy(
            content = content,
            isCommitted = false,
            isStaged = false,
            lastModified = System.currentTimeMillis()
        ) ?: GitFile(
            filename = filename,
            content = content,
            isCommitted = false,
            isStaged = false,
            lastModified = System.currentTimeMillis()
        )
        gitDao.insertFile(file)
    }

    suspend fun ensureMemoryFilesExist() {
        val prefFilename = "user_preferences.md"
        val projFilename = "project_highlights.md"
        
        if (gitDao.getFileByFilename(prefFilename) == null) {
            gitDao.insertFile(
                GitFile(
                    filename = prefFilename,
                    content = """
                        # User Coding Preferences & Behaviors

                        ### 👤 Profile & Emphases
                        - **Programming Language**: Strict Kotlin, Kotlin Multiplatform (KMP), Swift (iOS), and TypeScript.
                        - **Preferred UI Framework**: Jetpack Compose (Material Design 3 with bold visual layouts and robust edge-to-edge).
                        - **Architecture Philosophy**: Clean Architecture, structured MVVM, reactivity via StateFlow/Flow streams.
                        - **Code Craftsmanship**: Zero-tolerance for unhandled exceptions, beautiful transitional/asymmetrical margins, clean accessibility headers, and meaningful ContentDescriptions.

                        ### ⚙️ Interactive Behaviors
                        - Prefers step-by-step logic tracing (CoT) before major refactorings.
                        - Fast execution with high visual feedback ripples and rich status indicators.
                    """.trimIndent()
                )
            )
        }
        
        if (gitDao.getFileByFilename(projFilename) == null) {
            gitDao.insertFile(
                GitFile(
                    filename = projFilename,
                    content = """
                        # Global Projects & Session Highlights

                        ### 📁 Active Sandbox Projects
                        - **KMP Multi-Agent Sandbox Workstation (Current)**:
                          - UI layer built with Jetpack Compose featuring multi-agent panel selectors, interactive performance dashboards, and collaborative delegation flows.
                          - Data workspace utilizes SQLite / Room databases tracking Git files, SHA commits, and conversational threads.

                        ### 📌 Dialogue Milestones
                        - **Multi-Session Migration**: Created a fully synchronized concurrent Multi-agent/threads chat model.
                        - **Skills Market Integration**: Configured modular on-demand sandbox utility cards that dynamic-inject rule profiles.
                    """.trimIndent()
                )
            )
        }
    }

    suspend fun getSystemInstructionWithMemory(baseInstruction: String): String {
        val userPrefFile = gitDao.getFileByFilename("user_preferences.md")
        val projectHighlightsFile = gitDao.getFileByFilename("project_highlights.md")

        val memoryInstructions = StringBuilder(baseInstruction)
        
        if (userPrefFile != null && userPrefFile.content.isNotBlank()) {
            memoryInstructions.append("\n\n--- [COGNITIVE LONG-TERM MEMORY: USER PREFERENCES, BEHAVIORS & EMPHASES] ---\n")
            memoryInstructions.append(userPrefFile.content)
        }
        if (projectHighlightsFile != null && projectHighlightsFile.content.isNotBlank()) {
            memoryInstructions.append("\n\n--- [COGNITIVE LONG-TERM MEMORY: GLOBAL PROJECTS & CORE TRACKS] ---\n")
            memoryInstructions.append(projectHighlightsFile.content)
        }
        return memoryInstructions.toString()
    }

    /**
     * Proxy to Gemini API or local simulation core with Short-Term memory (up to 20 bubbles context window).
     */
    suspend fun getAiResponse(
        prompt: String,
        systemInstruction: String? = null,
        sessionId: Long = 1L,
        modelProvider: String = "Gemini",
        deepseekApiKey: String = "",
        deepseekBaseUrl: String = "https://api.deepseek.com/v1/",
        deepseekModel: String = "deepseek-v4-flash",
        temperature: Float = 0.4f,
        maxTokens: Int = 2048
    ): String {
        // Collect existing history safely - increase context window up to 20 for short term memory
        val historyBubbles = getChatBubblesForSession(sessionId).first()
        val apiHistory = historyBubbles
            .filter { it.role == "user" || it.role == "model" }
            .takeLast(20) 
            .map { bubble ->
                GeminiContent(
                    parts = listOf(GeminiPart(text = bubble.text)),
                    role = if (bubble.role == "user") "user" else "model"
                )
            }

        return GeminiApiClient.getGeminiResponse(
            prompt = prompt,
            systemInstruction = systemInstruction,
            history = apiHistory,
            modelProvider = modelProvider,
            deepseekApiKey = deepseekApiKey,
            deepseekBaseUrl = deepseekBaseUrl,
            deepseekModel = deepseekModel,
            temperature = temperature,
            maxTokens = maxTokens
        )
    }
}
