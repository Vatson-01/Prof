package com.example.professions.player.capability;

import com.example.professions.ModConstants;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;

public class PlayerProfessionDataProvider implements ICapabilitySerializable<CompoundTag> {
    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, "player_profession_data");

    private final PlayerProfessionDataImpl backend = new PlayerProfessionDataImpl();
    private final LazyOptional<IPlayerProfessionData> optional = LazyOptional.of(() -> this.backend);

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
        if (capability == ModCapabilities.PLAYER_PROFESSION_DATA) {
            return this.optional.cast();
        }
        return LazyOptional.empty();
    }

    @Override
    public CompoundTag serializeNBT() {
        return this.backend.serializeNBT();
    }

    @Override
    public void deserializeNBT(CompoundTag nbt) {
        this.backend.deserializeNBT(nbt);
    }

    public void invalidate() {
        this.optional.invalidate();
    }
}