"""Run with: PYTHONPATH=pipeline/src python -m unittest discover pipeline/tests"""

import hashlib
import json
import tempfile
import unittest
from pathlib import Path

from pydantic import ValidationError

from tft_pipeline.exporters import export_datasets
from tft_pipeline.normalizers import normalize
from tft_pipeline.validators import (
    CompDataset,
    ItemDataset,
    validate_cross_references,
)

LEGACY_FIXTURE = {
    "patch": "19.1b",
    "tiers": [["S", [["Test Comp", "set-19-test"]]]],
    "guides": {
        "set-19-test": {
            "style": "Test",
            "play": "Fast 8",
            "board": [
                ["Ahri", "DA_Ahri19.webp", ["DA_SpearOfShojin"], 4],
                ["Garen", "DA_Garen19.webp", [], 4],
            ],
            "early": [],
            "flex": [],
            "pos": [
                [None, None, None, None, ["Garen", "DA_Garen19.webp", [], 4, 2], None, None],
                [None] * 7,
                [None] * 7,
                [None, None, None, None, None, None,
                 ["Ahri", "DA_Ahri19.webp", ["DA_SpearOfShojin"], 4, 3]],
            ],
            "iprio": ["DA_Component_TearOfTheGoddess"],
            "traits": [["DA_KDA19", "K/DA", 2, 0]],
            "body": "<h4>Stage 2</h4><p>Open strong.</p>",
            "teamcode": "02TEST",
        }
    },
}


def _validated():
    comp_dict, item_dict = normalize(LEGACY_FIXTURE, set_version="19")
    comps = CompDataset.model_validate(comp_dict)
    items = ItemDataset.model_validate(item_dict)
    validate_cross_references(comps, items)
    return comps, items


class NormalizeTest(unittest.TestCase):
    def test_legacy_shape(self):
        comps, items = _validated()
        comp = comps.comps[0]
        self.assertEqual(comp.tier.value, "S")
        ahri = next(u for u in comp.units if u.name == "Ahri")
        self.assertEqual((ahri.cell_index, ahri.star), (27, 3))
        garen = next(u for u in comp.units if u.name == "Garen")
        self.assertEqual(garen.cell_index, 4)
        self.assertEqual(comp.gameplan, ["Stage 2: Open strong."])
        names = {i.id: i.name for i in items.items}
        self.assertEqual(names["DA_SpearOfShojin"], "Spear Of Shojin")
        self.assertEqual(names["DA_Component_TearOfTheGoddess"], "Tear Of The Goddess")


class FailFastTest(unittest.TestCase):
    def _comp_dict(self):
        comp_dict, _ = normalize(LEGACY_FIXTURE, set_version="19")
        return comp_dict

    def test_bad_tier_rejected(self):
        data = self._comp_dict()
        data["comps"][0]["tier"] = "SS"
        with self.assertRaises(ValidationError):
            CompDataset.model_validate(data)

    def test_bad_star_rejected(self):
        data = self._comp_dict()
        data["comps"][0]["units"][0]["star"] = 4
        with self.assertRaises(ValidationError):
            CompDataset.model_validate(data)

    def test_cell_out_of_board_rejected(self):
        data = self._comp_dict()
        data["comps"][0]["units"][0]["cell_index"] = 28
        with self.assertRaises(ValidationError):
            CompDataset.model_validate(data)

    def test_four_items_rejected(self):
        data = self._comp_dict()
        data["comps"][0]["units"][0]["items"] = [{"item_id": "x"}] * 4
        with self.assertRaises(ValidationError):
            CompDataset.model_validate(data)

    def test_duplicate_cell_rejected(self):
        data = self._comp_dict()
        data["comps"][0]["units"][1]["cell_index"] = data["comps"][0]["units"][0]["cell_index"]
        with self.assertRaises(ValidationError):
            CompDataset.model_validate(data)

    def test_unknown_item_reference_rejected(self):
        comps, items = _validated()
        broken = items.model_copy(update={"items": items.items[:1]})
        with self.assertRaises(ValueError):
            validate_cross_references(comps, broken)


class ExportTest(unittest.TestCase):
    def test_minified_and_manifest_hashes(self):
        comps, items = _validated()
        with tempfile.TemporaryDirectory() as tmp:
            manifest = export_datasets(comps, items, tmp)
            for key in ("comps", "items"):
                payload = (Path(tmp) / manifest.files[key].path).read_bytes()
                self.assertNotIn(b'": ', payload)  # minified separators
                self.assertEqual(
                    hashlib.sha256(payload).hexdigest(), manifest.files[key].sha256
                )
            on_disk = json.loads((Path(tmp) / "manifest.json").read_text())
            self.assertEqual(on_disk["patch"], "19.1b")
            # Re-export with unchanged data keeps updated_at stable.
            again = export_datasets(comps, items, tmp)
            self.assertEqual(again.updated_at, manifest.updated_at)


if __name__ == "__main__":
    unittest.main()
