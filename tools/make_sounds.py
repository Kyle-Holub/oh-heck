#!/usr/bin/env python3
"""
Makes the game's generated sound effects as mono Ogg Vorbis files at the lowest quality (short, lo-fi sounds, a
fifth the size of WAV), except the tick: a twentieth of a second is smaller as WAV than Vorbis's headers alone, and
the desktop's Vorbis decoder plays nothing of a stream that short. The button presses, which sound
like a tavern, quietly: buttons give a soft whoosh, and going back (or a bid the dealer may not make) a
tankard set down on a wooden table. The table's accents keep to
the same old-tavern palette: wood, felt, paper, coins, wax, brass, a drum, a heavy door and footsteps on stone.

It also makes the muffled copy of the music (assets/music/backTrack_muffled.mp3: the track low-passed, as if
heard through a wall), which the game crossfades to while your bid hangs on the last trick, and a muffled, warbling
copy, in the output dir's muffled/ folder, of each effect that can sound then, which the game plays instead at that
moment. Both need ffmpeg.

Usage: python3 tools/make_sounds.py [output dir, default assets/sfx]   (needs numpy, and ffmpeg for the copies)
"""
import os
import subprocess
import sys
import wave

import numpy as np

RATE = 22050


def tankard():
    """A pewter tankard set down on a wooden table: a short, warm knock of wood with a faint metal ring."""
    rng = np.random.default_rng(5)
    t = np.arange(int(RATE * 0.35)) / RATE
    wood = (np.sin(2 * np.pi * 150 * t) + 0.6 * np.sin(2 * np.pi * 310 * t) + 0.3 * np.sin(2 * np.pi * 520 * t)) * np.exp(-t / 0.035)
    thud = rng.normal(0, 1, len(t))
    thud = np.convolve(thud, np.ones(12) / 12, mode="same") * np.exp(-t / 0.012) * 1.2
    ring = (np.sin(2 * np.pi * 1180 * t) + 0.5 * np.sin(2 * np.pi * 2730 * t)) * np.exp(-t / 0.09) * 0.18
    sound = (wood + thud + ring) * np.minimum(1, t / 0.001)
    return sound / np.abs(sound).max() * 0.2


def seconds(length):
    return np.arange(int(RATE * length)) / RATE


def band_noise(length, low, high, seed):
    """White noise kept between two frequencies."""
    n = int(RATE * length)
    spectrum = np.fft.rfft(np.random.default_rng(seed).normal(0, 1, n))
    freqs = np.fft.rfftfreq(n, 1 / RATE)
    spectrum[(freqs < low) | (freqs > high)] = 0
    out = np.fft.irfft(spectrum, n)
    return out / max(1e-9, np.abs(out).max())


def ring(freqs, amps, decays, length):
    t = seconds(length)
    return sum(a * np.exp(-t / d) * np.sin(2 * np.pi * f * t) for f, a, d in zip(freqs, amps, decays))


def level(sound, peak):
    return sound / max(1e-9, np.abs(sound).max()) * peak


def thump():
    """Your own card landing: felt over wood, low and soft."""
    t = seconds(0.18)
    body = ring((95, 190, 300), (1, 0.4, 0.2), (0.045, 0.03, 0.02), 0.18)
    return level(body + band_noise(0.18, 200, 1500, 1) * np.exp(-t / 0.01) * 0.5, 0.22)


def knock():
    """A knuckle on the table: your turn."""
    t = seconds(0.12)
    wood = ring((240, 510, 830), (1, 0.5, 0.25), (0.025, 0.015, 0.01), 0.12)
    return level(wood + band_noise(0.12, 800, 4000, 2) * np.exp(-t / 0.003) * 0.4, 0.14)


def thup():
    """A dull, muffled no."""
    t = seconds(0.14)
    return level(ring((120, 180), (1, 0.4), (0.04, 0.025), 0.14) + band_noise(0.14, 80, 600, 3) * np.exp(-t / 0.02) * 0.6, 0.2)


