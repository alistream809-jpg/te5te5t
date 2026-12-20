package com.schoolescape;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class PlayerStats {
    public static final String[] GRADES = {"Freshman", "Sophomore", "Junior", "Senior"};
    public static final int EXAMS_PER_GRADE = 3;

    /** Stored under Forge's persisted tag so it survives death. */
    public static CompoundTag tag(Player p) {
        CompoundTag root = p.getPersistentData();
        CompoundTag pers;
        if (root.contains(Player.PERSISTED_NBT_TAG, 10)) pers = root.getCompound(Player.PERSISTED_NBT_TAG);
        else { pers = new CompoundTag(); root.put(Player.PERSISTED_NBT_TAG, pers); }
        if (!pers.contains("schoolescape", 10)) pers.put("schoolescape", new CompoundTag());
        return pers.getCompound("schoolescape");
    }

    public static void init(ServerPlayer p) {
        CompoundTag t = tag(p);
        if (!t.getBoolean("init")) {
            t.putBoolean("init", true);
            t.putLong("money", SchoolConfig.START_MONEY.get());
            t.putInt("grade", 0);
            t.putInt("passed", 0);
            t.putString("role", "student");
            t.putLong("examDay", p.level().getDayTime() / 24000L + 1);
        }
    }

    public static long money(Player p) { return tag(p).getLong("money"); }
    public static void addMoney(Player p, long d) { tag(p).putLong("money", Math.max(0L, money(p) + d)); }
    public static double suspicion(Player p) { return tag(p).getDouble("suspicion"); }
    public static void addSuspicion(Player p, double d) {
        tag(p).putDouble("suspicion", Math.max(0D, Math.min(100D, suspicion(p) + d)));
    }
    public static void setSuspicion(Player p, double v) { tag(p).putDouble("suspicion", Math.max(0D, Math.min(100D, v))); }
    public static int grade(Player p) { return tag(p).getInt("grade"); }
    public static int passed(Player p) { return tag(p).getInt("passed"); }
    public static String role(Player p) { String r = tag(p).getString("role"); return r.isEmpty() ? "student" : r; }
    public static void setRole(Player p, String r) { tag(p).putString("role", r); }
    public static boolean graduated(Player p) { return tag(p).getBoolean("graduated"); }
    public static boolean finalEligible(Player p) { return !graduated(p) && grade(p) >= 3 && passed(p) >= EXAMS_PER_GRADE; }
    public static String fmt(long v) { return String.format("$%,d", v); }

    public static void status(ServerPlayer p) {
        p.sendSystemMessage(Component.literal("=== School Record ===").withStyle(ChatFormatting.GOLD));
        Chat.info(p, "Role: " + role(p) + "   Balance: " + fmt(money(p)));
        Chat.info(p, "Grade: " + GRADES[Math.min(3, grade(p))] + "   Exams passed this year: " + passed(p) + "/" + EXAMS_PER_GRADE);
        Chat.info(p, "Suspicion: " + (int) suspicion(p) + "%   Time: " + SchoolSchedule.at(p.level()).label);
        if (graduated(p)) Chat.info(p, "You have GRADUATED. Congratulations!");
        else if (finalEligible(p)) Chat.info(p, "You are eligible for the FINAL EXAM: /school final");
    }

    /** Teacher caught the player: fine, detention, exam voided. */
    public static void caught(ServerPlayer p, TeacherEntity t) {
        long fine = Math.min(money(p), 50L + 25L * grade(p));
        addMoney(p, -fine);
        setSuspicion(p, 25);
        if (ExamManager.SESSIONS.containsKey(p.getUUID())) ExamManager.cancel(p, "You were caught - your exam is voided!");
        Chat.say(p, t.getName().getString(), "Detention! That is a fine of " + fmt(fine) + ".");
        SchoolData d = SchoolData.get(p.server);
        if (d.detention != null && p.level().dimension() == Level.OVERWORLD) {
            BlockPos b = d.detention;
            p.teleportTo((ServerLevel) p.level(), b.getX() + 0.5, b.getY(), b.getZ() + 0.5, p.getYRot(), 0F);
        }
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 400, 1));
    }

    public static void graduate(ServerPlayer p) {
        tag(p).putBoolean("graduated", true);
        addMoney(p, SchoolConfig.GRAD_REWARD.get());
        ItemStack dip = new ItemStack(ModRegistry.DIPLOMA.get());
        if (!p.getInventory().add(dip)) p.drop(dip, false);
        p.server.getPlayerList().broadcastSystemMessage(Component.literal(p.getName().getString()
                + " GRADUATED from School Escape and earned " + fmt(SchoolConfig.GRAD_REWARD.get()) + "!")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
    }
}
