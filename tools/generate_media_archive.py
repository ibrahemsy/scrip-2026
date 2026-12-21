#!/usr/bin/env python3
"""Generate an expanded offline education-media ZIP with searchable indexes and integrity data.

Creates deterministic SVG, GLB, animation and simulation files, per-track metadata,
a catalog viewer and SHA-256 inventory. No external AI service is called.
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


def track_asset_paths(track: dict[str, Any]) -> dict[str, list[str]]:
    root = f"{safe_name(str(track['familyId']))}/{safe_name(str(track['id']))}/"
    paths = {"drawings": [], "models3d": [], "animations": [], "simulations": []}
    for i, spec in enumerate(track.get("drawingSpecs", [])):
        name = safe_name(str(spec.get("id") or f"drawing-{i+1}"))
        paths["drawings"].append(root + f"drawings/{name}.svg")
    for i, spec in enumerate(track.get("threeDSpecs", [])):
        name = safe_name(str(spec.get("id") or f'{spec.get("type","model")}-{i+1}'))
        paths["models3d"].append(root + f"models-3d/{name}.glb")
    for i, spec in enumerate(track.get("animationSpecs", [])):
        name = safe_name(str(spec.get("id") or f'{spec.get("type","animation")}-{i+1}'))
        paths["animations"].append(root + f"animations/{name}.html")
    for i, spec in enumerate(track.get("simulationSpecs", [])):
        name = safe_name(str(spec.get("id") or f'{spec.get("type","simulation")}-{i+1}'))
        paths["simulations"].append(root + f"simulations/{name}.html")
    return paths


def render_track_page(track: dict[str, Any], paths: dict[str, list[str]]) -> bytes:
    title = html.escape(str(track.get("titleAr") or track.get("id") or "المسار التعليمي"))
    subject = html.escape(str(track.get("subjectAreaAr") or ""))
    focus = html.escape(str(track.get("competencyFocusAr") or ""))
    sections = [("الرسومات التعليمية",paths["drawings"]),("النماذج ثلاثية الأبعاد",paths["models3d"]),
                ("مشاهد الأنيميشن",paths["animations"]),("المحاكاة التعليمية",paths["simulations"])]
    cards=[]
    for label, items in sections:
        links="".join('<li><a href="'+html.escape(p.split("/",2)[-1],quote=True)+'">'+
                      html.escape(p.rsplit("/",1)[-1])+'</a></li>' for p in items)
        cards.append('<section><h2>'+label+'</h2><ul>'+links+'</ul></section>')
    objectives="".join("<li>"+html.escape(str(x))+"</li>" for x in track.get("learningObjectivesAr",[]))
    page=f'''<!doctype html><html lang="ar" dir="rtl"><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1"><title>{title}</title>
<style>body{{margin:0;padding:24px;background:#edf3fb;color:#20324d;font-family:Arial,sans-serif}}
main{{max-width:1000px;margin:auto;background:white;border-radius:22px;padding:28px}}
.grid{{display:grid;grid-template-columns:repeat(auto-fit,minmax(220px,1fr));gap:14px}}
section{{background:#f5f8fc;padding:16px;border-radius:14px}}a{{color:#315f9b;text-decoration:none}}</style>
<main><h1>{title}</h1><p>{subject} • {focus}</p><h2>الأهداف التعليمية</h2><ul>{objectives}</ul>
<div class="grid">{''.join(cards)}</div><p>الوسائط قوالب توضيحية تحتاج مراجعة تخصصية قبل الاعتماد.</p></main></html>'''
    return page.encode("utf-8")


def render_catalog_page(records: list[dict[str, Any]]) -> bytes:
    data=json.dumps(records,ensure_ascii=False,separators=(",",":")).replace("</","<\\/")
    data=data.replace("<","\\u003c")
    page=f'''<!doctype html><html lang="ar" dir="rtl"><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1"><title>مكتبة وسائط Scrip 2026</title>
<style>*{{box-sizing:border-box}}body{{margin:0;background:#edf3fb;color:#1e3049;font-family:Arial,sans-serif;padding:22px}}
main{{max-width:1200px;margin:auto}}header{{background:#243e63;color:white;padding:28px;border-radius:22px}}
input{{width:100%;padding:15px;border:1px solid #bdcce0;border-radius:12px;font-size:16px;margin:18px 0}}
.meta{{display:flex;gap:12px;flex-wrap:wrap}}.pill{{background:#e7eff9;color:#24466e;border-radius:99px;padding:8px 12px}}
#results{{display:grid;grid-template-columns:repeat(auto-fit,minmax(260px,1fr));gap:12px}}
article{{background:white;border:1px solid #d7e1ef;border-radius:16px;padding:16px}}a{{color:#315f9b;text-decoration:none;font-weight:bold}}
small{{display:block;color:#63758e;margin-top:8px}}button{{padding:8px 14px;border:0;border-radius:9px;background:#315f9b;color:white;margin:4px}}</style>
<main><header><h1>مكتبة الوسائط التعليمية</h1><p>فهرس يعمل محلياً بعد فك ضغط الأرشيف.</p>
<div class="meta"><span class="pill">10,000 مسار</span><span class="pill">170,000 ملف وسائط</span><span class="pill">40 عائلة</span></div></header>
<input id="q" type="search" placeholder="ابحث بالعربية أو الإنجليزية أو المعرّف…" oninput="render()">
<p id="count"></p><div id="results"></div><div id="pages"></div></main>
<script>
const data={data};let page=0;const size=60;
function esc(v){{return String(v||'').replace(/[&<>"']/g,c=>({{'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}}[c]));}}
function render(){{const q=document.getElementById('q').value.trim().toLowerCase();
const all=data.filter(x=>!q||[x.id,x.titleAr,x.titleEn,x.familyTitleAr,x.subjectAreaAr,x.competencyFocusAr].join(' ').toLowerCase().includes(q));
const pages=Math.max(1,Math.ceil(all.length/size));page=Math.min(page,pages-1);
document.getElementById('count').textContent='نتائج البحث: '+all.length+' من '+data.length;
document.getElementById('results').innerHTML=all.slice(page*size,(page+1)*size).map(x=>
'<article><h3>'+esc(x.titleAr)+'</h3><small>'+esc(x.familyTitleAr)+' • '+esc(x.subjectAreaAr)+'</small><small>'+esc(x.id)+' • '+esc(x.competencyFocusAr)+'</small><p><a href="'+esc(x.indexPath)+'">فتح صفحة المسار والوسائط ←</a></p></article>').join('');
document.getElementById('pages').innerHTML='<button onclick="move(-1)" '+(page===0?'disabled':'')+'>السابق</button> صفحة '+(page+1)+' / '+pages+' <button onclick="move(1)" '+(page>=pages-1?'disabled':'')+'>التالي</button>';}}
function move(d){{page+=d;render();}}render();
</script></html>'''
    return page.encode("utf-8")


def render_archive_readme(summary: dict[str, Any]) -> bytes:
    text=f"""# مكتبة وسائط Scrip 2026

