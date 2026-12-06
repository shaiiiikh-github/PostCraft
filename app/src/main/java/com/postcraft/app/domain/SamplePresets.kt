package com.postcraft.app.domain

object SamplePresets {
    val defaultGradient = BackgroundSource.Gradient(
        topColorArgb = 0xFF2B2D42.toInt(),
        bottomColorArgb = 0xFF0E0F14.toInt()
    )

    val gradientPresets: List<Pair<String, BackgroundSource.Gradient>> = listOf(
        "Midnight" to defaultGradient,
        "Obsidian" to BackgroundSource.Gradient(0xFF1F1F24.toInt(), 0xFF09090B.toInt()),
        "Dusk" to BackgroundSource.Gradient(0xFF51344D.toInt(), 0xFF1D1A2B.toInt()),
        "Forest" to BackgroundSource.Gradient(0xFF213E3B.toInt(), 0xFF0D1B1E.toInt()),
        "Terracotta" to BackgroundSource.Gradient(0xFF7B3E2E.toInt(), 0xFF2A1410.toInt()),
        "Sand" to BackgroundSource.Gradient(0xFFE6DACE.toInt(), 0xFFC5B19D.toInt())
    )

    val solidPresets: List<Int> = listOf(
        0xFF121216.toInt(),
        0xFF232530.toInt(),
        0xFF3E2723.toInt(),
        0xFF1B3B36.toInt(),
        0xFFF4F1EA.toInt(),
        0xFFEADBC8.toInt()
    )

    val initialRecentColors: List<Int> = listOf(
        0xFFFFFFFF.toInt(),
        0xFF000000.toInt(),
        0xFFE8A87C.toInt(),
        0xFFF6D55C.toInt()
    )

    fun demoState(): EditorState {
        val demoLayer = TextLayer(
            id = "demo_quote_1",
            text = "\"QUIET WORK IN DARKNESS\nSHINES IN DAYLIGHT.\"",
            centerX = 0f,
            centerY = 0f,
            scale = 1f,
            rotationDegrees = 0f,
            fontId = "light",
            colorArgb = 0xFFFFFFFF.toInt(),
            fontSizeRefPx = 56f,
            alignment = TextAlignOption.CENTER,
            uppercase = true,
            letterSpacingEm = 0.14f,
            lineHeightMultiplier = 1.3f,
            opacity = 1f,
            effect = TextEffect.NONE
        )
        return EditorState(
            aspectRatio = AspectRatioPreset.STORY_9_16,
            background = BackgroundSource.Gradient(
                topColorArgb = 0xFF3C445C.toInt(),
                bottomColorArgb = 0xFF161922.toInt()
            ),
            overlay = OverlayConfig(
                mode = OverlayMode.BLACK,
                opacity = 0.75f,
                isGradientFade = false
            ),
            textLayers = listOf(demoLayer),
            selectedLayerId = demoLayer.id,
            showSafeZones = false
        )
    }

    fun gradientStarterState(): EditorState = EditorState(
        aspectRatio = AspectRatioPreset.STORY_9_16,
        background = defaultGradient,
        overlay = OverlayConfig(mode = OverlayMode.BLACK, opacity = 0.35f),
        textLayers = emptyList(),
        selectedLayerId = null
    )
}
