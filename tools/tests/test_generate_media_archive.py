import importlib.util
import json
import struct
import tempfile
import unittest
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SCRIPT = ROOT / "tools" / "generate_media_archive.py"
SPEC = importlib.util.spec_from_file_location("generate_media_archive", SCRIPT)
media = importlib.util.module_from_spec(SPEC)
assert SPEC and SPEC.loader
SPEC.loader.exec_module(media)


def read_glb_document(blob):
    magic, version, total = struct.unpack("<III", blob[:12])
    json_length, json_type = struct.unpack("<II", blob[12:20])
    assert magic == 0x46546C67
    assert version == 2
    assert total == len(blob)
    assert json_type == 0x4E4F534A
    return json.loads(blob[20:20 + json_length].decode("utf-8"))


class MediaArchiveGeneratorTests(unittest.TestCase):
    def test_one_track_creates_richer_media_and_browsable_package(self):
        with tempfile.TemporaryDirectory() as folder:
            output = Path(folder) / "sample.zip"
            result = media.generate_archive(
                ROOT / "assets" / "education-domains", output, limit=1
            )

            self.assertEqual(1, result["tracks"])
            self.assertEqual(8, result["mediaFiles"]["drawings"])
            self.assertEqual(3, result["mediaFiles"]["models3d"])
            self.assertEqual(3, result["mediaFiles"]["animations"])
            self.assertEqual(3, result["mediaFiles"]["simulations"])
            self.assertEqual(17, result["totalMediaFiles"])
            self.assertEqual(1, result["supportFiles"]["trackMetadataJson"])
            self.assertEqual(1, result["supportFiles"]["trackIndexHtml"])
            self.assertEqual(1, result["supportFiles"]["catalogIndexJson"])
            self.assertEqual(1, result["supportFiles"]["catalogViewerHtml"])
            self.assertEqual(1, result["supportFiles"]["fileIndexJsonl"])
            self.assertEqual(24, result["totalArchiveEntries"])

            with zipfile.ZipFile(output) as archive:
                self.assertIsNone(archive.testzip())
                names = archive.namelist()
                self.assertEqual(24, len(names))
                self.assertEqual("manifest.json", names[-1])
                self.assertEqual(8, sum(name.endswith(".svg") for name in names))
                self.assertEqual(3, sum(name.endswith(".glb") for name in names))
                self.assertEqual(6, sum(name.endswith(".html") and
                                         ("/animations/" in name or "/simulations/" in name)
                                         for name in names))

                self.assertIn("01-medicine/01-001/track.json", names)
                self.assertIn("01-medicine/01-001/index.html", names)
                self.assertIn("catalog-index.json", names)
                self.assertIn("index.html", names)
                self.assertIn("README_AR.md", names)
                self.assertIn("file-index.jsonl", names)

                manifest = json.loads(archive.read("manifest.json"))
                self.assertEqual(17, manifest["totalMediaFiles"])
                self.assertEqual(6, manifest["totalSupportFiles"])
                self.assertEqual(24, manifest["totalArchiveEntries"])
                self.assertEqual(22, manifest["assetIndex"]["entries"])

                viewer = archive.read("index.html").decode("utf-8")
                self.assertIn("ابحث بالعربية", viewer)
                self.assertIn("01-001", viewer)
                track_page = archive.read("01-medicine/01-001/index.html").decode("utf-8")
                self.assertIn('href="drawings/', track_page)
                self.assertIn("الأنيميشن", track_page)

                track_json = json.loads(archive.read("01-medicine/01-001/track.json"))
                self.assertEqual("01-001", track_json["id"])
                self.assertEqual(8, len(track_json["media"]["drawings"]))

                model_names = [name for name in names if name.endswith(".glb")]
                shape_names = set()
                for model_name in model_names:
                    document = read_glb_document(archive.read(model_name))
                    primitive = document["meshes"][0]["primitives"][0]
                    self.assertIn("NORMAL", primitive["attributes"])
                    self.assertIn("POSITION", primitive["attributes"])
                    shape_names.add(document["asset"]["extras"]["shape"])
                self.assertEqual(3, len(shape_names))

                animation_name = next(name for name in names if "/animations/" in name)
                animation = archive.read(animation_name).decode("utf-8")
                self.assertIn("السابق", animation)
                self.assertIn("التالي", animation)
                self.assertNotIn("https://", animation)

                simulation_name = next(name for name in names if "/simulations/" in name)
                simulation = archive.read(simulation_name).decode("utf-8")
                self.assertIn("aria-live", simulation)
                self.assertNotIn("https://", simulation)

                file_index = archive.read("file-index.jsonl").decode("utf-8").splitlines()
                self.assertEqual(22, len(file_index))
                first_record = json.loads(file_index[0])
                self.assertEqual(64, len(first_record["sha256"]))

            verified = media.verify_archive(output, expected_tracks=1)
            self.assertEqual("verified", verified["status"])
            self.assertEqual(3, verified["glbFilesChecked"])
            self.assertEqual(24, verified["totalArchiveEntries"])

    def test_family_filter_generates_only_selected_tracks_and_indexes_them(self):
        with tempfile.TemporaryDirectory() as folder:
            output = Path(folder) / "family.zip"
            result = media.generate_archive(
                ROOT / "assets" / "education-domains",
                output,
                family="01-medicine",
                limit=2,
            )
            self.assertEqual(2, result["tracks"])
            self.assertEqual(34, result["totalMediaFiles"])
            self.assertEqual(2, result["supportFiles"]["trackMetadataJson"])
            self.assertEqual(2, result["supportFiles"]["trackIndexHtml"])
            self.assertEqual(43, result["totalArchiveEntries"])
            self.assertEqual("verified", media.verify_archive(output)["status"])

    def test_unknown_family_is_rejected(self):
        with self.assertRaises(ValueError):
            list(media.iter_tracks(ROOT / "assets" / "education-domains", "not-a-family"))


if __name__ == "__main__":
    unittest.main()
