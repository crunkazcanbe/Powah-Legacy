package com.pride.powah.tile;

import com.pride.powah.block.BlockPowah;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import java.util.*;

/**
 * Reactor core (port of ReactorBlockEntity + Builder): 3x4x3 multiblock grown from 36 reactor blocks.
 * Slots: 0 charge, 1 uraninite, 2 carbon (furnace fuel), 3 redstone, 4 solid coolant; 1000 mB coolant tank.
 */
public class TileReactor extends TileEnergy {
    public final Ticker fuel = new Ticker(1000), carbon = new Ticker(0), redstoneT = new Ticker(0), solidCoolant = new Ticker(0),
            temp = new Ticker(1000), bright = new Ticker(20);
    public int solidCoolantTemp;
    private int redstoneTemp, carbonTemp, baseTemp;
    public boolean running, genModeOn, generate = true;
    // builder
    private List<BlockPos> queue = new ArrayList<>();
    public boolean built;
    private int delay = 5;

    @Override protected int invSize() { return 5; }
    @Override protected int tankCapacity() { return 1000; }
    @Override protected boolean tankValid(FluidStack f) { return Generators.coolant(f) != null; }
    public boolean isBuilt() { return built; }

    @Override
    protected int postTick() {
        if (!builderDone()) return -1;
        long extracted = chargeItems(0, 1);
        boolean flag = false, flag2 = false;
        if (checkRedstone() && generate) {
            boolean generating = !getEnergy().isFull() && !fuel.isEmpty();
            boolean b0 = processFuel(), b1 = processCarbon(generating), b2 = processRedstone(generating), b3 = processTemperature(generating);
            flag = b0 || b1 || b2 || b3;
            if (generating) {
                fuel.back(calcConsumption());
                getEnergy().produce((long) calcProduction());
                flag = flag2 = true;
            }
            if (flag && containerOpen) sync(3);
        }
        checkGenMode();
        for (EnumFacing d : EnumFacing.VALUES) {
            if (!canExtractEnergy(d)) continue;
            long amount = Math.min(energyTransfer(), getEnergy().getStored());
            if (amount <= 0) break;
            BlockPos p = pos.offset(d, d.getAxis().isHorizontal() ? 2 : d == EnumFacing.UP ? 4 : 1);
            IEnergyStorage e = energyAt(world, p, d.getOpposite());
            if (e == null || !e.canReceive()) continue;
            int acc = e.receiveEnergy((int) Math.min(Integer.MAX_VALUE, amount), true);
            if (acc > 0) {
                long ex = extractEnergy(acc, false, d);
                e.receiveEnergy((int) ex, false);
                extracted += ex;
            }
        }
        if (running != flag2) {
            running = flag2;
            sync(5);
        }
        return extracted > 0 ? 5 : -1;
    }

    @Override
    protected void clientTick() {
        if (running) bright.onward();
        else bright.back();
    }

    private void checkGenMode() {
        if (genModeOn) {
            if (getEnergy().isFull()) generate = false;
            else if (getEnergy().getPercent() <= 70) generate = true;
        } else generate = true;
    }

    public double calc() {
        double d0 = redstoneT.isEmpty() ? 1.0D : 1.4D;
        return (temp.ticks / 1000.0D * 0.98D / 2.0D) * d0;
    }

    public double calcProduction() {
        double d = carbon.isEmpty() ? 1.2D : 1D, d1 = redstoneT.isEmpty() ? 1.4D : 1D;
        return (1.0D - calc()) * (fuel.ticks / 1000) * energyGeneration() / d / d1;
    }

    public double calcConsumption() {
        return running ? (1.0D + tier().ordinal() * 0.25D) * calc() : 0.0D;
    }

    private boolean processTemperature(boolean generating) {
        boolean flag = false;
        if (solidCoolant.isEmpty()) {
            ItemStack st = inv.getStackInSlot(4);
            int[] c = Generators.solidCoolant(st);
            if (c != null && c[0] > 0 && c[1] < 2) {
                solidCoolant.setAll(c[0]);
                solidCoolantTemp = c[1];
                inv.extractItem(4, 1, false);
                flag = true;
            }
        }
        if (!solidCoolant.isEmpty()) {
            if (tank.getFluidAmount() > 0 && generating && ticks % 40 == 0) {
                solidCoolant.back();
                if (solidCoolant.isEmpty()) solidCoolant.max = 0;
                flag = true;
            }
        } else solidCoolantTemp = 0;
        double t = Math.min(baseTemp + carbonTemp + redstoneTemp, temp.max);
        if (tank.getFluidAmount() > 0) {
            Integer c = Generators.coolant(tank.getFluid());
            int coldness = -(c == null ? 0 : c);
            t /= Math.abs(coldness + solidCoolantTemp) + 1;
            sync(5);
        }
        if (temp.ticks < t) {
            temp.onward();
            flag = true;
        }
        if (ticks % (tank.getFluidAmount() <= 0 ? 5 : solidCoolant.isEmpty() ? 3 : 1) == 0 && temp.ticks > t) {
            temp.back();
            flag = true;
        }
        return flag;
    }

