package com.donutprofit;

import java.util.List;
import java.util.Locale;
import java.util.OptionalDouble;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reading and writing money amounts. No Minecraft code in here. */
final class Money {
    private static final Pattern TYPED = Pattern.compile(
            "([+-])?\\$?([+-])?(\\d+(?:\\.\\d+)?|\\.\\d+)([kmbt])?");
    private static final Pattern IN_LINE = Pattern.compile(
            "(\\d[\\d,]*(?:\\.\\d+)?)\\s*([kmbt](?![a-z]))?");

    // Some servers write sidebar words in "small capitals". Same order as a-z.
    private static final String SMALL_CAPS =
            "\u1d00\u0299\u1d04\u1d05\u1d07\ua730\u0262\u029c\u026a\u1d0a\u1d0b\u029f\u1d0d"
            + "\u0274\u1d0f\u1d18\u01eb\u0280\ua731\u1d1b\u1d1c\u1d20\u1d21x\u028f\u1d22";

    private Money() {}

    /** Reads things like "19", "-500", "+$2.5k" or "1,200,000". */
    static OptionalDouble parse(String text) {
        String s = text.toLowerCase(Locale.ROOT).replace(",", "").replace(" ", "");
        Matcher m = TYPED.matcher(s);
        if (!m.matches()) return OptionalDouble.empty();
        boolean negative = "-".equals(m.group(1)) || "-".equals(m.group(2));
        double value = Double.parseDouble(m.group(3)) * multiplier(m.group(4));
        return OptionalDouble.of(negative ? -value : value);
    }

    /** Finds your balance in the sidebar lines. */
    static OptionalDouble fromSidebar(List<String> lines) {
        for (String line : lines) {
            String s = plain(line);
            int at = s.indexOf("money");
            if (at < 0) continue;
            Matcher m = IN_LINE.matcher(s.substring(at + 5));
            if (m.find()) return OptionalDouble.of(amount(m));
        }
        for (String line : lines) {
            String s = plain(line).trim();
            if (!s.startsWith("$")) continue;
            Matcher m = IN_LINE.matcher(s.substring(1).trim());
            if (m.lookingAt()) return OptionalDouble.of(amount(m));
        }
        return OptionalDouble.empty();
    }

    /** "+$19", "-$1,250" or, in short form, "+$1.25K". */
    static String format(double value, boolean shortForm) {
        long rounded = Math.round(value);
        String sign = rounded < 0 ? "-$" : "+$";
        long n = Math.abs(rounded);
        if (!shortForm || n < 1000) return sign + String.format(Locale.US, "%,d", n);

        String units = "KMBT";
        long size = 1000;
        int unit = 0;
        while (unit < units.length() - 1 && n / size >= 1000) {
            size *= 1000;
            unit++;
        }
        long hundredths = n / (size / 100);
        String number = String.format(Locale.US, "%d.%02d", hundredths / 100, hundredths % 100);
        number = number.replaceAll("\\.?0+$", "");
        return sign + number + units.charAt(unit);
    }

    private static double amount(Matcher m) {
        return amount(m.group(1), m.group(2));
    }

    static double amount(String number, String suffix) {
        return Double.parseDouble(number.replace(",", "")) * multiplier(suffix);
    }

    private static double multiplier(String suffix) {
        if (suffix == null) return 1;
        return switch (suffix) {
            case "k" -> 1e3;
            case "m" -> 1e6;
            case "b" -> 1e9;
            case "t" -> 1e12;
            default -> 1;
        };
    }

    /** Lower case, without colour codes or small capitals. */
    static String plain(String line) {
        String noCodes = line.replaceAll("\u00a7.", "");
        StringBuilder out = new StringBuilder(noCodes.length());
        for (int i = 0; i < noCodes.length(); i++) {
            char c = noCodes.charAt(i);
            int small = SMALL_CAPS.indexOf(c);
            out.append(small >= 0 ? (char) ('a' + small) : Character.toLowerCase(c));
        }
        return out.toString();
    }
}
