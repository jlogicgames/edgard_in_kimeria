#!/usr/bin/env python3
"""Generate the project-original music jingles (stdlib only, deterministic).

Music is not an effect: it is streamed as a libGDX Music track behind the Options "Music" switch, so it has its own
generator and its own gates (tools/test_generate_music.py) and stays out of generate_sounds.py's effect tables. It reuses that
module's format (plain PCM 16-bit mono 44.1 kHz WAV) and filters. Every random source uses a fixed seed.

    python3 tools/audio/generate_music.py            # write into assets/audio
    python3 tools/audio/generate_music.py --out DIR  # write into DIR instead (used by the unit test)

Outputs: exit_fanfare.wav, the exit fanfare: a level's end, the hero salutes with the raised sword (D79 "disappear" clip, 3 s).
The tune is original: a rising I - IV - V - I of triplet runs in C major, brass over a pad, timpani on every arrival and a
cymbal on the last chord, the heroic fanfare of the DOS adventure era. See docs/SOUND_DIRECTION.md, "Music".
"""
from __future__ import annotations

import argparse
import math
import random
from pathlib import Path

from generate_sounds import SAMPLE_RATE, finish_rms, lowpass, n_samples, noise, write_wav

# ---------------------------------------------------------------- the fanfare
FANFARE_SECONDS = 3.0        # exactly the checkpoint's 3 s salute (Player.reachedCheckpoint): it ends as the next level loads
FANFARE_RMS_DB = -19.0       # a jingle, as loud as the voice effects (-17 to -19 dBFS), well over the story track (-25.7)
FANFARE_PEAK_CAP_DB = -3.0   # headroom; the effects' cap is -2
FANFARE_SEED = 9401          # the cymbal's and the timpani's noise
FANFARE_FADE_OUT = 0.12      # s, the last chord dies away instead of being cut at the file's end

STEP = 0.15                  # s, one note of a triplet run; a run is three of them, a held note three more
# (start s, length s, MIDI note): C major, then F, then G, then home on a high C. Every melody note is a chord tone.
FANFARE_LEAD = ((0.00, STEP, 67), (0.15, STEP, 72), (0.30, STEP, 76), (0.45, 3 * STEP, 79),        # G4 C5 E5, G5 held (C)
                (0.90, STEP, 69), (1.05, STEP, 72), (1.20, STEP, 77), (1.35, 3 * STEP, 81),        # A4 C5 F5, A5 held (F)
                (1.80, STEP, 71), (1.95, STEP, 74), (2.10, STEP, 79),                              # B4 D5 G5 (G)
                (2.25, 0.65, 84))                                                                  # C6, home (C)
# (start, length, notes): sustained triads under the held notes, one octave and more below the lead.
FANFARE_PAD = ((0.45, 0.45, (60, 64, 67)), (0.90, 0.90, (65, 69, 72)), (1.80, 0.45, (67, 71, 74)),
               (2.25, 0.65, (60, 64, 67, 72)))
# (start, length, MIDI note): the root of each chord, an octave and a half under the lead (a small speaker still plays it).
FANFARE_BASS = ((0.45, 0.45, 48), (0.90, 0.90, 53), (1.80, 0.45, 55), (2.25, 0.65, 48), (2.25, 0.65, 60))
FANFARE_TIMPANI = ((0.45, 0.35), (0.90, 0.35), (1.80, 0.40), (2.25, 0.50))   # (start s, gain): every arrival
FANFARE_CYMBAL_START = 2.25  # s, with the last chord
FANFARE_CYMBAL_GAIN = 0.40
FANFARE_CYMBAL_TAU = 0.30    # s
FANFARE_CYMBAL_CUTOFF = 5000.0   # Hz, the noise above this is the crash

LEAD_GAIN, PAD_GAIN, BASS_GAIN = 0.34, 0.095, 0.11   # measured per layer: lead -15, pad -22, bass -22 dBFS RMS
BRASS_ATTACK = 0.018         # s, a blown note starts soft
BRASS_RELEASE = 0.05         # s, the note stops a little after its length
BRASS_DETUNE = 0.0035        # the two saws of one voice are this far apart: a chorus, not a single buzz
BRASS_HARMONICS = 10         # sawtooth partials, fewer above the Nyquist limit
# Brass opens as it is blown: the partials fall by exp(-dark) per step, dark going from DARK_START to DARK_END in SWELL s.
BRASS_DARK_START, BRASS_DARK_END, BRASS_SWELL = 0.55, 0.16, 0.10
PAD_DARK = 0.45              # the pad is softer and does not swell
BASS_DARK, BASS_HARMONICS = 0.9, 4
PAD_ATTACK = 0.05

TIMPANI_LENGTH = 0.55        # s
TIMPANI_HZ = (118.0, 68.0)   # the pitch falls from the first to the second as the head is struck
TIMPANI_DROP_TAU, TIMPANI_TAU = 0.05, 0.20   # s: the pitch drop and the level decay
TIMPANI_CLICK = 0.012        # s of low-passed noise at the strike
TIMPANI_CLICK_GAIN, TIMPANI_CLICK_CUTOFF = 0.5, 900.0

ECHO_DELAY, ECHO_FEEDBACK, ECHO_MIX = 0.11, 0.28, 0.32   # a small hall round the whole tune
DRIVE = 1.6                  # soft saturation (tanh): the crude, buzzy character of docs/SOUND_DIRECTION.md


def midi_hz(note: int) -> float:
    return 440.0 * 2.0 ** ((note - 69) / 12.0)


