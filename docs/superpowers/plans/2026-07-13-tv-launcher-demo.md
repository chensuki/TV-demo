# Android TV Launcher Demo Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a landscape Android TV demo whose nine reflected home cards all open a browsable installed-app grid, with app launching and stable D-pad focus.

**Architecture:** Use two AppCompat activities and XML Views. Keep Android-specific package discovery in `InstalledAppRepository`, reusable home presentation in `ReflectiveCardView`, and deterministic input/focus rules in small JVM-testable Kotlin objects.

**Tech Stack:** Kotlin, Android XML Views, AppCompat, RecyclerView, JUnit 4, Gradle/AGP 9.2.1.

---

The workspace is not a Git repository. Commit steps are intentionally omitted; each task ends with a reproducible test or build checkpoint.

## File map

- Modify `app/build.gradle.kts`: add RecyclerView and Java/Kotlin unit-test defaults.
- Modify `gradle/libs.versions.toml`: declare RecyclerView.
- Modify `app/src/main/AndroidManifest.xml`: activities, landscape mode, TV capabilities, and package visibility query.
- Modify `app/src/main/res/values/themes.xml` and `values-night/themes.xml`: fullscreen no-action-bar TV theme.
- Modify `app/src/main/res/values/colors.xml`, `strings.xml`: demo palette and user-facing text.
- Create `app/src/main/res/values/dimens.xml`: shared 720p-friendly dimensions.
- Create `app/src/main/res/layout/activity_main.xml`: fixed 4+5 home rows.
- Create `app/src/main/res/layout/view_reflective_card.xml`: reusable card and mirrored duplicate.
- Create `app/src/main/res/layout/activity_app_list.xml`: loading, grid, and empty states.
- Create `app/src/main/res/layout/item_installed_app.xml`: focusable application tile.
- Create `app/src/main/res/drawable/*.xml`: background gradients, focus selectors, and fallback app icon.
- Create `app/src/main/java/com/example/tvlauncherdemo/input/ConfirmKeyPolicy.kt`: confirmation-key recognition.
- Create `app/src/main/java/com/example/tvlauncherdemo/input/RepeatActionGuard.kt`: repeated-action suppression.
- Create `app/src/main/java/com/example/tvlauncherdemo/home/HomeFocusGraph.kt`: deterministic 9-card navigation.
- Create `app/src/main/java/com/example/tvlauncherdemo/home/ReflectiveCardView.kt`: binding and focus visuals.
- Create `app/src/main/java/com/example/tvlauncherdemo/MainActivity.kt`: home orchestration and universal app-list navigation.
- Create `app/src/main/java/com/example/tvlauncherdemo/apps/AppDescriptor.kt`: pure sortable component identity.
- Create `app/src/main/java/com/example/tvlauncherdemo/apps/AppOrdering.kt`: filtering, deduplication, and sorting.
- Create `app/src/main/java/com/example/tvlauncherdemo/apps/InstalledApp.kt`: UI model with icon.
- Create `app/src/main/java/com/example/tvlauncherdemo/apps/InstalledAppRepository.kt`: PackageManager query.
- Create `app/src/main/java/com/example/tvlauncherdemo/apps/AppListAdapter.kt`: application grid binding.
- Create `app/src/main/java/com/example/tvlauncherdemo/apps/AppListActivity.kt`: asynchronous loading and app launching.
- Create matching JVM tests under `app/src/test/java/com/example/tvlauncherdemo/`.
- Create `README.md`: build, install, controls, acceptance, and limitations.

### Task 1: Prepare Android dependencies and application shell

**Files:**
- Modify: `gradle/libs.versions.toml`
- Modify: `app/build.gradle.kts`
- Modify: `app/src/main/AndroidManifest.xml`
- Modify: `app/src/main/res/values/themes.xml`
- Modify: `app/src/main/res/values-night/themes.xml`

- [ ] **Step 1: Add RecyclerView to the version catalog**

Add:

```toml
recyclerView = "1.3.2"
androidx-recyclerview = { group = "androidx.recyclerview", name = "recyclerview", version.ref = "recyclerView" }
```

- [ ] **Step 2: Add the RecyclerView dependency**

Add to `dependencies`:

```kotlin
implementation(libs.androidx.recyclerview)
```

