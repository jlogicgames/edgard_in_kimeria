# forest-1-traps

| Field | Value |
| --- | --- |
| Level | forest-1, play order 2, room 4 of 12 (1120 px, x 0-1120: one 640 px screen until [#973](https://github.com/jlogicgames/edgard_in_kimeria/issues/973); the escalators were split off it under [#500](https://github.com/jlogicgames/edgard_in_kimeria/issues/500), D110) |
| Role | variation |
| Shape | bumps, a rolling floor of three bumps (six steps in the ground) between the puffballs and the mob |
| Purpose | A spore cloud that keeps its own time, read from the entrance and crossed in its calm; then a rolling floor of three bumps (jumped, 16, 32 and 32 px high) with a second cloud in the hollow before the last, seen out while the hero is still short of the second bump; then the known RedMob and a log that crumbles over a lethal pit. |
| Introduces | puffball |
| Develops | crumble-support: the log crumbles over a lethal pit, not a recoverable drop; puffball: the second cloud keeps its own rhythm (a different phase) and is crossed in the calm after a jump lands the hero in its hollow |
| Combines | - |
| Repeats | redmob, honey-fungus |
| Mastered route | 8.58 s to the room exit with no wait at either puffball: jumps over the three bumps (body right edge 12, 20 and 20 px before each face), the puffballs crossed in their calm, the mob swung at, the pit jumped onto the log and from the log (`Forest1TrapsTest`, `RoomReplayTest`; 4.85 s in the 640 px room, 5.03 s before D169; [#973](https://github.com/jlogicgames/edgard_in_kimeria/issues/973)) |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | 8.83 s for a death at the log, standing on it until it drops (`Forest1TrapsTest`; 5.10 s in the 640 px room, 12.73 s before the split) |
| Beats | puffball@144, puffball@488, redmob@768, crumble-support@944 |
| Beat time | 8.58 (`RoomReplayTest`) |
| First meeting | puffball: beat 1, pocket at x 104, between the entrance and the cloud (x 142-162), 344 px short of the second puffball and 584 px short of the RedMob's wake range (x 736-800), the cloud seen out at the entry and sinking (`FirstMeetingPocketTest.forest1TrapsThePuffball`, acting `CLOUD`); the second puffball, an element already met, is no first meeting |
| D26 | the pit is a retry (the kill strip under the room); nothing is re-armed (D58) |
| Jumps | 5 (`Forest1TrapsTest`) |
| Hints | none |
| Status | D72 audit 2026-11-16: change; done by [#375](https://github.com/jlogicgames/edgard_in_kimeria/issues/375) (D85). Split under [#500](https://github.com/jlogicgames/edgard_in_kimeria/issues/500) (batch 3, D110, approved by the author 2026-11-20): the escalators became `forest-1-escalators`; the puffball (x 304 to 128, `phase` 0 to 3.4) and the RedMob 38 (x 224 to 288) swapped order so the puffball is met first from a pocket: its cloud is out at the entry, sinks at 0.6 s, the straight walker crosses its column at 0.8 to 1.1 s in the calm and a hero who waits sees the swell at 2.8 s before the next cloud at 3.6 s (`Forest1TrapsTest`); the thorn tuft 35 left (forest-1 keeps one in `forest-1-spider`). D166 ([#705](https://github.com/jlogicgames/edgard_in_kimeria/issues/705)): the 14x28 hero jumped the 144 px pit without the log, so the pit is 176 px (x 384-560), the log moved to x 464 (80 px of pit before it, 64 after), `RoomExit` 45 is x 608, 16 px wide (48 px clear of the pit), and the puffball moved 128 to 144 so the faster walker still reaches its column after the cloud has sunk (0.6 s; he is in it 0.73 to 1.00 s, the swell is at 2.8 s). `Forest1TrapsTest.withTheLogGoneNoJumpFromTheLipCrossesThePit` sweeps lip and coyote jumps. [#973](https://github.com/jlogicgames/edgard_in_kimeria/issues/973) (D271, D272; the author decided on 2026-12-12 that a room may grow 2 to 4 s when the added stretch is real work): widened in place from 640 to 1120 px (x 0-1120, into the stretch the route room left empty; nothing else moved) with a rolling floor of three solid bumps standing on the floor (`Bump` ids 3490 to 3492: x 224, 48 px wide, 16 px high; x 352, 64 wide, 32 high; x 592, 64 wide, 32 high; six steps in the ground, `RoomRulesTest`), a second puffball (id 3489, x 488, `phase` 2.0) in the 176 px hollow between the last two (a hero on the second bump cannot cross it by any jump: his body's left edge reaches 130 px at most, a coyote jump taken up to 8 frames late, 46 px short of the third bump; `Forest1TrapsTest.noJumpFromTheSecondBumpCrossesTheHollowToTheThird`) and the RedMob 288 to 768 (its reach x 720-816), the log 464 to 944, the pit x 864-1040 (176 px, lip x 864), `RoomExit` 45 to x 1088 (48 px clear of the pit) and the far block to x 1040. The second cloud is out from 1.0 to 2.0 s, seen from the entrance and while the hero is short of the second bump (his body is at x 178 when it first shows), and he crosses its column at 3.40 to 3.67 s, in the calm with the default warning and with the longer-warnings assist (swell 2.6 s, 2.2 s with the assist; `Forest1TrapsTest.theSecondPuffballIsSeenInItsCloudBeforeItIsReachedAndCrossedInTheCalm`). Take-off windows (body right edge before each face, swept by `eachBumpIsJumpedFromAWindowOfTheFloor`): 34, 60 and 78 px wide; a hero who never jumps stops at the first bump. Mastered 8.58 s (4.85 s before; +3.73 s), retry at the log 8.83 s. Beat time 8.58 s over four beats is 2.15 s a beat (D105: 1.5 to 4.0 s); the bumps are no beat (plain geometry, D105), the second puffball is. Played by a scripted hero only. No second tree: the new stretch right of the second bump (x 428 to 972) has no crown that passes the decor contrast limit against the moon (all six shapes, every 24 px, a body of 0.21 to 0.287 over the 0.20 ceiling), so the room's one tree stays at x 200; the gap is listed in `ART_DIRECTION.md` ("Trees and crowns") and the author accepted the gap on 2026-12-12, as the guard room's; it is revisited after the playtest. |
| Decisions | D58, D72, D85, D105, D110 |

The course since #973 (x 0-1120, 1120 px; the camera scrolls, the second puffball and the bumps are in view from the first screen on):

```
x  16     144        224-272  352-416     488          592-656   720-816    864-1040      1088
   start  puff 1     bump 1   bump 2      puff 2       bump 3     M38 (reach) pit, log 944   exit
          cloud      16 px    32 px       in the hollow 32 px                  lip 864
          140-164                         cloud 484-508                       far floor from 1040, 16 px block
```

- Walls x 0-16 and 1104-1120 are drawn and solid. The floor (id 225) is x 0-864; past the pit the far floor (id 39) starts at x 1040,
  with a 16 px block on it (id 6, x 1040-1072).
- The 96 px rule: the first puffball's box is 344 px from the second and the second 216 px from the RedMob's reach.
- The scenery of the stretch: `tools/parallax_game.py` tables (far canopy 540 to 972, the reeds 168 to 330, the far clump 516 to 900, the low giant near the exit
  removed, a middle: two hanging pieces at 420 and 760, a stem at 416 and one at 1231, out of view); `parallax_mock --check --game` passes.

Harmless `HoneyFungus` ([#1182](https://github.com/jlogicgames/edgard_in_kimeria/issues/1182), not in the sketch): id 6235 x 720, floor line y 304.
