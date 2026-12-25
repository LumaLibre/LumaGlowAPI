package dev.lumas.glowapi.model;

import com.google.common.base.Preconditions;
import dev.lumas.glowapi.LumaGlowAPI;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.megavex.scoreboardlibrary.api.team.ScoreboardTeam;
import net.megavex.scoreboardlibrary.api.team.TeamDisplay;
import net.megavex.scoreboardlibrary.api.team.TeamManager;
import net.megavex.scoreboardlibrary.api.team.enums.CollisionRule;
import net.megavex.scoreboardlibrary.api.team.enums.NameTagVisibility;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class PacketTeamHandler implements GlowColorHandler {

    private static final String NPC_TEAM_PREFIX = "npc_";

    private final TeamManager teamManager;
    private final String teamNameFormat;
    private final String transientTeamNameFormat;
    private final Set<ScoreboardTeam> transientTeams;
    private final Map<String, NamedTextColor> npcTransient = new HashMap<>();

    public PacketTeamHandler(@NotNull String teamNameFormat, @NotNull String transientTeamNameFormat) {
        Preconditions.checkArgument(teamNameFormat.contains("%s"), "Team name format must contain a %s for the color name");
        Preconditions.checkArgument(transientTeamNameFormat.contains("%s"), "Transient team name format must contain a %s for the color name");

        this.teamManager = LumaGlowAPI.getScoreboardLibrary().createTeamManager();
        this.teamNameFormat = teamNameFormat;
        this.transientTeamNameFormat = transientTeamNameFormat;
        this.transientTeams = new HashSet<>();
    }

    public PacketTeamHandler(@NotNull String teamNameFormat) {
        this(teamNameFormat, TRANSIENT_TEAM_FORMAT);
    }

    public PacketTeamHandler() {
        this(TEAM_FORMAT);
    }

    @Override
    public synchronized void setColor(Entity entity, NamedTextColor color) {
        if (Bukkit.isOwnedByCurrentRegion(entity)) {
            entity.getPersistentDataContainer().set(COLOR_KEY, PersistentDataType.STRING, color.toString());
        } else {
            entity.getScheduler().run(LumaGlowAPI.getInstance(), task -> {
                entity.getPersistentDataContainer().set(COLOR_KEY, PersistentDataType.STRING, color.toString());
            }, null);
        }

        if (isNpc(entity)) {
            npcTransient.remove(npcTeamName(entity));
            paintNpc(entity, color);
            return;
        }

        ScoreboardTeam applicableTeam = getApplicableTeam(entity);
        if (applicableTeam != null) {
            removeEntry(applicableTeam, entity);
        }
        ScoreboardTeam team = getTeam(entity, color);
        addEntry(team, entity);
    }

    @Override
    public synchronized void setTransientColor(Entity entity, NamedTextColor color, @Nullable Long duration) {
        if (isNpc(entity)) {
            String name = npcTeamName(entity);
            npcTransient.put(name, color);
            paintNpc(entity, color);
            if (duration != null) {
                entity.getScheduler().runDelayed(LumaGlowAPI.getInstance(), (task) -> {
                    synchronized (this) {
                        if (npcTransient.remove(name, color)) {
                            update(entity);
                        }
                    }
                }, null, duration);
            }
            return;
        }

        ScoreboardTeam applicableTeam = getApplicableTeam(entity);
        if (applicableTeam != null) {
            removeEntry(applicableTeam, entity);
        }

        ScoreboardTeam team = getTransientTeam(entity, color);
        addEntry(team, entity);

        if (duration != null) {
            entity.getScheduler().runDelayed(LumaGlowAPI.getInstance(), (task) -> {
                synchronized (this) {
                    ScoreboardTeam currentTeam = getApplicableTeam(entity);
                    if (currentTeam != null && currentTeam.equals(team)) {
                        removeEntry(currentTeam, entity);
                        update(entity);
                    }
                }
            }, null, duration);
        }
    }

    @Override
    public synchronized void removeColor(Entity entity) {
        if (Bukkit.isOwnedByCurrentRegion(entity)) {
            entity.getPersistentDataContainer().remove(COLOR_KEY);
        } else {
            entity.getScheduler().run(LumaGlowAPI.getInstance(), task -> {
                entity.getPersistentDataContainer().remove(COLOR_KEY);
            }, null);
        }

        if (isNpc(entity)) {
            npcTransient.remove(npcTeamName(entity));
            update(entity);
            return;
        }

        ScoreboardTeam applicableTeam = getApplicableTeam(entity);
        if (applicableTeam != null) {
            removeEntry(applicableTeam, entity);
        }

        update(applicableTeam, entity);
    }

    @Override
    public synchronized void update(Entity entity) {
        if (isNpc(entity)) {
            npcTransient.remove(npcTeamName(entity));
            NamedTextColor color = getStoredColor(entity);
            if (color == null) {
                color = (NamedTextColor) getDefaultColor(entity);
            }
            if (color != null) {
                paintNpc(entity, color);
            } else {
                teamManager.removeTeam(npcTeamName(entity));
            }
            return;
        }
        ScoreboardTeam applicableTeam = getApplicableTeam(entity);
        update(applicableTeam, entity);
    }

    @Override
    public synchronized @Nullable TextColor getColor(Entity entity) {
        if (isNpc(entity)) {
            ScoreboardTeam npcTeam = teamManager.team(npcTeamName(entity));
            if (npcTeam != null) {
                return npcTeam.defaultDisplay().playerColor();
            }
            TextColor stored = getStoredColor(entity);
            return stored != null ? stored : getDefaultColor(entity);
        }
        ScoreboardTeam applicableTeam = getApplicableTeam(entity);
        if (applicableTeam != null) {
            return applicableTeam.defaultDisplay().playerColor();
        }


        TextColor storedColor = getStoredColor(entity);
        if (storedColor != null) {
            return storedColor;
        }

        return getDefaultColor(entity);
    }

    private void update(ScoreboardTeam applicable, Entity entity) {
        NamedTextColor newColor = getStoredColor(entity);
        if (newColor == null) {
            newColor = (NamedTextColor) getDefaultColor(entity);
        }

        ScoreboardTeam target = newColor != null ? getTeam(entity, newColor) : null;
        if (applicable != null && !applicable.equals(target)) {
            removeEntry(applicable, entity);
        }

        if (target != null) {
            addEntry(target, entity);
        }
    }


    private void addEntry(ScoreboardTeam team, Entity entity) {
        TeamDisplay display = team.defaultDisplay();
        if (entity instanceof Player player) {
            display.addEntry(player.getName());
        } else {
            display.addEntry(entity.getUniqueId().toString());
        }
    }

    private void removeEntry(ScoreboardTeam team, Entity entity) {
        TeamDisplay display = team.defaultDisplay();
        if (entity instanceof Player player) {
            display.removeEntry(player.getName());
        } else {
            display.removeEntry(entity.getUniqueId().toString());
        }
    }


    private @Nullable ScoreboardTeam getApplicableTeam(Entity entity) {
        String entry = entity instanceof Player player ? player.getName() : entity.getUniqueId().toString();

        for (ScoreboardTeam team : teamManager.teams()) {
            if (team.defaultDisplay().entries().contains(entry)) {
                return team;
            }
        }
        return null;
    }


    /**
     * A player-type entity that is not an online player, such as a Citizens NPC.
     * Its own plugin normally hides its name tag and collision through a team,
     * so the team it is moved to here has to keep both hidden.
     */
    private static boolean isNpc(Entity entity) {
        return entity instanceof Player player && Bukkit.getPlayer(player.getUniqueId()) != player;
    }

    private String npcTeamName(Entity entity) {
        return teamNameFormat.formatted(NPC_TEAM_PREFIX + entity.getUniqueId());
    }

    /**
     * Each NPC gets a team of its own and never leaves it: a colour change only updates the team.
     * Another plugin, such as Citizens, can move the NPC's name to its own team on the client at
     * any time, and a client that is told to remove a name from a team it is no longer on
     * disconnects. Whole-team packets are safe whichever team the client has the name on.
     */
    private void paintNpc(Entity entity, NamedTextColor color) {
        String teamName = npcTeamName(entity);
        ScoreboardTeam team = teamManager.team(teamName);
        if (team == null) {
            team = teamManager.createIfAbsent(teamName);
            TeamDisplay display = team.defaultDisplay();
            display.playerColor(color);
            display.nameTagVisibility(NameTagVisibility.NEVER);
            display.collisionRule(CollisionRule.NEVER);
            display.addEntry(((Player) entity).getName());
            return;
        }
        TeamDisplay display = team.defaultDisplay();
        if (!color.equals(display.playerColor())) {
            display.playerColor(color);
        }
    }

    private @NotNull ScoreboardTeam getTeam(Entity entity, NamedTextColor color) {
        return getOrRegisterTeam(teamNameFormat, color);
    }


    private @NotNull ScoreboardTeam getTransientTeam(Entity entity, NamedTextColor color) {
        ScoreboardTeam team = getOrRegisterTeam(transientTeamNameFormat, color);
        transientTeams.add(team);
        return team;
    }

    private @NotNull ScoreboardTeam getOrRegisterTeam(String nameFormat, NamedTextColor color) {
        String teamName = nameFormat.formatted(color.toString());

        ScoreboardTeam team = teamManager.team(teamName);

        if (team == null) {
            team = teamManager.createIfAbsent(teamName);
            team.defaultDisplay().playerColor(color);
        }
        return team;
    }



    private @Nullable NamedTextColor getStoredColor(Entity entity) {
        String storedColor = entity.getPersistentDataContainer().get(COLOR_KEY, PersistentDataType.STRING);
        if (storedColor != null) {
            return NamedTextColor.NAMES.value(storedColor);
        }
        return null;
    }

    @ApiStatus.Internal
    @Override
    public void addPlayer(Player player) {
        teamManager.addPlayer(player);
    }

    @ApiStatus.Internal
    @Override
    public void removePlayer(Player player) {
        teamManager.removePlayer(player);
    }

    @ApiStatus.Internal
    @Override
    public void close() {
        teamManager.close();
    }
}
