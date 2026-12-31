package com.toolkit.industry.compat;

import java.util.ArrayList;
import java.util.List;

import com.toolkit.industry.ModBlocks;
import com.toolkit.industry.ModFluids;
import com.toolkit.industry.ModItems;
import com.toolkit.industry.block.ApplianceBlockEntity;
import com.toolkit.industry.block.ApplianceKind;
import com.toolkit.industry.block.ChemicalPlantBlockEntity;
import com.toolkit.industry.block.PrecisionFabBlockEntity;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;

/** JEI 27 兼容：化工厂配方 + 小家电加工配方（流体用对应桶表示 1000 mB）。 */
@JeiPlugin
public final class JeiCompat implements IModPlugin {
    public static final RecipeType<ChemDisplay> CHEM = RecipeType.create("industry", "chemical_plant", ChemDisplay.class);
    public static final RecipeType<AppDisplay> APPLIANCE = RecipeType.create("industry", "appliance", AppDisplay.class);
    public static final RecipeType<FabDisplay> FAB = RecipeType.create("industry", "precision_fab", FabDisplay.class);
    private static final Identifier GUI_TEX = Identifier.fromNamespaceAndPath("industry", "textures/gui/container/chemical_plant.png");

    public record ChemDisplay(List<ItemStack> inputs, List<ItemStack> outputs, int time, int energy) {
    }

    public record AppDisplay(ItemStack input, ItemStack output, int time, int energy) {
    }

    public record FabDisplay(List<ItemStack> inputs, ItemStack output, int time, int energy) {
    }

