package com.schoolescape;

import net.minecraft.world.level.Level;

public class SchoolSchedule {
    public enum Phase {
        CLASS("Class"), EXAM("Exam period"), RECESS("Recess"), LUNCH("Lunch"), FREE("After school");
        public final String label;
        Phase(String l) { label = l; }
    }

    /** Daily schedule on the Minecraft clock (0 = morning). */
    public static Phase at(Level l) {
        long t = l.getDayTime() % 24000L;
        if (t < 3000) return Phase.CLASS;
        if (t < 5000) return Phase.EXAM;
        if (t < 6000) return Phase.RECESS;
        if (t < 8000) return Phase.LUNCH;
        if (t < 12000) return Phase.CLASS;
        return Phase.FREE;
    }
}
