package com.jlogicsoftware.kimeria.ui;

import com.jlogicsoftware.kimeria.localization.Language;
import com.jlogicsoftware.kimeria.localization.Msg;
import java.util.ArrayList;
import java.util.List;

/**
 * Dialogue timeline; input edges and rendering are supplied by the host. A line too long for one leaf is cut into pages by a
 * blank line in its catalog text (D217): the translator's breaks, never the font's. Each page is revealed and left like a line.
 */
public final class HealerDialogue {
    public enum Choice {
        RETURN, BREW, FIGHT, CONTINUE,
        /** The healer's fireballs (D304): paid for in coins alone, beside the elixir's own choice. */
        FIREBALLS,
        /** After repeated deaths in the boss fight (#763): back to the forest to gather what is missing; or stay in the fight. */
        GATHER, FIGHT_ON
    }
    /** The screen's opening (D78): the frame unfolds and the thread draws in; letters start after it, gameplay waits as before. */
    public static final float OPEN_SECONDS = 0.3f;
    /**
     * How long the choices take no answer after they appear (D217). A confirm or a tap on a choice meanwhile starts the wait again,
     * so presses that were turning the pages never answer, however long they go on.
     */
    public static final float CHOICE_SETTLE_SECONDS = 0.6f;
    /** The line that ties the silver thread (#495) draws it from Edgard's wrist to the healer over this long. */
    public static final float THREAD_TIE_SECONDS = 1.2f;
    private static final float LETTERS_PER_SECOND = 38f;
    // Constant lists: the view asks for the choices every frame.
    private static final List<Choice> NO_CHOICES = List.of(), FIGHT_ONLY = List.of(Choice.FIGHT),
        RETURN_OR_FIGHT = List.of(Choice.RETURN, Choice.FIGHT),
        GATHER_OR_FIGHT_ON = List.of(Choice.GATHER, Choice.FIGHT_ON),
        BREW_OR_FIREBALLS = List.of(Choice.BREW, Choice.FIREBALLS), BREW_OR_FIGHT = List.of(Choice.BREW, Choice.FIGHT), FIREBALLS_OR_FIGHT = List.of(Choice.FIREBALLS, Choice.FIGHT),
        RETURN_FIREBALLS_FIGHT = List.of(Choice.RETURN, Choice.FIREBALLS, Choice.FIGHT);
    private final List<Msg> lines;
    private final boolean eligible, paid;
    /** The healer's fireballs are on offer (D304): the hero can pay and has not bought them. Goes false when he buys them in this very conversation. */
    private boolean fireballsOffered;
    /** The meeting went on after the hero bought the fireballs in it: the elixir, if he can still pay for it, is then a choice beside the fight, not automatic (D304). */
    private boolean resumed;
    /** The index of the line that ties the thread (the first-death line), {@link #NO_THREAD} when none is tied here, or -1: the thread is there from the opening (the first death was told earlier). */
    private final int threadLine;
    /** A {@code threadLine} past every line: the silver thread is not drawn at all (the first death has not been told yet, #773). */
    private static final int NO_THREAD = Integer.MAX_VALUE;
    /** The index of {@link Msg#HEALER_TALE_THREAD_BOSS} in a pre-boss meeting: after the greeting and Edgard's reply. */
    private static final int THREAD_BOSS_LINE = 2;
    /** The most lines a pre-boss meeting has: greeting, reply, the thread, the ingredient or payment line, the fireballs, the offer. */
    private static final int LONGEST_MEETING = 6;
    /** Set by the pre-boss constructor when this meeting carries {@link Msg#HEALER_TALE_THREAD_BOSS}. */
    private final boolean tiesThread;
    /** Back (#797) and a line already read show whole at once: the letters and the line clock stand where a finished line would. */
    private static final float REVEALED = Float.MAX_VALUE, SETTLED_SECONDS = 10f;
    /** What cuts a line's text into pages. */
    private static final String PAGE_BREAK = "\n\n";
    private int line, page, selected;
    /** The furthest page reached (line, page): stepping back and forward again passes only pages already read, and shows them whole. */
    private int furthest, furthestPage;
    private float characters;
    /** Seconds since the dialogue opened (capped at the opening) and since the current line's letters began; paused time does not count. */
    private float opened, lineTime, time;
    /** Seconds the choices still take no answer; see {@link #CHOICE_SETTLE_SECONDS}. */
    private float settling;
    private boolean choosing, finished;
    /** Instant text (#342): every line is whole from its first frame; read live, so the setting applies at once. */
    private boolean instantText;
    private final boolean postVictory;
    /** Scripted scenes (no checklist, no choices) finish with {@link Choice#CONTINUE}. */
    private final Kind kind;

