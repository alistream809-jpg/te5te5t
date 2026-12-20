package com.schoolescape;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Procedurally builds the school: classroom, cafeteria, detention cell, then spawns staff and students. */
public class SchoolBuilder {
    static final int W = 45, D = 27;

    public static void build(ServerLevel lvl, BlockPos o) {
        int x0 = o.getX(), y0 = o.getY(), z0 = o.getZ();
        BlockState air = Blocks.AIR.defaultBlockState();
        fill(lvl, x0 - 1, y0 - 4, z0 - 1, x0 + W, y0 - 1, z0 + D, Blocks.STONE_BRICKS.defaultBlockState());
        fill(lvl, x0 - 1, y0 + 1, z0 - 1, x0 + W, y0 + 10, z0 + D, air);
        // floor, walls, roof
        for (int lx = 0; lx < W; lx++) for (int lz = 0; lz < D; lz++) {
            BlockState floor = lx < 22 ? Blocks.BIRCH_PLANKS.defaultBlockState()
                    : ((lx + lz) % 2 == 0 ? Blocks.WHITE_CONCRETE.defaultBlockState() : Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState());
            set(lvl, x0 + lx, y0, z0 + lz, floor);
            boolean perimeter = lx == 0 || lx == W - 1 || lz == 0 || lz == D - 1;
            boolean divider = lx == 22;
            for (int ly = 1; ly <= 5; ly++) {
                if (perimeter) {
                    boolean window = (ly == 3 || ly == 4) && (((lz == 0 || lz == D - 1) && lx % 4 == 2) || ((lx == 0 || lx == W - 1) && lz % 4 == 2));
                    set(lvl, x0 + lx, y0 + ly, z0 + lz, window ? Blocks.GLASS.defaultBlockState() : Blocks.BRICKS.defaultBlockState());
                } else if (divider && !(lz >= 11 && lz <= 13 && ly <= 3)) {
                    set(lvl, x0 + lx, y0 + ly, z0 + lz, Blocks.BRICKS.defaultBlockState());
                }
            }
            boolean lamp = lx % 6 == 3 && lz % 6 == 3;
            set(lvl, x0 + lx, y0 + 6, z0 + lz, lamp ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.DARK_OAK_PLANKS.defaultBlockState());
        }
        // main entrance (south wall)
        fill(lvl, x0 + 20, y0 + 1, z0 + D - 1, x0 + 24, y0 + 3, z0 + D - 1, air);
        fill(lvl, x0 + 20, y0 + 4, z0 + D - 1, x0 + 24, y0 + 4, z0 + D - 1, Blocks.GOLD_BLOCK.defaultBlockState());
        // blackboard + teacher lectern
        fill(lvl, x0 + 6, y0 + 2, z0 + 1, x0 + 16, y0 + 4, z0 + 1, Blocks.GREEN_CONCRETE.defaultBlockState());
        set(lvl, x0 + 11, y0 + 1, z0 + 3, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, Direction.SOUTH));

        SchoolData data = SchoolData.get(lvl.getServer());
        data.desks.clear();
        BlockState chair = Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH);
        for (int row = 0; row < 4; row++) for (int col = 0; col < 6; col++) {
            int lx = 3 + col * 3, lz = 8 + row * 3;
            set(lvl, x0 + lx, y0 + 1, z0 + lz - 1, Blocks.SPRUCE_SLAB.defaultBlockState());
            set(lvl, x0 + lx, y0 + 1, z0 + lz, chair);
            data.desks.add(new BlockPos(x0 + lx, y0 + 1, z0 + lz));
        }
        // cafeteria: counter with cakes, tables with chairs
        fill(lvl, x0 + 26, y0 + 1, z0 + 3, x0 + 41, y0 + 1, z0 + 3, Blocks.QUARTZ_BLOCK.defaultBlockState());
        for (int lx = 28; lx <= 40; lx += 4) set(lvl, x0 + lx, y0 + 2, z0 + 3, Blocks.CAKE.defaultBlockState());
        BlockState cs = Blocks.BIRCH_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH);
        BlockState cn = Blocks.BIRCH_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH);
        for (int lz = 10; lz <= 22; lz += 4) for (int lx = 26; lx <= 36; lx += 5) {
            fill(lvl, x0 + lx, y0 + 1, z0 + lz, x0 + lx + 2, y0 + 1, z0 + lz, Blocks.SPRUCE_SLAB.defaultBlockState());
            set(lvl, x0 + lx, y0 + 1, z0 + lz - 1, cs); set(lvl, x0 + lx + 2, y0 + 1, z0 + lz - 1, cs);
            set(lvl, x0 + lx, y0 + 1, z0 + lz + 1, cn); set(lvl, x0 + lx + 2, y0 + 1, z0 + lz + 1, cn);
        }
        // detention cell (iron bars, gap at the south end)
        fill(lvl, x0 + 6, y0 + 1, z0 + 20, x0 + 6, y0 + 3, z0 + 24, Blocks.IRON_BARS.defaultBlockState());
        fill(lvl, x0 + 1, y0 + 1, z0 + 20, x0 + 5, y0 + 1, z0 + 20, Blocks.IRON_BARS.defaultBlockState());

        data.cafeteria = new BlockPos(x0 + 34, y0 + 1, z0 + 7);
        data.detention = new BlockPos(x0 + 2, y0 + 1, z0 + 23);
        data.entrance = new BlockPos(x0 + 22, y0 + 1, z0 + D - 3);
        data.built = true;
        data.setDirty();
        lvl.setDefaultSpawnPos(data.entrance, 0F);

        // staff and students
        spawn(lvl, ModRegistry.TEACHER.get(), x0 + 13, y0 + 1, z0 + 5);
        spawn(lvl, ModRegistry.TEACHER.get(), x0 + 30, y0 + 1, z0 + 6);
        spawn(lvl, ModRegistry.TEACHER.get(), x0 + 18, y0 + 1, z0 + 22);
        int n = Math.min(SchoolConfig.STUDENTS_ON_BUILD.get(), data.desks.size());
        for (int i = 0; i < n; i++) {
            BlockPos d = data.desks.get(i);
            spawn(lvl, ModRegistry.STUDENT.get(), d.getX() + 1, d.getY(), d.getZ());
        }
    }

    private static <T extends net.minecraft.world.entity.Mob> void spawn(ServerLevel lvl, EntityType<T> type, int x, int y, int z) {
        T e = type.create(lvl);
        if (e == null) return;
        e.moveTo(x + 0.5, y, z + 0.5, lvl.random.nextInt(360), 0F);
        e.finalizeSpawn(lvl, lvl.getCurrentDifficultyAt(new BlockPos(x, y, z)), MobSpawnType.COMMAND, null, null);
        lvl.addFreshEntity(e);
    }

    private static void set(ServerLevel l, int x, int y, int z, BlockState s) { l.setBlock(new BlockPos(x, y, z), s, Block.UPDATE_CLIENTS); }

    private static void fill(ServerLevel l, int x1, int y1, int z1, int x2, int y2, int z2, BlockState s) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = x1; x <= x2; x++) for (int y = y1; y <= y2; y++) for (int z = z1; z <= z2; z++)
            l.setBlock(p.set(x, y, z), s, Block.UPDATE_CLIENTS);
    }
}
