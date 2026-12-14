package de.dronemod.network;

import de.dronemod.entity.DroneEntity;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public class ModNetworking {

    public static void initialize() {
        PayloadTypeRegistry.serverboundPlay().register(
                RunDroneScriptPayload.TYPE,
                RunDroneScriptPayload.CODEC
        );
    }

    public static void registerServerReceivers() {
        ServerPlayNetworking.registerGlobalReceiver(
                RunDroneScriptPayload.TYPE,
                (payload, context) -> {
                    context.server().execute(() -> {
                        ServerPlayer player = context.player();

                        Entity entity = player.level().getEntity(
                                payload.droneId()
                        );

                        if (!(entity instanceof DroneEntity drone)) {
                            return;
                        }

                        if (player.distanceToSqr(drone) > 64) {
                            return;
                        }

                        String source = payload.source();

                        if (source.length() > 16_384) {
                            return;
                        }

                        try {
                            drone.getScriptController().startScript(source);
                        } catch (RuntimeException e) {
                            player.sendSystemMessage(
                                    Component.literal("Could not start drone script: " + e.getMessage())
                            );
                        }
                    });
                }
        );
    }

}
