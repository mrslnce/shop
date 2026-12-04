#!/usr/bin/env python3
"""Build editable model/traceability and printable HTML using only Python's stdlib.

The declaration reader is deliberately not a Java compiler. It inventories the Java
syntax used in this project; compilation and runtime checks are separate steps.
"""
from __future__ import annotations

import argparse
import html
import json
import math
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "shop/src/main/java"
DOCS = ROOT / "phase-01/section-2/docs"


def mask_java(source: str) -> str:
    """Mask literals/comments while preserving offsets and newlines."""
    chars = list(source)
    index = 0
    while index < len(source):
        end = index
        if source.startswith("//", index):
            end = source.find("\n", index)
            end = len(source) if end < 0 else end
        elif source.startswith("/*", index):
            close = source.find("*/", index + 2)
            if close < 0:
                raise ValueError("Unclosed Java comment")
            end = close + 2
        elif source[index] in "\"'":
            quote = source[index]
            end = index + 1
            while end < len(source):
                if source[end] == "\\":
                    end += 2
                elif source[end] == quote:
                    end += 1
                    break
                else:
                    end += 1
            else:
                raise ValueError("Unclosed Java literal")
        if end > index:
            for cursor in range(index, end):
                if chars[cursor] != "\n":
                    chars[cursor] = " "
            index = end
        else:
            index += 1
    return "".join(chars)


def delimiters(masked: str) -> dict[int, int]:
    stack: list[tuple[str, int]] = []
    result: dict[int, int] = {}
    closing = {")": "(", "]": "[", "}": "{"}
    for index, char in enumerate(masked):
        if char in "([{":
            stack.append((char, index))
        elif char in ")]}":
            if not stack or stack[-1][0] != closing[char]:
                raise ValueError(f"Unbalanced Java delimiter at offset {index}")
            _, start = stack.pop()
            result[start] = index
    if stack:
        raise ValueError(f"Unclosed Java delimiter at offset {stack[-1][1]}")
    return result


def flatten(text: str) -> str:
    return re.sub(r"\s+", " ", text).strip()


def split_components(text: str) -> list[str]:
    result, start, depth = [], 0, 0
    for index, char in enumerate(text):
        if char in "<([":
            depth += 1
        elif char in ">)]":
            depth -= 1
        elif char == "," and depth == 0:
            result.append(flatten(text[start:index]))
            start = index + 1
    if text[start:].strip():
        result.append(flatten(text[start:]))
    return result


TYPE_RE = re.compile(
    r"(?:(?:public|protected|private|static|final|abstract|sealed|non-sealed)\s+)*"
    r"(?P<kind>class|interface|record|enum)\s+(?P<name>\w+)"
)


