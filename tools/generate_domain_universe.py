#!/usr/bin/env python3
"""Build a deterministic 100,000-entry educational domain universe in ZIP shards.

The universe is a structured expansion of 200 reviewed specialty anchors across
learner audiences, application contexts and proficiency bands. It creates two
distinct, domain-labelled SVG learning diagrams per entry. These are teaching
templates, not expert-certified scientific illustrations.
"""
from __future__ import annotations

import argparse
import hashlib
import html
import json
import math
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
DEFAULT_TAXONOMY = ROOT / "assets/education-domains/domain-taxonomy-200.json"

AUDIENCES = [
    ("school", "طلاب المدارس", "school learners"),
    ("university", "طلاب الجامعات", "university students"),
    ("vocational", "المتعلمون المهنيون", "vocational learners"),
    ("professional", "الممارسون المختصون", "working professionals"),
    ("educator", "المعلمون والمدربون", "educators and trainers"),
]
CONTEXTS = [
    ("fundamentals", "المفاهيم والأساسيات", "concepts and fundamentals"),
    ("laboratory", "التطبيقات المخبرية", "laboratory applications"),
    ("fieldwork", "التطبيقات الميدانية", "field applications"),
    ("design", "التصميم والتخطيط", "design and planning"),
    ("maintenance", "التشغيل والصيانة", "operation and maintenance"),
    ("diagnostics", "الفحص وتحليل المشكلات", "inspection and diagnostics"),
    ("safety", "السلامة وإدارة المخاطر", "safety and risk management"),
    ("quality", "الجودة والتحقق", "quality and verification"),
    ("research", "البحث والتطوير", "research and development"),
    ("management", "الإدارة واتخاذ القرار", "management and decision making"),
]
LEVELS = [
    ("intro", "تمهيدي", "introductory"),
    ("basic", "أساسي", "basic"),
    ("intermediate", "متوسط", "intermediate"),
    ("advanced", "متقدم", "advanced"),
    ("specialist", "تخصصي", "specialist"),
    ("practitioner", "تطبيقي", "practitioner"),
    ("supervisor", "إشرافي", "supervisory"),
    ("analyst", "تحليلي", "analytical"),
    ("designer", "تصميمي", "design"),
    ("researcher", "بحثي", "research"),
]
DOMAINS_PER_ANCHOR = len(AUDIENCES) * len(CONTEXTS) * len(LEVELS)
TOTAL_DOMAINS = 200 * DOMAINS_PER_ANCHOR
DRAWINGS_PER_DOMAIN = 3

def load_anchors(path: Path):
    payload = json.loads(path.read_text(encoding="utf-8"))
    anchors = payload["domains"]
    if len(anchors) != 200 or len({x["id"] for x in anchors}) != 200:
        raise ValueError("The seed taxonomy must contain 200 unique specialty anchors.")
    if len({x["titleAr"] for x in anchors}) != 200:
        raise ValueError("Duplicate specialty names in seed taxonomy.")
    profile_ids = {x.get("visualizationProfileId") for x in anchors}
    if profile_ids != {f"G{i:02d}" for i in range(1, 21)}:
        raise ValueError("The seed taxonomy must define all 20 group-specific visual profiles.")
    for anchor in anchors:
        if len(anchor.get("visualizationExamplesAr", [])) < 6:
            raise ValueError(f"Specialty {anchor['id']} has fewer than six visual examples.")
        if not anchor.get("specialtyScopeNoteAr", "").strip():
            raise ValueError(f"Specialty {anchor['id']} is missing its scope and safety note.")
    return anchors

def iter_domains(anchors):
    seen = set()
    number = 0
    for anchor in anchors:
        for audience in AUDIENCES:
            for context in CONTEXTS:
                for level in LEVELS:
                    number += 1
                    aid, ar_audience, en_audience = audience
                    cid, ar_context, en_context = context
                    lid, ar_level, en_level = level
                    title_ar = f'{anchor["titleAr"]} — {ar_audience} — {ar_context} — {ar_level}'
                    title_en = f'{anchor["titleEn"]} — {en_audience} — {en_context} — {en_level}'
                    if title_ar in seen:
                        raise ValueError(f"Duplicate generated domain: {title_ar}")
                    seen.add(title_ar)
                    key = f'{anchor["id"]}-{aid}-{cid}-{lid}'
                    digest = hashlib.sha256(key.encode()).hexdigest()[:12]
                    yield {
                        "id": f"DOM-{number:06d}",
                        "domainKind": "composite-learning-track",
                        "isIndependentSpecialty": False,
                        "taxonomySource": "assets/education-domains/domain-taxonomy-200.json",
                        "slug": key.lower(),
                        "stableKey": digest,
                        "titleAr": title_ar,
                        "titleEn": title_en,
                        "anchorId": anchor["id"],
                        "anchorTitleAr": anchor["titleAr"],
                        "anchorTitleEn": anchor["titleEn"],
                        "groupId": anchor["groupId"],
                        "groupTitleAr": anchor["groupTitleAr"],
                        "groupTitleEn": anchor["groupTitleEn"],
                        "audience": {"id": aid, "titleAr": ar_audience, "titleEn": en_audience},
                        "context": {"id": cid, "titleAr": ar_context, "titleEn": en_context},
                        "proficiency": {"id": lid, "titleAr": ar_level, "titleEn": en_level},
                        "learningAxes": list(anchor.get("subdomains", [])),
                        "visualizationProfileId": anchor["visualizationProfileId"],
                        "visualizationExamplesAr": list(anchor["visualizationExamplesAr"]),
                        "specialtyScopeNoteAr": anchor["specialtyScopeNoteAr"],
                        "visualizationPlan": ["concept-map", "process-flow"],
                        "reviewStatus": "generated-structured-outline",
                        "expertReviewRequired": True,
                    }

