package vn.heopcmc.homegui;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class TeamData {
    private final File file;
    private final FileConfiguration config;

    // Lời mời: UUID người được mời -> Set tên các team đã mời
    private final Map<UUID, Set<String>> invites = new HashMap<>();
    // Đơn xin vào: tên team (lowercase) -> Set UUID người xin vào
    private final Map<String, Set<UUID>> joinRequests = new HashMap<>();

    public TeamData(HomeGUI plugin) {
        this.file = new File(plugin.getDataFolder(), "teams.yml");
        if (!file.exists()) {
            try {
                plugin.getDataFolder().mkdirs();
                file.createNewFile();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        this.config = YamlConfiguration.loadConfiguration(file);
    }

    public void save() {
        try {
            config.save(file);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public boolean teamExists(String name) {
        return config.contains("teams." + name.toLowerCase());
    }

    public String getPlayerTeam(UUID uuid) {
        ConfigurationSection sec = config.getConfigurationSection("teams");
        if (sec == null) return null;
        for (String key : sec.getKeys(false)) {
            List<String> members = config.getStringList("teams." + key + ".members");
            if (members.contains(uuid.toString())) {
                return config.getString("teams." + key + ".name", key);
            }
        }
        return null;
    }

    public UUID getTeamOwner(String teamName) {
        String ownerStr = config.getString("teams." + teamName.toLowerCase() + ".owner");
        return ownerStr == null ? null : UUID.fromString(ownerStr);
    }

    public List<UUID> getMembers(String teamName) {
        List<String> raw = config.getStringList("teams." + teamName.toLowerCase() + ".members");
        List<UUID> list = new ArrayList<>();
        for (String s : raw) list.add(UUID.fromString(s));
        return list;
    }

    public List<String> getAllTeams() {
        ConfigurationSection sec = config.getConfigurationSection("teams");
        List<String> list = new ArrayList<>();
        if (sec == null) return list;
        for (String key : sec.getKeys(false)) {
            list.add(config.getString("teams." + key + ".name", key));
        }
        return list;
    }

    public boolean createTeam(String name, UUID owner) {
        if (teamExists(name) || getPlayerTeam(owner) != null) return false;
        String key = name.toLowerCase();
        config.set("teams." + key + ".name", name);
        config.set("teams." + key + ".owner", owner.toString());
        config.set("teams." + key + ".members", List.of(owner.toString()));
        save();
        return true;
    }

    public void addMember(String teamName, UUID member) {
        String key = teamName.toLowerCase();
        List<String> members = new ArrayList<>(config.getStringList("teams." + key + ".members"));
        if (!members.contains(member.toString())) {
            members.add(member.toString());
            config.set("teams." + key + ".members", members);
            save();
        }
        clearInvites(member);
    }

    public void removeMember(String teamName, UUID member) {
        String key = teamName.toLowerCase();
        List<String> members = new ArrayList<>(config.getStringList("teams." + key + ".members"));
        members.remove(member.toString());
        if (members.isEmpty() || member.equals(getTeamOwner(teamName))) {
            config.set("teams." + key, null);
            joinRequests.remove(key);
        } else {
            config.set("teams." + key + ".members", members);
        }
        save();
    }

    public void addInvite(UUID target, String teamName) {
        invites.computeIfAbsent(target, k -> new HashSet<>()).add(teamName);
    }

    public Set<String> getInvites(UUID target) {
        return invites.getOrDefault(target, Collections.emptySet());
    }

    public void removeInvite(UUID target, String teamName) {
        Set<String> set = invites.get(target);
        if (set != null) set.remove(teamName);
    }

    public void clearInvites(UUID target) {
        invites.remove(target);
    }

    public void addJoinRequest(String teamName, UUID requester) {
        joinRequests.computeIfAbsent(teamName.toLowerCase(), k -> new HashSet<>()).add(requester);
    }

    public boolean hasJoinRequest(String teamName, UUID requester) {
        Set<UUID> set = joinRequests.get(teamName.toLowerCase());
        return set != null && set.contains(requester);
    }

    public void removeJoinRequest(String teamName, UUID requester) {
        Set<UUID> set = joinRequests.get(teamName.toLowerCase());
        if (set != null) set.remove(requester);
    }
}
