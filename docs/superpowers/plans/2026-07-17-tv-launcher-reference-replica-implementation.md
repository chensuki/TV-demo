# Android TV Launcher 1280×720 Reference Replica Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Reproduce `images/原型.png` as a native, interactive Android TV home screen with exact 1280×720 logical geometry, live status text, supplied function icons, short full-card reflections, and Settings initially focused.

**Architecture:** Add a one-child `ReferenceScaleLayout` that measures a native 1280×720 canvas and uniformly scales it to the display. Keep the existing nine `ReflectiveCardView` instances and all-apps flow, but make each card consume explicit reference metrics instead of generic dp/weight rules. Replace the currently uncompilable “realistic water” renderer with the reference’s 46px compressed full-card mirror and weak distortion.

**Tech Stack:** Kotlin, Android Views/XML, custom `ViewGroup`, custom `Canvas` drawing, JUnit 4, AndroidX instrumentation tests, Pillow for deterministic resource trimming and screenshot comparison, Gradle/AGP.

---

## File map

### New production files

- `app/src/main/java/com/example/tvlauncherdemo/home/ReferenceLayoutSpec.kt` — Android-independent 1280×720 bounds, viewport math, and per-card visual metrics.
- `app/src/main/java/com/example/tvlauncherdemo/home/ReferenceScaleLayout.kt` — measures one 1280×720 native child and uniformly scales/centers it.
- `app/src/main/res/drawable/bg_function_card.xml` — exact two-band blue function-card background.
- `app/src/main/res/drawable-nodpi/function_keystone.png`
- `app/src/main/res/drawable-nodpi/function_miracast.png`
- `app/src/main/res/drawable-nodpi/function_signal_source.png`
- `app/src/main/res/drawable-nodpi/function_my_apps.png`
- `app/src/main/res/drawable-nodpi/function_settings.png`

### Modified production files

- `app/src/main/java/com/example/tvlauncherdemo/home/WaterReflectionGeometry.kt`
- `app/src/main/java/com/example/tvlauncherdemo/home/WaterReflectionView.kt`
- `app/src/main/java/com/example/tvlauncherdemo/home/ReflectiveCardView.kt`
- `app/src/main/java/com/example/tvlauncherdemo/MainActivity.kt`
- `app/src/main/java/com/example/tvlauncherdemo/status/StatusDateTimeFormatter.kt`
- `app/src/main/res/layout/activity_main.xml`
- `app/src/main/res/layout/view_reflective_card.xml`
- `app/src/main/res/layout/view_launcher_status.xml`
- `app/src/main/res/values/colors.xml`
- `app/src/main/res/values/dimens.xml`
- `app/src/main/res/values/strings.xml`
- `app/src/main/res/drawable/bg_launcher.xml`
- `app/src/main/res/drawable/ic_brand_netflix.xml`
- `app/src/main/res/drawable/ic_brand_youtube.xml`
- `app/src/main/res/drawable/ic_brand_play_store.xml`
- `app/src/main/res/drawable/ic_brand_chrome.xml`
- `app/src/main/res/drawable/ic_status_usb.xml`
- `app/src/main/res/drawable/ic_status_wifi.xml`

### Tests

- `app/src/test/java/com/example/tvlauncherdemo/home/ReferenceLayoutSpecTest.kt`
- `app/src/test/java/com/example/tvlauncherdemo/home/WaterReflectionGeometryTest.kt`
- `app/src/test/java/com/example/tvlauncherdemo/status/StatusDateTimeFormatterTest.kt`
- `app/src/androidTest/java/com/example/tvlauncherdemo/home/HomeReferenceLayoutTest.kt`
- `app/src/androidTest/java/com/example/tvlauncherdemo/home/HomeReflectionLayoutTest.kt`
- `app/src/androidTest/java/com/example/tvlauncherdemo/home/HomeCardActivationTest.kt`

### Verification tooling and artifacts

- `tools/visual_compare.py` — normalizes screenshots to 1280×720 and writes 50% and edge overlays.
- `artifacts/visual-verification/round-1-runtime.png`
- `artifacts/visual-verification/round-1-overlay.png`
- `artifacts/visual-verification/round-1-edges.png`
- `artifacts/visual-verification/round-2-runtime.png`
- `artifacts/visual-verification/round-2-overlay.png`
- `artifacts/visual-verification/round-2-edges.png`
- `artifacts/visual-verification/measurements.md`

## Fixed execution assumptions

- Work directly on the current `main` checkout; do not create a worktree.
- Preserve the installed-app list and all-card activation behavior.
- Use `E:\DEV\android_studio\jbr` only through Gradle’s process-level `-Dorg.gradle.java.home` argument; do not change user or system environment variables.
- Use the project-root `drawable-nodpi/` images as source material. Crop only transparent padding; do not redraw or substitute them.
- Use `images/原型.png` as the only visual authority.
- The current baseline compile failure is expected:

```text
WaterReflectionView.kt: unresolved PixelXorXfermode
WaterReflectionView.kt:252 Int/Float mismatch
WaterReflectionView.kt:341 invalid max overload
```

## Task 1: Replace the broken reflection algorithm with the reference geometry

**Files:**
- Modify: `app/src/test/java/com/example/tvlauncherdemo/home/WaterReflectionGeometryTest.kt`
- Modify: `app/src/main/java/com/example/tvlauncherdemo/home/WaterReflectionGeometry.kt`
- Modify: `app/src/main/java/com/example/tvlauncherdemo/home/WaterReflectionView.kt`

- [ ] **Step 1: Replace the geometry tests with the short-reflection contract**

Keep the existing `ReflectionStrip` data class and replace tests that require noise, depth growth, 3px strips, and perspective title preservation with:

