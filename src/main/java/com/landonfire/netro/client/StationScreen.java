package com.landonfire.netro.client;

import com.landonfire.netro.menu.StationMenu;
import com.landonfire.netro.network.StationActionPayload;
import com.landonfire.netro.station.StationEntry;
import com.landonfire.netro.station.StationAddress;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.Collections;
import java.util.Locale;

public class StationScreen extends AbstractContainerScreen<StationMenu> {

    private enum Tab { STATIONS, MANUAL, THIS_STATION }

    private static final int ROWS = 8;
    private static final int ROW_H = 13;
    /** Spostamento verticale del contenuto per far posto alla riga di schede in alto. */
    private static final int GY = 22;
    private static final int BOTTOM_Y = 185;

    private Tab tab;
    /** true quando si sta scegliendo il nuovo indirizzo di questa stazione (scheda Manuale riutilizzata). */
    private boolean editingAddress = false;

    private int listScroll = 0;
    private UUID selectedStation = null;
    private boolean requestedSnapshot = false;
    private int seenVersion = -1;

    // Testi dei campi: sopravvivono alla ricostruzione dei widget (cambio scheda / resize)
    private String nameText = "";
    private boolean nameDirty = false;
    private String nickText = "";
    private boolean nickDirty = false;

    private final List<EditBox> editBoxes = new ArrayList<>();
    private final List<StationRowButton> rowButtons = new ArrayList<>();
    private EditBox nameBox;
    private EditBox nickBox;
    private Button confirmButton;
    private Button registerButton;
    private Button saveAddressButton;
    private Button saveNickButton;
    private Button renameButton;
    private Button changeAddressButton;
    private boolean routerMode = false;
    private Button routerToggle;
    private final String[] routerTexts = {"", "", "", "", ""};
    private final EditBox[] routerBoxes = new EditBox[5];

    // Suggerimenti (autocompletamento) per le caselle della Router Station
    private final List<Button> suggestButtons = new ArrayList<>();
    private int suggestFor = -1;
    private boolean suppressSuggest = false;
    private int pendingIndex = -1;
    private String pendingValue = "";

