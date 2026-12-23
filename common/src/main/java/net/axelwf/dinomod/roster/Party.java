package net.axelwf.dinomod.roster;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.PlayerTeam;

/** Who plays together. For now that is a vanilla team, see {@code /team}. Mods for teams belong in here. */
public final class Party {
    private Party() {
    }

    /** Whether this player may send the dinosaurs of that owner around. */
    public static boolean shares(ServerPlayer player, UUID owner) {
        if (player.getUUID().equals(owner)) {
            return true;
        }
        PlayerTeam team = player.getTeam();
        // The owner may not be online.
        return team != null && player.server.getProfileCache() != null
            && player.server.getProfileCache().get(owner).map(GameProfile::getName).filter(team.getPlayers()::contains).isPresent();
    }
}