```kotlin
@Test
fun `reference strips cover 46 pixels without gaps and stay one or two pixels high`() {
    val strips = WaterReflectionGeometry.createReferenceStrips(46)

    assertEquals(0, strips.first().top)
    assertEquals(46, strips.last().bottom)
    assertTrue(strips.zipWithNext().all { (a, b) -> a.bottom == b.top })
    assertTrue(strips.all { it.bottom - it.top in 1..2 })
}

@Test
fun `full source compression maps the complete mirrored card`() {
    assertEquals(0f, WaterReflectionGeometry.sourceY(0f, 46f, 301f), 0.001f)
    assertEquals(150.5f, WaterReflectionGeometry.sourceY(23f, 46f, 301f), 0.001f)
    assertEquals(301f, WaterReflectionGeometry.sourceY(46f, 46f, 301f), 0.001f)
}

@Test
fun `reference wave remains weak and phase dependent`() {
    val offsets = (0..46).map { y ->
        WaterReflectionGeometry.horizontalOffset(y.toFloat(), phase = 1.1f)
    }

    assertTrue(offsets.all { kotlin.math.abs(it) <= 1.2f })
    assertNotEquals(
        WaterReflectionGeometry.horizontalOffset(20f, 0f),
        WaterReflectionGeometry.horizontalOffset(20f, 1f),
    )
}
```

- [ ] **Step 2: Run the focused test and record the expected baseline compile failure**

Run:

```powershell
.\gradlew.bat "-Dorg.gradle.java.home=E:\DEV\android_studio\jbr" --no-configuration-cache :app:testDebugUnitTest --tests "*WaterReflectionGeometryTest"
```

Expected: build fails in `WaterReflectionView.kt` before tests execute, confirming the pre-existing renderer blocks the project.

- [ ] **Step 3: Simplify `WaterReflectionGeometry` to only the required operations**

The production object must expose exactly these operations:

```kotlin
data class ReflectionStrip(
    val top: Int,
    val bottom: Int,
)

object WaterReflectionGeometry {
    fun createReferenceStrips(reflectionHeight: Int): List<ReflectionStrip> {
        require(reflectionHeight > 0)
        return buildList {
            var top = 0
            while (top < reflectionHeight) {
                val stripHeight = if (top < reflectionHeight * 0.55f) 1 else 2
                val bottom = minOf(top + stripHeight, reflectionHeight)
                add(ReflectionStrip(top, bottom))
                top = bottom
            }
        }
    }

    fun sourceY(
        reflectionY: Float,
        reflectionHeight: Float,
        sourceHeight: Float,
    ): Float {
        require(reflectionHeight > 0f)
        require(sourceHeight > 0f)
        return reflectionY.coerceIn(0f, reflectionHeight) /
            reflectionHeight * sourceHeight
    }

    fun horizontalOffset(y: Float, phase: Float): Float =
        sin(y * 0.12f + phase) * 0.8f +
            sin(y * 0.035f - phase * 0.6f) * 0.4f
}
```

- [ ] **Step 4: Rewrite the existing `WaterReflectionView` instead of adding another class**

The rewritten class must:

- retain `setSourceView`, `refreshSource`, `setFocusedReflection`, `onHostResume`, `onHostPause`, and `isWaveAnimationRunning`;
- remove `PixelXorXfermode`, caustics, foam, Fresnel, turbulence, random noise, paths, and per-frame shader/filter creation;
- capture only `card_content`;
- build one vertically flipped bitmap after bind/size change;
- draw the full mirrored bitmap into a 46px destination using the 1–2px strips;
- use reusable `Rect`, `RectF`, `Paint`, `LinearGradient`, `ColorMatrixColorFilter`, and `PorterDuffXfermode(DST_IN)`;
- use bitmap alpha `160`, saturation `0.76`, brightness `0.89`, and a reusable `#0200FB` `SRC_ATOP` environment paint at 24%;
- use DST_IN alpha stops `0x6B`, `0x54`, `0x2E`, `0x12`, `0x00`;
- use one API 31+ `RenderEffect` with 4px horizontal and 1.5px vertical blur;
- on API 24–30 draw low-alpha copies at `x - 1` and `x + 1`;
- animate only phase, with a 3200ms linear period, only when focused, resumed, visible, attached, and bound.

The central strip mapping in `onDraw` must be:

```kotlin
val layer = canvas.saveLayer(0f, 0f, width.toFloat(), height.toFloat(), null)
strips.forEach { strip ->
    sourceRect.set(
        0,
        floor(WaterReflectionGeometry.sourceY(strip.top.toFloat(), height.toFloat(), mirror.height.toFloat())).toInt(),
        mirror.width,
        ceil(WaterReflectionGeometry.sourceY(strip.bottom.toFloat(), height.toFloat(), mirror.height.toFloat())).toInt(),
    )
    destinationRect.set(
        WaterReflectionGeometry.horizontalOffset(strip.top.toFloat(), phase),
        strip.top.toFloat(),
        width + WaterReflectionGeometry.horizontalOffset(strip.top.toFloat(), phase),
        strip.bottom.toFloat(),
    )
    canvas.drawBitmap(mirror, sourceRect, destinationRect, bitmapPaint)
}
canvas.drawColor(0x3D0200FB, PorterDuff.Mode.SRC_ATOP)
canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), fadePaint)
canvas.restoreToCount(layer)
```

Create/update shaders only in `onSizeChanged`; create/update bitmaps only in the posted capture runnable.

- [ ] **Step 5: Run the focused test and compile**

Run:

```powershell
.\gradlew.bat "-Dorg.gradle.java.home=E:\DEV\android_studio\jbr" --no-configuration-cache :app:testDebugUnitTest --tests "*WaterReflectionGeometryTest" :app:compileDebugKotlin
```

Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 6: Commit the reflection baseline**

