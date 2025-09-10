package me.moirstral.blueprint.client.gui;

import com.ldtteam.blockui.controls.Button;
import com.ldtteam.structurize.blueprints.v1.Blueprint;
import com.ldtteam.structurize.client.gui.AbstractBlueprintManipulationWindow;
import com.ldtteam.structurize.client.gui.WindowExtendedBuildTool;
import com.ldtteam.structurize.network.messages.BuildToolPlacementMessage;
import com.ldtteam.structurize.network.messages.SyncPreviewCacheToServer;
import com.ldtteam.structurize.storage.StructurePackMeta;
import com.ldtteam.structurize.storage.StructurePacks;
import com.ldtteam.structurize.storage.rendering.RenderingCache;
import com.ldtteam.structurize.storage.rendering.types.BlueprintPreviewData;
import me.moirstral.blueprint.MosBlueprint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;

public class WindowExtendedBlueprint extends AbstractBlueprintManipulationWindow {

    private static final String BLUEPRINT_ID = "mosblueprint";
    private final StructurePackMeta structurePack;
    private final Future<Blueprint> blueprint;

    public WindowExtendedBlueprint(@NotNull String blueprint, @Nullable BlockPos pos, HolderLookup.Provider provider) {
        this(MosBlueprint.MODID, blueprint, pos, provider);
    }

    public WindowExtendedBlueprint(@NotNull String structurePack, @NotNull String blueprint, @Nullable BlockPos pos, HolderLookup.Provider provider) {
        super("mos_blueprint:gui/windows.blueprint.xml", pos, 1, BLUEPRINT_ID);
        this.structurePack = StructurePacks.getStructurePack(structurePack);
        this.blueprint = StructurePacks.getBlueprintFuture(structurePack, blueprint + ".blueprint", provider);
    }

    private void setBlueprint() {
        if (blueprint.isDone()) {
            BlueprintPreviewData data = RenderingCache.getOrCreateBlueprintPreviewData(BLUEPRINT_ID);
            try {
                Blueprint bp = blueprint.get();
                if (bp != null) {
                    data.setBlueprint(bp);
                    this.adjustToGroundOffset();
                    boolean canBuild = WindowExtendedBuildTool.BLOCK_BLUEPRINT_REQUIREMENT.test(bp);
                    this.findPaneOfTypeByID("confirm", Button.class).setVisible(canBuild);
                } else {
                    if (this.mc.player != null) {
                        this.mc.player.sendSystemMessage(Component.translatable("mos_blueprint.gui.message.blueprint.error"));
                    }
                    cancelClicked();
                }
            } catch (ExecutionException | InterruptedException e) {
                MosBlueprint.LOGGER.error("Failed to load blueprint", e);
            }
        }
    }

    @Override
    public void onUpdate() {
        this.setBlueprint();
        super.onUpdate();
    }

    @Override
    protected void cancelClicked() {
        BlueprintPreviewData previewData = RenderingCache.removeBlueprint(BLUEPRINT_ID);
        if (previewData != null) {
            previewData.setBlueprint(null);
            previewData.setPos(BlockPos.ZERO);
            (new SyncPreviewCacheToServer(previewData)).sendToServer();
        }
        this.close();
    }

    @Override
    protected void handlePlacement(BuildToolPlacementMessage.HandlerType type, String id) {
        final BlueprintPreviewData previewData = RenderingCache.getOrCreateBlueprintPreviewData(BLUEPRINT_ID);
        if (previewData.getBlueprint() != null) {
            new BuildToolPlacementMessage(type,
                    id,
                    structurePack.getName(),
                    structurePack.getSubPath(previewData.getBlueprint().getFilePath().resolve(previewData.getBlueprint().getFileName() + ".blueprint")),
                    previewData.getPos(),
                    previewData.getRotationMirror()).sendToServer();
            cancelClicked();
        }
    }
}