    /** Which conversation this is; the scripted ones carry no checklist and end in {@link Choice#CONTINUE}, except {@code BOSS_RETRY}, which ends in a choice. */
    public enum Kind {
        PRE_BOSS("healer"), VICTORY("victory"), TALE_FAIRY("fairy"), TALE_WITCH("witch"), TALE_FIRE("fire"), TALE_DEN("den"), TALE_TABLET("tablet"),
        TUTORIAL_END("farewell"), FIRST_DEATH("first-death"), BOSS_RETRY("retry");

        /** The scene's name in its location code ({@link RoomLabel#scene}, #1222); each kind has its own. */
        private final String code;

        Kind(String code) { this.code = code; }
    }
    /** The name of the pre-boss meeting's second scene, after the payment. */
    private static final String PAID_CODE = "healer-paid";

    /**
     * @param threadLine the line that ties the silver thread, {@link #NO_THREAD} for a scene told before the first death
     *                   (no thread yet), or -1 for a scene with the thread already whole
     */
    private HealerDialogue(Kind kind, List<Msg> lines, int threadLine) {
        eligible = paid = false;
        this.kind = kind;
        postVictory = kind == Kind.VICTORY;
        this.lines = lines;
        this.threadLine = threadLine;
        tiesThread = false;
    }

    /** A scripted scene that is not the first-death line: no thread before the first death was told, the whole thread after. */
    private static HealerDialogue told(Kind kind, Msg line, boolean firstDeathTold) {
        return new HealerDialogue(kind, List.of(line), firstDeathTold ? -1 : NO_THREAD);
    }

    /** The scene after the boss; the thread is drawn only if the first death has been told (a player who never died sees none, D188). */
    public static HealerDialogue afterVictory(boolean firstDeathTold) {
        return new HealerDialogue(Kind.VICTORY, List.of(Msg.HEALER_VICTORY, Msg.EDGARD_DARKNESS, Msg.HEALER_GUIDE), firstDeathTold ? -1 : NO_THREAD);
    }

    /**
     * The first short tale (#773), told at the start of forest-0: the fairy. {@code firstDeathTold} says whether the silver
     * thread is already tied (it is not at a New Game start, so none is drawn).
     */
    public static HealerDialogue taleFairy(boolean firstDeathTold) { return told(Kind.TALE_FAIRY, Msg.HEALER_TALE_FAIRY, firstDeathTold); }

    /** The witch's gifts, told on entering the trap course of forest-1 (#773). */
    public static HealerDialogue taleWitch(boolean firstDeathTold) { return told(Kind.TALE_WITCH, Msg.HEALER_TALE_WITCH, firstDeathTold); }

    /** The healer's own fire, told on entering the route room of forest-1 (#773). */
    public static HealerDialogue taleFire(boolean firstDeathTold) { return told(Kind.TALE_FIRE, Msg.HEALER_TALE_FIREGIFT, firstDeathTold); }

    /** The wolf dens' pits, told on entering forest-teeth, the first room of forest-3 with one (#995). It names no page and no treasure: the player is to find out. */
    public static HealerDialogue taleDen(boolean firstDeathTold) { return told(Kind.TALE_DEN, Msg.HEALER_TALE_DEN, firstDeathTold); }

    /** The healer's tablet, told on entering forest-flight, the room before the guardian (#994, D308): the witch broke it in four, the guardian keeps a piece. */
    public static HealerDialogue taleTablet(boolean firstDeathTold) { return told(Kind.TALE_TABLET, Msg.HEALER_TALE_TABLET, firstDeathTold); }

    /** The praise and parting blessing at the end of forest-0 (D41); the thread is drawn only if the first death has been told. */
    public static HealerDialogue tutorialEnd(boolean firstDeathTold) {
        return new HealerDialogue(Kind.TUTORIAL_END, List.of(Msg.HEALER_TALE_PRAISE, Msg.EDGARD_TALE_READY,
            Msg.HEALER_TALE_HEROES, Msg.HEALER_TALE_BLESSING), firstDeathTold ? -1 : NO_THREAD);
    }

    /** The healer's one line after the first death of a New Game run: he drew the silver thread (#341, D81). */
    public static HealerDialogue firstDeath() {
        return new HealerDialogue(Kind.FIRST_DEATH, List.of(Msg.HEALER_FIRST_DEATH), 0); // this line ties the thread (#773)
    }

