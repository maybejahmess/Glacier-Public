package net.portalmod.mixin.glacier.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.client.compat.CustomizablePortalGunSkinsCompat;
import net.glacier.client.compat.TriShotCpgsSettings;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.util.text.StringTextComponent;
import net.portalmod.common.sorted.portal.PortalEnd;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Extends CPGS's existing Portal Skins screen with a first-class Tertiary
 * assignment without making CPGS a hard Glacier dependency.
 */
@Pseudo
@Mixin(targets = "com.openai.portalmodskinsearch.ui.PortalSkinSelectionScreen", remap = false)
public abstract class TriShotCpgsPortalSkinScreenMixin extends Screen {
    @Unique private static final int glacier$PANEL_WIDTH = 328;
    @Unique private static final int glacier$PANEL_HEIGHT = 172;
    @Unique private static final int glacier$ACTION_GAP = 4;
    @Unique private static final int glacier$ACTION_WIDTH = 62;

    protected TriShotCpgsPortalSkinScreenMixin() {
        super(StringTextComponent.EMPTY);
    }

    /**
     * CPGS normally builds Clear / Primary / Secondary / Done across the entire
     * 328px footer. Replace that footer as a unit so Tertiary belongs beside the
     * other portal assignment actions rather than beside the filter tabs.
     */
    @Inject(method = "func_231160_c_", at = @At("RETURN"), require = 0, remap = false)
    private void glacier$rebuildPortalAssignmentRow(CallbackInfo ci) {
        int panelX = (this.width - glacier$PANEL_WIDTH) / 2;
        int panelY = (this.height - glacier$PANEL_HEIGHT) / 2;
        int rowY = panelY + glacier$PANEL_HEIGHT + 1;

        glacier$removeOriginalFooterButtons(rowY);

        // Five 62px buttons + four 4px gaps = 326px, centered in the original
        // 328px footer footprint with a one-pixel margin on each side.
        int x = panelX + 1;
        this.addButton(new Button(x, rowY, glacier$ACTION_WIDTH, 20,
                new StringTextComponent("Clear"), button -> glacier$clearAllAssignments()));
        x += glacier$ACTION_WIDTH + glacier$ACTION_GAP;
        this.addButton(new Button(x, rowY, glacier$ACTION_WIDTH, 20,
                new StringTextComponent("Primary"), button -> glacier$applySelection(PortalEnd.PRIMARY)));
        x += glacier$ACTION_WIDTH + glacier$ACTION_GAP;
        this.addButton(new Button(x, rowY, glacier$ACTION_WIDTH, 20,
                new StringTextComponent("Secondary"), button -> glacier$applySelection(PortalEnd.SECONDARY)));
        x += glacier$ACTION_WIDTH + glacier$ACTION_GAP;
        this.addButton(new Button(x, rowY, glacier$ACTION_WIDTH, 20,
                new StringTextComponent("Tertiary"), button -> glacier$applyTertiarySelection()));
        x += glacier$ACTION_WIDTH + glacier$ACTION_GAP;
        this.addButton(new Button(x, rowY, glacier$ACTION_WIDTH, 20,
                new StringTextComponent("Done"), button -> this.onClose()));
    }

    /**
     * CPGS renders the assigned Primary/Secondary skin names in the preview
     * panel. Append Tertiary in the same style directly underneath them.
     */
    @Inject(method = "renderRightPanelText", at = @At("RETURN"), require = 0, remap = false)
    private void glacier$renderTertiaryAssignment(MatrixStack stack, CallbackInfo ci) {
        int panelX = (this.width - glacier$PANEL_WIDTH) / 2;
        int panelY = (this.height - glacier$PANEL_HEIGHT) / 2;
        int x = panelX + 214;
        int y = panelY + 116 + 33;
        int maxWidth = Math.max(180, this.width - x - 12);

        String label = "Tertiary: ";
        this.font.draw(stack, label, (float) x, (float) y, 0xC0C0C0);
        int labelWidth = this.font.width(label);

        String name = glacier$tertiarySkinName();
        int color = glacier$tertiarySkinColor();
        this.font.draw(stack,
                glacier$fit(name, Math.max(0, maxWidth - labelWidth)),
                (float) (x + labelWidth), (float) y, color);
    }

    @Unique
    private void glacier$applyTertiarySelection() {
        TriShotCpgsSettings.setTertiarySkinId(glacier$selectedSkinId());
    }

