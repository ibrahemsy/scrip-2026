#!/usr/bin/env python3
"""Build a deterministic 262,500-entry educational domain universe in ZIP shards.

The universe is a structured expansion of 525 specialty and sub-specialty anchors across
learner audiences, application contexts and proficiency bands. It creates ten
domain-specific SVG learning diagrams per entry. These are teaching
templates, not expert-certified scientific illustrations.
"""
from __future__ import annotations

import argparse
import hashlib
import html
import importlib.util
import json
import math
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
DEFAULT_TAXONOMY = ROOT / "assets/education-domains/domain-taxonomy-200.json"
TAXONOMY_SOURCE = "assets/education-domains/domain-taxonomy-200.json + catalog.json + families/*.json + specialty-expansion-60.json + specialty-expansion-100.json"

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
DRAWINGS_PER_DOMAIN = len(DRAWING_TYPES)

def load_expanded_taxonomy(base_path: Path):
    script = ROOT / "tools" / "build_specialty_taxonomy.py"
    spec = importlib.util.spec_from_file_location("expanded_specialty_taxonomy", script)
    if spec is None or spec.loader is None:
        raise RuntimeError("Cannot load the expanded specialty taxonomy builder.")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module.build_taxonomy(ROOT, base_taxonomy_path=base_path)


def load_anchors(path: Path):
    payload = load_expanded_taxonomy(path)
    anchors = payload["domains"]
    expected_count = payload.get("domainCount", len(anchors))
    if len(anchors) != expected_count or len({x["id"] for x in anchors}) != expected_count:
        raise ValueError(f"The expanded taxonomy must contain {expected_count} unique specialty anchors.")
    if len({x["titleAr"] for x in anchors}) != expected_count:
        raise ValueError("Duplicate specialty names in seed taxonomy.")
    profile_ids = {x.get("visualizationProfileId") for x in anchors}
    if profile_ids != {f"G{i:02d}" for i in range(1, 21)}:
        raise ValueError("The seed taxonomy must define all 20 group-specific visual profiles.")
    for anchor in anchors:
        if anchor.get("visualizationPlan") != DRAWING_TYPES:
            raise ValueError(f"Specialty {anchor['id']} does not define the complete ten-type visual plan.")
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
                        "taxonomySource": TAXONOMY_SOURCE,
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
                        "visualizationPlan": list(anchor["visualizationPlan"]),
                        "reviewStatus": "generated-structured-outline",
                        "expertReviewRequired": True,
                    }

