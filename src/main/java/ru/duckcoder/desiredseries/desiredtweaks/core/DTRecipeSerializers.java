package ru.duckcoder.desiredseries.desiredtweaks.core;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import ru.duckcoder.desiredseries.desiredtweaks.DesiredTweaks;

import java.util.List;

public final class DTRecipeSerializers {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, DesiredTweaks.MOD_ID);

    private static final MapCodec<BucketReturningShapedRecipe> CODEC =
            ShapedRecipe.MAP_CODEC.xmap(
                    BucketReturningShapedRecipe::new,
                    recipe -> recipe.delegate
            );

    private static final StreamCodec<RegistryFriendlyByteBuf, BucketReturningShapedRecipe> STREAM_CODEC =
            ShapedRecipe.STREAM_CODEC.map(
                    BucketReturningShapedRecipe::new,
                    recipe -> recipe.delegate
            );

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<BucketReturningShapedRecipe>> BUCKET_SHAPED =
            SERIALIZERS.register("crafting_shaped_return_bucket",
                    () -> new RecipeSerializer<>(CODEC, STREAM_CODEC));

    private DTRecipeSerializers() {}

    public static void register(IEventBus modBus) {
        SERIALIZERS.register(modBus);
    }

    public static final class BucketReturningShapedRecipe implements CraftingRecipe {
        private final ShapedRecipe delegate;

        public BucketReturningShapedRecipe(ShapedRecipe delegate) {
            this.delegate = delegate;
        }

        @Override
        public boolean matches(CraftingInput input, Level level) {
            return delegate.matches(input, level);
        }

        @Override
        public ItemStack assemble(CraftingInput input) {
            return delegate.assemble(input);
        }

        @Override
        public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
            NonNullList<ItemStack> remaining = delegate.getRemainingItems(input);
            for (int i = 0; i < remaining.size(); i++) {
                ItemStack stack = input.getItem(i);
                if (stack.is(Items.POWDER_SNOW_BUCKET)) {
                    remaining.set(i, new ItemStack(Items.BUCKET));
                }
            }
            return remaining;
        }

        @Override
        public CraftingBookCategory category() {
            return delegate.category();
        }

        @Override
        public String group() {
            return delegate.group();
        }

        @Override
        public boolean showNotification() {
            return delegate.showNotification();
        }

        @Override
        public PlacementInfo placementInfo() {
            return delegate.placementInfo();
        }

        @Override
        public List<RecipeDisplay> display() {
            return delegate.display();
        }

        @Override
        public RecipeSerializer<? extends CraftingRecipe> getSerializer() {
            return BUCKET_SHAPED.get();
        }
    }
}
