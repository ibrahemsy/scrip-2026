#!/usr/bin/env python3
"""Generate the complete offline education-media ZIP from the repository catalog.

This creates real files (SVG, GLB, animated HTML and interactive HTML) using
deterministic templates. It does not call image/video AI services. Domain-specific
scientific models still require specialist authoring and review.
"""
from __future__ import annotations

import argparse
import hashlib
import html
import json
import math
import struct
import sys
import zipfile
from collections import Counter
from pathlib import Path
from typing import Any, Iterator

ROOT = Path(__file__).resolve().parents[1]
DATA_DIR = ROOT / "assets" / "education-domains"
DEFAULT_OUTPUT = ROOT / "build" / "education-media-library.zip"
ZIP_TIME = (2020, 1, 1, 0, 0, 0)
EXPECTED_PER_TRACK = {"drawings": 8, "models3d": 3, "animations": 3, "simulations": 3}


def load_json(path: Path) -> dict[str, Any]:
    with path.open("r", encoding="utf-8") as stream:
        value = json.load(stream)
    if not isinstance(value, dict):
        raise ValueError(f"{path}: expected a JSON object")
    return value


def safe_name(value: str) -> str:
    import re
    result = re.sub(r"[^A-Za-z0-9_-]+", "-", str(value)).strip("-_")
    return result or "item"


def xml(value: Any) -> str:
    return html.escape(str(value or ""), quote=True)


def card(x: int, y: int, width: int, height: int, heading: str, body: str) -> str:
    return (
        f'<rect x="{x}" y="{y}" width="{width}" height="{height}" rx="22" '
        'fill="#fff" stroke="#9cb2d1" stroke-width="3"/>'
        f'<text x="{x + width // 2}" y="{y + 46}" text-anchor="middle" '
        f'class="label" direction="rtl">{xml(heading)}</text>'
        f'<foreignObject x="{x + 18}" y="{y + 62}" width="{width - 36}" height="{height - 72}">'
        '<div xmlns="http://www.w3.org/1999/xhtml" '
        'style="font:18px Arial,sans-serif;color:#405675;text-align:center;'
        f'direction:rtl;overflow-wrap:anywhere">{xml(body)}</div></foreignObject>'
    )


def node(cx: int, cy: int, rx: int, ry: int, label: str) -> str:
    return (
        f'<ellipse cx="{cx}" cy="{cy}" rx="{rx}" ry="{ry}" class="node"/>'
        f'<text x="{cx}" y="{cy}" text-anchor="middle" dominant-baseline="middle" '
        f'class="label" direction="rtl">{xml(label)}</text>'
    )


