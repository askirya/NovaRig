package com.novarig.auction;

import com.novarig.economy.Currency;
import com.novarig.economy.InsufficientFundsException;
import com.novarig.economy.LedgerReason;
import com.novarig.economy.LedgerService;
import com.novarig.notify.SystemNotify;
import com.novarig.resource.CustomItems;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

/**
 * Buy-order escrow: buyer locks NOVA; seller fulfills from hand.
 */
public final class EscrowService {
    private final LedgerService ledger;
    private final CustomItems items;
    private final SystemNotify notify;
    private final InMemoryBuyOrderRepository memory;
    private final PostgresBuyOrderRepository postgres;

    public EscrowService(LedgerService ledger, CustomItems items, SystemNotify notify, DataSource dataSourceOrNull) {
        this.ledger = ledger;
        this.items = items;
        this.notify = notify;
        if (dataSourceOrNull == null) {
            this.memory = new InMemoryBuyOrderRepository();
            this.postgres = null;
        } else {
            this.memory = null;
            this.postgres = new PostgresBuyOrderRepository(dataSourceOrNull);
        }
    }

    public List<BuyOrder> list(int limit) {
        return memory != null ? memory.listActive(limit) : postgres.listActive(limit);
    }

    public boolean createBuyOrder(Player buyer, String itemKey, int amount, BigDecimal pricePerUnit) {
        if (amount <= 0 || pricePerUnit.compareTo(BigDecimal.ZERO) <= 0) {
            notify.warn(buyer, "Invalid order");
            return false;
        }
        BigDecimal escrow = pricePerUnit.multiply(BigDecimal.valueOf(amount)).setScale(8, RoundingMode.HALF_UP);
        try {
            ledger.debit(buyer.getUniqueId(), Currency.NOVA, escrow, LedgerReason.OTHER, "escrow", "buy-order");
        } catch (InsufficientFundsException e) {
            notify.warn(buyer, "Need " + escrow.toPlainString() + " NOVA in escrow");
            return false;
        }
        BuyOrder order = memory != null
                ? memory.insert(buyer.getUniqueId(), itemKey, amount, pricePerUnit, escrow)
                : postgres.insert(buyer.getUniqueId(), itemKey, amount, pricePerUnit, escrow);
        notify.info(buyer, "Buy order #" + order.id() + " • " + amount + "× " + itemKey
                + " @ " + pricePerUnit.toPlainString() + " (escrow locked)");
        return true;
    }

    public boolean fulfill(Player seller, long orderId) {
        Optional<BuyOrder> opt = memory != null ? memory.findActive(orderId) : postgres.findActive(orderId);
        if (opt.isEmpty()) {
            notify.warn(seller, "Order not found");
            return false;
        }
        BuyOrder order = opt.get();
        if (order.buyerId().equals(seller.getUniqueId())) {
            notify.warn(seller, "Cannot fill your own order");
            return false;
        }
        ItemStack hand = seller.getInventory().getItemInMainHand();
        if (!items.is(hand, order.itemKey())) {
            notify.warn(seller, "Hold " + order.itemKey());
            return false;
        }
        int give = Math.min(hand.getAmount(), order.remaining());
        if (give <= 0) {
            notify.warn(seller, "Order already filled");
            return false;
        }
        hand.setAmount(hand.getAmount() - give);
        if (hand.getAmount() <= 0) {
            seller.getInventory().setItemInMainHand(null);
        }
        BigDecimal pay = order.pricePerUnit().multiply(BigDecimal.valueOf(give)).setScale(8, RoundingMode.HALF_UP);
        ledger.credit(seller.getUniqueId(), Currency.NOVA, pay, LedgerReason.AUCTION_SELL, "escrow", String.valueOf(order.id()));

        ItemStack toBuyer = stack(order.itemKey(), give);
        Player buyer = Bukkit.getPlayer(order.buyerId());
        if (buyer != null && toBuyer != null) {
            buyer.getInventory().addItem(toBuyer).forEach((i, left) ->
                    buyer.getWorld().dropItemNaturally(buyer.getLocation(), left));
            notify.info(buyer, "Buy order #" + order.id() + " filled +" + give + "× " + order.itemKey());
        }

        int filled = order.filled() + give;
        boolean active = filled < order.amount();
        BigDecimal escrowLeft = order.escrowNova().subtract(pay).max(BigDecimal.ZERO);
        if (memory != null) {
            memory.updateFilled(order.id(), filled, active, escrowLeft);
        } else {
            postgres.updateFilled(order.id(), filled, active, escrowLeft);
        }
        if (!active && escrowLeft.compareTo(BigDecimal.ZERO) > 0) {
            ledger.credit(order.buyerId(), Currency.NOVA, escrowLeft, LedgerReason.OTHER, "escrow", "refund");
        }
        notify.info(seller, "Sold " + give + "× to order #" + order.id() + " • +" + pay.toPlainString() + " NOVA");
        return true;
    }

    private ItemStack stack(String key, int amount) {
        return switch (key) {
            case "lunar_regolith" -> items.lunarRegolith(amount);
            case "stellar_quartz" -> items.stellarQuartz(amount);
            case "isotope_dust" -> items.isotopeDust(amount);
            case "parts_basic" -> items.partsBasic(amount);
            case "deuterium_cell" -> items.deuteriumCell(amount);
            case "photon_shard" -> items.photonShard(amount);
            case "coolant_cell" -> items.coolantCell(amount);
            default -> null;
        };
    }
}
