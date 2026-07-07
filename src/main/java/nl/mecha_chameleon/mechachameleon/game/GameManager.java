package nl.mecha_chameleon.mechachameleon.game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.joml.Vector3f;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;

public final class GameManager {
    public static final int DEFAULT_START_COUNTDOWN_SECONDS = 10;
    public static final int DEFAULT_GAME_SECONDS = 300;

    private final Map<UUID, GameTeam> playerTeams = new HashMap<>();
    private final Map<UUID, BlockPos> frozenPlayers = new HashMap<>();
    private final Map<UUID, ChameleonColor> playerColors = new HashMap<>();
    private final Map<UUID, Vector3f> customColors = new HashMap<>();
    private final Map<String, GameMap> maps = new LinkedHashMap<>();
    private final EnumMap<GameTeam, Integer> wins = new EnumMap<>(GameTeam.class);
    private final GameTimer timer = new GameTimer();

    private GameState state = GameState.LOBBY;
    private BlockPos lobbyPos;
    private ServerWorld lobbyWorld;
    private String selectedMapName;
    private boolean infectedMode;
    private int startingGameSeconds = DEFAULT_GAME_SECONDS;
    private int hudTicker;

    public GameState state() {
        return state;
    }

    public boolean infectedMode() {
        return infectedMode;
    }

    public void setInfectedMode(boolean infectedMode) {
        this.infectedMode = infectedMode;
    }

    public Optional<GameMap> selectedMap() {
        return Optional.ofNullable(selectedMapName).map(maps::get);
    }

    public List<String> mapNames() {
        return List.copyOf(maps.keySet());
    }

    public void setLobby(ServerPlayerEntity player) {
        lobbyWorld = player.getServerWorld();
        lobbyPos = player.getBlockPos();
        broadcast(player.getServer(), Text.literal("Lobby ingesteld op je huidige positie.").formatted(Formatting.AQUA));
    }

    public void addMap(String name, ServerPlayerEntity player) {
        maps.put(name.toLowerCase(), new GameMap(name, player.getServerWorld().getRegistryKey(), player.getBlockPos()));
        if (selectedMapName == null) {
            selectedMapName = name.toLowerCase();
        }
    }

    public boolean chooseMap(String name) {
        String key = name.toLowerCase();
        if (!maps.containsKey(key)) {
            return false;
        }
        selectedMapName = key;
        return true;
    }

    public void join(ServerPlayerEntity player) {
        playerTeams.put(player.getUuid(), GameTeam.HIDER);
        playerColors.putIfAbsent(player.getUuid(), ChameleonColor.LIME);
        player.changeGameMode(GameMode.ADVENTURE);
        sendToLobby(player);
        player.sendMessage(Text.literal("Je zit in MechaChameleon als ").append(GameTeam.HIDER.displayName()), false);
        showColorBurst(player, playerColors.get(player.getUuid()), 18);
    }

    public void leave(ServerPlayerEntity player) {
        playerTeams.remove(player.getUuid());
        playerColors.remove(player.getUuid());
        frozenPlayers.remove(player.getUuid());
        player.changeGameMode(GameMode.SURVIVAL);
        player.sendMessage(Text.literal("Je hebt MechaChameleon verlaten."), false);
    }

    public void setTeam(ServerPlayerEntity player, GameTeam team) {
        playerTeams.put(player.getUuid(), team);
        player.sendMessage(Text.literal("Team: ").append(team.displayName()), false);
    }