def render_svg(track: dict[str, Any], spec: dict[str, Any], index: int) -> bytes:
    title = str(spec.get("titleAr") or track.get("titleAr") or "رسم تعليمي")
    subject = str(track.get("subjectAreaAr") or "")
    focus = str(track.get("competencyFocusAr") or "")
    objectives = track.get("learningObjectivesAr") or []
    objectives = [str(x) for x in objectives]
    while len(objectives) < 3:
        objectives.append(title)
    kind = str(spec.get("type") or "labeled-diagram")

    if kind in {"process-flow", "step-sequence"}:
        body = (
            '<path d="M190 350 H1080" stroke="#3566a8" stroke-width="5" '
            'stroke-dasharray="10 9" fill="none"/>'
            + card(170, 245, 270, 210, "01", objectives[0])
            + card(505, 245, 270, 210, "02", objectives[1])
            + card(840, 245, 270, 210, "03", objectives[2])
        )
    elif kind == "concept-map":
        body = (
            '<path d="M640 345 L330 205 M640 345 L950 205 M640 345 L330 535 '
            'M640 345 L950 535" stroke="#6b83ae" stroke-width="5" fill="none"/>'
            + node(640, 345, 235, 145, subject)
            + node(330, 205, 200, 112, focus)
            + node(950, 205, 200, 112, "المفاهيم")
            + node(330, 535, 200, 112, "التطبيق")
            + node(950, 535, 200, 112, "التقييم")
        )
    elif kind == "comparison-chart":
        body = (
            card(150, 235, 450, 300, "المفهوم", objectives[0])
            + card(680, 235, 450, 300, "التطبيق", objectives[1])
            + '<path d="M640 245 V540" stroke="#91a2be" stroke-width="4" stroke-dasharray="9 9"/>'
        )
    elif kind == "cross-section":
        body = (
            '<circle cx="640" cy="385" r="220" fill="#e8eff9" stroke="#456da9" stroke-width="8"/>'
            '<circle cx="640" cy="385" r="165" fill="#c9ddf4" stroke="#456da9" stroke-width="6"/>'
            '<circle cx="640" cy="385" r="108" fill="#a9c6e8" stroke="#456da9" stroke-width="6"/>'
            '<circle cx="640" cy="385" r="48" fill="#648bbe"/>'
            '<path d="M795 235 L1030 130 H1160" stroke="#304f7e" stroke-width="4" fill="none"/>'
            '<text x="1150" y="115" text-anchor="end" class="label">طبقة خارجية</text>'
            '<path d="M760 385 H1090" stroke="#304f7e" stroke-width="4"/>'
            '<text x="1150" y="375" text-anchor="end" class="label">بنية داخلية</text>'
            + card(115, 520, 350, 115, "ملاحظة", "مقطع توضيحي عام يحتاج إلى تخصيص علمي")
        )
    elif kind == "worked-example":
        body = (
            card(165, 220, 950, 160, "المعطيات", objectives[0])
            + card(165, 405, 950, 110, "خطوة التحليل", objectives[1])
            + card(165, 540, 950, 110, "النتيجة والتفسير", objectives[2])
        )
    else:
        body = (
            card(150, 230, 440, 190, "الفكرة الأساسية", objectives[0])
            + card(690, 230, 440, 190, "المفهوم المرتبط", objectives[1])
            + card(420, 465, 440, 155, "التطبيق والتقييم", objectives[2])
        )

    svg = f'''<svg xmlns="http://www.w3.org/2000/svg" width="1280" height="720"
 viewBox="0 0 1280 720" role="img" aria-label="{xml(title)}">
<defs><linearGradient id="bg" x1="0" y1="0" x2="1" y2="1">
<stop stop-color="#f7faff"/><stop offset="1" stop-color="#e9f0fa"/></linearGradient></defs>
<style>
text{{font-family:Arial,'Noto Sans Arabic',sans-serif;fill:#21324d}}
.title{{font-size:34px;font-weight:700}}.subtitle{{font-size:20px;fill:#5b6e8a}}
.label{{font-size:23px;font-weight:700}}.small{{font-size:17px;fill:#536781}}
.node{{fill:#fff;stroke:#5477a8;stroke-width:4}}
</style>
<rect width="1280" height="720" rx="28" fill="url(#bg)"/>
<text x="640" y="65" text-anchor="middle" class="title" direction="rtl">{xml(title)}</text>
<text x="640" y="105" text-anchor="middle" class="subtitle" direction="rtl">{xml(subject)} — {xml(focus)}</text>
{body}
<rect x="34" y="665" width="1212" height="2" fill="#cbd6e6"/>
<text x="640" y="698" text-anchor="middle" class="small" direction="rtl">
رسم تعليمي مولّد آلياً • {xml(spec.get("briefAr") or title)} • راجع الدقة العلمية قبل الاستخدام
</text></svg>'''
    return svg.encode("utf-8")


def render_glb(track: dict[str, Any], spec: dict[str, Any], index: int) -> bytes:
    # Reusable, valid glTF 2.0 primitive. This is a generic placeholder mesh,
    # not a claim that anatomy or machinery has been reconstructed accurately.
    vertices = [
        (-0.5, -0.5, -0.5), (0.5, -0.5, -0.5), (0.5, 0.5, -0.5), (-0.5, 0.5, -0.5),
        (-0.5, -0.5, 0.5), (0.5, -0.5, 0.5), (0.5, 0.5, 0.5), (-0.5, 0.5, 0.5),
    ]
    indices = [0, 2, 1, 0, 3, 2, 4, 5, 6, 4, 6, 7, 0, 1, 5, 0, 5, 4,
               2, 3, 7, 2, 7, 6, 0, 4, 7, 0, 7, 3, 1, 2, 6, 1, 6, 5]
    vertex_bytes = b"".join(struct.pack("<3f", *v) for v in vertices)
    index_bytes = b"".join(struct.pack("<H", i) for i in indices)
    binary = vertex_bytes + index_bytes
    binary += b"\0" * ((4 - len(binary) % 4) % 4)
    gltf = {
        "asset": {"version": "2.0", "generator": "Scrip 2026 offline media template generator",
                  "extras": {"review": "generic illustrative primitive; requires domain-specific replacement"}},
        "scene": 0,
        "scenes": [{"nodes": [0]}],
        "nodes": [{"mesh": 0, "name": f'{track.get("titleEn", track.get("titleAr", "Learning track"))} — {spec.get("type", "model")}'}],
        "meshes": [{"name": f'{track.get("subjectAreaEn", "Educational")} generic primitive',
                    "primitives": [{"attributes": {"POSITION": 0}, "indices": 1, "material": 0, "mode": 4}]}],
        "materials": [{"name": "Illustrative blue material",
                       "pbrMetallicRoughness": {"baseColorFactor": [0.26, 0.48, 0.78, 1.0],
                                                "metallicFactor": 0.05, "roughnessFactor": 0.72}}],
        "buffers": [{"byteLength": len(vertex_bytes) + len(index_bytes)}],
        "bufferViews": [
            {"buffer": 0, "byteOffset": 0, "byteLength": len(vertex_bytes), "target": 34962},
            {"buffer": 0, "byteOffset": len(vertex_bytes), "byteLength": len(index_bytes), "target": 34963},
        ],
        "accessors": [
            {"bufferView": 0, "componentType": 5126, "count": 8, "type": "VEC3",
             "min": [-0.5, -0.5, -0.5], "max": [0.5, 0.5, 0.5]},
            {"bufferView": 1, "componentType": 5123, "count": len(indices), "type": "SCALAR"},
        ],
    }
    json_chunk = json.dumps(gltf, ensure_ascii=False, separators=(",", ":")).encode("utf-8")
    json_chunk += b" " * ((4 - len(json_chunk) % 4) % 4)
    total = 12 + 8 + len(json_chunk) + 8 + len(binary)
    return (struct.pack("<III", 0x46546C67, 2, total)
            + struct.pack("<II", len(json_chunk), 0x4E4F534A) + json_chunk
            + struct.pack("<II", len(binary), 0x004E4942) + binary)


