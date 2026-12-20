package com.schoolescape;

import net.minecraftforge.common.ForgeConfigSpec;

public class SchoolConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.LongValue START_MONEY;
    public static final ForgeConfigSpec.LongValue GRAD_REWARD;
    public static final ForgeConfigSpec.IntValue QUESTIONS;
    public static final ForgeConfigSpec.IntValue FINAL_QUESTIONS;
    public static final ForgeConfigSpec.IntValue PASS_PERCENT;
    public static final ForgeConfigSpec.IntValue STUDENTS_ON_BUILD;
    public static final ForgeConfigSpec.DoubleValue DECAY;
    public static final ForgeConfigSpec.BooleanValue AUTO_BUILD;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("school");
        START_MONEY = b.comment("Dollars each player starts with").defineInRange("startingMoney", 100L, 0L, 1000000000L);
        GRAD_REWARD = b.comment("Graduation reward in dollars").defineInRange("graduationReward", 1000000L, 0L, 1000000000L);
        QUESTIONS = b.comment("Questions in a normal exam").defineInRange("questionsPerExam", 5, 1, 20);
        FINAL_QUESTIONS = b.comment("Questions in the final exam").defineInRange("finalQuestions", 10, 1, 40);
        PASS_PERCENT = b.comment("Pass mark for normal exams in percent").defineInRange("passPercent", 60, 1, 100);
        STUDENTS_ON_BUILD = b.comment("Student NPCs spawned with the school").defineInRange("studentsOnBuild", 18, 0, 24);
        DECAY = b.comment("Suspicion lost per second").defineInRange("suspicionDecayPerSecond", 1.5D, 0D, 50D);
        AUTO_BUILD = b.comment("Build the school at world spawn when the first player joins").define("autoBuildSchool", true);
        b.pop();
        SPEC = b.build();
    }
}
