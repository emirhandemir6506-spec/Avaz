package com.example.ui

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.database.ChatMessageEntity
import com.example.data.database.SavedSnippetEntity
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberEmeraldGlow
import com.example.ui.theme.CyberSlateBg
import com.example.ui.theme.CyberSlateCard
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.HighLightAnnotation
import com.example.ui.theme.HighLightComment
import com.example.ui.theme.HighLightFunction
import com.example.ui.theme.HighLightKeyword
import com.example.ui.theme.HighLightNumber
import com.example.ui.theme.HighLightString
import com.example.ui.theme.HighLightType
import kotlinx.coroutines.launch

@Composable
fun KimiAppScreen(
    viewModel: KimiViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val messages by viewModel.dbMessages.collectAsState()
    val snippets by viewModel.dbSnippets.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val customApiKey by viewModel.customApiKey.collectAsState()

    var activeTab by remember { mutableStateOf("ASSISTANT") } // "ASSISTANT" or "SNIPPETS"
    var showSettingDialog by remember { mutableStateOf(false) }
    var searchSnippetQuery by remember { mutableStateOf("") }
    var userPromptText by remember { mutableStateOf("") }

    val chatListState = rememberLazyListState()

    // Scroll chat to bottom when new messages arrive
    LaunchedEffect(messages.size, isLoading) {
        if (messages.isNotEmpty()) {
            chatListState.animateScrollToItem(messages.size - 1)
        }
    }

    // Header Spacer sizes matching safe drawing notches
    val statusBarPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.navigationBars
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(CyberSlateBg)
                .drawBehind {
                    // Draw a subtle retro programmer grid pattern on background
                    val stepPx = 60.dp.toPx()
                    val gridColor = Color(0xFF1E293B).copy(alpha = 0.3f)
                    val width = size.width
                    val height = size.height
                    
                    // Vertical grid lines
                    var x = 0f
                    while (x < width) {
                        drawLine(
                            color = gridColor,
                            start = Offset(x, 0f),
                            end = Offset(x, height),
                            strokeWidth = 1f
                        )
                        x += stepPx
                    }
                    // Horizontal lines
                    var y = 0f
                    while (y < height) {
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(width, y),
                            strokeWidth = 1f
                        )
                        y += stepPx
                    }
                }
                .padding(top = statusBarPadding)
        ) {
            val isWideScreen = maxWidth > 600.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .align(Alignment.TopCenter)
                    .widthIn(max = 900.dp)
            ) {
                // Header Panel
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Glowing Online indicator
                        val infiniteTransition = rememberInfiniteTransition(label = "terminal_glow")
                        val glowAlpha by infiniteTransition.animateFloat(
                            initialValue = 0.4f,
                            targetValue = 1.0f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(1000),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "terminal_glow"
                        )
                        
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(CyberEmerald.copy(alpha = glowAlpha))
                                .border(1.dp, CyberEmeraldGlow, CircleShape)
                        )
                        
                        Spacer(modifier = Modifier.width(8.dp))
                        
                        Text(
                            text = "KIMI // CODELAB",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = CyberTextPrimary,
                            letterSpacing = 1.5.sp
                        )
                    }

                    Row {
                        IconButton(
                            onClick = { showSettingDialog = true },
                            modifier = Modifier.testTag("app_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Dizin Ayarları",
                                tint = CyberTextSecondary
                            )
                        }

                        if (activeTab == "ASSISTANT" && messages.isNotEmpty()) {
                            IconButton(onClick = { viewModel.clearChat() }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Temizle",
                                    tint = Color.Red.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }
                }

                // Workspace Selector Tabs on Single Screen
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .background(CyberSlateCard, RoundedCornerShape(12.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val activeColor = ButtonDefaults.buttonColors(
                        containerColor = CyberEmerald,
                        contentColor = CyberSlateBg
                    )
                    val inactiveColor = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = CyberTextSecondary
                    )

                    Button(
                        onClick = { activeTab = "ASSISTANT" },
                        shape = RoundedCornerShape(8.dp),
                        colors = if (activeTab == "ASSISTANT") activeColor else inactiveColor,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("assistant_tab_button")
                    ) {
                        Icon(imageVector = Icons.Default.Terminal, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "ASSISTANT CHAT",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Button(
                        onClick = { activeTab = "SNIPPETS" },
                        shape = RoundedCornerShape(8.dp),
                        colors = if (activeTab == "SNIPPETS") activeColor else inactiveColor,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("snippets_tab_button")
                    ) {
                        Icon(imageVector = Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "SNIPPET LOCKER",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                // Main Area
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (activeTab == "ASSISTANT") {
                        // ASSISTANT TAB VIEW
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Macro Action Prompts Carousel
                            val promptChips = listOf(
                                "⚡ Optimize" to "OPTIMIZE",
                                "🔍 Find Bugs" to "DEBUG",
                                "💡 Explain Code" to "EXPLAIN",
                                "🧪 Write Test" to "UNIT_TEST",
                                "🎨 Compose UI" to "COMPOSE"
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                promptChips.forEach { (label, actionCode) ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(1.dp, CyberEmerald.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                            .background(CyberSlateCard)
                                            .clickable {
                                                // Take content from clipboard or ask for text
                                                clipboardManager.getText()?.text?.let { clipText ->
                                                    viewModel.triggerCodeAction(actionCode, clipText)
                                                    Toast.makeText(context, "Running action on your clipboard code!", Toast.LENGTH_SHORT).show()
                                                } ?: run {
                                                    Toast.makeText(context, "Copy a code snippet first to use macro actions!", Toast.LENGTH_LONG).show()
                                                }
                                            }
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            color = CyberEmerald,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            // Output Chat feed
                            if (messages.isEmpty()) {
                                // Coding Empty Workspace Placeholder
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Terminal,
                                        contentDescription = null,
                                        modifier = Modifier.size(48.dp),
                                        tint = CyberEmerald
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = "KIMI_CODE_MOBILE // ONLINE",
                                        fontFamily = FontFamily.Monospace,
                                        color = CyberTextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Ask coding questions, optimize blocks, or build full components. Copy code to your clipboard and use the macro triggers at the top of the feed to speed up your work.",
                                        fontSize = 12.sp,
                                        color = CyberTextSecondary,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        lineHeight = 18.sp
                                    )
                                    
                                    Spacer(modifier = Modifier.height(24.dp))
                                    
                                    // Sample initial actions
                                    val starterPrompts = listOf(
                                        "Biçimlendirilmiş bir Kotlin Ktor istemcisi yaz" to "Biçimlendirilmiş bir Kotlin Ktor istemcisi yazar mısın? Loglama ve OkHttp motoru dahil olsun.",
                                        "Compose yaylanma (spring) geçiş animasyonu" to "Jetpack Compose üzerinde yaylanma (spring) geçiş animasyonu örneği verir misin?"
                                    )
                                    
                                    starterPrompts.forEach { (label, fullQuery) ->
                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp)
                                                .clickable { viewModel.sendMessage(fullQuery) },
                                            colors = CardDefaults.cardColors(containerColor = CyberSlateCard),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF334155))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ChevronRight,
                                                    contentDescription = null,
                                                    tint = CyberEmerald
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = label,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 11.sp,
                                                    color = CyberTextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                LazyColumn(
                                    state = chatListState,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                ) {
                                    items(messages) { message ->
                                        ChatMessageBubble(
                                            message = message,
                                            onSaveSnippet = { code, lang ->
                                                viewModel.saveSnippet(
                                                    title = "$lang Snippet [Auto]",
                                                    code = code,
                                                    language = lang,
                                                    explanation = "Sved from chat history."
                                                )
                                                Toast.makeText(context, "Snippet added to locker!", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                    }
                                    
                                    if (isLoading) {
                                        item {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 8.dp),
                                                contentAlignment = Alignment.CenterStart
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(16.dp),
                                                        color = CyberEmerald,
                                                        strokeWidth = 2.dp
                                                    )
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    Text(
                                                        text = "Kimi is typing code_ ...",
                                                        fontFamily = FontFamily.Monospace,
                                                        fontSize = 11.sp,
                                                        color = CyberEmerald
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Send Prompt input bottom sheet bar
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(CyberSlateBg)
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(CyberSlateCard, RoundedCornerShape(12.dp))
                                        .border(1.dp, Color(0xFF334155), RoundedCornerShape(12.dp))
                                        .padding(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = userPromptText,
                                        onValueChange = { userPromptText = it },
                                        placeholder = {
                                            Text(
                                                "Soru sor veya kod gir_...",
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 13.sp,
                                                color = CyberTextSecondary
                                            )
                                        },
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = FontFamily.Monospace,
                                            color = CyberTextPrimary,
                                            fontSize = 13.sp
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("prompt_input"),
                                        maxLines = 4,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = Color.Transparent,
                                            unfocusedBorderColor = Color.Transparent,
                                            cursorColor = CyberEmerald
                                        ),
                                        keyboardOptions = KeyboardOptions(
                                            imeAction = ImeAction.Send,
                                            keyboardType = KeyboardType.Text
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onSend = {
                                                if (userPromptText.trim().isNotEmpty()) {
                                                    viewModel.sendMessage(userPromptText)
                                                    userPromptText = ""
                                                    keyboardController?.hide()
                                                }
                                            }
                                        )
                                    )

                                    IconButton(
                                        onClick = {
                                            if (userPromptText.trim().isNotEmpty()) {
                                                viewModel.sendMessage(userPromptText)
                                                userPromptText = ""
                                                keyboardController?.hide()
                                            }
                                        },
                                        modifier = Modifier
                                            .testTag("send_button")
                                            .background(CyberEmerald, RoundedCornerShape(8.dp))
                                            .padding(4.dp)
                                            .size(36.dp),
                                        enabled = userPromptText.isNotBlank() && !isLoading
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Send,
                                            contentDescription = "Send",
                                            tint = CyberSlateBg,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // SNIPPETS TAB VIEW
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp)
                        ) {
                            // Search Box
                            OutlinedTextField(
                                value = searchSnippetQuery,
                                onValueChange = { searchSnippetQuery = it },
                                placeholder = {
                                    Text(
                                        "Kod dilini veya başlığı ara_...",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                        color = CyberTextSecondary
                                    )
                                },
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    color = CyberTextPrimary,
                                    fontSize = 12.sp
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                                    .testTag("search_snippets_input"),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = null,
                                        tint = CyberEmerald
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = CyberEmerald,
                                    unfocusedBorderColor = Color(0xFF334155),
                                    cursorColor = CyberEmerald
                                )
                            )

                            // Filtering matches
                            val filteredSnippets = snippets.filter {
                                it.title.contains(searchSnippetQuery, ignoreCase = true) ||
                                        it.language.contains(searchSnippetQuery, ignoreCase = true) ||
                                        it.code.contains(searchSnippetQuery, ignoreCase = true)
                            }

                            if (filteredSnippets.isEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Save,
                                        contentDescription = null,
                                        tint = CyberTextSecondary.copy(alpha = 0.5f),
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = if (searchSnippetQuery.isEmpty()) "Henüz kaydedilmiş kod yok." else "Aramaya uygun kod bulunamadı.",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                        color = CyberTextSecondary
                                    )
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                ) {
                                    items(filteredSnippets) { snippet ->
                                        SnippetLockerCard(
                                            snippet = snippet,
                                            onDelete = { viewModel.deleteSnippet(snippet) },
                                            onCopy = {
                                                clipboardManager.setText(AnnotatedString(snippet.code))
                                                Toast.makeText(context, "Code copied to clipboard!", Toast.LENGTH_SHORT).show()
                                            },
                                            onShare = {
                                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TITLE, snippet.title)
                                                    putExtra(Intent.EXTRA_TEXT, snippet.code)
                                                }
                                                context.startActivity(Intent.createChooser(shareIntent, "Share Snippet"))
                                            }
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                
                // Keep space safe on phones with bottom gesture pillars
                Spacer(modifier = Modifier.height(navBarPadding))
            }
        }
    }

    // Setup Custom API Key dialog
    if (showSettingDialog) {
        var keyInput by remember { mutableStateOf(customApiKey) }

        Dialog(onDismissRequest = { showSettingDialog = false }) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                color = CyberSlateCard,
                tonalElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SYSTEM // SETTINGS",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = CyberTextPrimary,
                            fontSize = 14.sp
                        )
                        IconButton(onClick = { showSettingDialog = false }) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = CyberTextSecondary)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Google Generative AI provides model services. By default, Kimi Code Companion accesses the API key injected securely from AI Studio secrets.",
                        fontSize = 11.sp,
                        color = CyberTextSecondary,
                        lineHeight = 16.sp,
                        fontFamily = FontFamily.Monospace
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "If you want to override the default key or are running on your physical device, insert your custom Google AI Studio key below:",
                        fontSize = 11.sp,
                        color = CyberEmerald,
                        lineHeight = 16.sp,
                        fontFamily = FontFamily.Monospace
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = keyInput,
                        onValueChange = { keyInput = it },
                        placeholder = { Text("AIzaSy...", fontSize = 12.sp, fontFamily = FontFamily.Monospace) },
                        textStyle = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            color = CyberTextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("api_key_override_input"),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberEmerald,
                            unfocusedBorderColor = Color(0xFF334155),
                            cursorColor = CyberEmerald
                        )
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            viewModel.setCustomApiKey(keyInput)
                            showSettingDialog = false
                            Toast.makeText(context, "API Key updated successfully!", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberEmerald, contentColor = CyberSlateBg),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_config_button")
                    ) {
                        Text(
                            "SAVE CONFIGURATION",
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ChatMessageBubble(
    message: ChatMessageEntity,
    onSaveSnippet: (String, String) -> Unit
) {
    val isUser = message.role == "user"
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Text(
            text = if (isUser) "DEV_SESSION // ME" else "KIMI_CODE // CO-PILOT",
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            color = if (isUser) CyberEmeraldGlow else CyberEmerald,
            modifier = Modifier.padding(bottom = 4.dp, start = 4.dp, end = 4.dp)
        )

        if (isUser) {
            // User message style
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 3.dp, bottomStart = 12.dp, bottomEnd = 12.dp))
                    .border(1.dp, Color(0xFF334155), RoundedCornerShape(topStart = 12.dp, topEnd = 3.dp, bottomStart = 12.dp, bottomEnd = 12.dp))
                    .background(CyberSlateCard)
                    .padding(12.dp)
            ) {
                Text(
                    text = message.content,
                    color = CyberTextPrimary,
                    fontSize = 13.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        } else {
            // Model rich-markdown message parses into text & code segments
            val parsedParts = remember(message.content) {
                parseMessageContentLocal(message.content)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 12.dp, bottomStart = 12.dp, bottomEnd = 12.dp))
                    .background(Color(0xFF1E293B).copy(alpha = 0.5f))
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                parsedParts.forEach { part ->
                    when (part) {
                        is MessagePart.Text -> {
                            Text(
                                text = part.text,
                                color = CyberTextPrimary,
                                fontSize = 13.sp,
                                fontFamily = FontFamily.Default,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                lineHeight = 19.sp
                            )
                        }
                        is MessagePart.Code -> {
                            // Code snippet block with syntax highlighting
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, Color(0xFF475569), RoundedCornerShape(8.dp))
                                    .background(CyberSlateCard)
                            ) {
                                // Title / Action bar on top of code
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFF0F172A))
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = part.language.uppercase(),
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        color = CyberEmerald,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row {
                                        IconButton(
                                            onClick = {
                                                clipboardManager.setText(AnnotatedString(part.code))
                                                Toast.makeText(context, "Code copied!", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ContentCopy,
                                                contentDescription = "Kopyala",
                                                tint = CyberTextSecondary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = { onSaveSnippet(part.code, part.language) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = "Star Snippet",
                                                tint = CyberEmeraldGlow,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }

                                // Syntax Scrolled area
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .background(Color(0xFF1E293B))
                                ) {
                                    CustomSyntaxHighlightViewer(code = part.code, language = part.language)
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
fun SnippetLockerCard(
    snippet: SavedSnippetEntity,
    onDelete: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("snippet_card_${snippet.id}"),
        colors = CardDefaults.cardColors(containerColor = CyberSlateCard),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF334155))
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = snippet.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = CyberTextPrimary,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Dil: ${snippet.language.uppercase()}",
                        fontSize = 10.sp,
                        color = CyberEmerald,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onCopy, modifier = Modifier.size(32.dp)) {
                        Icon(imageVector = Icons.Default.ContentCopy, contentDescription = "Copy", tint = CyberTextSecondary, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onShare, modifier = Modifier.size(32.dp)) {
                        Icon(imageVector = Icons.Default.Share, contentDescription = "Share", tint = CyberTextSecondary, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = CyberEmerald
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    if (snippet.explanation.isNotEmpty()) {
                        Text(
                            text = snippet.explanation,
                            fontSize = 11.sp,
                            color = CyberTextSecondary,
                            modifier = Modifier.padding(bottom = 8.dp),
                            fontFamily = FontFamily.Default
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, Color(0xFF475569))
                            .horizontalScroll(rememberScrollState())
                            .background(Color(0xFF0F172A))
                    ) {
                        CustomSyntaxHighlightViewer(code = snippet.code, language = snippet.language)
                    }
                }
            }
        }
    }
}

@Composable
fun CustomSyntaxHighlightViewer(code: String, language: String) {
    // High-performance regular syntax highlighting matching Kotlin keywords
    val annot = buildAnnotatedString {
        val keywords = setOf(
            "fun", "val", "var", "class", "interface", "object", "import", "package",
            "return", "if", "else", "when", "for", "while", "null", "true", "false",
            "private", "public", "internal", "override", "suspend", "constructor", "init", "this", "throw", "try", "catch"
        )
        val annotations = setOf(
            "@Composable", "@PrimaryKey", "@Entity", "@Database", "@Dao", "@Query", "@Insert", "@Delete", "@Serializable"
        )

        // Split code structure by whitespace & delimiters safely
        val regex = "(\\s+|\\W+)".toRegex()
        val tokens = code.split(regex)
        val delimiters = regex.findAll(code).map { it.value }.toList()

        var i = 0
        while (i < tokens.size) {
            val t = tokens[i]
            when {
                t in keywords -> {
                    withStyle(style = SpanStyle(color = HighLightKeyword, fontWeight = FontWeight.Bold)) {
                        append(t)
                    }
                }
                t in annotations -> {
                    withStyle(style = SpanStyle(color = HighLightAnnotation)) {
                        append(t)
                    }
                }
                t.toLongOrNull() != null || t.toDoubleOrNull() != null -> {
                    withStyle(style = SpanStyle(color = HighLightNumber)) {
                        append(t)
                    }
                }
                else -> {
                    append(t)
                }
            }

            if (i < delimiters.size) {
                val d = delimiters[i]
                when {
                    d.startsWith("//") || d.contains("//") -> {
                        withStyle(style = SpanStyle(color = HighLightComment)) {
                            append(d)
                        }
                    }
                    d.contains("\"") || d.contains("'") -> {
                        withStyle(style = SpanStyle(color = HighLightString)) {
                            append(d)
                        }
                    }
                    else -> {
                        append(d)
                    }
                }
            }
            i++
        }
    }

    Text(
        text = annot,
        fontFamily = FontFamily.Monospace,
        fontSize = 12.sp,
        color = CyberTextPrimary,
        modifier = Modifier.padding(12.dp),
        lineHeight = 16.sp
    )
}

// Local markdown parser implementation
private fun parseMessageContentLocal(content: String): List<MessagePart> {
    val parts = mutableListOf<MessagePart>()
    var remaining = content
    
    while (remaining.isNotEmpty()) {
        val startIndex = remaining.indexOf("```")
        if (startIndex == -1) {
            parts.add(MessagePart.Text(remaining))
            break
        }
        
        // Add the preceding text block
        if (startIndex > 0) {
            val textBefore = remaining.substring(0, startIndex)
            if (textBefore.isNotEmpty()) {
                parts.add(MessagePart.Text(textBefore))
            }
        }
        
        val endTagSearchIndex = startIndex + 3
        val endIndex = remaining.indexOf("```", endTagSearchIndex)
        if (endIndex == -1) {
            val codeRest = remaining.substring(endTagSearchIndex)
            parts.add(MessagePart.Code(codeRest, "kotlin"))
            break
        }
        
        val codeBlockContent = remaining.substring(endTagSearchIndex, endIndex)
        // Detect language
        val firstLineBreakIndex = codeBlockContent.indexOf('\n')
        val (language, code) = if (firstLineBreakIndex != -1 && firstLineBreakIndex < 15) {
            val lang = codeBlockContent.substring(0, firstLineBreakIndex).trim()
            val actualCode = codeBlockContent.substring(firstLineBreakIndex + 1)
            lang to actualCode
        } else {
            "kotlin" to codeBlockContent
        }
        
        parts.add(MessagePart.Code(code.trim(), if (language.isEmpty()) "kotlin" else language))
        remaining = remaining.substring(endIndex + 3)
    }
    
    // Fallback if empty
    if (parts.isEmpty() && content.isNotEmpty()) {
        parts.add(MessagePart.Text(content))
    }
    
    return parts
}
