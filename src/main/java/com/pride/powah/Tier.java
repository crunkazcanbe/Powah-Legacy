package com.pride.powah;

import java.util.Locale;

public enum Tier {
    STARTER(0xA7A7A7), BASIC(0xA3AB9F), HARDENED(0xBBA993), BLAZING(0xE4B040), NIOTIC(0x13EED2), SPIRITED(0xAFE241), NITRO(0xD7746C),
    CREATIVE(0x8D29AD);

    public static final Tier[] NORMAL = {STARTER, BASIC, HARDENED, BLAZING, NIOTIC, SPIRITED, NITRO};
    public final int color;
    public final String id = name().toLowerCase(Locale.ROOT);

    Tier(int color) {
        this.color = color;
    }
}
