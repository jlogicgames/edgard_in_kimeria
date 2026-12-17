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
        assertEquals(5, j[0], "jumps of the mastered route (D271)");
        assertEquals(2, j[1], "the chain of required jumps beside a threat (D271)");
    }

    // -- forest-burrow --

    private static final float BURROW = RoomEdge.x("forest-2", "forest-burrow"), VINE = BURROW + 188, BANK = BURROW + 416;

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
        Step jumpVine = trip ? (l, me) -> true : hop(VINE - takeOff, BURROW + 1000);
        Step onBank = (l, me) -> {
            if (right(me) >= BURROW + 570) return true;
            if (ScriptedAnswers.gobClose(l, snail)) jump();
            walk(true);
            return false;
        };
        Hero route = script(jumpVine, past, hop(BANK - 14, BANK + 100), hop(BURROW + 526, BURROW + 560), onBank, hop(BURROW + 602, BURROW + 720), walkTo(BURROW + 764),
            hop(BURROW + 764, BURROW + 860), hop(BURROW + 876, BURROW + 916), walkTo(BURROW + 1152)); // the 112 px lead-in, the bank; the 112 px step with the YellowMob on it, the second step (#974)
        return (l, me) -> { route.act(l, me); sword.answer(l, me); };
    }

    @Sweep
    @Test void burrowIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(13.08f, everyStart("forest-burrow", l -> burrowHero(l, 0, true), false, 13.08f), PIN_MARGIN), () -> assertEquals(13.92f, everyStart("forest-burrow", l -> burrowHero(l, 0, true), true, 13.92f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void burrowPassesFromStartZero() {
        assertAll(() -> assertEquals(13.08f, startZero("forest-burrow", l -> burrowHero(l, 0, true), false), PIN_MARGIN),
            () -> assertEquals(13.92f, startZero("forest-burrow", l -> burrowHero(l, 0, true), true), PIN_MARGIN));
    }

    @Sweep
    @Test void theBurrowKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> { for (int before = 4; before <= 36; before += 4) { float off = before; assertEquals(0, goodOfSample("forest-burrow", l -> burrowHero(l, off, true)), "the vine jumped from " + off + " px short of it: down on the beetle"); } },
            () -> assertEquals(0, goodOfSample("forest-burrow", l -> burrowHero(l, 0, false)), "the vine tripped and run on"));
    }

    /** The entrance is safe: a hero who stands at the start for 25 s is never hurt. */
    @Test void theEntranceIsSafe() { entrancesAreSafe("forest-burrow"); }

    @Test void noJumpAcrossTheBurrowsPitEntersItsPortal() {
        Level level = room("forest-burrow");
        level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
        for (float x = BURROW + 456; x <= BURROW + 656; x += 2) {
            level.resetCurrentRoom(fresh());
            level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
            assertFalse(entersThePortal(level, BURROW + 436, 272, x, true), "a jump from the bank at " + x);
        }
        level.resetCurrentRoom(fresh());
        level.player.position.set(BURROW + 1016 - HeroBody.CENTRE, 240 - HeroBody.FEET);   // the control: standing on the ledge he is in it
        boolean in = false;
        for (int f = 0; f < 10; f++) { h.held.clear(); h.pressed.clear(); level.update(STEP); in |= level.atDecoy(); }
        assertTrue(in, level.currentRoomName() + " " + level.player.position + " " + level.player.canLeaveRoom() + " " + level.roomLayout.decoyNamed(CAVE).rect());
    }
}
