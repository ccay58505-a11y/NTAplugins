package vn.heopcmc.homegui;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;
import java.util.List;

public class HomeMenu implements Listener {
    private static final String TITLE = ChatColor.DARK_GRAY + "❖ " + ChatColor.GOLD + "" + ChatColor.BOLD + "QUẢN LÝ 14 HOME" + ChatColor.DARK_GRAY + " ❖";
    private static final int TEAM_SLOT = 4;
    private static final int[] HOME_SLOTS = {
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34
    };

    private final HomeGUI plugin;

    public HomeMenu(HomeGUI plugin) {
        this.plugin = plugin;
    }

    public void open(Player player) {
        Inventory inv = Bukkit.createInventory(null, 45, TITLE);
        ItemStack glass = createItem(Material.GRAY_STAINED_GLASS_PANE, " ", null);
        for (int i = 0; i < 45; i++) inv.setItem(i, glass);

        // 1. HOME TEAM (Ô 4)
        String teamName = plugin.getTeamData().getPlayerTeam(player.getUniqueId());
        if (teamName != null) {
            Location teamLoc = plugin.getHomeData().getTeamHome(teamName);
            if (teamLoc != null) {
                inv.setItem(TEAM_SLOT, createItem(
                        Material.BEACON,
                        ChatColor.AQUA + "" + ChatColor.BOLD + "★ HOME TEAM: " + teamName + " ★",
                        Arrays.asList(
                                ChatColor.GRAY + "Vị trí: " + ChatColor.WHITE + formatLoc(teamLoc),
                                "",
                                ChatColor.GREEN + "▸ Chuột trái: Dịch chuyển về Home Team",
                                ChatColor.RED + "▸ Chuột phải: Xóa Home Team"
                        )
                ));
            } else {
                inv.setItem(TEAM_SLOT, createItem(
                        Material.LIGHT_BLUE_BED,
                        ChatColor.AQUA + "" + ChatColor.BOLD + "★ HOME TEAM: " + teamName + " ★ (Trống)",
                        Arrays.asList(
                                ChatColor.GRAY + "Dùng chung cho tất cả thành viên team.",
                                "",
                                ChatColor.YELLOW + "▸ Chuột trái: Đặt Home Team tại đây"
                        )
                ));
            }
        } else {
            inv.setItem(TEAM_SLOT, createItem(
                    Material.GRAY_BED,
                    ChatColor.GRAY + "" + ChatColor.BOLD + "★ HOME TEAM (Chưa có Team)",
                    Arrays.asList(
                            ChatColor.GRAY + "Dùng lệnh /team create để tạo team",
                            ChatColor.GRAY + "hoặc /team join để xin vào team!"
                    )
            ));
        }

        // 2. 14 HOMES CÁ NHÂN (Khóa = GRAY_BED)
        for (int i = 0; i < 14; i++) {
            int homeNum = i + 1;
            int slot = HOME_SLOTS[i];
            boolean unlocked = (homeNum == 1) || player.hasPermission("homegui.slot." + homeNum);

            if (!unlocked) {
                inv.setItem(slot, createItem(
                        Material.GRAY_BED,
                        ChatColor.GRAY + "" + ChatColor.BOLD + "🔒 HOME #" + homeNum + " (Đã khóa)",
                        Arrays.asList(
                                ChatColor.GRAY + "Bạn chưa mở khóa ô nhà này.",
                                ChatColor.YELLOW + "Yêu cầu quyền: " + ChatColor.WHITE + "homegui.slot." + homeNum
                        )
                ));
                continue;
            }

            Location loc = plugin.getHomeData().getHome(player.getUniqueId(), "home_" + homeNum);
            if (loc != null) {
                inv.setItem(slot, createItem(
                        Material.LIME_BED,
                        ChatColor.GREEN + "" + ChatColor.BOLD + "HOME #" + homeNum,
                        Arrays.asList(
                                ChatColor.GRAY + "Vị trí: " + ChatColor.WHITE + formatLoc(loc),
                                "",
                                ChatColor.GREEN + "▸ Chuột trái: Dịch chuyển về nhà",
                                ChatColor.RED + "▸ Chuột phải: Xóa nhà này"
                        )
                ));
            } else {
                inv.setItem(slot, createItem(
                        Material.WHITE_BED,
                        ChatColor.YELLOW + "" + ChatColor.BOLD + "HOME #" + homeNum + " (Trống)",
                        Arrays.asList(
                                ChatColor.GRAY + "Chưa có tọa độ nào được lưu.",
                                "",
                                ChatColor.YELLOW + "▸ Chuột trái: Đặt Home tại vị trí đứng"
                        )
                ));
            }
        }

        player.openInventory(inv);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!e.getView().getTitle().equals(TITLE)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player player)) return;

        int slot = e.getRawSlot();
        if (slot < 0 || slot >= 45) return;

        if (slot == TEAM_SLOT) {
            String teamName = plugin.getTeamData().getPlayerTeam(player.getUniqueId());
            if (teamName == null) {
                player.sendMessage(ChatColor.RED + "[TEAM] Bạn chưa có team! Hãy dùng /team create hoặc /team join.");
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
                return;
            }
            handleTeamHomeAction(player, teamName, e.isRightClick());
            return;
        }

        for (int i = 0; i < HOME_SLOTS.length; i++) {
            if (slot == HOME_SLOTS[i]) {
                int homeNum = i + 1;
                if (homeNum != 1 && !player.hasPermission("homegui.slot." + homeNum)) {
                    player.sendMessage(ChatColor.RED + "[HOME] Bạn cần nâng cấp Rank để mở khóa Home #" + homeNum + "!");
                    player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
                    return;
                }
                handleHomeAction(player, "home_" + homeNum, "Home #" + homeNum, e.isRightClick());
                return;
            }
        }
    }

    private void handleTeamHomeAction(Player player, String teamName, boolean isRightClick) {
        Location loc = plugin.getHomeData().getTeamHome(teamName);
        if (isRightClick) {
            if (loc != null) {
                plugin.getHomeData().deleteTeamHome(teamName);
                player.sendMessage(ChatColor.RED + "[TEAM] Đã xóa Home Team " + teamName + "!");
                player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 1f, 1f);
                open(player);
            }
            return;
        }
        if (loc != null) {
            player.closeInventory();
            player.teleport(loc);
            player.sendMessage(ChatColor.GREEN + "[TEAM] Đã dịch chuyển về Home Team!");
            player.playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1f);
        } else {
            plugin.getHomeData().setTeamHome(teamName, player.getLocation());
            player.sendMessage(ChatColor.GREEN + "[TEAM] Đã đặt Home Team tại vị trí của bạn!");
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
            open(player);
        }
    }

    private void handleHomeAction(Player player, String key, String displayName, boolean isRightClick) {
        Location loc = plugin.getHomeData().getHome(player.getUniqueId(), key);
        if (isRightClick) {
            if (loc != null) {
                plugin.getHomeData().deleteHome(player.getUniqueId(), key);
                player.sendMessage(ChatColor.RED + "[HOME] Đã xóa " + displayName + "!");
                player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 1f, 1f);
                open(player);
            }
            return;
        }
        if (loc != null) {
            player.closeInventory();
            player.teleport(loc);
            player.sendMessage(ChatColor.GREEN + "[HOME] Đã dịch chuyển về " + displayName + "!");
            player.playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1f);
        } else {
            plugin.getHomeData().setHome(player.getUniqueId(), key, player.getLocation());
            player.sendMessage(ChatColor.GREEN + "[HOME] Đã đặt " + displayName + " tại vị trí của bạn!");
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
            open(player);
        }
    }

    private String formatLoc(Location loc) {
        return loc.getWorld().getName() + " (" + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ() + ")";
    }

    static ItemStack createItem(Material mat, String name, List<String> lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            if (lore != null) meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }
}
