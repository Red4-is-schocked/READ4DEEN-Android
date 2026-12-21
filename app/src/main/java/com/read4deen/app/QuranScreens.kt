package com.read4deen.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.CompositionLocalProvider
import androidx.navigation.NavHostController
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------------------------
// Shared pieces
// ---------------------------------------------------------------------------------------------

@Composable
fun LoadingSpinner() {
    CircularProgressIndicator(color = Theme.c.gold, strokeWidth = 3.dp, modifier = Modifier.size(36.dp))
}

@Composable
fun ErrorCard(message: String, onRetry: () -> Unit) {
    val c = Theme.c
    Column(
        Modifier.padding(24.dp).luxuryCard().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(message, textAlign = TextAlign.Center, color = c.text.copy(alpha = 0.75f))
        GoldButton(L("Try again"), onClick = onRetry)
    }
}

/** A styled single-line text field used by search and settings. */
@Composable
fun GoldField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    password: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val c = Theme.c
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.fieldBg, shape)
            .border(1.dp, c.gold.copy(alpha = 0.3f), shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(10.dp))
        }
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(placeholder, color = c.text.copy(alpha = 0.45f), fontSize = 16.sp)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = c.text, fontSize = 16.sp),
                cursorBrush = SolidColor(c.gold),
                visualTransformation = if (password) androidx.compose.ui.text.input.PasswordVisualTransformation()
                else androidx.compose.ui.text.input.VisualTransformation.None,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    autoCorrectEnabled = false,
                    capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.None,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (trailing != null) trailing()
    }
}

// ---------------------------------------------------------------------------------------------
// Surah list
// ---------------------------------------------------------------------------------------------

