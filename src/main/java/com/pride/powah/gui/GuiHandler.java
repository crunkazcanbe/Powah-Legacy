package com.pride.powah.gui;

import com.pride.powah.tile.TilePowah;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;

/** id 0 = machine GUI, 1..6 = cable side GUI (side = id - 1). */
public class GuiHandler implements IGuiHandler {
    @Override
    public Object getServerGuiElement(int id, EntityPlayer p, World w, int x, int y, int z) {
        TileEntity te = w.getTileEntity(new BlockPos(x, y, z));
        return te instanceof TilePowah ? new ContainerPowah(p.inventory, (TilePowah) te, id > 0) : null;
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer p, World w, int x, int y, int z) {
        TileEntity te = w.getTileEntity(new BlockPos(x, y, z));
        if (!(te instanceof TilePowah)) return null;
        return new GuiPowah(new ContainerPowah(p.inventory, (TilePowah) te, id > 0), id > 0 ? EnumFacing.getFront(id - 1) : null);
    }
}