    /**
     * The healer's offer after repeated deaths in the boss fight without the elixir (#763, D183): two healer lines, then the same
     * two-choice navigation as the pre-boss meeting ({@link Choice#GATHER} or {@link Choice#FIGHT_ON}). The thread is drawn
     * only if the first death has been told.
     */
    public static HealerDialogue bossRetry(boolean firstDeathTold) {
        return new HealerDialogue(Kind.BOSS_RETRY, List.of(Msg.HEALER_RETRY_WEAK, Msg.HEALER_RETRY_GATHER), firstDeathTold ? -1 : NO_THREAD);
    }

    /** The entries of {@link TaleSpreads} this scene tells, as a mask: what the book holds from the moment it opens (#1227, D328); 0 for a scene that is no page. */
    public int taleBits() {
        int bits = 0;
        for (Msg told : lines) if (TaleSpreads.entryOfLine(told) >= 0) bits |= TaleSpreads.bit(TaleSpreads.entryOfLine(told));
        return bits;
    }
    /** The leaf of the book the page on screen stands on, or -1 when its line is no page of the tale. */
    public int bookLeaf() { return TaleSpreads.leafOfLine(lines.get(line), page); }

    /** True for a pre-boss meeting that ties the thread on its own extra line: the host then marks the first death as told (saved at once). */
    public boolean tiesThread() { return tiesThread; }
    public boolean postVictory() { return postVictory; }
    public Kind kind() { return kind; }
    /** This scene's name in the location code under the book: the same on every page of it and in every language (#1222). */
    public String sceneCode() { return paid ? PAID_CODE : kind.code; }
    /** True for every conversation that is a fixed script with no checklist (they end in CONTINUE; the boss-retry offer ends in a choice). */
    public boolean scripted() { return kind != Kind.PRE_BOSS; }
    /** The recipe checklist belongs to the pre-boss meeting only. */
    public boolean showsChecklist() { return !scripted(); }

    /**
     * The pre-boss meeting. Until the first death was told the thread is not drawn; in the first meeting of a player who has
     * not died ({@code !firstDeathTold}, not {@code returning}, not {@code paid}) the healer ties it on an extra line after
     * Edgard's reply ({@link Msg#HEALER_TALE_THREAD_BOSS}, {@link #tiesThread}), and the thread is whole after it (#773, D188).
     */
    public HealerDialogue(boolean bat, boolean mushroom, boolean allCoins, boolean eligible, boolean paid, boolean returning, boolean firstDeathTold) {
        this(bat, mushroom, allCoins, eligible, paid, returning, firstDeathTold, false);
    }

    /**
     * As above, with the healer's fireballs (D304): {@code fireballs} says the hero can pay for them and has not. They are a choice of their own beside the
     * elixir's, and one new healer line ({@link Msg#HEALER_FIREBALLS}) leads to it: before the choice to go back or fight when the elixir is missing, after the
     * ready line when it can be brewed (the brewing is then a choice too, no longer automatic), and between the two lines of the paid scene.
     */
    public HealerDialogue(boolean bat, boolean mushroom, boolean allCoins, boolean eligible, boolean paid, boolean returning, boolean firstDeathTold, boolean fireballs) {
        this(bat, mushroom, allCoins, eligible, paid, returning, firstDeathTold, fireballs, false);
    }

    /**
     * As above; {@code resumed} is the same meeting going on after the hero bought the fireballs in it (D304): it opens at the line of what the coins left can still
     * do, with no greeting, no question and no thread again. Paid, the scene is the same as ever.
     */
    public HealerDialogue(boolean bat, boolean mushroom, boolean allCoins, boolean eligible, boolean paid, boolean returning, boolean firstDeathTold,
                          boolean fireballs, boolean resumed) {
        postVictory = false;
        fireballsOffered = fireballs;
        this.resumed = resumed;
        kind = Kind.PRE_BOSS;
        this.eligible = eligible;
        this.paid = paid;
        Msg greeting = returning ? Msg.HEALER_RETURN_GREETING : Msg.HEALER_GREETING;
        Msg response = returning ? Msg.HEALER_RETURN_CHECK : Msg.EDGARD_REPLY;
        tiesThread = !firstDeathTold && !paid && !returning && !resumed;
        ArrayList<Msg> told = new ArrayList<>(LONGEST_MEETING);
        if (paid) {
            told.add(Msg.HEALER_PAID);
            if (fireballs) told.add(Msg.HEALER_FIREBALLS);
            told.add(Msg.HEALER_LOCK);
        } else {
            if (!resumed) {
                told.add(greeting);
                told.add(response);
            }
            if (tiesThread) told.add(Msg.HEALER_TALE_THREAD_BOSS); // the thread draws in on it (THREAD_BOSS_LINE)
            if (eligible) {
                told.add(Msg.HEALER_READY);
                if (fireballs) told.add(Msg.HEALER_FIREBALLS);
            } else {
                told.add(!bat || !mushroom ? (allCoins ? Msg.HEALER_INGREDIENTS : Msg.HEALER_BOTH) : !allCoins ? Msg.HEALER_PAYMENT : Msg.HEALER_READY);
                if (fireballs) told.add(Msg.HEALER_FIREBALLS);
                told.add(Msg.HEALER_OFFER);
            }
        }
        lines = List.copyOf(told);
        // No dialogue shows the thread before it is tied (D188, #773): here on the extra line, else at the first-death line.
        threadLine = tiesThread ? THREAD_BOSS_LINE : firstDeathTold ? -1 : NO_THREAD;
    }

