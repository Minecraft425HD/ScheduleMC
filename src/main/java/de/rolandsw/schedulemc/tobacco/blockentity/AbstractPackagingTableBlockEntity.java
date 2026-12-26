package de.rolandsw.schedulemc.tobacco.blockentity;

import de.rolandsw.schedulemc.cannabis.items.CuredBudItem;
import de.rolandsw.schedulemc.cannabis.items.TrimmedBudItem;
import de.rolandsw.schedulemc.coca.items.CocaineItem;
import de.rolandsw.schedulemc.coca.items.CrackRockItem;
import de.rolandsw.schedulemc.lsd.items.BlotterItem;
import de.rolandsw.schedulemc.mdma.items.EcstasyPillItem;
import de.rolandsw.schedulemc.meth.items.MethItem;
import de.rolandsw.schedulemc.mushroom.items.DriedMushroomItem;
import de.rolandsw.schedulemc.poppy.items.HeroinItem;
import de.rolandsw.schedulemc.production.core.DrugType;
import de.rolandsw.schedulemc.production.core.ProductionQuality;
import de.rolandsw.schedulemc.production.core.ProductionType;
import de.rolandsw.schedulemc.tobacco.items.FermentedTobaccoLeafItem;
import de.rolandsw.schedulemc.utility.IUtilityConsumer;
import de.rolandsw.schedulemc.production.blockentity.AbstractItemHandlerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;

/**
 * Abstrakte Basisklasse für Packaging Table BlockEntities
 *
 * Eliminiert ~395 Zeilen Duplikation über 3 Packaging Tables:
 * - SmallPackagingTableBlockEntity (1g, 5g)
 * - MediumPackagingTableBlockEntity (10g, 25g)
 * - LargePackagingTableBlockEntity (50g, 100g)
 *
 * Gemeinsame Funktionalität:
 * - extractPackagingData() - 63 Zeilen
 * - findFreeSlot() - 7 Zeilen
 * - addItemToSlots() - 15 Zeilen
 * - Capability setup - 25 Zeilen
 * - NBT save/load - 10 Zeilen
 * - drops() - 6 Zeilen
 *
 * Subklassen implementieren nur:
 * - getDisplayName()
 * - createMenu()
 * - Package-Weight-spezifische Logik
 */
public abstract class AbstractPackagingTableBlockEntity extends AbstractItemHandlerBlockEntity implements MenuProvider, IUtilityConsumer {

