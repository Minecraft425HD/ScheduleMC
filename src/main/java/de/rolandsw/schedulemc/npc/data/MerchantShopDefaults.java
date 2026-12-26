package de.rolandsw.schedulemc.npc.data;

import de.rolandsw.schedulemc.vehicle.VehicleRegistry;
import de.rolandsw.schedulemc.vehicle.VehicleType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Definiert Standard-Shop-Items für jede Verkäufer-Kategorie und Service-Kategorie
 */
public class MerchantShopDefaults {

    /**
     * Fügt Standard-Items zum Shop hinzu basierend auf der Kategorie
     */
    public static void setupShopItems(NPCData npcData, MerchantCategory category) {
        ShopInventory shop = npcData.getShopData().getBuyShop();

        switch (category) {
            case HARDWARE_STORE:
                setupHardwareStoreShop(shop);
                break;
            case WEAPONS_DEALER:
                setupWeaponsDealerShop(shop);
                break;
            case GAS_STATION:
                setupGasStationShop(shop);
                break;
            case GROCERY:
                setupGroceryShop(shop);
                break;
            case STAFF_MANAGEMENT:
                setupStaffManagementShop(shop);
                break;
            case ILLEGAL_DEALER:
                setupIllegalDealerShop(shop);
                break;
            case CAR_DEALER:
                setupCarDealerShop(shop);
                break;
            case ANIMAL_DEALER:
                setupAnimalDealerShop(shop);
                break;
            default:
                break;
        }
    }

    /**
     * Fügt Standard-Items zum Shop hinzu basierend auf der Service-Kategorie
     */
    public static void setupServiceShopItems(NPCData npcData, ServiceCategory category) {
        ShopInventory shop = npcData.getShopData().getBuyShop();

        switch (category) {
            case TOWING_SERVICE:
                setupTowingServiceShop(shop);
                break;
            case ROADSIDE_ASSISTANCE:
                setupRoadsideAssistanceShop(shop);
                break;
            case TAXI:
                setupTaxiShop(shop);
                break;
            case EMERGENCY_SERVICE:
                setupEmergencyServiceShop(shop);
                break;
            default:
                break;
        }
    }