- [ ] **Step 3: Configure the TV application shell**

Declare `MainActivity` as exported launcher and leanback launcher, declare `AppListActivity` as internal, force both to landscape, add optional Leanback/touchscreen features, and add this query:

```xml
<queries>
    <intent>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.LAUNCHER" />
    </intent>
</queries>
```

- [ ] **Step 4: Switch both theme variants to a fullscreen no-action-bar theme**

Use `Theme.MaterialComponents.DayNight.NoActionBar` and set window fullscreen, action bar disabled, dark status/navigation colors, and default window background.

- [ ] **Step 5: Verify the empty shell still compiles**

Run:

```powershell
.\gradlew.bat :app:assembleDebug
```

Expected: BUILD SUCCESSFUL. Android packaging permits manifest activity declarations before their classes are added in later tasks, so any failure here must be investigated rather than deferred.

### Task 2: Implement confirm-key and repeat-action behavior with TDD

**Files:**
- Create: `app/src/test/java/com/example/tvlauncherdemo/input/ConfirmKeyPolicyTest.kt`
- Create: `app/src/test/java/com/example/tvlauncherdemo/input/RepeatActionGuardTest.kt`
- Create: `app/src/main/java/com/example/tvlauncherdemo/input/ConfirmKeyPolicy.kt`
- Create: `app/src/main/java/com/example/tvlauncherdemo/input/RepeatActionGuard.kt`

- [ ] **Step 1: Write failing confirmation-key tests**

```kotlin
class ConfirmKeyPolicyTest {
    @Test fun `accepts TV confirmation keys`() {
        assertTrue(ConfirmKeyPolicy.isConfirmKey(23))
        assertTrue(ConfirmKeyPolicy.isConfirmKey(66))
        assertTrue(ConfirmKeyPolicy.isConfirmKey(160))
    }

    @Test fun `rejects navigation and back keys`() {
        listOf(4, 19, 20, 21, 22).forEach {
            assertFalse(ConfirmKeyPolicy.isConfirmKey(it))
        }
    }
}
```

- [ ] **Step 2: Run the test and verify RED**

Run:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "*ConfirmKeyPolicyTest"
```

Expected: FAIL because `ConfirmKeyPolicy` does not exist.

- [ ] **Step 3: Implement the minimal key policy**

```kotlin
object ConfirmKeyPolicy {
    private val confirmKeys = setOf(23, 66, 160)
    fun isConfirmKey(keyCode: Int): Boolean = keyCode in confirmKeys
}
```

- [ ] **Step 4: Write failing repeated-action tests**

```kotlin
class RepeatActionGuardTest {
    @Test fun `blocks actions inside the window and allows later actions`() {
        val guard = RepeatActionGuard(600L)
        assertTrue(guard.tryAcquire(1_000L))
        assertFalse(guard.tryAcquire(1_599L))
        assertTrue(guard.tryAcquire(1_600L))
    }

    @Test fun `reset immediately allows another action`() {
        val guard = RepeatActionGuard(600L)
        assertTrue(guard.tryAcquire(1_000L))
        guard.reset()
        assertTrue(guard.tryAcquire(1_001L))
    }
}
```

- [ ] **Step 5: Run the guard test and verify RED**

Run:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "*RepeatActionGuardTest"
```

Expected: FAIL because `RepeatActionGuard` does not exist.

- [ ] **Step 6: Implement the minimal guard**

```kotlin
class RepeatActionGuard(private val windowMillis: Long) {
    private var lastAcceptedAt: Long? = null

    fun tryAcquire(nowMillis: Long): Boolean {
        val previous = lastAcceptedAt
        if (previous != null && nowMillis - previous < windowMillis) return false
        lastAcceptedAt = nowMillis
        return true
    }

    fun reset() {
        lastAcceptedAt = null
    }
}
```

- [ ] **Step 7: Verify GREEN**

Run both test classes. Expected: all tests PASS.

### Task 3: Implement deterministic home focus with TDD

**Files:**
- Create: `app/src/test/java/com/example/tvlauncherdemo/home/HomeFocusGraphTest.kt`
- Create: `app/src/main/java/com/example/tvlauncherdemo/home/HomeFocusGraph.kt`

- [ ] **Step 1: Write the failing focus tests**