def specialty_schematic(domain, color):
    """Return a group-specific illustrative SVG schematic, not an engineering/medical drawing."""
    profile = domain["visualizationProfileId"]
    shapes = []

    def text(x, y, value, size=18, weight=700):
        safe = html.escape(str(value))
        shapes.append(
            f'<text x="{x}" y="{y}" text-anchor="middle" font-size="{size}" '
            f'font-weight="{weight}">{safe}</text>'
        )

    def rect(x, y, w, h, rx=12, fill="#ffffff", stroke=None, width=4):
        edge = stroke or color
        shapes.append(
            f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{rx}" '
            f'fill="{fill}" stroke="{edge}" stroke-width="{width}"/>'
        )

    def circle(x, y, radius, fill="#ffffff", width=4):
        shapes.append(
            f'<circle cx="{x}" cy="{y}" r="{radius}" fill="{fill}" '
            f'stroke="{color}" stroke-width="{width}"/>'
        )

    def ellipse(x, y, rx, ry, fill="#ffffff", width=4):
        shapes.append(
            f'<ellipse cx="{x}" cy="{y}" rx="{rx}" ry="{ry}" fill="{fill}" '
            f'stroke="{color}" stroke-width="{width}"/>'
        )

    def line(x1, y1, x2, y2, width=5, dash=None):
        dash_attr = f' stroke-dasharray="{dash}"' if dash else ""
        shapes.append(
            f'<path d="M{x1} {y1} L{x2} {y2}" stroke="{color}" '
            f'stroke-width="{width}" fill="none"{dash_attr}/>'
        )

    def path(d, width=5, fill="none"):
        shapes.append(
            f'<path d="{d}" stroke="{color}" stroke-width="{width}" '
            f'fill="{fill}" stroke-linecap="round" stroke-linejoin="round"/>'
        )

    def node_box(x, y, w, h, caption, size=18):
        rect(x, y, w, h, rx=14)
        text(x + w / 2, y + h / 2 + size / 3, caption, size)

    # A different geometric language is used for each broad academic/professional family.
    if profile == "G01":  # health and medicine
        circle(385, 195, 34)
        path("M385 230 L385 400 M385 270 L285 345 M385 270 L485 345 M385 400 L315 535 M385 400 L455 535", 13)
        ellipse(385, 315, 55, 85, "#ffffff", 5)
        circle(365, 300, 16, "#e9f0fa", 3)
        circle(405, 300, 16, "#e9f0fa", 3)
        line(250, 350, 300, 350, 3)
        line(470, 350, 520, 350, 3)
        text(385, 585, "مخطط تعليمي مبسط لأجهزة الجسم", 20)

    elif profile == "G02":  # dentistry
        path("M385 205 C310 145 265 205 290 290 C305 345 320 410 345 445 C365 470 375 420 385 390 C395 420 405 470 425 445 C450 410 465 345 480 290 C505 205 460 145 385 205 Z", 7, "#ffffff")
        path("M385 215 L385 380 M320 270 C350 300 420 300 450 270", 4)
        line(385, 385, 385, 485, 4)
        node_box(110, 245, 180, 62, "تاج السن")
        node_box(480, 245, 180, 62, "الجذر")
        line(290, 275, 330, 275, 3)
        line(480, 275, 450, 275, 3)
        text(385, 565, "مقطع تعليمي توضيحي للسن", 20)

    elif profile == "G03":  # biosciences
        circle(385, 360, 190, "#ffffff", 7)
        circle(385, 360, 62, "#e9f0fa", 5)
        circle(405, 345, 18, "#dbe9f7", 3)
        ellipse(265, 300, 42, 20, "#ffffff", 4)
        ellipse(485, 320, 45, 22, "#ffffff", 4)
        ellipse(300, 430, 34, 18, "#ffffff", 4)
        ellipse(465, 435, 34, 18, "#ffffff", 4)
        for x, y in ((340,260),(445,250),(250,390),(520,390),(385,500)):
            circle(x, y, 10, color, 2)
        text(385, 595, "نموذج خلوي تخطيطي غير مقياسي", 20)

    elif profile == "G04":  # chemistry and materials
        bonds = [(250,300,360,230),(360,230,480,295),(480,295,475,430),(475,430,345,485),(345,485,250,390),(250,390,250,300)]
        for a,b,d,e in bonds:
            line(a,b,d,e,7)
        for x,y,r in ((250,300,30),(360,230,36),(480,295,30),(475,430,34),(345,485,28),(250,390,28)):
            circle(x,y,r,"#ffffff",5)
        text(360, 565, "شبكة جزيئية تعليمية تخطيطية", 20)

    elif profile == "G05":  # mathematics and physics
        line(145, 520, 650, 520, 5)
        line(185, 565, 185, 175, 5)
        path("M205 420 C255 260 305 260 355 420 S455 580 505 420 S605 260 645 355", 6)
        path("M185 520 L520 225", 4)
        circle(520,225,10,color,2)
        line(520,225,498,255,3)
        line(520,225,485,223,3)
        text(390, 600, "محاور ومتجهات ومنحنى توضيحي", 20)

    elif profile == "G06":  # software engineering
        node_box(90, 250, 180, 92, "واجهة المستخدم", 19)
        node_box(355, 250, 180, 92, "منطق التطبيق", 19)
        rect(610, 225, 145, 135, rx=26)
        ellipse(682, 225, 72, 18, "#ffffff", 4)
        ellipse(682, 360, 72, 18, "#ffffff", 4)
        text(682, 300, "قاعدة البيانات", 16)
        line(270,296,355,296,5)
        line(535,296,610,296,5)
        path("M330 285 L355 296 L330 307",4)
        path("M585 285 L610 296 L585 307",4)
        node_box(280, 430, 280, 75, "اختبار وتحقق", 20)
        line(445,342,445,430,4)
        text(425, 570, "مخطط بنية برمجية مبسط", 20)

    elif profile == "G07":  # AI and cybersecurity
        node_box(70, 205, 175, 82, "بيانات", 20)
        node_box(300, 205, 175, 82, "تحليل / نموذج", 19)
        node_box(530, 205, 175, 82, "تقييم", 20)
        line(245,246,300,246,5)
        line(475,246,530,246,5)
        line(617,287,575,365,4)
        path("M575 365 L650 392 L640 500 Q615 560 575 580 Q535 560 510 500 L500 392 Z",5,"#ffffff")
        path("M535 470 L565 500 L620 435",7)
        text(575, 535, "مراجعة وضوابط", 18)
        text(385, 625, "مسار تحليلي توضيحي للبيانات", 20)

    elif profile == "G08":  # electrical and electronics
        path("M180 300 H260 L285 270 L315 330 L345 270 L375 330 L405 270 L435 300 H600 V455 H180 Z",6)
        line(180,300,180,350,6)
        line(165,350,195,350,7)
        line(170,370,190,370,3)
        circle(600,455,45,"#ffffff",5)
        path("M570 425 L630 485 M630 425 L570 485",4)
        node_box(255, 420, 190, 70, "مقاومة / حمل", 18)
        line(350,330,350,420,4)
        text(390, 570, "دائرة كهربائية مفاهيمية غير تنفيذية", 19)

    elif profile == "G09":  # mechanical and industrial engineering
        circle(385, 345, 145, "#ffffff", 8)
        circle(385, 345, 82, "#e9f0fa", 6)
        circle(385, 345, 24, "#ffffff", 4)
        for x1,y1,x2,y2 in ((385,195,385,265),(385,425,385,495),(235,345,305,345),(465,345,535,345),(280,240,330,290),(440,400,490,450),(490,240,440,290),(330,400,280,450)):
            line(x1,y1,x2,y2,12)
        node_box(130, 535, 510, 60, "آلية ميكانيكية — شكل تعليمي تقريبي", 18)

    elif profile == "G10":  # civil and environmental engineering
        line(130, 415, 650, 415, 10)
        path("M165 415 L270 250 L375 415 L480 250 L615 415",6)
        rect(180, 415, 70, 160, rx=5, fill="#e9f0fa")
        rect(530, 415, 70, 160, rx=5, fill="#e9f0fa")
        for x in (220,375,555):
            path(f"M{x} 230 L{x} 190",4)
            path(f"M{x-12} 200 L{x} 185 L{x+12} 200",4)
        text(390, 610, "جسر تخطيطي لتوضيح عناصر إنشائية", 19)

    elif profile == "G11":  # architecture
        rect(150, 190, 520, 360, rx=4, fill="#ffffff", width=7)
        line(410,190,410,430,7)
        line(150,365,410,365,7)
        line(410,430,670,430,7)
        line(290,365,290,550,7)
        line(530,190,530,430,7)
        text(280,290,"فراغ 1",20)
        text(475,300,"فراغ 2",20)
        text(230,465,"فراغ 3",20)
        text(455,500,"فراغ 4",20)
        text(410, 605, "مسقط معماري تصوري غير مقياسي", 19)

    elif profile == "G12":  # agriculture and food
        line(385, 230, 385, 430, 10)
        path("M385 280 C300 180 245 220 285 300 C325 325 355 305 385 280",5,"#e9f0fa")
        path("M385 335 C465 230 545 260 500 345 C460 365 420 350 385 335",5,"#e9f0fa")
        path("M385 425 C330 485 320 530 285 575 M385 425 C420 485 450 530 480 575 M385 425 C385 500 385 545 385 600",5)
        line(190,430,590,430,5)
        path("M185 455 H585 M210 455 V490 M350 455 V490 M490 455 V490",4)
        text(385, 625, "نبات وتربة وري — رسم توضيحي", 19)

    elif profile == "G13":  # earth, climate and space
        circle(385, 365, 180, "#ffffff", 7)
        path("M205 365 A180 180 0 0 0 565 365",5,"#e9f0fa")
        path("M245 365 Q385 250 525 365",5)
        path("M250 405 Q385 505 520 405",5)
        line(385,185,385,545,3,dash="10 8")
        for x,y in ((300,300),(460,300),(320,430),(450,435)):
            circle(x,y,12,color,2)
        text(385, 600, "طبقات ونطاقات أرضية / جوية مبسطة", 19)

    elif profile == "G14":  # business and management
        node_box(300, 175, 190, 65, "الإدارة", 20)
        node_box(95, 325, 185, 70, "العمليات", 19)
        node_box(300, 325, 190, 70, "الموارد", 19)
        node_box(510, 325, 185, 70, "المخرجات", 19)
        line(395,240,188,325,4)
        line(395,240,395,325,4)
        line(395,240,602,325,4)
        rect(160, 470, 500, 125, rx=12, fill="#ffffff")
        for i,h in enumerate((40,75,55,95,65)):
            rect(210+i*82, 570-h, 42, h, rx=4, fill="#e9f0fa", width=3)
        line(190,570,635,570,3)
        text(410, 615, "توزيع موارد ومؤشرات توضيحي", 18)

    elif profile == "G15":  # law, policy and governance
        node_box(280, 160, 220, 68, "طلب / ملف", 20)
        node_box(280, 285, 220, 68, "مراجعة", 20)
        node_box(280, 410, 220, 68, "جلسة / قرار", 20)
        node_box(280, 535, 220, 68, "نتيجة وإجراء", 19)
        for y in (228,353,478):
            line(390,y,390,y+57,4)
            path(f"M378 {y+45} L390 {y+60} L402 {y+45}",4)
        text(680, 370, "مراحل إجرائية عامة", 18)

    elif profile == "G16":  # education and language
        rect(120, 185, 560, 315, rx=14, fill="#ffffff", width=7)
        text(400, 255, "تعلم • تدريب • تقويم", 25)
        for i in range(3):
            line(205,310+i*55,585,310+i*55,5)
        path("M220 545 Q255 500 300 545 L300 590 L255 575 L220 590 Z",4,"#ffffff")
        path("M480 545 Q525 500 570 545 L570 590 L525 575 L480 590 Z",4,"#ffffff")
        text(400, 635, "سبورة ومسار تعلم توضيحي", 19)

    elif profile == "G17":  # humanities and social sciences
        line(120, 380, 680, 380, 7)
        for i,(x,y) in enumerate(((170,380),(300,300),(430,430),(560,300),(660,380))):
            circle(x,y,24,"#ffffff",5)
            line(x,y+24 if y<380 else y-24,x,380,3)
            text(x,y-48 if y>=380 else y+72,f"مرحلة {i+1}",17)
        node_box(230, 165, 330, 65, "سياق • مصادر • تفسيرات", 18)
        text(400, 575, "خط زمني وشبكة علاقات مفاهيمية", 19)

    elif profile == "G18":  # arts, media and design
        for i in range(3):
            x=85+i*220
            rect(x,220,185,150,rx=8,fill="#ffffff",width=5)
            circle(x+90,295,32,"#e9f0fa",3)
            text(x+92,405,f"لقطة {i+1}",18)
        path("M100 520 L145 520 L165 480 L190 560 L215 500 L250 520 L290 520 L320 470 L350 560 L380 510 L415 520 L455 520 L485 490 L515 545 L545 520 L600 520",5)
        text(380, 610, "لوحة قصة وموجة صوتية تخطيطية", 19)

    elif profile == "G19":  # crafts and services
        node_box(90, 260, 180, 95, "اختيار خامة", 18)
        node_box(325, 260, 180, 95, "أداة / تنفيذ", 18)
        node_box(560, 260, 180, 95, "فحص جودة", 18)
        line(270,307,325,307,5)
        line(505,307,560,307,5)
        circle(410,470,62,"#ffffff",6)
        path("M380 470 L400 490 L445 440",6)
        text(410, 575, "تسلسل مهارة وفحص نهائي", 19)

    elif profile == "G20":  # transport and sports
        path("M115 465 C220 240 370 510 500 280 S650 230 700 350",8)
        for i,(x,y) in enumerate(((150,425),(290,380),(430,405),(550,300),(680,335))):
            circle(x,y,22,"#ffffff",5)
            text(x,y+7,str(i+1),17)
        node_box(200, 170, 420, 65, "مسار • محطات • قياس حركة", 20)
        text(400, 575, "شبكة انتقال ومسار توضيحي", 19)

    else:
        node_box(220, 260, 320, 100, domain["anchorTitleAr"], 20)
        node_box(220, 420, 320, 100, domain["context"]["titleAr"], 20)

    return shapes


