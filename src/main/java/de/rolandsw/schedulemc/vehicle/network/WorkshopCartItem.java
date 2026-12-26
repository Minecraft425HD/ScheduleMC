package de.rolandsw.schedulemc.vehicle.network;

import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.vehicle.TireType;
import de.rolandsw.schedulemc.vehicle.VehicleUpgrades;
import de.rolandsw.schedulemc.vehicle.entity.VehicleEntity;
import net.minecraft.network.FriendlyByteBuf;

/** Ein Posten im Werkstatt-Warenkorb; value ist die Zielstufe, die Farbe bzw. der Reifentyp. */
public record WorkshopCartItem(Type type, int value) {
    public enum Type {
        SERVICE_REPAIR,
        SERVICE_BATTERY,
        SERVICE_OIL,
        UPGRADE_MOTOR,
        UPGRADE_TANK,
        PAINT_CHANGE,
        TIRE_CHANGE
    }

    public WorkshopCartItem(Type type) {
        this(type, 0);
    }

    public static WorkshopCartItem tire(TireType tire) {
        return new WorkshopCartItem(Type.TIRE_CHANGE, tire.ordinal());
    }

    /** Der bestellte Reifen, null bei anderen Posten oder ungültigem Wert. */
    public TireType tireType() {
        return type == Type.TIRE_CHANGE && value >= 0 && value < TireType.values().length ? TireType.values()[value] : null;
    }

    public double calculateCost(VehicleEntity vehicle) {
        var config = ModConfigHandler.COMMON;
        return switch (type) {
            case SERVICE_REPAIR -> {
                float damage = Math.min(vehicle.getDamage(), 100);
                yield damage > 0 ? damage * config.WORKSHOP_REPAIR_COST_PER_PERCENT.get() : 0.0;
            }
            case SERVICE_BATTERY -> {
                float battery = 100F * vehicle.getBattery() / VehicleEntity.MAX_BATTERY;
                yield battery < 100 ? (100 - battery) * config.WORKSHOP_BATTERY_COST_PER_PERCENT.get() : 0.0;
            }
            case SERVICE_OIL -> config.WORKSHOP_OIL_CHANGE_COST.get();
            case UPGRADE_MOTOR -> value == 2 ? config.WORKSHOP_MOTOR_UPGRADE_COST_LVL2.get()
                    : value == 3 ? config.WORKSHOP_MOTOR_UPGRADE_COST_LVL3.get() : 0.0;
            case UPGRADE_TANK -> value == 2 ? config.WORKSHOP_TANK_UPGRADE_COST_LVL2.get()
                    : value == 3 ? config.WORKSHOP_TANK_UPGRADE_COST_LVL3.get() : 0.0;
            case PAINT_CHANGE -> vehicle.getPaintColor() == value ? 0.0 : config.WORKSHOP_PAINT_CHANGE_COST.get();
            case TIRE_CHANGE -> tireType() == null ? 0.0 : config.WORKSHOP_TIRE_UPGRADE_COST.get()
                    * VehicleUpgrades.priceFactor(vehicle.getPaidTireStage(), tireType());
        };
    }

    void write(FriendlyByteBuf buf) {
        buf.writeEnum(type);
        buf.writeVarInt(value);
    }

    static WorkshopCartItem read(FriendlyByteBuf buf) {
        return new WorkshopCartItem(buf.readEnum(Type.class), buf.readVarInt());
    }
}
