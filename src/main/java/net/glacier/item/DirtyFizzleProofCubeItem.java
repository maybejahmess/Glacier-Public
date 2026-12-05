package net.glacier.item;

import net.glacier.init.EntityInit;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.List;

public class DirtyFizzleProofCubeItem extends SpawnEggItem {
    public DirtyFizzleProofCubeItem(Properties properties) {
        super(null, 0xFFFFFF, 0xFFFFFF, properties);
    }

    @Override
    public EntityType<?> getType(CompoundNBT nbt) {
        return EntityInit.DIRTY_FIZZLE_PROOF_CUBE.get();
    }

    @Override
    public String getDescriptionId() {
        return "item.glacier.dirty_fizzle_proof_cube";
    }

    @Override
    public String getDescriptionId(ItemStack stack) {
        return "item.glacier.dirty_fizzle_proof_cube";
    }

    @Override
    public ITextComponent getName(ItemStack stack) {
        return new TranslationTextComponent("item.glacier.dirty_fizzle_proof_cube");
    }

    @Override
    public void appendHoverText(ItemStack itemStack, @Nullable World world, List<ITextComponent> list, ITooltipFlag flag) {
        FizzleProofCubeTooltip.addTooltip(list);
    }
}
