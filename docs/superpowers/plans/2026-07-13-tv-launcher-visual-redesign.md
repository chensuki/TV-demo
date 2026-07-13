# TV Launcher Visual Redesign Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the current placeholder-heavy home and app-list presentation with the approved projector-launcher visual system while preserving all existing navigation behavior.

**Architecture:** Keep the two-activity XML View architecture. Extend the existing home-card model with a tested presentation tier, replace text symbols with vector assets, reuse one status view on both pages, and confine reflection behavior to the brand tier.

**Tech Stack:** Kotlin, Android XML Views, AppCompat, RecyclerView, JUnit 4, Gradle/AGP 9.2.1.

---

The user explicitly selected inline execution in the current `main` working tree. No Git worktree will be created.

### Task 1: Lock presentation rules with failing tests

**Files:**
- Create: `app/src/test/java/com/example/tvlauncherdemo/home/HomeCardTierTest.kt`
- Create: `app/src/test/java/com/example/tvlauncherdemo/status/StatusDateTimeFormatterTest.kt`
- Modify: `app/src/main/java/com/example/tvlauncherdemo/home/ReflectiveCardView.kt`
- Create: `app/src/main/java/com/example/tvlauncherdemo/status/StatusDateTimeFormatter.kt`

- [ ] Add a test asserting `HomeCardTier.BRAND.showsReflection` is true and `FUNCTION.showsReflection` is false.
- [ ] Run `./gradlew :app:testDebugUnitTest --tests "*HomeCardTierTest"` and verify it fails because the tier does not exist.
- [ ] Add `HomeCardTier` and use it in `HomeCard`.
- [ ] Add a fixed-date test expecting English `HH:mm`, weekday, and date output.
- [ ] Run the formatter test and verify it fails because the formatter does not exist.
- [ ] Implement the minimal formatter using `SimpleDateFormat` with an injected `TimeZone`.
- [ ] Re-run both tests and verify they pass.

### Task 2: Build the shared status presentation and visual assets

**Files:**
- Create: `app/src/main/java/com/example/tvlauncherdemo/status/LauncherStatusView.kt`
- Create: `app/src/main/res/layout/view_launcher_status.xml`
- Modify: `app/src/main/res/values/colors.xml`
- Modify: `app/src/main/res/values/dimens.xml`
- Modify: `app/src/main/res/values/strings.xml`
- Modify: `app/src/main/res/drawable/bg_launcher.xml`
- Create: `app/src/main/res/drawable/ic_status_usb.xml`
- Create: `app/src/main/res/drawable/ic_status_wifi.xml`

- [ ] Create a non-focusable reusable status view with static USB/Wi-Fi icons and two live text fields.
- [ ] Start one minute-aligned handler while attached and remove callbacks while detached.
- [ ] Replace the flat vertical gradient with the approved radial deep-blue glow.
- [ ] Add only the palette and dimensions required by the approved layout.
- [ ] Run `./gradlew :app:assembleDebug` and verify resource compilation.

### Task 3: Redesign home cards and eliminate reflection overlap

**Files:**
- Modify: `app/src/main/res/layout/view_reflective_card.xml`
- Modify: `app/src/main/java/com/example/tvlauncherdemo/home/ReflectiveCardView.kt`
- Modify: `app/src/main/res/layout/activity_main.xml`
- Modify: `app/src/main/java/com/example/tvlauncherdemo/MainActivity.kt`
- Modify: `app/src/main/res/drawable/bg_reflection_fade.xml`
- Create: `app/src/main/res/drawable/bg_home_title_strip.xml`
- Create: `app/src/main/res/drawable/ic_brand_netflix.xml`
- Create: `app/src/main/res/drawable/ic_brand_youtube.xml`
- Create: `app/src/main/res/drawable/ic_brand_play_store.xml`
- Create: `app/src/main/res/drawable/ic_brand_chrome.xml`
- Create: `app/src/main/res/drawable/ic_function_keystone.xml`
- Create: `app/src/main/res/drawable/ic_function_miracast.xml`
- Create: `app/src/main/res/drawable/ic_function_signal.xml`
- Create: `app/src/main/res/drawable/ic_function_apps.xml`
- Create: `app/src/main/res/drawable/ic_function_settings.xml`

- [ ] Replace symbol text with duplicated normal/reflection `ImageView`s and a bottom title strip.
- [ ] For `BRAND`, show the clipped 34dp reflection after a 5dp gap; for `FUNCTION`, set the whole reflection container to `GONE`.
- [ ] Bind the four brand vectors and five white line vectors with their approved labels and surfaces.
- [ ] Replace the heading with the shared status view, set TV-safe horizontal padding, and leave at least 24dp between the reflection band and function row.
- [ ] Preserve the existing card IDs, focus graph, confirmation handling, and last-focus restoration.
- [ ] Run the focused home-tier tests and full unit suite.

### Task 4: Redesign `All Apps`

**Files:**
- Modify: `app/src/main/res/layout/activity_app_list.xml`
- Modify: `app/src/main/res/layout/item_installed_app.xml`
- Modify: `app/src/main/res/drawable/bg_app_item.xml`
- Modify: `app/src/main/java/com/example/tvlauncherdemo/apps/AppListActivity.kt`
- Modify: `app/src/main/java/com/example/tvlauncherdemo/apps/AppListAdapter.kt`

- [ ] Add the shared status view and a compact `All Apps` heading.
- [ ] Change the grid to six columns and tighten item height, margin, padding, icon size, and label spacing.
- [ ] Keep the existing loading, empty, first-focus, launch, and back behaviors unchanged.
- [ ] Adjust focus animation to the approved 1.05 scale and 150ms timing.
- [ ] Run the full unit suite and Debug build.

### Task 5: Device verification and delivery

**Files:**
- Modify: `README.md` only if its visual description or screenshots section is now inaccurate.

- [ ] Run `./gradlew :app:testDebugUnitTest` and confirm zero failures.
- [ ] Run `./gradlew :app:clean :app:assembleDebug` and confirm a non-empty Debug APK.
- [ ] Install the APK on the available emulator and capture fresh home and `All Apps` screenshots.
- [ ] Inspect the screenshots for reflection/function-row separation, safe margins, recognizable icons, consistent function cards, and six-column density.
- [ ] Exercise all nine confirmation paths, back navigation, and focus restoration.
- [ ] Review `git diff`, remove only artifacts created by this change, and commit the verified redesign to `main`.

