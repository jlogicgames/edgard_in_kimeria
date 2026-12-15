# forest-1-tree

| Field | Value |
| --- | --- |
| Level | forest-1, play order 2, room 12 of 12 (640 px, one screen, x 0-640: since #973 it stands 480 px right of where it was, x 2880-3520, behind the longer `forest-1-guard`) |
| Role | reward |
| Shape | shaft, the tree is the way up (no more than two rooms of the level share a shape) |
| Purpose | The calm after the hive and the level's one reward room: nothing in it can kill. Walk to the first coin, then climb a tree by jumping up through its branches (a grey branch gives way and carries you down alive, so keep climbing) to the level's end on the crown. |
| Introduces | branch-climb, coin |
| Develops | crumble-support: on a climb a broken branch costs height, not life, and the escape is upward (the next branch), not across, and the rotten column falls behind the climber, so a stop rides him down to the floor |
| Combines | - |
| Mastered route | 3.97 s by the rotten column (3.42 s before D182), 4.27 s by the sound tree (`TreeClimbTest`; three branches and the crown, 64 px steps, D167; 5.68 and 6.67 s with five 48 px steps) |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | none: nothing in the room kills; the most expensive mistake (stopping on the top rotten branch, riding it down, then the sound tree) finishes in 7.83 s, 4.42 s more than the fast line (`TreeClimbTest`) |
| D26 | the sound tree reaches the crown with any rotten branch gone (load check `FallingPlatform.branchProblem`, swept over all 8 states in `TreeClimbTest`); nothing lethal is placed in the room (`TreeClimbTest`) |
| Optional | one coin on the floor at x 160 (id 145), 128 px from the entrance and left of the first trunk, off the climb: the level's first coin, a pure first sighting (forest-1 has no healer, but its coin counts for the elixir: the healer counts the coins of the whole Forest, D227) |
| Hints | none |
| Scenery | one clump of decoy flowers at x 464 (D202): a harmless `Decor`, no beat and no element, which swings when the hero walks through it |
| Landmark | the two trees, with the level's end on the sound tree's crown |
| Status | Reworked under [#500](https://github.com/jlogicgames/edgard_in_kimeria/issues/500) for D105 (2026-11-19, the author chose "Alternative B" of the batch-2 design): the room is forest-1's one `reward` room; the beetle (id 147, [#327](https://github.com/jlogicgames/edgard_in_kimeria/issues/327)) left it, nothing lethal was added, the level's end stays on the crown (checkpoint id 7, D80). A `reward` room is exempt from the density minimum and the first-meeting pocket and may hold nothing lethal; a rotten branch over the floor is not lethal (D107). Earlier: [#417](https://github.com/jlogicgames/edgard_in_kimeria/issues/417) (D96): the first coin was added here, so `forest-entry` meets coins as a repeat. [#327](https://github.com/jlogicgames/edgard_in_kimeria/issues/327) (card approved by the author 2026-11-18): the beetle's second room, met after `forest-1-guard` and `forest-1-hive`; it is known here, so the branch climb and the coin stay the only unknowns; the author played the room on 2026-11-18 and approved the beetle's look and sounds ("all good"). Passages 48 px ([#704](https://github.com/jlogicgames/edgard_in_kimeria/issues/704), D167): stacked branches 64 px apart: rotten branches 85, 86, 87 at x 304, y 240, 176, 112 (88 and 89 removed); sound branches 90 (x 400, y 240), 91 (x 352, y 176), 92 (x 400, y 112) (93 and 94 removed); the crown 97 at x 352, y 64 (32 before: it left 32 px under the room's top) with the checkpoint on it; the trunks unchanged. The load check's support step is 64 px. Card approved by the author 2026-11-29, after the build. Three branches per tree accepted by the author the same day. |
| Decisions | D80, D96, D105, D107, D167 |
