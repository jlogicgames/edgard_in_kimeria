# swamp-fern

| Field | Value |
| --- | --- |
| Level | swamp-1, play order 4, room 4 of 4 (1328 px, 2.1 screens, x 0-1328) |
| Role | variation |
| Shape | rise, 96 px from the first bank to the last |
| Purpose | Learn that the fairy's light in a fern flower wakes what sleeps under the water, and that old planks do not hold one who stands. Then use both beside monsters he knows. |
| Introduces | fern-flower |
| Develops | crumble-support: as an old footbridge, the Forest's rotten log in planks (under D72 a reskin and nothing new), with a hole in it, so he runs and jumps in one go; mosquito-swarm: the log carries the hero to it, so he does not choose when he arrives, only whether he stands or jumps |
| Combines | crumble-support + redmob: he may not wait on the planks, and the drowned man walks where they end |
| Mastered route | 13.85 s from the entrance (slowest start 15.82 s; 14.27 and 16.10 s with the longer-warnings assist) (`SwampFernTest.theRoomIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes): over the hole in the bridge, one press at the flower, on to the log, under or over the swarm, a stop before two boughs, then four jumps in a row; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the last drowned man, about 13 s: the whole room. A hero who only stands on the log meets the swarm on 100 of 300 starts (`SwampFernTest.whoOnlyStandsOnTheLogMeetsTheSwarmOnOneStartOfThree`) |
| Beats | crumble-support@176, fern-flower@416, mosquito-swarm@624, falling-stone@760, redmob@800, crumble-support@1024, redmob@1180, falling-stone@1216 |
| Beat time | 13.85 (`SwampFernTest`) |
| First meeting | fern-flower: beat 2, pocket at x 416, at the bud on the second bank: he lights it and sees the log come up and set off, and he can fall into the water 48 px past it, the nearest lethal object is a swarm high over the water, 112 px away, and the one on his way is at 208 (`FirstMeetingPocketTest.swampFernTheFlower`). The footbridge, a known element, has a pocket too, at x 152 on the first bank: he steps on the first plank, feels it shake and hops back (`FirstMeetingPocketTest.swampFernTheFootbridge`) |
| Jumps | 8 (`SwampFernTest`) |
| Jump chain | 4 beside redmob (`SwampFernTest`) |
| D26 | the flower stays alight and the log goes to and fro for good. With its planks gone the first gap is 96 px level and the second 96 px with a rise of 32 px, and a plain jump from the edge crosses both (`SwampFernTest.bothGapsAreCrossedWithoutThePlanks`) |
| Repeats | falling-stone |
| Hints | the control label over the hero at the bud, x 336 to 464, as at the first levers (`controls`); "Light - Fern flower" (`LIGHT_UP`, `FERN_FLOWER`). No zone message |
| Landmark | the one bright flower of the level, beside black water with a log asleep in it |
| Status | new, [#1267](https://github.com/jlogicgames/edgard_in_kimeria/issues/1267) (card approved by the author 2026-12-31 with one change, the pace of an empty log; built and measured with a scripted hero; played and accepted by the author 2027-01-01, its sounds too, but for the posts of the footbridges, redrawn the same day and accepted from frames of the game) |
| Decisions | D71, D72, D105, D220, D271, D272, D332, D338, D340, D347, D350 |

- Banks (x, top y): 0-176 at 304, 272-464 at 304, 720-848 at 272 with a step of 16 px at its end, 848-880 at 256, the islet 944-1024 at 240, 1120-1328 at 208. Water surface y 320, in the four gaps: 96, 256, 64 and 96 px.
- First footbridge: planks 176-208 and 240-272, a 32 px hole between them.
- Fern flower at x 416. The log it wakes is 64 px wide, its top level with the bank, and goes between x 480 and 704: with the hero on it, or in the air beside it, and for 24 px at each bank it keeps 50 px/s; empty, in the middle of its way it hurries at up to 180 px/s with foam behind it, so a missed log can be boarded again after 2.7 s (`SwampFernTest.aMissedLogIsBackWithinThreeSeconds`; at 50 px/s it would take 5.6). The water is too wide to jump, so the flower must be lit.
- **The way in to the lodge** (D205, D355): a heap of sticks on the bank behind the flower's approach, its clay top x 320-384 @ 240, one-way (`Platform`, skin `lodge`), carries the red portal at x 344-376 of [swamp-fern-lodge](swamp-fern-lodge.md). Who walks passes under it; one jump from the bank goes in; no start of the learned route and no jump on to the log touches it (`SwampFernTest.thePortalOfTheLodgeIsOffTheRouteAndOneJumpAway`). He comes back at x 400.
- Swarm on the way: up and down at x 624, over the log's way. High, he stands still under it; low, he jumps over it and comes down on the log, which goes on under him.
- Rotten boughs: two on a trunk at x 800, over 760-792 (do not stop where you land) and 809-841 (leading: do not run on); one on a trunk at x 1256, over 1216-1248.
- Drowned men: one walks 744-848, one 1140-1236. The second is watched from the islet.
- Second footbridge: planks 1024-1056 and 1072-1104, a hole of 16 px between them and one of 16 px before the last bank, which is a step of 32 px up.
- Swarms off the way, high in the air: 528-682 at y 150, 748-866 at y 74, 960-1010 at y 100 and 1132-1202 at y 54. They ask for nothing and count as no beat (D300). The author missed swarms near the end (2027-01-01), so two came back there, out of reach:
  no bounce off either drowned man and no jump from any ground of the last three banks comes within 6 px of the air the last three fly in, whichever way he steers (`SwampFernTest.noBounceAndNoJumpReachesTheHighSwarms`).
- What the build changed on the card: the step at the end of the third bank, the narrower water after it and the wider one after the islet. On the approved banks the last jumps had flat ground between them and made a chain of 2, where D271 asks for 3.
- Bough and drowned man share the third bank, and the leading bough stays: every start has a way through.

**The chapter (D340, [#805](https://github.com/jlogicgames/edgard_in_kimeria/issues/805)).** The book opens on entering, and reading or skipping it returns the hero to the entrance. So nothing in the first 176 px moves, falls or bites; the first
danger is the footbridge, which waits for his foot. The chapter is told only when a campaign reaches `swamp-1` ([#126](https://github.com/jlogicgames/edgard_in_kimeria/issues/126)).

**How hard.** Of 100 imprecise tries room 1 lets 56 through, room 2 57 and room 3 62 (`RoomDifficultyTest`, more is easier), so the level falls off a little just before this room. Aim: **50 to 55**, a little harder than room 1. Measured 2027-01-01: 52 (1000 tries, four seeds, 48 to 57); 9 of 10 failed tries end at a drowned man, none at a swarm near the end. The level climbs
(D347), but this room teaches two things and tells the chapter, so it must not be a peak; its two lessons are safe and the difficulty lies in the second half.