def render_animation(track: dict[str, Any], spec: dict[str, Any], index: int) -> bytes:
    steps = spec.get("sequence") or ["المقدمة", "الفكرة الرئيسية", "الشرح", "المراجعة"]
    duration = max(5, min(180, int(spec.get("durationSeconds", 20))))
    title = html.escape(f'{track.get("titleAr", "")} — {spec.get("type", "animation")}')
    step_json = json.dumps([str(x) for x in steps], ensure_ascii=False).replace("</", "<\\/")
    page = f'''<!doctype html><html lang="ar" dir="rtl"><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1"><title>{title}</title>
<style>
*{{box-sizing:border-box}}body{{margin:0;background:#eef3fb;color:#20324d;font-family:Arial,sans-serif;padding:24px}}
main{{max-width:900px;margin:auto;background:white;border-radius:24px;padding:28px;box-shadow:0 12px 40px #1b35551a}}
.stage{{height:260px;border-radius:18px;background:linear-gradient(135deg,#dfeafa,#f8fbff);display:grid;place-items:center;overflow:hidden}}
.orb{{width:92px;height:92px;border-radius:50%;background:#4b79b7;box-shadow:0 0 0 20px #4b79b71c;animation:pulse 2s infinite alternate}}
@keyframes pulse{{to{{transform:scale(1.55);background:#75a3db}}}}
.caption{{font-size:24px;font-weight:bold;text-align:center;margin:22px}}.bar{{height:9px;background:#e1e8f2;border-radius:9px;overflow:hidden}}
.fill{{height:100%;width:0;background:#4777b8;transition:width .2s}}button{{border:0;border-radius:12px;padding:12px 18px;background:#315f9b;color:white;font-size:16px;margin:5px}}
.notice{{color:#64748b;font-size:13px;margin-top:22px;line-height:1.7}}
</style><main><h1>{title}</h1><div class="stage"><div class="orb"></div></div>
<div id="caption" class="caption">اضغط تشغيل لبدء الشرح المرئي</div><div class="bar"><div id="fill" class="fill"></div></div>
<button onclick="play()">تشغيل</button><button onclick="pause()">إيقاف مؤقت</button><button onclick="reset()">إعادة</button>
<p class="notice">مدة الخطة: {duration} ثانية. مشهد حركي تعليمي مولّد آلياً من مواصفات المسار؛ يلزم استبدال القالب بمحتوى تخصصي قبل النشر.</p></main>
<script>
const steps={step_json};let current=0,timer=null;
function show(){{document.getElementById('caption').textContent=steps[current]||steps[steps.length-1];document.getElementById('fill').style.width=((current+1)/steps.length*100)+'%';}}
function play(){{if(timer)return;show();timer=setInterval(()=>{{current++;if(current>=steps.length){{pause();current=steps.length-1;}}show();}},Math.max(1200,{duration}*1000/steps.length));}}
function pause(){{if(timer){{clearInterval(timer);timer=null;}}}}
function reset(){{pause();current=0;show();}}
</script></html>'''
    return page.encode("utf-8")