    @Override
    public Identifier getPluginUid() {
        return Identifier.fromNamespaceAndPath("industry", "jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new ChemCategory(gui), new ApplianceCategory(gui), new FabCategory(gui));
    }

    private static ItemStack bucketOf(Fluid fluid) {
        if (fluid == ModFluids.CRUDE_OIL.get()) return new ItemStack(ModFluids.CRUDE_OIL_BUCKET.get());
        if (fluid == ModFluids.REFINED_OIL.get()) return new ItemStack(ModFluids.REFINED_OIL_BUCKET.get());
        return new ItemStack(Items.BUCKET);
    }

    private static List<ItemStack> candidates(ApplianceKind kind) {
        List<ItemStack> list = new ArrayList<>();
        if (kind == ApplianceKind.BREAD_MAKER) {
            list.add(new ItemStack(ModItems.FLOUR.get()));
        } else if (kind == ApplianceKind.ELECTRIC_OVEN) {
            Item[] items = {Items.BEEF, Items.PORKCHOP, Items.CHICKEN, Items.MUTTON, Items.RABBIT, Items.COD, Items.SALMON, Items.POTATO, Items.KELP};
            for (Item i : items) list.add(new ItemStack(i));
            list.add(new ItemStack(ModItems.BREAD_DOUGH.get()));
        } else {
            Item[] items = {Items.WHEAT, Items.RAW_IRON, Items.RAW_COPPER, Items.RAW_GOLD, ModItems.RAW_TUNGSTEN.get(), Items.COAL, Items.CHARCOAL, Items.STONE, Items.COBBLESTONE, Items.DEEPSLATE, Items.COBBLED_DEEPSLATE};
            for (Item i : items) list.add(new ItemStack(i));
        }
        return list;
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        List<ChemDisplay> chem = new ArrayList<>();
        for (ChemicalPlantBlockEntity.ChemRecipe r : ChemicalPlantBlockEntity.recipes()) {
            List<ItemStack> ins = new ArrayList<>();
            for (ItemStack s : r.itemInputs()) ins.add(s.copy());
            if (!r.fluidInput().isEmpty()) ins.add(bucketOf(r.fluidInput().getFluid()));
            List<ItemStack> outs = new ArrayList<>();
            if (!r.itemOutput().isEmpty()) outs.add(r.itemOutput().copy());
            if (!r.fluidOutput().isEmpty()) outs.add(bucketOf(r.fluidOutput().getFluid()));
            chem.add(new ChemDisplay(ins, outs, r.time(), r.energy()));
        }
        registration.addRecipes(CHEM, chem);

        List<AppDisplay> apps = new ArrayList<>();
        for (ApplianceKind kind : ApplianceKind.values()) {
            for (ItemStack in : candidates(kind)) {
                ItemStack out = ApplianceBlockEntity.recipeResult(kind, in);
                if (!out.isEmpty()) {
                    apps.add(new AppDisplay(in, out.copy(), kind.time, kind.power * kind.time));
                }
            }
        }
        registration.addRecipes(APPLIANCE, apps);

        List<FabDisplay> fabs = new ArrayList<>();
        for (PrecisionFabBlockEntity.FabRecipe r : PrecisionFabBlockEntity.recipes()) {
            List<ItemStack> ins = new ArrayList<>();
            ins.add(r.inputA().copy());
            ins.add(r.inputB().copy());
            fabs.add(new FabDisplay(ins, r.output().copy(), r.time(), r.energy()));
        }
        registration.addRecipes(FAB, fabs);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(CHEM, ModBlocks.CHEMICAL_PLANT.get());
        registration.addCraftingStation(APPLIANCE, ModBlocks.BREAD_MAKER.get(), ModBlocks.ELECTRIC_OVEN.get(), ModBlocks.SMALL_CRUSHER.get());
        registration.addCraftingStation(FAB, ModBlocks.PRECISION_FAB_CONTROLLER.get());
    }

    private static final class ChemCategory implements IRecipeCategory<ChemDisplay> {
        private final IDrawable icon;

        ChemCategory(IGuiHelper gui) {
            this.icon = gui.createDrawableItemStack(new ItemStack(ModBlocks.CHEMICAL_PLANT.get()));
        }

        @Override
        public RecipeType<ChemDisplay> getRecipeType() {
            return CHEM;
        }

        @Override
        public Component getTitle() {
            return Component.translatable("jei.industry.chemical_plant");
        }

        @Override
        public int getWidth() {
            return 140;
        }

        @Override
        public int getHeight() {
            return 56;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, ChemDisplay recipe, IFocusGroup focuses) {
            for (int i = 0; i < recipe.inputs().size() && i < 3; i++) {
                builder.addSlot(RecipeIngredientRole.INPUT, 6 + i * 18, 16).setStandardSlotBackground().add(recipe.inputs().get(i));
            }
            for (int i = 0; i < recipe.outputs().size() && i < 2; i++) {
                builder.addSlot(RecipeIngredientRole.OUTPUT, 94 + i * 18, 16).setOutputSlotBackground().add(recipe.outputs().get(i));
            }
        }

        @Override
        public void draw(ChemDisplay recipe, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
            g.blit(RenderPipelines.GUI_TEXTURED, GUI_TEX, 64, 16, 200.0F, 0.0F, 24, 17, 256, 256);
            g.drawString(Minecraft.getInstance().font, Component.translatable("jei.industry.info", 10, recipe.time(), recipe.energy()), 6, 40, 0xFF404040, false);
        }
    }

    private static final class FabCategory implements IRecipeCategory<FabDisplay> {
        private final IDrawable icon;

        FabCategory(IGuiHelper gui) {
            this.icon = gui.createDrawableItemStack(new ItemStack(ModBlocks.PRECISION_FAB_CONTROLLER.get()));
        }

        @Override
        public RecipeType<FabDisplay> getRecipeType() {
            return FAB;
        }

        @Override
        public Component getTitle() {
            return Component.translatable("jei.industry.precision_fab");
        }

        @Override
        public int getWidth() {
            return 124;
        }

        @Override
        public int getHeight() {
            return 56;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, FabDisplay recipe, IFocusGroup focuses) {
            for (int i = 0; i < recipe.inputs().size() && i < 2; i++) {
                builder.addSlot(RecipeIngredientRole.INPUT, 6 + i * 18, 16).setStandardSlotBackground().add(recipe.inputs().get(i));
            }
            builder.addSlot(RecipeIngredientRole.OUTPUT, 78, 16).setOutputSlotBackground().add(recipe.output());
        }

        @Override
        public void draw(FabDisplay recipe, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
            g.blit(RenderPipelines.GUI_TEXTURED, GUI_TEX, 42, 16, 200.0F, 0.0F, 24, 17, 256, 256);
            g.drawString(Minecraft.getInstance().font, Component.translatable("jei.industry.info", 10, recipe.time(), recipe.energy()), 6, 40, 0xFF404040, false);
        }
    }

    private static final class ApplianceCategory implements IRecipeCategory<AppDisplay> {
        private final IDrawable icon;

        ApplianceCategory(IGuiHelper gui) {
            this.icon = gui.createDrawableItemStack(new ItemStack(ModBlocks.SMALL_CRUSHER.get()));
        }

        @Override
        public RecipeType<AppDisplay> getRecipeType() {
            return APPLIANCE;
        }

        @Override
        public Component getTitle() {
            return Component.translatable("jei.industry.appliance");
        }

        @Override
        public int getWidth() {
            return 124;
        }

        @Override
        public int getHeight() {
            return 56;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, AppDisplay recipe, IFocusGroup focuses) {
            builder.addSlot(RecipeIngredientRole.INPUT, 6, 16).setStandardSlotBackground().add(recipe.input());
            builder.addSlot(RecipeIngredientRole.OUTPUT, 78, 16).setOutputSlotBackground().add(recipe.output());
        }

        @Override
        public void draw(AppDisplay recipe, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
            g.blit(RenderPipelines.GUI_TEXTURED, GUI_TEX, 42, 16, 200.0F, 0.0F, 24, 17, 256, 256);
            g.drawString(Minecraft.getInstance().font, Component.translatable("jei.industry.info", 5, recipe.time(), recipe.energy()), 6, 40, 0xFF404040, false);
        }
    }
}
