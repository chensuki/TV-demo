# Water Reflection Repair Design

## Goal

Replace the current pre-rendered scanline-like reflection with a cached, full-scale vertical mirror that is distorted live by slow, depth-dependent water waves. Preserve recognizable titles and brand colors while fading and softening the reflection naturally.

## Root causes

- The full source card is scaled into the short reflection view, compressing text and icons vertically.
- Fixed 4 px strips and two pre-rendered frames create parallel scanlines and mechanical cross-fading.
- View alpha, per-strip alpha, and a baked bitmap mask compound into an overly dark result.
- The wave is regular and lacks stable noise.
- The source is rasterized to the view width and clipped at the same bounds, producing hard vertical edges.
- A 3 dp XML spacer prevents the card and water reflection from touching.

## Chosen design

`WaterReflectionView` captures only `card_content` when the bound content changes. It creates one vertically mirrored bitmap with the same width and height as the source; it does not scale the source into the reflection height. The shorter reflection view reveals the upper 42–48% of that full-size mirror, so the mirrored title retains its original size.

During drawing, cached adaptive strips sample the mirrored bitmap at a 1:1 vertical scale. Their horizontal offset combines two sine waves, stable coordinate-derived noise, and a depth factor. Only the focused card animates its phase, limiting live distortion to one view.

The distorted result is rendered into one `saveLayer`. Reusable vertical and horizontal `LinearGradient` masks are applied with `DST_IN`. Reusable paths draw a subtle phase-matched highlight and shadow at the waterline. API 31+ uses one cached horizontal-biased `RenderEffect`; older Android versions use low-alpha half-pixel side samples.

## Lifecycle and performance

- No bitmap, paint, matrix, shader, random generator, path, or rectangle is created in `onDraw`.
- Source capture happens only after bind/size/content refresh.
- Animation only updates `phase` and invalidates.
- Only the focused card animates; pause, detach, and focus loss stop it.
- The current project uses fixed `ReflectiveCardView` instances rather than a RecyclerView adapter, so lifecycle control remains in `ReflectiveCardView` and `MainActivity`.

## Acceptance checks

- Reflection touches the card and starts with a gently curved waterline.
- Mirrored title size matches the source title.
- Top strips are 1 px, middle strips 2 px, bottom strips 3 px, contiguous.
- Wave offsets are deterministic, multi-frequency, depth-dependent, and non-parallel.
- Top opacity remains readable and fades to zero at the bottom.
- Brand colors remain identifiable.
- Left and right edges fade over 3% rather than ending as a rectangle.
- API 24–30 remains functional and API 31+ uses cached asymmetric blur.

