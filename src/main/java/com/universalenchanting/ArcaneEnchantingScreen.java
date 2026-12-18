package com.universalenchanting;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public class ArcaneEnchantingScreen
        extends AbstractContainerScreen<ArcaneEnchantingMenu> {

    private static final int VISIBLE_ROWS = 4;

    private final Map<ResourceKey<Enchantment>, Integer> selectedLevels =
            new LinkedHashMap<>();

    private final Button[] minusButtons =
            new Button[VISIBLE_ROWS];

    private final Button[] plusButtons =
            new Button[VISIBLE_ROWS];

    private List<Holder.Reference<Enchantment>> enchantments =
            List.of();

    private ItemStack previousItem = ItemStack.EMPTY;

    private Button enchantButton;

    private int scrollOffset = 0;

    public ArcaneEnchantingScreen(
            ArcaneEnchantingMenu menu,
            Inventory inventory,
            Component title) {

        super(menu, inventory, title, 256, 220);
    }

    @Override
    protected void init() {

        super.init();

        for (int row = 0; row < VISIBLE_ROWS; row++) {

            final int index = row;

            int y = topPos + 42 + row * 14;

            minusButtons[row] = addRenderableWidget(
                    Button.builder(
                                    Component.literal("-"),
                                    button -> changeLevel(index, -1))
                            .bounds(leftPos + 176, y, 15, 13)
                            .build());

            plusButtons[row] = addRenderableWidget(
                    Button.builder(
                                    Component.literal("+"),
                                    button -> changeLevel(index, 1))
                            .bounds(leftPos + 229, y, 15, 13)
                            .build());
        }

        enchantButton = addRenderableWidget(
                Button.builder(
                                Component.literal("Encantar"),
                                button -> applySelected())
                        .bounds(leftPos + 180, topPos + 103, 64, 15)
                        .build());

        refreshEnchantments();
    }

    @Override
    protected void containerTick() {

        super.containerTick();

        refreshEnchantments();
    }

    private void refreshEnchantments() {

        Minecraft minecraft = Minecraft.getInstance();

        ItemStack currentItem = menu.getEnchantingItem();

        if (!ItemStack.matches(previousItem, currentItem)) {

            selectedLevels.clear();

            scrollOffset = 0;

            previousItem = currentItem.copy();
        }

        if (minecraft.level == null) {

            enchantments = List.of();

        } else {

            enchantments =
                    ArcaneEnchantmentHelper.getAvailableEnchantments(
                            minecraft.level.registryAccess(),
                            currentItem,
                            menu.isAdvanced());
        }

        selectedLevels.keySet().removeIf(key ->
                enchantments.stream()
                        .noneMatch(enchantment ->
                                enchantment.key().equals(key)));

        scrollOffset = Math.max(
                0,
                Math.min(
                        scrollOffset,
                        Math.max(
                                0,
                                enchantments.size() - VISIBLE_ROWS)));

        updateButtons();
    }

    private Holder.Reference<Enchantment> getEntry(int row) {

        int index = scrollOffset + row;

        if (index < 0 || index >= enchantments.size()) {
            return null;
        }

        return enchantments.get(index);
    }

    private boolean isCompatible(
            Holder.Reference<Enchantment> enchantment) {

        for (Holder.Reference<Enchantment> other : enchantments) {

            if (other.key().equals(enchantment.key())) {
                continue;
            }

            if (selectedLevels.containsKey(other.key())
                    && !Enchantment.areCompatible(
                    enchantment, other)) {

                return false;
            }
        }

        return true;
    }

    private int getSelectedLevel(
            Holder.Reference<Enchantment> enchantment) {

        return selectedLevels.getOrDefault(
                enchantment.key(), 0);
    }

    private void changeLevel(int row, int amount) {

        Holder.Reference<Enchantment> enchantment =
                getEntry(row);

        if (enchantment == null) {
            return;
        }

        int selectedLevel = getSelectedLevel(enchantment);

        int minimum = Math.max(
                enchantment.value().getMinLevel(),
                menu.getCurrentLevel(enchantment) + 1);

        int maximum = enchantment.value().getMaxLevel();

        if (amount > 0) {

            if (!isCompatible(enchantment)) {
                return;
            }

            if (selectedLevel == 0
                    && selectedLevels.size() >= 256) {
                return;
            }

            if (selectedLevel == 0) {
                selectedLevel = minimum;
            } else {
                selectedLevel++;
            }

            selectedLevel = Math.min(
                    selectedLevel, maximum);

        } else if (selectedLevel > 0) {

            if (selectedLevel <= minimum) {
                selectedLevel = 0;
            } else {
                selectedLevel--;
            }
        }

        if (selectedLevel == 0) {

            selectedLevels.remove(enchantment.key());

        } else {

            selectedLevels.put(
                    enchantment.key(), selectedLevel);
        }

        updateButtons();
    }

    private long getTotalCost() {

        long total = 0;

        for (Holder.Reference<Enchantment> enchantment :
                enchantments) {

            int level = getSelectedLevel(enchantment);

            if (level > 0) {

                total += menu.getCost(
                        enchantment, level);
            }
        }

        return total;
    }

    private void updateButtons() {

        for (int row = 0; row < VISIBLE_ROWS; row++) {

            Holder.Reference<Enchantment> enchantment =
                    getEntry(row);

            boolean visible = enchantment != null;

            minusButtons[row].visible = visible;
            plusButtons[row].visible = visible;

            if (!visible) {

                minusButtons[row].active = false;
                plusButtons[row].active = false;

                continue;
            }

            int selectedLevel =
                    getSelectedLevel(enchantment);

            minusButtons[row].active = selectedLevel > 0;

            plusButtons[row].active =
                    isCompatible(enchantment)
                            && selectedLevel
                            < enchantment.value().getMaxLevel()
                            && (selectedLevel > 0
                            || selectedLevels.size() < 256);
        }

        Minecraft minecraft = Minecraft.getInstance();

        long totalCost = getTotalCost();

        enchantButton.active =
                !selectedLevels.isEmpty()
                        && minecraft.player != null
                        && totalCost <= Integer.MAX_VALUE
                        && (minecraft.player.getAbilities().instabuild
                        || minecraft.player.experienceLevel >= totalCost);
    }

    private void applySelected() {

        refreshEnchantments();

        if (selectedLevels.isEmpty()
                || !enchantButton.active) {

            return;
        }

        ClientPacketDistributor.sendToServer(
                new ArcaneEnchantPayload(
                        menu.containerId,
                        selectedLevels));

        selectedLevels.clear();

        updateButtons();
    }

    @Override
    public void extractBackground(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick) {

        super.extractBackground(
                graphics, mouseX, mouseY, partialTick);

        int accentColor = menu.isAdvanced()
                ? 0xFFAD65E8
                : 0xFF529DDB;

        graphics.fill(
                leftPos, topPos,
                leftPos + imageWidth,
                topPos + imageHeight,
                accentColor);

        graphics.fill(
                leftPos + 2, topPos + 2,
                leftPos + imageWidth - 2,
                topPos + imageHeight - 2,
                0xFF24212F);

        graphics.fill(
                leftPos + 8, topPos + 22,
                leftPos + 248, topPos + 120,
                0xFF17151F);

        for (Slot slot : menu.slots) {

            int x = leftPos + slot.x;
            int y = topPos + slot.y;

            graphics.fill(
                    x - 1, y - 1,
                    x + 17, y + 17,
                    0xFF686474);

            graphics.fill(
                    x, y,
                    x + 16, y + 16,
                    0xFF363241);
        }

        graphics.text(
                font, title.getString(),
                leftPos + 10, topPos + 8,
                accentColor);

        graphics.text(
                font, "Objeto",
                leftPos + 12, topPos + 52,
                0xFFAAAAAA);

        graphics.text(
                font, "Encantamientos disponibles",
                leftPos + 55, topPos + 28,
                0xFFFFFFFF);

        graphics.text(
                font, "Inventario",
                leftPos + 48, topPos + 128,
                0xFFFFFFFF);

        if (enchantments.isEmpty()) {

            graphics.text(
                    font,
                    menu.getEnchantingItem().isEmpty()
                            ? "Introduce un objeto"
                            : "Sin encantamientos disponibles",
                    leftPos + 55,
                    topPos + 49,
                    0xFFAAAAAA);
        }

        for (int row = 0; row < VISIBLE_ROWS; row++) {

            Holder.Reference<Enchantment> enchantment =
                    getEntry(row);

            if (enchantment == null) {
                break;
            }

            int level = getSelectedLevel(enchantment);

            boolean compatible =
                    isCompatible(enchantment);

            int y = topPos + 42 + row * 14;

            graphics.fill(
                    leftPos + 52, y,
                    leftPos + 245, y + 13,
                    level > 0
                            ? 0xFF41364F
                            : 0xFF292530);

            String name =
                    enchantment.value().description().getString();

            int currentLevel =
                    menu.getCurrentLevel(enchantment);

            if (currentLevel > 0) {

                name += " (" + currentLevel + ")";
            }

            name = font.plainSubstrByWidth(name, 116);

            graphics.text(
                    font, name,
                    leftPos + 55, y + 3,
                    !compatible
                            ? 0xFF666666
                            : level > 0
                            ? accentColor
                            : 0xFFFFFFFF);

            String levelText =
                    level + "/" + enchantment.value().getMaxLevel();

            graphics.text(
                    font,
                    levelText,
                    leftPos + 210 - font.width(levelText) / 2,
                    y + 3,
                    level > 0
                            ? accentColor
                            : 0xFFAAAAAA);
        }

        graphics.text(
                font,
                font.plainSubstrByWidth(
                        "Coste: " + getTotalCost() + " niveles", 160),
                leftPos + 12,
                topPos + 107,
                enchantButton.active
                        ? 0xFF72E58A
                        : 0xFFAAAAAA);

        if (enchantments.size() > VISIBLE_ROWS) {

            graphics.text(
                    font, "Rueda",
                    leftPos + 12,
                    topPos + 85,
                    0xFFAAAAAA);
        }
    }

    @Override
    public boolean mouseScrolled(
            double mouseX,
            double mouseY,
            double scrollX,
            double scrollY) {

        if (mouseX >= leftPos + 50
                && mouseX < leftPos + 248
                && mouseY >= topPos + 22
                && mouseY < topPos + 101) {

            int maxScroll = Math.max(
                    0, enchantments.size() - VISIBLE_ROWS);

            scrollOffset += scrollY > 0 ? -1 : 1;

            scrollOffset = Math.max(
                    0, Math.min(scrollOffset, maxScroll));

            updateButtons();

            return true;
        }

        return super.mouseScrolled(
                mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    protected void extractLabels(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY) {
    }
}