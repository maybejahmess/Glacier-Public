package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.common.sorted.button.CubeSpecificSuperButtonConfiguration;
import net.glacier.item.BasicCubeTooltip;
import net.glacier.item.DirtyFizzleProofCubeItem;
import net.glacier.item.FizzleProofCubeItem;
import net.glacier.item.FizzleProofCubeTooltip;
import net.glacier.util.CubeDropperConfiguration;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraftforge.registries.ForgeRegistries;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Scrollable Hammer submenu for choosing the ordered Cube Dropper output cycle. */
public final class CubeDropperSelectionScreen extends ClipbrushGuiBase {
    private static final int COLUMNS = 4;
    private static final int PANEL_MARGIN_Y = 6;
    private static final int GRID_TO_ACTION_GAP = 4;
    private static final int SLOT_WIDTH = 51;
    private static final int SLOT_HEIGHT = 34;
    private static final int SLOT_GAP_X = 4;
    private static final int SLOT_GAP_Y = 3;
    private static final int GRID_X = 12;
    private static final int GRID_Y = 86;
    private static final int SECTION_HEADER_HEIGHT = 14;
    private static final int THUMB_HEIGHT = 16;
    static final String SELECTION_SLOTS_NBT = "CubeSelectionSlots";
    static final String DRAFT_SELECTION_NBT = "CubeSelectionDraft";
    static final String DRAFT_COUNTS_NBT = "CubeSelectionDraftCounts";

    private final CompoundNBT originalData;
    private final CompoundNBT data;
    private final boolean cubeSpecificButtonMode;
    private final List<String> slotSelections = new ArrayList<>();
    private final List<Integer> slotCounts = new ArrayList<>();
    private final List<Entry> allEntries = new ArrayList<>();
    private final List<Entry> entries = new ArrayList<>();
    private final List<DisplayRow> displayRows = new ArrayList<>();
    private int selectionSlots;
    private int activeSlot;
    private TextFieldWidget searchField;
    private String searchText = "";
    private int scrollRow;
    private int viewportHeight;
    private boolean draggingScroll;
    private double dragOffset;

    public CubeDropperSelectionScreen(CompoundNBT source, int activeSlot) {
        super(isCubeSpecificButtonPayload(source)
                ? "Hammer - Cube-Specific Super Button"
                : "Hammer - Cube Dropper - Cube Selection");
        this.originalData = source == null ? new CompoundNBT() : source.copy();
        this.data = this.originalData.copy();
        this.cubeSpecificButtonMode = isCubeSpecificButtonPayload(this.data);

        List<String> compactSelection = CubeDropperConfiguration.readSelectionList(this.data);
        int requestedSlots = this.data.contains(SELECTION_SLOTS_NBT)
                ? this.data.getInt(SELECTION_SLOTS_NBT) : compactSelection.size();
        this.selectionSlots = Math.max(1, Math.min(CubeDropperConfiguration.MAX_SELECTED_CUBES,
                Math.max(requestedSlots, compactSelection.size())));
        this.slotSelections.addAll(readDraftSelection(this.data, this.selectionSlots, compactSelection));
        List<Integer> compactCounts = this.cubeSpecificButtonMode
                ? java.util.Collections.emptyList()
                : CubeDropperConfiguration.readSelectionCounts(this.data, compactSelection.size());
        this.slotCounts.addAll(readDraftCounts(this.data, this.selectionSlots, this.slotSelections, compactCounts));
        this.activeSlot = Math.max(0, Math.min(this.selectionSlots - 1, activeSlot));
        this.data.putInt(SELECTION_SLOTS_NBT, this.selectionSlots);
    }

    private static boolean isCubeSpecificButtonPayload(CompoundNBT source) {
        return source != null && source.getBoolean(CubeSpecificSuperButtonConfiguration.TARGET_BUTTON_NBT);
    }

    public static void openCubeSpecificSuperButton(CompoundNBT data) {
        HammerScreen.open(data);
    }

    @Override
    protected void init() {
        // The picker used to force a 280px panel with three cube rows even when GUI scale left fewer than 280 vertical pixels.
        int safePanelHeight = Math.max(1, Math.min(280, this.height - PANEL_MARGIN_Y * 2));
        begin(safePanelHeight);
        this.viewportHeight = calculateViewportHeight();
        buildCatalog();
        applySearchFilter(this.searchText, false);
        scrollToActiveSelection();
        this.scrollRow = clampScroll(this.scrollRow);

        this.searchField = new TextFieldWidget(this.font, this.left + 12, this.top + 39,
                PANEL_WIDTH - 24, FIELD_HEIGHT, StringTextComponent.EMPTY);
        this.searchField.setMaxLength(64);
        this.searchField.setValue(this.searchText);
        this.searchField.setSuggestion(this.searchText.isEmpty() ? "Search cubes..." : null);
        this.addButton(this.searchField);
        applySearchFilter(this.searchText, false);

        if (!this.cubeSpecificButtonMode) {
            this.addButton(new FlatButton(this.left + 12, this.top + 63, 28, FIELD_HEIGHT,
                    new StringTextComponent("-"), 0xFFFFFFFF, b -> changeActiveAmount(-1)));
            this.addButton(new FlatButton(this.left + PANEL_WIDTH - 40, this.top + 63, 28, FIELD_HEIGHT,
                    new StringTextComponent("+"), 0xFFFFFFFF, b -> changeActiveAmount(1)));
        }


        int removeY = this.top + this.panelHeight - 50;
        this.addButton(new FlatButton(this.left + 52, removeY, PANEL_WIDTH - 104, FIELD_HEIGHT,
                new StringTextComponent("Remove Active Cube"), COLOR_OFF, b -> removeActiveCube()));

        int y = this.top + this.panelHeight - 28;
        int gap = 8;
        int total = ACTION_WIDTH * 2 + gap;
        int x = this.left + (PANEL_WIDTH - total) / 2;
        this.addButton(new FlatButton(x, y, ACTION_WIDTH, FIELD_HEIGHT,
                new StringTextComponent("Done"), 0xFFFFFFFF, b -> done()));
        this.addButton(new FlatButton(x + ACTION_WIDTH + gap, y, ACTION_WIDTH, FIELD_HEIGHT,
                new StringTextComponent("Back"), 0xFFFFFFFF, b -> back()));
    }

