"""Export validated datasets as minified JSON plus a sha256 manifest.

The Android sync layer (Stage 3) downloads manifest.json first and only
re-downloads a dataset whose hash changed. updated_at only moves when a
dataset actually changed, so scheduled CI runs stay commit-quiet when the
meta has not moved.
"""

from __future__ import annotations

import hashlib
import json
import os
import tempfile
from datetime import datetime, timezone
from pathlib import Path

from ..validators.models import CompDataset, ItemDataset, Manifest, ManifestFile


def _minified_bytes(payload: dict) -> bytes:
    return json.dumps(
        payload, ensure_ascii=False, separators=(",", ":")
    ).encode("utf-8")


def _write_atomic(path: Path, payload: bytes) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    fd, tmp_name = tempfile.mkstemp(dir=path.parent, suffix=".tmp")
    try:
        with os.fdopen(fd, "wb") as handle:
            handle.write(payload)
        os.chmod(tmp_name, 0o644)
        os.replace(tmp_name, path)
    except BaseException:
        Path(tmp_name).unlink(missing_ok=True)
        raise


def export_datasets(
    comps: CompDataset, items: ItemDataset, out_dir: str | Path
) -> Manifest:
    out = Path(out_dir)
    files: dict[str, ManifestFile] = {}
    for key, filename, dataset, count in (
        ("comps", "comps.min.json", comps, len(comps.comps)),
        ("items", "items.min.json", items, len(items.items)),
    ):
        payload = _minified_bytes(dataset.model_dump(mode="json"))
        _write_atomic(out / filename, payload)
        files[key] = ManifestFile(
            path=filename,
            sha256=hashlib.sha256(payload).hexdigest(),
            bytes=len(payload),
            count=count,
        )

    manifest = Manifest(
        set_version=comps.set_version,
        patch=comps.patch,
        updated_at=_updated_at(out / "manifest.json", files),
        files=files,
    )
    _write_atomic(
        out / "manifest.json", _minified_bytes(manifest.model_dump(mode="json"))
    )
    return manifest


def _updated_at(manifest_path: Path, files: dict[str, ManifestFile]) -> datetime:
    """Keep the previous timestamp when no dataset hash changed."""
    try:
        previous = Manifest.model_validate_json(manifest_path.read_bytes())
    except Exception:
        return datetime.now(timezone.utc)
    if all(
        previous.files.get(key) is not None
        and previous.files[key].sha256 == current.sha256
        for key, current in files.items()
    ):
        return previous.updated_at
    return datetime.now(timezone.utc)