def inventory_file(path: Path) -> list[dict]:
    source = path.read_text(encoding="utf-8")
    masked = mask_java(source)
    pairs = delimiters(masked)
    package = re.search(r"\bpackage\s+([\w.]+);", masked).group(1)
    types = []
    for match in TYPE_RE.finditer(masked):
        body = masked.index("{", match.end())
        end = pairs[body]
        enclosing = [t for t in types if t["start"] < match.start() < t["end"]]
        parent = max(enclosing, key=lambda t: t["start"], default=None)
        local_name = (parent["local_name"] + "." if parent else "") + match["name"]
        entry = {
            "name": package + "." + local_name,
            "local_name": local_name,
            "simple_name": match["name"],
            "kind": match["kind"],
            "source": str(path.relative_to(ROOT)),
            "line": source[:match.start()].count("\n") + 1,
            "declaration": flatten(source[match.start():body]),
            "fields": [], "methods": [], "generated": [],
            "start": match.start(), "end": end,
        }
        if entry["kind"] == "record":
            opening = masked.index("(", match.end(), body)
            components = split_components(source[opening + 1:pairs[opening]])
            for component in components:
                data_type, name = component.rsplit(" ", 1)
                entry["fields"].append("private final " + component)
                entry["generated"].append(f"public {data_type} {name}()")
            entry["generated"].extend([
                "public boolean equals(Object other)", "public int hashCode()", "public String toString()",
            ])
            entry["components"] = components
        if entry["kind"] == "enum":
            constants = masked[body + 1:end].split(";", 1)[0].strip()
            for constant in constants.split(","):
                name = constant.strip()
                if re.fullmatch(r"[A-Z][A-Z_0-9]*", name):
                    entry["fields"].append(f"public static final {match['name']} {name}")
            entry["generated"] = [f"public static {match['name']}[] values()",
                                  f"public static {match['name']} valueOf(String name)"]
        cursor = body + 1
        segment = cursor
        while cursor < end:
            char = masked[cursor]
            if char in "([":
                cursor = pairs[cursor] + 1
                continue
            if char not in ";{":
                cursor += 1
                continue
            leading = re.search(r"\S", masked[segment:cursor])
            signature = flatten(source[segment + leading.start():cursor]) if leading else ""
            clean = flatten(masked[segment:cursor])
            is_type = bool(TYPE_RE.search(clean))
            if signature and not is_type:
                assignment = clean.find("=")
                opening = clean.find("(")
                if opening >= 0 and (assignment < 0 or opening < assignment):
                    entry["methods"].append(signature)
                elif char == "{" and re.search(r"\b" + re.escape(match["name"]) + r"$", clean):
                    entry["methods"].append(signature + " { compact constructor }")
                elif char == ";" and entry["kind"] != "enum":
                    entry["fields"].append(signature)
            if char == "{":
                cursor = pairs[cursor] + 1
            else:
                cursor += 1
            segment = cursor
        has_constructor = any(re.search(r"\b" + re.escape(match["name"]) + r"\s*(\(|\{)", member)
                              for member in entry["methods"])
        if entry["kind"] == "record":
            # Compact constructors still expose the record's canonical full signature.
            access_match = re.match(r"(public|protected|private)\b", entry["declaration"])
            access = access_match.group(1) + " " if access_match else ""
            overridden = {re.search(r"\b(\w+)\s*\(", member).group(1)
                          for member in entry["methods"] if "(" in member}
            entry["generated"] = [member for member in entry["generated"]
                                  if re.search(r"\b(\w+)\s*\(", member).group(1) not in overridden]
            entry["generated"].insert(0, access + match["name"] + "(" + ", ".join(entry["components"]) + ")")
        elif entry["kind"] == "class" and not has_constructor:
            access = "public " if entry["declaration"].startswith("public ") else ""
            entry["generated"].insert(0, access + match["name"] + "()")
        types.append(entry)
    return types


def inventory() -> list[dict]:
    return [entry for path in sorted(JAVA.rglob("*.java")) for entry in inventory_file(path)]


def inline(text: str) -> str:
    return re.sub(r"`([^`]+)`", lambda m: "<code>" + m.group(1) + "</code>", html.escape(text))


def markdown_blocks(text: str) -> str:
    lines = text.splitlines()
    output = []
    index = 0
    while index < len(lines):
        line = lines[index]
        if not line.strip():
            index += 1
            continue
        if line.startswith("#"):
            level = len(line) - len(line.lstrip("#"))
            output.append(f"<h{level}>{inline(line[level:].strip())}</h{level}>")
            index += 1
        elif line.startswith("|"):
            rows = []
            while index < len(lines) and lines[index].startswith("|"):
                cells = [cell.strip() for cell in lines[index].strip().strip("|").split("|")]
                if not all(re.fullmatch(r"[: -]+", cell) for cell in cells):
                    rows.append(cells)
                index += 1
            output.append("<table><thead><tr>" + "".join("<th>" + inline(c) + "</th>" for c in rows[0]) + "</tr></thead><tbody>")
            output.extend("<tr>" + "".join("<td>" + inline(c) + "</td>" for c in row) + "</tr>" for row in rows[1:])
            output.append("</tbody></table>")
        elif line.startswith("- ") or re.match(r"\d+\. ", line):
            output.append("<ul>")
            while index < len(lines) and (lines[index].startswith("- ") or re.match(r"\d+\. ", lines[index])):
                output.append("<li>" + inline(re.sub(r"^(?:- |\d+\. )", "", lines[index])) + "</li>")
                index += 1
            output.append("</ul>")
        else:
            paragraph = []
            while index < len(lines) and lines[index].strip() and not lines[index].startswith(("#", "|", "- ")):
                paragraph.append(lines[index])
                index += 1
            output.append("<p>" + inline(" ".join(paragraph)) + "</p>")
    return "\n".join(output)


