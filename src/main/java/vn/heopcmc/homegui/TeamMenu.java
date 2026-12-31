package vn.heopcmc.homegui;

import me.clip.placeholderapi.PlaceholderAPI;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.*;

public class TeamMenu implements Listener {
    private static final String TITLE_MAIN = ChatColor.DARK_AQUA + "" + ChatColor.BOLD + "QUẢN LÝ TEAM";
    private static final String TITLE_CREATE = ChatColor.GREEN + "" + ChatColor.BOLD + "TẠO TEAM MỚI";
    private static final String TITLE_INVITE = ChatColor.YELLOW + "" + ChatColor.BOLD + "MỜI NGƯỜI CHƠI";
    private static final String TITLE_KICK = ChatColor.RED + "" + ChatColor.BOLD + "ĐUỔI THÀNH VIÊN";
    private static final String TITLE_JOIN_MENU = ChatColor.AQUA + "" + ChatColor.BOLD + "THAM GIA TEAM";
    private static final String TITLE_ALL_TEAMS = ChatColor.GOLD + "" + ChatColor.BOLD + "DANH SÁCH TEAM";
    private static final String TITLE_MY_INVITES = ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + "LỜI MỜI VÀO TEAM";

    private final HomeGUI plugin;
    private final Set<UUID> waitingTeamName = new HashSet<>();
    private final Set<UUID> inMainMenu = new HashSet<>();

    public TeamMenu(HomeGUI plugin) {
        this.plugin = plugin;
    }

    // 1. GUI /teams hoặc /team (dùng texture team_menu_bg từ ItemsAdder qua PlaceholderAPI)
    public void openMain(Player player) {
        String teamName = plugin.getTeamData().getPlayerTeam(player.getUniqueId());

        String rawTitle = "§f%img_offset_-2%%img_team_menu_bg%";
        String title = Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")
                ? PlaceholderAPI.setPlaceholders(player, rawTitle)
                : TITLE_MAIN;

        Inventory inv = Bukkit.createInventory(null, 27, title);

        if (teamName != null) {
            boolean isOwner = player.getUniqueId().equals(plugin.getTeamData().getTeamOwner(teamName));
            inv.setItem(4, HomeMenu.createItem(Material.NETHER_STAR,
                    ChatColor.AQUA + "" + ChatColor.BOLD + "TEAM: " + teamName,
                    Arrays.asList(
                            ChatColor.GRAY + "Số thành viên: " + ChatColor.WHITE + plugin.getTeamData().getMembers(teamName).size(),
                            ChatColor.GRAY + "Vai trò: " + (isOwner ? ChatColor.GOLD + "Chủ Team" : ChatColor.GREEN + "Thành viên")
                    )));

            inv.setItem(11, HomeMenu.createItem(Material.EMERALD,
                    ChatColor.GREEN + "" + ChatColor.BOLD + "MỜI NGƯỜI CHƠI",
                    List.of(ChatColor.GRAY + "Bấm để mở danh sách người chưa có team")));

            inv.setItem(13, HomeMenu.createItem(Material.IRON_AXE,
                    ChatColor.RED + "" + ChatColor.BOLD + "ĐUỔI THÀNH VIÊN",
                    List.of(ChatColor.GRAY + (isOwner ? "Bấm để đuổi thành viên khỏi team" : "Chỉ chủ team mới dùng được"))));

            inv.setItem(15, HomeMenu.createItem(Material.BARRIER,
                    ChatColor.DARK_RED + "" + ChatColor.BOLD + (isOwner ? "GIẢI TÁN / THOÁT TEAM" : "THOÁT TEAM"),
                    List.of(ChatColor.GRAY + "Bấm để rời khỏi team " + teamName)));
        } else {
            // Để trống slot 11 và 14 để lộ ảnh nền + và phong thư
            inv.setItem(11, null);
            inv.setItem(14, null);
        }

        player.openInventory(inv);
        inMainMenu.add(player.getUniqueId());
    }

