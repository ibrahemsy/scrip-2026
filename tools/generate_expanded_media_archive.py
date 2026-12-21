#!/usr/bin/env python3
"""Generate the expanded Scrip 2026 archive with 16 distinct SVG layouts per track.

The original generator remains the source of the GLB, animation and simulation
pipelines. This extension adds eight additional diagram families and preserves
the original command-line interface.
"""
from __future__ import annotations

import importlib.util
import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "tools" / "generate_media_archive.py"
SPEC = importlib.util.spec_from_file_location("scrip_media_base", SOURCE)
if SPEC is None or SPEC.loader is None:
    raise RuntimeError("Cannot load base media generator")
media = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(media)

EXTRA_TYPES = [
    ("timeline", "خط زمني"),
    ("hierarchy-tree", "شجرة هرمية"),
    ("cycle-diagram", "دورة مترابطة"),
    ("comparison-matrix", "مصفوفة مقارنة"),
    ("radial-map", "خريطة شعاعية"),
    ("data-chart", "مخطط بيانات"),
    ("anatomical-callout", "رسم توضيحي بأجزاء مسماة"),
    ("decision-tree", "شجرة قرار"),
]

BASE_ITER_TRACKS = media.iter_tracks


def expanded_tracks(data_dir: Path, family_filter: str | None = None):
    for original in BASE_ITER_TRACKS(data_dir, family_filter):
        track = dict(original)
        specs = list(original.get("drawingSpecs", []))
        objectives = list(original.get("learningObjectivesAr", []))
        while len(objectives) < 4:
            objectives.append(str(original.get("titleAr", "المفهوم التعليمي")))
        for offset, (kind, label) in enumerate(EXTRA_TYPES, start=9):
            specs.append({
                "id": f"{kind}-{offset}",
                "type": kind,
                "titleAr": f"{label}: {original.get('subjectAreaAr', '')}",
                "titleEn": f"{kind}: {original.get('subjectAreaEn', '')}",
                "briefAr": f"{label} يخصص موضوع {original.get('subjectAreaAr', '')} ويربطه بـ {original.get('competencyFocusAr', '')}.",
                "briefEn": f"Domain-focused {kind} for {original.get('subjectAreaEn', '')}.",
                "style": "domain-labeled educational vector; Arabic labels; no watermark",
                "visualIndex": offset,
            })
        track["drawingSpecs"] = specs
        yield track

