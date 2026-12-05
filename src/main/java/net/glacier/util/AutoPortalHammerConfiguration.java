package net.glacier.util;

import net.glacier.item.TriShotPortalGun;
import net.glacier.portal.AutoPortalChannelAccess;
import net.glacier.portal.TriShotAutoPortalAccess;
import net.glacier.portal.TriShotPortalRuntime;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.portalmod.common.sorted.autoportal.AutoPortalBlock;
import net.portalmod.common.sorted.autoportal.AutoPortalTileEntity;
import net.portalmod.common.sorted.button.QuadBlockCorner;
import net.portalmod.common.sorted.portal.PortalColors;
import net.portalmod.common.sorted.portal.PortalEnd;
import net.portalmod.common.sorted.portalgun.PortalGun;

import javax.annotation.Nullable;
import java.util.Optional;
import java.util.UUID;

/** Hammer-facing persistent channel/end configuration for PortalMod Auto Portals. */
public final class AutoPortalHammerConfiguration {
    public static final String TARGET_AUTOPORTAL_NBT = "GlacierHammerAutoPortal";
    public static final String TARGET_POS_NBT = "AutoPortalPos";
    public static final String CHANNEL_NBT = "AutoPortalChannel";
    public static final String MODE_NBT = "AutoPortalMode";
    public static final String HAMMER_GUN_CHANNEL_NBT = "HammerPortalGunChannel";
    public static final String MODE_PRIMARY = "Primary";
    public static final String MODE_SECONDARY = "Secondary";
    public static final String MODE_TERTIARY = "Tertiary";

    private AutoPortalHammerConfiguration() {}

    @Nullable
    public static AutoPortalTileEntity find(World world, BlockPos clicked) {
        if (world == null || clicked == null) return null;
        BlockState state = world.getBlockState(clicked);
        if (!(state.getBlock() instanceof AutoPortalBlock)) return null;
        AutoPortalBlock block = (AutoPortalBlock)state.getBlock();

        // AutoPortal's TileEntity lives on DOWN_LEFT, not MultiBlock's generic "main" (UP_LEFT)
        // part.  getMainPosition therefore points at a perfectly valid AutoPortal block with no TE,
        // which made Hammer interaction fail (most noticeably for floor/ceiling placements).  Use
        // the exact same corner transform as PortalMod's native AutoPortalBlock#use implementation.
        BlockPos tilePos = block.getOtherBlock(clicked, state.getValue(AutoPortalBlock.CORNER),
                QuadBlockCorner.DOWN_LEFT, state.getValue(AutoPortalBlock.FACING),
                state.getValue(AutoPortalBlock.DIRECTION));
        TileEntity tile = world.getBlockEntity(tilePos);
        return tile instanceof AutoPortalTileEntity ? (AutoPortalTileEntity)tile : null;
    }

    public static CompoundNBT snapshot(AutoPortalTileEntity portal) {
        if (portal == null) return null;
        CompoundNBT data = new CompoundNBT();
        data.putBoolean(TARGET_AUTOPORTAL_NBT, true);
        data.putLong(TARGET_POS_NBT, portal.getBlockPos().asLong());
        String channel = portal instanceof AutoPortalChannelAccess
                ? ((AutoPortalChannelAccess)portal).glacier$getAutoPortalChannel() : "";
        // Native PortalMod wrench links already know the physical gun UUID. Expose that as
        // the same canonical UUID shown by the Portal Gun Hammer screen instead of showing blank.
        if (channel.isEmpty() && portal.gunUUID != null) {
            channel = portal.gunUUID.toString().toLowerCase(java.util.Locale.ROOT);
        }
        data.putString(CHANNEL_NBT, channel);
        data.putString(MODE_NBT, mode(portal));
        return data;
    }

