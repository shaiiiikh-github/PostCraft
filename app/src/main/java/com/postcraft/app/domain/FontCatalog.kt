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
 * Android resource mapping backed by [SharedFontCatalog].
 */
object FontCatalog {
    const val DEFAULT_FONT_ID = SharedFontCatalog.DEFAULT_FONT_ID

    private val resIdByFontId: Map<String, Int> = mapOf(
        "classic" to R.font.inter_bold,
        "modern" to R.font.poppins_semibold,
        "light" to R.font.josefin_sans_light,
        "strong" to R.font.bebas_neue_regular,
        "squeeze" to R.font.oswald_bold,
        "decor" to R.font.pacifico_regular,
        "typewriter" to R.font.courier_prime_regular,
        "neon" to R.font.tilt_neon_regular,
        "editorial" to R.font.playfair_display_italic,
        "handwritten" to R.font.caveat_bold,
        "marker" to R.font.gochi_hand_regular,
        "indie" to R.font.gloria_hallelujah_regular,
        "casual" to R.font.indie_flower_regular,
        "dot" to R.font.doto_bold,
        "pixel_dot" to R.font.dotgothic16_regular,
        "sketch" to R.font.give_you_glory_regular,
        "tall_hand" to R.font.amatic_sc_bold,
        "dry_brush" to R.font.east_sea_dokdo_regular,
        "street_brush" to R.font.sedgwick_ave_display_regular
    )

    val entries: List<FontSpec> = SharedFontCatalog.entries.map { shared ->
        FontSpec(
            id = shared.id,
            stripLabel = shared.stripLabel,
            familyDisplayName = shared.familyDisplayName,
            resId = resIdByFontId.getValue(shared.id),
            targetWeight = shared.targetWeight,
            isItalic = shared.isItalic,
            defaultUppercase = shared.defaultUppercase,
            defaultLetterSpacingEm = shared.defaultLetterSpacingEm,
            recommendsNeonGlow = shared.recommendsNeonGlow,
            licenseName = shared.licenseName
        )
    }

    private val byId = entries.associateBy { it.id }

    fun findById(id: String): FontSpec = byId[id] ?: byId.getValue(DEFAULT_FONT_ID)
}
