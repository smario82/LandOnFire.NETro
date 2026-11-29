package com.landonfire.netro.datagen;

import com.landonfire.netro.CustomRailsMod;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.world.level.block.Block;

public class ModModelProvider extends ModelProvider {

    public ModModelProvider(PackOutput output) {
        super(output, CustomRailsMod.MOD_ID);
    }

    @Override
    protected void registerModels(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        // 4 binari standard
        blockModels.createActiveRail(CustomRailsMod.COPPER_RAIL.get());
        blockModels.createActiveRail(CustomRailsMod.EMERALD_RAIL.get());
        blockModels.createActiveRail(CustomRailsMod.DIAMOND_RAIL.get());
        blockModels.createActiveRail(CustomRailsMod.NETHERITE_RAIL.get());

        // 4 binari auto-alimentati (usano direttamente la texture accesa)
        blockModels.createActiveRail(CustomRailsMod.SELF_COPPER_RAIL.get());
        blockModels.createActiveRail(CustomRailsMod.SELF_EMERALD_RAIL.get());
        blockModels.createActiveRail(CustomRailsMod.SELF_DIAMOND_RAIL.get());
        blockModels.createActiveRail(CustomRailsMod.SELF_NETHERITE_RAIL.get());

        itemModels.generateFlatItem(CustomRailsMod.STORAGE_MINECART_ITEM.get(), net.minecraft.client.data.models.model.ModelTemplates.FLAT_ITEM);

        createStationBlockAndItem(blockModels, itemModels);
        createWasteBlock(blockModels, itemModels);

    }

    private void createStationBlockAndItem(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        Block station = CustomRailsMod.STATION_BLOCK.get();

        // Mappa le 3 facce: front, side e top (usata anche per bottom)
        var mapping = new net.minecraft.client.data.models.model.TextureMapping()
                .put(net.minecraft.client.data.models.model.TextureSlot.FRONT, net.minecraft.client.data.models.model.TextureMapping.getBlockTexture(station, "_front"))
                .put(net.minecraft.client.data.models.model.TextureSlot.SIDE, net.minecraft.client.data.models.model.TextureMapping.getBlockTexture(station, "_side"))
                .put(net.minecraft.client.data.models.model.TextureSlot.TOP, net.minecraft.client.data.models.model.TextureMapping.getBlockTexture(station, "_top"));

        var modelId = net.minecraft.client.data.models.model.ModelTemplates.CUBE_ORIENTABLE.create(station, mapping, blockModels.modelOutput);

        // Genera il blockstate con rotazione automatica in base a FACING
        blockModels.blockStateOutput.accept(
                net.minecraft.client.data.models.blockstates.MultiVariantGenerator.dispatch(station, BlockModelGenerators.plainVariant(modelId))
                        .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING)
        );

        // Collega l'icona 2D personalizzata nell'inventario (station_item.png)
        var itemTex = net.minecraft.client.data.models.model.TextureMapping.getItemTexture(CustomRailsMod.STATION_ITEM.get(), "_item");
        var itemModelId = net.minecraft.client.data.models.model.ModelTemplates.FLAT_ITEM.create(
                net.minecraft.client.data.models.model.ModelLocationUtils.getModelLocation(CustomRailsMod.STATION_ITEM.get()),
                net.minecraft.client.data.models.model.TextureMapping.layer0(itemTex),
                blockModels.modelOutput
        );
        itemModels.itemModelOutput.accept(
                CustomRailsMod.STATION_ITEM.get(),
                net.minecraft.client.data.models.model.ItemModelUtils.plainModel(itemModelId)
        );
    }

    private void createWasteBlock(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        Block waste = CustomRailsMod.WASTE_BLOCK.get();
        var topTex = net.minecraft.client.data.models.model.TextureMapping.getBlockTexture(waste, "_top");
        var sideTex = net.minecraft.client.data.models.model.TextureMapping.getBlockTexture(waste, "_side");
        var bottomTex = net.minecraft.client.data.models.model.TextureMapping.getBlockTexture(waste, "_bottom");

        var offMapping = new net.minecraft.client.data.models.model.TextureMapping()
                .put(net.minecraft.client.data.models.model.TextureSlot.TOP, topTex)
                .put(net.minecraft.client.data.models.model.TextureSlot.SIDE, sideTex)
                .put(net.minecraft.client.data.models.model.TextureSlot.BOTTOM, bottomTex);

        var offModel = net.minecraft.client.data.models.model.ModelTemplates.CUBE_BOTTOM_TOP.create(waste, offMapping, blockModels.modelOutput);

        blockModels.blockStateOutput.accept(
                net.minecraft.client.data.models.blockstates.MultiVariantGenerator.dispatch(waste)
                        .with(
                                net.minecraft.client.data.models.blockstates.PropertyDispatch.initial(com.landonfire.netro.block.WasteBlock.LIT)
                                        .select(false, BlockModelGenerators.plainVariant(offModel))
                                        .select(true, BlockModelGenerators.plainVariant(offModel))
                        )
        );


        // Collega l'icona 2D personalizzata nell'inventario (waste_item.png)
        var itemTex = net.minecraft.client.data.models.model.TextureMapping.getItemTexture(CustomRailsMod.WASTE_ITEM.get(), "_item");
        var itemModelId = net.minecraft.client.data.models.model.ModelTemplates.FLAT_ITEM.create(
                net.minecraft.client.data.models.model.ModelLocationUtils.getModelLocation(CustomRailsMod.WASTE_ITEM.get()),
                net.minecraft.client.data.models.model.TextureMapping.layer0(itemTex),
                blockModels.modelOutput
        );
        itemModels.itemModelOutput.accept(
                CustomRailsMod.WASTE_ITEM.get(),
                net.minecraft.client.data.models.model.ItemModelUtils.plainModel(itemModelId)
        );
    }


}