    public void update(float dt) {
        float step = Math.max(0, dt);
        time += step;
        if (opened < OPEN_SECONDS) {
            float rest = opened + step - OPEN_SECONDS;
            opened = Math.min(OPEN_SECONDS, opened + step);
            step = Math.max(0, rest);
        }
        lineTime += step;
        settling = Math.max(0f, settling - step);
        if (!choosing) characters += step * LETTERS_PER_SECOND;
    }
    /** 0 when the screen opens, 1 once the frame, the thread and the box are whole (after {@link #OPEN_SECONDS}). */
    public float openProgress() { return opened / OPEN_SECONDS; }
    /** Seconds the current line has been on screen after the opening. */
    public float lineTime() { return lineTime; }
    /**
     * How much of the silver thread is tied, 0 to 1 from Edgard's wrist (#495, #773): the first-death line draws it over
     * {@link #THREAD_TIE_SECONDS} (at once with instant text), and so does the thread line of the first pre-boss meeting; every other conversation has none until that line has
     * been told and the whole thread after.
     */
    public float threadTied() {
        if (line > threadLine || line != threadLine && furthest >= threadLine) return 1f; // once tied it stays tied when stepping back (#797)
        if (line < threadLine) return 0f;
        return instantText ? 1f : Math.min(1f, lineTime / THREAD_TIE_SECONDS);
    }
    /** Seconds the dialogue has run, paused time excluded (drives the fairy's flight and hover and the paid hand-over). */
    public float time() { return time; }
    /** The line on screen now. */
    public Msg currentLine() { return lines.get(line); }
    public void setInstantText(boolean instant) { instantText = instant; }
    public boolean instantText() { return instantText; }
    /** Which page of the line is on screen, from 0 (a language switch can leave it past the last; the text then clamps). */
    public int page() { return page; }
    /** How many pages the line has in {@code language}. Allocation free, as are {@link #pageStart} and {@link #pageEnd}. */
    public int pageCount(Language language) {
        String all = completeText(language);
        int count = 1;
        for (int at = all.indexOf(PAGE_BREAK); at >= 0; at = all.indexOf(PAGE_BREAK, at + PAGE_BREAK.length())) count++;
        return count;
    }
    /** Where the page on screen starts in {@link #completeText}. */
    public int pageStart(Language language) {
        String all = completeText(language);
        int start = 0;
        for (int i = 0; i < page; i++) {
            int next = all.indexOf(PAGE_BREAK, start);
            if (next < 0) break;
            start = next + PAGE_BREAK.length();
        }
        return start;
    }
    /** One past the last character of the page on screen. */
    public int pageEnd(Language language) {
        int end = completeText(language).indexOf(PAGE_BREAK, pageStart(language));
        return end < 0 ? completeText(language).length() : end;
    }
    private int pageLength(Language language) { return pageEnd(language) - pageStart(language); }
    /** How many letters of the page show now; the per-frame renderer asks this instead of {@link #text}, which builds a substring. */
    public int visibleCharacters(Language language) {
        int length = pageLength(language);
        return instantText ? length : Math.min(length, (int) characters);
    }
    /** The letters on screen now. */
    public String text(Language language) {
        int start = pageStart(language);
        return completeText(language).substring(start, start + visibleCharacters(language));
    }
    public boolean fullyRevealed(Language language) { return instantText || characters >= pageLength(language); }
    public String completeText(Language language) { return lines.get(line).t(language); }
    public boolean edgardSpeaking() { return lines.get(line).name().startsWith("EDGARD_"); }
    public boolean choosing() { return choosing; }
    /** True once the choices are on screen and take an answer. */
    public boolean choicesReady() { return choosing && settling <= 0f; }
    public boolean paid() { return paid; }
    public int selected() { return selected; }
    public void select(int index) { if (index >= 0 && index < choices().size()) selected = index; }
    public List<Choice> choices() {
        if (kind == Kind.BOSS_RETRY) return GATHER_OR_FIGHT_ON;
        if (scripted()) return NO_CHOICES;
        if (paid) return fireballsOffered ? FIREBALLS_OR_FIGHT : FIGHT_ONLY;
        if (eligible) return fireballsOffered ? BREW_OR_FIREBALLS : resumed ? BREW_OR_FIGHT : NO_CHOICES; // with nothing else to buy the brewing is automatic
        return fireballsOffered ? RETURN_FIREBALLS_FIGHT : RETURN_OR_FIGHT;
    }

