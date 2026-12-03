package com.pride.powah.tile;

import net.minecraft.nbt.NBTTagCompound;

/** Powah's Ticker: a counter with a max (fuel buffers, temperature, cooldowns). */
public class Ticker {
    public double max, ticks;

    public Ticker(double max) { this.max = max; }

    public void setAll(double v) { max = v; ticks = v; }
    public void add(double v) { ticks = Math.min(max, ticks + v); }
    public void back() { back(1); }
    public void back(double v) { ticks = Math.max(0, ticks - v); }
    public void onward() { if (ticks < max) ticks++; }
    public boolean isEmpty() { return ticks <= 0; }
    public boolean ended() { return ticks >= max; }
    public float subSized() { return max > 0 ? (float) Math.min(1, ticks / max) : 0; }

    public void read(NBTTagCompound n, String k) {
        if (n.hasKey("max_" + k)) max = n.getDouble("max_" + k);
        ticks = n.getDouble("ticks_" + k);
    }

    public void write(NBTTagCompound n, String k) {
        n.setDouble("max_" + k, max);
        n.setDouble("ticks_" + k, ticks);
    }
}
