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
