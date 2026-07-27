package com.novarig.auction;

import com.novarig.economy.Currency;
import com.novarig.economy.LedgerReason;
import com.novarig.economy.LedgerService;
import com.novarig.notify.SystemNotify;
import com.novarig.resource.CustomItems;
import com.novarig.resource.ItemKeys;
import com.novarig.tutorial.TutorialService;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.math.BigDecimal;

public final class NpcCommand implements CommandExecutor {
    private final NpcExchangeService npc;
    private final CustomItems items;
    private final LedgerService ledger;
    private final SystemNotify notify;
    private final TutorialService tutorial;

    public NpcCommand(
            NpcExchangeService npc,
            CustomItems items,
            LedgerService ledger,
            SystemNotify notify,
            TutorialService tutorial
    ) {
        this.npc = npc;
        this.items = items;
        this.ledger = ledger;
        this.notify = notify;
        this.tutorial = tutorial;
    }

    @Override
    public boolean onCommand(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String[] args
    ) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Players only");
            return true;
        }
        int remaining = npc.remaining(player.getUniqueId());
        if (args.length == 0 || args[0].equalsIgnoreCase("info")) {
            notify.info(player, "NPC Exchange • 1 Regolith = "
                    + npc.pricePerRegolith().toPlainString() + " NOVA • remaining today: " + remaining);
            return true;
        }
        if (!args[0].equalsIgnoreCase("sell")) {
            notify.info(player, "Usage: /npc info|sell");
            return true;
        }
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (!items.is(hand, ItemKeys.LUNAR_REGOLITH)) {
            notify.warn(player, "Hold Lunar Regolith");
            return true;
        }
        int want = hand.getAmount();
        int can = npc.consume(player.getUniqueId(), want);
        if (can <= 0) {
            notify.warn(player, "Daily NPC limit reached");
            return true;
        }
        hand.setAmount(want - can);
        if (hand.getAmount() <= 0) {
            player.getInventory().setItemInMainHand(null);
        }
        BigDecimal payout = npc.pricePerRegolith().multiply(BigDecimal.valueOf(can));
        ledger.credit(player.getUniqueId(), Currency.NOVA, payout, LedgerReason.NPC_EXCHANGE, "npc", "regolith");
        notify.info(player, "NPC bought " + can + " regolith • +" + payout.toPlainString() + " NOVA");
        tutorial.onAuctionUse(player);
        return true;
    }
}
