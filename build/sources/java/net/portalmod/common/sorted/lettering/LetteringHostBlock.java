package net.portalmod.common.sorted.lettering;

import net.glacier.init.TileEntityTypeInit;
import net.glacier.util.DyedFizzlerUtil;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.DyeColor;
import net.minecraft.item.DyeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.state.StateContainer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Direction;
import net.minecraft.util.Hand;
import net.minecraft.util.math.*;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.shapes.*;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.item.NameTagItem;

public class LetteringHostBlock extends Block {
    private static final Map<ResourceLocation, Integer> CUSTOM_ITEM_COLORS = new HashMap<>();

    static {
        addCustomColor("minecraft:diamond", 0x8ffff6);
        addCustomColor("minecraft:prismarine_shard", 0x74b39f);
        addCustomColor("minecraft:netherite_scrap", 0x302525);
        addCustomColor("minecraft:pink_tulip", 0xffc7fd);
        addCustomColor("minecraft:chorus_fruit", 0xa17fa0);
        addCustomColor("minecraft:charcoal", 0x1d1a14);
        addCustomColor("minecraft:snowball", 0xc2e4ff);
        addCustomColor("minecraft:clock", 0xeed202);
        addCustomColor("minecraft:rabbit_foot", 0xd5b07f);
        addCustomColor("minecraft:emerald", 0x1fd909);
        addCustomColor("minecraft:eye_of_ender", 0x1e4835);
        addCustomColor("minecraft:ender_eye", 0x1e4835);
        addCustomColor("minecraft:wheat", 0xe4d96f);
        addCustomColor("cavesandcliffs:copper_ingot", 0xe77b57);
        addCustomColor("cavesandcliffs:amethyst_shard", 0x8E6ACD);
        addCustomColor("cavesandcliffs:pointed_dripstone", 0x937864);
        addCustomColor("minecraft:flint", 0x565656);
        addCustomColor("minecraft:gold_ingot", 0xFDF55F);
        addCustomColor("minecraft:iron_ingot", 0xD9D9D9);
        addCustomColor("minecraft:apple", 0xFF1C2B);
        addCustomColor("minecraft:enchanted_golden_apple", 0xFFFEB9);
        addCustomColor("minecraft:bowl", 0x704F0F);
        addCustomColor("minecraft:redstone", 0xAA0F01);
        addCustomColor("minecraft:egg", 0xDECE9A);
        addCustomColor("minecraft:slime_ball", 0x82C974);
        addCustomColor("minecraft:leather", 0xC55C32);
        addCustomColor("minecraft:grass_block", 0x51803C);
        addCustomColor("minecraft:ender_pearl", 0x0B4D42);
        addCustomColor("minecraft:sugar", 0xEAEAEA);
        addCustomColor("minecraft:melon_slice", 0xBF3123);
        addCustomColor("minecraft:cookie", 0xDA833E);
        addCustomColor("minecraft:dragon_egg", 0x7d0f89);
        addCustomColor("minecraft:end_stone", 0xF1F5B9);
        addCustomColor("minecraft:nether_wart", 0x5D151B);
        addCustomColor("minecraft:ghast_tear", 0xCFF1F1);
        addCustomColor("minecraft:fermented_spider_eye", 0xC17163);
        addCustomColor("minecraft:fire_charge", 0x6D6057);
        addCustomColor("minecraft:experience_bottle", 0x72B036);
        addCustomColor("minecraft:nether_star", 0xCBD6D7);
        addCustomColor("minecraft:poisonous_potato", 0xB1C83A);
        addCustomColor("minecraft:quartz", 0xE5DFD6);
        addCustomColor("minecraft:sunflower", 0xDE851F);
        addCustomColor("minecraft:totem_of_undying", 0xEBDB86);
        addCustomColor("minecraft:shulker_shell", 0x986A97);
        addCustomColor("minecraft:heart_of_the_sea", 0x2180A2);
        addCustomColor("minecraft:scute", 0x00FF00);
        addCustomColor("minecraft:bamboo", 0x47BF4A);
        addCustomColor("minecraft:nether_brick", 0x46262C);
        addCustomColor("minecraft:clay_ball", 0x737E91);
        addCustomColor("minecraft:gunpowder", 0x727272);
        addCustomColor("minecraft:rotten_flesh", 0x685D18);
        addCustomColor("minecraft:wither_rose", 0x2A1F19);
        addCustomColor("minecraft:potato", 0xD9AA51);
        addCustomColor("minecraft:carrot", 0xFF8E09);
        addCustomColor("minecraft:paper", 0xFDFDF1);
        addCustomColor("minecraft:brick", 0xB85A41);
        addCustomColor("minecraft:magma_cream", 0xD58523);
        addCustomColor("minecraft:pufferfish", 0xFBA70B);
        addCustomColor("minecraft:tropical_fish", 0xF4701F);
        addCustomColor("cavesandcliffs:glow_berries", 0xF19545);
        addCustomColor("cavesandcliffs:raw_gold", 0xFAEA2E);
        addCustomColor("cavesandcliffs:raw_iron", 0xFEDEC8);
        addCustomColor("cavesandcliffs:raw_copper", 0xE97952);
        addCustomColor("minecraft:turtle_scute", 0x00FF00);
        addCustomColor("minecraft:honey_bottle", 0xFCE9A6);
        addCustomColor("minecraft:netherite_ingot", 0x4E484D);
        addCustomColor("minecraft:prismarine_crystals", 0xDFE9DC);
        addCustomColor("minecraft:nautilus_shell", 0xAE4635);
        addCustomColor("minecraft:phantom_membrane", 0xDCDABF);
        addCustomColor("minecraft:book", 0x45240B);
        addCustomColor("minecraft:popped_chorus_fruit", 0x774D77);
        addCustomColor("minecraft:obsidian", 0x100C1B);
        addCustomColor("minecraft:crying_obsidian", 0x8308E5);
        addCustomColor("minecraft:sponge", 0xCACB49);
        addCustomColor("minecraft:pumpkin", 0xBA7118);
        addCustomColor("minecraft:netherrack", 0x703131);
        addCustomColor("minecraft:glowstone", 0xF7D870);
        addCustomColor("minecraft:oak_log", 0x5D482B);
        addCustomColor("minecraft:birch_log", 0x939190);
        addCustomColor("minecraft:spruce_log", 0x2F1F0F);
        addCustomColor("minecraft:jungle_log", 0x59461C);
        addCustomColor("minecraft:acacia_log", 0x45413B);
        addCustomColor("minecraft:dark_oak_log", 0x322717);
        addCustomColor("minecraft:crimson_stem", 0x781B28);
        addCustomColor("minecraft:warped_stem", 0x381B61);
        addCustomColor("minecraft:crimson_hyphae", 0x781B28);
        addCustomColor("minecraft:stripped_crimson_stem", 0x781B28);
        addCustomColor("minecraft:stripped_crimson_hyphae", 0x781B28);
        addCustomColor("minecraft:warped_hyphae", 0x381B61);
        addCustomColor("minecraft:stripped_warped_stem", 0x381B61);
        addCustomColor("minecraft:stripped_warped_hyphae", 0x381B61);
        addCustomColor("minecraft:oak_planks", 0xBE9A60);
        addCustomColor("minecraft:birch_planks", 0xD4C88C);
        addCustomColor("minecraft:spruce_planks", 0x856338);
        addCustomColor("minecraft:jungle_planks", 0xBB8B69);
        addCustomColor("minecraft:acacia_planks", 0xB6663A);
        addCustomColor("minecraft:dark_oak_planks", 0x513719);
        addCustomColor("minecraft:crimson_planks", 0x833D58);
        addCustomColor("minecraft:warped_planks", 0x398B89);
        addCustomColor("minecraft:blaze_rod", 0xae3c00);
        addCustomColor("minecraft:blaze_powder", 0xFFB13D);
        addCustomColor("minecraft:lapis_lazuli", 0x022461);
        addCustomColor("vanillabackport:amethyst_shard", 0x8E6ACD);
        addCustomColor("vanilla_backport:amethyst_shard", 0x8E6ACD);
        addCustomColor("backport:amethyst_shard", 0x8E6ACD);
        addCustomColor("vanillabackport:pointed_dripstone", 0x937864);
        addCustomColor("vanilla_backport:pointed_dripstone", 0x937864);
        addCustomColor("backport:pointed_dripstone", 0x937864);
        addCustomColor("portalmod:antline", 0x2BE1FC);
        addCustomColor("portalmod:antlines", 0x2BE1FC);
        addCustomColor("portalmod:wall_antline", 0x2BE1FC);
        addCustomColor("portalmod:wall_antlines", 0x2BE1FC);
        addCustomColor("portalmod:antline_block", 0x2BE1FC);
        addCustomColor("portalmod:antline_item", 0x2BE1FC);
        addCustomColor("portal:antline", 0x2BE1FC);
        addCustomColor("portal:antlines", 0x2BE1FC);
        addCustomColor("portal:wall_antline", 0x2BE1FC);
        addCustomColor("portal:wall_antlines", 0x2BE1FC);
        addCustomColor("portalmod:bullets", 0xD78B13);
        addCustomColor("portalmod:bullet", 0xD78B13);
        addCustomColor("portal:bullets", 0xD78B13);
        addCustomColor("portal:bullet", 0xD78B13);
    }

