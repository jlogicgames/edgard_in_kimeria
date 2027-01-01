#!/usr/bin/env python3
"""The gates' copy of the Swamp's fog against the game's (tools/ground_fog.py, D353)."""
import unittest

import numpy as np

import ground_fog

BANK = {'fogheight': '90', 'fogalpha': '0.8'}
STEPS = 5
PINNED = {0: 0.45934, 1000: 0.63573, 5000: 0.48486, 9999: 0.48731, 16383: 0.47471}   # FogNoiseTest pins the same


class GroundFogTest(unittest.TestCase):
    def test_the_noise_is_the_games(self):
        values = ground_fog.noise().ravel()
        for index, value in PINNED.items():
            self.assertAlmostEqual(value, values[index], places=4)

    def test_a_bank_has_flat_steps_no_straight_edge_and_no_seam(self):
        alpha = ground_fog.bank(BANK).astype(int)
        self.assertLessEqual(len(np.unique(alpha)), STEPS + 1)
        for row in (0, -1):
            self.assertEqual(0, alpha[row].max(), 'nothing at the very top and foot, so no edge is cut')
        tops = np.argmax(alpha > 0, axis=0)
        self.assertGreater(tops.max() - tops.min(), 15, 'the upper edge is uneven')
        inside = np.abs(np.diff(alpha, axis=1)).max()
        self.assertLessEqual(np.abs(alpha[:, 0] - alpha[:, -1]).max(), inside)

    def test_the_gate_sees_four_different_states_of_the_fog(self):
        one, four = ground_fog.bank(BANK), ground_fog.banks(BANK)
        self.assertEqual(len(ground_fog.PARTED) * one.shape[1], four.shape[1])
        states = np.split(four, len(ground_fog.PARTED), axis=1)
        for state in states[1:]:
            self.assertFalse(np.array_equal(states[0], state))


if __name__ == '__main__':
    unittest.main()