```powershell
git add app/src/main/java/com/example/tvlauncherdemo/home/WaterReflectionGeometry.kt app/src/main/java/com/example/tvlauncherdemo/home/WaterReflectionView.kt app/src/test/java/com/example/tvlauncherdemo/home/WaterReflectionGeometryTest.kt
git commit -m "fix: replace broken reflection with reference geometry"
```

## Task 2: Add the fixed logical canvas and reference bounds

**Files:**
- Create: `app/src/test/java/com/example/tvlauncherdemo/home/ReferenceLayoutSpecTest.kt`
- Create: `app/src/main/java/com/example/tvlauncherdemo/home/ReferenceLayoutSpec.kt`
- Create: `app/src/main/java/com/example/tvlauncherdemo/home/ReferenceScaleLayout.kt`

- [ ] **Step 1: Write viewport and bounds tests**

```kotlin
class ReferenceLayoutSpecTest {
    @Test
    fun `uses exact reference card bounds`() {
        assertEquals(
            listOf(
                IntBounds(122, 132, 371, 433),
                IntBounds(384, 132, 634, 433),
                IntBounds(646, 132, 895, 433),
                IntBounds(908, 132, 1158, 433),
            ),
            ReferenceLayoutSpec.brandBounds,
        )
        assertEquals(
            listOf(120, 330, 540, 750, 960),
            ReferenceLayoutSpec.functionBounds.map(IntBounds::left),
        )
        assertTrue(
            ReferenceLayoutSpec.functionBounds.all {
                it.top == 516 && it.width == 201 && it.height == 122
            },
        )
    }

    @Test
    fun `scales uniformly and centers letterboxed content`() {
        assertEquals(ReferenceViewport(1f, 0f, 0f), ReferenceLayoutSpec.viewport(1280, 720))
        assertEquals(ReferenceViewport(1.5f, 0f, 0f), ReferenceLayoutSpec.viewport(1920, 1080))
        assertEquals(ReferenceViewport(1f, 160f, 0f), ReferenceLayoutSpec.viewport(1600, 720))
        assertEquals(ReferenceViewport(1f, 0f, 140f), ReferenceLayoutSpec.viewport(1280, 1000))
    }
}
```

- [ ] **Step 2: Run the test to verify it fails**

Run:

```powershell
.\gradlew.bat "-Dorg.gradle.java.home=E:\DEV\android_studio\jbr" --no-configuration-cache :app:testDebugUnitTest --tests "*ReferenceLayoutSpecTest"
```

Expected: FAIL because `ReferenceLayoutSpec`, `IntBounds`, and `ReferenceViewport` do not exist.

- [ ] **Step 3: Implement pure reference metrics**

```kotlin
data class IntBounds(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
) {
    val width: Int get() = right - left
    val height: Int get() = bottom - top
}

data class ReferenceViewport(
    val scale: Float,
    val offsetX: Float,
    val offsetY: Float,
)

object ReferenceLayoutSpec {
    const val WIDTH = 1280
    const val HEIGHT = 720
    const val REFLECTION_HEIGHT = 46
    const val INITIAL_FOCUS_INDEX = 8

    val brandBounds = listOf(
        IntBounds(122, 132, 371, 433),
        IntBounds(384, 132, 634, 433),
        IntBounds(646, 132, 895, 433),
        IntBounds(908, 132, 1158, 433),
    )
    val functionBounds = listOf(120, 330, 540, 750, 960).map {
        IntBounds(it, 516, it + 201, 638)
    }

    fun viewport(actualWidth: Int, actualHeight: Int): ReferenceViewport {
        require(actualWidth > 0 && actualHeight > 0)
        val scale = minOf(actualWidth / WIDTH.toFloat(), actualHeight / HEIGHT.toFloat())
        return ReferenceViewport(
            scale = scale,
            offsetX = (actualWidth - WIDTH * scale) / 2f,
            offsetY = (actualHeight - HEIGHT * scale) / 2f,
        )
    }
}
```

- [ ] **Step 4: Implement the one-child scale container**

`ReferenceScaleLayout` must reject more than one direct child and use:

```kotlin
override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
    val measuredWidth = MeasureSpec.getSize(widthMeasureSpec)
    val measuredHeight = MeasureSpec.getSize(heightMeasureSpec)
    setMeasuredDimension(measuredWidth, measuredHeight)
    getChildAt(0)?.measure(
        MeasureSpec.makeMeasureSpec(ReferenceLayoutSpec.WIDTH, MeasureSpec.EXACTLY),
        MeasureSpec.makeMeasureSpec(ReferenceLayoutSpec.HEIGHT, MeasureSpec.EXACTLY),
    )
}

override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
    val child = getChildAt(0) ?: return
    child.layout(0, 0, ReferenceLayoutSpec.WIDTH, ReferenceLayoutSpec.HEIGHT)
    val viewport = ReferenceLayoutSpec.viewport(r - l, b - t)
    child.pivotX = 0f
    child.pivotY = 0f
    child.scaleX = viewport.scale
    child.scaleY = viewport.scale
    child.translationX = viewport.offsetX
    child.translationY = viewport.offsetY
}
```

`addView` must throw `IllegalStateException("ReferenceScaleLayout accepts exactly one child")` when a second direct child is added.

- [ ] **Step 5: Run tests**

Run:

```powershell
.\gradlew.bat "-Dorg.gradle.java.home=E:\DEV\android_studio\jbr" --no-configuration-cache :app:testDebugUnitTest --tests "*ReferenceLayoutSpecTest"
```

Expected: PASS.

- [ ] **Step 6: Commit**

