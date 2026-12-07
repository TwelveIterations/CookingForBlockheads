package net.blay09.mods.cookingforblockheads.block.entity;

import net.blay09.mods.balm.platform.fluid.FluidVolume;
import net.blay09.mods.balm.platform.fluid.BalmFluidTankProvider;
import net.blay09.mods.balm.platform.fluid.DefaultFluidTank;
import net.blay09.mods.balm.platform.fluid.FluidTank;
import net.blay09.mods.balm.world.level.block.entity.BalmBlockEntityUtils;
import net.blay09.mods.cookingforblockheads.api.CacheHint;
import net.blay09.mods.cookingforblockheads.api.IngredientToken;
import net.blay09.mods.cookingforblockheads.api.KitchenItemProvider;
import net.blay09.mods.cookingforblockheads.capability.KitchenItemProviderHolder;
import net.blay09.mods.cookingforblockheads.compat.Compat;
import net.blay09.mods.cookingforblockheads.tag.ModItemTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.Collection;

public class MilkJarBlockEntity extends BlockEntity implements BalmFluidTankProvider, KitchenItemProviderHolder {

    protected static final FluidVolume MILK_CAPACITY = FluidVolume.buckets(32);
    protected final DefaultFluidTank milkTank = new DefaultFluidTank(MILK_CAPACITY) {
        @Override
        public boolean canFill(int slot, Fluid fluid) {
            return fluid == Compat.getMilkFluid() && super.canFill(slot, fluid);
        }

        @Override
        public void setChanged() {
            MilkJarBlockEntity.this.setChanged();
            sync();
        }
    };
    private final MilkJarItemProvider itemProvider = new MilkJarItemProvider(this);

    public MilkJarBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.milkJar.value(), pos, state);
    }
    protected MilkJarBlockEntity(BlockEntityType<? extends MilkJarBlockEntity> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void saveAdditional(ValueOutput output) {
        milkTank.serialize(output.child("FluidTank"));
    }

    @Override
    public void loadAdditional(ValueInput input) {
        input.child("FluidTank").ifPresent(milkTank::deserialize);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return BalmBlockEntityUtils.createUpdateTag(registries, this::saveAdditional);
    }

    @Override
    public FluidTank getFluidTank() {
        return milkTank;
    }

    @Override
    public KitchenItemProvider getKitchenItemProvider() {
        return itemProvider;
    }

    private record MilkJarIngredientToken(MilkJarBlockEntity milkJar, ItemStack itemStack, int count) implements IngredientToken {
        @Override
        public ItemStack peek() {
            final var drained = milkJar.getFluidTank().drain(0, Compat.getMilkFluid(), FluidVolume.BUCKET, true);
            return drained.isAtLeast(FluidVolume.BUCKET) ? itemStack : ItemStack.EMPTY;
        }

        @Override
        public ItemStack consume() {
            final var drained = milkJar.getFluidTank().drain(0, Compat.getMilkFluid(), FluidVolume.BUCKET, false);
            return drained.isAtLeast(FluidVolume.BUCKET) ? itemStack : ItemStack.EMPTY;
        }

        @Override
        public ItemStack restore(ItemStack itemStack) {
            if (itemStack.is(ModItemTags.MILK)) {
                milkJar.getFluidTank().fill(0, Compat.getMilkFluid(), FluidVolume.BUCKET, false);
            }
            return ItemStack.EMPTY;
        }

        @Override
        public int reservedCount() {
            return count;
        }
    }

    private record MilkJarItemProvider(MilkJarBlockEntity milkJar) implements KitchenItemProvider {
        @Override
        public @Nullable IngredientToken findIngredient(Ingredient ingredient, Collection<IngredientToken> ingredientTokens, CacheHint cacheHint, boolean greedy) {
            for (final var milkItem : BuiltInRegistries.ITEM.getTagOrEmpty(ModItemTags.MILK))
                if (ingredient.acceptsItem(milkItem)) {
                    final var milkUnitsUsed = ingredientTokens.size();
                    final var milkUnitsAvailable = milkJar.getFluidTank().getAmountAsVolume(0).wholeUnitsOf(FluidVolume.BUCKET) - milkUnitsUsed;
                    if (milkUnitsAvailable >= 1) {
                        return new MilkJarIngredientToken(milkJar, new ItemStack(milkItem), Math.toIntExact(greedy ? milkUnitsAvailable : 1));
                    } else {
                        return null;
                    }
                }

            return null;
        }

        @Override
        public @Nullable IngredientToken findIngredient(ItemStack itemStack, Collection<IngredientToken> ingredientTokens, CacheHint cacheHint, boolean greedy) {
            if (!itemStack.is(ModItemTags.MILK)) {
                return null;
            }

            final var milkUnitsUsed = ingredientTokens.size();
            final var milkUnitsAvailable = milkJar.getFluidTank().getAmountAsVolume(0).wholeUnitsOf(FluidVolume.BUCKET) - milkUnitsUsed;
            if (milkUnitsAvailable >= 1) {
                return new MilkJarIngredientToken(milkJar, itemStack, Math.toIntExact(greedy ? milkUnitsAvailable : 0));
            } else {
                return null;
            }
        }

        @Override
        public CacheHint getCacheHint(IngredientToken ingredientToken) {
            return CacheHint.NONE;
        }
    }

    @Override
    @Nullable
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return BalmBlockEntityUtils.createUpdatePacket(this);
    }

    public void sync() {
        BalmBlockEntityUtils.sync(this);
    }
}
