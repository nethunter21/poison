package gg.xx.crystal.feature;

import java.util.ArrayDeque;

/** Click / crystal counters for the HUD (display only: nothing is ever clicked or placed for you). */
public final class Stats {
    private static final ArrayDeque<Long> LEFT = new ArrayDeque<>(), RIGHT = new ArrayDeque<>(), PLACE = new ArrayDeque<>(), BREAK = new ArrayDeque<>();
    public static boolean leftDown, rightDown;

    public static synchronized void click(int button, boolean down) {
        if (button == 0) leftDown = down;
        if (button == 1) rightDown = down;
        if (!down) return;
        if (button == 0) LEFT.add(System.currentTimeMillis());
        if (button == 1) RIGHT.add(System.currentTimeMillis());
    }
    public static synchronized void placed() { PLACE.add(System.currentTimeMillis()); }
    public static synchronized void broke() { BREAK.add(System.currentTimeMillis()); }

    public static synchronized int left() { return n(LEFT); }
    public static synchronized int right() { return n(RIGHT); }
    public static synchronized int places() { return n(PLACE); }
    public static synchronized int breaks() { return n(BREAK); }

    private static int n(ArrayDeque<Long> q) {
        long cut = System.currentTimeMillis() - 1000;
        while (!q.isEmpty() && q.peekFirst() < cut) q.pollFirst();
        return q.size();
    }

    private Stats() {}
}