```powershell
git add app/src/main/java/com/example/tvlauncherdemo/home/ReferenceLayoutSpec.kt app/src/main/java/com/example/tvlauncherdemo/home/ReferenceScaleLayout.kt app/src/test/java/com/example/tvlauncherdemo/home/ReferenceLayoutSpecTest.kt
git commit -m "feat: add 1280x720 reference coordinate system"
```

## Task 3: Install exact tokens and crop the supplied function icons

**Files:**
- Modify: `app/src/main/res/values/colors.xml`
- Modify: `app/src/main/res/values/dimens.xml`
- Modify: `app/src/main/res/drawable/bg_launcher.xml`
- Create: `app/src/main/res/drawable/bg_function_card.xml`
- Create: five `app/src/main/res/drawable-nodpi/function_*.png` files

- [ ] **Step 1: Replace only home-screen tokens**

Add these values while retaining app-list tokens:

```xml
<color name="reference_background">#FF0200FB</color>
<color name="reference_instruction">#FFC262D8</color>
<color name="reference_status">#FFE9E8DF</color>
<color name="card_netflix">#FF010005</color>
<color name="card_youtube">#FF47426A</color>
<color name="card_google_play">#FF82DC80</color>
<color name="card_chrome">#FF8B47D0</color>
<color name="card_function_top">#FF1080E6</color>
<color name="card_function_bottom">#FF3496E8</color>
<color name="function_foreground">#FFF4F4E9</color>
<color name="focus_inner">#FFF4F4EE</color>
<color name="focus_outer">#FF172450</color>
```

Make `bg_launcher.xml` a solid `@color/reference_background`; remove its gradient.

- [ ] **Step 2: Add logical-pixel dimensions**

Add `px` dimensions for all exact reference values:

```xml
<dimen name="reference_width">1280px</dimen>
<dimen name="reference_height">720px</dimen>
<dimen name="brand_card_height">301px</dimen>
<dimen name="brand_card_radius">11px</dimen>
<dimen name="brand_reflection_height">46px</dimen>
<dimen name="brand_reflection_gap">0px</dimen>
<dimen name="function_card_width">201px</dimen>
<dimen name="function_card_height">122px</dimen>
<dimen name="function_card_top_height">85px</dimen>
<dimen name="function_card_title_height">37px</dimen>
<dimen name="function_card_radius">10px</dimen>
<dimen name="focus_outer_inset">6px</dimen>
<dimen name="focus_inner_inset">3px</dimen>
<dimen name="focus_outer_stroke">3px</dimen>
<dimen name="focus_inner_stroke">2px</dimen>
```

Remove the `values-h600dp` home overrides after the fixed logical canvas is connected; keep any app-list-only overrides.

- [ ] **Step 3: Create the function-card two-band drawable**

Use a 122px layer-list: a full rounded `#1080E6` shape, then a bottom-aligned 37px `#3496E8` rectangle clipped by the parent card outline. Do not add gradients, strokes, or shadows.

- [ ] **Step 4: Crop transparent padding from supplied RGBA images**

Run:

```powershell
@'
from pathlib import Path
from PIL import Image

sources = {
    "keystone.png": "function_keystone.png",
    "Miracast.png": "function_miracast.png",
    "Signal_source.png": "function_signal_source.png",
    "My_apps.png": "function_my_apps.png",
    "Settings.png": "function_settings.png",
}
source_dir = Path("drawable-nodpi")
target_dir = Path("app/src/main/res/drawable-nodpi")
target_dir.mkdir(parents=True, exist_ok=True)
for source_name, target_name in sources.items():
    image = Image.open(source_dir / source_name).convert("RGBA")
    alpha_box = image.getchannel("A").getbbox()
    if alpha_box is None:
        raise RuntimeError(f"{source_name} has no visible pixels")
    image.crop(alpha_box).save(target_dir / target_name, optimize=True)
'@ | python -
```

Expected: five tightly cropped RGBA PNGs with no blue background and valid lowercase Android resource names.

- [ ] **Step 5: Verify the processed resources**

Run:

```powershell
@'
from pathlib import Path
from PIL import Image
for path in sorted(Path("app/src/main/res/drawable-nodpi").glob("function_*.png")):
    image = Image.open(path)
    assert image.mode == "RGBA", (path, image.mode)
    assert image.getchannel("A").getbbox() == (0, 0, image.width, image.height), path
    print(path.name, image.size)
'@ | python -
```

Expected: five filenames and dimensions, with no assertion failure.

- [ ] **Step 6: Compile resources and commit**

Run:

```powershell
.\gradlew.bat "-Dorg.gradle.java.home=E:\DEV\android_studio\jbr" --no-configuration-cache :app:processDebugResources
```

Expected: `BUILD SUCCESSFUL`.

```powershell
git add app/src/main/res/values/colors.xml app/src/main/res/values/dimens.xml app/src/main/res/values-h600dp/dimens.xml app/src/main/res/drawable/bg_launcher.xml app/src/main/res/drawable/bg_function_card.xml app/src/main/res/drawable-nodpi
git commit -m "feat: add reference colors and supplied function icons"
```

## Task 4: Rebuild the native home layout at exact coordinates

**Files:**
- Modify: `app/src/main/res/layout/activity_main.xml`
- Modify: `app/src/main/res/layout/view_launcher_status.xml`
- Modify: `app/src/main/res/values/strings.xml`
- Modify: `app/src/main/java/com/example/tvlauncherdemo/status/StatusDateTimeFormatter.kt`
- Modify: `app/src/test/java/com/example/tvlauncherdemo/status/StatusDateTimeFormatterTest.kt`

- [ ] **Step 1: Update the live status formatter test**

```kotlin
assertEquals("12:00 AM", result.time)
assertEquals("Thursday,January 1", result.date)
```

- [ ] **Step 2: Run the test and verify it fails**

Run:

