package com.schoolescape;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.List;

public class TeacherEntity extends SchoolNpc {
    public static final String[] PERS = {"Strict", "Fair", "Lenient"};
    private static final String[] NAMES = {"Hargrove", "Whitfield", "Okafor", "Delacroix", "Brandt", "Nakamura", "Petrov", "Alvarez"};
    private static final double[] STRICT = {1.6, 1.0, 0.6};
    private static final double[] RANGE = {18, 14, 10};
    private static final double[] CHASE = {45, 60, 80};
    private static final String[][] GREET = {
            {"Sit up straight. I do not tolerate nonsense in my school.", "Eyes on your own paper. Always."},
            {"Good day. Ready to learn?", "Welcome. Questions are always welcome."},
            {"Hey there! Relax, learning should be fun.", "No stress. Just do your best."}};
    private static final String[][] SPOT = {
            {"I SAW that!", "Do not test me.", "Explain yourself. Now."},
            {"Hey, what are you doing?", "That is not allowed here.", "Please stop that."},
            {"Uh, maybe don't do that?", "Hmm, that looked odd.", "Come on, play fair."}};
    private int catchCooldown, sayCooldown;

    public TeacherEntity(EntityType<? extends TeacherEntity> t, Level l) {
        super(t, l);
        if (getNavigation() instanceof GroundPathNavigation g) g.setCanOpenDoors(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.FOLLOW_RANGE, 32);
    }

    public double strictness() { return STRICT[Math.floorMod(getPersonality(), 3)]; }
    public double viewRange() { return RANGE[Math.floorMod(getPersonality(), 3)]; }
    public double chaseThreshold() { return CHASE[Math.floorMod(getPersonality(), 3)]; }
    public String personalityName() { return PERS[Math.floorMod(getPersonality(), 3)]; }