Use indices `0..3` for the top row and `4..8` for the bottom row. Assert horizontal movement, fixed outer boundaries, and nearest-card vertical mapping:

```kotlin
class HomeFocusGraphTest {
    @Test fun `moves horizontally and holds outer edges`() {
        assertEquals(0, HomeFocusGraph.move(0, Direction.LEFT))
        assertEquals(1, HomeFocusGraph.move(0, Direction.RIGHT))
        assertEquals(3, HomeFocusGraph.move(3, Direction.RIGHT))
        assertEquals(7, HomeFocusGraph.move(8, Direction.LEFT))
        assertEquals(8, HomeFocusGraph.move(8, Direction.RIGHT))
    }

    @Test fun `maps vertical movement to the nearest card`() {
        assertEquals(4, HomeFocusGraph.move(0, Direction.DOWN))
        assertEquals(5, HomeFocusGraph.move(1, Direction.DOWN))
        assertEquals(7, HomeFocusGraph.move(2, Direction.DOWN))
        assertEquals(8, HomeFocusGraph.move(3, Direction.DOWN))
        assertEquals(0, HomeFocusGraph.move(4, Direction.UP))
        assertEquals(1, HomeFocusGraph.move(5, Direction.UP))
        assertEquals(1, HomeFocusGraph.move(6, Direction.UP))
        assertEquals(2, HomeFocusGraph.move(7, Direction.UP))
        assertEquals(3, HomeFocusGraph.move(8, Direction.UP))
    }
}
```

- [ ] **Step 2: Run and verify RED**

Run `:app:testDebugUnitTest --tests "*HomeFocusGraphTest"`.

Expected: FAIL because `HomeFocusGraph` and `Direction` do not exist.

- [ ] **Step 3: Implement the graph as an explicit transition table**

```kotlin
enum class Direction { LEFT, RIGHT, UP, DOWN }

object HomeFocusGraph {
    private val transitions = mapOf(
        0 to mapOf(Direction.LEFT to 0, Direction.RIGHT to 1, Direction.UP to 0, Direction.DOWN to 4),
        1 to mapOf(Direction.LEFT to 0, Direction.RIGHT to 2, Direction.UP to 1, Direction.DOWN to 5),
        2 to mapOf(Direction.LEFT to 1, Direction.RIGHT to 3, Direction.UP to 2, Direction.DOWN to 7),
        3 to mapOf(Direction.LEFT to 2, Direction.RIGHT to 3, Direction.UP to 3, Direction.DOWN to 8),
        4 to mapOf(Direction.LEFT to 4, Direction.RIGHT to 5, Direction.UP to 0, Direction.DOWN to 4),
        5 to mapOf(Direction.LEFT to 4, Direction.RIGHT to 6, Direction.UP to 1, Direction.DOWN to 5),
        6 to mapOf(Direction.LEFT to 5, Direction.RIGHT to 7, Direction.UP to 1, Direction.DOWN to 6),
        7 to mapOf(Direction.LEFT to 6, Direction.RIGHT to 8, Direction.UP to 2, Direction.DOWN to 7),
        8 to mapOf(Direction.LEFT to 7, Direction.RIGHT to 8, Direction.UP to 3, Direction.DOWN to 8),
    )

    fun move(current: Int, direction: Direction): Int =
        transitions[current]?.get(direction) ?: current
}
```

- [ ] **Step 4: Verify GREEN**

Run the focus tests. Expected: all tests PASS.

### Task 4: Build the reflected home screen

**Files:**
- Modify: `app/src/main/res/values/colors.xml`
- Modify: `app/src/main/res/values/strings.xml`
- Create: `app/src/main/res/values/dimens.xml`
- Create: `app/src/main/res/layout/activity_main.xml`
- Create: `app/src/main/res/layout/view_reflective_card.xml`
- Create: `app/src/main/res/drawable/bg_launcher.xml`
- Create: `app/src/main/res/drawable/bg_reflection_fade.xml`
- Create: `app/src/main/java/com/example/tvlauncherdemo/home/ReflectiveCardView.kt`
- Create: `app/src/main/java/com/example/tvlauncherdemo/MainActivity.kt`

- [ ] **Step 1: Add the TV palette and dimensions**

