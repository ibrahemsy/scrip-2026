import json
import tempfile
import unittest
from pathlib import Path

from tools.search_domain_catalog import search_catalog


class SearchDomainCatalogTests(unittest.TestCase):
    def setUp(self):
        self.folder = tempfile.TemporaryDirectory()
        self.addCleanup(self.folder.cleanup)
        self.catalog = Path(self.folder.name) / "domain-catalog.jsonl"
        rows = [
            {
                "id": "DOM-000001",
                "titleAr": "الهندسة الكهربائية — طلاب الجامعات — التطبيقات المخبرية — متقدم",
                "titleEn": "Electrical Engineering — university students — laboratory applications — advanced",
                "anchorId": "D071",
                "anchorTitleAr": "الهندسة الكهربائية",
                "anchorTitleEn": "Electrical Engineering",
                "groupId": "G08",
                "groupTitleAr": "الهندسة الكهربائية والإلكترونية",
                "audience": {"id": "university", "titleAr": "طلاب الجامعات"},
                "context": {"id": "laboratory", "titleAr": "التطبيقات المخبرية"},
                "proficiency": {"id": "advanced", "titleAr": "متقدم"},
                "learningAxes": ["الدوائر", "التحكم"],
                "visualizationProfileId": "G08",
                "visualizationExamplesAr": ["مخططات الدارات الكهربائية والإلكترونية"],
                "specialtyScopeNoteAr": "رسوم تعليمية مع مراجعة مختصين."
            },
            {
                "id": "DOM-000002",
                "titleAr": "الهندسة الميكانيكية — طلاب المدارس — المفاهيم والأساسيات — أساسي",
                "titleEn": "Mechanical Engineering — school learners — fundamentals — basic",
                "anchorId": "D081",
                "anchorTitleAr": "الهندسة الميكانيكية",
                "anchorTitleEn": "Mechanical Engineering",
                "groupId": "G09",
                "groupTitleAr": "الهندسة الميكانيكية والصناعية",
                "audience": {"id": "school", "titleAr": "طلاب المدارس"},
                "context": {"id": "fundamentals", "titleAr": "المفاهيم والأساسيات"},
                "proficiency": {"id": "basic", "titleAr": "أساسي"},
                "learningAxes": ["الآلات", "الحركة"],
                "visualizationProfileId": "G09",
                "visualizationExamplesAr": ["رسومات تفكيك وتجميع الآلات"],
                "specialtyScopeNoteAr": "رسوم تعليمية مع مراجعة مختصين."
            },
        ]
        self.catalog.write_text(
            "".join(json.dumps(row, ensure_ascii=False) + "\n" for row in rows),
            encoding="utf-8",
        )

    def test_searches_arabic_and_english_terms(self):
        arabic = list(search_catalog(self.catalog, query="الهندسة الكهربائية مخططات"))
        english = list(search_catalog(self.catalog, query="Electrical Engineering laboratory"))
        self.assertEqual(["DOM-000001"], [row["id"] for row in arabic])
        self.assertEqual(["DOM-000001"], [row["id"] for row in english])

    def test_filters_by_profile_audience_context_and_level(self):
        rows = list(search_catalog(
            self.catalog, profile="G08", audience="university",
            context="laboratory", level="advanced", limit=20,
        ))
        self.assertEqual(["DOM-000001"], [row["id"] for row in rows])

    def test_limit_and_missing_catalog_errors(self):
        self.assertEqual(1, len(list(search_catalog(self.catalog, limit=1))))
        with self.assertRaises(FileNotFoundError):
            list(search_catalog(Path(self.folder.name) / "missing.jsonl"))


if __name__ == "__main__":
    unittest.main()
