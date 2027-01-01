# Swamp: the weight card, kept for later levels

**Status: a stock of ideas for `swamp-2` and later, not a plan. Nothing here is approved for building** (the author, 2026-12-31: keep the card). It was written on 2026-12-29, when weight was
proposed as the leading mechanic of the whole Swamp. The author rejected that and liked one part, the stone laid on a hummock so that another rises
([D338](DECISIONS.md#d338-the-swamp-and-its-first-level-what-is-chosen-2026-12-31-details-d104-d129-d151-d332)). `swamp-1` is described in [SWAMP_1.md](SWAMP_1.md). Whether these ideas are planned or dropped is decided in
[#105](https://github.com/jlogicgames/edgard_in_kimeria/issues/105).

**What holds now, wherever the text below says otherwise:**

| Subject | This card, 2026-12-29 | Now |
| --- | --- | --- |
| Weight | the leading mechanic; every route changes under it | one more thing a later level may use; the ground only nudges the player to move |
| Hummock | floats on the water | a peat post that stands in the water, built as `Hummock` with the sizes and speeds of this card (48 px, 24 and 12 px/s) |
| Black water | closes over the feet and kills at the water line | it takes him as his feet sink 4 px into it, he struggles and is gone in half a second ([SWAMP_1.md](SWAMP_1.md), "Drowning card") |
| What else changes a route | nothing | the fern flower that the fairy lights |
| Pair, root, stone on a hummock | rules proposed | not built; still a proposal, with trial rooms 2 and 3 |
| Sinking to pass (trial 1) | a trial room | not built; possible with the hummock as it is |

Every speed and time here was computed from the hero's jump and run, not measured in the game. A room that prepares its route with a stone belongs to [#106](https://github.com/jlogicgames/edgard_in_kimeria/issues/106), its retries to
[#107](https://github.com/jlogicgames/edgard_in_kimeria/issues/107).

## The idea of 2026-12-29

In the Forest the player pulls a lever and the route changes. **In the Swamp the route changes under Edgard's own weight:** what he stands on goes down, and
what is joined to it goes up. There are no levers in the Swamp. The question of a room is no longer "what does this switch do" but "where do I put my weight, for how
long, and what else can weigh in my place".

## Rules

| Rule | Value |
| --- | --- |
| Hummock | A one-way support 48 px wide, floating on black water. It hangs still until something first stands on it: the player may study the room as long as he likes |
| Weight | Edgard 1, a stone 1, Edgard carrying the stone 2 |
| Sinking | 24 px/s for each unit of weight; no knock from a landing, however high |
| Rising | 12 px/s back to its rest height once nothing stands on it: the bog takes quickly and gives back slowly |
| Black water | When a hummock's top reaches the water line, the water closes over the feet of whoever stands there: a death. A fall into the water is the same death |
| Pair | Two hummocks joined by a root under the water. When one goes down, the other goes up by the same distance. The difference of the two weights moves them; equal weights hold them still; with both empty they return to level at 12 px/s |
| Stone on a hummock | It weighs until it is taken off, and stays on a hummock pressed down to the water line. A stone that falls into the water is lost until the room starts again |

**Two things follow.** Sinking is a tool as well as a threat: a hummock is also a slow lift down. And no rule here runs on a clock of its own: everything moves only
because the player moved or put something somewhere, so a plan made in safety stays true.

### What the player sees

The rules must be readable before the first step (D71):

- A hummock carries a **wet band** down its side, as deep as it can sink. The band vanishing under the water is the gauge.
- The root of a pair is **always drawn** through the water from one hummock to the other. When one moves, bubbles run along the root to the other.
- A sinking hummock pushes out rings and sounds lower as it nears the water line; a rising one drips.

### Dead ends

The author allows them (2026-12-28). A room may be spoilt, for example by a stone thrown into the water, under three conditions:

1. The player sees that it is spoilt: the stone sinks before his eyes, the hummock stays under.
2. Black water is always within one jump, so he is out in a second or two.
3. The death gives back the room as he entered it, stone and hummocks included.

This does not break D26: the changes of an attempt are not secured until he leaves the room. `forest-1-route` already works so (a hero who stops the lift from the far
side dies in the pit and replays the room). What a trial room must prove is that no **exit** secures a spoilt room.

### How it differs from what the Forest has

| Forest element | What it asks | What a hummock asks |
| --- | --- | --- |
| Falling platform, falling branch | Get off in time; it is gone afterwards | Stay on for the right time, and use the height you reach |
| Lever lift, running platform | Pull, or wait for the clock | Nothing moves until you weigh on it; there is nothing to wait for |
| Stone | Throw it at a lever or a trap | Leave it lying: it stands in for you |

## Trial rooms

Test maps, not campaign rooms: they stay out of the level lists, carry no monster, no trap and no pickup, and are not judged by the density, jump and blind-runner rules.
Room x is counted from the left edge, y grows downward. The water line is y 304, the banks are at y 240. The hero's jump, computed from the shipped constants: 71 px up,
114 px across on the level, 88 px across when he lands 48 px higher.

### Trial 1: sink to pass

**The thought:** "I have to go down with it, and leave before the end."

| Part | Place |
| --- | --- |
| Left bank | x 0-160, y 240 |
| Hummock 1 | x 208-256, rest y 240: crossed in one stride, it only shows that hummocks sink |
| Islet | x 304-368, y 240: firm, a place to look and think |
| Hummock 2 | x 400-448, rest y 240, its right side against the wall |
| Wall with a hole | x 448-560, top y 112, too high to jump; the hole is 48 px high, y 240-288 |
| Far bank | x 560-640, y 288, then x 640-736, y 240 with the exit |

At rest the hummock faces bare wall. The hero fits into the hole once his feet are between y 268 and y 288, that is **from 1.2 to 2.0 s** after he lands; at 2.7 s the
water closes. Leaving too early costs nothing: he jumps back to the islet and waits for the hummock to rise.

### Trial 2: down here, up there

**The thought:** "While I sink on this one, I lift that one. The longer I dare, the higher it gets."

| Part | Place |
| --- | --- |
| Left bank | x 0-160, y 240 |
| Hummock A | x 208-256, rest y 256, joined to B |
| Stump | x 304-336, y 256: firm |
| Hummock B | x 384-432, rest y 256, joined to A |
| Ledge with the exit | x 480-640, y 176 |

From B at rest the ledge is 80 px up, out of reach of the 71 px jump. The hero stands on A **for 1.3 to 2.0 s** while B rises, then goes over the stump to B and up before
B sinks under him. Early: B is too low, and he can go back and try again. Late: A has drowned him.

### Trial 3: something else must weigh for me

**The thought:** "I cannot be on both. The stone can."

| Part | Place |
| --- | --- |
| Left bank | x 0-160, y 240, with one stone at x 96 |
| Hummock C | x 208-256, rest y 256, joined to D |
| Stump | x 304-336, y 256: firm |
| Hummock D | x 384-432, rest y 256, joined to C |
| Ledge with the exit | x 480-640, y 144 |

The ledge is 112 px over D at rest, and the way of trial 2 does not reach it: even after the longest wait on C the ledge is still about 87 px up. **The solution:** cross C with the stone in hand
(weight 2, so without stopping), stand on the stump and throw the stone **back** onto C. It presses C down for good, D rises to y 208 and, with Edgard on D, the weights are equal: D holds
still under him, the first calm footing of the three rooms. The ledge is then 64 px up.

- **A second way**, for the quick: throw the stone onto C from the bank and run over C and the stump after it, before C goes under.
- **Tempting mistakes:** carrying the stone to D, which presses the wrong side; throwing it from the wrong spot into the water. Both can spoil the room, and the water is one jump away.

A stone flies about 100 px when thrown on the level, so from the stump it reaches C and from the edge of the bank it goes over C.

## What the trial must answer

The author plays the three rooms in a row, without being told the solutions beyond this card.

- [ ] Is sinking on purpose tense and pleasant, or is it only waiting?
- [ ] Does the root make the pair clear before the first step?
- [ ] Does trial 3 feel like a thought ("the stone can stand there"), not like trial and error?
- [ ] Is a spoilt room left quickly and without anger?
- [ ] Are the speeds 24 and 12 px/s right?

**If the third answer is no, the pair and the stone are dropped** and that is recorded in [#105](https://github.com/jlogicgames/edgard_in_kimeria/issues/105).

## What the build needs

- `Hummock` already carries the hero down and rises empty. New work: the join of two hummocks, and a stone that lies on a moving support (a stone today lands on fixed blocks only).
- Room memory for the depth of each hummock and the place of the stone, restored on a death.
- Tests: each solution above reaches the exit; the times named here are measured and written back; trials 2 and 3 cannot be passed without the weight; a death from every spoilt state gives a solvable
  room ([#107](https://github.com/jlogicgames/edgard_in_kimeria/issues/107)); no allocation per frame.

## Choices proposed to the author, not answered

1. With the longer-warnings assist, hummocks sink at half the speed.
2. Mire ([#782](https://github.com/jlogicgames/edgard_in_kimeria/issues/782)) stays out of the trial, so that it judges weight alone.