def svg_diagram(domain, variant):
    title = html.escape(domain["titleAr"])
    anchor = html.escape(domain["anchorTitleAr"])
    context = html.escape(domain["context"]["titleAr"])
    audience = html.escape(domain["audience"]["titleAr"])
    level = html.escape(domain["proficiency"]["titleAr"])
    stable = domain["stableKey"]
    colors = ["#315f9b", "#258477", "#9364a9", "#c17a39", "#3d829e"]
    color = colors[int(stable[:2], 16) % len(colors)]
    if variant == 1:
        nodes = [
            (640, 170, anchor),
            (260, 390, context),
            (640, 510, audience),
            (1020, 390, level),
        ]
        shapes = []
        for x, y, label in nodes:
            shapes.append(f'<rect x="{x-145}" y="{y-48}" width="290" height="96" rx="18" fill="#fff" stroke="{color}" stroke-width="4"/>')
            shapes.append(f'<text x="{x}" y="{y+7}" text-anchor="middle" font-size="22" font-weight="700">{label}</text>')
        for x, y in ((260,390),(640,510),(1020,390)):
            shapes.append(f'<path d="M640 220 L{x} {y-58}" stroke="{color}" stroke-width="6" fill="none"/>')
        kind = "concept-map"
        subtitle = "خريطة مفاهيم المجال"
    elif variant == 2:
        stages = [anchor, context, audience, level]
        shapes = []
        for i, label in enumerate(stages):
            y = 175 + i * 130
            shapes.append(f'<rect x="245" y="{y}" width="790" height="88" rx="16" fill="#fff" stroke="{color}" stroke-width="4"/>')
            shapes.append(f'<text x="640" y="{y+54}" text-anchor="middle" font-size="23" font-weight="700">{label}</text>')
            if i < 3:
                shapes.append(f'<path d="M640 {y+88} v38" stroke="{color}" stroke-width="6" fill="none"/>')
        kind = "process-flow"
        subtitle = "تسلسل تعلم وتطبيق المجال"
    elif variant == 3:
        examples = domain["visualizationExamplesAr"]
        shapes = []
        for index, label in enumerate(examples[:6]):
            column = index % 3
            row = index // 3
            x = 55 + column * 410
            y = 160 + row * 225
            shapes.append(f'<rect x="{x}" y="{y}" width="370" height="175" rx="18" fill="#fff" stroke="{color}" stroke-width="4"/>')
            words = label.split()
            lines = []
            current = ""
            for word in words:
                candidate = f"{current} {word}".strip()
                if len(candidate) > 27 and current:
                    lines.append(current)
                    current = word
                else:
                    current = candidate
            if current:
                lines.append(current)
            lines = lines[:3]
            first_y = y + (175 - max(1, len(lines)) * 28) // 2 + 20
            for line_index, line in enumerate(lines):
                safe_line = html.escape(line)
                shapes.append(
                    f'<text x="{x+185}" y="{first_y+line_index*28}" text-anchor="middle" '
                    f'font-size="19" font-weight="700">{safe_line}</text>'
                )
        kind = "specialty-profile-board"
        subtitle = "ستة أنواع من الرسومات المقترحة لهذه المجموعة التخصصية"
    else:
        raise ValueError(f"Unsupported SVG drawing variant: {variant}")
    meta = html.escape(json.dumps({
        "domainId": domain["id"], "stableKey": stable, "drawingType": kind,
        "anchorId": domain["anchorId"], "visualizationProfileId": domain["visualizationProfileId"],
        "visualizationExamplesAr": domain["visualizationExamplesAr"],
        "specialtyScopeNoteAr": domain["specialtyScopeNoteAr"],
        "reviewStatus": "illustrative-needs-expert-review"
    }, ensure_ascii=False))
    footer = "لوحة خطة إنتاج — يلزم تدقيق خبير المجال؛ ليست رسومات علمية منفذة أو معتمدة" if variant == 3 else "مخطط تعليمي مولد آلياً — يلزم تدقيق خبير المجال"
    return f'''<svg xmlns="http://www.w3.org/2000/svg" width="1280" height="720" viewBox="0 0 1280 720" role="img" aria-label="{title}">
<metadata>{meta}</metadata><rect width="1280" height="720" rx="24" fill="#f2f6fb"/>
<style>text{{font-family:Arial,'Noto Sans Arabic',sans-serif;fill:#203047}}</style>
<text x="640" y="62" text-anchor="middle" font-size="29" font-weight="700">{title}</text>
<text x="640" y="105" text-anchor="middle" font-size="21">{subtitle}</text>
{"".join(shapes)}
<text x="640" y="685" text-anchor="middle" font-size="16">{footer}</text></svg>'''.encode("utf-8")

