# Water Reflection Refinement Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the compressed scanline effect with a natural, cached water reflection that preserves the card's scale and stays clear of the function row.

**Architecture:** Keep `ReflectiveCardView` as the card owner. `WaterReflectionView` snapshots the source only when it changes, samples a restrained 1.55x-height lower window to mimic perspective without squeezing the complete card, flips it vertically, applies continuous low-amplitude wave displacement into a cached output bitmap, and performs one bitmap draw per frame. Android 12 and newer add a real `RenderEffect` blur; older versions retain the same cached rendering path without new dependencies.

**Tech Stack:** Kotlin, Android Canvas, XML Views, VectorDrawable, JUnit 4.

---

The user requires inline execution on the existing `main` workspace. No Git worktree will be created.

### Task 1: Specify 1:1 reflection geometry with TDD

**Files:**
- Create: `app/src/test/java/com/example/tvlauncherdemo/home/WaterReflectionGeometryTest.kt`
- Create: `app/src/main/java/com/example/tvlauncherdemo/home/WaterReflectionGeometry.kt`

- [x] Write failing regression tests requiring one-to-one strip geometry, bounded continuous offsets, a smoothly fading alpha envelope with subtle ripple variation, and a restrained 1.55x source sample window.
- [x] Run the focused test and verify the old full-card compression mapping fails.
- [x] Implement the minimal corrected geometry generator.
- [x] Re-run the focused test and verify it passes.

### Task 2: Render the cached water reflection

**Files:**
- Create: `app/src/main/java/com/example/tvlauncherdemo/home/WaterReflectionView.kt`
- Modify: `app/src/main/java/com/example/tvlauncherdemo/home/ReflectiveCardView.kt`
- Modify: `app/src/main/res/layout/view_reflective_card.xml`
- Modify: `app/src/main/res/values/dimens.xml`
- Delete: `app/src/main/res/drawable/bg_reflection_fade.xml`

- [x] Replace the duplicated title layout with one clipped `WaterReflectionView`.
- [x] Snapshot the card after layout and reuse source, mirrored, and final bitmap allocations while dimensions remain unchanged.
- [x] Crop a bottom source window no larger than 1.55x the reflection height, flip it, then bake continuous wave displacement, mild color attenuation, and a fading ripple envelope into the final bitmap.
- [x] Remove fixed highlight lines, the full blue rectangle overlay, and multi-draw fake blur.
- [x] Use an 88dp clipped band (about 40% of the card height) and preserve a dedicated 20dp clearance from the function row at both 720p and 1080p.
- [x] Refresh only after binding or size/content changes; `onDraw()` performs one cached `drawBitmap()` call.
- [x] Use `RenderEffect.createBlurEffect()` on API 31+ with a small radius.

### Task 3: Verify and deliver

**Files:**
- Modify: `app/src/androidTest/java/com/example/tvlauncherdemo/home/HomeReflectionLayoutTest.kt`
- Modify: `README.md`

- [x] Update the device test to assert that brand reflections use the dedicated reflection band and function reflections remain gone.
- [x] Run all JVM tests, the device regression test, and a clean Debug build.
- [x] Capture 720p and 1080p screenshots and visually confirm a restrained perspective reflection, a continuous water surface, no rectangular tint block, and no overlap.
- [x] Re-run all nine home confirmation paths.
- [x] Review the diff before committing the verified change to `main`.
