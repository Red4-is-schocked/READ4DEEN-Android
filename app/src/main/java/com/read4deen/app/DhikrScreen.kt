package com.read4deen.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val targets = listOf(3, 33, 99, 100, 1000, 0)

@Composable
fun DhikrScreen() {
    val c = Theme.c
    var kind by remember { mutableStateOf(DhikrKind.Tasbih) }
    var selectedId by remember { mutableStateOf(DhikrCatalog.all[0].id) }
    var confirmReset by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }

    val current = DhikrCatalog.all.firstOrNull { it.id == selectedId } ?: DhikrCatalog.all[0]
    val state = DhikrStore.state(current)

    Screen {
        Column(Modifier.fillMaxSize()) {
            TopBar(L("Dhikr"), actions = {
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = null, tint = c.gold)
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        Text(
                            L("Target"),
                            fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c.gold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        )
                        for (t in targets) {
                            DropdownMenuItem(
                                text = { Text(if (t == 0) L("No limit") else t.toString()) },
                                trailingIcon = { if (state.target == t) Icon(Icons.Filled.Check, null, tint = c.gold) },
                                onClick = {
                                    menuOpen = false
                                    DhikrStore.setTarget(t, current)
                                },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(L("Reset"), color = androidx.compose.ui.graphics.Color(0xFFE5534B)) },
                            leadingIcon = { Icon(Icons.Filled.RestartAlt, null, tint = androidx.compose.ui.graphics.Color(0xFFE5534B)) },
                            onClick = {
                                menuOpen = false
                                confirmReset = true
                            },
                        )
                    }
                }
            })

            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KindButton(L("Tasbih"), kind == DhikrKind.Tasbih, Modifier.weight(1f)) {
                        kind = DhikrKind.Tasbih
                        selectedId = DhikrCatalog.items(DhikrKind.Tasbih)[0].id
                    }
                    KindButton(L("Istighfar"), kind == DhikrKind.Istighfar, Modifier.weight(1f)) {
                        kind = DhikrKind.Istighfar
                        selectedId = DhikrCatalog.items(DhikrKind.Istighfar)[0].id
                    }
                }

                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (item in DhikrCatalog.items(kind)) {
                        Chip(L(item.short), item.id == selectedId) {
                            Haptics.tap()
                            selectedId = item.id
                        }
                    }
                }

                CounterCard(current, state)

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatBox(L("Count"), state.count, Modifier.weight(1f))
                    StatBox(L("Rounds"), state.rounds, Modifier.weight(1f))
                    StatBox(L("Total"), state.total, Modifier.weight(1f))
                }
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            containerColor = c.navBg,
            title = { Text(L("Reset this counter?"), color = c.text) },
            confirmButton = {
                TextButton(onClick = {
                    DhikrStore.reset(current)
                    confirmReset = false
                }) { Text(L("Reset"), color = androidx.compose.ui.graphics.Color(0xFFE5534B)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text(L("Cancel"), color = c.gold) }
            },
        )
    }
}

@Composable
private fun KindButton(title: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = Theme.c
    Box(
        modifier
            .pressable { Haptics.tap(); onClick() }
            .clip(CircleShape)
            .background(if (selected) c.goldGradient else Brush.verticalGradient(listOf(c.cardTop, c.cardBottom)))
            .border(1.dp, c.gold.copy(alpha = if (selected) 0f else 0.35f), CircleShape)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(title, style = serif(17, FontWeight.SemiBold), color = if (selected) c.onGold else c.text)
    }
}

@Composable
private fun Chip(title: String, selected: Boolean, onClick: () -> Unit) {
    val c = Theme.c
    val fill by animateFloatAsState(if (selected) 0.18f else 0f, tween(250), label = "chipFill")
    Box(
        Modifier
            .pressable(onClick = onClick)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(c.cardTop, c.cardBottom)))
            .background(c.gold.copy(alpha = fill))
            .border(1.dp, c.gold.copy(alpha = if (selected) 0.9f else 0.25f), CircleShape)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = if (selected) c.goldLight else c.text.copy(alpha = 0.8f),
        )
    }
}

