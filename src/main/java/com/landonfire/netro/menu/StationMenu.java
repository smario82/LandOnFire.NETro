package com.landonfire.netro.menu;

import com.landonfire.netro.CustomRailsMod;
import com.landonfire.netro.block.StationBlock;
import com.landonfire.netro.network.StationActionPayload;
import com.landonfire.netro.network.StationNetwork;
import com.landonfire.netro.station.StationAddress;
import com.landonfire.netro.station.StationEntry;
import com.landonfire.netro.station.StationRecord;
import com.landonfire.netro.station.StationRegistry;
import com.landonfire.netro.station.StationSnapshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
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

import java.util.List;
import java.util.UUID;

public class StationMenu extends AbstractContainerMenu {

    /** Posizione (relativa alla GUI) dei 5 slot di anteprima in basso. Usata anche dalla schermata. */
    public static final int PREVIEW_X = 10;
    public static final int PREVIEW_Y = 186;
    public static final int PREVIEW_STEP = 22;

    private final SimpleContainer selectedSlots = new SimpleContainer(5);
    private final BlockPos blockPos;
    private final UUID stationId;
    private final boolean setup;

    /** Ultima istantanea ricevuta/costruita. Sul server contiene solo l'intestazione (senza lista). */
    private StationSnapshot snapshot;
    /** Cresce a ogni snapshot ricevuto dal client: la schermata lo usa per accorgersi dei cambiamenti. */
    private int snapshotVersion = 0;

    // Ordine standard dei 16 colori di Minecraft
    public static final DyeColor[] COLORS = DyeColor.values();

    private static Item[][] ITEM_CACHE;

    /** Costruttore lato client: legge i dati scritti dal server in StationBlock.openMenu(). */
    public StationMenu(int containerId, Inventory playerInventory, FriendlyByteBuf extraData) {
        this(containerId, playerInventory, extraData.readBlockPos(), StationSnapshot.read(extraData));
    }

    public StationMenu(int containerId, Inventory playerInventory, BlockPos pos, StationSnapshot snapshot) {
        super(CustomRailsMod.STATION_MENU.get(), containerId);
        this.blockPos = pos;
        this.snapshot = snapshot;
        this.stationId = snapshot.thisStation();
        this.setup = snapshot.setup();

        // I 5 slot di anteprima in basso (non modificabili trascinando oggetti a mano)
        for (int i = 0; i < 5; i++) {
            this.addSlot(new Slot(this.selectedSlots, i, PREVIEW_X + i * PREVIEW_STEP, PREVIEW_Y) {
                @Override
                public boolean mayPlace(ItemStack stack) { return false; }
                @Override
                public boolean mayPickup(Player player) { return false; }
            });
        }

        // L'ultima scelta fatta dal giocatore a questa stazione è già selezionata all'apertura
        if (!this.setup && StationAddress.isValid(snapshot.lastChoice())) {
            setSelectedColors(snapshot.lastChoice());
        }
    }

    // ------------------------------------------------------------------ oggetti / colori

    private static Item[][] items() {
        Item[][] cache = ITEM_CACHE;
        if (cache == null) {
            cache = new Item[5][COLORS.length];
            for (int row = 0; row < 5; row++) {
                for (int c = 0; c < COLORS.length; c++) {
                    cache[row][c] = lookupItem(row, c);
                }
            }
            ITEM_CACHE = cache;
        }
        return cache;
    }

