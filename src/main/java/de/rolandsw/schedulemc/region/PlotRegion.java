package de.rolandsw.schedulemc.region;

import de.rolandsw.schedulemc.util.UuidText;
import net.minecraft.core.BlockPos;
import java.util.*;

/**
 * ScheduleMC 3.0 - Erweiterte PlotRegion
 * 
 * Neue Features:
 * - Trusted Players
 * - Plot-Namen & Beschreibung
 * - Verkauf & Transfer
 * - Mietsystem
 * - Rating-System
 * - Statistiken
 */
public class PlotRegion {

    /** Zaehlt jede Aenderung an irgendeinem Grundstueck; der Client-Abgleich baut nur dann neu. */
    private static volatile long revision;

    public static long revision() {
        return revision;
    }

    public static void touch() {
        revision++;
    }

    /** Teilgrundstuecke kennen ihr Grundstueck nicht: eine Aenderung macht alle gemerkten Texte ungueltig. */
    private static volatile long areaRevision;

    static void touchAreas() {
        areaRevision++;
        touch();
    }

    /** Der Text fuer den Client-Abgleich, fuer alle Spieler gemeinsam. */
    private transient String syncJson;
    private transient long syncJsonAreas;
    private transient long syncJsonTime;
    /** Spaetestens dann neu, falls eine Aenderung an {@link #changed} vorbeiging. */
    private static final long SYNC_JSON_LIFETIME_NANOS = 30_000_000_000L;

    public void changed() {
        syncJson = null;
        touch();
    }

    String syncJson(com.google.gson.Gson gson) {
        long areas = areaRevision;
        long now = System.nanoTime();
        if (syncJson == null || syncJsonAreas != areas || now - syncJsonTime > SYNC_JSON_LIFETIME_NANOS) {
            syncJson = gson.toJson(this);
            syncJsonAreas = areas;
            syncJsonTime = now;
        }
        return syncJson;
    }
    
    // ═══════════════════════════════════════════════════════════
    // BASIS-DATEN
    // ═══════════════════════════════════════════════════════════
    private String ownerUUID;
    private String ownerName;  // Spieler-Name des Besitzers
    private final BlockPos min;
    private final BlockPos max;
    private double price;
    
    // ═══════════════════════════════════════════════════════════
    // PLOT-IDENTIFIKATION
    // ═══════════════════════════════════════════════════════════
    private String plotId;
    private String plotName;
    private String description;
    
    // ═══════════════════════════════════════════════════════════
    // TRUSTED PLAYERS
    // ═══════════════════════════════════════════════════════════
    private Set<String> trustedPlayers;
    
    // ═══════════════════════════════════════════════════════════
    // VERKAUF
    // ═══════════════════════════════════════════════════════════
    private boolean forSale;
    private double salePrice;
    
    // ═══════════════════════════════════════════════════════════
    // MIETSYSTEM
    // ═══════════════════════════════════════════════════════════
    private boolean forRent;
    private double rentPricePerDay;
    private String renterUUID;
    private long rentEndTime;
    
    // ═══════════════════════════════════════════════════════════
    // RATING-SYSTEM
    // ═══════════════════════════════════════════════════════════
    private Map<String, Integer> ratings;
    
    // ═══════════════════════════════════════════════════════════
    // STATISTIKEN
    // ═══════════════════════════════════════════════════════════
    private long creationTime;
    private long lastVisited;
    private int visitCount;
    /** Zeitpunkt (Epoch-ms) zu dem der aktuelle Besitzer das Grundstück erworben hat.
     *  0 = staatseigen oder noch unbekannt (vor Feature-Einführung). */
    private long purchaseTime = 0L;

    // Öffentlicher Plot?
    private boolean isPublic;

