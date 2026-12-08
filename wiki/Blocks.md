# Complete Blocks Reference - ScheduleMC

**Total Blocks:** 152 blocks across 18 categories

Quick Navigation:

**Illegal Production:**
- [Tobacco Blocks](#tobacco-blocks) (23)
- [Cannabis Blocks](#cannabis-blocks) (9)
- [Coca Blocks](#coca-blocks) (9)
- [Poppy Blocks](#poppy-blocks) (7)
- [Meth Blocks](#meth-blocks) (4)
- [LSD Blocks](#lsd-blocks) (4)
- [MDMA Blocks](#mdma-blocks) (3)
- [Mushroom Blocks](#mushroom-blocks) (4)

**Legal Production:**
- [Coffee Blocks](#coffee-blocks) (10)
- [Wine Blocks](#wine-blocks) (13)
- [Beer Blocks](#beer-blocks) (10)
- [Cheese Blocks](#cheese-blocks) (10)
- [Honey Blocks](#honey-blocks) (12)
- [Chocolate Blocks](#chocolate-blocks) (13)

**Infrastructure:**
- [Economy Blocks](#economy-blocks) (2)
- [Plot Blocks](#plot-blocks) (2)
- [Warehouse Blocks](#warehouse-blocks) (1)
- [Vehicle Blocks](#vehicle-blocks) (4)

---

## Tobacco Blocks

### Planting Pots (4 Variants)

#### Terracotta Pot
- **ID:** `terracotta_pot`
- **Type:** PotType.TERRACOTTA
- **Capacity:** 1 plant
- **Growth Bonus:** +0%
- **Durability:** Standard
- **Crafting:** 7 terracotta
- **BlockEntity:** PlantPotBlockEntity

#### Ceramic Pot
- **ID:** `ceramic_pot`
- **Type:** PotType.CERAMIC
- **Capacity:** 1 plant
- **Growth Bonus:** +10%
- **Durability:** Good
- **Crafting:** 7 bricks + glaze
- **BlockEntity:** PlantPotBlockEntity

#### Iron Pot
- **ID:** `iron_pot`
- **Type:** PotType.IRON
- **Capacity:** 1 plant
- **Growth Bonus:** +25%
- **Durability:** Excellent
- **Crafting:** 7 iron ingots
- **BlockEntity:** PlantPotBlockEntity

#### Plastic Pot
- **ID:** `golden_pot`
- **Type:** PotType.GOLDEN
- **Capacity:** 1 plant
- **Growth Bonus:** +50%
- **Quality Bonus:** +1 tier
- **Durability:** Premium
- **Crafting:** 7 gold ingots
- **BlockEntity:** PlantPotBlockEntity

### Tobacco Plants (4 Types) - NO BLOCK ITEMS

| Block ID | Strain | Growth Stages | Harvest |
|----------|--------|---------------|---------|
| `virginia_plant` | Virginia | 8 (0-7) | Stage 7 |
| `burley_plant` | Burley | 8 (0-7) | Stage 7 |
| `oriental_plant` | Oriental | 8 (0-7) | Stage 7 |
| `havana_plant` | Havana | 8 (0-7) | Stage 7 |

**Note:** Plants are NOT items - they grow from seeds placed in pots

### Drying Racks (3 Sizes)

#### Small Drying Rack
- **ID:** `small_drying_rack`
- **Capacity:** 3 slots
- **Processing Time:** 5 minutes
- **Batch Size:** 3 leaves → 3 dried
- **Size:** 1x1x1 blocks
- **BlockEntity:** SmallDryingRackBlockEntity
- **Crafting:** 4 sticks + 2 string

#### Medium Drying Rack
- **ID:** `medium_drying_rack`
- **Capacity:** 6 slots
- **Processing Time:** 4 minutes (faster!)
- **Batch Size:** 6 leaves → 6 dried
- **Size:** 2x1x1 blocks
- **BlockEntity:** MediumDryingRackBlockEntity
- **Crafting:** 8 sticks + 4 string

#### Big Drying Rack
- **ID:** `big_drying_rack`
- **Capacity:** 9 slots
- **Processing Time:** 3 minutes (fastest!)
- **Batch Size:** 9 leaves → 9 dried
- **Size:** 3x2x1 blocks
- **BlockEntity:** BigDryingRackBlockEntity
- **Crafting:** 12 sticks + 6 string

### Fermentation Barrels (3 Sizes)

#### Small Fermentation Barrel
- **ID:** `small_fermentation_barrel`
- **GUI:** 1 Input slot + 1 Output slot; green progress bar + capacity bar (176×166)
- **Capacity:** 4 slots
- **Processing Time:** 10 minutes
- **Quality Bonus:** +5%
- **Size:** 1x1x1 blocks
- **BlockEntity:** SmallFermentationBarrelBlockEntity
- **Crafting:** 8 planks + 2 iron ingots

#### Medium Fermentation Barrel
- **ID:** `medium_fermentation_barrel`
- **GUI:** 1 Input slot + 1 Output slot; orange progress bar + capacity bar (176×166)
- **Capacity:** 8 slots
- **Processing Time:** 12 minutes
- **Quality Bonus:** +15%
- **Size:** 1x2x1 blocks
- **BlockEntity:** MediumFermentationBarrelBlockEntity
- **Crafting:** 16 planks + 4 iron ingots

#### Big Fermentation Barrel
- **ID:** `big_fermentation_barrel`
- **GUI:** 1 Input slot + 1 Output slot; red progress bar + capacity bar (176×166)
- **Capacity:** 16 slots
- **Processing Time:** 15 minutes
- **Quality Bonus:** +30%
- **Size:** 2x2x2 blocks
- **BlockEntity:** BigFermentationBarrelBlockEntity
- **Crafting:** 32 planks + 8 iron ingots

### Packaging Tables (3 Sizes)

#### Small Packaging Table
- **ID:** `small_packaging_table`
- **GUI:** 1 Input slot (top center) + 2×5 Bag grid (left) + 2×5 Jar grid (right); dark theme (176×190)
- **Package Sizes:** 1g (Bags), 5g (Jars)
- **Output Slots:** 10 Bag slots + 10 Jar slots = 20 output slots
- **BlockEntity:** SmallPackagingTableBlockEntity
- **Crafting:** 16 planks + 4 iron

#### Medium Packaging Table
- **ID:** `medium_packaging_table`
- **GUI:** 1 Input slot (top center) + 2×5 Box grid (left) + info panel (right); dark theme (176×190)
- **Package Sizes:** 10g (Boxes)
- **Output Slots:** 10 Box slots
- **BlockEntity:** MediumPackagingTableBlockEntity
- **Crafting:** 32 planks + 8 iron

#### Large Packaging Table
- **ID:** `large_packaging_table`
- **GUI:** 1 Input slot (top center) + 2×5 Packet grid (left) + info panel (right); dark theme (176×190)
- **Package Sizes:** 20g (Packets)
- **Output Slots:** 10 Packet slots
- **BlockEntity:** LargePackagingTableBlockEntity
- **Crafting:** 64 planks + 16 iron

### Grow Lights (3 Tiers)

| Block ID | Tier | Light Level | Growth Bonus | Power Usage |
|----------|------|-------------|--------------|-------------|
| `basic_grow_light_slab` | Basic | 12 | +10% | 5 W |
| `advanced_grow_light_slab` | Advanced | 14 | +25% | 10 W |
| `premium_grow_light_slab` | Premium | 15 | +50% | 20 W |

**BlockEntity:** GrowLightSlabBlockEntity
**Requires:** Utility System (power)
**Placement:** Ceiling/wall mounted

### Utility

#### Sink
- **ID:** `sink`
- **Function:** Refill watering cans
- **Water Capacity:** Unlimited (water source)
- **BlockEntity:** SinkBlockEntity
- **Crafting:** Iron ingots + bucket
- **Requires:** Water source nearby

---

## Cannabis Blocks

### Cannabis Plants (4 Strains) - NO BLOCK ITEMS

| Block ID | Strain | Growth Stages | Characteristics |
|----------|--------|---------------|-----------------|
| `cannabis_indica_plant` | Indica | 8 | Short, bushy, faster |
| `cannabis_sativa_plant` | Sativa | 8 | Tall, thin, slower |
| `cannabis_hybrid_plant` | Hybrid | 8 | Balanced |
| `cannabis_autoflower_plant` | Autoflower | 6 | Fastest, auto-bloom |

### Processing Blocks

#### Trimming Station
- **ID:** `cannabis_trim_station`
- **Function:** Convert DriedBuds → TrimmedBuds + Trim (5 button-clicks per bud)
- **GUI Slots:** Input (DriedBud), Output-Bud (TrimmedBud), Output-Trim (Trim)
- **Interaction:** Right-click with DriedBud = fill; Shift+Right-click = collect output
- **Output:** 1g TrimmedBud + 2g Trim per DriedBud
- **BlockEntity:** TrimStationBlockEntity

#### Curing Jar (Curing Jar)
- **ID:** `cannabis_curing_jar`
- **Function:** Cure trimmed buds to improve quality over time
- **Capacity:** Up to 10g (same strain + quality only)
- **Quality Upgrade:** +1 tier at 14 days, +2 tiers at 28 days
- **GUI Slots:** Input (TrimmedBud), Output (live quality preview of CuredBud)
- **Interaction:** Right-click with TrimmedBud = fill; Shift+Right-click = extract CuredBud
- **BlockEntity:** CuringJarBlockEntity

#### Hash Press
- **ID:** `cannabis_hash_press`
- **Function:** Press Trim into Hash
- **Input:** 20g Trim (single strain, exact amount)
- **Output:** 5g Hash (25% conversion rate)
- **Processing Time:** 6,000 ticks (5 minutes)
- **GUI Slots:** Input (Trim), Output (Hash when done)
- **Interaction:** Right-click with Trim = fill; **Shift+Right-click** = collect Hash
- **BlockEntity:** HashPressBlockEntity

#### Öl Extraktor
- **ID:** `cannabis_oil_extractor`
- **Function:** Extract Cannabis Oil from buds or trim using solvent
- **Input:** 10g TrimmedBud or Trim + 1 Extraction Solvent
- **Output:** 1–2ml Cannabis Oil
- **Processing Time:** 12,000 ticks (10 minutes)
- **Conversion:** 10g buds = 1.5ml oil; 10g trim = 0.8ml oil
- **GUI Slots:** Input (material), Solvent, Output (oil when done)
- **Interaction:** Right-click with material/solvent = fill; **Shift+Right-click** = collect oil
- **BlockEntity:** OilExtractorBlockEntity

---

## Coca Blocks

### Coca Plants (2 Types) - NO BLOCK ITEMS

| Block ID | Type | Growth Time | Yield |
|----------|------|-------------|-------|
| `bolivian_coca_plant` | Bolivian (also used by Peruvian seeds) | 100 base ticks | 6 base yield |
| `colombian_coca_plant` | Colombian | 140 base ticks | 6 base yield |

### Extraction Vats (3 Sizes)

| Block ID | Size | Capacity | Time | Output |
|----------|------|----------|------|--------|
| `small_extraction_vat` | Small | 10 leaves | 5 min | 2 paste |
| `medium_extraction_vat` | Medium | 20 leaves | 8 min | 5 paste |
| `big_extraction_vat` | Big | 40 leaves | 12 min | 12 paste |

**BlockEntity:** SmallExtractionVatBlockEntity (+ Medium, Big variants)
**Required:** 1 diesel canister per batch
**Process:** Chemical extraction

### Refineries (3 Sizes) - WITH GLOWING EFFECT

| Block ID | Size | Capacity | Time | Light | Purity |
|----------|------|----------|------|-------|--------|
| `small_refinery` | Small | 3 paste | 10 min | 8 | 70-85% |
| `medium_refinery` | Medium | 6 paste | 15 min | 10 | 80-92% |
| `big_refinery` | Big | 12 paste | 20 min | 12 | 90-95% |

**BlockEntity:** SmallRefineryBlockEntity (+ Medium, Big variants)
**Effect:** Glowing when active
**Output:** Cocaine

### Crack Production

#### Crack Cooker
- **ID:** `crack_cooker`
- **Function:** Cook crack from cocaine
- **Input:** 1 cocaine + 1 baking_powder (baking soda)
- **Output:** 2 crack rocks
- **Time:** 5 minutes
- **Light Level:** 6 (when active)
- **BlockEntity:** CrackKocherBlockEntity

---

## Poppy Blocks

### Poppy Plants (3 Types) - NO BLOCK ITEMS

| Block ID | Type | Growth Time | Opium Quality |
|----------|------|-------------|---------------|
| `afghan_poppy_plant` | Afghan | 160 base ticks | Potency 1.5x |
| `turkish_poppy_plant` | Turkish | 120 base ticks | Potency 1.0x |
| `indian_poppy_plant` | Indian | 80 base ticks | Potency 0.8x |

### Processing Blocks

#### Scoring Machine (Scoring Machine)
- **ID:** `scoring_machine`
- **Function:** Score poppy pods for opium
- **Capacity:** 9 pods
- **Output:** Raw opium
- **Time:** 3 minutes
- **Automation:** Automated scoring
- **BlockEntity:** RitzmaschineBlockEntity

#### Opium Press
- **ID:** `opium_press`
- **Function:** Press raw opium
- **Input:** 5 raw opium
- **Output:** 1 pressed opium
- **Time:** 5 minutes
- **Pressure:** High-pressure press
- **BlockEntity:** OpiumPresseBlockEntity

#### Cooking Station (Cooking Station)
- **ID:** `cooking_station`
- **Function:** Cook pressed opium → morphine
- **Input:** 2 pressed opium
- **Output:** 1 morphine
- **Time:** 10 minutes
- **Temperature:** 185°C
- **BlockEntity:** KochstationBlockEntity

#### Heroin Refinery
- **ID:** `heroin_refinery`
- **Function:** Refine morphine → heroin
- **Input:** 1 morphine + chemicals
- **Output:** 1 heroin
- **Time:** 20 minutes
- **Purity:** 80-99%
- **BlockEntity:** HeroinRaffinerieBlockEntity

---

## Meth Blocks

**Complete 4-Step Production Chain:**

### 1. Chemical Mixer
- **ID:** `chemical_mixer`
- **Function:** Mix base chemicals
- **Input:** Ephedrin/Pseudoephedrin + reagents
- **Output:** Meth paste
- **Time:** 5 minutes
- **Safety:** Moderate
- **BlockEntity:** ChemieMixerBlockEntity

### 2. Reduction Kettle (Reduction Kettle)
- **ID:** `reduction_kettle`
- **Function:** Reduce paste → raw meth
- **Input:** Meth paste + roter phosphor + iodine
- **Output:** Raw meth
- **Time:** 10 minutes
- **Light Level:** 4 (glowing)
- **⚠️ DANGER:** EXPLOSION RISK if mishandled!
- **BlockEntity:** ReduktionskesselBlockEntity

### 3. Crystallizer (Crystallizer)
- **ID:** `crystallizer`
- **Function:** Crystallize raw meth
- **Input:** Raw meth
- **Output:** Crystal meth
- **Time:** 15 minutes
- **Process:** Slow crystallization
- **BlockEntity:** KristallisatorBlockEntity

### 4. Vacuum Dryer (Vacuum Dryer)
- **ID:** `vacuum_dryer`
- **Function:** Final drying
- **Input:** Crystal meth
- **Output:** Meth (95-99% pure)
- **Time:** 8 minutes
- **Vacuum:** -0.9 bar
- **BlockEntity:** VakuumTrocknerBlockEntity

---

## LSD Blocks

**Precision Laboratory Production Chain:**

### 1. Fermentations Tank
- **ID:** `fermentation_tank`
- **Function:** Ferment ergot → ergot culture
- **Input:** Mutterkorn
- **Output:** Ergot culture
- **Time:** 12 minutes
- **Temperature:** 25°C
- **BlockEntity:** FermentationsTankBlockEntity

### 2. Distillation Apparatus (Distillation Apparatus)
- **ID:** `distillation_apparatus`
- **Function:** Distill culture → lysergic acid
- **Input:** Ergot culture
- **Output:** Lysergsäure
- **Time:** 20 minutes
- **Light Level:** 6 (glowing!)
- **Precision:** High
- **BlockEntity:** DestillationsApparatBlockEntity

### 3. Micro Doser (Micro Doser)
- **ID:** `micro_doser`
- **Function:** Apply solution to blotter paper
- **Input:** LSD solution + blotter paper
- **Output:** Soaked blotter
- **Time:** 5 minutes
- **GUI:** Yes (dosing control)
- **Precision:** ±5µg
- **BlockEntity:** MikroDosiererBlockEntity

### 4. Perforation Press (Perforation Press)
- **ID:** `perforation_press`
- **Function:** Cut blotter into tabs
- **Input:** Soaked blotter
- **Output:** 100 LSD tabs
- **Time:** 3 minutes
- **Grid:** 10x10
- **BlockEntity:** PerforationsPresseBlockEntity

---

## MDMA Blocks

**Arcade-Style Production:**

### 1. Reaction Kettle (Reaction Kettle)
- **ID:** `reaction_kettle`
- **Function:** Synthesize MDMA base from safrole
- **Input:** Safrol + reagents
- **Output:** MDMA base
- **Time:** 10 minutes
- **Light Level:** 4 (glowing!)
- **Heat:** 120°C
- **BlockEntity:** ReaktionsKesselBlockEntity

### 2. Drying Oven (Drying Oven)
- **ID:** `drying_oven`
- **Function:** Dry MDMA base → crystals
- **Input:** MDMA base
- **Output:** MDMA crystals
- **Time:** 15 minutes
- **Light Level:** 8 (hot!)
- **Temperature:** 80°C
- **BlockEntity:** TrocknungsOfenBlockEntity

### 3. Pill Press (Pill Press)
- **ID:** `pill_press`
- **Function:** Press ecstasy pills
- **Input:** MDMA crystal + binder + dye
- **Output:** Ecstasy pills
- **⭐ TIMING MINIGAME!**
- **Success Rate:** Skill-based
- **Pill Shapes:** Customizable
- **BlockEntity:** PillenPresseBlockEntity

---

## Mushroom Blocks

### Climate Lamps (3 Tiers)

| Block ID | Tier | Light Level | Heat | Growth Bonus | Power |
|----------|------|-------------|------|--------------|-------|
| `climate_lamp_small` | Small | 10 | Low | +15% | 8 W |
| `climate_lamp_medium` | Medium | 12 | Medium | +30% | 15 W |
| `climate_lamp_large` | Large | 14 | High | +50% | 25 W |

**BlockEntity:** KlimalampeBlockEntity
**Required:** Utility System (power + water)
**Effect:** Humidity + warmth control

### Wassertank (Water Tank)
- **ID:** `water_tank`
- **Function:** Provide water/humidity
- **Capacity:** 10,000 water units
- **Coverage:** 5x5 area
- **Refill:** Rain or manual
- **BlockEntity:** WassertankBlockEntity
- **Requirement:** For mushroom growth

---

## Coffee Blocks

### Coffee Pots

Coffee is grown in the shared tobacco pots (`terracotta_pot`, `ceramic_pot`, `iron_pot`, `golden_pot`; see Tobacco Blocks). There are no coffee-specific pot blocks.

### Coffee Plants (4 Types) - NO BLOCK ITEMS

| Block ID | Variety | Growth Ticks | Yield |
|----------|---------|-------------|-------|
| `arabica_plant` | Arabica | 140 | 8 cherries |
| `robusta_plant` | Robusta | 120 | 10 cherries |
| `liberica_plant` | Liberica | 160 | 6 cherries |
| `excelsa_plant` | Excelsa | 180 | 7 cherries |

### Processing Blocks

#### Wet Processing Station
- **ID:** `wet_processing_station`
- **Function:** Multi-stage wet processing (Pulping, Fermentation, Washing)
- **Capacity:** 32 cherries
- **Total Time:** 1,800 ticks (90 seconds)
- **Output:** Green coffee beans (2 per cherry)

#### Drying

Coffee cherries are dried on the shared drying racks (`small_drying_rack`, `medium_drying_rack`, `big_drying_rack`); there are no coffee-specific drying trays.

#### Coffee Roasters (3 Sizes)

| Block ID | Capacity | Ticks/Bean |
|----------|----------|-----------|
| `small_coffee_roaster` | 16 | 300 |
| `medium_coffee_roaster` | 24 | 250 |
| `large_coffee_roaster` | 32 | 200 |

**Selectable Roast Levels:** Light (200C), Medium (220C), Dark (240C), Espresso (260C)

#### Coffee Grinder
- **ID:** `coffee_grinder`
- **Capacity:** 64 roasted beans
- **Time:** 100 ticks (5 seconds)
- **Selectable Grind Sizes:** Coarse, Medium, Fine, Extra Fine

#### Coffee Packaging Table
- **ID:** `coffee_packaging_table`
- **Function:** Package ground coffee into bags
- **Time:** 200 ticks (10 seconds)
- **Package Sizes:** 250g, 500g, 1kg

---

## Wine Blocks

### Cultivation

- **Planting:** Use grape seedlings directly on existing tobacco pots (`terracotta_pot`, `ceramic_pot`, `iron_pot`, `golden_pot`)
- **Plant Block:** `grapevine`

### Processing Blocks

#### Crushing Station
- **ID:** `crushing_station`
- **Function:** Crush grapes into mash
- **Quality:** Determined at crushing

#### Wine Presses (3 Sizes)

| Block ID | Capacity | Ticks/Mash |
|----------|----------|-----------|
| `small_wine_press` | 16 | 200 |
| `medium_wine_press` | 24 | 150 |
| `large_wine_press` | 32 | 100 |

#### Fermentation Tanks (3 Sizes)

| Block ID | Capacity | Ticks/Juice |
|----------|----------|------------|
| `small_fermentation_tank` | 16 | 2,400 |
| `medium_fermentation_tank` | 24 | 1,800 |
| `large_fermentation_tank` | 32 | 1,200 |

#### Aging Barrels (3 Sizes)

| Block ID | Capacity | Feature |
|----------|----------|---------|
| `small_aging_barrel` | 16 | Auto-aging, quality upgrade every 2,400 ticks |
| `medium_aging_barrel` | 24 | Auto-aging, quality upgrade every 2,400 ticks |
| `large_aging_barrel` | 32 | Auto-aging, quality upgrade every 2,400 ticks |

#### Wine Bottling Station
- **ID:** `wine_bottling_station`
- **Function:** Seal wine in bottles (stops aging)

---

## Beer Blocks

### Processing Blocks

#### Malting Station
- **ID:** `malting_station`
- **Function:** Malt grain into wort

#### Mash Tun
- **ID:** `mash_tun`
- **Function:** Mash grain with water

#### Brew Kettles (3 Sizes)

| Block ID | Speed | Ticks |
|----------|-------|-------|
| `small_brew_kettle` | 1.0x | 1,200 |
| `medium_brew_kettle` | 1.5x | 800 |
| `large_brew_kettle` | 2.0x | 600 |

#### Beer Fermentation Tanks (3 Sizes)

| Block ID | Speed | Ticks |
|----------|-------|-------|
| `small_beer_fermentation_tank` | 1.0x | 2,400 |
| `medium_beer_fermentation_tank` | 1.5x | 1,600 |
| `large_beer_fermentation_tank` | 2.0x | 1,200 |

#### Conditioning Tanks (3 Sizes)

| Block ID | Speed | Duration |
|----------|-------|---------|
| `small_conditioning_tank` | 1.0x | 30-50 days (by type) |
| `medium_conditioning_tank` | 1.5x | 30-50 days (by type) |
| `large_conditioning_tank` | 2.0x | 30-50 days (by type) |

#### Beer Bottling Station
- **ID:** `beer_bottling_station`
- **Time:** 200 ticks per bottle

---

## Cheese Blocks

### Processing Blocks

#### Pasteurization Station
- **ID:** `pasteurization_station`
- **Function:** Pasteurize raw milk (65C)
- **Time:** 400 ticks (20 seconds)

#### Curdling Vat
- **ID:** `curdling_vat`
- **Capacity:** 16 milk buckets
- **Time:** 600 ticks (30 seconds)
- **Output:** 4 curds per milk bucket
- **Requires:** 1 rennet per batch

#### Cheese Presses (3 Sizes)

| Block ID | Capacity | Ticks/Curd |
|----------|----------|-----------|
| `small_cheese_press` | 16 | 400 |
| `medium_cheese_press` | 22 | 300 |
| `large_cheese_press` | 28 | 200 |

#### Aging Caves (3 Sizes)

| Block ID | Capacity | Feature |
|----------|----------|---------|
| `small_aging_cave` | 16 | Temperature-controlled aging |
| `medium_aging_cave` | 22 | Temperature-controlled aging |
| `large_aging_cave` | 28 | Temperature-controlled aging |

#### Packaging Station
- **ID:** `packaging_station`
- **Function:** Package aged cheese into portions

---

## Honey Blocks

### Beekeeping Blocks

| Block ID | Type | Yield/Cycle |
|----------|------|-------------|
| `beehive` | Basic | 1-2 honeycombs |
| `advanced_beehive` | Advanced | 2-3 honeycombs |
| `apiary` | Professional | 3-4 honeycombs |

### Processing Blocks

#### Honey Extractor
- **ID:** `honey_extractor`
- **Capacity:** 64 honeycombs
- **Time:** 400 ticks (20 seconds)
- **Conversion:** 4 honeycombs = 1 honey bucket + 2 beeswax

#### Centrifugal Extractor
- **ID:** `centrifugal_extractor`
- **Capacity:** 64 honeycombs
- **Time:** 200 ticks (10 seconds) - 2x faster
- **Conversion:** 4 honeycombs = 1 honey bucket + 2 beeswax

#### Filtering Station
- **ID:** `filtering_station`
- **Function:** Remove impurities, improve clarity

#### Processing Station
- **ID:** `processing_station`
- **Function:** Apply processing method (Liquid, Creamed, Chunk)

#### Creaming Station
- **ID:** `creaming_station`
- **Function:** Controlled crystallization for creamed honey

#### Aging Chambers (3 Sizes)

| Block ID | Capacity |
|----------|----------|
| `small_aging_chamber` | 12 |
| `medium_aging_chamber` | 18 |
| `large_aging_chamber` | 24 |

#### Bottling Station
- **ID:** `bottling_station`
- **Function:** Seal honey in jars

### Storage

| Block ID | Function |
|----------|---------|
| `honey_storage_barrel` | Bulk honey storage |
| `honey_display_case` | Display honey products |

---

## Chocolate Blocks

### Processing Blocks (10-Step Chain)

#### Roasting Station
- **ID:** `roasting_station`
- **Capacity:** 64 raw cocoa beans
- **Time:** 400 ticks (20 seconds)

#### Winnowing Machine
- **ID:** `winnowing_machine`
- **Function:** Remove cocoa shells, produce nibs
- **Quality:** +1 tier upgrade

#### Grinding Mill
- **ID:** `grinding_mill`
- **Capacity:** 64 nibs
- **Time:** 600 ticks (30 seconds)
- **Quality:** +1 tier upgrade (max GOOD)

#### Pressing Station
- **ID:** `pressing_station`
- **Function:** Extract cocoa butter from mass

#### Conching Machines (3 Sizes)

| Block ID | Capacity | Speed |
|----------|----------|-------|
| `small_conching_machine` | 16 | 1.0x |
| `medium_conching_machine` | 24 | 1.5x |
| `large_conching_machine` | 32 | 2.0x |

#### Tempering Station
- **ID:** `tempering_station`
- **Time:** 800 ticks (40 seconds)
- **Function:** Create crystalline structure for snap

#### Molding Stations (3 Sizes)

| Block ID | Capacity | Ticks/Mold |
|----------|----------|-----------|
| `small_molding_station` | 16 | 200 |
| `medium_molding_station` | 24 | 150 |
| `large_molding_station` | 32 | 100 |

#### Cooling Tunnel
- **ID:** `cooling_tunnel`
- **Time:** 400 ticks (20 seconds)
- **Function:** Prevent fat bloom

#### Enrobing Machine
- **ID:** `enrobing_machine`
- **Function:** Coat/fill chocolate pieces

#### Wrapping Station
- **ID:** `wrapping_station`
- **Function:** Final packaging

### Storage

| Block ID | Function |
|----------|---------|
| `chocolate_storage_cabinet` | Chocolate storage |

---

## Economy Blocks

### ATM (Geldautomat)
- **ID:** `atm`
- **Function:** Banking terminal
- **Features:**
  - Deposit cash
  - Withdraw cash (creates items)
  - Check balance
  - View transaction history
- **Interaction:** Right-click
- **BlockEntity:** ATMBlockEntity
- **Placement:** Any plot

### Cash Block
- **ID:** `cash_block`
- **Function:** Decorative money storage
- **Storage:** 64 cash items
- **Appearance:** Stack of bills
- **BlockEntity:** CashBlockEntity
- **Note:** For decoration, not secure storage

---

## Plot Blocks

### Plot Info Block
- **ID:** `plot_info_block`
- **Function:** Display plot information
- **Shows:**
  - Plot name
  - Owner
  - Price (if for sale)
  - Rent (if for rent)
  - Rating (stars)
- **Interaction:** Right-click to view details
- **No BlockEntity**
- **Placement:** Plot boundaries

### Industrial Floor
- **ID:** `industrial_floor`
- **Function:** Decorative floor block for industrial plots

---

## Warehouse Blocks

### Warehouse
- **ID:** `warehouse`
- **Function:** Mass storage system
- **Capacity:** 32 slots × 1,024 items = 32,768 items
- **Features:**
  - Auto-delivery every 3 days
  - NPC merchant linking
  - Shop plot linking
  - Revenue tracking
- **GUI:** 32-slot inventory interface
- **BlockEntity:** WarehouseBlockEntity
- **Admin Only:** Yes

---

## Vehicle Blocks

### Fuel Station (Multi-Block)
- **ID:** `fuel_station` (bottom) + `fuel_station_top` (top)
- **Function:** Refuel vehicles
- **Structure:** 2-block tall
- **Fuel Types:** Diesel, gasoline
- **Registry:** FuelStationRegistry
- **Interaction:** Right-click with vehicle nearby
- **No BlockEntity** (registry-based)

### Vehicle Workshop
- **ID:** `workshop`
- **Function:** Vehicle repair and part management
- **Interaction:** Detects a vehicle within ~1.5 blocks and opens the workshop GUI
- **BlockEntity:** TileEntityWorkshop

---

## Block Categories Summary

### Illegal Production Blocks

| Category | Block Count | Key Features |
|----------|-------------|--------------|
| **Tobacco** | 23 | Pots, plants, drying, fermentation, packaging, lights |
| **Cannabis** | 8 | Plants, trimming, curing, hash, oil |
| **Coca** | 9 | Plants, extraction vats, refineries, crack cooking |
| **Poppy** | 7 | Plants, scoring, pressing, cooking, refining |
| **Meth** | 4 | 4-step production, explosion risk |
| **LSD** | 4 | Precision lab equipment, GUI dosing |
| **MDMA** | 3 | Chemical synthesis, timing minigame |
| **Mushroom** | 4 | Climate control, water system |

### Legal Production Blocks

| Category | Block Count | Key Features |
|----------|-------------|--------------|
| **Coffee** | 10 | 4 plants, wet processing, roasters, grinder, packaging |
| **Wine** | 9 | grapevine cultivation in standard pots, crushing, pressing, fermentation, aging, bottling |
| **Beer** | 10 | Malting, mashing, brewing, fermentation, conditioning, bottling |
| **Cheese** | 10 | Pasteurization, curdling, pressing, aging caves, packaging |
| **Honey** | 12 | 3 hive types, 2 extractors, filtering, creaming, aging, bottling |
| **Chocolate** | 13 | Roasting, winnowing, grinding, conching, tempering, molding, cooling, enrobing, wrapping |

### Infrastructure Blocks

| Category | Block Count | Key Features |
|----------|-------------|--------------|
| **Economy** | 2 | Banking, decorative storage |
| **Plot** | 2 | Information display, industrial floor |
| **Warehouse** | 1 | Mass storage, auto-delivery |
| **Vehicle** | 4 | Fuel station, workshop, diesel fluid |

**Total: 148 registered blocks** (including 3 fan blocks) (per `BLOCKS.register` / helper registrations; plant blocks have no items). Per-category counts are approximate.

---

## Special Features

### Multi-Block Structures
- Packaging Tables: 2x2
- Fuel Station: 2 blocks tall

### Blocks with Light Effects
- Coca Refineries: Light 8/10/12
- Crack Cooker: Light 6
- Reduction Kettle (Meth): Light 4
- Distillation Apparatus (LSD): Light 6
- Reaction Kettle (MDMA): Light 4
- Drying Oven (MDMA): Light 8
- Grow Lights: Light 12/14/15
- Climate Lamps: Light 10/12/14

### Blocks with GUIs
- ATM: Banking interface
- Warehouse: 32-slot inventory
- Micro Doser (LSD): Dosing control
- Pill Press (MDMA): Minigame interface
- All processing blocks: Progress bars

### Blocks with Minigames
- Pill Press (MDMA): Timing-based pill pressing

### Dangerous Blocks
- Reduction Kettle (Meth): **EXPLOSION RISK**
- All chemical processing: Handle with care

---

[⬆ Back to Wiki Home](Home.md) | [Items Reference](Items.md) | [Commands Reference](Commands.md)

---

## Dokumentationsstatus

- Zuletzt gegen den aktuellen Repository-Stand abgeglichen am **2026-12-04**.
- Diese Datei wurde im Rahmen der Vollständigkeits-Aktualisierung überarbeitet.
- Referenz für Live-Metriken: `docs/REPO_METRICS.md` (neu generiert).
