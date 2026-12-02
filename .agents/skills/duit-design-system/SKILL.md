---
name: duit-design-system
description: Use when building or changing any duit. Android UI. Locked rules for the four themes (Candy Bubble, Pure, Verde., Mono.) and the Verde. tokens and component specs from the approved mockup.
---

# duit. design system

The approved "duit. — Verde." mockup is the visual source of truth for Verde. It overrides generic advice.

## Themes
- `VisualTheme` enum (stored by name in DataStore): `CANDY_BUBBLE`, `LIQUID_GLASS` ("Pure"), `VERDE`, `MONO` (v12).
- `VisualTheme.isMatte` = Verde or Mono: solid matte material, editorial type, bento layouts. Use it for structure; never `== VERDE`.
- Matte accent colours come from `LocalMatteTokens` (`accent/onAccent/inkFill/onInkFill/track/softBar*`), never `VerdePalette` in components.
- `VisualTheme.isClean` = Pure or Verde: no stickers, tilts or decor bubbles. Use it for layout and structure checks.
- Optical glass (blur, backdrop, rims, refraction, Glass Intensity) is Pure-only. Check `== LIQUID_GLASS` for that.
- Verde forces `LocalGlassIntensity = SUBTLE`, so shared Pure layouts render as solid flat surfaces.
- Never remove Candy or Pure styling when adding Verde. Business logic and state are shared; only presentation differs.

## Verde. tokens (`core/ui/theme/VerdeTheme.kt`)
| Role | Light | Dark |
|---|---|---|
| Background | #EBEEDD | #151A0F |
| Card | #F7F8F0 | #30392A |
| Subtle / track | #E3E8D2, muted olive #C5CFAB | #252C1F |
| Primary text | deep olive #1B2414 | #F8F9F5 |
| Secondary text | #5E6A4C | #B5BDA9 |
| Accent | lime #CCFF00 (fill only, ink #1B2414) | lime #CCFF00 |
| Primary action | deep olive pill, card-coloured ink | lime pill, deep olive ink |
| Income / expense / warning | #3D6B0F / #B4472C / #8A6100 | lime / #FF9B85 / #F2C94C |

Lime is never text on light surfaces. All text pairs meet WCAG AA 4.5:1 (see `VerdeThemeTest`).

## Mono. tokens (`core/ui/theme/MonoTheme.kt`, v12)
- Light: background #F4F4F4, card #FFFFFF, subtle #E8E8E8, ink #0A0A0A, muted #555555. Dark: #000000 / #151515 / ink #F7F7F7 / muted #A8A8A8.
- Accent = ink (black on light, white on dark). Money status keeps deep desaturated green/red. System sans, Black-weight headings, 6-16dp radii, no shadows.
- Contrast verified in `MonoThemeTest`.

## Typography
- Family `VerdeFamily` = Plus Jakarta Sans (OFL 1.1, `res/font/plus_jakarta_sans.ttf`, variable 200-800).
- Amounts always use `fontFeatureSettings = "tnum"`. Use `SpatialTheme.typography` tokens, never ad-hoc sizes.

## Components (`core/ui/components/VerdeComponents.kt`)
- Cards: 24dp (`radiusLg`), hero 28dp (`radiusXl`), flat, hairline divider border, no shadow.
- Buttons and chips: full pills. Selected chip = lime fill + deep olive ink.
- `VerdePillButton` (Dark / Lime / Soft), `VerdeIconButton` (40dp circle in a 48dp target).
- Navigation (all themes, v11.1.1): the original `PrismaticFloatingBottomBar`, with 4 labelled tabs and a separate Quick Action button on the right. Never put the + in the centre. Verde styling: matte capsule with a hairline edge, lime selected pill, lime circle +.
- `VerdeBalanceHeroCard`: total balance, weekly bars (Mon-Sun, today strong), Safe to Spend row, Income / Expense pills.
- Widgets: `bg_widget_*_verde_*` flat cards, no illustrations, lime bars.

## Verde. material (v11.1.1)
- Its own matte material, not green Pure: `LiquidGlassPanelBox` is flattened for VERDE (no sheen, rim, glint, bloom or shadow; hairline divider border).
- Editorial type: hero 44sp, large 34sp, card 22sp figures (tnum), screen headings 30sp ExtraBold.
- Bento tiles for paired metrics (Home: Protected savings | Reserved this cycle) instead of nested rows.

## Touch feedback
- `LocalIndication` = `DuitPressIndication` (set in `DuitTheme`): scale + dim inside the element's own bounds, plus a focus ring. Never add `ripple()` or `clickable` ripples that draw rectangles. Material components keep their own shape-clipped ripples.

## Rules
- Money is `Long` sen. Never show demo values in production UI; previews use the real snapshot with privacy masking.
- 48dp touch targets, TalkBack labels on icon-only controls, respect `rememberReducedMotionEnabled()`.
- Motion: `prismaticSpring` / `prismaticTween` (snap under Reduce Motion). Haptics via `rememberDuitHaptic()`.
- No blur, glass or heavy gradients in Verde.
