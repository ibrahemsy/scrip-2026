import importlib.util
import json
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


class MediaArchiveGeneratorTests(unittest.TestCase):
    def test_one_track_creates_all_17_media_types_and_manifest(self):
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

            with zipfile.ZipFile(output) as archive:
                self.assertIsNone(archive.testzip())
                names = archive.namelist()
                self.assertEqual(18, len(names))
                self.assertEqual("manifest.json", names[-1])
                self.assertEqual(8, sum(name.endswith(".svg") for name in names))
                self.assertEqual(3, sum(name.endswith(".glb") for name in names))
                self.assertEqual(6, sum(name.endswith(".html") for name in names))
                manifest = json.loads(archive.read("manifest.json"))
                self.assertEqual(17, manifest["totalMediaFiles"])
                glb_name = next(name for name in names if name.endswith(".glb"))
                self.assertEqual(b"glTF", archive.read(glb_name)[:4])

            verified = media.verify_archive(output, expected_tracks=1)
            self.assertEqual("verified", verified["status"])

    def test_family_filter_generates_only_that_familys_tracks(self):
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


if __name__ == "__main__":
    unittest.main()
