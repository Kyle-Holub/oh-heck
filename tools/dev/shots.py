#!/usr/bin/env python3
"""
Screenshot tools: fetch a run's screenshots, compare two sets, and make the phone view.

    shots.py fetch <tag | branch> <dir>     a release's screenshots; for a branch, its newest preview
    shots.py compare <base dir> <new dir> [--out <dir>] [--report <file>] [--only <state,state>]
    shots.py phone <dir> <out.png>          table shots at a phone's physical size
    shots.py review [<branch>]              fetch the branch's newest preview's report into build/dev/shots
                                            (compare.txt, full-size CHANGED and new shots, their before/after
                                            pictures, phone-view.png); waits for the preview if it is running
    shots.py build main                     wait for the dev build of its head (APK and
                                            screenshots), and print its tag and the APK's size
    shots.py release                        release main's head as OhHeckGame.VERSION: start its build, wait
                                            for it as build does; GitHub tags the version once it is published

compare sorts each shot into one of:
  same      no visible difference
  random    differs only where the run is random (sparkles, fireworks, the title shower,
            the motes round the trump card): nothing to check
  CHANGED   differs elsewhere: look at it (--out copies it and new shots there, with before/after pictures)
  MISSING   in the base run but not in this one (--only says which states a quick run asked for)
and exits 1 if anything CHANGED or is MISSING. A change you meant is fine; one you didn't is a bug.

Needs Pillow and NumPy, and gh for fetch and review.
"""
import json
import os
import re
import shutil
import subprocess
import sys
import time
from concurrent.futures import ProcessPoolExecutor, ThreadPoolExecutor

import numpy as np
from PIL import Image

ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", ".."))

# A pixel counts as changed when a channel moves more than this (0-255): below it is
# rounding and blending noise between runs.
THRESHOLD = 12
# A difference this small (pixels) is noise, not a change.
NOISE_PX = 16

# Shots that are random all over: every difference is "random".
RANDOM_ALL = ("intro", "title", "gameover")
# Areas where effects are random in every table shot, as fractions of the picture
# (x0, y0, x1, y1 from the top left): the motes round the trump card.
RANDOM_AREAS = [(0.89, 0.0, 1.0, 0.24)]
TABLE = ("shuffle", "deal", "bid", "trick", "collect", "handend", "handover", "menu", "play", "tossing")


def is_table(st):
    """A table shot: 'deal-3', 'play-8-3', 'tossing' (not 'players')."""
    return st.split("-")[0] in TABLE + ("trickwon", "bidding")

# The phone view: a 6.3-inch phone held sideways shows the game about 5.8 inches wide;
# at a desktop monitor's 110 pixels per inch that's 640 pixels.
PHONE_W = 640


def state(name):
    """'18-deal-3.png' -> 'deal-3'."""
    base = os.path.splitext(name)[0]
    return base.split("-", 1)[1] if base[:2].isdigit() and "-" in base else base


def shots_in(d):
    """The screenshots in a folder, by state."""
    return {state(f): os.path.join(d, f) for f in sorted(os.listdir(d))
            if f.endswith(".png") and not f.startswith(("phone", "compare"))}


def diff_mask(a, b):
    return np.abs(a.astype(int) - b.astype(int)).max(axis=2) > THRESHOLD


def classify(st, a, b):
    """('same' | 'random' | 'CHANGED', changed pixels, box)."""
    if a.shape != b.shape:
        return "CHANGED", -1, "size differs"
    m = diff_mask(a, b)
    total = int(m.sum())
    if total <= NOISE_PX:
        return "same", total, ""
    ys, xs = np.nonzero(m)
    box = "x %d-%d y %d-%d" % (xs.min(), xs.max(), ys.min(), ys.max())
    if st.startswith(RANDOM_ALL):
        return "random", total, box
    if is_table(st):
        h, w = m.shape
        for x0, y0, x1, y1 in RANDOM_AREAS:
            m[int(y0 * h):int(y1 * h), int(x0 * w):int(x1 * w)] = False
        if not m.any():
            return "random", total, box
        ys, xs = np.nonzero(m)
        total = int(m.sum())
        box = "x %d-%d y %d-%d" % (xs.min(), xs.max(), ys.min(), ys.max())
    return "CHANGED", total, box