def add_into(out: list[float], start: float, x: list[float]) -> None:
    i0 = n_samples(start)
    for i, v in enumerate(x):
        if i0 + i >= len(out):
            break
        out[i0 + i] += v


def tone(start: float, length: float, note: int, gain: float, attack: float, dark: tuple[float, float], swell: float,
         harmonics: int, detune: float) -> list[float]:
    """Two detuned band-limited sawtooth voices (or one when detune is 0); the partials fall by exp(-dark) per step."""
    n = n_samples(length + BRASS_RELEASE)
    na, nl = max(n_samples(attack), 1), n_samples(length)
    out = [0.0] * n
    freqs = (midi_hz(note),) if detune == 0 else (midi_hz(note) * (1 - detune), midi_hz(note) * (1 + detune))
    for f in freqs:
        count = max(1, min(harmonics, int(SAMPLE_RATE * 0.45 / f)))
        step = 2.0 * math.pi * f / SAMPLE_RATE
        for i in range(n):
            t = i / SAMPLE_RATE
            env = min(i / na, 1.0) * (1.0 if i < nl else max(0.0, 1.0 - (i - nl) / (n - nl)))
            ratio = math.exp(-(dark[0] + (dark[1] - dark[0]) * min(t / swell, 1.0)))
            amp, s, phase = 1.0, 0.0, step * i
            for k in range(1, count + 1):
                s += amp * math.sin(k * phase) / k
                amp *= ratio
            out[i] += gain * env * s / len(freqs)
    return out


def brass(start: float, length: float, note: int) -> list[float]:
    return tone(start, length, note, LEAD_GAIN, BRASS_ATTACK, (BRASS_DARK_START, BRASS_DARK_END), BRASS_SWELL,
                BRASS_HARMONICS, BRASS_DETUNE)


def pad(start: float, length: float, note: int) -> list[float]:
    return tone(start, length, note, PAD_GAIN, PAD_ATTACK, (PAD_DARK, PAD_DARK), 1.0, 6, BRASS_DETUNE)


def bass(start: float, length: float, note: int) -> list[float]:
    return tone(start, length, note, BASS_GAIN, BRASS_ATTACK, (BASS_DARK, BASS_DARK), 1.0, BASS_HARMONICS, 0.0)


def timpani(rng: random.Random, gain: float) -> list[float]:
    n = n_samples(TIMPANI_LENGTH)
    click = lowpass(noise(rng, n_samples(TIMPANI_CLICK)), TIMPANI_CLICK_CUTOFF)
    out, phase = [0.0] * n, 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        phase += 2.0 * math.pi * (TIMPANI_HZ[1] + (TIMPANI_HZ[0] - TIMPANI_HZ[1]) * math.exp(-t / TIMPANI_DROP_TAU)) / SAMPLE_RATE
        out[i] = gain * min(i / n_samples(0.002), 1.0) * math.exp(-t / TIMPANI_TAU) * math.sin(phase)
    for i, v in enumerate(click):
        out[i] += gain * TIMPANI_CLICK_GAIN * v * (1.0 - i / len(click))
    return out


def cymbal(rng: random.Random, length: float) -> list[float]:
    n = n_samples(length)
    raw = noise(rng, n)
    soft = lowpass(raw, FANFARE_CYMBAL_CUTOFF)
    return [FANFARE_CYMBAL_GAIN * (a - b) * math.exp(-i / SAMPLE_RATE / FANFARE_CYMBAL_TAU) for i, (a, b) in enumerate(zip(raw, soft))]


def echo(x: list[float]) -> list[float]:
    d = n_samples(ECHO_DELAY)
    wet = [0.0] * len(x)
    for i in range(d, len(x)):
        wet[i] = x[i - d] + ECHO_FEEDBACK * wet[i - d]
    return [a + ECHO_MIX * b for a, b in zip(x, wet)]


def exit_fanfare() -> list[float]:
    rng = random.Random(FANFARE_SEED)
    out = [0.0] * n_samples(FANFARE_SECONDS)
    for start, length, note in FANFARE_LEAD:
        add_into(out, start, brass(start, length, note))
    for start, length, notes in FANFARE_PAD:
        for note in notes:
            add_into(out, start, pad(start, length, note))
    for start, length, note in FANFARE_BASS:
        add_into(out, start, bass(start, length, note))
    for start, gain in FANFARE_TIMPANI:
        add_into(out, start, timpani(rng, gain))
    add_into(out, FANFARE_CYMBAL_START, cymbal(rng, FANFARE_SECONDS - FANFARE_CYMBAL_START))
    out = [math.tanh(DRIVE * v) for v in echo(out)]
    nf = n_samples(FANFARE_FADE_OUT)
    for i in range(nf):
        out[-1 - i] *= i / nf
    return finish_rms(out, FANFARE_RMS_DB, FANFARE_PEAK_CAP_DB)


GAME_MUSIC = {"exit_fanfare.wav": exit_fanfare}


def generate(out_dir: Path) -> list[Path]:
    written = []
    for name, fn in GAME_MUSIC.items():
        write_wav(out_dir / name, fn())
        written.append(out_dir / name)
    return written


def main() -> None:
    root = Path(__file__).resolve().parents[2]
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--out", type=Path, help="write into this directory instead of assets/audio")
    args = ap.parse_args()
    for p in generate(args.out or root / "assets" / "audio"):
        print(p)


if __name__ == "__main__":
    main()
