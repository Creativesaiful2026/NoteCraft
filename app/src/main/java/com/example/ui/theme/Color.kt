package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Editorial Atelier Palette — Light Mode
val EmeraldInk = Color(0xFF14553D)
val OnEmeraldInk = Color(0xFFFFFFFF)
val SoftSageContainer = Color(0xFFD7EDE2)
val OnSoftSageContainer = Color(0xFF0B2F21)

val WarmSlate = Color(0xFF4B6358)
val OnWarmSlate = Color(0xFFFFFFFF)
val WarmSlateContainer = Color(0xFFDCE7E0)
val OnWarmSlateContainer = Color(0xFF172720)

val AmberOchre = Color(0xFFB56A1E)
val OnAmberOchre = Color(0xFFFFFFFF)
val AmberWash = Color(0xFFFCE8D2)
val OnAmberWash = Color(0xFF391D00)

val IvoryBackground = Color(0xFFFAF8F3)
val OnIvory = Color(0xFF181C1A)
val PaperSurface = Color(0xFFFFFFFF)
val PaperSurfaceVariant = Color(0xFFF1EDE4)
val OnPaperSurfaceVariant = Color(0xFF4B534F)
val HairlineOutline = Color(0xFFD9D4C8)
val HairlineOutlineVariant = Color(0xFFEAE5DA)

val CrimsonInk = Color(0xFFBA1A1A)
val OnCrimsonInk = Color(0xFFFFFFFF)
val CrimsonContainer = Color(0xFFFFDAD6)
val OnCrimsonContainer = Color(0xFF410002)

// Editorial Atelier Palette — Dark Mode
val MintSage = Color(0xFF83D7B4)
val OnMintSage = Color(0xFF003826)
val DeepEmeraldContainer = Color(0xFF124632)
val OnDeepEmeraldContainer = Color(0xFFA7F3D1)

val DarkSlate = Color(0xFFB5CBC0)
val OnDarkSlate = Color(0xFF20342C)
val DarkSlateContainer = Color(0xFF364B42)
val OnDarkSlateContainer = Color(0xFFD1E7DC)

val WarmGold = Color(0xFFF3B778)
val OnWarmGold = Color(0xFF4A2800)
val DeepAmberContainer = Color(0xFF693B05)
val OnDeepAmberContainer = Color(0xFFFFDCBA)

val ObsidianBackground = Color(0xFF111513)
val OnObsidian = Color(0xFFE3E7E3)
val CharcoalSurface = Color(0xFF181D1A)
val CharcoalSurfaceVariant = Color(0xFF232926)
val OnCharcoalSurfaceVariant = Color(0xFFBDC6C0)
val DarkOutline = Color(0xFF3D4742)
val DarkOutlineVariant = Color(0xFF2A322E)

// Note Card Accent Tints (Adaptive Light / Dark)
enum class NoteColorPalette(
    val key: String,
    val label: String,
    val lightContainer: Color,
    val darkContainer: Color,
    val swatchColor: Color,
) {
    PAPER(
        key = "PAPER",
        label = "Paper",
        lightContainer = Color(0xFFFFFFFF),
        darkContainer = Color(0xFF1B201D),
        swatchColor = Color(0xFFF4F1EA),
    ),
    SAGE(
        key = "SAGE",
        label = "Sage",
        lightContainer = Color(0xFFE6F3EC),
        darkContainer = Color(0xFF192B23),
        swatchColor = Color(0xFFB8DFC9),
    ),
    AMBER(
        key = "AMBER",
        label = "Amber",
        lightContainer = Color(0xFFFCF0DF),
        darkContainer = Color(0xFF2C2318),
        swatchColor = Color(0xFFF2CFA0),
    ),
    SKY(
        key = "SKY",
        label = "Sky",
        lightContainer = Color(0xFFE7F0FA),
        darkContainer = Color(0xFF1A2530),
        swatchColor = Color(0xFFB7D3EE),
    ),
    ROSE(
        key = "ROSE",
        label = "Rose",
        lightContainer = Color(0xFFFBEAE9),
        darkContainer = Color(0xFF2E1E1E),
        swatchColor = Color(0xFFF0BEBC),
    ),
    LAVENDER(
        key = "LAVENDER",
        label = "Lavender",
        lightContainer = Color(0xFFF0ECF9),
        darkContainer = Color(0xFF241F30),
        swatchColor = Color(0xFFD2C7EC),
    );

    fun containerColor(isDark: Boolean): Color = if (isDark) darkContainer else lightContainer

    companion object {
        fun fromKey(key: String?): NoteColorPalette =
            entries.firstOrNull { it.key == key } ?: PAPER
    }
}