تم توليد الأرشيف بواسطة مولّد محلي يعمل بمكتبات Python القياسية.

## الإحصاءات

- المسارات التعليمية: {summary['tracks']:,}
- الرسومات SVG: {summary['mediaFiles'].get('drawings',0):,}
- النماذج ثلاثية الأبعاد GLB: {summary['mediaFiles'].get('models3d',0):,}
- مشاهد الأنيميشن HTML: {summary['mediaFiles'].get('animations',0):,}
- المحاكاة HTML: {summary['mediaFiles'].get('simulations',0):,}
- مجموع ملفات الوسائط: {summary['totalMediaFiles']:,}

## البدء

1. فك ضغط الأرشيف.
2. افتح index.html في المتصفح للبحث في المسارات.
3. افتح صفحة أي مسار للوصول إلى الرسومات والنماذج والأنيميشن والمحاكاة.
4. يحتوي catalog-index.json على فهرس المسارات.
5. يحتوي file-index.jsonl على مسار كل ملف وحجمه وبصمة SHA-256.

## الصيغ

- SVG: رسومات متجهية تعليمية قابلة للتكبير.
- GLB: ملفات glTF 2.0 تتضمن الرؤوس والـ normals والمواد والبيانات الوصفية.
- HTML: أنيميشن ومحاكاة محلية دون مكتبات CDN أو اتصال خارجي.
- JSON: بيانات المسار ومواصفاته ومراجعة السلامة.

## حدود الدقة

