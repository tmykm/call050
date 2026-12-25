package jp.local.call050;

public final class NumberRuleTest {
    public static void main(String[] args) {
        expect(true, "05012345678");
        expect(true, "050-1234-5678");
        expect(true, "+815012345678");
        expect(true, "+81 (50) 1234-5678");
        expect(true, "0081 50 1234-5678");
        expect(true, "050\u00A01234\u30005678");

        expect(false, "090-0501-2345");
        expect(false, "03-5050-5050");
        expect(false, "0800-050-1234");
        expect(false, "+505012345678");
        expect(false, "+819012345678");
        expect(false, "+8105012345678");
        expect(false, "050");
        expect(false, "0501234567");
        expect(false, "050123456789");
        expect(false, "05012345678,123");
        expect(false, "05012345678#");
        expect(false, "anonymous");
        expect(false, "");
        expect(false, null);

        expectInternational(true, "(+1) 202-555-0123", "+1");
        expectInternational(true, "001 416 555 0123", "+1");
        expectInternational(true, "＋１ 202-555-0123", "+1");
        expectInternational(true, "+44 20 7946 0958", "+1\n+44");
        expectInternational(true, "+12025550123", "+1202");
        expectInternational(false, "+14165550123", "+1202");
        expectInternational(false, "12025550123", "+1");
        expectInternational(false, "090-1202-5555", "+1");
        expectInternational(false, "+819012345678", "+1");
        expectInternational(false, "+12025550123", "");
        expectInternational(false, "+12025550123", "\n");
        expectInternational(false, "+12025550123,4", "+1");
        expectInternational(false, "+1", "+1");
        expectInternational(false, "+1234567890123456", "+1");
        expectInternational(false, null, "+1");

        expectPrefixes("+1\n+44\n+1202", " (+1) \r\n\n＋４４\n+1\n+1 202\n");
        expectPrefixes("", " \n\n");
        rejectPrefixes("+");
        rejectPrefixes("+0");
        rejectPrefixes("1");
        rejectPrefixes("--");
        rejectPrefixes("+1\n+44x");
        rejectPrefixes("+1234567890123456");
    }

    private static void expect(boolean expected, String input) {
        boolean actual = NumberRule.matches(input);
        if (actual != expected) {
            throw new AssertionError("Expected " + expected + " for " + input + ", got " + actual);
        }
    }

    private static void expectInternational(boolean expected, String number, String prefixes) {
        if (expected != NumberRule.matchesInternational(number, prefixes)) {
            throw new AssertionError("Unexpected match result for " + number + " / " + prefixes);
        }
    }

    private static void expectPrefixes(String expected, String input) {
        if (!expected.equals(NumberRule.normalizePrefixes(input))) {
            throw new AssertionError("Unexpected normalization for " + input);
        }
    }

    private static void rejectPrefixes(String input) {
        try {
            NumberRule.normalizePrefixes(input);
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError("Accepted an invalid prefix: " + input);
    }
}
