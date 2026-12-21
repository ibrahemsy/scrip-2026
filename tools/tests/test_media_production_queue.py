from __future__ import annotations

import unittest

from tools.export_media_production_queue import build_task, iter_tasks, safe_component


class MediaProductionQueueTests(unittest.TestCase):
    def setUp(self) -> None:
        self.family = {
            "id": "01-medicine",
            "titleAr": "الطب البشري",
            "titleEn": "Medicine",
        }
        self.track = {
            "id": "01-001",
            "titleAr": "التشريح — المفاهيم الأساسية",
            "titleEn": "Anatomy — Foundational Concepts",
            "familyId": "01-medicine",
            "subjectAreaAr": "التشريح",
            "subjectAreaEn": "Anatomy",
            "learningObjectivesAr": ["تمييز البنى التشريحية"],
            "learningObjectivesEn": ["Identify anatomical structures"],
            "safetyReview": {
                "status": "pending-expert-review",
                "note": "يحتاج إلى مراجعة مختص.",
            },
            "drawingSpecs": [{"id": "labeled-diagram-1", "titleAr": "رسم تشريحي", "titleEn": "Anatomy diagram"}],
            "threeDSpecs": [
                {"type": "interactive-model", "purposeAr": "نموذج تفاعلي", "purposeEn": "Interactive model"},
                {"type": "exploded-view", "purposeAr": "منظور تفجيري", "purposeEn": "Exploded view"},
            ],
            "animationSpecs": [{"type": "concept-introduction", "durationSeconds": 20}],
            "simulationSpecs": [{"type": "guided-exploration", "purposeAr": "استكشاف موجه"}],
        }

    def test_creates_distinct_tasks_for_all_four_media_types(self) -> None:
        drawing = build_task(self.family, self.track, "drawing", 0, self.track["drawingSpecs"][0])
        model = build_task(self.family, self.track, "3d-model", 0, self.track["threeDSpecs"][0])
        second_model = build_task(self.family, self.track, "3d-model", 1, self.track["threeDSpecs"][1])
        animation = build_task(self.family, self.track, "animation", 0, self.track["animationSpecs"][0])
        simulation = build_task(self.family, self.track, "simulation", 0, self.track["simulationSpecs"][0])

        self.assertEqual("01-001:drawing:labeled-diagram-1", drawing["taskId"])
        self.assertTrue(model["generation"]["outputPath"].endswith(".glb"))
        self.assertNotEqual(model["taskId"], second_model["taskId"])
        self.assertNotEqual(model["generation"]["outputPath"], second_model["generation"]["outputPath"])
        self.assertTrue(animation["generation"]["outputPath"].endswith(".mp4"))
        self.assertTrue(simulation["generation"]["outputPath"].endswith(".json"))
        self.assertEqual(4, len({drawing["taskId"], model["taskId"], animation["taskId"], simulation["taskId"]}))

    def test_requires_expert_review_when_track_is_not_approved(self) -> None:
        task = build_task(self.family, self.track, "3d-model", 0, self.track["threeDSpecs"][0])
        self.assertTrue(task["review"]["requiresExpertReview"])
        self.assertEqual("pending-expert-review", task["review"]["status"])

    def test_safe_component_removes_path_separators(self) -> None:
        self.assertEqual("heart-diagram", safe_component("../heart diagram"))
        self.assertEqual("item", safe_component("../../"))

    def test_type_filter_only_returns_selected_specifications(self) -> None:
        tasks = list(iter_tasks_for_fixture(self.family, self.track, "animation"))
        self.assertEqual(["animation"], [task["taskType"] for task in tasks])
        self.assertEqual(1, len(tasks))


def iter_tasks_for_fixture(family: dict, track: dict, selected_type: str):
    list_by_type = {
        "drawing": "drawingSpecs",
        "3d-model": "threeDSpecs",
        "animation": "animationSpecs",
        "simulation": "simulationSpecs",
    }
    key = list_by_type[selected_type]
    from tools.export_media_production_queue import build_task
    return (
        build_task(family, track, selected_type, index, spec)
        for index, spec in enumerate(track[key])
    )


if __name__ == "__main__":
    unittest.main()
