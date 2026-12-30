package com.donutprofit;

import java.util.List;
import java.util.OptionalDouble;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Works out what your own order cost. The chat message ("You ordered 1 Block of
 * Netherite") has no price, so it is read from the item in "Your Orders".
 * No Minecraft code in here.
 */
final class Orders {
    /** DonutSMP adds 2% on top of the price when you place an order. */
    private static final double TAX = 1.02;
    private static final Pattern PLACED =
            Pattern.compile("you ordered (\\d[\\d,]*(?:\\.\\d+)?[kmbt]?) (.+?)[.!]?");
    private static final Pattern REQUESTED =
            Pattern.compile("(\\d[\\d,]*(?:\\.\\d+)?[kmbt]?) requested");
    private static final Pattern EACH =
            Pattern.compile("\\$ ?(\\d[\\d,]*(?:\\.\\d+)?[kmbt]?) each");

    record Order(double count, String item) {}

    private Orders() {}

    /** The order in a "You ordered ..." chat line, or null. */
    static Order placed(String message) {
        Matcher m = PLACED.matcher(clean(message));
        if (!m.matches()) return null;
        return new Order(Money.parse(m.group(1)).orElse(0), singular(m.group(2)));
    }

    /**
     * The cost of the order if this item is it. The first line is the item's name,
     * the rest are the grey lines under it.
     */
    static OptionalDouble cost(Order order, List<String> lines) {
        if (lines.isEmpty() || !singular(clean(lines.get(0))).equals(order.item())) {
            return OptionalDouble.empty();
        }
        double count = -1;
        double price = -1;
        for (String line : lines) {
            String s = clean(line);
            Matcher r = REQUESTED.matcher(s);
            if (r.matches()) count = Money.parse(r.group(1)).orElse(-1);
            Matcher e = EACH.matcher(s);
            if (e.matches()) price = Money.parse(e.group(1)).orElse(-1);
        }
        if (price < 0 || count != order.count()) return OptionalDouble.empty();
        return OptionalDouble.of(count * price * TAX);
    }

    private static String clean(String line) {
        return Money.plain(line).replaceAll("\\s+", " ").trim();
    }

    /** "blocks of netherite" and "block of netherite" should match. */
    private static String singular(String name) {
        StringBuilder out = new StringBuilder();
        for (String word : name.split(" ")) {
            if (word.matches(".*(ch|sh|x|o)es")) word = word.substring(0, word.length() - 2);
            else if (word.endsWith("s")) word = word.substring(0, word.length() - 1);
            out.append(word).append(' ');
        }
        return out.toString().trim();
    }
}
