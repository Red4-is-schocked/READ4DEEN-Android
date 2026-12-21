package com.read4deen.app

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(nav: NavHostController) {
    val c = Theme.c
    val context = LocalContext.current

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        PrayerStore.start(force = true)
    }
    fun askLocation() {
        launcher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
    }

    LaunchedEffect(Unit) {
        if (PrayerStore.hasPermission()) PrayerStore.start() else askLocation()
    }

    Screen {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            Header(
                onSettings = { Haptics.tap(); nav.navigate("settings") },
                onRefresh = { if (PrayerStore.hasPermission()) PrayerStore.start(force = true) else askLocation() },
            )

            val data = PrayerStore.data
            val schedule = remember(data) { data?.let { PrayerSchedule.from(it) } }
            if (schedule != null) {
                PrayerPanel(schedule)
            } else {
                when (PrayerStore.phase) {
                    PrayerStore.Phase.Denied -> DeniedCard(
                        onOpenSettings = {
                            val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            try { context.startActivity(intent) } catch (_: Exception) { }
                        },
                        onAsk = { askLocation() },
                    )
                    PrayerStore.Phase.Failed -> FailedCard(onRetry = { PrayerStore.start(force = true) })
                    else -> LoadingCard()
                }
            }

            if (ReadingState.lastRead > 0 && ReadingState.lastReadName.isNotEmpty()) {
                ContinueCard(
                    onClick = {
                        nav.openSurah(ReadingState.lastRead, ReadingState.lastReadName, ReadingState.lastReadArabic)
                    },
                )
            }
        }
    }
}

@Composable
private fun Header(onSettings: () -> Unit, onRefresh: () -> Unit) {
    val c = Theme.c
    var menuOpen by remember { mutableStateOf(false) }
    val data = PrayerStore.data

    Row(Modifier.fillMaxWidth().fadeUp(), verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                L("As-salamu alaykum"),
                style = serif(30, FontWeight.Bold).copy(brush = c.goldGradient),
            )
            if (data != null) {
                val month = if (Localizer.code == "ar") data.hijriMonthAr else data.hijriMonthEn
                Text(
                    "${data.hijriDay} $month ${data.hijriYear} ${L("AH")}",
                    fontSize = 14.sp,
                    color = c.text.copy(alpha = 0.75f),
                )
            }
            if (PrayerStore.placeName.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.LocationOn, null, tint = c.gold.copy(alpha = 0.9f), modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(PrayerStore.placeName, fontSize = 12.sp, color = c.gold.copy(alpha = 0.9f))
                }
            }
        }

        Box {
            Box(
                Modifier.roundGoldButton { Haptics.tap(); menuOpen = true },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Tune, contentDescription = L("Calculation method"), tint = c.gold)
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                Text(
                    L("Calculation method"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.gold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
                for (m in PrayerStore.methods) {
                    DropdownMenuItem(
                        text = { Text(m.name) },
                        trailingIcon = {
                            if (PrayerStore.method == m.id) Icon(Icons.Filled.Check, null, tint = c.gold)
                        },
                        onClick = {
                            menuOpen = false
                            PrayerStore.chooseMethod(m.id)
                        },
                    )
                }
                DropdownMenuItem(
                    text = { Text(L("Refresh location")) },
                    leadingIcon = { Icon(Icons.Filled.Refresh, null, tint = c.gold) },
                    onClick = {
                        menuOpen = false
                        onRefresh()
                    },
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier.roundGoldButton(onClick = onSettings),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Settings, contentDescription = L("Settings"), tint = c.gold)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// States
// ---------------------------------------------------------------------------------------------

@Composable
private fun LoadingCard() {
    val c = Theme.c
    Column(
        Modifier.fillMaxWidth().luxuryCard().padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        CircularProgressIndicator(color = c.gold, strokeWidth = 3.dp, modifier = Modifier.size(34.dp))
        Text(L("Finding your location…"), fontSize = 14.sp, color = c.text.copy(alpha = 0.7f))
    }
}

@Composable
private fun DeniedCard(onOpenSettings: () -> Unit, onAsk: () -> Unit) {
    val c = Theme.c
    Column(
        Modifier.fillMaxWidth().luxuryCard().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(Icons.Filled.LocationOff, null, tint = c.gold, modifier = Modifier.size(36.dp))
        Text(L("Location is off"), style = serif(22, FontWeight.Bold), color = c.text)
        Text(
            L("Allow location access to see accurate prayer times for where you are."),
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            color = c.text.copy(alpha = 0.7f),
        )
        GoldButton(L("Open Settings"), onClick = onOpenSettings)
        Text(
            L("Try again"),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = c.gold,
            modifier = Modifier.pressable(onClick = onAsk).padding(8.dp),
        )
    }
}

@Composable
private fun FailedCard(onRetry: () -> Unit) {
    val c = Theme.c
    Column(
        Modifier.fillMaxWidth().luxuryCard().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(Icons.Filled.WifiOff, null, tint = c.gold, modifier = Modifier.size(36.dp))
        Text(L("Couldn't load prayer times"), style = serif(22, FontWeight.Bold), color = c.text)
        Text(
            L("Check your connection and location, then try again."),
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            color = c.text.copy(alpha = 0.7f),
        )
        GoldButton(L("Try again"), onClick = onRetry)
    }
}

@Composable
private fun ContinueCard(onClick: () -> Unit) {
    val c = Theme.c
    Row(
        Modifier
            .fillMaxWidth()
            .fadeUp()
            .pressable(onClick = onClick)
            .luxuryCard()
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                L("CONTINUE READING"),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 2.5.sp,
                color = c.gold.copy(alpha = 0.85f),
            )
            Text(ReadingState.lastReadName, style = serif(22), color = c.text)
        }
        Text(
            ReadingState.lastReadArabic,
            style = TextStyle(fontFamily = FontFamily.Serif, fontSize = 26.sp, brush = c.goldGradient),
        )
        Spacer(Modifier.width(6.dp))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = c.gold.copy(alpha = 0.7f))
    }
}

