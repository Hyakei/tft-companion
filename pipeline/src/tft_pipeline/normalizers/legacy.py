"""Normalize raw source data into the strict dataset shape.

Two input shapes are supported:

1. Legacy tier-list export (the seed committed at pipeline/input/):
   {"patch": "19.1b",
    "tiers": [["A", [["Ahri Alune", "set-19-ahri-alune"], ...]], ...],
    "guides": {"set-19-ahri-alune": {"style": ..., "board": [...],
               "pos": [[unit|null, ...] x7] x4, "iprio": [...], ...}}}
   Board units are [name, icon_file, [item_id, ...], cost]; positioning
   cells add a 5th element, the star level. Only comps that appear in the
   tier list are exported (untiered sub-comp variants stay out, matching
   the tier list the app renders).

2. Already-normalized data: {"comps": [...], "items": [...], ...} in the
   exact shape of validators.models — passed through untouched so a future
   fetcher can emit the target schema directly.

The output of this module is plain dicts; validators.models is what makes
them trustworthy.
"""

from __future__ import annotations

import re
from html.parser import HTMLParser
from typing import Any


def normalize(raw: dict[str, Any], set_version: str) -> tuple[dict, dict]:
    """Return (comp_dataset_dict, item_dataset_dict), unvalidated."""
    if "comps" in raw and "items" in raw:
        patch = str(raw.get("patch", ""))
        return (
            {"set_version": set_version, "patch": patch, "comps": raw["comps"]},
            {"set_version": set_version, "patch": patch, "items": raw["items"]},
        )
    if "tiers" in raw and "guides" in raw:
        return _normalize_legacy(raw, set_version)
    raise ValueError(
        "unrecognized source shape: expected legacy {tiers, guides} "
        "or normalized {comps, items}"
    )


# --------------------------------------------------------------------------
# Legacy shape
# --------------------------------------------------------------------------

def _normalize_legacy(raw: dict[str, Any], set_version: str) -> tuple[dict, dict]:
    patch = str(raw["patch"])
    guides: dict[str, Any] = raw["guides"]
    item_ids: set[str] = set()
    comps: list[dict[str, Any]] = []

    for tier, entries in raw["tiers"]:
        for display_name, slug in entries:
            guide = guides[slug]  # KeyError = source inconsistency, fail fast
            comps.append(_normalize_comp(slug, display_name, tier, guide, item_ids))

    items = [_catalog_item(item_id) for item_id in sorted(item_ids)]
    return (
        {"set_version": set_version, "patch": patch, "comps": comps},
        {"set_version": set_version, "patch": patch, "items": items},
    )


def _normalize_comp(
    slug: str, display_name: str, tier: str, guide: dict[str, Any], item_ids: set[str]
) -> dict[str, Any]:
    # Positioning grid gives each final-board unit its cell + star level.
    placement: dict[str, tuple[int, int]] = {}
    for row_index, row in enumerate(guide.get("pos", [])):
        for col_index, cell in enumerate(row):
            if cell:
                star = int(cell[4]) if len(cell) > 4 else 2
                placement[cell[0]] = (row_index * 7 + col_index, star)

    units = []
    for name, icon, items, cost in guide["board"]:
        cell_index, star = placement.get(name, (None, 2))
        units.append(_unit(name, icon, items, cost, star, cell_index, item_ids))

    carousel = []
    for item_id in guide.get("iprio", []):
        item_ids.add(item_id)
        carousel.append({"item_id": item_id})

    required_augment = guide["reqaug"][1] if guide.get("reqaug") else None
    return {
        "id": slug,
        "name": display_name,
        "tier": tier,
        "playstyle": guide.get("play", "Flex"),
        "units": units,
        "early_units": [_unit(*u[:4], 2, None, item_ids) for u in guide.get("early", [])],
        "flex_units": [_unit(*u[:4], 2, None, item_ids) for u in guide.get("flex", [])],
        "traits": [
            {"name": t[1], "count": int(t[2])} for t in guide.get("traits", [])
        ],
        "carousel_priority": carousel,
        "augment_priority": [required_augment] if required_augment else [],
        "required_augment": required_augment,
        "gameplan": _gameplan_bullets(guide.get("body", "")),
        "unlocks": [
            {"champion_name": u[0], "condition": u[3]}
            for u in guide.get("unlock", [])
        ],
        "team_code": guide.get("teamcode"),
    }


def _unit(name, icon, items, cost, star, cell_index, item_ids) -> dict[str, Any]:
    for item_id in items:
        item_ids.add(item_id)
    return {
        "champion_id": _slugify(name),
        "name": name,
        "cost": int(cost),
        "star": int(star),
        "image": f"units/{icon}",
        "items": [{"item_id": item_id} for item_id in items],
        "cell_index": cell_index,
    }


def _catalog_item(item_id: str) -> dict[str, Any]:
    return {
        "id": item_id,
        "name": _prettify_item_id(item_id),
        "image": f"items/{item_id}.webp",
        "is_component": "_Component_" in item_id,
    }


def _prettify_item_id(item_id: str) -> str:
    """DA_SpearOfShojin -> 'Spear Of Shojin'; DA_Component_TearOfTheGoddess
    -> 'Tear Of The Goddess'."""
    name = re.sub(r"^[A-Z]{2}_", "", item_id)
    name = name.replace("Component_", "")
    name = re.sub(r"(?<=[a-z0-9])(?=[A-Z])", " ", name)
    name = name.replace("_", " ")
    return name.strip()


def _slugify(name: str) -> str:
    return re.sub(r"[^a-z0-9]+", "-", name.lower()).strip("-")


class _GameplanParser(HTMLParser):
    """Turn guide HTML (<h4>Stage 2</h4><p>...</p>...) into bullet lines."""

    def __init__(self) -> None:
        super().__init__()
        self.bullets: list[str] = []
        self._tag: str | None = None
        self._text: list[str] = []
        self._heading = ""

    def handle_starttag(self, tag: str, attrs: Any) -> None:
        if tag in ("h4", "p", "li"):
            self._tag, self._text = tag, []

    def handle_data(self, data: str) -> None:
        if self._tag:
            self._text.append(data)

    def handle_endtag(self, tag: str) -> None:
        if tag != self._tag:
            return
        text = " ".join("".join(self._text).split())
        if tag == "h4":
            self._heading = text
        elif text:
            self.bullets.append(f"{self._heading}: {text}" if self._heading else text)
        self._tag = None


def _gameplan_bullets(body_html: str) -> list[str]:
    parser = _GameplanParser()
    parser.feed(body_html or "")
    return parser.bullets