    // ═══════════════════════════════════════════════════════════
    // PLOT-TYPE & WAREHOUSE (NEU)
    // ═══════════════════════════════════════════════════════════
    private PlotType type = PlotType.RESIDENTIAL; // Default: Wohngebäude
    private BlockPos warehouseLocation; // Warehouse für Shop-Plots
    // null = Typ-Standard verwenden; true/false = explizite Überschreibung (z.B. kaufbarer Shop)
    private Boolean purchasable = null;

    // ═══════════════════════════════════════════════════════════
    // UNTERBEREICHE (APARTMENTS)
    // ═══════════════════════════════════════════════════════════
    private List<PlotArea> subAreas;

    /**
     * Konstruktor für neue Plots
     *
     * BEHOBEN: Der erste Parameter ist jetzt plotId (wurde vorher fälschlicherweise ignoriert)
     */
    public PlotRegion(String plotId, BlockPos min, BlockPos max, double price) {
        this.ownerUUID = "";  // Kein Besitzer bei Erstellung
        this.ownerName = null;
        this.min = min;
        this.max = max;
        this.price = price;
        this.isPublic = false;

        // ID & Namen - VERWENDE die übergebene plotId!
        this.plotId = plotId;
        this.plotName = ""; // Empty by default, will use translation key "plot.unnamed" in display
        this.description = "";

        // Collections initialisieren
        this.trustedPlayers = new HashSet<>();
        this.ratings = new HashMap<>();
        this.subAreas = new ArrayList<>();

        // Plot-Type & Warehouse (type already defaults to RESIDENTIAL via field initializer)
        this.warehouseLocation = null;

        // Verkauf & Miete
        this.forSale = false;
        this.salePrice = 0;
        this.forRent = false;
        this.rentPricePerDay = 0;
        this.renterUUID = "";
        this.rentEndTime = 0;

        // Statistiken
        this.creationTime = System.currentTimeMillis();
        this.lastVisited = System.currentTimeMillis();
        this.visitCount = 0;
    }

    // ═══════════════════════════════════════════════════════════
    // BASIS GETTER/SETTER
    // ═══════════════════════════════════════════════════════════
    
    public String getOwnerUUID() { return ownerUUID; }
    public void setOwnerUUID(String uuid) { changed(); this.ownerUUID = uuid; }
    
    public UUID getOwnerUUIDAsUUID() {
        if (ownerUUID == null || ownerUUID.isEmpty()) return null;
        try { return UUID.fromString(ownerUUID); }
        catch (IllegalArgumentException e) { return null; }
    }
    
    public void setOwnerUUID(UUID uuid) {
        changed();
        this.ownerUUID = uuid != null ? uuid.toString() : "";
    }
    
    /**
     * Setzt Besitzer mit UUID und Namen gleichzeitig
     */
    public void setOwner(UUID uuid, String name) {
        changed();
        this.ownerUUID = uuid.toString();
        this.ownerName = name;
    }
    
    /**
     * Gibt den Namen des Besitzers zurück
     * Gibt null zurück wenn kein Besitzer gesetzt ist
     */
    public String getOwnerName() {
        return ownerName;
    }
    
    /**
     * Setzt den Namen des Besitzers
     */
    public void setOwnerName(String name) {
        changed();
        this.ownerName = name;
    }
    
    /**
     * Ist Plot öffentlich?
     */
    public void setPublic(boolean value) {
        changed();
        this.isPublic = value;
    }

    public boolean isPublic() {
        return isPublic;
    }
    
    
    public BlockPos getMin() { return min; }
    public BlockPos getMax() { return max; }
    public double getPrice() { return price; }
    public void setPrice(double price) { changed(); this.price = price; }

    // ═══════════════════════════════════════════════════════════
    // PLOT-IDENTIFIKATION
    // ═══════════════════════════════════════════════════════════
    
    public String getPlotId() { return plotId; }
    
    public String getPlotName() { return plotName; }
    public void setPlotName(String name) {
        changed();
        this.plotName = name != null ? name : "";
    }
    