    private void scrollToActiveSelection() {
        if (this.activeSlot < 0 || this.activeSlot >= this.slotSelections.size()) return;
        String selectedId = this.slotSelections.get(this.activeSlot);
        if (selectedId == null || selectedId.trim().isEmpty()) return;
        for (int i = 0; i < this.displayRows.size(); i++) {
            DisplayRow row = this.displayRows.get(i);
            if (row.entries == null) continue;
            for (Entry entry : row.entries) {
                if (entry != null && selectedId.equals(entry.entityId)) {
                    this.scrollRow = clampScroll(i);
                    return;
                }
            }
        }
    }

    private void buildCatalog() {
        this.allEntries.clear();
        this.entries.clear();
        if (this.minecraft == null || this.minecraft.level == null) return;
        Set<String> seenEntityIds = new HashSet<>();

        for (Item item : ForgeRegistries.ITEMS.getValues()) {
            if (!(item instanceof SpawnEggItem)) continue;
            ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(item);
            if (itemId == null) continue;

            ItemStack stack = new ItemStack(item);
            EntityType<?> type;
            try {
                type = ((SpawnEggItem)item).getType(stack.getTag());
            } catch (RuntimeException ignored) {
                continue;
            }
            ResourceLocation entityId = type == null ? null : ForgeRegistries.ENTITIES.getKey(type);
            if (entityId == null) continue;
            String displayName = stack.getHoverName().getString();
            boolean dualSpawn = isExperimentalDualSpawnEntry(itemId, entityId, displayName);
            if (!isCatalogNamespace(entityId, dualSpawn)) continue;
            if (isExcludedCatalogEntry(itemId, entityId, displayName)) continue;

            Entity probe;
            try {
                probe = type.create(this.minecraft.level);
            } catch (RuntimeException ignored) {
                continue;
            }
            if (!CubeDropperConfiguration.isSupportedCubeEntity(probe) && !dualSpawn) continue;
            if (!seenEntityIds.add(entityId.toString())) continue;

            CubeCategory category = categorize(itemId, entityId, displayName);
            int order = categoryOrder(category, itemId, entityId, displayName);
            this.allEntries.add(new Entry(entityId.toString(), itemId.toString(), stack, category, order));
        }

        this.allEntries.sort(Comparator
                .comparingInt((Entry e) -> e.category.ordinal())
                .thenComparingInt(e -> e.categoryOrder)
                .thenComparing(e -> e.stack.getHoverName().getString(), String.CASE_INSENSITIVE_ORDER));
        applySearchFilter(this.searchText, false);
    }

    private static boolean isCatalogNamespace(ResourceLocation entityId, boolean dualSpawn) {
        if (entityId == null) return false;
        return "portalmod".equals(entityId.getNamespace())
                || "glacier".equals(entityId.getNamespace())
                || "portalmodadditions".equals(entityId.getNamespace())
                || isAperturePropsRedirection(entityId)
                || dualSpawn;
    }

    private static CubeCategory categorize(ResourceLocation itemId, ResourceLocation entityId, String displayName) {
        String itemPath = itemId == null ? "" : itemId.getPath().toLowerCase(Locale.ROOT);
        String entityPath = entityId == null ? "" : entityId.getPath().toLowerCase(Locale.ROOT);
        String name = displayName == null ? "" : displayName.toLowerCase(Locale.ROOT);

        if (isExperimentalDualSpawnEntry(itemId, entityId, displayName)) {
            return CubeCategory.DUAL_SPAWN;
        }

        // PortalMod Additions compatibility is registry-driven: these entries only exist when the
        // installed PMA version actually registers the requested cube item/entity.
        boolean pmaItem = itemId != null && "portalmodadditions".equals(itemId.getNamespace());
        boolean pmaEntity = entityId != null && "portalmodadditions".equals(entityId.getNamespace());
        if (pmaItem || pmaEntity) {
            String pmaPath = pmaEntity ? entityPath : itemPath;
            if (isOneOf(pmaPath, "exploding_cubebol", "cube_of_absolute_death", "catcher_cube")) return CubeCategory.MISC;
            if ("vintage_companion_cube".equals(pmaPath)) return CubeCategory.VINTAGE;
            if (isOneOf(pmaPath, "dirty_cube_companion", "eroded_companion_cube")) return CubeCategory.COMPANION;
            if (isOneOf(pmaPath, "cube", "eroded_storage_cube")) return CubeCategory.STORAGE;
        }

        // Explicit Classic family members whose item names do not literally include "classic".
        if (isOneOf(itemPath, "ice_cube", "fire_cube", "activator_cube",
                "dirty_ice_cube", "dirty_fire_cube", "dirty_activator_cube")) {
            return CubeCategory.CLASSIC;
        }

        // Naming-rule priority requested for future cubes: Vintage/Classic win before Companion.
        if (name.contains("vintage") || itemPath.startsWith("old_aperture_")) return CubeCategory.VINTAGE;
        if (name.contains("classic") || itemPath.startsWith("classic_")) return CubeCategory.CLASSIC;
        if (name.contains("companion") || itemPath.contains("companion")) return CubeCategory.COMPANION;

        if (isDyedCube(itemPath)) return CubeCategory.DYED;
        if (isContributorCube(itemPath, entityPath, name)) return CubeCategory.CONTRIBUTOR;
        if (isMiscCube(itemPath, entityPath, name)) return CubeCategory.MISC;
        return CubeCategory.STORAGE;
    }

