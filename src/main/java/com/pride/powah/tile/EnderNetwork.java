package com.pride.powah.tile;

import com.pride.powah.energy.Energy;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Per-owner wireless energy: 12 channels, shared by every Ender Cell / Ender Gate of that player, in all dimensions. */
public class EnderNetwork extends WorldSavedData {
    public static final String NAME = "powah_network";
    public static final int MAX_CHANNELS = 12;
    private final Map<UUID, Energy[]> map = new HashMap<>();

    public EnderNetwork() { super(NAME); }
    public EnderNetwork(String name) { super(name); }

    public static EnderNetwork get(World w) {
        MapStorage st = w.getMinecraftServer() != null ? w.getMinecraftServer().getWorld(0).getMapStorage() : w.getMapStorage();
        EnderNetwork n = (EnderNetwork) st.getOrLoadData(EnderNetwork.class, NAME);
        if (n == null) {
            n = new EnderNetwork();
            st.setData(NAME, n);
        }
        return n;
    }

    public Energy[] channels(UUID owner) {
        return map.computeIfAbsent(owner, k -> {
            Energy[] a = new Energy[MAX_CHANNELS];
            for (int i = 0; i < a.length; i++) a[i] = Energy.create(0);
            return a;
        });
    }

    public Energy energy(UUID owner, int channel) {
        if (owner == null || channel < 0 || channel >= MAX_CHANNELS) return Energy.create(0);
        return channels(owner)[channel];
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        NBTTagList l = nbt.getTagList("networks", 10);
        for (int i = 0; i < l.tagCount(); i++) {
            NBTTagCompound t = l.getCompoundTagAt(i);
            Energy e = energy(UUID.fromString(t.getString("owner")), t.getInteger("channel"));
            e.setCapacity(t.getLong("capacity"));
            e.setStored(t.getLong("stored"));
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound nbt) {
        NBTTagList l = new NBTTagList();
        for (Map.Entry<UUID, Energy[]> en : map.entrySet()) {
            for (int c = 0; c < MAX_CHANNELS; c++) {
                Energy e = en.getValue()[c];
                if (e.getCapacity() == 0 && e.getStored() == 0) continue;
                NBTTagCompound t = new NBTTagCompound();
                t.setString("owner", en.getKey().toString());
                t.setInteger("channel", c);
                t.setLong("stored", e.getStored());
                t.setLong("capacity", e.getCapacity());
                l.appendTag(t);
            }
        }
        nbt.setTag("networks", l);
        return nbt;
    }
}
