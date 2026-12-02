from __future__ import annotations

import math
import struct
import sys
import tempfile
import unittest
import wave
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent / "audio"))
import generate_music as gm  # noqa: E402

ROOT = Path(__file__).resolve().parents[1]
CHECKPOINT_SECONDS = 3.0     # Player.checkpointTimer: the level loads when it runs out, so the fanfare must not outlast it
RMS_TOLERANCE_DB = 0.5


def read(path: Path):
    with wave.open(str(path)) as w:
        n = w.getnframes()
        return w.getnchannels(), w.getsampwidth(), w.getframerate(), struct.unpack("<%dh" % n, w.readframes(n))


def power(samples, rate: int, hz: float, start: float, length: float) -> float:
    """Goertzel power of one frequency in a window."""
    a, b = int(start * rate), int((start + length) * rate)
    coef = 2.0 * math.cos(2.0 * math.pi * hz / rate)
    s1 = s2 = 0.0
    for v in samples[a:b]:
        s1, s2 = v + coef * s1 - s2, s1
    return s1 * s1 + s2 * s2 - coef * s1 * s2


def band(samples, rate: int, note: int, start: float, length: float) -> float:
    """Power of a MIDI note, summed over the two detuned voices of one tone (BRASS_DETUNE apart) and the centre."""
    hz = gm.midi_hz(note)
    return sum(power(samples, rate, hz * k, start, length) for k in (1 - gm.BRASS_DETUNE, 1.0, 1 + gm.BRASS_DETUNE))


def strongest(samples, rate: int, start: float, length: float, low: int = 55, high: int = 96) -> int:
    """The MIDI note whose pitch is strongest in the window."""
    return max(range(low, high + 1), key=lambda m: band(samples, rate, m, start, length))


class GenerateMusicTest(unittest.TestCase):
    def test_deterministic_and_contract(self) -> None:
        with tempfile.TemporaryDirectory() as a, tempfile.TemporaryDirectory() as b:
            gm.generate(Path(a))
            gm.generate(Path(b))
            for name in gm.GAME_MUSIC:
                self.assertEqual((Path(a) / name).read_bytes(), (Path(b) / name).read_bytes(), name)
                head = (Path(a) / name).read_bytes()[:36]
                # libGDX's decoder needs RIFF/WAVE, a 16-byte plain-PCM "fmt " chunk (tag 1), no EXTENSIBLE.
                self.assertEqual((head[:4], head[8:16], struct.unpack("<IH", head[16:22])), (b"RIFF", b"WAVEfmt ", (16, 1)), name)
                ch, width, rate, s = read(Path(a) / name)
                self.assertEqual((ch, width, rate), (1, 2, gm.SAMPLE_RATE), name)
                self.assertLess(abs(sum(s) / len(s)) / 32768.0, 0.001, name)
                self.assertEqual((s[0], s[-1]), (0, 0), name)

    def test_shipped_files_match_generator(self) -> None:
        """assets/audio must be what the script produces, so regenerating is a no-op."""
        with tempfile.TemporaryDirectory() as a:
            gm.generate(Path(a))
            for name in gm.GAME_MUSIC:
                self.assertEqual((Path(a) / name).read_bytes(), (ROOT / "assets/audio" / name).read_bytes(), name)

    def test_fanfare_fits_the_salute_and_sits_at_the_voice_level(self) -> None:
        ch, width, rate, s = read(ROOT / "assets/audio/exit_fanfare.wav")
        seconds = len(s) / rate
        self.assertTrue(2.9 <= seconds <= CHECKPOINT_SECONDS, seconds)   # ends with the salute, never into the next level
        f = [v / 32768.0 for v in s]
        rms_db = 20 * math.log10(math.sqrt(sum(v * v for v in f) / len(f)))
        self.assertAlmostEqual(rms_db, gm.FANFARE_RMS_DB, delta=RMS_TOLERANCE_DB)
        self.assertLessEqual(max(abs(v) for v in f), 10 ** (gm.FANFARE_PEAK_CAP_DB / 20) + 1e-4)
        self.assertGreater(max(abs(v) for v in f[: len(f) // 2]), 0.05)   # not a near-silent render
        tail = max(abs(v) for v in f[-gm.n_samples(0.01):])
        self.assertLess(tail, 0.01)                                          # dies away, no cut at the end

    def test_the_tune_is_the_one_written(self) -> None:
        """The pickup climbs G4 C5 E5 and the last chord is C major: C6, G4, E4, C4 and a C3 root, no foreign pitch."""
        _, _, rate, s = read(ROOT / "assets/audio/exit_fanfare.wav")
        pickup = [strongest(s, rate, start + 0.03, 0.09) for start in (0.00, 0.15, 0.30)]
        self.assertEqual(pickup, [67, 72, 76], pickup)
        for note in (84, 67, 64, 60, 48):   # the chord tones stand out of their semitone neighbours by at least 20 dB
            for foreign in (note + 1, note - 1):
                self.assertGreater(band(s, rate, note, 2.4, 0.4), 100 * band(s, rate, foreign, 2.4, 0.4), (note, foreign))
        peak_time = max(range(0, len(s), 441), key=lambda i: abs(s[i]))
        self.assertGreater(peak_time / rate, 0.4)   # the pickup is quieter than the arrival: the fanfare builds

    def test_the_lead_only_climbs_through_chord_tones(self) -> None:
        """Every melody note is a tone of the chord that sounds with it (C: 0 4 7, F: 5 9 0, G: 7 11 2, mod 12)."""
        chords = ((0.0, 0.9, (0, 4, 7)), (0.9, 1.8, (5, 9, 0)), (1.8, 2.25, (7, 11, 2)), (2.25, 3.0, (0, 4, 7)))
        for start, _, note in gm.FANFARE_LEAD:
            tones = next(t for a, b, t in chords if a <= start < b)
            self.assertIn(note % 12, tones, (start, note))
        self.assertEqual(max(start + length for start, length, _ in gm.FANFARE_LEAD), 2.9)


if __name__ == "__main__":
    unittest.main()