    @Override
    public void initIdentity(RandomSource r) {
        setPersonality(r.nextInt(3));
        setSkin(r.nextInt(3));
        String title = r.nextBoolean() ? "Mr. " : "Ms. ";
        setCustomName(Component.literal(title + NAMES[r.nextInt(NAMES.length)]));
        setCustomNameVisible(true);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.WRITABLE_BOOK));
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new CatchGoal(this));
        goalSelector.addGoal(2, new PatrolGoal(this));
        goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8F));
        goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.7) {
            @Override public boolean canUse() { return phase() == SchoolSchedule.Phase.FREE && super.canUse(); }
        });
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        if (catchCooldown > 0) catchCooldown--;
        if (sayCooldown > 0) sayCooldown--;
        if (tickCount % 10 == 0) scan();
        if (tickCount % 20 == 0) examLogic();
    }

    /** Observe students: suspicious behaviour in line of sight raises suspicion. */
    private void scan() {
        List<ServerPlayer> list = ((ServerLevel) level()).getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(viewRange()));
        for (ServerPlayer sp : list) {
            if (sp.isCreative() || sp.isSpectator() || sp.isInvisible()) continue;
            boolean exam = ExamManager.SESSIONS.containsKey(sp.getUUID());
            double dist = distanceTo(sp);
            if (sp.isCrouching() && !exam && dist > viewRange() * 0.5) continue; // sneaking past
            if (!hasLineOfSight(sp)) continue;
            Vec3 look = getViewVector(1F).normalize();
            Vec3 to = sp.position().subtract(position()).normalize();
            if (look.dot(to) < -0.2) continue; // behind the teacher's back
            double add = 0;
            if (sp.isSprinting()) add += 1.5;
            if (exam && sp.isCrouching()) add += 2;
            if (sp.getMainHandItem().is(ModRegistry.CHEAT_SHEET.get()) || sp.getOffhandItem().is(ModRegistry.CHEAT_SHEET.get()))
                add += exam ? 6 : 2;
            if (add > 0) {
                PlayerStats.addSuspicion(sp, add * strictness());
                if (add >= 2) getLookControl().setLookAt(sp, 30, 30);
            }
        }
    }

    /** Teachers start and finish exams during the exam period. */
    private void examLogic() {
        ServerLevel sl = (ServerLevel) level();
        SchoolSchedule.Phase ph = phase();
        long day = sl.getDayTime() / 24000L;
        for (ServerPlayer p : sl.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(40))) {
            if (p.isSpectator()) continue;
            ExamManager.Session s = ExamManager.SESSIONS.get(p.getUUID());
            if (ph == SchoolSchedule.Phase.EXAM && s == null && "student".equals(PlayerStats.role(p))
                    && !PlayerStats.graduated(p) && PlayerStats.tag(p).getLong("examDay") != day + 1) {
                PlayerStats.tag(p).putLong("examDay", day + 1);
                Chat.say(p, getName().getString(), "Pencils ready. The exam begins now!");
                talkFor(60);
                ExamManager.start(p, false, true);
            } else if (ph != SchoolSchedule.Phase.EXAM && s != null && s.auto) {
                Chat.say(p, getName().getString(), "Time is up, pencils down!");
                talkFor(60);
                ExamManager.finish(p, true);
            }
        }
    }

    /** Called when something suspicious happened near this teacher. */
    public void alertedBy(ServerPlayer p, double amount) {
        PlayerStats.addSuspicion(p, amount * strictness());
        getLookControl().setLookAt(p, 40, 40);
        if (sayCooldown == 0) {
            sayCooldown = 100;
            String[] l = SPOT[Math.floorMod(getPersonality(), 3)];
            Chat.say(p, getName().getString(), l[getRandom().nextInt(l.length)]);
            talkFor(50);
        }
    }

    @Override
    protected void reactToAttack(ServerPlayer p) {
        alertedBy(p, 60);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!level().isClientSide && player instanceof ServerPlayer sp) {
            String[] g = GREET[Math.floorMod(getPersonality(), 3)];
            Chat.say(sp, getName().getString() + " (" + personalityName() + ")", g[getRandom().nextInt(g.length)]);
            talkFor(60);
            getLookControl().setLookAt(sp, 30, 30);
            net.minecraft.network.chat.MutableComponent row = Component.empty();
            if (ExamManager.SESSIONS.containsKey(sp.getUUID())) row.append(Chat.button("Hand in exam", "/school exam finish"));
            else {
                row.append(Chat.button("Take exam", "/school exam start"));
                if (PlayerStats.finalEligible(sp)) row.append(Chat.button("FINAL EXAM", "/school final"));
            }
            row.append(Chat.button("My record", "/school status"));
            row.append(Chat.button("Cafeteria shop", "/school shop"));
            row.append(Chat.button("Rules", "/school rules"));
            sp.sendSystemMessage(row);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    // ---------------- goals ----------------
    static class PatrolGoal extends Goal {
        private final TeacherEntity t;
        private int wait;
        private int limit;
        PatrolGoal(TeacherEntity t) { this.t = t; setFlags(EnumSet.of(Flag.MOVE)); }

        @Override public boolean canUse() {
            SchoolSchedule.Phase p = t.phase();
            if (p == SchoolSchedule.Phase.FREE) return false;
            if (!(t.level() instanceof ServerLevel sl)) return false;
            return !SchoolData.get(sl.getServer()).desks.isEmpty() && t.getRandom().nextInt(20) == 0;
        }
        @Override public void start() {
            ServerLevel sl = (ServerLevel) t.level();
            SchoolData d = SchoolData.get(sl.getServer());
            SchoolSchedule.Phase p = t.phase();
            BlockPos dest;
            if ((p == SchoolSchedule.Phase.LUNCH || p == SchoolSchedule.Phase.RECESS) && d.cafeteria != null)
                dest = d.cafeteria.offset(t.getRandom().nextInt(9) - 4, 0, t.getRandom().nextInt(7) - 3);
            else dest = d.desks.get(t.getRandom().nextInt(d.desks.size())).offset(1, 0, 0);
            t.getNavigation().moveTo(dest.getX() + 0.5, dest.getY(), dest.getZ() + 0.5, 0.9);
            wait = 0;
            limit = 60 + t.getRandom().nextInt(80);
        }
        @Override public boolean canContinueToUse() { return wait < limit; }
        @Override public void tick() { if (t.getNavigation().isDone()) wait++; else if (wait < limit && t.tickCount % 200 == 0) wait += 20; }
    }

    static class CatchGoal extends Goal {
        private final TeacherEntity t;
        private ServerPlayer target;
        CatchGoal(TeacherEntity t) { this.t = t; setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override public boolean canUse() {
            if (t.catchCooldown > 0) return false;
            for (ServerPlayer p : ((ServerLevel) t.level()).getEntitiesOfClass(ServerPlayer.class, t.getBoundingBox().inflate(24))) {
                if (p.isCreative() || p.isSpectator()) continue;
                if (PlayerStats.suspicion(p) >= t.chaseThreshold()) { target = p; return true; }
            }
            return false;
        }
        @Override public boolean canContinueToUse() {
            return target != null && target.isAlive() && t.catchCooldown == 0 && PlayerStats.suspicion(target) >= 30
                    && t.distanceToSqr(target) < 30 * 30;
        }
        @Override public void start() {
            Chat.say(target, t.getName().getString(), "You there! Come here, right now!");
            t.talkFor(60);
        }
        @Override public void tick() {
            t.getLookControl().setLookAt(target, 30, 30);
            if (t.tickCount % 5 == 0) t.getNavigation().moveTo(target, 1.25);
            if (t.distanceToSqr(target) < 2.5 * 2.5) {
                PlayerStats.caught(target, t);
                t.catchCooldown = 300;
            }
        }
        @Override public void stop() { target = null; t.getNavigation().stop(); }
    }
}
