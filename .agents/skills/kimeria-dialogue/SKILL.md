---
name: kimeria-dialogue
description: Implements and reviews Edgard in Kimeria healer conversations, localized dialogue text, reveal/advance timelines and dialogue-to-gameplay boundaries. Use for pre-boss choices and post-boss guide scenes.
---

# Kimeria dialogue

Read [healer behavior](../../../docs/HEALER.md),
[agreed story](../../../docs/STORY.md) and D14 in
[decisions](../../../docs/DECISIONS.md) before changing a conversation.
Paths below are relative to the repository root.

Every conversation is a spread of the book (D217; card in [art direction](../../../docs/ART_DIRECTION.md), "The book tells the tale").
Reuse `ui/HealerDialogue.java` and `ui/HealerDialogueView.java`: one screen (D78,
[art direction, "Dialogue screen"](../../../docs/ART_DIRECTION.md)) serves every conversation: Edgard's portrait window and the healer's
side by side on the left leaf, the silver thread under them once tied (it is tied on the `HEALER_FIRST_DEATH` line, or on `HEALER_TALE_THREAD_BOSS` in the first pre-boss meeting of a player who has not died; none in any conversation before the first death is told, the whole thread in every one after, #495, D188: `HealerDialogue.threadTied`, `HealerThreadTest`), both portraits still, the speaker lit and the
listener dimmed (the highlight alone names the speaker: no bob, no pointer, D142, `HealerDialogueViewTest`), each name under its
window, and the speaker's words on the right leaf at 24 px (236 px, at most eight lines). A longer line is cut into pages by a blank
line in its catalog value, at most two (`HealerDialogueTest`); `HealerDialogue` turns them (`page`, `pageStart`, `pageEnd`). A scene
told once is also numbered pages of "The tale so far" (D328): its row in `ui/TaleSpreads` names a line once for each of its pages,
so a changed page break changes the book, and every language needs the same number of pages (`LocalizationLayoutTest`). The
pre-boss ingredients are on the left leaf, the choices take the words' place and
answer only after `HealerDialogue.CHOICE_SETTLE_SECONDS` without a press (`choicesReady`; a new choice goes through
`offerChoices`). Frame art is grids in
`art/ui/dialogue/` exported by `tools/dialogue_frame_sprites.py`; text is drawn from prebuilt blocks, so a
frame allocates nothing (`AllocationBudgetTest.healerDialogueScreen`).
For artwork, follow [art direction](../../../docs/ART_DIRECTION.md) and the
kimeria-art-direction skill: the remake/remaster preserves the original artist's
style with richer color, less grain and more natural drawing. Dialogue portraits
are `assets/images/portraits/edgard.png` and `healer.png` (256×256 transparent PNGs,
up to 256 palette entries); see [replacement and review](../../../docs/PORTRAITS.md).
Use full-image `Assets.region(path, TextureFilter.Linear)` through the shared cache,
preserve aspect ratio inside the 88×88 logical slot of each window and retain its single Y-down flip.
Linear filtering applies to these detailed portraits; other textures retain their policy. Never
embed portrait pixel matrices or dispose shared textures in the view. Verify pre-boss,
paid and post-boss images in normal/paused scenes on desktop/web in all five languages;
record author artwork comparison against DOS references separately from automated checks.
Keep stable typed keys in `localization/Msg.java` and text in every
`assets/localization/*.json` catalog (currently EN/UK/PL/DE/BE); follow
[localization](../../../docs/LOCALIZATION.md) for validation and font generation.
Do not invent destinations, quests or character history; distinguish proposed wording
from author-approved story. Wording follows [text style](../../../docs/TEXT_STYLE.md) (tale voice, glossary);
use the kimeria-game-text skill for any string change.
Post-victory dialogue has no recipe checklist, payment or fight/return choices.
The one scripted scene that ends in a choice is the boss-retry offer (`Kind.BOSS_RETRY`, D183, #763: two healer lines, then
`Choice.GATHER` or `Choice.FIGHT_ON`, navigated like the pre-boss choices). It opens from `KimeriaGame.rebuildRoom` when
`Level.takeBossRetryOffer()` says the death count is due; a new such scene needs its choices added to `HealerDialogue.choices()`
and its labels to `HealerDialogueView.choiceLabel`.

The pre-boss first/repeat meeting flag belongs to the live `Level`. Read and mark it only
when the game opens a genuine unpaid healer meeting; `prepareHealer()` also runs for
collection returns and encounter commitment, so it must not consume the visit. Keep the
flag through room death and collection return. A new `Level` on Restart Level or a new run
starts with the first-meeting dialogue. Paid acknowledgement and `afterVictory()` remain
separate scenes and do not count as pre-boss meetings.

Trace `KimeriaGame.updateHealer`, `chooseHealer`, pause/Resume and the originating
Level callback together. First fresh input reveals a line; a later fresh input advances.
Opening choices consumes its event; navigation wins over confirmation. Snapshot held
keyboard/touch input at entry and Resume, retain controller edge tracking, and prevent
the entry frame from processing dialogue input. Repeated final presses must not repeat
completion. Reuse input/rendering skills for their device and coordinate details instead
of maintaining another mapping or renderer here.

Back (D196, D320: Left, Backspace, the pad's B or D-pad left, a tap on the lower left third) shows the previous line, whole and settled, and is spent on the first line, at choices and after the end; every other key still advances. Esc stays the pause and nothing skips a conversation (D196). Only Esc (with the system Back, the controller's Start (D198) and the touch pause button) currently pauses dialogue. Freeze typing and simulation, render the exact
conversation under the pause effect, and resume the same line/choice with holds suppressed.
Restart/Exit must discard the conversation through the existing lifecycle cleanup.
For post-boss scenes require the finished death animation AND automatic exit, never just
a defeated boss. Route final advance through the normal completion/save operation once;
add no save of its own (D226) and replace the scripted hero before gameplay resumes.
See [rooms](../../../docs/ROOMS.md) and the room-state skill for lifecycle policy.

Run `:core:test` (especially HealerDialogueTest, IntroInputTest, BossCombatTest and
SavedProgressTest), `validateLocalization`, `buildDesktop` and `buildWeb` as appropriate.
Regenerate baked fonts with `:lwjgl3:bakeFonts` when catalog edits require new glyphs. In real desktop/web
render loops verify death → exit → dialogue → single-room second level, then ending → menu with the run save removed,
held/released input, repeated final advances, pause/Resume and renewed movement/jump/attack.
For scripted device checks, explicitly select language/handedness in memory so saved
player preferences cannot invalidate the intended bindings.
Measure every new line with the actual baked font in all supported languages; model tests cannot
prove layout. Report automated checks, actual desktop/browser/device observations and
remaining human readability/wording review separately. Validate this skill's frontmatter
and relative documentation links when editing it.
