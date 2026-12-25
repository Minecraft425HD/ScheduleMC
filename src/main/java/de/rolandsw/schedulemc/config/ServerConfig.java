package de.rolandsw.schedulemc.config;

import de.rolandsw.schedulemc.vehicle.VehicleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

/** Server-Einstellungen der Fahrzeuge, Zapfsäulen und des Abschleppdienstes. */
public class ServerConfig {

    public final ForgeConfigSpec.IntValue fuelStationTransferRate;
    public final ForgeConfigSpec.ConfigValue<List<? extends String>> fuelStationValidFuels;
    public final ForgeConfigSpec.IntValue fuelStationMorningPricePer10mb;
    public final ForgeConfigSpec.IntValue fuelStationEveningPricePer10mb;
    public final ForgeConfigSpec.DoubleValue repairKitRepairAmount;
    public final ForgeConfigSpec.DoubleValue vehicleOffroadSpeed;
    public final ForgeConfigSpec.DoubleValue vehicleOnroadSpeed;
    public final ForgeConfigSpec.ConfigValue<List<? extends String>> vehicleDriveBlocks;
    public final ForgeConfigSpec.BooleanValue damageEntities;
    public final ForgeConfigSpec.BooleanValue hornFlee;
    public final ForgeConfigSpec.BooleanValue useBattery;

    public final ForgeConfigSpec.IntValue engineStartFuelConsumption;
    public final ForgeConfigSpec.IntValue idleFuelConsumptionInterval;
    public final ForgeConfigSpec.IntValue idleBatteryRechargeRate;
    public final ForgeConfigSpec.DoubleValue drivingBatteryRechargeMultiplier;
    public final ForgeConfigSpec.IntValue temperatureUpdateInterval;

    public final ForgeConfigSpec.IntValue tankSmallMaxFuel;
    public final ForgeConfigSpec.IntValue tankMediumMaxFuel;
    public final ForgeConfigSpec.IntValue tankLargeMaxFuel;

    public final ForgeConfigSpec.DoubleValue normalMotorFuelConsumption;
    public final ForgeConfigSpec.DoubleValue performanceMotorFuelConsumption;
    public final ForgeConfigSpec.DoubleValue performance2MotorFuelConsumption;

    // Towing Service Configuration
    public final ForgeConfigSpec.DoubleValue towingBaseFee;
    public final ForgeConfigSpec.DoubleValue towingDistanceFeePerBlock;
    public final ForgeConfigSpec.IntValue towingDamageReductionPercent;

    // Membership Configuration
    public final ForgeConfigSpec.IntValue membershipPaymentIntervalDays;
    public final ForgeConfigSpec.DoubleValue membershipBronzeFee;
    public final ForgeConfigSpec.IntValue membershipBronzeCoveragePercent;
    public final ForgeConfigSpec.DoubleValue membershipSilverFee;
    public final ForgeConfigSpec.IntValue membershipSilverCoveragePercent;
    public final ForgeConfigSpec.DoubleValue membershipGoldFee;
    public final ForgeConfigSpec.IntValue membershipGoldCoveragePercent;

    // Vehicle Aging (Odometer)
    public final ForgeConfigSpec.BooleanValue vehicleAgingEnabled;
    public final ForgeConfigSpec.LongValue odometerTier1;
    public final ForgeConfigSpec.LongValue odometerTier2;
    public final ForgeConfigSpec.LongValue odometerTier3;
    public final ForgeConfigSpec.DoubleValue agingMaxHealthTier0;
    public final ForgeConfigSpec.DoubleValue agingMaxHealthTier1;
    public final ForgeConfigSpec.DoubleValue agingMaxHealthTier2;
    public final ForgeConfigSpec.DoubleValue agingMaxHealthTier3;

    // Tire Season System (Serene Seasons Integration)
    public final ForgeConfigSpec.BooleanValue tireSeasonEnabled;
    public final ForgeConfigSpec.DoubleValue tireSeasonCorrectModifier;
    public final ForgeConfigSpec.DoubleValue tireSeasonWrongModifier;
    public final ForgeConfigSpec.DoubleValue tireSeasonAllSeasonModifier;

