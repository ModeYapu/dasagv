package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.RepeatMode
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.GitCommit

// --- Visual Color Palette for the Bento Grid Theme ---
val TerminalBg = Color(0xFFF3F4F9)      // App background (slate light gray-blue)
val TerminalCardBg = Color(0xFFFFFFFF)  // Base Bento Card background
val PrimaryCyan = Color(0xFF6750A4)     // Main Bento accent purple
val AccentTeal = Color(0xFF7F52FF)      // Vivid indigo/purple gradient start
val OrangeFlame = Color(0xFFE24462)     // Coral red gradient end
val GraySystem = Color(0xFF64748B)      // Subtitles/info text
val CodeKeyword = Color(0xFFBE185D)     // Pink syntax color for light code
val CodeString = Color(0xFF16A34A)      // Green syntax color for light strings
val CodeNumber = Color(0xFFCA8A04)      // Amber syntax color for numbers
val LightPanel = Color(0xFFE2E8F0)      // Border lines

fun t(isChinese: Boolean, en: String, zh: String): String = if (isChinese) zh else en

@Composable
fun TerminalHeader(
    activeTabName: String,
    isChinese: Boolean,
    onToggleLanguage: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("terminal_header"),
        shape = RoundedCornerShape(0.dp, 0.dp, 24.dp, 24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, LightPanel)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Modern gradient icon emblem representing Bento Grid "K"
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(
                                brush = androidx.compose.ui.graphics.Brush.linearGradient(
                                    colors = listOf(Color(0xFF7F52FF), Color(0xFFE24462))
                                ),
                                shape = RoundedCornerShape(10.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "K",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = t(isChinese, "KMP Workstation", "KMP 智能工作站"),
                            color = Color(0xFF0F172A),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .background(Color(0xFFEEF2FF), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = t(isChinese, "DEEPSEEK ACTIVE", "DEEPSEEK 引擎已启用"),
                                color = Color(0xFF4F46E5),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Dynamic Language Toggle Button
                    Row(
                        modifier = Modifier
                            .height(32.dp)
                            .background(Color(0xFFEEF2FF), RoundedCornerShape(8.dp))
                            .clickable { onToggleLanguage() }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info, 
                            contentDescription = "Language",
                            tint = Color(0xFF4F46E5),
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (isChinese) "English" else "中文版",
                            color = Color(0xFF4F46E5),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Breathing status dot
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(Color.White, CircleShape)
                            .border(1.dp, LightPanel, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        val infiniteTransition = rememberInfiniteTransition(label = "pulse_green")
                        val alpha by infiniteTransition.animateFloat(
                            initialValue = 0.4f,
                            targetValue = 1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(1000),
                                repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
                            ),
                            label = "pulse_alpha"
                        )
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .alpha(alpha)
                                .background(Color(0xFF22C55E), CircleShape)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Divider(color = Color(0xFFF1F5F9))
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "active_scope:/",
                        color = GraySystem,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = activeTabName.lowercase(),
                        color = AccentTeal,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = t(isChinese, "STATUS: WORKSTATION SYNCED", "当前状态：多端系统同步正常"),
                    color = Color(0xFF10B981),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

/**
 * Renders Markdown-style text block-by-block, extract and highlight code blocks nested inside triple backticks.
 */
@Composable
fun RichMarkdownViewer(
    text: String,
    modifier: Modifier = Modifier
) {
    val blocks = text.split("```")
    Column(modifier = modifier) {
        for (i in blocks.indices) {
            val content = blocks[i]
            if (i % 2 == 1) {
                // Code block index (odd index indicates split block captured nested boundaries)
                val lines = content.trim().split("\n")
                val language = lines.firstOrNull()?.trim() ?: "kotlin"
                val codeOnly = lines.drop(1).joinToString("\n")
                
                CodeTerminalContainer(
                    language = language,
                    code = codeOnly,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                // Standard text index
                if (content.isNotBlank()) {
                    Text(
                        text = content.trim(),
                        color = Color(0xFF0F172A),  // High-contrast deep slate for light background
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }
        }
    }
}

/**
 * Visual code block rendering with a beautiful IDE terminal mock interface.
 */
@Composable
fun CodeTerminalContainer(
    language: String,
    code: String,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0B0F19)),
        border = BorderStroke(1.dp, Color(0xFF1E293B)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            // Title bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF111726))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(6.dp).background(Color(0xFFEF4444), CircleShape))
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(modifier = Modifier.size(6.dp).background(Color(0xFFF59E0B), CircleShape))
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(modifier = Modifier.size(6.dp).background(Color(0xFF10B981), CircleShape))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = language.lowercase(),
                        color = GraySystem,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Text(
                    text = "READ-ONLY",
                    color = GraySystem.copy(alpha = 0.5f),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }

            // Code Content
            Box(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = buildHighlightedCode(code),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = Color.White
                )
            }
        }
    }
}

/**
 * Beautiful helper function to color-code syntax keywords, strings, types, and annotations in files.
 */
fun buildHighlightedCode(rawCode: String) = buildAnnotatedString {
    val keywords = listOf(
        "package", "import", "class", "interface", "fun", "val", "var", "return", "actual", 
        "expect", "suspend", "private", "public", "internal", "object", "let", "companion", "by"
    )
    val types = listOf(
        "String", "Int", "Boolean", "Long", "Double", "Context", "BatteryManager", "StateFlow", 
        "MutableStateFlow", "AppDatabase", "GitFile", "GitCommit", "Flow", "UUID", "DeviceHardware"
    )

    val lines = rawCode.split("\n")
    for (lineIdx in lines.indices) {
        val line = lines[lineIdx]
        var i = 0
        while (i < line.length) {
            val char = line[i]

            // Highlight single-line comments
            if (char == '/' && i + 1 < line.length && line[i + 1] == '/') {
                withStyle(style = SpanStyle(color = Color(0xFF64748B))) {
                    append(line.substring(i))
                }
                break
            }

            // Highlight double quote strings
            if (char == '"') {
                val endQuote = line.indexOf('"', i + 1)
                if (endQuote != -1) {
                    withStyle(style = SpanStyle(color = CodeString)) {
                        append(line.substring(i, endQuote + 1))
                    }
                    i = endQuote + 1
                    continue
                }
            }

            // Extract words to check against keyword lookup list
            if (char.isLetter()) {
                val start = i
                while (i < line.length && (line[i].isLetterOrDigit() || line[i] == '_')) {
                    i++
                }
                val word = line.substring(start, i)
                when {
                    keywords.contains(word) -> {
                        withStyle(style = SpanStyle(color = CodeKeyword, fontWeight = FontWeight.Bold)) {
                            append(word)
                        }
                    }
                    types.contains(word) -> {
                        withStyle(style = SpanStyle(color = PrimaryCyan)) {
                            append(word)
                        }
                    }
                    word.first().isUpperCase() -> {
                        withStyle(style = SpanStyle(color = AccentTeal)) {
                            append(word)
                        }
                    }
                    else -> {
                        append(word)
                    }
                }
                continue
            }

            // Draw normal text
            append(char)
            i++
        }
        if (lineIdx < lines.lastIndex) {
            append("\n")
        }
    }
}

/**
 * Displays committed history as a real-time Git commit log and draws standard linking trees on the side.
 */
@Composable
fun InteractiveGitTree(
    commits: List<GitCommit>,
    modifier: Modifier = Modifier
) {
    if (commits.isEmpty()) {
        Card(
            modifier = modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = TerminalBg.copy(alpha = 0.5f))
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No commits recorded in Room. Stage files and press Commit in the editor.",
                    color = GraySystem,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .height(280.dp)
            .border(1.dp, LightPanel, RoundedCornerShape(24.dp))
            .background(TerminalBg)
            .padding(12.dp)
    ) {
        items(commits) { commit ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Git Tree Draw Node
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(56.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val centerX = size.width / 2
                        // Draw continuous vertical git tree line
                        drawLine(
                            color = AccentTeal,
                            start = Offset(centerX, 0f),
                            end = Offset(centerX, size.height),
                            strokeWidth = 3f,
                            cap = StrokeCap.Round
                        )
                        // Commit dot node
                        drawCircle(
                            color = PrimaryCyan,
                            radius = 12f,
                            center = Offset(centerX, size.height / 2)
                        )
                        // High-contrast center core
                        drawCircle(
                            color = TerminalBg,
                            radius = 5f,
                            center = Offset(centerX, size.height / 2)
                        )
                    }
                }

                // Node context description card
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = TerminalCardBg),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, LightPanel)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "COMMIT: ${commit.hash}",
                                color = AccentTeal,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = commit.author,
                                color = GraySystem,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = commit.message,
                            color = Color(0xFF0F172A),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Modified: [ ${commit.affectedFiles} ]",
                            color = GraySystem,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}

/**
 * Beautiful Radial Gauge Gauge displaying real-time statistics
 */
@Composable
fun HardwardStatDial(
    value: Float,
    maxLimit: Float,
    title: String,
    unit: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val percentage = (value / maxLimit).coerceIn(0f, 1f)
    Card(
        modifier = modifier.size(140.dp),
        colors = CardDefaults.cardColors(containerColor = TerminalCardBg),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, LightPanel)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier.size(75.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Backring
                    drawArc(
                        color = LightPanel,
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        style = Stroke(width = 16f, cap = StrokeCap.Round)
                    )
                    // Flow indicator
                    drawArc(
                        color = accentColor,
                        startAngle = 135f,
                        sweepAngle = 270f * percentage,
                        useCenter = false,
                        style = Stroke(width = 16f, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (value % 1 == 0f) "${value.toInt()}" else "%.1f".format(value),
                        color = Color(0xFF0F172A),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = unit.uppercase(),
                        color = GraySystem,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                color = Color(0xFF0F172A),
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
