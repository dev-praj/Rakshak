package com.rakshak.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val Ultraviolet = Color(0xFF7B2FF7)
val HotMagenta = Color(0xFFFF2E93)
val ElectricLime = Color(0xFFC6FF3D)
val IceCyan = Color(0xFF22E4F0)
val MidnightPlum = Color(0xFF1A0624)
val AlertRed = Color(0xFFE5002B)
val LightBackground = Color(0xFFFAF5FF)
val CardDark = Color(0xFF2A1038)
val CardLight = Color(0xFFFFFFFF)
val OnUltraviolet = Color(0xFFFFFFFF)
val OnHotMagenta = Color(0xFF1A0624)
val OnElectricLime = Color(0xFF1A2600)
val OnIceCyan = Color(0xFF002A2E)
val OnAlertRed = Color(0xFFFFFFFF)
val MutedLight = Color(0xFF5C4669)
val MutedDark = Color(0xFFDCCFE5)
val OutlineLight = Color(0xFF9D8DAA)
val OutlineDark = Color(0xFF684C73)
val BlobOff = OutlineLight

val Grape = Ultraviolet
val Matcha = ElectricLime
val Butter = IceCyan
val MintMilk = LightBackground
val Blackberry = MidnightPlum
val Cherry = AlertRed
val OnGrape = OnUltraviolet
val OnMatcha = OnElectricLime
val OnButter = OnIceCyan
val OnCherry = OnAlertRed
val PanelLight = CardLight
val PanelDark = CardDark

@Immutable
data class RakshakColors(
    val grape: Color,
    val matcha: Color,
    val butter: Color,
    val hotMagenta: Color,
    val onHotMagenta: Color,
    val electricLime: Color,
    val onElectricLime: Color,
    val iceCyan: Color,
    val onIceCyan: Color,
    val mintMilk: Color,
    val blackberry: Color,
    val cherry: Color,
    val onGrape: Color,
    val onMatcha: Color,
    val onButter: Color,
    val onCherry: Color,
    val background: Color,
    val onBackground: Color,
    val panel: Color,
    val muted: Color,
    val blobOff: Color,
    val outline: Color,
)

val LightRakshakColors = RakshakColors(
    grape = Grape,
    matcha = Matcha,
    butter = Butter,
    hotMagenta = HotMagenta,
    onHotMagenta = OnHotMagenta,
    electricLime = ElectricLime,
    onElectricLime = OnElectricLime,
    iceCyan = IceCyan,
    onIceCyan = OnIceCyan,
    mintMilk = MintMilk,
    blackberry = Blackberry,
    cherry = Cherry,
    onGrape = OnGrape,
    onMatcha = OnMatcha,
    onButter = OnButter,
    onCherry = OnCherry,
    background = MintMilk,
    onBackground = Blackberry,
    panel = PanelLight,
    muted = MutedLight,
    blobOff = BlobOff,
    outline = OutlineLight,
)

val DarkRakshakColors = RakshakColors(
    grape = Grape,
    matcha = Matcha,
    butter = Butter,
    hotMagenta = HotMagenta,
    onHotMagenta = OnHotMagenta,
    electricLime = ElectricLime,
    onElectricLime = OnElectricLime,
    iceCyan = IceCyan,
    onIceCyan = OnIceCyan,
    mintMilk = MintMilk,
    blackberry = Blackberry,
    cherry = Cherry,
    onGrape = OnGrape,
    onMatcha = OnMatcha,
    onButter = OnButter,
    onCherry = OnCherry,
    background = Blackberry,
    onBackground = MintMilk,
    panel = PanelDark,
    muted = MutedDark,
    blobOff = OutlineDark,
    outline = OutlineDark,
)

val LocalRakshakColors = staticCompositionLocalOf { LightRakshakColors }

val White = Color(0xFFFFFFFF)
