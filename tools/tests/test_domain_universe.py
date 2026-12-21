import importlib.util
import json
import tempfile
import unittest
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SCRIPT = ROOT / "tools" / "generate_domain_universe.py"
SPEC = importlib.util.spec_from_file_location("domain_universe", SCRIPT)
module = importlib.util.module_from_spec(SPEC)
assert SPEC and SPEC.loader
SPEC.loader.exec_module(module)


class DomainUniverseTests(unittest.TestCase):
    def test_target_count_and_unique_composite_names(self):
        anchors = module.load_anchors(module.DEFAULT_TAXONOMY)
        domains = list(module.iter_domains(anchors))
        self.assertEqual(100000, len(domains))
        self.assertEqual(100000, len({item["id"] for item in domains}))
        self.assertEqual(100000, len({item["titleAr"] for item in domains}))
        self.assertEqual(100000, len({item["stableKey"] for item in domains}))
        self.assertEqual(3, module.DRAWINGS_PER_DOMAIN)
        self.assertTrue(all(item["domainKind"] == "composite-learning-track" for item in domains))
        self.assertTrue(all(item["isIndependentSpecialty"] is False for item in domains))
        self.assertTrue(all(item["taxonomySource"].endswith("domain-taxonomy-200.json") for item in domains))
        self.assertTrue(all(len(item["visualizationExamplesAr"]) >= 6 for item in domains))
        self.assertTrue(all(item["visualizationProfileId"] == item["groupId"] for item in domains))
        self.assertTrue(all(item["specialtyScopeNoteAr"] for item in domains))
        self.assertEqual({f"G{i:02d}" for i in range(1, 21)}, {item["visualizationProfileId"] for item in domains})

    def test_small_generation_creates_sharded_metadata_and_three_svg_types(self):
        with tempfile.TemporaryDirectory() as folder:
            output = Path(folder)
            manifest = module.generate(output, module.DEFAULT_TAXONOMY, shard_size=7, limit=13)
            self.assertEqual(13, manifest["generatedDomains"])
            self.assertEqual(39, manifest["generatedDrawings"])
            self.assertEqual(2, manifest["shardCount"])
            self.assertEqual(39, len((output / "domain-index.jsonl").read_text(encoding="utf-8").splitlines()))
            catalog_lines = (output / "domain-catalog.jsonl").read_text(encoding="utf-8").splitlines()
            self.assertEqual(13, len(catalog_lines))
            catalog_records = [json.loads(line) for line in catalog_lines]
            self.assertEqual(13, len({record["id"] for record in catalog_records}))
            self.assertTrue(all(record["domainKind"] == "composite-learning-track" for record in catalog_records))
            self.assertTrue(all(len(record["visualizationExamplesAr"]) >= 6 for record in catalog_records))
            zips = sorted(output.glob("domains-*.zip"))
            self.assertEqual(2, len(zips))
            for path in zips:
                with zipfile.ZipFile(path) as archive:
                    names = archive.namelist()
                    svg = [name for name in names if name.endswith(".svg")]
                    metadata = [name for name in names if name.endswith("domain.json")]
                    self.assertEqual(len(metadata) * 3, len(svg))
                    self.assertEqual(1, len([name for name in names if name.endswith("shard-manifest.json")]))
                    board_count = 0
                    for name in svg:
                        payload = archive.read(name).decode("utf-8")
                        self.assertIn("<svg", payload)
                        self.assertIn("يلزم تدقيق خبير المجال", payload)
                        self.assertIn("visualizationProfileId", payload)
                        if "specialty-profile-board" in payload:
                            board_count += 1
                            self.assertIn("ستة أنواع من الرسومات المقترحة", payload)
                    self.assertEqual(len(metadata), board_count)


if __name__ == "__main__":
    unittest.main()
