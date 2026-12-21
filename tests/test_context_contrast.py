"""Run scripts/check-contrast.py on context/DESIGN.md and on copies that each differ by one edit (issue 602)."""

import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
CHECKER = ROOT / "scripts" / "check-contrast.py"
DESIGN = (ROOT / "context" / "DESIGN.md").read_text(encoding="utf-8")


class ContrastMetadata(unittest.TestCase):
    def check(self, *edits):
        text = DESIGN
        for old, new in zip(edits[::2], edits[1::2]):
            self.assertEqual(DESIGN.count(old), 1, old)
            text = text.replace(old, new)
        with tempfile.TemporaryDirectory() as temp:
            path = Path(temp) / "DESIGN.md"
            path.write_text(text, encoding="utf-8")
            return subprocess.run([sys.executable, "-B", str(CHECKER), str(path)], capture_output=True, encoding="utf-8")

    def rejects(self, line, *edits):
        result = self.check(*edits)
        self.assertEqual(result.returncode, 1, result)
        self.assertIn(line, result.stderr.splitlines())
        self.assertRegex(result.stdout, r"^Checked \d+ bindings, [1-9]\d* contrast findings\.$")

    def test_design_metadata_passes(self):
        result = self.check()
        self.assertEqual((result.returncode, result.stderr), (0, ""), result)
        self.assertRegex(result.stdout, r"^Checked \d+ bindings, 0 contrast findings\.$")
        last = self.check('  onCameraScrim: "#FFFFFF"\n', '  onCameraScrim: "#FFFFFF"\n---\n')
        self.assertEqual((last.returncode, last.stderr), (0, ""), last)

    def test_missing_metadata_block(self):
        missing = self.check("### CI contrast gate metadata", "### Contrast metadata")
        self.assertEqual(missing.returncode, 1, missing)
        self.assertIn("no CI contrast gate metadata block", missing.stderr)

    def test_value_matches_its_light_dark_or_camera_token(self):
        self.rejects("VALUE_MISMATCH light.on-surface-variant|light.surface value #44504C != #44504B",
                     '"light.on-surface-variant","value":"#44504B"', '"light.on-surface-variant","value":"#44504C"')
        self.rejects("VALUE_MISMATCH dark.on-error|dark.error value #690005 != #690006",
                     '  on-error: "#690005"', '  on-error: "#690006"')
        self.rejects("VALUE_MISMATCH camera.on-scrim|camera.scrim-over-white backgroundValue #5C5C5C != #707070",
                     'cameraScrim: "#000000"', 'cameraScrim: "#202020"')
        self.rejects("VALUE_MISMATCH camera.on-scrim|camera.scrim-over-white backgroundValue #5C5C5C != #232323",
                     "0.64, #FFFFFF", "0.9, #FFFFFF", "cameraScrimOpacity: 0.64", "cameraScrimOpacity: 0.9",
                     'cameraScrim: "#000000"', 'cameraScrim: "#0A0A0A"')

    def test_token_resolves_to_a_hex_value(self):
        self.rejects("UNRESOLVED_TOKEN light.on-primery|light.primary light.on-primery",
                     '"foreground":"light.on-primary","value"', '"foreground":"light.on-primery","value"')
        self.rejects("UNRESOLVED_TOKEN camera.on-scrim|camera.scrim-over-white camera.scrim-over-white",
                     "cameraScrimOpacity: 0.64", "cameraScrimOpacity: 0.5")
        self.rejects("UNRESOLVED_TOKEN camera.on-scrim|camera.scrim-over-white camera.scrim-over-white",
                     'cameraScrim: "#000000"', 'cameraScrim: "#000"')
        self.rejects("UNRESOLVED_TOKEN camera.on-scrim|camera.scrim-over-white camera.scrim-over-white",
                     "cameraScrimOpacity: 0.64", "cameraScrimOpacity: invalid")
        self.rejects("UNRESOLVED_TOKEN light.on-primary|light.primary light.on-primary",
                     '  on-primary: "#FFFFFF"', '  on-primary:  |\n    "#FFFFFF"')
        self.rejects("UNRESOLVED_TOKEN light.on-primary|light.primary light.on-primary",
                     '  on-primary: "#FFFFFF"', '  on-primary:  {}')
        self.rejects("INVALID_HEX light.on-primary|light.primary light.on-primary #FFF",
                     '  on-primary: "#FFFFFF"', '  on-primary: "#FFF"')
