# TASP Lattice — Design Language

**Stitch project:** [`5388272751134141500`](https://stitch.google.com/projects/5388272751134141500)  
**System name:** TASP Lattice  
**Screens generated:** Home (`df1f9d21679548b684bf1d4792603d9b`), Setup (`2152f48b1fbc4a168dfc38de5146c8c6`), Settings (`36d61dcb7a7d4c9fb1022698546c99c3`)

## Brand

Laboratory instrument aesthetic — quiet, precise, expensive utility.  
Warm paper canvas, machined steel plate, single indigo accent.  
No gradients, glass, neon, emoji chrome, purple-gold marketing.

## Color (locked)

| Token | Hex | Use |
|-------|-----|-----|
| Background | `#F3F1EC` | App canvas (warm paper) |
| Surface | `#FFFEFB` | Cards, sheets |
| Plate | `#E4E7ED` | Keyboard chrome, inactive chips |
| Ink | `#12141A` | Primary text, icons |
| Secondary | `#5C6570` | Captions, section labels |
| Tertiary | `#8B939E` | Hints |
| Accent | `#3D3BFF` | Primary buttons, active toggles only |
| AccentWash | `#3D3BFF` @ 8% | Soft selection |
| Hairline | `#12141A` @ 8% | Borders |
| OnAccent | `#FFFEFB` | Text on primary button |
| Success | `#0F7A4D` | Ready states |

## Type

- Display / title: 28–30sp, weight 600, ink, tight tracking
- Body: 15sp, ink
- Section: 12–13sp, secondary, slight letter-spacing
- Font target: system sans / IBM Plex Sans character (Compose: default sans)

## Space & radius

- Screen pad: 20dp
- Section gap: 20dp (home), 12dp (settings density)
- Card radius: 16dp
- Control radius: 12dp
- Chips: pill
- Min touch: 48dp
- 4dp baseline rhythm

## Components

- **Primary button:** Accent fill, OnAccent text, 12dp radius, 48dp min height
- **Secondary button:** Surface + hairline, ink text
- **Card:** Surface, hairline 1dp, 16dp pad, no shadow
- **List row:** 52dp min, inset hairline
- **Toggle active:** Accent
- **Icons:** Monoline stroke vectors only (`ic_tasp_*`)

## IME chrome

Plate `#E4E7ED`, key faces Surface/white, pressed AccentWash, labels Ink.
