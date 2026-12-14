package de.dronemod.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record RunDroneScriptPayload(int droneId, String source)
        implements CustomPacketPayload {

    public static final Type<RunDroneScriptPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(
                    "drone-mod",
                    "run_drone_script"
            ));

    public static final StreamCodec<RegistryFriendlyByteBuf, RunDroneScriptPayload> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT,
                    RunDroneScriptPayload::droneId,

                    ByteBufCodecs.stringUtf8(16_384),
                    RunDroneScriptPayload::source,

                    RunDroneScriptPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