def render_simulation(track: dict[str, Any], spec: dict[str, Any], index: int) -> bytes:
    title = html.escape(f'{track.get("titleAr", "")} — {spec.get("type", "simulation")}')
    purpose = html.escape(str(spec.get("purposeAr") or track.get("subjectAreaAr") or "استكشاف تعليمي"))
    controls = spec.get("controls") or ["start", "pause", "reset"]
    control_labels = html.escape("، ".join(str(x) for x in controls))
    page = f'''<!doctype html><html lang="ar" dir="rtl"><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1"><title>{title}</title>
<style>
*{{box-sizing:border-box}}body{{margin:0;padding:22px;background:#eef3fb;color:#20324d;font-family:Arial,sans-serif}}
main{{max-width:900px;margin:auto;background:#fff;border-radius:22px;padding:26px;box-shadow:0 12px 40px #1b35551a}}
.panel{{padding:20px;border-radius:16px;background:#f3f7fc;margin:18px 0}}input{{width:100%;accent-color:#315f9b}}
button{{border:0;border-radius:12px;padding:12px 18px;background:#315f9b;color:white;font-size:16px;margin:6px}}
output{{font-size:30px;font-weight:bold;color:#315f9b}}.note{{color:#64748b;font-size:13px;line-height:1.7}}
</style><main><h1>{title}</h1><p>{purpose}</p>
<section class="panel"><label for="level">غيّر قيمة المتغير التعليمي</label>
<input id="level" type="range" min="0" max="100" value="50" oninput="update()">
<p>القيمة الحالية: <output id="value">50</output></p><p id="feedback">حرّك المؤشر لملاحظة التغيير.</p></section>
<button onclick="update()">تطبيق القيمة</button><button onclick="resetLab()">إعادة الضبط</button>
<p class="note">عناصر التحكم في المواصفة: {control_labels}</p>
<p class="note">محاكاة تعليمية مبسطة مولّدة آلياً؛ لا تستخدم نتائجها لاتخاذ قرارات طبية أو هندسية أو تشغيلية.</p></main>
<script>
function update(){{const v=Number(document.getElementById('level').value);document.getElementById('value').textContent=v;
document.getElementById('feedback').textContent=v<35?'قيمة منخفضة: راقب أثر تقليل المتغير.':v>70?'قيمة مرتفعة: راقب أثر زيادة المتغير.':'قيمة متوسطة: قارن النتيجة بالحالتين.';}}
function resetLab(){{document.getElementById('level').value=50;update();}}update();
</script></html>'''
    return page.encode("utf-8")


def track_entries(track: dict[str, Any]) -> Iterator[tuple[str, bytes, str]]:
    family_id = safe_name(str(track["familyId"]))
    track_id = safe_name(str(track["id"]))
    root = f"{family_id}/{track_id}/"
    for index, spec in enumerate(track.get("drawingSpecs", [])):
        name = safe_name(str(spec.get("id") or f"drawing-{index + 1}"))
        yield root + f"drawings/{name}.svg", render_svg(track, spec, index), "drawings"
    for index, spec in enumerate(track.get("threeDSpecs", [])):
        name = safe_name(str(spec.get("id") or f'{spec.get("type", "model")}-{index + 1}'))
        yield root + f"models-3d/{name}.glb", render_glb(track, spec, index), "models3d"
    for index, spec in enumerate(track.get("animationSpecs", [])):
        name = safe_name(str(spec.get("id") or f'{spec.get("type", "animation")}-{index + 1}'))
        yield root + f"animations/{name}.html", render_animation(track, spec, index), "animations"
    for index, spec in enumerate(track.get("simulationSpecs", [])):
        name = safe_name(str(spec.get("id") or f'{spec.get("type", "simulation")}-{index + 1}'))
        yield root + f"simulations/{name}.html", render_simulation(track, spec, index), "simulations"


def iter_tracks(data_dir: Path, family_filter: str | None = None) -> Iterator[dict[str, Any]]:
    catalog = load_json(data_dir / "catalog.json")
    families = catalog.get("families", [])
    if family_filter:
        families = [x for x in families if x.get("id") == family_filter]
        if not families:
            raise ValueError(f"Unknown family: {family_filter}")
    for family in families:
        family_path = data_dir / str(family["file"])
        payload = load_json(family_path)
        domains = payload.get("domains", [])
        if len(domains) != int(family.get("recordCount", -1)):
            raise ValueError(f'{family["id"]}: incorrect record count')
        for track in domains:
            if track.get("familyId") != family["id"]:
                raise ValueError(f'{track.get("id")}: family mismatch')
            for key, count in (("drawingSpecs", 8), ("threeDSpecs", 3),
                               ("animationSpecs", 3), ("simulationSpecs", 3)):
                if len(track.get(key, [])) != count:
                    raise ValueError(f'{track.get("id")}: {key} expected {count}')
            yield track


