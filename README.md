<p align="center">
  <h1 align="center">ScheduleMC</h1>
  <p align="center">
    A comprehensive Minecraft Forge mod implementing a complete roleplay and economy server system.
    <br />
    Designed for immersive city roleplay, with deep production chains, NPC life simulation, vehicle mechanics, a full banking system, and much more.
  </p>
</p>

<p align="center">
  <img alt="Version" src="https://img.shields.io/badge/version-3.9.0--beta-blue?style=for-the-badge" />
  <img alt="Minecraft" src="https://img.shields.io/badge/Minecraft-1.20.1-green?style=for-the-badge&logo=mojangstudios" />
  <img alt="Forge" src="https://img.shields.io/badge/Forge-47.4.0-orange?style=for-the-badge" />
  <img alt="Java" src="https://img.shields.io/badge/Java-17-red?style=for-the-badge&logo=openjdk" />
  <img alt="License" src="https://img.shields.io/badge/License-GPLv3-blue?style=for-the-badge" />
</p>

---

## Table of Contents

- [Overview](#overview)
- [Project Statistics](#project-statistics)
- [Installation](#installation)
  - [Server Installation](#server-installation)
  - [Client Installation](#client-installation)
- [Quick Start](#quick-start)
  - [For Players](#for-players)
  - [For Server Administrators](#for-server-administrators)
- [Major Systems](#major-systems)
  - [1. Plot Management System](#1-plot-management-system)
  - [2. Economy System](#2-economy-system)
  - [3. NPC System](#3-npc-system)
  - [4. Police and Crime System](#4-police-and-crime-system)
  - [5. Production Systems](#5-production-systems)
    - [Illegal Production Chains (8)](#illegal-production-chains-8)
    - [Legal Production Chains (6)](#legal-production-chains-6)
  - [6. Vehicle System](#6-vehicle-system)
  - [7. Smartphone System](#7-smartphone-system)
  - [8. Warehouse System](#8-warehouse-system)
  - [9. Dynamic Market System](#9-dynamic-market-system)
- [Additional Systems](#additional-systems)
  - [MapView System](#mapview-system)
  - [Gang System](#gang-system)
  - [Territory System](#territory-system)
  - [Lock System](#lock-system)
  - [Towing System](#towing-system)
  - [Level and XP System](#level-and-xp-system)
  - [Achievement System](#achievement-system)
  - [Messaging System](#messaging-system)
  - [Utility System](#utility-system)
- [Commands Reference](#commands-reference)
- [Items Reference](#items-reference)
- [Blocks Reference](#blocks-reference)
- [API Overview](#api-overview)
  - [API Modules](#api-modules)
  - [Code Examples](#code-examples)
- [Development Guide](#development-guide)
  - [Prerequisites](#prerequisites)
  - [Building from Source](#building-from-source)
  - [Running in Development](#running-in-development)
  - [Project Structure](#project-structure)
  - [Technology Stack](#technology-stack)
  - [Design Patterns](#design-patterns)
- [Testing and Quality Assurance](#testing-and-quality-assurance)
- [Troubleshooting / FAQ](#troubleshooting--faq)
- [License](#license)
- [Credits](#credits)

---

## Overview

**ScheduleMC** is a large-scale Minecraft Forge mod that transforms a vanilla Minecraft server into a fully-featured roleplay and economy experience. It covers every aspect of city life simulation: owning and managing property, running businesses through complex production chains, interacting with AI-driven NPCs that follow daily schedules, driving vehicles, managing finances through a realistic banking system, and navigating a GTA-inspired police and crime system.

The mod is built for Minecraft 1.20.1 with Forge 47.4.0 and leverages CoreLib for OBJ model rendering, GUI systems, and networking utilities. It exposes a comprehensive public API with 11 I*API modules, enabling third-party mods to integrate with any subsystem.

### Key Highlights

- **~260k LOC (main + tests)** and **1,610 Java files** in the current repository snapshot
- **11 API modules** with full external integration support
- **16 major interconnected systems** with dozens of supporting subsystems
- **14 production chains** (8 illegal, 6 legal) each with multi-step crafting processes
- **114 vehicle system files** with 5 chassis types, 3 engines, 7 tire types
- **NPC behavior engine** with 9 AI goals, 5 behavior actions, and 15 behavior states driving realistic daily life simulation

> Hinweis: Detaillierte, automatisch erzeugte Metriken (Datei-/LOC-Zahlen) stehen in `docs/REPO_METRICS.md`.

---

## Project Statistics

> Live/aktualisierte Metriken stehen in `docs/REPO_METRICS.md` (generiert via `scripts/generate_repo_metrics.sh`).

| Metric | Current value |
|---|---|
| Main Java files | 1,569 |
| Test Java files | 41 |
| LOC (main + test Java) | 258,544 |
| Largest Java file | `MapViewRenderer.java` (~1696 LOC) |
| Auto-generated timestamp | siehe Kopfzeile in `docs/REPO_METRICS.md` |

Für alle weiteren Detailzahlen (inkl. Historie) bitte `docs/REPO_METRICS.md` verwenden.

---

## Installation

### Server Installation

1. Download and install [Minecraft Forge 47.4.0](https://files.minecraftforge.net/) for Minecraft 1.20.1.
2. Download the latest `schedulemc-3.9.0-beta.jar` release from [GitHub Releases](https://github.com/Minecraft425HD/ScheduleMC/releases).
3. Download [CoreLib 1.20.1-1.1.1](https://maven.maxhenkel.de/repository/public/de/maxhenkel/corelib/) and place it in your `mods/` folder.
4. Place `schedulemc-3.9.0-beta.jar` into the server's `mods/` folder.
5. Start the server once to generate default configuration files.
6. Edit configuration files in `config/` (`schedulemc-common.toml`, `schedulemc-client.toml`, `schedulemc-weapons.toml`) to match your server's needs.
7. Restart the server.

**Minimum requirements:** Java 17, 4 GB RAM allocated to the server (8 GB recommended).

### Client Installation

1. Install Minecraft Forge 47.4.0 for your Minecraft 1.20.1 client.
2. Place `schedulemc-3.9.0-beta.jar` and `corelib-1.20.1-1.1.1.jar` into your `.minecraft/mods/` folder.
3. Launch Minecraft with the Forge profile.

```
.minecraft/
  mods/
    schedulemc-3.9.0-beta.jar
    corelib-1.20.1-1.1.1.jar
```

## Quick Start

### For Players

1. **Join the server.** Every new player receives a bank account with **1,000 Euro** starting balance.
2. **Open your smartphone** (configurable keybind, default: `P`) to access the Map, Bank, Contacts, and other apps.
3. **Find a plot.** Explore the city to find available plots. Plots come in types: Residential, Commercial, Industrial, Shop, Public, Government, Prison, and Towing Yard.
4. **Rent an apartment.** Use `/plot apartment rent <name>` to rent an apartment unit.
5. **Start earning money.** Sell items at shops, complete NPC quests, or start your own production business.
6. **Explore production.** Grow coffee, produce wine, brew beer, make chocolate, harvest honey, or age cheese -- all legally. Or take risks with illegal operations for higher profits.
7. **Buy a vehicle.** Visit a vehicle dealer, choose your chassis, engine, and tires, fuel up, and explore the city.
8. **Interact with NPCs.** Talk to residents, buy from merchants, and watch out for the police if your wanted level rises.
9. **Join a gang.** Create or join a gang with `/gang create <name>` or accept invitations, and claim territory.

### For Server Administrators

1. **Create the city layout.** Use the Plot Selection Tool (`/give @s schedulemc:plot_selection_tool`) to define plot boundaries by right-clicking two corners.
2. **Define plots.** Use `/plot create <name> <type>` to establish Residential, Commercial, Shop, Public, Government, Prison, and Towing Yard plots.
3. **Set up the economy.** Configure starting balance, tax rates, interest rates, and loan parameters in the `schedulemc-common.toml` in `config/`.
4. **Configure NPCs.** NPCs are placed as entities in-world. Use `/npc <name> schedule workstart 0700` to set their daily schedules, `/npc <name> speed <value>` to adjust movement, and `/npc <name> inventory` to manage their items.
5. **Configure production.** Set up which production chains are available and configure risk/reward balances.
6. **Set up warehouses.** Place warehouse blocks and link them to shop plots with `/warehouse setshop <shopId>`. Configure auto-delivery schedules.
7. **Configure the dynamic market.** Adjust supply/demand multiplier ranges and base prices through the market configuration.
8. **Establish police infrastructure.** Create Prison-type plots, set bail amounts, and configure wanted level decay and escape mechanics.
9. **Set up the hospital.** Use `/hospital setspawn` and `/hospital setfee <amount>` to configure respawn points and death costs.
10. **Test everything.** Use `/health` to run a comprehensive system health check across all subsystems (economy, plots, backups, etc.).

---

## Major Systems

### 1. Plot Management System

The plot system provides full land management with chunk-based spatial indexing for high-performance O(1) lookups, multi-level LRU caching for frequently accessed plots, and a comprehensive apartment and rating system.

**Plot Types:**

| Type | Purchasable | Rentable | Description |
|---|---|---|---|
| `RESIDENTIAL` | Yes | Yes | Player housing and apartments |
| `COMMERCIAL` | Yes | Yes | Player-owned businesses |
| `INDUSTRIAL` | Yes | Yes | Factories; restricted processing blocks require factory floor |
| `SHOP` | No | No | State-owned shops operated by Merchant NPCs |
| `PUBLIC` | No | No | Parks, roads, communal areas |
| `GOVERNMENT` | No | No | Government buildings, administrative areas |
| `PRISON` | No | No | Jail facilities for the police system |
| `TOWING_YARD` | Yes | Yes | Vehicle impound and towing lots |

**Core Features:**
- **Chunk-based spatial indexing** with O(1) lookup performance via `PlotSpatialIndex` (ConcurrentHashMap with 16x16x16 grid)
- **Multi-level LRU caching** (`PlotCache` for plot-level, `PlotChunkCache` for chunk-level) for high-frequency spatial queries
- **Plot protection** preventing unauthorized building, breaking, and interaction through `PlotProtectionHandler`
- **Apartment system** with individual units within a single plot, each with separate ownership and rent
- **Plot rating and review** system with 1-5 star ratings and leaderboards
- **Rent collection** with automatic recurring payments and auto-eviction on non-payment
- **Plot transfer** between players with configurable refund percentages (default 50% via abandon)
- **Trusted players** system for granting build permissions to friends
- **Visual selection tool** (Plot Wand) for easy boundary definition
- **Plot info blocks** displaying plot details in the world
- **Inventory protection** for chests and containers within plots

**Key Classes:**

| Class | Responsibility |
|---|---|
| `PlotManager` | Central plot management, CRUD operations, persistence |
| `PlotSpatialIndex` | Chunk-based spatial indexing for O(1) lookups |
| `PlotCache` | LRU cache for frequently accessed plot objects |
| `PlotChunkCache` | Chunk-level caching for rapid spatial queries |
| `PlotProtectionHandler` | Block and interaction protection enforcement |
| `PlotRegion` | Spatial region definition with world coordinates |
| `PlotArea` | Abstract area representation for plot boundaries |
| `PlotType` | Enum defining all 8 plot types and their capabilities |

---

### 2. Economy System

A deep and realistic economy simulation with 16 manager classes covering banking, loans, credit scoring, taxes, savings, recurring payments, anti-exploit measures, price management, and memory cleanup.

**Banking System:**
- **Bank accounts** with 1,000 Euro starting balance for every new player, created automatically on first join via `PlayerJoinHandler`
- **ATM blocks** for deposits, withdrawals, and transfers in the game world
- **Physical cash** system with Euro bills and coins as droppable, tradable items
- **Wallet system** (`WalletManager`) managing physical cash on hand vs. bank balance
- **Transaction history** (`TransactionHistory`) with complete audit trail of all financial activity

**Loan System (3 Tiers):**

| Tier | Maximum Amount | Interest Rate | Description |
|---|---|---|---|
| Small | 5,000 Euro | 10% | Short-term personal loans |
| Medium | 25,000 Euro | 15% | Business development loans |
| Large | 100,000 Euro | 20% | Major investment loans |

**Advanced Financial Features:**
- **Credit score system** (`CreditScoreManager`) affecting loan eligibility and interest rates
- **Credit-based loans** (`CreditLoanManager`) with dynamic terms based on credit history
- **Savings accounts** (`SavingsAccountManager`) with 5% weekly interest
- **Recurring payments** (`RecurringPaymentManager`) for rent, utilities, and subscriptions with configurable intervals (`RecurringPaymentInterval`)
- **Overdraft protection** (`OverdraftManager`) with configurable limits and fees
- **Tax system** (`TaxManager`) with property tax, sales tax, income tax, and automatic collection
- **State treasury** (`StateAccount`) managing government finances
- **Shop accounts** (`ShopAccountManager`) tracking shop revenue and expenses
- **Daily rewards**: 50 Euro base + 10 Euro per consecutive login streak day, managed by `DailyRewardManager`
- **Hospital system** with configurable respawn costs via `RespawnHandler`
- **Anti-exploit measures** (`AntiExploitManager`) with rate limiting (`RateLimiter`) and batch transaction management (`BatchTransactionManager`)
- **Memory cleanup** (`MemoryCleanupManager`) for automatic resource management
- **Risk premium** calculation (`RiskPremium`) for dynamic interest rate adjustments

**Economy Manager Classes:**

| Manager | Responsibility |
|---|---|
| `EconomyManager` | Core balance operations, deposits, withdrawals, transfers |
| `WalletManager` | Physical cash item management |
| `LoanManager` | Loan issuance, repayment tracking, defaults |
| `CreditLoanManager` | Credit-based loan system with dynamic terms |
| `CreditScoreManager` | Credit score tracking and calculation |
| `SavingsAccountManager` | Savings accounts with weekly interest accrual |
| `TaxManager` | Tax collection, brackets, and enforcement |
| `InterestManager` | Interest calculation and periodic accrual |
| `OverdraftManager` | Overdraft limits, fees, and enforcement |
| `RecurringPaymentManager` | Automatic scheduled payment processing |
| `ShopAccountManager` | Shop revenue, expenses, and profit tracking |
| `AntiExploitManager` | Detects and blocks common economy exploitation patterns |
| `BatchTransactionManager` | Groups related transactions for efficiency |
| `FeeManager` | Transaction fee calculation |
| `MemoryCleanupManager` | Automatic resource management and cleanup |
| `PriceManager` | Price range enforcement and management |

**Supporting Infrastructure:**

| Class | Responsibility |
|---|---|
| `EconomyController` | High-level economy orchestration |
| `EconomyCycle` / `EconomyCyclePhase` | Economic boom/bust cycle simulation |
| `GlobalEconomyTracker` | Server-wide economic health monitoring |
| `UnifiedPriceCalculator` | Consistent pricing across all systems |
| `PriceBounds` / `PriceManager` | Price range enforcement and management |
| `FeeManager` | Transaction fee calculation |
| `WarehouseMarketBridge` | Links warehouse stock levels to market pricing |
| `Transaction` / `TransactionType` | Transaction data model and categorization |
| `DailyRevenueRecord` | Daily revenue tracking per entity |
| `EconomicEvent` | Special economic event triggers |

---

### 3. NPC System

A sophisticated NPC system with three distinct types, a behavior engine with 9 AI goals and 15 behavior states, personality simulation, daily schedules, dialogue trees, quest distribution, relationships, and a witness mechanic that integrates with the police system.

**NPC Types:**

| Type | Role | Key Behaviors |
|---|---|---|
| Resident | City inhabitants | Follow daily schedules, have homes and workplaces, build relationships, witness crimes |
| Merchant | Shop operators | Run shops, buy/sell goods, manage inventory from linked warehouses, set prices |
| Police | Law enforcement | Patrol routes, detect crimes, pursue wanted players, make arrests, call for backup |

**Behavior System (9 AI Goals + 5 Behavior Actions):**

The NPC AI is driven by interchangeable behavior goals that determine NPC actions throughout the day:

**Custom ScheduleMC Goals:**

| Goal | Description |
|---|---|
| `MoveToHomeGoal` | Navigate to home location at end of day |
| `MoveToWorkGoal` | Navigate to workplace during work hours |
| `MoveToLeisureGoal` | Navigate to leisure locations during breaks (up to 10 configured) |
| `PolicePatrolGoal` | Follow configured patrol routes |
| `PoliceStationGoal` | Return to police station when off duty |
| `CompanionFollowGoal` | Companion NPCs follow assigned players (inner class in `CompanionBehavior`) |

**Vanilla Minecraft Goals (reused):**

| Goal | Description |
|---|---|
| `FloatGoal` | Swimming ability for NPCs |
| `OpenDoorGoal` | NPCs can open and close doors |
| `LookAtPlayerGoal` | NPCs face nearby players when idle |
| `RandomLookAroundGoal` | Idle looking behavior for realism |

**Behavior Actions (inner classes in `StandardActions`):**

| Action | Description |
|---|---|
| `FleeAction` | Flee from threats and danger |
| `AlertPoliceAction` | Call police when witnessing crimes |
| `InvestigateAction` | Investigate suspicious activity nearby |
| `HideAction` | Hide from danger in safe locations |
| `IdleAction` | Default idle behavior when no other action applies |

**Schedule System:**

NPCs follow daily schedules defined in HHMM format (e.g., `0800` = 8:00 AM, `1430` = 2:30 PM):

```
0700  -  Work Start (NPC travels to workplace)
1200  -  Lunch Break (NPC travels to leisure location)
1300  -  Resume Work (NPC returns to workplace)
1800  -  Work End (NPC returns home)
2300  -  Sleep (NPC stays at home)
```

**Feature Details:**
- **Personality system** (`personality/` package) influencing NPC behavior, dialogue tone, pricing, and decision-making
- **Dialogue system** with branching conversation trees and NPC-specific responses
- **Quest system** with NPC-issued tasks, objectives, and currency rewards
- **Relationship system** tracking player standing with individual NPCs, affecting prices and dialogue
- **NPC wallets** (`bank/` package) enabling NPCs to participate in the economy with salaries and purchases
- **Witness system** where NPCs observe crimes and report them, increasing the offender's wanted level
- **Companion system** allowing NPCs to follow and assist players
- **Custom skins** for unique NPC appearances via URL-based skin loading
- **Custom pathfinding** (`pathfinding/` package) optimized for city environments with roads and buildings
- **Entity registry** (`NPCEntityRegistry`) and **name registry** (`NPCNameRegistry`) for centralized NPC management
- **Stealing handler** (`NPCStealingHandler`) detecting theft from NPC shops

**NPC Admin Tools (Items):**
- NPC Spawner Tool -- spawn NPCs by type
- Location Tool -- set home and work locations
- Leisure Tool -- set leisure destinations (up to 10)
- Patrol Tool -- define police patrol waypoints

---

### 4. Police and Crime System

A GTA-inspired wanted level system with 5 stars, automatic decay, escape mechanics, a full prison system, bail payments, and player bounties.

**Wanted Level Stars:**

| Stars | Severity | Police Response |
|---|---|---|
| 1 | Minor infraction | Police NPCs observe the player |
| 2 | Moderate crime | Police NPCs approach and warn |
| 3 | Serious crime | Police NPCs actively pursue |
| 4 | Major crime | Aggressive pursuit, multiple officers respond |
| 5 | Most Wanted | Maximum force, all nearby police engage |

**Crime Mechanics:**
- **Auto-decay**: Wanted level decreases by 1 star per half Minecraft day (12 h) if no new crimes are committed
- **Escape mechanic**: Maintaining a distance of 40+ blocks from any police NPC for 15 continuous seconds per wanted star removes all wanted stars
- **NPC witnesses**: NPCs that observe crimes will report them, increasing the offender's wanted level
- **Crime types** (`CrimeType` enum): Theft, assault, trespassing, drug possession, drug production, murder, vehicle theft, lockpicking, and more
- **Crime records** (`CrimeRecord`): Full history of criminal activity per player with timestamps and details

**Prison System:**
- Arrested players are teleported to a Prison-type plot
- Configurable sentence durations based on crime severity
- Bail payment system with amounts scaling by wanted level and crime history
- Admin tools for manual imprisonment and release

**Bounty System:**
- Players can place bounties on other players via `/bounty place <player> <amount>`
- Bounty hunters can claim rewards by bringing wanted players to justice
- Bounty data persistence (`BountyData`) and management (`BountyManager`)
- Public bounty listing via `/bounty list`

**Client-Side Features:**
- **Wanted level HUD overlay** (`WantedLevelOverlay`) displaying star count on screen
- **Crime stats smartphone app** (`CrimeStatsAppScreen`) showing personal crime record

**Key Classes:**

| Class | Responsibility |
|---|---|
| `CrimeManager` | Central crime tracking, wanted level management, crime detection |
| `BountyManager` | Bounty creation, tracking, and reward distribution |
| `BountyCommand` | Bounty command implementations |
| `CrimeRecord` | Individual crime event data with timestamps |
| `CrimeType` | Enumeration of all recognized crime categories |
| `WantedLevelOverlay` | Client-side HUD star rendering |

---

### 5. Production Systems

ScheduleMC features 14 production chains -- 8 illegal and 6 legal -- each with unique multi-step crafting processes, dedicated items, blocks, block entities, menus, and network packets. All production systems share a core framework (`production/` package) providing growth stages, quality levels, size variants, and serialization.

**Quality Levels:** Poor, Good, Very Good, Legendary -- quality affects sale price and is influenced by strain, growing conditions, equipment tier, and processing care.

#### Illegal Production Chains (8)

##### Tobacco Production

4 strains (Virginia, Burley, Oriental, Havana), 6-step chain, 32 items, 23 blocks.

```
  [Tobacco Seeds]  (4 strains)
        |
        v
  [Tobacco Pot]  (4 tiers: Terracotta, Ceramic, Iron, Golden)
        |            + Soil Bags (Small/Medium/Large)
        |            + Watering Can
        v
  [Growing Phase]  (8 growth stages)
        |             + Fertilizer / Growth Booster / Quality Booster
        |             + Grow Lights (3 tiers: Basic/Advanced/Premium)
        v
  [Drying Rack]  (3 sizes: Small/Medium/Big)
        |           Time-based processing, quality preservation
        v
  [Fermentation Barrel]  (3 sizes: Small/Medium/Big)
        |                   Duration affects flavor and quality
        v
  [Packaging Table]  (3 sizes, multi-block 2x2)
        |               4 package sizes (Small/Medium/Large/XL)
        |               Requires packaging materials
        v
  [Finished Product]  -->  Sell to NPC merchants or players
                            Dynamic pricing based on quality + market
```

**HUD Feature:** Tobacco Pot HUD Overlay (`TobaccoPotHudOverlay`) shows growing status when looking at pots.

**Business Integration:** `BusinessMetricsUpdateHandler` tracks production metrics for shop analytics.

---

##### Cannabis Production

4 strains (Indica, Sativa, Hybrid, Autoflower), 8-step chain, 10 items, 9 blocks.

```
  [Cannabis Seeds]  (4 strains)
        |
        v
  [Cannabis Plant]  (light and water requirements, 8 growth stages)
        |
        v
  [Harvest]  -->  [Fresh Cannabis Buds]
        |
        v
  [Drying Rack]  -->  [Dried Cannabis]
        |
        v
  [Trimming Station]  -->  [Trimmed Buds]  +  [Trim By-Product]
        |
        v
  [Curing Jar]  -->  [Cured Cannabis]
        |
        v
  [Hash Press]  -->  [Hash]  (optional path)
        |
        v
  [Oil Extractor]  -->  [Cannabis Oil]  (optional path)
```

**Menu System:** Cannabis-specific menu types (`CannabisMenuTypes`) for processing station GUIs.

---

##### Coca Production

2 strains (Bolivian, Colombian), 5-step chain, 9 items, 9 blocks.

```
  [Coca Seeds]  (2 strains)
        |
        v
  [Coca Plant]  (growth stages)
        |
        v
  [Harvest]  -->  [Fresh Coca Leaves]
        |
        v
  [Extraction Vat]  (3 sizes)  -->  [Coca Paste]
        |                              Requires diesel fuel
        v
  [Refinery]  (3 sizes, glowing effect)  -->  [Refined Powder]
        |
        v
  [Crack Cooker]  -->  [Crack Rocks]  (optional path, requires baking soda)
```

---

##### Poppy Production

3 strains (Afghan, Turkish, Indian), 6-step chain, 8 items, 7 blocks.

```
  [Poppy Seeds]  (3 strains)
        |
        v
  [Poppy Plant]  (growth stages)
        |
        v
  [Scoring Machine]  -->  [Raw Latex]
        |                    Uses scoring knife tool
        v
  [Opium Press]  -->  [Pressed Opium]
        |
        v
  [Cooking Station]  -->  [Morphine]
        |
        v
  [Refinery]  -->  [Refined Product]
```

---

##### Methamphetamine Production

4-step chain with explosion risk, 8 items, 4 blocks.

```
  [Chemical Precursors]  (Ephedrine/Pseudoephedrine + Red Phosphorus + Iodine)
        |
        v
  [Chemistry Mixer]  -->  [Meth Paste]
        |
        v
  [Reduction Vessel]  -->  [Raw Meth]
        |                    *** EXPLOSION RISK! ***
        |                    Failed reactions destroy the block
        |                    and damage surrounding area
        v
  [Crystallizer]  -->  [Crystal Meth]
        |
        v
  [Vacuum Dryer]  -->  [Finished Product]
```

**Danger:** The Reduction Vessel (`Reduktionskessel`) has a configurable chance of explosion during operation. Explosions destroy the block, damage surrounding blocks, and can injure or kill the player. Build meth labs away from valuable structures.

---

##### LSD Production

6-step scientific chain with dedicated GUI interface, 6 items, 4 blocks.

```
  [Ergot Cultures]  (Mutterkorn)
        |
        v
  [Fermentation Tank]  -->  [Lysergic Acid]
        |                      GUI-based fermentation monitoring
        v
  [Distillation Apparatus]  -->  [Distilled Compound]
        |                          Block has glowing effect
        v
  [Chemical Synthesis]  -->  [LSD Solution]
        |
        v
  [Micro Dosing Station]  -->  [Applied Blotter Paper]
        |                        GUI-based precise application
        v
  [Perforation Press]  -->  [LSD Blotter Sheets]
```

**Menu System:** LSD-specific menu types (`LSDMenuTypes`) for fermentation tank and micro dosing GUIs.

---

##### MDMA Production

4-step chain with timing minigame, 6 items, 3 blocks.

```
  [Safrole Precursor]
        |
        v
  [Reaction Vessel]  -->  [MDMA Base]
        |                    Block has glowing effect
        |                    Requires precise chemical ratios
        v
  [Drying Oven]  -->  [MDMA Crystals]
        |                Block emits heat (hot to touch)
        v
  [Pill Press]  -->  [Ecstasy Pills]
                       *** TIMING MINIGAME! ***
                       Player must press at the right moment
                       Timing affects pill quality
                       Requires binder + dye materials
```

**Menu System:** MDMA-specific menu types (`MDMAMenuTypes`) for the pill press timing interface.

---

##### Mushroom Production

3 strains (Cubensis, Azurescens, Mexicana), 4-step chain, 15 items, 4 blocks.

```
  [Spore Syringes]  (3 strains)
        |
        v
  [Substrate/Mist Bags]  (3 sizes: Small/Medium/Large)
        |                    Inoculate substrate with spores
        v
  [Climate Lamp]  (3 tiers)  -->  [Colonized Substrate]
        |                           Requires water tank nearby
        |                           Light and humidity requirements
        v
  [Fruiting]  -->  [Fresh Mushrooms]
        |
        v
  [Dehydrator]  -->  [Dried Mushrooms]
```

**Environment Requirements:** Mushroom cultivation requires both climate lamps (3 tiers) and a water tank block for proper humidity control.

---

#### Legal Production Chains (6)

All legal production chains follow similar multi-step patterns with dedicated items, blocks, block entities, menus, and network handlers.

##### Coffee Production

```
  [Coffee Seeds]  -->  [Coffee Plant]  -->  [Coffee Cherries]
        |
        v
  [Roasting Machine]  -->  [Roasted Beans]
        |
        v
  [Coffee Grinder]  -->  [Ground Coffee]
        |
        v
  [Brewing Station]  -->  [Coffee Cup]
```

**Network:** Coffee-specific networking (`CoffeeNetworking`) for machine synchronization.

---

##### Wine Production

```
  [Grape Seeds]  -->  [Grape Vines]  -->  [Grapes]
        |
        v
  [Crushing Basin]  -->  [Grape Must]
        |
        v
  [Fermentation Barrel]  -->  [Wine]
        |                       Aging duration improves quality
        v
  [Bottling Station]  -->  [Wine Bottles]
```

---

##### Cheese Production

```
  [Milk Bucket]
        |
        v
  [Curdling Vat]  -->  [Cheese Curds]
        |
        v
  [Cheese Press]  -->  [Cheese Wheel]
        |
        v
  [Aging Shelf]  -->  [Aged Cheese]
                        Quality improves with aging time
```

---

##### Honey Production

```
  [Bee Hive]  -->  [Honeycomb]
        |
        v
  [Honey Extractor]  -->  [Raw Honey]
        |
        v
  [Filtering Station]  -->  [Filtered Honey]
        |
        v
  [Bottling Station]  -->  [Honey Jars]
```

---

##### Chocolate Production

```
  [Cocoa Beans]
        |
        v
  [Roasting Drum]  -->  [Roasted Cocoa]
        |
        v
  [Grinding Mill]  -->  [Cocoa Mass]
        |
        v
  [Conching Machine]  -->  [Chocolate Mixture]
        |
        v
  [Mold Station]  -->  [Chocolate Bars]
```

---

##### Beer Production

```
  [Barley / Wheat]
        |
        v
  [Malting Floor]  -->  [Malt]
        |
        v
  [Mash Tun]  -->  [Wort]
        |
        v
  [Brew Kettle]  +  [Hops]  -->  [Boiled Wort]
        |
        v
  [Fermenter]  -->  [Beer]
        |
        v
  [Keg / Bottle]  -->  [Finished Beer]
```

---

**Production Framework (`production/` package):**

| Component | Description |
|---|---|
| `production/core/` | Shared production logic, base classes |
| `production/growth/` | Growth stage management, timers |
| `production/config/` | Production chain configuration |
| `production/data/` | Data serialization and persistence |
| `production/items/` | Shared production item base classes |
| `production/blocks/` | Shared production block base classes |
| `production/blockentity/` | Shared block entity base classes |
| `production/nbt/` | NBT serialization for production data |
| `ProductionSize` | Enum for equipment size variants |

---

### 6. Vehicle System

A complete vehicle system spanning 114 files, covering chassis types, engines, tires, fuel mechanics, vehicle workshops, license plates, and OBJ model rendering through CoreLib.

**Vehicle Components:**

| Component | Options | Details |
|---|---|---|
| Chassis Types | 5 | Limousine, Van, Truck, Offroad (SUV), Luxus (Sports) |
| Engine Types | 3 | Normal Motor, Performance Motor, Performance 2 Motor (upgrade tiers 0/1/2) |
| Tire Types | 7 | Standard, Sport, Premium, Winter, Offroad, All-Terrain, Heavy Duty |
| Fenders | 3 | Basic, Chrome, Sport |
| Fuel Tanks | 3 | 5.5L, 7.5L, 10L |
| Modules | 3 | Cargo, Fluid, License Plate Holder |

**Features:**
- **Fuel system** with diesel and gasoline fuel types, fuel cans (empty/full), and fuel station blocks for refueling
- **Workshop system** with vehicle workshop blocks for storage, retrieval, maintenance, and upgrades
- **License plate system** with customizable plate text
- **OBJ model support** via CoreLib for detailed 3D vehicle models with proper rendering
- **Vehicle damage** system with durability, collision damage, and repair mechanics using maintenance kits
- **Towing integration** for abandoned or illegally parked vehicles (see Towing System)
- **Vehicle sounds** for engine start, idle, driving, horn, and collisions
- **Physics-based movement** with speed, acceleration, braking, and handling varying by component configuration
- **Vehicle creative tab** (`ModCreativeTabs`) for easy access in creative mode
- **Vehicle constants** (`VehicleConstants`) for centralized configuration values
- **Mixin integration** (`MixinConnector`) for rendering pipeline modifications

**Package Structure:**

| Package | Contents |
|---|---|
| `vehicle/entity/` | Vehicle entity definitions and behavior |
| `vehicle/vehicle/` | Vehicle data models, configurations |
| `vehicle/blocks/` | Fuel stations, vehicle workshops |
| `vehicle/items/` | Parts, fuel, tools, keys |
| `vehicle/gui/` | Vehicle-related GUI screens |
| `vehicle/fuel/` | Fuel types, consumption calculations |
| `vehicle/sounds/` | Vehicle sound events |
| `vehicle/net/` | Vehicle network packets |
| `vehicle/events/` | Vehicle event handlers |
| `vehicle/util/` | Vehicle utility classes |
| `vehicle/fluids/` | Fluid types for fuel |
| `vehicle/mixins/` | Rendering mixins |

---

### 7. Smartphone System

An in-game smartphone with 11+ applications providing access to most mod features through a unified mobile interface. Opening the smartphone activates PvP protection to prevent combat exploitation.

**Apps:**

| App | Screen Class | Description |
|---|---|---|
| Map | (integrated) | City minimap and navigation |
| Dealer | `DealerAppScreen` | Browse and purchase from dealers |
| Products | `ProductsAppScreen` | View available production items and prices |
| Order | `OrderAppScreen` | Place and track delivery orders |
| Contacts | `ContactsAppScreen` | Manage player and NPC contacts with detail view (`ContactDetailScreen`) |
| Messages | `MessagesAppScreen` | Send and receive text messages |
| Plot | `PlotAppScreen` | View plot information, ownership, and listings |
| Settings | `SettingsAppScreen` | Configure smartphone preferences |
| Bank | `BankAppScreen` | Mobile banking: balance, transfers, history |
| Crime Stats | `CrimeStatsAppScreen` | View personal crime record and wanted status |
| Chat | `ChatScreen` | In-game communication channels |
| Gang | `GangAppScreen` | Gang management and mission tracking |
| Achievements | `AchievementAppScreen` | View unlocked achievements and progress |
| Producer Level | `ProducerLevelAppScreen` | View production XP and unlocks |
| Towing Service | `TowingServiceAppScreen` | Request towing or view impounded vehicles |
| Membership | `MembershipSelectionScreen` | Manage membership subscriptions |
| Scenario Editor | `ScenarioEditorScreen` | Create and edit gang scenarios (admin) |
| Towing Yard Selection | `TowingYardSelectionScreen` | Choose towing destination |

**PvP Protection:**
- Players are immune to damage while the smartphone GUI is open (`SmartphoneProtectionHandler`)
- Attackers who hit a smartphone-using player receive +1 wanted star
- Prevents unfair combat situations where players cannot defend themselves

**Client-Side Infrastructure:**

| Class | Responsibility |
|---|---|
| `SmartphoneScreen` | Main smartphone GUI container and app launcher |
| `SmartphoneKeyHandler` | Keybind registration and toggle handling |
| `SmartphonePlayerHandler` | Player-specific smartphone state management |
| `SmartphoneProtectionHandler` | PvP immunity enforcement |
| `SmartphoneTracker` | Tracks which players have phones open server-wide |
| `SmartphoneNetworkHandler` | Client-server data synchronization |
| Additional screens | `ConfirmDialogScreen`, `InputDialogScreen`, `CombinationLockScreen` |

---

### 8. Warehouse System

A large-scale storage system with 32 slots holding up to 1,024 items each, automatic deliveries, NPC merchant integration, and market system bridging.

**Features:**
- **32 storage slots**, each holding up to **1,024 items** (total capacity: 32,768 items)
- **Auto-delivery system**: New stock delivered every 3 in-game days (configurable)
- **NPC integration**: Merchant NPCs restock their shops from connected warehouses
- **Market bridge** (`WarehouseMarketBridge`): Direct integration with the dynamic market for automatic pricing based on warehouse stock levels (`WarehouseStockLevel`)
- **Shop linking**: Connect warehouses to shop plots via `/warehouse setshop <shopId>`
- **State payment**: Government treasury funds delivery costs automatically
- **Revenue tracking**: Income and expense monitoring per warehouse
- **Warehouse commands** for full inventory management

**Usage Flow:**
```
1. Admin places a Warehouse block
2. Link to Shop Plot:     /warehouse setshop <shopId>
3. Link to NPC Merchant:  /npc <name> warehouse set
4. Add items:             /warehouse add <item> <amount>
5. NPCs automatically sell items from the warehouse
6. Auto-delivery refills stock every 3 days
7. State account is charged for delivery costs
```

---

### 9. Dynamic Market System

A supply-and-demand pricing system that adjusts item prices based on market activity, creating a living economy that responds to player behavior.

**Features:**
- **Supply/demand pricing**: Prices increase when items are scarce and decrease when oversupplied
- **Price multiplier range**: 0.5x to 2.0x of base price, enforced by `PriceBounds`
- **Unified price calculator** (`UnifiedPriceCalculator`) ensuring consistent pricing across all shop, NPC, and warehouse transactions
- **Economic cycles** (`EconomyCycle`, `EconomyCyclePhase`) simulating boom and bust periods affecting all prices
- **Global economy tracker** (`GlobalEconomyTracker`) monitoring overall server economic health
- **Economic events** (`EconomicEvent`) triggering special market conditions (shortages, surpluses, etc.)
- **Warehouse-market bridge** (`WarehouseMarketBridge`) for automatic supply tracking based on warehouse stock
- **Item categorization** (`ItemCategory`) for grouping items into market sectors
- **Price history** tracking for trend analysis

---

## Additional Systems

### MapView System

A comprehensive minimap and world map system spanning **122 files**, providing players with real-time navigation, plot boundary visualization, NPC location markers, and territory overlays. Uses Mixin (`MixinConnector`, Mixin 0.8.5 + MixinExtras 0.5.0) for deep integration with Minecraft's rendering pipeline.

### Gang System

An organized crime system with full gang management, progression, and missions.

**Features:**
- **Gang creation and management** with hierarchical rank structures via `GangRank` (Boss, Underboss, Member, Recruit)
- **Gang reputation** (`GangReputation`) affecting NPC behavior and police response
- **Gang perks** (`GangPerk`) unlocked through leveling (e.g., reduced police attention, better prices, shared resources)
- **Level requirements** (`GangLevelRequirements`) with multiple XP sources (`GangXPSource`) from missions, territory control, production, and crime
- **Gang missions** (`mission/` package) with objectives, rewards, and cooperative gameplay
- **Scenario editor** (`ScenarioEditorScreen`) for admins to create custom gang events and storylines
- **Member management** (`GangMemberData`) with join dates, contribution tracking, and activity stats
- **Network synchronization** (`network/` package) for multiplayer gang state
- **Dedicated smartphone app** (`GangAppScreen`) for mobile gang management

**Key Classes:** `Gang`, `GangManager`, `GangCommand`, `GangRank`, `GangReputation`, `GangPerk`, `GangXPSource`, `GangLevelRequirements`, `GangMemberData`

### Territory System

A territory control system allowing gangs and factions to claim and contest regions of the map.

**Features:**
- **Territory definitions** with typed regions (`TerritoryType`) for different strategic values
- **Territory tracking** (`TerritoryTracker`) with real-time state monitoring
- **Territory management** (`TerritoryManager`) for claiming, defending, contesting, and losing territory
- **Map command** (`MapCommand`) for visualizing territory boundaries and ownership
- **Network packets** (`network/` package) for multiplayer territory synchronization

**Key Classes:** `Territory`, `TerritoryManager`, `TerritoryTracker`, `TerritoryType`, `MapCommand`

### Lock System

A 5-tier door and container locking system with physical keys, key blanks, combination codes, lock picking, key duplication, and alarm integration with the police system.

**Lock Types:**

| Lock Type | Pick Chance | Key Duration | Key Uses | Has Code | Code Rotation | Triggers Alarm | Required Blank |
|---|---|---|---|---|---|---|---|
| Simple | 80% | 7 days | 100 | No | N/A | No | Copper |
| Security | 40% | 3 days | 30 | No | N/A | No | Iron |
| High Security | 10% | 12 hours | 10 | No | N/A | Yes | Netherite |
| Combination | 0% (brute-force) | N/A | N/A | Yes | Permanent | No | N/A |
| Dual Lock | 5% | 12 hours | 10 | Yes | Rotates daily | Yes | Netherite |

**Key Origins and Degradation:**

| Origin | Duration Modifier | Uses Modifier |
|---|---|---|
| Original | 100% | 100% |
| Copy | 50% | 50% |
| Stolen | 25% | 25% |

**Features:**
- **Lock picking** with configurable success rates; failed attempts on High Security and Dual Locks trigger an alarm that increases the picker's wanted level
- **Key duplication** with degraded performance (copies are weaker than originals; stolen keys are weakest)
- **Key blank tiers**: Copper (Simple locks), Iron (Security locks), Netherite (High Security and Dual locks)
- **Combination lock GUI** (`CombinationLockScreen`) for entering numeric codes
- **Daily code rotation** on Dual Locks for enhanced security
- **Door lock handler** (`DoorLockHandler`) for automatic lock checking on all door and container interactions
- **Lock data persistence** (`LockData`) via `LockManager`

**Key Classes:** `LockManager`, `LockType`, `LockData`, `LockCommand`, `DoorLockHandler`, `LockType.KeyOrigin`

### Towing System

A vehicle impound system for illegally parked, abandoned, or confiscated vehicles.

**Features:**
- **Towing yard plots** (`TOWING_YARD` plot type) with individual parking spots (`TowingYardParkingSpot`)
- **Towing service registry** (`TowingServiceRegistry`) for managing tow operator companies
- **Towing invoices** (`TowingInvoiceData`) with itemized charges
- **Towing transactions** (`TowingTransaction`) with full financial tracking
- **Membership tiers** (`MembershipTier`) with `MembershipData` for reduced towing fees and priority service
- **Smartphone integration**: `TowingServiceAppScreen` for requesting towing, `TowingYardSelectionScreen` for choosing impound destinations
- **Menu system** (`menu/` package) for in-world towing interactions
- **Network packets** (`network/` package) for multiplayer synchronization

### Level and XP System

A progression system tracking player experience across production and other activities, gating access to advanced features and recipes.

**Features:**
- **Producer levels** (`ProducerLevel`) with XP-based progression and named tiers
- **XP sources** (`XPSource`) earned from production, sales, quests, and other activities
- **Unlock categories** (`UnlockCategory`) gating access to advanced recipes, equipment tiers, and production chains
- **Unlockable content** (`Unlockable`) tied to specific level thresholds
- **Level requirements** (`LevelRequirements`) defining XP thresholds per level
- **Producer level data** (`ProducerLevelData`) for per-player persistence
- **Client-side rendering** (`client/` package) for level display and progress bars
- **Network synchronization** (`network/` package) for multiplayer state
- **Smartphone app** (`ProducerLevelAppScreen`) showing current level, XP, and available unlocks

### Achievement System

A comprehensive achievement tracking system with ~35 achievements across 4 used categories, rewarding players for milestones in production, economy, social, crime, and exploration activities.

**Features:**
- **~35 achievements** across 4 used categories: Production, Economy, Social, Crime, and Exploration
- **5 difficulty tiers**: Bronze, Silver, Gold, Diamond, and Platinum with increasing rewards
- **Monetary rewards** scaling from 100 EUR (Bronze) to 50,000 EUR (Platinum)
- **Automatic tracking** of player actions and progress via event listeners
- **Network synchronization** for multiplayer achievement state
- **Smartphone app** (`AchievementAppScreen`) for viewing progress and unlocked achievements
- **Persistent data** (`AchievementData`, `PlayerAchievements`) stored per player

**Key Classes:** `AchievementManager`, `AchievementTracker`, `Achievement`, `AchievementCategory`, `AchievementTier`, `AchievementData`, `PlayerAchievements`

### Messaging System

A player-to-player and player-to-NPC messaging system with persistent message history and reputation-based NPC interactions.

**Features:**
- **Player-to-player messaging** with real-time delivery and notification
- **Player-to-NPC messaging** with reputation-based response behavior
- **Persistent message history** (`Message`) stored per player
- **Reputation system** affecting NPC willingness to respond and message tone
- **Network synchronization** (`network/` package) for real-time message delivery
- **Smartphone integration** via `MessagesAppScreen` and `ContactsAppScreen`
- **Contact management** with player and NPC contact lists

**Key Classes:** `MessageManager`, `Message`, `MessageNotificationOverlay`, `MessageNetworkHandler`

### Utility System

A water and electricity infrastructure system for plots, adding an ongoing maintenance cost to property ownership.

**Features:**
- **Utility categories** (`UtilityCategory`) for water and electricity services
- **Plot utility data** (`PlotUtilityData`) tracking consumption per plot
- **Consumption monitoring** (`UtilityConsumptionData`) with metered billing
- **Utility registry** (`UtilityRegistry`) for registering blocks that consume utilities
- **Consumer interface** (`IUtilityConsumer`) implemented by production blocks that require water or electricity
- **Event handler** (`UtilityEventHandler`) for automatic utility processing and billing
- **Plot utility management** (`PlotUtilityManager`) for toggling services on/off per plot
- **Commands** (`commands/` package) for viewing and managing utility usage (`/utility`, `/strom`, `/wasser`)

---

## Commands Reference

ScheduleMC registers **22 root commands** (170 executable nodes). Most administrative commands require permission level 2 (`hasPermission(2)`); player-facing commands (e.g. `/gang`, `/lock`, `/bounty`, `/utility`, `/market`) are available to everyone. The complete, source-verified syntax of every command is documented in the wiki: **[wiki/Commands.md](wiki/Commands.md)**.

| Root command | Source | Purpose |
|---|---|---|
| `/plot` | `PlotCommand.java` | Create/administrate plots, warehouse links, apartments (`create <type> <name> [price]`, `setowner`, `settype`, `setpurchasable`, `apartment ...`) |
| `/money` | `MoneyCommand.java` | Admin balance management (`set`, `give`, `take`, `history`) |
| `/state` | `StateCommand.java` | State treasury |
| `/hospital` | `HospitalCommand.java` | Hospital spawn and fee |
| `/npc` | `NPCCommand.java` | NPC configuration (movement, schedule, leisure, inventory, wallet, warehouse) |
| `/admintools` | `AdminToolsCommand.java` | Admin tools (entity remover) |
| `/prison`, `/bail`, `/jailtime` | `PrisonCommand.java` | Prisons, bail, remaining jail time |
| `/bounty` | `BountyCommand.java` | Bounty system |
| `/crimerecord` | `CrimeRecordCommand.java` | Crime records |
| `/gang` | `GangCommand.java` | Gang management and admin tools |
| `/lock` | `LockCommand.java` | Lock codes, authorization, info (addressed by lock ID) |
| `/secretdoor` | `SecretDoorCommand.java` | Secret door size/toggle/info |
| `/warehouse` | `WarehouseCommand.java` | Warehouse administration |
| `/market` | `MarketCommand.java` | Dynamic market information |
| `/utility`, `/strom`, `/wasser` | `UtilityCommand.java` | Utility consumption and costs |
| `/map` | `MapCommand.java` | Territory map |
| `/admin` | `AdminCommand.java` | Producer level / XP administration |
| `/health` | `HealthCommand.java` | System health checks (41 subcommands) |

---

## Items Reference

ScheduleMC registers about **419 item IDs** across all systems (see [wiki/Items.md](wiki/Items.md) for every ID). Per-category overview:

| Category | Count | Key Features |
|---|---|---|
| Economy | 4 | Wallet (cash), plot wand, universal packaging, cash block item |
| NPC Tools | 5 | Admin tools for NPC spawning, scheduling, and removal |
| Lock | 13 | 5 lock types, 3 key tiers, lock picks, 3 hacking tools |
| Tobacco | 26 | 4 strains, fresh/dried/fermented leaves, tools, soil, packaging |
| Cannabis | 9 | 4 strains, 4-stage processing, hash, oil, trim |
| Coca | 12 | 3 strains, cocaine/crack chain, chemicals |
| Poppy | 10 | 3 strains, opium/morphine/heroin chain |
| Meth | 8 | 4 chemicals, 4-step synthesis |
| LSD | 6 | Ergot-based lab synthesis, blotter production |
| MDMA | 6 | Safrol synthesis, pill press minigame |
| Mushroom | 12 | 3 strains, mist bags, climate-controlled growth |
| Beer | 30 | 3 grains, 4 yeasts, 4 hops, full brewing chain |
| Wine | 21 | 4 grape varieties, aging system |
| Coffee | 21 | 4 varieties, wet processing, roasting, grinding |
| Cheese | 7 | Universal cheese wheel (variety in NBT), curd, whey, packaging |
| Chocolate | 35 | Bean-to-bar, additives, molds, finished products |
| Honey | 22 | Beekeeping, by-products, tools |
| Vehicle | 19 | 5 vehicles, 7 tires, tools (parts are `PartRegistry` IDs) |
| Weapons | 28 | Guns, magazines, ammo, melee, grenades, attachments, fire-mode upgrades |

---

## Blocks Reference

ScheduleMC adds **145 registered blocks** across all systems.

| Category | Count | Block Examples |
|---|---|---|
| **Tobacco** | 21 | Tobacco Pots (4 tiers: Terracotta/Ceramic/Iron/Golden), Tobacco Plants (4 strains), Drying Racks (3 sizes), Fermentation Barrels (3 sizes), Packaging Tables (3 sizes), Grow Lights (3 tiers), Sink |
| **Cannabis** | 9 | Cannabis Plants (4 strains), Drying Rack, Trimming Station, Curing Jar, Hash Press, Oil Extractor |
| **Coca** | 9 | Coca Plants (2 strains), Extraction Vats (3 sizes), Refineries (3 sizes), Crack Cooker |
| **Poppy** | 7 | Poppy Plants (3 strains), Scoring Machine, Opium Press, Cooking Station, Heroin Refinery |
| **Meth** | 4 | Chemistry Mixer, Reduction Vessel, Crystallizer, Vacuum Dryer |
| **LSD** | 4 | Fermentation Tank, Distillation Apparatus, Micro Dosing Station, Perforation Press |
| **MDMA** | 3 | Reaction Vessel, Drying Oven, Pill Press |
| **Mushroom** | 4 | Climate Lamps (3 tiers), Water Tank |
| **Coffee** | 10 | Coffee Plants (4 strains), Wet Processing Station, Coffee Roasters (3 sizes), Coffee Grinder, Packaging Table |
| **Wine** | 16 | Grapevine, Grapevine Pots (4 varieties), Crushing Station, Wine Presses (3 sizes), Fermentation Tanks (3 sizes), Aging Barrels (3 sizes), Bottling Station |
| **Cheese** | 9 | Pasteurization Station, Curdling Vat, Cheese Presses (3 sizes), Aging Caves (3 sizes), Packaging Station |
| **Honey** | 14 | Beehives (3 tiers: Basic/Advanced/Apiary), Extractors (2: Standard/Centrifugal), Filtering Station, Processing Station, Creaming Station, Aging Chambers (3 sizes), Bottling Station, Storage Barrel, Display Case |
| **Chocolate** | 15 | Roasting Station, Winnowing Machine, Grinding Mill, Pressing Station, Conching Machines (3 sizes), Tempering Station, Molding Stations (3 sizes), Cooling Tunnel, Enrobing Machine, Wrapping Station, Storage Cabinet |
| **Beer** | 12 | Malting Station, Mash Tun, Brew Kettles (3 sizes), Fermentation Tanks (3 sizes), Conditioning Tanks (3 sizes), Bottling Station |
| **Economy** | 2 | ATM Block, Cash Block |
| **Plot** | 2 | Plot Info Block, Industrial Floor |
| **Warehouse** | 1 | Warehouse Block |
| **Vehicle** | 4 | Fuel Station, Fuel Station Top, Vehicle Workshop, Bio Diesel Fluid |
| **TOTAL** | **145** | (per-category counts are approximate) |

---

## API Overview

ScheduleMC exposes a comprehensive public API through the `ScheduleMCAPI` singleton class, providing 12 modules for external mod integration. The API uses a double-checked locking singleton pattern for thread-safe initialization and interface-based abstractions for clean separation between API contracts and internal implementations.

**API Entry Point:** `de.rolandsw.schedulemc.api.ScheduleMCAPI`

### API Modules

| # | Module | Interface | Package | Description |
|---|---|---|---|---|
| 1 | Economy | `IEconomyAPI` | `api.economy` | Account management, deposits, withdrawals, transfers, balance queries |
| 2 | Plot | `IPlotAPI` | `api.plot` | Plot queries, ownership checks, protection status |
| 3 | Production | `IProductionAPI` | `api.production` | Production chain access, custom plant registration |
| 4 | NPC | `INPCAPI` | `api.npc` | NPC spawning, schedule management, dialogue, quests |
| 5 | Police | `IPoliceAPI` | `api.police` | Wanted level management, crime detection, prison |
| 6 | Warehouse | `IWarehouseAPI` | `api.warehouse` | Warehouse inventory, deliveries, stock queries |
| 7 | Messaging | `IMessagingAPI` | `api.messaging` | Player-to-player and system message sending |
| 8 | Smartphone | `ISmartphoneAPI` | `api.smartphone` | Custom app registration, push notifications |
| 9 | Vehicle | `IVehicleAPI` | `api.vehicle` | Vehicle spawning, fuel management, damage, customization |
| 10 | Achievement | `IAchievementAPI` | `api.achievement` | Achievement registration, progress tracking, rewards |
| 11 | Market | `IMarketAPI` | `api.market` | Price queries, supply/demand data, market events |
| 12 | PlotModAPI (legacy) | `PlotModAPI` | `api` | Legacy plot API for backward compatibility |

All API implementations reside in the `api.impl` package and are registered during mod initialization.

### Code Examples

**Getting the API Instance and Checking Status:**

```java
import de.rolandsw.schedulemc.api.ScheduleMCAPI;

ScheduleMCAPI api = ScheduleMCAPI.getInstance();

// Check if all subsystems are initialized
if (api.isInitialized()) {
    System.out.println("ScheduleMC API v" + api.getVersion() + " is ready!");
    System.out.println(api.getStatus());  // Prints status of each subsystem
}
```

**Economy API -- Managing Player Funds:**

```java
import de.rolandsw.schedulemc.api.economy.IEconomyAPI;
import java.util.UUID;

IEconomyAPI economy = ScheduleMCAPI.getInstance().getEconomyAPI();
UUID playerUUID = player.getUUID();

// Deposit 1000 Euro into a player's bank account
economy.deposit(playerUUID, 1000.0);

// Check balance
double balance = economy.getBalance(playerUUID);

// Transfer between players
economy.transfer(senderUUID, receiverUUID, 500.0);
```

**Plot API -- Querying Plot Information:**

```java
import de.rolandsw.schedulemc.api.plot.IPlotAPI;
import de.rolandsw.schedulemc.region.PlotRegion;
import net.minecraft.core.BlockPos;
import java.util.Optional;

IPlotAPI plots = ScheduleMCAPI.getInstance().getPlotAPI();

// Get the plot at a specific world position
Optional<PlotRegion> plot = plots.getPlotAt(new BlockPos(100, 64, 200));

plot.ifPresent(p -> {
    System.out.println("Plot: " + p.getName());
    System.out.println("Type: " + p.getType());
    System.out.println("Owner: " + p.getOwner());
});
```

**Production API -- Registering a Custom Plant:**

```java
import de.rolandsw.schedulemc.api.production.IProductionAPI;

IProductionAPI production = ScheduleMCAPI.getInstance().getProductionAPI();

// Register a custom plant type for your addon mod
production.registerCustomPlant(/* your plant definition */);
```

**Police API -- Managing Wanted Levels:**

```java
import de.rolandsw.schedulemc.api.police.IPoliceAPI;

IPoliceAPI police = ScheduleMCAPI.getInstance().getPoliceAPI();

// Get a player's current wanted level (0-5 stars)
int stars = police.getWantedLevel(playerUUID);

// Add wanted stars for a crime
police.addWantedLevel(playerUUID, 2);

// Clear wanted level (admin action)
police.clearWantedLevel(playerUUID);
```

**Market API -- Querying Dynamic Prices:**

```java
import de.rolandsw.schedulemc.api.market.IMarketAPI;

IMarketAPI market = ScheduleMCAPI.getInstance().getMarketAPI();

// Get the current market price for an item
// Price includes supply/demand multiplier (0.5x to 2.0x base)
double price = market.getCurrentPrice(item);
```

**Smartphone API -- Registering a Custom App:**

```java
import de.rolandsw.schedulemc.api.smartphone.ISmartphoneAPI;

ISmartphoneAPI smartphone = ScheduleMCAPI.getInstance().getSmartphoneAPI();

// Register a custom smartphone app from your addon mod
smartphone.registerApp(myCustomApp);
```

**NPC API -- Spawning and Configuring NPCs:**

```java
import de.rolandsw.schedulemc.api.npc.INPCAPI;

INPCAPI npcs = ScheduleMCAPI.getInstance().getNPCAPI();

// Spawn a merchant NPC at a location
npcs.spawnNPC(worldPosition, NPCType.MERCHANT, "Shop Owner Hans");
```

---

## Development Guide

### Prerequisites

- **Java Development Kit (JDK) 17** or later ([Adoptium](https://adoptium.net/) recommended)
- **Gradle** (wrapper included via `gradlew` -- no separate installation needed)
- **Git** for version control
- **IDE**: IntelliJ IDEA or Eclipse (both supported via Gradle IDE plugins)
- **RAM**: At least 3 GB for Gradle builds (`org.gradle.jvmargs=-Xmx3G`), 2 GB for tests

### Building from Source

```bash
# Clone the repository
git clone https://github.com/Minecraft425HD/ScheduleMC.git
cd ScheduleMC

# Build the mod (generates the JAR in build/libs/)
./gradlew build

# The compiled JAR will be located at:
# build/libs/schedulemc-3.9.0-beta.jar
```

### Running in Development

```bash
# Set up IDE workspace
./gradlew eclipse          # For Eclipse
# For IntelliJ IDEA: import as Gradle project directly

# Run the Minecraft client in development mode
./gradlew runClient

# Run the Minecraft server in development mode (--nogui)
./gradlew runServer

# Run data generators (outputs to src/generated/resources/)
./gradlew runData

# Run Forge game test server (automated in-game tests)
./gradlew runGameTestServer

# Run unit tests
./gradlew test

# Run tests with JaCoCo coverage report
./gradlew test jacocoTestReport
# HTML report: build/reports/jacoco/test/html/index.html

# Run full check (tests + coverage verification)
./gradlew check
```

### Project Structure

> Package overview of **1,569 main Java files**, **41 test files** and **1,860 resource files** (generated with `python3 scripts/generate_project_tree.py packages`). The complete file-level tree lives in [docs/PROJECT_STRUCTURE.md](docs/PROJECT_STRUCTURE.md).

```
ScheduleMC/
├── .github/workflows/
│   ├── ci.yml
│   └── restore-full-docs.yml
├── config/
│   ├── plotmod_economy.json
│   ├── plotmod_economy.json.backup_2026-06-11_07-31-53.gz
│   ├── plotmod_economy.json.backup_2026-06-11_07-36-37.gz
│   └── plotmod_economy.json.backup_2026-06-11_07-40-08.gz
├── docs/
│   ├── API_REFERENCE.md
│   ├── ARCHITECTURE.md
│   ├── CHANGELOG.md
│   ├── CLAUDE_IMPLEMENTATION_BRIEF.md
│   ├── CLAUDE_IMPLEMENTATION_BRIEF_02_DEDUP.md
│   ├── CODEBASE_AUDIT_2026-04-10.md
│   ├── CONFIGURATION.md
│   ├── DEEPSCAN_ANALYSE_2026-04-10.md
│   ├── DEVELOPER_GUIDE.md
│   ├── HARDCODED_STRING_SCAN_2026-04-14.md
│   ├── I18N_MIGRATION_PLAN.md
│   ├── PROJECT_STRUCTURE.md
│   ├── README_ERRATA.md
│   ├── REPO_METRICS.md
│   ├── TASK_VORSCHLAEGE_2026-04-14.md
│   ├── TESTING.md
│   ├── TOWING_NPC_INVOICE_SCREEN.md
│   ├── TOWING_SYSTEM_SETUP.md
│   └── VERSION.md
├── gradle/wrapper/
│   ├── gradle-wrapper.jar
│   └── gradle-wrapper.properties
├── scripts/
│   ├── check-german-strings.sh
│   ├── generate_repo_metrics.sh
│   ├── local_quality_pipeline.sh
│   ├── quality_baseline.env
│   ├── quality_guard.sh
│   ├── repo_hygiene_check.sh
│   ├── restore_full_docs.py
│   ├── run_gradle_tests.sh
│   ├── sync_catalogs.py
│   └── toolchain_check.sh
├── src/
│   ├── main/
│   │   ├── java/de/rolandsw/schedulemc/
│   │   │   ├── achievement  (11 files)
│   │   │   ├── api  (24 files)
│   │   │   ├── beer  (62 files)
│   │   │   ├── cannabis  (32 files)
│   │   │   ├── cheese  (52 files)
│   │   │   ├── chocolate  (69 files)
│   │   │   ├── client  (60 files)
│   │   │   ├── coca  (36 files)
│   │   │   ├── coffee  (49 files)
│   │   │   ├── commands  (5 files)
│   │   │   ├── config  (7 files)
│   │   │   ├── data  (1 file)
│   │   │   ├── economy  (67 files)
│   │   │   ├── events  (4 files)
│   │   │   ├── fan  (4 files)
│   │   │   ├── gang  (32 files)
│   │   │   ├── gui  (1 file)
│   │   │   ├── honey  (60 files)
│   │   │   ├── items  (2 files)
│   │   │   ├── level  (12 files)
│   │   │   ├── lock  (17 files)
│   │   │   ├── lsd  (22 files)
│   │   │   ├── managers  (5 files)
│   │   │   ├── mapview  (125 files)
│   │   │   ├── market  (4 files)
│   │   │   ├── mdma  (21 files)
│   │   │   ├── messaging  (10 files)
│   │   │   ├── meth  (23 files)
│   │   │   ├── mission  (19 files)
│   │   │   ├── ModCreativeTabs.java
│   │   │   ├── multiblock  (2 files)
│   │   │   ├── mushroom  (15 files)
│   │   │   ├── network  (1 file)
│   │   │   ├── npc  (202 files)
│   │   │   ├── package-info.java
│   │   │   ├── player  (8 files)
│   │   │   ├── poppy  (29 files)
│   │   │   ├── production  (43 files)
│   │   │   ├── region  (20 files)
│   │   │   ├── ScheduleMC.java
│   │   │   ├── secretdoors  (22 files)
│   │   │   ├── territory  (11 files)
│   │   │   ├── tobacco  (90 files)
│   │   │   ├── towing  (15 files)
│   │   │   ├── util  (26 files)
│   │   │   ├── utility  (8 files)
│   │   │   ├── vehicle  (114 files)
│   │   │   ├── warehouse  (20 files)
│   │   │   ├── weapon  (45 files)
│   │   │   └── wine  (63 files)
│   │   └── resources/
│   │       ├── assets  (1848 files)
│   │       ├── data  (7 files)
│   │       ├── log4j2.xml  (1 file)
│   │       ├── META-INF  (1 file)
│   │       ├── pack.mcmeta  (1 file)
│   │       ├── schedulemc-server.toml  (1 file)
│   │       └── schedulemc.mixins.json  (1 file)
│   └── test/
│       ├── java/de/rolandsw/schedulemc/
│       │   ├── commands  (1 file)
│       │   ├── economy  (9 files)
│       │   ├── gang  (3 files)
│       │   ├── integration  (3 files)
│       │   ├── mapview  (1 file)
│       │   ├── mission  (1 file)
│       │   ├── npc  (4 files)
│       │   ├── production  (4 files)
│       │   ├── region  (2 files)
│       │   ├── test  (2 files)
│       │   ├── tobacco  (1 file)
│       │   ├── util  (4 files)
│       │   ├── vehicle  (5 files)
│       │   └── warehouse  (1 file)
│       └── resources/mockito-extensions/
│           └── org.mockito.plugins.MockMaker
├── wiki/
│   ├── features/
│   │   ├── Achievement-System.md
│   │   ├── Economy-System.md
│   │   ├── Gang-System.md
│   │   ├── Level-System.md
│   │   ├── Lock-System.md
│   │   ├── MapView-System.md
│   │   ├── Market-System.md
│   │   ├── Messaging-System.md
│   │   ├── Mission-System.md
│   │   ├── NPC-System.md
│   │   ├── Player-Settings-System.md
│   │   ├── Plot-System.md
│   │   ├── Police-Crime-System.md
│   │   ├── Secret-Doors-System.md
│   │   ├── Smartphone-System.md
│   │   ├── Territory-System.md
│   │   ├── Towing-System.md
│   │   ├── Tutorial-System.md
│   │   ├── Utility-System.md
│   │   ├── Vehicle-System.md
│   │   ├── Warehouse-System.md
│   │   └── Weapon-System.md
│   ├── production/
│   │   ├── Beer-System.md
│   │   ├── Cannabis-System.md
│   │   ├── Cheese-System.md
│   │   ├── Chocolate-System.md
│   │   ├── Coca-System.md
│   │   ├── Coffee-System.md
│   │   ├── Honey-System.md
│   │   ├── LSD-System.md
│   │   ├── MDMA-System.md
│   │   ├── Meth-System.md
│   │   ├── Mushroom-System.md
│   │   ├── Poppy-System.md
│   │   ├── Tobacco-System.md
│   │   └── Wine-System.md
│   ├── Blocks.md
│   ├── Commands.md
│   ├── FAQ.md
│   ├── Getting-Started.md
│   ├── Home.md
│   ├── Items.md
│   └── Production-Systems.md
├── .gitignore
├── build.gradle
├── CLAUDE.md
├── gitignore
├── gradle.properties
├── gradlew
├── gradlew.bat
├── LICENSE
├── pmd-ruleset.xml
├── README.md
├── run-pmd.sh
├── settings.gradle
├── spotbugs-exclude.xml
├── TEXTURES_LIST.md
└── update.json
```

### Technology Stack

| Technology | Version | Purpose |
|---|---|---|
| Java | 17 | Primary programming language (Mojang ships Java 17 with MC 1.18+) |
| Minecraft Forge | 47.4.0 | Mod loader, event bus, registry system, networking |
| Minecraft | 1.20.1 | Target game version |
| CoreLib | 1.20.1-1.1.1 | OBJ model rendering, GUI utilities, networking helpers |
| Gson | 2.10.1 | JSON serialization/deserialization for data persistence |
| Mixin | 0.8.5 | Bytecode modification for MapView rendering integration |
| MixinExtras | 0.5.0 | Enhanced Mixin features (expression targets, wrappers) |
| JUnit 5 (Jupiter) | 5.10.1 | Unit testing framework with parameterized tests |
| Mockito | 5.8.0 | Mocking framework with JUnit 5 extension |
| AssertJ | 3.24.2 | Fluent assertion library for readable test assertions |
| JaCoCo | 0.8.11 | Code coverage analysis with HTML/XML reporting |
| Gradle | 6.x+ | Build system with ForgeGradle plugin |
| Official Mappings | 1.20.1 | Mojang official field/method name mappings |

### Design Patterns

The codebase employs the following design patterns consistently across all systems:

| Pattern | Usage | Examples |
|---|---|---|
| **Singleton** | Thread-safe single instances for central managers | `ScheduleMCAPI` (double-checked locking), `EconomyManager`, `PlotManager`, `CrimeManager` |
| **Observer / Event Bus** | Decoupled cross-system communication via Forge events | `PlayerJoinHandler`, `BlockProtectionHandler`, `UtilityEventHandler`, `RespawnHandler`, `NPCStealingHandler`, `BusinessMetricsUpdateHandler` |
| **Strategy** | Interchangeable algorithms for NPC behavior and economy | 9 NPC AI goal strategies (`MoveToHomeGoal`, `PolicePatrolGoal`, etc.) + 5 behavior actions, `EconomyCyclePhase` strategies |
| **Factory** | Object creation for entities, items, and vehicles | NPC entity creation, vehicle component assembly, lock creation by type |
| **Manager / Service Layer** | Encapsulated business logic in 55 dedicated managers | `EconomyManager`, `PlotManager`, `CrimeManager`, `BountyManager`, `LoanManager`, `GangManager`, `TerritoryManager`, `TowingYardManager`, etc. |
| **Repository** | Data persistence abstraction | Plot data storage, NPC data, economy records, crime records |
| **Command Pattern** | Forge command framework | `CommandExecutor` base, `PlotCommand`, `MoneyCommand`, `AdminCommand`, `HealthCommand` |
| **State** | State machine transitions | NPC schedule states, `EconomyCycle` phases, wanted level states, production growth stages |
| **Spatial Index** | Efficient geometric queries | `PlotSpatialIndex` for O(1) chunk-based plot containment lookups |
| **Cache (LRU)** | High-frequency data access optimization | `PlotCache` (plot-level), `PlotChunkCache` (chunk-level) |
| **Facade** | Unified interface over complex subsystems | `ScheduleMCAPI` exposing 12 subsystem APIs through a single entry point |
| **Bridge** | Connecting independent system hierarchies | `WarehouseMarketBridge` linking warehouse stock to market pricing |
| **Rate Limiter** | Throttling to prevent abuse | `RateLimiter` in economy preventing transaction spam |
| **Template Method** | Shared base logic with customizable steps | Production system base classes with chain-specific overrides |
| **Registry** | Centralized object registration | Forge `DeferredRegister` for items, blocks, entities; `NPCEntityRegistry`, `NPCNameRegistry`, `UtilityRegistry`, `TowingServiceRegistry` |
| **Incremental Save** | Efficient periodic persistence | `IncrementalSaveManager` saving only changed data |
| **Thread Pool** | Asynchronous background operations | `ThreadPoolManager` for non-blocking tasks |
| **Abstract Packet** | Network communication base | `AbstractPacket` providing shared serialization for 100 packet types |

---

## Testing and Quality Assurance

ScheduleMC maintains a comprehensive test suite to ensure reliability across all major systems.

**Test Infrastructure:**

| Component | Details |
|---|---|
| Framework | JUnit 5 (Jupiter) 5.10.1 with parameterized test support |
| Mocking | Mockito 5.8.0 with `mockito-junit-jupiter` extension |
| Assertions | AssertJ 3.24.2 (fluent assertion chains) |
| Coverage | JaCoCo 0.8.11 (HTML + XML reports) |
| Test Files | 19 |
| Total Tests | 292 |
| Test Memory | 2 GB max heap (`maxHeapSize = '2G'`) |
| Test Logging | Passed, skipped, and failed events with full exception format |

**Coverage Requirements:**

| Scope | Minimum Coverage | Rationale |
|---|---|---|
| Global (all classes) | 60% line coverage | Baseline quality threshold |
| Utility classes (`de.rolandsw.schedulemc.util.*`) | 80% line coverage | Critical shared code requires higher coverage |

**Coverage Exclusions** (classes excluded from coverage requirements):
- Generated code (`**/generated/**`)
- Minecraft event handlers (`**/*Event*.class`) -- require running game server
- GUI classes (`**/client/gui/**`) -- require rendering context
- Block entities (`**/blockentity/**`) -- require Minecraft world instance

**Running Tests:**

```bash
# Run all unit tests
./gradlew test

# Run tests and generate JaCoCo coverage report
./gradlew test jacocoTestReport

# View the HTML coverage report
# Location: build/reports/jacoco/test/html/index.html

# Run coverage verification (enforces 60%/80% minimums)
./gradlew check

# Note: 'check' depends on 'jacocoTestCoverageVerification'
# which depends on 'test', so this runs everything
```

**Test Categories:**

| Category | Directory | What Is Tested |
|---|---|---|
| Command Tests | `src/test/.../commands/` | Command parsing, argument validation, execution logic |
| Economy Tests | `src/test/.../economy/` | Transaction processing, balance operations, loans, savings, tax, interest, anti-exploit |
| Production Tests | `src/test/.../production/` | Growth cycles, quality calculations, chain validation, serialization |
| Region Tests | `src/test/.../region/` | Plot CRUD, spatial index correctness, cache behavior, protection |
| Utility Tests | `src/test/.../util/` | Helper functions, data structures, event handling |
| Integration Tests | `src/test/.../integration/` | Cross-system interaction (economy + NPC, production + market) |
| Test Infrastructure | `src/test/.../test/` | Bootstrap classes for test environment setup |

**Built-In Health Check System:**

The mod includes a runtime health monitoring system (`HealthCheckManager`) accessible via the `/health` command. The health check monitors **38 subsystems** organized in 7 categories:

- **Kern-Systeme (3):** Economy, Plot, Wallet
- **Finanz-Systeme (9):** Loan, Credit Loan, Credit Score, Savings, Tax, Overdraft, Recurring Payments, Shop Accounts, Interest
- **NPC & Crime (5):** Crime, Bounty, NPC Registry, Prison, Witness
- **NPC Life (8):** Dialogue, Quest, Companion, Faction, NPC Interaction, NPC Relationship, World Event, Dynamic Price
- **Spieler-Systeme (7):** Gang, Territory, Achievement, Daily Reward, Messaging, Gang Mission, Scenario
- **Welt-Systeme (4):** Lock, Dynamic Market, Warehouse, Towing
- **Infrastruktur (2):** AntiExploit, ThreadPool

Each system reports HEALTHY, DEGRADED, or UNHEALTHY status. Use `/health <system>` for details on a specific subsystem, or `/health` for the full overview.
- Economy state is consistent (no negative balances, valid transactions)

**Quality Assurance Features:**

| Feature | Implementation | Description |
|---|---|---|
| Automatic Backups | `IncrementalSaveManager` | Creates backups before every save operation |
| Corruption Recovery | Backup restoration | Auto-restores from last known good backup on load failure |
| Graceful Degradation | `EventHelper` | Individual system failures do not crash the entire mod |
| Error Isolation | Try-catch wrappers | Event handlers are isolated to prevent cascade failures |
| Atomic Writes | Temp file + rename | Save files are written atomically to prevent corruption |
| Input Validation | All command handlers | Commands validate all arguments before execution |
| Rate Limiting | `RateLimiter` | Prevents exploit attempts through rapid API calls |
| Anti-Exploit | `AntiExploitManager` | Detects and blocks common economy exploitation patterns |

---

## Troubleshooting / FAQ

**Q: The mod fails to load with a missing dependency error for CoreLib.**
A: CoreLib is a required dependency. Download [CoreLib 1.20.1-1.1.1](https://maven.maxhenkel.de/repository/public/de/maxhenkel/corelib/) and place the JAR file in your `mods/` folder alongside the ScheduleMC JAR. CoreLib provides essential functionality for OBJ model rendering, GUI systems, and networking.

**Q: Players cannot interact with blocks on their own plot.**
A: Verify the plot is correctly defined and the player is listed as the owner or member. Use `/plot debug` while standing on the plot to check ownership and boundaries. If the issue persists, check the server logs for `PlotProtectionHandler` messages. You can also run `/health plot` to verify the plot subsystem is healthy.

**Q: NPCs are standing still and not following their schedules.**
A: NPC schedules use HHMM format (e.g., `0800` for 8:00 AM, `1430` for 2:30 PM). Verify that schedule entries are set correctly with `/npc <name> info`. Additionally, ensure NPCs have valid home, work, and leisure locations set, and that pathfinding routes between those locations are not blocked by obstacles.

**Q: The economy system shows incorrect or inconsistent balances.**
A: Run `/health economy` to verify the economy subsystem is healthy. Check server logs for `AntiExploitManager` messages that might indicate blocked transactions. If a player's balance appears corrupted, admins can reset it with `/money set <player> <amount>`. The `TransactionHistory` can be reviewed to trace discrepancies.

**Q: A meth production block exploded and destroyed my base.**
A: This is intended behavior. The Reduction Vessel (Reduction Kettle) has a configurable chance of explosion during the reduction step. The explosion destroys the block and damages surrounding blocks in a radius. Always build meth labs in isolated locations away from valuable structures. The explosion risk is part of the risk/reward balance for methamphetamine production.

**Q: Vehicles are invisible or rendering incorrectly.**
A: Ensure CoreLib 1.20.1-1.1.1 is installed and matches the expected version. Vehicle models use OBJ format rendered through CoreLib's model system. If models appear invisible or distorted, try: (1) verifying CoreLib is the correct version, (2) reinstalling both mods, and (3) clearing your Minecraft shader cache. Check client logs for rendering errors.

**Q: The dynamic market shows all prices at 1.0x multiplier.**
A: The market system needs actual buy/sell transaction data to adjust prices. On a new server, all prices start at their base values (1.0x multiplier). As players buy and sell items, supply and demand data accumulates and prices will diverge from base values. The multiplier range is 0.5x to 2.0x.

**Q: How do I reset all mod data for a completely fresh start?**
A: Delete the `data/schedulemc/` directory inside your world save folder, then restart the server. This removes all economy, plot, NPC, crime, gang, territory, warehouse, and production data. Always create a backup of the world before doing this.

**Q: The smartphone screen is black or unresponsive.**
A: This is typically a client-side rendering issue. Verify you have the exact same mod version on both client and server. Try pressing the smartphone keybind again to close and reopen the interface. If the problem persists, check client logs for errors related to `SmartphoneScreen` or `SmartphoneNetworkHandler`.

**Q: Lock picking always fails on High Security and Dual locks.**
A: High Security locks have only a 10% pick success chance, and Dual Locks are even harder at 5%. This is by design to make these lock tiers meaningful security upgrades. Additionally, failed pick attempts on High Security and Dual Locks trigger an alarm that increases the picker's wanted level via the police system.

**Q: The Gradle build fails with OutOfMemoryError.**
A: Increase Gradle's JVM memory allocation in `gradle.properties`. The default is `-Xmx3G`. For machines with limited RAM, ensure at least 3 GB is available for the build process. Tests allocate up to 2 GB (`maxHeapSize = '2G'`). You may need `-Xmx4G` or higher if building alongside other memory-intensive processes.

**Q: How do I integrate my own mod with the ScheduleMC API?**
A: Add ScheduleMC as a `compileOnly` dependency in your `build.gradle`, then access the API at runtime via `ScheduleMCAPI.getInstance()`. Always check `isInitialized()` before calling any subsystem API, as ScheduleMC may initialize after your mod depending on load order. See the [API Overview](#api-overview) section for detailed code examples covering all 12 modules.

**Q: JEI/Jade/The One Probe integration features are not appearing.**
A: These mods are optional dependencies (`compileOnly` in the build). Ensure you have the correct compatible versions installed: JEI 15.2.0.27, Jade 11.8.0, or The One Probe 1.20.1-10.0.2. Integration is automatic when these mods are detected at runtime. Check that both ScheduleMC and the integration mod are loaded (visible in the Forge mod list).

**Q: The MDMA pill press timing minigame is too difficult.**
A: The pill press requires precise timing to produce high-quality pills. Missing the timing window degrades product quality but does not waste materials. Practice the timing rhythm -- the press has a visual and audio indicator for the optimal press moment. Administrators can adjust timing difficulty through the production configuration.

**Q: NPC witnesses keep reporting my crimes even when no one is around.**
A: NPCs have a detection radius for witnessing crimes. Even if you cannot see an NPC, one may be within detection range around a corner or inside a building. Use the Crime Stats smartphone app to see recent reports, and plan illegal activities in truly isolated areas away from NPC patrol routes and daily schedule locations.

---

## License

This project is licensed under the **GNU General Public License v3.0 (GPLv3)**.

You are free to redistribute and modify this software under the terms of the GPLv3. See the [LICENSE](LICENSE) file for the full license text.

```
ScheduleMC - A comprehensive Minecraft Forge roleplay and economy mod
Copyright (C) 2026 Luckas R. Schneider (Minecraft425HD)

This program is free software: you can redistribute it and/or modify
it under the terms of the GNU General Public License as published by
the Free Software Foundation, either version 3 of the License, or
(at your option) any later version.

This program is distributed in the hope that it will be useful,
but WITHOUT ANY WARRANTY; without even the implied warranty of
MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
GNU General Public License for more details.

You should have received a copy of the GNU General Public License
along with this program.  If not, see <https://www.gnu.org/licenses/>.
```

---

## Credits

**Author:** Luckas R. Schneider (Minecraft425HD)

**Special Thanks:**
- The [Minecraft Forge](https://minecraftforge.net/) team for the modding framework and toolchain
- [Max Henkel](https://github.com/henkelmax) for [CoreLib](https://github.com/henkelmax/corelib), providing OBJ model rendering, GUI systems, and networking utilities
- The [Mojang](https://www.mojang.com/) team for Minecraft and the official mapping files
- The [SpongePowered Mixin](https://github.com/SpongePowered/Mixin) project for bytecode modification technology
- The [LlamaLad7 MixinExtras](https://github.com/LlamaLad7/MixinExtras) project for enhanced Mixin features
- The [JUnit 5](https://junit.org/junit5/) team for the unit testing framework
- The [Mockito](https://site.mockito.org/) team for the mocking framework
- The [AssertJ](https://assertj.github.io/doc/) team for the fluent assertion library
- The [JaCoCo](https://www.jacoco.org/) project for code coverage analysis
- The [Google Gson](https://github.com/google/gson) team for JSON processing
- The Minecraft modding community for continued inspiration and feedback

---

<p align="center">
  Built for the Minecraft roleplay community.
  <br />
  <strong>ScheduleMC 3.9.0-beta</strong> -- Minecraft 1.20.1 -- Forge 47.4.0
  <br />
  <br />
  <a href="https://github.com/Minecraft425HD/ScheduleMC">GitHub</a>
  &middot;
  <a href="https://github.com/Minecraft425HD/ScheduleMC/issues">Issues</a>
  &middot;
  <a href="https://github.com/Minecraft425HD/ScheduleMC/wiki">Wiki</a>
</p>

---

## Dokumentationsstatus

- Zuletzt gegen den aktuellen Repository-Stand abgeglichen am **2026-12-04**.
- Diese Datei wurde im Rahmen der Vollständigkeits-Aktualisierung überarbeitet.
- Referenz für Live-Metriken: `docs/REPO_METRICS.md` (neu generiert).
