# TV Launcher Visual Redesign Design

## Goal

Redesign the existing TV launcher demo so it resembles a restrained projector launcher instead of a grid of saturated placeholder tiles. Preserve the existing D-pad behavior and the rule that confirmation from any home card opens `All Apps`.

## Approved visual direction

- Use a deep-blue radial background with a subtle center glow and darker edges.
- Remove the large `Home` heading and instruction line.
- Keep the upper-left area empty. Put static USB/Wi-Fi indicators plus live English date and time at the upper-right.
- Use four fixed brand cards: Netflix, YouTube, Google Play, and Chrome. Each uses a recognizable logo, a restrained brand-colored surface, and a translucent title strip.
- Only the four brand cards have reflections. A reflection occupies its own 28-36dp clipped band, begins at low opacity, fades quickly to transparent, and ends at least 24dp before the function row.
- Use five uniform dark translucent function cards with consistent white line icons for Keystone, Miracast, Signal Source, My Apps, and Settings. Function cards have no reflections.
- Focus uses a 1.05 scale, 2-3dp white outline, restrained blue-white elevation/glow, and about 150ms animation without changing layout bounds.
- Redesign `All Apps` with the same background and status area, six columns, icon-led compact tiles, and reduced unused space.
- Use English UI labels throughout.

## Definition of the reported overlap

The old top-card reflection extended into the same vertical region as the five function cards. Mirrored letters and colors remained visible behind and between those cards, so the two rows competed for the same visual space. Bottom-card reflections were also clipped near the screen edge. The redesign removes the second-row reflections and gives the first-row reflection a dedicated clipped band and clearance.

## Interaction constraints

- Keep the existing deterministic 4+5 focus graph and last-focus restoration.
- Keep `DPAD_CENTER`, `ENTER`, and `NUMPAD_ENTER` opening `All Apps` from every home card.
- Keep installed-app discovery and app launching unchanged except for presentation density.
- Time and date are live; USB and Wi-Fi indicators are decorative and require no new permissions.

## Acceptance criteria

1. At 1280x720 and 1920x1080 landscape, no reflected content intersects or appears behind the function row.
2. All four brand logos are recognizable without letter abbreviations such as `YT`, `PS`, or `WEB`.
3. The five function cards share one palette and icon system.
4. Every home card remains reachable and opens `All Apps` on confirmation.
5. `All Apps` uses six columns and retains focus, scrolling, launching, empty-state, and back behavior.
6. Unit tests and Debug build pass; emulator screenshots confirm the home and app-list layouts.

