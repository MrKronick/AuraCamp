package com.mrkronick.auracamp.command;

import com.mrkronick.auracamp.AuraCamp;
import com.mrkronick.auracamp.config.LocaleManager;
import com.mrkronick.auracamp.manager.CampManager;
import com.mrkronick.auracamp.model.BlockKey;
import com.mrkronick.auracamp.model.CampfireData;
import com.mrkronick.auracamp.util.PlatformScheduler;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class CampCommand implements CommandExecutor, TabCompleter {

    private static final double NEARBY_DISTANCE = 5.0;

    private final AuraCamp plugin;

    public CampCommand(AuraCamp plugin) {
        this.plugin = plugin;
    }

    private LocaleManager lm() {
        return plugin.getLocaleManager();
    }

    private CampManager cm() {
        return plugin.getCampManager();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            lm().send(sender, "team.usage");
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);

        if (sub.equals("reload")) {
            if (!sender.hasPermission(CampManager.PERM_ADMIN)) {
                lm().send(sender, "no-permission");
                return true;
            }
            plugin.getConfigManager().reload();
            lm().load();
            lm().send(sender, "reload-success");
            return true;
        }

        if (!(sender instanceof Player player)) {
            lm().send(sender, "players-only");
            return true;
        }

        switch (sub) {
            case "accept" -> accept(player);
            case "deny" -> deny(player);
            case "team" -> team(player, args);
            default -> lm().send(player, "team.usage");
        }
        return true;
    }

    private void accept(Player player) {
        UUID id = player.getUniqueId();
        CampManager.Invite invite = cm().getInvite(id);
        if (invite == null) {
            lm().send(player, "team.no-invite");
            return;
        }
        CampfireData camp = cm().findById(invite.campId());
        if (camp == null) {
            cm().removeInvite(id);
            lm().send(player, "team.camp-expired");
            return;
        }
        if (camp.isMember(id)) {
            cm().removeInvite(id);
            lm().send(player, "team.already-in-team");
            return;
        }
        int max = cm().getMaxMembers(camp);
        if (camp.getMembers().size() >= max) {
            lm().send(player, "team.limit-reached", "max", String.valueOf(max));
            return;
        }

        camp.addMember(id);
        cm().saveCampData(camp);
        cm().removeInvite(id);
        lm().send(player, "team.invite-accepted");

        Player owner = camp.getOwner() == null ? null : Bukkit.getPlayer(camp.getOwner());
        if (owner != null) {
            PlatformScheduler.runForEntity(plugin, owner,
                    () -> lm().send(owner, "team.player-joined", "player", player.getName()));
        }
    }

    private void deny(Player player) {
        if (cm().getInvite(player.getUniqueId()) == null) {
            lm().send(player, "team.no-invite");
            return;
        }
        cm().removeInvite(player.getUniqueId());
        lm().send(player, "team.invite-denied");
    }

    private void team(Player player, String[] args) {
        CampfireData camp = findCampNear(player);
        if (camp == null) {
            lm().send(player, "team.not-standing-near");
            return;
        }
        String action = args.length < 2 ? "list" : args[1].toLowerCase(Locale.ROOT);

        switch (action) {
            case "list" -> list(player, camp);
            case "leave" -> leave(player, camp);
            case "add" -> add(player, camp, args);
            case "remove" -> remove(player, camp, args);
            default -> lm().send(player, "team.usage");
        }
    }

    private CampfireData findCampNear(Player player) {
        Block target = player.getTargetBlockExact(5);
        if (target != null) {
            CampfireData data = cm().getCamp(BlockKey.of(target));
            if (data != null) {
                return data;
            }
        }
        return cm().nearestCamp(player.getLocation(), NEARBY_DISTANCE);
    }

    private void list(Player player, CampfireData camp) {
        if (!cm().canAccess(player, camp)) {
            lm().send(player, "team.no-access");
            return;
        }
        lm().send(player, "team.list-header");
        for (UUID memberId : camp.getMembers()) {
            lm().send(player, "team.list-entry", "player", nameOf(memberId));
        }
    }

    private void leave(Player player, CampfireData camp) {
        UUID id = player.getUniqueId();
        if (!camp.isMember(id)) {
            lm().send(player, "team.not-in-team");
            return;
        }
        if (camp.isOwner(id)) {
            lm().send(player, "team.owner-cannot-leave");
            return;
        }
        camp.removeMember(id);
        cm().saveCampData(camp);
        lm().send(player, "team.left");
    }

    private void add(Player player, CampfireData camp, String[] args) {
        if (!requireManage(player, camp)) {
            return;
        }
        if (args.length < 3) {
            lm().send(player, "team.usage");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[2]);
        if (target == null || !player.canSee(target)) {
            lm().send(player, "team.player-not-found");
            return;
        }
        if (camp.isMember(target.getUniqueId())) {
            lm().send(player, "team.already-in-team");
            return;
        }
        int max = cm().getMaxMembers(camp);
        if (camp.getMembers().size() >= max) {
            lm().send(player, "team.limit-reached", "max", String.valueOf(max));
            return;
        }

        CampManager.Invite existing = cm().getInvite(target.getUniqueId());
        if (existing != null && !existing.campId().equals(camp.getCampId())) {
            lm().send(player, "team.invite-pending");
            return;
        }

        cm().addInvite(target.getUniqueId(), camp.getCampId(), player.getUniqueId());
        lm().send(player, "team.invite-sent", "player", target.getName());
        PlatformScheduler.runForEntity(plugin, target,
                () -> lm().send(target, "team.invite-received", "owner", player.getName()));
    }

    private void remove(Player player, CampfireData camp, String[] args) {
        if (!requireManage(player, camp)) {
            return;
        }
        if (args.length < 3) {
            lm().send(player, "team.usage");
            return;
        }
        String name = args[2];
        UUID targetId = null;
        for (UUID memberId : camp.getMembers()) {
            if (nameOf(memberId).equalsIgnoreCase(name)) {
                targetId = memberId;
                break;
            }
        }
        if (targetId == null) {
            lm().send(player, "team.not-in-team");
            return;
        }
        if (camp.isOwner(targetId)) {
            lm().send(player, "team.cannot-remove-owner");
            return;
        }
        camp.removeMember(targetId);
        cm().saveCampData(camp);
        lm().send(player, "team.removed", "player", nameOf(targetId));
    }

    private boolean requireManage(Player player, CampfireData camp) {
        if (cm().canManage(player, camp)) {
            return true;
        }
        lm().send(player, "team.not-owner");
        return false;
    }

    private String nameOf(UUID id) {
        OfflinePlayer op = Bukkit.getOfflinePlayer(id);
        String name = op.getName();
        return name != null ? name : id.toString().substring(0, 8);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> result = new ArrayList<>();
        if (args.length == 1) {
            addMatching(result, args[0], "team", "accept", "deny");
            if (sender.hasPermission(CampManager.PERM_ADMIN)) {
                addMatching(result, args[0], "reload");
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("team")) {
            addMatching(result, args[1], "list", "add", "remove", "leave");
        } else if (args.length == 3 && args[0].equalsIgnoreCase("team") && args[1].equalsIgnoreCase("add")) {
            for (Player online : Bukkit.getOnlinePlayers()) {

                if (sender instanceof Player viewer && !viewer.canSee(online)) {
                    continue;
                }
                addMatching(result, args[2], online.getName());
            }
        }
        return result;
    }

    private static void addMatching(List<String> out, String prefix, String... options) {
        String lower = prefix.toLowerCase(Locale.ROOT);
        for (String option : options) {
            if (option.toLowerCase(Locale.ROOT).startsWith(lower)) {
                out.add(option);
            }
        }
    }
}