def trace_markdown(requirements: list[dict]) -> str:
    lines = ["# ردیابی ۳۶ داستان کاربری", "", "وضعیت همهٔ تست‌ها: نوشته‌شده؛ اجرای جاوا به درخواست کاربر موکول شده است.", "",
             "| شناسه و عنوان | روایت‌ها | مسئول اجرایی | تست‌ها | قاعده |",
             "| --- | --- | --- | --- | --- |"]
    for row in requirements:
        stories = ", ".join(f"DS-{i:02d}" for i in row["ds"])
        tests = " / ".join(row["tests"])
        lines.append(f"| US-{row['id']:02d} {row['title']} | {stories} | {row['api']} | {tests} | {row['rule']} |")
    return "\n".join(lines) + "\n"


def catalog_markdown(types: list[dict]) -> str:
    lines = ["# کاتالوگ کلاس‌ها و اعضا", "", "این فهرست از سورس استخراج می‌شود و نتیجهٔ کامپایل نیست.",
             "اعضای صریح private و package-private نیز آمده‌اند. برای record، سازندهٔ canonical و دسترسی‌ها ذکر شده‌اند؛",
             "سازندهٔ compact همان سازندهٔ canonical را اعتبارسنجی می‌کند. اعضای عمومی تولیدشدهٔ enum و record درج شده‌اند.",
             "متدهای ارث‌رسیدهٔ کتابخانهٔ استاندارد و اعضای مصنوعی داخلی کامپایلر، بخشی از طراحی اختصاصی این پروژه نیستند.", ""]
    for entry in types:
        lines.extend(["## " + entry["name"], "", f"منبع: `{entry['source']}:{entry['line']}`", "",
                      "```java", entry["declaration"], "```", "", "فیلدها:", "", "```java"])
        lines.extend(entry["fields"] or ["// No fields declared."])
        lines.extend(["```", "", "متدها و سازنده‌های صریح:", "", "```java"])
        lines.extend(entry["methods"] or ["// No explicit methods declared."])
        lines.extend(["```", ""])
        if entry["generated"]:
            lines.extend(["اعضای ضمنی زبان:", "", "```java", *entry["generated"], "```", ""])
    return "\n".join(lines) + "\n"


CSS = """
@page { size: A4 landscape; margin: 14mm 16mm 16mm;
 @bottom-left { content: counter(page) ' / ' counter(pages); direction:ltr; font: 9pt sans-serif; color:#53717d; }
 @bottom-right { content:'مدل دامنه فروشگاه اینترنتی | بخش دوم فاز اول'; font:9pt 'Vazirmatn',sans-serif; color:#53717d; }
}
* { box-sizing: border-box; }
body { margin:0; color:#19313f; background:white; font:12px/1.85 'Vazirmatn','Noto Sans Arabic',sans-serif; }
.page { break-after:page; } .page:last-child { break-after:auto; }
h1 { font-size:33px; line-height:1.5; margin:10px 0 24px; color:#142f3d; }
h2 { font-size:23px; line-height:1.6; margin:12px 0 20px; color:#105d6b; border-bottom:1px solid #ccdce1; padding-bottom:10px; }
h3 { font-size:16px; margin:0 0 7px; } h4 {font-size:12px; margin:7px 0 3px; color:#126776;}
p {margin:10px 0;} li {margin:5px 0;} ul {padding-right:22px;}
table { width:100%; border-collapse:collapse; table-layout:fixed; margin:14px 0; font-size:11px; }
th {background:#eaf3f5; color:#125b69; text-align:right; font-weight:700;}
td,th {padding:6px 10px; border-bottom:1px solid #dce7ea; vertical-align:top; overflow-wrap:anywhere;}
tr {break-inside:avoid;} tbody tr:nth-child(even) {background:#f7fafb;}
thead {display:table-header-group;}
.eyebrow {color:#126776; font-size:13px; margin-bottom:35px;}
.cover {padding:24px 28px;} .cover h1 {font-size:48px; max-width:700px; margin:50px 0 20px;}
.subtitle {font-size:21px; color:#55717e;} .authors {font-size:16px; margin-top:30px;}
.metrics {display:flex; gap:50px; border-top:1px solid #cbdde3; margin-top:38px; padding-top:22px;}
.metric strong {display:block; color:#116272; font-size:29px;} .metric span {font-size:12px;}
.note {background:#eef5f6; border-right:3px solid #126776; padding:12px 16px; margin-top:20px;}
.section-label {font-size:11px; color:#6b8490;}
.type-card {border:1px solid #dbe6e9; border-radius:5px; padding:10px 14px; margin:0 0 13px; break-inside:avoid;}
.catalog-grid {column-count:2; column-gap:16px; direction:ltr;}
.catalog-grid .type-card {direction:rtl;}
.type-name {direction:ltr; text-align:left; font: bold 14px/1.5 monospace; color:#126271;}
.source {direction:ltr; text-align:left; font:9px/1.5 monospace; color:#66808c; margin:3px 0 7px; overflow-wrap:anywhere;}
.declaration {direction:ltr; text-align:left; background:#edf4f6; padding:7px; font:10.5px/1.5 monospace; overflow-wrap:anywhere; white-space:pre-wrap;}
.member {direction:ltr; text-align:left; font:10px/1.5 monospace; padding:1px 0; border-bottom:1px solid #f0f4f5; white-space:pre-wrap; overflow-wrap:anywhere;}
.generated {color:#607681;} .caption {font-size:10px; color:#66818e;}
.trace-page h2 {font-size:21px; margin:8px 0 12px; padding-bottom:7px;}
.trace-card {border-bottom:1px solid #dbe6e9; margin:0 0 5px; padding:0 0 4px; break-inside:avoid;}
.trace-card h3 {font-size:13px; line-height:1.5; margin:0 0 2px;}
.trace-rule {font-size:10.5px; line-height:1.55; margin:2px 0;}
.api,.test {direction:ltr;text-align:left;font:10px/1.5 monospace;overflow-wrap:anywhere;}
.test {color:#617883;font-size:9px;}
code {font-family:monospace;direction:ltr;unicode-bidi:embed;}
"""


