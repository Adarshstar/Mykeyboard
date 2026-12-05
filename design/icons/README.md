# TASP custom icons

Source of truth for **runtime** is Android Vector Drawable XML under:

`app/src/main/res/drawable/ic_tasp_*.xml`

Each file is pathData-equivalent to an SVG `<path d="..."/>` on a 24×24 viewBox,
stroke 1.75, round caps/joins, no fill. Tint is applied in Kotlin (`TaspIcons`).

## Mapping

| Slot | File | Meaning |
|------|------|---------|
| 0 | ic_tasp_clipboard.xml | System clipboard paste |
| 1 | ic_tasp_bolt.xml | Vault cycle paste |
| 2 | ic_tasp_undo.xml | Undo |
| 3 | ic_tasp_mic.xml | Voice |
| 4 | ic_tasp_onehand.xml | One-hand / floating |
| 5 | ic_tasp_settings.xml | Open app settings |

Equivalent SVG skeleton:

```svg
<svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24"
     fill="none" stroke="#0F172A" stroke-width="1.75"
     stroke-linecap="round" stroke-linejoin="round">
  <!-- path d="..." from vector pathData -->
</svg>
```
