# Android TV Launcher 1280×720 Reference Replica Design

## 1. Goal and authority

`images/原型.png` is the sole visual authority. The implementation must reproduce that image rather than reinterpret it through Material Design, modern Android TV conventions, or personal taste.

The page remains a native interactive Android UI. It must not use the reference screenshot as a full-screen background.

## 2. Current project findings

The existing application already has:

- nine native `ReflectiveCardView` instances;
- D-pad navigation and focus restoration;
- confirmation/click navigation from every home card to the installed-app list;
- real-time status text;
- four brand VectorDrawables;
- one reusable `WaterReflectionView`.

The current layout cannot meet the reference tolerance because it uses weighted horizontal `LinearLayout` rows, generic card dimensions, density-dependent dp values, a radial dark-blue background, a shared dark title strip, and one generic icon size.

The currently staged reflection change must not be preserved. It:

- does not compile because of an unavailable `PixelXorXfermode` import and numeric type errors;
- introduces caustics, foam, Fresnel, turbulence, strong multi-wave distortion, and a large reflection band;
- allocates gradients and color filters in drawing paths;
- contradicts the required short, weak reference reflection.

The currently staged Settings icon is a filled white gear and also contradicts the required outline resource.

## 3. Reference coordinate architecture

### 3.1 Logical canvas

The logical canvas is fixed:

- width: 1280
- height: 720

For any actual display:

```text
scale = min(actualWidth / 1280, actualHeight / 720)
offsetX = (actualWidth - 1280 * scale) / 2
offsetY = (actualHeight - 720 * scale) / 2
```

X and Y must use the same scale. Any uncovered area is filled with the same `#0200FB` background.

### 3.2 Native layout structure

The root remains a normal Activity view hierarchy:

```text
ReferenceScaleLayout
└── reference_canvas (1280×720 logical pixels)
    ├── instruction_text
    ├── LauncherStatusView
    ├── 4 × ReflectiveCardView (BRAND)
    └── 5 × ReflectiveCardView (FUNCTION)
```

`ReferenceScaleLayout` is a small custom `ViewGroup` with one fixed-size content child. It lays that child out at 1280×720, applies one uniform scale, and centers it. The child hierarchy remains native and interactive, so focus, D-pad, accessibility, and clicks continue to work.

## 4. Global visual tokens

The following colors replace the current gradient and generic tokens:

| Token | Value |
|---|---|
| `backgroundBlue` | `#0200FB` |
| `instructionText` | `#C262D8` |
| `statusText` | `#E9E8DF` |
| `netflixCard` | `#010005` |
| `youtubeCard` | `#47426A` |
| `googlePlayCard` | `#82DC80` |
| `chromeCard` | `#8B47D0` |
| `functionCardTop` | `#1080E6` |
| `functionCardBottom` | `#3496E8` |
| `functionForeground` | `#F4F4E9` |
| `focusInner` | `#F4F4EE` |
| `focusOuter` | `#172450` |

No background gradients, card gradients, shadows, glow, neon, glass, texture, or ripple are added.

## 5. Header and live status

The instruction copy is part of the reproduced page and remains in the upper-left area. It uses the reference wording and two-line break:

```text
注意： 1.倒影； 2.任意焦点可以跳转到全部已安装APPLIST里面； 3.做完看一下demo质量,
发一个演示视频
```

Its pink-purple color, baseline, and size are calibrated against the reference screenshot.

The status remains live rather than displaying the captured reference time:

- time pattern: `h:mm a`
- date pattern: `EEEE,MMMM d`
- locale: English, to preserve the visual format shown by the reference

The order is USB icon, Wi-Fi icon, time, then date. The current separator and date-before-time order are removed. Text uses `#E9E8DF` without glow.

## 6. Brand cards

### 6.1 Bounds

All four brand cards use:

- top: 132px
- height: 301px
- radius: 10–12px

Exact horizontal bounds:

| Card | Left | Width |
|---|---:|---:|
| Netflix | 122px | 249px |
| YouTube | 384px | 250px |
| Google Play | 646px | 249px |
| Chrome | 908px | 250px |

### 6.2 Content

The generic square icon box is removed for brand cards. Each card gets independent icon width, height, and center coordinates.

- Netflix: 89×125px, centered near `(246, 264)`. The existing vector is refined to include the narrow ribbon construction and three red depth levels. Label is `NETFLIX`, condensed bold, about 30px.
- YouTube: 137×94px, centered near `(509, 278)`. The red rounded body uses `#FF0808`; the white triangle is slightly right of geometric center. Label remains `YouTube`.
- Google Play: about 111×112px, centered near `(770, 277)`. The four color regions are refined to the specified values and retain the official directional geometry.
- Chrome: about 120×120px, centered near `(1033, 278)`. The three outer regions, off-white ring, and blue center retain the reference proportions.

All ImageViews use `fitCenter` and keep their aspect ratios. Brand cards do not use the existing `bg_home_title_strip`; labels sit directly over the card color near the bottom.

## 7. Function cards and provided resources

### 7.1 Bounds

Normal function-card geometry:

- top: 516px
- width: 201px
- height: 122px
- corner radius: 10px
- top region: 85px, `#1080E6`
- bottom region: 37px, `#3496E8`

