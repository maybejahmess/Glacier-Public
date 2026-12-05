package net.portalmod.common.sorted.lettering;

import net.glacier.init.BlockInit;
import net.glacier.util.DyedFizzlerUtil;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUseContext;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.List;
import net.minecraft.client.gui.screen.Screen;

public class LetteringBlockItem extends BlockItem {
    public static final String SCALE_KEY = "GlacierLetterScale";
    private final String letterId;

    public LetteringBlockItem(LetteringBlock block, String letterId, Properties properties) {
        super(block, properties);
        this.letterId = letterId;
    }

    public String getLetterId() {
        return letterId;
    }

    private static PlacementTint getOffhandPlacementTint(ItemUseContext context) {
        if (context.getPlayer() == null) {
            return PlacementTint.DEFAULT;
        }

        ItemStack offhand = context.getPlayer().getOffhandItem();
        if (offhand == null || offhand.isEmpty()) {
            return PlacementTint.DEFAULT;
        }

        net.minecraft.item.DyeColor dyeColor = DyedFizzlerUtil.getDyeColor(offhand);
        if (dyeColor != null) {
            return new PlacementTint(dyeColor, -1, false);
        }

        int customColor = LetteringHostBlock.getCustomItemColor(offhand);
        if (customColor >= 0) {
            return new PlacementTint(net.minecraft.item.DyeColor.WHITE, customColor, false);
        }

        if (LetteringHostBlock.isGlowToggleItem(offhand)) {
            return new PlacementTint(net.minecraft.item.DyeColor.WHITE, -1, true);
        }

        return PlacementTint.DEFAULT;
    }

    private static LetterPart createPlacedPart(String letterId, int scale, int offsetX, int offsetY, Direction face, Direction rotation, PlacementTint tint) {
        PlacementTint safeTint = tint == null ? PlacementTint.DEFAULT : tint;
        return new LetterPart(letterId, safeTint.color, safeTint.customColor, safeTint.glowing, scale, offsetX, offsetY, face, rotation);
    }

    private static final class PlacementTint {
        static final PlacementTint DEFAULT = new PlacementTint(net.minecraft.item.DyeColor.WHITE, -1, false);

        final net.minecraft.item.DyeColor color;
        final int customColor;
        final boolean glowing;

        PlacementTint(net.minecraft.item.DyeColor color, int customColor, boolean glowing) {
            this.color = color == null ? net.minecraft.item.DyeColor.WHITE : color;
            this.customColor = customColor;
            this.glowing = glowing;
        }
    }

    public static int getScale(ItemStack stack) {
        return LetteringScaleState.getClientScale();
    }

    public static void setScale(ItemStack stack, int scale) {
        LetteringScaleState.setClientScale(scale);
        if (stack != null && !stack.isEmpty()) {
            stack.getOrCreateTag().putInt(SCALE_KEY, LetteringScaleState.getClientScale());
        }
    }

    public static int changeScale(ItemStack stack, int delta) {
        int next = LetteringScaleState.changeClientScale(delta);
        if (stack != null && !stack.isEmpty()) {
            stack.getOrCreateTag().putInt(SCALE_KEY, next);
        }
        return next;
    }

    public static String scaleLabel(int scale) {
        if (scale >= 16) return "Full Block";
        if (scale == 1) return "1 pixel";
        return scale + "x" + scale + " pixels";
    }

