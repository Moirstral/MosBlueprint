package me.moirstral.blueprint.items;

import me.moirstral.blueprint.client.gui.WindowExtendedBlueprint;
import me.moirstral.blueprint.init.ModDataComponents;
import me.moirstral.blueprint.init.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;

/**
 * 蓝图物品, 创造模式直接拿取的是空蓝图, 必须设置NBT标签才能使用
 * 获取方式：
 * /give @p mos_blueprint:blueprint[mos_blueprint:blueprint={"id":"@{id}"}]
 * 其中 @{id} 为结构的id，格式为 {structure_pack}:{blueprint_id}，其中 structure_pack 可省略，则默认为 mos_blueprint
 */
public class Blueprint extends Item {

    public Blueprint() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, Item.TooltipContext tooltipContext, @NotNull List<Component> tooltip, @NotNull TooltipFlag flagIn) {
        super.appendHoverText(stack, tooltipContext, tooltip, flagIn);
        String data = getBlueprintData(stack);
        if (data != null) {
            tooltip.add(Component.translatable("item.mos_blueprint.blueprint.tooltip", data).withColor(0xFFAAAAAA));
        }
    }

    private static String getBlueprintData(ItemStack stack) {
        CompoundTag nbt = stack.get(ModDataComponents.BLUEPRINT);
        if (nbt == null) {
            return null;
        }
        return nbt.getString("id");
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getLevel().isClientSide) {
            openBlueprintWindow(context.getItemInHand(), context.getPlayer(), context.getClickedPos().relative(context.getClickedFace()), context.getLevel().registryAccess());
        }

        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level worldIn, Player playerIn, InteractionHand handIn) {
        ItemStack stack = playerIn.getItemInHand(handIn);
        if (worldIn.isClientSide) {
            openBlueprintWindow(stack, playerIn, null, worldIn.registryAccess());
        }

        return InteractionResultHolder.success(stack);
    }

    private static void openBlueprintWindow(ItemStack itemStack, Player player, BlockPos pos, HolderLookup.Provider provider) {
        if (Minecraft.getInstance().screen == null) {
            String blueprint = getBlueprintData(itemStack);
            if (blueprint == null) {
                player.displayClientMessage(Component.translatable("mos_blueprint.blueprint.none.msg"), false);
                return;
            }
            String[] data = blueprint.split(":", 2);
            if (data.length == 1) {
                (new WindowExtendedBlueprint(data[0], pos, provider)).open();
            } else {
                (new WindowExtendedBlueprint(data[0], data[1], pos, provider)).open();
            }
        }
    }

    public static ItemStack getBlueprintItem(String structurePack, String blueprint) {
        if (blueprint == null) {
            return null;
        }
        CompoundTag nbt = new CompoundTag();
        nbt.putString("id", structurePack == null ? blueprint : (structurePack + ":" + blueprint));
        ItemStack stack = ModItems.BLUEPRINT.toStack();
        stack.set(ModDataComponents.BLUEPRINT.get(), nbt);
        return stack;
    }

    public static ItemStack getUserBlueprintItem(Player player, String structurePack, String blueprint) {
        ItemStack stack = getBlueprintItem(structurePack, blueprint);
        // 优先消耗主手
        ItemStack mainHand = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (isSameBlueprint(mainHand, stack)) {
            return mainHand;
        }
        // 其次是副手
        ItemStack offHand = player.getItemInHand(InteractionHand.OFF_HAND);
        if (isSameBlueprint(offHand, stack)) {
            return offHand;
        }
        // 再然后是背包
        return findSameBlueprint(player.getInventory(), stack);
    }

    /**
     * 判断两个蓝图是否相同，仅ID想同即可认定为想同
     */
    private static boolean isSameBlueprint(ItemStack stack, ItemStack other) {
        if (stack.isEmpty() || other.isEmpty()) {
            return false;
        } else if (!stack.is(other.getItem())) {
            return false;
        } else {
            try {
                String stackId = Objects.requireNonNull(stack.get(ModDataComponents.BLUEPRINT)).getString("id");
                String otherId = Objects.requireNonNull(other.get(ModDataComponents.BLUEPRINT)).getString("id");
                return Objects.equals(stackId, otherId);
            } catch (Throwable ignored) {
                return false;
            }
        }
    }

    private static ItemStack findSameBlueprint(Inventory inventory, ItemStack stack) {
        for(int i = 0; i < inventory.items.size(); ++i) {
            ItemStack itemstack = inventory.items.get(i);
            if (isSameBlueprint(itemstack, stack)) {
                return itemstack;
            }
        }
        return null;
    }
}
