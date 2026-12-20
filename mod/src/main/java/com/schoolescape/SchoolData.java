package com.schoolescape;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.List;

/** World-persistent school layout: desks, cafeteria, detention room, entrance. */
public class SchoolData extends SavedData {
    public final List<BlockPos> desks = new ArrayList<>();
    public BlockPos cafeteria;
    public BlockPos detention;
    public BlockPos entrance;
    public boolean built;

    public static SchoolData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(SchoolData::load, SchoolData::new, "schoolescape_school");
    }

    public static SchoolData load(CompoundTag t) {
        SchoolData d = new SchoolData();
        d.built = t.getBoolean("built");
        for (long l : t.getLongArray("desks")) d.desks.add(BlockPos.of(l));
        if (t.contains("cafe")) d.cafeteria = BlockPos.of(t.getLong("cafe"));
        if (t.contains("detention")) d.detention = BlockPos.of(t.getLong("detention"));
        if (t.contains("entrance")) d.entrance = BlockPos.of(t.getLong("entrance"));
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        t.putBoolean("built", built);
        long[] a = new long[desks.size()];
        for (int i = 0; i < a.length; i++) a[i] = desks.get(i).asLong();
        t.putLongArray("desks", a);
        if (cafeteria != null) t.putLong("cafe", cafeteria.asLong());
        if (detention != null) t.putLong("detention", detention.asLong());
        if (entrance != null) t.putLong("entrance", entrance.asLong());
        return t;
    }
}
