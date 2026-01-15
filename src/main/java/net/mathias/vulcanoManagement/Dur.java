package net.mathias.vulcanoManagement;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Dur {

    private static final Pattern P = Pattern.compile("(\\d+)(s|m|h|d|w)", Pattern.CASE_INSENSITIVE);

    public static long parse(String in) {
        if (in == null) return Long.MIN_VALUE;
        in = in.toLowerCase().replace(" ", "");
        if (in.equals("perm") || in.equals("perma") || in.equals("permanent")) return -1;

        Matcher m = P.matcher(in);
        long total = 0;
        boolean any = false;

        while (m.find()) {
            any = true;
            long v = Long.parseLong(m.group(1));
            String u = m.group(2);
            switch (u) {
                case "s": total += v * 1000L; break;
                case "m": total += v * 60_000L; break;
                case "h": total += v * 3_600_000L; break;
                case "d": total += v * 86_400_000L; break;
                case "w": total += v * 604_800_000L; break;
            }
        }
        return any ? total : Long.MIN_VALUE;
    }

    public static String fmt(long ms) {
        long s = ms / 1000L;
        long w = s / 604800; s %= 604800;
        long d = s / 86400;  s %= 86400;
        long h = s / 3600;   s %= 3600;
        long m = s / 60;     s %= 60;

        StringBuilder b = new StringBuilder();
        if (w > 0) b.append(w).append("w ");
        if (d > 0) b.append(d).append("d ");
        if (h > 0) b.append(h).append("h ");
        if (m > 0) b.append(m).append("m ");
        if (s > 0 || b.length() == 0) b.append(s).append("s");
        return b.toString().trim();
    }
}
