package com.landonfire.netro.item;

import com.landonfire.netro.CustomRailsMod;
import com.landonfire.netro.entity.StoragePassengerMinecart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.gameevent.GameEvent;

public class StorageMinecartItem extends Item {

    public static final DispenseItemBehavior DISPENSE_BEHAVIOR = new DefaultDispenseItemBehavior() {
        private final DefaultDispenseItemBehavior defaultDispense = new DefaultDispenseItemBehavior();

        @Override
        protected ItemStack execute(BlockSource source, ItemStack stack) {
            Direction direction = source.state().getValue(DispenserBlock.FACING);
            ServerLevel level = source.level();
            BlockPos frontPos = source.pos().relative(direction);
            BlockState frontState = level.getBlockState(frontPos);

            double yOffset;
            if (frontState.is(BlockTags.RAILS)) {
                RailShape shape = getRailShape(frontState, level, frontPos);
                yOffset = shape.isSlope() ? 0.5 : 0.0625;
            } else {
                BlockPos belowPos = frontPos.below();
                BlockState belowState = level.getBlockState(belowPos);
                if (!frontState.isAir() || !belowState.is(BlockTags.RAILS)) {
                    return this.defaultDispense.dispense(source, stack);
                }
                RailShape shape = getRailShape(belowState, level, belowPos);
                yOffset = (direction != Direction.DOWN && shape.isSlope()) ? -0.4 : -0.9375;
            }

            StoragePassengerMinecart cart = CustomRailsMod.STORAGE_MINECART.get()
                    .create(level, EntitySpawnReason.DISPENSER);
            if (cart != null) {
                cart.setPos(frontPos.getX() + 0.5, frontPos.getY() + yOffset, frontPos.getZ() + 0.5);
                level.addFreshEntity(cart);
                stack.shrink(1);
            }
            return stack;
        }
    };

    public StorageMinecartItem(Properties properties) {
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
            RailShape shape = getRailShape(state, level, pos);
            double offset = shape.isSlope() ? 0.5 : 0.0625;

            StoragePassengerMinecart cart = CustomRailsMod.STORAGE_MINECART.get()
                    .create(level, EntitySpawnReason.SPAWN_ITEM_USE);
            if (cart != null) {
                cart.setPos(pos.getX() + 0.5, pos.getY() + offset, pos.getZ() + 0.5);
                level.addFreshEntity(cart);
                level.gameEvent(GameEvent.ENTITY_PLACE, pos, GameEvent.Context.of(context.getPlayer(), state));
            }
        }

        stack.shrink(1);
        return InteractionResult.SUCCESS;
    }

    private static RailShape getRailShape(BlockState state, Level level, BlockPos pos) {
        return state.getBlock() instanceof BaseRailBlock rail
                ? rail.getRailDirection(state, level, pos, null)
                : RailShape.NORTH_SOUTH;
    }
}
