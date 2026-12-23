package dev.lumas.glowapi.listeners;

import dev.lumas.core.annotation.Autowire;
import dev.lumas.core.annotation.Register;
import dev.lumas.glowapi.LumaGlowAPI;
import dev.lumas.glowapi.model.GlowColorManager;
import dev.lumas.glowapi.pack.PackService;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;

@Register(Autowire.LISTENER)
public class PlayerSessionListener implements Listener {

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        GlowColorManager glowColorManager = GlowColorManager.getInstance();
        Player player = event.getPlayer();
        glowColorManager.addPlayer(player);
        if (LumaGlowAPI.getOkaeriConfig().getEffects().isSendPackOnJoin()) {
            PackService.getInstance().send(player);
        }
    }

    @EventHandler
    public void onPackStatus(PlayerResourcePackStatusEvent event) {
        if (event.getStatus() == PlayerResourcePackStatusEvent.Status.SUCCESSFULLY_LOADED) {
            PackService.getInstance().remember(event.getPlayer());
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        GlowColorManager.getInstance().removePlayer(event.getPlayer());
        PackService.getInstance().forget(event.getPlayer());
    }

}