def whump():
    """A trump coming down on another suit's lead: deep and heavy."""
    t = seconds(0.3)
    f = 85 - 30 * np.minimum(1, t / 0.15)
    body = np.sin(2 * np.pi * np.cumsum(f) / RATE) * np.exp(-t / 0.09)
    return level(body + band_noise(0.3, 60, 900, 4) * np.exp(-t / 0.02) * 0.5, 0.26)


def sweep():
    """Cards raked across the felt."""
    t = seconds(0.28)
    env = np.sin(np.pi * np.minimum(1, t / 0.28)) ** 1.5
    return level(band_noise(0.28, 900, 5000, 5) * env, 0.1)


def coin():
    """A coin dropped on the table: a bright ting and a small bounce."""
    first = ring((3150, 4870, 7900), (1, 0.6, 0.3), (0.25, 0.12, 0.06), 0.7)
    second = ring((3150, 4870), (0.35, 0.2), (0.12, 0.06), 0.55)
    mix = first.copy()
    start = int(RATE * 0.11)
    mix[start:start + len(second)] += second[:len(mix) - start]
    return level(mix, 0.13)


def crackle():
    """A pinch of hearth crackle, for the momentum chevrons."""
    rng = np.random.default_rng(6)
    out = np.zeros(int(RATE * 0.3))
    for _ in range(9):
        at = rng.integers(0, len(out) - 200)
        pop = band_noise(0.006, 1500, 7000, int(rng.integers(1000))) * np.exp(-seconds(0.006) / 0.0015) * rng.uniform(0.3, 1)
        out[at:at + len(pop)] += pop
    return level(out, 0.12)


def stamp():
    """A wax seal pressed home: a soft wooden thud with a squash."""
    t = seconds(0.2)
    return level(ring((90, 170), (1, 0.4), (0.05, 0.03), 0.2) + band_noise(0.2, 300, 2500, 7) * np.exp(-t / 0.03) * 0.5, 0.22)


def riffle():
    """Cards riffling: a run of small paper snaps, quickening."""
    out = np.zeros(int(RATE * 0.38))
    at = 0.0
    for k in range(16):
        snap = band_noise(0.008, 2000, 6000, 20 + k) * np.exp(-seconds(0.008) / 0.002) * (0.5 + 0.5 * np.sin(np.pi * k / 15))
        i = int(RATE * at)
        out[i:i + len(snap)] += snap[:len(out) - i]
        at += 0.03 - 0.0012 * k
    return level(out, 0.12)


def paper():
    """A card slid off the table: a soft paper whisper."""
    t = seconds(0.3)
    return level(band_noise(0.3, 2500, 7000, 8) * np.sin(np.pi * t / 0.3) ** 2, 0.06)


def drum():
    """One low drum hit, for sudden death."""
    t = seconds(0.6)
    f = 70 - 20 * np.minimum(1, t / 0.2)
    body = np.sin(2 * np.pi * np.cumsum(f) / RATE) * np.exp(-t / 0.18)
    return level(body + band_noise(0.6, 100, 1200, 9) * np.exp(-t / 0.03) * 0.4, 0.3)


def tick():
    """A coin counted onto the pile."""
    return level(ring((4200, 6100), (1, 0.4), (0.012, 0.008), 0.05), 0.07)


def door():
    """A heavy oak door opening on a hall: an iron latch lifting with a low wooden knock, then the leaves
    swinging through still air, with the hall's echo behind. No hinge squeal."""
    rng = np.random.default_rng(21)
    length = 1.3
    t = seconds(length)
    out = np.zeros(len(t))
    knock = ring((170, 410, 1150, 2350), (1, 0.45, 0.25, 0.12), (0.07, 0.035, 0.015, 0.008), 0.35)
    knock[:60] += rng.normal(0, 0.6, 60) * np.exp(-np.arange(60) / 12)
    out[:len(knock)] += knock
    swing_from = int(RATE * 0.1)
    swing_t = t[: len(t) - swing_from]
    swing = band_noise(length - 0.1, 90, 650, 22)[: len(swing_t)] * np.sin(np.pi * np.minimum(1, swing_t / 1.0)) ** 1.5
    out[swing_from:swing_from + len(swing)] += swing * 0.55
    echo = np.zeros(len(out))
    for delay, gain in ((0.11, 0.35), (0.23, 0.2), (0.37, 0.1)):
        d = int(RATE * delay)
        echo[d:] += out[:-d] * gain
    return level((out + echo) * np.minimum(1, t / 0.002), 0.16)


