package jp.local.call050;

import java.text.Normalizer;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Pattern;

final class NumberRule {
    private static final Pattern SEPARATORS = Pattern.compile("[\\s()\\-\u00A0\u3000]");
    private static final Pattern JAPANESE_050 = Pattern.compile("(?:050|\\+8150|008150)[0-9]{8}");
    private static final Pattern INTERNATIONAL_NUMBER = Pattern.compile("\\+[1-9][0-9]{1,14}");
    private static final Pattern PREFIX = Pattern.compile("\\+[1-9][0-9]{0,14}");

    private NumberRule() {}

    static boolean matches(String number) {
        if (number == null) {
            return false;
        }
        return JAPANESE_050.matcher(compact(number)).matches();
    }

    static boolean matchesInternational(String number, String prefixes) {
        if (number == null || prefixes.isEmpty()) {
            return false;
        }
        String international = compact(number);
        if (international.startsWith("00")) {
            international = "+" + international.substring(2);
        }
        if (!INTERNATIONAL_NUMBER.matcher(international).matches()) {
            return false;
        }
        for (String prefix : prefixes.split("\n")) {
            if (PREFIX.matcher(prefix).matches() && international.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    static String normalizePrefixes(String input) {
        Set<String> prefixes = new LinkedHashSet<>();
        String[] lines = input.split("\\R");
        for (int i = 0; i < lines.length; i++) {
            if (Normalizer.normalize(lines[i], Normalizer.Form.NFKC).trim().isEmpty()) {
                continue;
            }
            String prefix = compact(lines[i]);
            if (!PREFIX.matcher(prefix).matches()) {
                throw new IllegalArgumentException((i + 1) + "行目は「+1」のように入力してください。");
            }
            prefixes.add(prefix);
        }
        return String.join("\n", prefixes);
    }

    private static String compact(String text) {
        String normalized = Normalizer.normalize(text, Normalizer.Form.NFKC);
        return SEPARATORS.matcher(normalized).replaceAll("");
    }
}
