"""Check the CI contrast gate metadata of context/DESIGN.md against its own frontmatter tokens (issue 602).
It validates the declared bindings only. It does not find a rendered pair that lacks a binding."""

import json
import re
import sys
from decimal import ROUND_HALF_UP, Decimal
from pathlib import Path

DESIGN = Path(__file__).resolve().parents[1] / "context" / "DESIGN.md"
HEX = re.compile(r"#[0-9A-Fa-f]{6}")
NUMBER = r"[0-9]+(?:\.[0-9]+)?"
COMPOSITE = re.compile(r"alphaCompositeSrgb\(([\w.-]+), (" + NUMBER + r"), (#[0-9A-Fa-f]{6})\)")


def frontmatter(text):
    # Two-space one-line scalars under a top-level key are tokens; block, flow, continued and commented forms are not.
    head = text.split("\n---", 1)[0] + "\n"
    child = r"^  ([\w-]+): (?:\"([^\"\n]+)\"|([^\"'\s|>{\[#][^\"\n]*))$(?!\n   )"
    return {key: {name: quoted or plain for name, quoted, plain in re.findall(child, body, re.M)}
            for key, body in re.findall(r"^([a-z][\w-]*):\n((?:  .*\n)*)", head, re.M)}


def main(path=DESIGN):
    text = Path(path).read_text(encoding="utf-8")
    block = re.search(r"^### CI contrast gate metadata\n.*?^```json\n(.*?)^```", text, re.M | re.S)
    if not block:
        raise SystemExit(f"{path}: no CI contrast gate metadata block")
    tokens, meta = frontmatter(text), json.loads(block[1])
    names = meta["namespaceResolution"]

    def rule(name):
        namespace, _, role = name.partition(".")
        return names.get(name) or names.get(namespace + ".<role>", "").replace("<role>", role)

    def lookup(source):
        found = re.fullmatch(r"frontmatter\.([\w-]+)\.([\w-]+)", source)
        return found and tokens.get(found[1], {}).get(found[2])

    def resolve(name):
        if not (mix := COMPOSITE.fullmatch(rule(name))):
            return lookup(rule(name))
        # The alpha must equal the Opacity token beside its source, as cameraScrimOpacity sits beside cameraScrim.
        top, alpha, opacity = resolve(mix[1]), Decimal(mix[2]), lookup(rule(mix[1]) + "Opacity")
        if not (top and HEX.fullmatch(top) and opacity and re.fullmatch(NUMBER, opacity) and Decimal(opacity) == alpha):
            return None
        mixed = (alpha * int(top[i:i + 2], 16) + (1 - alpha) * int(mix[3][i:i + 2], 16) for i in (1, 3, 5))
        return "#" + "".join(f"{int(c.quantize(1, ROUND_HALF_UP)):02X}" for c in mixed)

    findings = []
    for binding in meta["bindings"]:
        pair = f'{binding["foreground"]}|{binding["background"]}'
        for name, field in ((binding["foreground"], "value"), (binding["background"], "backgroundValue")):
            if (source := resolve(name)) is None:
                findings.append(f"UNRESOLVED_TOKEN {pair} {name}")
            elif not HEX.fullmatch(source):
                findings.append(f"INVALID_HEX {pair} {name} {source}")
            elif binding[field] != source:
                findings.append(f"VALUE_MISMATCH {pair} {field} {binding[field]} != {source}")
    sys.stderr.writelines(finding + "\n" for finding in findings)
    print(f"Checked {len(meta['bindings'])} bindings, {len(findings)} contrast findings.")
    return int(bool(findings))


if __name__ == "__main__":
    sys.exit(main(*sys.argv[1:]))