def generate(output: Path, taxonomy: Path, shard_size: int, limit: int | None = None):
    anchors = load_anchors(taxonomy)
    output.mkdir(parents=True, exist_ok=True)
    shard_entries = []
    shard_number = 0
    total = 0
    ids = set()
    index_path = output / "domain-index.jsonl"
    catalog_path = output / "domain-catalog.jsonl"
    with index_path.open("w", encoding="utf-8") as index, catalog_path.open("w", encoding="utf-8") as catalog:
        for domain in iter_domains(anchors):
            if limit is not None and total >= limit:
                break
            if domain["id"] in ids:
                raise ValueError("Duplicate domain ID")
            ids.add(domain["id"])
            catalog_record = {
                key: domain[key]
                for key in (
                    "id", "slug", "stableKey", "domainKind", "isIndependentSpecialty",
                    "taxonomySource", "titleAr", "titleEn", "anchorId", "anchorTitleAr",
                    "anchorTitleEn", "groupId", "groupTitleAr", "groupTitleEn",
                    "audience", "context", "proficiency", "learningAxes",
                    "visualizationProfileId", "visualizationExamplesAr",
                    "specialtyScopeNoteAr", "visualizationPlan", "reviewStatus",
                    "expertReviewRequired",
                )
            }
            catalog.write(json.dumps(catalog_record, ensure_ascii=False, separators=(",", ":")) + "\n")
            shard_entries.append(domain)
            total += 1
            if len(shard_entries) >= shard_size:
                shard_number += 1
                write_shard(output, shard_number, shard_entries, index)
                shard_entries = []
        if shard_entries:
            shard_number += 1
            write_shard(output, shard_number, shard_entries, index)
    manifest = {
        "schemaVersion": "1.0.0",
        "generatedDomains": total,
        "targetDomains": TOTAL_DOMAINS,
        "baseSpecialtyCount": len(anchors),
        "visualizationProfileCount": len({item.get("visualizationProfileId", item["groupId"]) for item in anchors}),
        "drawingsPerDomain": DRAWINGS_PER_DOMAIN,
        "generatedDrawings": total * DRAWINGS_PER_DOMAIN,
        "shardSize": shard_size,
        "shardCount": shard_number,
        "index": "domain-index.jsonl",
        "catalog": "domain-catalog.jsonl",
        "catalogRecords": total,
        "quality": "structured domain variants; specialist review required",
    }
    (output / "manifest.json").write_text(json.dumps(manifest, ensure_ascii=False, indent=2), encoding="utf-8")
    return manifest

def write_shard(output, number, domains, index):
    name = f"domains-{number:04d}.zip"
    path = output / name
    with zipfile.ZipFile(path, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=6) as archive:
        for domain in domains:
            base = f'{domain["id"]}-{domain["stableKey"]}'
            metadata_path = f'domains/{domain["id"]}/domain.json'
            archive.writestr(metadata_path, json.dumps(domain, ensure_ascii=False, indent=2))
            for variant in range(1, DRAWINGS_PER_DOMAIN + 1):
                drawing_path = f'domains/{domain["id"]}/drawings/{base}-{variant}.svg'
                svg = svg_diagram(domain, variant)
                archive.writestr(drawing_path, svg)
                index.write(json.dumps({
                    "domainId": domain["id"], "titleAr": domain["titleAr"],
                    "anchorId": domain["anchorId"],
                    "visualizationProfileId": domain["visualizationProfileId"],
                    "type": "svg", "variant": variant, "path": drawing_path,
                    "sha256": hashlib.sha256(svg).hexdigest(),
                }, ensure_ascii=False) + "\n")
        archive.writestr("shard-manifest.json", json.dumps({
            "shard": number, "domains": len(domains),
            "drawings": len(domains) * DRAWINGS_PER_DOMAIN,
        }, ensure_ascii=False, indent=2))

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--taxonomy", type=Path, default=DEFAULT_TAXONOMY)
    parser.add_argument("--output-dir", type=Path, default=Path("build/domain-universe"))
    parser.add_argument("--shard-size", type=int, default=1000)
    parser.add_argument("--limit", type=int)
    args = parser.parse_args()
    if args.shard_size < 1:
        parser.error("--shard-size must be positive")
    result = generate(args.output_dir, args.taxonomy, args.shard_size, args.limit)
    print(json.dumps(result, ensure_ascii=False, indent=2))

if __name__ == "__main__":
    main()
