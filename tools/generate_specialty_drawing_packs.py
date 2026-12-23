#!/usr/bin/env python3
"""Generate 100 editable SVG teaching drawings for each of 365 specialty anchors.

The pack is independent from the 100k composite learning tracks: grade, audience,
and training variants reuse the same canonical specialty pack rather than copying
the same subject library hundreds of times.
"""
from __future__ import annotations

import argparse
import hashlib
import html
import importlib.util
import json
import shutil
import zipfile
from pathlib import Path
from xml.etree import ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
DEFAULT_TAXONOMY = ROOT / "assets/education-domains/domain-taxonomy-200.json"
DEFAULT_STAGES = ROOT / "assets/education-domains/learning-stage-taxonomy.json"
DRAWING_TYPES = [
    "labeled-diagram",
    "process-flow",
    "concept-map",
    "comparison-matrix",
    "timeline",
    "hierarchy-tree",
    "cycle-diagram",
    "radial-map",
    "worked-example",
    "data-chart",
]
DRAWINGS_PER_SPECIALTY = 100
SPECIALTY_COUNT = 365

STAGE_BY_ID = None


def load_domain_universe_helpers():
    script = ROOT / "tools" / "generate_domain_universe.py"
    spec = importlib.util.spec_from_file_location("domain_universe_helpers", script)
    if spec is None or spec.loader is None:
        raise RuntimeError("Cannot load the shared specialty schematic renderer.")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


VISUAL_HELPERS = load_domain_universe_helpers()


def load_expanded_taxonomy(base_path: Path):
    script = ROOT / "tools" / "build_specialty_taxonomy.py"
    spec = importlib.util.spec_from_file_location("expanded_specialty_taxonomy", script)
    if spec is None or spec.loader is None:
        raise RuntimeError("Cannot load the expanded specialty taxonomy builder.")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module.build_taxonomy(ROOT, base_taxonomy_path=base_path)


def load_inputs(taxonomy_path: Path, stages_path: Path):
    taxonomy = load_expanded_taxonomy(taxonomy_path)
    stages = json.loads(stages_path.read_text(encoding="utf-8"))
    specialties = taxonomy.get("domains", [])
    stage_records = stages.get("stages", [])

    expected_count = taxonomy.get("domainCount", SPECIALTY_COUNT)
    if len(specialties) != expected_count:
        raise ValueError(f"Expected {expected_count} specialty anchors, found {len(specialties)}.")
    ids = [item.get("id") for item in specialties]
    names = [item.get("titleAr") for item in specialties]
    if len(set(ids)) != expected_count or len(set(names)) != expected_count:
        raise ValueError("Specialty identifiers and Arabic titles must both be unique.")
    if {item.get("visualizationProfileId") for item in specialties} != {f"G{i:02d}" for i in range(1, 21)}:
        raise ValueError("All twenty specialty-specific visual profiles must be represented.")
    if len(stage_records) != 10 or len({item["id"] for item in stage_records}) != 10:
        raise ValueError("The learning-stage taxonomy must contain ten unique stage bands.")
    for item in specialties:
        topics = topic_seeds(item)
        if len(topics) != 10 or len(set(topics)) != 10:
            raise ValueError(f"Specialty {item['id']} must define ten distinct topic seeds.")
    return specialties, stage_records


def topic_seeds(specialty):
    topics = [
        specialty["titleAr"],
        *specialty.get("subdomains", []),
        *specialty.get("visualizationExamplesAr", []),
    ]
    # The anchor taxonomy is validated to contain one subject title, three subdomains,
    # and six specialty examples: exactly ten topic seeds.
    return [str(value).strip() for value in topics if str(value).strip()]


def svg_text(label, x, y, width=330, font_size=18, max_chars=30):
    words = str(label).split()
    lines = []
    current = ""
    for word in words:
        candidate = f"{current} {word}".strip()
        if len(candidate) > max_chars and current:
            lines.append(current)
            current = word
        else:
            current = candidate
    if current:
        lines.append(current)
    lines = lines[:2]
    if not lines:
        lines = ["—"]
    line_height = font_size + 6
    start_y = y + (62 - len(lines) * line_height) // 2 + font_size
    return "".join(
        f'<text x="{x + width / 2:.1f}" y="{start_y + i * line_height}" '
        f'text-anchor="middle" font-size="{font_size}" font-weight="700">{html.escape(line)}</text>'
        for i, line in enumerate(lines)
    )