    static boolean isRedstoneDust(ItemStack s) { return !s.isEmpty() && (s.getItem() == Items.REDSTONE || hasOre(s, "dustRedstone")); }
    static boolean isRedstoneBlock(ItemStack s) { return !s.isEmpty() && (s.getItem() == net.minecraft.item.Item.getItemFromBlock(Blocks.REDSTONE_BLOCK) || hasOre(s, "blockRedstone")); }

    static boolean hasOre(ItemStack s, String ore) {
        int id = OreDictionary.getOreID(ore);
        for (int i : OreDictionary.getOreIDs(s)) if (i == id) return true;
        return false;
    }

    private boolean processRedstone(boolean generating) {
        boolean flag = false;
        if (redstoneT.isEmpty()) {
            ItemStack st = inv.getStackInSlot(3);
            if (isRedstoneDust(st)) {
                redstoneT.setAll(18);
                redstoneTemp = 120;
                inv.extractItem(3, 1, false);
                flag = true;
            } else if (isRedstoneBlock(st)) {
                redstoneT.setAll(162);
                redstoneTemp = 120;
                inv.extractItem(3, 1, false);
                flag = true;
            }
        }
        if (!redstoneT.isEmpty()) {
            if (generating && ticks % 40 == 0) {
                redstoneT.back();
                if (redstoneT.isEmpty()) redstoneT.max = 0;
                flag = true;
            }
        } else redstoneTemp = 0;
        return flag;
    }

    private boolean processCarbon(boolean generating) {
        boolean flag = false;
        if (carbon.isEmpty()) {
            ItemStack st = inv.getStackInSlot(2);
            int c = st.isEmpty() ? 0 : TileEntityFurnace.getItemBurnTime(st);
            if (c > 0) {
                carbon.setAll(c);
                carbonTemp = 180;
                inv.extractItem(2, 1, false);
                flag = true;
            }
        }
        if (!carbon.isEmpty()) {
            if (generating) {
                carbon.back();
                if (carbon.isEmpty()) carbon.max = 0;
            }
        } else carbonTemp = 0;
        return flag;
    }

    private boolean processFuel() {
        boolean flag = false;
        ItemStack st = inv.getStackInSlot(1);
        int[] f = Generators.reactorFuel(st);
        if (f != null && (fuel.isEmpty() || fuel.ticks + f[0] <= fuel.max)) {
            fuel.add(f[0]);
            baseTemp = f[1];
            inv.extractItem(1, 1, false);
            flag = true;
        }
        if (fuel.isEmpty()) baseTemp = 0;
        return flag;
    }

    @Override
    public boolean canInsert(int slot, ItemStack s) {
        switch (slot) {
            case 1: return Generators.reactorFuel(s) != null;
            case 2: return TileEntityFurnace.getItemBurnTime(s) > 0 && s.getItem().getContainerItem(s).isEmpty();
            case 3: return isRedstoneDust(s) || isRedstoneBlock(s);
            case 4: { int[] c = Generators.solidCoolant(s); return c != null && c[0] > 0 && c[1] < 2; }
            default: return ChargeUtil.isChargeable(s);
        }
    }

    // ------------------------------------------------------------------ builder
    public List<BlockPos> structure() {
        List<BlockPos> l = new ArrayList<>();
        for (BlockPos p : BlockPos.getAllInBox(pos.add(-1, 0, -1), pos.add(1, 3, 1))) if (!p.equals(pos)) l.add(p);
        return l;
    }

    @Override
    public void onPlaced(@javax.annotation.Nullable net.minecraft.entity.EntityLivingBase placer, ItemStack stack) {
        super.onPlaced(placer, stack);
        queue.addAll(structure());
        Collections.shuffle(queue);
        sync();
    }