def render_extra_svg(track, spec, index):
    kind = str(spec.get("type", ""))
    if kind not in {item[0] for item in EXTRA_TYPES}:
        return BASE_RENDER_SVG(track, spec, index)
    esc = media.xml
    title = str(spec.get("titleAr") or track.get("titleAr") or "رسم تعليمي")
    subject = str(track.get("subjectAreaAr") or "")
    focus = str(track.get("competencyFocusAr") or "")
    objectives = [str(x) for x in track.get("learningObjectivesAr", [])]
    while len(objectives) < 4:
        objectives.append(title)
    colors = ["#315f9b", "#258477", "#9364a9", "#c17a39", "#3d829e"]
    color = colors[index % len(colors)]
    labels = [subject, focus, *objectives[:4]]
    def box(x, y, w, h, text, fill="#ffffff"):
        return (f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="18" fill="{fill}" stroke="{color}" stroke-width="3"/>'
                f'<text x="{x+w/2}" y="{y+h/2}" text-anchor="middle" dominant-baseline="middle" class="label" direction="rtl">{esc(text)}</text>')
    def line(x1,y1,x2,y2):
        return f'<path d="M{x1} {y1} L{x2} {y2}" stroke="{color}" stroke-width="5" fill="none"/>'
    if kind == "timeline":
        body = line(150,370,1130,370)
        for i, x in enumerate((210,480,750,1020)):
            body += f'<circle cx="{x}" cy="370" r="17" fill="{color}"/>'
            body += box(x-105,220 if i%2==0 else 420,210,105,labels[i+1])
    elif kind == "hierarchy-tree":
        body = box(455,150,370,95,labels[0])
        for x in (170,455,740,1025):
            body += line(640,245,x,360) + box(x-110,360,220,110,labels[(x//285)%4+1])
    elif kind == "cycle-diagram":
        body = ""
        for i, (x,y) in enumerate(((640,180),(990,360),(640,545),(290,360))):
            body += box(x-125,y-55,250,110,labels[i+1])
        body += '<path d="M770 190 Q980 185 1030 300 M1030 430 Q980 560 770 565 M510 565 Q300 560 250 430 M250 300 Q300 185 510 190" stroke="'+color+'" stroke-width="7" fill="none" stroke-linecap="round"/>'
    elif kind == "comparison-matrix":
        body = box(160,180,450,100,labels[1],"#eaf2fb") + box(670,180,450,100,labels[2],"#eaf7f4")
        for i, y in enumerate((330,450,570)):
            body += box(160,y,450,85,objectives[i%len(objectives)])
            body += box(670,y,450,85,objectives[(i+1)%len(objectives)])
    elif kind == "radial-map":
        body = box(455,290,370,140,labels[0])
        for i,(x,y) in enumerate(((250,180),(1030,180),(250,560),(1030,560))):
            body += line(640,360,x,y) + f'<circle cx="{x}" cy="{y}" r="18" fill="{color}"/>' + box(x-130,y-58,260,105,labels[i+1])
    elif kind == "data-chart":
        values = [38, 66, 49, 88, 57]
        body = '<path d="M150 590 H1130 M170 590 V180" stroke="#65758b" stroke-width="4" fill="none"/>'
        for i,v in enumerate(values):
            x=245+i*185; h=v*4
            body += f'<rect x="{x}" y="{590-h}" width="95" height="{h}" rx="9" fill="{color}" opacity=".85"/>'
            body += f'<text x="{x+47}" y="{570-h}" text-anchor="middle" class="label">{v}</text>'
            body += f'<text x="{x+47}" y="630" text-anchor="middle" class="small">{esc(objectives[i%len(objectives)][:18])}</text>'
    elif kind == "anatomical-callout":
        body = '<ellipse cx="640" cy="365" rx="185" ry="235" fill="#dce9f7" stroke="'+color+'" stroke-width="8"/>'
        body += '<ellipse cx="640" cy="365" rx="105" ry="145" fill="#a9c8e6" stroke="'+color+'" stroke-width="5"/>'
        for i,(x,y) in enumerate(((230,210),(1050,210),(230,535),(1050,535))):
            body += line(640,365,x,y) + box(x-125,y-48,250,92,labels[i+1])
    else:
        body = box(455,130,370,95,labels[0])
        body += line(640,225,350,345) + line(640,225,930,345)
        body += box(190,345,320,105,"مسار تحقق")
        body += box(770,345,320,105,"مسار بديل")
        body += line(350,450,350,535) + line(930,450,930,535)
        body += box(190,535,320,90,objectives[2]) + box(770,535,320,90,objectives[3])
    svg = f'''<svg xmlns="http://www.w3.org/2000/svg" width="1280" height="720" viewBox="0 0 1280 720" role="img" aria-label="{esc(title)}">
<metadata>{esc(json.dumps({"trackId":track.get("id"),"familyId":track.get("familyId"),"drawingType":kind,"subject":subject,"reviewStatus":"illustrative-template-needs-expert-review"},ensure_ascii=False))}</metadata>
<style>text{{font-family:Arial,'Noto Sans Arabic',sans-serif;fill:#21324d}}.label{{font-size:21px;font-weight:700}}.small{{font-size:15px}}</style>
<rect width="1280" height="720" rx="28" fill="#f3f7fc"/>
<text x="640" y="65" text-anchor="middle" class="label" font-size="32" direction="rtl">{esc(title)}</text>
<text x="640" y="105" text-anchor="middle" class="small" direction="rtl">{esc(subject)} — {esc(focus)}</text>
{body}
<text x="640" y="690" text-anchor="middle" class="small" direction="rtl">رسم تخصصي توضيحي مولّد آلياً — يتطلب مراجعة خبير المجال</text></svg>'''
    return svg.encode("utf-8")

BASE_RENDER_SVG = media.render_svg
media.render_svg = render_extra_svg
media.iter_tracks = expanded_tracks
media.EXPECTED_PER_TRACK = {"drawings": 16, "models3d": 3, "animations": 3, "simulations": 3}

if __name__ == "__main__":
    raise SystemExit(media.main())
