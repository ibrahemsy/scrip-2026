#!/usr/bin/env python3
"""Export drawing specifications into a machine-readable production queue.

This tool prepares prompts and file targets only. It does not call an image
provider and does not create rendered image files.
"""

from __future__ import annotations

import argparse
import json
import re
import sys
from pathlib import Path
from typing import Any, Iterator


ROOT = Path(__file__).resolve().parents[1]
DEFAULT_DATA_DIR = ROOT / "assets" / "education-domains"
DEFAULT_OUTPUT = ROOT / "build" / "visual-production-queue.jsonl"


def read_json(path: Path) -> Any:
    try:
        with path.open("r", encoding="utf-8") as stream:
            return json.load(stream)
    except FileNotFoundError as exc:
        raise ValueError(f"Required file not found: {path}") from exc
    except json.JSONDecodeError as exc:
        raise ValueError(f"Invalid JSON in {path}: {exc}") from exc


def safe_component(value: str) -> str:
    """Return a portable path component without directory traversal."""
    cleaned = re.sub(r"[^A-Za-z0-9_-]+", "-", value).strip("-_")
    return cleaned or "drawing"


def build_task(family: dict[str, Any], track: dict[str, Any], drawing: dict[str, Any]) -> dict[str, Any]:
    """Convert one drawing specification into a stable production task."""
    track_id = str(track["id"])
    drawing_id = str(drawing.get("id") or drawing.get("type") or "drawing")
    family_id = str(family["id"])
    review_status = str(track.get("safetyReview", {}).get("status", "pending-expert-review"))
    title_ar = str(drawing.get("titleAr") or track.get("titleAr") or "")
    title_en = str(drawing.get("titleEn") or track.get("titleEn") or "")
    brief_ar = str(drawing.get("briefAr") or "")
    brief_en = str(drawing.get("briefEn") or "")
    style = str(drawing.get("style") or "educational illustration")

    output_name = f"{track_id}_{safe_component(drawing_id)}.png"
    output_path = f"assets/generated/drawings/{family_id}/{output_name}"

    prompt_ar = "\n".join(part for part in (
        "أنشئ رسماً تعليمياً واحداً وفق المواصفات التالية.",
        f"العنوان: {title_ar}",
        f"الوصف: {brief_ar}",
        f"النمط: {style}",
        "حافظ على الدقة العلمية ووضوح التكوين، ولا تضف ادعاءات أو تسميات غير موجودة في مصدر الدرس.",
    ) if part)
    prompt_en = "\n".join(part for part in (
        "Create one educational visual using the following specification.",
        f"Title: {title_en}",
        f"Brief: {brief_en}",
        f"Style: {style}",
        "Preserve subject accuracy and visual clarity. Do not invent claims or labels that are not present in the lesson source.",
    ) if part)

    return {
        "schemaVersion": "1.0.0",
        "taskType": "educational-drawing",
        "taskId": f"{track_id}:{safe_component(drawing_id)}",
        "family": {
            "id": family_id,
            "titleAr": family.get("titleAr", ""),
            "titleEn": family.get("titleEn", ""),
        },
        "track": {
            "id": track_id,
            "titleAr": track.get("titleAr", ""),
            "titleEn": track.get("titleEn", ""),
            "subjectAreaAr": track.get("subjectAreaAr", ""),
            "subjectAreaEn": track.get("subjectAreaEn", ""),
            "competencyFocusAr": track.get("competencyFocusAr", ""),
            "learningContextAr": track.get("learningContextAr", ""),
        },
        "visual": {
            "id": drawing_id,
            "type": drawing.get("type", ""),
            "titleAr": title_ar,
            "titleEn": title_en,
            "briefAr": brief_ar,
            "briefEn": brief_en,
            "style": style,
        },
        "prompts": {
            "ar": prompt_ar,
            "en": prompt_en,
        },
        "review": {
            "status": review_status,
            "requiresExpertReview": review_status != "approved",
        },
        "generation": {
            "status": "pending-generation",
            "provider": None,
            "generatedAt": None,
            "outputPath": output_path,
            "format": "png",
        },
    }


def iter_tasks(data_dir: Path, family_filter: str | None = None) -> Iterator[dict[str, Any]]:
    """Stream drawing tasks without keeping the full 80,000-task queue in memory."""
    catalog = read_json(data_dir / "catalog.json")
    families = catalog.get("families", [])
    if not isinstance(families, list):
        raise ValueError("catalog.families must be an array")

    selected = [item for item in families if family_filter is None or item.get("id") == family_filter]
    if family_filter is not None and not selected:
        raise ValueError(f"Unknown family id: {family_filter}")

    for family in selected:
        relative_path = str(family.get("file") or "")
        if not relative_path.startswith("families/") or ".." in Path(relative_path).parts:
            raise ValueError(f"Unsafe family file path: {relative_path!r}")

        payload = read_json(data_dir / relative_path)
        tracks = payload.get("domains", [])
        if not isinstance(tracks, list):
            raise ValueError(f"{relative_path}: domains must be an array")

        expected = int(family.get("recordCount", len(tracks)))
        if len(tracks) != expected:
            raise ValueError(f"{relative_path}: expected {expected} tracks, found {len(tracks)}")

        for track in tracks:
            if track.get("familyId") != family.get("id"):
                raise ValueError(f"{track.get('id')}: familyId does not match {family.get('id')}")
            drawings = track.get("drawingSpecs", [])
            if not isinstance(drawings, list):
                raise ValueError(f"{track.get('id')}: drawingSpecs must be an array")
            for drawing in drawings:
                yield build_task(family, track, drawing)


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description="Export all drawing specifications as a streaming JSONL production queue."
    )
    parser.add_argument(
        "--data-dir",
        type=Path,
        default=DEFAULT_DATA_DIR,
        help="Education catalog directory (default: assets/education-domains).",
    )
    parser.add_argument(
        "--family",
        help="Optional family ID, for example 01-medicine. Omit to export all families.",
    )
    parser.add_argument(
        "--output",
        type=Path,
        default=DEFAULT_OUTPUT,
        help="Destination JSONL file (default: build/visual-production-queue.jsonl).",
    )
    parser.add_argument(
        "--limit",
        type=int,
        default=None,
        help="Optional maximum number of tasks, useful for a small test export.",
    )
    return parser.parse_args()


def main() -> int:
    args = parse_args()
    if args.limit is not None and args.limit < 1:
        raise ValueError("--limit must be a positive integer")

    args.output.parent.mkdir(parents=True, exist_ok=True)
    count = 0
    with args.output.open("w", encoding="utf-8", newline="\n") as output:
        for task in iter_tasks(args.data_dir, args.family):
            if args.limit is not None and count >= args.limit:
                break
            output.write(json.dumps(task, ensure_ascii=False, separators=(",", ":")))
            output.write("\n")
            count += 1

    print(json.dumps({
        "status": "ok",
        "tasksWritten": count,
        "output": str(args.output),
        "family": args.family or "all",
        "note": "Prompt queue only; no image generation was run.",
    }, ensure_ascii=False, indent=2))
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except (OSError, ValueError) as error:
        print(json.dumps({"status": "failed", "error": str(error)}, ensure_ascii=False), file=sys.stderr)
        raise SystemExit(1)
