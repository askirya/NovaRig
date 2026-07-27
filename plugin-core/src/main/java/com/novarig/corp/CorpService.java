package com.novarig.corp;

import com.novarig.bootstrap.SeasonConfigs;
import com.novarig.economy.Currency;
import com.novarig.economy.InsufficientFundsException;
import com.novarig.economy.LedgerReason;
import com.novarig.economy.LedgerService;
import com.novarig.notify.SystemNotify;
import com.novarig.resource.CustomItems;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class CorpService {
    private final CorpRepository corps;
    private final LedgerService ledger;
    private final SeasonConfigs.CorpSettings settings;
    private final CustomItems items;
    private final SystemNotify notify;
    private final Map<UUID, Long> invites = new ConcurrentHashMap<>();

    public CorpService(
            CorpRepository corps,
            LedgerService ledger,
            SeasonConfigs.CorpSettings settings,
            CustomItems items,
            SystemNotify notify
    ) {
        this.corps = corps;
        this.ledger = ledger;
        this.settings = settings;
        this.items = items;
        this.notify = notify;
    }

    public Optional<Corporation> of(UUID playerId) {
        return corps.findByPlayer(playerId);
    }

    public boolean create(Player player, String name, String tag) {
        if (corps.findByPlayer(player.getUniqueId()).isPresent()) {
            notify.warn(player, "Already in a corporation");
            return false;
        }
        if (name == null || name.length() < 3 || name.length() > 24) {
            notify.warn(player, "Name 3–24 chars");
            return false;
        }
        if (tag == null || tag.length() < 2 || tag.length() > 6) {
            notify.warn(player, "Tag 2–6 chars");
            return false;
        }
        if (corps.findByTag(tag).isPresent()) {
            notify.warn(player, "Tag taken");
            return false;
        }
        try {
            ledger.debit(player.getUniqueId(), Currency.BNOVA, settings.createCostBnova(),
                    LedgerReason.OTHER, "corp", "create");
        } catch (InsufficientFundsException e) {
            notify.warn(player, "Need " + settings.createCostBnova().toPlainString() + " bNOVA");
            return false;
        }
        Corporation corp = corps.create(name, tag.toUpperCase(), player.getUniqueId());
        notify.info(player, "Corporation [" + corp.tag() + "] " + corp.name() + " founded");
        return true;
    }

    public boolean invite(Player owner, String targetName) {
        Optional<Corporation> opt = corps.findByPlayer(owner.getUniqueId());
        if (opt.isEmpty() || !opt.get().ownerId().equals(owner.getUniqueId())) {
            notify.warn(owner, "Only corp owner can invite");
            return false;
        }
        Player target = Bukkit.getPlayerExact(targetName);
        if (target == null) {
            notify.warn(owner, "Player offline");
            return false;
        }
        if (corps.findByPlayer(target.getUniqueId()).isPresent()) {
            notify.warn(owner, "Target already in a corp");
            return false;
        }
        if (corps.memberCount(opt.get().id()) >= settings.maxMembers()) {
            notify.warn(owner, "Corp full");
            return false;
        }
        invites.put(target.getUniqueId(), opt.get().id());
        notify.info(owner, "Invite sent to " + target.getName());
        notify.info(target, "Corp invite from [" + opt.get().tag() + "] — /corp join");
        return true;
    }

    public boolean join(Player player) {
        Long corpId = invites.remove(player.getUniqueId());
        if (corpId == null) {
            notify.warn(player, "No pending invite");
            return false;
        }
        if (corps.findByPlayer(player.getUniqueId()).isPresent()) {
            notify.warn(player, "Already in a corp");
            return false;
        }
        Optional<Corporation> corp = corps.findById(corpId);
        if (corp.isEmpty()) {
            notify.warn(player, "Corp gone");
            return false;
        }
        if (corps.memberCount(corpId) >= settings.maxMembers()) {
            notify.warn(player, "Corp full");
            return false;
        }
        corps.addMember(corpId, player.getUniqueId(), "MEMBER");
        notify.info(player, "Joined [" + corp.get().tag() + "] " + corp.get().name());
        broadcast(corpId, player.getName() + " joined the corp");
        return true;
    }

    public boolean leave(Player player) {
        Optional<Corporation> opt = corps.findByPlayer(player.getUniqueId());
        if (opt.isEmpty()) {
            notify.warn(player, "Not in a corp");
            return false;
        }
        if (opt.get().ownerId().equals(player.getUniqueId())) {
            notify.warn(player, "Owner cannot leave — transfer ownership later / disband TBD");
            return false;
        }
        corps.removeMember(player.getUniqueId());
        notify.info(player, "Left corporation");
        return true;
    }

    public boolean depositBank(Player player, BigDecimal amount) {
        Optional<Corporation> opt = corps.findByPlayer(player.getUniqueId());
        if (opt.isEmpty()) {
            notify.warn(player, "Not in a corp");
            return false;
        }
        try {
            ledger.debit(player.getUniqueId(), Currency.BNOVA, amount, LedgerReason.OTHER, "corp-bank", "deposit");
        } catch (InsufficientFundsException e) {
            notify.warn(player, "Not enough bNOVA");
            return false;
        }
        Corporation c = opt.get();
        BigDecimal next = c.bankBnova().add(amount);
        corps.setBank(c.id(), next);
        notify.info(player, "Deposited " + amount.toPlainString() + " bNOVA to corp bank");
        return true;
    }

    public boolean depositItem(Player player) {
        Optional<Corporation> opt = corps.findByPlayer(player.getUniqueId());
        if (opt.isEmpty()) {
            notify.warn(player, "Not in a corp");
            return false;
        }
        ItemStack hand = player.getInventory().getItemInMainHand();
        var id = items.idOf(hand);
        if (id.isEmpty()) {
            notify.warn(player, "Hold a NovaRig item");
            return false;
        }
        Map<String, Integer> wh = corps.warehouse(opt.get().id());
        if (!wh.containsKey(id.get()) && wh.size() >= settings.warehouseSlotCap()) {
            notify.warn(player, "Warehouse full");
            return false;
        }
        int amount = hand.getAmount();
        player.getInventory().setItemInMainHand(null);
        int have = wh.getOrDefault(id.get(), 0);
        corps.setWarehouseAmount(opt.get().id(), id.get(), have + amount);
        notify.info(player, "Stored " + amount + "× " + id.get() + " in corp warehouse");
        return true;
    }

    public boolean withdrawItem(Player player, String itemKey, int amount) {
        Optional<Corporation> opt = corps.findByPlayer(player.getUniqueId());
        if (opt.isEmpty()) {
            notify.warn(player, "Not in a corp");
            return false;
        }
        Map<String, Integer> wh = corps.warehouse(opt.get().id());
        int have = wh.getOrDefault(itemKey, 0);
        if (have < amount || amount <= 0) {
            notify.warn(player, "Not enough in warehouse");
            return false;
        }
        ItemStack stack = stackFor(itemKey, amount);
        if (stack == null) {
            notify.warn(player, "Unknown item");
            return false;
        }
        corps.setWarehouseAmount(opt.get().id(), itemKey, have - amount);
        player.getInventory().addItem(stack).forEach((i, left) ->
                player.getWorld().dropItemNaturally(player.getLocation(), left));
        notify.info(player, "Withdrew " + amount + "× " + itemKey);
        return true;
    }

    public void info(Player player) {
        Optional<Corporation> opt = corps.findByPlayer(player.getUniqueId());
        if (opt.isEmpty()) {
            notify.info(player, "Not in a corp — /corp create <name> <tag>");
            return;
        }
        Corporation c = opt.get();
        notify.info(player, "[" + c.tag() + "] " + c.name() + " lvl " + c.level()
                + " • members " + corps.memberCount(c.id())
                + " • bank " + c.bankBnova().toPlainString() + " bNOVA");
        Map<String, Integer> wh = corps.warehouse(c.id());
        if (wh.isEmpty()) {
            player.sendMessage("  Warehouse empty");
        } else {
            wh.forEach((k, v) -> player.sendMessage("  " + v + "× " + k));
        }
        player.sendMessage("  Perks: shared warehouse + bank (no emit boost)");
    }

    private void broadcast(long corpId, String message) {
        for (UUID id : corps.members(corpId)) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                notify.info(p, message);
            }
        }
    }

    private ItemStack stackFor(String itemKey, int amount) {
        return switch (itemKey) {
            case "lunar_regolith" -> items.lunarRegolith(amount);
            case "stellar_quartz" -> items.stellarQuartz(amount);
            case "isotope_dust" -> items.isotopeDust(amount);
            case "parts_basic" -> items.partsBasic(amount);
            case "deuterium_cell" -> items.deuteriumCell(amount);
            case "photon_shard" -> items.photonShard(amount);
            default -> null;
        };
    }
}
