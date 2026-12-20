#!/usr/bin/env python3
"""Lists the game's player-facing strings, each with its file and line, and flags the habits the humanize skill
fixes (colon hinges, dashes, stock words). Used by the humanize skill to audit text before rewriting it.

    wording.py                  every player-facing string in core/src/main/java
    wording.py --flagged        only the strings with a flag
    wording.py <file or dir>... only those (paths under core/src/main/java, or any .java path)
"""
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
SRC = os.path.join(ROOT, "core", "src", "main", "java", "ohheck")
NOT_SHOWN = ("rules/MatchCodec.java", "records/", "platform/", "util/", "ui/PostProcessor.java", "ui/Assets.java")
SKIP_LINE = re.compile(r"Log\.|throw |Exception|\.split\(|\.equals\(|startsWith|images/|fonts/|\.png|\.fnt")
LITERAL = re.compile(r'"((?:[^"\\]|\\.)*)"')
STOCK = ("unique", "canny", "seamless", "journey", "delve", "truly", "simply", "really", "somebody", "otherwise",
         "embark", "realm", "vibrant", "elevate", "unleash", "master the", "take it away")
FLAGS = [
    ("colon hinge", re.compile(r"\w+ \w+: [a-z]")),
    ("dash", re.compile(r"[\u2014\u2013]| -- ")),
    ("unicode minus", re.compile("\u2212")),
    ("semicolon", re.compile(r"\w; \w")),
    ("stock word", re.compile(r"\b(" + "|".join(STOCK) + r")\b", re.I)),
    ("punchy fragment", re.compile(r"[.!] [A-Z][a-z]+(?: [a-z]+){0,2}[.!]$")),
    ("opens with Here", re.compile(r"^Here\b")),
]


def shown(text):
    return " " in text.strip() and re.search(r"[A-Za-z]{2}", text) and not re.fullmatch(r"[\w.:/-]+", text)


def strings_in(path):
    rel = os.path.relpath(path, SRC).replace(os.sep, "/")
    if rel.startswith(NOT_SHOWN):
        return
    with open(path, encoding="utf-8") as f:
        in_comment = False
        for n, line in enumerate(f, 1):
            stripped = line.strip()
            if stripped.startswith("/*"):
                in_comment = True
            if in_comment:
                in_comment = "*/" not in stripped
                continue
            if stripped.startswith("//") or SKIP_LINE.search(line):
                continue
            for m in LITERAL.finditer(line):
                text = m.group(1)
                if shown(text):
                    yield rel, n, text


def flags(text):
    return [name for name, pattern in FLAGS if pattern.search(text)]


def files(args):
    targets = args or [SRC]
    for t in targets:
        if os.path.isdir(t):
            for d, _, names in sorted(os.walk(t)):
                for name in sorted(names):
                    if name.endswith(".java"):
                        yield os.path.join(d, name)
        elif t.endswith(".java"):
            yield t


def main(argv):
    only_flagged = "--flagged" in argv
    paths = [a for a in argv if not a.startswith("--")]
    count = flagged = 0
    for path in files(paths):
        for rel, n, text in strings_in(os.path.abspath(path)):
            found = flags(text)
            count += 1
            flagged += bool(found)
            if found or not only_flagged:
                mark = "  [" + ", ".join(found) + "]" if found else ""
                print("%s:%d%s\n    %s" % (rel, n, mark, text))
    print("\n%d strings, %d flagged" % (count, flagged))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
