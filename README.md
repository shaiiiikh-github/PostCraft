# PostCraft

An offline-first native Android app (Kotlin, Jetpack Compose, Material 3) for turning photos or backdrops into Instagram-ready posts, stories, and reels with transparent overlays, multi-layer styled text, bundled OFL Google Fonts, color tools, and pixel-accurate WYSIWYG export.

## Key Features
- **Photo & Backdrops**: Android Photo Picker (`PickVisualMedia`, no storage permission required), direct **Share / Open With** into PostCraft from other apps (`ACTION_SEND`, `ACTION_SEND_MULTIPLE`, `ACTION_VIEW`, `ACTION_EDIT`), optional camera capture, center-crop pinch-to-zoom and drag-to-pan framing, plus built-in gradient and solid backdrops.
- **Overlays**: None / Black / White / Custom Color overlay modes, live `0–100%` opacity slider (defaults to Black 75%), and optional top-to-bottom gradient fade.
- **Multi-Layer Text**: Add, duplicate, reorder, and delete multiple text layers; drag, pinch-scale, and two-finger rotate with Instagram-style snap grid & haptic ticks; double-tap to edit inline; per-layer alignment, uppercase toggle, size, letter spacing, line height, opacity, and effects (Shadow, Outline, Highlight Pill, Neon Glow).
- **Instagram-Style Font Strip**: Horizontal scrollable font picker previewing each style in its own bundled OFL typeface (`FontCatalog.kt`).
- **Color Tools**: Quick swatches, recent colors, custom HSV + Hex color picker, and live canvas eyedropper sampler.
- **Aspect Ratios & Safe Zones**: Instant switching between `9:16` (`1080×1920`), `4:5` (`1080×1350`), `1:1` (`1080×1080`), `3:4` (`1080×1440`), and `1.91:1` (`1080×566`) with non-exported Story/Reel safe-zone guides.
- **WYSIWYG Export & Share**: Shared `PostCraftRenderer` drives both live preview and full-resolution export (`JPEG`/`PNG`), saving to `Pictures/PostCraft` via `MediaStore` or sharing via `FileProvider`.

## Architecture
- `core/`: Shared pure-Kotlin domain models (`EditorState`, `EditorReducer`, `AspectRatioPreset`, `RatioRefitMath`, `SharedFontCatalog`, `SamplePresets`), JSON serializer (`EditorStateSerializer`), `ColorUtils`, `AlignmentSnapHelper`, and `PhotoCropMath`.
- `app/`: Android app (`com.postcraft.app`) — Material 3 Dark/Light UI, Photo Picker / Camera / Share Target, `PostCraftRenderer` (`android.graphics.Canvas`), `MediaStore` export, and `FileProvider` sharing.
- `desktop/`: Windows Desktop studio (`com.postcraft.desktop`) — Compose Multiplatform + Skia (`DesktopPostCraftRenderer`), drag-and-drop & Windows file picker, mouse zoom/pan/snap, and full-res export to `Pictures/PostCraft`.

## Requirements
- Android Studio Ladybug+ / JDK 17
- Android SDK `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`

## Build, Test & Run

### Android
```bash
# Run Android JVM unit tests
./gradlew :app:testDebugUnitTest

# Run Android Lint
./gradlew :app:lintDebug

# Build debug / release APKs
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease

# Install on a connected phone or emulator
./gradlew :app:installDebug
```

### Windows Desktop
```powershell
# Run PostCraft Studio directly on Windows
.\gradlew.bat :desktop:run

# Run Desktop renderer & export tests
.\gradlew.bat :desktop:test

# Build standalone portable PostCraft.exe bundle
.\gradlew.bat :desktop:createDistributable -x downloadWix
# Output: desktop\build\compose\binaries\main\app\PostCraft\PostCraft.exe
```

## Bundled Fonts & Licenses
All bundled fonts live in `app/src/main/res/font/` and are licensed under the **SIL Open Font License 1.1 (OFL-1.1)** from [Google Fonts](https://github.com/google/fonts):

| Strip Label | Font Family & Style | Resource File | License |
|---|---|---|---|
| Classic | Inter (Bold, wght 700) | `inter_bold.ttf` | SIL Open Font License 1.1 |
| Modern | Poppins (SemiBold, wght 600) | `poppins_semibold.ttf` | SIL Open Font License 1.1 |
| Light | Josefin Sans (Light, wght 300) | `josefin_sans_light.ttf` | SIL Open Font License 1.1 |
| Strong | Bebas Neue (Regular) | `bebas_neue_regular.ttf` | SIL Open Font License 1.1 |
| Squeeze | Oswald (Bold, wght 700) | `oswald_bold.ttf` | SIL Open Font License 1.1 |
| Decor | Pacifico (Regular) | `pacifico_regular.ttf` | SIL Open Font License 1.1 |
| Typewriter | Courier Prime (Regular) | `courier_prime_regular.ttf` | SIL Open Font License 1.1 |
| Neon | Tilt Neon (Regular) | `tilt_neon_regular.ttf` | SIL Open Font License 1.1 |
| Editorial | Playfair Display (Italic) | `playfair_display_italic.ttf` | SIL Open Font License 1.1 |
| Handwritten | Caveat (Bold, wght 700) | `caveat_bold.ttf` | SIL Open Font License 1.1 |
| Marker | Gochi Hand (Regular) | `gochi_hand_regular.ttf` | SIL Open Font License 1.1 |
| Indie | Gloria Hallelujah (Regular) | `gloria_hallelujah_regular.ttf` | SIL Open Font License 1.1 |
| Casual | Indie Flower (Regular) | `indie_flower_regular.ttf` | SIL Open Font License 1.1 |
| Dot | Doto (Bold, wght 700) | `doto_bold.ttf` | SIL Open Font License 1.1 |
| Pixel Dot | DotGothic16 (Regular) | `dotgothic16_regular.ttf` | SIL Open Font License 1.1 |
| Sketch | Give You Glory (Regular) | `give_you_glory_regular.ttf` | SIL Open Font License 1.1 |
| Tall Hand | Amatic SC (Bold, wght 700) | `amatic_sc_bold.ttf` | SIL Open Font License 1.1 |
| Dry Brush | East Sea Dokdo (Regular) | `east_sea_dokdo_regular.ttf` | SIL Open Font License 1.1 |
| Street Brush | Sedgwick Ave Display (Regular) | `sedgwick_ave_display_regular.ttf` | SIL Open Font License 1.1 |
