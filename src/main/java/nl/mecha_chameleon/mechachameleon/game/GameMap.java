package nl.mecha_chameleon.mechachameleon.game;

import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public record GameMap(String name, RegistryKey<World> worldKey, BlockPos spawn) {
    public boolean teleport(ServerPlayerEntity player) {
        ServerWorld world = player.getServer().getWorld(worldKey);
        if (world == null) {
            player.sendMessage(Text.literal("Map world is niet geladen: " + worldKey.getValue()), false);
            return false;
        }

        player.teleport(world, spawn.getX() + 0.5D, spawn.getY(), spawn.getZ() + 0.5D, player.getYaw(), player.getPitch());
        return true;
    }
}