```powershell
.\gradlew.bat "-Dorg.gradle.java.home=E:\DEV\android_studio\jbr" --no-configuration-cache :app:testDebugUnitTest --tests "*StatusDateTimeFormatterTest"
```

Expected: FAIL because the current formatter returns `00:00` and `Thursday, Jan 1`.

- [ ] **Step 3: Change only the two formatter patterns**

```kotlin
time = formatter("h:mm a", locale, timeZone).format(date),
date = formatter("EEEE,MMMM d", locale, timeZone).format(date),
```

- [ ] **Step 4: Add the exact instruction string**

```xml
<string name="home_instruction">注意： 1.倒影； 2.任意焦点可以跳转到全部已安装APPLIST里面； 3.做完看一下demo质量,\n发一个演示视频</string>
```

- [ ] **Step 5: Replace weighted rows with one absolute logical canvas**

`activity_main.xml` must have:

```text
ReferenceScaleLayout (match parent, solid blue)
└── FrameLayout @id/reference_canvas (measured to 1280×720)
    ├── instruction TextView at x=15, y=20
    ├── LauncherStatusView at x=670, y=52, width=490, height=42
    ├── four ReflectiveCardView children at the brand bounds
    └── five ReflectiveCardView children at the function bounds
```

Use `px` margins and dimensions. Brand `ReflectiveCardView` heights are `347px` (`301 + 46`). Function card heights are `122px`. Set `clipChildren="false"` and `clipToPadding="false"` on the logical canvas.

- [ ] **Step 6: Reorder and simplify the status view**

`view_launcher_status.xml` order must be:

```text
USB icon → 16px gap → Wi-Fi icon → 22px gap → time → 18px gap → date
```

Remove the separator. Use `@color/reference_status`, no alpha glow, no date-before-time ordering. Set time to approximately 29px regular and date to approximately 27px regular; keep `includeFontPadding="false"`.

- [ ] **Step 7: Match the two reference status icons**

Keep the existing native VectorDrawable files, but set both to `@color/reference_status` and calibrate their viewports to the reference silhouettes:

- USB: the horizontal trident/connector silhouette shown at approximately x=674–708, not a boxed USB drive;
- Wi-Fi: three rounded open arcs plus a bottom dot at approximately x=720–754;
- neither icon may have a blue backing box, glow, shadow, or separator.

Render them at their reference visible bounds with `fitCenter`.

- [ ] **Step 8: Run tests and resource compilation**

Run:

```powershell
.\gradlew.bat "-Dorg.gradle.java.home=E:\DEV\android_studio\jbr" --no-configuration-cache :app:testDebugUnitTest --tests "*StatusDateTimeFormatterTest" :app:processDebugResources
```

Expected: PASS and `BUILD SUCCESSFUL`.

- [ ] **Step 9: Commit**

```powershell
git add app/src/main/res/layout/activity_main.xml app/src/main/res/layout/view_launcher_status.xml app/src/main/res/values/strings.xml app/src/main/res/drawable/ic_status_usb.xml app/src/main/res/drawable/ic_status_wifi.xml app/src/main/java/com/example/tvlauncherdemo/status/StatusDateTimeFormatter.kt app/src/test/java/com/example/tvlauncherdemo/status/StatusDateTimeFormatterTest.kt
git commit -m "feat: place home screen on reference canvas"
```

## Task 5: Make each card consume explicit visual metrics and add the external double focus frame

**Files:**
- Modify: `app/src/main/java/com/example/tvlauncherdemo/home/ReflectiveCardView.kt`
- Modify: `app/src/main/res/layout/view_reflective_card.xml`
- Modify: `app/src/main/java/com/example/tvlauncherdemo/MainActivity.kt`
- Modify: `app/src/test/java/com/example/tvlauncherdemo/home/HomeCardTierTest.kt`

- [ ] **Step 1: Extend the card model with only required visual fields**

Use:

```kotlin
data class HomeCard(
    @DrawableRes val iconRes: Int,
    val title: String,
    @ColorInt val topColor: Int,
    @ColorInt val bottomColor: Int,
    val tier: HomeCardTier,
    val iconWidth: Int,
    val iconHeight: Int,
    val iconTop: Int,
    val titleHeight: Int,
    val titleTextSize: Float,
    val titleTypeface: Int,
)
```

Do not add theme/configuration abstractions.

- [ ] **Step 2: Replace the shared title-strip hierarchy**

`view_reflective_card.xml` must contain:

```text
card_body
├── card_content
│   ├── card_icon
│   └── card_title
├── card_focus_outer
└── card_focus_inner
card_reflection
```

Remove `bg_home_title_strip` from brand labels. `card_content` owns the rounded background and is the only reflection source. Keep the reflection directly adjacent with no gap view.

- [ ] **Step 3: Apply per-card sizes without density conversion**

In `bind`, set:

```kotlin
icon.layoutParams = (icon.layoutParams as FrameLayout.LayoutParams).apply {
    width = card.iconWidth
    height = card.iconHeight
    topMargin = card.iconTop
    gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
}
title.layoutParams = (title.layoutParams as FrameLayout.LayoutParams).apply {
    height = card.titleHeight
    gravity = Gravity.BOTTOM
}
title.setTextSize(TypedValue.COMPLEX_UNIT_PX, card.titleTextSize)
title.setTypeface(Typeface.create("sans", card.titleTypeface))
```

Brand content gets one solid color. Function content gets a two-band `GradientDrawable`/layer drawable using `topColor` and `bottomColor`; no extra title overlay on brands.

- [ ] **Step 4: Draw the focus frame outside content**

Create two reusable transparent `GradientDrawable`s:

- outer: content width/height + 12px, centered at `(-6, -6)`, 3px `#172450` stroke;
- inner: content width/height + 6px, centered at `(-3, -3)`, 2px `#F4F4EE` stroke.

