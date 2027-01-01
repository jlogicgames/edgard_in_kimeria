from __future__ import annotations

import math
import struct
import sys
import tempfile
import unittest
import wave
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent / "audio"))
import generate_sounds as gs  # noqa: E402

ROOT = Path(__file__).resolve().parents[1]
# Played with Sound.loop (the wall rumble lasts as long as the wall moves): periodic, no edge fade.
LOOPED = {"wall_rumble.wav", "keepalive.wav"}
# name -> (min seconds, max seconds)
BOUNDS = {"jump.wav": (0.12, 0.20), "hit.wav": (0.22, 0.34), "bounce.wav": (0.17, 0.26), "collect.wav": (0.16, 0.26),
          "disappear.wav": (0.45, 0.65), "boss_hit.wav": (0.19, 0.30), "boss_restore.wav": (0.32, 0.48), "button_click.wav": (0.10, 0.16),
          "dust_puff.wav": (0.10, 0.18), "wall_rumble.wav": (0.9, 1.1),
          "grit_fall.wav": (0.4, 0.6), "explosion.wav": (0.35, 0.55), "stone_impact.wav": (0.25, 0.35), "keepalive.wav": (0.9, 1.1),
          "branch_impact.wav": (0.36, 0.48),
          "thread.wav": (0.18, 0.26), "deadfall_creak.wav": (0.25, 0.35), "deadfall_knock.wav": (0.14, 0.22),
          "bramble_rustle.wav": (0.30, 0.42), "bramble_lash.wav": (0.12, 0.20),
          "thorn_spring.wav": (0.18, 0.26),
          "hive_buzz.wav": (0.30, 0.40), "stinger_rain.wav": (0.9, 1.1), "hive_fall.wav": (0.35, 0.5),
          "fissure_rumble.wav": (0.25, 0.35), "ember_jet.wav": (0.7, 0.9),
          "leghold_rattle.wav": (0.25, 0.35), "leghold_snap.wav": (0.2, 0.3), "root_creak.wav": (0.25, 0.35), "root_thrust.wav": (0.3, 0.4),
          "fireball_fizzle.wav": (0.3, 0.4), "beetle_notice.wav": (0.18, 0.26), "beetle_windup.wav": (0.35, 0.45),
          "beetle_windup_long.wav": (0.75, 0.85), "beetle_pop.wav": (0.34, 0.46),  # re-centred on the 0.40 s of #559 (D136); was 0.3 to 0.42 for 0.36 s
          "remains_crumble.wav": (0.24, 0.32), "remains_burn.wav": (0.35, 0.45),
          "spider_notice.wav": (0.22, 0.30), "spider_windup.wav": (0.20, 0.30), "spider_windup_long.wav": (0.45, 0.55),
          "spider_leap.wav": (0.12, 0.20), "spider_bite.wav": (0.16, 0.24),
          "spider_drop.wav": (0.21, 0.29), "spider_reel.wav": (0.26, 0.34), "spider_snap.wav": (0.10, 0.14),
          "snail_notice.wav": (0.26, 0.34), "snail_windup.wav": (0.35, 0.45), "snail_windup_long.wav": (0.75, 0.85),
          "snail_spit.wav": (0.13, 0.19), "snail_splat.wav": (0.16, 0.24),
          "frog_notice.wav": (0.28, 0.36), "frog_windup.wav": (0.35, 0.45), "frog_windup_long.wav": (0.75, 0.85), "frog_lash.wav": (0.13, 0.19),
          "trunk_rumble.wav": (0.40, 0.50), "trunk_break.wav": (0.36, 0.44),
          "hedgehog_notice.wav": (0.24, 0.32), "hedgehog_roll.wav": (0.35, 0.45), "hedgehog_roll_long.wav": (0.75, 0.85),
          "hedgehog_clink.wav": (0.12, 0.20),
          "magpie_notice.wav": (0.26, 0.34), "magpie_windup.wav": (0.35, 0.45), "magpie_windup_long.wav": (0.75, 0.85),
          "magpie_throw.wav": (0.13, 0.19), "magpie_burst.wav": (0.18, 0.26),
          "red_mob_notice.wav": (0.24, 0.32), "yellow_mob_notice.wav": (0.26, 0.34),
          "whip_windup.wav": (0.35, 0.45), "whip_windup_long.wav": (0.55, 0.65),
          "boss_sweep_windup.wav": (0.27, 0.35), "boss_sweep_windup_long.wav": (0.42, 0.51),
          "whip_crack.wav": (0.14, 0.18), "boss_sweep.wav": (0.27, 0.33), "boss_sweep_counter.wav": (0.37, 0.43),
          "boss_call.wav": (0.55, 0.65), "boss_blow_charge.wav": (0.40, 0.50), "boss_blow_charge_long.wav": (0.85, 0.95),
          "boss_blow.wav": (0.40, 0.50), "boss_stomp_blast.wav": (0.80, 0.90),
          "spore_puff.wav": (0.26, 0.34), "puffball_burst.wav": (0.40, 0.50),
          "wolf_notice.wav": (0.18, 0.26), "wolf_windup.wav": (0.20, 0.30), "wolf_windup_long.wav": (0.45, 0.55),
          "wolf_lunge.wav": (0.14, 0.22), "wolf_bite.wav": (0.14, 0.22), "wolf_bay.wav": (0.34, 0.46), "wolf_run.wav": (0.10, 0.14),
          "wolf_read.wav": (0.18, 0.26), "wolf_pounce.wav": (0.22, 0.28), "wolf_flinch.wav": (0.12, 0.18), "wolf_leap.wav": (0.22, 0.30),
          "handover.wav": (0.10, 0.16), "elixir.wav": (0.54, 0.64),
          "flying_beetle_notice.wav": (0.24, 0.32), "flying_beetle_windup.wav": (0.35, 0.45),
          "flying_beetle_windup_long.wav": (0.75, 0.85), "flying_beetle_dive.wav": (0.21, 0.29),
          "mosquito_scatter.wav": (0.4, 0.5), "mosquito_die.wav": (0.65, 0.75),
          "owl_notice.wav": (0.46, 0.54), "owl_lids.wav": (0.35, 0.45), "owl_lids_long.wav": (0.75, 0.85), "owl_dive.wav": (0.36, 0.44),
          "snare_whip.wav": (0.26, 0.34), "snare_cut.wav": (0.26, 0.34), "snare_fray.wav": (0.46, 0.54),
          "chase_rustle.wav": (0.35, 0.45), "chase_rustle_long.wav": (0.75, 0.85), "chase_creep.wav": (0.26, 0.34), "chase_lash.wav": (0.26, 0.34),
          "platform_crack.wav": (0.34, 0.42), "page.wav": (0.22, 0.30),
          "decoy_enter.wav": (0.46, 0.56), "decoy_return.wav": (0.26, 0.34),
          "portal_open.wav": (0.96, 1.04), "tablet_piece.wav": (2.66, 2.74),
          "ladder_move.wav": (0.66, 0.78), "lift_move.wav": (0.30, 0.38),
          "wall_creak.wav": (1.40, 1.50), "wall_knock.wav": (0.30, 0.38),
          "flower_open.wav": (0.46, 0.54), "log_rise.wav": (0.76, 0.84),
          "mire_step.wav": (0.20, 0.28), "mire_pull.wav": (0.30, 0.38), "mire_deep.wav": (0.38, 0.46), "mire_free.wav": (0.24, 0.32), "mire_drown.wav": (0.66, 0.74), "water_drown.wav": (0.91, 0.99),
          "crust_crack.wav": (0.18, 0.26), "crust_break.wav": (0.15, 0.23),
          "flood_burst.wav": (0.65, 0.80), "flood_gurgle.wav": (0.68, 0.80)}
