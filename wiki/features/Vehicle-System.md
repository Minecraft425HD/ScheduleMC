# Vehicle System

17 drivable vehicles for land, water and air. No additional mod is required.

## Vehicles

Top speed in km/h with motor level 1 / 2 / 3. Price and limits are per dealer and model; police car and ambulance are not for sale.

| Vehicle | ID | Speed | Trunk | Tires | Price | Level | Per day / week |
|---|---|---|---|---|---|---|---|
| Motorcycle | `motorcycle` | 38 / 45 / 52 | 0 | road | 3,000 € | 0 | 2 / 6 |
| Quad | `quad` | 28 / 33 / 38 | 2 | off-road | 4,000 € | 0 | 2 / 6 |
| Small car | `small_car` | 36 / 42 / 49 | 4 | road | 5,000 € | 0 | 2 / 6 |
| Compact car | `compact_car` | 36 / 42 / 49 | 4 | road | 7,000 € | 0 | 2 / 6 |
| Station wagon | `station_wagon` | 34 / 40 / 46 | 6 | road | 7,500 € | 0 | 2 / 6 |
| Small pickup | `small_pickup` | 31 / 36 / 42 | 6 | off-road | 8,000 € | 0 | 2 / 6 |
| SUV | `suv` | 31 / 36 / 42 | 6 | off-road | 10,000 € | 22 | 1 / 3 |
| Convertible | `convertible` | 37 / 44 / 51 | 3 | road | 11,000 € | 25 | 1 / 3 |
| Offroader | `offroader` | 31 / 36 / 42 | 4 | off-road | 11,000 € | 22 | 1 / 3 |
| Delivery van | `delivery_van` | 30 / 36 / 41 | 12 | road | 12,000 € | 22 | 1 / 3 |
| Large pickup | `large_pickup` | 31 / 36 / 42 | 6 | off-road | 12,500 € | 22 | 1 / 3 |
| Off-road car | `off_road_car` | 31 / 36 / 42 | 6 | off-road | 13,000 € | 22 | 1 / 3 |
| Sports car | `sports_car` | 40 / 47 / 54 | 3 | road | 15,000 € | 25 | 1 / 2 |
| Motorboat | `motorboat` | 28 / 33 / 38 | 6 | – | 20,000 € | 25 | 1 / 2 |
| Airplane | `airplane` | 38 / 45 / 52 | 6 | – | 75,000 € | 30 | 1 / 1 |
| Police car | `police_car` | 38 / 45 / 52 | 4 | road | – | – | – |
| Ambulance | `ambulance` | 34 / 40 / 46 | 8 | road | – | – | – |

## Buying

- Land vehicles are sold by the vehicle dealer NPC. A dealer keeps at most 20 of each model and only sells the daily and weekly amount above (Minecraft days, a week is 7 days).
- A bought vehicle is placed on a free spot near the dealer. You get two keys and a license plate made from the first three letters of your name, for example `DEV-001`.
- Boat and airplane have no dealer yet (see `docs/TODO.md`); they exist as items in the creative tab.
- Police car and ambulance get state plates (`ST-P 001`, `ST-R 001`).
- A vehicle placed from the creative menu gets a plate from the name of the player who places it.

Vehicle items are placed once. **A placed vehicle cannot be picked up**, neither by its owner nor by an admin. Admins can delete one with the Entity Remover (no item is returned). Vehicles cannot be placed on another player's plot; streets outside plots are fine.

## Controls

| Action | Key |
|---|---|
| Get in | right-click |
| Get out | sneak |
| Start / stop engine | hold **R** |
| Drive and steer | movement keys |
| Horn | **H** |
| Vehicle menu (status, maintenance slot, trunk) | **I** in the vehicle, or sneak + right-click |
| Airplane: climb / descend | jump / sprint (take-off from 26 km/h) |
| Motorcycle and quad: wheelie | sprint |

