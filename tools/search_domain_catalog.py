#!/usr/bin/env python3
"""Search the compact Scrip 2026 domain catalog using only the Python standard library."""

from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path
from typing import Any, Iterator

DEFAULT_CATALOG = Path("build/domain-universe/domain-catalog.jsonl")


def _normalized(value: Any) -> str:
    if value is None:
        return ""
    if isinstance(value, (dict, list)):
        return " ".join(_normalized(item) for item in value.values()) if isinstance(value, dict) else " ".join(_normalized(item) for item in value)
    return str(value).casefold().strip()


def _matches(record: dict[str, Any], query: str, group: str | None,
             audience: str | None, context: str | None,
             level: str | None, profile: str | None) -> bool:
    if query:
        haystack = _normalized({
            "id": record.get("id"),
            "titleAr": record.get("titleAr"),
            "titleEn": record.get("titleEn"),
            "anchorId": record.get("anchorId"),
            "anchorTitleAr": record.get("anchorTitleAr"),
            "anchorTitleEn": record.get("anchorTitleEn"),
            "groupId": record.get("groupId"),
            "groupTitleAr": record.get("groupTitleAr"),
            "groupTitleEn": record.get("groupTitleEn"),
            "audience": record.get("audience"),
            "context": record.get("context"),
            "proficiency": record.get("proficiency"),
            "learningAxes": record.get("learningAxes"),
            "visualizationProfileId": record.get("visualizationProfileId"),
            "visualizationExamplesAr": record.get("visualizationExamplesAr"),
            "specialtyScopeNoteAr": record.get("specialtyScopeNoteAr"),
        })
        if not all(term in haystack for term in query.casefold().split()):
            return False

    selectors = (
        (group, record.get("groupId")),
        (audience, (record.get("audience") or {}).get("id")),
        (context, (record.get("context") or {}).get("id")),
        (level, (record.get("proficiency") or {}).get("id")),
        (profile, record.get("visualizationProfileId")),
    )
    return all(expected is None or str(actual).casefold() == expected.casefold()
               for expected, actual in selectors)


def search_catalog(catalog: Path, query: str = "", group: str | None = None,
                   audience: str | None = None, context: str | None = None,
                   level: str | None = None, profile: str | None = None,
                   limit: int | None = 20) -> Iterator[dict[str, Any]]:
    """Stream matches from JSONL; do not load the full 100k catalog into memory."""
    if not catalog.is_file():
        raise FileNotFoundError(f"Catalog not found: {catalog}")
    if limit is not None and limit < 1:
        raise ValueError("limit must be positive or None")
    emitted = 0
    with catalog.open("r", encoding="utf-8") as source:
        for line_number, line in enumerate(source, start=1):
            if not line.strip():
                continue
            try:
                record = json.loads(line)
            except json.JSONDecodeError as exc:
                raise ValueError(f"Invalid JSON at {catalog}:{line_number}: {exc}") from exc
            if not isinstance(record, dict):
                raise ValueError(f"Expected an object at {catalog}:{line_number}")
            if _matches(record, query, group, audience, context, level, profile):
                yield record
                emitted += 1
                if limit is not None and emitted >= limit:
                    return


def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(
        description="Search the generated 100,000-record Scrip 2026 domain catalog."
    )
    parser.add_argument("--catalog", type=Path, default=DEFAULT_CATALOG,
                        help="Path to domain-catalog.jsonl")
    parser.add_argument("--query", default="", help="Arabic/English text or ID; all query terms must match")
    parser.add_argument("--group", help="Exact group ID, for example G06")
    parser.add_argument("--audience", help="Exact audience ID, for example university")
    parser.add_argument("--context", help="Exact context ID, for example laboratory")
    parser.add_argument("--level", help="Exact proficiency ID, for example advanced")
    parser.add_argument("--profile", help="Exact visualization profile ID, for example G08")
    parser.add_argument("--limit", type=int, default=20,
                        help="Maximum results (default 20); use 0 for all matches")
    parser.add_argument("--format", choices=("jsonl", "json"), default="jsonl",
                        help="Output format (default jsonl)")
    return parser


def main(argv: list[str] | None = None) -> int:
    args = build_parser().parse_args(argv)
    limit = None if args.limit == 0 else args.limit
    try:
        matches = search_catalog(
            args.catalog, args.query, args.group, args.audience,
            args.context, args.level, args.profile, limit,
        )
        if args.format == "json":
            print(json.dumps(list(matches), ensure_ascii=False, indent=2))
        else:
            for record in matches:
                print(json.dumps(record, ensure_ascii=False, separators=(",", ":")))
        return 0
    except (OSError, ValueError) as exc:
        print(f"Error: {exc}", file=sys.stderr)
        return 2


if __name__ == "__main__":
    raise SystemExit(main())