Define a dark-to-blue launcher gradient, white primary text, translucent secondary text, 12dp/18dp gaps, 3dp focus stroke, 176dp top card height, 118dp bottom card height, and 34dp reflection height.

- [ ] **Step 2: Create the reusable card layout**

The layout contains a focusable main `FrameLayout` presentation and a non-focusable mirrored duplicate below it. Both duplicate the symbol and title; the lower body uses `android:scaleY="-1"`, `android:alpha="0.22"`, and a foreground fade matching the home background.

- [ ] **Step 3: Implement `ReflectiveCardView.bind`**

Expose:

```kotlin
data class HomeCard(val symbol: String, val title: String, val color: Int)

fun bind(card: HomeCard, bodyHeightPx: Int) {
    titleView.text = card.title
    symbolView.text = card.symbol
    reflectionTitle.text = card.title
    reflectionSymbol.text = card.symbol
    setCardColor(card.color, focused = hasFocus())
    bodyContainer.layoutParams.height = bodyHeightPx
}
```

On focus, animate root scale to `1.06f`, raise `translationZ`, and redraw the dynamic `GradientDrawable` with a white 3dp stroke. On blur, restore scale, elevation, and the same solid card color without a stroke.

- [ ] **Step 4: Create the fixed 4+5 home layout**

Use two horizontal `LinearLayout`s inside a vertical container with `clipChildren="false"` and `clipToPadding="false"`. Give each `ReflectiveCardView` weight `1`, explicit stable IDs, and row-appropriate height.

- [ ] **Step 5: Implement `MainActivity` orchestration**

Bind nine cards (`Movies`, `YouTube`, `Play Store`, `Browser`, `Keystone`, `Miracast`, `Signal`, `My Apps`, `Settings`). Route D-pad keys through `HomeFocusGraph`. Route confirmation keys through `ConfirmKeyPolicy`; if `RepeatActionGuard.tryAcquire(SystemClock.elapsedRealtime())` returns true, start `AppListActivity` and consume the key.

- [ ] **Step 6: Preserve focus**

Update `lastFocusedIndex` in each card focus listener. In `onResume`, reset the navigation guard and post `requestFocus()` to `cards[lastFocusedIndex]`.

- [ ] **Step 7: Compile the home screen**

Run:

```powershell
.\gradlew.bat :app:assembleDebug
```

Expected: BUILD SUCCESSFUL with all resources and `MainActivity` compiled.

### Task 5: Implement app filtering, deduplication, and sorting with TDD

**Files:**
- Create: `app/src/test/java/com/example/tvlauncherdemo/apps/AppOrderingTest.kt`
- Create: `app/src/main/java/com/example/tvlauncherdemo/apps/AppDescriptor.kt`
- Create: `app/src/main/java/com/example/tvlauncherdemo/apps/AppOrdering.kt`

- [ ] **Step 1: Write failing ordering tests**

```kotlin
class AppOrderingTest {
    @Test fun `removes invalid and duplicate components then sorts labels`() {
        val result = AppOrdering.normalize(listOf(
            AppDescriptor("zeta", "pkg.z", "Main"),
            AppDescriptor("Alpha", "pkg.a", "Main"),
            AppDescriptor("alpha duplicate", "pkg.a", "Main"),
            AppDescriptor("", "pkg.empty", "Main"),
            AppDescriptor("Broken", "", "Main"),
        ))

        assertEquals(listOf("Alpha", "zeta"), result.map { it.label })
    }
}
```

- [ ] **Step 2: Run and verify RED**

Run `:app:testDebugUnitTest --tests "*AppOrderingTest"`.

Expected: FAIL because the app-ordering types do not exist.

- [ ] **Step 3: Implement the minimal pure model and ordering**

```kotlin
data class AppDescriptor(
    val label: String,
    val packageName: String,
    val activityName: String,
) {
    val componentKey: String get() = "$packageName/$activityName"
}

object AppOrdering {
    fun normalize(items: List<AppDescriptor>): List<AppDescriptor> = items
        .asSequence()
        .filter { it.label.isNotBlank() && it.packageName.isNotBlank() && it.activityName.isNotBlank() }
        .distinctBy { it.componentKey }
        .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
        .toList()
}
```

- [ ] **Step 4: Verify GREEN**

Run the ordering tests. Expected: all tests PASS.

### Task 6: Build the installed-app grid and launch flow

