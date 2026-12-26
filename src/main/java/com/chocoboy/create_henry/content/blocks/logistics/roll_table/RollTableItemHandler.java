package com.chocoboy.create_henry.content.blocks.logistics.roll_table;

import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;

public class RollTableItemHandler implements SingleSlotStorage<ItemVariant> {

    private final RollTableBlockEntity be;
    private final Direction side;

    public RollTableItemHandler(RollTableBlockEntity be, Direction side) {
        this.be = be;
        this.side = side;
    }

    @Override
    public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
        StoragePreconditions.notBlankNotNegative(resource, maxAmount);
        if (!be.getHeldItemStack().isEmpty()) return 0;

        int inserted = (int) Math.min(maxAmount, resource.getItem().getMaxStackSize());
        if (inserted == 0) return 0;

        be.heldItemSnapshots.updateSnapshots(transaction);
        TransportedItemStack heldItem = new TransportedItemStack(resource.toStack(inserted));
        heldItem.prevBeltPosition = 0;
        be.setHeldItem(heldItem, side.getOpposite());
        return inserted;
    }

    @Override
    public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
        StoragePreconditions.notBlankNotNegative(resource, maxAmount);
        ItemStack held = be.getHeldItemStack();
        if (!resource.matches(held)) return 0;

        int extracted = (int) Math.min(maxAmount, held.getCount());
        if (extracted == 0) return 0;

        be.heldItemSnapshots.updateSnapshots(transaction);
        if (extracted == held.getCount()) be.heldItem = null;
        else be.heldItem.stack = held.copyWithCount(held.getCount() - extracted);
        return extracted;
    }

    @Override
    public boolean isResourceBlank() {
        return be.getHeldItemStack().isEmpty();
    }

    @Override
    public ItemVariant getResource() {
        return ItemVariant.of(be.getHeldItemStack());
    }

    @Override
    public long getAmount() {
        return be.getHeldItemStack().getCount();
    }

    @Override
    public long getCapacity() {
        return isResourceBlank() ? 64 : be.getHeldItemStack().getMaxStackSize();
    }
}