@Composable
fun SurahListScreen(nav: NavHostController) {
    val c = Theme.c
    var surahs by remember { mutableStateOf(QuranService.cachedSurahs() ?: emptyList()) }
    var loading by remember { mutableStateOf(surahs.isEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    fun load() {
        scope.launch {
            loading = surahs.isEmpty()
            error = null
            try {
                surahs = QuranService.fetchSurahs()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                if (surahs.isEmpty()) error = L("Could not load the surah list. Check your connection.")
            }
            loading = false
        }
    }
    LaunchedEffect(Unit) { load() }

    val q = query.trim().lowercase()
    val filtered = if (q.isEmpty()) surahs else surahs.filter {
        it.englishName.lowercase().contains(q) ||
            it.englishNameTranslation.lowercase().contains(q) ||
            it.name.contains(q) ||
            it.number.toString() == q
    }

    Screen {
        Column(Modifier.fillMaxSize()) {
            TopBar(L("Quran"), actions = {
                IconButton(onClick = { Haptics.tap(); nav.navigate("bookmarks") }) {
                    Icon(Icons.Filled.Bookmark, contentDescription = L("Saved"), tint = c.gold)
                }
            })
            GoldField(
                value = query,
                onValueChange = { query = it },
                placeholder = L("Search surah"),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                leading = { Icon(Icons.Filled.Search, null, tint = c.gold.copy(alpha = 0.8f), modifier = Modifier.size(20.dp)) },
                trailing = {
                    if (query.isNotEmpty()) {
                        Icon(
                            Icons.Filled.Close, null, tint = c.gold.copy(alpha = 0.8f),
                            modifier = Modifier.size(20.dp).pressable { query = "" },
                        )
                    }
                },
            )

            when {
                loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingSpinner() }
                error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    ErrorCard(error ?: "", onRetry = { load() })
                }
                else -> LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (query.isEmpty() && ReadingState.lastRead > 0 && ReadingState.lastReadName.isNotEmpty()) {
                        item(key = "continue") { ContinueRow(nav) }
                    }
                    items(filtered, key = { it.number }) { surah ->
                        SurahRow(surah) { nav.openSurah(surah.number, surah.englishName, surah.name) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContinueRow(nav: NavHostController) {
    val c = Theme.c
    Row(
        Modifier
            .fillMaxWidth()
            .fadeUp()
            .pressable { nav.openSurah(ReadingState.lastRead, ReadingState.lastReadName, ReadingState.lastReadArabic) }
            .luxuryCard(18.dp)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                L("CONTINUE READING"),
                fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 2.5.sp,
                color = c.gold.copy(alpha = 0.85f),
            )
            Text(ReadingState.lastReadName, style = serif(20), color = c.text)
        }
        Text(
            ReadingState.lastReadArabic,
            style = TextStyle(fontFamily = FontFamily.Serif, fontSize = 24.sp, brush = c.goldGradient),
        )
    }
}

@Composable
private fun SurahRow(surah: Surah, onClick: () -> Unit) {
    val c = Theme.c
    Row(
        Modifier
            .fillMaxWidth()
            .fadeUp()
            .pressable(onClick = onClick)
            .luxuryCard(18.dp)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NumberBadge(surah.number)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(surah.englishName, style = serif(18, FontWeight.SemiBold), color = c.text)
            Text(
                "${surah.englishNameTranslation} · ${surah.numberOfAyahs} ${L("ayahs")}",
                fontSize = 12.sp,
                color = c.text.copy(alpha = 0.6f),
            )
        }
        Text(
            surah.name,
            style = TextStyle(fontFamily = FontFamily.Serif, fontSize = 22.sp, brush = c.goldGradient),
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Reader
// ---------------------------------------------------------------------------------------------

@Composable
fun SurahScreen(number: Int, englishName: String, arabicName: String, focusAyah: Int, onBack: () -> Unit) {
    val c = Theme.c
    var rows by remember { mutableStateOf<List<AyahRow>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    fun load() {
        scope.launch {
            loading = true
            error = null
            try {
                rows = QuranService.fetchAyahs(number)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                error = L("Could not load this surah. Check your connection.")
            }
            loading = false
        }
    }

    LaunchedEffect(number) {
        ReadingState.setLastRead(number, englishName, arabicName)
        load()
    }

    // Jump to a saved ayah once the text is there.
    LaunchedEffect(rows, focusAyah) {
        if (focusAyah > 0 && rows.isNotEmpty()) {
            val index = rows.indexOfFirst { it.number == focusAyah }
            if (index >= 0) {
                kotlinx.coroutines.delay(250)
                listState.animateScrollToItem(index + 1)
            }
        }
    }

    val playingThis = AudioPlayer.currentSurah == number && AudioPlayer.isPlaying

    Screen {
        Column(Modifier.fillMaxSize()) {
            TopBar(englishName, onBack = onBack, actions = {
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Filled.FormatSize, contentDescription = null, tint = c.gold)
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(text = { Text(L("Larger text")) }, onClick = { ReadingState.changeSize(2f) })
                        DropdownMenuItem(text = { Text(L("Smaller text")) }, onClick = { ReadingState.changeSize(-2f) })
                    }
                }
                IconButton(onClick = { Haptics.tap(); AudioPlayer.toggle(number) }) {
                    AnimatedContent(
                        targetState = playingThis,
                        transitionSpec = {
                            (fadeIn(spring(stiffness = Spring.StiffnessMedium)) + scaleIn(spring(0.7f, Spring.StiffnessMedium), initialScale = 0.6f)) togetherWith
                                (fadeOut() + scaleOut(targetScale = 0.6f))
                        },
                        label = "playPause",
                    ) { playing ->
                        Icon(
                            if (playing) Icons.Filled.PauseCircle else Icons.Filled.PlayCircle,
                            contentDescription = null,
                            tint = c.gold,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            })

            when {
                loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingSpinner() }
                error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    ErrorCard(error ?: "", onRetry = { load() })
                }
                else -> LazyColumn(
                    Modifier.fillMaxSize(),
                    state = listState,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, bottom = 30.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item(key = "header") {
                        Column(
                            Modifier.fillMaxWidth().fadeUp().padding(vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                arabicName,
                                style = TextStyle(fontFamily = FontFamily.Serif, fontSize = 46.sp, brush = c.goldGradient),
                            )
                            Text(englishName, style = serif(18, FontWeight.Medium), color = c.text.copy(alpha = 0.8f))
                            GoldRule(Modifier.padding(horizontal = 40.dp))
                        }
                    }
                    items(rows, key = { it.number }) { row ->
                        AyahCard(number, englishName, arabicName, row)
                    }
                }
            }
        }
    }
}

@Composable
private fun AyahCard(surah: Int, englishName: String, arabicName: String, row: AyahRow) {
    val c = Theme.c
    val bookmark = Bookmark(surah, row.number, englishName, arabicName)
    val saved = BookmarkStore.contains(bookmark)
    val bookmarkScale by animateFloatAsState(
        targetValue = if (saved) 1.18f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
        label = "bookmarkScale",
    )

    Column(
        Modifier.fillMaxWidth().fadeUp().luxuryCard(20.dp).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            NumberBadge(row.number)
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.size(44.dp).pressable { Haptics.tap(); BookmarkStore.toggle(bookmark) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (saved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                    contentDescription = null,
                    tint = c.gold,
                    modifier = Modifier.size(24.dp).scale(bookmarkScale),
                )
            }
        }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Text(
                row.arabic,
                style = arabicStyle(ReadingState.arabicSize, 1.95f),
                color = c.text,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Saved ayahs
// ---------------------------------------------------------------------------------------------

@Composable
fun BookmarksScreen(nav: NavHostController) {
    val c = Theme.c
    Screen {
        Column(Modifier.fillMaxSize()) {
            TopBar(L("Saved"), actions = {
                Text(
                    L("Done"),
                    color = c.gold,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.pressable { nav.popBackStack() }.padding(12.dp),
                )
            })
            if (BookmarkStore.items.isEmpty()) {
                Column(
                    Modifier.fillMaxSize().padding(32.dp).fadeUp(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(Icons.Filled.BookmarkBorder, null, tint = c.gold, modifier = Modifier.size(44.dp))
                    Spacer(Modifier.size(14.dp))
                    Text(L("No saved ayahs yet"), style = serif(22, FontWeight.Bold), color = c.text)
                    Spacer(Modifier.size(10.dp))
                    Text(
                        L("Tap the bookmark icon on any ayah to keep it here."),
                        textAlign = TextAlign.Center,
                        fontSize = 14.sp,
                        color = c.text.copy(alpha = 0.65f),
                    )
                }
            } else {
                LazyColumn(
                    Modifier.fillMaxSize().navigationBarsPadding(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(BookmarkStore.items.toList(), key = { it.id }) { b ->
                        BookmarkCard(b, nav, Modifier.animateItem())
                    }
                }
            }
        }
    }
}

@Composable
private fun BookmarkCard(b: Bookmark, nav: NavHostController, modifier: Modifier) {
    val c = Theme.c
    Row(
        modifier.fillMaxWidth().luxuryCard(18.dp).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier
                .weight(1f)
                .pressable { nav.openSurah(b.surah, b.englishName, b.arabicName, b.ayah) },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NumberBadge(b.ayah)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(b.englishName, style = serif(18, FontWeight.SemiBold), color = c.text)
                Text("${L("Ayah")} ${b.ayah}", fontSize = 12.sp, color = c.text.copy(alpha = 0.6f))
            }
            Text(
                b.arabicName,
                style = TextStyle(fontFamily = FontFamily.Serif, fontSize = 22.sp, brush = c.goldGradient),
            )
        }
        Box(
            Modifier.size(40.dp).pressable { Haptics.tap(); BookmarkStore.toggle(b) },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Delete, contentDescription = null, tint = c.gold.copy(alpha = 0.75f), modifier = Modifier.size(20.dp))
        }
    }
}
