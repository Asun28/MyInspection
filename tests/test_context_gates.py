"""Exercise the same offline command as CI in real, isolated Git repositories."""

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
        tracked, absent, local = (f".claude/skills/{name}.md" for name in ("tdd/SKILL", "absent/docs/a", "local/SKILL"))
        self.check(tracked)
        self.check("docs/notes.md", absent)
        self.check(".claude/agents/notes.txt", absent)
        self.check(".claude/agents/any.md", f"Read `{tracked}`, then run `.claude/skills/absent/run.py`.")
        for path in ("a.md.template", "a.md/b.txt", "a.md-old", "a.md_old", "a.md5", "a.mdx", "a.mdX",
                     "a.md~", "a.md..template", "a.md,v", "a.md;1", "a.md(1)", "a.md|b", "a.md*", "a.md@b", "a.md\\b"):
            with self.subTest(path=path):
                self.check(".claude/agents/any.md", f"Read .claude/skills/absent/{path}")
        self.check(".claude/agents/any.md", absent, rejected=True)
        (self.root / local).parent.mkdir()
        (self.root / local).touch()
        for missing in ([absent], [local], [absent, local]):
            for form in ("Read `{}`.\n", "Read {}.\n", "读{}文件\n", "读{}和a.md\n", "({})\n", "[x]({}#top),\n",
                         "[{}](x)\n", "**{}**\n", "<{}>\n", "{}:12\n", "'{}'\n", '"{}"\n', "{{{}}};\n",
                         "[{}]!\n", "{}?\n", "|{}|\n", "**{}**: x\n", "({}): x\n", "{},"):
                with self.subTest(missing=missing, form=form):
                    text = "".join(form.format(path) for path in [tracked, *reversed(missing), *missing])
                    self.assertEqual(
                        self.check(".claude/agents/any.md", text, rejected=True),
                        f".claude/agents/any.md: names a skill the checkout does not track: {', '.join(missing)}\n")

    def test_conditional_external_skill(self):
        for path in ("~/.claude/skills/absent/SKILL.md", "/home/me/.claude/skills/absent/SKILL.md",
                     "C:/Users/me/.claude/skills/absent/SKILL.md", ".claude/skills/verify-<surface>/SKILL.md",
                     ".claude/skills/absent/<file>.md", ".claude/skills/absent/a.md/<file>.md",
                     ".claude/skills/absent/a.md<suffix>", ".claude/skills/absent/a.md.<suffix>",
                     ".claude/skills/absent/a.md{suffix}", ".claude/skills/absent/a.md.{suffix}",
                     "C:\\Users\\me\\.claude/skills/absent/SKILL.md", ".claude/skills/absent/a.md${suffix}",
                     ".claude/skills/absent/a.md,${suffix}"):
            with self.subTest(path=path):
                self.check(".claude/agents/any.md", f"If it is installed, read `{path}`.")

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
