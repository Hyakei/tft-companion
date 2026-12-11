"""Strict Pydantic v2 schema for the TFT Companion datasets.

This module is the single source of truth for the JSON contract shared with
the Android app (see android/.../data/model/Models.kt). Validation is
fail-fast: any value outside the allowed domain aborts the export instead of
shipping broken data to the app.
"""

from __future__ import annotations

from datetime import datetime
from enum import Enum

from pydantic import BaseModel, ConfigDict, Field, field_validator, model_validator


class Tier(str, Enum):
    S = "S"
    A = "A"
    B = "B"
    C = "C"
    X = "X"  # situational / emblem-dependent comps


class _Strict(BaseModel):
    model_config = ConfigDict(extra="forbid", str_strip_whitespace=True)


class ItemRef(_Strict):
    """A reference to an item in the item catalog, by id."""

    item_id: str = Field(min_length=1)


class Item(_Strict):
    id: str = Field(min_length=1)
    name: str = Field(min_length=1)
    image: str = Field(min_length=1)  # relative asset path or absolute URL
    is_component: bool = False


class Unit(_Strict):
    champion_id: str = Field(min_length=1)
    name: str = Field(min_length=1)
    # 1..5 are normal shop costs. 0 and 6..7 exist for special/unlock units
    # in current sets, so the schema accepts them and the UI maps them onto
    # the 1-cost / 5-cost border colors.
    cost: int = Field(ge=0, le=7)
    star: int = Field(default=2, ge=1, le=3)
    image: str = Field(min_length=1)
    items: list[ItemRef] = Field(default_factory=list, max_length=3)
    # 4 rows x 7 columns board, row-major: cell_index = row * 7 + column.
    cell_index: int | None = Field(default=None, ge=0, le=27)

    @field_validator("items")
    @classmethod
    def _max_three_items(cls, items: list[ItemRef]) -> list[ItemRef]:
        if len(items) > 3:
            raise ValueError(f"a unit can hold at most 3 items, got {len(items)}")
        return items


class TraitRef(_Strict):
    name: str = Field(min_length=1)
    count: int = Field(ge=1)


class Unlock(_Strict):
    champion_name: str = Field(min_length=1)
    condition: str = Field(min_length=1)


class Comp(_Strict):
    id: str = Field(min_length=1)
    name: str = Field(min_length=1)
    tier: Tier
    playstyle: str = Field(min_length=1)
    units: list[Unit] = Field(min_length=1)
    early_units: list[Unit] = Field(default_factory=list)
    flex_units: list[Unit] = Field(default_factory=list)
    traits: list[TraitRef] = Field(default_factory=list)
    carousel_priority: list[ItemRef] = Field(default_factory=list)
    augment_priority: list[str] = Field(default_factory=list)
    required_augment: str | None = None
    gameplan: list[str] = Field(default_factory=list)
    unlocks: list[Unlock] = Field(default_factory=list)
    team_code: str | None = None

    @model_validator(mode="after")
    def _board_integrity(self) -> "Comp":
        names = [u.name for u in self.units]
        if len(names) != len(set(names)):
            raise ValueError(f"comp {self.id}: duplicate champion on final board")
        cells = [u.cell_index for u in self.units if u.cell_index is not None]
        if len(cells) != len(set(cells)):
            raise ValueError(f"comp {self.id}: two units share a board cell")
        return self


class CompDataset(_Strict):
    set_version: str = Field(min_length=1)
    patch: str = Field(min_length=1)
    comps: list[Comp] = Field(min_length=1)

    @model_validator(mode="after")
    def _unique_comp_ids(self) -> "CompDataset":
        ids = [c.id for c in self.comps]
        if len(ids) != len(set(ids)):
            raise ValueError("duplicate comp id in dataset")
        return self


class ItemDataset(_Strict):
    set_version: str = Field(min_length=1)
    patch: str = Field(min_length=1)
    items: list[Item] = Field(min_length=1)

    @model_validator(mode="after")
    def _unique_item_ids(self) -> "ItemDataset":
        ids = [i.id for i in self.items]
        if len(ids) != len(set(ids)):
            raise ValueError("duplicate item id in dataset")
        return self


class ManifestFile(_Strict):
    path: str = Field(min_length=1)
    sha256: str = Field(pattern=r"^[0-9a-f]{64}$")
    bytes: int = Field(ge=0)
    count: int = Field(ge=0)


class Manifest(_Strict):
    set_version: str = Field(min_length=1)
    patch: str = Field(min_length=1)
    updated_at: datetime
    files: dict[str, ManifestFile]


def validate_cross_references(comps: CompDataset, items: ItemDataset) -> None:
    """Every item referenced by a comp must exist in the item catalog."""
    known = {item.id for item in items.items}
    missing: set[str] = set()
    for comp in comps.comps:
        refs = list(comp.carousel_priority)
        for unit in comp.units + comp.early_units + comp.flex_units:
            refs.extend(unit.items)
        missing.update(ref.item_id for ref in refs if ref.item_id not in known)
    if missing:
        raise ValueError(f"item references missing from catalog: {sorted(missing)}")
    if comps.set_version != items.set_version or comps.patch != items.patch:
        raise ValueError("comp and item datasets disagree on set_version/patch")
