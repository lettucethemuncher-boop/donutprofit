package com.donutprofit;

/** Works out today's profit. Saved in the config file. No Minecraft code in here. */
final class Tracker {
    String day = "";
    String account = "";
    String source = ""; // "sidebar", or "" when not measuring against a balance
    double start;       // balance that profit is measured from
    double last;        // newest balance
    double adjust;      // added on top (manual edits, or carried over)

    /** Starts fresh when the date changes. */
    void checkDay(String today) {
        if (!today.equals(day)) {
            day = today;
            clear();
        }
    }

    void update(double balance, String from, String who, String today) {
        checkDay(today);
        if (!who.equals(account)) {
            if (!account.isEmpty()) clear(); // a different account
            account = who;
        }
        if (!from.equals(source)) {
            // First reading: keep the profit so far.
            adjust = profit();
            source = from;
            start = balance;
        }
        last = balance;
    }

    /** Adds one payment read from a message (negative for spending). */
    void add(double amount, String who, String today) {
        checkDay(today);
        if (!who.equals(account)) {
            if (!account.isEmpty()) clear(); // a different account
            account = who;
        }
        freeze();
        adjust += amount;
    }

    /** Keeps the profit but stops measuring against a balance. */
    void freeze() {
        adjust = profit();
        source = "";
        start = 0;
        last = 0;
    }

    double profit() {
        return (source.isEmpty() ? 0 : last - start) + adjust;
    }

    void set(double profit, String today) {
        checkDay(today);
        adjust = profit - (source.isEmpty() ? 0 : last - start);
    }

    void reset(String today) {
        checkDay(today);
        start = last;
        adjust = 0;
    }

    private void clear() {
        source = "";
        start = 0;
        last = 0;
        adjust = 0;
    }
}