هذه قوالب تعليمية توضيحية، وليست وسائط علمية معتمدة. المجسمات أشكال هندسية تعليمية عامة وليست إعادة بناء تشريحية أو هندسية دقيقة. لا تستخدم المحاكاة لاتخاذ قرارات طبية أو هندسية أو تشغيلية. يلزم تدقيق المختصين قبل الاستخدام المهني.
"""
    return text.encode("utf-8")


def zip_write(archive: zipfile.ZipFile, path: str, payload: bytes) -> None:
    info=zipfile.ZipInfo(path,date_time=ZIP_TIME)
    info.compress_type=zipfile.ZIP_DEFLATED
    info.external_attr=0o100644 << 16
    archive.writestr(info,payload,compress_type=zipfile.ZIP_DEFLATED,compresslevel=1)


def json_file_record(path: str, payload: bytes, kind: str) -> str:
    return json.dumps({"path":path,"type":kind,"bytes":len(payload),
                       "sha256":hashlib.sha256(payload).hexdigest()},
                      ensure_ascii=False,separators=(",",":"))

def render_svg(track: dict[str, Any], spec: dict[str, Any], index: int) -> bytes:
    title = str(spec.get("titleAr") or track.get("titleAr") or "رسم تعليمي")
    subject = str(track.get("subjectAreaAr") or "")
    focus = str(track.get("competencyFocusAr") or "")
    objectives = [str(x) for x in (track.get("learningObjectivesAr") or [])]
    while len(objectives) < 3:
        objectives.append(title)
    kind = str(spec.get("type") or "labeled-diagram")
    theme = ["#2f659d", "#39847a", "#8a67ad", "#c17a39"][index % 4]

    if kind in {"process-flow", "step-sequence"}:
        body = f'<path d="M190 350 H1080" stroke="{theme}" stroke-width="5" stroke-dasharray="10 9" fill="none"/>'
        body += "".join(card(x, 245, 270, 210, f"{i+1:02d}", objectives[i])
                        for i, x in enumerate((170, 505, 840)))
    elif kind == "concept-map":
        body = (
            '<path d="M640 345 L330 205 M640 345 L950 205 M640 345 L330 535 M640 345 L950 535" '
            f'stroke="{theme}" stroke-width="5" fill="none"/>'
            + node(640,345,235,145,subject) + node(330,205,200,112,focus)
            + node(950,205,200,112,"المفاهيم") + node(330,535,200,112,"التطبيق")
            + node(950,535,200,112,"التقييم"))
    elif kind == "comparison-chart":
        body = (card(150,235,450,300,"المفهوم الأول",objectives[0])
                + card(680,235,450,300,"المفهوم الثاني",objectives[1])
                + f'<path d="M640 245 V540" stroke="{theme}" stroke-width="4" stroke-dasharray="9 9"/>')
    elif kind == "cross-section":
        body = ('<circle cx="640" cy="385" r="220" fill="#e8eff9" stroke="#456da9" stroke-width="8"/>'
                '<circle cx="640" cy="385" r="165" fill="#c9ddf4" stroke="#456da9" stroke-width="6"/>'
                '<circle cx="640" cy="385" r="108" fill="#a9c6e8" stroke="#456da9" stroke-width="6"/>'
                '<circle cx="640" cy="385" r="48" fill="#648bbe"/>'
                '<path d="M795 235 L1030 130 H1160" stroke="#304f7e" stroke-width="4" fill="none"/>'
                '<text x="1150" y="115" text-anchor="end" class="label">الطبقة الخارجية</text>'
                '<path d="M760 385 H1090" stroke="#304f7e" stroke-width="4"/>'
                '<text x="1150" y="375" text-anchor="end" class="label">الطبقة الداخلية</text>'
                + card(115,520,350,115,"ملاحظة","مقطع توضيحي عام يحتاج إلى تخصيص علمي"))
    elif kind == "worked-example":
        body = (card(165,220,950,160,"المعطيات",objectives[0])
                + card(165,405,950,110,"خطوة التحليل",objectives[1])
                + card(165,540,950,110,"النتيجة والتفسير",objectives[2]))
    elif kind == "infographic":
        body = (node(640,350,170,115,subject) + node(340,220,190,95,"المفهوم")
                + node(940,220,190,95,"الخصائص") + node(340,505,190,95,"التطبيق")
                + node(940,505,190,95,"التقييم")
                + '<path d="M500 270 L570 315 M780 315 L850 270 M500 465 L570 405 M780 405 L850 465" stroke="#8199b8" stroke-width="5" fill="none"/>')
    else:
        body = (node(640,330,210,125,subject)
                + card(110,220,370,150,"المفهوم",objectives[0])
                + card(800,220,370,150,"المكونات",objectives[1])
                + card(360,485,560,150,"الفهم والتطبيق",objectives[2])
                + '<path d="M480 295 L530 325 M800 295 L750 325 M640 455 V485" stroke="#8199b8" stroke-width="4" fill="none"/>')

    metadata = xml(json.dumps({
        "trackId":track.get("id"),"familyId":track.get("familyId"),
        "drawingType":kind,"subject":subject,"competency":focus,
        "reviewStatus":"illustrative-template-needs-expert-review"},ensure_ascii=False))
    svg = f'''<svg xmlns="http://www.w3.org/2000/svg" width="1280" height="720" viewBox="0 0 1280 720"
 role="img" aria-label="{xml(title)}"><metadata>{metadata}</metadata>
<defs><linearGradient id="bg" x1="0" y1="0" x2="1" y2="1"><stop stop-color="#f7faff"/><stop offset="1" stop-color="#e9f0fa"/></linearGradient></defs>
<style>
text{{font-family:Arial,'Noto Sans Arabic',sans-serif;fill:#21324d}}
.title{{font-size:34px;font-weight:700}}.subtitle{{font-size:20px;fill:#5b6e8a}}
.label{{font-size:23px;font-weight:700}}.small{{font-size:17px;fill:#536781}}
.node{{fill:#fff;stroke:{theme};stroke-width:4}}
</style>
<rect width="1280" height="720" rx="28" fill="url(#bg)"/>
<text x="640" y="65" text-anchor="middle" class="title" direction="rtl">{xml(title)}</text>
<text x="640" y="105" text-anchor="middle" class="subtitle" direction="rtl">{xml(subject)} — {xml(focus)}</text>
{body}
<rect x="34" y="665" width="1212" height="2" fill="#cbd6e6"/>
<text x="640" y="698" text-anchor="middle" class="small" direction="rtl">رسم توضيحي مولّد آلياً • {xml(spec.get("briefAr") or title)} • يحتاج مراجعة علمية قبل النشر</text>
</svg>'''
    return svg.encode("utf-8")

def render_glb(track: dict[str, Any], spec: dict[str, Any], index: int) -> bytes:
    """Build compact glTF 2.0 meshes with shared vertices and smooth normals."""
    positions: list[tuple[float,float,float]]=[]
    normals: list[tuple[float,float,float]]=[]
    indices: list[int]=[]

    def add_part(local_positions,local_normals,local_indices):
        base=len(positions)
        positions.extend(local_positions)
        normals.extend(local_normals)
        indices.extend(base+i for i in local_indices)

    def sphere(cx,cy,cz,rx,ry,rz,latitudes=12,longitudes=20):
        local_positions=[]
        local_normals=[]
        local_indices=[]
        for lat in range(latitudes+1):
            phi=-math.pi/2+math.pi*lat/latitudes
            for lon in range(longitudes+1):
                theta=2*math.pi*lon/longitudes
                cp=math.cos(phi)
                local_positions.append((cx+rx*cp*math.cos(theta),
                                        cy+ry*math.sin(phi),
                                        cz+rz*cp*math.sin(theta)))
                n=(cp*math.cos(theta)/rx,math.sin(phi)/ry,cp*math.sin(theta)/rz)
                length=math.sqrt(sum(v*v for v in n)) or 1.0
                local_normals.append(tuple(v/length for v in n))
        stride=longitudes+1
        for lat in range(latitudes):
            for lon in range(longitudes):
                a=lat*stride+lon
                b=a+1
                d=(lat+1)*stride+lon
                c=d+1
                if lat>0:
                    local_indices.extend((a,b,d))
                if lat<latitudes-1:
                    local_indices.extend((b,c,d))
        add_part(local_positions,local_normals,local_indices)

    def cylinder(cx,cy,cz,radius,height,sides=28):
        local_positions=[]
        local_normals=[]
        local_indices=[]
        y0,y1=cy-height/2,cy+height/2
        for y in (y0,y1):
            for side in range(sides+1):
                angle=2*math.pi*side/sides
                co,si=math.cos(angle),math.sin(angle)
                local_positions.append((cx+radius*co,y,cz+radius*si))
                local_normals.append((co,0.0,si))
        for side in range(sides):
            a,b=side,side+1
            d=(sides+1)+side
            c=d+1
            local_indices.extend((a,b,d,b,c,d))
        # Flat top and bottom cap vertices keep their own normals.
        base=len(local_positions)
        local_positions.append((cx,y1,cz));local_normals.append((0.0,1.0,0.0))
        top_center=base
        for side in range(sides):
            angle=2*math.pi*side/sides
            local_positions.append((cx+radius*math.cos(angle),y1,cz+radius*math.sin(angle)))
            local_normals.append((0.0,1.0,0.0))
        for side in range(sides):
            local_indices.extend((top_center,top_center+1+side,top_center+1+(side+1)%sides))
        base=len(local_positions)
        local_positions.append((cx,y0,cz));local_normals.append((0.0,-1.0,0.0))
        bottom_center=base
        for side in range(sides):
            angle=2*math.pi*side/sides
            local_positions.append((cx+radius*math.cos(angle),y0,cz+radius*math.sin(angle)))
            local_normals.append((0.0,-1.0,0.0))
        for side in range(sides):
            local_indices.extend((bottom_center,bottom_center+1+(side+1)%sides,bottom_center+1+side))
        add_part(local_positions,local_normals,local_indices)

    def torus(cx,cy,cz,major,minor,rings=28,tubes=10):
        local_positions=[]
        local_normals=[]
        local_indices=[]
        for ring in range(rings+1):
            u=2*math.pi*ring/rings
            for tube in range(tubes+1):
                v=2*math.pi*tube/tubes
                radial=major+minor*math.cos(v)
                local_positions.append((cx+radial*math.cos(u),
                                        cy+minor*math.sin(v),
                                        cz+radial*math.sin(u)))
                local_normals.append((math.cos(u)*math.cos(v),math.sin(v),math.sin(u)*math.cos(v)))
        stride=tubes+1
        for ring in range(rings):
            for tube in range(tubes):
                a=ring*stride+tube
                b=a+stride
                c=b+1
                d=a+1
                local_indices.extend((a,b,d,b,c,d))
        add_part(local_positions,local_normals,local_indices)

    model_type=str(spec.get("type") or "interactive-model")
    if model_type=="exploded-view":
        cylinder(0,-0.48,0,0.54,0.20)
        cylinder(0,0.00,0,0.42,0.20)
        cylinder(0,0.48,0,0.29,0.20)
        sphere(0,0.79,0,0.13,0.13,0.13,8,12)
        shape_label="Exploded layered assembly"
    elif model_type=="cross-section-model":
        torus(0,0.32,0,0.52,0.10)
        torus(0,0.00,0,0.38,0.09)
        torus(0,-0.32,0,0.24,0.08)
        cylinder(0,0,0,0.12,0.90,20)
        shape_label="Layered cross-section rings"
    else:
        sphere(0,0,0,0.52,0.72,0.42)
        torus(0,0,0,0.67,0.025,36,6)
        shape_label="Interactive ellipsoid with orbit ring"

    if not positions or not indices:
        raise ValueError("GLB generator produced empty geometry")
    if len(positions)>65535:
        raise ValueError("GLB mesh exceeded the 16-bit index limit")
    vertex_bytes=b"".join(struct.pack("<3f",*v) for v in positions)
    normal_bytes=b"".join(struct.pack("<3f",*v) for v in normals)
    index_bytes=b"".join(struct.pack("<H",i) for i in indices)
    normal_offset=len(vertex_bytes)
    index_offset=normal_offset+len(normal_bytes)
    binary=vertex_bytes+normal_bytes+index_bytes
    binary+=b"\0"*((4-len(binary)%4)%4)
    mins=[min(v[axis] for v in positions) for axis in range(3)]
    maxs=[max(v[axis] for v in positions) for axis in range(3)]
    gltf={
        "asset":{"version":"2.0","generator":"Scrip 2026 offline media generator v2",
                 "extras":{"trackId":track.get("id"),"familyId":track.get("familyId"),
                           "mediaType":model_type,"shape":shape_label,"purposeAr":spec.get("purposeAr"),
                           "reviewStatus":"illustrative-template-needs-expert-review"}},
        "scene":0,"scenes":[{"nodes":[0]}],
        "nodes":[{"mesh":0,"name":str(track.get("titleEn") or track.get("titleAr") or "Learning track"),
                  "extras":{"interactions":spec.get("interactions",[]),
                            "annotationRequired":bool(spec.get("annotationRequired",True))}}],
        "meshes":[{"name":shape_label,"primitives":[{"attributes":{"POSITION":0,"NORMAL":1},
                  "indices":2,"material":0,"mode":4}]}],
        "materials":[{"name":"Illustrative educational blue",
                      "pbrMetallicRoughness":{"baseColorFactor":[0.26,0.48,0.78,1.0],
                                              "metallicFactor":0.05,"roughnessFactor":0.72}}],
        "buffers":[{"byteLength":len(vertex_bytes)+len(normal_bytes)+len(index_bytes)}],
        "bufferViews":[
            {"buffer":0,"byteOffset":0,"byteLength":len(vertex_bytes),"target":34962},
            {"buffer":0,"byteOffset":normal_offset,"byteLength":len(normal_bytes),"target":34962},
            {"buffer":0,"byteOffset":index_offset,"byteLength":len(index_bytes),"target":34963}],
        "accessors":[
            {"bufferView":0,"componentType":5126,"count":len(positions),"type":"VEC3","min":mins,"max":maxs},
            {"bufferView":1,"componentType":5126,"count":len(normals),"type":"VEC3"},
            {"bufferView":2,"componentType":5123,"count":len(indices),"type":"SCALAR","min":[0],"max":[max(indices)]}],
        "extras":{"trackId":track.get("id"),"specificationType":model_type,"geometryQuality":"compact-shared-vertices"}
    }
    json_chunk=json.dumps(gltf,ensure_ascii=False,separators=(",",":")).encode("utf-8")
    json_chunk+=b" "*((4-len(json_chunk)%4)%4)
    total=12+8+len(json_chunk)+8+len(binary)
    return (struct.pack("<III",0x46546C67,2,total)
            +struct.pack("<II",len(json_chunk),0x4E4F534A)+json_chunk
            +struct.pack("<II",len(binary),0x004E4942)+binary)

def render_animation(track: dict[str, Any], spec: dict[str, Any], index: int) -> bytes:
    raw_steps = spec.get("sequence") or ["context","main-concept","key-labels","recap"]
    translations = {
        "context":"السياق والتمهيد","main-concept":"الفكرة الرئيسية","key-labels":"العناصر الأساسية",
        "recap":"المراجعة والخلاصة","prerequisites":"المتطلبات السابقة","step-1":"الخطوة الأولى",
        "step-2":"الخطوة الثانية","step-3":"الخطوة الثالثة","result":"النتيجة",
        "baseline":"الحالة المرجعية","change":"تغيير المتغير","observable-effect":"الأثر الملحوظ",
        "comparison":"المقارنة","takeaway":"الاستنتاج"}
    steps = [translations.get(str(x),str(x).replace("-"," ")) for x in raw_steps]
    objectives = [str(x) for x in (track.get("learningObjectivesAr") or [])[:3]]
    while len(objectives)<3:
        objectives.append(str(track.get("subjectAreaAr") or track.get("titleAr") or ""))
    duration = max(5,min(180,int(spec.get("durationSeconds",20))))
    title = html.escape(f'{track.get("titleAr","")} — {spec.get("type","animation")}')
    subject = html.escape(str(track.get("subjectAreaAr") or ""))
    step_json = json.dumps(steps,ensure_ascii=False).replace("<","\\u003c").replace("</","<\\/")
    objective_json = json.dumps(objectives,ensure_ascii=False).replace("<","\\u003c").replace("</","<\\/")
    voice_note = "يوصى بإضافة تعليق صوتي يشرح كل مرحلة." if spec.get("voiceoverSuggested") else "يمكن إضافة تعليق صوتي عند الحاجة."
    page = f'''<!doctype html><html lang="ar" dir="rtl"><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1"><title>{title}</title>
<style>
*{{box-sizing:border-box}}body{{margin:0;background:#edf3fb;color:#20324d;font-family:Arial,sans-serif;padding:22px}}
main{{max-width:1040px;margin:auto;background:white;border-radius:24px;padding:26px;box-shadow:0 12px 40px #1b35551a}}
.stage{{margin-top:18px;border-radius:18px;background:#eaf1fb;padding:10px}}canvas{{width:100%;height:300px;display:block}}
.caption{{font-size:23px;font-weight:bold;text-align:center;margin:15px}}.bar{{height:9px;background:#e1e8f2;border-radius:9px;overflow:hidden}}
.fill{{height:100%;width:0;background:#4777b8;transition:width .2s}}button{{border:0;border-radius:11px;padding:11px 17px;background:#315f9b;color:white;font-size:15px;margin:4px;cursor:pointer}}
button.secondary{{background:#e6edf7;color:#24466e}}.objective{{background:#f5f8fc;border-radius:12px;padding:12px;margin:7px 0;font-size:14px}}
.notice{{color:#64748b;font-size:13px;margin-top:18px;line-height:1.8}}
</style><main><h1>{title}</h1><p>{subject} • مشهد توضيحي مدته {duration} ثانية</p>
<div class="stage"><canvas id="scene" width="960" height="300" aria-label="مشهد أنيميشن تعليمي"></canvas></div>
<div id="caption" class="caption">ابدأ التشغيل لمشاهدة تسلسل الشرح</div><div class="bar"><div id="fill" class="fill"></div></div>
<div id="objectives"></div><div>
<button onclick="play()">تشغيل</button><button class="secondary" onclick="pause()">إيقاف مؤقت</button>
<button class="secondary" onclick="previous()">السابق</button><button class="secondary" onclick="next()">التالي</button>
<button class="secondary" onclick="reset()">إعادة من البداية</button></div>
<p class="notice">{voice_note} هذا قالب حركي تعليمي أولي ويحتاج مشاهد تخصصية ومراجعة قبل النشر.</p></main>
<script>
const steps={step_json};const objectives={objective_json};let current=0,timer=null;
const canvas=document.getElementById('scene'),ctx=canvas.getContext('2d');
function draw(){{
 const w=canvas.width,h=canvas.height;ctx.clearRect(0,0,w,h);ctx.fillStyle='#eaf1fb';ctx.fillRect(0,0,w,h);
 ctx.strokeStyle='#bfd0e5';ctx.lineWidth=2;ctx.beginPath();ctx.moveTo(70,230);ctx.lineTo(890,230);ctx.stroke();
 const p=(current+1)/steps.length,x=90+(w-180)*p;
 ctx.fillStyle='#315f9b';ctx.beginPath();ctx.arc(x,145,40+8*Math.sin(Date.now()/300),0,Math.PI*2);ctx.fill();
 ctx.fillStyle='#7fa5d2';ctx.beginPath();ctx.arc(x-55,145,18,0,Math.PI*2);ctx.fill();
 ctx.fillStyle='#20324d';ctx.font='bold 24px Arial';ctx.textAlign='center';ctx.direction='rtl';ctx.fillText(steps[current]||'',w/2,55);
 ctx.fillStyle='#526987';ctx.font='18px Arial';ctx.fillText('المرحلة '+(current+1)+' من '+steps.length,w/2,278);
 document.getElementById('caption').textContent=steps[current]||'';
 document.getElementById('fill').style.width=(p*100)+'%';
}}
function renderObjectives(){{document.getElementById('objectives').innerHTML=objectives.map((x,i)=>'<div class="objective">الهدف '+(i+1)+': '+x+'</div>').join('');}}
function pause(){{if(timer){{clearInterval(timer);timer=null;}}}}
function next(){{pause();current=Math.min(steps.length-1,current+1);draw();}}
function previous(){{pause();current=Math.max(0,current-1);draw();}}
function play(){{if(timer)return;draw();timer=setInterval(()=>{{if(current>=steps.length-1){{pause();return;}}current++;draw();}},Math.max(900,{duration}*1000/steps.length));}}
function reset(){{pause();current=0;draw();}}
renderObjectives();draw();
</script></html>'''
    return page.encode("utf-8")

def render_simulation(track: dict[str, Any], spec: dict[str, Any], index: int) -> bytes:
    sim_type = str(spec.get("type") or "guided-exploration")
    title = html.escape(f'{track.get("titleAr","")} — {sim_type}')
    purpose = html.escape(str(spec.get("purposeAr") or track.get("subjectAreaAr") or "استكشاف تعليمي"))
    controls = spec.get("controls") or ["start","pause","reset"]
    control_labels = html.escape("، ".join(str(x) for x in controls))
    mode_title = {"guided-exploration":"استكشاف موجّه","parameter-lab":"مختبر المتغيرات",
                  "scenario-decision":"سيناريو اتخاذ القرار"}.get(sim_type,"مختبر تعليمي")
    if sim_type == "scenario-decision":
        panel = """<section class="panel"><h2>اختر طريقة التعامل مع المسألة التعليمية</h2>