    public static void apply(ServerPlayerEntity player, AutoPortalTileEntity portal, CompoundNBT data) {
        if (portal == null || data == null || !data.getBoolean(TARGET_AUTOPORTAL_NBT)) return;
        String channel = sanitizeChannel(data.getString(CHANNEL_NBT));
        String mode = sanitizeMode(data.getString(MODE_NBT));
        if (portal instanceof AutoPortalChannelAccess) {
            ((AutoPortalChannelAccess)portal).glacier$setAutoPortalChannel(channel);
        }

        // A blank field intentionally removes Glacier's named-channel metadata but does not destroy
        // a PortalMod wrench/Portal-Gun link the mapper may already have configured.
        if (!channel.isEmpty()) {
            UUID root = PortalGunHammerConfiguration.rootForChannel(channel);
            int primary = validColor(portal.primaryColor, "blue");
            int secondary = validColor(portal.secondaryColor, "orange");

            // UUID channels belong to real physical guns.  Never promote an ordinary two-shot
            // Portal Gun into Tri-Shot routing merely because the AutoPortal screen happens to
            // expose a Tertiary button.  Named legacy mapper channels keep their old explicit
            // Tertiary behavior.
            Optional<UUID> physicalUuid = PortalGunHammerConfiguration.parsePhysicalUuid(channel);
            Boolean physicalTriShot = physicalUuid.isPresent() ? findPhysicalGunType(player, root) : null;
            boolean triShotRoot;
            if (!physicalUuid.isPresent()) {
                triShotRoot = true;
            } else if (physicalTriShot != null) {
                triShotRoot = physicalTriShot;
                if (physicalTriShot) {
                    TriShotPortalRuntime.registerServerRootAndBroadcast(root);
                } else {
                    // Repair roots that older Glacier versions accidentally promoted by linking
                    // a normal Portal Gun to AutoPortal Tertiary mode.
                    TriShotPortalRuntime.unregisterServerRootAndBroadcast(root);
                }
            } else {
                // A raw physical UUID is two-portal unless the player is actually carrying
                // the matching Tri-Shot while configuring this block.  Do not trust an old
                // runtime registration here: v418-v432 could accidentally register normal
                // Portal Gun UUIDs as Tri-Shot roots, which is the bug this path repairs.
                triShotRoot = false;
                TriShotPortalRuntime.unregisterServerRootAndBroadcast(root);
            }

            if (MODE_TERTIARY.equals(mode) && triShotRoot && portal instanceof TriShotAutoPortalAccess) {
                ((TriShotAutoPortalAccess)portal).glacier$linkTriShot(root, primary, secondary,
                        PortalColors.getIndex("lime"), 2);
            } else {
                // Unknown/ordinary physical UUID + Tertiary gracefully falls back to Secondary
                // and native link() clears any stale Glacier Tri-Shot extension on this block.
                PortalEnd end = MODE_PRIMARY.equals(mode) ? PortalEnd.PRIMARY : PortalEnd.SECONDARY;
                portal.link(root, end, primary, secondary);
            }
        } else if (portal.gunUUID != null) {
            // End selection remains useful for normally linked Auto Portals too.
            if (MODE_TERTIARY.equals(mode) && portal instanceof TriShotAutoPortalAccess
                    && ((TriShotAutoPortalAccess)portal).glacier$isTriShotLinked()) {
                // Cycle to exactly Tertiary without replacing the linked root/colors.
                for (int i = 0; i < 3 && ((TriShotAutoPortalAccess)portal).glacier$getTriShotMode() != 2; i++) {
                    ((TriShotAutoPortalAccess)portal).glacier$cycleTriShotMode();
                }
            } else if (!MODE_TERTIARY.equals(mode)) {
                PortalEnd end = MODE_PRIMARY.equals(mode) ? PortalEnd.PRIMARY : PortalEnd.SECONDARY;
                if (portal instanceof TriShotAutoPortalAccess
                        && ((TriShotAutoPortalAccess)portal).glacier$isTriShotLinked()) {
                    // Native link() is also Glacier's canonical "leave Tri-Shot" path.
                    portal.link(portal.gunUUID, end, validColor(portal.primaryColor, "blue"),
                            validColor(portal.secondaryColor, "orange"));
                } else {
                    portal.end = end;
                    portal.sendUpdate();
                }
            }
        }
        portal.setChanged();
        portal.sendUpdate();
    }

    public static String mode(AutoPortalTileEntity portal) {
        if (portal instanceof TriShotAutoPortalAccess) {
            TriShotAutoPortalAccess tri = (TriShotAutoPortalAccess)portal;
            if (tri.glacier$isTriShotLinked() && tri.glacier$getTriShotMode() == 2) return MODE_TERTIARY;
        }
        return portal != null && portal.end == PortalEnd.PRIMARY ? MODE_PRIMARY : MODE_SECONDARY;
    }

    public static String sanitizeMode(String mode) {
        if (MODE_PRIMARY.equalsIgnoreCase(mode)) return MODE_PRIMARY;
        if (MODE_TERTIARY.equalsIgnoreCase(mode)) return MODE_TERTIARY;
        return MODE_SECONDARY;
    }


    @Nullable
    private static Boolean findPhysicalGunType(ServerPlayerEntity player, UUID root) {
        if (player == null || root == null) return null;
        boolean foundNormal = false;
        for (ItemStack stack : player.inventory.items) {
            if (!(stack.getItem() instanceof PortalGun)) continue;
            Optional<UUID> uuid = PortalGun.getUUID(stack);
            if (!uuid.isPresent() || !root.equals(uuid.get())) continue;
            if (stack.getItem() instanceof TriShotPortalGun) return Boolean.TRUE;
            foundNormal = true;
        }
        ItemStack offhand = player.getOffhandItem();
        if (offhand.getItem() instanceof PortalGun) {
            Optional<UUID> uuid = PortalGun.getUUID(offhand);
            if (uuid.isPresent() && root.equals(uuid.get())) {
                if (offhand.getItem() instanceof TriShotPortalGun) return Boolean.TRUE;
                foundNormal = true;
            }
        }
        return foundNormal ? Boolean.FALSE : null;
    }


    public static String sanitizeChannel(String channel) {
        String raw = channel == null ? "" : channel.trim();
        if (raw.matches("(?i)[0-9a-f]{32}") || raw.matches("(?i)[0-9a-f-]{36}")) {
            return raw.toLowerCase(java.util.Locale.ROOT);
        }
        return IcePickConfig.sanitizeChannel(raw);
    }

    private static int validColor(Integer current, String fallback) {
        if (current != null && current >= 0 && current < PortalColors.values().length) return current;
        return PortalColors.getIndex(fallback);
    }
}
