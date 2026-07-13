# Reference-Parity Launcher Implementation Plan

> Execute inline on the existing `main` branch. Do not create a worktree.

**Goal:** Match the supplied Android TV Launcher reference, especially its complete animated water reflections, focus layering, all-apps entry rules, and TV app discovery.

**Architecture:** Keep the existing two-Activity XML/View project. Split each brand card into a content layer and a separate focus-border overlay. `WaterReflectionView` caches a full-card mirrored bitmap only when content changes, then applies allocation-free strip displacement and a gradient mask during drawing. A small input policy owns MENU/My Apps behavior, while the repository merges phone/tablet and TV launcher categories.

**Tech Stack:** Kotlin, Android Canvas, ValueAnimator, XML Views, PackageManager, JUnit 4, AndroidX device tests.

### Task 1: Lock behavior with failing tests

- [x] Add tests for full-card reflection geometry and phase-dependent bounded wave offsets.
- [x] Add tests for global MENU and My Apps-only confirmation behavior.
- [x] Add tests requiring both LAUNCHER and LEANBACK_LAUNCHER discovery categories.
- [x] Run focused tests and record the expected red state.

### Task 2: Implement the reflection and card layers

- [x] Separate `CardContent`, `FocusBorder`, and `WaterReflectionView` in the card layout.
- [x] Capture and vertically compress the complete card into a reusable mirrored bitmap.
- [x] Draw the cached reflection with a slow phase animation, gradient fade, filtered softness, and a preallocated bitmap mesh without per-frame object allocation.
- [x] Start animation only for the focused card and stop it on blur, pause, or detach.

### Task 3: Correct app-list navigation and discovery

- [x] Route non-repeated MENU down events from every home focus to all apps.
- [x] Route confirm/click only from My Apps and retain debounce protection.
- [x] Query, merge, deduplicate, sort, and launch LAUNCHER plus LEANBACK_LAUNCHER activities.

### Task 4: Verify reference parity

- [x] Run all unit and device tests plus a clean Debug build.
- [x] Deploy and verify all nine MENU paths and the My Apps confirm path.
- [x] Compare timed screenshots to prove focused reflection animation and unfocused stability.
- [x] Capture and inspect 720P and 1080P layouts for reference similarity and non-overlap.
- [x] Review the final diff and commit the verified result to `main`.
