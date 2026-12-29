#!/usr/bin/env python3
"""Build a canonical 525-specialty taxonomy from base anchors, family catalogues and 160 additions."""
from __future__ import annotations

import argparse
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
BASE_TAXONOMY = ROOT / "assets/education-domains/domain-taxonomy-200.json"
FAMILY_CATALOG = ROOT / "assets/education-domains/catalog.json"
DEFAULT_OUTPUT = ROOT / "build/domain-taxonomy-525.json"

# Each of the 40 curricular families is routed to one of the existing twenty
# visual profiles. This keeps diagrams relevant to the correct discipline family.
FAMILY_PROFILE_IDS = {
    "01-medicine": "G01",
    "02-dentistry": "G02",
    "03-nursing": "G01",
    "04-first-aid": "G01",
    "05-pharmacy": "G01",
    "06-biology": "G03",
    "07-chemistry": "G04",
    "08-physics": "G05",
    "09-mathematics": "G05",
    "10-computer-science": "G06",
    "11-software": "G06",
    "12-artificial-intelligence": "G07",
    "13-cybersecurity": "G07",
    "14-electrical-engineering": "G08",
    "15-mechanical-engineering": "G09",
    "16-civil-engineering": "G10",
    "17-architecture": "G11",
    "18-automotive": "G09",
    "19-aviation": "G20",
    "20-agriculture": "G12",
    "21-veterinary": "G03",
    "22-environment": "G13",
    "23-geology": "G13",
    "24-astronomy": "G13",
    "25-business": "G14",
    "26-accounting": "G14",
    "27-finance": "G14",
    "28-economics": "G14",
    "29-law": "G15",
    "30-education": "G16",
    "31-languages": "G16",
    "32-literature": "G17",
    "33-poetry": "G17",
    "34-visual-arts": "G18",
    "35-music": "G18",
    "36-design": "G18",
    "37-beauty": "G19",
    "38-culinary": "G19",
    "39-sports": "G20",
    "40-logistics": "G20",
}
DRAWING_TYPES = [
    "labeled-diagram", "process-flow", "concept-map", "comparison-matrix",
    "timeline", "hierarchy-tree", "cycle-diagram", "radial-map",
    "worked-example", "data-chart",
]


