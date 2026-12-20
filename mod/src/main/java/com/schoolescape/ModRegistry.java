package com.schoolescape;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModRegistry {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, SchoolEscape.MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, SchoolEscape.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SchoolEscape.MODID);

    public static final RegistryObject<EntityType<TeacherEntity>> TEACHER = ENTITIES.register("teacher",
            () -> EntityType.Builder.of(TeacherEntity::new, MobCategory.CREATURE).sized(0.6F, 1.8F).clientTrackingRange(10).build("teacher"));
    public static final RegistryObject<EntityType<StudentEntity>> STUDENT = ENTITIES.register("student",
            () -> EntityType.Builder.of(StudentEntity::new, MobCategory.CREATURE).sized(0.6F, 1.8F).clientTrackingRange(10).build("student"));

    public static final RegistryObject<Item> TEACHER_EGG = ITEMS.register("teacher_spawn_egg",
            () -> new ForgeSpawnEggItem(TEACHER, 0x333344, 0xAA2222, new Item.Properties()));
    public static final RegistryObject<Item> STUDENT_EGG = ITEMS.register("student_spawn_egg",
            () -> new ForgeSpawnEggItem(STUDENT, 0x2255AA, 0xEEEEEE, new Item.Properties()));
    public static final RegistryObject<Item> CHEAT_SHEET = ITEMS.register("cheat_sheet",
            () -> new CheatSheetItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> LUNCH_TRAY = ITEMS.register("lunch_tray",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(8).saturationMod(0.8F).build())));
    public static final RegistryObject<Item> DIPLOMA = ITEMS.register("diploma",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.schoolescape"))
                    .icon(() -> new ItemStack(DIPLOMA.get()))
                    .displayItems((params, out) -> {
                        out.accept(TEACHER_EGG.get());
                        out.accept(STUDENT_EGG.get());
                        out.accept(CHEAT_SHEET.get());
                        out.accept(LUNCH_TRAY.get());
                        out.accept(DIPLOMA.get());
                    }).build());
}