    @Override
    public ActionResultType useOn(ItemUseContext context) {
        World world = context.getLevel();
        ItemStack stack = context.getItemInHand();

        boolean clickedHost = world.getBlockState(context.getClickedPos()).is(BlockInit.LETTERING_HOST.get());
        BlockPos sideHostPos = context.getClickedPos().relative(context.getClickedFace());
        boolean sideAlreadyHost = world.getBlockState(sideHostPos).is(BlockInit.LETTERING_HOST.get());

        Direction supportFace;
        BlockPos hostPos;

        if (clickedHost) {
            hostPos = context.getClickedPos();
            supportFace = resolveExistingHostFace(world, hostPos, context.getClickedFace());
        } else if (sideAlreadyHost) {
            hostPos = sideHostPos;
            supportFace = context.getClickedFace().getOpposite();
        } else {
            supportFace = context.getClickedFace().getOpposite();
            hostPos = sideHostPos;
        }

        if (supportFace == Direction.UP || supportFace == Direction.DOWN) {
            // Floor and roof lettering variants are disabled.
            return ActionResultType.FAIL;
        }

        if (!world.getBlockState(hostPos).is(BlockInit.LETTERING_HOST.get())) {
            if (!world.getBlockState(hostPos).canBeReplaced(new net.minecraft.item.BlockItemUseContext(context))) {
                return ActionResultType.FAIL;
            }
            if (!world.setBlock(hostPos, BlockInit.LETTERING_HOST.get().defaultBlockState(), 11)) {
                return ActionResultType.FAIL;
            }
        }

        TileEntity te = world.getBlockEntity(hostPos);
        if (!(te instanceof LetteringHostTileEntity)) {
            if (!world.setBlock(hostPos, BlockInit.LETTERING_HOST.get().defaultBlockState(), 11)) {
                return ActionResultType.FAIL;
            }
            te = world.getBlockEntity(hostPos);
        }
        if (!(te instanceof LetteringHostTileEntity)) {
            return ActionResultType.FAIL;
        }

        LetteringHostTileEntity host = (LetteringHostTileEntity) te;

        if (stack.hasTag() && stack.getTag().getBoolean("GlacierLetterHostCopy")) {
            ListNBT parts = stack.getTag().getList("GlacierLetterHostParts", net.minecraftforge.common.util.Constants.NBT.TAG_COMPOUND);
            if (!world.isClientSide) {
                host.loadPartsOnlyRetargeted(parts, supportFace);
            }
            return ActionResultType.sidedSuccess(world.isClientSide);
        }

        int scale = world.isClientSide || context.getPlayer() == null ? getScale(stack) : LetteringNetwork.getServerScale(context.getPlayer(), stack);
        Direction rotation = resolveLetterRotation(context, supportFace);
        int[] uv = computeOffsetStrict(context.getClickLocation(), hostPos, supportFace, scale, this.letterId);
        PlacementTint tint = getOffhandPlacementTint(context);
        LetterPart part = createPlacedPart(this.letterId, scale, uv[0], uv[1], supportFace, rotation, tint);

        if (!addPartOrNearby(host, part)) {
            if (tryPlaceInNeighborHost(world, hostPos, supportFace, context.getClickLocation(), scale, this.letterId, rotation, tint)) {
                return ActionResultType.sidedSuccess(world.isClientSide);
            }
            return ActionResultType.sidedSuccess(world.isClientSide);
        }

        if (!world.isClientSide && context.getPlayer() != null && !context.getPlayer().isCreative()) {
            stack.shrink(1);
        }

        return ActionResultType.sidedSuccess(world.isClientSide);
    }

    private static boolean addPartOrNearby(LetteringHostTileEntity host, LetterPart requested) {
        // Strict placement: do not slide to a nearby pixel.
        return host.addPartSmooth(requested);
    }

    private static int[] computeOffset(Vector3d hit, BlockPos hostPos, Direction face, int scale, String letterId) {
        return computeOffsetStrict(hit, hostPos, face, scale, letterId);
    }

    private static int[] computeOffsetStrict(Vector3d hit, BlockPos hostPos, Direction face, int scale, String letterId) {
        RawPlacement raw = computeRawPlacement(hit, hostPos, face);

        // Center the actual symbol-grid hitbox under the crosshair when this is a symbol.
        int[] anchor = LetterPart.getPlacementAnchor(letterId, scale);
        int offX = raw.offX - anchor[0];
        int offY = raw.offY - anchor[1];

        if (LetteringGridSnapState.isEnabled()) {
            int[] snapped = snapOffsetToGrid(raw.offX, raw.offY, anchor, scale);
            offX = snapped[0];
            offY = snapped[1];
            return new int[] {offX, offY};
        }

        offX = clamp(offX, -15, 15);
        offY = clamp(offY, -15, 15);
        return new int[] {offX, offY};
    }

