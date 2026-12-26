---
name: "Academic Graph Lab — iOS"
description: "An iOS-inspired scientific instrument design system pairing crisp grouped surfaces, cobalt accents, and tabular monospace readouts."
---

## Overview

Academic Graph Lab is a mobile mathematical graphing and scientific exploration studio designed for students, educators, and engineers. Inspired by native iOS productivity and graphing instruments, the interface prioritizes clarity, effortless one-handed reachability, and immediate visual feedback. The design style blends **Minimalism** with **Tactile iOS Grouped Surfaces**: generous breathing room, crisp hairline dividers, frosted floating controls, and a distraction-free coordinate canvas that keeps the mathematics front and center.

## Colors

The palette anchors on a deep cobalt primary (`#004E9F`) paired with crisp white elevated cards (`#FFFFFF`) over a cool alabaster grouped background (`#F9F9FF`), evoking a high-precision scientific instrument. A warm amber-coral tertiary (`#883700`) highlights trace crosshairs and secondary curves without competing with the primary plot.

- **Primary:** Deep Cobalt for active controls, primary curve strokes, and focus states.
- **Secondary:** Slate Steel for supporting chips, angle-mode pills, and subtle metadata.
- **Tertiary:** Amber-Coral for interactive trace crosshairs, coordinate dots, and secondary comparison curves.
- **Surfaces:** Cool alabaster background with pure white inset grouped cards and subtle hairline outlines.

```yaml
colors:
  light:
    primary: "#004E9F"
    on-primary: "#FFFFFF"
    primary-container: "#0066CC"
    on-primary-container: "#DFE8FF"
    secondary: "#495F87"
    on-secondary: "#FFFFFF"
    secondary-container: "#B9CFFD"
    on-secondary-container: "#425880"
    tertiary: "#883700"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#AF4900"
    on-tertiary-container: "#FFE3D6"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FFDAD6"
    on-error-container: "#93000A"
    background: "#F9F9FF"
    on-background: "#191C22"
    surface: "#F9F9FF"
    surface-dim: "#D8D9E2"
    surface-bright: "#F9F9FF"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#F2F3FC"
    surface-container: "#ECEDF6"
    surface-container-high: "#E6E8F1"
    surface-container-highest: "#E1E2EB"
    on-surface: "#191C22"
    surface-variant: "#DEE2F1"
    on-surface-variant: "#414753"
    outline: "#727784"
    outline-variant: "#C1C6D5"
    inverse-surface: "#2E3037"
    inverse-on-surface: "#EFF0F9"
    inverse-primary: "#AAC7FF"
  dark:
    primary: "#AAC7FF"
    on-primary: "#002F65"
    primary-container: "#0066CC"
    on-primary-container: "#DFE8FF"
    secondary: "#B0C7F5"
    on-secondary: "#183055"
    secondary-container: "#334970"
    on-secondary-container: "#A2B9E6"
    tertiary: "#FFB692"
    on-tertiary: "#562000"
    tertiary-container: "#AF4900"
    on-tertiary-container: "#FFE3D6"
    error: "#FFB4AB"
    on-error: "#690005"
    error-container: "#93000A"
    on-error-container: "#FFDAD6"
    background: "#10131A"
    on-background: "#E1E2EB"
    surface: "#10131A"
    surface-dim: "#10131A"
    surface-bright: "#363940"
    surface-container-lowest: "#0B0E14"
    surface-container-low: "#191C22"
    surface-container: "#1D2026"
    surface-container-high: "#272A31"
    surface-container-highest: "#32353C"
    on-surface: "#E1E2EB"
    surface-variant: "#414753"
    on-surface-variant: "#C1C6D5"
    outline: "#8B919E"
    outline-variant: "#414753"
    inverse-surface: "#E1E2EB"
    inverse-on-surface: "#2E3037"
    inverse-primary: "#005CBA"
```

## Typography

Typography pairs **Mulish** for clean, iOS-inspired large navigation titles and card headings, **Instrument Sans** for neutral, highly legible interface copy, and **Source Code Pro** for mathematical expressions, axis tick labels, and tabular coordinate readouts. All numerical readouts use `tabular-nums` so values never jitter during pan, zoom, or trace scrubbing.

