package com.read4deen.app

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SettingsScreen(onDone: () -> Unit) {
    val c = Theme.c
    Screen {
        Column(Modifier.fillMaxSize()) {
            TopBar(L("Settings"), actions = {
                Text(
                    L("Done"),
                    color = c.gold,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.pressable(onClick = onDone).padding(12.dp),
                )
            })
            Column(
                Modifier
                    .fillMaxSize()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 4.dp, bottom = 30.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                AppearanceCard()
                LanguageCard()
                FriendCard()
            }
        }
    }
}

@Composable
private fun CardHeader(title: String, icon: ImageVector) {
    val c = Theme.c
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = c.gold, modifier = Modifier.size(18.dp))
        Spacer(Modifier.size(8.dp))
        Text(
            title.uppercase(),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 2.sp,
            color = c.gold.copy(alpha = 0.9f),
        )
    }
}

/** A selectable tile: gold gradient when selected, outlined otherwise. */
@Composable
private fun OptionTile(selected: Boolean, modifier: Modifier, corner: Int, onClick: () -> Unit, content: @Composable () -> Unit) {
    val c = Theme.c
    val shape = RoundedCornerShape(corner.dp)
    Column(
        modifier
            .pressable { Haptics.tap(); onClick() }
            .clip(shape)
            .background(if (selected) c.goldGradient else Brush.linearGradient(listOf(c.gold.copy(alpha = 0.08f), c.gold.copy(alpha = 0.08f))))
            .border(1.dp, c.gold.copy(alpha = if (selected) 0f else 0.3f), shape)
            .padding(vertical = 14.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) { content() }
}

@Composable
private fun AppearanceCard() {
    val c = Theme.c
    Column(
        Modifier.fillMaxWidth().luxuryCard().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        CardHeader(L("Appearance"), Icons.Filled.Palette)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for (option in AppTheme.entries) {
                val selected = AppSettings.theme == option
                OptionTile(selected, Modifier.weight(1f), 16, onClick = { AppSettings.chooseTheme(option) }) {
                    Icon(option.icon, null, tint = if (selected) c.onGold else c.text, modifier = Modifier.size(22.dp))
                    Text(option.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (selected) c.onGold else c.text)
                }
            }
        }
    }
}

@Composable
private fun LanguageCard() {
    val c = Theme.c
    Column(Modifier.fillMaxWidth().luxuryCard().padding(18.dp)) {
        CardHeader(L("Language"), Icons.Filled.Language)
        Spacer(Modifier.height(8.dp))
        AppLanguage.all.forEachIndexed { index, language ->
            val selected = AppSettings.languageCode == language.code
            Row(
                Modifier
                    .fillMaxWidth()
                    .pressable { Haptics.tap(); AppSettings.setLanguage(language.code) }
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(language.native, style = serif(18, FontWeight.Medium), color = c.text, modifier = Modifier.weight(1f))
                if (selected) {
                    Icon(Icons.Filled.CheckCircle, null, tint = c.gold)
                }
            }
            if (index < AppLanguage.all.size - 1) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.gold.copy(alpha = 0.12f)))
            }
        }
    }
}

@Composable
private fun FriendCard() {
    val c = Theme.c
    val uri = LocalUriHandler.current
    var keyDraft by remember { mutableStateOf("") }
    val canSave = keyDraft.trim().isNotEmpty()

    Column(
        Modifier.fillMaxWidth().luxuryCard().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CardHeader(L("AI Friend"), Icons.Filled.AutoAwesome)

        Text(L("Gemini API key"), style = serif(17, FontWeight.SemiBold), color = c.text)
        GoldField(keyDraft, { keyDraft = it }, L("Paste your key here"), password = true)

        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            GoldButton(L("Save key"), enabled = canSave) {
                AppSettings.saveKey(keyDraft)
                keyDraft = ""
                Haptics.success()
            }
            if (AppSettings.hasKey) {
                Text(
                    L("Remove key"),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFE5534B),
                    modifier = Modifier.pressable { AppSettings.removeKey() }.padding(6.dp),
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (AppSettings.hasKey) Icons.Filled.Verified else Icons.Filled.Key,
                null,
                tint = if (AppSettings.hasKey) c.gold else c.text.copy(alpha = 0.6f),
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.size(6.dp))
            Text(
                if (AppSettings.hasKey) L("Key saved on this device") else L("No key saved"),
                fontSize = 13.sp,
                color = if (AppSettings.hasKey) c.gold else c.text.copy(alpha = 0.6f),
            )
        }

        Text(
            L("Get a free key"),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = c.gold,
            modifier = Modifier
                .pressable { try { uri.openUri("https://aistudio.google.com/apikey") } catch (_: Exception) { } }
                .padding(vertical = 4.dp),
        )

        GoldRule(Modifier.padding(vertical = 4.dp))

        Text(L("Mode"), style = serif(17, FontWeight.SemiBold), color = c.text)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (mode in AIMode.entries) {
                val selected = AppSettings.aiMode == mode
                OptionTile(selected, Modifier.weight(1f), 14, onClick = { AppSettings.setMode(mode) }) {
                    Icon(mode.icon, null, tint = if (selected) c.onGold else c.text, modifier = Modifier.size(20.dp))
                    Text(mode.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (selected) c.onGold else c.text)
                    Text(
                        mode.detail,
                        fontSize = 10.sp,
                        textAlign = TextAlign.Center,
                        color = (if (selected) c.onGold else c.text).copy(alpha = 0.8f),
                        modifier = Modifier.padding(horizontal = 2.dp),
                    )
                }
            }
        }

        Text(L("Model (Balanced mode)"), style = serif(17, FontWeight.SemiBold), color = c.text)
        GoldField(AppSettings.geminiModel, { AppSettings.setModel(it) }, "gemini-flash-latest")

        Text(
            L("Your key is stored encrypted on this device and is only sent to Google to get Rafiq's answers."),
            fontSize = 12.sp,
            color = c.text.copy(alpha = 0.6f),
        )
    }
}
