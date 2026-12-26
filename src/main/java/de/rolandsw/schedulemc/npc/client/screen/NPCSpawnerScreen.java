package de.rolandsw.schedulemc.npc.client.screen;

import de.rolandsw.schedulemc.client.gui.theme.UiButton;
import de.rolandsw.schedulemc.ScheduleMC;
import de.rolandsw.schedulemc.npc.client.ClientNPCNameCache;
import de.rolandsw.schedulemc.npc.data.NPCType;
import de.rolandsw.schedulemc.npc.data.MerchantCategory;
import de.rolandsw.schedulemc.npc.data.BankCategory;
import de.rolandsw.schedulemc.npc.data.ServiceCategory;
import de.rolandsw.schedulemc.npc.menu.NPCSpawnerMenu;
import de.rolandsw.schedulemc.npc.network.NPCNetworkHandler;
import de.rolandsw.schedulemc.npc.network.SpawnNPCPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.List;

/**
 * GUI für NPC Spawner Tool
 * - Auswahl des NPC-Skins
 * - Eingabe des NPC-Namens
 * - Spawn-Button
 */
@OnlyIn(Dist.CLIENT)
public class NPCSpawnerScreen extends AbstractContainerScreen<NPCSpawnerMenu> {

    private static final int FIELD_X = 84;
    private static final int FIELD_W = 170;
    private static final int NAME_Y = NpcGui.HEADER_H + 6;
    private static final int SKIN_Y = NAME_Y + 34;
    private static final int TYPE_Y = SKIN_Y + 28;
    private static final int CATEGORY_Y = TYPE_Y + 24;

    private EditBox npcNameInput;
    private List<String> availableSkins;
    private int selectedSkinIndex = 0;
    private Button prevSkinButton;
    private Button nextSkinButton;
    private Button refreshSkinsButton;
    private Button spawnButton;

    // NPC Typ Auswahl
    private int selectedNPCTypeIndex = 0;
    private Button prevNPCTypeButton;
    private Button nextNPCTypeButton;

    // Verkäufer Kategorie Auswahl
    private int selectedMerchantCategoryIndex = 0;
    private Button prevMerchantCategoryButton;
    private Button nextMerchantCategoryButton;

    // Bank Kategorie Auswahl
    private int selectedBankCategoryIndex = 0;
    private Button prevBankCategoryButton;
    private Button nextBankCategoryButton;

    // Service Kategorie Auswahl
    private int selectedServiceCategoryIndex = 0;
    private Button prevServiceCategoryButton;
    private Button nextServiceCategoryButton;

    public NPCSpawnerScreen(NPCSpawnerMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 262;
        this.imageHeight = 182;
        this.availableSkins = loadAvailableSkins();
    }

    @Override
    protected void init() {
        super.init();

        int x = leftPos;
        int y = topPos;

        npcNameInput = new EditBox(this.font, x + FIELD_X, y + NAME_Y, FIELD_W, 18,
            Component.translatable("gui.npc.name_label"));
        npcNameInput.setMaxLength(32);
        npcNameInput.setValue("NPC");
        npcNameInput.setResponder(this::onNameChanged);
        addRenderableWidget(npcNameInput);

        // Skin: reload button left of the selector, so it never covers the name
        prevSkinButton = arrow(FIELD_X + 22, SKIN_Y, "<", () -> selectedSkinIndex =
            (selectedSkinIndex - 1 + availableSkins.size()) % Math.max(1, availableSkins.size()));
        nextSkinButton = arrow(FIELD_X + FIELD_W - 18, SKIN_Y, ">", () -> selectedSkinIndex =
            (selectedSkinIndex + 1) % Math.max(1, availableSkins.size()));
        refreshSkinsButton = arrow(FIELD_X, SKIN_Y, "\u27F3", this::refreshSkinList);

        prevNPCTypeButton = arrow(FIELD_X, TYPE_Y, "<", () -> {
            selectedNPCTypeIndex = (selectedNPCTypeIndex - 1 + NPCType.values().length) % NPCType.values().length;
            updateCategoryVisibility();
        });
        nextNPCTypeButton = arrow(FIELD_X + FIELD_W - 18, TYPE_Y, ">", () -> {
            selectedNPCTypeIndex = (selectedNPCTypeIndex + 1) % NPCType.values().length;
            updateCategoryVisibility();
        });

        prevMerchantCategoryButton = arrow(FIELD_X, CATEGORY_Y, "<", () -> selectedMerchantCategoryIndex =
            (selectedMerchantCategoryIndex - 1 + MerchantCategory.values().length) % MerchantCategory.values().length);
        nextMerchantCategoryButton = arrow(FIELD_X + FIELD_W - 18, CATEGORY_Y, ">", () ->
            selectedMerchantCategoryIndex = (selectedMerchantCategoryIndex + 1) % MerchantCategory.values().length);
        prevBankCategoryButton = arrow(FIELD_X, CATEGORY_Y, "<", () -> selectedBankCategoryIndex =
            (selectedBankCategoryIndex - 1 + BankCategory.values().length) % BankCategory.values().length);
        nextBankCategoryButton = arrow(FIELD_X + FIELD_W - 18, CATEGORY_Y, ">", () ->
            selectedBankCategoryIndex = (selectedBankCategoryIndex + 1) % BankCategory.values().length);
        prevServiceCategoryButton = arrow(FIELD_X, CATEGORY_Y, "<", () -> selectedServiceCategoryIndex =
            (selectedServiceCategoryIndex - 1 + ServiceCategory.values().length) % ServiceCategory.values().length);
        nextServiceCategoryButton = arrow(FIELD_X + FIELD_W - 18, CATEGORY_Y, ">", () ->
            selectedServiceCategoryIndex = (selectedServiceCategoryIndex + 1) % ServiceCategory.values().length);

        spawnButton = addRenderableWidget(new UiButton(x + imageWidth - 120, y + imageHeight - 24, 114, 18,
            Component.translatable("gui.npc.spawn_title"), button -> spawnNPC(), UiButton.Style.PRIMARY));
        addRenderableWidget(new UiButton(x + imageWidth - 188, y + imageHeight - 24, 62, 18,
            Component.translatable("gui.common.close"), button -> onClose(), UiButton.Style.NORMAL));

        updateCategoryVisibility();
    }

