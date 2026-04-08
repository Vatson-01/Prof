package com.example.professions.network.packet;

import com.example.professions.client.ClientPacketHandlers;
import com.example.professions.network.view.ProfessionSelectionEntry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

public class S2COpenProfessionSelectionPacket {
    private final List<ProfessionSelectionEntry> entries;
    private final boolean canClose;

    public S2COpenProfessionSelectionPacket(List<ProfessionSelectionEntry> entries, boolean canClose) {
        this.entries = new ArrayList<ProfessionSelectionEntry>(entries);
        this.canClose = canClose;
    }

    public S2COpenProfessionSelectionPacket(FriendlyByteBuf buf) {
        int size = buf.readInt();
        List<ProfessionSelectionEntry> readEntries = new ArrayList<ProfessionSelectionEntry>();
        for (int i = 0; i < size; i++) {
            readEntries.add(ProfessionSelectionEntry.read(buf));
        }
        this.entries = readEntries;
        this.canClose = buf.readBoolean();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(this.entries.size());
        for (ProfessionSelectionEntry entry : this.entries) {
            entry.write(buf);
        }
        buf.writeBoolean(this.canClose);
    }

    public List<ProfessionSelectionEntry> getEntries() {
        return Collections.unmodifiableList(this.entries);
    }

    public boolean canClose() {
        return this.canClose;
    }

    public static void handle(S2COpenProfessionSelectionPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandlers.openProfessionSelection(packet));
        context.setPacketHandled(true);
    }
}