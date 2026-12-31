---
name: kimeria-level-authoring
description: Authors and validates Edgard in Kimeria Tiled TMX rooms, spawn points, collision geometry, trigger links, and playable routes. Use when adding a level, changing map geometry or object placement, or measuring room replay budgets.
---

# Kimeria level authoring

Work from the repository root. Resolve documentation links relative to this file;
source paths and commands below are relative to the repository root.

## Read the map contract

Read the campaign's [observe-plan-commit design](../../../docs/GAME_DESIGN.md#observe-plan-and-commit-d26)
and [D26](../../../docs/DECISIONS.md#d26-observe-plan-before-committing) first. Then read
[room authoring and replay protocol](../../../docs/ROOMS.md), including its D26 contract
and latest measurement section: older measurements may describe removed mechanics.

The map is the build step of a room, not its design. Before placing objects, follow the order of
[the style system](../../../docs/STYLE_SYSTEM.md#4-card-first-the-common-workflow): the room's card with
[kimeria-room-design](../kimeria-room-design/SKILL.md) (D72, D105), a trap's card with
[kimeria-trap-design](../kimeria-trap-design/SKILL.md) (D71), and any hint text with
[kimeria-game-text](../kimeria-game-text/SKILL.md) (D74).
A room's beats are on its card as `id@x` (D105): moving a gameplay object moves its `@x` there, and `RoomCardsTest`
fails until the card follows.
Read D3, D5, D7 and D10 in [design decisions](../../../docs/DECISIONS.md).
For a boss chamber read [boss](../../../docs/BOSS.md); for collection-route
changes read [healer](../../../docs/HEALER.md).

Inspect the target map and referenced TSX files before editing. A level is a list, `assets/tiles/<level>.level`, with one
`assets/tiles/<world>/<room>.tmx` per room and cave, from x 0 (D286); a level loads in no other way.
Where a level is stored, how to change a room, start one or start a world: [ROOMS.md](../../../docs/ROOMS.md).
The custom loader is `tiled/TiledMapData.java`; `world/LevelPlan.java` reads the list and its maps, `world/RoomLayout.java` validates
the markers, `world/RoomChecks.java` checks each room's objects at load
and `world/Spawner.java` maps object types to their checks and the entities they become (`TYPES`),
under `core/src/main/java/com/jlogicsoftware/kimeria/`. Check supported types and
properties there rather than assuming libGDX's standard tiled loader behavior.

## Author with the existing coordinate system

- Every walkable passage is at least 48 px (D167, [ROOMS.md](../../../docs/ROOMS.md#walkable-passages-d167)): a one-way
  platform over a floor stands with its top 64 px or more above it, stacked supports 64 px apart, and a moving one rests on
  the surface at its lower stop or leaves 48 px; `tools/check_tiled_links.py` (`check_passages`) fails a lower one.
- A moving platform's whole way overlaps no solid block; to touch one (flush with a lip, resting on a floor) is right
  (D331; the load and `check_platform_travel` in `tools/check_tiled_links.py` refuse the rest).
- Coordinates are top-left, Y-down, including object-layer offsets. Do not flip
  rows or convert maps to Y-up. Preserve unrelated author art and geometry.
- The list orders the rooms. A map has one Room rectangle, named as its file, with one same-named RoomStart
  point and one RoomExit rectangle, the last room too; it has no `Deadline` and no `Checkpoint`. It never names another room but its cave.
- RoomStart and DecoyStart place the hero's 48 px box by its top-left; his body is x + 17 to x + 31, y + 20 to y + 48. The body stands on a floor, in no
  solid and no door, inside the room (D290; `check_standing_places` and `StandingPlacesTest`). Keep a safe 48-by-48 area and supporting ground. Bounds are positive and inside the map; entrances
  and exits fit inside their own room.
- Keep the diagnostics for duplicate, missing, orphaned and unknown markers, and for an object of an unknown type: a new type gets its
  line in `Spawner.TYPES`, or the load fails.
- Keep collision shapes, patrol routes and linked objects within the room's bounds. A trigger's target is in the same map.
- `Decor` (SpawnPoints, 32x24, property `kind` = `bush`, optional `mirror`) is cosmetic scenery: place it with
  `y = floor - 24` (add 16 in a layer offset by -16, as the SpawnPoints of the rooms of forest-2 to forest-4 are); `tools/check_tiled_links.py`
  rejects an unknown kind or a bush not standing on a block. `kind` = `lookalike` (24x16, `y = floor - 16`) is the static pale look-alike
  tuft of the honey fungus pair (#299): at most two per map, after an active mushroom, never on an active mushroom's zone, a hint zone or a trap/pickup.
  The Swamp has six kinds of its own (D344: `ledum`, `cattail`, `cotton-grass` stand on a floor; `lily-pad`, `lily-pad-small`, `duckweed` lie on `BlackWater`):
  sizes and placing in [ART_DIRECTION.md](../../../docs/ART_DIRECTION.md), "The Swamp's living decor".
- A branch always grows from a trunk (D122): a `Platform`/`FallingPlatform` with `skin=branch`, a `FallingBranch`, a `HangingHive`
  or a `Deadfall` needs a `Decor` `trunk` (16x288 object, `y = floor - 288`; its 28 px sprite is centred, bark from x - 3 to x + 19)
  or `snag` (16x200, a snapped dead tree for one that must stay below the moon) whose bark lies at least 3 px under the root:
  a branch box starting at x takes the trunk object at x - 16; a `mirror` branch box starting at x takes it at x + 32.
  `check_tiled_links.py` (`check_branch_roots`) names a floating branch. A trunk that crosses the moon breaks the decor ceiling
  (`check_contrast.py`): use a snag there.
- A new, widened or rearranged forest room gets its tree (D162): a trunk under a crown centred on it (crown x = trunk x + 8 -
  width / 2, y 0), its leaves 12 px clear of gameplay and off solid blocks and play tiles, or an accepted gap recorded on the
  card ([ART_DIRECTION.md](../../../docs/ART_DIRECTION.md), "Trees and crowns"); `DecorTest`, `check_tiled_links.py` and
  `validateContrast` check it, and `WindRoomsTest` (D163) rerun, since a crown carries the wind's glints.
- A side room is a cave (D209, [ART_DIRECTION.md](../../../docs/ART_DIRECTION.md), "Cave side rooms"): `cave` on its `SideRoom`, a
  `cave-ceiling` block, its typed entry in `tools/cave_rooms.py`, no tree and no foreground.
- Every other forest room has a foreground ([kimeria-parallax](../kimeria-parallax/SKILL.md)): a new, widened or rearranged room
  updates its foreground in its map and runs `validateParallax`. From 736 px wide it also needs pieces in its middle
  (D153), and a room with a falling or thrown stone takes no canopy (D113).
- `HangingVine` (SpawnPoints, 8x40, no properties) is cosmetic scenery that sways when a falling stone lands within 160 px:
  place it with `y` = the room's top (add 16 in the offset SpawnPoints layer of forest-2 to forest-4) and a `FallingStone` in the same room
  within reach; `tools/check_tiled_links.py` rejects a vine that hangs from nothing or that no stone can move. A map without a stone gets no vine.
- `FallingStone`: its `y` is its lip's top and the stone appears and drops from there (D194, #792; no `lipTop`, a map that carries it fails
  the load; add 16 in the offset layer of forest-2 to forest-4 for the room's y). It hangs from the room top, directly under a solid block or directly
  under a drawn tile row over its column, and its lip ends above the landing floor; `FallingTrapLayout.validate` and
  `tools/check_tiled_links.py` check it.
- `HoneyFungus` (harmless) and `FalseHoneyFungus` (lethal spore cloud) (SpawnPoints, 24x16, `y = floor - 16`, add 16 in the offset layer of forest-2 to forest-4; optional `zone` / `zoneLeft` / `zoneRight` in px, default 64, at least 64 for the lethal one and 24 for the harmless one, 0 leaves a
  side unused) swell for the shared `TrapWarnings` duration when the hero enters the zone, then burst once and are spent (D63). Both need the
  thorn jump envelope (64 px of floor either side, 96 px of free height), a zone off the entrance, and the lethal one a cloud
  (24x24, bottom on the floor line, centred) 48 px clear of the entrance, exit and other lethal areas; the load and
  `tools/check_tiled_links.py` enforce the first three, `HoneyFungusTest` the distance to mobs. A route that walks the floor past the lethal one must jump
  the cloud or wait: extend the mastered-route tests, never loosen them.
- Keep existing object IDs stable when moving pickups: secured collection uses
  the room and the id. IDs are unique in one map only.
- Seal boundaries so players reach the intended exit instead of entering an
  inactive room. Non-boss levels finish at the last room's exit; boss maps complete through
  their protected victory flow, not a bypass checkpoint.

## Demonstrate a route

Use `core/src/test/java/com/jlogicsoftware/kimeria/world/RoomReplayTest.java` as
an executable reference. Exercise production Level/Player updates with normal
input and real hazards enabled. Inspect what each route actually asserts: the
existing `measure` collection routes assert every room coin, not every artifact.
For an all-pickups claim, also assert the authored artifact identities. The
collection-return test seeds secured kills/coins/traps directly before exercising
real movement; it is not evidence of a fresh all-pickups route through live enemies.
Adapt route input when geometry changes; do not
teleport past a required obstacle or disable hazards to meet a budget.

Current authoring targets are 5 to 10 seconds for a mastered required route (up to
about 17 in a large combination, 20 at most, D218) and at most
30 seconds for an optional all-pickups route, not player time limits. Include
waiting, combat, interactions and backtracking in real active play time; exclude
pauses, loading, respawn presentation and room fades per ROOMS.md. Measure a
fresh successful attempt plus two retries; for collection-return edits also
verify repeated forward passes without duplicate pickups or blocked traversal. Test a
later pass after one-shot supports are spent and mechanisms/tools retain their secured
state: from every reachable secured state produced by supported actions, every mandatory
exit, boss and future tablet fragment must remain reachable without a forced Restart Level,
even if an optional secret/ingredient is missed. Verify Restart Level
restores the authored opportunity. Check that the one-shot consequence is readable before
commitment. Do not rearm/reset objects merely to pass a route gate or treat the reset
button as a substitute for fair warning.

A slow required segment remains required. Rework or split it rather than
reclassifying it as optional or weakening a gate. Boss timings need actual
fight evidence; traversal-only measurements do not prove the boss budget.

## Verify and record

Run the map/lifecycle and route suites relevant to the edit:
```sh
./gradlew :core:test --tests '*RoomTest' --tests '*RoomReplayTest'
./gradlew :core:sweepTest --tests '*<RoomClass>'   # the room's every-start and wrong-answer sweeps (nightly in CI, D285)
```
For new object behavior, run/add its focused test. Use the running game to check
camera bounds, exits, hazard readability, collision alignment and traversal;
headless timing does not prove comfort, discoverability or fairness.

When geometry or gameplay timing changes, update the affected route measurements
and protocol notes in ROOMS.md with the map revision/hash or other reproducible
identity, conditions, times and evidence limits. Keep historical results clearly
separate from current results. Do not claim a human playtest from scripted input.
