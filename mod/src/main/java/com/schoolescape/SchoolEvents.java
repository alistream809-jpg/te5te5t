package com.schoolescape;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.List;

public class SchoolEvents {

    @SubscribeEvent
    public void commands(RegisterCommandsEvent e) { SchoolCommands.register(e.getDispatcher()); }

    @SubscribeEvent
    public void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer sp)) return;
        PlayerStats.init(sp);
        SchoolData d = SchoolData.get(sp.server);
        ServerLevel ow = sp.server.overworld();
        if (!d.built && SchoolConfig.AUTO_BUILD.get()) {
            BlockPos s = ow.getSharedSpawnPos();
            int y = ow.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, s.getX(), s.getZ());
            SchoolBuilder.build(ow, new BlockPos(s.getX() - 22, y - 1, s.getZ() + 6));
        }
        if (d.built && d.entrance != null && sp.level().dimension() == Level.OVERWORLD
                && !PlayerStats.tag(sp).getBoolean("welcomed")) {
            PlayerStats.tag(sp).putBoolean("welcomed", true);
            BlockPos b = d.entrance;
            sp.teleportTo(ow, b.getX() + 0.5, b.getY(), b.getZ() + 0.5, 180F, 0F);
            sp.sendSystemMessage(Component.literal("Welcome to School Escape! Talk to teachers (right-click) or type /school help. Graduate to win $1,000,000."));
        }
    }

    @SubscribeEvent
    public void playerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.level().isClientSide || !(e.player instanceof ServerPlayer sp)) return;
        if (sp.tickCount % 20 != 0) return;
        PlayerStats.init(sp);
        double s = PlayerStats.suspicion(sp);
        if (s > 0) PlayerStats.setSuspicion(sp, s - SchoolConfig.DECAY.get());
        ExamManager.tick(sp);
        SchoolSchedule.Phase ph = SchoolSchedule.at(sp.level());
        if (sp.tickCount % 1200 == 0 && (ph == SchoolSchedule.Phase.CLASS || ph == SchoolSchedule.Phase.EXAM)) {
            SchoolData d = SchoolData.get(sp.server);
            for (BlockPos b : d.desks)
                if (b.distSqr(sp.blockPosition()) < 20 * 20) {
                    PlayerStats.addMoney(sp, 5);
                    Chat.info(sp, "Attendance bonus: $5");
                    break;
                }
        }
        sp.displayClientMessage(Component.literal(PlayerStats.fmt(PlayerStats.money(sp)) + "  |  "
                + PlayerStats.GRADES[Math.min(3, PlayerStats.grade(sp))] + "  |  Suspicion " + (int) PlayerStats.suspicion(sp)
                + "%  |  " + ph.label), true);
    }

    @SubscribeEvent
    public void breakBlock(BlockEvent.BreakEvent e) {
        if (e.getPlayer() instanceof ServerPlayer sp && !sp.isCreative()) alertTeachers(sp, 15, 16);
    }

    /** Teachers who can see the player react to a suspicious event. */
    public static void alertTeachers(ServerPlayer sp, double amount, double radius) {
        List<TeacherEntity> list = sp.serverLevel().getEntitiesOfClass(TeacherEntity.class,
                sp.getBoundingBox().inflate(radius), t -> t.hasLineOfSight(sp));
        for (TeacherEntity t : list) t.alertedBy(sp, amount);
    }

    public static boolean teacherWatching(ServerPlayer sp, double radius) {
        return !sp.serverLevel().getEntitiesOfClass(TeacherEntity.class, sp.getBoundingBox().inflate(radius),
                t -> t.hasLineOfSight(sp)).isEmpty();
    }
}