def svg_profile_text(label, x, y, width=365, max_chars=34, font_size=17):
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
    output = []
    line_height = font_size + 5
    start_y = y + (65 - len(lines) * line_height) // 2 + font_size
    for index, part in enumerate(lines):
        output.append(
            f'<text x="{x + width/2}" y="{start_y + index*line_height}" '
            f'text-anchor="middle" font-size="{font_size}" font-weight="700">{html.escape(part)}</text>'
        )
    return "".join(output)


def svg_diagram(domain, variant):
    if variant not in range(1, DRAWINGS_PER_DOMAIN + 1):
        raise ValueError(f"Unsupported SVG drawing variant: {variant}")

    title = html.escape(domain["titleAr"])
    anchor = html.escape(domain["anchorTitleAr"])
    context = html.escape(domain["context"]["titleAr"])
    audience = html.escape(domain["audience"]["titleAr"])
    level = html.escape(domain["proficiency"]["titleAr"])
    group = html.escape(domain["groupTitleAr"])
    examples_raw = [str(x) for x in domain["visualizationExamplesAr"]]
    while len(examples_raw) < 6:
        examples_raw.append(domain["anchorTitleAr"])
    stable = domain["stableKey"]
    colors = ["#315f9b", "#258477", "#9364a9", "#c17a39", "#3d829e"]
    color = colors[int(stable[:2], 16) % len(colors)]

    def line(x1, y1, x2, y2, width=5, dash=None):
        dash_attr = f' stroke-dasharray="{dash}"' if dash else ""
        return f'<path d="M{x1} {y1} L{x2} {y2}" stroke="{color}" stroke-width="{width}" fill="none"{dash_attr}/>'

    def card(x, y, width, height, heading, detail, fill="#ffffff"):
        return (
            f'<rect x="{x}" y="{y}" width="{width}" height="{height}" rx="16" fill="{fill}" stroke="{color}" stroke-width="4"/>'
            f'<text x="{x + width / 2}" y="{y + 28}" text-anchor="middle" font-size="17" font-weight="700">{html.escape(str(heading))}</text>'
            + svg_profile_text(detail, x + 8, y + 32, width=width - 16, max_chars=max(16, int((width - 24) / 10)), font_size=15)
        )

    def node(cx, cy, rx, ry, label, fill="#ffffff"):
        return (
            f'<ellipse cx="{cx}" cy="{cy}" rx="{rx}" ry="{ry}" fill="{fill}" stroke="{color}" stroke-width="4"/>'
            + svg_profile_text(label, cx - rx + 5, cy - ry + 3, width=2 * rx - 10, max_chars=max(14, int(rx / 5)), font_size=16)
        )

    kind = DRAWING_TYPES[variant - 1]
    shapes = []
    if variant == 1:
        shapes = specialty_schematic(domain, color)
        for index, label in enumerate(examples_raw[:6]):
            x = 820
            y = 145 + index * 84
            shapes.append(
                f'<rect x="{x}" y="{y}" width="390" height="72" rx="13" fill="#ffffff" stroke="{color}" stroke-width="3"/>'
            )
            shapes.append(svg_profile_text(label, x, y, width=390, max_chars=35, font_size=15))
        subtitle = html.escape(group) + " — رسم تخصصي موجه للمجموعة"
    elif variant == 2:
        stages = [anchor, context, audience, level]
        for i, label in enumerate(stages):
            y = 150 + i * 132
            shapes.append(card(235, y, 810, 90, f"المرحلة {i + 1}", label))
            if i < len(stages) - 1:
                shapes.append(line(640, y + 90, 640, y + 126, 5))
        subtitle = "تسلسل التعلم والتطبيق في هذا السياق"
    elif variant == 3:
        positions = [(640, 355), (255, 210), (1025, 210), (255, 535), (1025, 535)]
        labels = [anchor, *examples_raw[:4]]
        for x, y in positions[1:]:
            shapes.append(line(positions[0][0], positions[0][1], x, y, 5))
        shapes.append(node(640, 355, 190, 102, labels[0], "#eaf1fb"))
        for (x, y), label in zip(positions[1:], labels[1:]):
            shapes.append(node(x, y, 165, 75, label))
        subtitle = "خريطة مفاهيم تربط التخصص بمحاوره وتطبيقاته"
    elif variant == 4:
        shapes.append(card(105, 150, 510, 92, "المحور الأول", examples_raw[0], "#eaf1fb"))
        shapes.append(card(665, 150, 510, 92, "المحور الثاني", examples_raw[1], "#eaf7f4"))
        for index, y in enumerate((275, 390, 505)):
            shapes.append(card(105, y, 510, 86, f"جانب أ — {index + 1}", examples_raw[index + 2]))
            shapes.append(card(665, y, 510, 86, f"جانب ب — {index + 1}", examples_raw[(index + 3) % len(examples_raw)]))
        subtitle = "مصفوفة مقارنة للمفاهيم والممارسات المرتبطة بالتخصص"
    elif variant == 5:
        shapes.append(line(130, 365, 1150, 365, 7))
        positions = [210, 495, 785, 1070]
        labels = [anchor, context, examples_raw[0], level]
        for index, (x, label) in enumerate(zip(positions, labels)):
            shapes.append(f'<circle cx="{x}" cy="365" r="18" fill="{color}"/>')
            y = 190 if index % 2 == 0 else 420
            shapes.append(card(x - 112, y, 224, 105, f"محطة {index + 1}", label))
            shapes.append(line(x, 365, x, y + (105 if y < 365 else 0), 3))
        subtitle = "خط زمني لمراحل التعلم والتطبيق والمراجعة"
    elif variant == 6:
        shapes.append(card(430, 135, 420, 100, "التخصص المرجعي", anchor, "#eaf1fb"))
        xs = [155, 478, 802, 1125]
        labels = examples_raw[:4]
        for x, label in zip(xs, labels):
            shapes.append(line(640, 235, x, 340, 4))
            shapes.append(card(x - 125, 340, 250, 112, "فرع معرفي", label))
        shapes.append(card(300, 520, 680, 86, "سياق التعلم", f"{context} — {audience} — {level}"))
        subtitle = "شجرة هرمية للمفاهيم والمحاور الفرعية"
    elif variant == 7:
        cycle_positions = [(640, 170), (1000, 360), (640, 550), (280, 360)]
        cycle_labels = examples_raw[:4]
        for i in range(4):
            x1, y1 = cycle_positions[i]
            x2, y2 = cycle_positions[(i + 1) % 4]
            shapes.append(line(x1, y1, x2, y2, 5, "10 8"))
        for (x, y), label in zip(cycle_positions, cycle_labels):
            shapes.append(node(x, y, 145, 58, label))
        shapes.append(node(640, 360, 130, 70, anchor, "#eaf1fb"))
        subtitle = "دورة مترابطة للمفاهيم أو مراحل الممارسة"
    elif variant == 8:
        center = (640, 360)
        radial = [(250, 175), (1030, 175), (250, 555), (1030, 555)]
        labels = examples_raw[:4]
        for x, y in radial:
            shapes.append(line(center[0], center[1], x, y, 5))
        shapes.append(node(center[0], center[1], 190, 104, anchor, "#eaf1fb"))
        for (x, y), label in zip(radial, labels):
            shapes.append(node(x, y, 160, 70, label))
        subtitle = "خريطة شعاعية لمحاور المجال وتطبيقاته"
    elif variant == 9:
        shapes.append(card(140, 145, 1000, 105, "وصف المهمة", f"{anchor} — {context}"))
        shapes.append(card(140, 278, 1000, 105, "المعرفة المطلوبة", examples_raw[0]))
        shapes.append(card(140, 411, 1000, 105, "خطوة التطبيق", examples_raw[1]))
        shapes.append(card(140, 544, 1000, 90, "التقييم والمراجعة", f"{audience} — {level}"))
        subtitle = "مثال تطبيقي بصري دون افتراض إجابة أو بيانات غير موثقة"
    elif variant == 10:
        shapes.append('<path d="M150 585 H1140 M170 585 V170" stroke="#65758b" stroke-width="4" fill="none"/>')
        for y in (255, 335, 415, 495):
            shapes.append(line(170, y, 1140, y, 2, "5 9"))
        for index, label in enumerate(examples_raw[:4]):
            x = 260 + index * 230
            shapes.append(f'<rect x="{x}" y="390" width="116" height="195" rx="8" fill="none" stroke="{color}" stroke-width="4" stroke-dasharray="8 6"/>')
            shapes.append(svg_profile_text(label, x - 35, 595, width=190, max_chars=22, font_size=14))
        shapes.append(card(330, 175, 620, 78, "قالب بيانات", "يملأ المتعلم القياسات أو الملاحظات من مصدر موثق"))
        subtitle = "مخطط بيانات فارغ ومنظم — لا يحتوي قيماً افتراضية"
    else:
        raise ValueError(f"Unsupported SVG drawing variant: {variant}")

    meta = html.escape(json.dumps({
        "domainId": domain["id"],
        "stableKey": stable,
        "drawingType": kind,
        "drawingVariant": variant,
        "anchorId": domain["anchorId"],
        "visualizationProfileId": domain["visualizationProfileId"],
        "visualizationPlan": domain["visualizationPlan"],
        "visualizationExamplesAr": domain["visualizationExamplesAr"],
        "specialtyScopeNoteAr": domain["specialtyScopeNoteAr"],
        "reviewStatus": "illustrative-needs-expert-review",
    }, ensure_ascii=False))
    footer = (
        "مخطط تخصصي تعليمي أولي وغير مقياسي — لا يُستخدم للتنفيذ أو التشخيص؛ يلزم تدقيق خبير المجال"
        if variant == 1
        else "قالب رسومي تعليمي مولد آلياً — يلزم تدقيق خبير المجال قبل الاستخدام المهني"
    )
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
        "targetDomains": len(anchors) * DOMAINS_PER_ANCHOR,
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
        archive.writestr("shard-manifest.json", json.dumps({
            "shard": number, "domains": len(domains),
            "drawings": len(domains) * DRAWINGS_PER_DOMAIN,
        }, ensure_ascii=False, indent=2))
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