    private static int categoryOrder(CubeCategory category, ResourceLocation itemId,
                                     ResourceLocation entityId, String displayName) {
        String id = itemId == null ? "" : itemId.toString().toLowerCase(Locale.ROOT);
        String itemPath = itemId == null ? "" : itemId.getPath().toLowerCase(Locale.ROOT);
        String entity = entityId == null ? "" : entityId.toString().toLowerCase(Locale.ROOT);
        String name = displayName == null ? "" : displayName.toLowerCase(Locale.ROOT);

        switch (category) {
            case STORAGE:
                return explicitOrder(id, entity, new String[] {
                        "glacier:copy_cube",
                        "glacier:klek_cube",
                        "glacier:redirection_cube",
                        "glacier:schrodingers_cube",
                        "glacier:hyperfluid_redirection_cube",
                        "glacier:hopping_cube",
                        "glacier:resize_cube",
                        "glacier:dirty_resize_cube",
                        "glacier:gravity_changing_cube",
                        "glacier:space_cube",
                        "glacier:dirty_space_cube",
                        "portalmod:storage_cube",
                        "glacier:dirty_cube",
                        "portalmodadditions:cube",
                        "portalmodadditions:eroded_storage_cube",
                        "glacier:fizzle_proof_cube",
                        "glacier:dirty_fizzle_proof_cube",
                        "apertureprops:redirection_cube"
                });
            case COMPANION:
                return explicitOrder(id, entity, new String[] {
                        "portalmod:companion_cube",
                        "glacier:dirty_companion_cube",
                        "portalmodadditions:dirty_cube_companion",
                        "portalmodadditions:eroded_companion_cube",
                        "glacier:evil_companion_cube"
                });
            case VINTAGE:
                return explicitOrder(id, entity, new String[] {
                        "glacier:old_aperture_fire_cube",
                        "glacier:old_aperture_ice_cube",
                        "portalmod:vintage_cube",
                        "portalmodadditions:vintage_companion_cube",
                        "glacier:old_aperture_activator_cube",
                        "glacier:old_aperture_space_cube",
                        "glacier:old_aperture_resize_cube"
                });
            case CLASSIC:
                return explicitOrder(id, entity, new String[] {
                        "glacier:ice_cube",
                        "glacier:dirty_ice_cube",
                        "glacier:fire_cube",
                        "glacier:dirty_fire_cube",
                        "glacier:activator_cube",
                        "glacier:dirty_activator_cube",
                        "glacier:classic_cube",
                        "glacier:classic_dirty_cube",
                        "glacier:classic_companion_cube",
                        "glacier:classic_dirty_companion_cube"
                });
            case MISC:
                return explicitOrder(id, entity, new String[] {
                        "glacier:air_cube",
                        "glacier:boulder_cube",
                        "glacier:orbit_cube",
                        "glacier:battery_cube",
                        "glacier:bunny_cube",
                        "glacier:reflective_glass_cube",
                        "glacier:glass_cube",
                        "glacier:wire_mesh_cube",
                        "glacier:dirty_wire_mesh_cube",
                        "glacier:water_cube",
                        "glacier:ascension_cube",
                        "portalmodadditions:exploding_cubebol",
                        "portalmodadditions:cube_of_absolute_death",
                        "portalmodadditions:catcher_cube"
                });
            case DYED:
                return dyedOrder(itemPath);
            case CONTRIBUTOR:
                return contributorOrder(itemPath, name);
            case DUAL_SPAWN:
                // This section intentionally stays registry/name-driven. These addons have changed
                // ids between prereleases, so preserve a stable visual order when possible and let
                // unknown future dual-spawn variants fall back to alphabetical order.
                if ("apertureprops".equals(entityId == null ? "" : entityId.getNamespace())) return 0;
                if (containsAny(normalizeCatalogName(displayName), "kity cube", "kitty cube")) return 10;
                if (containsAny(normalizeCatalogName(displayName), "nyan cube")) return 20;
                if (containsAny(normalizeCatalogName(displayName), "schrodinger catcher cube")) return 30;
                if (containsAny(normalizeCatalogName(displayName), "schrodinger giga cube")) return 40;
                return 1000;
            default:
                return Integer.MAX_VALUE;
        }
    }

    private static int explicitOrder(String itemId, String entityId, String[] orderedIds) {
        for (int i = 0; i < orderedIds.length; i++) {
            String wanted = orderedIds[i];
            if (wanted.equals(itemId) || wanted.equals(entityId)) return i;
        }
        return 1000;
    }

    private static int dyedOrder(String path) {
        String[] colors = { "white", "orange", "magenta", "light_blue", "yellow", "lime", "pink",
                "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black" };
        boolean glass = path.contains("stained_glass_cube");
        for (int i = 0; i < colors.length; i++) {
            String expected = glass ? colors[i] + "_stained_glass_cube" : colors[i] + "_cube";
            if (expected.equals(path)) return (glass ? 100 : 0) + i;
        }
        return glass ? 199 : 99;
    }

    private static int contributorOrder(String path, String name) {
        String[] families = { "silly_bunny", "gopro", "xoko", "null", "klek" };
        for (int i = 0; i < families.length; i++) {
            String family = families[i];
            if (path.contains(family) || name.contains(family.replace('_', ' '))) {
                return i * 10 + (path.startsWith("dirty_") ? 1 : 0);
            }
        }
        return 1000;
    }

    private static boolean isDyedCube(String path) {
        if (path == null || path.isEmpty()) return false;
        if (path.endsWith("_stained_glass_cube")) return true;
        String[] colors = { "white", "orange", "magenta", "light_blue", "yellow", "lime", "pink",
                "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black" };
        for (String color : colors) if ((color + "_cube").equals(path)) return true;
        return false;
    }

    private static boolean isContributorCube(String itemPath, String entityPath, String name) {
        return containsAny(itemPath, "silly_bunny", "gopro", "xoko", "null", "klek")
                || containsAny(entityPath, "silly_bunny", "gopro", "xoko", "null", "klek")
                || containsAny(name, "silly bunny", "gopro", "xoko", "null", "klek");
    }

