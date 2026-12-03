package com.pride.powah.item;

import net.minecraft.item.ItemStack;

/** Batteries and Energy Cells put into an Ender Cell's first slot permanently add their capacity + energy to the channel. */
public interface IEnderExtender {
    long extendedCapacity(ItemStack s);

    long extendedEnergy(ItemStack s);
}
