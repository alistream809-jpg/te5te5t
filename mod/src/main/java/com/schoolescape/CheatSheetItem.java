package com.schoolescape;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class CheatSheetItem extends Item {
    public CheatSheetItem(Properties p) { super(p); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            int ans = ExamManager.revealAnswer(sp);
            if (ans < 0) {
                sp.displayClientMessage(Component.literal("Nothing to cheat on right now."), true);
                return InteractionResultHolder.fail(stack);
            }
            double sus = ExamManager.isFinal(sp) ? 60 : 12;
            if (SchoolEvents.teacherWatching(sp, 12)) sus += 45;
            PlayerStats.addSuspicion(sp, sus);
            sp.sendSystemMessage(Component.literal("Cheat sheet: the answer is option " + ans + ".").withStyle(ChatFormatting.DARK_AQUA));
            if (!sp.getAbilities().instabuild) stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
