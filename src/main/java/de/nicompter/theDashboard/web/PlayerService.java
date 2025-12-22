package de.nicompter.theDashboard.web;

import com.destroystokyo.paper.profile.PlayerProfile;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

public final class PlayerService {
    private PlayerService() {}

    public static PlayerProfile resolveProfile(String name) {
        try {
            Player online = Bukkit.getPlayerExact(name);
            if (online != null) return online.getPlayerProfile();
            OfflinePlayer off = Bukkit.getOfflinePlayer(name);
            try { return off.getPlayerProfile(); } catch (Throwable ignored) {}
            java.util.UUID uuid = off.getUniqueId();
            try { return Bukkit.createProfile(uuid, name); } catch (Throwable ignored) {}
            try { return Bukkit.createProfile(uuid); } catch (Throwable ignored) {}
        } catch (Exception ignored) {}
        try { return Bukkit.createProfile(null, name); } catch (Throwable ignored) {}
        return null;
    }
}