@Composable
private fun CounterCard(d: Dhikr, s: DhikrState) {
    val c = Theme.c
    val done = s.target > 0 && s.count >= s.target
    val progress = if (s.target > 0) (s.count.toFloat() / s.target).coerceIn(0f, 1f) else 0f
    val shown by animateFloatAsState(progress, tween(250), label = "dhikrRing")
    val doneAlpha by animateFloatAsState(if (done) 1f else 0f, tween(300), label = "doneAlpha")

    Column(
        Modifier.fillMaxWidth().luxuryCard(28.dp).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Text(
                d.arabic,
                style = TextStyle(
                    fontFamily = FontFamily.Serif,
                    fontSize = if (d.arabic.length > 40) 26.sp else 36.sp,
                    lineHeight = if (d.arabic.length > 40) 44.sp else 56.sp,
                    brush = c.goldGradient,
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Text(d.transliteration, style = serif(16, FontWeight.Medium), textAlign = TextAlign.Center, color = c.text)
        Text(L(d.meaning), fontSize = 14.sp, textAlign = TextAlign.Center, color = c.text.copy(alpha = 0.7f))

        GoldRule(Modifier.padding(horizontal = 30.dp))

        Box(
            Modifier
                .size(240.dp)
                .pressable {
                    val completed = DhikrStore.tap(d)
                    if (completed) Haptics.success() else Haptics.press()
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 10.dp.toPx()
                val inset = stroke / 2 + 6.dp.toPx()
                val arcSize = Size(this.size.width - inset * 2, this.size.height - inset * 2)
                val topLeft = Offset(inset, inset)
                drawArc(
                    color = c.gold.copy(alpha = 0.14f),
                    startAngle = 0f, sweepAngle = 360f, useCenter = false,
                    topLeft = topLeft, size = arcSize, style = Stroke(stroke),
                )
                rotate(-90f) {
                    drawArc(
                        color = c.gold.copy(alpha = 0.20f),
                        startAngle = 0f, sweepAngle = 360f * shown, useCenter = false,
                        topLeft = topLeft, size = arcSize, style = Stroke(stroke + 8.dp.toPx(), cap = StrokeCap.Round),
                    )
                    drawArc(
                        brush = Brush.sweepGradient(listOf(c.goldDeep, c.goldLight, c.gold, c.goldDeep)),
                        startAngle = 0f, sweepAngle = 360f * shown, useCenter = false,
                        topLeft = topLeft, size = arcSize, style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                }
                // the big gold button in the middle
                val pad = 26.dp.toPx()
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(c.gold.copy(alpha = 0.30f), androidx.compose.ui.graphics.Color.Transparent),
                        center = Offset(this.size.width / 2, this.size.height / 2 + 6.dp.toPx()),
                        radius = this.size.minDimension / 2 - pad + 18.dp.toPx(),
                    ),
                    radius = this.size.minDimension / 2 - pad + 18.dp.toPx(),
                    center = Offset(this.size.width / 2, this.size.height / 2 + 6.dp.toPx()),
                )
                drawCircle(
                    brush = c.goldGradient,
                    radius = this.size.minDimension / 2 - pad,
                    center = Offset(this.size.width / 2, this.size.height / 2),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AnimatedContent(
                    targetState = s.count,
                    transitionSpec = {
                        (slideInVertically(tween(180)) { it / 2 } + fadeIn(tween(180))) togetherWith
                            (slideOutVertically(tween(180)) { -it / 2 } + fadeOut(tween(120)))
                    },
                    label = "count",
                ) { count ->
                    Text(count.toString(), fontSize = 64.sp, fontWeight = FontWeight.Bold, color = c.onGold)
                }
                if (s.target > 0) {
                    Text("/ ${s.target}", fontSize = 17.sp, fontWeight = FontWeight.Medium, color = c.onGold.copy(alpha = 0.75f))
                }
            }
        }

        Row(Modifier.alpha(doneAlpha), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Verified, null, tint = c.gold, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                L("Round complete"),
                style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, brush = c.goldGradient),
            )
        }
    }
}

@Composable
private fun StatBox(title: String, value: Int, modifier: Modifier) {
    val c = Theme.c
    Column(
        modifier.luxuryCard(16.dp).padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            value.toString(),
            style = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold, brush = c.goldGradient),
        )
        Text(title, fontSize = 12.sp, color = c.text.copy(alpha = 0.65f))
    }
}
