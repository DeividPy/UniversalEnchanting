package com.universalenchanting;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ArcaneEnchantingTableBlock extends Block {

    private static final VoxelShape SHAPE =
            Block.box(0, 0, 0, 16, 12, 16);

    public ArcaneEnchantingTableBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(
            BlockState state,
            BlockGetter level,
            BlockPos pos,
            CollisionContext context) {

        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            BlockHitResult hitResult) {

        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {

            boolean advanced = state.is(
                    ExampleMod.ADVANCED_ENCHANTING_TABLE.get());

            Component title = Component.translatable(
                    advanced
                            ? "block.universal_enchanting.advanced_enchanting_table"
                            : "block.universal_enchanting.basic_enchanting_table");

            serverPlayer.openMenu(new SimpleMenuProvider(
                    (id, inventory, menuPlayer) ->
                            new ArcaneEnchantingMenu(
                                    advanced
                                            ? ExampleMod.ADVANCED_MENU.get()
                                            : ExampleMod.BASIC_MENU.get(),
                                    id,
                                    inventory,
                                    ContainerLevelAccess.create(level, pos),
                                    advanced),
                    title));
        }

        return InteractionResult.SUCCESS;
    }
}