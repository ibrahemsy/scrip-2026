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
        self.assertEqual(2, module.DRAWINGS_PER_DOMAIN)
        self.assertTrue(all(item["domainKind"] == "composite-learning-track" for item in domains))
        self.assertTrue(all(item["isIndependentSpecialty"] is False for item in domains))
        self.assertTrue(all(item["taxonomySource"].endswith("domain-taxonomy-200.json") for item in domains))
        self.assertTrue(all(len(item["visualizationExamplesAr"]) >= 6 for item in domains))
        self.assertTrue(all(item["visualizationProfileId"] == item["groupId"] for item in domains))
        self.assertTrue(all(item["specialtyScopeNoteAr"] for item in domains))
        self.assertEqual({f"G{i:02d}" for i in range(1, 21)}, {item["visualizationProfileId"] for item in domains})

    def test_small_generation_creates_sharded_metadata_and_two_svgs(self):
        with tempfile.TemporaryDirectory() as folder:
            output = Path(folder)
            manifest = module.generate(output, module.DEFAULT_TAXONOMY, shard_size=7, limit=13)
            self.assertEqual(13, manifest["generatedDomains"])
            self.assertEqual(26, manifest["generatedDrawings"])
            self.assertEqual(2, manifest["shardCount"])
            self.assertEqual(26, len((output / "domain-index.jsonl").read_text(encoding="utf-8").splitlines()))
            zips = sorted(output.glob("domains-*.zip"))
            self.assertEqual(2, len(zips))
            for path in zips:
                with zipfile.ZipFile(path) as archive:
                    names = archive.namelist()
                    svg = [name for name in names if name.endswith(".svg")]
                    metadata = [name for name in names if name.endswith("domain.json")]
                    self.assertEqual(len(metadata) * 2, len(svg))
                    self.assertEqual(1, len([name for name in names if name.endswith("shard-manifest.json")]))
                    for name in svg:
                        payload = archive.read(name).decode("utf-8")
                        self.assertIn("<svg", payload)
                        self.assertIn("يلزم تدقيق خبير المجال", payload)
                        self.assertIn("visualizationProfileId", payload)


if __name__ == "__main__":
    unittest.main()