    private static boolean isMiscCube(String itemPath, String entityPath, String name) {
        return containsAny(itemPath, "air_cube", "boulder_cube", "orbit_cube", "battery_cube",
                "bunny_cube", "reflective_glass_cube", "glass_cube", "wire_mesh_cube", "water_cube",
                "ascension_cube", "fizzle_cube")
                || containsAny(entityPath, "air_cube", "boulder_cube", "orbit_cube", "battery_cube",
                "bunny_cube", "reflective_glass_cube", "glass_cube", "wire_mesh_cube", "water_cube",
                "ascension_cube", "fizzle_cube")
                || containsAny(name, "air cube", "boulder cube", "orbit cube", "battery cube",
                "bunny cube", "reflective", "glass cube", "mesh cube", "water cube",
                "ascension cube", "fizzle cube");
    }

    private static boolean isAperturePropsRedirection(ResourceLocation id) {
        return id != null && "apertureprops".equals(id.getNamespace()) && "redirection_cube".equals(id.getPath());
    }

    private static boolean isOneOf(String value, String... candidates) {
        if (value == null) return false;
        for (String candidate : candidates) if (value.equals(candidate)) return true;
        return false;
    }

    private static boolean containsAny(String value, String... needles) {
        if (value == null) return false;
        for (String needle : needles) if (value.contains(needle)) return true;
        return false;
    }

    private static boolean isExcludedCatalogEntry(ResourceLocation itemId, ResourceLocation entityId, String displayName) {
        if (itemId == null || entityId == null) return true;
        if ("portalmod".equals(itemId.getNamespace()) && "gabe".equals(itemId.getPath())) return true;
        if ("portalmod".equals(entityId.getNamespace()) && "gabe".equals(entityId.getPath())) return true;

        if (!"glacier".equals(itemId.getNamespace())) return false;

        String itemPath = itemId.getPath();
        String entityPath = entityId.getPath();
        return isLegacyTimedBatteryVariant(itemPath)
                || isLegacyTimedBatteryVariant(entityPath)
                || isLegacyCopyVariant(itemPath)
                || isLegacyCopyVariant(entityPath);
    }

    /**
     * Addon cubes whose own implementation already emits a paired/two-entity result. Glacier does
     * not duplicate these again; this only exposes them in a clearly experimental bottom section.
     */
    private static boolean isExperimentalDualSpawnEntry(ResourceLocation itemId, ResourceLocation entityId,
                                                         String displayName) {
        String itemNamespace = itemId == null ? "" : itemId.getNamespace();
        String entityNamespace = entityId == null ? "" : entityId.getNamespace();
        String itemName = normalizeCatalogName(itemId == null ? "" : itemId.getPath());
        String entityName = normalizeCatalogName(entityId == null ? "" : entityId.getPath());
        String visibleName = normalizeCatalogName(displayName);

        if ("portalmodadditions".equals(itemNamespace) || "portalmodadditions".equals(entityNamespace)) {
            return isRequestedPmaDualSpawnName(itemName)
                    || isRequestedPmaDualSpawnName(entityName)
                    || isRequestedPmaDualSpawnName(visibleName);
        }

        if ("apertureprops".equals(itemNamespace) || "apertureprops".equals(entityNamespace)) {
            return containsAny(itemName, "schrodinger")
                    || containsAny(entityName, "schrodinger")
                    || containsAny(visibleName, "schrodinger");
        }
        return false;
    }

    private static boolean isRequestedPmaDualSpawnName(String normalized) {
        if (normalized == null || normalized.isEmpty()) return false;
        return normalized.contains("kity cube")
                || normalized.contains("kitty cube")
                || normalized.contains("nyan cube")
                || normalized.contains("schrodinger catcher cube")
                || normalized.contains("schrodinger giga cube")
                || normalized.contains("schrodinger catcher")
                || normalized.contains("schrodinger giga");
    }

    private static String normalizeCatalogName(String value) {
        if (value == null || value.isEmpty()) return "";
        String normalized = Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .replace('_', ' ');
        return normalized.replaceAll("[^a-z0-9]+", " ").trim();
    }

    private static boolean isLegacyTimedBatteryVariant(String path) {
        return "battery_cube_5s".equals(path)
                || "battery_cube_10s".equals(path)
                || "battery_cube_15s".equals(path)
                || "battery_cube_20s".equals(path)
                || "battery_cube_30s".equals(path)
                || "battery_cube_60s".equals(path);
    }

    /** Only the configurable Copy Cube belongs in the picker, just like Battery Cube. */
    private static boolean isLegacyCopyVariant(String path) {
        return "copy_cube_5s".equals(path)
                || "copy_cube_10s".equals(path)
                || "copy_cube_15s".equals(path)
                || "copy_cube_20s".equals(path)
                || "copy_cube_30s".equals(path)
                || "permanent_copy_cube".equals(path);
    }

    private void applySearchFilter(String query, boolean resetScroll) {
        String normalized = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        this.entries.clear();
        for (Entry entry : this.allEntries) {
            if (!normalized.isEmpty()) {
                String name = entry.stack.getHoverName().getString().toLowerCase(Locale.ROOT);
                String item = entry.itemId.toLowerCase(Locale.ROOT);
                String entity = entry.entityId.toLowerCase(Locale.ROOT);
                if (!name.contains(normalized) && !item.contains(normalized) && !entity.contains(normalized)) continue;
            }
            this.entries.add(entry);
        }
        rebuildDisplayRows();
        if (resetScroll) this.scrollRow = 0;
        this.scrollRow = clampScroll(this.scrollRow);
    }

    private void rebuildDisplayRows() {
        this.displayRows.clear();
        for (CubeCategory category : CubeCategory.values()) {
            List<Entry> categoryEntries = new ArrayList<>();
            for (Entry entry : this.entries) {
                if (entry.category == category) categoryEntries.add(entry);
            }
            if (categoryEntries.isEmpty()) continue;

            this.displayRows.add(DisplayRow.header(category));
            for (int i = 0; i < categoryEntries.size(); i += COLUMNS) {
                List<Entry> rowEntries = new ArrayList<>();
                for (int j = i; j < Math.min(i + COLUMNS, categoryEntries.size()); j++) {
                    rowEntries.add(categoryEntries.get(j));
                }
                this.displayRows.add(DisplayRow.entries(rowEntries));
            }
        }
    }

