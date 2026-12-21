"""Run the new-work hook as Claude Code does and check the route it gives each new card (issue 599)."""

import json
import re
import subprocess
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
HOOK = ROOT / ".claude" / "hooks" / "route-new-work.ps1"
TRIGGERS = ('{"prompt":"根据脚手架，做一个小工具"}', '{"prompt":"per the scaffold, add a small tool"}')
RETIRED = ("task-loop", "R1–R5", "R1-R5", "task.ps1")


def run_hook(prompt):
    result = subprocess.run(["pwsh", "-NoProfile", "-File", str(HOOK)], input=prompt.encode("utf-8"),
                            capture_output=True, timeout=120)
    return result.returncode, result.stdout.decode("utf-8")


class NewWorkRoute(unittest.TestCase):
    def test_route_follows_project_configuration(self):
        config = json.loads((ROOT / "aidlc.config.json").read_text(encoding="utf-8"))
        for prompt in TRIGGERS:
            with self.subTest(prompt=prompt):
                code, out = run_hook(prompt)
                self.assertEqual(code, 0, out)
                self.assertIn("[route-new-work]", out)
                for tier in ("T0", "T1"):
                    line = [text for text in out.splitlines() if re.match(rf"\s*·\s*{tier}\b", text)]
                    self.assertEqual(len(line), 1, out)
                    self.assertIn("aidlc goal new", line[0])
                line = [text for text in out.splitlines() if "Tier S" in text and "scaffold-core" in text]
                self.assertEqual(len(line), 1, out)
                self.assertIn(".claude/skills/aidlc-loop/SKILL.md", line[0])
                self.assertRegex(line[0], rf"shipPath={re.escape(config['shipPath'])}(?![\w-])")
                for word in RETIRED:
                    self.assertNotIn(word, out)

    def test_prompt_without_trigger_gets_no_text(self):
        self.assertEqual(run_hook('{"prompt":"what does this repo do?"}'), (0, ""))


def lines_with(path, *words):
    text = (ROOT / path).read_text(encoding="utf-8").replace("\\", "/")
    return [line for line in text.splitlines() if all(word in line for word in words)]


class ActiveEntryPoints(unittest.TestCase):
    def setUp(self):
        self.config = json.loads((ROOT / "aidlc.config.json").read_text(encoding="utf-8"))

    def test_loop_guides_keep_tier_s_cards_in_the_loop(self):
        for guide in (".claude/skills/aidlc-loop/arc.md", ".claude/skills/aidlc-loop/card-loop.md"):
            with self.subTest(guide=guide):
                self.assertEqual(lines_with(guide, "task-loop"), [])
                text = " ".join((ROOT / guide).read_text(encoding="utf-8").split())
                self.assertTrue(re.search(r"Tier S / scaffold-core [^.]*\bshipPath\b", text), guide)

    def test_card_guide_ships_through_card_next(self):
        # aidlc card ship runs the scaffold phase only; on the github ship path aidlc card next performs SHIP.
        guide = ".claude/skills/aidlc-loop/card-loop.md"
        self.assertEqual(lines_with(guide, "aidlc card ship"), [])
        text = " ".join((ROOT / guide).read_text(encoding="utf-8").split())
        ship = re.escape(f"`shipPath={self.config['shipPath']}`, advance SHIP with `aidlc card next <id>`")
        self.assertTrue(re.search(ship, text), guide)

    def test_r3_entry_points_follow_the_review_policy(self):
        # formalReview is set, so R3 runs through aidlc review r3; reviewPolicyVersion names the policy file.
        self.assertTrue(self.config["formalReview"]["command"])
        policy = self.config["reviewPolicyVersion"].split("@")[0]
        for path in ("AGENTS.md", "CLAUDE.md"):
            with self.subTest(path=path):
                self.assertTrue(lines_with(path, "aidlc review r3", "formalReview", policy), path)
        for retired in ("scripts/review.ps1", "QUALITY-RUBRIC"):
            self.assertEqual(lines_with("AGENTS.md", retired), [])

    def test_claude_md_sends_tier_s_cards_to_the_ship_path(self):
        line = lines_with("CLAUDE.md", "- **Tier S and scaffold-core cards**")
        self.assertEqual(len(line), 1)
        self.assertNotIn("task-loop", line[0])
        self.assertIn(f"`{self.config['shipPath']}`", line[0])

    def test_specs_readme_runs_cards_through_aidlc(self):
        text = (ROOT / "specs" / "README.md").read_text(encoding="utf-8")
        row = [line for line in text.splitlines() if line.startswith("| `dod_command` |")]
        self.assertEqual(len(row), 1)
        self.assertIn("aidlc card attempt", row[0])
        self.assertNotIn("task.ps1", row[0])
        section = re.search(r"^## 一张卡的生命周期.*?(?=^## |\Z)", text, re.M | re.S)
        self.assertIsNotNone(section)
        lines = section[0].splitlines()
        self.assertEqual([line for line in lines if line.lstrip().startswith("task.ps1")], [])
        self.assertEqual([line for line in lines if "aidlc card ship" in line], [])
        ship = f"shipPath={self.config['shipPath']}"
        self.assertTrue([line for line in lines if line.startswith("aidlc card next") and ship in line], ship)
        for command in ("aidlc goal new", "aidlc card next", "aidlc review r3", "aidlc card close"):
            self.assertTrue([line for line in lines if line.startswith(command)], command)
