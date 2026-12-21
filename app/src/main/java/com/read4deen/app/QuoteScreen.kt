package com.read4deen.app

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Remembers the last verse so the tab never flashes empty. */
private object QuoteCache {
    var last: Quote? = null
}

@Composable
fun QuoteScreen() {
    val c = Theme.c
    val context = LocalContext.current
    var quote by remember { mutableStateOf(QuoteCache.last) }
    var loading by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun loadNew() {
        if (loading) return
        loading = true
        failed = false
        scope.launch {
            try {
                val next = QuranService.randomQuote()
                quote = next
                QuoteCache.last = next
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (quote == null) failed = true
            }
            loading = false
        }
    }

    // A fresh verse each time the Quotes tab is opened.
    LaunchedEffect(Unit) { loadNew() }

    Screen {
        Column(Modifier.fillMaxSize()) {
            TopBar(L("Quotes"))
            val q = quote
            when {
                q != null -> Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp)
                        .padding(top = 12.dp, bottom = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(22.dp),
                ) {
                    Text(
                        L("A VERSE FOR YOU"),
                        fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 3.sp,
                        color = c.gold.copy(alpha = 0.85f),
                    )

                    val cardAlpha by animateFloatAsState(if (loading) 0.45f else 1f, tween(250), label = "quoteLoading")
                    AnimatedContent(
                        targetState = q,
                        transitionSpec = {
                            (fadeIn(spring(stiffness = Spring.StiffnessLow)) + scaleIn(spring(0.85f, Spring.StiffnessLow), initialScale = 0.96f)) togetherWith
                                fadeOut(tween(200))
                        },
                        label = "quoteCard",
                        modifier = Modifier.alpha(cardAlpha),
                    ) { shown -> QuoteCard(shown) }

                    QuoteActions(q, context, onAnother = { Haptics.tap(); loadNew() })
                }

                failed -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        Modifier.padding(24.dp).luxuryCard().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Icon(Icons.Filled.WifiOff, null, tint = c.gold, modifier = Modifier.size(36.dp))
                        Text(
                            L("Could not load a verse. Check your connection."),
                            textAlign = TextAlign.Center,
                            color = c.text.copy(alpha = 0.75f),
                        )
                        GoldButton(L("Try again")) { loadNew() }
                    }
                }

                else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        LoadingSpinner()
                        Text(L("Finding a verse…"), fontSize = 14.sp, color = c.text.copy(alpha = 0.7f))
                    }
                }
            }
        }
    }
}

@Composable
private fun QuoteCard(q: Quote) {
    val c = Theme.c
    Column(
        Modifier.fillMaxWidth().luxuryCard(28.dp).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Text(
                q.arabic,
                style = arabicStyle(30f, 1.9f),
                color = c.text,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        GoldRule()
        Text(
            "${q.surahEnglish} · ${q.surah}:${q.ayah}",
            style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp, brush = c.goldGradient),
        )
    }
}

@Composable
private fun QuoteActions(q: Quote, context: android.content.Context, onAnother: () -> Unit) {
    val c = Theme.c
    val bookmark = Bookmark(q.surah, q.ayah, q.surahEnglish, q.surahArabic)
    val saved = BookmarkStore.contains(bookmark)
    val savedScale by animateFloatAsState(
        targetValue = if (saved) 1.15f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
        label = "quoteSaved",
    )

    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.roundGoldButton(52.dp) { Haptics.tap(); BookmarkStore.toggle(bookmark) },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (saved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                contentDescription = null, tint = c.gold,
                modifier = Modifier.size(24.dp).scale(savedScale),
            )
        }

        GoldButton(L("Another verse"), onClick = onAnother)

        Box(
            Modifier.roundGoldButton(52.dp) {
                Haptics.tap()
                val text = "${q.arabic}\n\n— ${q.surahEnglish} ${q.surah}:${q.ayah}\nRead4Deen"
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                try {
                    context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (_: Exception) {
                }
            },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Share, contentDescription = null, tint = c.gold, modifier = Modifier.size(22.dp))
        }
    }
}