def make_svg(specialty, stage, topic, topic_index, drawing_type, drawing_variant):
    title = specialty["titleAr"]
    group = specialty["groupTitleAr"]
    stable = hashlib.sha256(
        f'{specialty["id"]}|{stage["id"]}|{topic_index}|{drawing_type}'.encode("utf-8")
    ).hexdigest()
    colors = ["#315f9b", "#258477", "#9364a9", "#c17a39", "#3d829e"]
    color = colors[int(stable[:2], 16) % len(colors)]
    title_xml = html.escape(title)
    topic_xml = html.escape(topic)
    stage_xml = html.escape(stage["titleAr"])

    def line(x1, y1, x2, y2, width=5, dash=None):
        dash_attr = f' stroke-dasharray="{dash}"' if dash else ""
        return f'<path d="M{x1} {y1} L{x2} {y2}" stroke="{color}" stroke-width="{width}" fill="none"{dash_attr}/>'

    def card(x, y, w, h, heading, value, fill="#fff"):
        return (
            f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="14" fill="{fill}" stroke="{color}" stroke-width="4"/>'
            f'<text x="{x + w / 2}" y="{y + 28}" text-anchor="middle" font-size="17" font-weight="700">{html.escape(str(heading))}</text>'
            + svg_text(value, x + 7, y + 31, w - 14, 15, max(15, int(w / 10)))
        )

    def node(cx, cy, rx, ry, value, fill="#fff"):
        return (
            f'<ellipse cx="{cx}" cy="{cy}" rx="{rx}" ry="{ry}" fill="{fill}" stroke="{color}" stroke-width="4"/>'
            + svg_text(value, cx - rx + 5, cy - ry + 2, 2 * rx - 10, 15, max(14, int(rx / 5)))
        )

    shapes = []
    if drawing_variant == 1:
        # Preserve the 20 group-specific geometries already reviewed in the main catalog.
        profile_domain = dict(specialty)
        profile_domain["anchorTitleAr"] = specialty["titleAr"]
        shapes.extend(VISUAL_HELPERS.specialty_schematic(profile_domain, color))
        shapes.append(card(815, 145, 390, 108, "موضوع الرسم", topic))
        shapes.append(card(815, 275, 390, 108, "مرحلة التعلم", stage["titleAr"]))
        shapes.append(card(815, 405, 390, 108, "مجال التخصص", group))
        subtitle = "رسم توضيحي تخصصي مُعنون"
    elif drawing_variant == 2:
        sequence = [title, topic, stage["scope"], "تطبيق ومراجعة"]
        for i, label in enumerate(sequence):
            y = 135 + i * 138
            shapes.append(card(230, y, 820, 94, f"الخطوة {i + 1}", label))
            if i < 3:
                shapes.append(line(640, y + 94, 640, y + 130, 5))
        subtitle = "تسلسل الفهم والتطبيق"
    elif drawing_variant == 3:
        positions = [(640, 355), (245, 205), (1035, 205), (245, 535), (1035, 535)]
        labels = [topic, "المفاهيم الأساسية", "الأدوات والتقنيات", "التطبيق العملي", stage["titleAr"]]
        for x, y in positions[1:]:
            shapes.append(line(positions[0][0], positions[0][1], x, y, 5))
        shapes.append(node(640, 355, 190, 100, title, "#eaf1fb"))
        for (x, y), label in zip(positions[1:], labels[1:]):
            shapes.append(node(x, y, 160, 74, label))
        subtitle = "خريطة مفاهيم وعلاقات"
    elif drawing_variant == 4:
        shapes.extend([
            card(90, 150, 525, 94, "المحور الأول", topic, "#eaf1fb"),
            card(665, 150, 525, 94, "المحور الثاني", stage["scope"], "#eaf7f4"),
            card(90, 285, 525, 100, "التعريف", "المفهوم والخصائص"),
            card(665, 285, 525, 100, "التطبيق", "الخطوات والأدوات"),
            card(90, 425, 525, 100, "التقويم", "الملاحظة والتحقق"),
            card(665, 425, 525, 100, "السلامة والجودة", specialty.get("specialtyScopeNoteAr", "مراجعة المختص")),
        ])
        subtitle = "مصفوفة مقارنة تعليمية"
    elif drawing_variant == 5:
        positions = [170, 480, 800, 1110]
        labels = [title, topic, stage["scope"], "المراجعة"]
        shapes.append(line(130, 360, 1150, 360, 7))
        for i, (x, label) in enumerate(zip(positions, labels)):
            y = 175 if i % 2 == 0 else 425
            shapes.append(f'<circle cx="{x}" cy="360" r="17" fill="{color}"/>')
            shapes.append(card(x - 118, y, 236, 112, f"محطة {i + 1}", label))
            shapes.append(line(x, 360, x, y + (112 if y < 360 else 0), 3))
        subtitle = "خط زمني ومراحل التعلم"
    elif drawing_variant == 6:
        shapes.append(card(420, 125, 440, 95, "التخصص", title, "#eaf1fb"))
        branches = ["مفاهيم", "أدوات", "تطبيقات", "تقويم"]
        xs = [155, 465, 815, 1125]
        for x, label in zip(xs, branches):
            shapes.append(line(640, 220, x, 340, 4))
            shapes.append(card(x - 125, 340, 250, 118, label, topic if label == "مفاهيم" else stage["scope"]))
        shapes.append(card(300, 520, 680, 86, "الفئة التعليمية", stage["titleAr"]))
        subtitle = "شجرة هرمية للموضوع"
    elif drawing_variant == 7:
        coords = [(640, 170), (1000, 360), (640, 550), (280, 360)]
        labels = [title, topic, stage["scope"], "تطبيق ومراجعة"]
        for i in range(4):
            x1, y1 = coords[i]
            x2, y2 = coords[(i + 1) % 4]
            shapes.append(line(x1, y1, x2, y2, 5, "10 8"))
        for (x, y), label in zip(coords, labels):
            shapes.append(node(x, y, 145, 62, label))
        shapes.append(node(640, 360, 118, 66, "دورة التعلم", "#eaf1fb"))
        subtitle = "دورة مترابطة للموضوع"
    elif drawing_variant == 8:
        center = (640, 360)
        outer = [(245, 175), (1035, 175), (245, 555), (1035, 555)]
        labels = [topic, stage["titleAr"], stage["scope"], specialty.get("subdomains", ["المحاور"])[0]]
        for x, y in outer:
            shapes.append(line(center[0], center[1], x, y, 5))
        shapes.append(node(640, 360, 180, 96, title, "#eaf1fb"))
        for (x, y), label in zip(outer, labels):
            shapes.append(node(x, y, 160, 70, label))
        subtitle = "خريطة شعاعية للتخصص"
    elif drawing_variant == 9:
        shapes.extend([
            card(130, 135, 1020, 106, "المهمة أو السؤال", topic),
            card(130, 270, 1020, 106, "المعرفة المطلوبة", stage["scope"]),
            card(130, 405, 1020, 106, "التطبيق أو التحليل", title),
            card(130, 540, 1020, 92, "التقويم والتفسير", "دوّن الملاحظة والنتيجة وراجع المصدر"),
        ])
        subtitle = "مثال تطبيقي بصري"
    elif drawing_variant == 10:
        shapes.append('<path d="M145 585 H1150 M170 585 V165" stroke="#66768b" stroke-width="4" fill="none"/>')
        for y in (245, 330, 415, 500):
            shapes.append(line(170, y, 1150, y, 2, "6 9"))
        for i, label in enumerate([title, topic, stage["scope"], "الملاحظة والقياس"]):
            x = 245 + i * 235
            shapes.append(f'<rect x="{x}" y="390" width="118" height="195" rx="8" fill="none" stroke="{color}" stroke-width="4" stroke-dasharray="8 6"/>')
            shapes.append(svg_text(label, x - 35, 595, 190, 14, 22))
        shapes.append(card(335, 155, 610, 80, "مساحة بيانات", "أدخل قياسات أو بيانات موثقة من المنهج أو التجربة"))
        subtitle = "قالب بيانات قابل للتعبئة"
    else:
        raise ValueError(f"Unsupported drawing variant: {drawing_variant}")

    metadata = {
        "specialtyId": specialty["id"],
        "specialtyTitleAr": title,
        "groupId": specialty["groupId"],
        "groupTitleAr": group,
        "stageId": stage["id"],
        "stageTitleAr": stage["titleAr"],
        "gradeCodes": stage.get("gradeCodes", []),
        "topicIndex": topic_index + 1,
        "topicAr": topic,
        "drawingVariant": drawing_variant,
        "drawingType": DRAWING_TYPES[drawing_variant - 1],
        "reviewStatus": "illustrative-needs-expert-review",
        "specialtyScopeNoteAr": specialty.get("specialtyScopeNoteAr", ""),
    }
    metadata_xml = html.escape(json.dumps(metadata, ensure_ascii=False, separators=(",", ":")))
    footer = "رسمة تعليمية مولدة آلياً — راجع المنهج وتحقق من دقة التخصص قبل الاعتماد"
    return f'''<svg xmlns="http://www.w3.org/2000/svg" width="1280" height="720" viewBox="0 0 1280 720" role="img" aria-label="{title_xml}">
<metadata>{metadata_xml}</metadata>
<rect width="1280" height="720" rx="24" fill="#f3f7fc"/>
<style>text{{font-family:Arial,'Noto Sans Arabic',sans-serif;fill:#203047}}</style>
<text x="640" y="60" text-anchor="middle" font-size="29" font-weight="700">{title_xml}</text>
<text x="640" y="104" text-anchor="middle" font-size="21">{html.escape(stage["titleAr"])} — {html.escape(stage["scope"])}</text>
<text x="640" y="680" text-anchor="middle" font-size="16">{footer}</text>
{"".join(shapes)}
</svg>'''.encode("utf-8")


