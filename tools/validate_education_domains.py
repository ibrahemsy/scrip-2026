#!/usr/bin/env python3
"""Validate the Scrip 2026 education-domain catalog without external packages."""

from __future__ import annotations

import json
import re
import sys
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
MANIFEST_PATH = ROOT / "manifest.json"
CATALOG_PATH = ROOT / "catalog.json"
SCHEMA_PATH = ROOT / "schema" / "domain.schema.json"
ID_PATTERN = re.compile(r"^[0-9]{2}-[0-9]{3}$")


def read_json(path: Path):
    try:
        with path.open("r", encoding="utf-8") as stream:
            return json.load(stream)
    except FileNotFoundError as exc:
        raise ValueError(f"Missing required file: {path}") from exc
    except json.JSONDecodeError as exc:
        raise ValueError(f"Invalid JSON in {path}: {exc}") from exc


def require(condition: bool, message: str) -> None:
    if not condition:
        raise ValueError(message)


def main() -> int:
    manifest = read_json(MANIFEST_PATH)
    catalog = read_json(CATALOG_PATH)
    schema = read_json(SCHEMA_PATH)

    families = catalog.get("families", [])
    require(len(families) == manifest.get("familyCount"),
            "catalog family count does not match manifest")

    seen_ids: set[str] = set()
    total_records = 0
    total_visuals = 0
    total_3d = 0
    total_animations = 0
    total_simulations = 0
    family_summaries = []

    for family in families:
        relative_path = family.get("file", "")
        require(relative_path.startswith("families/"),
                f"Unsafe or invalid family path: {relative_path!r}")
        path = ROOT / relative_path
        payload = read_json(path)
        domains = payload.get("domains", [])
        expected = family.get("recordCount")
        require(len(domains) == expected,
                f"{relative_path}: expected {expected} records, got {len(domains)}")

        for index, domain in enumerate(domains, start=1):
            domain_id = domain.get("id", "")
            require(ID_PATTERN.fullmatch(domain_id) is not None,
                    f"{relative_path}: invalid id at record {index}: {domain_id!r}")
            require(domain_id not in seen_ids, f"Duplicate domain id: {domain_id}")
            seen_ids.add(domain_id)

            require(domain.get("recordType") == "composite_learning_track",
                    f"{domain_id}: unexpected recordType")
            require(len(domain.get("drawingSpecs", [])) == 8,
                    f"{domain_id}: expected exactly 8 drawing specifications")
            require(len(domain.get("threeDSpecs", [])) == 3,
                    f"{domain_id}: expected exactly 3 3D specifications")
            require(len(domain.get("animationSpecs", [])) == 3,
                    f"{domain_id}: expected exactly 3 animation specifications")
            require(len(domain.get("simulationSpecs", [])) == 3,
                    f"{domain_id}: expected exactly 3 simulation specifications")
            require(domain.get("familyId") == family.get("id"),
                    f"{domain_id}: familyId mismatch")

            total_visuals += len(domain["drawingSpecs"])
            total_3d += len(domain["threeDSpecs"])
            total_animations += len(domain["animationSpecs"])
            total_simulations += len(domain["simulationSpecs"])

        total_records += len(domains)
        family_summaries.append({
            "familyId": family["id"],
            "records": len(domains),
            "file": relative_path,
        })

    require(total_records == manifest.get("domainRecordCount"),
            "total record count does not match manifest")
    require(total_records == catalog.get("totalRecords"),
            "total record count does not match catalog")
    require(schema.get("properties", {}).get("id", {}).get("pattern") == ID_PATTERN.pattern,
            "schema id pattern does not match generated IDs")

    report = {
        "status": "ok",
        "families": len(families),
        "records": total_records,
        "uniqueIds": len(seen_ids),
        "drawingSpecifications": total_visuals,
        "threeDSpecifications": total_3d,
        "animationSpecifications": total_animations,
        "simulationSpecifications": total_simulations,
        "familyFiles": family_summaries,
        "note": "Structural validation only; subject-matter accuracy and media rendering require separate review.",
    }
    print(json.dumps(report, ensure_ascii=False, indent=2))
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except ValueError as error:
        print(json.dumps({"status": "failed", "error": str(error)}, ensure_ascii=False), file=sys.stderr)
        raise SystemExit(1)