def footsteps():
    """Walking down the torchlit passage to the champion: five unhurried steps on stone, each a heel and a soft
    scuff, with the passage's echo behind them and a low breath of torch flame under it all; as long as the walk."""
    length = 2.4
    t = seconds(length)
    out = np.zeros(len(t))
    for i, at in enumerate((0.12, 0.58, 1.02, 1.44, 1.84)):
        step_t = seconds(0.16)
        heel = ring((95, 160, 410), (1, 0.5, 0.2), (0.03, 0.02, 0.01), 0.16)
        scuff = band_noise(0.16, 300, 2200, 60 + i) * np.exp(-step_t / 0.025) * 0.35
        start = int(RATE * at)
        out[start:start + len(heel)] += (heel + scuff) * (0.8 + 0.05 * i)
    echo = np.zeros(len(out))
    for delay, gain in ((0.07, 0.4), (0.15, 0.25), (0.26, 0.12)):
        d = int(RATE * delay)
        echo[d:] += out[:-d] * gain
    flame = band_noise(length, 60, 380, 66) * np.sin(np.pi * t / length) * 0.18
    return level(out + echo + flame, 0.2)


def medal():
    """A medal set down: a heavier metal clink."""
    return level(ring((1480, 3910, 6200), (1, 0.45, 0.2), (0.3, 0.12, 0.05), 0.6), 0.13)


def whoosh():
    """A card turned over between screens: a soft rush of air."""
    t = seconds(0.22)
    return level(band_noise(0.22, 400, 2500, 10) * np.sin(np.pi * t / 0.22) ** 2, 0.06)


def latch():
    """A brass latch: click and clack."""
    click = ring((2600, 5100), (1, 0.4), (0.008, 0.004), 0.04)
    out = np.zeros(int(RATE * 0.09))
    out[:len(click)] += click
    out[int(RATE * 0.035):int(RATE * 0.035) + len(click)] += click * 0.6
    return level(out, 0.1)


def crack():
    """Trumps broken: a sharp, glassy snap and a smaller one after it."""
    t = seconds(0.03)
    snap = band_noise(0.03, 2000, 9000, 77) * np.exp(-t / 0.006)
    glass = ring((3100, 4700, 7300), (0.6, 0.4, 0.25), (0.03, 0.02, 0.012), 0.12)
    out = np.zeros(int(RATE * 0.16))
    out[:len(glass)] += glass
    out[:len(snap)] += snap
    late = int(RATE * 0.028)
    out[late:late + len(snap)] += snap * 0.45
    return level(out, 0.12)


def bell():
    """The halfway bell: a brass handbell's bright strike and long, shimmering ring."""
    t = seconds(2.2)
    partials = ((620, 1.0, 1.4), (1240, 0.5, 0.9), (1490, 0.35, 0.8), (1860, 0.3, 0.6), (2610, 0.18, 0.35))
    out = sum(a * np.exp(-t / d) * np.sin(2 * np.pi * f * t) * (1 + 0.08 * np.sin(2 * np.pi * 5 * t)) for f, a, d in partials)
    strike = band_noise(0.02, 1500, 7000, 5) * np.exp(-seconds(0.02) / 0.004)
    out[:len(strike)] += strike * 0.6
    return level(out, 0.3)


def chalk():
    """Chalk on a slate: a short gritty scratch in three strokes."""
    out = np.zeros(int(RATE * 0.32))
    for i, at in enumerate((0.0, 0.11, 0.2)):
        n = band_noise(0.08, 1200, 6000, 40 + i)
        env = np.sin(np.pi * np.arange(len(n)) / len(n)) * (0.6 + 0.4 * np.abs(np.sin(np.arange(len(n)) / RATE * 2 * np.pi * 90)))
        start = int(RATE * at)
        out[start:start + len(n)] += n * env
    return level(out, 0.08)


