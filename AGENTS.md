# Edgard in Kimeria: rules for every coding agent

Single source of truth for Claude Code, Codex, Qwen and any other agent working in this repo
(`CLAUDE.md` only imports this file). Short; details live in `docs/`. It lists the mistakes that
have already cost a review round.

## Language: everything is written in English

All project documentation is English only: `README.md`, `AGENTS.md`, everything under `docs/`,
code comments, commit messages, and GitHub issues and pull requests (titles, descriptions,
comments). Do not write or leave Russian (or any other language) there, whatever language the
conversation with the user is in. Player-facing game strings are the exception: they live in
the localization bundles and follow the supported languages. When you find a non-English issue
or document, translate it.

## The agents run themselves (D298)

Nobody has to know an agent's name. In Claude Code start the right one when its moment comes, without asking the author to
name it, and say in one plain sentence what is being checked. *Offer* means one yes-or-no question in the author's language
that says what will be looked at, not the agent's name. Do not pass `model`: each agent's file sets it. Do the work in this
session with these agents; start a session of its own only when the author asks for one, and its brief names the agent to start.

| Moment | What happens |
| --- | --- |
| The work is finished and its gates are green | **one** question: commit, open the PR, merge it, update main, tick what the merge proves, clean up and archive? One yes covers all, the checks the PR calls for included; the `kimeria-finish` skill is the order of work |
| A PR is asked for, or new commits go to an open one, and the branch changes code, maps, art or text | `kimeria-reviewer`; fix its must-fix findings; then `kimeria-docs-keeper` with its notes on documents; then the PR or the push |
| That branch changes what a player sees | *offer* `kimeria-playtester` before the PR, inside the one question above |
| The author says they checked something, a run proved a box, or a PR merged | `kimeria-docs-keeper` brings the documents in line and ticks the boxes that evidence proves |
| An issue is about to close | `kimeria-docs-keeper` first, its brief naming the issue |
| The author asks, in any words, to review something | `kimeria-reviewer` |
| The author asks whether something works or looks right in the game | `kimeria-playtester` |
| The author approves a room card | `kimeria-room-builder`, one per room, in parallel for rooms that share no files |
| The author asks to update documents or tick boxes | `kimeria-docs-keeper` |
| The PR is open | go on if the author's yes already covered the merge; otherwise the same one question from the merge on |

`tools/agent_guard.py` refuses `gh pr create`, and `git push` to a branch whose PR is open, until the agents that the changed
files call for (`.claude/agent-rules.json`) have reported; a brief names the branch first, or the run does not count. It refuses
`gh issue close` until a `kimeria-docs-keeper` run of this session that names the issue has finished, and at the end of a turn
it reminds once per commit when this session's edits lie on a branch with no PR. `tools/finish_guard.py` raises the last row, and says so when a
PR has merged and a branch, a worktree or an old main is left. A review made in a session of its own, or a no from the
author: `SKIP_AGENTS="<reason in words>"` directly before `gh` or `git`, and tell the author. Committing, pushing and merging still need the
author's yes, and the one question asks it once for the whole way to main. Codex has copies of the four agents in `.codex/agents/` (keep their text the same as in `.claude/agents/`), without
the guards that call them; Qwen has no such agents: there the same checks are done by hand, with the same skills.

## Coordinates: world Y grows DOWNWARD

The world camera is `camera.setToOrtho(true, ...)` (`KimeriaGame`), so (0,0) is the top-left,
**larger Y is lower on screen** and a smaller Y is higher. This matches `.tmx` coordinates
(see `docs/DEVELOPMENT.md`, "Architecture"). Consequences, none of them optional:

- `batch.draw(region, x, y, w, h)` covers `y` .. `y + h` **downward**. `y` is the *top* edge of
  what you draw, not the bottom. A 64 px frame drawn at a 16 px object's top hangs 48 px
  below the object.
- To lift something, **subtract** from Y. To lower it, add. "Raise the label 20 px" means
  `y - 20`.
- `Entity.position.y` is the top edge of the box, `position.y + size.y` its bottom edge (the
  floor line for something standing on the ground).
- Text is the exception: `BitmapFont` text is drawn through a separate **Y-up** projection
  (`Hud`, `Overlay`). Do not mix the two conventions in one calculation.
- Before changing any position, name the direction (up or down on screen) and check the
  sign. A fix that "puts X on the floor" must be verified by an actual frame or a test that
  measures the rect (`y + h` against the floor line), not by reasoning from memory: PR 257
  assumed Y-up and left the stump blast 48 px under the stump.

