# Water Reflection Repair Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Produce a readable, full-scale, naturally distorted water reflection without scanlines, darkness, or hard edges.

**Architecture:** Keep source capture and lifecycle ownership in the existing `WaterReflectionView` and `ReflectiveCardView`. Move deterministic geometry into `WaterReflectionGeometry`, test it as pure Kotlin, and render cached source pixels live only for the focused card.

**Tech Stack:** Kotlin, Android Canvas, `ValueAnimator`, `LinearGradient`, Porter-Duff `DST_IN`, API 31 `RenderEffect`, JUnit 4.

---

### Task 1: Specify adaptive water geometry

**Files:**
- Modify: `app/src/test/java/com/example/tvlauncherdemo/home/WaterReflectionGeometryTest.kt`
- Modify: `app/src/main/java/com/example/tvlauncherdemo/home/WaterReflectionGeometry.kt`

- [ ] Add tests proving 1/2/3 px strips cover the reflection without gaps.
- [ ] Add tests proving stable noise is deterministic and bounded.
- [ ] Add tests proving two-frequency offsets vary with phase and grow with depth.
- [ ] Add tests proving horizontal edge alpha is transparent at edges and opaque centrally.
- [ ] Add tests proving the title band maps 1:1 while the full source remains reachable at the reflection bottom.
- [ ] Run `./gradlew :app:testDebugUnitTest` and confirm the new tests fail before implementation.
- [ ] Implement `createAdaptiveStrips`, `stableNoise`, `horizontalOffset`, and `horizontalEdgeAlpha` without Android dependencies.
- [ ] Re-run the unit tests and confirm they pass.

### Task 2: Replace pre-rendered frames with live cached-source distortion

**Files:**
- Modify: `app/src/main/java/com/example/tvlauncherdemo/home/WaterReflectionView.kt`

- [ ] Keep a source bitmap and a same-size vertically mirrored bitmap; preserve the title band at 1:1 and use monotonic depth perspective below it so icons remain visible.
- [ ] Cache all paints, paths, rectangles, gradients, color filters, and API 31 render effect outside `onDraw`.
- [ ] Draw adaptive strips with `Rect` source bounds and `RectF` destination bounds, allowing horizontal overscan.
- [ ] Apply the specified vertical opacity stops and a 3% horizontal edge mask using `saveLayer` and `DST_IN`.
- [ ] Draw a phase-matched highlight and shadow waterline using reusable paths.
- [ ] Use bitmap alpha 210, saturation 0.84, brightness about 0.90, and a mild blue lift.
- [ ] Animate only `phase` over 3200 ms and keep the existing focus/host/detach lifecycle gates.

### Task 3: Remove the physical gap and verify clipping ownership

**Files:**
- Modify: `app/src/main/res/values/dimens.xml`
- Verify: `app/src/main/res/values-h600dp/dimens.xml`
- Verify: `app/src/main/res/layout/view_reflective_card.xml`
- Verify: `app/src/main/res/layout/activity_main.xml`
- Verify: `app/src/main/java/com/example/tvlauncherdemo/home/ReflectiveCardView.kt`

- [ ] Set `home_reflection_gap` to `0dp` so the reflection begins at the card edge.
- [ ] Confirm `ReflectiveCardView`, top row, bottom row, and root have `clipChildren=false` and `clipToPadding=false`.
- [ ] Confirm capture targets `card_content`, excluding `card_focus_border`.
- [ ] Confirm the fixed-card project has no RecyclerView adapter controlling these reflections.

### Task 4: Build and visual verification

**Files:**
- Modify only if verification exposes defects.

- [ ] Run `./gradlew :app:testDebugUnitTest`.
- [ ] Run `./gradlew :app:assembleDebug` with the configured Android Studio JBR if required.
- [ ] Install the debug APK on the available emulator/device.
- [ ] Capture an unfocused and focused screenshot and inspect title scale, color visibility, waterline continuity, fade, and edge softness.
- [ ] Run a final clean status/diff review and report all changed files and parameter-to-effect mappings.
