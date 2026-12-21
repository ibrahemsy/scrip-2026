#!/usr/bin/env python3
"""Export drawing, 3D, animation and simulation specifications as JSONL tasks.

The exporter prepares structured work items only. It does not invoke external
providers and does not render images, meshes, animations or simulations.
"""

from __future__ import annotations

import argparse
import json
import re
import sys
from collections import Counter
from pathlib import Path
from typing import Any, Iterator


ROOT = Path(__file__).resolve().parents[1]
DEFAULT_DATA_DIR = ROOT / "assets" / "education-domains"
DEFAULT_OUTPUT = ROOT / "build" / "media-production-queue.jsonl"

SPEC_TYPES: tuple[tuple[str, str, str], ...] = (
    ("drawingSpecs", "drawing", "png"),
    ("threeDSpecs", "3d-model", "glb"),
    ("animationSpecs", "animation", "mp4"),
    ("simulationSpecs", "simulation", "json"),
)


def read_json(path: Path) -> Any:
    try:
        with path.open("r", encoding="utf-8") as stream:
            return json.load(stream)
    except FileNotFoundError as exc:
        raise ValueError(f"Required file not found: {path}") from exc
    except json.JSONDecodeError as exc:
        raise ValueError(f"Invalid JSON in {path}: {exc}") from exc


def safe_component(value: str) -> str:
    cleaned = re.sub(r"[^A-Za-z0-9_-]+", "-", value).strip("-_")
    return cleaned or "item"


def spec_title(spec_type: str, spec: dict[str, Any]) -> tuple[str, str]:
    if spec_type == "drawing":
        return (
            str(spec.get("titleAr") or spec.get("briefAr") or "رسم تعليمي"),
            str(spec.get("titleEn") or spec.get("briefEn") or "Educational drawing"),
        )
    return (
        str(spec.get("purposeAr") or spec.get("titleAr") or spec.get("type") or spec_type),
        str(spec.get("purposeEn") or spec.get("titleEn") or spec.get("type") or spec_type),
    )


def build_task(
    family: dict[str, Any],
    track: dict[str, Any],
    spec_type: str,
    spec_index: int,
    spec: dict[str, Any],
) -> dict[str, Any]:
    """Build one stable task from a source specification."""
    if spec_type not in {item[1] for item in SPEC_TYPES}:
        raise ValueError(f"Unsupported production task type: {spec_type}")

    track_id = str(track["id"])
    family_id = str(family["id"])
    title_ar, title_en = spec_title(spec_type, spec)
    explicit_id = spec.get("id")
    if explicit_id:
        spec_identifier = str(explicit_id)
    else:
        base_identifier = str(spec.get("type") or spec_type)
        spec_identifier = f"{base_identifier}-{spec_index + 1:02d}"
    safe_id = safe_component(spec_identifier)
    extension = dict((kind, ext) for _, kind, ext in SPEC_TYPES)[spec_type]

    prompt_ar = (
        f"أنشئ مخرجاً تعليمياً من نوع {spec_type} وفق المواصفة المرفقة. "
        f"العنوان: {title_ar}. "
        "التزم بالمواصفة وبمستوى التعلم، وحافظ على الدقة العلمية وسلامة الاستخدام. "
        "لا تخترع نتائج أو تعليمات تشغيلية غير موجودة في مصدر موثوق."
    )
    prompt_en = (
        f"Create an educational {spec_type} deliverable from the attached specification. "
        f"Title: {title_en}. "
        "Follow the stated learning level, preserve subject accuracy and safe use, "
        "and do not invent results or operational instructions."
    )

    review = track.get("safetyReview") or {}
    review_status = str(review.get("status") or "pending-expert-review")
    task_id = f"{track_id}:{spec_type}:{safe_id}"

    return {
        "schemaVersion": "1.0.0",
        "taskType": spec_type,
        "taskId": task_id,
        "source": {
            "familyId": family_id,
            "trackId": track_id,
            "specificationList": next(key for key, kind, _ in SPEC_TYPES if kind == spec_type),
            "specificationIndex": spec_index,
        },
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
            "learningObjectivesAr": track.get("learningObjectivesAr", []),
            "learningObjectivesEn": track.get("learningObjectivesEn", []),
        },
        "deliverable": {
            "id": spec_identifier,
            "titleAr": title_ar,
            "titleEn": title_en,
            "specification": spec,
        },
        "prompts": {"ar": prompt_ar, "en": prompt_en},
        "review": {
            "status": review_status,
            "requiresExpertReview": review_status != "approved",
            "reviewNote": review.get("note", ""),
        },
        "generation": {
            "status": "pending-generation",
            "provider": None,
            "generatedAt": None,
            "suggestedFormat": extension,
            "outputPath": (
                f"assets/generated/{spec_type}/{family_id}/"
                f"{track_id}_{safe_id}.{extension}"
            ),
        },
    }


