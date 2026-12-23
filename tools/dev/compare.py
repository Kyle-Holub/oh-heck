#!/usr/bin/env python3
"""Compares what two versions of the game recorded (see compare.sh, which runs this).

Usage: compare.py <old> <new> <out> <run>...   where <old>/<run> and <new>/<run> each hold log.txt and frames.bin,
and the before/after pictures go in <out>

Tidying a sum can change its last digit, which moves a pixel by one step of brightness: that counts as rounding when
few pixels move. Anything more is a difference.
"""
import concurrent.futures
import itertools
import os
import struct
import sys
import zlib

import numpy as np
from PIL import Image

W, H = 780, 360
ROUNDING_STEP, ROUNDING_PIXELS = 1, W * H // 500
WORST = 6


def frames(path):
    """(frame number, packed pixels) for each picture; a run that stopped early may end partway through one."""
    with open(path, "rb") as f:
        while len(head := f.read(8)) == 8:
            number, length = struct.unpack(">ii", head)
            packed = f.read(length)
            if len(packed) == length:
                yield number, packed


def picture(packed):
    return np.frombuffer(zlib.decompress(packed), np.uint8).reshape(H, W, 4)[::-1, :, :3]


def lines(path):
    with open(path, encoding="utf-8") as f:
        return f.read().splitlines()


def state_of(log, frame):
    """The state on screen in a frame: its line starts with the next frame's number."""
    return next((l.split()[1] for l in log if l.startswith(f"{frame + 1} ")), "?")


def first_difference(old, new):
    for i, (a, b) in enumerate(itertools.zip_longest(old, new, fillvalue="(nothing)")):
        if a != b:
            return f"line {i + 1} of log.txt: was \"{a.strip()}\", now \"{b.strip()}\""
    return None


def save_worst(folder, run, worst, log):
    for step, moved, number, a, b in sorted(worst, key=lambda w: w[:2], reverse=True)[:WORST]:
        name = f"{run}-{number}-{state_of(log, number).replace(':', '-')}.png"
        Image.fromarray(np.vstack([picture(a), picture(b)])).save(os.path.join(folder, name))
        print(f"    frame {number} ({state_of(log, number)}): {moved} pixels, by up to {step}/255 -> {name}")


def compare(old_dir, new_dir, run):
    """Both logs, how many pictures are identical and within rounding, and the ones that differ most."""
    old, new = os.path.join(old_dir, run), os.path.join(new_dir, run)
    old_log, new_log = lines(os.path.join(old, "log.txt")), lines(os.path.join(new, "log.txt"))
    same = rounded = 0
    worst = []
    for (number, a), (_, b) in zip(frames(os.path.join(old, "frames.bin")), frames(os.path.join(new, "frames.bin"))):
        if a == b:
            same += 1
            continue
        gap = np.abs(picture(a).astype(np.int16) - picture(b)).max(axis=2)
        step, moved = int(gap.max()), int((gap > 0).sum())
        if step <= ROUNDING_STEP and moved <= ROUNDING_PIXELS:
            rounded += 1
        else:
            worst.append((step, moved, number, a, b))
            if len(worst) > 4 * WORST:
                worst = sorted(worst, key=lambda w: w[:2], reverse=True)[:WORST] + worst[-WORST:]
    return old_log, new_log, same, rounded, worst


def main(old, new, out, runs):
    differ = False
    with concurrent.futures.ProcessPoolExecutor() as pool:
        results = list(pool.map(compare, [old] * len(runs), [new] * len(runs), runs))
    for run, (old_log, new_log, same, rounded, worst) in zip(runs, results):
        name = f"wander {run}" if run.isdigit() else run
        print(f"{name}: {same} pictures identical, {rounded} within rounding, {'some' if worst else 'none'} different")
        logged = first_difference(old_log, new_log)
        if logged:
            print(f"    what happened differs from {logged}")
        save_worst(out, run, worst, new_log)
        for side, log in ((old, old_log), (new, new_log)):
            if not log or not log[-1].startswith("ended"):
                print(f"    a run stopped early: see {os.path.join(side, run, 'output.txt')}")
                differ = True
        differ |= bool(logged or worst)
    print("DIFFERENT: see the pictures in build/dev/compare (before above, after below)" if differ else "IDENTICAL")
    return 1 if differ else 0


if __name__ == "__main__":
    if len(sys.argv) < 5:
        sys.exit(__doc__)
    sys.exit(main(*sys.argv[1:4], sys.argv[4:]))
