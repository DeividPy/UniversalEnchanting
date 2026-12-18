package com.universalenchanting;

import java.util.Comparator;
import java.util.List;

import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

public class ArcaneEnchantmentHelper {

    public static List<Holder.Reference<Enchantment>> getAvailableEnchantments(
            RegistryAccess registries,
            ItemStack stack,
            boolean advanced) {

        if (stack.isEmpty()) {
            return List.of();
        }

        boolean book = stack.is(Items.BOOK)
                || stack.is(Items.ENCHANTED_BOOK);

        ItemEnchantments currentEnchantments =
                EnchantmentHelper.getEnchantmentsForCrafting(stack);

        return registries.lookupOrThrow(Registries.ENCHANTMENT)
                .listElements()
                .filter(enchantment ->
                        advanced || enchantment.is(
                                EnchantmentTags.IN_ENCHANTING_TABLE))
                .filter(enchantment ->
                        book || stack.supportsEnchantment(enchantment))
                .filter(enchantment ->
                        currentEnchantments.getLevel(enchantment)
                                < enchantment.value().getMaxLevel())
                .filter(enchantment ->
                        currentEnchantments.keySet().stream()
                                .allMatch(existing ->
                                        existing.equals(enchantment)
                                                || Enchantment.areCompatible(
                                                existing, enchantment)))
                .sorted(Comparator.comparing(
                        enchantment -> enchantment.key().toString()))
                .toList();
    }
}