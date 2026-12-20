package com.schoolescape;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ExamManager {
    public static final Map<UUID, Session> SESSIONS = new HashMap<>();

    public static class Question {
        String text; String[] opts; int correct;
    }

    public static class Session {
        List<Question> qs = new ArrayList<>();
        int idx, correct;
        boolean finalExam, auto, cheated;
        long endTick;
    }

    private static final String[][] BANK = {
            {"Capital of France?", "Paris", "London", "Rome", "Madrid"},
            {"Which planet is known as the Red Planet?", "Mars", "Venus", "Jupiter", "Mercury"},
            {"Chemical symbol for water?", "H2O", "CO2", "O2", "NaCl"},
            {"Who wrote Romeo and Juliet?", "Shakespeare", "Dickens", "Austen", "Twain"},
            {"How many continents are there?", "7", "5", "6", "8"},
            {"Largest ocean on Earth?", "Pacific", "Atlantic", "Indian", "Arctic"},
            {"What gas do plants absorb?", "Carbon dioxide", "Oxygen", "Helium", "Nitrogen"},
            {"How many sides does a hexagon have?", "6", "5", "7", "8"},
            {"Fastest land animal?", "Cheetah", "Lion", "Horse", "Greyhound"},
            {"In Minecraft, which mob explodes?", "Creeper", "Zombie", "Enderman", "Spider"},
            {"Freezing point of water in Celsius?", "0", "32", "-10", "100"},
            {"Square root of 144?", "12", "14", "11", "13"},
    };

    private static Question make(RandomSource r, int grade) {
        Question q = new Question();
        if (r.nextInt(3) == 0) {
            String[] row = BANK[r.nextInt(BANK.length)];
            q.text = row[0];
            List<String> o = new ArrayList<>(List.of(row[1], row[2], row[3], row[4]));
            Collections.shuffle(o, new java.util.Random(r.nextLong()));
            q.opts = o.toArray(new String[0]);
            q.correct = o.indexOf(row[1]);
            return q;
        }
        int range = 10 + grade * 15;
        int a, b, ans;
        switch (r.nextInt(3)) {
            case 0: a = r.nextInt(range) + 1; b = r.nextInt(range) + 1; ans = a + b; q.text = "What is " + a + " + " + b + "?"; break;
            case 1: a = r.nextInt(range) + range / 2; b = r.nextInt(range / 2) + 1; ans = a - b; q.text = "What is " + a + " - " + b + "?"; break;
            default: a = r.nextInt(5 + grade * 3) + 2; b = r.nextInt(10) + 2; ans = a * b; q.text = "What is " + a + " x " + b + "?"; break;
        }
        List<Integer> vals = new ArrayList<>();
        vals.add(ans);
        while (vals.size() < 4) {
            int v = ans + r.nextInt(11) - 5;
            if (v != ans && v >= 0 && !vals.contains(v)) vals.add(v);
        }
        Collections.shuffle(vals, new java.util.Random(r.nextLong()));
        q.opts = new String[4];
        for (int i = 0; i < 4; i++) q.opts[i] = String.valueOf(vals.get(i));
        q.correct = vals.indexOf(ans);
        return q;
    }

    public static boolean start(ServerPlayer p, boolean fin, boolean auto) {
        if (SESSIONS.containsKey(p.getUUID())) { Chat.info(p, "You are already in an exam."); return false; }
        if (PlayerStats.graduated(p)) { Chat.info(p, "You already graduated."); return false; }
        if (fin && !PlayerStats.finalEligible(p)) {
            Chat.info(p, "Final exam requires Senior grade with " + PlayerStats.EXAMS_PER_GRADE + " passed exams.");
            return false;
        }
        Session s = new Session();
        s.finalExam = fin; s.auto = auto;
        int n = fin ? SchoolConfig.FINAL_QUESTIONS.get() : SchoolConfig.QUESTIONS.get();
        RandomSource r = p.getRandom();
        for (int i = 0; i < n; i++) s.qs.add(make(r, PlayerStats.grade(p)));
        s.endTick = p.level().getGameTime() + (long) n * (fin ? 400 : 300);
        SESSIONS.put(p.getUUID(), s);
        p.sendSystemMessage(Component.literal(fin ? "=== FINAL EXAM === (need 80%, no cheating, suspicion under 50%)" : "=== EXAM ===")
                .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        Chat.info(p, "Click an answer or use /school answer <1-4>. Teachers are watching.");
        send(p, s);
        return true;
    }

    private static void send(ServerPlayer p, Session s) {
        Question q = s.qs.get(s.idx);
        p.sendSystemMessage(Component.literal("Question " + (s.idx + 1) + "/" + s.qs.size() + ": " + q.text)
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        for (int i = 0; i < q.opts.length; i++) {
            p.sendSystemMessage(Component.literal("   [" + (i + 1) + "] " + q.opts[i]).setStyle(Style.EMPTY
                    .withColor(ChatFormatting.AQUA)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/school answer " + (i + 1)))
                    .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Click to answer")))));
        }
    }

    public static void answer(ServerPlayer p, int choice) {
        Session s = SESSIONS.get(p.getUUID());
        if (s == null) { Chat.info(p, "You are not in an exam."); return; }
        Question q = s.qs.get(s.idx);
        if (choice - 1 == q.correct) { s.correct++; Chat.info(p, "Answer recorded."); }
        else Chat.info(p, "Answer recorded.");
        s.idx++;
        if (s.idx >= s.qs.size()) finish(p, false); else send(p, s);
    }

    public static int revealAnswer(ServerPlayer p) {
        Session s = SESSIONS.get(p.getUUID());
        if (s == null || s.idx >= s.qs.size()) return -1;
        s.cheated = true;
        return s.qs.get(s.idx).correct + 1;
    }

    public static boolean isFinal(ServerPlayer p) {
        Session s = SESSIONS.get(p.getUUID());
        return s != null && s.finalExam;
    }

    public static void cancel(ServerPlayer p, String reason) {
        if (SESSIONS.remove(p.getUUID()) != null) Chat.info(p, reason);
    }

    public static void tick(ServerPlayer p) {
        Session s = SESSIONS.get(p.getUUID());
        if (s != null && p.level().getGameTime() > s.endTick) {
            Chat.info(p, "Time is up!");
            finish(p, true);
        }
    }

    public static void finish(ServerPlayer p, boolean forced) {
        Session s = SESSIONS.remove(p.getUUID());
        if (s == null) { Chat.info(p, "You are not in an exam."); return; }
        int total = s.qs.size();
        int pct = s.correct * 100 / total;
        p.sendSystemMessage(Component.literal("Exam finished: " + s.correct + "/" + total + " correct (" + pct + "%)")
                .withStyle(ChatFormatting.GOLD));
        int grade = PlayerStats.grade(p);
        if (s.finalExam) {
            if (s.cheated) Chat.info(p, "Your cheat sheet was found. The final exam is void. Try again later.");
            else if (PlayerStats.suspicion(p) >= 50) Chat.info(p, "Too suspicious (" + (int) PlayerStats.suspicion(p) + "%). The board refuses your result. Lay low and retry.");
            else if (pct >= 80) { PlayerStats.graduate(p); return; }
            else Chat.info(p, "You needed 80% to graduate. Study and retry with /school final.");
            return;
        }
        if (pct >= SchoolConfig.PASS_PERCENT.get()) {
            long reward = (30L + 20L * grade) * s.correct;
            PlayerStats.addMoney(p, reward);
            Chat.info(p, "PASSED! Reward: " + PlayerStats.fmt(reward));
            int passed = PlayerStats.passed(p) + 1;
            if (passed >= PlayerStats.EXAMS_PER_GRADE && grade < 3) {
                PlayerStats.tag(p).putInt("grade", grade + 1);
                PlayerStats.tag(p).putInt("passed", 0);
                long bonus = 200L * (grade + 1);
                PlayerStats.addMoney(p, bonus);
                p.sendSystemMessage(Component.literal("PROMOTED to " + PlayerStats.GRADES[grade + 1] + "! Bonus " + PlayerStats.fmt(bonus))
                        .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
            } else {
                PlayerStats.tag(p).putInt("passed", Math.min(passed, PlayerStats.EXAMS_PER_GRADE));
                if (grade >= 3 && passed >= PlayerStats.EXAMS_PER_GRADE)
                    Chat.info(p, "You may now take the FINAL EXAM: /school final");
            }
        } else {
            Chat.info(p, "Failed. You need " + SchoolConfig.PASS_PERCENT.get() + "%.");
        }
    }
}
