package net.glacier.common.sorted.button;

import net.glacier.util.CubeDropperConfiguration;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class CubeSpecificSuperButtonConfiguration {
    public static final String TARGET_BUTTON_NBT = "GlacierTargetCubeSpecificSuperButton";
    public static final String TARGET_POS_NBT = "GlacierCubeSpecificSuperButtonPos";
    public static final String SELECTION_SLOTS_NBT = "CubeSelectionSlots";

    private CubeSpecificSuperButtonConfiguration() {
    }

    @Nullable
    public static CompoundNBT snapshot(World world, BlockPos clickedPos) {
        CubeSpecificSuperButtonTileEntity tile = findTile(world, clickedPos);
        if (tile == null) return null;

        CompoundNBT data = new CompoundNBT();
        data.putBoolean(TARGET_BUTTON_NBT, true);
        data.putLong(TARGET_POS_NBT, tile.getBlockPos().asLong());
        data.putInt(SELECTION_SLOTS_NBT, tile.getSelectionSlots());
        CubeDropperConfiguration.writeSelectionList(data, tile.getAllowedCubeIds());
        return data;
    }

    public static boolean apply(ServerPlayerEntity player, CompoundNBT data) {
        if (player == null || data == null || !data.getBoolean(TARGET_BUTTON_NBT)) return false;
        BlockPos requested = BlockPos.of(data.getLong(TARGET_POS_NBT));
        if (player.distanceToSqr(requested.getX() + 0.5D, requested.getY() + 0.5D,
                requested.getZ() + 0.5D) > 144.0D) return false;

        CubeSpecificSuperButtonTileEntity tile = findTile(player.level, requested);
        if (tile == null) return false;
        tile.setAllowedCubeIds(validateCubeIds(player.level, CubeDropperConfiguration.readSelectionList(data)));
        int requestedSlots = data.contains(SELECTION_SLOTS_NBT) ? data.getInt(SELECTION_SLOTS_NBT)
                : Math.max(1, tile.getAllowedCubeIds().size());
        tile.setSelectionSlots(Math.max(tile.getAllowedCubeIds().size(), requestedSlots));
        return true;
    }

    @Nullable
    public static CubeSpecificSuperButtonTileEntity findTile(World world, BlockPos pos) {
        if (world == null || pos == null) return null;
        BlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof CubeSpecificSuperButtonBlock)) return null;
        CubeSpecificSuperButtonBlock block = (CubeSpecificSuperButtonBlock)state.getBlock();
        BlockPos mainPos = block.getMainPosition(state, pos);
        TileEntity tile = world.getBlockEntity(mainPos);
        return tile instanceof CubeSpecificSuperButtonTileEntity
                ? (CubeSpecificSuperButtonTileEntity)tile : null;
    }

    private static List<String> validateCubeIds(World world, List<String> rawIds) {
        List<String> result = new ArrayList<>();
        if (world == null || rawIds == null) return result;
        Set<String> unique = new LinkedHashSet<>();
        for (String raw : rawIds) {
            if (unique.size() >= CubeDropperConfiguration.MAX_SELECTED_CUBES || raw == null) break;
            String trimmed = raw.trim();
            if (trimmed.isEmpty() || !unique.add(trimmed)) continue;

            ResourceLocation id;
            try {
                id = new ResourceLocation(trimmed);
            } catch (RuntimeException ignored) {
                unique.remove(trimmed);
                continue;
            }
            EntityType<?> type = ForgeRegistries.ENTITIES.getValue(id);
            if (type == null) {
                unique.remove(trimmed);
                continue;
            }
            Entity probe;
            try {
                probe = type.create(world);
            } catch (RuntimeException ignored) {
                probe = null;
            }
            if (!CubeDropperConfiguration.isSupportedCubeEntity(probe)) {
                unique.remove(trimmed);
                continue;
            }
            result.add(trimmed);
        }
        return result;
    }
}
