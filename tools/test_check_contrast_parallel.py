#!/usr/bin/env python3
"""The parallel path of tools/check_contrast.py: the same results as the serial one, and a worker's failure is loud.

Tiny synthetic input only (a 3-pixel-wide sprite over small seeded backgrounds): a full shipped-art run belongs to the gate itself.
"""
import os
import sys
import unittest
from unittest import mock

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import check_contrast as gate  # noqa: E402

CHANNEL_MAX = 255
RGBA_CHANNELS = 4
SPRITE_SIZE = 4
SPRITE_COLOUR = (250, 240, 200, CHANNEL_MAX)
SPRITE_AT = 4
BACKGROUND_SIZE = 12
SEEDS = 8
CHUNK = 2
WORKERS = 2
FAILING_SEED = 3
FAILING_ITEMS = 6
SWEEP_SEED = 7
SWEEP_SIZE = 200   # past FAIRY_SWEEP's y range, so the sweep has positions to measure
LIGHT_SIZE = 8
LIGHT_COLOUR = (CHANNEL_MAX, CHANNEL_MAX, CHANNEL_MAX, 80)
LIGHT_AT = 2
JOBS_FROM_ENV = 3
BAD_JOBS = (0, -1, 'many')
UNMEASURED = (1.0, 0, 0)   # what a sweep with no position to measure returns


def noise(seed, size):
    """A seeded, fully opaque RGBA picture of size x size."""
    rng = np.random.default_rng(seed)
    image = Image.fromarray(rng.integers(0, CHANNEL_MAX + 1, (size, size, RGBA_CHANNELS), dtype=np.uint8), 'RGBA')
    image.putalpha(CHANNEL_MAX)
    return image


def sprite():
    return Image.new('RGBA', (SPRITE_SIZE, SPRITE_SIZE), SPRITE_COLOUR)


def light_case():
    return sprite(), Image.new('RGBA', (LIGHT_SIZE, LIGHT_SIZE), LIGHT_COLOUR), LIGHT_AT, LIGHT_AT, 1.0


def synthetic_measure(seed):
    """gate.measure of a small sprite over a seeded background (module level, so a worker process can import it)."""
    return gate.measure(sprite(), noise(seed, BACKGROUND_SIZE), SPRITE_AT, SPRITE_AT)


def synthetic_fails(seed):
    if seed == FAILING_SEED:
        raise RuntimeError('worker blew up')
    return seed


def sweep_task(image):
    case = light_case()
    return gate.fairy_sweep(gate.edge_pairs(*case), case[0], image)


class ParallelTest(unittest.TestCase):
    def test_workers_return_the_serial_results_in_item_order(self):
        seeds = list(range(SEEDS))
        with gate.workers(1) as serial:
            expected = serial(synthetic_measure, seeds)
        with gate.workers(WORKERS) as parallel:
            self.assertEqual(expected, parallel(synthetic_measure, seeds, CHUNK))
        self.assertEqual(len(seeds), len(expected))

    def test_a_worker_exception_fails_the_run(self):
        with gate.workers(WORKERS) as parallel, self.assertRaisesRegex(RuntimeError, 'worker blew up'):
            parallel(synthetic_fails, range(FAILING_ITEMS))

    def test_the_fairy_sweep_is_the_same_in_parallel(self):
        images = [noise(SWEEP_SEED, SWEEP_SIZE), noise(SWEEP_SEED + 1, SWEEP_SIZE)]
        serial = [sweep_task(image) for image in images]
        with gate.workers(WORKERS) as parallel:
            self.assertEqual(serial, parallel(sweep_task, images))
        self.assertNotIn(UNMEASURED, serial)

    def test_jobs_resolve_from_the_argument_the_environment_and_the_cores(self):
        with mock.patch.dict(os.environ, {gate.JOBS_ENV: str(JOBS_FROM_ENV)}):
            self.assertEqual(WORKERS, gate.resolve_jobs(WORKERS))
            self.assertEqual(JOBS_FROM_ENV, gate.resolve_jobs())
        with mock.patch.dict(os.environ, clear=True):
            self.assertEqual(os.cpu_count() or 1, gate.resolve_jobs())
        for bad in BAD_JOBS:
            with self.assertRaises(SystemExit):
                gate.resolve_jobs(bad)


if __name__ == '__main__':
    unittest.main()
