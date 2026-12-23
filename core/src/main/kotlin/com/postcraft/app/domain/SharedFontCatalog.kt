package com.postcraft.app.domain

data class SharedFontSpec(
    val id: String,
    val stripLabel: String,
    val familyDisplayName: String,
    val ttfFileName: String,
    val targetWeight: Int = 400,
    val isItalic: Boolean = false,
    val defaultUppercase: Boolean = false,
    val defaultLetterSpacingEm: Float = 0.02f,
    val recommendsNeonGlow: Boolean = false,
    val licenseName: String = "SIL Open Font License 1.1"
)

/**
 * Single cross-platform registry for all bundled OFL fonts shared by Android and Desktop.
 */
object SharedFontCatalog {
    const val DEFAULT_FONT_ID = "light"

    val entries: List<SharedFontSpec> = listOf(
        SharedFontSpec("classic", "Classic", "Inter Bold", "inter_bold.ttf", targetWeight = 700),
        SharedFontSpec("modern", "Modern", "Poppins SemiBold", "poppins_semibold.ttf", targetWeight = 600),
        SharedFontSpec(
            id = "light",
            stripLabel = "Light",
            familyDisplayName = "Josefin Sans Light",
            ttfFileName = "josefin_sans_light.ttf",
            targetWeight = 300,
            defaultUppercase = true,
            defaultLetterSpacingEm = 0.14f
        ),
        SharedFontSpec(
            id = "strong",
            stripLabel = "Strong",
            familyDisplayName = "Bebas Neue",
            ttfFileName = "bebas_neue_regular.ttf",
            targetWeight = 400,
            defaultUppercase = true,
            defaultLetterSpacingEm = 0.05f
        ),
        SharedFontSpec(
            id = "squeeze",
            stripLabel = "Squeeze",
            familyDisplayName = "Oswald Bold",
            ttfFileName = "oswald_bold.ttf",
            targetWeight = 700,
            defaultUppercase = true
        ),
        SharedFontSpec("decor", "Decor", "Pacifico", "pacifico_regular.ttf", targetWeight = 400),
        SharedFontSpec("typewriter", "Typewriter", "Courier Prime", "courier_prime_regular.ttf", targetWeight = 400),
        SharedFontSpec(
            id = "neon",
            stripLabel = "Neon",
            familyDisplayName = "Tilt Neon",
            ttfFileName = "tilt_neon_regular.ttf",
            targetWeight = 400,
            recommendsNeonGlow = true
        ),
        SharedFontSpec(
            id = "editorial",
            stripLabel = "Editorial",
            familyDisplayName = "Playfair Display Italic",
            ttfFileName = "playfair_display_italic.ttf",
            targetWeight = 400,
            isItalic = true
        ),
        SharedFontSpec("handwritten", "Handwritten", "Caveat Bold", "caveat_bold.ttf", targetWeight = 700),
        SharedFontSpec(
            id = "marker",
            stripLabel = "Marker",
            familyDisplayName = "Gochi Hand",
            ttfFileName = "gochi_hand_regular.ttf",
            targetWeight = 400,
            defaultLetterSpacingEm = 0.03f
        ),
        SharedFontSpec(
            id = "indie",
            stripLabel = "Indie",
            familyDisplayName = "Gloria Hallelujah",
            ttfFileName = "gloria_hallelujah_regular.ttf",
            targetWeight = 400,
            defaultLetterSpacingEm = 0.03f
        ),
        SharedFontSpec(
            id = "casual",
            stripLabel = "Casual",
            familyDisplayName = "Indie Flower",
            ttfFileName = "indie_flower_regular.ttf",
            targetWeight = 400,
            defaultLetterSpacingEm = 0.03f
        ),
        SharedFontSpec(
            id = "dot",
            stripLabel = "Dot",
            familyDisplayName = "Doto Bold",
            ttfFileName = "doto_bold.ttf",
            targetWeight = 700,
            defaultLetterSpacingEm = 0.04f
        ),
        SharedFontSpec(
            id = "pixel_dot",
            stripLabel = "Pixel Dot",
            familyDisplayName = "DotGothic16",
            ttfFileName = "dotgothic16_regular.ttf",
            targetWeight = 400
        ),
        SharedFontSpec(
            id = "sketch",
            stripLabel = "Sketch",
            familyDisplayName = "Give You Glory",
            ttfFileName = "give_you_glory_regular.ttf",
            targetWeight = 400,
            defaultUppercase = true,
            defaultLetterSpacingEm = 0.08f
        ),
        SharedFontSpec(
            id = "tall_hand",
            stripLabel = "Tall Hand",
            familyDisplayName = "Amatic SC Bold",
            ttfFileName = "amatic_sc_bold.ttf",
            targetWeight = 700,
            defaultUppercase = true,
            defaultLetterSpacingEm = 0.06f
        ),
        SharedFontSpec(
            id = "dry_brush",
            stripLabel = "Dry Brush",
            familyDisplayName = "East Sea Dokdo",
            ttfFileName = "east_sea_dokdo_regular.ttf",
            targetWeight = 400,
            defaultUppercase = true,
            defaultLetterSpacingEm = 0.04f
        ),
        SharedFontSpec(
            id = "street_brush",
            stripLabel = "Street Brush",
            familyDisplayName = "Sedgwick Ave Display",
            ttfFileName = "sedgwick_ave_display_regular.ttf",
            targetWeight = 400,
            defaultUppercase = true,
            defaultLetterSpacingEm = 0.04f
        )
    )

    private val byId = entries.associateBy { it.id }

    fun findById(id: String): SharedFontSpec = byId[id] ?: byId.getValue(DEFAULT_FONT_ID)
}