// ---------------------------------------------------------------------------------------------
// Prayer panel
// ---------------------------------------------------------------------------------------------

@Composable
private fun PrayerPanel(schedule: PrayerSchedule) {
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(1000)
        }
    }
    val upcoming = schedule.upcoming(now)
    Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
        HeroCard(schedule, upcoming, now)
        TimesCard(schedule, upcoming.next.id, now)
    }
}

@Composable
private fun HeroCard(schedule: PrayerSchedule, upcoming: PrayerSchedule.Upcoming, now: Long) {
    val c = Theme.c
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }

    val total = (upcoming.nextDate - upcoming.previousDate).toDouble()
    val progress = if (total > 0) ((now - upcoming.previousDate) / total).coerceIn(0.0, 1.0).toFloat() else 0f
    val shownProgress by animateFloatAsState(
        targetValue = if (appeared) progress else 0f,
        animationSpec = tween(1100, easing = FastOutSlowInEasing),
        label = "ring",
    )

    val secs = ((upcoming.nextDate - now) / 1000).coerceAtLeast(0)
    val remaining = String.format(java.util.Locale.US, "%02d:%02d:%02d", secs / 3600, (secs % 3600) / 60, secs % 60)

    Column(
        Modifier.fillMaxWidth().fadeUp().luxuryCard(30.dp).padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Text(
            L("NEXT PRAYER"),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 3.sp,
            color = c.gold.copy(alpha = 0.9f),
        )

        Box(Modifier.size(250.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 10.dp.toPx()
                val inset = stroke / 2 + 8.dp.toPx()
                val arcSize = Size(this.size.width - inset * 2, this.size.height - inset * 2)
                val topLeft = Offset(inset, inset)
                drawArc(
                    color = c.gold.copy(alpha = 0.14f),
                    startAngle = 0f, sweepAngle = 360f, useCenter = false,
                    topLeft = topLeft, size = arcSize, style = Stroke(stroke),
                )
                rotate(-90f) {
                    val sweep = 360f * shownProgress
                    // soft glow under the ring
                    drawArc(
                        color = c.gold.copy(alpha = 0.22f),
                        startAngle = 0f, sweepAngle = sweep, useCenter = false,
                        topLeft = topLeft, size = arcSize, style = Stroke(stroke + 9.dp.toPx(), cap = StrokeCap.Round),
                    )
                    drawArc(
                        brush = Brush.sweepGradient(listOf(c.goldDeep, c.goldLight, c.gold, c.goldDeep)),
                        startAngle = 0f, sweepAngle = sweep, useCenter = false,
                        topLeft = topLeft, size = arcSize, style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                }
            }

            AnimatedContent(
                targetState = upcoming.next,
                transitionSpec = {
                    (fadeIn(tween(600)) + scaleIn(initialScale = 0.95f, animationSpec = tween(600))) togetherWith fadeOut(tween(250))
                },
                label = "nextPrayer",
            ) { next ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(next.arabic, style = TextStyle(fontFamily = FontFamily.Serif, fontSize = 22.sp, brush = c.goldGradient))
                    Text(L(next.name), style = serif(34, FontWeight.Bold), color = c.text)
                    Text(
                        schedule.timeString(upcoming.nextDate),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = c.gold,
                    )
                    Text(
                        remaining,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.text.copy(alpha = 0.85f),
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TimesCard(schedule: PrayerSchedule, nextId: String, now: Long) {
    val c = Theme.c
    Column(Modifier.fillMaxWidth().luxuryCard().padding(vertical = 8.dp)) {
        schedule.items.forEachIndexed { index, item ->
            PrayerRow(schedule, item, index, isNext = item.id == nextId, passed = item.date <= now)
            if (index < schedule.items.size - 1) {
                Box(
                    Modifier
                        .padding(horizontal = 18.dp)
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(c.gold.copy(alpha = 0.12f))
                )
            }
        }
    }
}

@Composable
private fun PrayerRow(schedule: PrayerSchedule, item: PrayerItem, index: Int, isNext: Boolean, passed: Boolean) {
    val c = Theme.c
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }

    val enter by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(600, delayMillis = index * 70, easing = FastOutSlowInEasing),
        label = "rowEnter",
    )
    val dim by animateFloatAsState(if (passed && !isNext) 0.5f else 1f, tween(500), label = "rowDim")
    val highlight by animateFloatAsState(if (isNext) 0.10f else 0f, tween(500), label = "rowHighlight")

    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp)
            .androidxGraphics(enter, dim)
            .clip(RoundedCornerShape(16.dp))
            .background(c.gold.copy(alpha = highlight))
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (isNext) c.goldGradient else Brush.linearGradient(listOf(c.gold.copy(alpha = 0.12f), c.gold.copy(alpha = 0.12f)))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(item.icon, null, tint = if (isNext) c.onGold else c.gold, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(L(item.name), style = serif(19, FontWeight.SemiBold), color = c.text)
            Text(item.arabic, fontSize = 14.sp, color = c.gold.copy(alpha = 0.85f))
        }
        if (isNext) {
            Text(
                L("NEXT"),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp,
                color = c.onGold,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(c.goldGradient)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
            Spacer(Modifier.width(10.dp))
        }
        Text(
            schedule.timeString(item.date),
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isNext) c.goldLight else c.text,
        )
    }
}

/** Row entrance (fade and rise) plus dimming of passed prayers. */
private fun Modifier.androidxGraphics(enter: Float, dim: Float): Modifier =
    this.then(Modifier.graphicsLayerCompat(enter, dim))

private fun Modifier.graphicsLayerCompat(enter: Float, dim: Float): Modifier =
    this.graphicsLayer {
        alpha = enter * dim
        translationY = (1f - enter) * 14.dp.toPx()
    }
