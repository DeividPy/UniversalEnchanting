package com.universalenchanting;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.material.MapColor;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(ExampleMod.MODID)
public class ExampleMod {

    public static final String MODID = "universal_enchanting";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(MODID);

    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(MODID);

    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, MODID);

    public static final DeferredBlock<ArcaneEnchantingTableBlock> BASIC_ENCHANTING_TABLE =
            BLOCKS.registerBlock(
                    "basic_enchanting_table",
                    ArcaneEnchantingTableBlock::new,
                    p -> p.mapColor(MapColor.STONE)
                            .strength(5.0F, 1200.0F)
                            .requiresCorrectToolForDrops()
                            .noOcclusion());

    public static final DeferredBlock<ArcaneEnchantingTableBlock> ADVANCED_ENCHANTING_TABLE =
            BLOCKS.registerBlock(
                    "advanced_enchanting_table",
                    ArcaneEnchantingTableBlock::new,
                    p -> p.mapColor(MapColor.STONE)
                            .strength(5.0F, 1200.0F)
                            .requiresCorrectToolForDrops()
                            .noOcclusion()
                            .lightLevel(state -> 7));

    public static final DeferredItem<BlockItem> BASIC_ENCHANTING_TABLE_ITEM =
            ITEMS.registerSimpleBlockItem(
                    "basic_enchanting_table",
                    BASIC_ENCHANTING_TABLE);

    public static final DeferredItem<BlockItem> ADVANCED_ENCHANTING_TABLE_ITEM =
            ITEMS.registerSimpleBlockItem(
                    "advanced_enchanting_table",
                    ADVANCED_ENCHANTING_TABLE);

    public static final DeferredHolder<MenuType<?>, MenuType<ArcaneEnchantingMenu>> BASIC_MENU =
            MENUS.register("basic_enchanting_menu",
                    () -> new MenuType<>(
                            (id, inventory) -> new ArcaneEnchantingMenu(
                                    ExampleMod.BASIC_MENU.get(),
                                    id,
                                    inventory,
                                    ContainerLevelAccess.NULL,
                                    false),
                            FeatureFlags.DEFAULT_FLAGS));

    public static final DeferredHolder<MenuType<?>, MenuType<ArcaneEnchantingMenu>> ADVANCED_MENU =
            MENUS.register("advanced_enchanting_menu",
                    () -> new MenuType<>(
                            (id, inventory) -> new ArcaneEnchantingMenu(
                                    ExampleMod.ADVANCED_MENU.get(),
                                    id,
                                    inventory,
                                    ContainerLevelAccess.NULL,
                                    true),
                            FeatureFlags.DEFAULT_FLAGS));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ENCHANTING_TAB =
            CREATIVE_MODE_TABS.register(
                    "enchanting_tab",
                    () -> CreativeModeTab.builder()
                            .title(Component.translatable("itemGroup.universal_enchanting"))
                            .withTabsBefore(CreativeModeTabs.COMBAT)
                            .icon(() -> BASIC_ENCHANTING_TABLE_ITEM.get().getDefaultInstance())
                            .displayItems((parameters, output) -> {
                                output.accept(BASIC_ENCHANTING_TABLE_ITEM.get());
                                output.accept(ADVANCED_ENCHANTING_TABLE_ITEM.get());
                            })
                            .build());

    public ExampleMod(IEventBus modEventBus, ModContainer modContainer) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);
        MENUS.register(modEventBus);
    }
}