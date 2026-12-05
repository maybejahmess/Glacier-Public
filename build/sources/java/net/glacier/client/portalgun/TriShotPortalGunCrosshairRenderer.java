package net.glacier.client.portalgun;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.glacier.Glacier;
import net.glacier.client.compat.CustomizablePortalGunSkinsCompat;
import net.glacier.item.TriShotPortalGun;
import net.glacier.portal.TriShotPortalRuntime;
import net.glacier.util.PortalGunHammerConfiguration;
import net.minecraft.client.MainWindow;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldVertexBufferUploader;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.DyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.GameType;
import net.minecraft.world.World;
import net.portalmod.common.blocks.PortalableBlock;
import net.portalmod.common.sorted.portal.ClientPortalManager;
import net.portalmod.common.sorted.portal.PortalEnd;
import net.portalmod.common.sorted.portal.PortalEntity;
import net.portalmod.common.sorted.portalgun.PortalGun;
import net.portalmod.core.config.PortalModConfigManager;

import java.util.Optional;
import java.util.UUID;

/**
 * Tri-Shot-specific Portal Gun HUD renderer.
 *
 * The supplied Tri-Shot crosshair textures are 66x99:
 *   columns 0/1 = disabled/enabled
 *   row 0 = Tertiary (top arc)
 *   row 1 = Secondary (right arc)
 *   row 2 = Primary (lower-left arc)
 *
 * Normal Portal Guns continue to use PortalMod's original renderer.
 */
public final class TriShotPortalGunCrosshairRenderer {
    private static final String BASE = "textures/gui/crosshair/portalgun_crosshair_";

    /** Size of one source cell in David's supplied atlas. */
    private static final int SOURCE_PART_SIZE = 33;
    private static final int TEXTURE_WIDTH = 66;
    private static final int TEXTURE_HEIGHT = 99;

    /**
     * Match PortalMod's native Portal Gun crosshair exactly: one 33x33 source
     * cell is drawn 1:1 at 33x33 GUI pixels with the stock -17/-17 offset.
     * Tertiary keeps the accepted one-pixel vertical nudge for visual centering.
     */
    private static final int DRAW_SIZE = 33;
    private static final int DRAW_OFFSET = -17;
    private static final int TERTIARY_Y_NUDGE = 1;

    // The PortalMod last-fired rings were authored for the stock two-portal
    // reticle. The Tri-Shot arcs occupy more of the 33x33 cell, so drawing those
    // rings at PortalMod's stock origin clips them into the three-way circle. Keep
    // the exact PortalMod/CPGS ring art, but move each marker just outside the arc
    // it labels.
    private static final int LAST_DOT_PRIMARY_X = 5;
    private static final int LAST_DOT_PRIMARY_Y = 20;
    private static final int LAST_DOT_SECONDARY_X = 6;
    private static final int LAST_DOT_SECONDARY_Y = 2;
    private static final int LAST_DOT_PIXEL_WIDTH = 5;
    private static final int LAST_DOT_PIXEL_HEIGHT = 7;
    private static final int LAST_DOT_PRIMARY_U = 0;
    private static final int LAST_DOT_PRIMARY_V = 12;
    private static final int LAST_DOT_TERTIARY_X = 14;
    private static final int LAST_DOT_TERTIARY_Y = -7;

    private static final int TERTIARY_ROW = 0;
    private static final int SECONDARY_ROW = 1;
    private static final int PRIMARY_ROW = 2;

    private TriShotPortalGunCrosshairRenderer() {
    }

