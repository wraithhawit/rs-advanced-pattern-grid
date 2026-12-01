package com.wraithhawit.rsapg.compat;

import com.refinedmods.refinedstorage.common.autocrafting.CraftingPatternState;
import com.refinedmods.refinedstorage.common.content.DataComponents;
import com.wraithhawit.rsapg.RSAPG;

import java.util.List;
import javax.annotation.Nullable;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * Pins a crafting pattern to one recipe the way RS Polymorph (rspolymorph) does, for patterns the
 * recipe tree encodes.
 *
 * <p>When several crafting recipes match the same grid (four obsidian: obsidian bricks or
 * Environmental Tech's obsidian plate), Refined Storage resolves a pattern to whichever recipe the
 * recipe manager lists first. rspolymorph fixes that by storing a recipe id on the pattern
 * ({@code rspolymorph:selected_recipe}) and preferring it when the pattern is resolved. It writes
 * that id when the grid's create button runs, from the choice made in the grid's recipe picker.
 *
 * <p>The tree encoder loads each recipe into the matrix itself, so no choice was ever made in the
 * picker and the pattern came out untagged. That resolved to the first match, and a tree that
 * asked for obsidian plates put an obsidian bricks pattern in the Crafter Controller (2026-11-21).
 * The tree does know which recipe it wants: EMI's recipe id, carried on the request. So it is
 * written here, after RS has encoded the pattern.
 *
 * <p>Only an id that is really among the recipes matching the pattern's grid is written. EMI can
 * hand over synthetic ids, and a tag naming a recipe that does not match would just fall back to
 * the first match anyway. Nothing is written when only one recipe matches, so ordinary patterns
 * stay exactly as RS made them. Without rspolymorph the component type does not exist and this
 * does nothing.
 */
public final class RsPolymorph {
    private static final ResourceLocation COMPONENT =
        ResourceLocation.fromNamespaceAndPath("rspolymorph", "selected_recipe");

    private RsPolymorph() {
    }

    /**
     * @return the recipe id written, or null when the pattern was left alone
     */
    @Nullable
    public static ResourceLocation pin(final ItemStack pattern, @Nullable final ResourceLocation recipeId,
                                       final Level level) {
        if (recipeId == null || pattern.isEmpty()) {
            return null;
        }
        final DataComponentType<ResourceLocation> type = componentType();
        if (type == null) {
            return null;
        }
        final CraftingPatternState state = pattern.get(DataComponents.INSTANCE.getCraftingPatternState());
        if (state == null) {
            return null;
        }
        final List<RecipeHolder<CraftingRecipe>> matches;
        try {
            matches = level.getRecipeManager().getRecipesFor(RecipeType.CRAFTING, state.input().input(), level);
        } catch (final RuntimeException e) {
            RSAPG.LOG.warn("tree: could not list the recipes matching a {} pattern", recipeId, e);
            return null;
        }
        if (matches.size() < 2) {
            return null;
        }
        for (final RecipeHolder<CraftingRecipe> match : matches) {
            if (match.id().equals(recipeId)) {
                final ResourceLocation before = pattern.get(type);
                pattern.set(type, recipeId);
                if (!recipeId.equals(before)) {
                    RSAPG.LOG.info("tree: {} matching recipes for this grid; pinned the pattern to {} (was {})",
                        matches.size(), recipeId, before == null ? "untagged" : before);
                }
                return recipeId;
            }
        }
        final ResourceLocation existing = pattern.get(type);
        RSAPG.LOG.info("tree: {} matching recipes for this grid and EMI's {} is not one of them; the pattern {}",
            matches.size(), recipeId, existing == null
                ? "resolves to the first match"
                : "keeps the grid picker's " + existing);
        return null;
    }

    @SuppressWarnings("unchecked")
    @Nullable
    private static DataComponentType<ResourceLocation> componentType() {
        final DataComponentType<?> type = BuiltInRegistries.DATA_COMPONENT_TYPE.get(COMPONENT);
        return (DataComponentType<ResourceLocation>) type;
    }
}
