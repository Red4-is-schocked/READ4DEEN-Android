package com.read4deen.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import kotlin.math.PI
import kotlin.math.sin

/** Tiny inline-markdown renderer: **bold**, *italic* and _italic_. Everything else is shown as written. */
fun renderMarkdown(text: String): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < text.length) {
        when {
            text.startsWith("**", i) -> {
                val end = text.indexOf("**", i + 2)
                if (end > i + 2) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(text.substring(i + 2, end)) }
                    i = end + 2
                } else {
                    append(text[i]); i++
                }
            }
            (text[i] == '*' || text[i] == '_') && i + 1 < text.length && !text[i + 1].isWhitespace() -> {
                val marker = text[i]
                val end = text.indexOf(marker, i + 1)
                if (end > i + 1 && !text[end - 1].isWhitespace()) {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(text.substring(i + 1, end)) }
                    i = end + 1
                } else {
                    append(text[i]); i++
                }
            }
            else -> {
                append(text[i]); i++
            }
        }
    }
}

/** Shown instead of an answer when the question is not about Islam or deen. */
@Composable
private fun AngryFace() {
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) { t.animateTo(1f, tween(700, easing = LinearEasing)) }
    val shape = RoundedCornerShape(24.dp)
    Box(
        Modifier
            .offset(x = (9f * sin(t.value * PI.toFloat() * 3f)).dp)
            .clip(shape)
            .background(Color.Red.copy(alpha = 0.16f), shape)
            .border(1.dp, Color.Red.copy(alpha = 0.55f), shape)
            .padding(18.dp),
    ) {
        Text("😠", fontSize = 58.sp)
    }
}