def before_after(a, b, out):
    """Before above after, with the changed pixels outlined in magenta on the after."""
    h, w, _ = a.shape
    m = diff_mask(a, b)
    after = b.copy()
    edge = m & ~np.roll(m, 1, 0) | m & ~np.roll(m, 1, 1)
    after[edge] = (255, 0, 255)
    pic = np.concatenate([a, np.full((8, w, 3), 40, np.uint8), after], axis=0)
    Image.fromarray(pic).resize((w // 2, (2 * h + 8) // 2), Image.LANCZOS).save(out)


def missing(base, new, only):
    """The base's states this run lost, among those it was asked for (all of them when only is blank)."""
    asked = tuple(p.strip().replace(":", "-") for p in (only or "").split(",") if p.strip())
    return [st for st in base if st not in new and (not asked or st.startswith(asked))]


def compare_shot(st, before, after, out_dir):
    """classify's answer for one shot; a CHANGED one is copied to out_dir with its before/after picture."""
    a = np.asarray(Image.open(before).convert("RGB"))
    b = np.asarray(Image.open(after).convert("RGB"))
    kind, px, box = classify(st, a, b)
    if kind == "CHANGED" and out_dir:
        shutil.copy(after, out_dir)
        if a.shape == b.shape:
            before_after(a, b, os.path.join(out_dir, "compare-%s.png" % st))
    return kind, px, box


def compare(base_dir, new_dir, out_dir=None, report=None, only=None):
    base, new = shots_in(base_dir), shots_in(new_dir)
    lines, changed = [], 0
    if out_dir:
        os.makedirs(out_dir, exist_ok=True)
    with ProcessPoolExecutor() as pool:
        results = {st: pool.submit(compare_shot, st, base[st], p, out_dir) for st, p in new.items() if st in base}
    for st, p in new.items():
        if st not in base:
            lines.append("%-8s %s (no shot to compare with)" % ("new", st))
            if out_dir:
                shutil.copy(p, out_dir)
            continue
        kind, px, box = results[st].result()
        lines.append("%-8s %-14s %s" % (kind, st, ("%d px  %s" % (px, box)) if box else ""))
        if kind == "CHANGED":
            changed += 1
    lost = missing(base, new, only)
    lines += ["%-8s %s" % ("MISSING", st) for st in lost]
    lines.append("%d changed, %d missing, %d compared" % (changed, len(lost), len(new)))
    text = "\n".join(lines)
    print(text)
    if report:
        with open(report, "w") as f:
            f.write(text + "\n")
    return changed + len(lost)


def phone(d, out):
    """The table shots at a phone's size, two to a row, labelled."""
    from PIL import ImageDraw
    shots = [(st, p) for st, p in shots_in(d).items() if is_table(st)]
    if not shots:
        print("no table shots in", d)
        return
    first = Image.open(shots[0][1])
    w, h = PHONE_W, round(first.height * PHONE_W / first.width)
    cols, gap, label = 2, 12, 18
    rows = (len(shots) + cols - 1) // cols
    sheet = Image.new("RGB", (cols * w + (cols + 1) * gap, rows * (h + label + gap) + gap), (24, 24, 24))
    d = ImageDraw.Draw(sheet)
    for i, (st, p) in enumerate(shots):
        x = gap + (i % cols) * (w + gap)
        y = gap + (i // cols) * (h + label + gap)
        d.text((x, y), st, fill=(200, 200, 200))
        sheet.paste(Image.open(p).convert("RGB").resize((w, h), Image.LANCZOS), (x, y + label))
    sheet.save(out)
    print("wrote", out, "(view it at 100% on a desktop screen: about a phone's size)")


POLL_SECONDS, WAIT_TRIES = 10, 90


def gh_json(path):
    return json.loads(subprocess.check_output(["gh", "api", path], cwd=ROOT))


def fetch(what, d):
    """Downloads a release's PNGs: what is a tag, or a branch (its newest preview, waited for)."""
    rel = None
    for _ in range(WAIT_TRIES):
        releases = gh_json("repos/{owner}/{repo}/releases?per_page=100")
        rel = next((r for r in releases if r["tag_name"] == what), None)
        if rel is not None:
            break
        subprocess.check_call(["git", "fetch", "-q", "origin", what], cwd=ROOT)
        sha = subprocess.check_output(["git", "rev-parse", "FETCH_HEAD"], cwd=ROOT, text=True).strip()
        preview = newest_run("Preview", sha, what)
        if preview is not None and preview["status"] == "completed":
            if preview["conclusion"] != "success":
                sys.exit("the Preview run of %s at %s failed: %s" % (what, sha[:8], preview["html_url"]))
            rel = next((r for r in releases if r["draft"] and r["target_commitish"] == sha), None)
            break
        print("waiting for the preview of %s at %s..." % (what, sha[:8]), flush=True)
        time.sleep(POLL_SECONDS)
    if rel is None:
        sys.exit("no preview for %s yet (did its Preview run fail?)" % what)
    os.makedirs(d, exist_ok=True)
    for f in os.listdir(d):
        if f.endswith((".png", ".txt")):
            os.remove(os.path.join(d, f))
    wanted = [a for a in rel["assets"] if a["name"].endswith((".png", ".txt"))]
    with ThreadPoolExecutor(8) as pool:
        list(pool.map(lambda a: download(a, d), wanted))
    print("fetched", rel["tag_name"], "into", d)
    return rel["tag_name"]


def download(asset, d):
    for attempt in range(3):
        try:
            data = subprocess.check_output(["gh", "api", "-H", "Accept: application/octet-stream",
                                            "repos/{owner}/{repo}/releases/assets/%d" % asset["id"]], cwd=ROOT)
            break
        except subprocess.CalledProcessError:
            if attempt == 2:
                raise
    with open(os.path.join(d, asset["name"]), "wb") as f:
        f.write(data)


def newest_run(name, sha, ref, event="push"):
    runs = gh_json("repos/{owner}/{repo}/actions/runs?head_sha=%s&per_page=20" % sha)["workflow_runs"]
    return next((r for r in runs if r["name"] == name and r["head_branch"] == ref and r["event"] == event), None)


def fetched_head(branch):
    subprocess.check_call(["git", "fetch", "-q", "origin", branch], cwd=ROOT)
    return subprocess.check_output(["git", "rev-parse", "FETCH_HEAD"], cwd=ROOT, text=True).strip()


def release():
    """Starts the release build of main's head on GitHub and waits for it."""
    sha = fetched_head("main")
    game = subprocess.check_output(["git", "show", sha + ":core/src/main/java/ohheck/OhHeckGame.java"], cwd=ROOT, text=True)
    version = re.search(r'VERSION = "([^"]+)"', game).group(1)
    subprocess.check_call(["gh", "api", "-X", "POST", "repos/{owner}/{repo}/actions/workflows/android.yml/dispatches",
                           "-f", "ref=main", "-F", "inputs[release]=true"], cwd=ROOT)
    print("releasing %s from %s..." % (version, sha[:8]), flush=True)
    time.sleep(POLL_SECONDS)
    return wait_for_build(version, sha, "main", "workflow_dispatch")


def build(branch):
    """Waits for the dev build of the branch's head on GitHub."""
    return wait_for_build(branch, fetched_head(branch), branch, "push")


def wait_for_build(built_from, sha, branch, event):
    """Prints the tag and APK size of the dev build of built_from (a branch, or a released version)."""
    for _ in range(WAIT_TRIES):
        for r in gh_json("repos/{owner}/{repo}/releases?per_page=10"):
            names = {a["name"]: a["size"] for a in r["assets"]}
            apk = next((n for n in names if n.endswith(".apk")), None)
            ours = r["target_commitish"] == sha and (r["body"] or "").startswith("Automatic test build from %s (" % built_from)
            if ours and not r["draft"] and apk and any(n.endswith(".png") for n in names):
                print("%s  %s  %.2f MB" % (r["tag_name"], apk, names[apk] / 1e6))
                return 0
        run = newest_run("Android dev build", sha, branch, event)
        if run is not None and run["conclusion"] not in (None, "success"):
            sys.exit("the dev build of %s at %s ended in %s: %s" % (built_from, sha[:8], run["conclusion"], run["html_url"]))
        time.sleep(POLL_SECONDS)
    print("no dev build for %s at %s yet (did the Android dev build fail?)" % (built_from, sha[:8]))
    return 1


def newest_dev():
    releases = gh_json("repos/{owner}/{repo}/releases?per_page=30")
    return next(r["tag_name"] for r in releases if not r["draft"] and r["tag_name"].startswith("dev-"))


def main(args):
    if not args or args[0] in ("-h", "--help"):
        print(__doc__)
        return 0
    cmd = args[0]
    if cmd == "fetch" and len(args) == 3:
        fetch(args[1], args[2])
        return 0
    if cmd == "compare" and len(args) >= 3:
        opts = dict(zip(args[3::2], args[4::2]))
        return 1 if compare(args[1], args[2], opts.get("--out"), opts.get("--report"),
                            opts.get("--only")) else 0
    if cmd == "phone" and len(args) == 3:
        phone(args[1], args[2])
        return 0
    if cmd == "build" and len(args) == 2:
        return build(args[1])
    if cmd == "release" and len(args) == 1:
        return release()
    if cmd == "review":
        branch = args[1] if len(args) > 1 else subprocess.check_output(
            ["git", "branch", "--show-current"], cwd=ROOT, text=True).strip()
        top = os.path.join(ROOT, "build", "dev", "shots")
        fetch(branch, top)
        with open(os.path.join(top, "compare.txt")) as f:
            report = f.read()
        print(report, end="")
        return 1 if any(line.startswith(("CHANGED", "MISSING")) for line in report.splitlines()) else 0
    print(__doc__)
    return 2


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
