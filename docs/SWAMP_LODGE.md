# The beaver's lodge: the design and the lodges to come

**Status: the first lodge is built ([rooms/swamp-fern-lodge.md](rooms/swamp-fern-lodge.md)), 2027-01-01; the author accepted its water in a trial room, played the finished room and asked for more mosquitoes over the first gap; one swarm was added.** Tracked in [#1267](https://github.com/jlogicgames/edgard_in_kimeria/issues/1267). The water's card: [TRAPS.md](TRAPS.md#rising-water-of-a-beavers-lodge-risingwater). The look: [ART_DIRECTION.md](ART_DIRECTION.md#beavers-lodges-d355).
This file keeps why the lodge is as it is, and the ideas for the next ones.

## In short

A beaver's lodge has a wet way in at the bottom and a dry nest at the top. The hero enters at the bottom, in the lowest of three chambers, each 64 px higher than the last. Black water stands under him. While he stays on the
first bank it does not stir. Once he leaves it, a plug in the back wall bursts and the water climbs, mark by mark, and takes the chambers one after another. The nest stays dry: there lie the page and the way out.

**New against a Forest cave:** the ground behind him is lost for good, so waiting costs something; and the mosquitoes ride up with the water, so the same gap is easy for a quick hero and hard for a slow one.
Everything else he knows: black water, rotten boughs, mosquitoes, rotten planks.

## Other lodges

**Other lodges, so that the water is not spent at once** (ideas, not designed):

- **The dive:** the way in is at the top and the page at the bottom. Taking the page bursts the plug, and he climbs back the way he came, which he has already seen. The question: how do I get back? Leeches fit here, past room 10.
- **The raft:** one tall chamber with no stair. A loose log floats on the water and lifts him past boughs and swarms: the water he fled from is now what carries him. The question: where do I stand while it rises?

**The leech stays out of this lodge.** Its first meeting is planned for room 10 and it lives on a hummock, whose water does not move (`Hummock` takes one fixed water line). A later lodge, past room 10, may hold it ("The dive" above). To meet it
earlier, a lodge would need a hummock in still water, seen from a bank with no other lethal thing within 96 px (D105), and the water here never stays still.

**Second lodge, only after the first has been played:** beside room 11, past the leech's room, harder, with leeches and a task of its own ("The dive", proposed).

## Why these numbers

**Why 16 px/s with a stop of 2 s.** A rough model of the jumps, the water, the planks and the two swarms (no boughs; 16 pairs of swarm phases), the share of pairs for which a hero who chooses his moment can still get
through after losing some seconds in the middle chamber:

| Water | lost 0 s | 1 s | 2 s | 3 s | 4 s | 5 s |
| --- | --- | --- | --- | --- | --- | --- |
| 12 px/s | 100 | 100 | 75 | 100 | 94 | 62 |
| **16 px/s** | **100** | **94** | **88** | **62** | **44** | **0** |
| 20 px/s | 69 | 62 | 62 | 25 | 12 | 0 |
| 24 px/s | 88 | 81 | 31 | 12 | 0 | 0 |
| 16 px/s with the assist | 100 | 100 | 75 | 100 | 100 | 88 |

At 20 px/s and more even a faultless hero meets a closed way at some phases. A share can dip and rise again along a row, since the lost seconds also shift the swarms' phase. The model did not cut the swarms' lines under the roof. It is a scratch script and proves no room: the trial lodge and its route test decide the speed ([#1267](https://github.com/jlogicgames/edgard_in_kimeria/issues/1267)).

**Swarms on a clock beside a chase.** The bramble chase bans everything on a clock from its room, since he chooses when it starts and some starts would leave no way through (D26). Here swarms on a clock are the idea, so the
route test must show what that ban guards: from the first bank a way through exists at every phase of both swarms, with the assist on and off. In the model it does at 16 px/s; if the real room fails it, the swarms start their lines when the plug bursts.

**Rising without stops was weighed and is not proposed.** One slow climb is simpler to read, but then every lost second follows him to the end, and there is no moment to look at the next chamber.

## The trial and what it changed

A trial room stood in the test fixture on 2027-01-01, for the author to judge the water by; the real lodge has taken its place (`./gradlew :lwjgl3:runSwamp`, room 4, the heap on the bank).

- **The author on the water:** "the water is good" (translated), so its speed and its stops stay as they are. They asked for duller marks and bigger bubbles; both are in.
- **The boughs:** in the trial they hung in the air. The author chose, of three sketches, the one that hangs straight down out of the roof.
- **Cobbles** are only a material, in the clay and round the plug; nothing of stone falls here.
- **Other than the first card:** the last step is x 848-880 and the nest 880-944, since banks lie on the 16 px grid (D294). The swarms need no start at the burst: a way through exists at every pair of phases tried.
- **The heap with the portal stands on the bank of `swamp-fern`, not in the water:** over the water the portal lay in the jump on to the log, which is on the required route, so the way in was no choice (D205).

## The decision

[D355](DECISIONS.md#d355-the-swamps-ordinary-side-room-is-a-beavers-lodge-1267-2027-01-01-amends-d209-d122-d296-d348-details-d205-d312-d352): what stays from the caves and what changes.
