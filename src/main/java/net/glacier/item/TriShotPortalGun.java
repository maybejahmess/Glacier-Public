package net.glacier.item;

import net.glacier.portal.TriShotPortalRuntime;
import net.glacier.util.PortalGunHammerConfiguration;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.Entity;
import net.minecraft.item.DyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.text.Color;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.portalmod.common.sorted.portal.PortalColors;
import net.portalmod.common.sorted.portalgun.PortalGun;
import net.portalmod.core.util.Colour;
import net.portalmod.core.util.ModUtil;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Stable three-end Portal Gun. Primary and secondary retain PortalMod's
 * normal controls; tertiary is fired with middle mouse and routes cyclically.
 */
public class TriShotPortalGun extends PortalGun {
    public static final String TERTIARY_COLOR_KEY = "TertiaryColor";
    public static final String DEFAULT_TERTIARY_COLOR = "lime";

    public TriShotPortalGun(Properties properties) {
        super(properties, "blue", "orange", "none");
    }


    @Override
    public void inventoryTick(ItemStack itemStack, World level, Entity entity, int slot, boolean selected) {
        super.inventoryTick(itemStack, level, entity, slot, selected);
        // PortalGun's client-side inventory tick returns before its UUID lookup.
        // Register the root on both logical sides so directed open/render state
        // is already known even when Portal 3 has not been placed yet.
        PortalGun.getUUID(itemStack).ifPresent(root -> {
            if (level.isClientSide) {
                TriShotPortalRuntime.registerRoot(root);
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                        net.glacier.client.compat.CustomizablePortalGunSkinsCompat.rememberLocalTriShotRoot(root));
            } else {
                TriShotPortalRuntime.registerServerRootAndBroadcast(root);
            }
        });
    }

    @Override
    public void addDefaultNbt(CompoundNBT nbt) {
        super.addDefaultNbt(nbt);
        if (!nbt.contains(TERTIARY_COLOR_KEY)) {
            nbt.putString(TERTIARY_COLOR_KEY, DEFAULT_TERTIARY_COLOR);
        }
    }

    public static DyeColor getTertiaryDyeColour(CompoundNBT nbt) {
        DyeColor color = DyeColor.LIME;
        if (nbt != null && nbt.contains(TERTIARY_COLOR_KEY)) {
            try {
                color = DyeColor.byName(nbt.getString(TERTIARY_COLOR_KEY), color);
            } catch (NullPointerException ignored) {
            }
        }
        return color;
    }

    public static Colour getTertiaryColour(CompoundNBT nbt) {
        return PortalColors.getColour(getTertiaryDyeColour(nbt).getName());
    }

    @Override
    public void appendHoverText(ItemStack itemStack, @Nullable World world, List<ITextComponent> list, ITooltipFlag flag) {
        CompoundNBT nbt = itemStack.getOrCreateTag();
        int fireMask = PortalGunHammerConfiguration.getFireMask(itemStack);
        String primaryColorName = getLeftDyeColour(nbt).toString();
        String secondaryColorName = getRightDyeColour(nbt).toString();
        String realTertiaryColorName = getTertiaryDyeColour(nbt).toString();

        String[] displayColors = getTooltipDisplayColors(nbt, fireMask,
                primaryColorName, secondaryColorName, realTertiaryColorName);
        String leftColorName = displayColors[0];
        String rightColorName = displayColors[1];
        String tertiaryColorName = displayColors[2];

        int leftRgb = getTooltipDisplayRgb(leftColorName);
        int rightRgb = getTooltipDisplayRgb(rightColorName);
        int tertiaryRgb = getTooltipDisplayRgb(tertiaryColorName);

        list.add(ModUtil.tooltipComponent("tooltip.portalmod.portalgun.colors"));
        list.add(new TranslationTextComponent("tooltip.portalmod.colors." + leftColorName)
                .setStyle(Style.EMPTY.withColor(Color.fromRgb(leftRgb)))
                .append("§7 & ")
                .append(new TranslationTextComponent("tooltip.portalmod.colors." + rightColorName)
                        .setStyle(Style.EMPTY.withColor(Color.fromRgb(rightRgb))))
                .append("§7 & ")
                .append(new TranslationTextComponent("tooltip.portalmod.colors." + tertiaryColorName)
                        .setStyle(Style.EMPTY.withColor(Color.fromRgb(tertiaryRgb)))));

        String channel = PortalGunHammerConfiguration.channelForDisplay(itemStack);
        list.add(new StringTextComponent("Channel: " + (channel.isEmpty() ? "Unassigned" : channel))
                .withStyle(channel.isEmpty() ? TextFormatting.DARK_GRAY : TextFormatting.AQUA));

        if (!Screen.hasControlDown()) {
            // Use Glacier's standard gold CTRL prompt rather than PortalMod's
            // plain modifier prompt so this item matches the rest of Glacier.
            list.add(new TranslationTextComponent("tooltip.glacier.hold_control", "CTRL"));
            return;
        }

        list.add(new StringTextComponent(""));
        // Mirror PortalMod's Portal Gun description, but insert the Tri-Shot
        // controls/crafting rule in the correct places and keep every added
        // line on PortalMod's normal gray tooltip style.
        list.add(ModUtil.tooltipComponent("tooltip.portalmod.portalgun_1"));
        list.add(ModUtil.tooltipComponent("tooltip.portalmod.portalgun_2"));
        list.add(ModUtil.tooltipComponent("tooltip.glacier.tri_shot_portal_gun.control"));
        list.add(ModUtil.tooltipComponent("tooltip.portalmod.portalgun_3"));
        list.add(ModUtil.tooltipComponent("tooltip.portalmod.portalgun_4"));
        list.add(ModUtil.tooltipComponent("tooltip.portalmod.portalgun_5"));
        list.add(ModUtil.tooltipComponent("tooltip.glacier.tri_shot_portal_gun.tertiary_crafting"));
        list.add(ModUtil.tooltipComponent("tooltip.portalmod.portalgun_6"));
        list.add(ModUtil.tooltipComponent("tooltip.portalmod.portalgun_7"));
    }
    /**
     * The Tri-Shot tooltip shows three portal-colour slots, but once Hammer locking
     * reduces the gun to one or two usable shots those slots should describe the
     * usable portal set rather than displaying grey "Locked" placeholders.
     *
     * This is intentionally display-only. CPGS already owns its own colour/skin
     * pipeline and the real Primary/Secondary/Tertiary NBT colours are untouched.
     */
    private static String[] getTooltipDisplayColors(CompoundNBT nbt, int fireMask,
                                                     String primary, String secondary, String tertiary) {
        int clean = fireMask & (PortalGunHammerConfiguration.PRIMARY
                | PortalGunHammerConfiguration.SECONDARY
                | PortalGunHammerConfiguration.TERTIARY);

        boolean p = (clean & PortalGunHammerConfiguration.PRIMARY) != 0;
        boolean s = (clean & PortalGunHammerConfiguration.SECONDARY) != 0;
        boolean t = (clean & PortalGunHammerConfiguration.TERTIARY) != 0;
        int count = (p ? 1 : 0) + (s ? 1 : 0) + (t ? 1 : 0);

        if (count == 0) {
            return new String[] {"locked", "locked", "locked"};
        }

        // A one-shot Tri-Shot is visually one solid portal colour across all three slots.
        if (count == 1) {
            String only = p ? primary : s ? secondary : tertiary;
            return new String[] {only, only, only};
        }

        if (count == 2) {
            // With exactly two usable shots, preserve the two real colour slots and let
            // the locked shot's display slot act as a live last-fired indicator for the
            // remaining pair. This generalizes the original Primary + Secondary rule to
            // every two-shot combination without changing any real portal colour NBT.
            int lastPortal = nbt != null && nbt.contains("LastPortal") ? nbt.getInt("LastPortal") : 0;

            if (p && t) {
                // Secondary is locked, so its middle slot follows Primary/Tertiary.
                String lastActive = lastPortal == 2 ? tertiary : primary;
                return new String[] {primary, lastActive, tertiary};
            }
            if (s && t) {
                // Primary is locked, so its first slot follows Secondary/Tertiary.
                String lastActive = lastPortal == 2 ? tertiary : secondary;
                return new String[] {lastActive, secondary, tertiary};
            }

            // Tertiary is locked, so its third slot follows Primary/Secondary.
            String lastActive = lastPortal == 1 ? secondary : primary;
            return new String[] {primary, secondary, lastActive};
        }

        return new String[] {primary, secondary, tertiary};
    }

    private static int getTooltipDisplayRgb(String colorName) {
        if ("locked".equals(colorName)) {
            return DyeColor.LIGHT_GRAY.getColorValue();
        }
        return PortalColors.getColor(colorName).getRGB();
    }

}