    private static Item lookupItem(int row, int colorIndex) {
        String colorName = COLORS[colorIndex].getName();
        String itemId = switch (row) {
            case 0 -> colorName + "_carpet";
            case 1 -> colorName + "_wool_slab";
            case 2 -> colorName + "_wool_stairs";
            case 3 -> colorName + "_wool";
            case 4 -> colorName + "_concrete";
            default -> "air";
        };
        return BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(itemId));
    }

    // Restituisce l'oggetto esatto per riga (0..4) e colore (0..15)
    public static ItemStack getItemForCategoryAndColor(int row, int colorIndex) {
        return new ItemStack(items()[row][colorIndex]);
    }



    /** @return l'indice colore (0..15) dell'oggetto per quella riga, oppure -1. */
    public static int colorIndexOf(int row, ItemStack stack) {
        if (stack.isEmpty()) return -1;
        Item[] rowItems = items()[row];
        for (int c = 0; c < rowItems.length; c++) {
            if (stack.is(rowItems[c])) return c;
        }
        return -1;
    }

    private void setSelectedItems(Item[] items) {
        for (int i = 0; i < 5; i++) this.selectedSlots.setItem(i, new ItemStack(items[i]));
    }

    public String[] getSelectedItemIds() {
        String[] ids = new String[5];
        for (int i = 0; i < 5; i++) {
            ItemStack s = this.selectedSlots.getItem(i);
            ids[i] = s.isEmpty() ? "" : StationAddress.itemId(s.getItem());
        }
        return ids;
    }

    private void setSelectedColors(int[] colors) {
        for (int i = 0; i < 5; i++) {
            this.selectedSlots.setItem(i, getItemForCategoryAndColor(i, colors[i]));
        }
    }

    /** I 5 colori selezionati adesso (-1 dove lo slot è vuoto). Funziona sia sul client che sul server. */
    public int[] getSelectedColors() {
        int[] result = new int[5];
        for (int i = 0; i < 5; i++) {
            result[i] = colorIndexOf(i, this.selectedSlots.getItem(i));
        }
        return result;
    }

    public boolean areAllSlotsFilled() {
        for (int i = 0; i < 5; i++) {
            if (this.selectedSlots.getItem(i).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ dati per la schermata

    public boolean isSetup() { return this.setup; }
    public UUID getStationId() { return this.stationId; }
    public boolean canEdit() { return this.snapshot.canEdit(); }
    public String getThisName() { return this.snapshot.thisName(); }
    public String getThisOwner() { return this.snapshot.thisOwner(); }
    public List<StationEntry> getEntries() { return this.snapshot.entries(); }
    public int getSnapshotVersion() { return this.snapshotVersion; }
    public boolean isOp() { return this.snapshot.op(); }

    /** Client: arriva un elenco aggiornato dal server. */
    public void applySnapshot(StationSnapshot newSnapshot) {
        this.snapshot = newSnapshot;
        this.snapshotVersion++;
    }

    // ------------------------------------------------------------------ azioni (server)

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

        // ID 100 = Pulsante CONFERMA (solo a stazione già registrata)
        if (buttonId == 100 && !this.setup && areAllSlotsFilled()) {
            Level level = player.level();
            if (!level.isClientSide()) {
                int[] chosen = getSelectedColors();
                dispenseItemsDownward(level);
                // Il blocco si ricorda l'ultima scelta fatta da questo giocatore
                if (player instanceof ServerPlayer serverPlayer) {
                    StationRegistry.setLastChoice(serverPlayer.getUUID(), this.stationId, chosen);
                }
            }
            return true;
        }

        return false;
    }

    /** Azioni inviate dalla schermata con StationActionPayload. Eseguito sul thread del server. */
    public void handleAction(ServerPlayer player, StationActionPayload payload) {
        switch (payload.action()) {
            case StationActionPayload.REFRESH -> StationNetwork.sendSnapshot(player, this);

            case StationActionPayload.SELECT_STATION -> {
                StationRecord record = findVisibleRecord(player, payload.uuid());
                if (record != null) {
                    if (record.router) {
                        Item[] items = new Item[5];
                        boolean ok = record.items != null && record.items.length == 5;
                        for (int i = 0; ok && i < 5; i++) {
                            items[i] = StationAddress.resolveItem(record.items[i]);
                            ok = items[i] != null;
                        }
                        if (ok) { setSelectedItems(items); this.broadcastChanges(); }
                    } else {
                        int[] address = StationAddress.fromNames(record.address);
                        if (address != null) { setSelectedColors(address); this.broadcastChanges(); }
                    }
                }
            }

            case StationActionPayload.SET_NICKNAME -> {
                StationRecord record = findVisibleRecord(player, payload.uuid());
                if (record != null) {
                    StationRegistry.setNickname(player.getUUID(), UUID.fromString(record.id), payload.text());
                    StationNetwork.sendSnapshot(player, this);
                }
            }

            case StationActionPayload.RENAME -> {
                StationRecord record = StationRegistry.get(this.stationId);
                if (!this.setup && record != null && StationRegistry.canEdit(player, record)
                        && StationRegistry.rename(this.stationId, payload.text())) {
                    player.sendSystemMessage(Component.translatable("message.netro.station.renamed",
                            StationRegistry.sanitize(payload.text())), false);
                    refreshEveryone(player);
                }
            }

            case StationActionPayload.SET_ADDRESS -> {
                StationRecord record = StationRegistry.get(this.stationId);
                int[] colors = getSelectedColors();
                if (!this.setup && record != null && !record.router && StationRegistry.canEdit(player, record)
                        && areAllSlotsFilled() && StationAddress.isValid(colors)
                        && StationRegistry.setAddress(this.stationId, colors)) {
                    player.sendSystemMessage(Component.translatable("message.netro.station.address_saved"), false);
                    refreshEveryone(player);
                }
            }

            case StationActionPayload.REGISTER -> {
                int[] colors = getSelectedColors();
                String name = StationRegistry.sanitize(payload.text());
                if (this.setup && !StationRegistry.isRegistered(this.stationId)
                        && areAllSlotsFilled() && StationAddress.isValid(colors) && !name.isEmpty()) {
                    StationRegistry.register(this.stationId, name, player, this.blockPos, colors);
                    player.sendSystemMessage(Component.translatable("message.netro.station.registered", name), false);
                    refreshEveryone(player);
                    player.closeContainer();
                }
            }

            case StationActionPayload.REGISTER_ROUTER -> {
                // Formato: nome \n item1 \n item2 \n item3 \n item4 \n item5   (solo operatori)
                String[] parts = payload.text().split("\n", -1);
                String name = StationRegistry.sanitize(parts.length > 0 ? parts[0] : "");
                if (this.setup && StationRegistry.isOp(player) && !StationRegistry.isRegistered(this.stationId)
                        && parts.length == 6 && !name.isEmpty()) {
                    String[] ids = new String[5];
                    boolean ok = true;
                    for (int i = 0; ok && i < 5; i++) {
                        Item item = StationAddress.resolveItem(parts[i + 1]);
                        ok = item != null;
                        if (ok) ids[i] = StationAddress.itemId(item);
                    }
                    if (ok) {
                        StationRegistry.registerRouter(this.stationId, name, player, this.blockPos, ids);
                        player.sendSystemMessage(Component.translatable("message.netro.station.registered", name), false);
                        refreshEveryone(player);
                        player.closeContainer();
                    }
                }
            }

            default -> { }
        }
    }

    private static StationRecord findVisibleRecord(ServerPlayer player, String rawUuid) {
        StationRecord r = findRecord(rawUuid);
        return (r != null && r.router && !StationRegistry.isOp(player)) ? null : r;
    }

    private static StationRecord findRecord(String rawUuid) {
        try {
            return StationRegistry.get(UUID.fromString(rawUuid));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static void refreshEveryone(ServerPlayer player) {
        if (player.level().getServer() != null) {
            StationNetwork.refreshOpenMenus(player.level().getServer());
        }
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
        return player.level().getBlockState(this.blockPos).getBlock() instanceof StationBlock
                && player.distanceToSqr(this.blockPos.getX() + 0.5, this.blockPos.getY() + 0.5, this.blockPos.getZ() + 0.5) <= 64.0;
    }
}
