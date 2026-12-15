package com.jlogicsoftware.kimeria.testsupport;

/**
 * The escalators room at the end of the map (#973, D271, D272): room x 12928, 1072 px wide, floor top y 304. After the lever's wall (room x 480) the floor
 * is level and carries three 32 px ledges (tops y 272): ledge 1 (room x 544-592), ledge 2 (x 768-928) with the exploding stump on it (x 848-864, 80 px
 * of ledge to its left and 64 to its right), ledge 3 (x 976-1024), a RedMob on the floor between the first two (x 656, reach to x 704) and the exit at x 1046. The numbers
 * below are the scripted hero's, one script for the room's route tests, {@code RoomReplayTest} and the allocation budget: he holds D and jumps, with a fresh
 * press, the first time he stands on the ground with the box's left edge (the body box's x minus {@link HeroBody#LEFT}) at or past {@link #JUMPS}[i].
 * A take-off is written as the body's right edge before the face it jumps (body right edge = box x + 31): 48 px before ledge 1 and ledge 2 (a jump is
 * about 100 px long, so he lands on the ledge top 52 to 8 px past the face) and 16 px before the stump's face. Ledge 2 ends at room x 928 and ledge 3 stands at
 * x 976: the 48 px between them are floor, so the scripted hero walks off ledge 2's end, drops into the gap and climbs ledge 3 from the floor ({@link #LEDGE_3_TAKE_OFF}
 * px short of its face: his box is past the threshold only once he is down, not while his body still rests on ledge 2). A jump from ledge 2's end flies over ledge 3
 * and is not the scripted route.
 */
public final class EscalatorStretch {
    public static final float ROOM_X = RoomEdge.x("forest-1", "forest-1-escalators"), FLOOR = 304, LEDGE_TOP = 272;
    public static final float LEDGE_1 = ROOM_X + 544, LEDGE_2 = ROOM_X + 768, STUMP = ROOM_X + 848, LEDGE_3 = ROOM_X + 976, MOB = ROOM_X + 656, EXIT = ROOM_X + 1046;
    public static final float LEDGE_1_TAKE_OFF = 48, LEDGE_2_TAKE_OFF = 48, STUMP_TAKE_OFF = 16, LEDGE_3_TAKE_OFF = 4, BODY_RIGHT = 31;
    /** The box x at which each jump is pressed: the log (room x 125), the step block (260), ledge 1, ledge 2, the stump, ledge 3. */
    public static final float[] JUMPS = {ROOM_X + 125, ROOM_X + 260, LEDGE_1 - LEDGE_1_TAKE_OFF - BODY_RIGHT, LEDGE_2 - LEDGE_2_TAKE_OFF - BODY_RIGHT,
        STUMP - STUMP_TAKE_OFF - BODY_RIGHT, LEDGE_3 - LEDGE_3_TAKE_OFF - BODY_RIGHT};

    private EscalatorStretch() {}
}
