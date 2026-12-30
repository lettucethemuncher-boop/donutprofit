package com.donutprofit;

import java.util.List;
import java.util.OptionalDouble;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns DonutSMP's money messages into +/- amounts. No Minecraft code in here.
 * Every pattern must match the whole line, so a player typing
 * "Bob paid you $5" in chat (which shows as "name: ...") is not counted.
 */
final class Messages {
    private static final String AMT = "\\$ ?(?<n>\\d[\\d,]*(?:\\.\\d+)?)(?<s>[kmbt](?![a-z]))?";
    private static final String NAME = "[.*+]?[a-z0-9_]{1,16}";
    private static final String END = " ?[.!]?";

    private static final List<Pattern> EARNED = List.of(
            line(NAME + " bought your .+ for " + AMT + END),
            line("you sold .+ for " + AMT + END),
            line("you delivered .+ and (?:received|earned) " + AMT + END),
            line("you earned " + AMT + " from .+"),
            line("you were paid " + AMT + " by " + NAME + END),
            line(NAME + " (?:has )?paid you " + AMT + END),
            line("you (?:have )?received " + AMT + "(?: from .+)?" + END),
            line("\\+ ?" + AMT + " for killing .+"),
            line("\\+? ?" + AMT),
            // Order wording is not confirmed, so these are deliberately loose. They still
            // have to start with "you" or the amount, which player chat cannot do.
            line("you (?:have )?(?:delivered|sold|completed|filled) .*?" + AMT + ".*"),
            line("you (?:have )?(?:received|earned|got|made) " + AMT + " .*"),
            line("\\+? ?" + AMT + " (?:received )?(?:from|for) .*(?:order|deliver).*"));

    private static final List<Pattern> SPENT = List.of(
            line("you bought .+ for " + AMT + END),
            line("you (?:have )?(?:paid|sent) " + NAME + " " + AMT + END),
            line("you (?:have )?(?:paid|sent) " + AMT + " to " + NAME + END),
            line("you added " + AMT + " to .+ bounty" + END));

    private Messages() {}

    private static Pattern line(String regex) {
        return Pattern.compile(regex);
    }

    /** Positive for money earned, negative for money spent, empty if not recognised. */
    static OptionalDouble parse(String message) {
        String text = Money.plain(message).replaceAll("\\s+", " ").trim();
        OptionalDouble spent = match(SPENT, text);
        if (spent.isPresent()) return OptionalDouble.of(-spent.getAsDouble());
        return match(EARNED, text);
    }

    private static OptionalDouble match(List<Pattern> patterns, String text) {
        for (Pattern p : patterns) {
            Matcher m = p.matcher(text);
            if (m.matches()) {
                return OptionalDouble.of(Money.amount(m.group("n"), m.group("s")));
            }
        }
        return OptionalDouble.empty();
    }
}