    // 2. GUI /team create
    public void openCreate(Player player) {
        if (plugin.getTeamData().getPlayerTeam(player.getUniqueId()) != null) {
            player.sendMessage(ChatColor.RED + "[TEAM] Bạn đã có team rồi, không thể tạo team mới!");
            return;
        }
        Inventory inv = Bukkit.createInventory(null, 27, TITLE_CREATE);
        fillGlass(inv, 27);
        inv.setItem(13, HomeMenu.createItem(Material.NAME_TAG,
                ChatColor.GREEN + "" + ChatColor.BOLD + "NHẤN ĐỂ NHẬP TÊN TEAM",
                Arrays.asList(
                        ChatColor.GRAY + "Sau khi nhấn, hãy gõ tên team",
                        ChatColor.GRAY + "vào ô chat để hoàn tất tạo team!"
                )));
        player.openInventory(inv);
    }

    // 3. GUI /team invite
    public void openInvite(Player player) {
        String teamName = plugin.getTeamData().getPlayerTeam(player.getUniqueId());
        if (teamName == null) {
            player.sendMessage(ChatColor.RED + "[TEAM] Bạn chưa có team!");
            return;
        }
        Inventory inv = Bukkit.createInventory(null, 54, TITLE_INVITE);
        int slot = 0;
        for (Player target : Bukkit.getOnlinePlayers()) {
            if (target.getUniqueId().equals(player.getUniqueId())) continue;
            if (plugin.getTeamData().getPlayerTeam(target.getUniqueId()) != null) continue;
            if (slot >= 54) break;

            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            if (meta != null) {
                meta.setOwningPlayer(target);
                meta.setDisplayName(ChatColor.YELLOW + "" + ChatColor.BOLD + target.getName());
                meta.setLore(List.of(ChatColor.GREEN + "▸ Bấm để gửi lời mời vào team " + teamName));
                head.setItemMeta(meta);
            }
            inv.setItem(slot++, head);
        }
        player.openInventory(inv);
    }

    // 4. GUI đuổi thành viên
    public void openKick(Player player) {
        String teamName = plugin.getTeamData().getPlayerTeam(player.getUniqueId());
        if (teamName == null) return;
        UUID owner = plugin.getTeamData().getTeamOwner(teamName);
        if (!player.getUniqueId().equals(owner)) {
            player.sendMessage(ChatColor.RED + "[TEAM] Chỉ chủ team mới có quyền đuổi thành viên!");
            return;
        }
        Inventory inv = Bukkit.createInventory(null, 54, TITLE_KICK);
        int slot = 0;
        for (UUID memberId : plugin.getTeamData().getMembers(teamName)) {
            if (memberId.equals(owner)) continue;
            if (slot >= 54) break;
            OfflinePlayer off = Bukkit.getOfflinePlayer(memberId);
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            if (meta != null) {
                meta.setOwningPlayer(off);
                meta.setDisplayName(ChatColor.RED + "" + ChatColor.BOLD + (off.getName() != null ? off.getName() : memberId.toString()));
                meta.setLore(List.of(ChatColor.DARK_RED + "▸ Bấm để đuổi khỏi team"));
                head.setItemMeta(meta);
            }
            inv.setItem(slot++, head);
        }
        player.openInventory(inv);
    }

    // 5. GUI /team join
    public void openJoinMenu(Player player) {
        if (plugin.getTeamData().getPlayerTeam(player.getUniqueId()) != null) {
            player.sendMessage(ChatColor.RED + "[TEAM] Bạn đã có team rồi!");
            return;
        }
        Inventory inv = Bukkit.createInventory(null, 27, TITLE_JOIN_MENU);
        fillGlass(inv, 27);
        inv.setItem(11, HomeMenu.createItem(Material.BOOK,
                ChatColor.GOLD + "" + ChatColor.BOLD + "1. DANH SÁCH TẤT CẢ TEAM",
                List.of(ChatColor.GRAY + "Bấm để xem và xin vào team")));
        inv.setItem(15, HomeMenu.createItem(Material.PAPER,
                ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + "2. LỜI MỜI VÀO TEAM",
                List.of(ChatColor.GRAY + "Xem các team đang mời bạn (" + plugin.getTeamData().getInvites(player.getUniqueId()).size() + ")")));
        player.openInventory(inv);
    }