def catalog_html(types: list[dict]) -> list[str]:
    cards = []
    for entry in types:
        members = [("فیلدها", field, False) for field in entry["fields"]]
        members += [("متدها و سازنده‌ها", method, False) for method in entry["methods"]]
        members += [("اعضای ضمنی زبان", method, True) for method in entry["generated"]]
        chunks, current, used = [], [], 0
        for member in members:
            cost = math.ceil(len(member[1]) / 70) + 0.3
            if current and used + cost > 20:
                chunks.append(current); current, used = [], 0
            current.append(member); used += cost
        chunks.append(current)
        for number, chunk in enumerate(chunks):
            label = entry["local_name"] + (f" ({number + 1}/{len(chunks)})" if len(chunks) > 1 else "")
            card = ["<article class='type-card'>", "<div class='type-name'>" + html.escape(label) + "</div>",
                    "<div class='source'>" + html.escape(entry["source"] + ":" + str(entry["line"])) + "</div>"]
            if number == 0:
                card.append("<div class='declaration'>" + html.escape(entry["declaration"]) + "</div>")
            previous = None
            for category, signature, generated in chunk:
                if category != previous:
                    card.append("<h4>" + category + "</h4>")
                    previous = category
                card.append("<div class='member" + (" generated" if generated else "") + "'>" + html.escape(signature) + "</div>")
            card.append("</article>")
            cards.append("\n".join(card))
    return ["<section class='page'><div class='section-label'>کاتالوگ کلاس‌ها | استخراج‌شده از سورس؛ بدون ادعای کامپایل</div>"
            + "<h2>فیلدها، سازنده‌ها و متدهای همهٔ کلاس‌ها</h2><div class='catalog-grid'>"
            + "\n".join(cards) + "</div></section>"]