    private Button arrow(int x, int y, String label, Runnable action) {
        return addRenderableWidget(new UiButton(leftPos + x, topPos + y, 18, 18, Component.literal(label),
            button -> action.run(), UiButton.Style.NORMAL));
    }

    /**
     * Callback wenn der NPC-Name geändert wird
     */
    private void onNameChanged(String newName) {
        // Update Spawn-Button Aktivierung
        boolean nameTaken = ClientNPCNameCache.isNameTaken(newName);
        spawnButton.active = !nameTaken && !newName.isBlank();
    }

    /**
     * Aktualisiert die Sichtbarkeit der Kategorie-Buttons (Verkäufer/Bank/Service)
     */
    private void updateCategoryVisibility() {
        NPCType currentType = NPCType.values()[selectedNPCTypeIndex];
        boolean isSeller = currentType == NPCType.MERCHANT;
        boolean isBank = currentType == NPCType.BANK;
        boolean isTowTruckDriver = currentType == NPCType.TOW_TRUCK_DRIVER;

        prevMerchantCategoryButton.visible = isSeller;
        nextMerchantCategoryButton.visible = isSeller;

        prevBankCategoryButton.visible = isBank;
        nextBankCategoryButton.visible = isBank;

        prevServiceCategoryButton.visible = isTowTruckDriver;
        nextServiceCategoryButton.visible = isTowTruckDriver;
    }

    /**
     * Lädt die Skin-Liste neu (z.B. nachdem neue Skins hinzugefügt wurden)
     */
    private void refreshSkinList() {
        ScheduleMC.LOGGER.info("Refreshing NPC skin list...");
        availableSkins = loadAvailableSkins();

        // Passe den ausgewählten Index an, falls er außerhalb des Bereichs liegt
        if (selectedSkinIndex >= availableSkins.size()) {
            selectedSkinIndex = Math.max(0, availableSkins.size() - 1);
        }

        ScheduleMC.LOGGER.info("Skin list refreshed. Currently selected: {} ({}/{})",
            availableSkins.get(selectedSkinIndex), selectedSkinIndex + 1, availableSkins.size());
    }

    /**
     * Lädt alle verfügbaren Skins aus dem assets/schedulemc/textures/entity/npc/ Ordner
     * und fügt Standard-Minecraft-Skins hinzu
     */
    private List<String> loadAvailableSkins() {
        List<String> skins = new ArrayList<>();

        // Füge Standard-Minecraft-Player-Skins hinzu
        skins.add("steve");
        skins.add("alex");
        skins.add("default.png");

        try {
            // Lade Skins aus dem Ressourcen-Ordner
            // In der Entwicklung: src/main/resources/assets/schedulemc/textures/entity/npc/
            // Im Build: assets/schedulemc/textures/entity/npc/ im JAR
            var resourceManager = Minecraft.getInstance().getResourceManager();
            var namespace = ScheduleMC.MOD_ID;

            ScheduleMC.LOGGER.info("Loading custom NPC skins from assets/{}/textures/entity/npc/", namespace);

            // Liste alle Ressourcen im skins Ordner auf
            resourceManager.listResources("textures/entity/npc", location ->
                location.getNamespace().equals(namespace) && location.getPath().endsWith(".png")
            ).forEach((location, resource) -> {
                try {
                    // Extrahiere den Dateinamen aus dem Pfad
                    String path = location.getPath();
                    String fileName = path.substring(path.lastIndexOf('/') + 1);

                    ScheduleMC.LOGGER.info("Found skin file: {}", fileName);

                    // Füge nur hinzu, wenn nicht schon in der Liste
                    if (!skins.contains(fileName)) {
                        skins.add(fileName);
                        ScheduleMC.LOGGER.info("Added custom skin: {}", fileName);
                    }
                } catch (Exception e) {
                    ScheduleMC.LOGGER.error("Error processing skin: {}", location, e);
                }
            });

            ScheduleMC.LOGGER.info("Total skins available: {} ({})", skins.size(), String.join(", ", skins));
        } catch (Exception e) {
            ScheduleMC.LOGGER.error("Failed to load NPC skins", e);
        }

        return skins;
    }