VORBIS = ["-c:a", "libvorbis", "-q:a", "0", "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact"]


def write(path, samples):
    data = (np.clip(samples, -1, 1) * 32767).astype("<i2").tobytes()
    pcm = path if path.endswith(".wav") else path + ".wav"
    with wave.open(pcm, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(data)
    if pcm != path:
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", pcm] + VORBIS + [path], check=True)
        os.remove(pcm)


def muffled_music(music_dir):
    """The music low-passed twice at 700 Hz, so the bass and warmth stay and the detail goes, the same length as
    the original so the game can switch between them at the same moment; mono at 16 kHz and 16 kbps, since
    nothing it keeps needs more."""
    source = os.path.join(music_dir, "backTrack.mp3")
    target = os.path.join(music_dir, "backTrack_muffled.mp3")
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", source, "-af", "lowpass=f=700,lowpass=f=700",
                    "-ar", "16000", "-ac", "1", "-b:a", "16k", "-map_metadata", "-1", "-fflags", "+bitexact",
                    "-flags:a", "+bitexact", target], check=True)
    print("wrote", target)


def phone_loudness(path):
    """The mean loudness in dB of what a phone speaker plays of a sound file: everything above 400 Hz."""
    report = subprocess.run(["ffmpeg", "-hide_banner", "-i", path, "-af", "highpass=f=400,volumedetect", "-f", "null", "-"],
                            capture_output=True, text=True, check=True).stderr
    return float(report.split("mean_volume:")[1].split()[0])


def render(source, effect, target):
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", source, "-af", effect, "-ar", str(RATE), "-ac", "1"]
                   + VORBIS + [target], check=True)


MUFFLED = ("knock", "playCard", "sweep", "thup", "whump")


def muffled_copies(sfx_dir):
    """Each effect in MUFFLED pitched down by over a quarter (and so slowed), squeezed into the 300-2000 Hz band a phone speaker
    still plays, warbled deeply at 5 Hz and echoed twice, then set to the loudness its source has on a phone speaker,
    as mono Ogg Vorbis at the effects' rate, named after its source with an .ogg ending."""
    muffled_dir = os.path.join(sfx_dir, "muffled")
    os.makedirs(muffled_dir, exist_ok=True)
    lowered = int(RATE * 0.72)
    effect = (f"aresample={RATE},asetrate={lowered},aresample={RATE},highpass=f=300,lowpass=f=2000,lowpass=f=2000,"
              "vibrato=f=5:d=1.0,aecho=0.8:0.8:110|220:0.5|0.3")
    for name in sorted(os.listdir(sfx_dir)):
        source = os.path.join(sfx_dir, name)
        if os.path.splitext(name)[0] not in MUFFLED:
            continue
        target = os.path.join(muffled_dir, os.path.splitext(name)[0] + ".ogg")
        render(source, effect, target)
        render(source, f"{effect},volume={phone_loudness(source) - phone_loudness(target):.1f}dB,alimiter=limit=0.9", target)
        print("wrote", target)


if __name__ == "__main__":
    out = sys.argv[1] if len(sys.argv) > 1 else "assets/sfx"
    os.makedirs(out, exist_ok=True)
    for name, samples in (("tankard.ogg", tankard()), ("thump.ogg", thump()), ("knock.ogg", knock()),
                          ("thup.ogg", thup()), ("whump.ogg", whump()), ("sweep.ogg", sweep()), ("coin.ogg", coin()),
                          ("crackle.ogg", crackle()), ("stamp.ogg", stamp()), ("riffle.ogg", riffle()), ("paper.ogg", paper()),
                          ("drum.ogg", drum()), ("tick.wav", tick()), ("door.ogg", door()), ("medal.ogg", medal()),
                          ("whoosh.ogg", whoosh()), ("latch.ogg", latch()), ("crack.ogg", crack()),
                          ("bell.ogg", bell()), ("chalk.ogg", chalk()), ("footsteps.ogg", footsteps())):
        write(os.path.join(out, name), samples)
        print("wrote", os.path.join(out, name))
    muffled_music(os.path.join(os.path.dirname(out), "music"))
    muffled_copies(out)