    private int rowHeight(DisplayRow row) {
        return row != null && row.isHeader() ? SECTION_HEADER_HEIGHT : SLOT_HEIGHT + SLOT_GAP_Y;
    }

    private int totalContentHeightFrom(int startIndex) {
        int height = 0;
        for (int i = Math.max(0, startIndex); i < this.displayRows.size(); i++) {
            height += rowHeight(this.displayRows.get(i));
        }
        return height;
    }

    private int maxScroll() {
        if (this.displayRows.isEmpty() || totalContentHeightFrom(0) <= this.viewportHeight) return 0;
        int height = 0;
        for (int i = this.displayRows.size() - 1; i >= 0; i--) {
            int next = rowHeight(this.displayRows.get(i));
            if (height + next > this.viewportHeight) return Math.min(i + 1, this.displayRows.size() - 1);
            height += next;
        }
        return 0;
    }

    private int calculateViewportHeight() {
        int actionTop = this.panelHeight - 50;
        int gridOffset = this.cubeSpecificButtonMode ? 63 : GRID_Y;
        return Math.max(SLOT_HEIGHT, actionTop - GRID_TO_ACTION_GAP - gridOffset);
    }

    private int clampScroll(int value) {
        return Math.max(0, Math.min(maxScroll(), value));
    }

    private void setScroll(int value) {
        this.scrollRow = clampScroll(value);
    }

    private int slotX(int column) {
        return this.left + GRID_X + column * (SLOT_WIDTH + SLOT_GAP_X);
    }

    private int gridTop() {
        return this.top + (this.cubeSpecificButtonMode ? 63 : GRID_Y);
    }

    private int gridBottom() {
        return gridTop() + this.viewportHeight;
    }

    private Entry entryAt(double mouseX, double mouseY) {
        if (mouseY < gridTop() || mouseY >= gridBottom()) return null;
        int y = gridTop();
        for (int i = this.scrollRow; i < this.displayRows.size(); i++) {
            DisplayRow row = this.displayRows.get(i);
            int height = rowHeight(row);
            if (y + height > gridBottom()) break;
            if (!row.isHeader() && mouseY >= y && mouseY < y + SLOT_HEIGHT) {
                for (int col = 0; col < row.entries.size(); col++) {
                    int x = slotX(col);
                    if (mouseX >= x && mouseX < x + SLOT_WIDTH) return row.entries.get(col);
                }
                return null;
            }
            y += height;
        }
        return null;
    }

    private void assignToActiveSlot(Entry entry) {
        if (entry == null || this.activeSlot < 0 || this.activeSlot >= this.slotSelections.size()) return;
        String current = this.slotSelections.get(this.activeSlot);

        if (entry.entityId.equals(current)) {
            this.slotSelections.set(this.activeSlot, "");
            this.slotCounts.set(this.activeSlot, 1);
            return;
        }

        if (this.cubeSpecificButtonMode) {
            for (int i = 0; i < this.slotSelections.size(); i++) {
                if (i != this.activeSlot && entry.entityId.equals(this.slotSelections.get(i))) return;
            }
        } else if ((current == null || current.trim().isEmpty())
                && draftTotal() >= CubeDropperConfiguration.GUI_MAX_OUTPUT_COUNT) {
            return;
        }

        this.slotSelections.set(this.activeSlot, entry.entityId);
        if (this.activeSlot >= this.slotCounts.size()) this.slotCounts.add(1);
        this.slotCounts.set(this.activeSlot, this.cubeSpecificButtonMode
                ? 1 : Math.max(1, this.slotCounts.get(this.activeSlot)));
    }

    private int activeAmount() {
        return this.activeSlot >= 0 && this.activeSlot < this.slotCounts.size()
                ? Math.max(1, this.slotCounts.get(this.activeSlot)) : 1;
    }

    private int draftTotal() {
        int total = 0;
        for (int i = 0; i < this.slotSelections.size(); i++) {
            String id = this.slotSelections.get(i);
            if (id == null || id.trim().isEmpty()) continue;
            total += i < this.slotCounts.size() ? Math.max(1, this.slotCounts.get(i)) : 1;
        }
        return total;
    }

    private void changeActiveAmount(int delta) {
        if (this.activeSlot < 0 || this.activeSlot >= this.slotSelections.size()) return;
        String id = this.slotSelections.get(this.activeSlot);
        if (id == null || id.trim().isEmpty()) return;
        int current = activeAmount();
        if (delta > 0 && draftTotal() >= CubeDropperConfiguration.GUI_MAX_OUTPUT_COUNT) return;
        int next = Math.max(1, current + Integer.signum(delta));
        this.slotCounts.set(this.activeSlot, next);
    }

    static List<String> compactSelection(List<String> selections) {
        List<String> compact = new ArrayList<>();
        if (selections == null) return compact;
        for (String entityId : selections) {
            if (entityId != null && !entityId.trim().isEmpty()) compact.add(entityId);
        }
        return compact;
    }

    static List<Integer> compactCounts(List<String> selections, List<Integer> counts) {
        List<Integer> compact = new ArrayList<>();
        if (selections == null) return compact;
        for (int i = 0; i < selections.size(); i++) {
            String entityId = selections.get(i);
            if (entityId == null || entityId.trim().isEmpty()) continue;
            compact.add(counts != null && i < counts.size() ? Math.max(1, counts.get(i)) : 1);
        }
        return compact;
    }

    private List<String> compactSelection() {
        return compactSelection(this.slotSelections);
    }

    /** Temporary GUI-only slot state. */
    static List<String> readDraftSelection(CompoundNBT source, int slots, List<String> fallbackCompact) {
        int safeSlots = Math.max(1, Math.min(CubeDropperConfiguration.MAX_SELECTED_CUBES, slots));
        List<String> result = new ArrayList<>();
        if (source != null && source.contains(DRAFT_SELECTION_NBT, 9)) {
            net.minecraft.nbt.ListNBT list = source.getList(DRAFT_SELECTION_NBT, 8);
            for (int i = 0; i < safeSlots; i++) {
                result.add(i < list.size() ? list.getString(i).trim() : "");
            }
            return result;
        }
        for (int i = 0; i < safeSlots; i++) {
            result.add(fallbackCompact != null && i < fallbackCompact.size() ? fallbackCompact.get(i) : "");
        }
        return result;
    }

