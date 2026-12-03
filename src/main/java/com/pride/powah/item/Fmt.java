package com.pride.powah.item;

import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextFormatting;

import java.util.List;

/** Powah's Util.numFormat / addCommas + the lollipop tooltip lines. Client side only (I18n). */
public final class Fmt {
    private Fmt() {}

    public static String commas(long v) {
        return String.format("%,d", v);
    }

    public static String num(long v) {
        if (v >= Long.MAX_VALUE / 8) return "∞";
        if (v < 1000) return String.valueOf(v);
        String[] u = {"k", "M", "B", "T", "Q"};
        double d = v;
        int i = -1;
        while (d >= 1000 && i < u.length - 1) { d /= 1000; i++; }
        String s = d >= 100 ? String.format("%.0f", d) : d >= 10 ? String.format("%.1f", d) : String.format("%.2f", d);
        if (s.contains(".")) s = s.replaceAll("0+$", "").replaceAll("\\.$", "");
        return s + u[i];
    }

    public static void line(List<String> l, String key, String valueKey, Object... args) {
        l.add(TextFormatting.GRAY + I18n.format(key) + ": " + TextFormatting.DARK_GRAY + I18n.format(valueKey, args));
    }
}
