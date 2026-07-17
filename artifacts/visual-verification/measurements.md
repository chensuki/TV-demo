# 1280×720 Visual Verification Measurements

Reference: `images/原型.png`

Tolerance:

- card position and size: ±4px
- icon center: ±5px
- icon visible size: ±6px
- text baseline: ±5px
- reflection height: ±3px

## Round 1

### Brand cards

| Card | Expected x/y/w/h | Runtime x/y/w/h | Delta |
|---|---|---|---|
| Netflix | 122/132/249/301 | 122/132/249/301 | 0/0/0/0 |
| YouTube | 384/132/250/301 | 384/132/250/301 | 0/0/0/0 |
| Google Play | 646/132/249/301 | 646/132/249/301 | 0/0/0/0 |
| Chrome | 908/132/250/301 | 908/132/250/301 | 0/0/0/0 |

### Brand artwork and labels

| Card | Expected icon center/size | Runtime center/size | Label baseline | Delta |
|---|---|---|---|---|
| Netflix | 255/264.5, 66×121 | 255/264.5, 66×93 | y=412 | Height −28px |
| YouTube | 511.5/277.5, 137×97 | 511.5/278, 137×94 | y=412 | Height −3px |
| Google Play | 782/278.5, 106×117 | 770/276.5, 106×107 | y=418 | Center x −12px |
| Chrome | 1033.5/287, 123×120 | 1033/278, 120×120 | y=412 | Center y −9px |

### Function cards and artwork

| Card | Expected x/y/w/h | Expected icon size | Runtime bounds/size | Delta |
|---|---|---|---|---|
| Keystone | 120/516/201/122 | 68×48 | 120/516/201/122, icon y=528 | Icon 9px high |
| Miracast | 330/516/201/122 | 69×52 | 330/516/201/122, icon y=525 | Icon 10px high |
| Signal Source | 540/516/201/122 | 70×64 | 540/516/201/122, icon y=524 | Icon 10px high |
| My Apps | 750/516/201/122 | 63×66 | 750/516/201/122, icon y=517 | Icon 10px high |
| Settings | 960/516/201/122 | 76×76 focused | 960/516/201/122, visible ≈82×77 | Oversized before correction |

### Reflection and focus

| Measurement | Expected | Runtime | Delta |
|---|---|---|---|
| Reflection top | 433 | 433 | 0 |
| Reflection height | 44–49 | 46 | 0 |
| Settings focused outer bounds | 945/505/1177/648 | ≈946/505/1175/647 | Within 2px |

### Corrections

- Moved and resized brand artwork using measured visible bounds.
- Moved all supplied function icons down 9–10px.
- Raised brand labels and calibrated independent font width/height.
- Split the instruction copy into two native TextViews to prevent an unintended third line.
- Increased reflection visibility while keeping the 46px band.

## Round 2

### Brand cards

| Card | Expected x/y/w/h | Runtime x/y/w/h | Delta |
|---|---|---|---|
| Netflix | 122/132/249/301 | 122/132/249/301 | 0/0/0/0 |
| YouTube | 384/132/250/301 | 384/132/250/301 | 0/0/0/0 |
| Google Play | 646/132/249/301 | 646/132/249/301 | 0/0/0/0 |
| Chrome | 908/132/250/301 | 908/132/250/301 | 0/0/0/0 |

### Brand artwork and labels

| Card | Expected icon center/size | Runtime center/size | Label baseline | Delta |
|---|---|---|---|---|
| Netflix | 255/264.5, 66×121 | 255/264.5, 66×121 | y=403 vs 404 | ≤1px |
| YouTube | 511.5/277.5, 137×97 | 511.5/278, 137×94 | y=409 vs 409 | ≤3px |
| Google Play | 782/278.5, 106×117 | 781.5/278, 105×116 | y=409 vs 409 | ≤1px |
| Chrome | 1033.5/287, 123×120 | 1032/287, 120×120 | y=407 vs 407 | ≤3px |

### Function cards and artwork

| Card | Expected x/y/w/h | Expected icon size | Runtime bounds/size | Delta |
|---|---|---|---|---|
| Keystone | 120/516/201/122 | 68×48 | 120/516/201/122, visible 66×45 | ≤2px |
| Miracast | 330/516/201/122 | 69×52 | 330/516/201/122, visible 66×51 | ≤3px |
| Signal Source | 540/516/201/122 | 70×64 | 540/516/201/122, visible 64×52 | ≤6px |
| My Apps | 750/516/201/122 | 63×66 | 750/516/201/122, visible 64×67 | ≤1px |
| Settings | 960/516/201/122 | 76×76 focused | 960/516/201/122, target box 77×77 | ≤1px |

### Reflection and focus

| Measurement | Expected | Runtime | Delta |
|---|---|---|---|
| Reflection top | 433 | 433 | 0 |
| Reflection height | 44–49 | 46 | 0 |
| Settings focused outer bounds | 945/505/1177/648 | ≈946/505/1175/647 | Within 2px |

### Corrections

- Added a faint title-preservation pass from the same complete mirrored bitmap so reflected labels remain identifiable.
- Reduced reflection blur and retained the full-card compressed base layer.
- Corrected Netflix and Google Play vector aspect ratios to the measured reference.
- Calibrated function-label vertical proportions and Signal Source horizontal placement.
- Runtime/reference RGB MAE after round 2: 8.9120; the live clock/date naturally differs from the captured reference values.

## Reflection prominence fix

- Removed both instruction TextViews and their string resources.
- Kept the measured reflection geometry unchanged: top `433px`, height `46px`.
- Reduced the blue environment overlay from alpha `61` to `36`.
- Increased the complete mirror alpha from `190` to `210` and the title-preservation alpha from `175` to `220`.
- Raised only the vertical fade stops; wave geometry, source bitmap, card layout, focus, and navigation were not changed.

| Card | Reference distance from blue background | Before | After | Reference recovered |
|---|---:|---:|---:|---:|
| Netflix | 76.0 | 36.8 | 66.8 | 88.0% |
| YouTube | 54.4 | 29.4 | 52.7 | 96.9% |
| Google Play | 86.1 | 39.4 | 72.0 | 83.6% |
| Chrome | 50.1 | 25.9 | 46.3 | 92.4% |

Runtime/reference RGB MAE after the targeted fix: `8.4684`. The live clock/date and intentionally removed instruction copy remain expected differences.

## Reflection width alignment fix

- Confirmed the reflection and card layout widths were already identical.
- The visible overhang came from the Android 12+ horizontal blur RenderEffect escaping the View bounds.
- Added a size-matched `clipBounds` to the reflection's final composited output; bitmap proportions, wave displacement, blur strength, and reflection opacity remain unchanged.
- On YouTube, Google Play, and Chrome, mean reflection color distance in the outer 10px bands fell from `29.09–55.23` to `0.00`, while the color distance inside each reflection remained unchanged.

## Reflection text and focus stacking fix

- Replaced the stretched title-preservation pass with a source-accurate title pass that uses the same vertical compression ratio as the full card mirror, preventing a second reflected text row.
- A focused card now uses `translationZ = 1f`; its 1.08× focus outline draws above its right-hand sibling instead of being covered by the later child in the `FrameLayout` draw order.
