package com.landonfire.netro.menu;

import com.landonfire.netro.CustomRailsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

public class StationMenu extends AbstractContainerMenu {

    private final SimpleContainer selectedSlots = new SimpleContainer(5);
    private final BlockPos blockPos;

    // Ordine standard dei 16 colori di Minecraft
    public static final DyeColor[] COLORS = DyeColor.values();

    public StationMenu(int containerId, Inventory playerInventory, net.minecraft.network.FriendlyByteBuf extraData) {
        this(containerId, playerInventory, extraData.readBlockPos());
    }

    public StationMenu(int containerId, Inventory playerInventory, BlockPos pos) {
        super(CustomRailsMod.STATION_MENU.get(), containerId);
        this.blockPos = pos;

        // I 5 slot di anteprima in basso (non modificabili trascinando oggetti a mano)
        for (int i = 0; i < 5; i++) {
            this.addSlot(new Slot(this.selectedSlots, i, 78 + i * 22, 165) {
                @Override
                public boolean mayPlace(ItemStack stack) { return false; }
                @Override
                public boolean mayPickup(Player player) { return false; }
            });
        }
    }

    // Restituisce l'oggetto esatto per riga (0..4) e colore (0..15)
    public static ItemStack getItemForCategoryAndColor(int row, int colorIndex) {
        DyeColor color = COLORS[colorIndex];
        String colorName = color.getName();
        String itemId = switch (row) {
            case 0 -> colorName + "_stained_glass";
            case 1 -> colorName + "_wool";
            case 2 -> colorName + "_concrete";
            case 3 -> colorName + "_stained_glass_pane";
            case 4 -> colorName + "_bed";
            default -> "air";
        };
        Item item = BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(itemId));
        return new ItemStack(item);
    }

    // Gestisce i clic sui pulsanti della GUI lato Server
    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        // ID 0..79 = Selezione di un colore nelle 5 righe (riga * 16 + colore)
        if (buttonId >= 0 && buttonId < 80) {
            int row = buttonId / 16;
            int colorIndex = buttonId % 16;
            this.selectedSlots.setItem(row, getItemForCategoryAndColor(row, colorIndex));
            this.broadcastChanges();
            return true;
        }

        // ID 100 = Pulsante CONFERMA
        if (buttonId == 100 && areAllSlotsFilled()) {
            Level level = player.level();
            if (!level.isClientSide()) {
                dispenseItemsDownward(level);
            }
            return true;
        }

        return false;
    }

    public boolean areAllSlotsFilled() {
        for (int i = 0; i < 5; i++) {
            if (this.selectedSlots.getItem(i).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    // Inserisce i 5 oggetti nella tramoggia sotto il blocco o li fa cadere verso il basso
    private void dispenseItemsDownward(Level level) {
        BlockPos belowPos = this.blockPos.below();
        BlockEntity belowEntity = level.getBlockEntity(belowPos);

        for (int i = 0; i < 5; i++) {
            ItemStack stackToDispense = this.selectedSlots.getItem(i).copy();
            if (stackToDispense.isEmpty()) continue;

            // Se sotto c'è una tramoggia o una cassa, inserisce direttamente dentro
            if (belowEntity instanceof Container targetContainer) {
                ItemStack remainder = HopperBlockEntity.addItem(null, targetContainer, stackToDispense, Direction.UP);
                if (!remainder.isEmpty()) {
                    spawnDroppedItem(level, belowPos, remainder);
                }
            } else {
                // Altrimenti espelle l'oggetto verso il basso
                spawnDroppedItem(level, belowPos, stackToDispense);
            }
            this.selectedSlots.setItem(i, ItemStack.EMPTY);
        }
    }

    private void spawnDroppedItem(Level level, BlockPos pos, ItemStack stack) {
        ItemEntity entity = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack);
        entity.setDeltaMovement(0, -0.1, 0);
        level.addFreshEntity(entity);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.distanceToSqr(this.blockPos.getX() + 0.5, this.blockPos.getY() + 0.5, this.blockPos.getZ() + 0.5) <= 64.0;
    }
}

