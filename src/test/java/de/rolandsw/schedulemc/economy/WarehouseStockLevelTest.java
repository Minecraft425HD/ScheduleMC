package de.rolandsw.schedulemc.economy;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Boundaries and price direction of the warehouse stock levels. */
class WarehouseStockLevelTest {

    @Test
    void fillRateMapsToLevel() {
        assertThat(WarehouseStockLevel.fromFillPercent(0.0)).isEqualTo(WarehouseStockLevel.EMPTY);
        assertThat(WarehouseStockLevel.fromFillPercent(0.19)).isEqualTo(WarehouseStockLevel.EMPTY);
        assertThat(WarehouseStockLevel.fromFillPercent(0.2)).isEqualTo(WarehouseStockLevel.LOW);
        assertThat(WarehouseStockLevel.fromFillPercent(0.4)).isEqualTo(WarehouseStockLevel.NORMAL);
        assertThat(WarehouseStockLevel.fromFillPercent(0.7)).isEqualTo(WarehouseStockLevel.HIGH);
        assertThat(WarehouseStockLevel.fromFillPercent(0.9)).isEqualTo(WarehouseStockLevel.OVERFILLED);
        assertThat(WarehouseStockLevel.fromFillPercent(1.0)).isEqualTo(WarehouseStockLevel.OVERFILLED);
    }

    @Test
    void outOfRangeValuesAreClamped() {
        assertThat(WarehouseStockLevel.fromFillPercent(-5)).isEqualTo(WarehouseStockLevel.EMPTY);
        assertThat(WarehouseStockLevel.fromFillPercent(7)).isEqualTo(WarehouseStockLevel.OVERFILLED);
    }

    @Test
    void scarcityIsMoreExpensiveThanOversupply() {
        double previous = Double.MAX_VALUE;
        for (WarehouseStockLevel level : WarehouseStockLevel.values()) {
            assertThat(level.getPriceMultiplier()).isLessThanOrEqualTo(previous);
            previous = level.getPriceMultiplier();
        }
        assertThat(WarehouseStockLevel.NORMAL.getPriceMultiplier()).isEqualTo(1.0);
    }

    @Test
    void unknownItemHasNeutralMultiplier() {
        assertThat(WarehouseMarketBridge.getInstance().getWarehousePriceMultiplier("item.unknown.test")).isEqualTo(1.0);
    }
}
