# TFT Companion (clean rebuild)

Monorepo with a strict split between data production and the Android app:

```
pipeline/    Python: fetch -> normalize -> validate (Pydantic v2) -> export
data-dist/   Static output: manifest.json, comps.min.json, items.min.json
android/     Kotlin + Jetpack Compose (Material 3) app
.github/     update_meta.yml refreshes data-dist every 6 hours
```

## Status

- **Stage 1 — done:** JSON schema + Pydantic v2 validators (fail-fast:
  tier `S|A|B|C|X`, star `1..3`, `cell_index` `0..27`, max 3 items/unit,
  unique board cells, item cross-references), minified export with a
  sha256 `manifest.json`, and the matching Kotlin models
  (`kotlinx.serialization`).
- **Stage 2 — done, UI overhauled to TFTAcademy mobile 1:1:** pitch black
  `#000000` + gold `#FACC15`, charcoal cards `#121214`/`#262629`, tier boxes
  (S `#E11D48`, A `#F97316`, B `#EAB308`, C `#A3E635`, X `#22D3EE`) with
  colored header bars, 4 pill tabs (Comps/Items/Augments/BIS), filter pill
  bar, list/grid toggle. Comps = 3-column grid of big carry hexagons
  (cost border, tier badge, trait badge); detail opens as a full-screen
  modal (variation dropdown, hero banner with tier watermark, augments,
  tips, units strip, early units, 4x7 hex positioning board with clipped
  portraits + gold Show names toggle, flex units, stage-by-stage cards).
  Items/Augments tiers are UI-layer mock derivations (item usage across
  comps; required/hero augment catalog) until Stage 3 sync; BIS is derived
  from real 3-item units grouped by cost. State hoisted in
  `TierListState` so the overlay can reuse it verbatim.
- **Stage 3 — done:** Room database (comps/items/sync_meta, seeded from
  bundled assets on first launch) + manifest sync manager (Ktor: fetch
  `manifest.json`, compare sha256, download only changed datasets, verify
  hashes before storing; failures keep the offline cache). Sync base URL
  is `SyncManager.DEFAULT_BASE_URL` — point it at the real repo's
  `data-dist/` once pushed.
- **Stage 4 — done:** floating overlay (`OverlayService` foreground
  service + `OverlayWindowManager`): drag handle, corner resize grip,
  minimize to a draggable gold hex bubble, bounds clamping including
  display-cutout insets, `OverlayStateHolder` (position ratios + shared
  `TierListState`) so rotation/minimize never reset scroll or geometry,
  `FLAG_NOT_FOCUSABLE` by default with keyboard focus only while the
  search field is focused. Launched from the in-app "Floating Overlay"
  button (requests draw-over-apps permission first).

## Pipeline

```bash
cd pipeline && pip install .
tft-pipeline --source input/legacy-data.json --out ../data-dist --set-version 19
# or: tft-pipeline --source https://example.com/meta.json --out ../data-dist
```

Input shapes: the legacy tier-list export (`{tiers, guides}`, seeded at
`pipeline/input/legacy-data.json`, Set 19 patch 19.1b, 40 tiered comps)
or already-normalized `{comps, items}`. Untiered sub-comp variants are
not exported. `updated_at` in the manifest only moves when a dataset
hash changes, so scheduled runs stay commit-quiet.

Tests: `PYTHONPATH=pipeline/src python -m unittest discover pipeline/tests`

## Android

Open `android/` in Android Studio (AGP 8.5.2, Kotlin 2.0.20, compileSdk
34, minSdk 24). First launch seeds Room from the bundled datasets in
`app/src/main/assets/` (copies of `data-dist/*.min.json` plus unit/item/
augment/trait icons), then manifest sync keeps it fresh. Icons referenced as
relative paths decode from assets; absolute URLs load through Coil, so
moving icons to a CDN later is a data change, not a code change.