    public StationScreen(StationMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, 316, 212);
        this.tab = menu.isSetup() ? Tab.MANUAL : Tab.STATIONS;
    }

    // ------------------------------------------------------------------ costruzione widget

    @Override
    protected void init() {
        super.init();
        this.editBoxes.clear();
        this.rowButtons.clear();
        this.nameBox = null;
        this.nickBox = null;
        this.confirmButton = null;
        this.registerButton = null;
        this.saveAddressButton = null;
        this.saveNickButton = null;
        this.renameButton = null;
        this.changeAddressButton = null;
        this.routerToggle = null;

        this.suggestButtons.clear();
        this.suggestFor = -1;
        this.pendingIndex = -1;
        Arrays.fill(this.routerBoxes, null);

        // L'elenco delle stazioni non viaggia con l'apertura del menu: lo chiediamo al server (una volta sola)
        if (!this.requestedSnapshot) {
            this.requestedSnapshot = true;
            send(StationActionPayload.REFRESH, "", "");
        }

        if (this.menu.isSetup()) {
            buildSetupHeader();
        } else {
            buildTabs();
        }

        switch (this.tab) {
            case STATIONS -> buildStationsTab();
            case MANUAL -> {
                if (this.menu.isSetup() && this.routerMode) buildRouterFields();
                else buildColorGrid();
            }
            case THIS_STATION -> buildThisStationTab();
        }
        buildBottomButtons();

        syncSelectionWithPreview();
        this.seenVersion = this.menu.getSnapshotVersion();
        updateStates();
    }

    private void buildSetupHeader() {
        this.nameBox = newEditBox(this.leftPos + 96, this.topPos + 4, 212, 16);
        this.nameBox.setValue(this.nameText);
        this.nameBox.setResponder(text -> {
            this.nameText = text;
            this.nameDirty = true;
        });
        this.setInitialFocus(this.nameBox);
        if (this.menu.isOp()) {
            String label = Component.translatable("gui.netro.station.router").getString();
            this.routerToggle = Button.builder(Component.literal((this.routerMode ? "[x] " : "[ ] ") + label), btn -> {
                this.routerMode = !this.routerMode;
                this.clearWidgets();
                this.init();
            }).bounds(this.leftPos + 8, this.topPos + 24, 150, 16).build();
            this.addRenderableWidget(this.routerToggle);
        }
    }

    private void buildRouterFields() {
        for (int i = 0; i < 5; i++) {
            final int index = i;
            EditBox box = newEditBox(this.leftPos + 74, this.topPos + 52 + i * 22, 190, 16);
            box.setMaxLength(80);
            box.setValue(this.routerTexts[i]);
            box.setResponder(text -> {
                this.routerTexts[index] = text;
                updateSuggestions(index);
            });
            this.routerBoxes[i] = box;
        }
    }

    private static List<String> suggestionsFor(String raw) {
        String q = raw.strip().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) return List.of();
        List<String> starts = new ArrayList<>();
        List<String> contains = new ArrayList<>();
        for (Identifier id : BuiltInRegistries.ITEM.keySet()) {
            String full = id.toString();
            if (full.equals("minecraft:air")) continue;
            if (full.startsWith(q) || id.getPath().startsWith(q)) {
                starts.add(full);
            } else if (full.contains(q)) {
                contains.add(full);
            }
        }
        Collections.sort(starts);
        Collections.sort(contains);
        starts.addAll(contains);
        return starts.size() > 5 ? new ArrayList<>(starts.subList(0, 5)) : starts;
    }

    private void updateSuggestions(int index) {
        clearSuggestions();
        if (this.suppressSuggest || !this.routerMode || this.routerBoxes[index] == null) return;
        List<String> found = suggestionsFor(this.routerTexts[index]);
        if (found.isEmpty()) return;
        if (found.size() == 1 && found.get(0).equals(this.routerTexts[index].strip())) return;

        this.suggestFor = index;
        EditBox box = this.routerBoxes[index];
        int y = box.getY() + 17;
        for (String id : found) {
            String shown = id.startsWith("minecraft:") ? id.substring("minecraft:".length()) : id;
            Button button = Button.builder(Component.literal(shown), btn -> {
                // Applicato nel tick successivo, per non togliere widget mentre il clic è in corso
                this.pendingIndex = index;
                this.pendingValue = id;
            }).bounds(box.getX(), y, box.getWidth(), 12).build();
            this.suggestButtons.add(button);
            this.addRenderableWidget(button);
            y += 12;
        }
        for (int j = index + 1; j < 5; j++) {
            if (this.routerBoxes[j] != null) this.routerBoxes[j].visible = false;
        }
        if (this.registerButton != null) this.registerButton.visible = false;
    }

    private void clearSuggestions() {
        for (Button b : this.suggestButtons) this.removeWidget(b);
        this.suggestButtons.clear();
        this.suggestFor = -1;
        for (EditBox b : this.routerBoxes) {
            if (b != null) b.visible = true;
        }
        if (this.registerButton != null) this.registerButton.visible = true;
    }

    private boolean routerItemsValid() {
        for (String text : this.routerTexts) if (StationAddress.resolveItem(text) == null) return false;
        return true;
    }

    private String routerPayloadText() {
        StringBuilder sb = new StringBuilder(this.nameText.strip());
        for (String text : this.routerTexts) sb.append('\n').append(text.strip());
        return sb.toString();
    }

    private boolean thisStationIsRouter() {
        StationEntry self = findEntry(this.menu.getStationId());
        return self != null && self.router();
    }

    private void buildTabs() {
        Component[] labels = {
                Component.translatable("gui.netro.station.tab.stations"),
                Component.translatable("gui.netro.station.tab.manual"),
                Component.translatable("gui.netro.station.tab.this")
        };
        Tab[] tabs = Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            final Tab target = tabs[i];
            Button button = Button.builder(labels[i], btn -> switchTab(target))
                    .bounds(this.leftPos + 8 + i * 102, this.topPos + 4, 100, 16).build();
            button.active = this.tab != target;
            this.addRenderableWidget(button);
        }
    }

    private void switchTab(Tab target) {
        if (target != Tab.MANUAL) {
            this.editingAddress = false;
        }
        this.tab = target;
        this.clearWidgets();
        this.init();
    }

    private void buildStationsTab() {
        for (int i = 0; i < ROWS; i++) {
            StationRowButton row = new StationRowButton(this.leftPos + 8, this.topPos + 26 + i * ROW_H, 282, ROW_H - 1, i);
            this.rowButtons.add(row);
            this.addRenderableWidget(row);
        }
        this.addRenderableWidget(Button.builder(Component.literal("▲"), btn -> scroll(-1))
                .bounds(this.leftPos + 292, this.topPos + 26, 16, 16).build());
        this.addRenderableWidget(Button.builder(Component.literal("▼"), btn -> scroll(1))
                .bounds(this.leftPos + 292, this.topPos + 26 + ROWS * ROW_H - 17, 16, 16).build());

        this.nickBox = newEditBox(this.leftPos + 84, this.topPos + 134, 150, 16);
        this.nickBox.setValue(this.nickText);
        this.nickBox.setResponder(text -> {
            this.nickText = text;
            this.nickDirty = true;
        });
        this.saveNickButton = Button.builder(Component.translatable("gui.netro.station.nickname.save"), btn -> saveNickname())
                .bounds(this.leftPos + 238, this.topPos + 134, 70, 16).build();
        this.addRenderableWidget(this.saveNickButton);
    }

    private void buildColorGrid() {
        for (int row = 0; row < 5; row++) {
            int groupX = (row < 3) ? (this.leftPos + 12 + row * 100) : (this.leftPos + 62 + (row - 3) * 100);
            int groupY = (row < 3) ? (this.topPos + 28 + GY) : (this.topPos + 88 + GY);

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
    }

    private void buildThisStationTab() {
        this.nameBox = newEditBox(this.leftPos + 8, this.topPos + 40, 200, 16);
        if (!this.nameDirty) {
            this.nameText = this.menu.getThisName();
        }
        this.nameBox.setValue(this.nameText);
        this.nameBox.setResponder(text -> {
            this.nameText = text;
            this.nameDirty = true;
        });

        this.renameButton = Button.builder(Component.translatable("gui.netro.station.rename"), btn -> {
            send(StationActionPayload.RENAME, "", this.nameBox.getValue());
            this.nameDirty = false;
        }).bounds(this.leftPos + 212, this.topPos + 40, 96, 16).build();
        this.addRenderableWidget(this.renameButton);

        this.changeAddressButton = Button.builder(Component.translatable("gui.netro.station.change_address"), btn -> {
            this.editingAddress = true;
            this.tab = Tab.MANUAL;
            this.clearWidgets();
            this.init();
        }).bounds(this.leftPos + 8, this.topPos + 106, 150, 18).build();
        this.addRenderableWidget(this.changeAddressButton);
    }

    private void buildBottomButtons() {
        if (this.menu.isSetup()) {
            this.registerButton = Button.builder(Component.translatable("gui.netro.station.register"), btn -> {
                if (this.nameText.isBlank()) return;
                if (this.routerMode) {
                    if (routerItemsValid()) send(StationActionPayload.REGISTER_ROUTER, "", routerPayloadText());
                } else if (this.menu.areAllSlotsFilled()) {
                    send(StationActionPayload.REGISTER, "", this.nameText);
                }
            }).bounds(this.leftPos + 124, this.topPos + BOTTOM_Y, 120, 20).build();
            this.addRenderableWidget(this.registerButton);
        } else if (this.editingAddress) {
            this.saveAddressButton = Button.builder(Component.translatable("gui.netro.station.save_address"), btn -> {
                if (this.menu.areAllSlotsFilled()) {
                    send(StationActionPayload.SET_ADDRESS, "", "");
                    this.editingAddress = false;
                    this.tab = Tab.THIS_STATION;
                    this.clearWidgets();
                    this.init();
                }
            }).bounds(this.leftPos + 124, this.topPos + BOTTOM_Y, 90, 20).build();
            this.addRenderableWidget(this.saveAddressButton);
            this.addRenderableWidget(Button.builder(Component.translatable("gui.netro.station.cancel"), btn -> {
                this.editingAddress = false;
                this.tab = Tab.THIS_STATION;
                this.clearWidgets();
                this.init();
            }).bounds(this.leftPos + 218, this.topPos + BOTTOM_Y, 90, 20).build());
        } else {
            this.confirmButton = Button.builder(Component.translatable("gui.netro.station.confirm"), btn -> {
                if (this.menu.areAllSlotsFilled() && this.minecraft != null && this.minecraft.gameMode != null) {
                    this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 100);
                    this.onClose();
                }
            }).bounds(this.leftPos + 124, this.topPos + BOTTOM_Y, 100, 20).build();
            this.addRenderableWidget(this.confirmButton);
        }
    }

    private EditBox newEditBox(int x, int y, int width, int height) {
        EditBox box = new EditBox(this.font, x, y, width, height, Component.empty());
        box.setMaxLength(StationRegistryLimits.MAX_NAME);
        this.editBoxes.add(box);
        this.addRenderableWidget(box);
        return box;
    }

    /** Tiene il limite del nome allineato a StationRegistry.MAX_NAME senza usare classi solo-server. */
    private static final class StationRegistryLimits {
        static final int MAX_NAME = 32;
    }

    // ------------------------------------------------------------------ logica

    private void send(int action, String uuid, String text) {
        if (this.minecraft != null && this.minecraft.getConnection() != null) {
            this.minecraft.getConnection().send(new ServerboundCustomPayloadPacket(
                    new StationActionPayload(this.menu.containerId, action, uuid, text)));
        }
    }

    private StationEntry findEntry(UUID id) {
        if (id == null) return null;
        for (StationEntry e : this.menu.getEntries()) {
            if (e.id().equals(id)) return e;
        }
        return null;
    }

    private void scroll(int delta) {
        int max = Math.max(0, this.menu.getEntries().size() - ROWS);
        this.listScroll = Math.max(0, Math.min(max, this.listScroll + delta));
    }

    private void onRowClicked(int rowIndex) {
        List<StationEntry> entries = this.menu.getEntries();
        int index = this.listScroll + rowIndex;
        if (index >= entries.size()) return;
        StationEntry entry = entries.get(index);
        this.selectedStation = entry.id();
        this.nickText = entry.nickname();
        if (this.nickBox != null) {
            this.nickBox.setValue(this.nickText);
        }
        this.nickDirty = false;
        send(StationActionPayload.SELECT_STATION, entry.id().toString(), "");
    }

    private void saveNickname() {
        if (this.selectedStation != null && this.nickBox != null) {
            send(StationActionPayload.SET_NICKNAME, this.selectedStation.toString(), this.nickBox.getValue());
            this.nickDirty = false;
        }
    }

    /** Evidenzia nella lista la stazione che corrisponde alla selezione attuale (es. l'ultima scelta fatta). */
    private void syncSelectionWithPreview() {
        int[] current = this.menu.getSelectedColors();
        String[] currentItems = this.menu.getSelectedItemIds();          // NUOVA riga
        StationEntry selected = findEntry(this.selectedStation);
        if (selected != null && matches(selected, current, currentItems)) {   // era: Arrays.equals(selected.address(), current)
            return;
        }
        UUID previous = this.selectedStation;
        this.selectedStation = null;
        for (StationEntry e : this.menu.getEntries()) {
            if (matches(e, current, currentItems)) {                       // era: Arrays.equals(e.address(), current)
                this.selectedStation = e.id();
                break;
            }
        }
        if (!java.util.Objects.equals(previous, this.selectedStation) && !this.nickDirty) {
            StationEntry now = findEntry(this.selectedStation);
            this.nickText = now == null ? "" : now.nickname();
            if (this.nickBox != null) {
                this.nickBox.setValue(this.nickText);
                this.nickDirty = false;
            }
        }
    }

    private static boolean matches(StationEntry e, int[] colors, String[] itemIds) {
        return e.router() ? Arrays.equals(e.items(), itemIds) : Arrays.equals(e.address(), colors);
    }

    /** Nuovi dati dal server: aggiorna i campi SENZA ricostruire i widget, così non si perde il focus mentre si scrive. */
    private void onSnapshotChanged() {
        scroll(0);
        StationEntry selected = findEntry(this.selectedStation);
        if (selected == null) {
            syncSelectionWithPreview();
            selected = findEntry(this.selectedStation);
        }
        if (this.nickBox != null && !this.nickDirty) {
            this.nickText = selected == null ? "" : selected.nickname();
            this.nickBox.setValue(this.nickText);
            this.nickDirty = false;
        }
        if (this.tab == Tab.THIS_STATION && this.nameBox != null && !this.nameDirty) {
            this.nameText = this.menu.getThisName();
            this.nameBox.setValue(this.nameText);
            this.nameDirty = false;
        }
        updateStates();
    }

    private void updateStates() {
        boolean filled = this.menu.areAllSlotsFilled();
        if (this.confirmButton != null) this.confirmButton.active = filled;
        if (this.registerButton != null) {
            this.registerButton.active = (this.routerMode ? routerItemsValid() : filled) && !this.nameText.isBlank();
        }
        if (this.saveAddressButton != null) this.saveAddressButton.active = filled;
        if (this.saveNickButton != null) this.saveNickButton.active = this.selectedStation != null;
        if (this.nickBox != null) this.nickBox.setEditable(this.selectedStation != null);
        if (this.nameBox != null && this.tab == Tab.THIS_STATION) this.nameBox.setEditable(this.menu.canEdit());
        if (this.renameButton != null) {
            this.renameButton.active = this.menu.canEdit() && this.nameBox != null && !this.nameBox.getValue().isBlank();
        }
        if (this.changeAddressButton != null) this.changeAddressButton.active = this.menu.canEdit() && !thisStationIsRouter();
        for (StationRowButton row : this.rowButtons) {
            boolean exists = row.entry() != null;
            row.visible = exists;
            row.active = exists;
        }
    }

    @Override
    public void containerTick() {
        super.containerTick();
        if (this.pendingIndex >= 0) {
            int idx = this.pendingIndex;
            String value = this.pendingValue;
            this.pendingIndex = -1;
            clearSuggestions();
            EditBox box = this.routerBoxes[idx];
            if (box != null) {
                this.suppressSuggest = true;
                box.setValue(value);
                this.suppressSuggest = false;
                this.routerTexts[idx] = value;
            }
        } else if (this.suggestFor >= 0
                && (this.routerBoxes[this.suggestFor] == null || !this.routerBoxes[this.suggestFor].isFocused())) {
            clearSuggestions();
        }
        if (this.menu.getSnapshotVersion() != this.seenVersion) {
            this.seenVersion = this.menu.getSnapshotVersion();
            onSnapshotChanged();
        } else {
            updateStates();
        }
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean keyPressed(KeyEvent event) {
        // Mentre si scrive in un campo, i tasti (es. "E" dell'inventario) non devono chiudere la GUI
        for (EditBox box : this.editBoxes) {
            if (box.isFocused() && !event.isEscape()) {
                if (box.keyPressed(event) || box.canConsumeInput()) {
                    return true;
                }
            }
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.tab == Tab.STATIONS && !this.menu.isSetup()) {
            scroll(scrollY > 0 ? -1 : 1);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    // ------------------------------------------------------------------ disegno

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(this.leftPos, this.topPos, this.leftPos + this.imageWidth, this.topPos + this.imageHeight, 0xFFC6C6C6);
        graphics.outline(this.leftPos, this.topPos, this.imageWidth, this.imageHeight, 0xFF000000);

        if (this.tab == Tab.STATIONS) {
            graphics.fill(this.leftPos + 7, this.topPos + 25, this.leftPos + 291, this.topPos + 26 + ROWS * ROW_H, 0xFF555555);
        }

        for (int i = 0; i < 5; i++) {
            int slotX = this.leftPos + StationMenu.PREVIEW_X - 1 + i * StationMenu.PREVIEW_STEP;
            int slotY = this.topPos + StationMenu.PREVIEW_Y - 1;
            graphics.fill(slotX, slotY, slotX + 18, slotY + 18, 0xFF8B8B8B);
            graphics.outline(slotX, slotY, 18, 18, 0xFF373737);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int dark = 0xFF404040;

        if (this.menu.isSetup()) {
            graphics.text(this.font, Component.translatable("gui.netro.station.name"), 8, 9, dark, false);
        }

        switch (this.tab) {
            case MANUAL -> {
                if (this.menu.isSetup() && this.routerMode) {
                    String[] levels = {"glass", "wool", "concrete", "pane", "bed"};
                    graphics.text(this.font, Component.translatable("gui.netro.station.router.hint"), 8, 42, dark, false);
                    for (int i = 0; i < 5; i++) {
                        graphics.text(this.font, Component.translatable("gui.netro.station." + levels[i]), 8, 56 + i * 22, dark, false);
                    }
                } else if (this.editingAddress) {
                    graphics.text(this.font, Component.translatable("gui.netro.station.editing_address"), 8, 28, 0xFF8B0000, false);
                }
                if (!(this.menu.isSetup() && this.routerMode)) {
                    graphics.text(this.font, Component.translatable("gui.netro.station.glass"), 12, 18 + GY, dark, false);
                    graphics.text(this.font, Component.translatable("gui.netro.station.wool"), 112, 18 + GY, dark, false);
                    graphics.text(this.font, Component.translatable("gui.netro.station.concrete"), 212, 18 + GY, dark, false);
                    graphics.text(this.font, Component.translatable("gui.netro.station.pane"), 62, 78 + GY, dark, false);
                    graphics.text(this.font, Component.translatable("gui.netro.station.bed"), 162, 78 + GY, dark, false);
                }
            }
            case STATIONS -> {
                graphics.text(this.font, Component.translatable("gui.netro.station.nickname"), 8, 138, dark, false);
                if (this.menu.getEntries().isEmpty()) {
                    graphics.text(this.font, Component.translatable("gui.netro.station.no_stations"), 14, 32, 0xFFE0E0E0, false);
                }
                StationEntry selected = findEntry(this.selectedStation);
                Component info = selected == null
                        ? Component.translatable("gui.netro.station.select_hint")
                        : Component.literal(selected.name() + "  [" + coordsText(selected) + "]  "
                        + Component.translatable("gui.netro.station.owner", selected.ownerName()).getString());
                graphics.text(this.font, info, 8, 156, dark, false);
            }
            case THIS_STATION -> {
                graphics.text(this.font, Component.translatable("gui.netro.station.name"), 8, 30, dark, false);
                graphics.text(this.font, Component.translatable("gui.netro.station.address"), 8, 64, dark, false);
                if (!this.menu.canEdit()) {
                    graphics.text(this.font, Component.translatable("gui.netro.station.readonly"), 8, 110, 0xFF8B0000, false);
                }
                graphics.text(this.font, Component.translatable("gui.netro.station.owner", this.menu.getThisOwner()), 8, 134, dark, false);
            }
        }

        graphics.text(this.font, Component.translatable("gui.netro.station.selected"), StationMenu.PREVIEW_X, 174, dark, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        if (this.tab == Tab.THIS_STATION) {
            StationEntry self = findEntry(this.menu.getStationId());
            for (int i = 0; i < 5; i++) {
                int x = this.leftPos + 8 + i * 22;
                int y = this.topPos + 76;
                graphics.fill(x - 1, y - 1, x + 17, y + 17, 0xFF8B8B8B);
                graphics.outline(x - 1, y - 1, 18, 18, 0xFF373737);
                if (self != null) {
                    ItemStack icon = self.router()
                            ? iconFor(StationAddress.resolveItem(self.items()[i]))
                            : StationMenu.getItemForCategoryAndColor(i, self.address()[i]);
                    graphics.item(icon, x, y);
                }
            }
        }

        if (this.tab == Tab.MANUAL && this.menu.isSetup() && this.routerMode) {
            for (int i = 0; i < 5; i++) {
                graphics.item(iconFor(StationAddress.resolveItem(this.routerTexts[i])), this.leftPos + 270, this.topPos + 52 + i * 22);
            }
        }

        this.extractTooltip(graphics, mouseX, mouseY);
    }

    private static ItemStack iconFor(net.minecraft.world.item.Item item) {
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    private static String coordsText(StationEntry e) {
        String xyz = e.x() + " " + e.y() + " " + e.z();
        return xyz + " " + (e.dim().isEmpty() ? xyz : e.dim());
    }

    private String fit(String text, int maxWidth) {
        if (this.font.width(text) <= maxWidth) return text;
        String ellipsis = "...";
        String s = text;
        while (!s.isEmpty() && this.font.width(s + ellipsis) > maxWidth) {
            s = s.substring(0, s.length() - 1);
        }
        return s + ellipsis;
    }

    // ------------------------------------------------------------------ widget interni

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

    /** Una riga della lista delle stazioni: legge i dati dal menu in base allo scroll corrente. */
    private class StationRowButton extends Button {
        private final int rowIndex;

        public StationRowButton(int x, int y, int width, int height, int rowIndex) {
            super(x, y, width, height, Component.empty(), btn -> StationScreen.this.onRowClicked(rowIndex), DEFAULT_NARRATION);
            this.rowIndex = rowIndex;
        }

        StationEntry entry() {
            List<StationEntry> entries = menu.getEntries();
            int index = listScroll + this.rowIndex;
            return index < entries.size() ? entries.get(index) : null;
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            StationEntry e = entry();
            if (e == null) return;

            boolean selected = e.id().equals(selectedStation);
            int bgColor = selected ? 0xFFA0A0FF : (this.isHovered() ? 0xFF9B9BC8 : 0xFF8B8B8B);
            graphics.fill(this.getX(), this.getY(), this.getX() + this.width, this.getY() + this.height, bgColor);
            graphics.outline(this.getX(), this.getY(), this.width, this.height, 0xFF373737);

            String coords = coordsText(e);
            int coordsWidth = font.width(coords);
            String main = e.nickname().isEmpty() ? e.name() : e.nickname() + "  (" + e.name() + ")";
            graphics.text(font, Component.literal(fit(main, this.width - coordsWidth - 14)), this.getX() + 3, this.getY() + 2, 0xFFFFFFFF, true);
            graphics.text(font, Component.literal(coords), this.getX() + this.width - coordsWidth - 3, this.getY() + 2, 0xFFD0D0D0, false);
        }
    }
}
