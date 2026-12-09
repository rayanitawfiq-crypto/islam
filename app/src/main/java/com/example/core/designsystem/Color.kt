package com.example.core.designsystem

import androidx.compose.ui.graphics.Color

// Light palette — Pearl-jade alabaster, deep forest emerald & antique brass gold
val EmeraldPrimaryLight = Color(0xFF0B5E4C)
val EmeraldOnPrimaryLight = Color(0xFFFFFFFF)
val EmeraldContainerLight = Color(0xFFD6EFE7)
val EmeraldOnContainerLight = Color(0xFF06342A)

val BrassSecondaryLight = Color(0xFFB48120)
val BrassOnSecondaryLight = Color(0xFFFFFFFF)
val BrassContainerLight = Color(0xFFF9EED4)
val BrassOnContainerLight = Color(0xFF3E2A06)

val AlabasterBackground = Color(0xFFEAF4F0)
val PearlBackgroundBottom = Color(0xFFF8FBF9)
val PureCardLight = Color(0xE8FFFFFF)
val SoftSurfaceVariantLight = Color(0xFFE1ECE7)
val InkPrimaryLight = Color(0xFF10201C)
val InkSecondaryLight = Color(0xFF4F635D)
val HairlineLight = Color(0xFFCDE0D8)

// Dark palette — Nocturnal emerald-teal obsidian, warm antique gold & luminous mint
val SagePrimaryDark = Color(0xFF34D399)
val SageOnPrimaryDark = Color(0xFF042B22)
val SageContainerDark = Color(0xFF113931)
val SageOnContainerDark = Color(0xFFD1FAE5)

val GoldSecondaryDark = Color(0xFFF2C14E)
val GoldOnSecondaryDark = Color(0xFF281D04)
val GoldContainerDark = Color(0xFF3A3015)
val GoldOnContainerDark = Color(0xFFFDE6A8)

val ObsidianBackground = Color(0xFF061714)
val NocturnalBgMid = Color(0xFF0B2520)
val NocturnalBgBottom = Color(0xFF05110F)
val ElevatedCardDark = Color(0xB8112A25)
val SoftSurfaceVariantDark = Color(0xCC16362F)
val InkPrimaryDark = Color(0xFFF4F8F6)
val InkSecondaryDark = Color(0xFF9FB5AE)
val HairlineDark = Color(0x26FFFFFF)
val NocturnalNavBarDark = Color(0xEE071A16)

// Smart Book Mushaf palettes
data class MushafBookPalette(
    val backdropTop: Color,
    val backdropBottom: Color,
    val pageSurface: Color,
    val pageInk: Color,
    val secondaryInk: Color,
    val goldAccent: Color,
    val ornamentBorder: Color,
    val activeHighlight: Color,
    val savedHighlight: Color,
    val dockSurface: Color,
    val dockOnSurface: Color
)

val MushafEmeraldPalette = MushafBookPalette(
    backdropTop = Color(0xFF051612),
    backdropBottom = Color(0xFF0B2922),
    pageSurface = Color(0xFF0A211B),
    pageInk = Color(0xFFF5EFE0),
    secondaryInk = Color(0xFFA2C4B7),
    goldAccent = Color(0xFFE8C468),
    ornamentBorder = Color(0xFFD4AC54),
    activeHighlight = Color(0xFF194B3E),
    savedHighlight = Color(0xFF2B381B),
    dockSurface = Color(0xEE0D2C24),
    dockOnSurface = Color(0xFFF5EFE0)
)

val MushafParchmentPalette = MushafBookPalette(
    backdropTop = Color(0xFFEBE0C8),
    backdropBottom = Color(0xFFF7F0DE),
    pageSurface = Color(0xFFFDF8EC),
    pageInk = Color(0xFF1E1810),
    secondaryInk = Color(0xFF6B5B45),
    goldAccent = Color(0xFFB48120),
    ornamentBorder = Color(0xFF0B5E4C),
    activeHighlight = Color(0xFFD7EFE5),
    savedHighlight = Color(0xFFF9E9C2),
    dockSurface = Color(0xF5F7F1E2),
    dockOnSurface = Color(0xFF1A2822)
)

val MushafSepiaPalette = MushafBookPalette(
    backdropTop = Color(0xFFDFCEAE),
    backdropBottom = Color(0xFFECDEC3),
    pageSurface = Color(0xFFF3E6CD),
    pageInk = Color(0xFF2D1F11),
    secondaryInk = Color(0xFF725B40),
    goldAccent = Color(0xFF9E6A1C),
    ornamentBorder = Color(0xFF9E6A1C),
    activeHighlight = Color(0xFFE4CFA6),
    savedHighlight = Color(0xFFEAD49A),
    dockSurface = Color(0xF5EDE0C6),
    dockOnSurface = Color(0xFF2D1F11)
)

val MushafNightPalette = MushafBookPalette(
    backdropTop = Color(0xFF070C12),
    backdropBottom = Color(0xFF101923),
    pageSurface = Color(0xFF0D151D),
    pageInk = Color(0xFFE7EDF2),
    secondaryInk = Color(0xFF93A6B8),
    goldAccent = Color(0xFF68D6B9),
    ornamentBorder = Color(0xFF47B398),
    activeHighlight = Color(0xFF16323F),
    savedHighlight = Color(0xFF233022),
    dockSurface = Color(0xEE101C26),
    dockOnSurface = Color(0xFFE7EDF2)
)
