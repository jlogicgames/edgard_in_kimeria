---
name: kimeria-trap-design
description: Designs, builds and places an Edgard in Kimeria trap, from idea to a tested placement, under the visibility rule D71. Use when proposing a new trap, changing a trap's look, trigger, telegraph or placement, or auditing how readable the traps are.
---

# Kimeria trap design

Project-owned, a thin procedure: the rules live in [docs/TRAPS.md](../../../docs/TRAPS.md) and
[docs/DECISIONS.md](../../../docs/DECISIONS.md). Work from the repository root; links resolve relative to this file.

## 1. Read before proposing

- [TRAPS.md](../../../docs/TRAPS.md): the D71 rule (VISIBLE by default), the card template, the catalogue, the cards
  of the existing traps and the proposed ones.
- D7 (deterministic, shared warnings from `TrapWarnings`), D26 (no ammunition on a required route), D42 (forest trap
  set and the **rejected** ideas), the family's decision (D44 proximity, D45 position, D46 rhythm, D47 touch, D63
  look-alikes) and D71.
- [ORIGINAL_TRAPS.md](../../../docs/ORIGINAL_TRAPS.md) for what the 1994 game had: adapt ideas, never copy another game.
- [STYLE_SYSTEM.md](../../../docs/STYLE_SYSTEM.md): where traps meet rooms, text, art and sound, and D75's "a hazard
  warns before it acts and shows a consequence after".

## 2. Write the card first

Fill the template of TRAPS.md for the new trap. It is **VISIBLE** unless the author approves otherwise; a DISGUISED or
HIDDEN trap needs an always-drawn at-rest cue and a teaching room. Name every counter that works without ammunition.
Stop and get the author's approval of the card and of its D-number before any code.

## 3. Art

[kimeria-art-direction](../kimeria-art-direction/SKILL.md): the at-rest frame in the "active" contrast tier (D76,
`tools/check_contrast.py`: the type gets its line in `SPRITES`), a silhouette no scenery shares; `tools/check_sprite_art.py`. The consequence after the trap acts (D75): an
effect with [kimeria-particles](../kimeria-particles/SKILL.md) and a sound with [kimeria-sound](../kimeria-sound/SKILL.md).

## 4. Code

[kimeria-libgdx-rules](../kimeria-libgdx-rules/SKILL.md): Y grows downward, no allocation per frame. A class in
`entity/objects/`; the warning only through `game.trapWarnings().duration(...)`, sampled once at the trigger; the
hero is seen only while `Player.canLeaveRoom()`; a lethal trap implements `LethalHazard` and `Level` kills the hero, so it needs no callback for that; a trap that kills in any other way implements `entity.LethalZones`, and each of them draws in `lethalZones` the very boxes its hit test asks about, for the F1 view (magenta now, yellow to come, #1290); a placement check run for every room at load in `world/RoomChecks.java` (with a broken map in `RoomChecksTest`),
mirrored in `tools/check_tiled_links.py` (its name in `LETHAL_KINDS` and `FLOWERS_LETHAL` there too, a root or a fungus in `ROOTS` or `FUNGI` of
`tools/floor_decor.py`, a floor trap in its level's set in `testsupport/JumpRules`: no gate asks for these); reset by the room rebuild. The "stands on a floor" part of that check is never
written again: `FloorCover.covers(FloorCover.of(collisions, platforms), floorY, from, to)` (`entity/objects/FloorCover.java`, #977), the trap keeping its own
message; one rule for every trap (top nearer than 0.5 px, covered to the very end), changed only with a case in `FloorCoverTest`. A check that
adds up times (a period against jet, warning and calm) compares with `LoadMargin.shorter`, never with `<`: the browser does not round a
float sum, and a period that just fits would refuse the whole level there (D289); add its exact limit to `BrowserProbe`.
A trap acts from where it is drawn (D194): its object position is where its at-rest cue hangs and where it acts from, with no second
height property for the picture; the falling stone's y is its lip's top (`lipTop` is removed).

## 5. Register

Add the type's line to `Spawner.TYPES` (`world/Spawner.java`): its name, its check in `RoomChecks` and its maker there (`add(o, trap)`),
which ties the trap's callbacks to `TrapCues` (`world/TrapCues.java`: its sounds, chips and shake; never the `Level`);
then the row to the catalogue in TRAPS.md and the card, the row to the element registry in [ROOM_CARDS.md](../../../docs/ROOM_CARDS.md), and the type to `Level.LEAF_AVOIDED`. A trap whose state outlives a secured visit implements `entity.Restorable`.
`TrapCatalogTest` fails until the `TYPES` line, the row and the card agree, and until the card's "Art and sound" row has its one
`Consequence (D93):` statement (the sound of the act in backticks, `none yet (#NNN)` or `intentionally none (Dxx)`). `Taught in` starts with the teaching room in backticks;
`TrapTeachingRoomTest` checks it against that room's card in `docs/rooms/<room>.md` and stays red until step 6 has placed the trap there (a DISGUISED or HIDDEN trap's room must
introduce its element).

## 6. Place

[kimeria-level-authoring](../kimeria-level-authoring/SKILL.md): the first meeting with the type in a teaching room;
measure the route (the test the card names) and keep the D26 contract of [ROOMS.md](../../../docs/ROOMS.md). It is a change of that room: follow "Recipe: change one room" there, the
recordings included. Now add a row for each beat to `TrapCuesTest` (it reads the trap's listener field by name and takes only a trap a shipped map has), and for the first-meeting pocket a line
for the class in `signals()` of `FirstMeetingPocketTest`, the pocket x as a whole number.

## 7. Test and record

Tests: `LethalZonesTest` kills the hero with the new type by itself and fails when he dies outside what F1 showed, or lives inside what it showed as live; a type that never kills gets its name in `HARMLESS` there, and one that kills with nothing shown as coming gets its name in `UNANNOUNCED`. It checks only the attacks its run reaches: a second attack of one type needs a test of its own. The telegraph equals the shared warning (both assist values), lethal only in the lethal part and phase, every
counter passes at every phase or offset, reset on retry and Restart Level, pause freezes it. Run `./gradlew :core:test`
and `python3 -m unittest discover -s tools -p 'test_*.py'`. Record the decision in DECISIONS.md and the card's final
values in TRAPS.md; any "not yet" gets an open issue linked from the doc (AGENTS.md).

## The wolf den pit (D306)

`DenPit` is a position family that never acts and never kills: it is a `Rooms` marker of `RoomLayout`, not a `Spawner.TYPES` entry, so it has no `TrapCues` beats (its card says "intentionally none", D93). Its card is [TRAPS.md](../../../docs/TRAPS.md#wolf-den-pit-denpit), the plan [WOLF_DENS.md](../../../docs/WOLF_DENS.md); the load checks are in `RoomLayout` and `RoomChecks`, the fall in `DenDropTest`.