```yaml
typography:
  display-lg:
    fontFamily: "Mulish"
    fontSize: 36px
    fontWeight: 700
    lineHeight: 42px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Mulish"
    fontSize: 30px
    fontWeight: 700
    lineHeight: 36px
    letterSpacing: -0.4px
  headline-lg:
    fontFamily: "Mulish"
    fontSize: 24px
    fontWeight: 700
    lineHeight: 30px
    letterSpacing: -0.25px
  headline-md:
    fontFamily: "Mulish"
    fontSize: 20px
    fontWeight: 600
    lineHeight: 26px
    letterSpacing: -0.15px
  title-md:
    fontFamily: "Instrument Sans"
    fontSize: 17px
    fontWeight: 600
    lineHeight: 22px
    letterSpacing: -0.1px
  body-lg:
    fontFamily: "Instrument Sans"
    fontSize: 16px
    fontWeight: 400
    lineHeight: 24px
    letterSpacing: 0px
  body-md:
    fontFamily: "Instrument Sans"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0px
  label-lg:
    fontFamily: "Instrument Sans"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 18px
    letterSpacing: 0px
  label-md:
    fontFamily: "Instrument Sans"
    fontSize: 12px
    fontWeight: 600
    lineHeight: 16px
    letterSpacing: 0.2px
  label-sm:
    fontFamily: "Instrument Sans"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 14px
    letterSpacing: 0.2px
  mono-md:
    fontFamily: "Source Code Pro"
    fontSize: 15px
    fontWeight: 500
    lineHeight: 20px
    letterSpacing: 0px
  mono-sm:
    fontFamily: "Source Code Pro"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0px
```

## Layout & Spacing

The layout uses a **Fluid Mobile Grid** tuned for `390px` viewports with `16px` horizontal page margins and a strict `4px` base spacing unit. On the Home hub, grouped inset sections separate the active Graph Studio from upcoming modules. On the Graph Studio screen, the coordinate canvas occupies the full upper viewport while expression inputs, quick-math keys, and viewport controls anchor in a bottom-reachable iOS-style sheet.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 12px
  gutter-lg: 16px
  gutter-xl: 24px
  section: 28px
  page-margin: 16px
```

## Elevation & Depth

Hierarchy relies on **Tonal Layers & Hairline Outlines** in the iOS grouped-table tradition. Pure white cards (`surface-container-lowest`) sit cleanly on the cool alabaster canvas (`background`) with `1px` `outline-variant` hairlines and subtle ambient shadows only on floating overlays such as the coordinate trace pill and bottom expression dock.

## Shapes

Generous, continuous iOS-style corner radii soften technical density: `16px` for grouped cards and the bottom expression dock, `12px` for expression input rows, `8px` for quick-math keycaps, and `9999px` (pill) for segmented controls and trace readouts.

```yaml
rounded:
  sm: 8px
  DEFAULT: 12px
  md: 12px
  lg: 16px
  xl: 22px
  full: 9999px
```

## Motion & Micro-interaction

Motion is crisp, immediate, and spring-inspired. Interactive keycaps, segmented pills, and expression toggles respond within `120ms` using `transform` and `opacity` only—never animating layout properties—so pan, zoom, and trace scrubbing feel locked at 60/120fps.

```yaml
motion:
  state-change:
    duration: 120ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0.8, 0.2, 1)
  sheet-enter:
    duration: 240ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  sheet-exit:
    duration: 160ms
    delay: 0ms
    timingFunction: cubic-bezier(0.3, 0, 1, 1)
```

## Voice & Content Strategy

Copy is **concise, direct, and honest**. Headings use sentence case for labels and title case for screen titles. Action labels use clear verbs (*Plot*, *Reset View*, *Add Expression*, *Clear Trace*). Upcoming modules state their planned stage honestly without marketing fluff or fake interactivity. All numerical coordinates and ticks use `tabular-nums` with consistent decimal precision.

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Input Field** → `@components/input-field.html` — `input-field-text`, `input-field-icon`
- **Tabs** → `@components/tabs.html` — `tabs-horizontal`, `tabs-with-icon`
