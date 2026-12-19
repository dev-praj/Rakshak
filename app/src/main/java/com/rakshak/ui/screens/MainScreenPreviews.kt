package com.rakshak.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rakshak.ui.components.RakshakSwitch
import com.rakshak.ui.components.stickerpop.ChunkyButton
import com.rakshak.ui.components.stickerpop.ChunkyButtonStyle
import com.rakshak.ui.components.stickerpop.DiagonalColorHeader
import com.rakshak.ui.components.stickerpop.ScreenHeroArt
import com.rakshak.ui.components.stickerpop.ScreenHeader
import com.rakshak.ui.components.stickerpop.StickerCard
import com.rakshak.ui.components.stickerpop.StickerChip
import com.rakshak.ui.components.stickerpop.StickerTextField
import com.rakshak.ui.theme.MachaTheme
import com.rakshak.ui.theme.RakshakTheme

@Composable
private fun PreviewFrame(content: @Composable () -> Unit) {
    RakshakTheme {
        Column(
            Modifier.fillMaxSize().background(MachaTheme.colors.background).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) { content() }
    }
}

@Composable
private fun HomePreview(monitoring: Boolean) {
    PreviewFrame {
        val c = MachaTheme.colors
        DiagonalColorHeader(200.dp, c.primary, ScreenHeroArt.Home, monitoring) {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 18.dp)) {
                Column(Modifier.weight(1f)) {
                    ScreenHeader("Rakshak", "", Modifier.fillMaxWidth(), c.primaryText, c.primaryText, 42.sp)
                    StickerChip(if (monitoring) "You're covered" else "Protection is off", containerColor = c.highlight, contentColor = c.highlightText)
                }
                RakshakSwitch(monitoring, {})
            }
        }
        StickerCard(Modifier.fillMaxWidth(), accent = if (monitoring) c.success else null) {
            Text(if (monitoring) "MONITORING" else "PROTECTION OFF", color = c.text)
            Text(if (monitoring) "You're covered" else "Turn monitoring on to begin", color = c.text)
            Text("G-FORCE", color = c.muted)
            Text("1.0 g", color = c.text, fontSize = 64.sp)
        }
        ChunkyButton("Test an alert", {}, style = ChunkyButtonStyle.Coral)
        ChunkyButton("Hold 2 seconds for SOS", {}, style = ChunkyButtonStyle.Red)
        ChunkyButton("Delivery status", {}, style = ChunkyButtonStyle.Blue)
    }
}

@Preview(name = "Home off dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable private fun HomeOffDarkPreview() = HomePreview(false)

@Preview(name = "Home on dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable private fun HomeOnDarkPreview() = HomePreview(true)

@Preview(name = "Home off light", uiMode = Configuration.UI_MODE_NIGHT_NO, showBackground = true)
@Composable private fun HomeOffLightPreview() { RakshakTheme(darkTheme = false) { HomePreview(false) } }

@Preview(name = "Home on light", uiMode = Configuration.UI_MODE_NIGHT_NO, showBackground = true)
@Composable private fun HomeOnLightPreview() { RakshakTheme(darkTheme = false) { HomePreview(true) } }

@Composable
private fun PeoplePreview(filled: Int) {
    PreviewFrame {
        val c = MachaTheme.colors
        DiagonalColorHeader(200.dp, c.secondary, ScreenHeroArt.People, filled) {
            ScreenHeader("Emergency contacts", "Choose up to five people, in priority order.", Modifier.fillMaxWidth().padding(start = 20.dp, top = 16.dp), c.secondaryText, c.secondaryText, 36.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ChunkyButton("Pick from contacts", {}, Modifier.weight(1f), ChunkyButtonStyle.Blue)
            ChunkyButton("Type a number", {}, Modifier.weight(1f), ChunkyButtonStyle.Ghost)
        }
        (0 until 5).forEach { index ->
            StickerCard(Modifier.fillMaxWidth(), accent = if (index == 0) c.highlight else c.primary) {
                if (index < filled) {
                    StickerChip("${index + 1}")
                    Text("Name", color = c.text)
                    Text("+91 9876543210", color = c.muted)
                } else {
                    ChunkyButton("Add person ${index + 1}", {}, style = ChunkyButtonStyle.Ghost)
                }
            }
        }
    }
}

@Preview(name = "People empty dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable private fun PeopleEmptyDarkPreview() = PeoplePreview(0)

@Preview(name = "People 3 dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable private fun PeopleThreeDarkPreview() = PeoplePreview(3)

@Preview(name = "People empty light", uiMode = Configuration.UI_MODE_NIGHT_NO, showBackground = true)
@Composable private fun PeopleEmptyLightPreview() { RakshakTheme(darkTheme = false) { PeoplePreview(0) } }

@Preview(name = "People 3 light", uiMode = Configuration.UI_MODE_NIGHT_NO, showBackground = true)
@Composable private fun PeopleThreeLightPreview() { RakshakTheme(darkTheme = false) { PeoplePreview(3) } }

@Composable
private fun MedicalPreview() {
    PreviewFrame {
        val c = MachaTheme.colors
        DiagonalColorHeader(200.dp, c.cream, ScreenHeroArt.MedicalId, "preview") {
            ScreenHeader("Medical ID", "Stored on this phone and included in emergency alerts.", Modifier.fillMaxWidth().padding(start = 20.dp, end = 80.dp, top = 16.dp), c.primaryText, c.primaryText, 44.sp)
        }
        listOf("Name", "Blood group", "Allergies", "Conditions", "Medications", "Home address").forEach {
            StickerTextField("", {}, it, Modifier.fillMaxWidth())
        }
        ChunkyButton("Save medical ID", {}, style = ChunkyButtonStyle.Coral)
    }
}

@Preview(name = "Medical ID dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable private fun MedicalDarkPreview() = MedicalPreview()

@Preview(name = "Medical ID light", uiMode = Configuration.UI_MODE_NIGHT_NO, showBackground = true)
@Composable private fun MedicalLightPreview() { RakshakTheme(darkTheme = false) { MedicalPreview() } }

@Composable
private fun SettingsPreview() {
    PreviewFrame {
        val c = MachaTheme.colors
        DiagonalColorHeader(200.dp, c.success, ScreenHeroArt.Settings, "preview") {
            ScreenHeader("Settings", "", Modifier.fillMaxWidth().padding(start = 20.dp, top = 14.dp), c.successText, c.successText, 42.sp)
        }
        listOf("Sensitivity" to "Medium", "Impact and crash countdown" to "30 seconds", "Location update interval" to "60 seconds", "Emergency number" to "112").forEach { (title, value) ->
            StickerCard(Modifier.fillMaxWidth()) {
                Text(title, color = c.text)
                StickerChip(value, Modifier.padding(top = 8.dp))
            }
        }
        listOf("Free fall detection", "Falls with impact", "Vehicle crash detection", "Test mode").forEachIndexed { i, title ->
            StickerCard(Modifier.fillMaxWidth(), accent = if (i == 0) c.primary else null) {
                Row(Modifier.fillMaxWidth()) { Text(title, Modifier.weight(1f), color = c.text); RakshakSwitch(i == 0, {}) }
            }
        }
        ChunkyButton("Delivery status", {}, style = ChunkyButtonStyle.Blue)
    }
}

@Preview(name = "Settings dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable private fun SettingsDarkPreview() = SettingsPreview()

@Preview(name = "Settings light", uiMode = Configuration.UI_MODE_NIGHT_NO, showBackground = true)
@Composable private fun SettingsLightPreview() { RakshakTheme(darkTheme = false) { SettingsPreview() } }
