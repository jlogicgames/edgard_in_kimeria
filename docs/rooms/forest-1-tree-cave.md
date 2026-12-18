# forest-1-tree-cave

| Field | Value |
| --- | --- |
| Level | forest-1, side room of `forest-1-tree` (640 px, one screen, x 0-640; not in the linear list, [D205](../DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123), [D261](../DECISIONS.md#d261-a-caves-width-goes-by-its-level-960-2026-12-11-amends-d205)) |
| Role | challenge |
| Shape | cave |
| Purpose | The thorn run, the second hard cave of the game and the last room of `forest-1` ([#1008](https://github.com/jlogicgames/edgard_in_kimeria/issues/1008), [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)): thorns that rise as he comes, two red mobs, a bat, a spider, a mosquito swarm that rises and sinks over the way between the two stones, and two stones that strike ahead of him, with one coin on a ledge under a bramble's arm. A hero who knows each of them gets through; the question is when to step. |
| Introduces | - |
| Develops | - |
| Combines | - |
| Repeats | proximity-thorn, redmob, bat-enemy, spider, mosquito-swarm, falling-stone, bramble, coin |
| Mastered route | the escape, measured, not a time budget (D173): **50.5 to 52.4 % of 1000 imprecise tries get out** on each of four seeds (52.4, 50.6, 50.7 and 50.5), mean 51.1 % (the aim is about 50 %; `Forest1TreeCaveTest` holds the mean within 3 points of it, D277). A try that is hit ends there. The learned route is 8.97 s from the entrance; it leaves from all 60 start frames of the first second and with the longer warnings, a late start at most 12.2 s (it waits for the swarm's next rise, about 3 s): leap the thorn tuft (x 128) and the thorn root (x 176) in one jump from x 105, hop the first red mob (x 248) a hair before its whip, go under the bat (x 304) when it has just risen, stand at x 332 while the first stone (x 384), woken by his coming, falls, then walk up to the spider (x 424): when it commits to its pounce step back, let it miss and strike it with the sword in its recovery; stand at x 398 until the swarm (x 412, its cloud between y 246 and 286, a cycle of 3.2 s) has risen over his head and stays up for the 24 frames he asks for, which a crossing of about 19 needs, and walk under it (the sword only scatters it, D151); stand at x 444 while the second stone (x 544) falls, hop the second mob (x 488) and walk into the portal at the right wall. The imprecise hero is the dens' one: started up to 1 s late, and each of the nine timed actions moved by up to 0.2 s: the leap, the first hop, the wait under the bat, the wait for the first stone, the step back and the blow at the spider, the wait for the swarm, the wait for the second stone and the second hop. What costs the tries: the leap over the thorns (about 20 % of all tries die there: a take-off from x 105 clears both thorns, its take-off window is about 30 px wide, x 90 to 120), the bat (14 %: it is high over the hero's head for about 15 frames of its round, he needs 14), the two mobs (4 and 3 %), the spider (4 %), the swarm (3 %, but nearly all of them are tries whose blow missed the spider: they walk on to its ground and the spider or the swarm, whichever comes first, catches them, so the swarm adds under 1 point to the share). The sweep's imprecise hero only acts late at a wait, never early, so it cannot measure the step a person takes too soon under the swarm; that is for a person playing to judge |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole side room, instantly (D3): the hero stays in it and the thorns, the mobs, the bat, the spider, the swarm, the stones and the arm are rebuilt. A try is about 9 s, 12 s with the coin (12.2 s and 15 s from the latest start). After **15 deaths in a row** in one stay a violet return portal opens at the left (`ReturnPortal`, room x 16-24, y 256-304; [TRAPS.md](../TRAPS.md#decoy-portal-decoyportal)). The pause menu's Restart Level always works |
| Optional | one coin (id 13009, room x 584, y 224) on the one-way ledge at x 560-624 @240, under a bramble's arm rooted in the right wall (reach 48, `period` 3.25, `hold` 0.9). Off the way out, which passes under the ledge: a hero who wants it waits on the floor past the second mob until the arm has just withdrawn, hops up, steps to the coin, steps back out of the arm's reach and drops off the ledge's left end. The way with the coin is 11.72 s and leaves from every start of the first second (`Forest1TreeCaveTest`). Carried out it is the hero's; a death in the cave gives it back (D3). It is one of the three coins of `forest-1` (D304) (the Forest's coins count for the elixir, D227) |
| D26 | nothing one-shot closes the way out: the portal back is on the floor against the right wall, in view from the start; no answer needs ammunition (the spider is answered by the sword in its recovery) |
| Hints | none |
| Landmark | the ledge with the coin and the bramble over the portal at the right wall |
| Look | a **cave** ([ART_DIRECTION.md](../ART_DIRECTION.md#cave-side-rooms-873-playtest-5-f6-the-authors-decision-of-2026-12-06)): the hanging rock is typed in `tools/cave_rooms.py`, its wall (face and far pieces) is its own |
| Side of | forest-1-tree |
| Status | built 2026-12-18 ([#1008](https://github.com/jlogicgames/edgard_in_kimeria/issues/1008), [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) from the draft the author approved that day ([FOREST_CAVES_DRAFTS.md](../FOREST_CAVES_DRAFTS.md)); measured with scripted heroes, not played by a person yet. Where the build departs from the draft: the portal in `forest-1-tree` stands on the right, on three stacked one-way ledges (x 560-624 @240, x 528-624 @176 and x 496-624 @112, 64 px apart, D167) clear of both trees, not over the entrance: the entrance is the floor under the climb's start and the tree room is a shaft, so the stack stands where it takes nothing from the climb, whose routes and times (`Forest1TreeTest`, 3.97 and 4.27 s) are unchanged, and nothing lethal is in the room. The room's foreground fern moved 40 px right to clear the top ledge (rule B). Three hops up from the floor take him in; no running jump from it does (`Forest1TreeCaveTest`). The bat and the swarm are its two flyers, one of each (`CaveFlyersTest` pins both as threats on the learned way): the guard cave's air stays the guard cave's (#1103 and D300 fill the old caves, not the new ones). The swarm was added at the author's request on 2026-12-18 over the way between the stones, which the spider's ground and the bait leave free (x 412, a lane of 40 px: its cloud's bottom is over a hero's head for 0.8 s of every 3.2 s, the 0.75 s the load check asks for), and the bat's lane was shortened from 30 to 26 px (y 260 to 286) to hold the aim, which the swarm did not lower. Not played by a person since |
| Decisions | D3, D26, D45, D151, D167, D205, D209, D227, D261, D277, D300 |

| Object | Place (x from the room's left edge) | Note |
| --- | --- | --- |
| `RoomStart` | x 32, floor | |
| floor | x 0-640, top y 304 | no gaps |
| `ThornTuft` | x 128, y 288; zone x 64-208 | rises as he comes, the first thorn: leapt together with the root |
| `ThornRoot` | x 176, y 280; zone x 88-256 | |
| `RedMob` | x 248, patrol 1 tile each way | the first: he hops it just before its whip |
| `Bat` | x 304, vertical, y 260 to 286 | he waits for it to rise |
| `FallingStone` (ahead) | x 384, lip y 48, zone x 288-400, y 128-304 | wakes when he comes within its zone |
| `Spider` | x 424, patrol 1 tile each way | bait the pounce, strike it in its recovery |
| `RedMob` | x 488, patrol 1 tile each way, `rhythm` 2 | the second |
| `MosquitoSwarm` | x 412, vertical, cloud y 246 to 286 (spawns at the top, `offPos` 2.5), cycle 3.2 s | he waits at x 398 until it has risen, then walks under it; its way never meets the first stone's fall column (x 384-400) |
| `FallingStone` (ahead) | x 544, lip y 48, zone x 440-552, y 128-304 | wakes while he stands at the second mob |
| one-way ledge | x 560-624 @240 | holds the coin |
| `Bramble` | x 576-624, y 216-240, root right (against the wall), reach 48, `period` 3.25, `hold` 0.9, `phase` 0 | over the ledge |
| `Collectable` (coin) | x 584, y 224 | on the ledge |
| `RoomExit` | x 608-624, y 256-304 | |
| `ReturnPortal` | x 16, floor | opens after 15 deaths |
