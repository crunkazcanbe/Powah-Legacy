package com.pride.powah.tile;

import com.pride.powah.energy.Energy;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.IItemHandler;

import java.util.function.Predicate;

/** Port of Powah's ChargeUtil on Forge Energy item capabilities. */
public final class ChargeUtil {
    private ChargeUtil() {}

    public static IEnergyStorage cap(ItemStack s) {
        return s.isEmpty() || !s.hasCapability(CapabilityEnergy.ENERGY, null) ? null : s.getCapability(CapabilityEnergy.ENERGY, null);
    }

    public static boolean isChargeable(ItemStack s) {
        IEnergyStorage e = cap(s);
        return e != null && e.getMaxEnergyStored() > 0;
    }

    public static long stored(ItemStack s) {
        IEnergyStorage e = cap(s);
        return e == null ? 0 : e.getEnergyStored();
    }

    private static long charge(ItemStack s, long perSlot, long left) {
        IEnergyStorage e = cap(s);
        if (e == null || !e.canReceive() || left <= 0) return 0;
        return e.receiveEnergy(Energy.clampInt(Math.min(perSlot, left)), false);
    }

    public static long chargeSlots(IItemHandler inv, int from, int to, long perSlot, long total) {
        long c = 0;
        for (int i = from; i < to && i < inv.getSlots(); i++) c += charge(inv.getStackInSlot(i), perSlot, total - c);
        return c;
    }

    public static long dischargeSlots(IItemHandler inv, long perSlot, long total) {
        long c = 0;
        for (int i = 0; i < inv.getSlots(); i++) {
            IEnergyStorage e = cap(inv.getStackInSlot(i));
            if (e == null || !e.canExtract() || total - c <= 0) continue;
            c += e.extractEnergy(Energy.clampInt(Math.min(perSlot, total - c)), false);
        }
        return c;
    }

    public static long chargeInventory(IInventory inv, long perSlot, long total) {
        long c = 0;
        for (int i = 0; i < inv.getSizeInventory(); i++) c += charge(inv.getStackInSlot(i), perSlot, total - c);
        if (c > 0) inv.markDirty();
        return c;
    }

    public static long chargePlayer(EntityPlayer p, long perSlot, long total, Predicate<ItemStack> allow) {
        long c = 0;
        for (int i = 0; i < p.inventory.getSizeInventory(); i++) {
            ItemStack s = p.inventory.getStackInSlot(i);
            if (allow.test(s)) c += charge(s, perSlot, total - c);
        }
        if (c > 0) p.inventoryContainer.detectAndSendChanges();
        return c;
    }
}