    public void setColor(ServerPlayerEntity player, ChameleonColor color) {
        playerColors.put(player.getUuid(), color);
        customColors.remove(player.getUuid());
        player.sendMessage(Text.literal("Chameleon kleur: " + color.id()).formatted(color.formatting()), false);
        showColorBurst(player, color, 35);
        player.getServerWorld().playSound(null, player.getBlockPos(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.8F, 1.4F);
    }

    public void setCustomColor(ServerPlayerEntity player, int red, int green, int blue) {
        Vector3f color = new Vector3f(red / 255.0F, green / 255.0F, blue / 255.0F);
        customColors.put(player.getUuid(), color);
        player.sendMessage(Text.literal("Chameleon RGB: " + red + ", " + green + ", " + blue).formatted(Formatting.LIGHT_PURPLE), false);
        showColorBurst(player, color, 35);
        player.getServerWorld().playSound(null, player.getBlockPos(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.8F, 1.4F);
    }

    public void resetSkin(ServerPlayerEntity player) {
        playerColors.put(player.getUuid(), ChameleonColor.LIME);
        customColors.remove(player.getUuid());
        player.sendMessage(Text.literal("Chameleon skin gereset.").formatted(Formatting.GREEN), false);
        showColorBurst(player, ChameleonColor.LIME, 35);
    }

    public void playPose(ServerPlayerEntity player, int pose) {
        ChameleonColor color = playerColors.getOrDefault(player.getUuid(), ChameleonColor.LIME);
        showColorBurst(player, customColors.getOrDefault(player.getUuid(), new Vector3f(color.red(), color.green(), color.blue())), 25 + pose * 3);
        player.getServerWorld().playSound(null, player.getBlockPos(), SoundEvents.BLOCK_NOTE_BLOCK_PLING, SoundCategory.PLAYERS, 0.8F, 0.8F + pose * 0.1F);
        player.sendMessage(Text.literal("Pose " + pose).formatted(Formatting.AQUA), true);
    }

    public void clearPose(ServerPlayerEntity player) {
        player.sendMessage(Text.literal("Pose cleared.").formatted(Formatting.GRAY), true);
        player.getServerWorld().playSound(null, player.getBlockPos(), SoundEvents.UI_BUTTON_CLICK, SoundCategory.PLAYERS, 0.6F, 1.0F);
    }

    public void setFlying(ServerPlayerEntity player, boolean enabled) {
        player.getAbilities().allowFlying = enabled;
        player.getAbilities().flying = enabled;
        player.sendAbilitiesUpdate();
        player.sendMessage(Text.literal("Vliegen: " + (enabled ? "aan" : "uit")).formatted(Formatting.AQUA), false);
    }

    public void setFrozen(ServerPlayerEntity player, boolean enabled) {
        if (enabled) {
            frozenPlayers.put(player.getUuid(), player.getBlockPos());
        } else {
            frozenPlayers.remove(player.getUuid());
        }
        player.sendMessage(Text.literal("Freeze: " + (enabled ? "aan" : "uit")).formatted(Formatting.AQUA), false);
    }

    public void setGhostMode(ServerPlayerEntity player, boolean enabled) {
        player.changeGameMode(enabled ? GameMode.SPECTATOR : GameMode.ADVENTURE);
        player.sendMessage(Text.literal("Ghost mode: " + (enabled ? "aan" : "uit")).formatted(Formatting.AQUA), false);
    }

    public void launchFirework(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        Vec3d pos = player.getPos().add(0.0D, 1.0D, 0.0D);
        world.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_FIREWORK_ROCKET_LAUNCH, SoundCategory.PLAYERS, 1.0F, 1.0F);
        world.spawnParticles(ParticleTypes.FIREWORK, pos.x, pos.y, pos.z, 30, 0.4D, 0.8D, 0.4D, 0.08D);
    }

    public void taunt(ServerPlayerEntity player) {
        ChameleonColor color = playerColors.getOrDefault(player.getUuid(), ChameleonColor.LIME);
        showColorBurst(player, color, 60);
        player.getServerWorld().playSound(null, player.getBlockPos(), SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 1.0F, 1.6F);
        broadcast(player.getServer(), Text.literal(player.getName().getString() + " taunt!").formatted(color.formatting()));
    }

    public boolean spectateNext(ServerPlayerEntity spectator) {
        List<ServerPlayerEntity> targets = joinedOnlinePlayers(spectator.getServer()).stream()
                .filter(player -> player != spectator)
                .filter(player -> playerTeams.get(player.getUuid()) == GameTeam.HIDER)
                .toList();
        if (targets.isEmpty()) {
            spectator.sendMessage(Text.literal("Geen hiders om te spectaten.").formatted(Formatting.GRAY), true);
            return false;
        }

        int index = Math.abs(spectator.getUuid().hashCode() + spectator.age) % targets.size();
        ServerPlayerEntity target = targets.get(index);
        spectator.changeGameMode(GameMode.SPECTATOR);
        spectator.teleport(target.getServerWorld(), target.getX(), target.getY(), target.getZ(), target.getYaw(), target.getPitch());
        spectator.sendMessage(Text.literal("Spectating: " + target.getName().getString()).formatted(Formatting.AQUA), true);
        return true;
    }

    public boolean shootSword(ServerPlayerEntity shooter) {
        Vec3d start = shooter.getEyePos();
        Vec3d end = start.add(shooter.getRotationVec(1.0F).multiply(18.0D));
        ServerPlayerEntity target = null;
        double bestDistance = Double.MAX_VALUE;

        for (ServerPlayerEntity candidate : joinedOnlinePlayers(shooter.getServer())) {
            if (candidate == shooter || candidate.isSpectator()) {
                continue;
            }

            if (candidate.getBoundingBox().expand(0.4D).raycast(start, end).isPresent()) {
                double distance = start.squaredDistanceTo(candidate.getEyePos());
                if (distance < bestDistance) {
                    bestDistance = distance;
                    target = candidate;
                }
            }
        }

        drawSwordTrail(shooter.getServerWorld(), start, end);
        shooter.getServerWorld().playSound(null, shooter.getBlockPos(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 1.0F, 1.2F);

        if (target == null) {
            shooter.sendMessage(Text.literal("Sword shot miste.").formatted(Formatting.GRAY), true);
            return false;
        }

        handleHit(shooter, target);
        return true;
    }

    public Optional<GameTeam> getTeam(ServerPlayerEntity player) {
        return Optional.ofNullable(playerTeams.get(player.getUuid()));
    }

    public boolean randomizeSeekers(MinecraftServer server, int seekerCount) {
        List<ServerPlayerEntity> players = joinedOnlinePlayers(server);
        if (players.size() < 2 || seekerCount <= 0) {
            return false;
        }

        Collections.shuffle(players);
        int cappedSeekers = Math.min(seekerCount, players.size() - 1);
        for (int i = 0; i < players.size(); i++) {
            playerTeams.put(players.get(i).getUuid(), i < cappedSeekers ? GameTeam.SEEKER : GameTeam.HIDER);
        }

        broadcastTeams(server);
        return true;
    }

    public boolean start(MinecraftServer server, int gameSeconds) {
        if (state != GameState.LOBBY) {
            return false;
        }

        Optional<GameMap> map = selectedMap();
        if (map.isEmpty()) {
            broadcast(server, Text.literal("Geen map gekozen. Gebruik /mechachameleon map add en /mechachameleon map choose.").formatted(Formatting.RED));
            return false;
        }

        List<ServerPlayerEntity> players = joinedOnlinePlayers(server);
        if (players.size() < 2) {
            broadcast(server, Text.literal("Minimaal 2 spelers nodig.").formatted(Formatting.RED));
            return false;
        }

        if (players.stream().noneMatch(player -> getTeam(player).orElse(GameTeam.HIDER) == GameTeam.SEEKER)) {
            randomizeSeekers(server, 1);
        }

        startingGameSeconds = Math.max(30, gameSeconds);
        state = GameState.STARTING;
        timer.start(DEFAULT_START_COUNTDOWN_SECONDS);
        broadcast(server, Text.literal("MechaChameleon start over " + DEFAULT_START_COUNTDOWN_SECONDS + " seconden.").formatted(Formatting.GOLD));
        return true;
    }

    public void stop(MinecraftServer server) {
        state = GameState.LOBBY;
        timer.stop();
        playerTeams.replaceAll((uuid, team) -> GameTeam.HIDER);
        joinedOnlinePlayers(server).forEach(this::sendToLobby);
        broadcast(server, Text.literal("Game gestopt. Iedereen terug naar lobby.").formatted(Formatting.YELLOW));
    }

    public void infect(ServerPlayerEntity attacker, ServerPlayerEntity victim) {
        handleHit(attacker, victim);
    }

    private void handleHit(ServerPlayerEntity attacker, ServerPlayerEntity victim) {
        if (!infectedMode || state != GameState.RUNNING) {
            if (state == GameState.RUNNING && playerTeams.get(attacker.getUuid()) == GameTeam.SEEKER && playerTeams.get(victim.getUuid()) == GameTeam.HIDER) {
                playerTeams.put(victim.getUuid(), GameTeam.SPECTATOR);
                victim.changeGameMode(GameMode.SPECTATOR);
                broadcast(attacker.getServer(), Text.literal(victim.getName().getString() + " is getagd.").formatted(Formatting.RED));
                checkWinConditions(attacker.getServer());
            }
            return;
        }

        GameTeam attackerTeam = playerTeams.get(attacker.getUuid());
        GameTeam victimTeam = playerTeams.get(victim.getUuid());
        if ((attackerTeam == GameTeam.SEEKER || attackerTeam == GameTeam.INFECTED) && victimTeam == GameTeam.HIDER) {
            playerTeams.put(victim.getUuid(), GameTeam.INFECTED);
            victim.sendMessage(Text.literal("Je bent geinfecteerd!").formatted(Formatting.DARK_RED), false);
            broadcast(attacker.getServer(), Text.literal(victim.getName().getString() + " is geinfecteerd.").formatted(Formatting.RED));
            checkWinConditions(attacker.getServer());
        }
    }

    public void tick(MinecraftServer server) {
        if (state == GameState.LOBBY) {
            tickFrozenPlayers(server);
            if (shouldUpdateHud()) {
                tickLobbyHud(server);
            }
            return;
        }

        tickFrozenPlayers(server);

        boolean secondPassed = timer.tick();
        if (!secondPassed) {
            return;
        }

        if (state == GameState.STARTING) {
            if (timer.secondsRemaining() <= 5 || timer.secondsRemaining() == 10) {
                broadcast(server, Text.literal("Start in " + timer.secondsRemaining() + "...").formatted(Formatting.GOLD));
            }
            if (timer.isDone()) {
                beginRunning(server);
            }
            return;
        }

        if (state == GameState.RUNNING) {
            tickRunningHud(server);
            if (timer.secondsRemaining() % 60 == 0 || timer.secondsRemaining() <= 10) {
                broadcast(server, Text.literal("Tijd over: " + timer.formatted()).formatted(Formatting.AQUA));
            }
            checkWinConditions(server);
        }
    }

    private void beginRunning(MinecraftServer server) {
        selectedMap().ifPresent(map -> joinedOnlinePlayers(server).forEach(player -> {
            map.teleport(player);
            player.changeGameMode(GameMode.ADVENTURE);
            showColorBurst(player, playerColors.getOrDefault(player.getUuid(), ChameleonColor.LIME), 25);
        }));

        state = GameState.RUNNING;
        timer.start(startingGameSeconds);
        broadcastTeams(server);
        broadcast(server, Text.literal("MechaChameleon is gestart!").formatted(Formatting.GREEN));
    }

    private void checkWinConditions(MinecraftServer server) {
        if (state != GameState.RUNNING) {
            return;
        }

        long hiders = joinedOnlinePlayers(server).stream()
                .filter(player -> playerTeams.get(player.getUuid()) == GameTeam.HIDER)
                .count();

        if (hiders == 0) {
            endGame(server, infectedMode ? GameTeam.INFECTED : GameTeam.SEEKER, "Alle hiders zijn gepakt.");
        } else if (timer.isDone()) {
            endGame(server, GameTeam.HIDER, "De hiders hebben de timer overleefd.");
        }
    }

    private void endGame(MinecraftServer server, GameTeam winner, String reason) {
        state = GameState.ENDING;
        wins.merge(winner, 1, Integer::sum);
        broadcast(server, Text.literal(reason).formatted(Formatting.GOLD));
        broadcast(server, Text.literal("Winnaar: ").append(winner.displayName()).formatted(Formatting.BOLD));
        playRoundEnd(server, winner);
        stop(server);
    }

    private List<ServerPlayerEntity> joinedOnlinePlayers(MinecraftServer server) {
        List<ServerPlayerEntity> players = new ArrayList<>();
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (playerTeams.containsKey(player.getUuid())) {
                players.add(player);
            }
        }
        return players;
    }

    private void sendToLobby(ServerPlayerEntity player) {
        if (lobbyPos == null || lobbyWorld == null) {
            return;
        }
        player.teleport(lobbyWorld, lobbyPos.getX() + 0.5D, lobbyPos.getY(), lobbyPos.getZ() + 0.5D, player.getYaw(), player.getPitch());
    }

    private void tickFrozenPlayers(MinecraftServer server) {
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            BlockPos frozenPos = frozenPlayers.get(player.getUuid());
            if (frozenPos == null) {
                continue;
            }

            player.setVelocity(Vec3d.ZERO);
            if (!player.getBlockPos().equals(frozenPos)) {
                player.requestTeleport(frozenPos.getX() + 0.5D, frozenPos.getY(), frozenPos.getZ() + 0.5D);
            }
        }
    }