    static void writeDraftSelection(CompoundNBT target, List<String> selections, int slots) {
        if (target == null) return;
        int safeSlots = Math.max(1, Math.min(CubeDropperConfiguration.MAX_SELECTED_CUBES, slots));
        net.minecraft.nbt.ListNBT list = new net.minecraft.nbt.ListNBT();
        for (int i = 0; i < safeSlots; i++) {
            String id = selections != null && i < selections.size() && selections.get(i) != null
                    ? selections.get(i).trim() : "";
            list.add(net.minecraft.nbt.StringNBT.valueOf(id));
        }
        target.put(DRAFT_SELECTION_NBT, list);
    }

    static List<Integer> readDraftCounts(CompoundNBT source, int slots, List<String> draftSelections,
                                         List<Integer> fallbackCompact) {
        int safeSlots = Math.max(1, Math.min(CubeDropperConfiguration.MAX_SELECTED_CUBES, slots));
        List<Integer> result = new ArrayList<>();
        if (source != null && source.contains(DRAFT_COUNTS_NBT, 9)) {
            net.minecraft.nbt.ListNBT list = source.getList(DRAFT_COUNTS_NBT, 3);
            for (int i = 0; i < safeSlots; i++) result.add(i < list.size() ? Math.max(1, list.getInt(i)) : 1);
            return result;
        }
        int compactIndex = 0;
        for (int i = 0; i < safeSlots; i++) {
            String id = draftSelections != null && i < draftSelections.size() ? draftSelections.get(i) : "";
            if (id != null && !id.trim().isEmpty()) {
                int count = fallbackCompact != null && compactIndex < fallbackCompact.size()
                        ? Math.max(1, fallbackCompact.get(compactIndex)) : 1;
                result.add(count);
                compactIndex++;
            } else {
                result.add(1);
            }
        }
        return result;
    }

    static void writeDraftCounts(CompoundNBT target, List<Integer> counts, int slots) {
        if (target == null) return;
        int safeSlots = Math.max(1, Math.min(CubeDropperConfiguration.MAX_SELECTED_CUBES, slots));
        net.minecraft.nbt.ListNBT list = new net.minecraft.nbt.ListNBT();
        for (int i = 0; i < safeSlots; i++) {
            int count = counts != null && i < counts.size() ? Math.max(1, counts.get(i)) : 1;
            list.add(net.minecraft.nbt.IntNBT.valueOf(count));
        }
        target.put(DRAFT_COUNTS_NBT, list);
    }

    private boolean assignedToActiveSlot(String entityId) {
        return entityId != null && this.activeSlot >= 0 && this.activeSlot < this.slotSelections.size()
                && entityId.equals(this.slotSelections.get(this.activeSlot));
    }

    private List<Integer> slotsForEntity(String entityId) {
        List<Integer> slots = new ArrayList<>();
        if (entityId == null) return slots;
        for (int i = 0; i < this.slotSelections.size(); i++) {
            if (entityId.equals(this.slotSelections.get(i))) slots.add(i);
        }
        return slots;
    }

