"""Check that the browser rules of the agents route to skills a clean checkout ships (issue 600)."""

import subprocess
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
DESIGN = ".claude/skills/frontend-design/SKILL.md"
BROWSER = ".claude/skills/webapp-testing/SKILL.md"
ROUTES = (".claude/agents/implementer.md", ".claude/agents/verifier.md", ".claude/skills/ui-verify/SKILL.md")


def read(path):
    return (ROOT / path).read_text(encoding="utf-8")


def tracked(path):
    return subprocess.run(["git", "ls-files", "--error-unmatch", "--", path], cwd=ROOT,
                          capture_output=True).returncode == 0


def item(path, head, anywhere=False):
    # The list item whose first line starts with (or holds) head, its indented continuation lines joined by spaces.
    # A missing item reads as empty text, so the caller's assertion fails on it.
    lines = read(path).splitlines()
    start = next((i for i, line in enumerate(lines) if (head in line if anywhere else line.startswith(head))), None)
    if start is None:
        return ""
    end = next((i for i in range(start + 1, len(lines)) if not lines[i].startswith("  ")), len(lines))
    return " ".join(line.strip() for line in lines[start:end])


class BrowserRoutes(unittest.TestCase):
    def test_implementer_reads_the_shipped_design_skill(self):
        rule = next(line for line in read(ROUTES[0]).splitlines() if "browser-facing code" in line)
        self.assertIn(f"`{DESIGN}`", rule)
        self.assertTrue(tracked(DESIGN), DESIGN)

    def test_verifier_drives_pages_through_the_shipped_browser_skill(self):
        rule = item(ROUTES[1], "- A web page")
        for phrase in ("project's browser harness", f"`{BROWSER}`",
                       "Playwright MCP, a built-in skill, or an installed Playwright library",
                       "run from a script outside the worktree", "Check each; do not assume one is installed",
                       "Navigate, interact, assert",
                       "stop the browser you started", "`Unverified`", "missing prerequisite",
                       "`VERIFY: inconclusive`"):
            with self.subTest(phrase=phrase):
                self.assertIn(phrase, rule)
        self.assertTrue(tracked(BROWSER), BROWSER)

    def test_browser_skill_names_an_installed_playwright_library(self):
        rule = item(BROWSER, "3. ")
        for phrase in ("Playwright", "`playwright`", "worktree"):
            with self.subTest(phrase=phrase):
                self.assertIn(phrase, rule)

    def test_browser_skill_reports_a_missing_tool_as_inconclusive(self):
        rule = item(BROWSER, "4. ")
        for phrase in ("Playwright MCP", "`webapp-testing`", "`playwright`", "MCP server", "`Unverified`",
                       "`VERIFY: inconclusive`"):
            with self.subTest(phrase=phrase):
                self.assertIn(phrase, rule)
        self.assertIn("`VERIFY: inconclusive`", item(BROWSER, "`playwright install chromium`", anywhere=True))

    def test_no_route_names_a_skill_the_checkout_lacks(self):
        self.assertIn("`webapp-testing` for a web page", item(ROUTES[2], "- Drive:"))
        for path in ROUTES:
            for name in ("web-guidance", "web-devtools"):
                with self.subTest(path=path, name=name):
                    self.assertFalse(name in read(path), f"{path} names {name}")
