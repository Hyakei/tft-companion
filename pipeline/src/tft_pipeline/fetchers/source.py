"""Fetch raw source JSON from a local file or an HTTP(S) URL.

The pipeline deliberately knows nothing about where meta data comes from:
point --source at a file (the committed seed) or at any URL that serves the
same shape, and the normalizer + validators do the rest.
"""

from __future__ import annotations

import json
import urllib.request
from pathlib import Path
from typing import Any

_USER_AGENT = "tft-companion-pipeline/0.1"
_TIMEOUT_SECONDS = 30


def fetch_json(source: str) -> dict[str, Any]:
    if source.startswith(("http://", "https://")):
        request = urllib.request.Request(source, headers={"User-Agent": _USER_AGENT})
        with urllib.request.urlopen(request, timeout=_TIMEOUT_SECONDS) as response:
            payload = response.read()
    else:
        payload = Path(source).read_bytes()
    data = json.loads(payload)
    if not isinstance(data, dict):
        raise ValueError(f"source {source!r} did not contain a JSON object")
    return data
