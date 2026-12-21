#!/usr/bin/env python3
"""Validate the Scrip 2026 education-domain catalog using only the Python standard library."""

from __future__ import annotations

import json
import re
import sys
from pathlib import Path, PurePosixPath
from typing import Any

ROOT = Path(__file__).resolve().parents[1]
DATA_DIR = ROOT / "assets" / "education-domains"
MANIFEST_PATH = DATA_DIR / "manifest.json"
CATALOG_PATH = DATA_DIR / "catalog.json"
SCHEMA_PATH = DATA_DIR / "schema" / "domain.schema.json"
EXPANDED_TAXONOMY_PATH = DATA_DIR / "domain-taxonomy-200.json"
ID_PATTERN = re.compile(r"^[0-9]{2}-[0-9]{3}$")
EXPECTED_SPEC_COUNTS = {
    "drawingSpecs": 8,
    "threeDSpecs": 3,
    "animationSpecs": 3,
    "simulationSpecs": 3,
}


def read_json(path: Path) -> Any:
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


def matches_json_type(value: Any, expected: str) -> bool:
    if expected == "object":
        return isinstance(value, dict)
    if expected == "array":
        return isinstance(value, list)
    if expected == "string":
        return isinstance(value, str)
    if expected == "boolean":
        return isinstance(value, bool)
    if expected == "integer":
        return isinstance(value, int) and not isinstance(value, bool)
    if expected == "number":
        return isinstance(value, (int, float)) and not isinstance(value, bool)
    if expected == "null":
        return value is None
    return True


def validate_schema(value: Any, rule: dict[str, Any], location: str, errors: list[str]) -> None:
    """Validate the JSON Schema keywords used by this repository's domain schema."""
    if len(errors) >= 25:
        return
    if "const" in rule and value != rule["const"]:
        errors.append(f"{location}: expected constant {rule['const']!r}")
        return
    if "enum" in rule and value not in rule["enum"]:
        errors.append(f"{location}: value {value!r} is not in the allowed enum")
        return

    expected_type = rule.get("type")
    if expected_type and not matches_json_type(value, expected_type):
        errors.append(f"{location}: expected {expected_type}, got {type(value).__name__}")
        return

    if isinstance(value, dict):
        for key in rule.get("required", []):
            if key not in value:
                errors.append(f"{location}: missing required property {key!r}")
                if len(errors) >= 25:
                    return
        properties = rule.get("properties", {})
        for key, child_rule in properties.items():
            if key in value:
                validate_schema(value[key], child_rule, f"{location}.{key}", errors)
                if len(errors) >= 25:
                    return
        additional = rule.get("additionalProperties", True)
        if additional is False:
            for key in value:
                if key not in properties:
                    errors.append(f"{location}: unexpected property {key!r}")
                    if len(errors) >= 25:
                        return
        elif isinstance(additional, dict):
            for key, child_value in value.items():
                if key not in properties:
                    validate_schema(child_value, additional, f"{location}.{key}", errors)
                    if len(errors) >= 25:
                        return
        minimum = rule.get("minProperties")
        if minimum is not None and len(value) < minimum:
            errors.append(f"{location}: expected at least {minimum} properties")

    elif isinstance(value, list):
        minimum = rule.get("minItems")
        maximum = rule.get("maxItems")
        if minimum is not None and len(value) < minimum:
            errors.append(f"{location}: expected at least {minimum} items")
        if maximum is not None and len(value) > maximum:
            errors.append(f"{location}: expected at most {maximum} items")
        item_rule = rule.get("items")
        if isinstance(item_rule, dict):
            for index, item in enumerate(value):
                validate_schema(item, item_rule, f"{location}[{index}]", errors)
                if len(errors) >= 25:
                    return

    elif isinstance(value, str):
        minimum = rule.get("minLength")
        maximum = rule.get("maxLength")
        if minimum is not None and len(value) < minimum:
            errors.append(f"{location}: string is shorter than {minimum} characters")
        if maximum is not None and len(value) > maximum:
            errors.append(f"{location}: string is longer than {maximum} characters")
        pattern = rule.get("pattern")
        if pattern and re.search(pattern, value) is None:
            errors.append(f"{location}: value does not match pattern {pattern!r}")

    elif isinstance(value, (int, float)) and not isinstance(value, bool):
        minimum = rule.get("minimum")
        maximum = rule.get("maximum")
        if minimum is not None and value < minimum:
            errors.append(f"{location}: value is below minimum {minimum}")
        if maximum is not None and value > maximum:
            errors.append(f"{location}: value is above maximum {maximum}")