# Voice-synth effects (#313): target RMS in dBFS. Converted sounds must stay balanced against the jump (-17.0 dBFS);
# a sound joins this table when its replacement is generated. Whispered dust_puff is level-set by peak and is excluded.
VOICE_RMS_DB = {"jump.wav": -17.0, "hit.wav": -16.5, "bounce.wav": -17.5, "collect.wav": -19.0, "disappear.wav": -18.0,
                "boss_hit.wav": -16.5, "boss_restore.wav": -19.0, "button_click.wav": -19.4,
                "stone_impact.wav": -16.5, "thread.wav": -19.0, "deadfall_creak.wav": -18.5, "deadfall_knock.wav": -17.0,
                "hive_buzz.wav": -19.4, "hive_fall.wav": -19.0, "fissure_rumble.wav": -19.4, "root_creak.wav": -19.4,
                "beetle_notice.wav": -19.0, "beetle_windup.wav": -19.4, "beetle_windup_long.wav": -19.4, "beetle_pop.wav": -16.5,
                "spider_notice.wav": -19.0, "spider_windup.wav": -19.4, "spider_windup_long.wav": -19.4, "spider_bite.wav": -18.0,
                "snail_notice.wav": -19.0, "snail_windup.wav": -19.4, "snail_windup_long.wav": -19.4, "snail_spit.wav": -18.0,
                "frog_notice.wav": -19.0, "frog_windup.wav": -19.4, "frog_windup_long.wav": -19.4, "frog_lash.wav": -18.0,
                "hedgehog_notice.wav": -19.0, "hedgehog_roll.wav": -19.4, "hedgehog_roll_long.wav": -19.4,
                "magpie_notice.wav": -19.0, "magpie_windup.wav": -19.4, "magpie_windup_long.wav": -19.4, "magpie_throw.wav": -18.0,
                "magpie_burst.wav": -18.0,
                "snail_splat.wav": -18.0, "whip_crack.wav": -18.0, "boss_sweep.wav": -18.0, "boss_sweep_counter.wav": -18.0,
                "boss_call.wav": -18.0, "boss_blow_charge.wav": -19.4, "boss_blow_charge_long.wav": -19.4, "boss_blow.wav": -17.0,
                "boss_stomp_blast.wav": -18.0,
                "wolf_notice.wav": -19.0, "wolf_windup.wav": -19.4, "wolf_windup_long.wav": -19.4, "wolf_bite.wav": -18.0,
                "wolf_read.wav": -19.4, "wolf_pounce.wav": -19.0, "wolf_flinch.wav": -19.4,
                "owl_notice.wav": -19.0, "owl_lids.wav": -19.4, "owl_lids_long.wav": -19.4, "owl_dive.wav": -18.0,
                "handover.wav": -19.4, "elixir.wav": -19.0,
                "red_mob_notice.wav": -19.0, "yellow_mob_notice.wav": -19.0, "whip_windup.wav": -19.4, "whip_windup_long.wav": -19.4,
                "boss_sweep_windup.wav": -19.4, "boss_sweep_windup_long.wav": -19.4,
                "flying_beetle_notice.wav": -19.0, "flying_beetle_windup.wav": -19.4, "flying_beetle_windup_long.wav": -19.4,
                "decoy_enter.wav": -18.0, "decoy_return.wav": -18.5, "portal_open.wav": -19.0, "tablet_piece.wav": -19.0}