Both remain invisible when unfocused. On focus:

```kotlin
animate()
    .scaleX(1.08f)
    .scaleY(1.08f)
    .setDuration(150L)
    .setInterpolator(DecelerateInterpolator())
    .start()
```

Do not set translationZ, elevation, shadow, glow, or ripple. Move the double frame with focus so D-pad feedback remains visible on all cards.

- [ ] **Step 5: Bind the reflection only for brand cards**

Use:

```kotlin
reflection.visibility = if (card.tier.showsReflection) View.VISIBLE else View.GONE
reflection.setSourceView(if (card.tier.showsReflection) content else null)
```

Set the reflection layout height to 46px and remove the old `preservedTopHeight` argument.

- [ ] **Step 6: Run unit tests and compile**

Run:

```powershell
.\gradlew.bat "-Dorg.gradle.java.home=E:\DEV\android_studio\jbr" --no-configuration-cache :app:testDebugUnitTest :app:compileDebugKotlin
```

Expected: all unit tests pass and compilation succeeds.

- [ ] **Step 7: Commit**

```powershell
git add app/src/main/java/com/example/tvlauncherdemo/home/ReflectiveCardView.kt app/src/main/java/com/example/tvlauncherdemo/MainActivity.kt app/src/main/res/layout/view_reflective_card.xml app/src/test/java/com/example/tvlauncherdemo/home/HomeCardTierTest.kt
git commit -m "feat: apply per-card metrics and double focus frame"
```

## Task 6: Refine brand assets and bind all nine exact card styles

**Files:**
- Modify: `app/src/main/res/drawable/ic_brand_netflix.xml`
- Modify: `app/src/main/res/drawable/ic_brand_youtube.xml`
- Modify: `app/src/main/res/drawable/ic_brand_play_store.xml`
- Modify: `app/src/main/res/drawable/ic_brand_chrome.xml`
- Modify: `app/src/main/java/com/example/tvlauncherdemo/MainActivity.kt`

- [ ] **Step 1: Refine the four existing VectorDrawables**

Required asset contracts:

- Netflix: narrow 89:125 ribbon N with `#E50914`, `#B20710`, and `#8B0710`; no text glyph.
- YouTube: 137:94 rounded `#FF0808` body and slightly right-shifted `#FFFDF5` triangle.
- Google Play: four correctly partitioned regions using `#00C9DB`, `#00E676`, `#FFD444`, and `#F54455`.
- Chrome: 120px circle using `#EA4335`, `#FBBC04`, `#34A853`, `#EDEFE8`, and `#4285F4`.

Keep transparent backgrounds and `fitCenter`; do not add shadows or gradients.

- [ ] **Step 2: Bind exact brand metrics**

Use these values in `MainActivity`:

| Card | Icon W×H | Icon top | Title | Text px |
|---|---:|---:|---|---:|
| Netflix | 89×125 | 69 | `NETFLIX` | 30 |
| YouTube | 137×94 | 99 | `YouTube` | 31 |
| Google Play | 111×112 | 89 | `Google Play` | 29 |
| Chrome | 120×120 | 86 | `Chrome` | 30 |

Brand title height is 62px; title color is `#F6F5EC`; Netflix uses bold condensed/system narrow fallback, YouTube medium condensed fallback, Play and Chrome medium sans.

- [ ] **Step 3: Bind exact function metrics and supplied drawables**

Use:

| Card | Resource | Icon W×H | Icon top | Text px |
|---|---|---:|---:|---:|
| Keystone | `function_keystone` | 68×48 | 11 | 23 |
| Miracast | `function_miracast` | 69×52 | 9 | 23 |
| Signal Source | `function_signal_source` | 70×64 | 4 | 22 |
| My Apps | `function_my_apps` | 63×66 | 3 | 23 |
| Settings | `function_settings` | 76×76 | 0 | 23 |

All use `#1080E6` over `#3496E8`, regular sans, `#F4F4E9`, and a 37px title band.

- [ ] **Step 4: Build resources**

Run:

```powershell
.\gradlew.bat "-Dorg.gradle.java.home=E:\DEV\android_studio\jbr" --no-configuration-cache :app:processDebugResources :app:compileDebugKotlin
```

Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 5: Commit**

```powershell
git add app/src/main/res/drawable/ic_brand_netflix.xml app/src/main/res/drawable/ic_brand_youtube.xml app/src/main/res/drawable/ic_brand_play_store.xml app/src/main/res/drawable/ic_brand_chrome.xml app/src/main/java/com/example/tvlauncherdemo/MainActivity.kt
git commit -m "feat: match reference brand and function card content"
```

## Task 7: Make Settings the initial focus without regressing navigation

**Files:**
- Modify: `app/src/main/java/com/example/tvlauncherdemo/MainActivity.kt`
- Modify: `app/src/test/java/com/example/tvlauncherdemo/home/ReferenceLayoutSpecTest.kt`
- Create: `app/src/androidTest/java/com/example/tvlauncherdemo/home/HomeReferenceLayoutTest.kt`
- Modify: `app/src/androidTest/java/com/example/tvlauncherdemo/home/HomeCardActivationTest.kt`

- [ ] **Step 1: Add a unit assertion for the initial focus**

```kotlin
@Test
fun `settings is the initial reference focus`() {
    assertEquals(8, ReferenceLayoutSpec.INITIAL_FOCUS_INDEX)
}
```

- [ ] **Step 2: Initialize focus from the reference constant**

Change:

```kotlin
private var lastFocusedIndex = ReferenceLayoutSpec.INITIAL_FOCUS_INDEX
```

Keep existing focus restoration after returning from the app list.

- [ ] **Step 3: Add an exact logical-layout device test**

