package com.novarig.auction;

import com.novarig.bootstrap.PluginConfigs;
import com.novarig.economy.Currency;
import com.novarig.economy.InsufficientFundsException;
import com.novarig.economy.LedgerReason;
import com.novarig.economy.LedgerService;
import com.novarig.notify.SystemNotify;
import com.novarig.resource.CustomItems;
import com.novarig.resource.ItemKeys;
import com.novarig.tutorial.TutorialService;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

public final class AuctionService {
    private final AuctionRepository repository;
    private final LedgerService ledger;
    private final PluginConfigs.AuctionSettings settings;
    private final CustomItems items;
    private final SystemNotify notify;
    private final TutorialService tutorial;
    private final com.novarig.store.PassService pass;

    public AuctionService(
            AuctionRepository repository,
            LedgerService ledger,
            PluginConfigs configs,
            CustomItems items,
            SystemNotify notify,
            TutorialService tutorial,
            com.novarig.store.PassService pass
    ) {
        this.repository = repository;
        this.ledger = ledger;
        this.settings = configs.auction();
        this.items = items;
        this.notify = notify;
        this.tutorial = tutorial;
        this.pass = pass;
    }

    public List<AuctionListing> list(int limit) {
        return repository.listActive(limit);
    }

    public boolean sellHeld(Player player, BigDecimal priceNova) {
        if (priceNova.compareTo(BigDecimal.ZERO) <= 0) {
            notify.warn(player, "Price must be > 0");
            return false;
        }
        int limit = settings.maxListingsPerPlayer() + pass.auctionSlotBonus(player.getUniqueId());
        if (repository.countActiveBySeller(player.getUniqueId()) >= limit) {
            notify.warn(player, "Listing limit reached (" + limit + ")");
            return false;
        }
        ItemStack hand = player.getInventory().getItemInMainHand();
        Optional<String> id = items.idOf(hand);
        if (id.isEmpty()) {
            notify.warn(player, "Hold a NovaRig item to list");
            return false;
        }
        int amount = hand.getAmount();
        String itemKey = id.get();
        player.getInventory().setItemInMainHand(null);
        AuctionListing listing = repository.insert(player.getUniqueId(), itemKey, amount, priceNova);
        notify.info(player, "Listed #" + listing.id() + " • " + amount + "× " + itemKey + " @ " + priceNova.toPlainString() + " NOVA");
        tutorial.onAuctionUse(player);
        return true;
    }

    public boolean buy(Player buyer, long listingId) {
        Optional<AuctionListing> opt = repository.findActive(listingId);
        if (opt.isEmpty()) {
            notify.warn(buyer, "Listing not found");
            return false;
        }
        AuctionListing listing = opt.get();
        if (listing.sellerId().equals(buyer.getUniqueId())) {
            notify.warn(buyer, "Cannot buy your own listing");
            return false;
        }
        BigDecimal price = listing.priceNova();
        BigDecimal fee = price.multiply(BigDecimal.valueOf(settings.feeRate())).setScale(8, RoundingMode.HALF_UP);
        BigDecimal sellerGain = price.subtract(fee);
        try {
            ledger.debit(buyer.getUniqueId(), Currency.NOVA, price, LedgerReason.AUCTION_BUY, "auction", String.valueOf(listing.id()));
        } catch (InsufficientFundsException e) {
            notify.warn(buyer, "Not enough NOVA");
            return false;
        }
        ledger.credit(listing.sellerId(), Currency.NOVA, sellerGain, LedgerReason.AUCTION_SELL, "auction", String.valueOf(listing.id()));
        // Server fee is burned (price - sellerGain); circulation shrinks without a receiver wallet.

        repository.deactivate(listing.id());
        ItemStack stack = stackFor(listing.itemKey(), listing.amount());
        buyer.getInventory().addItem(stack).forEach((idx, leftover) ->
                buyer.getWorld().dropItemNaturally(buyer.getLocation(), leftover));
        notify.info(buyer, "Purchased listing #" + listing.id());
        Player seller = Bukkit.getPlayer(listing.sellerId());
        if (seller != null) {
            notify.info(seller, "Sold #" + listing.id() + " • +" + sellerGain.toPlainString() + " NOVA (fee "
                    + fee.toPlainString() + ")");
        }
        tutorial.onAuctionUse(buyer);
        return true;
    }

    private ItemStack stackFor(String itemKey, int amount) {
        return switch (itemKey) {
            case ItemKeys.LUNAR_REGOLITH -> items.lunarRegolith(amount);
            case ItemKeys.STELLAR_QUARTZ -> items.stellarQuartz(amount);
            case ItemKeys.ISOTOPE_DUST -> items.isotopeDust(amount);
            case ItemKeys.PARTS_BASIC -> items.partsBasic(amount);
            case ItemKeys.ENERGY_CORE -> items.energyCore(amount);
            case ItemKeys.SOLAR_MK1 -> items.solarMk1(amount);
            case ItemKeys.SOLAR_MK1_PLUS -> items.solarMk1Plus(amount);
            case ItemKeys.QUANTUM_COLLECTOR -> items.quantumCollector(amount);
            case ItemKeys.FUSION_REACTOR -> items.fusionReactor(amount);
            case ItemKeys.DEUTERIUM_CELL -> items.deuteriumCell(amount);
            case ItemKeys.DARK_MATTER -> items.darkMatter(amount);
            case ItemKeys.RTG -> items.rtg(amount);
            case ItemKeys.CHUNK_LOADER -> items.chunkLoader(amount);
            case ItemKeys.PHOTON_SHARD -> items.photonShard(amount);
            case ItemKeys.COOLANT_CELL -> items.coolantCell(amount);
            case ItemKeys.GRAVITY_WELL -> items.gravityWell(amount);
            case ItemKeys.AUTO_DRILL -> items.autoDrill(amount);
            default -> new ItemStack(Material.STONE, amount);
        };
    }
}