# #324: deliberately fuller than the voice set (a rare event), so it is outside the set's spread; it must stay within the
# same spread of the jump instead.
EXPLOSION_RMS_DB = {"explosion.wav": -15.0}
# Environment sounds (batch 3): quiet backgrounds, below every voice effect; same tolerance.
AMBIENT_RMS_DB = {"wall_rumble.wav": -20.0, "grit_fall.wav": -30.0, "bramble_rustle.wav": -27.0, "bramble_lash.wav": -21.0,
                  "thorn_spring.wav": -26.0, "branch_impact.wav": -21.0,
                  "stinger_rain.wav": -28.0, "ember_jet.wav": -23.0, "leghold_rattle.wav": -27.0, "leghold_snap.wav": -22.0, "root_thrust.wav": -21.6,
                  "fireball_fizzle.wav": -25.0, "remains_crumble.wav": -27.0, "remains_burn.wav": -25.0, "spider_leap.wav": -21.0,
                  "spider_drop.wav": -21.0, "spider_reel.wav": -27.0, "spider_snap.wav": -24.0,
                  "hedgehog_clink.wav": -21.0,
                  "flying_beetle_dive.wav": -21.0, "spore_puff.wav": -27.1, "puffball_burst.wav": -21.5, "wolf_lunge.wav": -21.0, "wolf_bay.wav": -22.0, "wolf_run.wav": -30.0, "wolf_leap.wav": -22.0,
                  "mosquito_scatter.wav": -31.0, "mosquito_die.wav": -31.0,
                  "snare_whip.wav": -23.0, "snare_cut.wav": -22.0, "snare_fray.wav": -28.0,
                  "chase_rustle.wav": -24.0, "chase_rustle_long.wav": -24.0, "chase_creep.wav": -25.0, "chase_lash.wav": -20.5,
                  "platform_crack.wav": -21.0, "page.wav": -24.0, "trunk_rumble.wav": -23.0, "trunk_break.wav": -20.0,
                  "ladder_move.wav": -21.0, "lift_move.wav": -22.0,
                  "wall_creak.wav": -21.5, "wall_knock.wav": -21.5, "flower_open.wav": -22.5, "log_rise.wav": -22.0,
                  "mire_step.wav": -23.0, "mire_pull.wav": -23.0, "mire_deep.wav": -20.5, "mire_free.wav": -22.0, "mire_drown.wav": -21.0, "water_drown.wav": -20.5,
                  "crust_crack.wav": -26.0, "crust_break.wav": -23.0,
                  "flood_burst.wav": -23.0, "flood_gurgle.wav": -21.0}