def build_taxonomy(root: Path = ROOT, base_taxonomy_path: Path | None = None) -> dict:
    base_path = base_taxonomy_path or (root / "assets/education-domains/domain-taxonomy-200.json")
    catalog_path = root / "assets/education-domains/catalog.json"
    base = json.loads(base_path.read_text(encoding="utf-8"))
    catalog = json.loads(catalog_path.read_text(encoding="utf-8"))
    domains = list(base.get("domains", []))
    names = {item["titleAr"] for item in domains}
    profiles = {}
    for item in domains:
        profiles.setdefault(item["visualizationProfileId"], item)

    families = catalog.get("families", [])
    if len(families) != 40 or set(FAMILY_PROFILE_IDS) != {item["id"] for item in families}:
        raise ValueError("The source catalogue must contain the expected forty mapped families.")

    subject_area_count = 0
    added = []
    for family in families:
        profile_id = FAMILY_PROFILE_IDS[family["id"]]
        profile = profiles.get(profile_id)
        if profile is None:
            raise ValueError(f"Missing visual profile {profile_id} for {family['id']}.")

        relative_file = family.get("file", "")
        if not relative_file.startswith("families/") or ".." in Path(relative_file).parts:
            raise ValueError(f"Unsafe family asset path: {relative_file}")
        source = root / "assets/education-domains" / relative_file
        family_data = json.loads(source.read_text(encoding="utf-8"))
        area_names: dict[str, str] = {}
        area_focuses: dict[str, list[str]] = {}
        for record in family_data.get("domains", []):
            arabic = str(record.get("subjectAreaAr", "")).strip()
            english = str(record.get("subjectAreaEn", "")).strip()
            focus = str(record.get("competencyFocusAr", "")).strip()
            if not arabic or not english or not focus:
                raise ValueError(f"Missing bilingual subject area or competency focus in {relative_file}.")
            previous = area_names.setdefault(arabic, english)
            if previous != english:
                raise ValueError(f"Conflicting English labels for subject area {arabic}.")
            focuses = area_focuses.setdefault(arabic, [])
            if focus not in focuses:
                focuses.append(focus)
        if set(area_names) != set(family.get("subjectAreasAr", [])):
            raise ValueError(f"Family subject-area index does not match {relative_file}.")
        subject_area_count += len(area_names)

        for arabic, english in area_names.items():
            if arabic in names:
                continue
            next_number = len(domains) + len(added) + 1
            focuses = area_focuses.get(arabic, [])
            if len(focuses) != 10:
                raise ValueError(
                    f"Expected ten distinct competency focuses for {arabic} in {relative_file}, "
                    f"found {len(focuses)}."
                )
            examples = [
                f"رسم تفصيلي يوضح {focuses[3]} في {arabic}",
                f"مخطط تحليلي يشرح {focuses[4]} ضمن {arabic}",
                f"خريطة مفاهيم تربط {focuses[5]} بمفاهيم {arabic}",
                f"مقارنة منظمة تعرض {focuses[6]} في {arabic}",
                f"تسلسل بصري يوضح {focuses[7]} في {arabic}",
                f"مثال تطبيقي مصور حول {focuses[8]} في {arabic}",
            ]
            added.append({
                "id": f"D{next_number:03d}",
                "titleAr": arabic,
                "titleEn": english,
                "groupId": profile["groupId"],
                "groupTitleAr": profile["groupTitleAr"],
                "groupTitleEn": profile["groupTitleEn"],
                "subdomains": [
                    f"{arabic} — {focuses[0]}",
                    f"{arabic} — {focuses[1]}",
                    f"{arabic} — {focuses[2]}",
                ],
                "competencyFocusesAr": focuses,
                "visualizationPlan": list(DRAWING_TYPES),
                "reviewRequired": True,
                "visualizationProfileId": profile_id,
                "visualizationExamplesAr": examples,
                "specialtyScopeNoteAr": profile["specialtyScopeNoteAr"],
                "sourceFamilyId": family["id"],
                "sourceFamilyTitleAr": family["titleAr"],
            })
            names.add(arabic)

    if subject_area_count != 200:
        raise ValueError(f"Expected 200 subject-area entries in source families, found {subject_area_count}.")
    if len({area for family in families for area in family["subjectAreasAr"]}) != 199:
        raise ValueError("Expected 199 distinct Arabic subject areas in the forty-family catalogue.")
    if len(added) != 165:
        raise ValueError(f"Expected 165 new sub-specialty anchors, created {len(added)}.")
    domains.extend(added)

    supplemental_entries = []
    supplemental_sources = (
        ("specialty-expansion-60.json", 60),
        ("specialty-expansion-100.json", 100),
    )
    for filename, expected_count in supplemental_sources:
        supplemental_path = root / "assets/education-domains" / filename
        supplemental = json.loads(supplemental_path.read_text(encoding="utf-8"))
        source_entries = supplemental.get("domains", [])
        if len(source_entries) != expected_count:
            raise ValueError(
                f"Expected {expected_count} supplemental specialty anchors in {filename}, "
                f"found {len(source_entries)}."
            )
        supplemental_entries.extend(source_entries)
    if len(supplemental_entries) != 160:
        raise ValueError(f"Expected 160 supplemental specialty anchors, found {len(supplemental_entries)}.")
    group_profiles = {}
    for profile in profiles.values():
        group_profiles.setdefault(profile["groupId"], profile)
    supplemental_added = []
    for item in supplemental_entries:
        arabic = str(item.get("titleAr", "")).strip()
        english = str(item.get("titleEn", "")).strip()
        group_id = str(item.get("groupId", "")).strip()
        subdomains = [str(value).strip() for value in item.get("subdomains", [])]
        if not arabic or not english or len(subdomains) != 3 or any(not value for value in subdomains):
            raise ValueError(f"Supplemental specialty {arabic or '<unnamed>'} must have bilingual labels and three subdomains.")
        if len(set(subdomains)) != 3:
            raise ValueError(f"Supplemental specialty {arabic} contains duplicate subdomains.")
        if arabic in names:
            raise ValueError(f"Supplemental specialty duplicates an existing Arabic title: {arabic}.")
        profile = group_profiles.get(group_id)
        if profile is None:
            raise ValueError(f"Unknown group profile {group_id} for supplemental specialty {arabic}.")
        examples = [
            f"خريطة مكونات {arabic}: {subdomains[0]}",
            f"مخطط عمليات يوضح {subdomains[1]} ضمن {arabic}",
            f"رسم تطبيقي يربط {subdomains[0]} و{subdomains[2]} في {arabic}",
            f"مصفوفة مقارنة بين تطبيقات {subdomains[1]} و{subdomains[2]}",
            f"خط زمني أو تسلسل مراحل {subdomains[0]}",
            f"مثال تحليلي حول {subdomains[2]} في {arabic}",
        ]
        next_number = len(domains) + len(supplemental_added) + 1
        supplemental_added.append({
            "id": f"D{next_number:03d}",
            "titleAr": arabic,
            "titleEn": english,
            "groupId": group_id,
            "groupTitleAr": profile["groupTitleAr"],
            "groupTitleEn": profile["groupTitleEn"],
            "subdomains": subdomains,
            "visualizationPlan": list(DRAWING_TYPES),
            "reviewRequired": True,
            "visualizationProfileId": profile["visualizationProfileId"],
            "visualizationExamplesAr": examples,
            "specialtyScopeNoteAr": profile["specialtyScopeNoteAr"],
            "sourceFamilyId": "supplemental-specialty-expansion",
            "sourceFamilyTitleAr": "إضافات تخصصية موسعة",
        })
        names.add(arabic)

    domains.extend(supplemental_added)
    profile_ids = {item.get("visualizationProfileId") for item in domains}
    if len(domains) != 525 or profile_ids != {f"G{i:02d}" for i in range(1, 21)}:
        raise ValueError("Expanded taxonomy must contain 525 specialties and all twenty profiles.")
    if len({item["id"] for item in domains}) != len(domains):
        raise ValueError("Expanded taxonomy contains duplicate specialty IDs.")
    if len({item["titleAr"] for item in domains}) != len(domains):
        raise ValueError("Expanded taxonomy contains duplicate Arabic specialty names.")

    return {
        "schemaVersion": "1.0.0",
        "title": "Scrip 2026 — 525 specialty and sub-specialty taxonomy",
        "domainCount": len(domains),
        "groupCount": 20,
        "profileCount": 20,
        "description": (
            "The 200 reference specialties, 165 unique subject areas from the forty-family curriculum, "
            "and 160 additional specialty anchors, routed through twenty discipline-specific profiles."
        ),
        "sourceTaxonomy": "domain-taxonomy-200.json + catalog.json + families/*.json + specialty-expansion-60.json + specialty-expansion-100.json",
        "domains": domains,
    }


def write_taxonomy(output: Path = DEFAULT_OUTPUT, root: Path = ROOT) -> Path:
    payload = build_taxonomy(root)
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text(json.dumps(payload, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    return output


def main() -> None:
    parser = argparse.ArgumentParser(description="Build the expanded 525-specialty taxonomy.")
    parser.add_argument("--output", type=Path, default=DEFAULT_OUTPUT)
    args = parser.parse_args()
    output = write_taxonomy(args.output)
    print(json.dumps({"path": str(output), "domainCount": 525, "newFamilySubSpecialties": 165, "supplementalSpecialties": 160}, ensure_ascii=False))


if __name__ == "__main__":
    main()