    public String getDescription() { return description != null ? description : ""; }
    public void setDescription(String desc) { changed(); this.description = desc != null ? desc : ""; }

    // ═══════════════════════════════════════════════════════════
    // TRUSTED PLAYERS
    // ═══════════════════════════════════════════════════════════
    
    public Set<String> getTrustedPlayers() {
        if (trustedPlayers == null) trustedPlayers = new HashSet<>();
        return trustedPlayers;
    }
    
    public void addTrustedPlayer(UUID uuid) {
        changed();
        getTrustedPlayers().add(uuid.toString());
    }
    
    public void removeTrustedPlayer(UUID uuid) {
        changed();
        getTrustedPlayers().remove(uuid.toString());
    }
    
    public boolean isTrusted(UUID uuid) {
        return getTrustedPlayers().contains(UuidText.of(uuid));
    }
    
    public int getTrustedCount() {
        return getTrustedPlayers().size();
    }
    
    public void clearTrustedPlayers() {
        changed();
        getTrustedPlayers().clear();
    }

    // ═══════════════════════════════════════════════════════════
    // VERKAUF
    // ═══════════════════════════════════════════════════════════

    /** Namen zu den vertrauten Spielern, damit das Handy keine UUIDs anzeigen muss. */
    private java.util.Map<String, String> trustedNames;

    public void rememberTrustedName(java.util.UUID player, String name) {
        if (trustedNames == null) trustedNames = new java.util.HashMap<>();
        trustedNames.put(player.toString(), name);
    }

    public String getTrustedName(String player) {
        String name = trustedNames == null ? null : trustedNames.get(player);
        return name != null ? name : player.substring(0, Math.min(8, player.length()));
    }

    public boolean isForSale() { return forSale; }
    // setForSale() ist am Ende der Klasse überschrieben (respektiert PlotType)

    public double getSalePrice() { return salePrice; }
    public void setSalePrice(double price) { changed(); this.salePrice = price; }

    // ═══════════════════════════════════════════════════════════
    // MIETSYSTEM
    // ═══════════════════════════════════════════════════════════

    public boolean isForRent() { return forRent; }
    // setForRent() ist am Ende der Klasse überschrieben (respektiert PlotType)
    
    public double getRentPricePerDay() { return rentPricePerDay; }
    public void setRentPricePerDay(double price) { changed(); this.rentPricePerDay = price; }
    
    public String getRenterUUID() { return renterUUID != null ? renterUUID : ""; }
    public void setRenterUUID(String uuid) { changed(); this.renterUUID = uuid; }
    
    public long getRentEndTime() { return rentEndTime; }
    public void setRentEndTime(long time) { changed(); this.rentEndTime = time; }
    
    /**
     * Prüft ob Plot aktuell vermietet ist (und Miete noch läuft)
     */
    public boolean isRented() {
        return renterUUID != null && !renterUUID.isEmpty() && 
               rentEndTime > System.currentTimeMillis();
    }
    
    /**
     * Prüft ob Miete abgelaufen ist
     */
    public boolean isRentExpired() {
        return renterUUID != null && !renterUUID.isEmpty() && 
               rentEndTime > 0 && rentEndTime <= System.currentTimeMillis();
    }
    
    /**
     * Gibt verbleibende Miettage zurück
     */
    public long getRentDaysLeft() {
        if (!isRented()) return 0;
        long diff = rentEndTime - System.currentTimeMillis();
        return Math.max(0, diff / (1000 * 60 * 60 * 24));
    }
    
    /**
     * Gibt verbleibende Mietstunden zurück
     */
    public long getRentHoursLeft() {
        if (!isRented()) return 0;
        long diff = rentEndTime - System.currentTimeMillis();
        return Math.max(0, diff / (1000 * 60 * 60));
    }
    
    /**
     * Beendet die Miete
     */
    public void endRent() {
        changed();
        this.renterUUID = "";
        this.rentEndTime = 0;
    }

