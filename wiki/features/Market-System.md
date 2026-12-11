# Market System

<div align="center">

**Dynamic Pricing with Supply & Demand Economics**

Real-time price adjustments driven by player activity

[Back to Wiki Home](../Home.md) | [Commands Reference](../Commands.md)

</div>

---

## Table of Contents

1. [Overview](#overview)
2. [Price Mechanics](#price-mechanics)
3. [Commands](#commands)
4. [Developer API](#developer-api)
5. [Trading Strategies](#trading-strategies)
6. [Best Practices](#best-practices)

---

## Overview

The Market System provides **dynamic pricing** for all tradeable items in ScheduleMC. Prices fluctuate in real time based on supply and demand, driven by actual player transactions. Every purchase drives prices up, every sale drives prices down, and time-based decay gradually normalizes prices back to baseline.

### Key Features

- **Dynamic Pricing** - Prices change with every transaction
- **Supply & Demand Simulation** - Integer supply/demand counters (start at 100 each)
- **Price Multiplier Range** - 0.5x to 3.0x of base price (defaults)
- **Purchase Recording** - `recordPurchase` increases demand, raises prices
- **Sale Recording** - `recordSale` increases supply, lowers prices
- **Time-Based Decay** - Supply and demand decay 3% per update (every 5 minutes)
- **4 Commands** - Check prices, trends, statistics, and top items
- **Registered Items** - Items registered with the market manager (`registerItem`)

---

## Price Mechanics

The `DynamicMarketManager` keeps a `MarketData` entry per registered item (`<world>/schedulemc/schedulemc_market.json`).

### How Prices Change

```
Item sold   -> supply += amount   (price falls)
Item bought -> demand += amount   (price rises)
```

Both values are integers and **start at 100 / 100** (balanced market).

### Price Formula

```
ratio      = demand / max(1, supply)
multiplier = ratio ^ supplyDemandFactor        (default factor 0.3)
multiplier = clamp(multiplier, 0.5, 3.0)       (default min / max)
price      = basePrice x multiplier
```

Examples with the default factor 0.3: ratio 10:1 gives about 2.0x, 1:1 gives 1.0x, 1:10 gives about 0.5x; the multiplier is clamped to 0.5x-3.0x of the base price.

### Time-Based Decay

Every update (default every 6000 ticks = 5 minutes, `DynamicMarketManager.updateInterval`) the manager

1. stores a snapshot of price/supply/demand for the trend display (rising / falling / stable),
2. reduces supply and demand by **3%** each (never below 1),
3. recalculates the price.

Because both values decay at the same rate, the ratio drifts only slowly; extreme prices normalize as new transactions are balanced out.

### Seasonal Modifiers

`SeasonalPriceModifier` applies additional season-dependent factors per product category (e.g. harvest seasons make crops cheaper).

---

## Commands

The `/market` command provides **4 subcommands** (available to all players when the market system is enabled):

| Command | Output |
|---------|--------|
| `/market prices` | Current market price of the registered items |
| `/market trends` | Top rising and falling prices (price vs. the last snapshot) |
| `/market stats` | Registered items, number of rising/falling/stable prices, average price, average multiplier, total updates |
| `/market top` | The 10 most expensive items |

---

## Developer API

### IMarketAPI Interface

External mods can access the market system through the `IMarketAPI` interface.

**Access:**
```java
IMarketAPI marketAPI = ScheduleMCAPI.getInstance().getMarketAPI();
```

### Core Methods (v3.0.0+)

| Method | Description |
|--------|-------------|
| `getCurrentPrice(Item)` | Get current market price |
| `getBasePrice(Item)` | Get base price without dynamic adjustment |
| `recordPurchase(Item, int)` | Record a purchase (increases demand, raises price) |
| `recordSale(Item, int)` | Record a sale (increases supply, lowers price) |
| `getPriceMultiplier(Item)` | Get current multiplier (typically 0.5 - 2.0) |
| `getDemandLevel(Item)` | Get demand level (0-100) |
| `getSupplyLevel(Item)` | Get supply level (0-100) |
| `getAllPrices()` | Get map of all Item to Price entries |
| `setBasePrice(Item, double)` | Set base price (admin function) |
| `resetMarketData(Item)` | Reset market data for item (null for all items) |

### Extended Methods (v3.2.0+)

| Method | Description |
|--------|-------------|
| `getTopPricedItems(int)` | Get items sorted by price (highest first), limited by count |
| `getTopDemandItems(int)` | Get items sorted by demand (highest first), limited by count |
| `hasMarketData(Item)` | Check if an item has market tracking data |
| `getTrackedItemCount()` | Count of items with market data |
| `resetAllMarketData()` | Reset all market data for all items |

### Example Usage

```java
IMarketAPI marketAPI = ScheduleMCAPI.getInstance().getMarketAPI();

// Get current price
double price = marketAPI.getCurrentPrice(Items.DIAMOND);
double basePrice = marketAPI.getBasePrice(Items.DIAMOND);
double multiplier = marketAPI.getPriceMultiplier(Items.DIAMOND);

// Record transactions
marketAPI.recordPurchase(Items.DIAMOND, 10);  // Price rises
marketAPI.recordSale(Items.DIAMOND, 5);       // Price drops

// Check supply and demand
int demand = marketAPI.getDemandLevel(Items.DIAMOND);  // 0-100
int supply = marketAPI.getSupplyLevel(Items.DIAMOND);  // 0-100

// Get all prices
Map<Item, Double> allPrices = marketAPI.getAllPrices();

// Get top items
List<Map.Entry<Item, Double>> topPriced = marketAPI.getTopPricedItems(10);
List<Map.Entry<Item, Integer>> topDemand = marketAPI.getTopDemandItems(10);

// Admin operations
marketAPI.setBasePrice(Items.DIAMOND, 120.0);   // Change base price
marketAPI.resetMarketData(Items.DIAMOND);        // Reset single item
marketAPI.resetAllMarketData();                  // Reset everything

// Check tracking
int tracked = marketAPI.getTrackedItemCount();
boolean hasData = marketAPI.hasMarketData(Items.DIAMOND);
```

**Thread Safety:** All methods are thread-safe through ConcurrentHashMap.

---

## Trading Strategies

> All prices, margins and production times in the examples below are **illustrative** (the arithmetic is consistent, but the numbers are not taken from the game). Real base prices come from the items registered with the market (`/market prices`); there is no fixed price table in the code.

### Buy Low, Sell High

```
Strategy:
  1. Monitor /market trends daily
  2. Buy items showing falling prices
  3. Hold until price rises
  4. Sell when showing rising prices

Example:
  Day 1: Cocaine at 300 (falling -20)
    -> BUY 50 units for 15,000

  Day 5: Cocaine at 340 (rising +40)
    -> SELL 50 units for 17,000

  Profit: 2,000 (13.3% return)
```

### Trend Following

```
Strategy:
  1. Find strong uptrends in /market trends
  2. Buy early in the trend
  3. Hold while trend continues
  4. Sell before reversal

Example:
  Heroin Price Trend:
    Day 1: 750 (+10) -> BUY
    Day 2: 770 (+20) -> HOLD
    Day 3: 800 (+30) -> SELL

  Profit: 50 per unit (6.7%)
```

### Production Arbitrage

```
Strategy:
  1. Check production costs for an item
  2. Compare to current market price
  3. Produce if market price exceeds cost
  4. Sell at peak prices

Example:
  Meth Crystal Production:
    Precursor Cost: 200
    Production Time: 40 minutes
    Market Price: 650
    Profit: 450 per unit (225% margin)
```

### Supply Analysis

```
Use /market stats to identify:

Oversupply (price falling):
  -> Avoid selling these items
  -> Consider buying at low prices

Undersupply (price rising):
  -> Produce and sell these items
  -> Premium prices available

Balanced:
  -> Stable prices, reliable income
  -> Good for consistent trading
```

---

## Best Practices

### For Traders

#### 1. Daily Market Check

```bash
# Morning routine
/market prices      # Check current prices
/market trends      # Identify opportunities
/market stats       # Understand market health
```

#### 2. Diversify Portfolio

```
Good Portfolio Distribution:
  40% High-volume items (cigars, cannabis)
  30% High-value items (heroin, LSD)
  20% Stable items (diamonds, gold)
  10% Speculative (trending items)
```

#### 3. Track Your Inventory

```
Maintain records of:
  Item purchased
  Purchase price
  Purchase date
  Target sell price
  Actual profit margin
```

### For Producers

#### 1. Monitor Production Costs

```
Calculate:
  Cost of Production = Materials + Time Value
  Target Price = Cost x 2.5 (150% profit margin)

Example:
  Tobacco Cigar Cost: 15
  Target Sell Price: 37.50
  Current Market: 45
  Decision: PRODUCE AND SELL (profitable)
```

#### 2. Quality Matters

```
Price multiplier by quality (`TobaccoQuality`/`ProductionQuality`):
  Poor: 0.7x
  Good: 1.0x
  Very Good: 2.0x
  Legendary: 4.0x

Focus on high quality for maximum profit.
```

### For Shop Owners

#### 1. Competitive Pricing

```bash
/market prices      # Check market before setting prices

Market Price: 45
Your Price: 43 (slightly below market)
Result: More sales volume, more customers
```

#### 2. Stock Popular Items

```
High-Demand Items (stock 500+):
  Virginia Cigars, Indica Buds, Diamonds

Low-Demand Items (stock 100):
  Cigarettes, Crack, Poor quality items
```

#### 3. Adjust Prices Dynamically

```
Update shop prices based on:
  Market trends (rising = raise prices)
  Inventory levels (overstocked = lower prices)
  Competition (undercut competitors slightly)
  Demand signals from /market stats
```

---

<div align="center">

**Market System - Complete Guide**

For related systems:
- [Economy System](Economy-System.md)
- [NPC System](NPC-System.md)
- [Warehouse System](Warehouse-System.md)
- [Smartphone System](Smartphone-System.md)

[Back to Wiki Home](../Home.md) | [All Commands](../Commands.md)

**Last Updated:** 2026-09-24 | **ScheduleMC v4.0.0-beta**

</div>

---

## Dokumentationsstatus

- Zuletzt gegen den aktuellen Repository-Stand abgeglichen am **2026-12-04**.
- Diese Datei wurde im Rahmen der Vollständigkeits-Aktualisierung überarbeitet.
- Referenz für Live-Metriken: `docs/REPO_METRICS.md` (neu generiert).