AMBIENT_MAX_RMS_DB = -20.0
VOICE_RMS_TOLERANCE_DB = 0.5
MIN_EFFECT_SECONDS = 0.10     # shorter than this is not a usable effect on a waking output
MIN_EFFECT_PEAK_DB = -24.0    # a shipped effect peaks above this (silence or a near-silent render fails)
AUDIBLE_WINDOW_DB = -20.0     # a 10 ms window counts as audible within this of the file's peak
MIN_AUDIBLE_SECONDS = 0.08    # seconds of audible windows an effect must have (the jump has about 0.12)
VOICE_RMS_SPREAD_DB = 3.0    # loudest minus quietest converted effect


def read(path: Path):
    with wave.open(str(path)) as w:
        n = w.getnframes()
        return w.getnchannels(), w.getsampwidth(), w.getframerate(), struct.unpack("<%dh" % n, w.readframes(n))


class GenerateSoundsTest(unittest.TestCase):
    def test_deterministic_and_contract(self) -> None:
        with tempfile.TemporaryDirectory() as a, tempfile.TemporaryDirectory() as b:
            gs.generate(Path(a))
            gs.generate(Path(b))
            for name, (lo, hi) in BOUNDS.items():
                self.assertEqual((Path(a) / name).read_bytes(), (Path(b) / name).read_bytes(), name)
                head = (Path(a) / name).read_bytes()[:36]
                # libGDX's decoder needs RIFF/WAVE, a 16-byte plain-PCM "fmt " chunk (tag 1), no EXTENSIBLE.
                self.assertEqual((head[:4], head[8:16], struct.unpack("<IH", head[16:22])),
                                 (b"RIFF", b"WAVEfmt ", (16, 1)), name)
                ch, width, rate, s = read(Path(a) / name)
                self.assertEqual((ch, width, rate), (1, 2, gs.SAMPLE_RATE), name)
                self.assertTrue(lo <= len(s) / rate <= hi, name)
                self.assertLessEqual(max(map(abs, s)) / 32768.0, 10 ** (gs.PEAK_LIMIT_DB / 20) + 1e-4, name)
                self.assertLess(abs(sum(s) / len(s)) / 32768.0, 0.001, name)
                if name in LOOPED:
                    # A seamless loop has no edge fade: the wrap from the last sample to the first must be as smooth
                    # as any step inside the file (the one-shots instead start and end at exactly 0).
                    step = max(abs(s[i + 1] - s[i]) for i in range(len(s) - 1))
                    self.assertLessEqual(abs(s[0] - s[-1]), step, name)
                else:
                    self.assertEqual((s[0], s[-1]), (0, 0), name)

    def test_shipped_files_match_generator(self) -> None:
        """assets/audio must be what the script produces, so regenerating is a no-op."""
        with tempfile.TemporaryDirectory() as a:
            gs.generate(Path(a))
            for name in gs.GAME_SOUNDS:
                self.assertEqual((Path(a) / name).read_bytes(), (ROOT / "assets/audio" / name).read_bytes(), name)

    def test_keepalive_is_quiet_but_not_silent(self) -> None:
        """Below audibility, above digital silence, and a loop that wraps without a jump (#316)."""
        x = read(ROOT / "assets/audio/keepalive.wav")[3]
        f = [v / 32768.0 for v in x]
        rms_db = 20 * math.log10(math.sqrt(sum(v * v for v in f) / len(f)))
        self.assertAlmostEqual(rms_db, gs.KEEPALIVE_RMS_DB, delta=1.0)
        self.assertLess(rms_db, -60.0)
        self.assertLess(20 * math.log10(max(abs(v) for v in f)), -50.0)
        self.assertGreater(sum(1 for v in x if v != 0) / len(x), 0.95)   # not digital silence
        self.assertGreaterEqual(max(abs(v) for v in x), 8)               # well above the 16-bit quantisation floor
        step = max(abs(x[i + 1] - x[i]) for i in range(len(x) - 1))
        self.assertLessEqual(abs(x[0] - x[-1]), step)

    def test_jump_is_an_open_vowel_ha(self) -> None:
        """Smooth attack (no plosive click), RMS near the other effects, formant energy at the open vowel, dark."""
        x = [v / 32768.0 for v in read(ROOT / "assets/audio/jump.wav")[3]]
        rms_db = 20 * math.log10(math.sqrt(sum(v * v for v in x) / len(x)))
        self.assertTrue(-17.5 <= rms_db <= -16.0, rms_db)
        self.assertLessEqual(max(abs(v) for v in x), 10 ** (-2.0 / 20))
        self.assertLess(max(abs(v) for v in x[:gs.n_samples(0.002)]), 0.1 * max(abs(v) for v in x))  # no click

        def energy(lo, hi):
            tot = 0.0
            for f in range(lo, hi, 50):
                re = sum(v * math.cos(2 * math.pi * f * i / gs.SAMPLE_RATE) for i, v in enumerate(x))
                im = sum(v * math.sin(2 * math.pi * f * i / gs.SAMPLE_RATE) for i, v in enumerate(x))
                tot += re * re + im * im
            return tot
        self.assertGreater(energy(600, 1500), energy(100, 500))      # open vowel, not a closed-mouth murmur
        self.assertLess(energy(3000, 6000), 0.04 * energy(100, 3000))  # dark; measured 2.15 % for the breathy recipe

    def test_voice_set_levels_are_balanced(self) -> None:
        """Every converted voice effect sits at its target RMS, peaks at most -2 dBFS and none strays from the rest."""
        levels = {}
        for name, target in VOICE_RMS_DB.items():
            x = [v / 32768.0 for v in read(ROOT / "assets/audio" / name)[3]]
            levels[name] = 20 * math.log10(math.sqrt(sum(v * v for v in x) / len(x)))
            self.assertAlmostEqual(levels[name], target, delta=VOICE_RMS_TOLERANCE_DB, msg=name)
            self.assertLessEqual(max(abs(v) for v in x), 10 ** (gs.VOICE_PEAK_CAP_DB / 20) + 1e-4, name)
        self.assertLessEqual(max(levels.values()) - min(levels.values()), VOICE_RMS_SPREAD_DB, levels)
        for name, target in EXPLOSION_RMS_DB.items():
            x = [v / 32768.0 for v in read(ROOT / "assets/audio" / name)[3]]
            rms_db = 20 * math.log10(math.sqrt(sum(v * v for v in x) / len(x)))
            self.assertAlmostEqual(rms_db, target, delta=VOICE_RMS_TOLERANCE_DB, msg=name)
            self.assertLessEqual(max(abs(v) for v in x), 10 ** (gs.VOICE_PEAK_CAP_DB / 20) + 1e-4, name)
            self.assertLessEqual(abs(rms_db - levels["jump.wav"]), VOICE_RMS_SPREAD_DB, name)

    def test_ambient_levels(self) -> None:
        """The rumble and the grit sit at their target RMS, below the voice effects, peak at most -9 dBFS."""
        for name, target in AMBIENT_RMS_DB.items():
            x = [v / 32768.0 for v in read(ROOT / "assets/audio" / name)[3]]
            rms_db = 20 * math.log10(math.sqrt(sum(v * v for v in x) / len(x)))
            self.assertAlmostEqual(rms_db, target, delta=VOICE_RMS_TOLERANCE_DB, msg=name)
            self.assertLessEqual(rms_db, AMBIENT_MAX_RMS_DB + VOICE_RMS_TOLERANCE_DB, name)
            self.assertLessEqual(max(abs(v) for v in x), 10 ** (-9.0 / 20) + 1e-4, name)

    def test_rumble_is_dark_and_low(self) -> None:
        """Most of the loop's energy is below 600 Hz and very little above 2 kHz (non-fatiguing over seconds)."""
        x = [v / 32768.0 for v in read(ROOT / "assets/audio/wall_rumble.wav")[3]]

        def energy(lo, hi):
            tot = 0.0
            for f in range(lo, hi, 10):
                re = sum(v * math.cos(2 * math.pi * f * i / (gs.SAMPLE_RATE / 2)) for i, v in enumerate(x[::2]))
                im = sum(v * math.sin(2 * math.pi * f * i / (gs.SAMPLE_RATE / 2)) for i, v in enumerate(x[::2]))
                tot += re * re + im * im
            return tot
        total = energy(20, 4000)
        self.assertGreater(energy(20, 600), 0.8 * total)
        self.assertLess(energy(2000, 4000), 0.02 * total)

    def test_explosion_is_low_and_dark(self) -> None:
        """A BOOM: most of the energy below 400 Hz (measured 68 %, the tanh drive adds harmonics), very little above 2 kHz, and the burst is up front (louder first
        100 ms than the last 100 ms)."""
        x = [v / 32768.0 for v in read(ROOT / "assets/audio/explosion.wav")[3]]

        def energy(lo, hi):
            tot = 0.0
            for f in range(lo, hi, 10):
                re = sum(v * math.cos(2 * math.pi * f * i / (gs.SAMPLE_RATE / 2)) for i, v in enumerate(x[::2]))
                im = sum(v * math.sin(2 * math.pi * f * i / (gs.SAMPLE_RATE / 2)) for i, v in enumerate(x[::2]))
                tot += re * re + im * im
            return tot
        total = energy(20, 4000)
        self.assertGreater(energy(20, 400), 0.6 * total)
        self.assertLess(energy(2000, 4000), 0.02 * total)
        n = gs.n_samples(0.1)
        self.assertGreater(sum(v * v for v in x[:n]), 2 * sum(v * v for v in x[-n:]))

    def test_voice_effects_start_and_end_softly(self) -> None:
        """No click: the first 2 ms stay well under the peak (breath or vowel ramps in, as for the jump)."""
        for name in list(VOICE_RMS_DB) + list(EXPLOSION_RMS_DB) + ["grit_fall.wav", "bramble_rustle.wav", "bramble_lash.wav",
                                                                    "thorn_spring.wav", "stinger_rain.wav", "ember_jet.wav", "leghold_rattle.wav", "leghold_snap.wav", "root_thrust.wav",
                                                                    "fireball_fizzle.wav", "remains_crumble.wav", "remains_burn.wav",
                                                                    "spider_leap.wav", "spider_drop.wav", "spider_reel.wav",
                                                                    "spider_snap.wav", "wolf_lunge.wav", "wolf_bay.wav",
                                                                    "wolf_run.wav", "wolf_leap.wav", "platform_crack.wav", "page.wav", "trunk_rumble.wav", "trunk_break.wav", "snare_whip.wav", "snare_cut.wav", "snare_fray.wav",
                                                                    "chase_rustle.wav", "chase_rustle_long.wav", "chase_creep.wav", "chase_lash.wav",
                                                                    "ladder_move.wav", "lift_move.wav", "wall_knock.wav", "flower_open.wav", "log_rise.wav",
                                                                    "mire_step.wav", "mire_pull.wav", "mire_deep.wav", "mire_free.wav", "mire_drown.wav", "water_drown.wav", "crust_crack.wav", "crust_break.wav", "flood_burst.wav", "flood_gurgle.wav"]:
            x = [v / 32768.0 for v in read(ROOT / "assets/audio" / name)[3]]
            self.assertLess(max(abs(v) for v in x[:gs.n_samples(0.002)]), 0.1 * max(abs(v) for v in x), name)

    def test_every_shipped_effect_is_audible_and_well_formed(self) -> None:
        """Each generated effect: plain PCM mono 16-bit 44.1 kHz, not silent, at least MIN_EFFECT_SECONDS long (a very
        short sound is swallowed by an output that is waking up, #316), with real energy for most of its length."""
        for name in gs.GAME_SOUNDS:
            if name == "keepalive.wav":
                continue
            ch, width, rate, s = read(ROOT / "assets/audio" / name)
            self.assertEqual((ch, width, rate), (1, 2, 44100), name)
            self.assertGreaterEqual(len(s) / rate, MIN_EFFECT_SECONDS, name)
            peak = max(map(abs, s))
            self.assertGreater(peak / 32768.0, 10 ** (MIN_EFFECT_PEAK_DB / 20), name)
            win = rate // 100   # 10 ms windows
            loud = sum(1 for i in range(0, len(s) - win, win)
                       if max(map(abs, s[i:i + win])) > peak * 10 ** (AUDIBLE_WINDOW_DB / 20))
            self.assertGreaterEqual(loud * win / rate, MIN_AUDIBLE_SECONDS, name)

    def test_grunt_pitch_falls(self) -> None:
        x = [v / 32768.0 for v in read(ROOT / "assets/audio/jump.wav")[3]]

        def f0(seg):
            lag = max(range(gs.SAMPLE_RATE // 200, gs.SAMPLE_RATE // 80),
                      key=lambda l: sum(seg[i] * seg[i + l] for i in range(len(seg) - l)))
            return gs.SAMPLE_RATE / lag
        self.assertGreater(f0(x[1300:3000]), f0(x[4800:6500]))


if __name__ == "__main__":
    unittest.main()