    // ═══════════════════════════════════════════════════════════
    // RATING-SYSTEM
    // ═══════════════════════════════════════════════════════════
    
    public Map<String, Integer> getRatings() {
        if (ratings == null) ratings = new HashMap<>();
        return ratings;
    }
    
    /**
     * Fügt ein Rating hinzu (1-5 Sterne)
     */
    public void addRating(UUID playerUUID, int stars) {
        changed();
        int clampedStars = Math.max(1, Math.min(5, stars));
        getRatings().put(playerUUID.toString(), clampedStars);
    }
    
    
    /**
     * Gibt Durchschnitts-Rating zurück (0.0 - 5.0)
     */
    public double getAverageRating() {
        if (getRatings().isEmpty()) return 0.0;
        int sum = getRatings().values().stream().mapToInt(Integer::intValue).sum();
        return (double) sum / getRatings().size();
    }
    
    /**
     * Gibt Anzahl der Ratings zurück
     */
    public int getRatingCount() {
        return getRatings().size();
    }
    
    /**
     * Prüft ob Spieler bereits bewertet hat
     */
    public boolean hasRated(UUID playerUUID) {
        return getRatings().containsKey(UuidText.of(playerUUID));
    }
    
    /**
     * Gibt Rating des Spielers zurück (oder 0 wenn nicht bewertet)
     */
    public int getPlayerRating(UUID playerUUID) {
        return getRatings().getOrDefault(UuidText.of(playerUUID), 0);
    }
    
    /**
     * Gibt Sterne als String zurück (★★★★★)
     */
    public String getRatingStars() {
        double avg = getAverageRating();
        int fullStars = (int) Math.round(avg);
        StringBuilder stars = new StringBuilder();
        for (int i = 0; i < 5; i++) {
            stars.append(i < fullStars ? "★" : "☆");
        }
        return stars.toString();
    }

    // ═══════════════════════════════════════════════════════════
    // STATISTIKEN
    // ═══════════════════════════════════════════════════════════
    
    
    

    public long getPurchaseTime() { return purchaseTime; }
    public void setPurchaseTime(long time) { changed(); this.purchaseTime = time; }

    
    /**
     * Gibt Alter des Plots in Tagen zurück
     */
    public long getAgeDays() {
        long diff = System.currentTimeMillis() - creationTime;
        return diff / (1000 * 60 * 60 * 24);
    }

    // ═══════════════════════════════════════════════════════════
    // BERECHTIGUNGEN
    // ═══════════════════════════════════════════════════════════
    
    public boolean hasOwner() {
        return ownerUUID != null && !ownerUUID.isEmpty();
    }
    
    public boolean isOwnedBy(UUID uuid) {
        return uuid != null && UuidText.of(uuid).equals(ownerUUID);
    }
    
    /**
     * Prüft ob Spieler Zugriff auf diesen Plot hat
     * (Besitzer, Trusted Player ODER Mieter)
     */
    public boolean hasAccess(UUID uuid) {
        if (uuid == null) return false;
        if (isOwnedBy(uuid)) return true;
        return isTrusted(uuid) || isRented() && UuidText.of(uuid).equals(renterUUID);
    }

    /**
     * Prüft ob Spieler Zugriff auf eine bestimmte Position hat
     * (Berücksichtigt Apartment-Rechte)
     */
    public boolean hasAccess(UUID uuid, BlockPos pos) {
        if (uuid == null) return false;

        // Besitzer und Trusted Players haben überall Zugriff
        if (isOwnedBy(uuid)) return true;
        if (isTrusted(uuid)) return true;

        // Haupt-Mieter hat Zugriff (außer in Apartments)
        boolean isMainRenter = isRented() && UuidText.of(uuid).equals(renterUUID);

        // Prüfe ob Position in einem Apartment liegt
        PlotArea apartment = getSubAreaAt(pos);

        if (apartment != null) {
            // Position ist in Apartment → Prüfe Apartment-Rechte
            return apartment.hasAccess(uuid);
        } else {
            // Position ist nicht in Apartment → Haupt-Plot Rechte
            return isMainRenter;
        }
    }
    