    private final Map<VehicleType, ForgeConfigSpec.IntValue> salesPerDayValues = new EnumMap<>(VehicleType.class);
    private final Map<VehicleType, ForgeConfigSpec.IntValue> salesPerWeekValues = new EnumMap<>(VehicleType.class);

    // Die Listen werden beim ersten Zugriff nach jedem Neuladen ausgewertet
    private List<? extends String> parsedFuelSource;
    private Predicate<Fluid> parsedFuels;
    private List<? extends String> parsedRoadSource;
    private Predicate<Block> parsedRoads;

    public ServerConfig(ForgeConfigSpec.Builder builder) {
        fuelStationTransferRate = builder.defineInRange("machines.fuel_station.transfer_rate", 5, 1, Short.MAX_VALUE);
        fuelStationValidFuels = builder.comment("If it starts with '#' it is a tag").defineList("machines.fuel_station.valid_fuels", Collections.singletonList("#schedulemc:fuel_station"), Objects::nonNull);
        fuelStationMorningPricePer10mb = builder.comment("Price per 10 mb of fuel during morning (0-12000 ticks, 6:00-18:00)").defineInRange("machines.fuel_station.morning_price_per_10mb", 10, 0, Integer.MAX_VALUE);
        fuelStationEveningPricePer10mb = builder.comment("Price per 10 mb of fuel during evening (12000-24000 ticks, 18:00-6:00)").defineInRange("machines.fuel_station.evening_price_per_10mb", 5, 0, Integer.MAX_VALUE);
        repairKitRepairAmount = builder.defineInRange("items.repair_kit.repair_amount", 5F, 0.1F, 100F);

        damageEntities = builder.comment("Whether the vehicles should damage living entities they drive into").define("vehicle.damage_entities", true);
        hornFlee = builder.comment("Whether monsters flee from the vehicle when the horn is activated").define("vehicle.horn_flee", true);
        useBattery = builder.comment("True if starting the vehicle should use battery").define("vehicle.use_battery", true);
        engineStartFuelConsumption = builder.comment("How much fuel is consumed when starting the engine (in mb)").defineInRange("vehicle.engine_start_fuel_consumption", 5, 0, 100);
        idleFuelConsumptionInterval = builder.comment("How often fuel is consumed while idling (in ticks). 600 ticks = 30 seconds. Lower = more frequent consumption.").defineInRange("vehicle.idle_fuel_consumption_interval", 600, 20, 12000);
        idleBatteryRechargeRate = builder.comment("How much battery is recharged per tick while idling (with engine running)").defineInRange("vehicle.idle_battery_recharge_rate", 1, 0, 100);
        drivingBatteryRechargeMultiplier = builder.comment("Battery recharge rate multiplier based on speed while driving. Recharge = idleRate * speed * multiplier").defineInRange("vehicle.driving_battery_recharge_multiplier", 20.0D, 0.0D, 1000.0D);
        temperatureUpdateInterval = builder.comment("How often vehicle temperature is updated (in ticks). 20 ticks = 1 second.").defineInRange("vehicle.temperature_update_interval", 20, 1, 200);
        vehicleOffroadSpeed = builder.comment("The speed modifier for vehicles on non road blocks").defineInRange("vehicle.offroad_speed_modifier", 1D, 0.001D, 1D);
        vehicleOnroadSpeed = builder.comment("The speed modifier for vehicles on road blocks").defineInRange("vehicle.onroad_speed_modifier", 1D, 0.001D, 1D);
        vehicleDriveBlocks = builder.comment("Road blocks; if it starts with '#' it is a tag").defineList("vehicle.road_blocks.blocks", Collections.singletonList("#schedulemc:drivable_blocks"), Objects::nonNull);

        tankSmallMaxFuel = builder.comment("Default tank: 5.5 Liter = 5500 mB").defineInRange("vehicle.parts.small_tank.max_fuel", 5500, 100, 100_000);
        tankMediumMaxFuel = builder.comment("1st upgrade: 7.5 Liter = 7500 mB").defineInRange("vehicle.parts.medium_tank.max_fuel", 7500, 100, 100_000);
        tankLargeMaxFuel = builder.comment("2nd upgrade: 10 Liter = 10000 mB").defineInRange("vehicle.parts.large_tank.max_fuel", 10000, 100, 100_000);

        normalMotorFuelConsumption = builder.comment("Fuel consumption of the normal motor in liters per 10 km (500 blocks = 1 km)").defineInRange("vehicle.fuel.normal_motor_consumption_per_10km", 5.5D, 0.1D, 100.0D);
        performanceMotorFuelConsumption = builder.comment("Fuel consumption of the performance motor in liters per 10 km").defineInRange("vehicle.fuel.performance_motor_consumption_per_10km", 7.0D, 0.1D, 100.0D);
        performance2MotorFuelConsumption = builder.comment("Fuel consumption of the performance 2 motor in liters per 10 km").defineInRange("vehicle.fuel.performance_2_motor_consumption_per_10km", 8.5D, 0.1D, 100.0D);

        towingBaseFee = builder.comment("Base fee for towing a vehicle (in €)").defineInRange("towing.base_fee", 100.0D, 0.0D, 10000.0D);
        towingDistanceFeePerBlock = builder.comment("Additional fee per block distance (in €)").defineInRange("towing.distance_fee_per_block", 0.5D, 0.0D, 100.0D);
        towingDamageReductionPercent = builder.comment("Damage points repaired when a vehicle is towed").defineInRange("towing.damage_reduction_percent", 10, 0, 100);

        membershipPaymentIntervalDays = builder.comment("How often membership fees are charged (in Minecraft days)").defineInRange("towing.membership.payment_interval_days", 7, 1, 30);
        membershipBronzeFee = builder.comment("Monthly fee for Bronze membership (in €)").defineInRange("towing.membership.bronze.fee", 50.0D, 0.0D, 10000.0D);
        membershipBronzeCoveragePercent = builder.comment("Percentage of towing costs covered by Bronze membership").defineInRange("towing.membership.bronze.coverage_percent", 33, 0, 100);
        membershipSilverFee = builder.comment("Monthly fee for Silver membership (in €)").defineInRange("towing.membership.silver.fee", 150.0D, 0.0D, 10000.0D);
        membershipSilverCoveragePercent = builder.comment("Percentage of towing costs covered by Silver membership").defineInRange("towing.membership.silver.coverage_percent", 66, 0, 100);
        membershipGoldFee = builder.comment("Monthly fee for Gold membership (in €)").defineInRange("towing.membership.gold.fee", 300.0D, 0.0D, 10000.0D);
        membershipGoldCoveragePercent = builder.comment("Percentage of towing costs covered by Gold membership (100 = free towing)").defineInRange("towing.membership.gold.coverage_percent", 100, 0, 100);

        vehicleAgingEnabled = builder.comment("Enable vehicle aging system. Vehicles degrade as they accumulate distance.").define("vehicle.aging.enabled", true);
        odometerTier1 = builder.comment("Blocks driven until max health drops to tier 1 (default: 250000 = 250km)").defineInRange("vehicle.aging.odometer_tier_1", 250_000L, 1L, 10_000_000L);
        odometerTier2 = builder.comment("Blocks driven until max health drops to tier 2 (default: 500000 = 500km)").defineInRange("vehicle.aging.odometer_tier_2", 500_000L, 1L, 10_000_000L);
        odometerTier3 = builder.comment("Blocks driven until max health drops to tier 3 (default: 750000 = 750km)").defineInRange("vehicle.aging.odometer_tier_3", 750_000L, 1L, 10_000_000L);
        agingMaxHealthTier0 = builder.comment("Max health percentage for tier 0 (0-tier1 blocks). 1.0 = 100%").defineInRange("vehicle.aging.max_health_tier_0", 1.0D, 0.01D, 1.0D);
        agingMaxHealthTier1 = builder.comment("Max health percentage for tier 1 (tier1-tier2 blocks). 0.75 = 75%").defineInRange("vehicle.aging.max_health_tier_1", 0.75D, 0.01D, 1.0D);
        agingMaxHealthTier2 = builder.comment("Max health percentage for tier 2 (tier2-tier3 blocks). 0.5 = 50%").defineInRange("vehicle.aging.max_health_tier_2", 0.5D, 0.01D, 1.0D);
        agingMaxHealthTier3 = builder.comment("Max health percentage for tier 3 (tier3+ blocks). 0.25 = 25%").defineInRange("vehicle.aging.max_health_tier_3", 0.25D, 0.01D, 1.0D);

        tireSeasonEnabled = builder.comment("Enable tire season system. Requires Serene Seasons mod. Wrong tires reduce speed.").define("vehicle.tire_season.enabled", true);
        tireSeasonCorrectModifier = builder.comment("Speed modifier when correct tires for the season are equipped (1.0 = 100%)").defineInRange("vehicle.tire_season.correct_modifier", 1.0D, 0.1D, 1.0D);
        tireSeasonWrongModifier = builder.comment("Speed modifier when wrong tires for the season are equipped (0.5 = 50%)").defineInRange("vehicle.tire_season.wrong_modifier", 0.5D, 0.1D, 1.0D);
        tireSeasonAllSeasonModifier = builder.comment("Speed modifier for all-season tires (0.85 = 85%)").defineInRange("vehicle.tire_season.all_season_modifier", 0.85D, 0.1D, 1.0D);

        // Verkaufsgrenzen je Händler und Modell (Minecraft-Tage)
        for (VehicleType type : VehicleType.values()) {
            if (type.sale == null) continue;
            salesPerDayValues.put(type, builder.defineInRange("sales." + type.id + ".per_day", type.sale.perDay(), 0, 1000));
            salesPerWeekValues.put(type, builder.defineInRange("sales." + type.id + ".per_week", type.sale.perWeek(), 0, 10000));
        }
    }

