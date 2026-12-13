package de.dronemod;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import de.dronemod.entity.DroneEntity;
import de.dronemod.entity.ModEntityTypes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;

import de.dronemod.TheCrafterWasReplaced;

public class DroneCommands {

    private static DroneEntity lastSpawnedDrone;

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(
                    Commands.literal("drone")
                            .executes(context -> {
                                var source = context.getSource();

                                DroneEntity drone = ModEntityTypes.DRONE.create(
                                        source.getLevel(),
                                        EntitySpawnReason.COMMAND
                                );

                                if (drone == null) {
                                    return 0;
                                }

                                BlockPos spawnPos = BlockPos.containing(source.getPosition());

                                drone.setPos(
                                        spawnPos.getX() + 0.5,
                                        spawnPos.getY(),
                                        spawnPos.getZ() + 0.5
                                );
                                source.getLevel().addFreshEntity(drone);

                                lastSpawnedDrone = drone;

                                source.sendSuccess(
                                        () -> Component.literal("Drone spawned!"),
                                        false
                                );

                                return 1;
                            })
                            .then(Commands.literal("move")
                                    .then(Commands.literal("up")
                                            .executes(context -> moveDrone(context, Direction.UP)))
                                    .then(Commands.literal("down")
                                            .executes(context -> moveDrone(context, Direction.DOWN)))
                                    .then(Commands.literal("north")
                                            .executes(context -> moveDrone(context, Direction.NORTH)))
                                    .then(Commands.literal("south")
                                            .executes(context -> moveDrone(context, Direction.SOUTH)))
                                    .then(Commands.literal("east")
                                            .executes(context -> moveDrone(context, Direction.EAST)))
                                    .then(Commands.literal("west")
                                            .executes(context -> moveDrone(context, Direction.WEST)))
                            )
                            .then(Commands.literal("mine")
                                    .executes(context -> {
                                        if (lastSpawnedDrone == null) {
                                            context.getSource().sendFailure(
                                                    Component.literal("No drone spawned!")
                                            );
                                            return 0;
                                        }

                                        boolean success = lastSpawnedDrone.mineBlock(
                                                context.getSource().getLevel()
                                        );

                                        if (success) {
                                            context.getSource().sendSuccess(
                                                    () -> Component.literal("Block mined!"),
                                                    false
                                            );
                                            return 1;
                                        }

                                        context.getSource().sendFailure(
                                                Component.literal("Cannot mine block!")
                                        );
                                        return 0;
                                    })
                            )
                            .then(Commands.literal("place")
                                    .executes(context -> {
                                        if (lastSpawnedDrone == null) {
                                            context.getSource().sendFailure(
                                                    Component.literal("No drone spawned!")
                                            );
                                            return 0;
                                        }

                                        boolean success = lastSpawnedDrone.placeBlock(
                                                context.getSource().getLevel()
                                        );

                                        if (success) {
                                            context.getSource().sendSuccess(
                                                    () -> Component.literal("Block placed!"),
                                                    false
                                            );
                                            return 1;
                                        }

                                        context.getSource().sendFailure(
                                                Component.literal("Cannot place block!")
                                        );
                                        return 0;
                                    })
                            )

                            .then(Commands.literal("run")
                                    .then(Commands.argument("script", StringArgumentType.word())
                                            .executes(context -> {
                                                if (lastSpawnedDrone == null) {
                                                    context.getSource().sendFailure(
                                                            Component.literal("No drone spawned!")
                                                    );
                                                    return 0;
                                                }

                                                String scriptName = StringArgumentType.getString(
                                                        context, "script"
                                                );

                                                try {
                                                    String source = TheCrafterWasReplaced
                                                            .getScriptManager()
                                                            .loadScript(scriptName + ".drone");

                                                    lastSpawnedDrone.getScriptController().startScript(source);

                                                    context.getSource().sendSuccess(
                                                            () -> Component.literal(
                                                                    "Script started: " + scriptName
                                                            ),
                                                            false
                                                    );

                                                    return 1;
                                                } catch (RuntimeException e) {
                                                    context.getSource().sendFailure(
                                                            Component.literal(e.getMessage())
                                                    );
                                                    return 0;
                                                }
                                            })
                                    )
                            )

            );
        });
    }

    private static int moveDrone(
            com.mojang.brigadier.context.CommandContext<net.minecraft.commands.CommandSourceStack> context,
            Direction direction
    ) {
        if (lastSpawnedDrone == null) {
            context.getSource().sendFailure(
                    Component.literal("No drone spawned!")
            );
            return 0;
        }

        lastSpawnedDrone.moveOneBlock(direction);

        return 1;
    }

    public static void setLastSpawnedDrone(DroneEntity drone) {
        lastSpawnedDrone = drone;
    }

}
