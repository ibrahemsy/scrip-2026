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
        node_box(70, 275, 175, 92, "بيانات", 20)
        node_box(300, 275, 175, 92, "تحليل / نموذج", 19)
        node_box(530, 275, 175, 92, "تقييم", 20)
        line(245,321,300,321,5)
        line(475,321,530,321,5)
        path("M780 235 L865 270 L850 390 Q825 455 780 475 Q735 455 710 390 L695 270 Z",5,"#ffffff")
        path("M745 350 L770 378 L820 315",7)
        text(780, 515, "مراجعة وضوابط", 18)
        text(390, 565, "مسار تحليلي توضيحي للبيانات", 20)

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