    private static void setupHardwareStoreShop(ShopInventory shop) {
        // Baumaterialien - ALLE als Lager-Items (unlimited=false)
        shop.addEntry(new ShopEntry(new ItemStack(Items.OAK_PLANKS, 16), 50, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.STONE, 32), 30, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.GLASS, 16), 40, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.IRON_INGOT, 8), 100, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.REDSTONE, 16), 80, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.GLOWSTONE, 8), 60, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.LADDER, 8), 25, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.TORCH, 32), 20, false, 0));
        // Fuer eigene Laeden und Lieferungen
        shop.addEntry(new ShopEntry(new ItemStack(
                de.rolandsw.schedulemc.warehouse.WarehouseBlocks.WAREHOUSE_ITEM.get()), 750, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(
                de.rolandsw.schedulemc.items.ModItems.DELIVERY_SPOT_MARKER.get()), 50, false, 0));
    }

    private static void setupWeaponsDealerShop(ShopInventory shop) {
        // Waffen & Rüstung - ALLE als Lager-Items (unlimited=false)
        shop.addEntry(new ShopEntry(new ItemStack(Items.IRON_SWORD, 1), 150, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.IRON_AXE, 1), 140, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.BOW, 1), 120, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.ARROW, 64), 50, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.IRON_HELMET, 1), 100, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.IRON_CHESTPLATE, 1), 160, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.IRON_LEGGINGS, 1), 140, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.IRON_BOOTS, 1), 80, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.SHIELD, 1), 90, false, 0));
    }

    private static void setupGasStationShop(ShopInventory shop) {
        // Fortbewegung & Ressourcen - ALLE als Lager-Items (unlimited=false)
        shop.addEntry(new ShopEntry(new ItemStack(Items.COAL, 16), 40, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.MINECART, 1), 150, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.POWERED_RAIL, 16), 100, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.RAIL, 32), 60, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.BUCKET, 1), 80, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.WATER_BUCKET, 1), 100, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.LAVA_BUCKET, 1), 200, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.SADDLE, 1), 250, false, 0));
    }

    private static void setupGroceryShop(ShopInventory shop) {
        // Nahrung - ALLE als Lager-Items (unlimited=false)
        shop.addEntry(new ShopEntry(new ItemStack(Items.BREAD, 8), 30, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.COOKED_BEEF, 8), 60, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.COOKED_PORKCHOP, 8), 55, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.APPLE, 16), 20, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.GOLDEN_APPLE, 1), 200, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.CARROT, 16), 15, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.POTATO, 16), 15, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.CAKE, 1), 80, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.COOKIE, 32), 25, false, 0));
    }

    private static void setupStaffManagementShop(ShopInventory shop) {
        // Werkzeuge & Arbeitsmaterialien - ALLE als Lager-Items (unlimited=false)
        shop.addEntry(new ShopEntry(new ItemStack(Items.IRON_PICKAXE, 1), 120, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.IRON_SHOVEL, 1), 90, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.IRON_HOE, 1), 80, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.SHEARS, 1), 70, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.FISHING_ROD, 1), 60, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.COMPASS, 1), 100, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.CLOCK, 1), 100, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.MAP, 1), 50, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.NAME_TAG, 1), 150, false, 0));
    }

    private static void setupIllegalDealerShop(ShopInventory shop) {
        // Seltene & illegale Items - ALLE als Lager-Items (unlimited=false)
        shop.addEntry(new ShopEntry(new ItemStack(Items.DIAMOND, 1), 500, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.EMERALD, 1), 400, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.NETHERITE_SCRAP, 1), 800, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.ENDER_PEARL, 4), 300, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.BLAZE_ROD, 4), 250, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.GHAST_TEAR, 2), 350, false, 0));
        shop.addEntry(new ShopEntry(net.minecraft.world.item.EnchantedBookItem.createForEnchantment(
            new net.minecraft.world.item.enchantment.EnchantmentInstance(net.minecraft.world.item.enchantment.Enchantments.UNBREAKING, 3)), 600, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.TNT, 8), 400, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.END_CRYSTAL, 1), 1000, false, 0));
        // forged license plate: gets its number when mounted on a car
        shop.addEntry(new ShopEntry(new ItemStack(de.rolandsw.schedulemc.vehicle.items.ModItems.LICENSE_PLATE.get()), 2500, true, 0));
    }

    private static void setupCarDealerShop(ShopInventory shop) {
        // Landfahrzeuge als Lagerware (höchstens 20 je Modell); sie werden nicht ins Inventar gegeben, sondern
        // auf einen Stellplatz gestellt. Boote und Flugzeuge bekommen eigene Händler.
        for (VehicleType type : VehicleType.values()) {
            if (type.sale == null || type.kind != VehicleType.Kind.LAND) continue;
            shop.addEntry(new ShopEntry(new ItemStack(VehicleRegistry.item(type)), type.sale.price(), false,
                    VehicleRegistry.MAX_STOCK, type.sale.requiredLevel()));
        }
    }

    private static void setupAnimalDealerShop(ShopInventory shop) {
        // Tiere - als Spawn-Ei, ausgesetzt wird es vom Kaeufer selbst
        shop.addEntry(new ShopEntry(new ItemStack(Items.CHICKEN_SPAWN_EGG, 1), 150, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.RABBIT_SPAWN_EGG, 1), 150, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.PIG_SPAWN_EGG, 1), 250, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.SHEEP_SPAWN_EGG, 1), 300, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.CAT_SPAWN_EGG, 1), 350, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.COW_SPAWN_EGG, 1), 400, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.WOLF_SPAWN_EGG, 1), 500, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.DONKEY_SPAWN_EGG, 1), 900, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.HORSE_SPAWN_EGG, 1), 1500, false, 0));
    }

    // === SERVICE CATEGORY SHOPS ===

    private static void setupTowingServiceShop(ShopInventory shop) {
        // Abschleppdienst - Reparatur- & Notfallitems
        shop.addEntry(new ShopEntry(new ItemStack(Items.IRON_INGOT, 8), 100, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.REDSTONE, 16), 80, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.BUCKET, 1), 80, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.WATER_BUCKET, 1), 100, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.TORCH, 32), 20, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.COAL, 16), 40, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.IRON_PICKAXE, 1), 120, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.IRON_SHOVEL, 1), 90, false, 0));
    }

    private static void setupRoadsideAssistanceShop(ShopInventory shop) {
        // Pannenhilfe - Werkzeuge & Reparaturmaterial
        shop.addEntry(new ShopEntry(new ItemStack(Items.IRON_PICKAXE, 1), 120, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.IRON_SHOVEL, 1), 90, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.IRON_AXE, 1), 140, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.SHEARS, 1), 70, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.BUCKET, 1), 80, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.COAL, 16), 40, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.TORCH, 32), 20, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.LADDER, 8), 25, false, 0));
    }

    private static void setupTaxiShop(ShopInventory shop) {
        // Taxi - Reise & Komfort-Items
        shop.addEntry(new ShopEntry(new ItemStack(Items.COMPASS, 1), 100, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.CLOCK, 1), 100, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.MAP, 1), 50, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.BREAD, 8), 30, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.WATER_BUCKET, 1), 100, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.LEATHER_BOOTS, 1), 60, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.SADDLE, 1), 250, false, 0));
    }

    private static void setupEmergencyServiceShop(ShopInventory shop) {
        // Notdienst - Medizin & Notfall-Items
        shop.addEntry(new ShopEntry(new ItemStack(Items.GOLDEN_APPLE, 1), 200, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.BREAD, 8), 30, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.COOKED_BEEF, 8), 60, false, 0));
        shop.addEntry(new ShopEntry(net.minecraft.world.item.alchemy.PotionUtils.setPotion(
            new ItemStack(Items.POTION), net.minecraft.world.item.alchemy.Potions.HEALING), 150, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.TORCH, 32), 20, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.COMPASS, 1), 100, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.WATER_BUCKET, 1), 100, false, 0));
        shop.addEntry(new ShopEntry(new ItemStack(Items.ENDER_PEARL, 4), 300, false, 0));
    }
}
