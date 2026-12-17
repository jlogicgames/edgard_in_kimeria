package com.jlogicsoftware.kimeria.testsupport;

/** What a scripted hero who watches a flyer (or a lift) sees: where it is and which way it goes, hence where it will be. */
public final class Watch {
    private float last = Float.NaN;
    private float now, way;

    public void see(float at) { if (!Float.isNaN(last) && at != last) way = Math.signum(at - last); last = now = at; }

    /** Where it was last seen. */
    public float now() { return now; }

    /** The sign of its last move: 0 before it has moved. */
    public float way() { return way; }

    /** Where it is {@code seconds} from now, on its line {@code lo} to {@code hi} at {@code speed}, turning at each end. */
    public float in(float seconds, float speed, float lo, float hi) {
        float at = now + way * speed * seconds;
        while (at > hi || at < lo) at = at > hi ? 2 * hi - at : 2 * lo - at;
        return at;
    }
}
