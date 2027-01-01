# Trap design system

The design reference for the remake's traps: the visibility rule
([D71](DECISIONS.md#d71-traps-are-visible-before-they-fire-2026-11-16)), the card every trap has, the catalogue that
the gate reads, and the cards themselves. [ORIGINAL_TRAPS.md](ORIGINAL_TRAPS.md) stays the evidence of the 1994
game and the history of the forest trap set (D42); this document says how a trap of the remake is designed and
checked. Procedure for agents: the [`kimeria-trap-design`](../.agents/skills/kimeria-trap-design/SKILL.md) skill.

## The rule (D71)

A trap is **visible before it fires**. Every trap has one of three visibility words, judged **at rest**: before the
hero has triggered anything, on the first frame of the room.

| Word | Meaning |
| --- | --- |
| **VISIBLE** | The dangerous object is drawn at rest and reads as active, not as scenery: a silhouette or colour no scenery object shares (the "active" contrast tier of [D76](DECISIONS.md#d76-three-contrast-tiers-background-decor-active-344-playtest-f15-2026-11-16): outline at least 0.28, checked by `tools/check_contrast.py`), or it moves. |
| **DISGUISED** | Drawn at rest, but it looks like scenery or a safe prop; the danger shows only after the trigger. |
| **HIDDEN** | Nothing, or almost nothing, is drawn at rest. |

**VISIBLE is the default for every new trap.** A trap may be DISGUISED or HIDDEN only when all three hold:

1. **At-rest cue.** Something is always drawn at the trap's place before any trigger, the same on every instance of
   the type, so that seeing it once teaches every later one. A hint text is not a cue (hints exist only in the
   tutorial, D33).
2. **Telegraph.** The [D7](DECISIONS.md#d7-traps-are-deterministic-puzzle-elements) warning after the trigger, its
   length from `TrapWarnings`, unchanged by this rule.
3. **Taught safely.** The first meeting with the type is in a room whose purpose is to teach it (a tutorial room
   with its hint, or a room built to show it), never first in a room that tests mastery.

A trap whose cue is not drawn yet is allowed only with an open issue for the cue, written `pending #NNN` in its
catalogue row; the gate refuses a DISGUISED or HIDDEN row with neither a cue nor that link.

D63's look-alike mushroom pair is consistent with the rule: both mushrooms are visibly active (they glow); the
puzzle is which of the two kills, not whether something is there.

Supporting input: the reference study of [#352](https://github.com/jlogicgames/edgard_in_kimeria/issues/352), section
[GAME_DESIGN.md, "Primal Planet level study"](GAME_DESIGN.md#primal-planet-level-study-playtest-f16-352) (a tell before damage, an unexplained death is a
defect, short retries; its sources give little data on trap readability).

## Read distance

The camera is centred on the hero and clamped to the room (`Player.roomCameraTarget`), so a VISIBLE trap enters
the picture about half a screen, **~320 px**, ahead of the hero. A DISGUISED or HIDDEN trap reads only from its
trigger, which is why it needs the cue. The 320 px figure is read from the camera code, not measured on screen
(in-game check: #368).

## Trap card template

Every trap type has a card below, in this form. Write the card **before** the code; the author approves it (and its
D-number) first.

```markdown
### <Name> (`<TiledType>`)

| Field | Value |
| --- | --- |
| Family | proximity / position / touch / rhythm / crumble |
| Visibility (D71) | VISIBLE / DISGUISED / HIDDEN |
| At rest | what is drawn before any trigger; for VISIBLE, what makes it not scenery |
| At-rest cue | DISGUISED or HIDDEN only: the always-drawn cue, or "pending #NNN" |
| Reads from | how far ahead the danger is legible (~320 px for VISIBLE, else the trigger) |
| Trigger | zone, touch or clock: the rectangle and the hero body box it uses |
| Telegraph (D7) | frames or effect after the trigger |
| Warning | `TrapWarnings.<constant>`: base s / assist s ("the motion is the warning" for a continuous rhythm only) |
| Lethal part | the rectangle and when it is lethal |
| Counter | every answer that passes without ammunition (D26), then the optional paid answers |
| Reset | what a retry, Restart Level and a room re-entry restore |
| Taught in | the room where the type is first met, in backticks first, then how it teaches (`TrapTeachingRoomTest` checks it against the room cards) |
| Load checks | the check in `RoomChecks` (named in the type's line of `Spawner.TYPES`) and its mirror in `tools/check_tiled_links.py` |
| Tests | test classes |
| Art and sound | sheet and frames, contrast tier (D76: active, with the measured outline; an at-rest cue is drawn in the active tier), sound; then `Consequence (D93):` the sound of its act, heard hit or miss, in backticks (a file in `assets/audio` listed in `Assets.SOUND_EFFECTS`), or `none yet (#NNN)`, or `intentionally none (Dxx)` |
| Decision | D-number(s) |
```

## Catalogue

The gate `TrapCatalogTest` (`:core:test`) reads the two tables below and the spawner's table of types (`Spawner.TYPES`).
It fails when a type of that table is in neither of them, when a row names a type that is not in it, when a
trap row has an empty column, an unknown visibility or family word or no `###` card heading, and when a DISGUISED or
HIDDEN row has neither a cue nor `pending #NNN`, or no teaching room. It also reads every trap's card (D93): the card holds
exactly one `Consequence (D93):` statement, sound names in backticks that exist in `assets/audio` and
`Assets.SOUND_EFFECTS`, `none yet (#NNN)` or `intentionally none (Dxx)`. Keep one row per Tiled object type and the column order as it is.
`TrapTeachingRoomTest` (D75) reads the `Taught in` column against the room cards ([docs/rooms/](rooms/), registry in [ROOM_CARDS.md](ROOM_CARDS.md)): it starts with the
teaching room in backticks, a shipped room with a card that shows the trap (or a reskin of it); no earlier room in play
order shows the type; and for a DISGUISED or HIDDEN trap that room's card introduces the trap's element.

### Traps

<!-- trap-catalogue:start -->
| Type | Family | Visibility | At-rest cue | Warning | Taught in | Decision |
| --- | --- | --- | --- | --- | --- | --- |
| `ThornRoot` | proximity | VISIBLE | none needed | `DEFAULT_WARNING_SECONDS` 0.4 / 0.8 s | `forest-0-ladder`, hint `HINT_LADDER_ROOT` | D44, D48 |
| `ThornTuft` | proximity | VISIBLE | none needed | `DEFAULT_WARNING_SECONDS` 0.4 / 0.8 s | `forest-1-spider`, on open floor (D110) | D44, D58, D110 |
| `FallingBranch` | position | DISGUISED | split joint and leaf bunch (#361, #556) | `DEFAULT_WARNING_SECONDS` 0.4 / 0.8 s | `forest-0-wall`, hint `HINT_WALL_BRANCH` | D45, D48 |
| `FallingStone` | position | HIDDEN | loose overhang: a cracked rock lip with the stone's crown wedged in it, grit trickling every 1.5 s | `DEFAULT_WARNING_SECONDS` 0.4 / 0.8 s | `forest-0-platform`, hint `HINT_PLATFORM_STONE` | D45, D48, D59 |
| `ExplosiveStump` | touch | VISIBLE | none needed | `DEFAULT_WARNING_SECONDS` 0.4 / 0.8 s | `forest-0-stone`, hint `HINT_STONE_STUMP` | D47, D48 |
| `ExplosiveRoot` | touch | VISIBLE | none needed | `DEFAULT_WARNING_SECONDS` 0.4 / 0.8 s | `forest-0-stone` (the stump's idle tell and wind-up language) | D47, D59 |
| `Bomb` | touch | VISIBLE | none needed | `DEFAULT_WARNING_SECONDS` 0.4 / 0.8 s | `forest-0-stone` (the stump teaches the explosive language; no Forest room places the Bomb since D128, it is kept for the Fortress, #116) | D7, D51, D60, D128 |
| `Puffball` | rhythm | VISIBLE | none needed | `DEFAULT_WARNING_SECONDS` 0.4 / 0.8 s | `forest-1-traps`, seen clouding from the entrance | D46, D58, D110 |
| `ThornVine` | rhythm | VISIBLE | none needed | the motion is the warning | `forest-canopy` (`forest-2`), seen swinging from afar | D46, D59 |
| `HoneyFungus` | proximity | VISIBLE | none needed | `DEFAULT_WARNING_SECONDS` 0.4 / 0.8 s | `forest-0-lever`, harmless demonstration | D63 |
| `FalseHoneyFungus` | proximity | VISIBLE | none needed | `DEFAULT_WARNING_SECONDS` 0.4 / 0.8 s | `forest-canopy` (`forest-2`), after the harmless `HoneyFungus` of `forest-0-lever` | D63 |
| `FallingPlatform` | crumble | VISIBLE | none needed | `FALLING_PLATFORM_SECONDS` 0.5 / 1.0 s; the crust `CRUST_SECONDS` 0.3 / 0.6 s | `forest-0-traps` | D7, D40, D46, D69, D80 |
| `Deadfall` | touch | VISIBLE | none needed | `DEFAULT_WARNING_SECONDS` 0.4 / 0.8 s | `forest-1-deadfall`, on open floor among a falling stone and a RedMob (D105, #500), its pocket on the trip vine | D88 |
| `RollingTrunk` | position | VISIBLE | none needed | `DEFAULT_WARNING_SECONDS` 0.4 / 0.8 s | `forest-tumble` (`forest-3`), its pocket the hollow itself | D221 |
| `Bramble` | rhythm | VISIBLE | none needed | `DEFAULT_WARNING_SECONDS` 0.4 / 0.8 s inside the period | `forest-1-bramble`, seen cycling from the floor before the climb | D46, D89 |
| `HangingHive` | rhythm | VISIBLE | none needed | `DEFAULT_WARNING_SECONDS` 0.4 / 0.8 s | `forest-1-hive`, seen raining from the entrance over open floor, then over the ladder | D90 |
| `LegHold` | touch | DISGUISED | leaf litter over the jaws, always drawn: a row of five big bone teeth on an iron jaw, an iron chain to a low stake | `DEFAULT_WARNING_SECONDS` 0.4 / 0.8 s | `forest-entry`, met at its pocket on the floor after the stair, among known beats | D128 |
| `LanceRoot` | rhythm | VISIBLE | none needed | `DEFAULT_WARNING_SECONDS` 0.4 / 0.8 s | `forest-fissure`, seen lancing from the entrance over open floor, then under a branch it pierces | D91, D129 |
| `EmberFissure` | rhythm | VISIBLE | none needed | `DEFAULT_WARNING_SECONDS` 0.4 / 0.8 s | `forest-fissure` (the clocked column's room; no Forest room places the fissure since D129, it is the fire geyser chosen for `swamp-1`, room 8, #105, #399) | D91, D129 |
| `DecoyPortal` | position | VISIBLE | none needed: the portal is drawn red from the first frame (the cue of the card below) | none: it never acts, it is a choice | `forest-1-guard` (`forest-1`), the game's first: the red portal stands on a one-way ledge over the roof route, whose fireball moved into the cave, with no teaching room (D205, the author, 2026-12-05; [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) | D205, D260 |
| `DenPit` | position | VISIBLE | none needed: the pit is drawn from the room's first frame with roots out of both walls and bones on its floor, and an ordinary pit is not | none: it never acts, it is a choice (jump it or jump into it) | `forest-teeth` (`forest-3`), the game's first den: its last pit, with the room's other pits bare beside it, no teaching room and no hint text (D306, the author, 2026-12-18; [#995](https://github.com/jlogicgames/edgard_in_kimeria/issues/995)) | D306 |
| `Snare` | touch | VISIBLE | none needed | none: the bent tree is the warning, and the catch itself harms nobody (D251) | `forest-noose` (`forest-4`, built, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958)): the first loop lies on safe floor, nothing lethal within 96 px of the hanging hero, no hint text | D251 |
| `BrambleChase` | position | VISIBLE | none needed | `DEFAULT_WARNING_SECONDS` 0.4 / 0.8 s | `forest-flight` (`forest-4`, built under #958): the wall is seen heaving from the entrance and nothing happens short of the start line | D252 |
| `Crystal` | rhythm | VISIBLE | none needed | `DEFAULT_WARNING_SECONDS` 0.4 / 0.8 s | `forest-scar-den` (`forest-4`, a cave): the first crystal is seen lit and dark from the entrance, out of its 256 px | D311 |
| `DripStalactite` | position | VISIBLE | none needed | `DEFAULT_WARNING_SECONDS` 0.4 / 0.8 s | `forest-noose-den` | D311, D313 |
| `RisingWater` | position | VISIBLE | none needed: the water, the plug in the wall and the three tide marks | `FLOOD_WARNING_SECONDS` 0.8 / 1.6 s | `swamp-fern-lodge`, from its first bank | D355 |
<!-- trap-catalogue:end -->

`FallingPlatform` with `skin=log` (the rotten log, D46; also the look of an object with no `skin`) or `skin=branch` (the rotten tree branch, D80) is the same type
and row: their rotten look is the cue. The plank skin (a lashed oak plank, formerly a yellow-and-black striped slab) was removed on 2026-11-21: in the Forest the falling platform has one look, the rotten log. The Swamp's old footbridge
is a third look, in planks ([D350](DECISIONS.md#d350-the-old-footbridge-of-the-swamp-1267-2026-12-31-amends-d46), [card](#the-old-footbridge-of-the-swamp)).
`skin=crust` is a piece of the Swamp's crust, played in trial rooms ([SWAMP_1.md](SWAMP_1.md), [#1267](https://github.com/jlogicgames/edgard_in_kimeria/issues/1267)): it breaks after 0.3 s, gives no light, and once broken carries nobody. It cracks quietly as he treads on it (`crust_crack`), one piece at a time; its break is its own too: a dull wet `crust_break` and crumbs of straw and peat, no wood (`CrustCrackTest`).

### Spawn types that are not traps

<!-- non-trap-types:start -->
| Type | Category | Why it is not a trap |
| --- | --- | --- |
| `Player` | hero | The hero's spawn point. |
| `Collectable` | pickup | Optional coins and ingredients; never harmful. |
| `FireballRefill` | pickup | Refills fireball charges; never harmful. |
| `Checkpoint` | route | The level's goal marker: the loader makes it of the last room's `RoomExit`, and no map holds one (D286). |
| `Torch` | scenery | Light source; never harmful. No Forest map holds one (#1180). |
| `Stone` | tool | The hero's carryable stone. |
| `CarryableTorch` | tool | The hero's carryable torch. |
| `Trigger` | mechanism | An invisible switch area for mechanisms; it never hurts. With `skin=flower` the Swamp's fern flower is drawn at it ([SWAMP_1.md](SWAMP_1.md), "Fern flower card"). |
| `Actionable` | mechanism | Levers, walls and other linked mechanisms; solid, never lethal. |
| `Ladder` | mechanism | Climbable support. |
| `BossLift` | mechanism | The forest boss's floating earth platforms (D174): one-way supports the boss lifts 32 px and lets down; never lethal. |
| `Hummock` | mechanism | The Swamp's peat post ([SWAMP_1.md](SWAMP_1.md)): a one-way support that sinks under the hero and comes up empty; it hurts nobody, the black water under it does. `swamp-posts` places it, which no campaign plays yet. |
| `BlackWater` | hazard | The Swamp's pit: it holds nobody and drowns whoever sinks 4 px into it, in half a second and with no way out ([SWAMP_1.md](SWAMP_1.md), "Drowning card", D359). Always seen and always live, so it needs no warning. `swamp-1` places it, which no campaign plays yet. |
| `Escalator` | mechanism | Moving platform; solid, never lethal. Straw top; stopped, a log lashed with rope; running, a plank over a pale twisted rope that runs along it (`art/objects/escalator.grid`, D325). Half as thick as the rotten log, a trap, and never spotted with rot. With `skin=sunken` it is the Swamp's log asleep under black water, which a fern flower wakes ([SWAMP_1.md](SWAMP_1.md), "Fern flower card"). |
| `Decor` | scenery | Scenery, including the static look-alike mushrooms (#299); no hitbox. |
| `HangingVine` | scenery | The harmless vine that sways when a stone lands; no hitbox (not `ThornVine`). |
| `Bat` | enemy | Enemy: it never reacts to the hero, so its constant patrol is its warning (D173), not a trap card. |
| `RedMob` | enemy | Enemy, as above. |
| `YellowMob` | enemy | Enemy, as above. |
| `Beetle` | enemy | Enemy (D100): its burst's warning is the shared `TrapWarnings` wind-up on its own body, recorded in D100 and the beetle card of GAME_DESIGN.md, not a trap card. |
| `MosquitoSwarm` | enemy | Enemy (D151): it flies a fixed line and never reacts to the hero, so it has no wind-up; the drawn cloud in motion is the warning, recorded in D151 and the mosquito swarm card of GAME_DESIGN.md, not a trap card. |
| `FlyingBeetle` | enemy | Enemy (D145): its blast's warning is the shared `TrapWarnings` wind-up on its own body with specks gathering into it and running along the dive line, recorded in D145, D147 and the flying beetle card of GAME_DESIGN.md, not a trap card. |
| `Snail` | enemy | Enemy (D106): its spit's warning is the shared `TrapWarnings` wind-up on its own body with specks drawn in along its firing line, recorded in D106 and the snail card of GAME_DESIGN.md, not a trap card. |
| `Frog` | enemy | The Swamp's frog ([SWAMP_1.md](SWAMP_1.md)): a croak, then the shared `TrapWarnings` wind-up with specks along the line of its tongue. No shipped room places it. |
| `Leech` | enemy | The Swamp's leech ([SWAMP_1.md](SWAMP_1.md)): it crawls round a `Hummock` and never reacts; its round is its warning (D173). No shipped room places it. |
| `Hedgehog` | enemy | Enemy (D221, #950): its spines' warning is the shared `TrapWarnings` roll-up on its own body (curl frames, rising specks, the rattle of `hedgehog_roll`), recorded in D221 and the hedgehog card of GAME_DESIGN.md, not a trap card. |
| `Magpie` | enemy | Enemy (D221): its throw's warning is the shared `TrapWarnings` wind-up on its own body, with a shadow growing at the spot the cone will fall, recorded in D221 and the magpie card of GAME_DESIGN.md, not a trap card. |
| `Owl` | enemy | Enemy (D221, D250): its strike's warning is the shared `TrapWarnings` lids-lifting time on its own face (the eyes opening), recorded in D221, D250 and the owl card of GAME_DESIGN.md, not a trap card. |
| `Spider` | enemy | Enemy (D102, D103): its bite's warning is the shared `TrapWarnings` bite wind-up on its own body with silk glints to the landing spot (on a floor) or down the drop column (at a lip, before the silk drop), recorded in D102, D103 and the spider card of GAME_DESIGN.md, not a trap card. |
| `Wolf` | enemy | Enemy (D115): its bite's warning is the shared `TrapWarnings` bite wind-up on its own body with pale breath streaks along the whole line its lunge will cover, recorded in D115 and the wolf card of GAME_DESIGN.md, not a trap card. |
| `Boss` | enemy | The boss ([BOSS.md](BOSS.md)). |
<!-- non-trap-types:end -->

Two lethal things are outside the spawner's table and so outside the gate: the kill strip under every room (the
pit itself is the visible part) and `QuickSand` (a collision type, the Swamp's mire: it slows and pulls down, a jump frees the hero, and it drowns him once he is 28 px deep, his own height; it is heard and splashes as he goes in, sinks and tears free, `MireCues`; [SWAMP_1.md](SWAMP_1.md)).

## Cards

### Thorn root (`ThornRoot`)

| Field | Value |
| --- | --- |
| Family | proximity |
| Visibility (D71) | VISIBLE (was HIDDEN until [#359](https://github.com/jlogicgames/edgard_in_kimeria/issues/359)) |
| At rest | frame `hidden`: the dirt mound with the stake's bone tip breaking through and two dark thorn barbs at its edges, a thorny silhouette no scenery shares; outline 0.380 (active tier) |
| At-rest cue | none needed: the rest frame shows the stake; the barbs stay through `peek1`, `peek2` and `rising`, so the warning is the tip rising two rows and wobbling |
| Reads from | its zone: 80 px before the column by default; 88 px for the shipped roots of `forest-0-ladder`, `forest-glade`, `forest-roost`, `forest-hollow`, the three before the ledge of `forest-ridge` and, since [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105), roots of `forest-nest`, `forest-perch`, `forest-quill`, `forest-tumble`, `forest-copse`, `forest-chimes` and `forest-brow`, and roots of `forest-scree`, `forest-hollow`, `forest-swing` and `forest-1-mob` (D303); the 112 px roots of `forest-1-climb` (D303) are the widest of the Forest's ordinary rooms, and a few older rooms set 64, 72, 128 or 144, so the map's `zoneLeft` is the authority, not this list (64 px let a hero walking at 129 px/s pass the root before it rose, D166; 80 px left him 0.01 s, 88 px about 0.08 s on each side of the rise, the author's decision of 2026-11-29); `forest-glade`'s first root has them on the left only since D167 (64 px on the right, as far as the trunk's face); `forest-ridge`'s entrance moved 7 px left so that its first root could take them ([#719](https://github.com/jlogicgames/edgard_in_kimeria/issues/719)) |
| Trigger | the hero body box (14×28) overlaps the footprint widened by `zone` per side, from 32 px above to the floor |
| Telegraph (D7) | tip peeks and wobbles (`peek1`/`peek2`, every 0.1 s) |
| Warning | `TrapWarnings.DEFAULT_WARNING_SECONDS`: 0.4 s / 0.8 s |
| Lethal part | `rising` for 0.12 s (lower half of the column), then `up`, 6×22 px, until the room is rebuilt |
| Counter | jump it (take-offs 7-63 px before the column); trigger it, wait for the rise, then jump; walk back. **Since [D172](DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (accepted by the author, 2026-11-30):** in `forest-0-ladder` the root rises about 0.3 s before a straight walker reaches it, and with the assist walking through an 80 px zone is a hit too; jumping works. |
| Reset | retry, Restart Level and room re-entry rebuild it hidden |
| Taught in | `forest-0-ladder` with `HINT_LADDER_ROOT` |
| Load checks | `ThornTrap.openFloorProblem` (jump envelope, floor, headroom); mirrored in `check_tiled_links.py` |
| Tests | `ProximityTrapsTest`, `LadderLessonTest` |
| Art and sound | `trap-thorn-root` 16×24: hidden (tip and barbs, #359), peek1, peek2, rising, up. Consequence (D93): `thorn_spring` in the frame it turns lethal (`rising`), once, shared with the tuft, plus three soil specks (`KIND_GRIT`) from its mound |
| Decision | D44, D48 |

### Bristling thorn tuft (`ThornTuft`)

| Field | Value |
| --- | --- |
| Family | proximity |
| Visibility (D71) | VISIBLE |
| At rest | frame `calm`: crimson-magenta stems with bone tips, deliberately not bush-green; no idle motion |
| At-rest cue | none needed |
| Reads from | ~320 px |
| Trigger | as the thorn root (zone 80 by default; 88 for the tufts of `forest-cones`, `forest-pale`, `forest-pebble`, `forest-flight`; 96 for the tuft of `forest-verge` and 112 for the two of `forest-1-climb`, D303; the map's `zoneLeft` is the authority) |
| Telegraph (D7) | `bristle` frame |
| Warning | `TrapWarnings.DEFAULT_WARNING_SECONDS`: 0.4 s / 0.8 s |
| Lethal part | `spiked`, 12×12 px centred, until the room is rebuilt |
| Counter | jump it (take-offs 2-61 px before it); trigger it and wait, then jump |
| Reset | room rebuild |
| Taught in | `forest-1-spider`, on open floor: the tuft of `forest-1-traps` left with the split of that room (#500, D110), so the spider room is now the first room in play order that shows it |
| Load checks | as the thorn root |
| Tests | `ProximityTrapsTest`, `Forest1SpiderTest` (the tuft, #500) |
| Art and sound | `trap-thorn-tuft` 16×16: calm, bristle, spiked. Consequence (D93): `thorn_spring` in the frame it turns `spiked`, once, the same sound as the thorn root (no specks: it has no mound) |
| Decision | D44, D58 |

### Falling branch (`FallingBranch`)

| Field | Value |
| --- | --- |
| Family | position |
| Visibility (D71) | DISGUISED |
| At rest | a crooked tan limb with forked twigs and violet leaves hanging overhead, its bark split near the trunk; it grows from a tree in the decor tier, its root 3 px over the bark ([D122](DECISIONS.md#d122-a-branch-always-grows-from-a-trunk-555-2026-11-21)): a `Decor:trunk` under a `Decor:crown` in `forest-0-wall` (#421, D48; trunk at room x 304) and `forest-1-bramble` (trunk at room x 384, passing behind the ledge over it), a `Decor:snag` (a dead tree snapped off below the moon) in `forest-1-mob` (room x 800), so the pale split stays the only bright, warm mark |
| At-rest cue | a split bark joint with a bunch of violet leaves under it, drawn on every instance in the resting and rustle frames ([#361](https://github.com/jlogicgames/edgard_in_kimeria/issues/361), redrawn by [D150](DECISIONS.md#d150-the-branches-are-redrawn-and-the-falling-branchs-split-stays-on-the-trunk-556-2026-11-27)): a pale raw-wood wedge (`fff4b0`) opening from the top of the joint, narrowing into an ink crack, and a leaf bunch hanging under its trunk side. That side and the bunch (the leftmost 11 columns of the resting frame) stay on the trunk when the branch falls; the falling piece shows no pale wood. It reads apart from the rotten branch (D80) by place (overhead, not underfoot), colour (tan with violet leaves, not dead grey) and crack (a pale wedge by the trunk, not a 1 px split mid-top) |
| Reads from | its zone (`forest-0-wall`: room x 304-352, the column itself) |
| Trigger | the hero body box overlaps the authored zone (`zoneX`, `zoneY`, `zoneWidth`, `zoneHeight`) |
| Telegraph (D7) | rustles in the first half of the warning, sags in the second |
| Warning | `TrapWarnings.DEFAULT_WARNING_SECONDS`: 0.4 s / 0.8 s |
| Lethal part | the swept box during the fall for a hero on the ground, the landed box at impact |
| Counter | run on or jump; do not stand under it; step back out of the column. **Since [D172](DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (accepted by the author, 2026-11-30):** running on passes from the zone's edge, clearing the column 0.08 s after the branch starts to fall. |
| Reset | room rebuild; the landed branch and the stub on the trunk stay as harmless scenery until then |
| Taught in | `forest-0-wall` with `HINT_WALL_BRANCH` |
| Load checks | `FallingTrapLayout.validate`; mirrored in `check_tiled_links.py` |
| Tests | `FallingTrapsTest` (with the stub, D150, and the landing, D155), `EnvironmentFxTest` (pool capacity), `AllocationBudgetTest.branchImpactThroughTheRealLevel`, `WallLessonTest`, `tools/test_forest_trap_sprites.py` (the cue lies on the stub) |
| Art and sound | `trap-branch` 32×16 × 4 (resting, rustle, sag, falling; grid `art/objects/forest-traps/branch.grid`), active tier (D76); worst outline over its three placements: resting 0.374, rustle 0.378, sag 0.393, falling 0.443 (`check_contrast.py`, 2026-11-27, D150). Landing (#443, [D155](DECISIONS.md#d155-the-falling-branch-lands-with-chips-leaves-dust-and-a-rustle-and-no-shake-443-2026-11-28)), once, hit or miss, lighter than the stone's: 6 dust puffs (3 px) along the branch's width, 6 chips of its two lighter barks thrown out and down, 5 leaves in its violets fluttering to the floor, 4 specks of debris lying there 1.5 to 2.5 s; everything on or above the floor line; no screen shake, and the hanging vines do not sway. Consequence (D93): `branch_impact` |
| Decision | D45, D48, D150, D155 |

### Falling stone (`FallingStone`)

| Field | Value |
| --- | --- |
| Family | position |
| Visibility (D71) | HIDDEN |
| At rest | the loose overhang (#360): frame `loose` of `trap-stone-lip`, a cracked rock lip with the stone's crown wedged in it, drawn over the stone's column at the stone's own y (D194, #792: a trap acts from where it is drawn, so the object's y is the lip's top and there is no `lipTop`), lowered to the camera's top edge while the hero stands on the floor when the stone starts in the off-screen top band (the `forest-1` stones, y 8); `forest-0-platform` y 112 (under a drawn soil block hung from the canopy, #550, D131; raised a tile from 128 by D194), `forest-2` y 24 to 112 (under the drawn dirt blocks; the three on the route that [strike ahead](#the-stone-that-strikes-ahead), y 40, 92 and 24, hang tilted in roots instead of a lip) and, in its two cave side rooms, y 48, the underside of the solid ceiling (#873); the stone itself is drawn only once it falls, appearing at the lip's top edge and dropping from there |
| At-rest cue | the lip, always drawn, plus a grit trickle while armed: every 1.5 s four specks 0.1 s apart fall about 48 px from one of the lip's two side cracks (alternating), dark and light so one of each reads on sky and on dirt; seeded from the stone's start position, so a run repeats. The trickle stops at the trigger: the warning is the shadow alone. After the fall the lip shows `broken`, the empty socket |
| Reads from | the lip and its trickle, on screen while the hero stands on the floor (rooms are 8 px taller than the view, so their top 8 px are off screen: a stone that starts there has its lip drawn at y 8, the camera's top edge, and no visible start is above its lip, `FallingTrapsTest.everyShippedStoneStartsAtItsLipTop`; `RoomCeilingTest` checks the lip is in view), from about 300 px before the zone; the trigger zone starts 32 px before the column in `forest-0-platform`, 16 px for the plain stones of `forest-1` and `forest-2` (a stone that strikes ahead: 116 px or more) |
| Trigger | the hero body box overlaps the authored zone |
| Telegraph (D7) | a ground shadow grows small, medium, large (12, 18, 24 px). It is dark and lies **on** the floor, its top edge on the floor line, 75 % opaque over the pale lip of grass or stone, so it is seen on a dark forest floor and the runner's feet do not hide it; it is cut at the floor's edge and at a wall; a stone whose centre hangs at or past the edge shows it whole and large at once ([D323](DECISIONS.md#d323-the-landing-shadow-lies-on-the-floor-and-four-tutorial-hints-say-what-the-player-sees-1217-1219-2026-12-28-amends-d245-d97)). `GroundShadow` draws it for the boss's rocks, the magpie's cone and the stalactite's drop too |
| Warning | `TrapWarnings.DEFAULT_WARNING_SECONDS`: 0.4 s / 0.8 s |
| Lethal part | the stone while it falls, then the landed stone at impact |
| Counter | walk on; do not stand under it. A stone that [strikes ahead](#the-stone-that-strikes-ahead) is the reverse: stop a moment, or wait short of its shards |
| Reset | room rebuild; the landed stone, split in two halves (D343), stays until then |
| Taught in | `forest-0-platform` with `HINT_PLATFORM_STONE`; `forest-2` has no hint, so the cue matters most there |
| Cave side rooms (#873, the author's addition of 2026-12-06; leading triggers, the author, 2026-12-07) | in the nineteen caves (the two wolf dens included, D306; D300, [#1104](https://github.com/jlogicgames/edgard_in_kimeria/issues/1104); D305, [#1008](https://github.com/jlogicgames/edgard_in_kimeria/issues/1008)) one hundred and fifty-three, all from the underside of the solid ceiling (y 48, the author, 2026-12-07): `forest-1-guard-cave` 2, `forest-burrow-cave` 6, `forest-verge-den` 6, `forest-tumble-cave` 8, `forest-copse-den` 30, `forest-ruts-cave` 4, `forest-fork-den` 20, `forest-thicket-cave` 8, `forest-noose-den` 5, `forest-roots-cave` 10, `forest-logs-den` 5, `forest-combs-cave` 5, `forest-scar-den` 5, `forest-pale-cave` 5, `forest-weir-den` 5, `forest-1-hive-cave` 2, `forest-1-tree-cave` 2, `forest-teeth-den` 6, `forest-midges-den` 19 (places on the room cards). In the logs den two hang over the hill and land on its tread (zone y 256-288) and top (y 240-272), in the pale cave three over the middle and top storeys; a hero there wakes them. Most land on the floor, a 240 px drop of 0.73 s, zones y 272-304; five in the copse den and twelve in the fork den hang over a ledge and land on it, and a hero on that ledge, or one who jumps up through it, wakes them. The far ones of each den (copse 448, 520, 1096, 1160; fork 352, 496, 992, 1136) **lead**, and since #945 look it (`ahead`): zone x - 136 to x + 16, so a hero who keeps running is under the column when the stone arrives (0.4 + 0.73 = 1.13 s after the trigger), and one who stops a beat (0.3 s) or waits short of the shadow is not (`DenFallingStonesTest`). The others keep `forest-2`'s zone (x - 16 to x + 16): they land behind a runner and catch one who stops or lingers. With the longer-warnings assist (1.53 s) a runner is past every stone. No hint and no teaching of their own: the cue was taught in `forest-0-platform`. The stones do not move the dens' escape figures (the fork den's moved with its solid ceiling, [ROOM_CARDS.md](ROOM_CARDS.md)) |
| forest-2 zone (measured for #360; until #947, when this stone, at x 2304 of the long map of that time, began to strike ahead) | zone x 2272-2304 of that map, y 272-304 (64 px right since #705); a hero walking right triggers it 16 px before the column (0.12 s at 129 px/s), one walking left already under it; trigger to impact 0.4 + 0.73 = 1.13 s (0.8 + 0.73 = 1.53 s with the assist; the flight is the 240 px drop from the lip at y 48 to the 304 px floor of D144, D194; it was 0.82 s from the room top), so a hero who keeps walking is 146 px on at impact. Widening is unnecessary: the zone decides only when the stone falls, and the cue is read from the lip long before it |
| Load checks | `FallingTrapLayout.validate` (a stone starts at the room top, directly under a solid block or directly under a drawn tile row over its column, D45 widened by D194; the lip above the landing floor; a start at most 8 px above its lip (the off-screen band), so a room taller than the view cannot drop a stone from out of sight; only the properties `zoneX`, `zoneY`, `zoneWidth`, `zoneHeight`, `skin`, `ahead`, so a misspelled key fails; `ahead` and a zone starting 96 px or more before the column must come together (#945, D229); and `lipTop`, removed by D194, fails with its own message); mirrored in `check_tiled_links.py` (case in `test_check_tiled_links.py`) |
| Tests | `FallingTrapsTest` (with the cue: lip frames, trickle period, cracks, determinism, pool, `everyShippedStoneStartsAtItsLipTop` over every shipped stone of its levels, the side rooms' included, the load checks with the fixtures `falling-bad-lip-test` (still carries `lipTop`) and `falling-bad-lipfloat-test` (starts in open air)), `RoomCeilingTest` (the lip in the camera view and the stone starting at it), `PlatformLessonTest`, `ForestCanopyTest`, `Forest1SpiderTest` and `Forest1ClimbTest` (the two forest-1 stones, #500), `DenFallingStonesTest` (the fifty of the two dens of `forest-3`, #873, #1104: who each one hits, the beat and the wait that beat it, the assist), `AheadStoneTest` (strikes ahead: an even run is hit, a 0.3 s stop is not, the assist), `AllocationBudgetTest.fallingStoneLooseOverhang` |
| Art and sound | `trap-stone`, `trap-shadow`, `trap-stone-lip` 24×8 (`loose`, `broken`; skin `forest`); active tier, the shadow differs from its floor by 0.215 at worst (`check_ground_shadows`, minimum 0.16, D323); lip outline at worst (`loose` / `broken`): 0.387 / 0.403 in `forest-0-platform` at y 8 (before #550; at y 128 the lip's outline measures 0.544, D131), 0.323 / 0.336 in `forest-2` at y 48 (D76; at y 8 over the dirt block forest-2 measured 0.251, under the floor, hence the stone under the block, D194); 0.531 in `forest-copse-den` and 0.486 at worst in `forest-fork-den` (#873); since D144 (#648; the scenery behind the lips rose 16 px) the loose lip measures at worst 0.54 in `forest-0-platform` and 0.358 in `forest-2` (the latter with the canopy leaves added beside its column); grit is `KIND_GRIT` of the stone's own `KimeriaParticleSystem`; impact effects are #347. Consequence (D93): `stone_impact` |
| Decision | D45, D48, D59, D194, D229, D323 |

The forest boss drops the same stones (its art, shadow, grit and `stone_impact`) as one of its attacks, aimed at the hero and
gone half a second after landing; it is not this trap and has its own card
([BOSS.md](BOSS.md#special-attacks-and-poise-625-d157), D157).

### Exploding stump (`ExplosiveStump`)

| Field | Value |
| --- | --- |
| Family | touch |
| Visibility (D71) | VISIBLE (was DISGUISED, playtest F18; idle tell #346) |
| At rest | the idle tell, frames `idle1`..`idle4` looped once per second: a glowing crack across the cut and the bark, a dull-red ember pulsing in it, and a 1 px smoke wisp rising from it. It moves, and no scenery has ember colours (decor is muted, D76) |
| At-rest cue | none needed |
| Reads from | ~320 px (it moves and carries an ember accent) |
| Trigger | the hero body box overlaps the 10×13 trigger box; a fireball or thrown stone hitting it from afar |
| Telegraph (D7) | cracks, smoke, glow (three wind-up frames): the ember turns orange, then yellow, the wisp becomes puffs |
| Warning | `TrapWarnings.DEFAULT_WARNING_SECONDS`: 0.4 s / 0.8 s |
| Lethal part | one 64×64 blast square check at detonation |
| Counter | jump it (the floor bypass validated at load); light it from afar and wait; walk through during the wind-up (with the assist only, since D172). **Since [D172](DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (accepted by the author, 2026-11-30):** walking through during the default wind-up is a death (it passes with the assist), and turning back works only within 0.05 s of the touch; a jump from any sampled take-off passes. The exploding root shares this. |
| Reset | room rebuild; spent remains until then |
| Taught in | `forest-0-stone` with `HINT_STONE_STUMP`; again in `forest-0-traps` |
| Load checks | `ExplosiveTrap.problem` (floor bypass); mirrored in `check_tiled_links.py` |
| Tests | `ExplosiveTrapsTest`, `StoneLessonTest`, `TrapsLessonTest` |
| Art and sound | `trap-stump` 16×16, eight frames (idle1..4, windup1..3, spent); active tier, idle outline 0.33 at worst (D76); `blast` 32×32 at 2x; `explosion` sound, no idle sound; a 5 px, 0.35 s shake through `ScreenShake` (off with the Screen shake option) when the hero survives the blast, at any distance, none when it kills him ([D156](DECISIONS.md#d156-every-blast-the-hero-survives-shakes-the-camera-at-any-distance-448-2026-11-28-amends-d93-d136)). Consequence (D93): `explosion` |
| Decision | D47, D48 |

### Exploding root (`ExplosiveRoot`)

Same rules as the exploding stump, 16×24, sheet `trap-root`, and the same idle tell (#346): VISIBLE, an ember crack
down the root and a smoke wisp from its tip, `idle1`..`idle4` looped once per second; idle outline 0.35 at worst
(D76). It has no teaching room of its own: it shares the stump's idle tell and wind-up language, taught in
`forest-0-stone`. Placed in `forest-2` `forest-canopy`. It shakes the camera as the stump does ([D156](DECISIONS.md#d156-every-blast-the-hero-survives-shakes-the-camera-at-any-distance-448-2026-11-28-amends-d93-d136)).
Consequence (D93): `explosion`, as the stump. Decision D47, D59.

### Bomb (`Bomb`)

**Kept for the Fortress ([D128](DECISIONS.md#d128-the-leg-hold-trap-replaces-the-forest-bomb-561-2026-11-22)).** No Forest map places it any more (the Bomb of `forest-entry` became the leg-hold); its code, art and tests stay for the castle ([#116](https://github.com/jlogicgames/edgard_in_kimeria/issues/116)).

| Field | Value |
| --- | --- |
| Family | touch |
| Visibility (D71) | VISIBLE |
| At rest | its own redrawn bomb sprite (D60): an object, not scenery |
| At-rest cue | none needed |
| Reads from | ~320 px |
| Trigger | the 10×13 activation box on touch |
| Telegraph (D7) | warm tint flashing every 0.15 s |
| Warning | `TrapWarnings.DEFAULT_WARNING_SECONDS`: 0.4 s / 0.8 s |
| Lethal part | one 64×64 square check at detonation |
| Counter | clear the square during the fuse |
| Reset | saved trap state on a healer revisit (D7), otherwise room rebuild |
| Taught in | `forest-0-stone` (the explosive language is taught by the stump; `forest-entry` placed the Bomb until D128) |
| Load checks | none of its own |
| Tests | `BombTest` |
| Art and sound | bomb sprite (D60), shader blast `BombExplosionEffect`, `explosion` sound; the same blast shake as the exploding stump (5 px, 0.35 s, survivors only, any distance, [D156](DECISIONS.md#d156-every-blast-the-hero-survives-shakes-the-camera-at-any-distance-448-2026-11-28-amends-d93-d136)). Consequence (D93): `explosion` |
| Decision | D7, D51, D60 |

### Spore puffball (`Puffball`)

| Field | Value |
| --- | --- |
| Family | rhythm |
| Visibility (D71) | VISIBLE |
| At rest | a crimson, pear-shaped spore sac of the danger family with a chimney mouth that glows lime and dark lime veins; it breathes (two frames, 0.6 s each) |
| At-rest cue | none needed |
| Reads from | ~320 px |
| Trigger | the level clock: `(elapsed + phase) mod period` (default period 4 s) |
| Telegraph (D7) | the sac swells in two steps, its veins and mouth brighten to lime; in the second step lime specks leak out of the chimney |
| Warning | `TrapWarnings.DEFAULT_WARNING_SECONDS`: 0.4 s / 0.8 s inside the period |
| Lethal part | the 20x20 rectangle (`Puffball.cloudBounds`: the 24x24 square minus 2 px a side) for `cloud` s (default 1 s); the spores fill exactly it, from the first lethal frame to the last |
| Counter | cross in the calm window |
| Reset | the clock restarts at the authored phase on room rebuild; a rebuild starts with no particle |
| Taught in | `forest-1-traps`, seen clouding from the entrance: the cloud is out at the entry, sinks, then swells before the next one (D110) |
| Load checks | `RoomChecks.requireSafeSetting` (entrance, exit, a side room's return portal, checkpoint) |
| Tests | `RhythmTrapsTest`, `Forest1TrapsTest`, `PuffballFxTest` (containment, pool capacity, determinism, pause), `AllocationBudgetTest` |
| Art and sound | `trap-puffball` (6 frames: `idle1`, `idle2` breathing every 0.6 s, `swell1`, `swell2`, `burst` for the first 0.25 s of the cloud, `spent` for the rest of it and the first 0.4 s of the calm); the spores are particles (`effects.PuffballFx`, D125). Consequence (D93): `puffball_burst`, at the release, only while the puffball is inside the camera view (`TrapCues.heard`, the bramble and hive rule), once per cloud, never at the swell. Pinned by `SporePuffSoundTest` |
| Decision | D46, D58, D125 |

### Swinging thorn vine (`ThornVine`)

| Field | Value |
| --- | --- |
| Family | rhythm |
| Visibility (D71) | VISIBLE |
| At rest | always swinging: `amplitude * sin(2 pi (elapsed + phase) / period)`; it hangs from a bough: the optional map property `tether` (px, default 0, look only) draws a fixed stem from the pivot up to the bough above it (forest-2 id 127: 12 px up to the dirt block, which stands on a trunk, D122); the box, pivot and swing are unchanged. Hung so the floor is 68 px below the object's top edge (64 px for the 22 px body, D166): a blind walk's safe window is 1.35 s of each 4.5 s in the fixture and 1.00 s of each 3.7 s in `forest-canopy` ([#717](https://github.com/jlogicgames/edgard_in_kimeria/issues/717)) |
| At-rest cue | none needed |
| Reads from | ~320 px |
| Trigger | the level clock |
| Telegraph (D7) | none needed: the motion is the warning (D46) |
| Warning | none (the motion) |
| Lethal part | the vine's lower half, 8 px wide |
| Counter | time the pass |
| Reset | clock restart on room rebuild |
| Taught in | `forest-canopy` (`forest-2`), seen swinging from the room entrance |
| Load checks | `RoomChecks.requireSafeSetting`, period 3.5 s or more, amplitude 35-60° |
| Tests | `RhythmTrapsTest`, `ForestCanopyTest` |
| Art and sound | `trap-vine` frame `hang`, rotated; a dim olive lit edge `4a4a18` on its left, active tier, outline 0.350 (#594). Consequence (D93): intentionally none (D46: it never acts, it swings; the motion is the warning) |
| Decision | D46, D59 |

### Honey fungus and false honey fungus (`HoneyFungus`, `FalseHoneyFungus`)

| Field | Value |
| --- | --- |
| Family | proximity |
| Visibility (D71) | VISIBLE (both glow; which one kills is the D63 look-alike puzzle) |
| At rest | `idle1` with a smooth brightness glow, 2.5 s period, 0.80 to 1.0 (0.55 until D92: the moon rim must stay readable at the dimmest glow on the night) |
| At-rest cue | none needed |
| Reads from | ~320 px |
| Trigger | the hero body box enters the zone (default 64 px per side, 32 px above) |
| Telegraph (D7) | the cap swells (two frames) |
| Warning | `TrapWarnings.DEFAULT_WARNING_SECONDS`: 0.4 s / 0.8 s |
| Lethal part | false one only: the 24×24 spore burst (sparks and a ring, D152) for 1.0 s; the harmless one has no hitbox |
| Counter | trigger it and step back, or pass the cloud |
| Reset | room rebuild |
| Taught in | the false one in `forest-canopy` (`forest-2`), after the harmless one in `forest-0-lever` and `forest-0-wall` |
| Placed | harmless ones, one or two in an open forest room, 69 in 55 rooms; none in a cave ([#1182](https://github.com/jlogicgames/edgard_in_kimeria/issues/1182), D314). A new one stays at least 4 px from any object's side and 96 px from a false fungus, 48 px from the entrance and the exit, off every first-meeting pocket, out from under the foreground, 64 px from a flower, and its column must leave the wind's glints their minimum (`WindRoomsTest`). Without one: `forest-canopy` (the false one is first met there); `forest-0-platform`, `forest-1-lever` (the foreground, with the other rules); `forest-1-escalators` (the objects stand too close); `forest-fissure` (the exit and the objects); `forest-tumble` (the clear spot found lies in the second rolling trunk's line); `forest-sieve`, `forest-ruts` (objects and wind glints); `forest-watch` (flowers, objects and wind glints); `forest-entry`, `forest-thicket` and the boss's arena (no spot passes the placement check). `HarmlessFungiTest` holds at most two a room, the rooms without one, none in a cave and none over a pocket |
| Load checks | `RoomChecks.fungus`, `RoomChecks.requireSafeSetting` (false one) |
| Tests | `HoneyFungusTest`, `SporeCloudTest` |
| Art and sound | `trap-honey-fungus`, `trap-false-honey-fungus`, `SporeCloud` (lime sparks and one ring, D152); Consequence (D93): `spore_puff`, the same for both bursts (D63: the sound does not tell which kills), once at the burst after the swell. Pinned by `SporePuffSoundTest` |
| Decision | D63, D152 |

### Falling platform, rotten log and rotten branch (`FallingPlatform`)

| Field | Value |
| --- | --- |
| Family | crumble |
| Visibility (D71) | VISIBLE: the rot of the log and the branch is the cue, drawn on every instance |
| At rest | log (the falling platform): a rotten log; branch: a grey, dead branch on a trunk (its root end 4 px over the bark, D122) tapering to a broken tip, a split with a pale splinter in the middle of its top and one dry leaf under the tip, no green (unlike the sound branch, a one-way `Platform` with `skin=branch`: brown bark, a pale top line, a green leaf tuft at its tip) |
| At-rest cue | none needed (VISIBLE): the rotten look of the log and the branch is drawn on every instance (no extra crack; the branch's mid-top split is part of its look) |
| Reads from | ~320 px for the log and the branch, if their rot reads (not verified, #368) |
| Trigger | the hero lands on it (feet onto its top while falling); rising through it from below triggers nothing (one-way) |
| Telegraph (D7) | the platform shakes; the log and the branch show crumble1 (the split opens), then crumble2 (it snaps), each for half the warning |
| Warning | `TrapWarnings.FALLING_PLATFORM_SECONDS`: 0.5 s / 1.0 s; the crust `TrapWarnings.CRUST_SECONDS`: 0.3 s / 0.6 s, without a light, with a quiet crack as it begins (`crust_crack`) and a sound and crumbs of its own at the break (`crust_break`, `EnvironmentFx.crumbs`) |
| Lethal part | none of its own: the fall leaves the hero over a pit or the kill strip; over a solid floor the platform sinks into it and the hero is left standing on the floor line (D69). A rotten branch never stands over a pit or above a one-way platform (D80), so its fall only costs height |
| Counter | keep moving, jump off before the fall; on a tree, jump up to the next branch (64 px up, landing to landing, takes 0.63 s, a little over the 0.5 s warning, since D182 (0.45 s before it): `Forest1TreeTest.theNextRottenBranchSixtyFourPixelsUpIsReachedWellInsideTheWarning`, D167) or take the sound tree |
| Reset | saved room state (D7) on a healer revisit, otherwise room rebuild; a fallen branch stays fallen until then, so it is never the only way up (D26, D80) |
| Taught in | `forest-0-traps` (D40); the branch skin is first met in `forest-1-tree`, on the lowest branch of its rotten column, whose fall lands on the floor 64 px down |
| Load checks | `FallingPlatform.Skin.fromMap` (unknown skin fails); branch: `FallingPlatform.branchProblem` (no one-way platform under its fall, D69; the room's goal reachable with every rotten branch gone, D26), mirrored in `check_tiled_links.py` |
| Tests | `TrapsLessonTest`, `RhythmTrapsTest` (log), `Forest1TrapsTest`, `FallingPlatformFloorTest` (D69), `Forest1TreeTest` (branch), `PlatformCrackTest`, `CrustCrackTest` (crust), `AllocationBudgetTest.fallingPlatformsGiveWayThroughTheRealLevel`, `theCrustBreaksThroughTheRealLevel` |
| Art and sound | `trap-log` 32×16 × 3 (intact, crumble1, crumble2; grid `art/objects/forest-traps/log.grid`; the falling platform's only look in the Forest since 2026-11-21, the plank art `trap-falling-platform`, its grid and its rope sway constants are deleted); `trap-rotten-perch` 32×16 × 6 (intact, crumble1, crumble2 and their copies for the left of a trunk; grid `art/objects/forest-traps/rotten-perch.grid`), active tier, outline 0.330 at its worst placement (D76, 2026-11-27, #594; the sound branch `trap-perch` 0.318, the trunk `decor-trunk` decor tier 0.121 to 0.170, body 0.146 at most). Palette: grey wood `4a4048`/`7a6e6c`, pale top `b8ad9c`, the log's splinter `efe6c4`, dry leaf `d9a688`, ink `0b0814`; no accent hue. It reads apart from the falling branch hazard by place (underfoot, not overhead), colour (dead grey, not tan with violet leaves) and crack (mid-top, not #361's joint). The frame the warning ends and it starts to drop it cracks and throws six splinters from the break to both sides, falling to no more than 12 px under its resting bottom edge (`KIND_GRIT` in the level's grit pool, `EnvironmentFx.splinters`): the log's browns `8a5a30`/`c08a4c`/`efe6c4`, the branch's greys `7a6e6c`/`b8ad9c`/`efe6c4`; no screen shake (it is not an impact). Consequence (D93): `platform_crack`, one sound for the log, the branch and the plank (all are wood; the crust has its own, `crust_break`), once per fall, hit or miss; a fall restored after the drop is silent. Sound accepted by the author 2026-11-28 ([#682](https://github.com/jlogicgames/edgard_in_kimeria/issues/682)). Pinned by `PlatformCrackTest` |
| Decision | D7, D40, D46, D69, D80, D150 |

### Trip-line deadfall (`Deadfall`)

Geometry below is for a log that swings **left**, towards a hero coming from the left (the default); `swing=right`
mirrors it. P is the rope knot on the bough; F is the floor line, 74 px below P (68 px until D166 raised the bough, #705). World Y grows downward, so "above"
means a smaller Y.

| Field | Value |
| --- | --- |
| Family | touch |
| Visibility (D71) | VISIBLE |
| At rest | frame `tied`: a dark bark log (24×10) hauled up on the far side and lashed to the bough with a pale cord, its two ropes slack under it, the log's underside at F-59 (31 px over the head of the D79 figure; about 20 px over the 39 px figure of D168); a pale, bone-coloured trip vine (`efe6c4`) stretched taut between two dark pegs across the floor, 16 px wide and 4 px high, at P.x-140 to P.x-124. No scenery is a horizontal log hung on ropes (the stopped lift, D325, is a lashed log too, but a mechanism: it has a straw top to stand on and hangs from no bough), and no scenery is pale at ankle height on a floor. A bare snag sticks down from the bough on the near side, its tip at P.x-40, 8 px under the bough: where the log will end |
| At-rest cue | none needed: the log, the ropes and the vine are all drawn at rest |
| Reads from | ~320 px: the tied log and the vine enter the screen together |
| Trigger | the hero body box (14×28) overlaps the vine's box (x P.x-140 to P.x-124, y F-5 to F); a hero in the air above F-5 clears it. Either walking direction trips it. Nothing else trips it (no stone, no fireball): the answer is the hero's own feet |
| Telegraph (D7) | frame `strain` for the first half of the warning (the vine tugged into a V, the log shivers 1 px sideways every 0.1 s), frame `slip` for the second (the lashing's knot slips, the log drops 1 px on its ropes) |
| Warning | `TrapWarnings.DEFAULT_WARNING_SECONDS`: 0.4 s / 0.8 s, sampled once at the trip |
| Lethal part | the log's box (24×10) while it swings: one pass from the tied angle (+80°, far side) to the snag (-78°, near side, where the ropes meet the snag's tip) in 0.5 s, on an eased arc (rope 56 px from P to the log's centre, `θ = 80° - 158° · (1 - cos(π t / 0.5)) / 2`). It is at body height (its underside below F-28) only from 0.16 s to 0.34 s after the release, over x P.x-50 to P.x+50. Before the release and once it hangs from the snag it is harmless. A hero who trips the vine and keeps walking (129 px/s) is hit with either warning length: in `forest-1-deadfall` 0.33 s into the swing with 0.4 s, 0.25 s with 0.8 s (`Forest1DeadfallTest`) |
| Counter | jump the vine: nothing fires and the log stays tied, so the hero walks under it; or trip it and stop (or step back): at the trip the hero's centre is at about P.x-146, about 90 px before the band, so stopping within 0.68 s of the trip is safe with either warning (measured), and the log goes by in front of him; walking back is safe too; then walk on. Jump take-offs from 2 to 60 px before the vine clear it (measured). No ammunition answer and none needed (D26) |
| Reset | retry, Restart Level and room re-entry rebuild it tied, with the vine whole. At the catch the ropes lie across the snag's tip and the log eases in under it over 0.25 s (no jump, `DeadfallTrap.SETTLE_SECONDS`); until the rebuild it hangs from the snag on what is left of its ropes (frame `caught`, centre P.x-40, underside at F-42, 14 px over the head) and the vine lies cut in two (frame `cut`), harmless scenery |
| Taught in | `forest-1-deadfall`, on open floor with a falling stone and a RedMob beside it since D105 (#500); its first meeting is a trip-and-stand pocket on the trip vine (D109) |
| Load checks | `DeadfallTrap.problem` (called by `RoomChecks.deadfall` for every room at load): the object is the bough's own 112×24 rectangle and `swing` is empty, `left` or `right`; solid floor (not quicksand) at F from P.x-204 (64 px before the vine, room to stop or to take off) to P.x+56; nothing solid (blocks, falling platforms, walls with their travel, ladders, escalators with their travel) from the bough down to the floor within P.x±68 (the swing), nor within 112 px over the floor from P.x-204 to P.x-68 (the jump over the vine); all of it inside the room; the entrance not on the vine; no entrance, exit, return portal or checkpoint where the log passes at body height (P.x±62, F-33 to F). Mirrored in `check_tiled_links.py` |
| Tests | `Forest1DeadfallTest` (the room; the trip at the vine's first pixel; no jump at the catch (at most 2.13 px a frame); the warning equals the shared one with both assist values, strain then slip; the body-height window and band; harmless before the release and after the catch; the jump window; a walker who keeps going is hit with both warnings; stopping and walking back live; a hero who cannot be hurt is not seen; `swing=right`; reset on retry and Restart Level; pause; the load check), `test_check_tiled_links.DeadfallLinksTest`, `test_check_contrast` (the three parts); `AllocationBudgetTest.deadfallTripAndSwing` (0.0 B/frame) and `forest1DeadfallRoom` |
| Art and sound | sheets `trap-deadfall` (log, 32×16: `tied`, `strain`, `slip`, `swing`, `caught`), `trap-deadfall-bough` (112×24: the bough, its two rope knots and the snag; its thick end swells into a bark collar 7 px over a `Decor:trunk`'s bark, no end grain, D122), `trap-deadfall-vine` (24×8: `taut`, `tugged`, `cut`), the rope a stretched 1×8 strip; grids under `art/objects/forest-traps/`; palette of the sound branch (`perch`) plus end grain `e8c890`/`9c6a34` and the bone `efe6c4`/`b8ad9c` of cord and vine, no accent hue. Active tier: the contrast gate measures the three parts drawn at rest where the game draws them (`tools/check_contrast.py`, `deadfall_parts`), worst in `forest-1-deadfall` (the same over the old sky and over the D92 background): bough 0.464 (0.430 over the D120 layers with the D122 collar), tied log 0.410, taut vine 0.323 (floor 0.28); from the approved mock-up, also vine 0.343 tugged / 0.369 cut, swinging log 0.389, caught log 0.423. Since D166 ([#705](https://github.com/jlogicgames/edgard_in_kimeria/issues/705): the bough 6 px higher, the vine 20 px farther from the knots) the gate measures bough 0.406, tied log 0.523, taut vine 0.377 (2026-11-28; the other figures are from the earlier placement). Sounds: `deadfall_creak` at the trip (warning, 0.3 s, ends before the base 0.4 s release), `deadfall_knock` when the ropes hit the snag (consequence), with six bark chips (`KIND_GRIT`, `EnvironmentFx.barkChips`) falling from it. Consequence (D93): `deadfall_knock` |
| Decision | D88 |

### Creeping bramble (`Bramble`)

Approved by the author on 2026-11-17 ([#364](https://github.com/jlogicgames/edgard_in_kimeria/issues/364),
[D89](DECISIONS.md#d89-the-creeping-bramble-a-clocked-thorn-arm-across-a-lane-taught-at-a-ladder-exit-364-2026-11-17)).

| Field | Value |
| --- | --- |
| Family | rhythm |
| Visibility (D71) | VISIBLE |
| At rest | frame `rest`: a knot of magenta canes rooted in a wall or ledge face, brown roots going into the face, four bone thorn tips always pointing out of it. The thorn family's language (magenta cane, bone tips, ink contour, as the tuft and the root), in a shape no scenery and no other trap has: a clump on a vertical face, not on the floor. Outline in `forest-1-bramble` (`check_contrast.py`, all six frames at the root end, mirrored for `root=right`; the same over the old sky and over the D92 background): `rest` 0.419, worst frame 0.414 (`cane1`, `cane2`) |
| At-rest cue | none needed: the clump is the danger, and it is lethal at every moment |
| Reads from | ~320 px: the clump at rest, and the arm going out and back every period |
| Trigger | the level clock, `(elapsed + phase) mod period`, as the puffball (D46); no dependence on the hero |
| Telegraph (D7) | the clump rustles (`rustle1` for the first half of the warning, `rustle2` for the second: the canes shift by a pixel and a first, then a second bone tip pokes past the clump), with the rustle sound |
| Warning | `TrapWarnings.DEFAULT_WARNING_SECONDS`: 0.4 s / 0.8 s inside the period |
| Rhythm | one cycle: **rest**, then **warning** (0.4 / 0.8 s), then **grow** 0.25 s (the tip runs from the clump to the full reach), **hold** (property `hold`, default 1.0 s, allowed 0.6-1.5 s), **retract** 0.5 s (the tip runs back), and rest again. Defaults: `period` 4.0 s, `phase` 0, so rest is 1.85 s (1.45 s with the assist); rest plus warning, the window in which the lane is open, is 2.25 s with or without the assist. Load rule: rest at least 0.8 s with the assisted warning, so `period >= 0.8 + 0.25 + hold + 0.5 + 0.8` (3.35 s at the default hold) |
| Lethal part | world Y grows downward. A band 16 px tall whose top is 18 px above the floor line and whose bottom is 2 px above it (`floor - 18` to `floor - 2`), so a hero standing on the floor (body `floor - 22` to `floor`) always overlaps it and a graze over the tips does not. Along the lane: the first 12 px from the root face in every phase (the clump); from the root face to the tip while it grows, holds and retracts (the tip moves linearly, 12 px to the full reach in 0.25 s, back in 0.5 s). The full reach is the object's width (48-96 px, default recipe 64) |
| Rhythm, measured | `BrambleTest`, fixture `bramble-test.level` (the teaching recipe): a hero who waits on the ladder and climbs out when the retract ends reaches the exit from every start offset (0.05 s steps); a blind climb-out survives 37 of 80 offsets, the longest safe run 1.85 s |
| Counter | pass during rest or warning (the lane beyond the clump is open for 2.25 s per cycle); wait outside the reach, or below the lane's floor line on a ladder, and go at the next retract. The tip grows at about 200 px/s, faster than the hero runs, so the warning means "leave now or wait". On an open lane a jump over the grown arm also passes; the teaching room puts it over a ladder exit, where the hero comes up inside the lane and only the timed pass works. No ammunition answer: a fireball or a stone does nothing to it |
| Reset | the clock restarts at the authored phase on every room rebuild (retry, Restart Level, room re-entry); no saved room state, as the puffball. Pause freezes it (the clock advances only in `update`) |
| Taught in | `forest-1-bramble` (after `forest-1-lever`): seen cycling from the floor, out of reach, before the hero climbs the ladder it guards. Recipe: the guarded ladder stands at least one tile off the root face, since the clump's 12 px are always lethal (D89) |
| Load checks | `Bramble.fromMap`: the properties `root` (`left` or `right`, required), `period`, `phase`, `hold` read strictly (finite numbers, no unknown key), height 24, width 48-96, the rhythm rule above; `RoomChecks.bramble`, for every bramble of every room at level load: `Bramble.placementProblem`, the root edge against a solid face (not a one-way platform) over the band's whole height, and a floor or shelf top under the tip end and 16 px beyond it (split collisions and 0.5 px offsets merged with `FLOOR_TOLERANCE`, as the deadfall); `RoomChecks.requireSafeSetting` (inside the room; the lethal part at full reach never covers the entrance, the `RoomExit`, a side room's return portal or a `Checkpoint`). Mirrored in `check_tiled_links.py` (`check_bramble`) |
| Tests | `BrambleTest` (fixtures `bramble-test.level` and three broken ones): the warning equals the shared warning in play (0.4 and 0.8 s); every phase boundary at both assist values; the cues once per cycle; the tip's extent; the lethal band as a rectangle against the floor line (top `floor - 18`, bottom `floor - 2`, from the root face); a standing hero hit only where the thorns are; reset on retry and Restart Level; pause; the static ladder; the waiting and blind ladder exits; the load failures; split faces and floors and sub-pixel offsets within the tolerance. `AllocationBudgetTest.brambleCycles` 0.0 to 0.7 B/frame (ceiling 8). `tools/test_check_tiled_links.py` (the mirror agrees with the fixtures). `Forest1BrambleTest` (the room: census, in view from the entrance, its cues heard from the entrance (camera-view gate), mastered route 10.73 s, every start offset 9.42 to 12.80 s, retry) |
| Art and sound | `trap-bramble` 16×24 × 6 (`rest`, `rustle1`, `rustle2`, `cane1`, `cane2`, `tip`; grid `art/objects/forest-traps/bramble.grid`): the clump is drawn at the root; the arm is alternating `cane1`/`cane2` segments behind the `tip` at the current extent, so it grows and retracts by whole pixels; drawn mirrored for `root=right`. Palette: ink `0b0814`, cane `c2307a`/`6e1650`, root `4a2e1c`, bone `efe6c4`/`a89c78` (the tuft's magenta and bone, no new accent). Active tier (D76). Sounds `bramble_rustle` at the warning and `bramble_lash` at the grow, heard only while the bramble is in the camera view (SOUND_DIRECTION; auditioned by the author 2026-11-17, approved). Consequence (D93): `bramble_lash` |
| Decision | D46 (rhythm rules), D89 |

### Hanging hive (`HangingHive`)

| Field | Value |
| --- | --- |
| Family | rhythm |
| Visibility (D71) | VISIBLE |
| At rest | frame `rest` of `trap-hive` (24×32): a paper wasp hive in rose and dark crimson bands (the danger family, not the walk cue's straw) with an ink contour and a dark mouth, hanging by a short stalk from a bough drawn into the top 5 rows, the bough's collar 4 px over the bark of a `Decor:trunk` (D122; the trunks of `forest-1-hive` at room x 504 and 796); specks drift at its mouth: every 0.4 s one 1 px speck (ink `0b0814` and rose `c87896` in turn, so one of each reads on sky and on dirt) flies from the mouth to a point 4-8 px below or beside it over 0.8 s, `KIND_GRIT` of the hive's own `KimeriaParticleSystem` (24), seeded from the object's position. No scenery hangs from a bough, has an ink contour or moves: it reads as active |
| At-rest cue | none needed |
| Reads from | ~320 px |
| Trigger | the level clock, `(elapsed + phase) mod period`: calm, warning, then release for the last `curtain` s of the period (as `Puffball`); no dependence on the hero |
| Telegraph (D7) | `shake1` and `shake2` in turn every 0.1 s (the body sways 1 px under a still bough; `shake2` shows stinger tips in the mouth); specks gather: every 0.05 s one flies from a 10 px ring into the mouth over 0.3 s |
| Warning | `TrapWarnings.DEFAULT_WARNING_SECONDS`: 0.4 s / 0.8 s, taken from the calm; the release starts at the same point of every cycle, assist or not |
| Lethal part | a falling band 8 px wide (the drawn width of `trap-stingers`) centred on the hive, from the mouth (object top + 26) to the first solid under it (any Collisions block but quicksand; a ladder is not solid). Stingers leave for `curtain` s (1.0) and fall at 240 px/s: the band runs from `mouth + 240 max(0, s - curtain)` to `mouth + 240 s`, cut at the solid (`s`: seconds since the release began). Every height is lethal for exactly `curtain` s, d px below the mouth from d / 240 s after the release. A release that would have begun before the room started counts from its start. The hive never hurts |
| Counter | free: pass in the calm (on open floor the 8 px band plus the 14 px body is about 0.2 s of walking); on a ladder under it, start the climb right after a curtain has passed the foot (a 112 px ladder under a 182 px band with a 4.5 s period: a 2.94 s window). Optional, never required (D26): knock it down by hitting its 20×19 body box (x + 2, y + 7) with a thrown stone (free, D39; from the floor it is a jump-throw, a standing throw rises only about 10 px) or a fireball (one charge, spent). It falls harmlessly and lies split on the solid, the bough is left `bare`, the specks scatter, no stinger leaves after the hit; those already falling finish their fall |
| Reset | retry, Restart Level and room re-entry rebuild it hanging at the authored phase (as the puffball; no saved room state) |
| Taught in | `forest-1-hive` (after `forest-1-guard`): first over open floor, seen raining from the entrance, then over the ladder to the exit ledge; the stone by the entrance offers the knock-down |
| Load checks | `HangingHive.fromMap` and `RoomChecks.hive`, at load, for every room: only `period` (default 4.0), `phase` (0), `curtain` (1.0), finite; 24×32; a solid under the mouth in its room at least 32 px down; `period >= curtain + depth / 240 + 0.8 + 0.8`; no `Actionable`, `Escalator` or `FallingPlatform` in the band; `RoomChecks.requireSafeSetting` (not over the entrance, exit, a side room's return portal or a checkpoint). Mirrored in `check_tiled_links.py` (`hive_problems`) |
| Tests | `HangingHiveTest` (`hive-test.level`), `Forest1HiveTest` (the room), `AllocationBudgetTest.hangingHivesCycleAndOneIsKnockedDown`, `test_check_tiled_links.HangingHiveLinksTest` |
| Art and sound | `trap-hive` 24×32 × 7 (rest, shake1, shake2, release, bare, falling, fallen; grid `art/objects/forest-traps/hive.grid`) and `trap-stingers` 8×16 × 2 (fall1, fall2, drawn a row at a time down the band so the darts move with it; `stingers.grid`), authored sprites; the specks are particles. Palette: ink `0b0814`, bough `4a2e1c`/`8a5a30`, paper `b85a80`/`9c2050`/`86101f`, rose light `c87896`/`9a6070` (the danger family since 2026-11-21, off the walk cue's straw `e1cfa5` and the fungus ochre `e2b25a`); no accent hue. Active tier, every frame gated where it is drawn in `forest-1-hive` (D76): hive frames 0.467 at worst (0.395 over the D120 layers with the D122 collar), falling 0.650, fallen 0.644 (drawn on the floor line, over the floor tiles), stingers 0.401. Sounds `hive_buzz` (warning), `stinger_rain` (release), `hive_fall` (knock-down), heard only while the hive or its band is in the camera view. Consequence (D93): `stinger_rain`, `hive_fall` |
| Decision | D90 |

### Ember fissure (`EmberFissure`)

**Kept for the Swamp ([D129](DECISIONS.md#d129-the-lance-root-replaces-the-forests-ember-fissure-562-2026-11-22)).** `forest-fissure` places the lance root now (same clock, column and rules, one shared element); the fire jet returns as a Swamp geyser ([#105](https://github.com/jlogicgames/edgard_in_kimeria/issues/105), [#399](https://github.com/jlogicgames/edgard_in_kimeria/issues/399)). Its code, art, sounds and tests stay.

Approved by the author on 2026-11-17 ([#366](https://github.com/jlogicgames/edgard_in_kimeria/issues/366),
[D91](DECISIONS.md#d91-the-ember-fissure-a-clocked-fire-jet-from-a-floor-crack-taught-in-forest-2-366-2026-11-17)).

| Field | Value |
| --- | --- |
| Family | rhythm |
| Visibility (D71) | VISIBLE |
| At rest | frames `rest1`/`rest2` of `trap-fissure` (16×12, top = floor line − 4: four rows of crust stand on the floor, eight cut into it): a low crust of ash with a pale sky-facing rim (`d8d6e8`) split by a slit glowing dull red, pulsing red ↔ red-orange every 0.5 s. It moves, sits on the floor line where no scenery is drawn, and carries the ember accent no scenery has (D76) |
| At-rest cue | none needed |
| Reads from | ~320 px: the pulse and the pale crust over the floor line; the jet itself is seen across the screen |
| Trigger | the level clock, `(elapsed + phase) mod period`: calm, warning, then the jet for the last `jet` s of the period (as the hive); no dependence on the hero |
| Telegraph (D7) | `warn1` for the first half of the warning (the slit orange), `warn2` for the second (the crust lips lift 1 px, the slit turns yellow, their inner edges lit); sparks rise: every 0.08 s one 1 px spark (`ffd23a`, `f07a1a`, `fff4b0` in turn) climbs 8-24 px from the slit over 0.4 s, `KIND_GLOW` of the fissure's own `KimeriaParticleSystem` (24), seeded from its position; the rumble sound |
| Warning | `TrapWarnings.DEFAULT_WARNING_SECONDS`: 0.4 s / 0.8 s, taken from the calm; the jet starts at the same point of every cycle, assist or not |
| Rhythm | one cycle: **calm**, **warning** (0.4 / 0.8 s), **jet** (`jet`, default 1.0 s: the top rises in 0.1 s, holds, sinks back in the last 0.2 s). Defaults: `period` 3.5 s, `phase` 0, `height` 96 px: calm 2.1 s (1.7 s with the assist), the way open (calm + warning) 2.5 s with or without the assist. Load rule: `period >= jet + 0.8 + 0.8` (the assisted warning and at least 0.8 s of calm), so 2.6 s at the default jet. A cycle whose warning would have begun before the room started stays calm, so every jet is announced in full |
| Lethal part | world Y grows downward. A column 8 px wide centred on the fissure (object x + 4 to x + 12), from the floor line up to the jet's top: `floor − height × f`, f rising 0 → 1 in 0.1 s, 1 through the hold, 1 → 0 in the last 0.2 s. It is lethal exactly where it is drawn. Embers pass through a one-way `Platform` (a branch); a solid block above cuts the column at its bottom edge. The crust itself never hurts |
| Counter | free: walk past in the calm or the warning (the 8 px column and the 14 px body are 0.17 s of walking (D166)); wait beside the column; on a branch it pierces, stand clear of its 8 px or cross between jets. Not jumpable at the default height (96 px, more than the 77 px jump of D166). No ammunition answer: a fireball or a stone passes through and does nothing |
| Reset | retry, Restart Level and room re-entry rebuild it at the authored phase (no saved room state); pause freezes it (the clock advances only in `update`) |
| Taught in | `forest-fissure` (`forest-2`, after `forest-walls`): seen jetting from the entrance over open floor, then under a one-way branch on the step to the exit ledge, which it pierces; `ForestFissureTest` |
| Load checks | `EmberFissure.fromMap` and `RoomChecks.fissure`, at load, for every room: only `period` (3.5), `phase` (0), `jet` (1.0, 0.6-1.5), `height` (96, a multiple of 16 from 48 to 128), finite; 16×12; the rhythm rule above; a solid floor (not a one-way platform or quicksand) whose top is the floor line under all 16 px (split blocks merged, 0.5 px tolerance); a solid block above may cut the column to no less than 32 px (`ceilingAbove`); no `Actionable`, `Escalator` or `FallingPlatform` in the column; `RoomChecks.requireSafeSetting` (the column inside the room, never over the entrance, the exit, a side room's return portal or a checkpoint). Mirrored in `check_tiled_links.py` (`fissure_problems`) |
| Tests | `EmberFissureTest` (`fissure-test.level`: open floor, then the branch step): the warning equals the shared warning (0.4 and 0.8 s); every phase boundary; the column's rise, hold and sink as a rectangle against the floor line; lethal only inside the 8 px column, never the crust; no unannounced jet at the room start; the sounds once per cycle and only in the camera view; the falling sparks and the spent frame after every jet; a walker who goes when a jet ends passes at every 0.05 s offset with and without the assist (a blind walker dies at 23 of 71 offsets); a climber who goes when a jet ends crosses the branch to the ledge at every offset with and without the assist (3.75 to 6.73 s after the start delay); waiting on the branch beside the column is safe; retry and Restart Level; pause; determinism and the spark pool; the load rules. `AllocationBudgetTest.emberFissuresCycle` 1.1 B/frame (ceiling 8). `test_check_tiled_links.EmberFissureLinksTest` |
| Art and sound | `trap-fissure` 16×12 × 6 (`rest1`, `rest2`, `warn1`, `warn2`, `vent`, `spent`; grid `art/objects/forest-traps/fissure.grid`) and `trap-ember-jet` 8×16 × 4 (`jet1`, `jet2`: the column tile, drawn a row at a time up from the floor line and swapped every 0.05 s so the flame climbs; `top1`, `top2`: the 8 px tip; `ember-jet.grid`), authored sprites; the sparks are particles. Palette: ink `0b0814`, ash `d8d6e8`/`9a97ad`/`5b5870`, ember `7a1a14`/`b3201a`/`d8461c`/`f07a1a`/`ffd23a`/`fff4b0` (the stump's family: dull red at rest, orange and yellow only in the warning and the jet); no new hue. Active tier over the night `2c3f66` (D92), measured by `check_contrast.py` at the two fissures of `forest-fissure`: fissure 0.377 at worst, jet tile 0.349, tip 0.398 (floor 0.28), with no moon rim: the pale ash rim and the flame already read on the night. Sounds `fissure_rumble` (warning) and `ember_jet` (the jet), heard only while the fissure or its column is in the camera view (SOUND_DIRECTION). Every jet, hit or miss, also leaves seven sparks falling from the upper column as it sinks and the sooted `spent` frame for 0.4 s. Consequence (D93): `ember_jet`. The author played the room and heard both sounds in play on 2026-11-18 ([#463](https://github.com/jlogicgames/edgard_in_kimeria/issues/463)) |
| Decision | D46 (rhythm rules), D91 |

### Leg-hold trap (`LegHold`)

Card, hidden look, floor placement, Bat 43 and the 6/14 px boxes approved by the author on 2026-11-22 (relayed; see D128; Bat 43 was later removed, D180) ([#561](https://github.com/jlogicgames/edgard_in_kimeria/issues/561),
[D128](DECISIONS.md#d128-the-leg-hold-trap-replaces-the-forest-bomb-561-2026-11-22)). A hunter's trap of forest materials, so it
is no plant (D42, D71 reject one); it lies flat under leaves. World Y grows downward: the box's bottom is the floor.
The resting picture was revised on 2026-12-05 ([#799](https://github.com/jlogicgames/edgard_in_kimeria/issues/799), D197): playtest 4 found it did not read as a trap, and the author decided to keep it
disguised and show the jaw arcs at the rim of the litter. Playtest 13 did not recognise that picture either, so it was redrawn on 2026-12-31
([#1254](https://github.com/jlogicgames/edgard_in_kimeria/issues/1254), [D343](DECISIONS.md#d343-the-page-the-leg-hold-and-the-split-stone-are-redrawn-1254-2026-12-31-amends-d197-d199)): the author chose a row of big teeth on real frames; the trap stays disguised.

| Field | Value |
| --- | --- |
| Family | touch |
| Visibility (D71) | **DISGUISED** (the first card was VISIBLE with open jaws; the author rejected it on 2026-11-22: a real leg-hold lies on the ground, under leaves) |
| At rest | frame `open` of `trap-leghold` (32×16, bottom on the floor line): **five big bone teeth** (three rows tall and three px wide at the foot; the middle one lower, beside the heap of leaves) on an **iron jaw** that runs the whole 24 px lethal span, with dry leaves over it: a heap in the middle, single leaves on the iron, a bed 2 px deep under it. The leaves are the disguise: the jaws lie flat, and nothing rises past the 6 px lethal box in any frame but `snap` and `shut` (D343) |
| At-rest cue | always drawn, the same on every instance, all of it together found nowhere else: the **teeth** (`efe6c4`, shaded `b8ad9c`), the **iron jaw** (`a9b3d0` over `4a4f6a`), a short **iron chain** on the ground at the right end and the **low stake** (`a8733c`/`4a2e1c`, 5 px) it is tied to. The teeth say "jaw" by shape, the iron says "made", the chain says "tied down". Always there; the first meeting shows what it does (below) |
| Reads from | the row of teeth, at game scale; outline 0.433 at worst over all six frames, the first and the last tooth on their own 0.665 and 0.668 (`LegHold:tip`, `LegHold:tip2`, active tier, D76). The danger itself reads from the trigger zone. That a person who has not seen it names it ("a trap") from this picture alone is an open box of [#1254](https://github.com/jlogicgames/edgard_in_kimeria/issues/1254) until a player says it |
| Trigger | two. **Zone:** the hero's body box (14×28) overlaps the litter's box widened by `zone` px (default 24, 16 to 64) each side and 32 px up: starts the warning. **Contact:** the body box overlaps the litter's box (24×6 px, x + 4 to x + 28, on the floor line) while the jaws are open, also during the warning: the leg is caught at once. A **thrown stone** that lands on the litter snaps the jaws at once, empty (kept, drops). A **fireball cannot snap it**: it flies at floor−19..floor−9 with no gravity and passes over the 6 px litter (pinned by `LegHoldProjectilesTest`) |
| Telegraph (D7) | `rattle1` and `rattle2` alternate every 0.1 s: the leaves shiver and the teeth shift 1 px sideways (together in `rattle1`, apart in `rattle2`), never above the 6 px lethal box; soil specks (`KIND_GRIT`) hop from the hinges every 0.1 s; `leghold_rattle`. The litter moving is the tell, so a player who missed the cue still sees it before the snap |
| Warning | `TrapWarnings.DEFAULT_WARNING_SECONDS`: 0.4 s / 0.8 s, sampled once when the hero enters the zone; staying or leaving does not restart or cancel it |
| Lethal part | open (OPEN and WARNING): the litter's box, **24×6 px** (floor−6..floor, the litter and its teeth as drawn); for the snap's 0.1 s (`snap`): the **24×14 px** arch of the sprung jaws (floor−14..floor, as drawn), so a hero over the litter within 14 px of the floor is caught at that instant; shut and re-arming jaws never hurt |
| Cycle | OPEN, WARNING, SNAP (0.1 s), SHUT for `window` s (default 2.0, 1.0 to 3.0; past the window it stays shut while the hero's body is over the litter's box, so the jaws never lift under a foot), REARM (0.3 s, the leaves settle back), OPEN again; if the hero still stands in the zone the next warning begins at once |
| Counter | free (D26): stand in the zone short of the litter, let it snap empty and walk over it shut (24 px and a 14 px body are 0.29 s of walking, the window is 2.0 s); or jump the litter (6 px high); or walk back out. Optional: a thrown stone from afar (free, D39). No answer needs ammunition; the fireball does not work on it, by its geometry, and that costs nothing (D26) |
| Reset | retry, Restart Level and room re-entry rebuild it open with no warning started |
| Taught in | `forest-entry` (`forest-2`): the first meeting is a trip-and-stand pocket (D109) at x 476 on the floor short of the jaws, where a hero who walks off the stair arrives, beat 3 among known beats (D105). The room card introduces `leg-hold` (the D71 teaching-room check, `TrapTeachingRoomTest`). **How the cue is learned there:** from x 476 (in the zone, 17 px clear of the litter) the cue, the tell and the act play on one object, hit or miss, before any lethal choice: the teeth on their iron, the chain and the stake at rest, the same litter and teeth shivering when he enters the zone, then after 0.4 s the leaves burst and the jaws spring up to 14 px and snap empty, stay shut 2.0 s and the leaves settle back; the cycle repeats while he stands in the zone |
| Load checks | `LegHold.fromMap` (properties `zone` and `window` only, finite, in range; 32×16) and `LegHold.problem` (a floor, a block or a one-way platform, under all 32 px, merged within 0.5 px; 96 px of free height over the jaws, a one-way platform is no solid), `RoomChecks.legHold` for every room at load (the snapped arch inside the room, never over the entrance, the exit, a side room's return portal or a checkpoint); mirrored in `check_tiled_links.py` (`leghold_problems`) |
| Tests | `LegHoldTest` (the warning equals the shared warning at both assist values; contact while open catches at once and a hop over the 6 px litter is safe; the snap catches only its 14 px arch; shut jaws are harmless; the cycle, the jaws staying shut under a foot; retry, Restart Level, re-entry; the load rules), `LegHoldProjectilesTest` (a thrown stone landing on the litter snaps it and is not consumed; a fireball flies over it and never snaps it), `FirstMeetingPocketTest.forestEntryTheLegHold` (the pocket and the trip-and-stand condition), `RoomReplayTest` (the route, the retry, `noMonsterReachesTheSecondPitOrTheFloorBehindIt`), `test_check_tiled_links.LegHoldLinksTest`, `AllocationBudgetTest.legHoldsRattleAndSnap` |
| Art and sound | `trap-leghold` 32×16 × 6 (`open`, `rattle1`, `rattle2`, `snap`, `shut`, `rearm`; grid `art/objects/forest-traps/leghold.grid`), moon rim on the iron's top edges only (`RIM_STYLE`; leaves and stake keep their colours, `RIM_KEEP`): a rim on the sides too drew a white box round the picture (D343). Palette, 11 opaque colours in the grid and the rim `c4cfe8`: bone `efe6c4`/`b8ad9c`, iron `a9b3d0`/`4a4f6a`, wood `a8733c`/`4a2e1c`, leaves `d09a55`/`a8733c`/`968544`/`5b4a22`/`33301a`/`4a5a22`. `snap`: two iron jaws up to 14 px, their teeth interlocking, the leaves flying; `shut`: the same jaws folded low and dull, one zigzag seam and no holes (two dark gaps read as a face); `rearm`: the teeth as at rest while the leaves settle. Active tier, 0.433 outline at worst and 0.665 / 0.668 for the two teeth measured on their own (`check_contrast.py`). Specks and chips are particles (`KIND_GRIT`). Sounds `leghold_rattle` (warning) and `leghold_snap` (the act), heard only while the trap is in the camera view; checked in the running game by the author, 2026-11-24 ([#561](https://github.com/jlogicgames/edgard_in_kimeria/issues/561)). Every snap, hit or miss, bursts the leaves and throws five bone and bark chips up. Consequence (D93): `leghold_snap` |
| Decision | D128 (amends D51), D197 (jaw arcs, #799), [D343](DECISIONS.md#d343-the-page-the-leg-hold-and-the-split-stone-are-redrawn-1254-2026-12-31-amends-d197-d199) (the look now) |

### Lance root (`LanceRoot`)

Approved by the author on 2026-11-22 (relayed) ([#562](https://github.com/jlogicgames/edgard_in_kimeria/issues/562),
[D129](DECISIONS.md#d129-the-lance-root-replaces-the-forests-ember-fissure-562-2026-11-22)). It has the ember fissure's clock,
column and rules (D91, the [card](#ember-fissure-emberfissure)): only the look, the particles and the sounds differ, so the two are
one element (`clocked-column`), a reskin by the registry's rule.

| Field | Value |
| --- | --- |
| Family | rhythm |
| Visibility (D71) | VISIBLE |
| At rest | frames `rest1`/`rest2` of `trap-lance-root` (16×12, top = floor line − 4): a burl of bark (`4a2e1c`/`8a5a30`) on the floor with a dark hollow and wet crimson heartwood (`86101f`, `c87896`) pulsing every 0.5 s, ink contour and the moon rim. It moves, sits on the floor line and carries the danger family's crimson (D76) |
| At-rest cue | none needed |
| Reads from | ~320 px: the pulse and the burl; the lance itself is seen across the screen |
| Trigger | the level clock, `(elapsed + phase) mod period`, as the ember fissure (D91): calm, warning, then the thrust for the last `jet` s; no dependence on the hero |
| Telegraph (D7) | `warn1` (the bark lips lift and a bone tip shows) for the first half of the warning, `warn2` (the tip up 2 px, wobbling) for the second; soil specks hop from the lips every 0.06 s (`KIND_GRIT` of the object's own system); `root_creak` |
| Warning | `TrapWarnings.DEFAULT_WARNING_SECONDS`: 0.4 s / 0.8 s, taken from the calm; the thrust starts at the same point of every cycle, assist or not |
| Rhythm, lethal part, counter, reset | exactly the ember fissure's (D91): period 3.5 s, jet 1.0 s (up in 0.1 s, held, down in 0.2 s), height 96 px; the 8 px column from the floor line up to the tip, lethal exactly where drawn, through a one-way branch and cut by a solid above; free counters only (wait beside the column, cross between thrusts; a stone or a fireball does nothing); rebuilt at the authored phase on every retry, Restart Level and room re-entry; pause freezes it |
| Taught in | `forest-fissure` (`forest-2`): seen lancing from the entrance over open floor, then under the one-way branch it pierces; `ForestFissureTest` |
| Load checks | the ember fissure's, through the shared base (`EmberFissure.fromMap`, `RoomChecks.fissure`), the type named in the errors; mirrored in `check_tiled_links.py` (`fissure_problems`) |
| Tests | `LanceRootTest` (step for step the ember fissure's phases, frames and column at both assist values; the warning equals the shared one; the chips; the sounds once per cycle and only in view; the load on `lance-test.level`), `ForestFissureTest` (the room: a walker who goes when a thrust ends passes at every offset), `FirstMeetingPocketTest.forestFissureTheFirstFissure`, `RoomReplayTest`, `AllocationBudgetTest.lanceRootsCycle` |
| Art and sound | `trap-lance-root` 16×12 × 6 (`rest1`, `rest2`, `warn1`, `warn2`, `vent`, `spent`; `lance-root.grid`; moon rim) and `trap-lance-shaft` 8×16 × 4 (`shaft1`, `shaft2`: the column tile, swapped every 0.05 s so the bark rings climb; `top1`, `top2`: the 8 px bone tip; `lance-shaft.grid`; no rim, a repeating tile). The column is pale bleached wood round crimson heartwood with dark rings and the tip is bone: an ink outline vanishes on the night (D92), the pale edge carries the contrast. Active tier over the night at the placed roots: burl 0.449, shaft 0.529, tip 0.482 at worst (D76). Sounds `root_creak` (warning) and `root_thrust` (the thrust), heard only while the root or its column is in the camera view; checked in the running game by the author, 2026-11-24 ([#562](https://github.com/jlogicgames/edgard_in_kimeria/issues/562)). Every thrust, hit or miss, drops six bark chips from the upper column as it sinks and shows the `spent` frame for 0.4 s. Consequence (D93): `root_thrust` |
| Decision | D91 (the clock and column), D129 (amends D91) |

The forest boss raises the same roots (the sheets, the column and both sounds) as one of its attacks, five at once, 48 px tall,
on its own clock ([BOSS.md](BOSS.md#special-attacks-and-poise-625-d157), D157).

### Decoy portal (`DecoyPortal`)

**Approved in outline by the author on 2026-12-05** (red-ring entry ripple with its own darker sound, the mid-level Continue key, the `Rooms`-layer marker); **the look changed twice on 2026-12-06 at the author's word:** the first look, a violet portal with a red halo, was made for a decoy; once the portal led to a real extra room (#855, #856) it became a plain crimson portal with no halo (#866); after the fifth playtest (F4) the author decided it is **redder, with the red halo back** (#871): a red ramp on the whole portal and the halo ring and its sparks round it. Built under [#854](https://github.com/jlogicgames/edgard_in_kimeria/issues/854), part of
[#853](https://github.com/jlogicgames/edgard_in_kimeria/issues/853); [D205](DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123)).
**Built (#854); shipped in `forest-copse` and `forest-fork` ([#855](https://github.com/jlogicgames/edgard_in_kimeria/issues/855), #856) and, since [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960), over the roof of `forest-1-guard`:** the catalogue row exists
(above, `Taught in` `forest-1-guard`) and `TrapCatalogTest` fails a shipped map that places the type with no row (see "Load checks").
A portal like a room's exit (D123), in red, off the required route of a room and before its real exit. Walking into it is a
choice: it leads to a side room of known monsters, with a prize or without, and back. All look alike, whatever the cave holds and
however hard it is (D260). The review frame
([decoy-portal-frame.png](references/decoy-portal/decoy-portal-frame.png): violet exit, the red side-room portal with its halo, amber level end, on the night colour, two moments 0.9 s apart) shows the look of #871.

| Field | Value |
| --- | --- |
| Family | touch (the body box enters the rectangle, as the room exit's `Level.atRoomExit`) |
| Visibility (D71) | VISIBLE: it is drawn from the room's first frame and red is a colour no scenery and no other portal shares |
| At rest | the whole portal of D123 (rim sparks, three arms, infall, soft light) with its colours taken from the **red ramp** `6b0612 b30c1b f01b22 ff4f40 ff9a8a` instead of the violet one, and the **red halo** round it, drawn all the time: a ring of soft light of the ramp's bright step just outside the rim (1.34 radii out, about 8 px past it at the top, 40 dots a second, 17 px, each living 1.5 s) that **breathes** between 0.44 and 1.0 of full strength on a 1.6 s beat, and red sparks (1 or 2 px, 52 a second, living 0.9 s, bright and pale steps) drifting round it the other way between 1.30 and 1.46 radii. **Redder than the first crimson** (#871): the old pale steps `ff6b61 ffc7b3` read pink and salmon, so the pale steps are now `ff4f40 ff9a8a` (green 0.31 and 0.60 of full against 0.42 and 0.78, red kept at 1), and every step keeps its red well above its green and blue (the lightest `ff9a8a` is still a red, never a white); the halo is steadier than the first one (breath floor 0.44 against 0.2), because the playtest's tester did not notice it. Light only, behind the hero and every object like the portal (D123), never darkening anything. Red is the danger family's colour (D76), which fits a room that is hard to leave, and the level-end portal is amber (#605) and the room exits violet, so it cannot be taken for either (the hue of the bright step is 358 degrees, amber's 29, violet's 270) |
| At-rest cue | none needed (VISIBLE): the portal is red at rest, always, from the first frame, on every instance |
| Reads from | ~320 px (the oval is 48 px tall). The portal is not in view when the room opens and stands before the real exit, so the hero meets it walking on, with the real violet portal already seen or in sight ahead |
| Trigger | the hero's body box (14×28) overlaps the decoy's rectangle (32×48 by default, like a `RoomExit`) and `Player.canLeaveRoom()`; the same test as `atRoomExit`, against the decoy's own rectangle, never the long room's exit |
| Telegraph (D7) | none: it never hurts, so there is nothing to wind up. The warning is the red at rest; the act (the side trip) is the leave ripple of D123 with **red rings** (same 0.20 s hold, motes pulled in, screen ripple) and its own sound |
| Warning | none (it is not lethal); the side room's monsters keep their own notices and wind-ups exactly as built (D5, D59, D100) |
| Lethal part | none. The danger is the side room it leads to (a crowd of known monsters, thorn roots, stones to throw and, since #873, falling stones from a cave's ceiling) |
| Counter | free: do not enter (the required route to the real exit is unchanged); if entered, the side room's portal back is in view from the start and its escape is a learnable route (D173, measured by a scripted sweep in #855 and #856), never luck; the pause menu's Restart Level always works (it restarts the level, D3 unchanged), and after 15 deaths in a row in the stay a return portal opens at the left of the side room (the next row). No answer needs ammunition (D26) |
| Reset | **Death in the long room:** as always (D3), the room is rebuilt, and the decoy is there at rest again. **Entering the decoy** snapshots what a retry would not undo, with the same bookkeeping as a room exit (`RoomMemory.snapshot`): levers and what they drive, dead monsters, torches, walls, ladders and explosive traps; the hero's provisional pickups and his ammunition are set aside (`ArtifactInventory.shelve`) and the side room opens with the inventory as it stood. A monster that is alive stays alive and is put back by the rule of a healer return (`Enemy.revisit`, D180); any other trap that has acted is rebuilt from the map, as on entry. **Death in the side room** replays the side room (D3) and rolls back what was picked up there; the hero stays in it. **Return** through the side room's own portal (a normal D123 exit, violet) restores the long room from the snapshot with the hero beside the decoy (`DecoyStart`), gives back what he carried in, and secures the side room's pickups (the default; the author left it open). A charge won in the side room is his: the long room's own retry stock moves up with it; the coins follow the same rule (`KimeriaGame.enterNextRoom`). A later death in the long room still resets it as D3 says, to its state at its own entry (the snapshot is kept apart from the room's secured visit, so the trip never secures the long room). Restart Level and New Game drop the snapshot with the level, and the save's side-trip mark with it. **Death after a Continue taken from a side room** (author, 2026-12-05): the long room is then the current room, so D3 applies as in any room: the hero respawns at that long room's normal start (`RoomStart`), not beside the decoy, until the author says otherwise; only the Continue itself, never a retry, uses `DecoyStart`; while still inside the side room (no Continue) death replays the side room |
| Way back after repeated deaths ([#872](https://github.com/jlogicgames/edgard_in_kimeria/issues/872), author, 2026-12-06) | A side room can be hard to leave (about 1 try in 10 for the learned route in `forest-copse-den`, about 10 % in `forest-fork-den` (10.2 to 11.0 % since it grew, D305), so the imprecise hero of the sweep needs about 10 tries for one escape), and the menu's Restart Level was the only way out. After the hero dies **15 times in a row** in one stay in a side room, a **second return portal opens at the left of the room**: the violet room-exit portal of D123, grown from its centre by the grow of D206 (`PortalFx.open()`, 1.0 s from 0.04 of the oval, live only when fully grown) with the `portal_open` sound. It opens as the room is rebuilt for the 16th try, so the hero stands beside it and sees it swell; it leads where the room's own exit leads (the long room restored from its snapshot, the hero beside the decoy, what he carried in given back, the side room's pickups secured: the return rules above) and plays the same leave ripple and `decoy_return` sound. **The count** belongs to one stay: it starts at 0 on entering the side room, a death (a hit or a pit) adds 1, and leaving by any portal (the room's own exit included), Restart Level, a new visit and a Continue all clear it; it is run state of the `Level` (`SideRoomReturn`, as D183's `BossRetryOffers`), never saved, so a quit starts it over. Once open the portal stays, at full size from the first frame of every later try, until the hero leaves. A first-time visitor never meets it early: it needs 15 deaths in the stay, and the room's own exit is unchanged and in view from the start. **Where:** an authored `ReturnPortal` marker in the `Rooms` layer named after the side room, a rectangle on the floor flush with the left wall (the oval stands on its bottom edge, as on a `RoomExit`), clear of the start (at least 24 px from the hero's start body, so a respawn never sends him back at once) and of every lethal object (at least 96 px, the start's rule): `forest-copse-den` x 16-24, y 256-304 of the room (the hero's start body begins at x 49, the first lethal object, the thorn root, at x 160), `forest-fork-den` x 16-32, y 256-304 (start body at x 57, first lethal object at x 216), `forest-1-guard-cave` x 16-24, y 256-304 (the first lethal object, a bat, at x 303). No hint text (D33); it is seen (the portal's light) and heard (`portal_open`, then the leave's own sound), hit or miss (D93). It never hurts and never changes the room's lethal objects, so the escape rate measured for each den (D173) stands. Every side room, today's three and any later one, carries a `ReturnPortal` (a load error otherwise) |
| Taught in | `forest-1-guard` ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)), the first portal of the game, on a ledge over the roof route; its cave, `forest-1-guard-cave`, is the simple kind. There is **no teaching room** (the author, 2026-12-05) and no hint text (D33). What is lost: the first meeting may be a first death in a side room, which the instant retry keeps cheap. A hero who walks on passes under it; a jump up on to the ledge takes him in ([rooms/forest-1-guard.md](rooms/forest-1-guard.md)). Before #960 the first was `forest-copse` ([#855](https://github.com/jlogicgames/edgard_in_kimeria/issues/855)) |
| Load checks | `RoomLayout` reads the `Rooms`-layer markers, all carrying the side room's name: `SideRoom` (its bounds; it is appended after the linear rooms, so `hasNextRoom`, the room order and the room cards' play order never see it), `RoomStart` and `RoomExit` of that name (its own entrance and its portal back), `DecoyPortal` (a rectangle inside one long room), `DecoyStart` (a point in the same long room: where the hero stands on return and on Continue) and `ReturnPortal` (a rectangle inside the side room: where its way back grows after 15 deaths, #872). Every side room has exactly one of each; a long room holds at most one decoy; an orphan name, an overlap and a marker outside its room fail the load (`DecoyTripTest.aMapWithABrokenSideRoomFailsToLoad`, four bad fixture maps). `RoomChecks.portalStarts` fails a start whose body box (14×28) lies less than 24 px from the decoy (it would send the hero back at once), and a side room whose start body lies less than 24 px from its `ReturnPortal` for the same reason; `tools/check_tiled_links.py` (`check_decoys`, `DecoyLinksTest`, with the `ReturnPortal` cases) mirrors all of it and adds that a side room is no wider than its level's caves (D261: 640 px in `forest-1`, 960 px in `forest-2`, 1280 px after it), that its `ReturnPortal` lies inside it, 24 px or more from the room's start body and 96 px or more from every lethal object, and that no lethal object stands within 96 px of the decoy's start, and runs every room check (standing places, passages, falling traps) on side rooms too. The catalogue gate reads the maps: `TrapCatalogTest.aShippedDecoyPortalHasACatalogueRowAndARowHasAShippedDecoyPortal` fails a shipped map that places a `DecoyPortal` with no row (and a row no map places); `DecoyPortal` is a `Rooms`-layer marker, so the spawner's table never lists it and the stale-row test skips it (`TrapCatalogTest.ROOMS_LAYER_TYPES`) |
| Tests | `DecoyTripTest` (the layout and the four bad maps; the decoy leads to the side room and the return goes back to the same state: lit torch, held Mushroom, ammunition, the side room's pickups secured; death in the side room replays it and rolls its pickups back; death in the long room after the return resets it fully, D3; a second visit; the real exit after a trip; the required floor route never touches the decoy; Continue lands beside the decoy and a death after it respawns at the long room's `RoomStart`; the red ripple and the two sounds; Restart Level), `SideRoomReturnTest` (#872: not open at 14 deaths and open at the 15th; it grows from its centre and is live only when fully grown; it leads where the room's own exit leads, the save's side-trip mark as for the exit; once open it stays and is full size at once on every later try; the count is per stay and cleared by leaving through the room's own exit or through it, by a new visit and by a new `Level` (Restart Level); a long room's deaths do not count; the save mark is untouched; the three caves: the portal at x 16-24, 16-32 and 16-24 of the room, the hero at his start clear of it, and a walk left with the real controls takes him back to the long room), `KimeriaGameSideTripTest` (the save mark written, dropped and read; Restart Level and a new run drop it), `SavedProgressTest` (the key, a stale or malformed value, an old save), `PortalFxTest` (the side-room portal is red, runs the room portal's streams and has the halo and its sparks in their own pools, all at most 75 % full at 30, 60 and 144 fps, only a side-room portal has a halo, cleared and replaced back to violet with no halo), `RoomCardsTest` (`Side of`), `TrapCatalogTest` (the row gate), `AllocationBudgetTest` (`sideRoomPortalThroughTheRealLevel`, `sideTripEffectsThroughTheRealLevel`, `sideRoomReturnPortalThroughTheRealLevel`: 0.0 B/frame over the same side room with no deaths, through the real `Level.update`, the return portal grown and the door test beside it), `tools/test_check_tiled_links.py` and `tools/test_generate_sounds.py` |
| Art and sound | no sprite: one more look of `PortalFx` (the third ramp of the portal, beside the violet and the amber of #605): the red ramp `6b0612 b30c1b f01b22 ff4f40 ff9a8a` over the portal's own two fixed pools, plus the halo's two fixed pools of 96 (soft light and sparks), so nothing allocates after the constructor. Measured peaks at 30, 60 and 144 fps (`PortalFxTest`): 184 motes of 256 and 27 lights of 48 as in every ramp, 60 halo dots of 96 and 47 sparks of 96, none over 75 %; 0.0, 0.0 and 0.0 (decoy fixture room) and 0.0, 0.0 and 0.0 (the side trip's ripple cycle) B/frame in `AllocationBudgetTest`; light only, measured by nothing in `check_contrast.py` (D76: light on the active tier's side). Consequence (D93): `decoy_enter`, `decoy_return`: two voice-synth sounds in the hero set's recipe (`tools/audio/generate_sounds.py`, [SOUND_DIRECTION.md](SOUND_DIRECTION.md)), the entry lower and darker than anything the hero says, the return a short rising "oh-ee"; the red leave ripple plays with the first, the leave through the side room's portal with the second |
| Decision | D205 (amends D71, D72, D105, D123) |

### Wolf den pit (`DenPit`)

**Approved by the author on 2026-12-18** ([#995](https://github.com/jlogicgames/edgard_in_kimeria/issues/995), [WOLF_DENS.md](WOLF_DENS.md), D306). A pit on the required floor route of a long room, 48 px wide like the ordinary ones, that the hero can **jump over or fall into**. Falling into it is not a death: when his feet pass the room's lower edge inside it he is in the den, a hell cave (D209, D260, D277) of wolves, bats, mosquito swarms and falling stones, and he drops into it from its top edge with the speed he had in the pit (a fall and not a teleport: no portal, no fade, no pause). It is a `Rooms`-layer marker, as the decoy portal, named for its den; its `DenReturn` point, on the floor beyond the pit, is where the hero stands when he leaves the den by either portal, so the pit is a way across as well as a way down.

| Field | Value |
| --- | --- |
| Family | position (the hero's feet past the room's lower edge, his centre between the pit's walls: `Level.fallsIntoDen`) |
| Visibility (D71) | VISIBLE: drawn from the room's first frame; the ordinary pits stay black and bare, so a pit without the cue is still a death |
| At rest | `den-pit.png`, 48x64 (`art/objects/den-pit.grid`): about five bare root ends out of each wall, lit on the left wall's tops and darker on the right, and a heap of bones with a skull on the floor of the pit, the bones rimmed on their top edges only (D176); the walls and their grassy lip stay as the tiles draw them |
| At-rest cue | none needed (VISIBLE): roots and bones, always, on every instance |
| Reads from | ~320 px, the pit is 48 px wide and its picture is 64 px deep; the hero sees it walking on, with a bare pit before it in `forest-teeth` |
| Trigger | the hero's feet (his body's bottom) past the room's lower edge with his centre between the pit's walls (`DenPit` rectangle: x, 48 px wide, down to the room's lower edge). Anywhere else a fall past the lower edge is a death as always (D3) |
| Telegraph (D7) | none: it never hurts. The act is the fall: his body enters the den's room from its top edge over its 48 px shaft with the same speed and the same offset from the pit's middle he had, and lands on a ledge 96 px or more below, under it |
| Warning | none (it is not lethal); the den's monsters keep their own notices and wind-ups (D5, D59, D100) |
| Lethal part | none. The danger is the den it leads to |
| Counter | free: jump the pit (the required route is unchanged: the floor either side of it is the room's own); if he falls in, the den's far portal is the learned escape (D173), and after **10 deaths in a row** in the stay a return portal opens at the left of the room (`returnAfterDeaths` on the den's `SideRoom`, [#872](https://github.com/jlogicgames/edgard_in_kimeria/issues/872)). A death in the den sets him on the landing ledge at once, never a second fall. No answer needs ammunition (D26) |
| Reset | as the decoy portal's (D205): entering snapshots the long room, a death in the den replays only the den (the silver thread puts the hero on the landing ledge, D81), leaving by either portal restores the long room with the hero standing on the floor behind the pit (`DenReturn`), his pickups secured; a death in the long room rebuilds it with the pit at rest again |
| Taught in | `forest-teeth` (`forest-3`): the room is a room of pits, and the den pit is its last, 120 px after the nearest lethal object (the YellowMob's patrol ends at x 1080, the pit starts at x 1200), with the floor behind it empty to the exit (D105's pocket, 96 px or more); there is **no teaching room** (the author, 2026-12-18) and no hint text (D33). The second den, in `forest-midges` (`forest-4`), repeats it |
| Load checks | `RoomLayout` (`den`): the pit is exactly 48 px wide and runs down to the host room's lower edge, its `DenReturn` lies on its far side with the hero's body clear of it, and the den's `RoomStart` stands on a solid ledge 64 px wide or more with an open shaft 48 px wide or more straight up from it to the room's top edge, at least 96 px deep (`RoomChecks`); `tools/check_tiled_links.py` (`check_decoys`) mirrors it and adds that no lethal object stands within 96 px of the landing; `DenDropTest` (the fixture `den-test` and its four bad maps) |
| Tests | `DenDropTest` (the layout and the shaft; the fall carries the speed and enters from the top over the shaft; the ledge and a hero who cannot jump out; a death sets him on the ledge at once; both ways out put him behind the pit; the way back after the den's own count), `TrapCatalogTest` (the row), `TrapTeachingRoomTest`, the picture's clip at the floor top of each side and a lethal touch in the same frame beating the drop (`DenDropTest`), both real dens' ceilings (`DenDropTest`), the den's own route and escape test (`ForestTeethDenTest`, `ForestMidgesDenTest`); no `FirstMeetingPocketTest` case, the 96 px of calm is measured on the map by the card |
| Art and sound | `den-pit.png` as above, active tier (D76); a hand-drawn grid exported by `tools/export_object_sprites.py`, no script paints it (D21). Consequence (D93): intentionally none (D306: the fall is the hero's own motion, seen at once from the room's top edge with nothing to sound; the den's own monsters sound as they are built) |
| Decision | D306 (amends D205, D209, D199) |

### Snare (`Snare`)

Built by [#956](https://github.com/jlogicgames/edgard_in_kimeria/issues/956) from the card the author approved on 2026-12-11 (D221), numbers settled in
[D251](DECISIONS.md#d251-the-snare-as-built-2026-12-11-details-d221). A hunter's trap of a bent sapling and a cord: no plant is the danger (D42, D71), and it is the one trap that **never kills by itself**
(an exception to D42, D251). World Y grows downward: the loop's bottom is the floor.

| Field | Value |
| --- | --- |
| Family | touch |
| Visibility (D71) | VISIBLE |
| At rest | frame `rest` of `trap-snare` (40x48, bottom on the floor line): a young tree bent over in a bow (bark browns, a few leaf tufts on the bough), a taut pale cord hanging from its tip and a pale **loop of cord lying on the floor**, 24 px wide, 6 px high. Its tip is 34 px over the floor. `bend` says which side the tree stands on; a right bend is the mirror |
| Reads from | ~320 px at game scale: the bow and the pale loop on the floor are legible as a picture (active tier, D76: outline 0.398 at rest over the flat `2c3f66`) |
| Trigger | the hero's body box (14x28) overlaps the loop's box (24x6 px, the floor line up) while he stands **on the ground** and is alive (`Player.canBeSnared`). A jump over it (6 px high) is safe. A thrown stone or torch that reaches the loop springs it empty (`Carryable`); the fireball and every monster do nothing to it |
| Telegraph (D7) | none after the touch: **the bent tree is the warning** (D71), and the catch harms nobody. The act itself is seen and heard: the tree whips up (frame `whip` for 0.1 s, then `up`) with `snare_whip`, the hero is lifted in 0.2 s (a smoothstep, no jump) |
| Warning | none: the catch is not lethal. The cord's end is announced instead: it **frays** (fibres drawn on the cord) and `snare_fray` sounds in its last 0.5 s |
| What it does | the hero hangs under the loop's centre, **feet 64 px over the floor** (his body box is floor-92..floor-64, upright, 14x28: y 212 to 240 over a floor at y 304), 3 s at most. Hanging is **harmless in itself**: it never hurts him. Everything else can kill him there (a swarm, a bat, an owl that sees movement, a monster's reach). While he hangs he cannot walk, jump, climb, throw, shoot, pick up, put down or use a lever; he can **turn** and **swing the sword** (the normal attack press, on keyboard, gamepad and touch; a button already down at the catch does not count, the usual fresh-press rule). A carried object stays in his hand |
| Lethal part | none |
| Counter | free (D26): jump the loop; spring it from afar with a thrown stone (free, D39); once caught, **cut the cord**: a swing cuts it the moment the blade goes live (0.2 s after the press, the normal wind-up, D169), `snare_cut` sounds and he falls 64 px with normal gravity and control; or do nothing and be let down when the cord frays at 3.0 s. No assist changes the 3 s (D84): nobody is stuck. The fireball and a stomp do nothing |
| Owl interplay | hanging still is not movement of his own (D250); the lift, a swing and the fall after the cut are (`Player.isMovingOfOwn`). Hang still while its eyes are open, cut after they close |
| Reset | death, leaving the room, a retry, Restart Level, victory and the pause menu all release or rebuild it: a retry and a re-entry set it again; a sprung snare stays up (harmless, a cut cord hanging from its tip) until the room is rebuilt |
| Taught in | `forest-noose` (`forest-4`, built under [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958)). The first meeting is a loop on safe floor with nothing lethal within 96 px of the hanging hero, a miss costs 3 s, no hint text; the room card says so (D72, D105; `FirstMeetingPocketTest.forest4NooseTheSnare`) |
| Load checks | `Snare.fromMap` (the property `bend`, `left` or `right`, and no other; 24x6) and `Snare.problem` (a block or a one-way platform under all 24 px of the loop and under the tree's root, 7 to 2 px out on the bend side, merged within 0.5 px; no solid block in the 96 px over the loop; the tree's picture, 8 px outside the loop on the bend side, inside the room), `RoomChecks.snare` at load (the loop never over the entrance, the exit, a side room's return portal or a checkpoint); mirrored in `tools/check_tiled_links.py` (`snare_problems`, `SnareLinksTest`) |
| Tests | `SnareTest` (never kills by itself; the catch at the right height, 3 s, then let down; a swing cuts at the live frame; attack on keyboard, gamepad and touch; a jump clears it; a stone springs it empty; killed while hanging; the owl; the held-press rule; a retry; the load rules), `AllocationBudgetTest.snareThroughTheRealLevel`, `TrapCatalogTest`, `TrapTeachingRoomTest`, `ForestNooseTest.nooseIsPassedFromEveryStart`, `SnareLinksTest` |
| Art and sound | `trap-snare` 40x48 (`rest`; `snare.grid`), `trap-snare-tree` 24x120 x 2 (`whip`, tip 72 px up; `up`, tip 114 px up; `snare-tree.grid`), `trap-snare-ring` 12x6 (the ring round the hero's chest), `trap-snare-stub` 12x22 x 2 (`loop`, the empty loop after a stone; `cut`, the cut end), `trap-snare-cord` 6x1 x 2 (`cord`, `fray`: stretched from the tip to the ring); moon rim on `rest` and the tree (`RIM_SHEETS`). Contrast (active tier, D76) over the flat `2c3f66`: rest 0.398, whip 0.331, up 0.318, ring 0.429, loop 0.396, cut 0.441. The hanging picture (hero, ring and carried thing) sways 2 px to each side, one full swing in 1.4 s, the cord leaning after him; his box stays ([D251](DECISIONS.md#d251-the-snare-as-built-2026-12-11-details-d221)). The hero's hanging pose is row 14 of `hero-right.png` (`hang`, two frames, the pack's fall frames, legs dangling; `tools/hero_knight_clips.py`). Consequence (D93): `snare_whip`, `snare_cut`, `snare_fray` (the tree springs, hit or empty; the cord parts at the cut and at the fray; the warning of the end) |
| Decision | D251 (details D221) |

### Bramble chase (`BrambleChase`)

Built by [#957](https://github.com/jlogicgames/edgard_in_kimeria/issues/957) from the card the author approved on 2026-12-11 (D221), numbers settled in
[D252](DECISIONS.md#d252-the-bramble-chase-as-built-2026-12-11-details-d221). The [creeping bramble](#creeping-bramble-bramble) is one arm on a clock, answered by waiting; here waiting is what kills.

| Field | Value |
| --- | --- |
| Family | position |
| Visibility (D71) | VISIBLE |
| At rest | the left end of the room is a wall of thorn canes from its ceiling to its floor, at least 48 px wide, always heaving. Every 44 px of its height a short cane shoots out (24 to 48 px), holds and draws back once in 1.7 s, each on its own share of the cycle. On the floor in front of it lies a strip of **torn earth**, 48 px long and ending in a ridge of clods: no cane reaches past it |
| Reads from | the whole screen: 368 px of pale hooked thorns and crimson tips on dark canes (active tier, D76: outline 0.296 to 0.315 over the flat `2c3f66`, in the warning too) |
| Trigger | the middle of the hero's body reaches the map property `start` (an x of the room, at least 96 px past the wall's front), on the floor or in the air, alive. Until then he may stand past the torn earth and watch as long as he likes |
| Telegraph (D7) | the wall draws in 8 px, its canes stop, its tips and thorns turn pale, and `chase_rustle` sounds (`chase_rustle_long` with the assist) |
| Warning | `DEFAULT_WARNING_SECONDS` 0.4 / 0.8 s, sampled once at the trigger |
| What it does | it comes to the room's right end at a steady **104 px/s** (the hero runs 129), drawn over blocks, pits, platforms, monsters and traps, which it passes without effect. Its way is heard: `chase_creep`, oftener and louder the nearer it is (every 0.8 s at 30 % volume from beyond 320 px, 0.35 s at full volume within 100 px), so it warns while it is off the screen |
| Lethal part | everything left of a line 8 px behind its front, at any height, at rest too; a resting cane to 8 px behind its tip (D10: never ahead of the picture) |
| Counter | free (D26): keep ahead. A hero at an even run is never caught. Sword, stomp, fireball and thrown things do nothing to it and pass through. **The stop budget** of a 1700 px room (front at 56, `start` 220, exit at 1640): **4.6 s** of standing still in all by the end of the room, but only **2.05 s** right after the line; jumps and climbs that slow him come out of it. With the assist 0.4 s more |
| Reset | **every** room rebuild puts it behind its line: a retry, an entry, a revisit, the way back for a collection, Continue and Restart Level (the exception to D7's kept state, D221). In the hero's death beat it stands |
| Taught in | `forest-flight` (`forest-4`, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958)). It is the last room before the healer and the boss, and the wall's only room; the first meeting is the start line itself, short of which nothing happens (`FirstMeetingPocketTest.forest4FlightTheBrambleChase`) |
| What must not stand in it | anything on a clock (`BrambleChase.CLOCKED_TYPES`: the hive, the fissure, the lance root, the bramble, the puffball, the vine, the swarm, the bat, the owl, the crystal, every `Escalator` and `BossLift`): the hero chooses when the chase starts, so on some starts the clock would leave no way through (D26). Traps that answer the hero's place are its partners: the stone that strikes ahead, the rolling trunk, a hedgehog in a tunnel |
| Load checks | `BrambleChase.startOf` (the property `start`, and no other) and `problem` (the room's whole left end, at least 48 px wide; `start` 96 px or more past the front and before the exit, which must exist; the entrance past the 48 px of torn earth and before `start`; flat floor under the torn earth; the only one in its room; nothing on a clock; no side room), `RoomChecks.chase` at load; mirrored in `tools/check_tiled_links.py` (`chase_problems`) |
| Tests | `BrambleChaseTest` (30 s short of the line; the canes' reach; both warnings; the speed; nothing stops it; kills in the air; an even run; the stop budget; the resets; the load rules), `AllocationBudgetTest.brambleChase`, `TrapCatalogTest`, `TrapTeachingRoomTest`, `ForestFlightTest.flightIsPassedFromEveryStart`, `BrambleChaseLinksTest` |
| Art and sound | `trap-chase-cane` 48x24 x 10, `trap-chase-inner` 48x24 x 5, `trap-chase-earth` 48x10 ([ART_DIRECTION.md](ART_DIRECTION.md), "Bramble chase"); `chase_rustle`, `chase_rustle_long` ([SOUND_DIRECTION.md](SOUND_DIRECTION.md)). Consequence (D93): `chase_creep`, all the way it comes, whether it takes him or not, with earth and leaves thrown from its front; where it catches the hero it stands still, with `chase_lash` |
| Decision | D252 (details D221) |

### Watching crystal (`Crystal`)

Takes the owl's place in a cave (D311; approved by the author and built, 2026-12-22,
[#1165](https://github.com/jlogicgames/edgard_in_kimeria/issues/1165)). It asks the owl's question, **can you stand still when you are told
to?**, with the owl's numbers, so the cave keeps its rhythm, its learned way and its aim. Its clock, sight and place checks are
`entity/Watch.java`, shared with the owl. The shot spends the light: after it the crystal is dark, and its clock starts again when the
splinter is gone.

| Field | Value |
| --- | --- |
| Family | rhythm |
| Visibility (D71) | VISIBLE |
| At rest | a cluster of three long pointed shards, 32×32, growing from the ledge of rock where the owl stood, dark crimson with one ember point in its heart that never goes out. No other thing in a cave is a tall faceted shape |
| Reads from | ~320 px; the lit cluster is the brightest thing in the cave |
| Trigger | the owl's: a clock that starts with the room, dark 2.4 s, lighting up, lit 1.2 s, `phase` for the second one. While lit: a hero within 256 px, in a clear line from the heart, moving of his own |
| Telegraph (D7) | the light climbs the shards from the root to the tips, with a rising glassy tone; when it goes dark it drains back to the heart. The first time he comes within 256 px one glint runs to the side he is on, with one thin chime; the glint stays on that side only while the crystal sees him, as the owl keeps its head turned |
| Warning | `TrapWarnings.DEFAULT_WARNING_SECONDS`: 0.4 s / 0.8 s |
| Lethal part | one splinter, about 8×3, ember with a short trail. It leaves the longest shard, follows him and arrives in 0.35 s. Solid rock shatters it; a one-way ledge does not. Touching the crystal is harmless |
| Counter | **freeze** before it is lit; stand behind solid rock; pass while it is dark. A sword already swinging breaks the splinter. No answer needs ammunition (D26). Paid: a fireball breaks the crystal for the rest of the attempt (in `forest-scar-den` no ordinary shot is high enough to reach one, by the geometry: shards at y 67-96, a ball thrown from a jump off the coin ledge at about y 144) |
| Reset | the room rebuild: whole again, its clock from the start |
| Taught in | `forest-scar-den`, where the owls were met: the first crystal is seen lit and dark from the entrance, out of its 256 px |
| Load checks | `Crystal.problem` (`RoomChecks.crystal`), mirrored by `crystal_problems` in `check_tiled_links.py`: in a cave only, on a ledge of rock, `phase` read strictly, inside the room, and the watcher's checks of height and unseen spawn places (`Watch.placeProblem`), shared with `Owl` (D292) |
| Tests | `CrystalTest`, `Forest4ScarDenTest`, `CaveFlyersTest`, `TrapCuesTest`, `AllocationBudgetTest.crystalThroughTheRealLevel` |
| Art and sound | `art/objects/forest-traps/crystal.grid` (dark, kindle, rise, lit, shot, broken) and `crystal-splinter.grid` (splinter, glint), sheets `trap-crystal` and `trap-crystal-splinter`; active tier (D76), outline 0.291 at worst in `forest-scar-den`. Sounds of its own: `crystal_hum` / `crystal_hum_long`, `crystal_chime`, `crystal_burst`; Consequence (D93): `crystal_shot`, heard hit or miss; on a hit or on rock the splinter bursts into ember chips |
| Decision | D311 |

### Dripping stalactite (`DripStalactite`)

It takes the magpie's place in a cave (D311): the same question ("can you stop?"), with the running drop the author chose
(D313, [#1166](https://github.com/jlogicgames/edgard_in_kimeria/issues/1166)). Built and tested; the cave with it was seen and accepted by the author on a macOS desktop build, 2026-12-22 ([PLAYTEST_11.md](PLAYTEST_11.md)). The author listened to its sounds and likes them (2026-12-23). Web and phone are not checked ([#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368)).

| Field | Value |
| --- | --- |
| Family | position |
| Visibility (D71) | VISIBLE |
| At rest | a wet 16×24 stalactite under the ceiling with a caustic bead at its tip, and a wet groove that runs from its root both ways along the ceiling. Told apart from the cave's still horns (back plane, D209) by the bead, in the danger family's colours, and the lit groove |
| Reads from | ~320 px: the bead and the groove |
| Trigger | the hero's centre within 224 px along x of the growth, nothing solid between the tip and him, moving faster than 40 px/s. A standing hero is never dripped on. No notice: the swelling is the warning |
| Aim | the magpie's, shared (`AimedThrow`, D292): his centre plus his speed × 1.0 s (base warning + 0.6 s), 3 px short, on the first surface under that column; fixed at the commit. The groove runs 352 px either way, or to 16 px from the wall |
| Telegraph (D7) | the bead swells at the tip while the falling stone's shadow (D323) grows on the floor at the spot; then the drop climbs into the groove (0.08 s), runs to over the shadow (until 0.35 s) and falls (until 0.6 s) |
| Warning | `TrapWarnings.DEFAULT_WARNING_SECONDS`: 0.4 s / 0.8 s. With the longer warnings it lands behind a runner (D220) |
| Lethal part | the drop's 8 px core while it flies, then the splash at the spot for 0.12 s, 18×14 px |
| Counter | stop for about 0.3 s, or turn back. A drop can also be broken by the sword, a thrown stone, a fireball or a torch. The stalactite itself cannot be broken. Nothing needs ammunition (D26) |
| Reload | a new drop gathers for 2.0 s from the moment the last left the tip, not scaled by the assist |
| Reset | room rebuild: a full bead, no drop, no shadow, no stain |
| Taught in | `forest-noose-den`, where its two stalactites take the two magpies' place, at x 420 and 944 (the magpies sat at 512 and 1220; moved to keep the den's share and its learned way, D313) |
| Load checks | `DripStalactite.problem` (a 16×24 object, a flat solid ceiling over the whole groove, nothing solid in the growth or the groove, no spawn or checkpoint within 256 px) and no falling stone's lip within 24 px (`RoomChecks.dripStalactite`); mirrored in `tools/check_tiled_links.py` (`drip_problems`) |
| Tests | `DripStalactiteTest` (an even runner is hit at 30, 60 and 144 fps, jumping or not; a 0.3 s stop is missed; the assist; a broken drop; the load rules), `Forest4NooseDenTest`, `AllocationBudgetTest.drippingStalactite` |
| Art and sound | `trap-dripstone` 16×24 (`full`, `swell`, `ripe`, `empty`), `trap-drip` 10×10, `trap-drip-groove` 16×4, `trap-drip-stain` 24×4 (fades in 1 s, harmless, cut to the floor it lies on and gone when that floor goes), grids under `art/objects/forest-traps/`; `drip_swell`, `drip_swell_long`, `drip_run`. Consequence (D93): `drip_splash` |
| Decision | D311, D313 |

## Proposed traps (D71, not built)

Chosen by the author on 2026-11-16, each with its own issue and an approved card before code. All four are built and
their cards are above: the trip-line deadfall ([#363](https://github.com/jlogicgames/edgard_in_kimeria/issues/363)), the
creeping bramble ([#364](https://github.com/jlogicgames/edgard_in_kimeria/issues/364)), the hanging hive
([#365](https://github.com/jlogicgames/edgard_in_kimeria/issues/365)) and the ember fissure
([#366](https://github.com/jlogicgames/edgard_in_kimeria/issues/366), chosen on 2026-11-17).

**Rejected (author, 2026-11-16):** a **snap burr**, a huge open seed husk that snaps shut, because D42 rejected a
carnivorous plant and this is too close to one.

## Designed traps of the longer Forest (D221)

The ideas were accepted by the author on 2026-12-10 and **these cards approved on 2026-12-11**. The stone that strikes ahead (D229), the rolling trunk (#951, below), the snare (D251) and the bramble chase (D252) are built; nothing else here is in the game, so no other row stands in the catalogue.
Every number is a starting value, tuned when the trap is built. The hero: body 14×28, run 129 px/s, a jump lifts the feet 77 px and lasts 0.9 s, one hit kills.
A room is 368 px high, its floor usually at y 304, so 64 px of ground lie under it.

### The stone that strikes ahead

A change to the [falling stone](#falling-stone-fallingstone), not a new trap (D220). Today's stone lands behind a runner, so it only catches someone who stops.
This one falls where the runner will be. Built in [#945](https://github.com/jlogicgames/edgard_in_kimeria/issues/945) (D229): the property `ahead` on a `FallingStone`; it stands in `forest-roost`, `forest-canopy`, `forest-gate`, `forest-glade`, `forest-copse` and, four times, in the two dens.

| Field | Value |
| --- | --- |
| What the player sees first | a long, pointed stone hanging tilted toward the side the hero comes from, in roots instead of a lip, and a bed of pale shards on the floor where it lands. Both are always drawn, from about 300 px away. The plain stone keeps its round crown and its lip and has no shards |
| What kills | as the falling stone: the stone while it falls and at the landing |
| Trigger | its zone starts 116 px before the column for a drop of 192 px, 126 for 240, 136 for 288: 129 px/s × (0.4 s of warning + the fall − 0.04 s) − 15 px. On the main route the zone is **tall** (world y 128 to 304), so a hero in the middle of a jump sets it off too; 32 px, as in the dens, misses a jumper |
| Every answer | **stop for about 0.3 s**, or wait short of the shards, or step back. Sword, stomp, fireball and thrown stone do nothing. Jumping does not help: the hero flies on at the same speed |
| Why a blind runner fails | at an even run he is under the column when it lands |
| With the longer-warnings assist | the warning is 0.4 s longer, so it lands behind a runner (D220) |
| A good opposite | anything that punishes the stop: a low swarm drifting up from behind, a log that crumbles under the feet, a committed beetle |
| Is it a reskin? | no: the answer is the reverse of the plain stone's ("keep walking"), which is why the look must differ. Under D72 it is a **develop** of `falling-stone` |
| Load check | `ahead` says the stone strikes ahead (`FallingTrapLayout`, `check_tiled_links.py`); a zone starting 96 px or more before the column without it, or it without such a zone, fails the load, so the look cannot lie |

### Rolling trunk (`RollingTrunk`)

| Field | Value |
| --- | --- |
| Family | position |
| Visibility (D71) | VISIBLE |
| What the player sees first | a thick cut trunk seen end on (its rings, 48 px across) resting on top of a bump, held by one stake; nothing in the scenery is a lone round log on a rise. The floor below it has a hollow with worn edges: the trunk draws two small worn lips over the hollow's top corners itself (`trap-rolling-trunk-lip`, 8×4, found at load, no Decor object to place) |
| Trigger | the hero passes a line **96 px past the hollow**; the trunk stands 224 px further on. As built: the line is at least 64 px past the hollow and the trunk 160 to 288 px from the line, so the trunk is in view when the line is crossed (D71); no hollow lies between the line and the trunk |
| Telegraph, warning (D7) | the trunk rocks against its stake and the stake creaks, `DEFAULT_WARNING_SECONDS` 0.4 / 0.8 s; then the stake snaps |
| What kills | the rolling trunk: a circle of 44 px, 160 px/s along the floor toward the hero, hopping down steps of 16 px. It breaks against the first wall or pit. It passes through monsters, as the snail's gob does. One roll per attempt |
| Every answer | **hide in the hollow** (exactly 32 px wide and 48 px deep: the trunk rolls over it); or jump it, but late and exactly (the feet are above 48 px for 0.52 s, and passing takes 0.21 s). Waiting does not help and running back only delays it: nothing behind the hollow stands out of the roll that a hero can get onto (D244). Sword, stomp, fireball and thrown stone do nothing, so nothing here needs ammunition (D26) |
| What may stand in the hollow | a hazard of its own that fits 16 px: the lance root (16×12) or the puffball (16×16), each on the hollow's floor; both load (`RollingTrunkTest`). **A thorn root cannot**: it needs 64 px of floor each side |
| Why a blind runner fails | he crosses the hollow with the trunk still up, then meets it on open floor 0.6 s after it starts. The hollow lies **before** the trigger on purpose: a runner who falls into a hollow by accident would otherwise be saved by it |
| A good opposite | a thorn root or a lance root in the hollow (the hiding place has its own clock); a low bat or swarm over the floor, which closes the jump |
| Is it a reskin? | no. The deadfall's log swings once across one spot and is answered by stopping; the snail's gob is a 4 px line and is hopped; the bat and the swarm fly a fixed line and never come for the hero. The trunk takes the whole floor, comes at him and is answered by **going back to a place** |
| Fits the rules? | one hit: yes. Room height: yes, a 48 px hollow ends 16 px above the room's bottom. Passages (D167): yes, the hollow is 48 px deep. **The engine has no slopes**, so a bump is made of 16 px steps and the trunk hops down them |
| Reset | the room rebuild puts it back on its bump |
| First met | `forest-tumble` (`forest-3`): the pocket is the hollow itself; stepping out sends the trunk, and from the hollow it rolls past overhead |
| Load checks | solid floor along the roll except hollows of at most 32 px; a hollow behind the trigger line; the roll never reaches the entrance, the exit, a side room's return portal or a checkpoint. Not a load check but a test: the bank or hill behind a hollow is 80 px or more high with a sheer side, so that nobody jumps back onto it (D244, `theTrunksLeaveNoPlaceBehindTheirHollows` of `ForestTumbleTest`, `ForestRutsTest`, `ForestChimesTest` and `ForestBrowTest`) |
| Sound (D93) | the stake's creak (warning), a rumble while it rolls, a crack when it breaks, hit or miss |
| Built (#951) | `RollingTrunk` (Tiled type, the 48×48 resting trunk's box on a bump's top; required property `trigger`, the x of the line on the room's map; it rolls toward the line's side, either direction). The values as built: roll 160 px/s, lethal circle 44 px across with its centre 24 px over the floor, hollow exactly 32 px wide and exactly 48 px deep for the shelter (the head stands 22 px under the circle; a dip of 16 to 31 px or 16 to 47 deep is rolled over but shelters nobody), line at least 64 px past the hollow (the card said 96; 64 is the least the load check allows) and the trunk 160 to 288 px past the line (card 224). The hero's body centre crossing the line from the hollow's side fires it, once per attempt. Rest, rocking, the broken trunk and the stake are not solid and not standable and harm nobody; only the rolling circle kills. It breaks on the first wall: **a wall is any solid that meets the front half of the circle's box above the floor it rolls on, which a rise of 16 px or more does** (the code breaks on exactly that, also at the far lip of a hollow, where it stops at the step's face before the hollow is crossed and so shelters nobody), or 24 px past the lip of a pit wider than 32 px, where it tips off and breaks in the air. Weapons, monsters, one-way platforms, bodies and pickups do not touch it |
| Measured | with the hero out of the hollow: waiting on the floor and running on are both hit; the jump over it clears in a window of 20 frames (0.33 s, frames 110 to 129 after the stake snaps), too early or too late is hit; a runner who turns back at the line is in the hollow in under 1.5 s with both warnings, long before the circle arrives; standing in the hollow is safe at 30, 60 and 144 fps with both warnings (`RollingTrunkTest`). `AllocationBudgetTest.rollingTrunksReleasedInTurn` 1.3 and 1.6 B/frame in 2 isolated runs (ceiling 8) |
| Load check | `RollingTrunk.problem` (called by `RoomChecks.rollingTrunk` for every room at load), mirrored in `check_tiled_links.py`: the 48×48 box, no property but `trigger`, a finite numeric `trigger` 160 to 288 px from the centre and inside the room, solid floor under the trunk, a hollow (exactly 32 wide, 48 deep, none deeper; a bottomless gap is refused as "no floor") at least 64 px behind the line that the roll passes (a stop on a step at its far lip does not pass it), no hollow between the line and the trunk, floor along the roll with steps down of 16 px only, a wall or a pit that ends the roll inside the room, no moving solid on the way, no entrance, exit, return portal or checkpoint swept. **Two trunks that roll the same way and share one hollow are refused**: the second one's roll meets the first one's bump as a wall, or its hollow lies between its line and its trunk; give each its own hollow (`rolling-trunk-two`). The flower, decoy and parallax gates keep clear of the whole roll, as of a bat's range |
| Art and sound | sheets `trap-rolling-trunk` (48×48, four turn frames, the light kept up and to the right), `trap-rolling-trunk-stake` (8×24: `whole`, `strain`, `snapped`) and `trap-rolling-trunk-lip` (8×4: `left`, `right`, drawn 1 px under the floor line over each top corner of every hollow of the roll, two columns over the hollow, in the floor tiles' own colours), grids under `art/objects/forest-traps/`. Active tier: the contrast gate measures all four trunk frames and all three stake frames where the game draws them (`check_contrast.py`, `trunk_parts`; placed in `forest-tumble` and `forest-ruts`; the figures are the gate's report). Sounds: `deadfall_creak` (warning), `platform_crack` (the stake snaps), `trunk_rumble` every 0.35 s while it rolls in view, `trunk_break` at the break with a light 2 px, 0.2 s screen shake and bark chips. Consequence (D93): `trunk_break` |

### The rotten bough of the Swamp

The Swamp's threat from above, chosen and approved by the author on 2026-12-31 (D348), built under [#1267](https://github.com/jlogicgames/edgard_in_kimeria/issues/1267). It is the [falling stone](#falling-stone-fallingstone) in a new look (`skin` `bough`), not a new trap:
a reskin introduces nothing (D72).

| Field | Value |
| --- | --- |
| What the player sees first | a dead grey-brown bough, bare but for one torn clump of moss, on a tree in the play's own plane; at its root the wood is split and pale, and every 1.5 s crumbs of bark fall from the split. Always drawn (D71) |
| Apart from the harmless boughs | those hang from the top edge of the picture, are green, hung with moss and slide past faster than the ground. This one grows from a trunk that stands on the ground (D122), in the middle of the picture, grey, with a pale split |
| Trigger | the hero's body enters the zone of its column, as the stone's; a **leading** bough (`ahead`) is set off 100 px or more before it and lands where a runner will be; chips of bark lie where it lands, as the shards do under the stone |
| Telegraph (D7) | it cracks, sags and sheds its moss (specks), with the sound `platform_crack` at the crack, and its shadow grows on the ground: 0.4 s / 0.8 s with the assist (`TrapWarnings.DEFAULT_WARNING_SECONDS`) |
| What kills | the bough while it falls, a hero in the air too, and at the landing; one hit |
| Every answer | the plain one: walk on, do not stop under it. The leading one: stop for about 0.3 s, or step back. No ammunition (D26). Sword, stomp, fireball and stone do nothing |
| After | it breaks on the ground: chips and dust, the landing of the Forest's falling branch (`branch_impact`) and its light shake. The split stays on the trunk; the pieces lie there harmless until the room is rebuilt |
| Where it may hang | its lower edge 112 px or more over the floor (`FallingTrapLayout.BOUGH_CLEARANCE`; y 150 in rooms 1 to 3, y 118 and 54 in `swamp-fern`), so a full jump from the ground does not reach it (the exception: a lodge's `roof-bough`, below); only over ground, never over open water; it acts from where it is drawn (D194) |
| Many and dense | one trunk carries a bough on each side, less than 96 px apart: one beat (D105) that asks two opposite answers, do not stop under the first and do not run under the second |
| In a lodge | the skin `roof-bough` (D355): 32 px high, it grows straight down out of the woven roof, with no trunk; the split opens at its root, and a pale stub stays in the roof. Over flooded ground it goes through the water. It may hang lower than 112 px if its zone covers the whole column up to its tip, so that a jump sets it off before he meets it (the third bough of `swamp-fern-lodge`, x 672, is 96 px over its floor); `FallingTrapLayout` and `check_tiled_links.py` refuse a low one without such a zone (`RisingWaterTest`, `tools/test_check_tiled_links.py`). Sheets `trap-roof-bough-joint` and `trap-roof-bough`; `SwampFernLodgeTest.everyBoughGrowsOutOfTheRoof` |
| Load checks | `FallingTrapLayout`: the property `trunk` (`left` or `right`) names the side its tree stands on; a `bough` starts at a trunk's side instead of under a block; its mirror in `check_tiled_links.py`, with `check_branch_roots` |
| Art | sheets `trap-bough-joint` (`rest`, `stub`, `crack`, `sag`), `trap-bough` (`fall`, `broken`) and `trap-bough-chips`, on the dead tree `decor-bog-snag`; grids under `art/objects/forest-traps/` and `art/objects/decor/` |
| Tests | `FallingTrapsTest.theRottenBoughCracksSagsAndFallsOffItsTree`, `TrapCuesTest`, `RoomChecksTest`, `AllocationBudgetTest.rottenBoughThroughItsFall`; placed in `swamp-shore`, `swamp-mire`, `swamp-posts` and `swamp-fern` |

### Rising water of a beaver's lodge (`RisingWater`)

The black water of a lodge climbs from mark to mark once the hero has left the first bank. It hurts nobody; what it takes from under him does. Approved by the author on 2027-01-01 ([D355](DECISIONS.md#d355-the-swamps-ordinary-side-room-is-a-beavers-lodge-1267-2027-01-01-amends-d209-d122-d296-d348-details-d205-d312-d352), [#1267](https://github.com/jlogicgames/edgard_in_kimeria/issues/1267));
they played its water in a trial room the same day and accepted it. They have played the finished room; its sounds are not judged by them yet.

| Field | Value |
| --- | --- |
| Family | position |
| Visibility (D71) | VISIBLE |
| At rest | black water under the first bank, y 336; a plug of sticks in the back wall, dripping; three pale tide marks of dried mud and duckweed right across the back wall, at y 256, 192 and 128: how high it will come |
| Reads from | the entrance: water, plug and marks are in the first view, and the room is one screen high, so the water never leaves the picture |
| Trigger | the centre of the hero's body passes the end of the first bank (x 144). Until then the water waits for as long as he likes |
| Telegraph (D7) | the plug bursts and a jet falls into the water, with a sound; bubbles run along the surface. Before every later rise the bubbles come again and the next mark grows wet. Plug, marks, jet and bubbles are drawn by `RisingWater` in the active tier (D76), not by the wall's sheet |
| Warning | 0.8 s / 1.6 s with the assist after the plug bursts; a stop of 2 s / 4 s with the assist at each mark, its last 0.8 s with bubbles. `TrapWarnings.FLOOD_WARNING_SECONDS`, `FLOOD_REST_SECONDS` |
| Movement | 16 px/s, one tile a second, always the same; not scaled by the assist (unlike the hummock's sinking): the assist lengthens the warning and the stops. 336 to 256 in 5 s, then two rises of 64 px in 4 s each. At y 128 it stays |
| Lethal part | the rule of black water as it is: it holds nobody. A bank holds while its top is out of the water; once the surface reaches the top, he sinks into it and the black water drowns him at its surface ([D359](DECISIONS.md#d359-the-swamps-black-water-drowns-the-hero-at-its-surface-1267-2027-01-01-amends-d3-d81-and-d338-for-the-swamp); [SWAMP_1.md](SWAMP_1.md), "Drowning card"). The hummock has taught it |
| Counter | go up. The last mark is 16 px under the nest. Sword, fireball and stone do nothing. No ammunition (D26) |
| Rotten boughs | fall as ever while there is ground under them; over flooded ground one goes through the surface with a splash and is gone |
| Planks and banks | hold nobody once their tops are under |
| Mosquitoes | the lower end of their line stays 48 px over the water (the box's lower edge), the upper end stops 12 px under the roof. They are never drowned |
| Leeches | none in this lodge: a leech is first met in room 10 and lives on a hummock, whose water does not move ([SWAMP_LODGE.md](SWAMP_LODGE.md)) |
| Reset | a death builds the room anew: water at 336, plug whole. Every entry builds it anew too, as every side room. No healer stands in a side room, so a healer revisit never meets the water and there is nothing to restore (no `Restorable`). A pause stops it |
| Taught in | `swamp-fern-lodge`, from its first bank |
| Load checks | `RisingWaterLayout.problem` (mirror in `check_tiled_links.py`): the marks rise, on the 16 px grid; the first bank is dry at the start; the nest, the way out and the page stand 16 px or more over the last mark; no start and no return portal under the first level; no hint under it (`RoomChecks`); one in a room |
| Art and sound | water: the sheet of `BlackWater`. Sheets `trap-lodge-plug` (whole, burst), `trap-lodge-jet` and `trap-lodge-tide` (dry, wet), grids in `art/objects/forest-traps/`; a dry mark is drawn at half its brightness and a bubble is a dome of 11 by 6 or 7 by 4 px (the author, 2027-01-01). Consequence (D93): `flood_burst` as the plug goes, `flood_gurgle` before every later rise ([SOUND_DIRECTION.md](SOUND_DIRECTION.md)) |
| Tests | `RisingWaterTest`, `SwampFernLodgeTest`, `FirstMeetingPocketTest.swampFernLodgeTheRisingWater`, `TrapCuesTest`, `RoomChecksTest`, `AllocationBudgetTest.risingWaterThroughTheRealLevel` |
| Decision | D355 |

### The old footbridge of the Swamp

Chosen by the author on 2026-12-31 (D338); this card (D350) was approved by them the same day, [#1267](https://github.com/jlogicgames/edgard_in_kimeria/issues/1267). It is the falling platform in a new look (`skin` `plank`), not a new trap.

| Field | Value |
| --- | --- |
| At rest | one brown, rotten plank, 32 px: split through the middle, both ends broken off in teeth, rot holes, moss hanging over the split, an uneven underside (redrawn 2027-01-01: the first, grey and even, read to the author as a stone bench). Behind it stands one thick, rotten stake, darker than the plank: its broken head shows over the deck and its lashed crosspiece carried the plank, so a bare stake is still the rest of a bridge. The planks of one bridge lie level, and a plank is missing between them |
| Apart from what holds | the Swamp has no sound bridge, and none may be built: wood on posts always gives way. What holds is earth with grass; the log that the flower wakes is whole, round and dark brown, with a pale moonlit top the planks do not have, lies in the water without posts and is lit aqua |
| Warning | 0.5 s / 1.0 s with the assist (`FALLING_PLATFORM_SECONDS`): it shakes, the crack opens, then it snaps |
| What kills | nothing of its own; the black water under it |
| Answer | run on without a stop; look at what waits behind it before the first plank |
| After | the plank drops into the water and stays gone until the room is rebuilt, so every gap must be crossed by a plain jump without it (D26) |
| First met in | `swamp-fern`, from its first bank |
| Art and sound | sheet `trap-bog-plank` 32×16 × 3 (intact, crumble1, crumble2; grid `art/objects/forest-traps/bog-plank.grid`), active tier (D76), outline 0.294 at its worst, with the fog behind it (D353), without the moon rim: its splintered lip is light wood; the post is `Decor:bridge-post`. When it gives way it throws the rotten log's brown splinters and sounds `platform_crack` (D93) |
| Tests | `SwampFernTest`, `FirstMeetingPocketTest.swampFernTheFootbridge` |

## Maintenance

When a cue issue lands, change the catalogue row's cue from `pending #NNN` to the cue, update the card, and keep the
visibility word (a DISGUISED trap with a cue stays DISGUISED). A new trap adds its card and its catalogue row in the
same change as its line in `Spawner.TYPES`; `TrapCatalogTest` fails otherwise.