    public int salesPerDay(VehicleType type) {
        ForgeConfigSpec.IntValue value = salesPerDayValues.get(type);
        return value == null ? 0 : value.get();
    }

    public int salesPerWeek(VehicleType type) {
        ForgeConfigSpec.IntValue value = salesPerWeekValues.get(type);
        return value == null ? 0 : value.get();
    }

    /** Darf diese Flüssigkeit getankt werden? */
    public boolean isValidFuel(Fluid fluid) {
        List<? extends String> source = fuelStationValidFuels.get();
        if (source != parsedFuelSource) {
            parsedFuels = matcher(source, BuiltInRegistries.FLUID::get, f -> TagKey.create(Registries.FLUID, f), (f, tag) -> f.is(tag));
            parsedFuelSource = source;
        }
        return parsedFuels.test(fluid);
    }

    /** Ist dieser Block eine Straße? */
    public boolean isRoad(Block block) {
        List<? extends String> source = vehicleDriveBlocks.get();
        if (source != parsedRoadSource) {
            parsedRoads = matcher(source, BuiltInRegistries.BLOCK::get, f -> TagKey.create(Registries.BLOCK, f),
                    (b, tag) -> b.defaultBlockState().is(tag));
            parsedRoadSource = source;
        }
        return parsedRoads.test(block);
    }

    private static <T> Predicate<T> matcher(List<? extends String> entries, java.util.function.Function<ResourceLocation, T> byId,
                                            java.util.function.Function<ResourceLocation, TagKey<T>> tagOf,
                                            java.util.function.BiPredicate<T, TagKey<T>> in) {
        Predicate<T> result = value -> false;
        for (String entry : entries) {
            boolean isTag = entry.startsWith("#");
            ResourceLocation id = ResourceLocation.tryParse(isTag ? entry.substring(1) : entry);
            if (id == null) continue;
            if (isTag) {
                TagKey<T> tag = tagOf.apply(id);
                result = result.or(value -> in.test(value, tag));
            } else {
                T single = byId.apply(id);
                result = result.or(value -> value == single);
            }
        }
        return result;
    }
}
