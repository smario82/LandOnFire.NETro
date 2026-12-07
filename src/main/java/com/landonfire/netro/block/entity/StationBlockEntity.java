package com.landonfire.netro.block.entity;

import com.landonfire.netro.CustomRailsMod;
import com.landonfire.netro.block.StationBlock;
import com.landonfire.netro.station.StationRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.UUID;

/**
 * Tiene solo l'UUID della stazione: tutti i dati veri (nome, indirizzo, soprannomi...)
 * stanno nella banca dati centrale (StationRegistry).
 */
public class StationBlockEntity extends BlockEntity {

    private UUID stationId;

    public StationBlockEntity(BlockPos pos, BlockState state) {
        super(CustomRailsMod.STATION_BLOCK_ENTITY.get(), pos, state);
    }

    /** Crea l'UUID al primo accesso (anche per le Station piazzate prima di questo aggiornamento). */
    public UUID getStationId() {
        if (this.stationId == null) {
            this.stationId = UUID.randomUUID();
            this.setChanged();
        }
        return this.stationId;
    }

    /** Nuovo UUID: usato al piazzamento, così un blocco copiato con il NBT non duplica una stazione esistente. */
    public void regenerateId() {
        this.stationId = UUID.randomUUID();
        this.setChanged();
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (this.stationId != null) {
            output.putString("StationId", this.stationId.toString());
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        String raw = input.getStringOr("StationId", "");
        UUID parsed = null;
        if (!raw.isEmpty()) {
            try {
                parsed = UUID.fromString(raw);
            } catch (IllegalArgumentException ignored) {
                // id rovinato: ne verrà generato uno nuovo
            }
        }
        this.stationId = parsed;
    }

    /**
     * Quando il blocco viene davvero rimosso (rotto, esploso, sostituito) la stazione esce dalla banca dati.
     * Lo scaricamento di un chunk NON conta: in quel caso il blocco è ancora una Station (o il chunk non è caricato).
     */
    @Override
    public void setRemoved() {
        super.setRemoved();
        Level lvl = this.getLevel();
        if (lvl != null && !lvl.isClientSide() && this.stationId != null && lvl.hasChunkAt(this.getBlockPos())
                && !(lvl.getBlockState(this.getBlockPos()).getBlock() instanceof StationBlock)) {
            StationRegistry.remove(this.stationId);
        }
    }
}
