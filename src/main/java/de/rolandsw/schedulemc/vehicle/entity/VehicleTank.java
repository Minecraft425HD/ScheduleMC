package de.rolandsw.schedulemc.vehicle.entity;

import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.vehicle.fluids.ModFluids;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** Der Kraftstofftank als Flüssigkeitsbehälter, z. B. für die Zapfsäule. */
public class VehicleTank implements IFluidHandler {
    private final VehicleEntity vehicle;

    VehicleTank(VehicleEntity vehicle) {
        this.vehicle = vehicle;
    }

    private boolean isValidFuel(Fluid fluid) {
        return fluid == ModFluids.DIESEL.get() || ModConfigHandler.VEHICLE_SERVER.isValidFuel(fluid);
    }

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        return new FluidStack(ModFluids.DIESEL.get(), vehicle.getFuel());
    }

    @Override
    public int getTankCapacity(int tank) {
        return vehicle.getTankCapacity();
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return isValidFuel(stack.getFluid());
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (resource.isEmpty() || !isValidFuel(resource.getFluid())) return 0;
        int amount = Math.max(0, Math.min(resource.getAmount(), vehicle.getTankCapacity() - vehicle.getFuel()));
        if (action.execute()) vehicle.setFuel(vehicle.getFuel() + amount);
        return amount;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if (resource.isEmpty() || !isValidFuel(resource.getFluid())) return FluidStack.EMPTY;
        return drain(resource.getAmount(), action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        int amount = Math.min(maxDrain, vehicle.getFuel());
        if (amount <= 0) return FluidStack.EMPTY;
        if (action.execute()) vehicle.setFuel(vehicle.getFuel() - amount);
        return new FluidStack(ModFluids.DIESEL.get(), amount);
    }
}
