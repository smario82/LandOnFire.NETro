package com.landonfire.netro;

import com.landonfire.netro.block.SuperPoweredRailBlock;
import com.landonfire.netro.datagen.ModModelProvider;
import com.landonfire.netro.entity.StoragePassengerMinecart;
import com.landonfire.netro.item.StorageMinecartItem_OLD;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import com.landonfire.netro.block.entity.StationBlockEntity;
import com.landonfire.netro.block.entity.WasteBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import java.util.function.Supplier;
import java.util.ArrayList;
import java.util.List;

import com.landonfire.netro.item.StorageMinecartItem;
import net.minecraft.world.level.block.DispenserBlock;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

@Mod(CustomRailsMod.MOD_ID)
@EventBusSubscriber(modid = CustomRailsMod.MOD_ID)
public class CustomRailsMod {
    public static final String MOD_ID = "netro";

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    //public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, MOD_ID);
    public static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(MOD_ID);
    private static final List<DeferredItem<BlockItem>> RAIL_ITEMS = new ArrayList<>();

    // 4 binari standard (richiedono Redstone)
    public static final DeferredBlock<Block> COPPER_RAIL = registerRailTier("copper_powered_rail", () -> ModConfig.DATA.copper_speed, false);
    public static final DeferredBlock<Block> EMERALD_RAIL = registerRailTier("emerald_powered_rail", () -> ModConfig.DATA.emerald_speed, false);
    public static final DeferredBlock<Block> DIAMOND_RAIL = registerRailTier("diamond_powered_rail", () -> ModConfig.DATA.diamond_speed, false);
    public static final DeferredBlock<Block> NETHERITE_RAIL = registerRailTier("netherite_powered_rail", () -> ModConfig.DATA.netherite_speed, false);

    // 4 binari auto-alimentati (sempre accesi)
    public static final DeferredBlock<Block> SELF_COPPER_RAIL = registerRailTier("self_copper_powered_rail", () -> ModConfig.DATA.copper_speed, true);
    public static final DeferredBlock<Block> SELF_EMERALD_RAIL = registerRailTier("self_emerald_powered_rail", () -> ModConfig.DATA.emerald_speed, true);
    public static final DeferredBlock<Block> SELF_DIAMOND_RAIL = registerRailTier("self_diamond_powered_rail", () -> ModConfig.DATA.diamond_speed, true);
    public static final DeferredBlock<Block> SELF_NETHERITE_RAIL = registerRailTier("self_netherite_powered_rail", () -> ModConfig.DATA.netherite_speed, true);

    // Entità e oggetto del Carrello di Ender con bagagliaio a 5 slot
    public static final DeferredHolder<EntityType<?>, EntityType<StoragePassengerMinecart>> STORAGE_MINECART =
            ENTITIES.registerEntityType(
                    "storage_passenger_minecart",
                    StoragePassengerMinecart::new,
                    MobCategory.MISC,
                    builder -> builder.sized(0.98F, 0.7F).clientTrackingRange(8)
            );

    public static final DeferredItem<Item> STORAGE_MINECART_ITEM = ITEMS.registerItem(
            "storage_passenger_minecart",
            props -> new StorageMinecartItem_OLD(props.stacksTo(1))
    );

    private static DeferredBlock<Block> registerRailTier(String name, java.util.function.Supplier<Double> speedSupplier, boolean alwaysPowered) {
        DeferredBlock<Block> block = BLOCKS.registerBlock(
                name,
                props -> new SuperPoweredRailBlock(props, speedSupplier, alwaysPowered),
                () -> BlockBehaviour.Properties.ofFullCopy(Blocks.POWERED_RAIL)
        );
        DeferredItem<BlockItem> item = ITEMS.registerSimpleBlockItem(name, block);
        RAIL_ITEMS.add(item);
        return block;
    }

    public static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS =
            DeferredRegister.create(net.minecraft.core.registries.Registries.MENU, MOD_ID);

