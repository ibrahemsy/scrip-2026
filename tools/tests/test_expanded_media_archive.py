import importlib.util
import json
import tempfile
import unittest
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SCRIPT = ROOT / "tools" / "generate_expanded_media_archive.py"
SPEC = importlib.util.spec_from_file_location("expanded_media", SCRIPT)
expanded = importlib.util.module_from_spec(SPEC)
assert SPEC and SPEC.loader
SPEC.loader.exec_module(expanded)


class ExpandedMediaTests(unittest.TestCase):
    def test_taxonomy_contains_200_distinct_domains(self):
        path = ROOT / "assets" / "education-domains" / "domain-taxonomy-200.json"
        payload = json.loads(path.read_text(encoding="utf-8"))
        self.assertEqual(200, payload["domainCount"])
        self.assertEqual(200, len(payload["domains"]))
        self.assertEqual(200, len({item["id"] for item in payload["domains"]}))
        self.assertEqual(200, len({item["titleAr"] for item in payload["domains"]}))
        self.assertTrue(all(len(item["visualizationPlan"]) == 10 for item in payload["domains"]))

    def test_each_track_generates_16_svg_diagrams_with_new_layouts(self):
        with tempfile.TemporaryDirectory() as folder:
            output = Path(folder) / "expanded.zip"
            result = expanded.media.generate_archive(
                ROOT / "assets" / "education-domains", output, limit=1
            )
            self.assertEqual(16, result["mediaFiles"]["drawings"])
            self.assertEqual(25, result["totalMediaFiles"])
            self.assertEqual(16, result["totalMediaFiles"] - 9)
            with zipfile.ZipFile(output) as archive:
                svg_names = [name for name in archive.namelist() if name.endswith(".svg")]
                self.assertEqual(16, len(svg_names))
                extra = [name for name in svg_names if any(
                    marker in name for marker in (
                        "timeline", "hierarchy-tree", "cycle-diagram",
                        "comparison-matrix", "radial-map", "data-chart",
                        "anatomical-callout", "decision-tree"
                    )
                )]
                self.assertEqual(8, len(extra))
                for name in extra:
                    source = archive.read(name).decode("utf-8")
                    self.assertIn("<svg", source)
                    self.assertIn("يتطلب مراجعة خبير المجال", source)
                self.assertEqual("manifest.json", archive.namelist()[-1])
            verified = expanded.media.verify_archive(output, expected_tracks=1)
            self.assertEqual("verified", verified["status"])
            self.assertEqual(16, verified["mediaFiles"]["drawings"])


if __name__ == "__main__":
    unittest.main()