    private void openAllTeams(Player player) {
        Inventory inv = Bukkit.createInventory(null, 54, TITLE_ALL_TEAMS);
        int slot = 0;
        for (String teamName : plugin.getTeamData().getAllTeams()) {
            if (slot >= 54) break;
            UUID ownerId = plugin.getTeamData().getTeamOwner(teamName);
            String ownerName = ownerId != null ? Bukkit.getOfflinePlayer(ownerId).getName() : "Không rõ";
            inv.setItem(slot++, HomeMenu.createItem(Material.SHIELD,
                    ChatColor.GOLD + "" + ChatColor.BOLD + teamName,
                    Arrays.asList(
                            ChatColor.GRAY + "Chủ team: " + ChatColor.WHITE + ownerName,
                            ChatColor.GRAY + "Thành viên: " + ChatColor.WHITE + plugin.getTeamData().getMembers(teamName).size(),
                            "",
                            ChatColor.GREEN + "▸ Bấm để xin vào team này"
                    )));
        }
        player.openInventory(inv);
    }

    private void openMyInvites(Player player) {
        Inventory inv = Bukkit.createInventory(null, 54, TITLE_MY_INVITES);
        int slot = 0;
        for (String teamName : plugin.getTeamData().getInvites(player.getUniqueId())) {
            if (!plugin.getTeamData().teamExists(teamName)) continue;
            if (slot >= 54) break;
            inv.setItem(slot++, HomeMenu.createItem(Material.EMERALD_BLOCK,
                    ChatColor.GREEN + "" + ChatColor.BOLD + teamName,
                    List.of(ChatColor.YELLOW + "▸ Bấm để đồng ý gia nhập team này")));
        }
        player.openInventory(inv);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent e) {
        inMainMenu.remove(e.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        UUID uuid = e.getPlayer().getUniqueId();
        inMainMenu.remove(uuid);
        waitingTeamName.remove(uuid);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player player)) return;
        String title = e.getView().getTitle();
        ItemStack clicked = e.getCurrentItem();

        if (inMainMenu.contains(player.getUniqueId())) {
            e.setCancelled(true);
            String teamName = plugin.getTeamData().getPlayerTeam(player.getUniqueId());
            if (teamName != null) {
                if (clicked == null || clicked.getType() == Material.AIR) return;
                if (e.getRawSlot() == 11) openInvite(player);
                else if (e.getRawSlot() == 13) openKick(player);
                else if (e.getRawSlot() == 15) {
                    plugin.getTeamData().removeMember(teamName, player.getUniqueId());
                    player.closeInventory();
                    player.sendMessage(ChatColor.YELLOW + "[TEAM] Bạn đã rời khỏi team " + teamName + "!");
                }
            } else {
                if (e.getRawSlot() == 11) openCreate(player);
                else if (e.getRawSlot() == 14) openJoinMenu(player);
            }
            return;
        }

        if (title.equals(TITLE_CREATE)) {
            e.setCancelled(true);
            if (e.getRawSlot() == 13) {
                player.closeInventory();
                waitingTeamName.add(player.getUniqueId());
                player.sendMessage(ChatColor.GREEN + "[TEAM] Hãy nhập tên team bạn muốn tạo vào ô chat (hoặc gõ 'huy' để hủy):");
            }
            return;
        }

        if (title.equals(TITLE_INVITE)) {
            e.setCancelled(true);
            if (clicked == null || clicked.getType() != Material.PLAYER_HEAD) return;
            ItemMeta meta = clicked.getItemMeta();
            if (meta == null) return;
            String targetName = ChatColor.stripColor(meta.getDisplayName());
            Player target = Bukkit.getPlayerExact(targetName);
            String teamName = plugin.getTeamData().getPlayerTeam(player.getUniqueId());
            if (target != null && teamName != null) {
                plugin.getTeamData().addInvite(target.getUniqueId(), teamName);
                player.sendMessage(ChatColor.GREEN + "[TEAM] Đã gửi lời mời tới " + target.getName() + "!");
                target.sendMessage(ChatColor.AQUA + "[TEAM] Team " + teamName + " đã mời bạn gia nhập! Gõ /team join để xem lời mời.");
                target.playSound(target.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1f);
            }
            player.closeInventory();
            return;
        }