**Files:**
- Create: `app/src/main/java/com/example/tvlauncherdemo/apps/InstalledApp.kt`
- Create: `app/src/main/java/com/example/tvlauncherdemo/apps/InstalledAppRepository.kt`
- Create: `app/src/main/java/com/example/tvlauncherdemo/apps/AppListAdapter.kt`
- Create: `app/src/main/java/com/example/tvlauncherdemo/apps/AppListActivity.kt`
- Create: `app/src/main/res/layout/activity_app_list.xml`
- Create: `app/src/main/res/layout/item_installed_app.xml`
- Create: `app/src/main/res/drawable/bg_app_item.xml`
- Create: `app/src/main/res/drawable/ic_default_app.xml`

- [ ] **Step 1: Implement the package query repository**

Query `Intent(ACTION_MAIN).addCategory(CATEGORY_LAUNCHER)` using the API-appropriate flags. Convert valid results to `AppDescriptor`, normalize with `AppOrdering`, then load the matching icon with a fallback drawable. Return:

```kotlin
data class InstalledApp(
    val descriptor: AppDescriptor,
    val icon: Drawable,
)
```

Catch metadata errors per item so one broken package cannot fail the list.

- [ ] **Step 2: Create the app-list states**

`activity_app_list.xml` contains a title, centered progress indicator, `RecyclerView`, and centered empty-state text. Only one of loading, content, or empty is visible after each state transition.

- [ ] **Step 3: Create the focusable grid item**

The item contains an icon and a two-line ellipsized label. Its focus selector uses a white stroke, and `AppListAdapter` adds the same short scale/elevation animation as the home cards.

- [ ] **Step 4: Load applications off the main thread**

In `AppListActivity`, use a single-thread executor for `repository.loadLaunchableApps()` and post results through a main-thread `Handler`. Ignore callbacks after destruction and always shut down the executor in `onDestroy`.

- [ ] **Step 5: Request initial focus**

After `adapter.submitList`/data replacement and layout, post a request to the first visible item. If the list is empty, make the empty-state view focusable so D-pad focus is not lost.

- [ ] **Step 6: Launch the selected app safely**

Create an explicit `ComponentName(packageName, activityName)` intent with `ACTION_MAIN`, `CATEGORY_LAUNCHER`, and `FLAG_ACTIVITY_NEW_TASK`. Protect confirmation with `RepeatActionGuard`; catch `ActivityNotFoundException` and `SecurityException`, show `app_launch_failed`, and reset the guard in `onResume`.

- [ ] **Step 7: Compile the full flow**

Run `:app:assembleDebug`.

Expected: BUILD SUCCESSFUL and APK created at `app/build/outputs/apk/debug/app-debug.apk`.

### Task 7: Documentation and full verification

**Files:**
- Create: `README.md`
- Modify tests or source only if verification reveals a directly related defect.

- [ ] **Step 1: Write README**

Document JDK/SDK expectations, `assembleDebug` and `testDebugUnitTest` commands, APK path, ADB install command, remote controls, the 4+5 home behavior, app launch behavior, and explicit non-goals.

- [ ] **Step 2: Run all JVM tests**

Run:

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

Expected: BUILD SUCCESSFUL with zero failed tests.

- [ ] **Step 3: Run a clean Debug build**

Run:

```powershell
.\gradlew.bat :app:clean :app:assembleDebug
```

Expected: BUILD SUCCESSFUL and a fresh non-empty `app-debug.apk`.

- [ ] **Step 4: Check for an attached Android device**

Run:

```powershell
adb devices
```

If an authorized device/emulator is present, install with `adb install -r app\build\outputs\apk\debug\app-debug.apk`, launch `com.example.tvlauncherdemo/.MainActivity`, and execute the device checklist below. If none is present, report device checks as not run.

- [ ] **Step 5: Execute the device checklist when possible**

Verify landscape launch, visible 4+5 cards, all nine reflections, default focus, every focus transition, all nine confirmation-key entry points, app-grid scrolling, app launch, return focus, empty state where reproducible, and no duplicate navigation under rapid confirm presses.

- [ ] **Step 6: Inspect final artifacts**

Confirm APK size is greater than zero, list test report location, and ensure no absolute local paths or secrets appear in source or README.
