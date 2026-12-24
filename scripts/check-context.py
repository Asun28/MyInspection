"""Check tracked paths, direct declarations and agent skill references without running Gradle."""

import re
import subprocess
import sys
from pathlib import Path

# Tracked entries only. Local scratch files allowed by selftest.ps1 stay untracked.
ROOT_FILES = set("""
.env.example .gitattributes .gitignore .mcp.json AGENTS.md CLAUDE.md LICENSE README.md REVIEW.md
aidlc.config.json aidlc.ops.example.json bands.yaml init-scaffold.ps1 pyproject.toml uv.lock
""".split())
ROOT_DIRS = set("""
.claude .github android backend configs context data docs evals frontend intent plans prompts scripts specs tests
""".split())

# An agent definition may hold this text only in a code span that is a tracked path or starts with "~/" and this text.
SKILLS = ".claude/skills/"

# Keep quoted text in one token so a literal or comment cannot supply an import.
TOKEN = re.compile(
    r'//[^\n]*|/\*|"""|"|'
    r"'(?:\\.|[^'\\])*'|`[^`]*`|\w+|\S"
)
STRING_MARKERS = {
    '"': re.compile(r'\\.|\$\{|"'),
    '"""': re.compile(r'\$\{|"{3,}'),
}


def tokens(path):
    source = Path(path).resolve().read_text(encoding="utf-8-sig")
    offset = 0
    # Strings and template expressions may nest. Only emit the outer literal.
    stack = []
    while offset < len(source):
        if stack and stack[-1] in STRING_MARKERS:
            marker = STRING_MARKERS[stack[-1]].search(source, offset)
            if not marker:
                break
            offset = marker.end()
            if marker[0] == "${":
                stack.append("}")
            elif marker[0].startswith('"'):
                stack.pop()
                if not stack:
                    yield source[start:offset]
            continue

        match = TOKEN.search(source, offset)
        if not match:
            break
        token = match[0]
        offset = match.end()
        if token == "/*":
            # A Kotlin block comment can contain further block comments.
            depth = 1
            for marker in re.compile(r"/\*|\*/").finditer(source, offset):
                depth += 1 if marker[0] == "/*" else -1
                offset = marker.end()
                if not depth:
                    break
            if depth:
                raise SystemExit(f"{path}: unclosed comment")
        elif token in STRING_MARKERS:
            if not stack:
                start = match.start()
            stack.append(token)
        elif stack:
            if token == "{":
                stack.append("}")
            elif token == "}":
                stack.pop()
        elif not token.startswith("//"):
            yield token
    if stack:
        raise SystemExit(f"{path}: unclosed string or template")


def arguments(parts, start):
    # Commas in a nested call, lambda or index are not project argument separators.
    depth = 0
    for i in range(start, len(parts)):
        token = parts[i]
        if not depth and token in {",", ")"}:
            yield parts[start:i]
            if token == ")":
                return
            start = i + 1
        elif token in {"(", "{", "["}:
            depth += 1
        elif token in {")", "}", "]"}:
            depth -= 1


def app_literal(expr):
    # Accept only a complete literal, possibly wrapped in parentheses.
    while expr[:1] == ["("] and expr[-1:] == [")"]:
        expr = expr[1:-1]
    if len(expr) != 1 or not expr[0].startswith('"'):
        return False
    word = expr[0]
    if word.startswith('"""'):
        return word[3:-3] in {":app", "app"}
    value = re.sub(r"\\u([a-fA-F0-9]{4})", lambda m: chr(int(m[1], 16)), word[1:-1])
    return value in {":app", "app"}


def references_app(path):
    parts = [word.strip("`") for word in tokens(path)]
    for i, word in enumerate(parts):
        if parts[i:i + 3] == ["projects", ".", "app"]:
            return True
        if word == "project" and parts[i + 1:i + 2] == ["("]:
            for n, arg in enumerate(arguments(parts, i + 2)):
                if arg[:2] == ["path", "="]:
                    arg = arg[2:]
                elif n:
                    continue
                if app_literal(arg):
                    return True
    return False


def violation(path, tracked):
    top, slash, _ = path.partition("/")
    if top not in (ROOT_DIRS if slash else ROOT_FILES):
        return "unexpected root entry"
    if path.startswith("docs/references/") and path != "docs/references/README.md":
        if not re.fullmatch(r".+-llms\.txt", Path(path).name):
            return "expected <name>-llms.txt"
    if path == "android/core/build.gradle.kts" and references_app(path):
        return "core cannot reference the app project"
    if path.startswith("android/core/src/") and path.endswith(".kt"):
        parts = list(tokens(path))
        for keyword, name, dot in zip(parts, parts[1:], parts[2:]):
            if keyword == "import" and name.strip("`") in {"android", "androidx"} and dot == ".":
                return "Android import in JVM core"
    if path.startswith(".claude/agents/") and path.endswith(".md"):
        wrong = []
        for number, line in enumerate(Path(path).read_text(encoding="utf-8-sig").split("\n"), 1):
            pieces = line.split("`")
            for i, text in enumerate(pieces):
                # Every second piece is a code span. The last piece has no closing backtick.
                span = i % 2 and i < len(pieces) - 1
                home = text.startswith("~/" + SKILLS) and text.count(SKILLS) == 1
                if SKILLS in text and not (span and (text in tracked or home)):
                    wrong.append(f"line {number} {text!a}")
        if wrong:
            return ("write a skill only as `<path>`, alone in backticks, where git tracks the path "
                    f"or it starts with ~/{SKILLS}; wrong: {', '.join(wrong)}")


def main():
    paths = subprocess.check_output(["git", "ls-files", "-z"], encoding="utf-8").split("\0")
    tracked = set(paths)
    errors = 0
    for path in paths[:-1]:
        if reason := violation(path, tracked):
            print(f"{path}: {reason}", file=sys.stderr)
            errors += 1
    print(f"Checked {len(paths) - 1} tracked paths, {errors} context violations.")
    return int(errors != 0)


if __name__ == "__main__":
    sys.exit(main())
