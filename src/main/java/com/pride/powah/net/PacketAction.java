package com.pride.powah.net;

import com.pride.powah.tile.*;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fluids.FluidActionResult;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** GUI buttons -> server: side config, redstone mode, ender channel, reactor auto mode, tank click with a bucket. */
public class PacketAction implements IMessage {
    public static final int SIDE = 0, REDSTONE = 1, CHANNEL = 2, GEN_MODE = 3, TANK = 4;
    BlockPos pos;
    int action, arg;

    public PacketAction() {}

    public PacketAction(BlockPos pos, int action, int arg) {
        this.pos = pos;
        this.action = action;
        this.arg = arg;
    }

    @Override
    public void fromBytes(ByteBuf b) {
        pos = BlockPos.fromLong(b.readLong());
        action = b.readByte();
        arg = b.readInt();
    }

    @Override
    public void toBytes(ByteBuf b) {
        b.writeLong(pos.toLong());
        b.writeByte(action);
        b.writeInt(arg);
    }

    public static class Handler implements IMessageHandler<PacketAction, IMessage> {
        @Override
        public IMessage onMessage(PacketAction m, MessageContext ctx) {
            EntityPlayerMP p = ctx.getServerHandler().player;
            p.getServerWorld().addScheduledTask(() -> {
                if (!p.world.isBlockLoaded(m.pos) || p.getDistanceSq(m.pos) > 64 * 64) return;
                TileEntity te = p.world.getTileEntity(m.pos);
                if (!(te instanceof TilePowah)) return;
                TilePowah t = (TilePowah) te;
                switch (m.action) {
                    case SIDE:
                        if (t instanceof TileEnergy) {
                            if (m.arg >= 0 && m.arg < 6) ((TileEnergy) t).nextSide(EnumFacing.getFront(m.arg));
                            else ((TileEnergy) t).nextSideAll();
                            if (t instanceof TileCable) ((TileCable) t).updateSides();
                        }
                        break;
                    case REDSTONE:
                        t.redstone = (t.redstone + 1) % 3;
                        break;
                    case CHANNEL:
                        if (t instanceof TileEnder) ((TileEnder) t).setChannel(m.arg);
                        break;
                    case GEN_MODE:
                        if (t instanceof TileReactor) ((TileReactor) t).genModeOn = !((TileReactor) t).genModeOn;
                        break;
                    case TANK:
                        if (t.tank != null) {
                            ItemStack held = p.inventory.getItemStack();
                            if (held.isEmpty()) break;
                            ItemStack one = held.copy();
                            one.setCount(1);
                            FluidActionResult r = FluidUtil.tryEmptyContainer(one, t.tank, Integer.MAX_VALUE, p, true);
                            if (!r.isSuccess() && m.arg == 1) r = FluidUtil.tryFillContainer(one, t.tank, Integer.MAX_VALUE, p, true);
                            if (r.isSuccess()) {
                                held.shrink(1);
                                ItemStack res = r.getResult();
                                if (held.isEmpty()) p.inventory.setItemStack(res);
                                else if (!p.inventory.addItemStackToInventory(res)) p.dropItem(res, false);
                                p.updateHeldItem();
                            }
                        }
                        break;
                }
                t.sync();
            });
            return null;
        }
    }
}