Normal left positions:

```text
120, 330, 540, 750, 960
```

### 7.2 Icons

The transparent RGBA images in the project-root `drawable-nodpi/` directory are authoritative resources:

- `keystone.png`
- `Miracast.png`
- `Signal_source.png`
- `My_apps.png`
- `Settings.png`

They are copied into `app/src/main/res/drawable-nodpi/` with Android-valid lowercase names. They are not replaced with Material Icons and are not manually redrawn.

Target visible sizes:

| Icon | Approximate size |
|---|---|
| Keystone | 68×48px |
| Miracast | 69×52px |
| Signal Source | 70×64px |
| My Apps | 63×66px |
| Settings | 76×76px |

Labels use warm white, regular weight, no shadow, and a visual size around 22–24px.

## 8. Short reflection

The existing `WaterReflectionView` class is retained and rewritten. No duplicate reflection class is created.

### 8.1 Source and geometry

- Source: complete `card_content`, including background, brand icon, and label.
- Excluded: focus layers, parent layout, shadows, and other cards.
- The complete source bitmap is vertically flipped.
- The complete mirror is compressed to the card width and a 46px target height.
- The view height may be calibrated within 44–49px; the gap remains 0–2px.
- This deliberately compresses the full card, matching the reference. It does not crop the bottom 46px.

### 8.2 Appearance

- bitmap alpha: approximately 160, calibrated within 145–175;
- saturation: approximately 0.76;
- brightness: approximately 0.89;
- blue environment blend: `#0200FB` at approximately 24%;
- vertical DST_IN stops: 0.42, 0.33, 0.18, 0.07, 0.00;
- API 31+ blur: roughly 4px horizontal and 1.5px vertical;
- older API fallback: filtered bitmap with low-alpha ±1px horizontal samples.

The top 2–4px receives a weak contact transition, not a visible white line.

### 8.3 Wave

The reflection is blur-led, not wave-led:

```text
offsetX =
    sin(y * 0.12 + phase) * 0.8
    + sin(y * 0.035 - phase * 0.6) * 0.4
```

Strips are 1–2px. There is no random noise, caustic, foam, Fresnel layer, turbulence mask, wide horizontal fade, or high-definition water surface.

Only a focused brand card may animate its phase slowly. Because Settings is the initial focus, the initial reference screenshot remains effectively static.

## 9. Settings focus and interaction

Initial focus index changes from the first brand card to Settings.

Focused Settings behavior:

- scale: 1.08 in X and Y;
- duration: 150ms;
- interpolator: `DecelerateInterpolator`;
- approximate outer bounds: `(945, 505)` to `(1177, 648)`;
- 3px `#172450` outer stroke;
- 2–3px gap;
- 2px `#F4F4EE` inner stroke;
- border drawn outside content without resizing it.

There is no elevation shadow, glow, colored focus, or ripple.

The existing navigation behavior remains:

- D-pad moves among all nine cards;
- confirmation and click from every card opens the installed-app list;
- returning restores the last focused card.

## 10. State, capture, and performance

Brand-card content is captured only after bind or size/content changes. A wave animation updates only `phase` and invalidates the focused reflection.

No bitmap capture, source-view draw, Paint, Matrix, Shader, Random, or RenderEffect creation occurs in `onDraw`.

Activity pause stops reflection animation. Resume restores animation only if a brand card is focused. Detach cancels animation and clears bitmap references.

## 11. Error handling and compatibility

- If source dimensions are unavailable, capture is posted until layout is complete.
- If a reflection bitmap cannot be produced, the card remains visible and the reflection stays transparent.
- API 24–30 uses the lightweight blur fallback and must not crash.
- API 31+ reuses one RenderEffect.
- Non-16:9 screens use uniform scale and blue letterboxing rather than stretching.

## 12. Verification

### 12.1 Automated

- pure Kotlin tests for scale/offset geometry;
- tests for exact reference card bounds;
- reflection geometry tests for full-source compression, 1–2px strips, and bounded wave amplitude;
- focus tests for Settings as initial selection;
- existing all-card activation device regression;
- debug unit tests, connected Android tests, and APK assembly.

### 12.2 Visual

Verification uses a 1280×720, 160dpi Android TV emulator:

1. capture the running page;
2. normalize it to 1280×720;
3. generate a 50% overlay with `images/原型.png`;
4. generate a red-reference/cyan-runtime edge overlay;
5. measure card bounds, icon centers, label baselines, and reflection height;
6. correct in this priority order: layout, logos, reflection, function icons, typography, focus;
7. repeat for at least two correction rounds.

The final report includes screenshots, measured differences, build/test results, and the APK path.

## 13. Acceptance

The result is accepted only when:

- the background is solid `#0200FB`;
- card positions and sizes meet the stated 1280×720 tolerances;
- all four brand logos use the specified geometry and colors;
- all five provided function icons are used;
- Signal Source is the radio-wave resource and My Apps is the bag resource;
- reflections are complete compressed mirrors around 46px high and fade quickly;
- Settings owns initial focus and shows the double external frame;
- every element remains a native interactive View;
- D-pad and all-card confirmation continue to work;
- the second visual comparison round shows no unaddressed high-priority mismatch.
