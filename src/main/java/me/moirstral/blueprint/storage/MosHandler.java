package me.moirstral.blueprint.storage;

import com.ldtteam.structurize.api.RotationMirror;
import com.ldtteam.structurize.api.Utils;
import com.ldtteam.structurize.blocks.interfaces.ISpecialCreativeHandlerAnchorBlock;
import com.ldtteam.structurize.blueprints.v1.Blueprint;
import com.ldtteam.structurize.management.Manager;
import com.ldtteam.structurize.operations.PlaceStructureOperation;
import com.ldtteam.structurize.placement.StructurePlacer;
import com.ldtteam.structurize.placement.structure.IStructureHandler;
import com.ldtteam.structurize.storage.ISurvivalBlueprintHandler;
import me.moirstral.blueprint.MosBlueprint;
import me.moirstral.blueprint.init.ModDataComponents;
import me.moirstral.blueprint.placement.structure.MosStructureHandler;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.Objects;

import static me.moirstral.blueprint.MosBlueprint.BLUEPRINT_FOLDER;
import static me.moirstral.blueprint.MosBlueprint.MODID;

public class MosHandler implements ISurvivalBlueprintHandler {
    @Override
    public String getId() {
        return MosBlueprint.MODID;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("mos_blueprint.handler.mos");
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public boolean canHandle(Blueprint blueprint, ClientLevel clientLevel, Player player, BlockPos blockPos, RotationMirror rotationMirror) {
        String[] path = BLUEPRINT_FOLDER.relativize(blueprint.getFilePath()).toString().replaceAll("\\\\", "/").split("/", 2);
        String blueprintPath = blueprint.getFileName();
        ItemStack userBlueprintItem = getBlueprintItem(player, blueprint.getPackName(), path.length > 1 ? (path[1] + "/" + blueprintPath) : blueprintPath);
        return userBlueprintItem != null && !userBlueprintItem.isEmpty();
    }

    @Override
    public void handle(Blueprint blueprint, String structurePackId, String blueprintPath, boolean clientPack, Level level, Player player, BlockPos blockPos, RotationMirror rotationMirror) {
        boolean isCreative = false;
        if (player instanceof ServerPlayer serverPlayer) {
            // 消耗蓝图
            ItemStack userBlueprintItem = getBlueprintItem(player, structurePackId, blueprintPath.substring(0, blueprintPath.lastIndexOf(".")).replaceAll("\\\\", "/"));
            if (userBlueprintItem == null || userBlueprintItem.isEmpty()) {
                player.sendSystemMessage(Component.translatable("mos_blueprint.handler.mos.error.no_blueprint"));
                return;
            }
            try {
                isCreative = Objects.requireNonNull(userBlueprintItem.get(ModDataComponents.BLUEPRINT)).getBoolean("creative");
            } catch (Exception ignored) {
            }
            userBlueprintItem.consume(1, serverPlayer);
        }
        // 建造蓝图
        Utils.playSuccessSound(player);
        BlockState anchor = blueprint.getBlockState(blueprint.getPrimaryBlockOffset());
        blueprint.setRotationMirror(rotationMirror, level);
        boolean fancyPlacement = true;
        Block block = anchor.getBlock();
        IStructureHandler structure;
        if (block instanceof ISpecialCreativeHandlerAnchorBlock specialAnchor) {
            if (player instanceof ServerPlayer serverPlayer && !specialAnchor.setup(serverPlayer, level, blockPos, blueprint, rotationMirror, fancyPlacement, structurePackId, blueprintPath)) {
                return;
            }

            structure = specialAnchor.getStructureHandler(level, blockPos, blueprint, rotationMirror, fancyPlacement);
        } else {
            structure = new MosStructureHandler(player, level, blockPos, blueprint, rotationMirror, isCreative);
        }

        StructurePlacer instantPlacer = new StructurePlacer(structure);
        Manager.addToQueue(new PlaceStructureOperation(instantPlacer, player));
    }

    private ItemStack getBlueprintItem(Player player, String structurePack, String blueprint) {
        return me.moirstral.blueprint.items.Blueprint.getUserBlueprintItem(player, MODID.equals(structurePack) ? null : structurePack, blueprint);
    }
}