    public static boolean shouldReplacePortalModCrosshair() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.getMainHandItem().getItem() instanceof TriShotPortalGun;
    }

    public static void render(MatrixStack matrixStack) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.gameMode == null) {
            return;
        }

        ItemStack itemStack = mc.player.getMainHandItem();
        if (!(itemStack.getItem() instanceof TriShotPortalGun)
                || !mc.options.getCameraType().isFirstPerson()
                || mc.gameMode.getPlayerMode() == GameType.SPECTATOR) {
            return;
        }

        Optional<UUID> rootOptional = PortalGun.getUUID(itemStack);
        if (!rootOptional.isPresent()) {
            return;
        }

        UUID root = rootOptional.get();
        TriShotPortalRuntime.registerRoot(root);
        // Mark the held Tri-Shot root as locally owned for Glacier's separate
        // Tertiary appearance sync. This does not touch CPGS relay ownership.
        CustomizablePortalGunSkinsCompat.rememberLocalTriShotRoot(root);

        boolean primaryEnabled;
        boolean secondaryEnabled;
        boolean tertiaryEnabled;

        if (PortalModConfigManager.CROSSHAIR.get()) {
            // Preserve PortalMod's Portal-1-style mode: bright means the current
            // target surface is portalable, not that a portal is already placed.
            boolean isPortalable = isLookingAtPortalableSurface(mc.player, mc.level);
            primaryEnabled = isPortalable;
            secondaryEnabled = isPortalable;
            tertiaryEnabled = isPortalable;
        } else {
            // Each Tri-Shot arc is a placement indicator for its own portal. It must
            // light independently as soon as that portal exists; directed routing/open
            // state and PortalMod's two-shot chain lock must not gate another arc.
            ClientPortalManager manager = ClientPortalManager.getInstance();
            primaryEnabled = isPlaced(manager.get(root, PortalEnd.PRIMARY));
            secondaryEnabled = isPlaced(manager.get(root, PortalEnd.SECONDARY));
            tertiaryEnabled = isPlaced(manager.get(
                    TriShotPortalRuntime.companionUuid(root), PortalEnd.PRIMARY));
        }

        CompoundNBT nbt = itemStack.getOrCreateTag();
        int fireMask = PortalGunHammerConfiguration.getFireMask(itemStack);
        primaryEnabled &= (fireMask & PortalGunHammerConfiguration.PRIMARY) != 0;
        secondaryEnabled &= (fireMask & PortalGunHammerConfiguration.SECONDARY) != 0;
        tertiaryEnabled &= (fireMask & PortalGunHammerConfiguration.TERTIARY) != 0;
        DyeColor primaryColor = PortalGun.getLeftDyeColour(nbt);
        DyeColor secondaryColor = PortalGun.getRightDyeColour(nbt);
        DyeColor tertiaryColor = TriShotPortalGun.getTertiaryDyeColour(nbt);

        // CPGS normally hooks PortalGunCrosshairRenderer.renderCrosshairPart().
        // The Tri-Shot replaces that renderer entirely, so reproduce CPGS's public
        // local tint API here. Portal 3 now has its own Glacier-backed CPGS skin/color selection.
        // Ask Glacier's unified Tri-Shot CPGS bridge for all three slots. Unlike the
        // old direct RGB calls, this also resolves the selected CPGS portal skin's
        // animated/current color, so the last-shot indicator matches the portal skin.
        // For the held gun, Primary/Secondary must use CPGS's exact local crosshair
        // tint path. This is the same RelaySkinSync#getLocalPortalRgb path used by
        // CPGS's own PortalGunCrosshairPortalColorMixin, including animated portal
        // skins. Fall back to Glacier's synchronized record only when the optional
        // CPGS API is unavailable. Tertiary remains Glacier-backed because CPGS has
        // no native third PortalEnd.
        Integer cpgsPrimaryRgb = CustomizablePortalGunSkinsCompat.getLocalPortalRgb(PortalEnd.PRIMARY);
        if (cpgsPrimaryRgb == null) {
            cpgsPrimaryRgb = CustomizablePortalGunSkinsCompat.getSyncedTriShotPortalRgb(root, 1);
        }
        Integer cpgsSecondaryRgb = CustomizablePortalGunSkinsCompat.getLocalPortalRgb(PortalEnd.SECONDARY);
        if (cpgsSecondaryRgb == null) {
            cpgsSecondaryRgb = CustomizablePortalGunSkinsCompat.getSyncedTriShotPortalRgb(root, 2);
        }
        Integer cpgsTertiaryRgb = CustomizablePortalGunSkinsCompat.getSyncedTriShotPortalRgb(root, 3);

        renderPart(matrixStack, PRIMARY_ROW, primaryColor, primaryEnabled, cpgsPrimaryRgb);
        renderPart(matrixStack, SECONDARY_ROW, secondaryColor, secondaryEnabled, cpgsSecondaryRgb);
        renderPart(matrixStack, TERTIARY_ROW, tertiaryColor, tertiaryEnabled, cpgsTertiaryRgb);

        // Portal-1-style crosshair also shows which portal was fired last. Tri-Shot
        // keeps PortalMod's native left/right dots and adds a matching TOP dot for
        // Tertiary (LastPortal == 2). The Tertiary texture is authored above the ring,
        // mirroring PortalMod's left/right indicator geometry.
        if (PortalModConfigManager.CROSSHAIR.get()) {
            CompoundNBT tag = itemStack.getTag();
            if (tag != null && tag.contains("LastPortal")) {
                int lastPortal = tag.getInt("LastPortal");
                if (lastPortal == -1) {
                    renderLastShotDot(matrixStack, PortalEnd.PRIMARY, primaryColor, cpgsPrimaryRgb);
                } else if (lastPortal == 1) {
                    renderLastShotDot(matrixStack, PortalEnd.SECONDARY, secondaryColor, cpgsSecondaryRgb);
                } else if (lastPortal == 2) {
                    renderTertiaryLastShotDot(matrixStack, tertiaryColor, cpgsTertiaryRgb);
                }
            }
        }
    }

    private static boolean isPlaced(PortalEntity portal) {
        return portal != null && portal.isAlive();
    }

    private static boolean isLookingAtPortalableSurface(PlayerEntity player, World level) {
        Minecraft mc = Minecraft.getInstance();
        Vector3d rayPath = player.getViewVector(0).scale(mc.gameRenderer.getRenderDistance());
        Vector3d from = player.getEyePosition(0);
        Vector3d to = from.add(rayPath);
        RayTraceContext rayCtx = new RayTraceContext(from, to,
                RayTraceContext.BlockMode.COLLIDER, RayTraceContext.FluidMode.ANY, null);
        BlockRayTraceResult rayTrace = PortalGun.customClip(level, rayCtx);
        return PortalableBlock.isPortalable(level.getBlockState(rayTrace.getBlockPos()), rayTrace.getDirection(), level);
    }

    private static void renderLastShotDot(MatrixStack matrixStack, PortalEnd end, DyeColor dyeColor, Integer ignoredRgb) {
        // Do not reuse a cached/synchronized color for Primary/Secondary here. CPGS's
        // own PortalGunCrosshairPortalColorMixin asks RelaySkinSync#getLocalPortalRgb
        // at the moment renderCrosshairDot begins, so do the exact same thing every
        // frame. This is important for live color changes and animated skins.
        Integer liveCpgsRgb = CustomizablePortalGunSkinsCompat.getLocalPortalRgb(end);
        boolean tinted = liveCpgsRgb != null;
        ResourceLocation texture = new ResourceLocation("portalmod",
                BASE + "dots_" + (tinted ? "white" : dyeColor.getName()) + ".png");
        float[] rgb = rgb(liveCpgsRgb);
        MainWindow window = Minecraft.getInstance().getWindow();

        // Mirror PortalMod renderCrosshairDot + CPGS's tint replacement exactly:
        // disable blending, bind PortalMod's own white dots atlas, draw with the live
        // CPGS RGB vertex tint, then restore blending. Reset the global shader color
        // first so a stale HUD RenderSystem tint cannot multiply the dot to grey.
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
        Minecraft.getInstance().getTextureManager().bind(texture);

        int xOffset = end == PortalEnd.PRIMARY ? LAST_DOT_PRIMARY_X : LAST_DOT_SECONDARY_X;
        int yOffset = end == PortalEnd.PRIMARY ? LAST_DOT_PRIMARY_Y : LAST_DOT_SECONDARY_Y;
        blit(matrixStack, window.getGuiScaledWidth() / 2 + DRAW_OFFSET + xOffset,
                window.getGuiScaledHeight() / 2 + DRAW_OFFSET + yOffset, 0,
                0, end == PortalEnd.PRIMARY ? 0 : SOURCE_PART_SIZE,
                SOURCE_PART_SIZE, SOURCE_PART_SIZE, DRAW_SIZE, DRAW_SIZE,
                SOURCE_PART_SIZE, SOURCE_PART_SIZE * 2, rgb[0], rgb[1], rgb[2]);
        RenderSystem.enableBlend();
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void renderTertiaryLastShotDot(MatrixStack matrixStack, DyeColor dyeColor, Integer cpgsRgb) {
        boolean tinted = cpgsRgb != null;
        // Tertiary has no native CPGS PortalEnd, but it still uses PortalMod's exact
        // last-shot dot atlas. Only the color source differs: Glacier's synchronized
        // tertiary CPGS-compatible RGB drives the same white mask.
        ResourceLocation texture = new ResourceLocation("portalmod",
                BASE + "dots_" + (tinted ? "white" : dyeColor.getName()) + ".png");
        float[] rgb = rgb(cpgsRgb);
        MainWindow window = Minecraft.getInstance().getWindow();
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
        Minecraft.getInstance().getTextureManager().bind(texture);
        blit(matrixStack,
                window.getGuiScaledWidth() / 2 + DRAW_OFFSET + LAST_DOT_TERTIARY_X,
                window.getGuiScaledHeight() / 2 + DRAW_OFFSET + LAST_DOT_TERTIARY_Y,
                0,
                LAST_DOT_PRIMARY_U, LAST_DOT_PRIMARY_V,
                LAST_DOT_PIXEL_WIDTH, LAST_DOT_PIXEL_HEIGHT,
                LAST_DOT_PIXEL_WIDTH, LAST_DOT_PIXEL_HEIGHT,
                SOURCE_PART_SIZE, SOURCE_PART_SIZE * 2,
                rgb[0], rgb[1], rgb[2]);
        RenderSystem.enableBlend();
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static float[] rgb(Integer cpgsRgb) {
        if (cpgsRgb == null) return new float[] {1.0F, 1.0F, 1.0F};
        int value = cpgsRgb & 0xFFFFFF;
        return new float[] {
                ((value >> 16) & 0xFF) / 255.0F,
                ((value >> 8) & 0xFF) / 255.0F,
                (value & 0xFF) / 255.0F
        };
    }

    private static void renderPart(MatrixStack matrixStack, int row, DyeColor dyeColor,
                                   boolean enabled, Integer cpgsRgb) {
        final boolean cpgsTinted = cpgsRgb != null;
        ResourceLocation texture = new ResourceLocation(Glacier.MODID,
                BASE + (cpgsTinted ? "white" : dyeColor.getName()) + ".png");

        float red = 1.0F;
        float green = 1.0F;
        float blue = 1.0F;
        if (cpgsTinted) {
            int rgb = cpgsRgb & 0xFFFFFF;
            red = ((rgb >> 16) & 0xFF) / 255.0F;
            green = ((rgb >> 8) & 0xFF) / 255.0F;
            blue = (rgb & 0xFF) / 255.0F;
        }

        MainWindow window = Minecraft.getInstance().getWindow();
        int u = enabled ? SOURCE_PART_SIZE : 0;
        int v = row * SOURCE_PART_SIZE;

        RenderSystem.disableBlend();
        Minecraft.getInstance().getTextureManager().bind(texture);
        // The supplied disabled (left-column) atlas art is authored one pixel
        // farther right than the enabled (right-column) art. Compensate at draw
        // time so changing enabled state never makes the reticle jump sideways.
        int disabledXCorrection = enabled ? 0 : -1;
        blit(matrixStack,
                window.getGuiScaledWidth() / 2 + DRAW_OFFSET + disabledXCorrection,
                window.getGuiScaledHeight() / 2 + DRAW_OFFSET + (row == TERTIARY_ROW ? TERTIARY_Y_NUDGE : 0),
                0,
                u,
                v,
                SOURCE_PART_SIZE,
                SOURCE_PART_SIZE,
                DRAW_SIZE,
                DRAW_SIZE,
                TEXTURE_WIDTH,
                TEXTURE_HEIGHT,
                red,
                green,
                blue);
        RenderSystem.enableBlend();
    }

    private static void blit(MatrixStack matrixStack, int x, int y, int z,
                             float u0, float v0, int sourceWidth, int sourceHeight,
                             int drawWidth, int drawHeight,
                             int textureWidth, int textureHeight,
                             float red, float green, float blue) {
        innerBlit(matrixStack.last().pose(),
                x, x + drawWidth,
                y, y + drawHeight,
                z,
                u0 / (float) textureWidth,
                (u0 + sourceWidth) / (float) textureWidth,
                v0 / (float) textureHeight,
                (v0 + sourceHeight) / (float) textureHeight,
                red, green, blue);
    }

    private static void innerBlit(Matrix4f matrix, int x0, int x1, int y0, int y1, int z,
                                  float u0, float u1, float v0, float v1,
                                  float red, float green, float blue) {
        BufferBuilder buffer = Tessellator.getInstance().getBuilder();
        buffer.begin(7, DefaultVertexFormats.POSITION_COLOR_TEX);
        buffer.vertex(matrix, (float) x0, (float) y1, (float) z).color(red, green, blue, 1f).uv(u0, v1).endVertex();
        buffer.vertex(matrix, (float) x1, (float) y1, (float) z).color(red, green, blue, 1f).uv(u1, v1).endVertex();
        buffer.vertex(matrix, (float) x1, (float) y0, (float) z).color(red, green, blue, 1f).uv(u1, v0).endVertex();
        buffer.vertex(matrix, (float) x0, (float) y0, (float) z).color(red, green, blue, 1f).uv(u0, v0).endVertex();
        buffer.end();
        RenderSystem.enableAlphaTest();
        WorldVertexBufferUploader.end(buffer);
    }
}