def iter_tasks(
    data_dir: Path,
    family_filter: str | None = None,
    task_filter: str = "all",
) -> Iterator[dict[str, Any]]:
    catalog = read_json(data_dir / "catalog.json")
    families = catalog.get("families", [])
    if not isinstance(families, list):
        raise ValueError("catalog.families must be an array")

    valid_types = {"all"} | {kind for _, kind, _ in SPEC_TYPES}
    if task_filter not in valid_types:
        raise ValueError(f"Unsupported --type value: {task_filter}")

    selected = [
        family for family in families
        if family_filter is None or family.get("id") == family_filter
    ]
    if family_filter is not None and not selected:
        raise ValueError(f"Unknown family id: {family_filter}")

    for family in selected:
        relative_path = str(family.get("file") or "")
        relative_parts = Path(relative_path).parts
        if (
            not relative_path.startswith("families/")
            or ".." in relative_parts
            or Path(relative_path).is_absolute()
        ):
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
                raise ValueError(
                    f"{track.get('id')}: familyId does not match {family.get('id')}"
                )
            for list_key, kind, _ in SPEC_TYPES:
                if task_filter not in ("all", kind):
                    continue
                specifications = track.get(list_key, [])
                if not isinstance(specifications, list):
                    raise ValueError(f"{track.get('id')}: {list_key} must be an array")
                for index, specification in enumerate(specifications):
                    if not isinstance(specification, dict):
                        raise ValueError(
                            f"{track.get('id')}: {list_key}[{index}] must be an object"
                        )
                    yield build_task(family, track, kind, index, specification)


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description="Export all media specifications into a streaming JSONL production queue."
    )
    parser.add_argument(
        "--data-dir",
        type=Path,
        default=DEFAULT_DATA_DIR,
        help="Education catalog directory (default: assets/education-domains).",
    )
    parser.add_argument(
        "--family",
        help="Optional family ID, for example 01-medicine.",
    )
    parser.add_argument(
        "--type",
        choices=["all", "drawing", "3d-model", "animation", "simulation"],
        default="all",
        help="Export all deliverable types or one selected type.",
    )
    parser.add_argument(
        "--output",
        type=Path,
        default=DEFAULT_OUTPUT,
        help="Destination JSONL file (default: build/media-production-queue.jsonl).",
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
    counts: Counter[str] = Counter()
    total = 0

    with args.output.open("w", encoding="utf-8", newline="\n") as output:
        for task in iter_tasks(args.data_dir, args.family, args.type):
            if args.limit is not None and total >= args.limit:
                break
            output.write(json.dumps(task, ensure_ascii=False, separators=(",", ":")))
            output.write("\n")
            counts[task["taskType"]] += 1
            total += 1

    print(json.dumps({
        "status": "ok",
        "tasksWritten": total,
        "countsByType": dict(sorted(counts.items())),
        "family": args.family or "all",
        "type": args.type,
        "output": str(args.output),
        "note": "Structured production queue only; no media generation was run.",
    }, ensure_ascii=False, indent=2))
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except (OSError, ValueError) as error:
        print(json.dumps({"status": "failed", "error": str(error)}, ensure_ascii=False), file=sys.stderr)
        raise SystemExit(1)
