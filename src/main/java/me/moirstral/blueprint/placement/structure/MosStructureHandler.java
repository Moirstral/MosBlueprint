package me.moirstral.blueprint.placement.structure;

import com.ldtteam.structurize.Structurize;
import com.ldtteam.structurize.api.RotationMirror;
import com.ldtteam.structurize.blueprints.v1.Blueprint;
import com.ldtteam.structurize.placement.structure.AbstractStructureHandler;
import com.ldtteam.structurize.util.BlockUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.PlayerInvWrapper;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Function;

public class MosStructureHandler extends AbstractStructureHandler {
    private final Player player;
    private final boolean isCreative;

    public MosStructureHandler(Player player, Level world, BlockPos pos, Blueprint blueprint, RotationMirror rotMir, boolean isCreative) {
        super(world, pos, blueprint, rotMir);
        this.player = player;
        this.isCreative = isCreative;
    }

    @Override
    public @Nullable IItemHandler getInventory() {
        return new PlayerInvWrapper(player.getInventory());
    }

    @Override
    public void triggerEntitySuccess(BlockPos blockPos, List<ItemStack> list, boolean b) {
    }

    @Override
    public boolean isCreative() {
        return isCreative || player.isCreative();
    }

    @Override
    public int getStepsPerCall() {
        return 1;
    }

    @Override
    public int getMaxBlocksCheckedPerCall() {
        return Structurize.getConfig().getServer().maxOperationsPerTick.get();
    }

    @Override
    public boolean isStackFree(@Nullable ItemStack itemStack) {
        return true;
    }

    @Override
    public boolean allowReplace() {
        return true;
    }

    @Override
    public ItemStack getHeldItem() {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean replaceWithSolidBlock(BlockState blockState) {
        return !BlockUtils.isGoodFloorBlock(blockState);
    }

    @Override
    public boolean fancyPlacement() {
        return true;
    }

    @Override
    public boolean shouldBlocksBeConsideredEqual(BlockState state1, BlockState state2) {
        final Block block1 = state1.getBlock();
        final Block block2 = state2.getBlock();

        if (block1 == Blocks.FLOWER_POT || block2 == Blocks.FLOWER_POT) {
            return block1 == block2;
        }

        return (block1 == Blocks.GRASS_BLOCK && block2 == Blocks.DIRT)
                || (block2 == Blocks.GRASS_BLOCK && block1 == Blocks.DIRT);
    }

    @Override
    public boolean hasRequiredItems(List<ItemStack> list) {
        return true;
    }

    @Override
    public void prePlacementLogic(BlockPos blockPos, BlockState blockState, List<ItemStack> list) {
    }

    @Override
    public BlockState getSolidBlockForPos(BlockPos worldPos, Function<BlockPos, @Nullable BlockState> virtualBlocks) {
        return BlockUtils.getSubstitutionBlockAtWorld(this.getWorld(), worldPos, virtualBlocks);
    }
}