    /**
     * Prüft ob Spieler Plot verwalten kann (nur Besitzer)
     */
    public boolean canManage(UUID uuid) {
        return isOwnedBy(uuid);
    }
    

    // ═══════════════════════════════════════════════════════════
    // UTILITY
    // ═══════════════════════════════════════════════════════════
    
    /**
     * Prüft ob Position innerhalb des Plots liegt
     */
    public boolean contains(BlockPos pos) {
        if (pos == null || min == null || max == null) return false;
        return pos.getX() >= min.getX() && pos.getX() <= max.getX() &&
               pos.getY() >= min.getY() && pos.getY() <= max.getY() &&
               pos.getZ() >= min.getZ() && pos.getZ() <= max.getZ();
    }
    
    /**
     * Berechnet Volumen des Plots
     */
    public long getVolume() {
        long dx = max.getX() - min.getX() + 1;
        long dy = max.getY() - min.getY() + 1;
        long dz = max.getZ() - min.getZ() + 1;
        return dx * dy * dz;
    }
    
    /**
     * Gibt Zentrum des Plots zurück
     */
    public BlockPos getCenter() {
        return new BlockPos(
            (min.getX() + max.getX()) / 2,
            (min.getY() + max.getY()) / 2,
            (min.getZ() + max.getZ()) / 2
        );
    }
    
    /**
     * Gibt Spawn-Position des Plots zurück (Zentrum, aber auf Boden)
     */
    public BlockPos getSpawnPosition() {
        return new BlockPos(
            (min.getX() + max.getX()) / 2,
            min.getY() + 1,
            (min.getZ() + max.getZ()) / 2
        );
    }

    // ═══════════════════════════════════════════════════════════
    // APARTMENT/UNTERBEREICH-VERWALTUNG
    // ═══════════════════════════════════════════════════════════

    /**
     * Gibt alle Unterbereiche zurück
     */
    public List<PlotArea> getSubAreas() {
        if (subAreas == null) subAreas = new ArrayList<>();
        return subAreas;
    }

    /**
     * Fügt einen Unterbereich hinzu
     */
    public void addSubArea(PlotArea area) {
        changed();
        getSubAreas().add(area);
    }

    /**
     * Entfernt einen Unterbereich
     */
    public boolean removeSubArea(String areaId) {
        changed();
        return getSubAreas().removeIf(area -> area.getId().equals(areaId));
    }

    /**
     * Gibt Unterbereich nach ID zurück
     */
    public PlotArea getSubArea(String areaId) {
        return getSubAreas().stream()
            .filter(area -> area.getId().equals(areaId))
            .findFirst()
            .orElse(null);
    }

    /**
     * Gibt Unterbereich an einer Position zurück
     */
    public PlotArea getSubAreaAt(BlockPos pos) {
        for (PlotArea area : getSubAreas()) {
            if (area.contains(pos)) {
                return area;
            }
        }
        return null;
    }

    /**
     * Gibt Anzahl der Unterbereiche zurück
     */
    public int getSubAreaCount() {
        return getSubAreas().size();
    }

    /**
     * Gibt Anzahl vermieteter Unterbereiche zurück
     */
    public int getRentedSubAreaCount() {
        return (int) getSubAreas().stream()
            .filter(PlotArea::isRented)
            .count();
    }

    /**
     * Gibt Anzahl verfügbarer Unterbereiche zurück
     */
    public int getAvailableSubAreaCount() {
        return (int) getSubAreas().stream()
            .filter(area -> area.isForRent() && !area.isRented())
            .count();
    }