def build_pack(specialty, stages, output_zip, index_writer):
    topics = topic_seeds(specialty)
    pack_manifest = {
        "schemaVersion": "1.0.0",
        "specialtyId": specialty["id"],
        "specialtyTitleAr": specialty["titleAr"],
        "groupId": specialty["groupId"],
        "groupTitleAr": specialty["groupTitleAr"],
        "drawingsPerSpecialty": DRAWINGS_PER_SPECIALTY,
        "stageBandCount": len(stages),
        "drawingTypes": DRAWING_TYPES,
        "reviewNotice": "رسومات تعليمية أولية؛ يلزم تدقيق مختص ومطابقة المنهج قبل الاستخدام المهني."
    }
    seen_hashes = set()
    with zipfile.ZipFile(output_zip, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=6) as archive:
        archive.writestr("specialty-manifest.json", json.dumps(pack_manifest, ensure_ascii=False, indent=2))
        for stage_index, (topic, stage) in enumerate(zip(topics, stages)):
            for variant, drawing_type in enumerate(DRAWING_TYPES, start=1):
                number = stage_index * len(DRAWING_TYPES) + variant
                relative_path = f"drawings/{number:03d}-stage-{stage_index + 1:02d}-{drawing_type}.svg"
                payload = make_svg(specialty, stage, topic, stage_index, drawing_type, variant)
                digest = hashlib.sha256(payload).hexdigest()
                if digest in seen_hashes:
                    raise ValueError(f"Duplicate SVG in specialty pack {specialty['id']}: {relative_path}")
                seen_hashes.add(digest)
                archive.writestr(relative_path, payload)
                index_writer.write(json.dumps({
                    "specialtyId": specialty["id"],
                    "specialtyTitleAr": specialty["titleAr"],
                    "groupId": specialty["groupId"],
                    "stageId": stage["id"],
                    "gradeCodes": stage.get("gradeCodes", []),
                    "topicAr": topic,
                    "drawingVariant": variant,
                    "drawingType": drawing_type,
                    "path": relative_path,
                    "sha256": digest,
                }, ensure_ascii=False, separators=(",", ":")) + "\n")
    return len(seen_hashes)