    /**
     * Sendet Spawn-Packet an Server
     */
    private void spawnNPC() {
        String npcName = npcNameInput.getValue();
        String skinFile = availableSkins.get(selectedSkinIndex);
        NPCType npcType = NPCType.values()[selectedNPCTypeIndex];
        MerchantCategory merchantCategory = MerchantCategory.values()[selectedMerchantCategoryIndex];
        BankCategory bankCategory = BankCategory.values()[selectedBankCategoryIndex];
        ServiceCategory serviceCategory = ServiceCategory.values()[selectedServiceCategoryIndex];

        NPCNetworkHandler.sendToServer(new SpawnNPCPacket(
            menu.getSpawnPosition(),
            npcName,
            skinFile,
            npcType,
            merchantCategory,
            bankCategory,
            serviceCategory
        ));

        this.onClose();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        this.renderTooltip(g, mouseX, mouseY);

        String currentName = npcNameInput.getValue();
        if (ClientNPCNameCache.isNameTaken(currentName)) {
            npcNameInput.setTextColor(0xFF5555);
            g.drawString(font, Component.translatable("screen.npc_spawner.name_taken"),
                leftPos + FIELD_X, topPos + NAME_Y + 21, NpcGui.RED, false);
        } else {
            npcNameInput.setTextColor(0xE0E0E0);
        }

        drawLabel(g, "screen.npc_spawner.label_name", NAME_Y);
        drawLabel(g, "screen.npc_spawner.label_skin", SKIN_Y);
        drawLabel(g, "screen.npc_spawner.label_type", TYPE_Y);

        if (!availableSkins.isEmpty()) {
            String skin = availableSkins.get(selectedSkinIndex);
            String shown = switch (skin) {
                case "steve" -> "Steve";
                case "alex" -> "Alex";
                case "default.png" -> "Default";
                default -> skin.replace(".png", "");
            };
            shown += " (" + (selectedSkinIndex + 1) + "/" + availableSkins.size() + ")";
            drawValue(g, shown, FIELD_X + 40, FIELD_W - 58, SKIN_Y);
        }

        NPCType type = NPCType.values()[selectedNPCTypeIndex];
        drawValue(g, type.getDisplayName().getString(), FIELD_X + 18, FIELD_W - 36, TYPE_Y);

        String category = switch (type) {
            case MERCHANT -> MerchantCategory.values()[selectedMerchantCategoryIndex].getDisplayName();
            case BANK -> BankCategory.values()[selectedBankCategoryIndex].getDisplayName().getString();
            case TOW_TRUCK_DRIVER -> ServiceCategory.values()[selectedServiceCategoryIndex].getDisplayName();
            default -> null;
        };
        if (category != null) {
            drawLabel(g, "screen.npc_spawner.label_category", CATEGORY_Y);
            drawValue(g, category, FIELD_X + 18, FIELD_W - 36, CATEGORY_Y);
        }
    }

    private void drawLabel(GuiGraphics g, String key, int rowY) {
        g.drawString(font, Component.translatable(key), leftPos + 8, topPos + rowY + 5, NpcGui.MUTED, false);
    }

    /** Value of a selector, centered between its arrows. */
    private void drawValue(GuiGraphics g, String text, int x, int width, int rowY) {
        String shown = NpcGui.fit(font, text, width - 4);
        g.drawString(font, shown, leftPos + x + (width - font.width(shown)) / 2, topPos + rowY + 5,
            NpcGui.TEXT, false);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // Block E key (inventory key - 69) from closing the screen
        return keyCode == 69 || super.keyPressed(keyCode, scanCode, modifiers); // Block E key (GLFW_KEY_E)
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        NpcGui.frame(g, leftPos, topPos, imageWidth, imageHeight);
        NpcGui.header(g, font, leftPos, topPos, imageWidth, null, title, Component.empty());
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        // Everything is drawn in render()
    }
}