    /**
     * Gibt alle verfügbaren Unterbereiche zurück
     */
    public List<PlotArea> getAvailableSubAreas() {
        return getSubAreas().stream()
            .filter(area -> area.isForRent() && !area.isRented())
            .collect(java.util.stream.Collectors.toList());
    }

    // ═══════════════════════════════════════════════════════════
    // PLOT-TYPE & WAREHOUSE METHODEN (NEU)
    // ═══════════════════════════════════════════════════════════

    public PlotType getType() {
        return type;
    }

    public void setType(PlotType type) {
        changed();
        this.type = type;
    }

    /**
     * Gibt zurück ob dieser Plot kaufbar ist.
     * Verwendet explizite Überschreibung (purchasable-Feld) falls gesetzt,
     * sonst den Typ-Standard.
     */
    public boolean isPurchasable() {
        if (purchasable != null) return purchasable;
        return type != null && type.canBePurchased();
    }

    /**
     * Überschreibt die Kaufbarkeit des Plots unabhängig vom Typ.
     * null = Typ-Standard verwenden; true/false = explizit setzen.
     */
    public void setPurchasable(Boolean purchasable) {
        changed();
        this.purchasable = purchasable;
    }

    public boolean isShop() {
        return type == PlotType.SHOP;
    }

    /** Lieferparkplaetze (nur auf Warengrundstuecken). */
    private java.util.List<BlockPos> deliverySpots;

    public java.util.List<BlockPos> getDeliverySpots() {
        if (deliverySpots == null) deliverySpots = new java.util.concurrent.CopyOnWriteArrayList<>();
        return deliverySpots;
    }

    public BlockPos getWarehouseLocation() {
        return warehouseLocation;
    }

    public void setWarehouseLocation(BlockPos pos) {
        changed();
        this.warehouseLocation = pos;
    }

    public boolean hasWarehouse() {
        return warehouseLocation != null;
    }

    /**
     * Prüft ob dieses Plot in einem Government-Plot liegt
     */
    public boolean isInsideGovernmentPlot() {
        // Null-Safety: min/max können nach GSON-Deserialisierung null sein
        if (this.min == null || this.max == null) return false;

        // Hole alle Plots und prüfe ob ein Government-Plot dieses Plot umschließt
        for (PlotRegion other : PlotManager.getPlots()) {
            if (other.equals(this)) continue;
            if (other.getType() == PlotType.GOVERNMENT) {
                // Prüfe ob dieses Plot komplett im Government-Plot liegt
                if (other.contains(this.min) && other.contains(this.max)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Erweitert setForSale: Shop-Plots und Plots in Government-Gebieten können nicht verkauft werden
     * (Duplicate method - old ones commented out above)
     */
    public void setForSale(boolean forSale) {
        changed();
        if (!isPurchasable()) {
            // Nicht-kaufbare Plots (basierend auf Typ oder expliziter Überschreibung) können nicht verkauft werden
            return;
        }
        if (isInsideGovernmentPlot()) {
            // Plots in Government-Gebieten können nicht verkauft werden
            return;
        }
        this.forSale = forSale;
    }

    /**
     * Erweitert setForRent: Shop-Plots und Plots in Government-Gebieten können nicht vermietet werden
     * (Duplicate method - old ones commented out above)
     */
    public void setForRent(boolean forRent) {
        changed();
        if (type != null && !type.canBeRented()) {
            // Shop-Plots und andere nicht-vermietbare Plots können nicht vermietet werden
            return;
        }
        if (isInsideGovernmentPlot()) {
            // Plots in Government-Gebieten können nicht vermietet werden
            return;
        }
        this.forRent = forRent;
    }

    @Override
    public String toString() {
        return String.format("Plot[ID=%s, Name='%s', Owner=%s, Price=%.2f€, Rating=%.1f⭐ (%d), Trusted=%d, Apartments=%d]",
            plotId, plotName, ownerUUID, price, getAverageRating(), getRatingCount(), getTrustedCount(), getSubAreaCount());
    }
}
