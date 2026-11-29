package com.landonfire.netro;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

public class ModCommands {

    public static final String SPEEDOMETER_TAG = "netro_speedometer_disabled";

    private static final SuggestionProvider<CommandSourceStack> TIER_SUGGESTIONS = (context, builder) ->
            SharedSuggestionProvider.suggest(List.of("copper", "emerald", "diamond", "netherite"), builder);

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("netro")

                        // 1. /customrails speedometer (accessibile a TUTTI i giocatori)
                        .then(Commands.literal("speedometer")
                                .executes(context -> {
                                    ServerPlayer player = context.getSource().getPlayerOrException();
                                    var data = player.getPersistentData();
                                    boolean currentlyDisabled = data.getBooleanOr(SPEEDOMETER_TAG, false);

                                    if (currentlyDisabled) {
                                        data.putBoolean(SPEEDOMETER_TAG, false);
                                        player.sendSystemMessage(Component.translatable("command.customrails.speedometer.enabled"), false);
                                    } else {
                                        data.putBoolean(SPEEDOMETER_TAG, true);
                                        player.sendSystemMessage(Component.translatable("command.customrails.speedometer.disabled"), false);
                                    }
                                    return 1;
                                })
                        )

                        // 2. /customrails reload (solo Operatori)
                        .then(Commands.literal("reload")
                                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                                .executes(context -> {
                                    ModConfig.load();
                                    context.getSource().sendSuccess(
                                            () -> Component.translatable("command.customrails.reload"),
                                            true
                                    );
                                    return 1;
                                })
                        )

                        // 3. /customrails info (solo Operatori)
                        .then(Commands.literal("info")
                                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                                .executes(context -> {
                                    context.getSource().sendSuccess(
                                            () -> Component.translatable(
                                                    "command.customrails.info",
                                                    String.format("%.2f", ModConfig.DATA.copper_speed),
                                                    String.format("%.2f", ModConfig.DATA.emerald_speed),
                                                    String.format("%.2f", ModConfig.DATA.diamond_speed),
                                                    String.format("%.2f", ModConfig.DATA.netherite_speed)
                                            ),
                                            false
                                    );
                                    return 1;
                                })
                        )

                        // 4. /customrails set <materiale> <velocità> (solo Operatori)
                        .then(Commands.literal("set")
                                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                                .then(Commands.argument("materiale", StringArgumentType.word())
                                        .suggests(TIER_SUGGESTIONS)
                                        .then(Commands.argument("velocita", DoubleArgumentType.doubleArg(0.1, 5.0))
                                                .executes(context -> {
                                                    String tier = StringArgumentType.getString(context, "materiale").toLowerCase();
                                                    double speed = DoubleArgumentType.getDouble(context, "velocita");

                                                    switch (tier) {
                                                        case "copper" -> ModConfig.DATA.copper_speed = speed;
                                                        case "emerald" -> ModConfig.DATA.emerald_speed = speed;
                                                        case "diamond" -> ModConfig.DATA.diamond_speed = speed;
                                                        case "netherite" -> ModConfig.DATA.netherite_speed = speed;
                                                        default -> {
                                                            context.getSource().sendFailure(
                                                                    Component.translatable("command.customrails.set.invalid")
                                                            );
                                                            return 0;
                                                        }
                                                    }

                                                    ModConfig.save();

                                                    context.getSource().sendSuccess(
                                                            () -> Component.translatable("command.customrails.set.success", tier, String.format("%.2f", speed)),
                                                            true
                                                    );
                                                    return 1;
                                                })
                                        )
                                )
                        )
        );
    }
}


