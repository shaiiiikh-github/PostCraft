package com.postcraft.app.domain

import androidx.annotation.FontRes
import com.postcraft.app.R

data class FontSpec(
    val id: String,
    val stripLabel: String,
    val familyDisplayName: String,
    @FontRes val resId: Int,
    val targetWeight: Int = 400,
    val isItalic: Boolean = false,
    val defaultUppercase: Boolean = false,
    val defaultLetterSpacingEm: Float = 0.02f,
    val recommendsNeonGlow: Boolean = false,
    val licenseName: String = "SIL Open Font License 1.1"
)

/**
 * Single data-driven registry for all bundled OFL fonts.
 * Adding a new font requires dropping a .ttf into res/font/ and adding one entry below.
 */
object FontCatalog {
    const val DEFAULT_FONT_ID = "light"

    val entries: List<FontSpec> = listOf(
        FontSpec("classic", "Classic", "Inter Bold", R.font.inter_bold, targetWeight = 700),
        FontSpec("modern", "Modern", "Poppins SemiBold", R.font.poppins_semibold, targetWeight = 600),
        FontSpec(
            id = "light",
            stripLabel = "Light",
            familyDisplayName = "Josefin Sans Light",
            resId = R.font.josefin_sans_light,
            targetWeight = 300,
            defaultUppercase = true,
            defaultLetterSpacingEm = 0.14f
        ),
        FontSpec(
            id = "strong",
            stripLabel = "Strong",
            familyDisplayName = "Bebas Neue",
            resId = R.font.bebas_neue_regular,
            targetWeight = 400,
            defaultUppercase = true,
            defaultLetterSpacingEm = 0.05f
        ),
        FontSpec(
            id = "squeeze",
            stripLabel = "Squeeze",
            familyDisplayName = "Oswald Bold",
            resId = R.font.oswald_bold,
            targetWeight = 700,
            defaultUppercase = true
        ),
        FontSpec("decor", "Decor", "Pacifico", R.font.pacifico_regular, targetWeight = 400),
        FontSpec("typewriter", "Typewriter", "Courier Prime", R.font.courier_prime_regular, targetWeight = 400),
        FontSpec(
            id = "neon",
            stripLabel = "Neon",
            familyDisplayName = "Tilt Neon",
            resId = R.font.tilt_neon_regular,
            targetWeight = 400,
            recommendsNeonGlow = true
        ),
        FontSpec(
            id = "editorial",
            stripLabel = "Editorial",
            familyDisplayName = "Playfair Display Italic",
            resId = R.font.playfair_display_italic,
            targetWeight = 400,
            isItalic = true
        ),
        FontSpec("handwritten", "Handwritten", "Caveat Bold", R.font.caveat_bold, targetWeight = 700),
        FontSpec("marker", "Marker", "Gochi Hand", R.font.gochi_hand_regular, targetWeight = 400, defaultLetterSpacingEm = 0.03f),
        FontSpec("indie", "Indie", "Gloria Hallelujah", R.font.gloria_hallelujah_regular, targetWeight = 400, defaultLetterSpacingEm = 0.03f),
        FontSpec("casual", "Casual", "Indie Flower", R.font.indie_flower_regular, targetWeight = 400, defaultLetterSpacingEm = 0.03f),
        FontSpec("dot", "Dot", "Doto Bold", R.font.doto_bold, targetWeight = 700, defaultLetterSpacingEm = 0.04f),
        FontSpec("pixel_dot", "Pixel Dot", "DotGothic16", R.font.dotgothic16_regular, targetWeight = 400)
    )

    private val byId = entries.associateBy { it.id }

    fun findById(id: String): FontSpec = byId[id] ?: byId.getValue(DEFAULT_FONT_ID)
}
