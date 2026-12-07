package com.landonfire.netro.item;

import com.landonfire.netro.CustomRailsMod;
import com.landonfire.netro.entity.StoragePassengerMinecart;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.gameevent.GameEvent;

public class StorageMinecartItem_OLD extends Item {

    public StorageMinecartItem_OLD(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);

        if (!state.is(BlockTags.RAILS)) {
            return InteractionResult.FAIL;
        }

        ItemStack stack = context.getItemInHand();
        if (!level.isClientSide()) {
            RailShape shape = state.getBlock() instanceof BaseRailBlock rail
                    ? rail.getRailDirection(state, level, pos, null)
                    : RailShape.NORTH_SOUTH;
            double offset = shape.isSlope() ? 0.5 : 0.0625;

            StoragePassengerMinecart cart = CustomRailsMod.STORAGE_MINECART.get().create(level, EntitySpawnReason.SPAWN_ITEM_USE);
            if (cart != null) {
                cart.setPos(pos.getX() + 0.5, pos.getY() + offset, pos.getZ() + 0.5);
                level.addFreshEntity(cart);
                level.gameEvent(GameEvent.ENTITY_PLACE, pos, GameEvent.Context.of(context.getPlayer(), state));
            }
        }

        stack.shrink(1);
        return InteractionResult.SUCCESS;
    }
}



