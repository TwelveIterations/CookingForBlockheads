package net.blay09.mods.cookingforblockheads.client.gui.screen;

import net.blay09.mods.cookingforblockheads.menu.ChickenSinkMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

import static net.blay09.mods.cookingforblockheads.CookingForBlockheads.id;

public class ChickenSinkScreen extends AbstractContainerScreen<ChickenSinkMenu> {

    private static final Identifier TEXTURE = id("textures/gui/container/chicken_sink.png");

    public ChickenSinkScreen(ChickenSinkMenu container, Inventory playerInventory, Component displayName) {
        super(container, playerInventory, displayName, DEFAULT_IMAGE_WIDTH, 133);
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        graphics.blit(GuiPipeline.TEXTURED, TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);
    }
}
