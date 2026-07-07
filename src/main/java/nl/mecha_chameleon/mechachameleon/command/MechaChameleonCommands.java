package nl.mecha_chameleon.mechachameleon.command;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;

import nl.mecha_chameleon.mechachameleon.game.ChameleonColor;
import nl.mecha_chameleon.mechachameleon.game.GameManager;
import nl.mecha_chameleon.mechachameleon.game.GameTeam;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.entity.Entity;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;

public final class MechaChameleonCommands {
    private MechaChameleonCommands() {
    }

    public static void register(GameManager manager) {
        registerCommands(manager);
        registerHitDetection(manager);
    }

    private static void registerCommands(GameManager manager) {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(literal("mechachameleon")
                .then(literal("join")
                        .executes(context -> withPlayer(context.getSource(), player -> {
                            manager.join(player);
                            return 1;
                        })))
                .then(literal("leave")
                        .executes(context -> withPlayer(context.getSource(), player -> {
                            manager.leave(player);
                            return 1;
                        })))
                .then(literal("status")
                        .executes(context -> {
                            sendStatus(context.getSource(), manager);
                            return 1;
                        }))
                .then(literal("color")
                        .then(literal("list")
                                .executes(context -> {
                                    context.getSource().sendFeedback(() -> Text.literal("Kleuren: " + ChameleonColor.ids()), false);
                                    return 1;
                                }))
                        .then(literal("rgb")
                                .then(argument("red", IntegerArgumentType.integer(0, 255))
                                        .then(argument("green", IntegerArgumentType.integer(0, 255))
                                                .then(argument("blue", IntegerArgumentType.integer(0, 255))
                                                        .executes(context -> withPlayer(context.getSource(), player -> {
                                                            int red = IntegerArgumentType.getInteger(context, "red");
                                                            int green = IntegerArgumentType.getInteger(context, "green");
                                                            int blue = IntegerArgumentType.getInteger(context, "blue");
                                                            manager.setCustomColor(player, red, green, blue);
                                                            return 1;
                                                        }))))))
                        .then(argument("color", StringArgumentType.word())
                                .executes(context -> withPlayer(context.getSource(), player -> {
                                    String colorName = StringArgumentType.getString(context, "color");
                                    ChameleonColor color = ChameleonColor.byId(colorName).orElse(null);
                                    if (color == null) {
                                        context.getSource().sendError(Text.literal("Onbekende kleur. Gebruik: " + ChameleonColor.ids()));
                                        return 0;
                                    }
                                    manager.setColor(player, color);
                                    return 1;
                                }))))
                .then(literal("pose")
                        .then(argument("pose", IntegerArgumentType.integer(1, 7))
                                .executes(context -> withPlayer(context.getSource(), player -> {
                                    manager.playPose(player, IntegerArgumentType.getInteger(context, "pose"));
                                    return 1;
                                }))))
                .then(literal("clearpose")
                        .executes(context -> withPlayer(context.getSource(), player -> {
                            manager.clearPose(player);
                            return 1;
                        })))
                .then(literal("resetskin")
                        .executes(context -> withPlayer(context.getSource(), player -> {
                            manager.resetSkin(player);
                            return 1;
                        })))
                .then(literal("taunt")
                        .executes(context -> withPlayer(context.getSource(), player -> {
                            manager.taunt(player);
                            return 1;
                        })))
                .then(literal("spectate")
                        .executes(context -> withPlayer(context.getSource(), player -> manager.spectateNext(player) ? 1 : 0)))
                .then(literal("lobby")
                        .requires(source -> source.hasPermissionLevel(2))
                        .then(literal("set")
                                .executes(context -> withPlayer(context.getSource(), player -> {
                                    manager.setLobby(player);
                                    return 1;
                                }))))
                .then(literal("map")
                        .requires(source -> source.hasPermissionLevel(2))
                        .then(literal("add")
                                .then(argument("name", StringArgumentType.word())
                                        .executes(context -> withPlayer(context.getSource(), player -> {
                                            String name = StringArgumentType.getString(context, "name");
                                            manager.addMap(name, player);
                                            context.getSource().sendFeedback(() -> Text.literal("Map toegevoegd: " + name), false);
                                            return 1;
                                        }))))
                        .then(literal("choose")
                                .then(argument("name", StringArgumentType.word())
                                        .executes(context -> {
                                            String name = StringArgumentType.getString(context, "name");
                                            if (!manager.chooseMap(name)) {
                                                context.getSource().sendError(Text.literal("Onbekende map: " + name));
                                                return 0;
                                            }
                                            context.getSource().sendFeedback(() -> Text.literal("Map gekozen: " + name), true);
                                            return 1;
                                        })))
                        .then(literal("list")
                                .executes(context -> {
                                    context.getSource().sendFeedback(() -> Text.literal("Maps: " + String.join(", ", manager.mapNames())), false);
                                    return 1;
                                })))
                .then(literal("team")
                        .requires(source -> source.hasPermissionLevel(2))
                        .then(literal("hider")
                                .executes(context -> setOwnTeam(context.getSource(), manager, GameTeam.HIDER)))
                        .then(literal("seeker")
                                .executes(context -> setOwnTeam(context.getSource(), manager, GameTeam.SEEKER)))
                        .then(literal("spectator")
                                .executes(context -> setOwnTeam(context.getSource(), manager, GameTeam.SPECTATOR))))
                .then(literal("seeker")
                        .requires(source -> source.hasPermissionLevel(2))
                        .then(literal("random")
                                .executes(context -> randomSeekers(context.getSource(), manager, 1))
                                .then(argument("count", IntegerArgumentType.integer(1))
                                        .executes(context -> randomSeekers(context.getSource(), manager, IntegerArgumentType.getInteger(context, "count"))))))
                .then(literal("infected")
                        .requires(source -> source.hasPermissionLevel(2))
                        .then(argument("enabled", BoolArgumentType.bool())
                                .executes(context -> {
                                    boolean enabled = BoolArgumentType.getBool(context, "enabled");
                                    manager.setInfectedMode(enabled);
                                    context.getSource().sendFeedback(() -> Text.literal("Infected mode: " + (enabled ? "aan" : "uit")), true);
                                    return 1;
                                })))
                .then(literal("fly")
                        .requires(source -> source.hasPermissionLevel(2))
                        .then(argument("enabled", BoolArgumentType.bool())
                                .executes(context -> withPlayer(context.getSource(), player -> {
                                    manager.setFlying(player, BoolArgumentType.getBool(context, "enabled"));
                                    return 1;
                                }))))
                .then(literal("freeze")
                        .requires(source -> source.hasPermissionLevel(2))
                        .then(argument("enabled", BoolArgumentType.bool())
                                .executes(context -> withPlayer(context.getSource(), player -> {
                                    manager.setFrozen(player, BoolArgumentType.getBool(context, "enabled"));
                                    return 1;
                                }))))
                .then(literal("ghost")
                        .requires(source -> source.hasPermissionLevel(2))
                        .then(argument("enabled", BoolArgumentType.bool())
                                .executes(context -> withPlayer(context.getSource(), player -> {
                                    manager.setGhostMode(player, BoolArgumentType.getBool(context, "enabled"));
                                    return 1;
                                }))))
                .then(literal("firework")
                        .executes(context -> withPlayer(context.getSource(), player -> {
                            manager.launchFirework(player);
                            return 1;
                        })))
                .then(literal("swordshot")
                        .executes(context -> withPlayer(context.getSource(), player -> manager.shootSword(player) ? 1 : 0)))
                .then(literal("start")
                        .requires(source -> source.hasPermissionLevel(2))
                        .executes(context -> start(context.getSource(), manager, GameManager.DEFAULT_GAME_SECONDS))
                        .then(argument("seconds", IntegerArgumentType.integer(30))
                                .executes(context -> start(context.getSource(), manager, IntegerArgumentType.getInteger(context, "seconds")))))
                .then(literal("stop")
                        .requires(source -> source.hasPermissionLevel(2))
                        .executes(context -> {
                            manager.stop(context.getSource().getServer());
                            return 1;
                        }))));
    }

    private static void registerHitDetection(GameManager manager) {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (!world.isClient() && player instanceof ServerPlayerEntity attacker && entity instanceof ServerPlayerEntity victim) {
                manager.infect(attacker, victim);
            }
            return ActionResult.PASS;
        });
    }

    private static int withPlayer(ServerCommandSource source, PlayerCommand command) {
        Entity entity = source.getEntity();
        if (!(entity instanceof ServerPlayerEntity player)) {
            source.sendError(Text.literal("Deze command moet door een speler worden uitgevoerd."));
            return 0;
        }
        return command.run(player);
    }

    private static int setOwnTeam(ServerCommandSource source, GameManager manager, GameTeam team) {
        return withPlayer(source, player -> {
            manager.setTeam(player, team);
            return 1;
        });
    }

    private static int randomSeekers(ServerCommandSource source, GameManager manager, int count) {
        if (!manager.randomizeSeekers(source.getServer(), count)) {
            source.sendError(Text.literal("Random seeker selectie mislukt. Zorg voor minimaal 2 gejoinde spelers."));
            return 0;
        }
        source.sendFeedback(() -> Text.literal("Random seekers gekozen: " + count), true);
        return 1;
    }

    private static int start(ServerCommandSource source, GameManager manager, int seconds) {
        return manager.start(source.getServer(), seconds) ? 1 : 0;
    }

    private static void sendStatus(ServerCommandSource source, GameManager manager) {
        String map = manager.selectedMap().map(gameMap -> gameMap.name()).orElse("geen");
        source.sendFeedback(() -> Text.literal("MechaChameleon")
                .formatted(Formatting.AQUA)
                .append(Text.literal(" | state: " + manager.state()))
                .append(Text.literal(" | map: " + map))
                .append(Text.literal(" | infected: " + (manager.infectedMode() ? "aan" : "uit"))), false);
    }

    @FunctionalInterface
    private interface PlayerCommand {
        int run(ServerPlayerEntity player);
    }
}