The new instrumentation test launches `MainActivity` and asserts:

```kotlin
assertBounds(R.id.card_movies, 122, 132, 249, 347)
assertBounds(R.id.card_youtube, 384, 132, 250, 347)
assertBounds(R.id.card_play_store, 646, 132, 249, 347)
assertBounds(R.id.card_browser, 908, 132, 250, 347)
assertBounds(R.id.card_keystone, 120, 516, 201, 122)
assertBounds(R.id.card_miracast, 330, 516, 201, 122)
assertBounds(R.id.card_signal, 540, 516, 201, 122)
assertBounds(R.id.card_my_apps, 750, 516, 201, 122)
assertBounds(R.id.card_settings, 960, 516, 201, 122)
assertTrue(activity.findViewById<View>(R.id.card_settings).hasFocus())
```

Use each view’s logical `left`, `top`, `width`, and `height`, not screen coordinates transformed by `ReferenceScaleLayout`.

- [ ] **Step 4: Keep the all-card activation regression**

Do not weaken `HomeCardActivationTest`. It must continue sending `KEYCODE_DPAD_CENTER` from every one of the nine card IDs and observing `AppListActivity`.

- [ ] **Step 5: Run unit tests and assemble**

Run:

```powershell
.\gradlew.bat "-Dorg.gradle.java.home=E:\DEV\android_studio\jbr" --no-configuration-cache :app:testDebugUnitTest :app:assembleDebug
```

Expected: all unit tests pass and `app-debug.apk` is produced.

- [ ] **Step 6: Commit**

```powershell
git add app/src/main/java/com/example/tvlauncherdemo/MainActivity.kt app/src/test/java/com/example/tvlauncherdemo/home/ReferenceLayoutSpecTest.kt app/src/androidTest/java/com/example/tvlauncherdemo/home/HomeReferenceLayoutTest.kt app/src/androidTest/java/com/example/tvlauncherdemo/home/HomeCardActivationTest.kt
git commit -m "feat: default focus settings and assert reference bounds"
```

## Task 8: Update reflection instrumentation for the 46px non-overlapping band

**Files:**
- Modify: `app/src/androidTest/java/com/example/tvlauncherdemo/home/HomeReflectionLayoutTest.kt`

- [ ] **Step 1: Replace the old adaptive-height assertions**

Assert:

```kotlin
assertEquals(46, reflection.height)
assertEquals(433, reflectionLocation[1])
assertEquals(View.GONE, functionReflection.visibility)
assertTrue(reflectionLocation[1] + reflection.height <= functionCardLocation[1])
```

Also assert `card_content` and both focus views are siblings, and reflection remains non-focusable, non-clickable, and excluded from accessibility.

- [ ] **Step 2: Preserve animation lifecycle coverage**

Keep the test that:

- focuses a brand card and sees only its reflection animate;
- moves focus to another brand card and transfers animation;
- pauses and sees both stop;
- resumes and sees only the focused brand reflection resume.

Add one assertion that initial Settings focus means all four brand reflections are static immediately after launch.

- [ ] **Step 3: Run device tests when an emulator is available**

Start the existing AVD hidden:

```powershell
Start-Process -FilePath "E:\DEV\android_sdk\emulator\emulator.exe" -ArgumentList "-avd","Television_1080p","-no-snapshot-save","-no-boot-anim" -WindowStyle Hidden
E:\DEV\android_sdk\platform-tools\adb.exe wait-for-device
E:\DEV\android_sdk\platform-tools\adb.exe shell wm size 1280x720
E:\DEV\android_sdk\platform-tools\adb.exe shell wm density 160
```

Then run:

```powershell
.\gradlew.bat "-Dorg.gradle.java.home=E:\DEV\android_studio\jbr" --no-configuration-cache :app:connectedDebugAndroidTest
```

Expected: all instrumentation tests pass.

- [ ] **Step 4: Commit**

```powershell
git add app/src/androidTest/java/com/example/tvlauncherdemo/home/HomeReflectionLayoutTest.kt
git commit -m "test: verify short non-overlapping reflections"
```

## Task 9: Add deterministic screenshot comparison tooling

**Files:**
- Create: `tools/visual_compare.py`
- Create: `artifacts/visual-verification/measurements.md`

- [ ] **Step 1: Implement the comparison script**

The script must accept:

```text
python tools/visual_compare.py <reference.png> <runtime.png> <output-prefix>
```

It must:

1. convert both images to RGB;
2. resize runtime to 1280×720 only if necessary;
3. write `<prefix>-runtime.png`;
4. write a 50% alpha blend `<prefix>-overlay.png`;
5. compute grayscale edge maps with `ImageFilter.FIND_EDGES`;
6. write red reference edges plus cyan runtime edges as `<prefix>-edges.png`;
7. print image dimensions and RGB mean absolute error.

The core output logic is:

```python
reference = Image.open(reference_path).convert("RGB")
runtime = Image.open(runtime_path).convert("RGB")
if runtime.size != reference.size:
    runtime = runtime.resize(reference.size, Image.Resampling.LANCZOS)
Image.blend(reference, runtime, 0.5).save(f"{prefix}-overlay.png")
ref_edges = reference.convert("L").filter(ImageFilter.FIND_EDGES)
run_edges = runtime.convert("L").filter(ImageFilter.FIND_EDGES)
edge_overlay = Image.merge(
    "RGB",
    (ref_edges, run_edges, run_edges),
)
edge_overlay.save(f"{prefix}-edges.png")
```

- [ ] **Step 2: Add the measurement checklist**

`measurements.md` must contain tables for both rounds with:

- four card left/top/width/height;
- four logo center X/Y and visible width/height;
- five function-card bounds;
- five function-icon visible bounds;
- label baselines;
- reflection top and height;
- Settings focused outer bounds;
- high-priority differences and corrections made.

