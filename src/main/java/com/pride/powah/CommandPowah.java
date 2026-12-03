package com.pride.powah;

import com.pride.powah.tile.*;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;

import java.util.Arrays;

/** /powah info x y z  - server-side state of a Powah block (energy, sides, owner/channel). For players, packs and bug reports. */
public class CommandPowah extends CommandBase {
    @Override public String getName() { return "powah"; }
    @Override public String getUsage(ICommandSender s) { return "/powah info <x> <y> <z>"; }
    @Override public int getRequiredPermissionLevel() { return 2; }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] a) throws CommandException {
        if (a.length != 4 || !a[0].equals("info")) throw new CommandException(getUsage(sender));
        BlockPos p = parseBlockPos(sender, a, 1, false);
        TileEntity te = sender.getEntityWorld().getTileEntity(p);
        if (te instanceof TileReactorPart && ((TileReactorPart) te).core() != null) te = ((TileReactorPart) te).core();
        StringBuilder b = new StringBuilder(String.valueOf(te == null ? "no tile" : te.getClass().getSimpleName()));
        if (te instanceof TileEnergy) {
            TileEnergy t = (TileEnergy) te;
            b.append(" ").append(t.getEnergy().getStored()).append("/").append(t.getEnergy().getCapacity()).append(" FE, transfer ")
                    .append(t.getEnergy().getMaxExtract()).append(", sides ").append(Arrays.toString(t.sides)).append(", redstone ").append(t.redstone);
            for (EnumFacing f : EnumFacing.VALUES) if (t.canReceiveEnergy(f)) b.append(" in:").append(f.getName().charAt(0));
        }
        if (te instanceof TileEnder) b.append(", owner ").append(((TileEnder) te).ownerName).append(", channel ").append(((TileEnder) te).channel + 1);
        if (te instanceof TileReactor) {
            TileReactor r = (TileReactor) te;
            b.append(", built ").append(r.isBuilt()).append(", fuel ").append((int) r.fuel.ticks).append(", temp ").append((int) r.temp.ticks)
                    .append(", running ").append(r.running).append(", production ").append((long) r.calcProduction()).append(" FE/t");
        }
        if (te instanceof TilePowah && ((TilePowah) te).tank != null && ((TilePowah) te).tank.getFluid() != null)
            b.append(", tank ").append(((TilePowah) te).tank.getFluidAmount()).append(" mB ").append(((TilePowah) te).tank.getFluid().getFluid().getName());
        sender.sendMessage(new TextComponentString(b.toString()));
    }
}
