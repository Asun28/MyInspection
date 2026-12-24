"""Check the CI contrast gate metadata of context/DESIGN.md against its own frontmatter tokens (issue 602).
It requires one binding for each pair the components block or a Compose status color declares. Other rendered pairs stay unchecked.
It also compares the color tokens with the literal colors of the Compose theme in FieldLedgerTheme.kt."""

import json
import re
import sys
from decimal import ROUND_HALF_UP, Decimal
from pathlib import Path

DESIGN = Path(__file__).resolve().parents[1] / "context" / "DESIGN.md"
THEME = DESIGN.parents[1] / "android/app/src/main/kotlin/nz/myinspection/app/ui/theme/FieldLedgerTheme.kt"
HEX = re.compile(r"#[0-9A-Fa-f]{6}")
NUMBER = r"[0-9]+(?:\.[0-9]+)?"
COMPOSITE = re.compile(r"alphaCompositeSrgb\(([\w.-]+), (" + NUMBER + r"), (#[0-9A-Fa-f]{6})\)")
COLOR = r"(?:Color\(0xFF[0-9A-F]{6}\)|Color\.White)"
# The privacy FieldLedgerStatusColor holds three tokens as container, content and rail.
PRIVACY = {"privacy-container": 0, "on-privacy-container": 1, "privacy": 2}
# A component color field names a role of colors in both themes, and its ground field is backgroundColor unless listed here.
THEMES, GROUND = {"colors": ("colors", "dark-colors")}, {"boundaryColor": "boundaryAdjacentColor"}


def frontmatter(text):
    # Two-space one-line scalars under a top-level key are tokens; block, flow, continued and commented forms are not.
    # A blank line stays in the namespace, and a deeper line after blank lines continues the scalar (issue 680).
    head = text.split("\n---", 1)[0] + "\n"
    child = r"^  ([\w-]+): (?:\"([^\"\n]*)\"|([^\"'\s|>{\[#][^\"\n]*))$(?!(?:\n *)*\n   )"
    return {key: {name: quoted or plain for name, quoted, plain in re.findall(child, body, re.M)}
            for key, body in re.findall(r"^([a-z][\w-]*):\n((?:(?:  .*| ?)\n)*)", head, re.M)}


def luminance(value):
    # WCAG relative luminance of an sRGB hex value, as context/DESIGN.md line 1313 defines it.
    channels = (int(value[i:i + 2], 16) / 255 for i in (1, 3, 5))
    red, green, blue = (c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4 for c in channels)
    return 0.2126 * red + 0.7152 * green + 0.0722 * blue


def compose(source, theme):
    # Read the theme's color scheme and status colors as role -> hex values, and list each declaration or line it cannot read.
    # The status colors line onPrivacy holds one color, which joins the scheme roles that a token reads by its camelCase name.
    scheme, status, unread = {}, {}, []
    for kind, call, roles, form in (("ColorScheme", theme.lower() + "ColorScheme", scheme, COLOR),
                                    ("StatusColors", "FieldLedgerStatusColors", status,
                                     rf"FieldLedgerStatusColor\({COLOR}, {COLOR}, {COLOR}\)")):
        # The one declaration of the name starts outside a block comment and ends at its first line ")". Only blank lines and then
        # the end of the file or a `val` or `data class` declaration follow, so no call, accessor, operator or comment continues it.
        block = re.search(rf"^val fieldLedger{theme}{kind} = {call}\(\n((?:(?!\)$).*\n)*)\)\n(?:[ \t]*\n)*(?:\Z|val |data class )",
                          source, re.M)
        named = len(re.findall(rf"\b(?:val|var)\s+fieldLedger{theme}{kind}\b", source))
        if not block or named != 1 or source[:block.start()].count("/*") != source[:block.start()].count("*/"):
            unread.append(f"fieldLedger{theme}{kind}")
            continue
        for line in block[1].splitlines():
            slot = kind == "StatusColors" and line.startswith("    onPrivacy = ")
            found = re.fullmatch(rf"    (\w+) = ({COLOR if slot else form}),", line)
            if found and (slot or found[1] != "onPrivacy"):
                (scheme if slot else roles)[found[1]] = ["#" + (value or "FFFFFF") for value in re.findall(r"0xFF(\w{6})|White", found[2])]
            elif line.strip():
                unread.append(line.strip())
    return scheme, status, unread


