package com.chocoboy.create_henry.content.blocks.logistics.smart_hopper;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

public class HopperInventory extends BlockEntityInventory<SmartHopperBlockEntity> {

    public HopperInventory(int slots, SmartHopperBlockEntity blockEntity) {
        super(slots, blockEntity, 64, true);
    }

    // Recomputed whenever the hopper changes or loads: a powered hopper is locked for other inventories
    public void updateAccess() {
        var state = blockEntity.getBlockState();
        var flag = state.hasProperty(SmartHopperBlock.POWERED) && !state.getValue(SmartHopperBlock.POWERED);
        extractionAllowed = flag;
        insertionAllowed = flag;
    }

    // The menu edits stacks in place and only reports it here, so pass it on to the block to get it saved
    @Override
    public void setChanged() {
        blockEntity.setChanged();
    }

    @Override
    public boolean isItemValid(int slot, ItemVariant resource, int count) {
        if (blockEntity.filtering.test(resource.toStack())) return super.isItemValid(slot, resource, count);
        return false;
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return Container.stillValidBlockEntity(blockEntity, player);
    }
}