<div class="choices"><button onclick="choose(0)">تحليل المعطيات أولاً</button>
<button onclick="choose(1)">مقارنة البدائل</button><button onclick="choose(2)">التحقق من القيود والسلامة</button></div>
<p id="feedback" aria-live="polite">اختر مساراً لعرض إرشاد تعليمي عام.</p></section>"""
        logic = """function choose(i){const m=['حدد المعطيات وما هو معلوم وما يحتاج إلى تحقق.','قارن البدائل وفق معايير واضحة وسجل أسباب الترجيح.','راجع القيود ومصادر المعلومات والسلامة قبل اعتماد الاستنتاج.'];document.getElementById('feedback').textContent=m[i];}"""
    elif sim_type == "parameter-lab":
        panel = """<section class="panel"><h2>غيّر المتغيرات وقارن النتيجة</h2>
<label>المتغير الأول <output id="aValue">50</output></label><input id="a" type="range" min="0" max="100" value="50" oninput="update()">
<label>المتغير الثاني <output id="bValue">50</output></label><input id="b" type="range" min="0" max="100" value="50" oninput="update()">
<p>المؤشر التوضيحي النسبي: <output id="result">50</output></p><canvas id="chart" width="720" height="190"></canvas>
<p id="feedback" aria-live="polite">هذا المؤشر افتراضي لشرح فكرة تغيير المتغيرات، وليس معادلة تخصصية.</p></section>"""
        logic = """function update(){const a=Number(document.getElementById('a').value),b=Number(document.getElementById('b').value),v=Math.round(a*.6+b*.4);document.getElementById('aValue').textContent=a;document.getElementById('bValue').textContent=b;document.getElementById('result').textContent=v;document.getElementById('feedback').textContent='قارن المؤشر عند تغيير كل مدخل على حدة.';const c=document.getElementById('chart'),x=c.getContext('2d');x.clearRect(0,0,c.width,c.height);[a,b,v].forEach((n,i)=>{const px=70+i*220,h=n*1.25;x.fillStyle=['#4777b8','#39847a','#8a67ad'][i];x.fillRect(px,160-h,90,h);x.fillStyle='#20324d';x.textAlign='center';x.font='17px Arial';x.fillText(['الأول','الثاني','المؤشر'][i],px+45,183);x.fillText(String(n),px+45,150-h);});}update();"""
    else:
        panel = """<section class="panel"><h2>نقاط الاستكشاف</h2>
