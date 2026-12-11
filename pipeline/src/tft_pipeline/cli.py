"""Pipeline entry point: fetch -> normalize -> validate -> export.

Usage:
    python -m tft_pipeline --source pipeline/input/legacy-data.json \
        --out data-dist --set-version 19
    python -m tft_pipeline --source https://example.com/meta.json --out data-dist
"""

from __future__ import annotations

import argparse
import sys

from pydantic import ValidationError

from .exporters import export_datasets
from .fetchers import fetch_json
from .normalizers import normalize
from .validators import CompDataset, ItemDataset, validate_cross_references


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(prog="tft-pipeline")
    parser.add_argument(
        "--source",
        required=True,
        help="local JSON file path or http(s) URL serving the raw meta data",
    )
    parser.add_argument("--out", default="data-dist", help="output directory")
    parser.add_argument("--set-version", default="19", help="TFT set number")
    args = parser.parse_args(argv)

    try:
        raw = fetch_json(args.source)
        comp_dict, item_dict = normalize(raw, set_version=args.set_version)
        comps = CompDataset.model_validate(comp_dict)
        items = ItemDataset.model_validate(item_dict)
        validate_cross_references(comps, items)
    except (OSError, ValueError, KeyError, ValidationError) as error:
        print(f"pipeline failed: {error}", file=sys.stderr)
        return 1

    manifest = export_datasets(comps, items, args.out)
    print(
        f"exported set {manifest.set_version} patch {manifest.patch}: "
        f"{manifest.files['comps'].count} comps, "
        f"{manifest.files['items'].count} items -> {args.out}/ "
        f"(updated_at {manifest.updated_at.isoformat()})"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
