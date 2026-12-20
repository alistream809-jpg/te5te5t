package com.schoolescape.client;

import com.schoolescape.ModRegistry;
import com.schoolescape.SchoolEscape;
import com.schoolescape.SchoolNpc;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SchoolEscape.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.<SchoolNpc>registerEntityRenderer(ModRegistry.TEACHER.get(), ctx -> new SchoolNpcRenderer(ctx, "teacher", 3));
        e.<SchoolNpc>registerEntityRenderer(ModRegistry.STUDENT.get(), ctx -> new SchoolNpcRenderer(ctx, "student", 6));
    }
}
