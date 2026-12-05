package net.glacier.item;

import net.minecraft.client.gui.screen.Screen;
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
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Lazy;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Arrays;
import java.util.Map;

public class GlacierSpawnEggItem extends SpawnEggItem {
    protected static final List<GlacierSpawnEggItem> UNADDED = new ArrayList<>();

    private final Lazy<? extends EntityType<?>> entityTypeSupplier;
    private final String[] tooltipKeys;

    public GlacierSpawnEggItem(RegistryObject<? extends EntityType<?>> entityTypeSupplier, Properties properties, @Nullable String tooltipKey) {
        this(entityTypeSupplier, properties, tooltipKey == null ? null : new String[] { tooltipKey });
    }

    public GlacierSpawnEggItem(RegistryObject<? extends EntityType<?>> entityTypeSupplier, Properties properties, @Nullable String... tooltipKeys) {
        super(null, 0xFFFFFF, 0xFFFFFF, properties);
        this.entityTypeSupplier = Lazy.of(entityTypeSupplier::get);
        this.tooltipKeys = tooltipKeys == null ? new String[0] : Arrays.copyOf(tooltipKeys, tooltipKeys.length);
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
    public void appendHoverText(ItemStack itemStack, @Nullable World world, List<ITextComponent> list, ITooltipFlag flag) {
        if (this.tooltipKeys.length == 0) {
            return;
        }

        if (!Screen.hasControlDown()) {
            list.add(new TranslationTextComponent("tooltip.glacier.hold_control", "CTRL"));
            return;
        }

        for (String tooltipKey : this.tooltipKeys) {
            list.add(new TranslationTextComponent(tooltipKey));
        }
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