    /**
     * The hero has just paid for the fireballs in a paid scene (D304): the offer is gone and the choices with it, the scene stays where it is (the hand-over
     * is not played again), and the choices take no answer for the settling time again, so that the press that bought cannot also start the fight.
     */
    public void boughtFireballs() {
        fireballsOffered = false;
        selected = 0;
        if (choosing) settling = CHOICE_SETTLE_SECONDS;
    }

    /** The fireballs are still on offer in this conversation. */
    public boolean fireballsOffered() { return fireballsOffered; }
    public void move(int direction) { selected = Math.floorMod(selected + direction, choices().size()); }
    /**
     * Navigation consumes the event; opening choices never also activates one. Nothing is taken while the screen opens
     * (D78): the view shows no text before {@link #OPEN_SECONDS}, so a press then would act on a line nobody has seen.
     */
    public Choice interact(Language language, boolean freshAdvance, int navigation, boolean confirm, int clicked) {
        return interact(language, freshAdvance, navigation, confirm, clicked, false);
    }

    /**
     * As above, with the Back press (#797: Backspace, the pad's B, a tap on the lower left). A Back press never also advances;
     * it is spent without effect on the first page, at the choices (even when its button also confirms) and once the conversation is finished.
     */
    public Choice interact(Language language, boolean freshAdvance, int navigation, boolean confirm, int clicked, boolean back) {
        if (opened < OPEN_SECONDS) return null;
        if (!choosing) {
            if (back) { back(language); return null; }
            return freshAdvance ? advance(language) : null;
        }
        if (navigation != 0) { move(navigation); return null; }
        if (back) return null; // spent: Back never chooses, even when the same press (the pad's B) also reads as an action button
        boolean tapped = clicked >= 0 && clicked < choices().size();
        if (!tapped && !confirm) return null;
        if (settling > 0f) { settling = CHOICE_SETTLE_SECONDS; return null; }
        if (tapped) select(clicked);
        return choices().get(selected);
    }

    /** True when {@link #back} would act: past the opening, not on the first page, not at the choices, not finished. */
    public boolean canGoBack() { return opened >= OPEN_SECONDS && !choosing && !finished && (line > 0 || page > 0); }

    /**
     * Shows the previous page of this conversation (#797), whole and settled: no letters typed again, no thread draw-in, and the
     * thread stays as tied. False and nothing changes on the first page, across a choice and after the conversation has finished.
     */
    public boolean back(Language language) {
        if (!canGoBack()) return false;
        if (page > 0) page = Math.min(page, pageCount(language) - 1) - 1;
        else {
            line--;
            page = pageCount(language) - 1;
        }
        characters = REVEALED;
        lineTime = SETTLED_SECONDS;
        return true;
    }

    public Choice advance(Language language) {
        if (choosing || finished) return null;
        int length = pageLength(language);
        if (!instantText && characters < length) { characters = length; return null; }
        if (page + 1 < pageCount(language)) turnTo(line, page + 1); // the same line goes on: its clock runs, the thread keeps drawing
        else if (line + 1 < lines.size()) lineTime = turnTo(line + 1, 0) ? SETTLED_SECONDS : 0;
        else if (kind == Kind.BOSS_RETRY) offerChoices();
        else if (scripted()) { finished = true; return Choice.CONTINUE; }
        else if (eligible && !paid && !fireballsOffered && !resumed) return Choice.BREW;
        else offerChoices();
        return null;
    }

    private void offerChoices() {
        choosing = true;
        settling = CHOICE_SETTLE_SECONDS;
    }

    /** Puts a page on screen; one read before is not typed again. True when it was read before. */
    private boolean turnTo(int nextLine, int nextPage) {
        boolean read = nextLine < furthest || nextLine == furthest && nextPage <= furthestPage;
        if (!read) {
            furthest = nextLine;
            furthestPage = nextPage;
        }
        line = nextLine;
        page = nextPage;
        characters = read ? REVEALED : 0;
        return read;
    }
}