<div class="hotspots"><button onclick="reveal(0)">النقطة الأولى</button><button onclick="reveal(1)">النقطة الثانية</button><button onclick="reveal(2)">النقطة الثالثة</button></div>
<p id="feedback" aria-live="polite">اختر نقطة لاستعراض الفكرة المرتبطة بها.</p>
<div class="checklist"><label><input type="checkbox"> راجعت المفهوم</label><label><input type="checkbox"> قارنت التفسيرات</label><label><input type="checkbox"> سجلت الاستنتاج</label></div></section>"""
        logic = """const notes=['حدد المصطلحات والعناصر الرئيسة في المسار.','اربط العناصر ببعضها وحدد العلاقة بينها من خلال المصدر التعليمي.','لخص النتيجة وحدد ما يحتاج إلى مرجع أو مراجعة خبير.'];function reveal(i){document.getElementById('feedback').textContent=notes[i];}"""
    page = f'''<!doctype html><html lang="ar" dir="rtl"><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1"><title>{title}</title>
<style>
*{{box-sizing:border-box}}body{{margin:0;padding:22px;background:#edf3fb;color:#20324d;font-family:Arial,sans-serif}}
main{{max-width:980px;margin:auto;background:#fff;border-radius:22px;padding:26px;box-shadow:0 12px 40px #1b35551a}}
.panel{{padding:20px;border-radius:16px;background:#f3f7fc;margin:18px 0}}input[type=range]{{width:100%;accent-color:#315f9b;margin:12px 0 22px}}
input[type=checkbox]{{accent-color:#315f9b;margin-left:7px}}button{{border:0;border-radius:12px;padding:12px 18px;background:#315f9b;color:white;font-size:15px;margin:5px;cursor:pointer}}
output{{font-size:25px;font-weight:bold;color:#315f9b}}.note{{color:#64748b;font-size:13px;line-height:1.8}}canvas{{width:100%;max-height:210px;background:#fff;border-radius:12px}}
.checklist{{display:flex;gap:18px;flex-wrap:wrap;margin-top:15px}}
</style><main><h1>{title}</h1><p>{purpose}</p><p>{mode_title}</p>{panel}
<p class="note">عناصر التحكم: {control_labels}</p>
<p class="note">نمط التغذية الراجعة: {html.escape(str(spec.get("feedback") or "formative"))}. محاكاة مبسطة توضيحية، وليست أداة لاتخاذ قرار حقيقي.</p></main>
<script>{logic}</script></html>'''
    return page.encode("utf-8")

def track_entries(track: dict[str, Any]) -> Iterator[tuple[str, bytes, str]]:
    family_id=safe_name(str(track["familyId"]))
    track_id=safe_name(str(track["id"]))
    root=f"{family_id}/{track_id}/"
    paths=track_asset_paths(track)
    for i,spec in enumerate(track.get("drawingSpecs",[])):
        name=safe_name(str(spec.get("id") or f"drawing-{i+1}"))
        yield root+f"drawings/{name}.svg",render_svg(track,spec,i),"drawings"
    for i,spec in enumerate(track.get("threeDSpecs",[])):
        name=safe_name(str(spec.get("id") or f'{spec.get("type","model")}-{i+1}'))
        yield root+f"models-3d/{name}.glb",render_glb(track,spec,i),"models3d"
    for i,spec in enumerate(track.get("animationSpecs",[])):
        name=safe_name(str(spec.get("id") or f'{spec.get("type","animation")}-{i+1}'))
        yield root+f"animations/{name}.html",render_animation(track,spec,i),"animations"
    for i,spec in enumerate(track.get("simulationSpecs",[])):
        name=safe_name(str(spec.get("id") or f'{spec.get("type","simulation")}-{i+1}'))
        yield root+f"simulations/{name}.html",render_simulation(track,spec,i),"simulations"
    metadata={
        "schemaVersion":"1.0","id":track.get("id"),"recordType":track.get("recordType"),
        "familyId":track.get("familyId"),"familyTitleAr":track.get("familyTitleAr"),
        "familyTitleEn":track.get("familyTitleEn"),"titleAr":track.get("titleAr"),
        "titleEn":track.get("titleEn"),"subjectAreaAr":track.get("subjectAreaAr"),
        "subjectAreaEn":track.get("subjectAreaEn"),"competencyFocusAr":track.get("competencyFocusAr"),
        "competencyFocusEn":track.get("competencyFocusEn"),"learningContextAr":track.get("learningContextAr"),
        "learningContextEn":track.get("learningContextEn"),"targetLevels":track.get("targetLevels",[]),
        "learningObjectivesAr":track.get("learningObjectivesAr",[]),
        "learningObjectivesEn":track.get("learningObjectivesEn",[]),"media":paths,
        "assessmentBlueprint":track.get("assessmentBlueprint",{}),"safetyReview":track.get("safetyReview",{}),
        "generatedMediaReview":"illustrative-template-needs-expert-review"}
    yield root+"track.json",json.dumps(metadata,ensure_ascii=False,indent=2).encode("utf-8"),"trackMetadataJson"
    yield root+"index.html",render_track_page(track,paths),"trackIndexHtml"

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
    output.parent.mkdir(parents=True,exist_ok=True)
    if output.exists():
        output.unlink()
    counts: Counter[str]=Counter()
    support_counts: Counter[str]=Counter()
    tracks=0
    seen_names: set[str]=set()
    catalog_records: list[dict[str,Any]]=[]
    asset_index_lines: list[str]=[]

    with zipfile.ZipFile(output,"w",compression=zipfile.ZIP_DEFLATED,
                         compresslevel=1,allowZip64=True) as archive:
        for track in iter_tracks(data_dir,family):
            if limit is not None and tracks>=limit:
                break
            paths=track_asset_paths(track)
            root=f"{safe_name(str(track['familyId']))}/{safe_name(str(track['id']))}/"
            catalog_records.append({
                "id":track.get("id"),"familyId":track.get("familyId"),
                "familyTitleAr":track.get("familyTitleAr") or track.get("familyId"),
                "titleAr":track.get("titleAr"),"titleEn":track.get("titleEn"),
                "subjectAreaAr":track.get("subjectAreaAr"),
                "competencyFocusAr":track.get("competencyFocusAr"),
                "learningContextAr":track.get("learningContextAr"),
                "indexPath":root+"index.html",
                "mediaCounts":{k:len(v) for k,v in paths.items()}})
            for member_path,payload,kind in track_entries(track):
                if member_path in seen_names:
                    raise ValueError(f"duplicate output path: {member_path}")
                seen_names.add(member_path)
                zip_write(archive,member_path,payload)
                if kind in EXPECTED_PER_TRACK:
                    counts[kind]+=1
                else:
                    support_counts[kind]+=1
                asset_index_lines.append(json_file_record(member_path,payload,kind))
            tracks+=1
            if tracks%500==0:
                print(f"Generated {tracks} tracks; {sum(counts.values())} media files; {sum(support_counts.values())} track support files",flush=True)

        root_members=[
            ("catalog-index.json",json.dumps({"schemaVersion":"1.0","tracks":catalog_records},
             ensure_ascii=False,separators=(",",":")).encode("utf-8"),"catalogIndexJson"),
            ("index.html",render_catalog_page(catalog_records),"catalogViewerHtml"),
            ("README_AR.md",render_archive_readme({"tracks":tracks,"mediaFiles":dict(counts),
             "totalMediaFiles":sum(counts.values())}),"readmeArabic")]
        for member_path,payload,kind in root_members:
            if member_path in seen_names:
                raise ValueError(f"duplicate output path: {member_path}")
            seen_names.add(member_path)
            zip_write(archive,member_path,payload)
            support_counts[kind]+=1
            asset_index_lines.append(json_file_record(member_path,payload,kind))

        asset_index_payload=("\n".join(asset_index_lines)+"\n").encode("utf-8")
        zip_write(archive,"file-index.jsonl",asset_index_payload)
        support_counts["fileIndexJsonl"]=1

        total_media=sum(counts.values())
        total_support=sum(support_counts.values())
        total_entries=total_media+total_support+1
        manifest={
            "schemaVersion":"2.0",
            "generator":"Scrip 2026 offline education media generator",
            "generationMode":"deterministic-template-v2",
            "scope":"selected-family-or-track-slice" if family or limit else "full-catalog",
            "tracks":tracks,
            "mediaFiles":dict(sorted(counts.items())),
            "totalMediaFiles":total_media,
            "supportFiles":dict(sorted(support_counts.items())),
            "totalSupportFiles":total_support,
            "totalArchiveEntries":total_entries,
            "filesPerTrack":EXPECTED_PER_TRACK,
            "assetIndex":{"path":"file-index.jsonl","entries":len(asset_index_lines),
             "sha256":hashlib.sha256(asset_index_payload).hexdigest(),
             "description":"SHA-256 and size for all media/support entries except this index and manifest."},
            "qualityChecks":["unique archive paths","exact specifications per track",
             "GLB 2.0 binary container with positions and normals",
             "standalone Arabic HTML without external runtime dependencies",
             "per-track metadata and navigation"],
            "reviewNotice":("Generated files are deterministic illustrative templates, not AI-rendered or expert-validated media. "
             "3D outputs are reusable generic educational meshes, not precise scientific reconstructions. "
             "Domain-specific content requires qualified review.")}
        zip_write(archive,"manifest.json",json.dumps(manifest,ensure_ascii=False,indent=2).encode("utf-8"))

    return {"status":"ok","tracks":tracks,"mediaFiles":dict(sorted(counts.items())),
            "totalMediaFiles":sum(counts.values()),"supportFiles":dict(sorted(support_counts.items())),
            "totalSupportFiles":sum(support_counts.values()),"totalArchiveEntries":total_entries,
            "archive":str(output),"bytes":output.stat().st_size,"sha256":sha256_file(output)}

def sha256_file(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def verify_archive(path: Path, expected_tracks: int | None = None) -> dict[str, Any]:
    with zipfile.ZipFile(path) as archive:
        bad=archive.testzip()
        if bad:
            raise ValueError(f"Corrupt archive member: {bad}")
        names=archive.namelist()
        if len(names)!=len(set(names)):
            raise ValueError("archive contains duplicate member paths")
        if not names or names[-1]!="manifest.json":
            raise ValueError("manifest.json must be the final archive member")
        manifest=json.loads(archive.read("manifest.json").decode("utf-8"))
        if expected_tracks is not None and manifest.get("tracks")!=expected_tracks:
            raise ValueError(f"expected {expected_tracks} tracks, got {manifest.get('tracks')}")
        media_counts=Counter()
        support_counts=Counter()
        glb_checked=0
        for name in names:
            if name.endswith(".svg"):
                media_counts["drawings"]+=1
            elif name.endswith(".glb"):
                media_counts["models3d"]+=1
                with archive.open(name) as stream:
                    header=stream.read(20)
                if len(header)<20:
                    raise ValueError(f"truncated GLB header: {name}")
                magic,version,total,json_length,json_type=struct.unpack("<IIIII",header)
                if magic!=0x46546C67 or version!=2 or total<28 or json_type!=0x4E4F534A:
                    raise ValueError(f"invalid glTF 2.0 GLB header: {name}")
                glb_checked+=1
            elif name.endswith(".html"):
                if "/animations/" in name:
                    media_counts["animations"]+=1
                elif "/simulations/" in name:
                    media_counts["simulations"]+=1
                elif name.endswith("/index.html"):
                    support_counts["trackIndexHtml"]+=1
                elif name=="index.html":
                    support_counts["catalogViewerHtml"]+=1
            elif name.endswith("/track.json"):
                support_counts["trackMetadataJson"]+=1
            elif name=="catalog-index.json":
                support_counts["catalogIndexJson"]+=1
            elif name=="README_AR.md":
                support_counts["readmeArabic"]+=1
            elif name=="file-index.jsonl":
                support_counts["fileIndexJsonl"]+=1
        actual_media=dict(sorted(media_counts.items()))
        actual_support=dict(sorted(support_counts.items()))
        if actual_media!=manifest.get("mediaFiles",{}):
            raise ValueError(f"media count mismatch: {actual_media}")
        if actual_support!=manifest.get("supportFiles",{}):
            raise ValueError(f"support count mismatch: {actual_support}")
        if manifest.get("totalMediaFiles")!=sum(media_counts.values()):
            raise ValueError("manifest media total does not match archive")
        if manifest.get("totalSupportFiles")!=sum(support_counts.values()):
            raise ValueError("manifest support total does not match archive")
        if manifest.get("totalArchiveEntries")!=len(names):
            raise ValueError("manifest archive entry total does not match ZIP")
        asset_index=archive.read("file-index.jsonl")
        asset_info=manifest.get("assetIndex",{})
        if hashlib.sha256(asset_index).hexdigest()!=asset_info.get("sha256"):
            raise ValueError("file-index.jsonl checksum mismatch")
        line_count=sum(1 for line in asset_index.splitlines() if line.strip())
        if line_count!=asset_info.get("entries"):
            raise ValueError("file-index.jsonl entry count mismatch")
        return {"status":"verified","tracks":manifest["tracks"],
                "mediaFiles":actual_media,"totalMediaFiles":manifest["totalMediaFiles"],
                "supportFiles":actual_support,"totalSupportFiles":manifest["totalSupportFiles"],
                "totalArchiveEntries":len(names),"glbFilesChecked":glb_checked,
                "bytes":path.stat().st_size,"sha256":sha256_file(path)}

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
