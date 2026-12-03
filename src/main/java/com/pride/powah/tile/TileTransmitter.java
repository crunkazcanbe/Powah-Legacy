package com.pride.powah.tile;

import com.pride.powah.item.ItemBindingCard;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;

/** Player Transmitter: charges the inventory of the player bound to the card in its slot. */
public class TileTransmitter extends TileEnergy {
    @Override protected int invSize() { return 1; }
    @Override public boolean keepEnergy() { return true; }
    @Override public int slotLimit(int slot) { return 1; }
    @Override public boolean canInsert(int slot, ItemStack s) { return s.getItem() instanceof ItemBindingCard && ItemBindingCard.bound(s) != null; }

    @Override
    protected int postTick() {
        long ex = 0;
        if (!world.isRemote && checkRedstone()) {
            ItemStack st = inv.getStackInSlot(0);
            if (st.getItem() instanceof ItemBindingCard) {
                EntityPlayerMP p = ItemBindingCard.player(world, st);
                if (p != null && (((ItemBindingCard) st.getItem()).multiDim || p.world == world)) {
                    ex = ChargeUtil.chargePlayer(p, kind().charging(tier()), getEnergy().getStored(), s -> true);
                    getEnergy().consume(ex);
                }
            }
        }
        return ex > 0 ? 5 : -1;
    }

    public boolean active() {
        return !inv.getStackInSlot(0).isEmpty();
    }
}
