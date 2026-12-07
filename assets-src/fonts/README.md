# Fonts

Two small, subsetted fonts ship in the APK:

| File | Source | Instance | Subsetted size |
|---|---|---|---|
| `res/font/fredoka.ttf` | Fredoka variable | weight 600 (SemiBold) | 68 KB |
| `res/font/nunito.ttf` | Nunito variable | weight 400 (Regular) | 28 KB |

The variable originals are kept here for reproducibility. They are subsetted to Latin,
common punctuation and the rupee sign (U+20B9); emoji fall back to the system emoji font.

## Rebuild the subsets

```bash
python -m pip install fonttools

python - <<'PY'
from fontTools.ttLib import TTFont
from fontTools.varLib.instancer import instantiateVariableFont

for src, wght, out in [
    ("Fredoka.ttf", 600, "Fredoka-SemiBold.ttf"),
    ("Nunito.ttf", 400, "Nunito-Regular.ttf"),
]:
    font = TTFont(src)
    instantiateVariableFont(font, {"wght": wght}, updateFontNames=True).save(out)
PY

pyftsubset Fredoka-SemiBold.ttf \
  --output-file=../../app/src/main/res/font/fredoka.ttf \
  --unicodes="U+0020-007E,U+00A0-00FF,U+2018-201D,U+2022,U+2026,U+20B9,U+2192,U+00B7,U+2605,U+2764" \
  --layout-features="kern,liga" --no-hinting --desubroutinize

pyftsubset Nunito-Regular.ttf \
  --output-file=../../app/src/main/res/font/nunito.ttf \
  --unicodes="U+0020-007E,U+00A0-00FF,U+2018-201D,U+2022,U+2026,U+20B9,U+2192,U+00B7,U+2605,U+2764" \
  --layout-features="kern,liga" --no-hinting --desubroutinize
```

If you swap in another display/body pair, keep both files under ~80 KB and confirm the rupee
sign and any language-specific glyphs you need are in the subset.

## Licence

Both families are licensed under the SIL Open Font License 1.1. The full texts are in
`OFL-Fredoka.txt` and `OFL-Nunito.txt`.