        if (title.equals(TITLE_KICK)) {
            e.setCancelled(true);
            if (clicked == null || clicked.getType() != Material.PLAYER_HEAD) return;
            ItemMeta meta = clicked.getItemMeta();
            if (meta == null) return;
            String targetName = ChatColor.stripColor(meta.getDisplayName());
            String teamName = plugin.getTeamData().getPlayerTeam(player.getUniqueId());
            if (teamName != null) {
                for (UUID memberId : plugin.getTeamData().getMembers(teamName)) {
                    OfflinePlayer off = Bukkit.getOfflinePlayer(memberId);
                    if (targetName.equals(off.getName())) {
                        plugin.getTeamData().removeMember(teamName, memberId);
                        player.sendMessage(ChatColor.RED + "[TEAM] Đã đuổi " + targetName + " khỏi team!");
                        if (off.isOnline() && off.getPlayer() != null) {
                            off.getPlayer().sendMessage(ChatColor.RED + "[TEAM] Bạn đã bị đuổi khỏi team " + teamName + "!");
                        }
                        openKick(player);
                        return;
                    }
                }
            }
            return;
        }

        if (title.equals(TITLE_JOIN_MENU)) {
            e.setCancelled(true);
            if (e.getRawSlot() == 11) openAllTeams(player);
            else if (e.getRawSlot() == 15) openMyInvites(player);
            return;
        }

        if (title.equals(TITLE_ALL_TEAMS)) {
            e.setCancelled(true);
            if (clicked == null || clicked.getType() != Material.SHIELD) return;
            ItemMeta meta = clicked.getItemMeta();
            if (meta == null) return;
            String teamName = ChatColor.stripColor(meta.getDisplayName());
            UUID ownerId = plugin.getTeamData().getTeamOwner(teamName);
            plugin.getTeamData().addJoinRequest(teamName, player.getUniqueId());
            player.sendMessage(ChatColor.GREEN + "[TEAM] Đã gửi yêu cầu xin vào team " + teamName + "!");
            player.closeInventory();

            if (ownerId != null) {
                Player owner = Bukkit.getPlayer(ownerId);
                if (owner != null) {
                    TextComponent msg = new TextComponent(ChatColor.AQUA + "[TEAM] " + player.getName() + " muốn xin vào team " + teamName + "! ");
                    TextComponent accept = new TextComponent(ChatColor.GREEN + "" + ChatColor.BOLD + "[XÁC NHẬN]");
                    accept.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/team acceptreq " + player.getName()));
                    msg.addExtra(accept);
                    owner.spigot().sendMessage(msg);
                    owner.playSound(owner.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1f);
                }
            }
            return;
        }

        if (title.equals(TITLE_MY_INVITES)) {
            e.setCancelled(true);
            if (clicked == null || clicked.getType() != Material.EMERALD_BLOCK) return;
            ItemMeta meta = clicked.getItemMeta();
            if (meta == null) return;
            String teamName = ChatColor.stripColor(meta.getDisplayName());
            if (plugin.getTeamData().teamExists(teamName)) {
                plugin.getTeamData().addMember(teamName, player.getUniqueId());
                player.sendMessage(ChatColor.GREEN + "[TEAM] Bạn đã gia nhập team " + teamName + "!");
                player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
            }
            player.closeInventory();
        }
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent e) {
        Player player = e.getPlayer();
        if (!waitingTeamName.remove(player.getUniqueId())) return;
        e.setCancelled(true);

        String name = e.getMessage().trim();
        if (name.equalsIgnoreCase("huy")) {
            player.sendMessage(ChatColor.YELLOW + "[TEAM] Đã hủy tạo team.");
            return;
        }
        if (name.contains(" ") || name.length() < 2 || name.length() > 16) {
            player.sendMessage(ChatColor.RED + "[TEAM] Tên team không được có dấu cách và dài từ 2-16 ký tự!");
            return;
        }

        Bukkit.getScheduler().runTask(plugin, () -> {
            if (plugin.getTeamData().createTeam(name, player.getUniqueId())) {
                player.sendMessage(ChatColor.GREEN + "[TEAM] Tạo team " + name + " thành công!");
                player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
            } else {
                player.sendMessage(ChatColor.RED + "[TEAM] Tên team đã tồn tại hoặc bạn đã có team!");
            }
        });
    }

    private void fillGlass(Inventory inv, int size) {
        ItemStack glass = HomeMenu.createItem(Material.GRAY_STAINED_GLASS_PANE, " ", null);
        for (int i = 0; i < size; i++) inv.setItem(i, glass);
    }
}
