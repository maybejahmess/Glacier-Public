package net.glacier.item;

import net.glacier.network.IcePickNetwork;
import net.glacier.util.IcePickConfig;
import net.glacier.util.CubeDropperStateHelper;
import net.glacier.util.TestElementDisableConfiguration;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUseContext;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Hand;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.World;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.cubedropper.CubeDropperTileEntity;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class IcePickItem extends Item {
    private static final String STORED_TAGS_NBT = "GlacierStoredIcePickTags";
    private static final String PLAYER_STORED_TAGS_NBT = "GlacierIcePickTagClipboard";
    private static final Map<UUID, CompoundNBT> TAG_CLIPBOARD = new ConcurrentHashMap<>();

    public IcePickItem(Properties properties) {
        super(properties);
    }

    @Override
    public ActionResultType useOn(ItemUseContext context) {
        CubeDropperTileEntity dropper = CubeDropperStateHelper.findDropper(
                context.getLevel(), context.getClickedPos());
        if (dropper != null) {
            if (!context.getLevel().isClientSide && context.getPlayer() instanceof ServerPlayerEntity) {
                IcePickNetwork.openIcePick((ServerPlayerEntity)context.getPlayer(), dropper);
            }
            return ActionResultType.sidedSuccess(context.getLevel().isClientSide);
        }

        if (TestElementDisableConfiguration.supports(
                context.getLevel().getBlockState(context.getClickedPos()))) {
            if (!context.getLevel().isClientSide && context.getPlayer() instanceof ServerPlayerEntity) {
                IcePickNetwork.openTestElementIcePick((ServerPlayerEntity)context.getPlayer(),
                        context.getLevel(), context.getClickedPos());
            }
            return ActionResultType.sidedSuccess(context.getLevel().isClientSide);
        }

        return ActionResultType.PASS;
    }

    @Override
    public ActionResultType interactLivingEntity(ItemStack stack, PlayerEntity player, LivingEntity target, Hand hand) {
        if (!IcePickConfig.isSupported(target)) return ActionResultType.PASS;

        if (player.isShiftKeyDown() && target instanceof Cube) {
            if (!player.level.isClientSide) {
                this.copyOrApplyTags(stack, player, target, hand);
            }
            return ActionResultType.sidedSuccess(player.level.isClientSide);
        }

        if (!player.level.isClientSide && player instanceof ServerPlayerEntity) {
            IcePickNetwork.openIcePick((ServerPlayerEntity)player, target);
        }
        return ActionResultType.sidedSuccess(player.level.isClientSide);
    }

    private void copyOrApplyTags(ItemStack stack, PlayerEntity player, LivingEntity target, Hand hand) {
        CompoundNBT stored = getClipboard(stack, player);
        if (stored == null || !stored.getBoolean("Valid")) {
            CompoundNBT copied = IcePickConfig.snapshotTagState(target);
            if (!copied.getBoolean("Valid")) return;
            storeClipboard(stack, player, hand, copied);
            player.displayClientMessage(new StringTextComponent("Ice Pick copied active tags.")
                    .withStyle(TextFormatting.AQUA), true);
            return;
        }

        if (IcePickConfig.applyTagState(target, stored)) {
            clearClipboard(stack, player, hand);
            player.displayClientMessage(new StringTextComponent("Ice Pick applied copied tags.")
                    .withStyle(TextFormatting.GREEN), true);
        }
    }

    private static CompoundNBT getClipboard(ItemStack stack, PlayerEntity player) {
        CompoundNBT memory = TAG_CLIPBOARD.get(player.getUUID());
        if (memory != null && memory.getBoolean("Valid")) return memory.copy();

        CompoundNBT playerData = player.getPersistentData();
        if (playerData.contains(PLAYER_STORED_TAGS_NBT, 10)) {
            CompoundNBT stored = playerData.getCompound(PLAYER_STORED_TAGS_NBT);
            if (stored.getBoolean("Valid")) return stored.copy();
        }

        if (stack.hasTag() && stack.getTag().contains(STORED_TAGS_NBT, 10)) {
            CompoundNBT stored = stack.getTag().getCompound(STORED_TAGS_NBT);
            if (stored.getBoolean("Valid")) return stored.copy();
        }
        return null;
    }

    private static void storeClipboard(ItemStack stack, PlayerEntity player, Hand hand, CompoundNBT tags) {
        CompoundNBT copy = tags.copy();
        TAG_CLIPBOARD.put(player.getUUID(), copy.copy());
        stack.getOrCreateTag().put(STORED_TAGS_NBT, copy.copy());
        player.getPersistentData().put(PLAYER_STORED_TAGS_NBT, copy.copy());
        player.setItemInHand(hand, stack);
    }

    /** Clear only the static clipboard; item/player NBT remains available on rejoin. */
    public static void clearPlayerSession(UUID playerId) {
        if (playerId != null) TAG_CLIPBOARD.remove(playerId);
    }

    private static void clearClipboard(ItemStack stack, PlayerEntity player, Hand hand) {
        TAG_CLIPBOARD.remove(player.getUUID());
        stack.getOrCreateTag().remove(STORED_TAGS_NBT);
        player.getPersistentData().remove(PLAYER_STORED_TAGS_NBT);
        player.setItemInHand(hand, stack);
    }

    public static boolean hasStoredTags(ItemStack stack) {
        return stack.hasTag() && stack.getTag().contains(STORED_TAGS_NBT, 10)
                && stack.getTag().getCompound(STORED_TAGS_NBT).getBoolean("Valid");
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable World world, List<ITextComponent> tooltip,
                                ITooltipFlag flag) {
        if (!Screen.hasControlDown()) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.hold_control", "CTRL"));
            return;
        }
        tooltip.add(new TranslationTextComponent("tooltip.glacier.ice_pick_1"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.ice_pick_2"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.ice_pick_3"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.ice_pick_4"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.ice_pick_5"));
        if (hasStoredTags(stack)) {
            tooltip.add(new StringTextComponent("Tag clipboard ready: crouch-right-click a Cube to apply")
                    .withStyle(TextFormatting.AQUA));
        }
    }
}
