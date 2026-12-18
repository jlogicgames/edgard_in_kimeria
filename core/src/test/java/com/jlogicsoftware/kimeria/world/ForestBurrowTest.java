package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.Beetle;
import com.jlogicsoftware.kimeria.entity.enemy.Snail;
import com.jlogicsoftware.kimeria.entity.objects.DeadfallTrap;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.Test;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-burrow}: a scripted hero who looks before he acts passes it with no charge from every start, with and without the longer-warnings assist, and the wrong answers to its knot die (#952, D220, D271). Its decoy portal takes him to the burrow cave only when he means it (#960). Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestBurrowTest extends Forest2CaveRouteHero {
    @Test void burrowAsksForItsJumps() {
        int[] j = jumpsAndChain("forest-burrow", l -> burrowHero(l, 0, true));
        assertEquals(6, j[0], "jumps of the mastered route (D271)");
        assertEquals(2, j[1], "the chain of required jumps beside a threat (D271)");
    }

    // -- forest-burrow --

    private static final float BURROW = RoomEdge.x("forest-2", "forest-burrow"), VINE = BURROW + 204, BANK = BURROW + 432;

    /** The burrow hero: {@code takeOff} 0 he trips the vine on foot, else he jumps it with his right edge there, {@code back} he steps back from the log and from a beetle that has committed. */
    private Hero burrowHero(Level start, float takeOff, boolean back) {
        boolean trip = takeOff == 0;
        Sword sword = new Sword();
        Snail snail = find(start, Snail.class);
        Beetle beetle = find(start, Beetle.class);
        DeadfallTrap log = find(start, DeadfallTrap.class);
        Step past = (l, me) -> {
            boolean lit = beetle.isCommitted() && !beetle.isRemoved() && Math.abs(beetle.centreX() - me.x - me.width / 2) < 70, swings = log.phase() == DeadfallTrap.Phase.WARNING || log.phase() == DeadfallTrap.Phase.SWING;
            if (right(me) >= BANK - 14) return true;
            if (trip && back && lit) walk(beetle.centreX() < me.x);
            else if (trip && back && swings) { if (right(me) > VINE + 8) walk(false); }
            else walk(true);
            return false;
        };
        Step jumpVine = trip ? (l, me) -> true : hop(VINE - takeOff, BURROW + 1016);
        Step onBank = (l, me) -> {
            if (right(me) >= BURROW + 586) return true;
            if (ScriptedAnswers.gobClose(l, snail)) jump();
            walk(true);
            return false;
        };
        Hero route = script(leap(BURROW + 120, BURROW + 136), jumpVine, past, hop(BANK - 14, BANK + 100), hop(BURROW + 542, BURROW + 576), onBank, hop(BURROW + 618, BURROW + 736), walkTo(BURROW + 780),
            hop(BURROW + 780, BURROW + 876), hop(BURROW + 892, BURROW + 932), overLow(swarm(start, BURROW + 1160)), walkTo(BURROW + 1360));
            // the roots at the entrance (#1105, D303); the 112 px lead-in, the bank; the 112 px step with the YellowMob on it, the second step (#974); the low swarm of #1105 (its two tufts went to forest-gate: with them the slowest start took 20.0 s)
        return (l, me) -> { route.act(l, me); sword.answer(l, me); };
    }

    @Sweep
    @Test void burrowIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(14.90f, everyStart("forest-burrow", l -> burrowHero(l, 0, true), false, 17.57f), PIN_MARGIN), () -> assertEquals(15.70f, everyStart("forest-burrow", l -> burrowHero(l, 0, true), true, 18.37f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void burrowPassesFromStartZero() {
        assertAll(() -> assertEquals(15.22f, startZero("forest-burrow", l -> burrowHero(l, 0, true), false), PIN_MARGIN),
            () -> assertEquals(15.72f, startZero("forest-burrow", l -> burrowHero(l, 0, true), true), PIN_MARGIN));
    }

    @Sweep
    @Test void theBurrowKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> { for (int before = 4; before <= 36; before += 4) { float off = before; assertEquals(0, goodOfSample("forest-burrow", l -> burrowHero(l, off, true)), "the vine jumped from " + off + " px short of it: down on the beetle"); } },
            () -> assertEquals(0, goodOfSample("forest-burrow", l -> burrowHero(l, 0, false)), "the vine tripped and run on"));
    }

    /** Each new answer of #1105 (D303) left out, the rest of the route as it is: the leap over the two roots, the jump over the low swarm; in both settings of the longer-warnings assist, the swarm flying as shipped. */
    @Sweep
    @Test void aDangerLeftOutIsNotWalkedThrough() {
        assertAll(
            () -> unanswered("forest-burrow", BURROW + 120, l -> burrowHero(l, 0, true), 0, 0),
            () -> unanswered("forest-burrow", BURROW + 1160, l -> burrowHero(l, 0, true), 0, 0));
    }

    /** What a death at the new dangers costs (D105): the route without its answer to the low swarm dies there this long after setting off. */
    @Sweep
    @Test void aDeathAtTheNewDangersIsPinned() {
        assertAll(
            () -> lateDeath("forest-burrow", BURROW + 1160, l -> burrowHero(l, 0, true), 13.95f, 14.02f));
    }

    /** The entrance is safe: a hero who stands at the start for 25 s is never hurt. */
    @Test void theEntranceIsSafe() { entrancesAreSafe("forest-burrow"); }

    @Test void noJumpAcrossTheBurrowsPitEntersItsPortal() {
        Level level = room("forest-burrow");
        level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
        for (float x = BURROW + 472; x <= BURROW + 672; x += 2) {
            level.resetCurrentRoom(fresh());
            level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
            assertFalse(entersThePortal(level, BURROW + 452, 272, x, true), "a jump from the bank at " + x);
        }
        level.resetCurrentRoom(fresh());
        level.player.position.set(BURROW + 1032 - HeroBody.CENTRE, 240 - HeroBody.FEET);   // the control: standing on the ledge he is in it
        boolean in = false;
        for (int f = 0; f < 10; f++) { h.held.clear(); h.pressed.clear(); level.update(STEP); in |= level.atDecoy(); }
        assertTrue(in, level.currentRoomName() + " " + level.player.position + " " + level.player.canLeaveRoom() + " " + level.roomLayout.decoyNamed(CAVE).rect());
    }
}
