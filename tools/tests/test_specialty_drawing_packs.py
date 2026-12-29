import importlib.util
import json
import tempfile
import unittest
import zipfile
from pathlib import Path
from xml.etree import ElementTree as ET

ROOT = Path(__file__).resolve().parents[2]
SCRIPT = ROOT / "tools" / "generate_specialty_drawing_packs.py"
SPEC = importlib.util.spec_from_file_location("specialty_drawing_packs", SCRIPT)
module = importlib.util.module_from_spec(SPEC)
assert SPEC and SPEC.loader
SPEC.loader.exec_module(module)


class SpecialtyDrawingPackTests(unittest.TestCase):
    def test_all_525_specialties_have_ten_stage_bands_and_one_hundred_drawings(self):
        specialties, stages = module.load_inputs(module.DEFAULT_TAXONOMY, module.DEFAULT_STAGES)
        self.assertEqual(525, len(specialties))
        self.assertEqual(10, len(stages))
        self.assertEqual(10, len(module.DRAWING_TYPES))
        self.assertEqual(100, module.DRAWINGS_PER_SPECIALTY)
        self.assertEqual(525, len({item["id"] for item in specialties}))

    def test_catalog_expands_forty_families_into_165_subspecialties(self):
        from tools.build_specialty_taxonomy import build_taxonomy
        taxonomy = build_taxonomy(ROOT)
        self.assertEqual(525, taxonomy["domainCount"])
        self.assertEqual(525, len(taxonomy["domains"]))
        derived = [item for item in taxonomy["domains"] if "D201" <= item["id"] <= "D365"]
        self.assertEqual(165, len(derived))
        for item in derived:
            self.assertEqual(10, len(item["competencyFocusesAr"]))
            self.assertEqual(3, len(item["subdomains"]))
            self.assertEqual(6, len(item["visualizationExamplesAr"]))
            self.assertTrue(all(item["titleAr"] in example for example in item["visualizationExamplesAr"]))
            self.assertEqual(10, len(set(module.topic_seeds(item))))

    def test_160_supplemental_specialties_are_unique_and_topic_complete(self):
        from tools.build_specialty_taxonomy import build_taxonomy
        taxonomy = build_taxonomy(ROOT)
        supplemental = [item for item in taxonomy["domains"] if item["id"] >= "D366"]
        self.assertEqual(160, len(supplemental))
        self.assertEqual("D366", supplemental[0]["id"])
        self.assertEqual("D525", supplemental[-1]["id"])
        self.assertEqual(20, len({item["groupId"] for item in supplemental}))
        first_sixty = supplemental[:60]
        added_hundred = supplemental[60:]
        self.assertEqual("D425", first_sixty[-1]["id"])
        self.assertEqual("D426", added_hundred[0]["id"])
        self.assertEqual(100, len(added_hundred))
        self.assertEqual(
            {f"G{i:02d}": 5 for i in range(1, 21)},
            {group_id: sum(item["groupId"] == group_id for item in added_hundred) for group_id in {item["groupId"] for item in added_hundred}},
        )
        for item in supplemental:
            self.assertEqual(3, len(item["subdomains"]))
            self.assertEqual(6, len(item["visualizationExamplesAr"]))
            self.assertEqual(10, len(module.topic_seeds(item)))
            self.assertEqual(10, len(set(module.topic_seeds(item))))

    def test_every_pack_contains_one_hundred_unique_valid_svg_drawings(self):
        with tempfile.TemporaryDirectory() as folder:
            out = Path(folder) / "packs"
            manifest = module.generate(out, limit=3)
            self.assertEqual(3, manifest["generatedPacks"])
            self.assertEqual(300, manifest["generatedDrawings"])
            self.assertEqual(100, manifest["drawingsPerSpecialty"])
            catalog = json.loads((out / "specialty-catalog.json").read_text(encoding="utf-8"))
            self.assertEqual(3, len(catalog))
            index = [json.loads(line) for line in (out / "drawing-index.jsonl").read_text(encoding="utf-8").splitlines()]
            self.assertEqual(300, len(index))
            self.assertEqual(300, len({row["sha256"] for row in index}))
            for record in catalog:
                path = out / record["packFile"]
                with zipfile.ZipFile(path) as archive:
                    self.assertIsNone(archive.testzip())
                    manifest_entry = json.loads(archive.read("specialty-manifest.json"))
                    self.assertEqual(record["specialtyId"], manifest_entry["specialtyId"])
                    self.assertEqual(100, manifest_entry["drawingsPerSpecialty"])
                    names = [name for name in archive.namelist() if name.endswith(".svg")]
                    self.assertEqual(100, len(names))
                    types = set()
                    stages = set()
                    hashes = set()
                    for name in names:
                        payload = archive.read(name)
                        root = ET.fromstring(payload)
                        self.assertTrue(root.tag.endswith("svg"))
                        metadata = root.find("{http://www.w3.org/2000/svg}metadata")
                        self.assertIsNotNone(metadata)
                        meta = json.loads(metadata.text)
                        self.assertEqual(record["specialtyId"], meta["specialtyId"])
                        self.assertEqual("illustrative-needs-expert-review", meta["reviewStatus"])
                        types.add(meta["drawingType"])
                        stages.add(meta["stageId"])
                        hashes.add(__import__("hashlib").sha256(payload).hexdigest())
                    self.assertEqual(set(module.DRAWING_TYPES), types)
                    self.assertEqual(10, len(stages))
                    self.assertEqual(100, len(hashes))

    def test_master_archive_contains_every_specialty_pack(self):
        with tempfile.TemporaryDirectory() as folder:
            output = Path(folder) / "library"
            result = module.generate(output, limit=3)
            self.assertEqual("specialty-drawing-library.zip", result["masterArchive"])
            with zipfile.ZipFile(output / result["masterArchive"]) as master:
                self.assertIsNone(master.testzip())
                library_manifest = json.loads(master.read("library-manifest.json"))
                self.assertEqual(3, library_manifest["generatedPacks"])
                self.assertEqual("scrip-specialty-drawing-library", library_manifest["libraryType"])
                self.assertIn("specialties/D001.zip", master.namelist())
                nested = master.read("specialties/D001.zip")
                import io
                with zipfile.ZipFile(io.BytesIO(nested)) as pack:
                    self.assertIsNone(pack.testzip())
                    self.assertEqual(100, len([name for name in pack.namelist() if name.endswith(".svg")]))

    def test_each_school_grade_is_present_in_stage_metadata(self):
        _, stages = module.load_inputs(module.DEFAULT_TAXONOMY, module.DEFAULT_STAGES)
        grades = {code for stage in stages for code in stage.get("gradeCodes", [])}
        self.assertEqual({f"G{i:02d}" for i in range(1, 13)}, grades)
        self.assertIn("early-childhood", {stage["id"] for stage in stages})
        self.assertIn("university-undergraduate", {stage["id"] for stage in stages})
        self.assertIn("vocational-foundation", {stage["id"] for stage in stages})
        self.assertIn("professional-continuing", {stage["id"] for stage in stages})


if __name__ == "__main__":
    unittest.main()
