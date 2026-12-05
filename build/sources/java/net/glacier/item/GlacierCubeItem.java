package net.glacier.item;

import net.minecraft.block.DispenserBlock;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.dispenser.IBlockSource;
import net.minecraft.dispenser.IDispenseItemBehavior;
import net.minecraft.dispenser.IPosition;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.Direction;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.TranslationTextComponent;
import net.glacier.util.DyeableStarterNames;
import net.glacier.util.IcePickConfig;
import net.portalmod.common.sorted.cube.glacier.SchrodingersCube;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Lazy;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Glacier cube spawn item using PortalMod's ModSpawnEggItem behavior pattern, with Glacier's custom names/tooltips preserved. */
public class GlacierCubeItem extends SpawnEggItem {
    protected static final List<GlacierCubeItem> UNADDED = new ArrayList<>();

    private final Lazy<? extends EntityType<?>> entityTypeSupplier;
    private final String descriptionId;
    private final String displayName;

    public GlacierCubeItem(Supplier<? extends EntityType<?>> entityTypeSupplier, String descriptionId, String displayName, Properties properties) {
        super(null, 0xFFFFFF, 0xFFFFFF, properties);
        this.entityTypeSupplier = Lazy.of(entityTypeSupplier::get);
        this.descriptionId = descriptionId;
        this.displayName = displayName;
        UNADDED.add(this);
    }

    public static void register() {
        Map<EntityType<?>, SpawnEggItem> eggs = ObfuscationReflectionHelper.getPrivateValue(SpawnEggItem.class, null, "field_195987_b");
        ModDefaultDispenseItemBehavior behaviour = new ModDefaultDispenseItemBehavior();

        for (SpawnEggItem spawnEgg : UNADDED) {
            eggs.put(spawnEgg.getType(null), spawnEgg);
            DispenserBlock.registerBehavior(spawnEgg, behaviour);
        }

        UNADDED.clear();
    }

    @Override
    public EntityType<?> getType(CompoundNBT nbt) {
        return entityTypeSupplier.get();
    }

    @Override
    public String getDescriptionId() {
        return descriptionId;
    }

    @Override
    public String getDescriptionId(ItemStack stack) {
        return descriptionId;
    }

    @Override
    public ITextComponent getName(ItemStack stack) {
        ITextComponent override = DyeableStarterNames.getOverrideName(this);
        return override != null ? override : new TranslationTextComponent(descriptionId);
    }

    @Override
    public void appendHoverText(ItemStack itemStack, @Nullable World world, List<ITextComponent> list, ITooltipFlag flag) {
        if ("item.glacier.schrodingers_cube".equals(this.descriptionId)) {
            CompoundNBT entityTag = itemStack.getTagElement("EntityTag");
            if (entityTag != null) {
                String channel = IcePickConfig.sanitizeChannel(entityTag.getString(SchrodingersCube.CHANNEL_NBT));
                if (channel.isEmpty()) {
                    channel = IcePickConfig.sanitizeChannel(
                            entityTag.getString(SchrodingersCube.PENDING_DROPPER_CHANNEL_NBT));
                }
                if (!channel.isEmpty()) {
                    list.add(new StringTextComponent("Channel: ")
                            .withStyle(TextFormatting.GRAY)
                            .append(new StringTextComponent(channel)
                                    .withStyle(TextFormatting.LIGHT_PURPLE)));
                }
            }
        }
        BasicCubeTooltip.addTooltip(list, this.descriptionId);
    }

    private static class ModDefaultDispenseItemBehavior implements IDispenseItemBehavior {
        public ItemStack dispense(IBlockSource source, ItemStack stack) {
            Direction direction = source.getBlockState().getValue(DispenserBlock.FACING);
            EntityType<?> type = ((SpawnEggItem) stack.getItem()).getType(stack.getTag());
            type.spawn(source.getLevel(), stack, null, source.getPos().relative(direction),
                    SpawnReason.DISPENSER, direction != Direction.DOWN, false);
            stack.shrink(1);
            return stack;
        }

        protected ItemStack execute(IBlockSource source, ItemStack stack) {
            Direction direction = source.getBlockState().getValue(DispenserBlock.FACING);
            IPosition position = DispenserBlock.getDispensePosition(source);
            ItemStack itemstack = stack.split(1);
            spawnItem(source.getLevel(), itemstack, 6, direction, position);
            return stack;
        }

        public static void spawnItem(World world, ItemStack stack, int speed, Direction direction, IPosition position) {
            double x = position.x();
            double y = position.y();
            double z = position.z();
            if (direction.getAxis() == Direction.Axis.Y) {
                y = y - 0.125D;
            } else {
                y = y - 0.15625D;
            }

            ItemEntity entity = new ItemEntity(world, x, y, z, stack);
            double motion = world.random.nextDouble() * 0.1D + 0.2D;
            entity.setDeltaMovement(world.random.nextGaussian() * 0.0075D * speed + direction.getStepX() * motion,
                    world.random.nextGaussian() * 0.0075D * speed + 0.2D,
                    world.random.nextGaussian() * 0.0075D * speed + direction.getStepZ() * motion);
            world.addFreshEntity(entity);
        }

        protected void playSound(IBlockSource source) {
            source.getLevel().levelEvent(1000, source.getPos(), 0);
        }

        protected void playAnimation(IBlockSource source, Direction direction) {
            source.getLevel().levelEvent(2000, source.getPos(), direction.get3DDataValue());
        }
    }
}