def main(path=DESIGN, theme=THEME):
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
        pair, before = f'{binding["foreground"]}|{binding["background"]}', len(findings)
        for name, field in ((binding["foreground"], "value"), (binding["background"], "backgroundValue")):
            if (source := resolve(name)) is None:
                findings.append(f"UNRESOLVED_TOKEN {pair} {name}")
            elif not HEX.fullmatch(source):
                findings.append(f"INVALID_HEX {pair} {name} {source}")
            elif binding[field] != source:
                findings.append(f"VALUE_MISMATCH {pair} {field} {binding[field]} != {source}")
        if len(findings) == before:
            lighter, darker = sorted((luminance(binding["value"]), luminance(binding["backgroundValue"])), reverse=True)
            if (ratio := (lighter + 0.05) / (darker + 0.05)) + 0.0001 < binding["minRatio"]:
                findings.append(f"CONTRAST_RATIO {pair} {ratio:.4f} < {binding['minRatio']}")
        if binding["essential"] and binding["usage"] == "decorative":
            findings.append(f"INVALID_CLASSIFICATION {pair}")
    # Scan the exact names and each role of each <namespace>.<role> block for pure black and white.
    scanned = [name for name in names if "<role>" not in name] + [
        name.replace("<role>", role) for name, source in names.items() if "<role>" in name
        for role in tokens.get(source.split(".")[1], {})]
    for name in scanned:
        if (value := resolve(name) or "").upper() in ("#000000", "#FFFFFF") and name not in meta["pureColorAllowlist"]:
            findings.append(f"PURE_COLOR_USE {name} {value}")
    # Pair coverage: each foreground color field of a component needs a binding on its ground, light and dark. A ground with a
    # composite, as camera.scrim has camera.scrim-over-white, needs it on that composite. A ground alone declares no pair.
    def named(ref):
        # The namespace name whose rule reads the token {block.key}, or None.
        block, key = ref.split(".")
        return next((name.replace("<role>", key) for name, rule in names.items()
                     if rule in (f"frontmatter.{ref}", f"frontmatter.{block}.<role>")), None)

    def grounds(name):
        return [over for over, rule in names.items() if (mix := COMPOSITE.fullmatch(rule)) and mix[1] == name] or [name]

    bound = [(binding["foreground"], binding["background"]) for binding in meta["bindings"]]
    findings += [f"DUPLICATE_BINDING {fg}|{bg}" for fg, bg in dict.fromkeys(bound) if bound.count((fg, bg)) > 1]
    if not (found := re.search(r"^components:\n(.*?)(?=^[^\s#][^\n]*:|^---|\Z)", text, re.M | re.S)):
        raise SystemExit(f"{path}: no components block")
    declared, component, seen = {}, None, set()
    for line in found[1].splitlines():
        if re.match(r" {1,3}\S", line):  # A line of one to three spaces starts a component only as `  <name>:`, once.
            top = re.fullmatch(r"  ([\w-]+):", line)
            component = top[1] if top and top[1] not in seen else None
            seen.add(component)
        field = re.fullmatch(r'    (\w+Color): "\{([\w-]+)\.([\w-]+)\}"', line)
        if (field and component and field[1] not in declared.get(component, {})
                and None not in (both := [named(f"{key}.{field[3]}") for key in THEMES.get(field[2], (field[2],) * 2)])):
            declared.setdefault(component, {})[field[1]] = both
        elif re.search(r"Color\s*:", line) or HEX.search(line) or any(map(named, re.findall(r"\{([\w-]+\.[\w-]+)\}", line))):
            findings.append(f"PAIR_UNEXPANDED {component or 'components'} {line.strip()}")
    for component, fields in declared.items():
        for field, foreground in fields.items():
            if field in ("backgroundColor", "boundaryAdjacentColor"):
                continue
            if not (ground := fields.get(GROUND.get(field, "backgroundColor"))):
                findings.append(f"PAIR_UNEXPANDED {component} {field}")
            for fg, bg in dict.fromkeys((f, b) for f, g in zip(foreground, ground or []) for b in grounds(g)):
                if (fg, bg) not in bound:
                    findings.append(f"MISSING_METADATA {component}.{field} {fg}|{bg}")
    # Token parity: each hex color token equals its Compose value, and each Compose color is a token value of a theme.
    source = Path(theme).read_text(encoding="utf-8")
    palette = {value.upper() for key in ("colors", "dark-colors") for value in tokens.get(key, {}).values()}
    for label, key in (("light", "colors"), ("dark", "dark-colors")):
        scheme, status, unread = compose(source, label.title())
        findings += [f"THEME_UNRESOLVED {label} {line}" for line in unread]
        findings += [f"THEME_OFF_PALETTE {label}.{role} {v}" for role, vs in [*scheme.items(), *status.items()]
                     for v in vs if v not in palette]
        for token, value in tokens.get(key, {}).items():
            if not HEX.fullmatch(value):
                continue
            camel = re.sub(r"-(\w)", lambda m: m[1].upper(), token)
            if not (values := status.get("privacy", [])[PRIVACY[token]:] if token in PRIVACY else scheme.get(camel, [])):
                findings.append(f"THEME_UNMAPPED {label}.{token}")
            elif values[0] != value.upper():
                findings.append(f"THEME_MISMATCH {label}.{token} {values[0]} != {value}")
        # A status color puts its content on its container: a binding of this theme holds both values. Parity ties the privacy
        # status to its tokens, so it needs the binding of those token names.
        held = {(str(b["value"]).upper(), str(b["backgroundValue"]).upper()) for b in meta["bindings"]
                if {b["foreground"].split(".")[0], b["background"].split(".")[0]} == {label}}
        for role, (container, content, _) in status.items():
            pair = (f"{label}.on-privacy-container", f"{label}.privacy-container") if role == "privacy" else (content, container)
            if pair not in (bound if role == "privacy" else held):
                findings.append(f"MISSING_METADATA {label}.{role} {pair[0]}|{pair[1]}")
    sys.stderr.reconfigure(encoding="utf-8")  # A PAIR_UNEXPANDED line repeats a DESIGN.md line, which may hold any character.
    sys.stderr.writelines(finding + "\n" for finding in findings)
    print(f"Checked {len(meta['bindings'])} bindings, {len(findings)} contrast findings.")
    return int(bool(findings))


if __name__ == "__main__":
    sys.exit(main(*sys.argv[1:]))