    public AbstractPackagingTableBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int slots) {
        super(type, pos, state);
        this.itemHandler = createItemHandler(slots);  // NOPMD
    }

    /**
     * Erstellt ItemStackHandler mit Slot-Validierung
     * Subklassen können überschreiben für custom Validierung
     */
    protected ItemStackHandler createItemHandler(int slots) {
        return new ItemStackHandler(slots) {
            @Override
            protected void onContentsChanged(int slot) {
                setChanged();
            }
        };
    }

    public ItemStack getInputStack() {
        return itemHandler.getStackInSlot(0);
    }

    public void setInputStack(ItemStack stack) {
        itemHandler.setStackInSlot(0, stack);
    }

    // ═══════════════════════════════════════════════════════════
    // GEMEINSAME HELPER-METHODEN (eliminiert ~85 Zeilen Duplikation)
    // ═══════════════════════════════════════════════════════════

    /**
     * Helper class to store drug packaging data
     */
    protected static class PackagingData {
        final DrugType drugType;
        final ProductionQuality quality;
        final ProductionType variant;
        final String itemType;

        PackagingData(DrugType drugType, ProductionQuality quality, ProductionType variant, String itemType) {
            this.drugType = drugType;
            this.quality = quality;
            this.variant = variant;
            this.itemType = itemType;
        }
    }

    /**
     * Rekonstruiert das ursprüngliche Item aus einem PackagedDrugItem
     *
     * @param packagedItem Das verpackte Item
     * @param count Anzahl der Items die erstellt werden sollen
     * @return Das rekonstruierte Item mit NBT-Daten
     */
    protected ItemStack reconstructItemFromPackage(ItemStack packagedItem, int count) {
        if (!(packagedItem.getItem() instanceof de.rolandsw.schedulemc.production.items.PackagedDrugItem)) {
            return ItemStack.EMPTY;
        }

        String itemType = de.rolandsw.schedulemc.production.items.PackagedDrugItem.getItemType(packagedItem);
        String qualityStr = de.rolandsw.schedulemc.production.items.PackagedDrugItem.getQuality(packagedItem);
        String variantStr = de.rolandsw.schedulemc.production.items.PackagedDrugItem.getVariant(packagedItem);

        if (itemType == null) {
            return ItemStack.EMPTY;
        }

        // Parse Quality und Variant
        de.rolandsw.schedulemc.production.core.ProductionQuality quality =
            de.rolandsw.schedulemc.production.items.PackagedDrugItem.parseQuality(qualityStr);
        de.rolandsw.schedulemc.production.core.ProductionType variant =
            de.rolandsw.schedulemc.production.items.PackagedDrugItem.parseVariant(variantStr);

        ItemStack result = ItemStack.EMPTY;

        // Erstelle das richtige Item basierend auf ItemType
        switch (itemType) {
            case "TOBACCO":
                if (variant instanceof de.rolandsw.schedulemc.tobacco.TobaccoType tobaccoType &&
                    quality instanceof de.rolandsw.schedulemc.tobacco.TobaccoQuality tobaccoQuality) {
                    result = de.rolandsw.schedulemc.tobacco.items.FermentedTobaccoLeafItem.create(tobaccoType, tobaccoQuality, count);
                } else {
                    // Fallback with defaults
                    result = de.rolandsw.schedulemc.tobacco.items.FermentedTobaccoLeafItem.create(
                        de.rolandsw.schedulemc.tobacco.TobaccoType.VIRGINIA,
                        de.rolandsw.schedulemc.tobacco.TobaccoQuality.GOOD,
                        count
                    );
                }
                break;

            case "COCAINE":
                if (variant instanceof de.rolandsw.schedulemc.coca.CocaType cocaType &&
                    quality instanceof de.rolandsw.schedulemc.tobacco.TobaccoQuality tobaccoQuality) {
                    result = de.rolandsw.schedulemc.coca.items.CocaineItem.create(cocaType, tobaccoQuality, count);
                } else {
                    // Fallback with defaults
                    result = de.rolandsw.schedulemc.coca.items.CocaineItem.create(
                        de.rolandsw.schedulemc.coca.CocaType.BOLIVIAN,
                        de.rolandsw.schedulemc.tobacco.TobaccoQuality.GOOD,
                        count
                    );
                }
                break;

            case "CRACK":
                if (variant instanceof de.rolandsw.schedulemc.coca.CocaType cocaType &&
                    quality instanceof de.rolandsw.schedulemc.coca.CrackQuality crackQuality) {
                    result = de.rolandsw.schedulemc.coca.items.CrackRockItem.create(cocaType, crackQuality, count);
                } else {
                    // Fallback with defaults
                    result = de.rolandsw.schedulemc.coca.items.CrackRockItem.create(
                        de.rolandsw.schedulemc.coca.CocaType.BOLIVIAN,
                        de.rolandsw.schedulemc.coca.CrackQuality.POOR,
                        count
                    );
                }
                break;

            case "HEROIN":
                if (variant instanceof de.rolandsw.schedulemc.poppy.PoppyType poppyType &&
                    quality instanceof de.rolandsw.schedulemc.tobacco.TobaccoQuality tobaccoQuality) {
                    result = de.rolandsw.schedulemc.poppy.items.HeroinItem.create(poppyType, tobaccoQuality, count);
                } else {
                    // Fallback with defaults
                    result = de.rolandsw.schedulemc.poppy.items.HeroinItem.create(
                        de.rolandsw.schedulemc.poppy.PoppyType.TURKISH,
                        de.rolandsw.schedulemc.tobacco.TobaccoQuality.GOOD,
                        count
                    );
                }
                break;

            case "METH":
                if (quality instanceof de.rolandsw.schedulemc.meth.MethQuality methQuality) {
                    result = de.rolandsw.schedulemc.meth.items.MethItem.create(methQuality, count);
                } else {
                    // Fallback with defaults
                    result = de.rolandsw.schedulemc.meth.items.MethItem.create(
                        de.rolandsw.schedulemc.meth.MethQuality.POOR,
                        count
                    );
                }
                break;

            case "BLOTTER": {
                de.rolandsw.schedulemc.lsd.LSDDosage dosage = quality instanceof de.rolandsw.schedulemc.lsd.LSDDosage d
                    ? d : de.rolandsw.schedulemc.lsd.LSDDosage.GOOD;
                result = BlotterItem.create(dosage, dosage.getMicrograms(), de.rolandsw.schedulemc.lsd.BlotterDesign.SKULL, count);
                break;
            }

            case "ECSTASY": {
                de.rolandsw.schedulemc.mdma.MDMAQuality mq = quality instanceof de.rolandsw.schedulemc.mdma.MDMAQuality m
                    ? m : de.rolandsw.schedulemc.mdma.MDMAQuality.GOOD;
                result = EcstasyPillItem.create(mq, de.rolandsw.schedulemc.mdma.PillDesign.TESLA, de.rolandsw.schedulemc.mdma.PillColor.PINK, count);
                break;
            }

            case "MUSHROOM":
                if (variant instanceof de.rolandsw.schedulemc.mushroom.MushroomType mushroomType &&
                    quality instanceof de.rolandsw.schedulemc.tobacco.TobaccoQuality tobaccoQuality) {
                    result = de.rolandsw.schedulemc.mushroom.items.DriedMushroomItem.create(mushroomType, tobaccoQuality, count);
                } else {
                    // Fallback - but mushroom type is required, so return empty if not available
                    if (variant instanceof de.rolandsw.schedulemc.mushroom.MushroomType mushroomType) {
                        result = de.rolandsw.schedulemc.mushroom.items.DriedMushroomItem.create(
                            mushroomType,
                            de.rolandsw.schedulemc.tobacco.TobaccoQuality.GOOD,
                            count
                        );
                    }
                }
                break;

            case "TRIMMED_CANNABIS":
                if (variant instanceof de.rolandsw.schedulemc.cannabis.CannabisStrain cannabisStrain &&
                    quality instanceof de.rolandsw.schedulemc.cannabis.CannabisQuality cannabisQuality) {
                    result = de.rolandsw.schedulemc.cannabis.items.TrimmedBudItem.create(cannabisStrain, cannabisQuality, count);
                } else {
                    // Fallback with defaults
                    result = de.rolandsw.schedulemc.cannabis.items.TrimmedBudItem.create(
                        de.rolandsw.schedulemc.cannabis.CannabisStrain.HYBRID,
                        de.rolandsw.schedulemc.cannabis.CannabisQuality.GOOD,
                        count
                    );
                }
                break;

            case "CURED_CANNABIS":
                if (variant instanceof de.rolandsw.schedulemc.cannabis.CannabisStrain cannabisStrain &&
                    quality instanceof de.rolandsw.schedulemc.cannabis.CannabisQuality cannabisQuality) {
                    result = de.rolandsw.schedulemc.cannabis.items.CuredBudItem.create(cannabisStrain, cannabisQuality, count, 0);
                } else {
                    // Fallback with defaults
                    result = de.rolandsw.schedulemc.cannabis.items.CuredBudItem.create(
                        de.rolandsw.schedulemc.cannabis.CannabisStrain.HYBRID,
                        de.rolandsw.schedulemc.cannabis.CannabisQuality.GOOD,
                        count,
                        0
                    );
                }
                break;
            default:
                break;
        }

        return result;
    }

    /**
     * Extracts DrugType, Quality, and Variant from any packageable drug item
     *
     * ELIMINIERT: 63 Zeilen Duplikation (100% identisch in allen 3 Packaging Tables)
     */
    protected PackagingData extractPackagingData(ItemStack input) {
        Item item = input.getItem();

        if (item instanceof FermentedTobaccoLeafItem) {
            return new PackagingData(
                DrugType.TOBACCO,
                FermentedTobaccoLeafItem.getQuality(input),
                FermentedTobaccoLeafItem.getType(input),
                "TOBACCO"
            );
        } else if (item instanceof CocaineItem) {
            return new PackagingData(
                DrugType.COCAINE,
                CocaineItem.getQuality(input),
                CocaineItem.getType(input),
                "COCAINE"
            );
        } else if (item instanceof CrackRockItem) {
            return new PackagingData(
                DrugType.COCAINE, // Crack is COCAINE drug type
                CrackRockItem.getQuality(input),
                CrackRockItem.getType(input),
                "CRACK"
            );
        } else if (item instanceof HeroinItem) {
            return new PackagingData(
                DrugType.HEROIN,
                HeroinItem.getQuality(input),
                HeroinItem.getType(input),
                "HEROIN"
            );
        } else if (item instanceof MethItem) {
            return new PackagingData(
                DrugType.METH,
                MethItem.getQuality(input),
                null, // Meth has no variant/type
                "METH"
            );
        } else if (item instanceof BlotterItem) {
            return new PackagingData(
                DrugType.LSD,
                BlotterItem.getDosage(input),
                null,
                "BLOTTER"
            );
        } else if (item instanceof EcstasyPillItem) {
            return new PackagingData(
                DrugType.MDMA,
                EcstasyPillItem.getQuality(input),
                null,
                "ECSTASY"
            );
        } else if (item instanceof DriedMushroomItem driedMushroom) {
            return new PackagingData(
                DrugType.MUSHROOM,
                DriedMushroomItem.getQuality(input),
                driedMushroom.getMushroomType(),
                "MUSHROOM"
            );
        } else if (item instanceof TrimmedBudItem) {
            return new PackagingData(
                DrugType.CANNABIS,
                TrimmedBudItem.getQuality(input),
                TrimmedBudItem.getStrain(input),
                "TRIMMED_CANNABIS"
            );
        } else if (item instanceof CuredBudItem) {
            return new PackagingData(
                DrugType.CANNABIS,
                CuredBudItem.getQuality(input),
                CuredBudItem.getStrain(input),
                "CURED_CANNABIS"
            );
        }

        return null; // Item not packageable
    }

    /**
     * Findet einen freien Slot im angegebenen Bereich
     *
     * ELIMINIERT: 7 Zeilen Duplikation × 3 = 21 Zeilen
     */
    protected int findFreeSlot(int startSlot, int endSlot) {
        for (int i = startSlot; i <= endSlot; i++) {
            if (itemHandler.getStackInSlot(i).isEmpty()) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Fügt Items zu Slots hinzu (verteilt über Bereich)
     *
     * ELIMINIERT: 15 Zeilen Duplikation × 3 = 45 Zeilen
     */
    protected void addItemToSlots(ItemStack item, int startSlot, int endSlot) {
        int remaining = item.getCount();

        for (int slot = startSlot; slot <= endSlot && remaining > 0; slot++) {
            ItemStack slotStack = itemHandler.getStackInSlot(slot);

            if (slotStack.isEmpty()) {
                int toAdd = Math.min(remaining, item.getMaxStackSize());
                ItemStack newStack = item.copy();
                newStack.setCount(toAdd);
                itemHandler.setStackInSlot(slot, newStack);
                remaining -= toAdd;
            } else if (ItemStack.isSameItemSameTags(slotStack, item)) {
                int toAdd = Math.min(remaining, item.getMaxStackSize() - slotStack.getCount());
                slotStack.grow(toAdd);
                remaining -= toAdd;
            }
        }
        if (remaining > 0 && level != null) {
            ItemStack rest = item.copy();
            rest.setCount(remaining);
            net.minecraft.world.level.block.Block.popResource(level, worldPosition, rest);
        }
    }

    // ═══════════════════════════════════════════════════════════
    // NBT SAVE/LOAD (eliminiert ~10 Zeilen × 3 = 30 Zeilen)
    // ═══════════════════════════════════════════════════════════

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Inventory", itemHandler.serializeNBT());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        itemHandler.deserializeNBT(tag.getCompound("Inventory"));
    }

    // ═══════════════════════════════════════════════════════════
    // DROPS (eliminiert ~6 Zeilen × 3 = 18 Zeilen)
    // ═══════════════════════════════════════════════════════════

    /** Nimmt ein Paket nur zurueck, wenn sein Inhalt zum Eingang passt und noch hineinpasst. */
    protected boolean tryUnpack(ItemStack packagedItem) {
        ItemStack content = reconstructItemFromPackage(packagedItem,
            de.rolandsw.schedulemc.production.items.PackagedDrugItem.getWeight(packagedItem));
        ItemStack input = getInputStack();
        if (content.isEmpty() || content.getCount() + input.getCount() > content.getMaxStackSize()
            || (!input.isEmpty() && !ItemStack.isSameItemSameTags(input, content))) {
            return false;
        }
        content.grow(input.getCount());
        setInputStack(content);
        return true;
    }

    public void drops() {
        SimpleContainer inventory = new SimpleContainer(itemHandler.getSlots());
        for (int i = 0; i < itemHandler.getSlots(); i++) {
            inventory.setItem(i, itemHandler.getStackInSlot(i));
        }
        Containers.dropContents(this.level, this.worldPosition, inventory);
    }

    // ═══════════════════════════════════════════════════════════
    // UTILITY CONSUMER INTERFACE
    // ═══════════════════════════════════════════════════════════


    /** Liegt etwas auf dem Tisch? Steuert das eingeschaltete Modell. */
    public boolean isInUse() {
        for (int i = 0; i < itemHandler.getSlots(); i++) {
            if (!itemHandler.getStackInSlot(i).isEmpty()) {
                return true;
            }
        }
        return false;
    }
}