def load_family_file(relative_path: str) -> dict[str, Any]:
    posix_path = PurePosixPath(relative_path)
    require(
        not posix_path.is_absolute()
        and ".." not in posix_path.parts
        and relative_path.startswith("families/")
        and posix_path.suffix == ".json",
        f"Unsafe or invalid family path: {relative_path!r}",
    )
    data_root = DATA_DIR.resolve()
    path = (DATA_DIR / Path(*posix_path.parts)).resolve()
    require(data_root in path.parents, f"Family path escapes data directory: {relative_path!r}")
    payload = read_json(path)
    require(isinstance(payload, dict), f"{relative_path}: expected a JSON object")
    require(isinstance(payload.get("domains"), list), f"{relative_path}: missing domains array")
    return payload


def main() -> int:
    manifest = read_json(MANIFEST_PATH)
    catalog = read_json(CATALOG_PATH)
    schema = read_json(SCHEMA_PATH)
    expanded_taxonomy = read_json(EXPANDED_TAXONOMY_PATH)
    require(isinstance(manifest, dict), "manifest.json must contain an object")
    require(isinstance(catalog, dict), "catalog.json must contain an object")
    require(isinstance(schema, dict), "domain.schema.json must contain an object")
    require(isinstance(expanded_taxonomy, dict), "domain-taxonomy-200.json must contain an object")

    families = catalog.get("families", [])
    require(isinstance(families, list), "catalog.families must be an array")
    require(len(families) == manifest.get("familyCount"), "catalog family count does not match manifest")
    require(len(families) == catalog.get("familyCount"), "catalog familyCount does not match families array")
    require(manifest.get("recordType") == catalog.get("recordType"), "manifest recordType does not match catalog")
    require(manifest.get("targetDomainCount") == manifest.get("domainRecordCount"), "manifest target count does not match declared record count")
    require(manifest.get("domainRecordCount") == catalog.get("totalRecords"), "manifest record count does not match catalog")
    require(schema.get("properties", {}).get("id", {}).get("pattern") == ID_PATTERN.pattern,
            "schema id pattern does not match generated IDs")

    expanded_domains = expanded_taxonomy.get("domains", [])
    require(isinstance(expanded_domains, list), "expanded taxonomy domains must be an array")
    require(len(expanded_domains) == expanded_taxonomy.get("domainCount") == 200,
            "expanded taxonomy must contain exactly 200 specialty records")
    require(expanded_taxonomy.get("profileCount") == 20,
            "expanded taxonomy must declare exactly 20 visual profile groups")
    expanded_ids: set[str] = set()
    expanded_titles: set[str] = set()
    profile_ids: set[str] = set()
    for index, specialty in enumerate(expanded_domains, start=1):
        require(isinstance(specialty, dict), f"expanded taxonomy record {index} must be an object")
        specialty_id = specialty.get("id", "")
        specialty_title = specialty.get("titleAr", "")
        profile_id = specialty.get("visualizationProfileId", "")
        require(isinstance(specialty_id, str) and re.fullmatch(r"D[0-9]{3}", specialty_id),
                f"expanded taxonomy record {index} has an invalid ID")
        require(specialty_id not in expanded_ids, f"duplicate expanded specialty ID: {specialty_id}")
        require(isinstance(specialty_title, str) and specialty_title.strip(),
                f"{specialty_id}: Arabic specialty title is missing")
        require(specialty_title not in expanded_titles, f"duplicate expanded specialty title: {specialty_title}")
        require(profile_id == specialty.get("groupId"), f"{specialty_id}: visual profile must match its group")
        examples = specialty.get("visualizationExamplesAr")
        require(isinstance(examples, list) and len(examples) >= 6,
                f"{specialty_id}: at least six specialty-group visual examples are required")
        require(all(isinstance(item, str) and item.strip() for item in examples),
                f"{specialty_id}: visual examples must be non-empty strings")
        require(len(specialty.get("visualizationPlan", [])) == 10,
                f"{specialty_id}: expected ten generic layout types in visualizationPlan")
        require(isinstance(specialty.get("specialtyScopeNoteAr"), str)
                and specialty["specialtyScopeNoteAr"].strip(),
                f"{specialty_id}: specialty scope/safety note is required")
        expanded_ids.add(specialty_id)
        expanded_titles.add(specialty_title)
        profile_ids.add(profile_id)
    expected_profiles = {f"G{i:02d}" for i in range(1, 21)}
    require(profile_ids == expected_profiles,
            "expanded taxonomy must cover each of the 20 visual profile groups exactly by ID")

    per_record_specs = manifest.get("perRecordSpecifications", {})
    for key, expected in EXPECTED_SPEC_COUNTS.items():
        require(per_record_specs.get(key) == expected,
                f"manifest perRecordSpecifications.{key} must equal {expected}")

    seen_family_ids: set[str] = set()
    seen_ids: set[str] = set()
    totals = {key: 0 for key in EXPECTED_SPEC_COUNTS}
    family_summaries = []

    for family in families:
        require(isinstance(family, dict), "catalog contains a non-object family entry")
        family_id = family.get("id", "")
        require(isinstance(family_id, str) and re.fullmatch(r"^[0-9]{2}-[a-z0-9-]+$", family_id),
                f"Invalid family id: {family_id!r}")
        require(family_id not in seen_family_ids, f"Duplicate family id: {family_id}")
        seen_family_ids.add(family_id)
        prefix = family_id[:2]
        require(family.get("idPrefix") == prefix, f"{family_id}: idPrefix does not match family id")
        expected_count = family.get("recordCount")
        require(expected_count == manifest.get("recordsPerFamily"),
                f"{family_id}: recordCount does not match manifest")

        relative_path = family.get("file", "")
        domains = load_family_file(relative_path)["domains"]
        require(len(domains) == expected_count,
                f"{relative_path}: expected {expected_count} records, got {len(domains)}")
        family_ids: set[str] = set()

        for index, domain in enumerate(domains, start=1):
            require(isinstance(domain, dict), f"{relative_path}: record {index} must be a JSON object")
            domain_id = domain.get("id", "")
            require(ID_PATTERN.fullmatch(domain_id) is not None,
                    f"{relative_path}: invalid id at record {index}: {domain_id!r}")
            require(domain_id.startswith(prefix + "-"), f"{domain_id}: ID prefix does not match {family_id}")
            require(domain_id not in seen_ids, f"Duplicate domain id: {domain_id}")
            require(domain_id not in family_ids, f"Duplicate ID inside {family_id}: {domain_id}")
            seen_ids.add(domain_id)
            family_ids.add(domain_id)
            require(domain.get("familyId") == family_id, f"{domain_id}: familyId mismatch")
            require(domain.get("recordType") == "composite_learning_track",
                    f"{domain_id}: unexpected recordType")

            for key, expected in EXPECTED_SPEC_COUNTS.items():
                values = domain.get(key)
                require(isinstance(values, list) and len(values) == expected,
                        f"{domain_id}: expected exactly {expected} items in {key}")
                totals[key] += len(values)

            errors: list[str] = []
            validate_schema(domain, schema, domain_id, errors)
            if errors:
                raise ValueError(f"{domain_id}: JSON Schema validation failed: " + "; ".join(errors[:5]))

        expected_ids = {f"{prefix}-{number:03d}" for number in range(1, expected_count + 1)}
        require(family_ids == expected_ids,
                f"{family_id}: IDs are missing or outside the expected 001-{expected_count:03d} range")
        family_summaries.append({
            "familyId": family_id,
            "records": len(domains),
            "file": relative_path,
            "schemaErrors": 0,
        })

    total_records = sum(item["records"] for item in family_summaries)
    require(total_records == manifest.get("domainRecordCount"), "total record count does not match manifest")
    require(total_records == catalog.get("totalRecords"), "total record count does not match catalog")
    require(len(seen_ids) == total_records, "unique ID count does not match total record count")

    report = {
        "status": "ok",
        "families": len(families),
        "records": total_records,
        "uniqueIds": len(seen_ids),
        "schemaValidatedRecords": total_records,
        "drawingSpecifications": totals["drawingSpecs"],
        "threeDSpecifications": totals["threeDSpecs"],
        "animationSpecifications": totals["animationSpecs"],
        "simulationSpecifications": totals["simulationSpecs"],
        "expandedSpecialties": len(expanded_domains),
        "specialtyVisualProfiles": len(profile_ids),
        "specialtyVisualExamples": sum(len(item["visualizationExamplesAr"]) for item in expanded_domains),
        "familyFiles": family_summaries,
        "note": "Structural validation only; subject-matter accuracy, accreditation, safety review and media rendering require separate work.",
    }
    print(json.dumps(report, ensure_ascii=False, indent=2))
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except ValueError as error:
        print(json.dumps({"status": "failed", "error": str(error)}, ensure_ascii=False), file=sys.stderr)
        raise SystemExit(1)