    private static boolean tryPlaceInNeighborHost(World world, BlockPos hostPos, Direction face, Vector3d hit, int scale, String letterId, Direction rotation, PlacementTint tint) {
        RawPlacement raw = computeRawPlacement(hit, hostPos, face);
        int[] anchor = LetterPart.getPlacementAnchor(letterId, scale);
        int centeredX = raw.offX - anchor[0];
        int centeredY = raw.offY - anchor[1];

        if (LetteringGridSnapState.isEnabled()) {
            int[] snapped = snapOffsetToGrid(raw.offX, raw.offY, anchor, scale);
            return false;
        }

        Direction shiftDir = null;
        int shiftedX = centeredX;
        int shiftedY = centeredY;

        if (centeredX > 15) {
            shiftDir = horizontalAxisDirection(face, true);
            shiftedX = centeredX - 16;
        } else if (centeredX < -15) {
            shiftDir = horizontalAxisDirection(face, false);
            shiftedX = centeredX + 16;
        } else if (centeredY > 15) {
            shiftDir = verticalAxisDirection(face, true);
            shiftedY = centeredY - 16;
        } else if (centeredY < -15) {
            shiftDir = verticalAxisDirection(face, false);
            shiftedY = centeredY + 16;
        }

        if (shiftDir == null) {
            return false;
        }

        BlockPos neighborPos = hostPos.relative(shiftDir);
        if (!world.getBlockState(neighborPos).is(BlockInit.LETTERING_HOST.get())) {
            if (!world.getBlockState(neighborPos).getMaterial().isReplaceable()) {
                return false;
            }
            if (!world.setBlock(neighborPos, BlockInit.LETTERING_HOST.get().defaultBlockState(), 11)) {
                return false;
            }
        }

        TileEntity te = world.getBlockEntity(neighborPos);
        if (!(te instanceof LetteringHostTileEntity)) {
            return false;
        }

        LetterPart shifted = createPlacedPart(
                letterId,
                scale,
                clamp(shiftedX, -15, 15),
                clamp(shiftedY, -15, 15),
                face,
                rotation,
                tint
        );
        return ((LetteringHostTileEntity) te).addPartSmooth(shifted);
    }

    private static int[] snapOffsetToGrid(int rawX, int rawY, int[] anchor, int scale) {
        int maxOffset = Math.max(0, 16 - scale);
        if (maxOffset <= 0) {
            return new int[] {0, 0};
        }

        int step = Math.max(1, scale);

        // Grid snap should select the cell the crosshair is inside, not the symbol's reduced hitbox anchor.
        return new int[] {
                snapRawToCell(rawX, step, maxOffset),
                snapRawToCell(rawY, step, maxOffset)
        };
    }

    private static int snapRawToCell(int raw, int step, int maxOffset) {
        int snapped = (raw / step) * step;
        return clamp(snapped, 0, maxOffset);
    }

    private static RawPlacement computeRawPlacement(Vector3d hit, BlockPos hostPos, Direction face) {
        double localX = hit.x - hostPos.getX();
        double localY = hit.y - hostPos.getY();
        double localZ = hit.z - hostPos.getZ();

        double u;
        double v;
        switch (face) {
            case EAST:
            case WEST:
                u = localZ;
                v = localY;
                break;
            case NORTH:
            case SOUTH:
            default:
                u = localX;
                v = localY;
                break;
        }

        return new RawPlacement((int)Math.floor(u * 16.0D), (int)Math.floor(v * 16.0D));
    }

    private static Direction horizontalAxisDirection(Direction face, boolean positive) {
        switch (face) {
            case EAST:
            case WEST:
                return positive ? Direction.SOUTH : Direction.NORTH;
            default:
                return positive ? Direction.EAST : Direction.WEST;
        }
    }

    private static Direction verticalAxisDirection(Direction face, boolean positive) {
        switch (face) {
            case UP:
            case DOWN:
                return positive ? Direction.SOUTH : Direction.NORTH;
            default:
                return positive ? Direction.UP : Direction.DOWN;
        }
    }

    private static final class RawPlacement {
        final int offX;
        final int offY;

        RawPlacement(int offX, int offY) {
            this.offX = offX;
            this.offY = offY;
        }
    }

    private static Direction resolveLetterRotation(ItemUseContext context, Direction supportFace) {
        return Direction.NORTH;
    }

    private static Direction resolveExistingHostFace(World world, BlockPos hostPos, Direction fallback) {
        TileEntity te = world.getBlockEntity(hostPos);
        if (te instanceof LetteringHostTileEntity) {
            java.util.List<LetterPart> parts = ((LetteringHostTileEntity) te).getParts();
            if (!parts.isEmpty()) {
                return parts.get(parts.size() - 1).face;
            }
        }
        return fallback;
    }

    private static double clampDouble(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable World world, List<ITextComponent> tooltip, ITooltipFlag flag) {
        super.appendHoverText(stack, world, tooltip, flag);

        tooltip.add(new TranslationTextComponent("tooltip.glacier.lettering.scale", scaleLabel(getScale(stack))));

        if (Screen.hasControlDown()) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.lettering.scroll"));
            tooltip.add(new TranslationTextComponent("tooltip.glacier.lettering.host"));
            tooltip.add(new TranslationTextComponent("tooltip.glacier.lettering.dye"));
            tooltip.add(new TranslationTextComponent("tooltip.glacier.lettering.glow"));
            tooltip.add(new TranslationTextComponent("tooltip.glacier.lettering.grid_snap"));
            tooltip.add(new TranslationTextComponent("tooltip.glacier.lettering.grid_snap.controls"));
        } else {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.hold_ctrl"));
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }


}