@Composable
fun FriendScreen(nav: NavHostController) {
    val c = Theme.c
    val hasKey = AppSettings.hasKey
    var modeMenu by remember { mutableStateOf(false) }

    Screen {
        Column(Modifier.fillMaxSize().imePadding()) {
            TopBar("Rafiq", actions = {
                if (hasKey) {
                    Box {
                        Row(
                            Modifier
                                .pressable { modeMenu = true }
                                .clip(CircleShape)
                                .background(c.gold.copy(alpha = 0.12f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(AppSettings.aiMode.icon, null, tint = c.gold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(AppSettings.aiMode.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.gold)
                        }
                        DropdownMenu(expanded = modeMenu, onDismissRequest = { modeMenu = false }) {
                            for (mode in AIMode.entries) {
                                DropdownMenuItem(
                                    text = { Text("${mode.title} · ${mode.detail}") },
                                    leadingIcon = {
                                        Icon(if (AppSettings.aiMode == mode) Icons.Filled.Check else mode.icon, null, tint = c.gold)
                                    },
                                    onClick = {
                                        modeMenu = false
                                        Haptics.tap()
                                        AppSettings.setMode(mode)
                                    },
                                )
                            }
                        }
                    }
                }
                if (hasKey && FriendChat.messages.isNotEmpty()) {
                    IconButton(onClick = { Haptics.tap(); FriendChat.clear() }) {
                        Icon(Icons.Filled.Delete, contentDescription = L("Clear chat"), tint = c.gold)
                    }
                }
            })

            if (hasKey) {
                Conversation(Modifier.weight(1f))
                InputBar()
            } else {
                SetupCard(nav)
            }
        }
    }
}

@Composable
private fun SetupCard(nav: NavHostController) {
    val c = Theme.c
    val uri = LocalUriHandler.current
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            Modifier.padding(20.dp).fadeUp().luxuryCard(28.dp).padding(26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("🤲", fontSize = 54.sp)
            Text(L("Meet Rafiq"), style = serif(24, FontWeight.Bold), color = c.text)
            Text(
                L("Rafiq is your Muslim friend. Ask about the Quran, hadith, prayer, duas and daily life as a Muslim. Add your Gemini API key to start."),
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                color = c.text.copy(alpha = 0.75f),
            )
            GoldButton(L("Open Settings")) { nav.navigate("settings") }
            Text(
                L("Get a free key"),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.gold,
                modifier = Modifier
                    .pressable { try { uri.openUri("https://aistudio.google.com/apikey") } catch (_: Exception) { } }
                    .padding(8.dp),
            )
        }
    }
}

@Composable
private fun Conversation(modifier: Modifier) {
    val state = rememberLazyListState()
    val messages = FriendChat.messages
    val sending = FriendChat.isSending
    val total = messages.size + 1 + (if (sending) 1 else 0)

    LaunchedEffect(messages.size, sending) {
        state.animateScrollToItem((total - 1).coerceAtLeast(0))
    }

    LazyColumn(
        modifier.fillMaxWidth(),
        state = state,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "welcome") {
            MessageRow(
                FriendChat.Message(
                    FriendChat.Kind.Friend,
                    L("As-salamu alaykum! I'm Rafiq, your Muslim friend. Ask me anything about Islam and deen, and I'll do my best, in sha Allah."),
                    id = "welcome",
                )
            )
        }
        items(messages.toList(), key = { it.id }) { message -> MessageRow(message) }
        if (sending) {
            item(key = "typing") {
                Row(Modifier.fillMaxWidth()) {
                    Box(Modifier.fadeUp().luxuryCard(18.dp).padding(14.dp)) {
                        CircularProgressIndicator(color = Theme.c.gold, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageRow(message: FriendChat.Message) {
    val c = Theme.c
    when (message.kind) {
        FriendChat.Kind.User -> Row(Modifier.fillMaxWidth().fadeUp(), horizontalArrangement = Arrangement.End) {
            Text(
                renderMarkdown(message.text),
                color = c.onGold,
                modifier = Modifier
                    .widthIn(max = 300.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(c.goldGradient)
                    .padding(14.dp),
            )
        }
        FriendChat.Kind.Friend -> Row(Modifier.fillMaxWidth().fadeUp()) {
            SelectionContainer(Modifier.widthIn(max = 320.dp)) {
                Text(
                    renderMarkdown(message.text),
                    color = c.text,
                    lineHeight = 22.sp,
                    modifier = Modifier.luxuryCard(18.dp).padding(14.dp),
                )
            }
        }
        FriendChat.Kind.Angry -> Row(Modifier.fillMaxWidth()) { AngryFace() }
        FriendChat.Kind.Error -> Row(Modifier.fillMaxWidth().fadeUp()) {
            Text(
                message.text,
                fontSize = 13.sp,
                color = c.text.copy(alpha = 0.85f),
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFFF9800).copy(alpha = 0.15f))
                    .padding(12.dp),
            )
        }
    }
}

@Composable
private fun InputBar() {
    val c = Theme.c
    var draft by remember { mutableStateOf("") }
    val canSend = draft.isNotBlank() && !FriendChat.isSending
    val shape = RoundedCornerShape(22.dp)

    fun send() {
        if (!canSend) return
        val text = draft
        draft = ""
        Haptics.tap()
        FriendChat.submit(text)
    }

    Row(
        Modifier
            .fillMaxWidth()
            .background(c.navBg.copy(alpha = 0.96f))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .weight(1f)
                .clip(shape)
                .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(c.cardTop, c.cardBottom)), shape)
                .border(1.dp, c.gold.copy(alpha = 0.35f), shape)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            if (draft.isEmpty()) {
                Text(L("Ask Rafiq about Islam…"), color = c.text.copy(alpha = 0.45f), fontSize = 16.sp)
            }
            BasicTextField(
                value = draft,
                onValueChange = { draft = it },
                maxLines = 4,
                textStyle = TextStyle(color = c.text, fontSize = 16.sp),
                cursorBrush = SolidColor(c.gold),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Box(
            Modifier
                .alpha(if (canSend) 1f else 0.45f)
                .pressable(enabled = canSend) { send() }
                .size(46.dp)
                .clip(CircleShape)
                .background(c.goldGradient),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.ArrowUpward, contentDescription = null, tint = c.onGold)
        }
    }
}
