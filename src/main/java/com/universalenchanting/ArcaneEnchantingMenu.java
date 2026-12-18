package com.universalenchanting;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

public class ArcaneEnchantingMenu extends AbstractContainerMenu {

    private final SimpleContainer enchantingInventory =
            new SimpleContainer(1);

    private final ContainerLevelAccess access;
    private final boolean advanced;

    public ArcaneEnchantingMenu(
            MenuType<?> menuType,
            int containerId,
            Inventory playerInventory,
            ContainerLevelAccess access,
            boolean advanced) {

        super(menuType, containerId);

        this.access = access;
        this.advanced = advanced;

        addSlot(new Slot(enchantingInventory, 0, 20, 30) {
            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        addStandardInventorySlots(playerInventory, 48, 140);
    }

    public boolean isAdvanced() {
        return advanced;
    }

    public ItemStack getEnchantingItem() {
        return enchantingInventory.getItem(0);
    }

    public int getCurrentLevel(
            Holder<Enchantment> enchantment) {

        return EnchantmentHelper
                .getEnchantmentsForCrafting(getEnchantingItem())
                .getLevel(enchantment);
    }

    public int getCost(
            Holder<Enchantment> enchantment,
            int level) {

        int currentLevel = getCurrentLevel(enchantment);

        long cost = 2L
                * Math.max(1, enchantment.value().getAnvilCost())
                * Math.max(0, level - currentLevel);

        return (int) Math.min(Integer.MAX_VALUE, cost);
    }

    public boolean applyEnchantment(
            ServerPlayer player,
            ResourceKey<Enchantment> enchantmentKey,
            int level) {

        return applyEnchantments(
                player,
                Map.of(enchantmentKey, level));
    }

    public boolean applyEnchantments(
            ServerPlayer player,
            Map<ResourceKey<Enchantment>, Integer> requested) {

        if (player.containerMenu != this
                || !stillValid(player)
                || player.isSpectator()
                || requested.isEmpty()
                || requested.size() > 256) {

            return false;
        }

        ItemStack stack = getEnchantingItem();

        if (stack.isEmpty() || stack.getCount() != 1) {
            return false;
        }

        Map<ResourceKey<Enchantment>,
                Holder.Reference<Enchantment>> available =
                new HashMap<>();

        for (Holder.Reference<Enchantment> enchantment :
                ArcaneEnchantmentHelper.getAvailableEnchantments(
                        player.level().registryAccess(),
                        stack,
                        advanced)) {

            available.put(enchantment.key(), enchantment);
        }

        Map<Holder.Reference<Enchantment>, Integer> validated =
                new LinkedHashMap<>();

        long totalCost = 0;

        for (Map.Entry<ResourceKey<Enchantment>, Integer> entry :
                requested.entrySet()) {

            Holder.Reference<Enchantment> enchantment =
                    available.get(entry.getKey());

            if (enchantment == null) {
                return false;
            }

            int level = entry.getValue();

            if (level <= getCurrentLevel(enchantment)
                    || level < enchantment.value().getMinLevel()
                    || level > enchantment.value().getMaxLevel()) {

                return false;
            }

            for (Holder<Enchantment> existing :
                    validated.keySet()) {

                if (!Enchantment.areCompatible(
                        existing, enchantment)) {

                    return false;
                }
            }

            totalCost += getCost(enchantment, level);

            if (totalCost > Integer.MAX_VALUE) {
                return false;
            }

            validated.put(enchantment, level);
        }

        if (!player.getAbilities().instabuild
                && player.experienceLevel < totalCost) {

            player.sendSystemMessage(
                    Component.literal(
                            "No tienes suficiente experiencia"));

            return false;
        }

        ItemStack result = stack.copy();

        if (result.is(Items.BOOK)) {
            result = result.transmuteCopy(Items.ENCHANTED_BOOK);
        }

        EnchantmentHelper.updateEnchantments(
                result,
                enchantments ->
                        validated.forEach(
                                (enchantment, level) ->
                                        enchantments.upgrade(
                                                enchantment, level)));

        if (!player.getAbilities().instabuild) {

            player.giveExperienceLevels(-(int) totalCost);
        }

        enchantingInventory.setItem(0, result);

        broadcastChanges();

        return true;
    }

    @Override
    public boolean stillValid(Player player) {

        return stillValid(
                access,
                player,
                advanced
                        ? ExampleMod.ADVANCED_ENCHANTING_TABLE.get()
                        : ExampleMod.BASIC_ENCHANTING_TABLE.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public void removed(Player player) {

        super.removed(player);

        access.execute((level, pos) ->
                clearContainer(player, enchantingInventory));
    }
}