    private String slotListText(List<Integer> slots) {
        if (slots == null || slots.isEmpty()) return "";
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < slots.size(); i++) {
            if (i > 0) out.append(",");
            out.append(slots.get(i) + 1);
        }
        return out.toString();
    }

    private void syncDraftSelectionToData() {
        List<String> compact = compactSelection();
        CubeDropperConfiguration.writeSelectionList(this.data, compact);
        writeDraftSelection(this.data, this.slotSelections, this.selectionSlots);
        this.data.putInt(SELECTION_SLOTS_NBT, this.selectionSlots);
        if (this.cubeSpecificButtonMode) {
            this.data.remove(CubeDropperConfiguration.CUBE_QUANTITIES_NBT);
            this.data.remove(DRAFT_COUNTS_NBT);
            this.data.remove("DropCount");
            return;
        }

        List<Integer> compactCounts = compactCounts(this.slotSelections, this.slotCounts);
        CubeDropperConfiguration.writeSelectionCounts(this.data, compactCounts, compact.size());
        writeDraftCounts(this.data, this.slotCounts, this.selectionSlots);
        this.data.putInt("DropCount", Math.max(1, CubeDropperConfiguration.selectionCountTotal(compactCounts)));
    }

    private void removeActiveCube() {
        if (this.activeSlot >= 0 && this.activeSlot < this.slotSelections.size()) {
            this.slotSelections.set(this.activeSlot, "");
            if (this.activeSlot < this.slotCounts.size()) {
                this.slotCounts.set(this.activeSlot, 1);
            }
        }
        syncDraftSelectionToData();
        HammerScreen.open(this.data);
    }

    private void done() {
        syncDraftSelectionToData();
        HammerScreen.open(this.data);
    }

    private void back() {
        HammerScreen.open(this.originalData);
    }

    @Override
    public void onClose() {
        back();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            if (this.searchField != null && this.searchField.isFocused()) {
                this.searchField.setFocus(false);
                return true;
            }
            done();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            back();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && maxScroll() > 0) {
            int x = scrollBarX();
            int y0 = trackTop();
            int y1 = trackBottom();
            int ty = thumbTop();
            if (mouseX >= x - 5 && mouseX <= x + 7 && mouseY >= y0 && mouseY <= y1) {
                if (mouseY >= ty && mouseY <= ty + THUMB_HEIGHT) {
                    this.draggingScroll = true;
                    this.dragOffset = mouseY - ty;
                } else {
                    this.draggingScroll = true;
                    this.dragOffset = THUMB_HEIGHT / 2.0D;
                    updateScrollFromMouse(mouseY);
                }
                return true;
            }
        }

        if (button == 0) {
            Entry entry = entryAt(mouseX, mouseY);
            if (entry != null) {
                assignToActiveSlot(entry);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0 && this.draggingScroll && maxScroll() > 0) {
            updateScrollFromMouse(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && this.draggingScroll) {
            this.draggingScroll = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (delta == 0.0D) return false;
        int old = this.scrollRow;
        setScroll(this.scrollRow + (delta < 0.0D ? 1 : -1));
        return this.scrollRow != old || super.mouseScrolled(mouseX, mouseY, delta);
    }

    private int trackTop() {
        return gridTop();
    }

    private int trackBottom() {
        return gridBottom();
    }

    private int scrollBarX() {
        return this.left + PANEL_WIDTH - 7;
    }

    private int thumbTop() {
        int max = maxScroll();
        if (max <= 0) return trackTop();
        int travel = trackBottom() - trackTop() - THUMB_HEIGHT;
        return trackTop() + (int)Math.round(travel * ((double)this.scrollRow / max));
    }

    private void updateScrollFromMouse(double mouseY) {
        int y0 = trackTop();
        int travel = trackBottom() - y0 - THUMB_HEIGHT;
        if (travel <= 0) {
            setScroll(0);
            return;
        }
        double thumbY = Math.max(y0, Math.min(y0 + travel, mouseY - this.dragOffset));
        double ratio = (thumbY - y0) / travel;
        setScroll((int)Math.round(ratio * maxScroll()));
    }

    @Override
    public void render(@Nonnull MatrixStack matrixStack, int mouseX, int mouseY, float partialTicks) {
        if (this.searchField != null) {
            String currentSearch = this.searchField.getValue();
            if (!currentSearch.equals(this.searchText)) {
                this.searchText = currentSearch;
                this.searchField.setSuggestion(this.searchText.isEmpty() ? "Search cubes..." : null);
                applySearchFilter(this.searchText, true);
            }
        }
        renderFrame(matrixStack, "Cube Selection - Slot " + (this.activeSlot + 1));
        if (!this.cubeSpecificButtonMode) {
            String amountText = "Amount: " + activeAmount() + "    Total: " + draftTotal() + "/"
                    + CubeDropperConfiguration.GUI_MAX_OUTPUT_COUNT;
            drawCenteredString(matrixStack, this.font, amountText, this.left + PANEL_WIDTH / 2,
                    this.top + 68, COLOR_LABEL);
        }
        renderGrid(matrixStack, mouseX, mouseY);
        drawScrollBar(matrixStack);
        super.render(matrixStack, mouseX, mouseY, partialTicks);

        Entry hovered = entryAt(mouseX, mouseY);
        if (hovered != null) renderCubeTooltip(matrixStack, hovered, mouseX, mouseY);
    }

    private void renderGrid(MatrixStack matrixStack, int mouseX, int mouseY) {
        int y = gridTop();
        for (int i = this.scrollRow; i < this.displayRows.size(); i++) {
            DisplayRow row = this.displayRows.get(i);
            int height = rowHeight(row);
            if (y + height > gridBottom()) break;

            if (row.isHeader()) {
                renderSectionHeader(matrixStack, row.category, y);
            } else {
                for (int col = 0; col < row.entries.size(); col++) {
                    Entry entry = row.entries.get(col);
                    int x = slotX(col);
                    boolean hovered = mouseX >= x && mouseX < x + SLOT_WIDTH
                            && mouseY >= y && mouseY < y + SLOT_HEIGHT;
                    List<Integer> assignedSlots = slotsForEntity(entry.entityId);
                    boolean assignedHere = assignedToActiveSlot(entry.entityId);
                    int border = assignedHere ? COLOR_ON : (hovered ? 0xFFC9F7FF : COLOR_BUTTON_BORDER);
                    int background = hovered ? COLOR_BUTTON_HOVER : COLOR_BUTTON;
                    fill(matrixStack, x, y, x + SLOT_WIDTH, y + SLOT_HEIGHT, border);
                    fill(matrixStack, x + 1, y + 1, x + SLOT_WIDTH - 1, y + SLOT_HEIGHT - 1, background);

                    this.minecraft.getItemRenderer().renderAndDecorateItem(entry.stack,
                            x + (SLOT_WIDTH - 16) / 2, y + 3);
                    renderScaledName(matrixStack, entry.stack.getHoverName().getString(),
                            x + SLOT_WIDTH / 2, y + 22, SLOT_WIDTH - 6);
                    if (!assignedSlots.isEmpty()) {
                        renderSlotNumberOverlay(matrixStack, slotListText(assignedSlots), x + 4, y + 4,
                                assignedHere ? COLOR_ON : COLOR_ACCENT);
                    }
                }
            }
            y += height;
        }
    }

    private void renderSectionHeader(MatrixStack matrixStack, CubeCategory category, int y) {
        if (category == null) return;
        String label = category.label;
        String suffix = category == CubeCategory.DUAL_SPAWN ? " (Experimental)" : "";
        int center = this.left + PANEL_WIDTH / 2;
        int labelWidth = this.font.width(label);
        int suffixWidth = this.font.width(suffix);
        int textWidth = labelWidth + suffixWidth;
        int lineY = y + 6;
        int leftLineStart = this.left + GRID_X;
        int leftLineEnd = center - textWidth / 2 - 6;
        int rightLineStart = center + textWidth / 2 + 6;
        int rightLineEnd = this.left + PANEL_WIDTH - GRID_X - 4;
        if (leftLineEnd > leftLineStart) fill(matrixStack, leftLineStart, lineY, leftLineEnd, lineY + 1, COLOR_BUTTON_BORDER);
        if (rightLineEnd > rightLineStart) fill(matrixStack, rightLineStart, lineY, rightLineEnd, lineY + 1, COLOR_BUTTON_BORDER);
        int textX = center - textWidth / 2;
        this.font.draw(matrixStack, label, textX, y + 2, COLOR_ACCENT);
        if (!suffix.isEmpty()) this.font.draw(matrixStack, suffix, textX + labelWidth, y + 2, COLOR_LABEL);
    }

    private void renderSlotNumberOverlay(MatrixStack matrixStack, String number, int x, int y, int color) {
        matrixStack.pushPose();
        matrixStack.translate(0.0D, 0.0D, 400.0D);
        fill(matrixStack, x - 1, y - 1, x + this.font.width(number) + 1, y + 9, 0xB0000000);
        this.font.draw(matrixStack, number, x, y, color);
        matrixStack.popPose();
    }

    private void renderScaledName(MatrixStack matrixStack, String name, int centerX, int y, int maxWidth) {
        int width = this.font.width(name);
        float scale = width > maxWidth ? (float)maxWidth / (float)width : 1.0F;
        matrixStack.pushPose();
        matrixStack.translate(centerX, y, 0.0D);
        matrixStack.scale(scale, scale, 1.0F);
        drawCenteredString(matrixStack, this.font, name, 0, 0, COLOR_LABEL);
        matrixStack.popPose();
    }

    private void drawScrollBar(MatrixStack matrixStack) {
        if (maxScroll() <= 0) return;
        int x = scrollBarX();
        int y0 = trackTop();
        int y1 = trackBottom();
        int ty = thumbTop();
        fill(matrixStack, x, y0, x + 2, y1, 0x506FCFE6);
        fill(matrixStack, x - 2, ty, x + 4, ty + THUMB_HEIGHT, COLOR_BORDER);
    }

    private void renderCubeTooltip(MatrixStack matrixStack, Entry entry, int mouseX, int mouseY) {
        List<ITextComponent> lines = new ArrayList<>();
        lines.add(entry.stack.getHoverName());
        List<Integer> assignedSlots = slotsForEntity(entry.entityId);
        if (assignedToActiveSlot(entry.entityId)) {
            lines.add(new StringTextComponent(this.cubeSpecificButtonMode
                    ? "Allowed cube in slot #" + (this.activeSlot + 1)
                    : "Selected for slot #" + (this.activeSlot + 1)));
            if (!this.cubeSpecificButtonMode && assignedSlots.size() > 1) {
                lines.add(new StringTextComponent("Used in slots #" + slotListText(assignedSlots) + "."));
            }
        } else if (!assignedSlots.isEmpty()) {
            if (this.cubeSpecificButtonMode) {
                lines.add(new StringTextComponent("Already selected in slot #" + slotListText(assignedSlots) + "."));
            } else {
                lines.add(new StringTextComponent("Already used in slot(s) #" + slotListText(assignedSlots) + "."));
                lines.add(new StringTextComponent("Click to also use it in slot #" + (this.activeSlot + 1) + "."));
            }
        } else {
            lines.add(new StringTextComponent(this.cubeSpecificButtonMode
                    ? "Click to allow this cube in slot #" + (this.activeSlot + 1)
                    : "Click to assign to slot #" + (this.activeSlot + 1)));
        }

        ResourceLocation id = new ResourceLocation(entry.entityId);
        if ("portalmod".equals(id.getNamespace())) {
            lines.add(new TranslationTextComponent("tooltip.portalmod.cube_1"));
            lines.add(new TranslationTextComponent("tooltip.portalmod.cube_2"));
            lines.add(new TranslationTextComponent("tooltip.portalmod.cube_3"));
        } else if (entry.stack.getItem() instanceof FizzleProofCubeItem
                || entry.stack.getItem() instanceof DirtyFizzleProofCubeItem) {
            FizzleProofCubeTooltip.addDropperSelectionTooltip(lines);
        } else {
            BasicCubeTooltip.addDropperSelectionTooltip(lines, entry.stack.getItem().getDescriptionId(entry.stack));
        }
        this.renderComponentTooltip(matrixStack, lines, mouseX, mouseY);
    }

    /** Resolves the actual registered cube item used for compact icons on the parent Hammer screen. */
    public static ItemStack iconForEntityId(String entityId) {
        if (entityId == null || entityId.trim().isEmpty()) return ItemStack.EMPTY;
        ResourceLocation wanted;
        try {
            wanted = new ResourceLocation(entityId);
        } catch (RuntimeException ignored) {
            return ItemStack.EMPTY;
        }
        for (Item item : ForgeRegistries.ITEMS.getValues()) {
            if (!(item instanceof SpawnEggItem)) continue;
            ItemStack stack = new ItemStack(item);
            try {
                EntityType<?> type = ((SpawnEggItem)item).getType(stack.getTag());
                ResourceLocation id = type == null ? null : ForgeRegistries.ENTITIES.getKey(type);
                if (wanted.equals(id)) return stack;
            } catch (RuntimeException ignored) {
            }
        }
        return ItemStack.EMPTY;
    }

    private enum CubeCategory {
        STORAGE("Storage"),
        COMPANION("Companion"),
        VINTAGE("Vintage"),
        CLASSIC("Classic"),
        MISC("Misc"),
        DYED("Dyed"),
        CONTRIBUTOR("Contributor"),
        DUAL_SPAWN("Dual Spawn");

        final String label;
        CubeCategory(String label) { this.label = label; }
    }

    private static final class DisplayRow {
        final CubeCategory category;
        final List<Entry> entries;

        private DisplayRow(CubeCategory category, List<Entry> entries) {
            this.category = category;
            this.entries = entries;
        }

        static DisplayRow header(CubeCategory category) {
            return new DisplayRow(category, null);
        }

        static DisplayRow entries(List<Entry> entries) {
            return new DisplayRow(null, entries);
        }

        boolean isHeader() {
            return this.category != null;
        }
    }

    private static final class Entry {
        final String entityId;
        final String itemId;
        final ItemStack stack;
        final CubeCategory category;
        final int categoryOrder;

        Entry(String entityId, String itemId, ItemStack stack, CubeCategory category, int categoryOrder) {
            this.entityId = entityId;
            this.itemId = itemId;
            this.stack = stack;
            this.category = category;
            this.categoryOrder = categoryOrder;
        }
    }
}