    @Unique
    private void glacier$clearAllAssignments() {
        try {
            Class<?> settings = Class.forName(
                    "com.openai.portalmodskinsearch.portal.PortalSkinSettings",
                    false, this.getClass().getClassLoader());
            Method clear = settings.getMethod("clear");
            clear.setAccessible(true);
            clear.invoke(null);
        } catch (Throwable ignored) {
        }

        TriShotCpgsSettings.clearTertiarySkin();
        glacier$initEntries("");
        CustomizablePortalGunSkinsCompat.onPortalSettingsChanged();
    }

    @Unique
    private void glacier$applySelection(PortalEnd end) {
        try {
            Method method = glacier$findMethod(this.getClass(), "applySelection", PortalEnd.class);
            if (method != null) {
                method.setAccessible(true);
                method.invoke(this, end);
                CustomizablePortalGunSkinsCompat.onPortalSettingsChanged();
            }
        } catch (Throwable ignored) {
        }
    }

    @Unique
    private void glacier$initEntries(String preferred) {
        try {
            Method method = glacier$findMethod(this.getClass(), "initEntries", String.class);
            if (method != null) {
                method.setAccessible(true);
                method.invoke(this, preferred);
            }
        } catch (Throwable ignored) {
        }
    }

    @Unique
    private String glacier$selectedSkinId() {
        try {
            Method method = glacier$findMethod(this.getClass(), "selectedSkinId");
            if (method != null) {
                method.setAccessible(true);
                Object value = method.invoke(this);
                return value instanceof String ? (String) value : "";
            }
        } catch (Throwable ignored) {
        }
        return "";
    }

    /**
     * Remove the four CPGS footer Button objects from every Screen-owned List
     * they were registered into (renderables/children/buttons differ by mapping
     * generation). We identify them by the known footer Y rather than field names,
     * keeping this optional mixin resilient to CPGS/Minecraft remapping details.
     */
    @Unique
    @SuppressWarnings({"rawtypes", "unchecked"})
    private void glacier$removeOriginalFooterButtons(int rowY) {
        List<Object> originals = new ArrayList<>();
        for (Object child : new ArrayList<>(this.children)) {
            if (child instanceof Button && ((Button) child).y == rowY) {
                originals.add(child);
            }
        }
        if (originals.isEmpty()) return;

        for (Class<?> type = this.getClass(); type != null; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (!List.class.isAssignableFrom(field.getType())) continue;
                try {
                    field.setAccessible(true);
                    Object value = field.get(this);
                    if (!(value instanceof List)) continue;
                    List list = (List) value;
                    list.removeIf(originals::contains);
                } catch (Throwable ignored) {
                }
            }
        }
    }

    @Unique
    private String glacier$tertiarySkinName() {
        String id = TriShotCpgsSettings.getTertiarySkinId();
        if (id == null || id.isEmpty()) return "None";

        Object definition = CustomizablePortalGunSkinsCompat.getTertiarySkinDefinition();
        if (definition == null) return "Unknown";
        try {
            Field field = definition.getClass().getField("name");
            Object value = field.get(definition);
            if (value instanceof String && !((String) value).isEmpty()) {
                return (String) value;
            }
        } catch (Throwable ignored) {
        }
        return id;
    }

    @Unique
    private int glacier$tertiarySkinColor() {
        Object definition = CustomizablePortalGunSkinsCompat.getTertiarySkinDefinition();
        if (definition == null) return 0xC0C0C0;
        try {
            Method method = definition.getClass().getMethod("colorAt", long.class);
            Object value = method.invoke(definition, System.currentTimeMillis());
            if (value instanceof Integer) return ((Integer) value) & 0xFFFFFF;
        } catch (Throwable ignored) {
        }
        return 0xC0C0C0;
    }

    @Unique
    private String glacier$fit(String text, int maxWidth) {
        if (text == null) return "";
        if (maxWidth <= 0 || this.font.width(text) <= maxWidth) return text;
        String ellipsis = "...";
        int ellipsisWidth = this.font.width(ellipsis);
        if (ellipsisWidth >= maxWidth) return ellipsis;
        String value = text;
        while (!value.isEmpty() && this.font.width(value) + ellipsisWidth > maxWidth) {
            value = value.substring(0, value.length() - 1);
        }
        return value + ellipsis;
    }

    @Unique
    private static Method glacier$findMethod(Class<?> start, String name, Class<?>... parameters) {
        for (Class<?> type = start; type != null; type = type.getSuperclass()) {
            try {
                return type.getDeclaredMethod(name, parameters);
            } catch (NoSuchMethodException ignored) {
            }
        }
        return null;
    }
}