    private boolean builderDone() {
        if (built) return true;
        if (!queue.isEmpty()) {
            if (delay-- <= 0) {
                Iterator<BlockPos> it = queue.iterator();
                while (it.hasNext()) {
                    BlockPos p = it.next();
                    IBlockState here = world.getBlockState(p);
                    if (!here.getBlock().isReplaceable(world, p)) {
                        demolish();
                        return false;
                    }
                    IBlockState part = getBlockType().getDefaultState().withProperty(BlockPowah.CORE, false);
                    world.setBlockState(p, part, 3);
                    TileEntity te = world.getTileEntity(p);
                    if (te instanceof TileReactorPart) {
                        ((TileReactorPart) te).corePos = pos;
                        ((TileReactorPart) te).sync();
                        world.playEvent(2001, p, net.minecraft.block.Block.getStateId(state()));
                        it.remove();
                        delay = 5;
                        sync();
                        return false;
                    }
                }
            }
        } else {
            for (EnumFacing side : EnumFacing.VALUES) {
                if (side == EnumFacing.DOWN) continue;
                BlockPos p = pos.offset(side).up(side == EnumFacing.UP ? 2 : 0);
                TileEntity te = world.getTileEntity(p);
                if (te instanceof TileReactorPart) ((TileReactorPart) te).extractor = true;
            }
            for (BlockPos p : structure()) {
                TileEntity te = world.getTileEntity(p);
                if (te instanceof TileReactorPart) {
                    ((TileReactorPart) te).built = true;
                    ((TileReactorPart) te).sync();
                    world.notifyNeighborsOfStateChange(p, getBlockType(), false);
                }
            }
            built = true;
            sync();
            world.markBlockRangeForRenderUpdate(pos.add(-1, 0, -1), pos.add(1, 3, 1));
        }
        return false;
    }

    private boolean demolishing;

    @Override
    public void onRemoved() {
        if (demolishing) super.onRemoved();
        else demolish(1); // the core itself was broken (already air)
    }

    public void demolish() {
        demolish(0);
    }

    /** @param removed blocks of the structure that are already gone (the one the player broke) */
    public void demolish(int removed) {
        if (demolishing || world.isRemote) return;
        demolishing = true;
        List<BlockPos> list = structure();
        list.add(pos);
        list.removeAll(queue);
        int count = 0;
        for (BlockPos p : list) {
            if (world.getBlockState(p).getBlock() == getBlockType()) {
                count++;
                if (!p.equals(pos)) world.setBlockToAir(p);
            }
        }
        super.onRemoved(); // drop inventory
        int total = count + removed + queue.size();
        queue.clear();
        while (total > 0) {
            int n = Math.min(64, total);
            total -= n;
            EntityItem e = new EntityItem(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(getBlockType(), n));
            world.spawnEntity(e);
        }
        world.setBlockToAir(pos);
    }

    // ------------------------------------------------------------------ nbt
    @Override
    public void writeSync(NBTTagCompound n) {
        n.setBoolean("built", built);
        if (!built) {
            NBTTagList l = new NBTTagList();
            for (BlockPos p : queue) l.appendTag(NBTUtil.createPosTag(p));
            n.setTag("queue_pos", l);
        }
        fuel.write(n, "fuel");
        carbon.write(n, "carbon");
        redstoneT.write(n, "redstone");
        solidCoolant.write(n, "solid_coolant");
        temp.write(n, "temperature");
        n.setInteger("solid_coolant_temp", solidCoolantTemp);
        n.setBoolean("running", running);
        n.setBoolean("gen_mode", genModeOn);
        n.setBoolean("generate", generate);
        n.setInteger("base_temp", baseTemp);
        n.setInteger("carbon_temp", carbonTemp);
        n.setInteger("redstone_temp", redstoneTemp);
        super.writeSync(n);
    }

    @Override
    public void readSync(NBTTagCompound n) {
        super.readSync(n);
        boolean was = built;
        built = n.getBoolean("built");
        queue = new ArrayList<>();
        NBTTagList l = n.getTagList("queue_pos", 10);
        for (int i = 0; i < l.tagCount(); i++) queue.add(NBTUtil.getPosFromTag(l.getCompoundTagAt(i)));
        fuel.read(n, "fuel");
        carbon.read(n, "carbon");
        redstoneT.read(n, "redstone");
        solidCoolant.read(n, "solid_coolant");
        temp.read(n, "temperature");
        fuel.max = 1000;
        temp.max = 1000;
        solidCoolantTemp = n.getInteger("solid_coolant_temp");
        running = n.getBoolean("running");
        genModeOn = n.getBoolean("gen_mode");
        generate = !n.hasKey("generate") || n.getBoolean("generate");
        baseTemp = n.getInteger("base_temp");
        carbonTemp = n.getInteger("carbon_temp");
        redstoneTemp = n.getInteger("redstone_temp");
        if (world != null && world.isRemote && was != built) world.markBlockRangeForRenderUpdate(pos, pos);
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(pos.add(-1, 0, -1), pos.add(2, 4, 2));
    }
}
