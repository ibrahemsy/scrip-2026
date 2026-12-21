from __future__ import annotations

import unittest

from tools.export_visual_production_queue import build_task, safe_component


class VisualProductionQueueTests(unittest.TestCase):
    def setUp(self) -> None:
        self.family = {
            "id": "01-medicine",
            "titleAr": "الطب البشري",
            "titleEn": "Medicine",
        }
        self.track = {
            "id": "01-001",
            "titleAr": "تشريح القلب",
            "titleEn": "Heart Anatomy",
            "familyId": "01-medicine",
            "subjectAreaAr": "التشريح",
            "subjectAreaEn": "Anatomy",
            "competencyFocusAr": "الفهم البنيوي",
            "learningContextAr": "المستوى التأسيسي",
            "safetyReview": {"status": "pending-expert-review"},
        }
        self.drawing = {
            "id": "labeled-diagram-1",
            "type": "labeled-diagram",
            "titleAr": "رسم تشريحي مُعنون",
            "titleEn": "Labeled anatomy diagram",
            "briefAr": "رسم تعليمي للقلب.",
            "briefEn": "Educational illustration of the heart.",
            "style": "clean educational vector",
        }

    def test_task_has_stable_id_and_output_path(self) -> None:
        task = build_task(self.family, self.track, self.drawing)

        self.assertEqual("01-001:labeled-diagram-1", task["taskId"])
        self.assertEqual(
            "assets/generated/drawings/01-medicine/01-001_labeled-diagram-1.png",
            task["generation"]["outputPath"],
        )
        self.assertEqual("pending-generation", task["generation"]["status"])

    def test_unapproved_content_is_flagged_for_expert_review(self) -> None:
        task = build_task(self.family, self.track, self.drawing)

        self.assertEqual("pending-expert-review", task["review"]["status"])
        self.assertTrue(task["review"]["requiresExpertReview"])

    def test_approved_content_does_not_require_extra_expert_gate(self) -> None:
        approved_track = dict(self.track)
        approved_track["safetyReview"] = {"status": "approved"}

        task = build_task(self.family, approved_track, self.drawing)

        self.assertFalse(task["review"]["requiresExpertReview"])

    def test_safe_component_removes_path_separators(self) -> None:
        self.assertEqual("heart-diagram", safe_component("../heart diagram"))
        self.assertEqual("drawing", safe_component("../../"))


if __name__ == "__main__":
    unittest.main()
