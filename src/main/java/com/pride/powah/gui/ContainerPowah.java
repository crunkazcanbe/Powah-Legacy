package com.pride.powah.gui;

import com.pride.powah.block.Kind;
import com.pride.powah.tile.TilePowah;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;

/** One container for all Powah machines; slot layout copied from Powah's *Menu classes. */
public class ContainerPowah extends Container {
    public final TilePowah te;
    public final Kind kind;
    private final int machineSlots;

    public ContainerPowah(InventoryPlayer pinv, TilePowah te, boolean cable) {
        this.te = te;
        this.kind = cable ? Kind.ENERGY_CABLE : te.kind();
        int[][] s = cable ? new int[0][] : slots(kind);
        for (int i = 0; i < s.length; i++) addSlotToContainer(new SlotItemHandler(te.inv, i, s[i][0], s[i][1]));
        machineSlots = s.length;
        int py = cable ? -1 : playerY(kind);
        if (py >= 0) {
            for (int l = 0; l < 3; ++l) for (int k = 0; k < 9; ++k) addSlotToContainer(new Slot(pinv, k + l * 9 + 9, 8 + k * 18, py + l * 18));
            for (int k = 0; k < 9; ++k) addSlotToContainer(new Slot(pinv, k, 8 + k * 18, py + 58));
        }
        if (!te.getWorld().isRemote) te.containerOpen = true;
    }

    public static int[][] slots(Kind k) {
        switch (k) {
            case ENERGY_CELL: return new int[][]{{4, 4}, {4, 29}};
            case ENDER_CELL: case ENDER_GATE: return new int[][]{{0, 1000}, {4, 4}, {4, 29}};
            case FURNATOR: return new int[][]{{4, 54}, {87, 18}};
            case MAGMATOR: case THERMO_GENERATOR: return new int[][]{{4, 54}};
            case REACTOR: return new int[][]{{4, 54}, {73, 29}, {31, 6}, {31, 52}, {120, 52}};
            case PLAYER_TRANSMITTER: return new int[][]{{4, 29}};
            case ENERGY_DISCHARGER: {
                int[][] r = new int[7][];
                for (int i = 0; i < 7; i++) r[i] = new int[]{5 + i * 25, 54};
                return r;
            }
            default: return new int[0][];
        }
    }

    public static int playerY(Kind k) {
        switch (k) {
            case ENERGY_CELL: case SOLAR_PANEL: case PLAYER_TRANSMITTER: case ENERGY_HOPPER: return 59;
            case ENDER_CELL: case ENDER_GATE: return 82;
            default: return 84;
        }
    }

    @Override
    public boolean canInteractWith(EntityPlayer p) {
        return !te.isInvalid() && p.getDistanceSq(te.getPos()) <= 64;
    }

    @Override
    public void onContainerClosed(EntityPlayer p) {
        super.onContainerClosed(p);
        if (!p.world.isRemote) te.containerOpen = false;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer p, int index) {
        Slot slot = inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) return ItemStack.EMPTY;
        ItemStack st = slot.getStack(), copy = st.copy();
        if (index < machineSlots) {
            if (!mergeItemStack(st, machineSlots, inventorySlots.size(), true)) return ItemStack.EMPTY;
        } else {
            boolean moved = false;
            for (int i = 0; i < machineSlots && !st.isEmpty(); i++) {
                Slot ms = inventorySlots.get(i);
                if (!ms.isItemValid(st)) continue;
                if (mergeItemStack(st, i, i + 1, false)) moved = true;
            }
            if (!moved) return ItemStack.EMPTY;
        }
        if (st.isEmpty()) slot.putStack(ItemStack.EMPTY);
        else slot.onSlotChanged();
        return st.getCount() == copy.getCount() ? ItemStack.EMPTY : copy;
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (!te.getWorld().isRemote && te.ticks % 5 == 0) te.sync(); // GUI numbers (energy etc.) via tile updates, like Powah's sync()
    }
}