## No allocation in `update` and `render`

Per-frame code (`update*`, `render*`, `draw*` and everything they call) must not allocate: no `new`, no varargs call, no
`for-each` over a `List` or `Set` (it creates an iterator), no boxing, no `String.format` or string concatenation, no
capturing lambda. Reuse fields and fixed-size arrays; use libGDX `Array`, `FloatArray`, `IntArray` with index loops; pool
through libGDX `DefaultPool` or `PoolManager` (`Pools` and `ReflectionPool` are deprecated in 1.14.2). Cache regions, textures and
text layouts. Constructors, level load and error paths may allocate. A claim of "allocation free" needs a `ThreadMXBean`
number from the budget test (`AllocationBudgetTest`), not a reading of the code. An exception goes in the allowlist of
`tools/check_allocations.py` with a reason that says what it carries.

## No new copied code (D292)

A change adds no copy to `core/src/main`: what two places share goes into one method or base class. `tools/check_copies.py`
(`validateCopies`, part of `:core:check`) counts the tokens that stand in runs of 50 found twice, with other names and numbers still a match,
and fails when the count rises over the merge-base with `origin/main`; it names both places. When honest new code fails it (a new monster's
constructor or draw like another's), use the shared helper or make one; an `ALLOWED` entry needs a reason that says what each place carries.
`LIMIT` only goes down: lower it when you remove a copy. Run it by hand: `python3 tools/check_copies.py` (`docs/DEVELOPMENT.md`, "The copy gate").

## Tests are not to be weakened silently

If a threshold or tolerance must change, say so in the report and in `docs/DECISIONS.md`,
with the measured value and why the new number is right (D48: 200 to 160 px, D49/D50: label
tolerance). Never raise a tolerance just to make a test pass.

## Gaps written into docs must be tracked

Any "not yet", "known gap", "TODO", "to be measured" or "needs upstream fix" line added to a
design, architecture or process document (`docs/*.md`) needs an open GitHub issue **in the same
change**, and the doc line links it (`#NNN`). The issue's checklist must include "update
<that document>" so the note is removed or revised when the work lands. A gap that exists only
as prose gets lost (audit of `docs/DEVELOPMENT.md`, 2026-11-06, found five untracked ones).
When closing such an issue, remove the doc note in the same PR. `tools/check_doc_gaps.py` (`validateDocGaps`, and the
hooks) checks changed doc lines for these markers and "pending"; it cannot tell whether the issue is open.

## Issues and feedback

Write every GitHub issue with the `kimeria-issue` skill: duplicate search, English body, a checklist that names the
owning skill, a separate "check in the running game" box and the docs to update; a box is ticked only on evidence.
A round of playtest feedback goes through `kimeria-feedback-triage`: analysis against the build, the author's decisions
before filing, a `docs/PLAYTEST_N.md` record, and the open boxes that waited for real players.

## Style system (D75)

The game is kept in one style through `docs/STYLE_SYSTEM.md`: six principles, which document and gate own each
system (text, traps, rooms, sizes, effects, sound, art), and the order of work. Design on the card first (trap, room or
text), get the author's approval, then build; a change that spans systems follows the order there. A new design rule
lands complete (D-number, reference doc, gate, skill with its Claude pointer, a paragraph here, a row there). Skills:
`.agents/skills/README.md`; each `kimeria-*` skill has a Claude pointer of the same name in `.claude/skills/`, and
`tools/check_skills.py` keeps them in step. The sections below are the rules that already cost a review round.

## Rooms: every room gives something new (D72)

Before building or changing a room, write or update its card, the file `docs/rooms/<room>.md` (role, purpose, what it
introduces, develops or combines, D19 times, retry cost), and keep `RoomCardsTest` green. Every x on a card (`Beats`, `pocket at x`, the notes)
is room x, counted from the room's left edge; the card format, the element registry and the index of rooms stay in `docs/ROOM_CARDS.md`. A new look on a known trap
(a reskin) is not novelty; outside the tutorial a room introduces at most two elements. A new Tiled object type gets
a registry row in the same change. Rule and workflow: `docs/ROOMS.md`, "Every room gives something new (D72)".
A trap's teaching room in `docs/TRAPS.md` must match the room cards (`TrapTeachingRoomTest`).

## One map per room (#977)

Every room and every cave is its own Tiled map with coordinates from 0, `assets/tiles/<world>/<room>.tmx`, and a level is a short list of its rooms in play order,
`assets/tiles/<level>.level` (D286). There is no other way to load a level, in the game, the tests or the tools. To add a room: the card, a map copied from a room of the same kind,
its line in the list (a cave gets none: the `DecoyPortal` of its room names it, or its `DenPit`). A room never names or reads another room but its cave (`RoomAloneTest` plays each one alone);
an object is named by its room and its id, never by the id alone. `DenPit` and `DenReturn` are `Rooms` markers outside `Spawner.TYPES` (they follow the `DecoyPortal` precedent: `RoomLayout` and `RoomChecks` read them), and a den is entered by falling, not by a portal (D306). A new object type, monster or trap is one line in `Spawner.TYPES`: its
load check and its maker; what stands in the room whatever became of the monster (a bough) is its third, the scenery (D299). The gates then ask for a map its check refuses (`RoomChecksTest`), its lethal places in the F1 view (`LethalZonesTest`), the row in `docs/TRAPS.md` (`TrapCatalogTest`) and in the element registry
(`TrapTeachingRoomTest`, `RoomCardsTest`), a trap in `Level.LEAF_AVOIDED` (`LeafRoomsTest`), a monster in `Level.GLINT_PROTECTED` (`WindRoomsTest`). No gate asks for its mirror in `tools/check_tiled_links.py`, a scene in
`AllocationBudgetTest`, a trap's beats in `TrapCuesTest` or `Restorable` for a state to keep: add them yourself. Rooms and worlds: the recipes in `docs/ROOMS.md`; traps: `kimeria-trap-design`; monsters: `kimeria-combat`.

## Rooms are dense (D105)

An ordinary room is short: 5 to 10 s mastered, up to about 17 s in a large combination, never over 20 s; a level is about 12
rooms (D218). Never pad a short room.

A room keeps the player busy: about one beat every 3 s of the zero-charge mastered route, at least 3 beats of 2
distinct elements, 1.5 to 4.0 s per beat, the 1.5 s in the Forest only (D347; `lesson` in the tutorial or a fixed list, and `boss` with the boss, are
exempt). A beat is one placed hazard, monster, pulled lever (with what it drives), running platform or skill obstacle
(posed by its geometry) on the required route; pickups never count, and two of one element within 96 px are one beat.
The card lists `Beats` (`id@x`, rising x) and `Beat time` (`seconds (TestClass)`, pinned within 0.1 s); a new element's
first meeting is a safe pocket among known beats (among the first two beats or a retry of at most 6 s, no other lethal
object within 96 px), recorded under `First meeting` with its `pocket at x N` and pinned by a method of `FirstMeetingPocketTest` (hero
there, never hit, the element seen acting), never a room of its own. A skill (a branch climb) never acts: its pocket shows the whole first obstacle in view while no lethal object in the room stirs (`skillPocket`, D109). A lesson outside the tutorial needs its own decision. `RoomCardsTest` checks it, and no shipped room is exempt: the rooms that were below it before D105 were all reworked (#500).

## A room stops a blind runner (D228)

Holding right and jumping at random must not pass the Forest: of 100 seeded blind tries at most 20 pass a room of `forest-1`, 5 of
`forest-2`, 1 of `forest-3` and none of `forest-4` (the tutorial and the boss's room are not judged). `BlindRunnerTest` fails a
room over its level's limit; a room that was over it already stands in the test's `RATCHET`, whose numbers may only go down. After
building or changing a room, run it and read `core/build/reports/blind-runner.txt`: a room that lets runs through needs a threat
where they get through, not a higher number (`docs/ROOMS.md`, "A room stops a blind runner").

## Opposites, striking ahead and the knot (D220)

Make a room fail a blind run with these: a trap that punishes running right after one that punishes stopping; a trap that aims
where a steady runner will be (it is seen first, D71; a stone that does so looks different from a plain one); and the **knot**, a
spot where floor and air are both dangerous and only a short window lets the hero through (one a room in `forest-2`, two in `forest-3`,
three in `forest-4`). A knot uses only threats already met, never in a first meeting's pocket. Uneven ground always comes with a
trap. Knots are written on the card and no gate counts them: the gate is the blind runner (D228). `docs/ROOMS.md`, "A blind run
fails".

## A room asks for jumps (D271)

On the mastered route of every ordinary room (not the tutorial, a lesson, the boss, a rest or reward room, a cave) the hero must jump at least 3 times in
`forest-1`, 4 in `forest-2`, 5 in `forest-3` and 6 in `forest-4`; from `forest-2` one chain of required jumps in a row beside a threat, 2 in `forest-2`, 3 in
`forest-3` and `forest-4`. A jump is required when the hero lands 12 px higher, clears a block or log on the floor, crosses a pit or passes over a floor trap; a hop on flat floor is not counted.
The card's `Jumps` and `Jump chain` are counted by the route test it names with `testsupport.RouteJumps`, never guessed from the map, and
`RoomRulesTest` fails a room under its numbers; rooms below the rule stand in its shrink-only `JUMP_RATCHET` (empty since #1004; #973 to #975 have landed). Plain geometry is still no
beat (D105). `docs/ROOMS.md`, "A room asks for jumps".

## No two rooms in a row share a shape (D272)

Every card has a `Shape` from the fixed list in `docs/ROOMS.md` ("A room's shape": flat, ledges, rise, descent, pits, bumps, shelves, climb, shaft, tunnel;
arena for the boss, cave for side rooms). In a level no two rooms in a row have one shape and none is used more than twice; `RoomRulesTest` checks the
sequence and reads flat, ledges, rise, descent, pits, bumps and shelves off the map. Write the shape on the card before the map. Every level has left the
shrink-only `SHAPE_RATCHET` (#972 to #975).

## Passages are at least 48 px (D167)

Every walkable passage is at least 48 px high, one-way and moving platforms included: a one-way platform over a floor stands
64 px up or more, stacked supports 64 px apart, and a moving one rests flush on the surface at its lower stop or leaves 48 px
(`docs/ROOMS.md`, "Walkable passages are at least 48 px"). `check_tiled_links.py` (`check_passages`) fails a lower one. A
monster that must see a hero on a perch has an 80 px sight band.
A solid top lies where its earth is drawn (D294): put blocks on the 16 px grid; `CollisionVisibilityTest` fails one drawn more than 2 px lower or any higher, on a stretch of 16 px or more.
Every open top of earth wears the grass (D295), every one in a cave the lip of bare stone (D296; the two wolf dens wear an earthen lip, gids 141 and 142, which `GroundPicture` accepts only on a map that draws burrow tiles, D306): `python3 tools/parallax_game.py` lays both, `CollisionVisibilityTest` fails a bare one,
and one drawn where no solid carries the hero (D297), or behind a thing fixed to a block's side (D299, `docs/ROOMS.md`): a pit or hollow is empty in `Background` down to its floor,
never painted ground, bare earth included; under the open sky only bare earth that touches no block is scenery.

## Git in this repo

- GitHub account: every write to this repository (push, pull request, issue, comment) is made as **`a-merezany`** and no other
  account: pin it per command (`GH_TOKEN=$(gh auth token --user a-merezany) gh ...`) and run `gh auth switch -u a-merezany` before `git push`.
  Commits are authored by the same person: the repository's local git config sets `user.name` and `user.email` (it is not
  tracked, so set it again in a fresh clone).
- Never commit or push without the user's approval in that moment; never commit on `main`.
- Stage explicit paths, then check `git diff --cached --name-only` before `git commit`.
  Deleted files fail a path-list `git add` and a following `git commit` still runs: stop on
  the first failure (`set -e` or `&&`) or the commit comes out incomplete (PR 242).
- The author's editor may auto-reformat Java files. Do not commit reformat noise; keep the
  project's compact style (several constants on one line, short methods) and commit only the
  real change.

## Traps

A trap is visible before it fires (D71). Write its card in `docs/TRAPS.md` before the code; a disguised or hidden
trap needs an always-drawn at-rest cue and a teaching room. `TrapCatalogTest` fails a spawned type with no catalogue
row. When it acts it is seen and heard, hit or miss; the hero's death beat does not count (D93). What it sounds, throws and
shakes is in `TrapCues`, tied to its callbacks by `Spawner`, with its beats in `TrapCuesTest`; traps that act in one frame sound once (D299). Procedure: the `kimeria-trap-design` skill (`.agents/skills/`).
A trap acts from where it is drawn (D194): the falling stone's `y` is its lip's top and it drops from there; there is no `lipTop`.
Gate: `FallingTrapLayout.validate` and `check_tiled_links.py`.

## Monsters (D100)

A monster that reacts to the hero notices in its own body language (a stop and a reaction drawn in its frames, about 0.5 s,
not scaled by the assist) and a short call in its own voice: no mark over its head, no shared alert sound. Its lethal
wind-up takes its length from `TrapWarnings`. A monster that only walks or flies its route and never reacts to the hero
(the bat, the mosquito swarm) needs no notice and no wind-up: its constant patrol is the warning (D173). A calm walk that
looks random is a fixed rhythm per monster, never rolled (D173, the mob card).
New monsters are met in play: no teaching room, no hint text; their first room is a dense room with a pocket around the monster's whole reach (D105). Design the
monster's card in `docs/GAME_DESIGN.md` ("Forest monster ideas") first; the beetle, the spider (D102) and the snail (D106) are
the templates (`Beetle`, `BeetleFx`; `Spider`, `SpiderFx`; `Snail`, `SnailFx`). A monster and a thrown thing never take the `Level` (#977): they ask `RoomGround` (what is solid, the room's edges, its objects) and show through `RoomFx` (effects, shake, the camera's view). A monster gets both by `setRoom`, the fireball by its constructor, a carried stone or torch only the ground; a trap takes callbacks (but `Crystal` takes `Player` and `RoomGround`, D311, and `DripStalactite` the hero and `RoomGround`, D313). `LevelUsersTest` holds the list of files that may name `Level`, which only shrinks. A monster's effect class extends `TwoPoolFx` (the two pools, the ring of a poof, the chips, the dust, the steam) and hands it its own numbers; every call of it has scenes in `EffectSpawnRecordingTest` (`kimeria-particles`). A ranged monster owns its projectile, one per
monster with no allocation, and every weapon breaks it and flies on (`Breakable`, the snail's gob). A monster that leaves its floor (the spider's walls and silk thread, D103) moves
on a route checked at load and strikes only along a line its wind-up has drawn; never from a wall. The mosquito swarm
(D151) is the exception the sword cannot kill: it flies like the bat at half its speed and never reacts to the hero (no notice, no wind-up),
its contact kills also during a swing and from above (no stomp), the blade passes through it, and it leaves no body
(`Enemy.stopsSword`, `touchesDuringSwing`, `hitByFire`). A monster that answers the hero's habits (the wolf, D158) does it by a
fixed rule with a drawn tell, never by chance, and the longer-warnings assist turns those answers off. A stomp kills the wolf only
while it recovers; bayed, it stands back from a perch and bites a hero who comes down off it
(an answer too), never one who stays on it (D165).
A routed wolf leaps only steps of 16 px and gaps of 48 px, checked at load, and never strikes across one.

## Monster bodies (D101)

A monster killed without bursting leaves its body (`Remains`; the mosquito swarm leaves none, D151): its pose must differ from every live frame (the readability
rule, not the palette), and it keeps its live palette, ink and moon rim (D117): no recolour, tint or halo, measured as active.
Monsters and bodies take the moon rim on top edges only (D176, as the hero): never a pale outline round the figure. It is harmless, blocks nothing and counts
as defeated and answers everything while it still falls (D291). **A body rocks only if it lies on something hard and round** (a shell, a wing case, stiff spines,
a curled chitin belly): it sways when any actor passes, not only the hero, with one swing, `entity.Sway`, shared with the flowers (first peak 25 degrees, 3.5 s); the bush plays its three frames (0.75 s).
**A soft body lies still** (the wolf, owl, magpie, bat and both mobs). A hard body hands `RemainsEnemy` the low corners of its underside (`CORNERS`), a soft one none; a new monster's card says which it is, and so does its `RemainsTest` case. Only the sword and a stomp (with the normal
bounce) crumble it and a fireball or a thrown torch burns it (both fly on, never stopped or spent), while a stone and every other thrown object fly straight through it (D119). A burst or blast leaves nothing; a reset or a passed room leaves no
body; the swing that kills a monster does not crumble its body. Crumble and burn go through the shared `RemainsFx`. Add every
new `Remains` class to `RemainsTest`, which fails on an unlisted one. A monster with its own death pose extends `BodyEnemy` (#977), which adds the poof and the fade to `RemainsEnemy`, which holds the fall, stomp,
sway, crumble and burn once (the bat and the mobs, `FallenEnemy`, share it); never copy that machine into a new monster (nor the notice, the warning, the patrol and the range check, which `BodyEnemy` holds too), and give a real difference as a hook of the monster.

## Player-facing text

New or changed strings follow `docs/TEXT_STYLE.md`: tale voice for narration and the healer (no
control names, no game jargon), plain imperative for hints, one label per concept from its glossary.
Write EN first and get the author's approval before translating; then all five catalogs in the same
change. `python3 tools/check_text_style.py` (also `./gradlew validateTextStyle`, part of `:core:check`)
and `./gradlew :core:test` must pass. Never add an allowlist entry for new text: fix the text.

## Text has a minimum size on the screen (D185)

All text is one face, Liora Chip 10x12 baked as `KimeriaChip` at 12 and 24 px, the whole multiples of its pixel grid (`ui.FontSizes`;
12 for labels, body, buttons, the names in a dialogue, the label above the hero; 24 for the title, the story, a dialogue's words, prompts, choices and counts, the rows of the book's menus (D217), the zone message and the rotate prompt).
There is no larger tier on a small picture: the minimum is measured on the glyph, never on the em box, never from the device. The capital
is at least 6 CSS px and the stroke at least 1.2 CSS px at every picture scale down to 0.6 (`FontSizes.MIN_CAP_CSS_PX`,
`MIN_STROKE_CSS_PX`; a 390 px portrait phone is 0.609), and `TextMinimumSizeTest` reads both off the baked file. A new text box must fit
in five languages at these sizes (`LocalizationLayoutTest`). The touch buttons carry pictograms, not text (D138, `ui.TouchGlyph`); the
portrait rotate hint is the one touch text left, measured in its own strip. A new face goes through the OFL rules in
THIRD_PARTY_NOTICES.md (the baked files do not carry a Reserved Font Name).

## Video modes (D214, D321)

CGA palettes, a ZX Spectrum palette and a CRT look are optional, chosen under Options, Video, and **off by default** (`effects.VideoFilter`,
`Settings.VIDEO_*`). With every mode off the picture is drawn as without them. The contrast, readability, parallax and text-size
gates measure that default picture only: do not tune art for a mode and never turn one on by default (`VideoModeTest`). A new
shader or pass is checked with the modes off and on (`VideoRenderTest`; on a menu page the book is the scene the modes filter and its rows and words take the text treatment, D217; `tools/test_shaders.py` compiles the GLSL in CI). Debug keys F8 to F10 step them and save nothing. Card:
`docs/ART_DIRECTION.md`, "Video modes".

## Web loading screen (D212, D217)

The web build shows the closed book on black and a pixel progress bar under it (`ui.LoadingScene`, `ui.BookCover`), at the place the
start screen draws it, so only "Play" replaces the bar; the title is on the cover once the font and the language have arrived. The
cover is `assets/images/ui/book-cover.png`, placed by `tools/book_cover.py` from hand-typed grids (the leather, `art/ui/book/cover-frame.grid`,
the arms of `art/ui/loading/loading-shield.grid` at 2x); with the picture missing the bar still shows and the game starts. Tools never paint
art: they copy, resize and quantize authored or imagegen art (D21; the exports of the map and of the book's paper cut-outs also crop and place it, the map's also keys and multiplies it, D318), with no exception; `ART_SCRIPT_EXCEPTIONS` is empty and a procedural art
script needs its own decision.

## The book tells the tale (D217)

Whatever tells the story is told by the open book, in the middle of a level too: the menus, every healer scene, the opening, the
chapters, the ending. While the player controls the hero there is no book on the screen: rooms, HUD, hints and the usual death
are not the book, and neither is the loading between levels (fog and fireflies). The pause is a page of it (D326): the paused frame becomes an ink drawing on the
left leaf, Edgard in color (`ui.PauseBook`, `pause_ink.frag`), 0.4 s each way, and control returns only when the room is whole. The portraits stay in their frames as its illustrations. A new story screen goes on the book. The map of
Kimeria is its front endpaper, painted, shown after each level, and the chapter spreads open on entering a room (`tale=chapter`, D318). Card:
`docs/ART_DIRECTION.md`, "The book tells the tale"; built by [#903](https://github.com/jlogicgames/edgard_in_kimeria/issues/903), the child's marks by [#904](https://github.com/jlogicgames/edgard_in_kimeria/issues/904). A menu page is drawn through `Overlay.pageRows`/`pageText` at the geometry of `ui.BookPage`
(one shield and an ink underline on the chosen row, no button box), the pause menu's too.

## Side rooms are caves (D209)

Every side room is a cave: `cave` on its `SideRoom` (no other room), a solid `cave-ceiling` block 48 px thick with the walls butting
into it, a bare-stone floor, hand-typed rock (`art/parallax/forest/cave.grid`, placed by `tools/cave_rooms.py`). Every cave but
`forest-1-guard-cave` has a back wall of its own, tint and motif (`cave-<id>.grid`, `den-<id>.grid` over it, D312); `tools/test_cave_rooms.py`
fails a new cave without one. It has no sky or
forest layer, no foreground (D108, D153), no tree or crown (D162), no wind glints (D163), and its floor decor keeps 8 px, not 16,
from what is read, nothing from walls, the start or spawn spots (D177). D71, D76 and D167 hold. Card: `docs/ART_DIRECTION.md`,
"Cave side rooms".
No two side rooms repeat each other, in any world (D352): a cave, a den, a lodge, a bubble and what later worlds have in their place each has a look and a task of its own, and its card says how it differs.
The Swamp's ordinary side room is a beaver's lodge (D355): a cave by every rule above, with walls of sticks and clay, a clay lip and black water that rises (`RisingWater`); the first is `swamp-fern-lodge`, `lodge` on its `SideRoom`. Ideas for the next: `docs/SWAMP_LODGE.md`.
A cave may be taller than one screen by its level (D309: 368 px, 544 in `forest-2`, 736 in `forest-3` and `forest-4`, upper limits) and is then entered on a ledge at its top; a stone's lip there lies within 8 px of the camera's top for a hero in its zone (`FallingTrapLayout.lipInView`).
The two wolf dens are burrows, not stone caves (D306): a shaft through the ceiling over the landing ledge, packed earth and `art/parallax/forest/den.grid`, their own earthen lip (see "Wolf dens").

## Wolf dens (D306)

Two dens (`forest-teeth-den`, `forest-midges-den`) are entered by falling through a `DenPit` (a pit 48 px wide on the required floor route, drawn with roots and bones, D71): the hero drops in from the room's top edge with the speed he had, lands on a ledge, and a death puts him back on that ledge by the silver thread, never a second fall. Hell by D277 (about 1 learned escape in 10), 5 and 8 wolves, the return portal after 10 deaths (`returnAfterDeaths` on the `SideRoom`), a page for treasure, no coins. Leaving, and Continue from inside, put him on the floor behind the pit. Gates: `DenDropTest`, `ForestTeethDenTest`, `ForestMidgesDenTest`, `RoomChecks`/`RoomLayout` at load, `BurrowRoomsTest`, `CollisionVisibilityTest`. Plan and what the build changed: `docs/WOLF_DENS.md`; skills `kimeria-trap-design` and `kimeria-room-design`.

## Parallax layers (D108)

The forest maps draw scenery layers (a tile layer with `parallaxx`/`parallaxy` or the property `scenery=true`) behind the play layer and a
`foreground-<room>` object group in front of the world (`world.ParallaxRenderer`; maths and card: `docs/ART_DIRECTION.md`, "Forest look and
parallax layers"). A change to a layer or a foreground piece goes through `tools/parallax_game.py`, then `python3 tools/parallax_mock.py --check
--game` (`validateParallax`) must pass: the foreground never covers a protected object (rule B) and never hides the hero. Colours follow depth (D120): the foreground and the decor tier take a neutral dark
palette with real hues (leaf green, bark brown, moss; not black, not grey ghosts), and mid, grove and far turn bluer, lighter and greyer with
depth; the sky, the moon and the gameplay objects keep theirs. The giant `edge-giant-*` leaves (D143) are sharp like every other piece (the blur was dropped on the author's choice, #970; nothing is blurred), lie in the faster group `foreground-near-<room>` (2.2), stay clear of open pits and never hide more
than 35 % of a sharp piece (50 % at a room's first or last camera); the HUD is drawn over every layer, so it needs no clearance. Draw code stays
allocation free (`AllocationBudgetTest`). Status: accepted by the author, 2026-11-24 ([#236](https://github.com/jlogicgames/edgard_in_kimeria/issues/236)).
The floors carry still mushrooms and sticks (D177) in the scenery layer `floor-decor`, placed by the rule in
`tools/floor_decor.py` (clear of every trap, far from the family it resembles, decor tier, no rim): never edit the layer by
hand; after a room changes run the installer, and `validateContrast` measures every piece.
Every forest room but a cave (D209) has a foreground, and a long one (736 px or wider) is not left empty in the middle (D153): no stretch over 320 px
without a hanging piece or over 480 px without a rising stem unless none fits, 96 px of open sky between hanging pieces in every
view (`SKY_MIN` in `tools/parallax_mock.py`); a room with a falling or thrown stone takes no canopy (D113). A new or changed room
passes `validateParallax` before it is done.
In a Swamp room a tall rising piece (`rise-fern`) stands in a corner at a room's end, at most 160 px of it in view, and crosses the middle of the
screen only over a long run where nothing happens (D345, about 720 px for the fern); low `clump-*` pieces hold the 480 px instead.
Procedure: the `kimeria-parallax` skill (`.agents/skills/`).

## Branches grow from trunks (D122)

Every object drawn as a branch or hanging from a bough (sound and rotten branches, `FallingBranch`, the hive's and the deadfall's
boughs) lays its root at least 3 px over the bark of a `Decor` trunk or snag on its root's side; `check_tiled_links.py`
(`check_branch_roots`) fails a map where one floats. A branch that stays shows a bark collar at the joint, never a moon-rimmed cut end;
a trunk stays decor (bark palette, not solid, drawn behind the play tiles). Placing or moving a branch means placing its tree: see
`docs/ART_DIRECTION.md`, "A branch always grows from a trunk (D122)". In a beaver's lodge a rotten bough may grow from the woven roof instead (D355).
A cave has no tree (D209), and no bird of the forest lives in one (D311): no magpie (`Magpie.perchProblem`; its question there is the
dripping stalactite's, D313) and no owl (`Owl.problem`; a `Crystal` watches there). A magpie has no `perch` property any more.

## Trees and crowns (D162)

The forest keeps about one tree per screen (500 to 650 px): a `Decor` trunk under a big crown (`crown-droop`, `-broad`, `-round`,
each also in the `-fine` style, mirrorable) hung at y 0 and centred on it (crown x = trunk x + 8 - width / 2). No opaque crown pixel comes within 12 px of gameplay
(objects, their travel and fall columns), lies over a solid block or a play tile, or leaves its room; snags stay crownless. The decor
contrast limits hold at every camera, a mirrored crown measured as drawn. A new or rearranged room gets its tree or an accepted gap
on the card (`docs/ART_DIRECTION.md`, "Trees and crowns"); a cave (D209) takes none. Gates: `DecorTest`, `check_tiled_links.py`, `validateContrast`.

## Wind in the crowns (D163)

Wind is a wave of light through the leaves: no tree or sprite moves, and nothing glints in the calm. One model, `world.Wind` (the
Steppe reuses it), drives `effects.CrownGlintFx` in maps with the property `wind`. Glints cover only leaf pixels, from typed `leaves`
boxes in the crown, `mid` and `grove` grids; after a change to those grids, their boxes or a glint colour run
`python3 tools/wind_spots.py` (`validateWindSpots` fails a stale file or a colour over its depth's limit). Deeper layers are later
and bluer. Card: `docs/ART_DIRECTION.md`, "Wind in the crowns"; skill: `kimeria-particles`.

## A lever and what it moves (D332)

From a lever to what it moves there is always something to see, each world its own: in the Forest a wave of aqua light in the grass (`world.LeverMagic`,
`world.GrassWave`), in the Swamp the fairy's own light from a fern flower (D338), in the Fortress machines. A pull is two calls of `LeverDriven`: `command()` in the frame of the press (what the lever, a save and the room's
memory see) and `begin()` when the light arrives, 0.10 to 0.30 s later. A test asks `isSwitchedOn` right after a pull, `isRunning` after the light. A new thing a lever
moves implements `LeverDriven`; `LeverMagicTest` walks every lever of the game. Card: `docs/ART_DIRECTION.md`, "The forest answers a lever".

## Hints

`Hud` draws two separate channels: the map-authored zone message (anchor at 45% down the zone,
`HINT_ZONE_HEIGHT_FRACTION`) and the label above the hero. Their sizes and the 24 px gap are
pinned by tests (D33, D49, D50). Check `docs/DECISIONS.md` before touching either. Zone message text follows
one formula (D97, `docs/TEXT_STYLE.md` §1.1): an optional cue sentence, then one imperative, at most 60 EN
characters; levers read "Use the lever to ...", exits "Head for the exit ahead".