    public static final DeferredBlock<Block> STATION_BLOCK = BLOCKS.registerBlock(
            "station",
            com.landonfire.netro.block.StationBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.CRAFTING_TABLE)
    );

    public static final DeferredItem<BlockItem> STATION_ITEM = ITEMS.registerSimpleBlockItem("station", STATION_BLOCK);

    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.inventory.MenuType<?>, net.minecraft.world.inventory.MenuType<com.landonfire.netro.menu.StationMenu>> STATION_MENU =
            MENUS.register("station_menu", () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(com.landonfire.netro.menu.StationMenu::new));

    public static final DeferredRegister BLOCK_ENTITIES =
            DeferredRegister.create(net.minecraft.core.registries.Registries.BLOCK_ENTITY_TYPE, MOD_ID);

    public static final DeferredBlock<Block> WASTE_BLOCK = BLOCKS.registerBlock(
            "waste",
            com.landonfire.netro.block.WasteBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK)
                    .lightLevel(state -> state.getValue(com.landonfire.netro.block.WasteBlock.LIT) ? 15 : 0)
    );

    public static final DeferredItem<BlockItem> WASTE_ITEM = ITEMS.registerSimpleBlockItem("waste", WASTE_BLOCK);

    public static final Supplier<BlockEntityType<WasteBlockEntity>> WASTE_BLOCK_ENTITY =
            BLOCK_ENTITIES.register(
                    "waste_be",
                    () -> new BlockEntityType<>(WasteBlockEntity::new, WASTE_BLOCK.get())
            );

    // Block entity della Station: tiene solo l'UUID, i dati veri stanno in StationRegistry (netro_stations.json)
    public static final Supplier<BlockEntityType<StationBlockEntity>> STATION_BLOCK_ENTITY =
            BLOCK_ENTITIES.register(
                    "station_be",
                    () -> new BlockEntityType<>(StationBlockEntity::new, STATION_BLOCK.get())
            );


    public CustomRailsMod(IEventBus modEventBus) {
        ModConfig.load();

        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        ENTITIES.register(modEventBus);
        MENUS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);

        modEventBus.addListener(this::addCreative);
        modEventBus.addListener(this::gatherClientData);
        modEventBus.addListener(this::registerRenderers);
        modEventBus.addListener(this::registerScreens);

        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(com.landonfire.netro.network.StationNetwork::registerPayloads);
    }


    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.REDSTONE_BLOCKS) {
            RAIL_ITEMS.forEach(event::accept);
            event.accept(STORAGE_MINECART_ITEM);
            event.accept(STATION_ITEM);
            event.accept(WASTE_ITEM);
        }
    }

    private void gatherClientData(GatherDataEvent.Client event) {
        event.createProvider(ModModelProvider::new);
    }

    private void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(
                STORAGE_MINECART.get(),
                com.landonfire.netro.client.CustomMinecartRenderer::new
        );

    }

    private void registerScreens(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent event) {
        event.register(STATION_MENU.get(), com.landonfire.netro.client.StationScreen::new);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            DispenserBlock.registerBehavior(
                    STORAGE_MINECART_ITEM.get(),
                    StorageMinecartItem.DISPENSE_BEHAVIOR
            );
        });
    }

    @SubscribeEvent
    public static void onMinecartTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof AbstractMinecart cart)) {
            return;
        }
        if (cart.level().isClientSide()) {
            return;
        }

        BlockPos pos = cart.blockPosition();
        BlockState state = cart.level().getBlockState(pos);

        if (!(state.getBlock() instanceof SuperPoweredRailBlock)) {
            pos = pos.below();
            state = cart.level().getBlockState(pos);
        }

        if (state.getBlock() instanceof SuperPoweredRailBlock superRail && state.getValue(SuperPoweredRailBlock.POWERED)) {
            Vec3 motion = cart.getDeltaMovement();
            double horizontalSpeed = motion.horizontalDistance();

            if (horizontalSpeed > 0.005) {
                RailShape shape = state.getValue(SuperPoweredRailBlock.SHAPE);
                float targetSpeed = shape.isSlope() ? 0.4f : superRail.getCustomMaxSpeed();

                Vec3 direction = new Vec3(motion.x, 0, motion.z).normalize();
                cart.setDeltaMovement(direction.x * 0.4, motion.y, direction.z * 0.4);

                if (targetSpeed > 0.4f) {
                    double extraDistance = targetSpeed - 0.4;
                    cart.move(MoverType.SELF, direction.scale(extraDistance));
                }
            }
        }
    }

    @SubscribeEvent
    public static void onMinecartInteract(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof StoragePassengerMinecart cart)) {
            return;
        }

        net.minecraft.world.entity.player.Player player = event.getEntity();

        if (player.isSecondaryUseActive()) {
            // Shift + Click Destro: apre il bagagliaio a 5 slot
            if (!player.level().isClientSide()) {
                player.openMenu(cart);
            }
            event.setCanceled(true);
            event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
        } else {
            // Click Destro normale: fa salire il giocatore a bordo
            if (!player.level().isClientSide()) {
                player.startRiding(cart);
            }
            event.setCanceled(true);
            event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
        }
    }
    @SubscribeEvent
    public static void onRegisterCommands(net.neoforged.neoforge.event.RegisterCommandsEvent event) {
        ModCommands.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onPlayerRideSpeedometer(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player)) {
            return;
        }

        if (!(player.getVehicle() instanceof AbstractMinecart cart)) {
            return;
        }

        // Se il giocatore ha disattivato il tachimetro con /customrails speedometer, esce subito
        if (player.getPersistentData().getBooleanOr(ModCommands.SPEEDOMETER_TAG, false)) {
            return;
        }

        if (player.tickCount % 5 != 0) {
            return;
        }

        double dx = cart.getX() - cart.xo;
        double dz = cart.getZ() - cart.zo;
        double blocksPerTick = Math.sqrt(dx * dx + dz * dz);

        double blocksPerSecond = blocksPerTick * 20.0;
        double blocksPerMinute = blocksPerTick * 1200.0;

        player.sendSystemMessage(
                net.minecraft.network.chat.Component.translatable(
                        "hud.netro.speedometer",
                        String.format("%.1f", blocksPerSecond),
                        String.format("%.0f", blocksPerMinute)
                ),
                true
        );
    }


}
