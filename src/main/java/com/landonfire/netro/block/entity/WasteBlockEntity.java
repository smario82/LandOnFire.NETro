package com.landonfire.netro.block.entity;

import com.landonfire.netro.CustomRailsMod;
import com.landonfire.netro.block.WasteBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class WasteBlockEntity extends BlockEntity implements Container {

    private int burnTicksRemaining = 0;

    public WasteBlockEntity(BlockPos pos, BlockState state) {
        super(CustomRailsMod.WASTE_BLOCK_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, WasteBlockEntity entity) {
        if (entity.burnTicksRemaining > 0) {
            entity.burnTicksRemaining--;
            if (entity.burnTicksRemaining == 0 && state.getValue(WasteBlock.LIT)) {
                level.setBlock(pos, state.setValue(WasteBlock.LIT, false), 3);
            }
        }
    }

    // Quando una tramoggia inserisce un oggetto, lo distrugge istantaneamente e attiva il fuoco per 3 secondi (60 tick)
    @Override
    public void setItem(int slot, ItemStack stack) {
        if (!stack.isEmpty() && this.level != null && !this.level.isClientSide()) {
            this.burnTicksRemaining = 60; // 3 secondi = 60 tick
            BlockState state = this.getBlockState();
            if (!state.getValue(WasteBlock.LIT)) {
                this.level.setBlock(this.worldPosition, state.setValue(WasteBlock.LIT, true), 3);
            }
            this.level.playSound(null, this.worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.3F, 1.5F);
            this.setChanged();
        }
        // L'oggetto non viene salvato: viene distrutto istantaneamente
    }

    @Override
    public int getContainerSize() { return 1; }

    @Override
    public boolean isEmpty() { return true; }

    @Override
    public ItemStack getItem(int slot) { return ItemStack.EMPTY; }

    @Override
    public ItemStack removeItem(int slot, int amount) { return ItemStack.EMPTY; }

    @Override
    public ItemStack removeItemNoUpdate(int slot) { return ItemStack.EMPTY; }

    @Override
    public boolean stillValid(Player player) { return false; }

    @Override
    public void clearContent() {}
}

