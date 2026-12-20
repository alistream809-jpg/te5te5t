package com.schoolescape;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;

public class Chat {
    public static MutableComponent button(String label, String command) {
        return Component.literal("[" + label + "] ").setStyle(Style.EMPTY
                .withColor(ChatFormatting.GREEN)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(command))));
    }

    public static void say(ServerPlayer p, String who, String msg) {
        p.sendSystemMessage(Component.literal("<" + who + "> ").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(msg).withStyle(ChatFormatting.WHITE)));
    }

    public static void info(ServerPlayer p, String msg) {
        p.sendSystemMessage(Component.literal(msg).withStyle(ChatFormatting.GRAY));
    }
}