def printable(model: str, requirements: list[dict], types: list[dict]) -> str:
    pages = [f"""<section class='page cover'><div class='eyebrow'>پروژهٔ اصول طراحی نرم‌افزار / بخش دوم فاز اول</div>
    <h1>مدل دامنه و طراحی<br>فروشگاه اینترنتی</h1>
    <div class='subtitle'>از داستان‌های دامنه تا برنامهٔ شیءگرای جاوا</div>
    <div class='authors'>متین محمدی - ۴۰۲۲۸۰۷۳<br>پوریا ارجمندی - ۴۰۲۱۳۴۰۴</div>
    <div class='metrics'><div class='metric'><strong>۳۶</strong><span>داستان کاربری</span></div>
    <div class='metric'><strong>{len(types)}</strong><span>نوع اصلی و تو‌در‌تو</span></div>
    <div class='metric'><strong>۴</strong><span>بخش مستقل برنامه</span></div></div>
    <div class='note'>مدل، روابط، قراردادها، ردیابی نیازمندی‌ها و مشخصات کامل کلاس‌ها<br>
    وضعیت: تست‌ها نوشته شده‌اند؛ اجرای جاوا پس از آماده‌سازی محیط توسط گروه انجام می‌شود.</div></section>"""]
    for number, section in enumerate(re.split(r"(?m)^## ", model)[1:], 1):
        pages.append("<section class='page'><div class='section-label'>مدل دامنه و قراردادهای رفتاری</div>"
                     + markdown_blocks("## " + section) + "</section>")
    for start in range(0, len(requirements), 6):
        cards = []
        for row in requirements[start:start + 6]:
            stories = " / ".join(f"DS-{i:02d}" for i in row["ds"])
            cards.append(f"<article class='trace-card'><h3>US-{row['id']:02d} | {html.escape(row['title'])}</h3>"
                         + "<p class='trace-rule'>" + html.escape(row["rule"]) + "</p>"
                         + "<div class='api'>" + html.escape(stories + " | " + row["api"]) + "</div>"
                         + "".join("<div class='test'>" + html.escape(test) + "</div>" for test in row["tests"])
                         + "</article>")
        pages.append("<section class='page trace-page'><div class='section-label'>وضعیت تست‌ها: نوشته‌شده؛ اجرا نشده</div>"
                     + f"<h2>ردیابی داستان‌ها - بخش {start // 6 + 1} از ۶</h2>" + "\n".join(cards) + "</section>")
    pages.append("<section class='page'><h2>راهنمای کاتالوگ کلاس‌ها</h2><p>صفحات بعد تمام فیلدها و امضاهای صریح کلاس‌ها، interfaceها، enumها و recordهای برنامه را نشان می‌دهند؛ از جمله اعضای private و package-private.</p>"
                 "<p>امضای هر متد نوع خروجی و نوع و نام ورودی‌ها را مشخص می‌کند. برای سازنده خروجی جداگانه وجود ندارد. دسترسی‌های record، سازندهٔ canonical و عملیات عمومی تولیدشدهٔ زبان جدا آمده‌اند. سازندهٔ compact بدنهٔ اعتبارسنجی همان سازندهٔ canonical است.</p>"
                 "<p>اعضای ارث‌رسیدهٔ کتابخانهٔ استاندارد و جزئیات مصنوعی کامپایلر تکرار نشده‌اند. نقش نوع‌ها و رفتارهای دامنه در فصل مدل و قراردادها توضیح داده شده است.</p>"
                 "<div class='note'>این کاتالوگ از سورس استخراج شده است و تأیید کامپایل نیست. بازسازی سند پس از هر تغییر سورس، با ابزار build_docs.py انجام می‌شود.</div></section>")
    pages.extend(catalog_html(types))
    return "<!doctype html><html lang='fa' dir='rtl'><head><meta charset='utf-8'><title>فاز اول | مدل دامنه فروشگاه</title><style>" + CSS + "</style></head><body>" + "\n".join(pages) + "</body></html>\n"


def outputs() -> dict[Path, str]:
    types = inventory()
    for entry in types:
        entry.pop("start", None); entry.pop("end", None)
    requirements = json.loads((DOCS / "requirements.json").read_text(encoding="utf-8"))
    model = (DOCS / "domain-model.md").read_text(encoding="utf-8")
    return {
        DOCS / "class-catalog.json": json.dumps(types, ensure_ascii=False, indent=2) + "\n",
        DOCS / "class-catalog.md": catalog_markdown(types),
        DOCS / "traceability.md": trace_markdown(requirements),
        DOCS / "domain-model.html": printable(model, requirements, types),
    }


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="Check generated files without modifying them")
    args = parser.parse_args()
    for path, content in outputs().items():
        if args.check:
            if not path.exists() or path.read_text(encoding="utf-8") != content:
                raise SystemExit("Generated document is stale: " + str(path.relative_to(ROOT)))
        else:
            path.write_text(content, encoding="utf-8")
    print("Documentation is synchronized." if args.check else "Generated Markdown, JSON catalog and printable HTML.")


if __name__ == "__main__":
    main()