    private void drawSwordTrail(ServerWorld world, Vec3d start, Vec3d end) {
        Vec3d step = end.subtract(start).multiply(1.0D / 12.0D);
        Vec3d pos = start;
        for (int i = 0; i < 12; i++) {
            pos = pos.add(step);
            world.spawnParticles(ParticleTypes.CRIT, pos.x, pos.y, pos.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    private void tickLobbyHud(MinecraftServer server) {
        for (ServerPlayerEntity player : joinedOnlinePlayers(server)) {
            String map = selectedMap().map(GameMap::name).orElse("geen map");
            ChameleonColor color = playerColors.getOrDefault(player.getUuid(), ChameleonColor.LIME);
            String colorText = customColors.containsKey(player.getUuid()) ? "custom rgb" : color.id();
            player.sendMessage(Text.literal("Lobby | map: " + map + " | kleur: " + colorText + " | K = painter").formatted(Formatting.AQUA), true);
        }
    }

    private boolean shouldUpdateHud() {
        hudTicker++;
        if (hudTicker < 20) {
            return false;
        }
        hudTicker = 0;
        return true;
    }

    private void tickRunningHud(MinecraftServer server) {
        long hiders = joinedOnlinePlayers(server).stream()
                .filter(player -> playerTeams.get(player.getUuid()) == GameTeam.HIDER)
                .count();
        for (ServerPlayerEntity player : joinedOnlinePlayers(server)) {
            GameTeam team = playerTeams.getOrDefault(player.getUuid(), GameTeam.HIDER);
            player.sendMessage(Text.literal(timer.formatted() + " | " + hiders + " hiders remaining | ")
                    .formatted(Formatting.WHITE)
                    .append(team.displayName()), true);
        }
    }

    private void showColorBurst(ServerPlayerEntity player, ChameleonColor color, int count) {
        showColorBurst(player, new Vector3f(color.red(), color.green(), color.blue()), count);
    }

    private void showColorBurst(ServerPlayerEntity player, Vector3f color, int count) {
        DustParticleEffect dust = new DustParticleEffect(color, 1.35F);
        Vec3d pos = player.getPos().add(0.0D, 1.0D, 0.0D);
        player.getServerWorld().spawnParticles(dust, pos.x, pos.y, pos.z, count, 0.45D, 0.75D, 0.45D, 0.02D);
    }

    private void playRoundEnd(MinecraftServer server, GameTeam winner) {
        SoundEvent sound = winner == GameTeam.HIDER ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.ENTITY_WITHER_SPAWN;
        for (ServerPlayerEntity player : joinedOnlinePlayers(server)) {
            player.getServerWorld().playSound(null, player.getBlockPos(), sound, SoundCategory.PLAYERS, 0.8F, 1.0F);
            launchFirework(player);
        }
    }

    private void broadcastTeams(MinecraftServer server) {
        joinedOnlinePlayers(server).forEach(player -> {
            GameTeam team = playerTeams.getOrDefault(player.getUuid(), GameTeam.HIDER);
            player.sendMessage(Text.literal("Jouw rol: ").append(team.displayName()), false);
        });
    }

    private void broadcast(MinecraftServer server, Text message) {
        server.getPlayerManager().broadcast(message, false);
    }
}