def generate_archive(data_dir: Path, output: Path, family: str | None = None,
                     limit: int | None = None) -> dict[str, Any]:
    output.parent.mkdir(parents=True, exist_ok=True)
    if output.exists():
        output.unlink()
    counts: Counter[str] = Counter()
    tracks = 0
    seen_names: set[str] | None = set() if limit is not None else None
    with zipfile.ZipFile(output, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=6,
                         allowZip64=True) as archive:
        for track in iter_tracks(data_dir, family):
            if limit is not None and tracks >= limit:
                break
            for path, payload, kind in track_entries(track):
                if seen_names is not None:
                    if path in seen_names:
                        raise ValueError(f"duplicate output path: {path}")
                    seen_names.add(path)
                info = zipfile.ZipInfo(path, date_time=ZIP_TIME)
                info.compress_type = zipfile.ZIP_DEFLATED
                info.external_attr = 0o100644 << 16
                archive.writestr(info, payload, compress_type=zipfile.ZIP_DEFLATED, compresslevel=6)
                counts[kind] += 1
            tracks += 1
            if tracks % 500 == 0:
                print(f"Generated {tracks} tracks; {sum(counts.values())} media files", flush=True)
        manifest = {
            "schemaVersion": "1.0",
            "generator": "Scrip 2026 offline education media archive generator",
            "generationMode": "deterministic-template",
            "scope": "selected-family-or-track-slice" if family or limit else "full-catalog",
            "tracks": tracks,
            "mediaFiles": dict(sorted(counts.items())),
            "totalMediaFiles": sum(counts.values()),
            "filesPerTrack": EXPECTED_PER_TRACK,
            "reviewNotice": (
                "Generated files are deterministic illustrative templates, not AI-rendered or expert-validated media. "
                "GLB outputs use generic primitive geometry. Domain-specific scientific and operational content requires "
                "qualified subject-matter review before use."
            ),
        }
        archive.writestr("manifest.json", json.dumps(manifest, ensure_ascii=False, indent=2).encode("utf-8"))
    return {
        "status": "ok",
        "tracks": tracks,
        "mediaFiles": dict(sorted(counts.items())),
        "totalMediaFiles": sum(counts.values()),
        "archive": str(output),
        "bytes": output.stat().st_size,
        "sha256": sha256_file(output),
    }


def sha256_file(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def verify_archive(path: Path, expected_tracks: int | None = None) -> dict[str, Any]:
    with zipfile.ZipFile(path) as archive:
        bad = archive.testzip()
        if bad:
            raise ValueError(f"Corrupt archive member: {bad}")
        names = archive.namelist()
        if not names or names[-1] != "manifest.json":
            raise ValueError("manifest.json is missing")
        manifest = json.loads(archive.read("manifest.json").decode("utf-8"))
        if expected_tracks is not None and manifest.get("tracks") != expected_tracks:
            raise ValueError(f"expected {expected_tracks} tracks, got {manifest.get('tracks')}")
        if manifest.get("totalMediaFiles") != len(names) - 1:
            raise ValueError("manifest media file count does not match archive entries")
        return {
            "status": "verified",
            "tracks": manifest["tracks"],
            "mediaFiles": manifest["mediaFiles"],
            "totalMediaFiles": manifest["totalMediaFiles"],
            "zipEntries": len(names),
            "bytes": path.stat().st_size,
        }


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--data-dir", type=Path, default=DATA_DIR)
    parser.add_argument("--output", type=Path, default=DEFAULT_OUTPUT)
    parser.add_argument("--family", help="Generate one family only, e.g. 01-medicine")
    parser.add_argument("--limit", type=int, help="Generate at most N tracks (test runs)")
    parser.add_argument("--verify", action="store_true", help="Verify an existing ZIP archive")
    args = parser.parse_args()
    if args.limit is not None and args.limit < 1:
        parser.error("--limit must be positive")
    if args.verify:
        result = verify_archive(args.output)
    else:
        result = generate_archive(args.data_dir, args.output, args.family, args.limit)
    print(json.dumps(result, ensure_ascii=False, indent=2))
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except (OSError, ValueError, KeyError, TypeError, json.JSONDecodeError, zipfile.BadZipFile) as error:
        print(json.dumps({"status": "failed", "error": str(error)}, ensure_ascii=False), file=sys.stderr)
        raise SystemExit(1)
