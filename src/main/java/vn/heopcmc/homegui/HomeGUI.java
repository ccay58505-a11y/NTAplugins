package vn.heopcmc.homegui;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

public class HomeGUI extends JavaPlugin {
    // Danh sách các key hợp lệ bạn muốn cấp (đổi hoặc thêm tùy ý)
    private static final List<String> VALID_KEYS = List.of(
            "NTA-2027-KEY1",
            "HEOPC-VIP-999"
    );

    private HomeData homeData;
    private TeamData teamData;
    private HomeMenu homeMenu;
    private TeamMenu teamMenu;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        String key = getConfig().getString("license-key", "");

        if (!VALID_KEYS.contains(key)) {
            getLogger().severe("=========================================");
            getLogger().severe(" [NTAplugins] KEY KHONG HOP LE HOAC TRONG!");
            getLogger().severe(" Vui long nhap dung key trong config.yml");
            getLogger().severe("=========================================");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        this.homeData = new HomeData(this);
        this.teamData = new TeamData(this);
        this.homeMenu = new HomeMenu(this);
        this.teamMenu = new TeamMenu(this);

        getServer().getPluginManager().registerEvents(homeMenu, this);
        getServer().getPluginManager().registerEvents(teamMenu, this);
        getLogger().info("NTAplugins da xac thuc key va bat thanh cong!");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Chi nguoi choi moi dung duoc lenh nay!");
            return true;
        }

        String cmd = command.getName().toLowerCase();
        if (cmd.equals("homes")) {
            homeMenu.open(player);
            return true;
        }

        if (cmd.equals("teams")) {
            if (args.length == 0) {
                teamMenu.openMain(player);
                return true;
            }
            switch (args[0].toLowerCase()) {
                case "create" -> teamMenu.openCreate(player);
                case "invite" -> teamMenu.openInvite(player);
                case "join" -> teamMenu.openJoinMenu(player);
                case "acceptreq" -> {
                    if (args.length < 2) return true;
                    String teamName = teamData.getPlayerTeam(player.getUniqueId());
                    if (teamName == null || !player.getUniqueId().equals(teamData.getTeamOwner(teamName))) {
                        player.sendMessage(ChatColor.RED + "[TEAM] Bạn không phải chủ team!");
                        return true;
                    }
                    Player req = Bukkit.getPlayerExact(args[1]);
                    if (req == null || !teamData.hasJoinRequest(teamName, req.getUniqueId())) {
                        player.sendMessage(ChatColor.RED + "[TEAM] Yêu cầu không tồn tại hoặc người chơi đã thoát!");
                        return true;
                    }
                    teamData.removeJoinRequest(teamName, req.getUniqueId());
                    teamData.addMember(teamName, req.getUniqueId());
                    player.sendMessage(ChatColor.GREEN + "[TEAM] Đã chấp nhận " + req.getName() + " vào team!");
                    req.sendMessage(ChatColor.GREEN + "[TEAM] Bạn đã được chấp nhận vào team " + teamName + "!");
                }
                default -> teamMenu.openMain(player);
            }
            return true;
        }
        return true;
    }

    public HomeData getHomeData() {
        return homeData;
    }

    public TeamData getTeamData() {
        return teamData;
    }
}
