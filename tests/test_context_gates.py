"""Exercise the same offline command as CI in real, isolated Git repositories."""

import re
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

CHECKER = Path(__file__).resolve().parents[1] / "scripts" / "check-context.py"
CORE = "android/core/src/main/kotlin/Example.kt"


class ContextGates(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name)
        self.git("init", "-q")

    def git(self, *args):
        subprocess.run(["git", *args], cwd=self.root, check=True, capture_output=True, encoding="utf-8")

    def check(self, path, content="", *, rejected=False):
        file = self.root / path
        file.parent.mkdir(parents=True, exist_ok=True)
        file.write_text(content, encoding="utf-8")
        self.git("add", "-f", "--", path)
        result = subprocess.run(
            [sys.executable, "-B", str(CHECKER)], cwd=self.root, capture_output=True, encoding="utf-8"
        )
        self.assertEqual(result.returncode, int(rejected), result)
        if rejected:
            self.assertIn(path, result.stderr)
        return result.stderr

    def test_android_import(self):
        self.check(CORE, "import kotlin.time.Duration")
        self.check(CORE, "import android.os.Bundle", rejected=True)

    def test_only_real_imports_in_core_sources(self):
        self.check("android/core/fixtures/Foo.kt", "import android.view.View")
        self.check("android/core/src/test/sample.txt", "import android.app.Application")
        self.check(CORE, 'import other.android.View\nval text = "import android.os.Bundle"\n'
                   'val `import android.os.Bundle` = 0\nval c = \'"\'')
        self.check(CORE, "import androidx.compose.runtime.State as UI", rejected=True)

    def test_import_syntax_and_scope(self):
        self.check("android/app/src/main/Foo.kt", "import android.view.View")
        self.check(CORE, 'import androidish.*\n/* /* inner */ import android.os.Bundle */\n'
                   'val text = """\nimport android.os.Bundle\n"""\n// import android.view.View')
        for source in ("import androidx.core.*", "package x;import/**/`android` .os.Bundle as B",
                       "\ufeffimport /* comment */ androidx . core . *"):
            with self.subTest(source=source):
                self.check(CORE, source, rejected=True)
        self.check("android/core/src/test/Foo.kt", "import androidx.test.*", rejected=True)

    def test_direct_app_dependency(self):
        path = "android/core/build.gradle.kts"
        self.check(path, 'dependencies { implementation(project(":apple")) }\n'
                   '/* project(":app") */\nval sample = """project(":app")"""')
        for expression in ('project(":app")', 'project( /* note */ path = "app", configuration = "x")',
                           'project(\n""":app"""\n)', 'project( // app\n":app")', 'projects.app'):
            with self.subTest(expression=expression):
                self.check(path, "dependencies { implementation(" + expression + ") }", rejected=True)

    def test_root_placement(self):
        (self.root / "untracked.md").touch()
        self.check("README.md")
        self.check("docs/references-old/notes.md")
        self.check("docs/notes.md")
        self.check("notes.md", rejected=True)
        self.check("unknown/file", rejected=True)

    def test_reference_names(self):
        self.check("docs/references/README.md")
        self.check("docs/references/uv-llms.txt")
        self.check("docs/references/uv.txt", rejected=True)
        self.check("docs/references/-llms.txt", rejected=True)
        self.check("docs/references/sub/README.md", rejected=True)
        self.check("docs/references/uv-llmsXtxt", rejected=True)
        self.check("docs/references/uv-llms.txt.md", rejected=True)

    def test_agent_skill_targets(self):
        agent = ".claude/agents/any.md"
        tracked, absent, local = (f".claude/skills/{name}.md" for name in ("tdd/SKILL", "absent/docs/a", "local/SKILL"))
        self.check(tracked)
        self.check("docs/notes.md", absent)
        self.check(".claude/agents/notes.txt", absent)
        self.check(agent, f"Use `git`, `{tracked}` and\n`{tracked}`: the .claude/skills directory.")
        (self.root / local).parent.mkdir()
        (self.root / local).touch()
        for missing in ([absent], [local], [absent, local]):
            with self.subTest(missing=missing):
                text = f"Read `{tracked}`.\nRead " + " and ".join(f"`{path}`" for path in missing)
                self.assertEqual(
                    self.check(agent, text, rejected=True),
                    f"{agent}: write a skill only as `<path>`, alone in backticks, where git tracks the path "
                    f"or it starts with ~/.claude/skills/; wrong: {', '.join(f"line 2 '{path}'" for path in missing)}\n")
        # Each line names a tracked skill, so only its form is wrong.
        self.check_lines(agent, [form.replace("PATH", tracked) for form in (
            "PATH", "Read PATH.", "*PATH*", "**PATH**", "[PATH][skill]", "[x](PATH)", "读PATH文件", "`PATH", "PATH`",
            "` PATH`", "`PATH `", "``PATH``", "`a` PATH `b`", "`cat PATH`", "`PATH PATH`", "`PATH~`", "`PATH..template`",
            "`PATH${suffix}`", "`PATH.template`", "`PATH/<file>.md`", "`PATHé`", "`PATH:12`", "`PATH#top`", "`fooPATH`",
            "`./PATH`", "```\nPATH\n```")])

    def test_conditional_external_skill(self):
        agent = ".claude/agents/sub/any.md"
        self.check(agent, "If it is installed, read `~/.claude/skills/absent/SKILL.md`.")
        self.check_lines(agent, [
            "~/.claude/skills/absent/SKILL.md", "`cat ~/.claude/skills/absent/SKILL.md`",
            "`/home/me/.claude/skills/absent/SKILL.md`", "`C:/Users/me/.claude/skills/absent/SKILL.md`",
            "`.claude/skills/verify-<surface>/SKILL.md`", "`.claude/skills/absent/<file>.md`"])
        both = "~/.claude/skills/absent/SKILL.md .claude/skills/absent/SKILL.md"
        self.assertIn(f"wrong: line 1 '{both}'\n", self.check(agent, f"`{both}`", rejected=True))

    def check_lines(self, path, lines):
        """Expect the checker to name every line that mentions a skill path."""
        lines = "\n".join(lines).split("\n")
        named = re.findall(r"line (\d+) ", self.check(path, "\n".join(lines), rejected=True))
        self.assertEqual(named, [str(n) for n, line in enumerate(lines, 1) if ".claude/skills/" in line])

    def test_nested_templates(self):
        for text in (
            'val text = "${"import android.os.Bundle"}"',
            'val raw = """${"""import androidx.core.*"""}"""',
            'val lambda = "${run { 1 }.toString() + "import android.os.Bundle"}"',
            'val nested = "${run { /* } */ "${"import android.os.Bundle"}" }}"',
            'val escaped = "\\\" \\${import android.os.Bundle}"',
            'val literal = """${"}"} import android.view.View""""',
        ):
            with self.subTest(text=text):
                self.check(CORE, text)
        self.check(CORE, 'import android.os.Bundle\nval text = "${"safe"}"', rejected=True)

    def test_gradle_templates(self):
        path = "android/core/build.gradle.kts"
        text = 'val s = "${"""project(":app")"""}"\n'
        self.check(path, 'val p = project("${":app".plus("le")}")')
        self.check(path, text)
        self.check(path, text + 'dependencies { implementation(project(":app")) }', rejected=True)

    def test_unclosed_literal_or_comment(self):
        for source in ('val s = "unfinished', 'val s = """unfinished', 'val s = "${run { 0 }', '/*'):
            with self.subTest(source=source):
                self.assertIn("unclosed", self.check(CORE, source, rejected=True))

    def test_project_arguments(self):
        path = "android/core/build.gradle.kts"
        for argument in ('":app" + "le"', '(":app") + suffix', 'path = (":app".plus("le"))',
                         'app', '":apple", ":app"', '":apple", configuration = ":app"', r'"""\u003aapp"""',
                         'lookup("key", path = ":app")', 'paths[i, j]', 'run { name }', 'path = (":app") + ("le")'):
            with self.subTest(argument=argument):
                self.check(path, "dependencies { implementation(project(" + argument + ")) }")
        for argument in ('(":app")', '(":app"), "default"', 'path = (":app")', '(( """:app""" )),',
                         'configuration = name("x", "y"), path = (":app")', r'"\u003aapp"'):
            with self.subTest(argument=argument):
                self.check(path, "dependencies { implementation(project(" + argument + ")) }", rejected=True)