    private static void addCustomColor(String itemId, int color) {
        CUSTOM_ITEM_COLORS.put(new ResourceLocation(itemId), color & 0xFFFFFF);
    }

    private static boolean tryApplyJebRainbowNameTag(ItemStack stack, LetterPart target, LetteringHostTileEntity host, PlayerEntity player, World world) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof NameTagItem)) {
            return false;
        }

        if (!stack.hasCustomHoverName()) {
            return false;
        }

        if (!"jeb_".equals(stack.getHoverName().getString())) {
            return false;
        }

        if (!world.isClientSide) {
            target.setRainbow(!target.isRainbow());
            if (target.isRainbow()) {
                target.customColor = -1;
            }

            if (!player.isCreative()) {
                stack.shrink(1);
            }

            host.markChangedAndUpdate();
        }

        return true;
    }

    public static boolean isGlowToggleItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (stack.getItem() == Items.GLOWSTONE_DUST) return true;

        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null) return false;

        return id.equals(new ResourceLocation("cavesandcliffs:glow_ink_sac"))
                || id.equals(new ResourceLocation("vanillabackport:glow_ink_sac"))
                || id.equals(new ResourceLocation("vanilla_backport:glow_ink_sac"))
                || id.equals(new ResourceLocation("backport:glow_ink_sac"));
    }

    public static int getCustomItemColor(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return -1;

        Item item = stack.getItem();

        // Direct fallback for 1.16 mappings/registry-name confusion.
        if (item == Items.ENDER_EYE) {
            return 0x1e4835;
        }

        ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
        if (id == null) return -1;
        Integer color = CUSTOM_ITEM_COLORS.get(id);
        return color == null ? -1 : color;
    }

    private static final double THICKNESS = 0.125D;

    public LetteringHostBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
    }

    @Override
    public boolean hasTileEntity(BlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(BlockState state, IBlockReader world) {
        return TileEntityTypeInit.LETTERING_HOST.get().create();
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader level, BlockPos pos, ISelectionContext context) {
        TileEntity te = level.getBlockEntity(pos);
        if (!(te instanceof LetteringHostTileEntity)) {
            return VoxelShapes.empty();
        }

        return ((LetteringHostTileEntity) te).getCachedShape();
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, IBlockReader level, BlockPos pos, ISelectionContext context) {
        return VoxelShapes.empty();
    }

    @Override
    public boolean skipRendering(BlockState state, BlockState adjacentBlockState, Direction side) {
        return true;
    }

    @Override
    public VoxelShape getOcclusionShape(BlockState state, IBlockReader level, BlockPos pos) {
        return VoxelShapes.empty();
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, IBlockReader reader, BlockPos pos) {
        return true;
    }

    @Override
    public boolean useShapeForLightOcclusion(BlockState state) {
        return false;
    }

    @Override
    public ActionResultType use(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockRayTraceResult hit) {
        TileEntity te = world.getBlockEntity(pos);
        if (!(te instanceof LetteringHostTileEntity)) return ActionResultType.PASS;

        LetteringHostTileEntity host = (LetteringHostTileEntity) te;
        LetterPart target = findTargetedPart(host, hit, pos);
        if (target == null) return ActionResultType.PASS;

        ItemStack stack = player.getItemInHand(hand);

        if (stack.getItem() instanceof DyeItem) {
            DyeColor color = DyedFizzlerUtil.getDyeColor(stack);
            if (!world.isClientSide) {
                target.color = color;
                target.customColor = -1;
                if (!player.isCreative()) stack.shrink(1);
                host.markChangedAndUpdate();
            }
            return ActionResultType.sidedSuccess(world.isClientSide);
        }

        if (tryApplyJebRainbowNameTag(stack, target, host, player, world)) {
            return ActionResultType.sidedSuccess(world.isClientSide);
        }

        if (isGlowToggleItem(stack)) {
            if (!world.isClientSide) {
                boolean wasGlowing = target.glowing;
                target.glowing = !target.glowing;
                if (!wasGlowing && !player.isCreative()) stack.shrink(1);
                host.markChangedAndUpdate();
            }
            return ActionResultType.sidedSuccess(world.isClientSide);
        }

        int customColor = getCustomItemColor(stack);
        if (customColor >= 0) {
            if (!world.isClientSide) {
                target.customColor = customColor;
                if (!player.isCreative()) stack.shrink(1);
                host.markChangedAndUpdate();
            }
            return ActionResultType.sidedSuccess(world.isClientSide);
        }

        if (stack.isEmpty() && player.isShiftKeyDown()) {
            if (!world.isClientSide) {
                removeOnlyTargetedPart(world, pos, state, host, target);
            }
            return ActionResultType.sidedSuccess(world.isClientSide);
        }

        return ActionResultType.PASS;
    }

    @Override
    public void attack(BlockState state, World world, BlockPos pos, PlayerEntity player) {
        if (world.isClientSide) return;

        // Only remove one internal LetterPart when using a lettering item as an editor.
        if (!(player.getMainHandItem().getItem() instanceof LetteringBlockItem)) {
            return;
        }

        TileEntity te = world.getBlockEntity(pos);
        if (!(te instanceof LetteringHostTileEntity)) return;

        RayTraceResult raw = player.pick(5.0D, 0.0F, false);
        if (!(raw instanceof BlockRayTraceResult)) return;
        BlockRayTraceResult hit = (BlockRayTraceResult) raw;
        if (!hit.getBlockPos().equals(pos)) return;

        LetteringHostTileEntity host = (LetteringHostTileEntity) te;
        LetterPart target = findTargetedPart(host, hit, pos);
        if (target == null) return;

        removeOnlyTargetedPart(world, pos, state, host, target);
    }

    public static LetterPart findTargetedPart(LetteringHostTileEntity host, BlockRayTraceResult hit, BlockPos pos) {
        int[] uv = hitToPixels(hit.getLocation(), pos, hit.getDirection());

        LetterPart target = host.getTargetedPart(hit.getDirection(), uv[0], uv[1]);
        if (target != null) return target;

        // Depending on whether the ray hits the front, back, or thin side edge of the host shape.
        target = host.getTargetedPart(hit.getDirection().getOpposite(), uv[0], uv[1]);
        if (target != null) return target;

        // Final fallback: test the hit point against every part using that part's own face projection.
        return findTargetedPartAnyFace(host, hit.getLocation(), pos);
    }

    private static LetterPart findTargetedPartAnyFace(LetteringHostTileEntity host, Vector3d hit, BlockPos pos) {
        for (int i = host.getParts().size() - 1; i >= 0; i--) {
            LetterPart part = host.getParts().get(i);
            int[] uv = hitToPixels(hit, pos, part.face);
            if (part.containsPixel(uv[0], uv[1])) {
                return part;
            }
        }
        return null;
    }

    public static void removeOnlyTargetedPart(World world, BlockPos pos, BlockState state, LetteringHostTileEntity host, LetterPart target) {
        if (host.removePart(target) && host.isEmpty()) {
            world.removeBlock(pos, false);
        } else {
            world.sendBlockUpdated(pos, state, state, 3);
        }
    }

    public static int[] hitToPixels(Vector3d hit, BlockPos pos, Direction face) {
        double localX = hit.x - pos.getX();
        double localY = hit.y - pos.getY();
        double localZ = hit.z - pos.getZ();

        double u;
        double v;
        switch (face) {
            case EAST:
            case WEST:
                u = localZ;
                v = localY;
                break;
            case UP:
            case DOWN:
                u = localX;
                v = localZ;
                break;
            case NORTH:
            case SOUTH:
            default:
                u = localX;
                v = localY;
                break;
        }

        int x = clamp((int)Math.floor(u * 16.0D), 0, 15);
        int y = clamp((int)Math.floor(v * 16.0D), 0, 15);
        return new int[] {x, y};
    }

    public static VoxelShape shapeForPart(LetterPart part) {
        LetterPart.HitBounds bounds = part.getHitBounds();
        double minA = bounds.minX;
        double maxA = bounds.maxX;
        double minB = bounds.minY;
        double maxB = bounds.maxY;

        switch (part.face) {
            case SOUTH:
                return Block.box(minA, minB, 16.0D - THICKNESS, maxA, maxB, 16.0D);
            case EAST:
                return Block.box(16.0D - THICKNESS, minB, minA, 16.0D, maxB, maxA);
            case WEST:
                return Block.box(0.0D, minB, minA, THICKNESS, maxB, maxA);
            case UP:
                return Block.box(minA, 16.0D - THICKNESS, minB, maxA, 16.0D, maxB);
            case DOWN:
                return Block.box(minA, 0.0D, minB, maxA, THICKNESS, maxB);
            case NORTH:
            default:
                return Block.box(minA, minB, 0.0D, maxA, maxB, THICKNESS);
        }
    }

    public static net.minecraft.item.ItemStack createSingleLetterStack(LetterPart part) {
        if (part == null) return net.minecraft.item.ItemStack.EMPTY;

        net.minecraft.item.Item item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                new net.minecraft.util.ResourceLocation("glacier", "lettering_" + part.letterId)
        );
        if (!(item instanceof LetteringBlockItem)) return net.minecraft.item.ItemStack.EMPTY;

        // Normal pick-block must be the real letter item only.
        return new net.minecraft.item.ItemStack(item);
    }

    public static net.minecraft.item.ItemStack createHostCopyStack(LetteringHostTileEntity host) {
        net.minecraft.item.Item item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                new net.minecraft.util.ResourceLocation("glacier", "lettering_a")
        );
        if (!(item instanceof LetteringBlockItem) || host == null) return net.minecraft.item.ItemStack.EMPTY;

        net.minecraft.item.ItemStack stack = new net.minecraft.item.ItemStack(item);
        net.minecraft.nbt.CompoundNBT tag = stack.getOrCreateTag();
        tag.putBoolean("GlacierLetterHostCopy", true);
        tag.put("GlacierLetterHostParts", host.savePartsOnly());
        return stack;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
