package com.schoolescape;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class StudentEntity extends SchoolNpc {
    public static final String[] PERS = {"Friendly", "Shy", "Troublemaker", "Nerd"};
    private static final String[] FIRST = {"Alex", "Maya", "Liam", "Sofia", "Noah", "Zoe", "Ethan", "Lily", "Omar", "Chloe",
            "Ravi", "Emma", "Leo", "Nina", "Jack", "Ava", "Mateo", "Ivy", "Kai", "Ruby"};
    private static final String[][] LINES = {
            {"Did you study for the exam?", "Want to sit together at lunch?", "The cafeteria has pizza today!"},
            {"Um... hi. Are you ready for the test?", "I hope nobody calls on me today...", "I forgot my pencil case."},
            {"Wanna skip last period?", "I bet I can cheat and not get caught.", "Teachers never see the back row."},
            {"I revised for six hours. What is 12 times 12?", "Statistically, the final exam is passable.", "I color-coded my notes."}};
    private static final String[][] REPLY = {
            {"Yeah, sounds good!", "Ha, same here.", "You're the best."},
            {"Oh... okay.", "Um, sure.", "I guess so."},
            {"Heh, nice one.", "Shh, don't tell Mr. Strict.", "Totally."},
            {"Fascinating.", "Actually, that is incorrect.", "Noted."}};

    private int deskIdx = -1;
    int chatCooldown;

    public StudentEntity(EntityType<? extends StudentEntity> t, Level l) {
        super(t, l);
        if (getNavigation() instanceof GroundPathNavigation g) g.setCanOpenDoors(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    public void initIdentity(RandomSource r) {
        setPersonality(r.nextInt(4));
        setSkin(r.nextInt(6));
        setCustomName(Component.literal(FIRST[r.nextInt(FIRST.length)]));
        setCustomNameVisible(true);
    }

    public String personalityName() { return PERS[Math.floorMod(getPersonality(), 4)]; }
    private String[] lines() { return LINES[Math.floorMod(getPersonality(), 4)]; }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new ScheduleGoal(this));
        goalSelector.addGoal(2, new ChatGoal(this));
        goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 6F));
        goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.8) {
            @Override public boolean canUse() {
                SchoolSchedule.Phase p = phase();
                return (p == SchoolSchedule.Phase.RECESS || p == SchoolSchedule.Phase.FREE) && super.canUse();
            }
        });
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        if (chatCooldown > 0) chatCooldown--;
        if (tickCount % 40 == 0) {
            boolean lunch = phase() == SchoolSchedule.Phase.LUNCH;
            ItemStack main = getMainHandItem();
            if (lunch && main.isEmpty()) setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModRegistry.LUNCH_TRAY.get()));
            else if (!lunch && !main.isEmpty()) setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            SchoolSchedule.Phase p = phase();
            if (isSitting() && p != SchoolSchedule.Phase.CLASS && p != SchoolSchedule.Phase.EXAM) stand();
        }
    }

    /** Where this student should be right now, or null for free time. */
    Vec3 currentTarget() {
        if (!(level() instanceof ServerLevel sl)) return null;
        SchoolData d = SchoolData.get(sl.getServer());
        SchoolSchedule.Phase p = phase();
        if (p == SchoolSchedule.Phase.CLASS || p == SchoolSchedule.Phase.EXAM) {
            if (deskIdx >= d.desks.size()) deskIdx = -1;
            if (deskIdx < 0 && tickCount % 40 == 0) assignDesk(d, sl);
            if (deskIdx < 0) return null;
            return Vec3.atBottomCenterOf(d.desks.get(deskIdx)).add(0, 0.5, 0);
        }
        if (p == SchoolSchedule.Phase.LUNCH && d.cafeteria != null) {
            int h = getUUID().hashCode();
            return Vec3.atBottomCenterOf(d.cafeteria).add((Math.floorMod(h, 9)) - 4, 0, (Math.floorMod(h / 9, 5)) - 2);
        }
        return null;
    }

    private void assignDesk(SchoolData d, ServerLevel sl) {
        Set<Integer> used = new HashSet<>();
        for (StudentEntity o : sl.getEntitiesOfClass(StudentEntity.class, getBoundingBox().inflate(128)))
            if (o != this && o.deskIdx >= 0) used.add(o.deskIdx);
        for (int i = 0; i < d.desks.size(); i++) if (!used.contains(i)) { deskIdx = i; return; }
    }

    @Override
    protected void reactToAttack(ServerPlayer p) {
        PlayerStats.addSuspicion(p, 40);
        Chat.say(p, getName().getString(), "Ow! Stop it! I'm telling!");
        List<TeacherEntity> ts = ((ServerLevel) level()).getEntitiesOfClass(TeacherEntity.class, getBoundingBox().inflate(20));
        for (TeacherEntity t : ts) t.alertedBy(p, 20);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!level().isClientSide && player instanceof ServerPlayer sp) {
            String[] l = lines();
            Chat.say(sp, getName().getString() + " (" + personalityName() + ")", l[getRandom().nextInt(l.length)]);
            talkFor(60);
            getLookControl().setLookAt(sp, 30, 30);
            net.minecraft.network.chat.MutableComponent row = Component.empty();
            if (getPersonality() == 2) row.append(Chat.button("Buy cheat sheet $40", "/school buy cheatsheet"));
            row.append(Chat.button("Cafeteria shop", "/school shop"));
            row.append(Chat.button("My record", "/school status"));
            sp.sendSystemMessage(row);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putInt("DeskIdx", deskIdx);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        deskIdx = t.contains("DeskIdx") ? t.getInt("DeskIdx") : -1;
    }

    // ---------------- goals ----------------
    static class ScheduleGoal extends Goal {
        private final StudentEntity s;
        private Vec3 target;
        ScheduleGoal(StudentEntity s) { this.s = s; setFlags(EnumSet.of(Flag.MOVE)); }

        @Override public boolean canUse() { target = s.currentTarget(); return target != null; }
        @Override public boolean canContinueToUse() { target = s.currentTarget(); return target != null; }
        @Override public void tick() {
            SchoolSchedule.Phase p = s.phase();
            double dx = target.x - s.getX(), dz = target.z - s.getZ();
            double d2 = dx * dx + dz * dz;
            if (p == SchoolSchedule.Phase.CLASS || p == SchoolSchedule.Phase.EXAM) {
                if (s.isSitting()) return;
                if (d2 < 1.0) s.sit(target);
                else if (s.tickCount % 10 == 0) s.getNavigation().moveTo(target.x, target.y, target.z, 1.0);
            } else if (d2 > 4 && s.getNavigation().isDone()) {
                s.getNavigation().moveTo(target.x, s.getY(), target.z, 0.9);
            }
        }
        @Override public void stop() { s.stand(); s.getNavigation().stop(); }
    }

    static class ChatGoal extends Goal {
        private final StudentEntity s;
        private StudentEntity partner;
        private int time, arrived;
        ChatGoal(StudentEntity s) { this.s = s; setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        private boolean okPhase() {
            SchoolSchedule.Phase p = s.phase();
            return p == SchoolSchedule.Phase.RECESS || p == SchoolSchedule.Phase.FREE || p == SchoolSchedule.Phase.LUNCH;
        }
        @Override public boolean canUse() {
            if (s.chatCooldown > 0 || s.isSitting() || !okPhase() || s.getRandom().nextInt(60) != 0) return false;
            List<StudentEntity> l = s.level().getEntitiesOfClass(StudentEntity.class, s.getBoundingBox().inflate(8),
                    o -> o != s && o.chatCooldown == 0 && !o.isSitting());
            if (l.isEmpty()) return false;
            partner = l.get(s.getRandom().nextInt(l.size()));
            return true;
        }
        @Override public boolean canContinueToUse() { return partner != null && partner.isAlive() && time < 260 && okPhase(); }
        @Override public void start() { time = 0; arrived = -1; }
        @Override public void tick() {
            time++;
            if (s.distanceTo(partner) > 2.6) {
                if (time % 10 == 0) s.getNavigation().moveTo(partner, 0.9);
                return;
            }
            s.getNavigation().stop();
            s.getLookControl().setLookAt(partner, 30, 30);
            partner.getLookControl().setLookAt(s, 30, 30);
            if (arrived < 0) {
                arrived = time;
                s.talkFor(60);
                speak(s, partner, s.lines());
            } else if (time == arrived + 50) {
                partner.talkFor(60);
                speak(partner, s, REPLY[Math.floorMod(partner.getPersonality(), 4)]);
            } else if (time > arrived + 110) {
                time = 999;
            }
        }
        private void speak(StudentEntity from, StudentEntity to, String[] pool) {
            String msg = pool[from.getRandom().nextInt(pool.length)];
            Component c = Component.literal("<" + from.getName().getString() + " to " + to.getName().getString() + "> " + msg)
                    .withStyle(net.minecraft.ChatFormatting.GRAY, net.minecraft.ChatFormatting.ITALIC);
            for (ServerPlayer p : ((ServerLevel) from.level()).players())
                if (p.distanceTo(from) < 14) p.sendSystemMessage(c);
        }
        @Override public void stop() {
            s.chatCooldown = 600;
            if (partner != null) partner.chatCooldown = 600;
            partner = null;
        }
    }
}
