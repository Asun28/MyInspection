"""Run scripts/check-contrast.py on context/DESIGN.md and on copies that each differ by one edit (issue 602)."""

import re
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
CHECKER = ROOT / "scripts" / "check-contrast.py"
DESIGN = (ROOT / "context" / "DESIGN.md").read_text(encoding="utf-8")
THEME = (ROOT / "android/app/src/main/kotlin/nz/myinspection/app/ui/theme/FieldLedgerTheme.kt").read_text(encoding="utf-8")


class ContrastMetadata(unittest.TestCase):
    def check(self, *edits, theme=()):
        text, kotlin = DESIGN, THEME
        for old, new in zip(edits[::2], edits[1::2]):
            self.assertEqual(DESIGN.count(old), 1, old)
            text = text.replace(old, new)
        for old, new in zip(theme[::2], theme[1::2]):
            self.assertEqual(THEME.count(old), 1, old)
            kotlin = kotlin.replace(old, new)
        with tempfile.TemporaryDirectory() as temp:
            path, compose = Path(temp) / "DESIGN.md", Path(temp) / "FieldLedgerTheme.kt"
            path.write_text(text, encoding="utf-8")
            compose.write_text(kotlin, encoding="utf-8")
            paths = [str(path)] + [str(compose)] * bool(theme)  # The tracked theme unless the test edits it.
            return subprocess.run([sys.executable, "-B", str(CHECKER), *paths], capture_output=True, encoding="utf-8")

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
        for form in ('  |\n    "#FFFFFF"', '  {}', ' {}', ' "#FFFFFF\n    "', ' "#FFFFFF', ' FFFFFF\n    x', ' #FFFFFF', " '#FFFFFF'"):
            self.rejects("UNRESOLVED_TOKEN light.on-primary|light.primary light.on-primary",
                         '  on-primary: "#FFFFFF"', '  on-primary:' + form)
        self.rejects("INVALID_HEX light.on-primary|light.primary light.on-primary #FFF",
                     '  on-primary: "#FFFFFF"', '  on-primary: "#FFF"')

    def on_primary_gives(self, form, *lines):
        # The light on-primary token takes the form, and the checker reports exactly these lines.
        result = self.check('  on-primary: "#FFFFFF"', '  on-primary:' + form)
        self.assertEqual((result.returncode, result.stderr.splitlines()), (1, list(lines)), result)
        self.assertRegex(result.stdout, rf"^Checked \d+ bindings, {len(lines)} contrast findings\.$")

    def test_blank_line_inside_a_namespace(self):
        # Issue 680, F2: a blank line neither ends a namespace nor hides the continuation of a scalar.
        for form in (' FFFFFF\n\n    x', ' "#FFFFFF"\n  \n    x', ' FFFFFF\n \n    x'):
            self.on_primary_gives(form, "UNRESOLVED_TOKEN light.on-primary|light.primary light.on-primary",
                                  "UNRESOLVED_TOKEN light.primary|light.on-primary light.on-primary")
        blank = self.check('  on-primary: "#FFFFFF"\n', '  on-primary: "#FFFFFF"\n\n \n  \n')
        self.assertEqual((blank.returncode, blank.stderr), (0, ""), blank)

    def test_empty_quoted_scalar_is_invalid_hex(self):
        # Issue 680, F9 and F10: "" is a supported one-line scalar whose value is empty.
        self.on_primary_gives(' ""', "INVALID_HEX light.on-primary|light.primary light.on-primary ",
                              "INVALID_HEX light.primary|light.on-primary light.on-primary ")

    def test_ratio_under_the_minimum(self):
        passes = self.check('"usage":"text-icon","minRatio":4.5', '"usage":"text-icon","minRatio":6.68')
        self.assertEqual((passes.returncode, passes.stderr), (0, ""), passes)
        self.rejects("CONTRAST_RATIO camera.on-scrim|camera.scrim-over-white 6.6869 < 6.69",
                     '"usage":"text-icon","minRatio":4.5', '"usage":"text-icon","minRatio":6.69')
        self.rejects("CONTRAST_RATIO light.outline|light.outline-variant 2.6516 < 3.0",
                     '"light.outline","value":"#6F7C76","background":"light.surface","backgroundValue":"#F7F9F7"',
                     '"light.outline","value":"#6F7C76","background":"light.outline-variant","backgroundValue":"#C3CCC7"')
        mismatch = self.check('"value":"#FFFFFF","background":"camera.scrim-over-white"',
                              '"value":"#5C5C5C","background":"camera.scrim-over-white"')
        self.assertEqual(mismatch.stderr.splitlines(),
                         ["VALUE_MISMATCH camera.on-scrim|camera.scrim-over-white value #5C5C5C != #FFFFFF"], mismatch)

    def test_essential_pair_is_not_decorative(self):
        self.rejects("INVALID_CLASSIFICATION light.outline-variant|light.surface",
                     '"backgroundValue":"#F7F9F7","usage":"decorative","minRatio":0.0,"essential":false',
                     '"backgroundValue":"#F7F9F7","usage":"decorative","minRatio":0.0,"essential":true')

    def test_pure_color_needs_the_allowlist(self):
        self.rejects("PURE_COLOR_USE light.on-error #FFFFFF", '"light.on-error", ', "")
        self.rejects("PURE_COLOR_USE camera.scrim #000000", '"camera.scrim", ', "")
        self.rejects("PURE_COLOR_USE dark.scrim-white #ffffff", "\ndark-colors:\n", '\ndark-colors:\n  scrim-white: "#ffffff"\n')

    def theme_gives(self, lines, *edits, theme=()):
        # The edited copies give exit 1 and exactly these finding lines.
        result = self.check(*edits, theme=theme)
        self.assertEqual((result.returncode, result.stderr.splitlines()), (1, lines), result)
        self.assertRegex(result.stdout, rf"^Checked \d+ bindings, {len(lines)} contrast findings\.$")

    def test_compose_theme_holds_each_color_token(self):
        self.theme_gives(["THEME_OFF_PALETTE dark.onPrimary #003731", "THEME_MISMATCH dark.on-primary #003731 != #003730"],
                         theme=("onPrimary = Color(0xFF003730)", "onPrimary = Color(0xFF003731)"))
        self.theme_gives(["THEME_MISMATCH light.privacy #241047 != #60458E",
                          "THEME_MISMATCH light.on-privacy-container #60458E != #241047"],
                         theme=("Color(0xFF241047), Color(0xFF60458E)", "Color(0xFF60458E), Color(0xFF241047)"))
        self.rejects("THEME_MISMATCH dark.on-error #690005 != #690006", '  on-error: "#690005"', '  on-error: "#690006"')

    def test_compose_theme_uses_only_token_values(self):
        self.theme_gives(["THEME_OFF_PALETTE light.ok #123456", "THEME_OFF_PALETTE dark.surfaceVariant #252B29"],
                         theme=("surfaceVariant = Color(0xFF26312D)", "surfaceVariant = Color(0xFF252B29)",
                                "Color(0xFF073B35), Color(0xFF0B5D52))", "Color(0xFF073B35), Color(0xFF123456))"))

    def test_token_without_a_readable_compose_value(self):
        # A token without a scheme slot (a status color is none) and an unread theme line fail closed.
        self.theme_gives(["THEME_UNMAPPED light.warning", "THEME_UNMAPPED light.ok"], '  on-privacy-container: "#241047"\n',
                         '  on-privacy-container: "#241047"\n  warning: "#8B5C00"\n  ok: "#C9ECE5"\n')
        # A chained call or accessor, another function, a second declaration or an open block comment leaves the light scheme unread.
        start, end = "val fieldLedgerLightColorScheme = lightColorScheme(\n", "    onErrorContainer = Color(0xFF410002),\n)\n"
        copy, other = "    .copy(primary = Color(0xFF123456))\n", "val fieldLedgerLightColorScheme = lightColorScheme(primary = Color(0xFF123456))\n"
        for edits in ((end, end + copy), (end, end + "\n" + copy), (end, end + "// tint\n" + copy),
                      (end, end + "get() = field.copy(primary = Color(0xFF123456))\n"), (start, start.replace("light", "tinted")),
                      (start, "/*\n" + start, end, end + "*/\n" + other),
                      (start, 'val note = """\n' + start, end, end + '\nval kept = 1"""\n' + other),
                      (start, "/*\n" + start, end, end + "\nval keptForReference = true */\n")):
            result = self.check(theme=edits)
            self.assertEqual((result.returncode, result.stderr.splitlines()[:2]),
                             (1, ["THEME_UNRESOLVED light fieldLedgerLightColorScheme", "THEME_UNMAPPED light.primary"]), result)
        self.theme_gives(["THEME_UNRESOLVED light surfaceBright = Color.White.copy(alpha = 0.5f),"],
                         theme=("surfaceBright = Color.White,", "surfaceBright = Color.White.copy(alpha = 0.5f),"))
        self.theme_gives(["THEME_UNRESOLVED light primary = Color(0x800B5D52),", "THEME_UNMAPPED light.primary"],
                         theme=("    primary = Color(0xFF0B5D52),", "    primary = Color(0x800B5D52),"))
        self.theme_gives(["THEME_UNRESOLVED dark privacy = FieldLedgerStatusColor(Color(0xFF48306D), content = Color(0xFFEADDFF), "
                          "rail = Color(0xFFD1BCFF)),", "THEME_UNMAPPED dark.privacy", "THEME_UNMAPPED dark.privacy-container",
                          "THEME_UNMAPPED dark.on-privacy-container"],
                         theme=("Color(0xFFEADDFF), Color(0xFFD1BCFF)", "content = Color(0xFFEADDFF), rail = Color(0xFFD1BCFF)"))

    def test_on_privacy_has_a_compose_slot(self):
        # Issue 695: the status colors line onPrivacy holds the on-privacy token. Another name, form or place is unread.
        self.theme_gives(["VALUE_MISMATCH light.on-privacy|light.privacy value #FFFFFF != #FFFFFE",
                          "THEME_MISMATCH light.on-privacy #FFFFFF != #FFFFFE"], '  on-privacy: "#FFFFFF"', '  on-privacy: "#FFFFFE"')
        self.theme_gives(["THEME_OFF_PALETTE dark.onPrivacy #35205B", "THEME_MISMATCH dark.on-privacy #35205B != #35205A"],
                         theme=("onPrivacy = Color(0xFF35205A)", "onPrivacy = Color(0xFF35205B)"))
        slot, primary = "    onPrivacy = Color.White,\n", "    primary = Color(0xFF0B5D52),\n"
        status = "onPrivacy = FieldLedgerStatusColor(Color.White, Color.White, Color.White),"
        for line, edits in (("onPrivate = Color.White,", (slot, slot.replace("onPrivacy", "onPrivate"))),
                            (status, (slot, f"    {status}\n")),
                            ("onPrivacy = Color.White,", (slot, "", primary, primary + slot))):
            self.theme_gives([f"THEME_UNRESOLVED light {line}", "THEME_UNMAPPED light.on-privacy"], theme=edits)

    def test_declared_pair_needs_one_binding(self):
        # Each foreground color field of a component needs a binding on its ground in both themes, and so does each
        # Compose status content on its container. A ground with a composite counts as that composite (issue 602).
        def drop(foreground, background):
            return next(line for line in DESIGN.splitlines(keepends=True)
                        if f'"foreground":"{foreground}",' in line and f'"background":"{background}",' in line), ""
        self.theme_gives(["MISSING_METADATA missing-evidence-strip.textColor light.on-tertiary|light.tertiary"],
                         *drop("light.on-tertiary", "light.tertiary"))
        self.theme_gives(["MISSING_METADATA inspection-item-card.boundaryColor dark.outline|dark.surface-container-low"],
                         *drop("dark.outline", "dark.surface-container-low"))
        self.theme_gives(["MISSING_METADATA compliance-block.textColor light.on-error-container|light.error-container",
                          "MISSING_METADATA light.critical #410002|#FFDAD5"], *drop("light.on-error-container", "light.error-container"))
        self.theme_gives(["MISSING_METADATA camera-shutter.textColor camera.on-scrim|light.on-primary",
                          "MISSING_METADATA camera-shutter.textColor camera.on-scrim|dark.on-primary"],
                         'textColor: "{colors.primary}"', 'textColor: "{interaction.onCameraScrim}"')
        self.theme_gives(["MISSING_METADATA light.ok #C9ECE5|#0B5D52", "MISSING_METADATA dark.notApplicable #BEC9C3|#26312D"],
                         theme=("Color(0xFFC9ECE5), Color(0xFF073B35)", "Color(0xFF0B5D52), Color(0xFFC9ECE5)",
                                "Color(0xFF26312D), Color(0xFFE0E8E4)", "Color(0xFF26312D), Color(0xFFBEC9C3)"))
        self.theme_gives(["MISSING_METADATA light.ok #073B35|#C9ECE5"],  # The background has the same value in the other theme.
                         '"background":"light.primary-container"', '"background":"dark.on-primary-container"')
        chip = '    backgroundColor: "{colors.privacy-container}"\n    textColor: "{colors.on-privacy-container}"\n'
        self.theme_gives(["MISSING_METADATA light.privacy light.on-privacy-container|light.privacy-container"],
                         chip, chip.replace("privacy", "secondary"), *drop("light.on-privacy-container", "light.privacy-container"))
        line = drop("light.on-primary", "light.primary")[0]
        self.theme_gives(["DUPLICATE_BINDING light.on-primary|light.primary"], line, line + line)
        for value, shown in (("123456", "123456"), ("null", "None")):  # A value that is no string keeps its finding line.
            self.theme_gives([f"VALUE_MISMATCH light.on-primary|light.primary value {shown} != #FFFFFF"],
                             '"foreground":"light.on-primary","value":"#FFFFFF"', f'"foreground":"light.on-primary","value":{value}')

    def test_component_color_it_cannot_expand(self):
        # A color field in another form or repeated, a foreground without its ground, or a color token in another field is a finding.
        strip = '    backgroundColor: "{colors.tertiary}"\n    textColor: "{colors.on-tertiary}"\n'
        for old, new, line in ((strip, strip.replace("{colors.on-tertiary}", "#FFFFFF"), 'textColor: "#FFFFFF"'),
                               (strip, strip.replace('"{colors.on-tertiary}"', "{colors.on-tertiary}"), "textColor: {colors.on-tertiary}"),
                               (strip, strip.replace("colors.on-tertiary", "typography.label-lg"), 'textColor: "{typography.label-lg}"'),
                               (strip, strip.replace("    textColor", "      textColor"), 'textColor: "{colors.on-tertiary}"'),
                               (strip, strip + '    iconTint: "{colors.on-tertiary}"\n', 'iconTint: "{colors.on-tertiary}"'),
                               (strip, strip + '    tint: "#352000" \u2265 3:1\n', 'tint: "#352000" \u2265 3:1'),
                               (strip, strip + '    textColor: "{colors.on-surface}"\n', 'textColor: "{colors.on-surface}"'),
                               (strip, strip.split("\n", 1)[1], "textColor"),
                               ('    boundaryAdjacentColor: "{colors.surface-container-low}"\n', "", "boundaryColor")):
            component = "inspection-item-card" if "boundary" in old else "missing-evidence-strip"
            self.theme_gives([f"PAIR_UNEXPANDED {component} {line}"], old, new)
        for header in ("  extra: # note", "  button-primary:"):  # Not a component header, or a repeated one.
            self.theme_gives(['PAIR_UNEXPANDED components textColor: "{colors.on-primary}"'],
                             "\n  button-secondary:\n", f'\n{header}\n    textColor: "{{colors.on-primary}}"\n  button-secondary:\n')
        missing = self.check("\ncomponents:\n", "\nparts:\n")
        self.assertEqual((missing.returncode, missing.stderr.strip()[-19:]), (1, "no components block"), missing)
        body = self.check("\n# Design System Truth Source", '\n    textColor: "#FFFFFF"\n# Design System Truth Source')
        self.assertEqual((body.returncode, body.stderr), (0, ""), body)  # A color line after the frontmatter declares nothing.
        after = self.check("CLOSED]\n---\n", 'CLOSED]\nExtra:\n  example:\n    textColor: "{colors.primary}"\n---\n')
        self.assertEqual((after.returncode, after.stderr), (0, ""), after)  # Any top-level key ends the components block.
        self.theme_gives(['PAIR_UNEXPANDED button-secondary tint: "#352000"'],  # A comment line does not end it.
                         "\n  button-secondary:\n", '\n# note: x\n  button-secondary:\n    tint: "#352000"\n')

    def test_design_names_each_finding_code(self):
        # The build gate pseudocode names exactly the codes that the checker writes, each a literal at the start of an f-string.
        written = set(re.findall(r'f"([A-Z_]+) ', CHECKER.read_text(encoding="utf-8")))
        self.assertIn("MISSING_METADATA", written)
        gate = re.search(r"^Build gate pseudocode:\n\n```text\n(.*?)^```$", DESIGN, re.M | re.S)
        self.assertEqual(set(re.findall(r"BUILD_FAIL\(([^)]*)\)", gate[1])), written)