The engine must be running to drive. It goes out without fuel; starting uses the battery. The smartphone cannot be opened while you drive with the engine running.

## Admin setup

The Vehicle Spawn Tool defines where vehicles appear: left-click a vehicle dealer NPC to link it, then left-click the ground to add parking spots for bought vehicles (the city builder does this itself). Linked to a towing yard, it adds parking spots for towed vehicles.

## Keys and locking

Right-click with the key to lock or unlock your vehicle (up to 25 blocks away). Nobody can get into a locked vehicle or open its trunk. In creative mode, sneak + right-click with a blank key binds it to a vehicle.

## Maintenance

- **Fuel:** fill at a fuel station (the bill is paid at the fuel station NPC) or with a diesel canister (sneak + right-click).
- **Battery and repairs:** put a starter battery or a maintenance kit into the maintenance slot of the vehicle menu.
- **Tires:** see below. A car jack swaps to tires of another season anywhere.
- **Damage:** collisions, explosions and weapons damage a vehicle. The maximum condition drops with the distance driven.

## Vehicle workshop

Drive onto a workshop block. The workshop menu offers service (repair, battery, oil), upgrades (motor, tank), tires (every fitting tire) and paint (white, black, red, blue, yellow; not for police car and ambulance). The vehicle is held until you pay or leave.

Default prices: inspection 25 €, repair 2 € per %, battery 0.50 € per %, oil change 15 €, motor 500 € / 1,000 €, tank 200 € / 400 €, tires 150 € per mount (see below), paint 100 €.

## Tires

Each tire looks different on the vehicle.

| Tire | For | Season | Braking / steering | Top speed off road |
|---|---|---|---|---|
| Standard | road | summer | normal | 80 % |
| Sport | road | summer | +10 % / +8 % | 80 % |
| Premium | road | summer | +20 % / +15 % | 80 % |
| Winter | road | winter | normal | 80 % |
| All-season | road | all-season | normal | 85 % |
| Offroad | off-road | all-season | normal | 90 % |
| All-terrain | off-road | all-season | +10 % / +8 % | 95 % |
| Heavy duty | off-road | all-season | +20 % / +15 % | 100 % |
| Off-road winter | off-road | winter | normal | 90 % |

In the workshop, mounting costs the tire price once; every stage above the highest one already paid for the vehicle costs it once more. The old set is gone. The car jack returns the removed set only the first time. The season only matters with Serene Seasons installed: wrong season 50 % speed, all-season 85 %.

## Paint shop, garage door and plates

- Vehicles are painted at the **paint shop** block, no longer in the workshop.
- The **garage door** fills an opening up to 20x20; open it by hand, with the remote control or redstone.
- Right-click your own car with a **license plate** to swap plates. Forged plates from the black market dealer are contraband.

## Towing

The towing app on the smartphone brings one of your land vehicles to a towing yard. It is slightly repaired on the way. See [Towing System](Towing-System.md).

## Configuration

Server config (`schedulemc-server.toml`), selection:

| Key | Default | Meaning |
|---|---|---|
| `sales.<id>.per_day` / `per_week` | see table | sale limits per dealer and model |
| `vehicle.parts.small_tank.max_fuel` (medium, large) | 5500 / 7500 / 10000 | tank size in mB per tank level |
| `vehicle.fuel.normal_motor_consumption_per_10km` (performance, performance_2) | 5.5 / 7.0 / 8.5 | liters per 10 km |
| `vehicle.road_blocks.blocks` | `#schedulemc:drivable_blocks` | road blocks |
| `vehicle.onroad_speed_modifier` / `offroad_speed_modifier` | 1.0 / 1.0 | speed on and off roads |
| `vehicle.use_battery` | true | starting needs battery |
| `vehicle.damage_entities` | true | vehicles hurt what they drive into |

Vehicle prices are part of the economy configuration (`VEHICLE_<ID>`), workshop prices of the mod configuration.
