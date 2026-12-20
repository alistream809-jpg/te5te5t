package com.schoolescape;

import net.minecraft.world.entity.EntityType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(SchoolEscape.MODID)
public class SchoolEscape {
    public static final String MODID = "schoolescape";

    public SchoolEscape() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModRegistry.ENTITIES.register(bus);
        ModRegistry.ITEMS.register(bus);
        ModRegistry.TABS.register(bus);
        bus.addListener(this::attributes);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, SchoolConfig.SPEC, "schoolescape-common.toml");
        MinecraftForge.EVENT_BUS.register(new SchoolEvents());
    }

    private void attributes(EntityAttributeCreationEvent e) {
        e.put(ModRegistry.TEACHER.get(), TeacherEntity.createAttributes().build());
        e.put(ModRegistry.STUDENT.get(), StudentEntity.createAttributes().build());
    }
}
