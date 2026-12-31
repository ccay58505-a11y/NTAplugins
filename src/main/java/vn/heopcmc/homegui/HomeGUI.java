package vn.heopcmc.homegui;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

public class HomeGUI extends JavaPlugin {
    private static final String ONE_TIME_KEY = "22052011";
    private static final String UNLIMITED_KEY = "12082010";

    private HomeData homeData;
    private TeamData teamData;
    private HomeMenu homeMenu;
    private TeamMenu teamMenu;

    @Override
    public void onEnable() {
        File dataFolder = getDataFolder();
        if (!dataFolder.exists()) dataFolder.mkdirs();

        File activatedFile = new File(dataFolder, ".activated");
        File usedOneTimeFile = new File(dataFolder, ".used_22052011");
        File configFile = new File(dataFolder, "config.yml");

        // Nếu chưa kích hoạt trước đó -> kiểm tra key
        if (!activatedFile.exists()) {
            saveDefaultConfig();
            String key = getConfig().getString("license-key", "").trim();

            if (key.equals(UNLIMITED_KEY)) {
                // Key vô hạn lần -> luôn cho phép và xóa config.yml để ẩn key
                markActivated(activatedFile, "UNLIMITED");
                if (configFile.exists()) configFile.delete();
                getLogger().info("[NTAplugins] Kich hoat thanh cong (Key vo han)! Da xoa config.yml.");
            } else if (key.equals(ONE_TIME_KEY)) {
                // Key 1 lần -> kiểm tra đã từng dùng trên máy chủ này chưa
                if (usedOneTimeFile.exists()) {
                    getLogger().severe("=========================================");
                    getLogger().severe(" [NTAplugins] KEY 1 LAN DA DUOC SU DUNG!");
                    getLogger().severe(" Vui long dung key khac hoac key vo han.");
                    getLogger().severe("=========================================");
                    getServer().getPluginManager().disablePlugin(this);
                    return;
                }
                markActivated(usedOneTimeFile, "USED");
                markActivated(activatedFile, "ONE_TIME");
                if (configFile.exists()) configFile.delete();
                getLogger().info("[NTAplugins] Kich hoat thanh cong (Key 1 lan)! Da xoa config.yml.");
            } else {
                getLogger().severe("=========================================");
                getLogger().severe(" [NTAplugins] KEY KHONG HOP LE HOAC TRONG!");
                getLogger().severe(" Vui long nhap dung key trong config.yml");
                getLogger().severe("=========================================");
                getServer().getPluginManager().disablePlugin(this);
                return;
            }
        }

        this.homeData = new HomeData(this);
        this.teamData = new TeamData(this);
        this.homeMenu = new HomeMenu(this);
        this.teamMenu = new TeamMenu(this);

        getServer().getPluginManager().registerEvents(homeMenu, this);
        getServer().getPluginManager().registerEvents(teamMenu, this);
        getLogger().info("NTAplugins da bat thanh cong!");
    }

    private void markActivated(File file, String content) {
        try {
            Files.writeString(file.toPath(), content);
        } catch (IOException e) {
            e.printStackTrace();
        }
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
