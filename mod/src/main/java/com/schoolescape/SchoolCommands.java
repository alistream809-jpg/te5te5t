package com.schoolescape;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.Collection;

public class SchoolCommands {
    private static boolean canManage(CommandSourceStack s) {
        return s.hasPermission(2) || (s.getEntity() instanceof ServerPlayer p && "teacher".equals(PlayerStats.role(p)));
    }

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("school")
            .then(Commands.literal("help").executes(c -> { help(c.getSource().getPlayerOrException()); return 1; }))
            .then(Commands.literal("rules").executes(c -> { rules(c.getSource().getPlayerOrException()); return 1; }))
            .then(Commands.literal("status").executes(c -> { PlayerStats.status(c.getSource().getPlayerOrException()); return 1; }))
            .then(Commands.literal("balance").executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                Chat.info(p, "Balance: " + PlayerStats.fmt(PlayerStats.money(p))); return 1; }))
            .then(Commands.literal("shop").executes(c -> { shop(c.getSource().getPlayerOrException()); return 1; }))
            .then(Commands.literal("buy")
                .then(Commands.literal("lunch").executes(c -> buy(c.getSource().getPlayerOrException(), "lunch")))
                .then(Commands.literal("cheatsheet").executes(c -> buy(c.getSource().getPlayerOrException(), "cheatsheet")))
                .then(Commands.literal("bribe").executes(c -> buy(c.getSource().getPlayerOrException(), "bribe"))))
            .then(Commands.literal("answer").then(Commands.argument("n", IntegerArgumentType.integer(1, 4)).executes(c -> {
                ExamManager.answer(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "n")); return 1; })))
            .then(Commands.literal("final").executes(c -> {
                ExamManager.start(c.getSource().getPlayerOrException(), true, false); return 1; }))
            .then(Commands.literal("role")
                .then(Commands.literal("student").executes(c -> role(c.getSource().getPlayerOrException(), "student")))
                .then(Commands.literal("teacher").executes(c -> role(c.getSource().getPlayerOrException(), "teacher"))))
            .then(Commands.literal("exam")
                .then(Commands.literal("start")
                    .executes(c -> { ExamManager.start(c.getSource().getPlayerOrException(), false, false); return 1; })
                    .then(Commands.argument("targets", EntityArgument.players()).executes(c -> {
                        if (!canManage(c.getSource())) { c.getSource().sendFailure(Component.literal("Only teachers can start exams for others.")); return 0; }
                        Collection<ServerPlayer> t = EntityArgument.getPlayers(c, "targets");
                        for (ServerPlayer p : t) { ExamManager.start(p, false, false); pay(c.getSource(), 25); }
                        return t.size(); })))
                .then(Commands.literal("finish")
                    .executes(c -> { ExamManager.finish(c.getSource().getPlayerOrException(), false); return 1; })
                    .then(Commands.argument("targets", EntityArgument.players()).executes(c -> {
                        if (!canManage(c.getSource())) { c.getSource().sendFailure(Component.literal("Only teachers can finish exams for others.")); return 0; }
                        Collection<ServerPlayer> t = EntityArgument.getPlayers(c, "targets");
                        for (ServerPlayer p : t) { ExamManager.finish(p, true); pay(c.getSource(), 25); }
                        return t.size(); }))))
            .then(Commands.literal("detention").then(Commands.argument("target", EntityArgument.player()).executes(c -> {
                if (!canManage(c.getSource())) { c.getSource().sendFailure(Component.literal("Only teachers can assign detention.")); return 0; }
                ServerPlayer p = EntityArgument.getPlayer(c, "target");
                SchoolData sd = SchoolData.get(c.getSource().getServer());
                PlayerStats.setSuspicion(p, 20);
                if (sd.detention != null) p.teleportTo(c.getSource().getServer().overworld(), sd.detention.getX() + 0.5, sd.detention.getY(), sd.detention.getZ() + 0.5, 0F, 0F);
                Chat.info(p, "A teacher sent you to detention.");
                pay(c.getSource(), 10);
                return 1; })))
            .then(Commands.literal("build").requires(s -> s.hasPermission(2)).executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                BlockPos at = p.blockPosition().below();
                SchoolBuilder.build((ServerLevel) p.level(), at);
                p.teleportTo((ServerLevel) p.level(), at.getX() + 22.5, at.getY() + 1, at.getZ() + 24, 180F, 0F);
                return 1; }))
            .then(Commands.literal("set").requires(s -> s.hasPermission(2))
                .then(Commands.literal("detention").executes(c -> { SchoolData sd = SchoolData.get(c.getSource().getServer()); sd.detention = c.getSource().getPlayerOrException().blockPosition(); sd.setDirty(); return 1; }))
                .then(Commands.literal("cafeteria").executes(c -> { SchoolData sd = SchoolData.get(c.getSource().getServer()); sd.cafeteria = c.getSource().getPlayerOrException().blockPosition(); sd.setDirty(); return 1; }))
                .then(Commands.literal("desk").executes(c -> { SchoolData sd = SchoolData.get(c.getSource().getServer()); sd.desks.add(c.getSource().getPlayerOrException().blockPosition()); sd.setDirty(); return 1; })))
        );
    }

    private static void pay(CommandSourceStack s, long amt) {
        if (s.getEntity() instanceof ServerPlayer p && "teacher".equals(PlayerStats.role(p))) {
            PlayerStats.addMoney(p, amt);
            Chat.info(p, "Teacher pay: " + PlayerStats.fmt(amt));
        }
    }

    private static int role(ServerPlayer p, String r) {
        PlayerStats.setRole(p, r);
        Chat.info(p, "You are now a " + r + (r.equals("teacher")
                ? ". Use /school exam start <players>, /school exam finish <players>, /school detention <player>." : ". Attend class and pass your exams."));
        return 1;
    }

    private static void shop(ServerPlayer p) {
        p.sendSystemMessage(Component.literal("=== Cafeteria & Shop === (balance " + PlayerStats.fmt(PlayerStats.money(p)) + ")").withStyle(ChatFormatting.GOLD));
        p.sendSystemMessage(Chat.button("Lunch tray $5", "/school buy lunch")
                .append(Chat.button("Cheat sheet $40", "/school buy cheatsheet"))
                .append(Chat.button("Bribe hall monitor $75", "/school buy bribe")));
    }

    private static int buy(ServerPlayer p, String what) {
        long cost = what.equals("lunch") ? 5 : what.equals("cheatsheet") ? 40 : 75;
        if (PlayerStats.money(p) < cost) { Chat.info(p, "Not enough money (" + PlayerStats.fmt(cost) + " needed)."); return 0; }
        PlayerStats.addMoney(p, -cost);
        switch (what) {
            case "lunch": give(p, new ItemStack(ModRegistry.LUNCH_TRAY.get())); break;
            case "cheatsheet": give(p, new ItemStack(ModRegistry.CHEAT_SHEET.get())); break;
            default: PlayerStats.addSuspicion(p, -30); Chat.info(p, "The hall monitor looks the other way. Suspicion -30."); break;
        }
        Chat.info(p, "Purchased for " + PlayerStats.fmt(cost) + ". Balance " + PlayerStats.fmt(PlayerStats.money(p)));
        return 1;
    }

    private static void give(ServerPlayer p, ItemStack s) { if (!p.getInventory().add(s)) p.drop(s, false); }

    private static void rules(ServerPlayer p) {
        p.sendSystemMessage(Component.literal("=== School Rules ===").withStyle(ChatFormatting.GOLD));
        Chat.info(p, "1. No running in view of teachers. 2. No hitting or breaking things near staff. 3. No cheating.");
        Chat.info(p, "Strict teachers see farther and punish sooner; lenient ones are easier to fool. Sneak behind their backs.");
        Chat.info(p, "Daily schedule: Class, Exam period, Recess, Lunch, Class, After school. Exams pay $; 3 passes per year promotes you.");
        Chat.info(p, "Pass the FINAL EXAM as a Senior (80%, clean record) to graduate and win " + PlayerStats.fmt(SchoolConfig.GRAD_REWARD.get()) + ".");
    }

    private static void help(ServerPlayer p) {
        Chat.info(p, "/school status | balance | shop | buy <lunch|cheatsheet|bribe> | exam start|finish | final | answer <n> | role <student|teacher> | rules");
        Chat.info(p, "Teachers: /school exam start|finish <players>, /school detention <player>. Ops: /school build, /school set desk|cafeteria|detention");
    }
}