Use the design tolerances: cards ±4px, icon center ±5px, icon size ±6px, baseline ±5px, reflection height ±3px.

- [ ] **Step 3: Smoke-test the script**

Run:

```powershell
python tools/visual_compare.py images/原型.png images/原型.png artifacts/visual-verification/smoke
```

Expected: printed MAE is `0.0`, and all three smoke images are produced. Remove only the three smoke outputs afterward using native PowerShell `Remove-Item -LiteralPath`.

- [ ] **Step 4: Commit**

```powershell
git add tools/visual_compare.py artifacts/visual-verification/measurements.md
git commit -m "test: add reference screenshot comparison tooling"
```

## Task 10: Run visual correction round 1

**Files:**
- Modify only files directly responsible for measured round-1 mismatches.
- Create: round-1 PNG artifacts.
- Modify: `artifacts/visual-verification/measurements.md`

- [ ] **Step 1: Install and launch the debug APK**

```powershell
.\gradlew.bat "-Dorg.gradle.java.home=E:\DEV\android_studio\jbr" --no-configuration-cache :app:installDebug
E:\DEV\android_sdk\platform-tools\adb.exe shell am force-stop com.example.tvlauncherdemo
E:\DEV\android_sdk\platform-tools\adb.exe shell monkey -p com.example.tvlauncherdemo 1
```

Expected: home screen is visible at 1280×720, 160dpi.

- [ ] **Step 2: Capture round 1**

```powershell
E:\DEV\android_sdk\platform-tools\adb.exe shell screencap -p /sdcard/tvlauncher-round-1.png
E:\DEV\android_sdk\platform-tools\adb.exe pull /sdcard/tvlauncher-round-1.png artifacts/visual-verification/round-1-runtime.png
python tools/visual_compare.py images/原型.png artifacts/visual-verification/round-1-runtime.png artifacts/visual-verification/round-1
```

- [ ] **Step 3: Measure and correct in strict priority order**

Use the overlay and edge image. Record every value in `measurements.md`, then correct only:

1. card coordinates/sizes;
2. brand icon centers/sizes;
3. reflection top/height/alpha;
4. supplied function icon visible bounds;
5. text baselines/weights;
6. Settings double border bounds.

Do not add decoration or redesign unrelated elements.

- [ ] **Step 4: Re-run automated checks**

```powershell
.\gradlew.bat "-Dorg.gradle.java.home=E:\DEV\android_studio\jbr" --no-configuration-cache :app:testDebugUnitTest :app:connectedDebugAndroidTest :app:assembleDebug
```

Expected: all tasks pass.

- [ ] **Step 5: Commit round-1 corrections and artifacts**

```powershell
git add app/src artifacts/visual-verification
git commit -m "fix: align launcher with reference round one"
```

## Task 11: Run visual correction round 2 and final verification

**Files:**
- Modify only files directly responsible for remaining measured mismatches.
- Create: round-2 PNG artifacts.
- Modify: `artifacts/visual-verification/measurements.md`

- [ ] **Step 1: Reinstall, relaunch, and capture round 2**

```powershell
.\gradlew.bat "-Dorg.gradle.java.home=E:\DEV\android_studio\jbr" --no-configuration-cache :app:installDebug
E:\DEV\android_sdk\platform-tools\adb.exe shell am force-stop com.example.tvlauncherdemo
E:\DEV\android_sdk\platform-tools\adb.exe shell monkey -p com.example.tvlauncherdemo 1
E:\DEV\android_sdk\platform-tools\adb.exe shell screencap -p /sdcard/tvlauncher-round-2.png
E:\DEV\android_sdk\platform-tools\adb.exe pull /sdcard/tvlauncher-round-2.png artifacts/visual-verification/round-2-runtime.png
python tools/visual_compare.py images/原型.png artifacts/visual-verification/round-2-runtime.png artifacts/visual-verification/round-2
```

- [ ] **Step 2: Close remaining high-priority visual differences**

Accept only when:

- card bounds are within ±4px;
- logo centers are within ±5px and visible sizes within ±6px;
- text baselines are within ±5px;
- reflections are 44–49px, touch the card within 0–2px, preserve all four color tendencies, and fade quickly;
- function icons are the supplied outline images;
- Settings owns initial focus and its focused outer bounds are approximately `(945,505)`–`(1177,648)`;
- no reflection overlaps the function row;
- no gradient, shadow, glow, lake-scale water, or Material-icon substitution remains.

- [ ] **Step 3: Run the complete verification suite**

```powershell
.\gradlew.bat "-Dorg.gradle.java.home=E:\DEV\android_studio\jbr" --no-configuration-cache clean :app:testDebugUnitTest :app:connectedDebugAndroidTest :app:assembleDebug
git diff --check
git status --short
```

Expected:

- Gradle: `BUILD SUCCESSFUL`;
- `git diff --check`: no output;
- APK: `app/build/outputs/apk/debug/app-debug.apk`;
- status shows only intentional final changes/artifacts before commit.

- [ ] **Step 4: Commit final corrections**

```powershell
git add app/src tools artifacts/visual-verification
git commit -m "fix: complete reference visual alignment"
```

- [ ] **Step 5: Final repository audit**

Run:

```powershell
git status --short
git log --oneline -12
```

Expected: tracked implementation is clean. The user-owned project-root resource directories and `.superpowers/` may remain untracked; do not delete them.

## Final acceptance report

Report:

- exact build, unit-test, and device-test commands and results;
- two round-2 comparison image links;
- measured remaining tolerances from `measurements.md`;
- APK link;
- final commit hash;
- any environment-only limitation, without changing system `Path` or `JAVA_HOME`.
