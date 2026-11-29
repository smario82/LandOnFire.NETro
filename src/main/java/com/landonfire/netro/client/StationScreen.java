package com.landonfire.netro.client;

import com.landonfire.netro.menu.StationMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public class StationScreen extends AbstractContainerScreen<StationMenu> {

    private Button confirmButton;

    public StationScreen(StationMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, 316, 196);
    }

    @Override
    protected void init() {
        super.init();

        for (int row = 0; row < 5; row++) {
            int groupX = (row < 3) ? (this.leftPos + 12 + row * 100) : (this.leftPos + 62 + (row - 3) * 100);
            int groupY = (row < 3) ? (this.topPos + 28) : (this.topPos + 88);

            for (int color = 0; color < 16; color++) {
                int subCol = color % 8;
                int subRow = color / 8;

                int btnX = groupX + subCol * 11;
                int btnY = groupY + subRow * 20;
                int buttonId = row * 16 + color;
                ItemStack icon = StationMenu.getItemForCategoryAndColor(row, color);

                this.addRenderableWidget(new ItemSelectButton(btnX, btnY, 11, 20, icon, buttonId));
            }
        }

        this.confirmButton = Button.builder(Component.translatable("gui.netro.station.confirm"), btn -> {
            if (this.menu.areAllSlotsFilled() && this.minecraft != null && this.minecraft.gameMode != null) {
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 100);
                this.onClose();
            }
        }).bounds(this.leftPos + 196, this.topPos + 163, 75, 20).build();

        this.addRenderableWidget(this.confirmButton);
    }

    @Override
    public void containerTick() {
        super.containerTick();
        if (this.confirmButton != null) {
            this.confirmButton.active = this.menu.areAllSlotsFilled();
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(this.leftPos, this.topPos, this.leftPos + this.imageWidth, this.topPos + this.imageHeight, 0xFFC6C6C6);
        graphics.outline(this.leftPos, this.topPos, this.imageWidth, this.imageHeight, 0xFF000000);

        for (int i = 0; i < 5; i++) {
            int slotX = this.leftPos + 77 + i * 22;
            int slotY = this.topPos + 164;
            graphics.fill(slotX, slotY, slotX + 18, slotY + 18, 0xFF8B8B8B);
            graphics.outline(slotX, slotY, 18, 18, 0xFF373737);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(this.font, this.title, 10, 8, 0xFF404040, false);

        graphics.text(this.font, Component.translatable("gui.netro.station.glass"), 12, 18, 0xFF404040, false);
        graphics.text(this.font, Component.translatable("gui.netro.station.wool"), 112, 18, 0xFF404040, false);
        graphics.text(this.font, Component.translatable("gui.netro.station.concrete"), 212, 18, 0xFF404040, false);
        graphics.text(this.font, Component.translatable("gui.netro.station.pane"), 62, 78, 0xFF404040, false);
        graphics.text(this.font, Component.translatable("gui.netro.station.bed"), 162, 78, 0xFF404040, false);
        graphics.text(this.font, Component.translatable("gui.netro.station.selected"), 78, 152, 0xFF404040, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        this.extractTooltip(graphics, mouseX, mouseY);
    }

    private class ItemSelectButton extends Button {
        private final ItemStack icon;

        public ItemSelectButton(int x, int y, int width, int height, ItemStack icon, int buttonId) {
            super(x, y, width, height, Component.empty(), btn -> {
                if (minecraft != null && minecraft.gameMode != null) {
                    minecraft.gameMode.handleInventoryButtonClick(menu.containerId, buttonId);
                }
            }, DEFAULT_NARRATION);
            this.icon = icon;
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            int bgColor = this.isHovered() ? 0xFFA0A0FF : 0xFF8B8B8B;
            graphics.fill(this.getX(), this.getY(), this.getX() + this.width, this.getY() + this.height, bgColor);
            graphics.outline(this.getX(), this.getY(), this.width, this.height, 0xFF373737);
            graphics.item(this.icon, this.getX() - 2, this.getY() + 2);

            if (this.isHovered()) {
                graphics.setTooltipForNextFrame(font, this.icon, mouseX, mouseY);
            }
        }
    }
}



