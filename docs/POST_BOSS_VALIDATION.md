# Post-boss guide validation (#86) — 2026-10-19

**Status — 2026-10-20:** The current implementation/review stage is complete for the
test version by author decision. Remaining release acceptance checks are deferred
until the planned gameplay mechanics have been added and are tracked only in
[PRE_RELEASE_TODO.md](PRE_RELEASE_TODO.md). Deferral does not mean those checks passed.

The initial checks below record the former level order/wrap. The current two-level MVP
put the forest boss (now `forest-2`, formerly `forest-3`) first and `forest-1` second; the current order is reversed ([D32](DECISIONS.md#d32-forest-level-order-and-identity)), followed by an ending and save deletion.
BossCombatTest now asserts index 1 after the guide scene. See [MVP.md](MVP.md) for the
current campaign flow and its separate completion checks.

The EN/UK evidence in this dated report predates #85 / PR #150. Current dialogue
text is available in five catalogs; the later [localization checks](LOCALIZATION_VALIDATION.md)
record their rendering coverage and device review limits separately (the native-speaker review of uk, pl, de and be was accepted by the author on 2026-12-02, #369; a second native-speaker read of the Polish text was done on 2026-12-06 (by the Polish-speaking tester of [playtest 5](PLAYTEST_5.md), reported by the author) and the Polish question is closed).

## Implementation and author review

The author approved the proposed three-line meaning during implementation: the forest
guardian is defeated and the path is open; darkness remains over the kingdom; the healer
will guide Edgard onward and meet him again. EN/UK wording adds no destination or quest.
Since [D340](DECISIONS.md#d340-the-tale-goes-on-into-the-swamp-805-2026-12-31-amends-d199-d308) (2026-12-31) his last line names the Swamp and no longer says that they will meet again.
The author has since reviewed the typography and voice in play and accepted them for the
test version (2026-10-20); the portraits remain temporary placeholders.

## Automated regressions

`./gradlew :core:test buildDesktop buildWeb`: 127 tests passed; desktop fat jar and
TeaVM release build passed. Existing pre-boss choices, payment, boss combat/retry,
room lifecycle and save tests remain enabled.

New/updated assertions cover both language timelines and speaker identity, no post-boss
choices, reveal before advance, a single terminal CONTINUE, real authored boss death and
automatic exit before dialogue, damage/retry not completing victory, held attack/movement
at entry, repeated completion callbacks and final actions, no save before final advance,
final-level wrap and a fresh hero responding to movement, attack and jump. The existing
pause/Resume integration case now includes the post-victory timeline.

## Actual desktop and browser execution

A temporary verification build used the real KimeriaGame render/update loop and shipped
maps/assets, initialized directly at a lethal boss encounter. It replaced SavedProgress
with an in-memory instance; it did not overwrite the player's saved progress. Its setup
and capture hooks were outside the tracked source tree and were removed afterward.
These are checks of a seeded successful encounter, not a human playthrough from New Game.

Desktop (LWJGL/macOS): real death presentation and automatic exit led to HEALER, PAUSED,
HEALER, LOADING at level 0 and PLAYING at level 0. Scripted held K/D could not reveal or
advance the entry line. Esc froze text; Resume preserved the scene. Repeated final presses
caused one wrap/save. Both language versions of every line were measured with the actual
baked font against the 556-by-80-pixel text area; captured dialogue frames were inspected.
The fresh hero's movement, grounded sword attack and jump were exercised in the running
renderer as well as in the headless integration regression.

Browser (TeaVM development output, Codex in-app browser): observed the boss exit, healer
scene, dialogue-only pause background, Resume, held K advancing only one line, subsequent
fresh advance, and mouse/tap final advance. Repeated K while loading did not cause another
level transition. Logs recorded exactly one LOADING level=0 saved=true, then PLAYING
level=0 saved=true. Actual D movement, J jump and grounded K sword animation worked in
the next level. English text and speaker highlights were visually inspected. Desktop
captures and font measurements cover Ukrainian; this was not a separate Ukrainian browser
playthrough. Release compilation was also checked, but the browser run used development JS.

This automated pass did not verify a physical gamepad, touchscreen/multitouch, both
handedness layouts on real devices, mobile browsers or a human end-to-end play. Mouse taps
and scripted keyboard input do not establish those device results. Afterwards the author
played end to end from New Game through the ending on keyboard and on a physical gamepad
and confirmed the post-boss scene works (reported 2026-10-20). The author also checked the
left-handed layout on keyboard (reported 2026-10-20). Touchscreen/multitouch, handedness on
real touch devices and mobile browsers are **Cancelled (D61)**; handedness on gamepad is deferred to
[PRE_RELEASE_TODO.md](PRE_RELEASE_TODO.md#devices-and-controls); this validation stage is closed.

## Project dialogue skill

Created and applied `.agents/skills/kimeria-dialogue/SKILL.md` throughout the change.
It points to current healer/story/room policies and the actual model/host owners rather
than duplicating input, rendering or rollback instructions. Applying it led to the
completed-exit gate, terminal-event guard, dialogue-only pause case and actual renderer
checks. A scripted desktop movement check initially used the wrong saved handedness; explicitly
selecting the intended layout in memory corrected the harness without changing player
preferences or game bindings. Refined the guidance to isolate verification language and
handedness, distinguish author-approved meaning from wording/layout
review, check every line using the baked font, and distinguish headless tests from
physical-device and browser observations. Documentation link validation caught and fixed
an initial relative-link depth error.

The bundled `quick_validate.py` passed in an isolated temporary Python environment with
PyYAML; YAML fields and every relative documentation link also passed a separate local
check. The default Python environments lacked PyYAML; no gate exemption was used.

Snyk transmission was rejected by automatic approval review and the author explicitly
chose local checks only. No project source was sent to Snyk. Local review found no added
network, file, credential or dependency handling in the gameplay change.

## Shared dialogue styling follow-up — 2026-10-19

Applied the author's presentation update through the shared renderer: Edgard's name
and lines are white and his lines align left; the healer's name and lines are green
and his lines align right. The complete line determines wrapping/alignment throughout
the reveal, so its visible prefix does not shift as letters appear. `Next >` / `Далі >`
appears below a fully revealed line and is absent during typing or choices.

All 127 core tests and desktop/web release builds passed. A temporary desktop renderer
preview checked pre-boss healer speech, post-boss Edgard speech, partially revealed
healer speech, and the complete-line prompt in EN/UK using the real baked fonts.
Captured frames were inspected for color, alignment and prompt visibility. No new
browser/device playthrough was performed for this styling-only follow-up. Temporary
preview source/classes were removed; retained screenshots are outside the repository.