def generate(output_dir: Path, taxonomy_path: Path = DEFAULT_TAXONOMY, stages_path: Path = DEFAULT_STAGES, limit: int | None = None):
    specialties, stages = load_inputs(taxonomy_path, stages_path)
    selected = specialties if limit is None else specialties[:limit]
    if output_dir.exists():
        for child in output_dir.iterdir():
            if child.is_file():
                child.unlink()
            elif child.is_dir():
                shutil.rmtree(child)
    output_dir.mkdir(parents=True, exist_ok=True)
    packs_dir = output_dir / "packs"
    packs_dir.mkdir()
    catalog = []
    total_drawings = 0
    index_path = output_dir / "drawing-index.jsonl"
    with index_path.open("w", encoding="utf-8") as index:
        for specialty in selected:
            safe_name = "".join(ch.lower() if ch.isalnum() else "-" for ch in specialty["titleEn"]).strip("-")
            pack_name = f'{specialty["id"]}-{safe_name}.zip'
            output_zip = packs_dir / pack_name
            count = build_pack(specialty, stages, output_zip, index)
            total_drawings += count
            catalog.append({
                "specialtyId": specialty["id"],
                "specialtyTitleAr": specialty["titleAr"],
                "specialtyTitleEn": specialty["titleEn"],
                "groupId": specialty["groupId"],
                "groupTitleAr": specialty["groupTitleAr"],
                "packFile": f"packs/{pack_name}",
                "drawings": count,
                "stageBands": len(stages),
                "drawingTypes": len(DRAWING_TYPES),
            })
    manifest = {
        "schemaVersion": "1.0.0",
        "baseSpecialties": len(specialties),
        "generatedPacks": len(selected),
        "drawingsPerSpecialty": DRAWINGS_PER_SPECIALTY,
        "stageBandCount": len(stages),
        "drawingTypeCount": len(DRAWING_TYPES),
        "generatedDrawings": total_drawings,
        "catalog": "specialty-catalog.json",
        "index": "drawing-index.jsonl",
        "masterArchive": "specialty-drawing-library.zip",
        "masterPackPathPattern": "specialties/{specialtyId}.zip",
        "reviewStatus": "illustrative-needs-expert-review",
    }
    catalog_path = output_dir / "specialty-catalog.json"
    catalog_path.write_text(json.dumps(catalog, ensure_ascii=False, indent=2), encoding="utf-8")
    (output_dir / "manifest.json").write_text(json.dumps(manifest, ensure_ascii=False, indent=2), encoding="utf-8")

    # One master ZIP allows the Android app to import the whole library once and
    # stream only the selected specialty's nested 100-drawing pack on demand.
    master_path = output_dir / manifest["masterArchive"]
    with zipfile.ZipFile(master_path, "w", compression=zipfile.ZIP_STORED) as master:
        master.writestr("library-manifest.json", json.dumps({
            **manifest,
            "libraryType": "scrip-specialty-drawing-library",
            "includedSpecialtyIds": [item["specialtyId"] for item in catalog],
        }, ensure_ascii=False, indent=2))
        master.write(catalog_path, "specialty-catalog.json")
        for item in catalog:
            pack_path = output_dir / item["packFile"]
            master.write(pack_path, "specialties/" + item["specialtyId"] + ".zip")
    return manifest


def main():
    parser = argparse.ArgumentParser(description="Generate 100 unique educational SVG drawings per specialty.")
    parser.add_argument("--output-dir", type=Path, default=Path("build/specialty-drawings"))
    parser.add_argument("--taxonomy", type=Path, default=DEFAULT_TAXONOMY)
    parser.add_argument("--stages", type=Path, default=DEFAULT_STAGES)
    parser.add_argument("--limit", type=int)
    args = parser.parse_args()
    result = generate(args.output_dir, args.taxonomy, args.stages, args.limit)
    print(json.dumps(result, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
