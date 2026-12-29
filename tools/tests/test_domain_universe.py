import importlib.util
import json
import tempfile
import unittest
import zipfile
from xml.etree import ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SCRIPT = ROOT / "tools" / "generate_domain_universe.py"
SPEC = importlib.util.spec_from_file_location("domain_universe", SCRIPT)
module = importlib.util.module_from_spec(SPEC)
assert SPEC and SPEC.loader
SPEC.loader.exec_module(module)


class DomainUniverseTests(unittest.TestCase):
    def test_262500_composite_tracks_and_unique_names(self):
        anchors = module.load_anchors(module.DEFAULT_TAXONOMY)
        domains = list(module.iter_domains(anchors))
        self.assertEqual(262500, len(domains))
        self.assertEqual(262500, len({item["id"] for item in domains}))
        self.assertEqual(262500, len({item["titleAr"] for item in domains}))
        self.assertEqual(262500, len({item["stableKey"] for item in domains}))
        self.assertEqual(525, len(anchors))
        self.assertEqual(10, module.DRAWINGS_PER_DOMAIN)
        self.assertTrue(all(item["domainKind"] == "composite-learning-track" for item in domains))
        self.assertTrue(all(item["isIndependentSpecialty"] is False for item in domains))
        self.assertTrue(all("domain-taxonomy-200.json" in item["taxonomySource"] for item in domains))
        self.assertTrue(all(len(item["visualizationExamplesAr"]) >= 6 for item in domains))
        self.assertTrue(all(item["visualizationProfileId"] == item["groupId"] for item in domains))
        self.assertTrue(all(item["specialtyScopeNoteAr"] for item in domains))
        self.assertEqual({f"G{i:02d}" for i in range(1, 21)}, {item["visualizationProfileId"] for item in domains})

    def test_every_added_subject_area_is_a_distinct_specialty_anchor(self):
        anchors = module.load_anchors(module.DEFAULT_TAXONOMY)
        by_id = {item["id"]: item for item in anchors}
        self.assertEqual(525, len(by_id))
        self.assertIn("D525", by_id)
        supplemental = [item for item in anchors if item["id"] >= "D366"]
        self.assertEqual(160, len(supplemental))
        self.assertEqual(20, len({item["groupId"] for item in supplemental}))
        self.assertEqual(20, len({item["visualizationProfileId"] for item in supplemental}))
        new_hundred = [item for item in supplemental if item["id"] >= "D426"]
        self.assertEqual(100, len(new_hundred))
        self.assertEqual(20, len({item["groupId"] for item in new_hundred}))
        self.assertTrue(all(sum(item["groupId"] == group for item in new_hundred) == 5
                            for group in {item["groupId"] for item in new_hundred}))
        self.assertEqual(20, len({item["groupId"] for item in anchors}))

    def test_small_generation_creates_sharded_metadata_and_ten_svg_types(self):
        with tempfile.TemporaryDirectory() as folder:
            output = Path(folder)
            manifest = module.generate(output, module.DEFAULT_TAXONOMY, shard_size=7, limit=13)
            self.assertEqual(13, manifest["generatedDomains"])
            self.assertEqual(130, manifest["generatedDrawings"])
            self.assertEqual(2, manifest["shardCount"])
            self.assertEqual(130, len((output / "domain-index.jsonl").read_text(encoding="utf-8").splitlines()))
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
                    self.assertEqual("shard-manifest.json", names[0])
                    svg = [name for name in names if name.endswith(".svg")]
                    metadata = [name for name in names if name.endswith("domain.json")]
                    self.assertEqual(len(metadata) * 10, len(svg))
                    self.assertEqual(1, len([name for name in names if name.endswith("shard-manifest.json")]))
                    schematic_count = 0
                    for name in svg:
                        payload = archive.read(name).decode("utf-8")
                        self.assertIn("<svg", payload)
                        self.assertIn("يلزم تدقيق خبير المجال", payload)
                        self.assertIn("visualizationProfileId", payload)
                        if name.endswith("-1.svg"):
                            schematic_count += 1
                            self.assertIn("مخطط تخصصي تعليمي أولي", payload)
                            self.assertIn("لا يُستخدم للتنفيذ أو التشخيص", payload)
                    self.assertEqual(len(metadata), schematic_count)

    def test_specialty_svg_is_well_formed_and_contains_profile_metadata(self):
        anchors = module.load_anchors(module.DEFAULT_TAXONOMY)
        samples = {}
        for domain in module.iter_domains(anchors):
            samples.setdefault(domain["groupId"], domain)
            if len(samples) == 20:
                break

        self.assertEqual(20, len(samples))
        for profile_id, domain in samples.items():
            payload = module.svg_diagram(domain, 1)
            root = ET.fromstring(payload)
            self.assertTrue(root.tag.endswith("svg"))
            self.assertEqual("0 0 1280 720", root.attrib.get("viewBox"))
            metadata = root.find("{http://www.w3.org/2000/svg}metadata")
            self.assertIsNotNone(metadata)
            meta = json.loads(metadata.text)
            self.assertEqual(profile_id, meta["visualizationProfileId"])
            self.assertEqual("labeled-diagram", meta["drawingType"])
            self.assertEqual("illustrative-needs-expert-review", meta["reviewStatus"])

    def test_every_specialty_emits_all_ten_well_formed_visual_types(self):
        anchors = module.load_anchors(module.DEFAULT_TAXONOMY)
        samples = {}
        for domain in module.iter_domains(anchors):
            samples.setdefault(domain["visualizationProfileId"], domain)
            if len(samples) == 20:
                break

        for profile_id, domain in samples.items():
            self.assertEqual(module.DRAWING_TYPES, domain["visualizationPlan"])
            for variant, expected_type in enumerate(module.DRAWING_TYPES, start=1):
                root = ET.fromstring(module.svg_diagram(domain, variant))
                metadata = root.find("{http://www.w3.org/2000/svg}metadata")
                self.assertIsNotNone(metadata)
                meta = json.loads(metadata.text)
                self.assertEqual(profile_id, meta["visualizationProfileId"])
                self.assertEqual(expected_type, meta["drawingType"])
                self.assertEqual(variant, meta["drawingVariant"])
                self.assertEqual("illustrative-needs-expert-review", meta["reviewStatus"])

    def test_twenty_profiles_produce_distinct_specialty_schematics(self):
        outputs = []
        for number in range(1, 21):
            sample = {
                "visualizationProfileId": f"G{number:02d}",
                "anchorTitleAr": f"تخصص تجريبي {number}",
                "context": {"titleAr": "تطبيق تعليمي"},
            }
            schematic = module.specialty_schematic(sample, "#315f9b")
            self.assertTrue(schematic)
            joined = "".join(schematic)
            self.assertIn("<", joined)
            outputs.append(joined)
        self.assertEqual(20, len(set(outputs)))


if __name__ == "__main__":
    unittest.main()
