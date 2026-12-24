package de.rolandsw.schedulemc.production.blocks;

import de.rolandsw.schedulemc.cannabis.blocks.CannabisPlantBlock;
import de.rolandsw.schedulemc.cannabis.items.CannabisSeedItem;
import de.rolandsw.schedulemc.coffee.blocks.CoffeePlantBlock;
import de.rolandsw.schedulemc.coffee.items.CoffeeSeedlingItem;
import de.rolandsw.schedulemc.coca.blocks.CocaPlantBlock;
import de.rolandsw.schedulemc.coca.items.CocaSeedItem;
import de.rolandsw.schedulemc.mushroom.items.FreshMushroomItem;
import de.rolandsw.schedulemc.mushroom.items.ManureBagItem;
import de.rolandsw.schedulemc.mushroom.items.SporeSyringeItem;
import de.rolandsw.schedulemc.poppy.blocks.PoppyPlantBlock;
import de.rolandsw.schedulemc.poppy.items.PoppySeedItem;
import de.rolandsw.schedulemc.production.blockentity.PlantPotBlockEntity;
import de.rolandsw.schedulemc.production.core.PotType;
import de.rolandsw.schedulemc.tobacco.blocks.TobaccoPlantBlock;
import de.rolandsw.schedulemc.tobacco.items.SoilBagItem;
import de.rolandsw.schedulemc.tobacco.items.TobaccoSeedItem;
import de.rolandsw.schedulemc.tobacco.items.WateringCanItem;
import de.rolandsw.schedulemc.wine.blocks.GrapevineBlock;
import de.rolandsw.schedulemc.wine.items.GrapeSeedlingItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Universal Plant Pot Block
 * Supports all plant types: Tobacco, Cannabis, Coca, Poppy, Mushrooms
 */
public class PlantPotBlock extends Block implements EntityBlock {

    private final PotType potType;

    public PlantPotBlock(PotType potType, Properties properties) {
        super(properties);
        this.potType = potType;
    }

    public PotType getPotType() {
        return potType;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        PlantPotBlockEntity be = new PlantPotBlockEntity(pos, state);
        be.setPotType(potType);
        return be;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : (lvl, pos, st, be) -> {
            if (be instanceof PlantPotBlockEntity potBE) {
                potBE.tick();
            }
        };
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;

        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof PlantPotBlockEntity potBE)) return InteractionResult.PASS;

        ItemStack handStack = player.getItemInHand(hand);
        var potData = potBE.getPotData();

        // ═══════════════════════════════════════════════════════════
        // 1. ERDE BEFÜLLEN (Jeder Sack gibt 33 Erde)
        // ═══════════════════════════════════════════════════════════
        if (handStack.getItem() instanceof SoilBagItem soilBagItem) {
            // Nicht während Pflanze wächst
            if (potData.hasPlant()) {
                player.displayClientMessage(Component.translatable(
                    "block.plant_pot.cannot_add_soil_while_growing"
                ), true);
                return InteractionResult.FAIL;
            }

            // Prüfe ob genug Platz für 33 Erde (mindestens 33 müssen fehlen)
            if (!potData.canAddSoilBag()) {
                double missing = potData.getMissingSoil();
                if (missing < de.rolandsw.schedulemc.production.core.PotType.SOIL_PER_PLANT) {
                    player.displayClientMessage(Component.translatable(
                        "block.plant_pot.not_enough_space_for_soil",
                        (int) missing,
                        de.rolandsw.schedulemc.production.core.PotType.SOIL_PER_PLANT
                    ), true);
                } else {
                    player.displayClientMessage(Component.translatable(
                        "block.plant_pot.pot_full_soil"
                    ), true);
                }
                return InteractionResult.FAIL;
            }

            // Füge 33 Erde hinzu
            if (potData.addSoilFromBag()) {
                handStack.shrink(1); // Verbrauche Erdsack
                potBE.setChanged();
                level.sendBlockUpdated(pos, state, state, 3);

                player.displayClientMessage(Component.translatable(
                    "block.plant_pot.soil_added"), true);

                player.playSound(net.minecraft.sounds.SoundEvents.GRAVEL_PLACE, 1.0f, 1.0f);
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.FAIL;
        }

        // ═══════════════════════════════════════════════════════════
        // 1b. MIST BEFÜLLEN (für Pilze)
        // ═══════════════════════════════════════════════════════════
        if (handStack.getItem() instanceof ManureBagItem manureBagItem) {
            if (potData.hasPlant()) {
                player.displayClientMessage(Component.translatable(
                    "block.plant_pot.remove_plant_first"
                ), true);
                return InteractionResult.FAIL;
            }

            if (potData.hasSoil()) {
                player.displayClientMessage(Component.translatable(
                    "block.plant_pot.pot_has_soil"
                ), true);
                return InteractionResult.FAIL;
            }

            if (potData.getSoilLevel() >= potData.getMaxSoil()) {
                player.displayClientMessage(Component.translatable(
                    "block.plant_pot.pot_full_substrate"
                ), true);
                return InteractionResult.FAIL;
            }

            if (ManureBagItem.consumeUnits(handStack, 1)) {
                int plantsPerBag = manureBagItem.getPlantsPerBag();
                potData.addMistForPlants(plantsPerBag);
                potBE.setChanged();
                level.sendBlockUpdated(pos, state, state, 3);

                player.displayClientMessage(Component.translatable(
                    "block.plant_pot.mist_added_full",
                    (int)potData.getSoilLevel(),
                    potData.getMaxSoil(),
                    plantsPerBag
                ), false);

                player.playSound(net.minecraft.sounds.SoundEvents.GRAVEL_PLACE, 1.0f, 0.8f);
                return InteractionResult.SUCCESS;
            } else {
                player.displayClientMessage(Component.translatable(
                    "block.plant_pot.mist_bag_empty"
                ), true);
                return InteractionResult.FAIL;
            }
        }

        // ═══════════════════════════════════════════════════════════
        // 2. GIEßEN (FIXED!)
        // ═══════════════════════════════════════════════════════════
        if (handStack.getItem() instanceof WateringCanItem) {
            // Pilztoepfe enthalten Mist statt Erde und brauchen in der Fruchtung Wasser
            if (!potData.hasSoil() && !potData.hasMist()) {
                player.displayClientMessage(Component.translatable(
                    "block.plant_pot.needs_soil_first"
                ), true);
                return InteractionResult.FAIL;
            }

            int waterLevel = WateringCanItem.getWaterLevel(handStack);
            if (waterLevel <= 0) {
                player.displayClientMessage(Component.translatable(
                    "block.plant_pot.watering_can_empty"
                ), true);
                return InteractionResult.FAIL;
            }

            int maxWater = potData.getMaxWater();
            int currentWater = potData.getWaterLevel();

            if (currentWater >= maxWater) {
                player.displayClientMessage(Component.translatable(
                    "block.plant_pot.pot_full_water"
                ), true);
                return InteractionResult.FAIL;
            }

            // Gieße
            int toAdd = Math.min(waterLevel, maxWater - currentWater);
            potData.addWater(toAdd);

            // Verbrauche Wasser aus Gießkanne
            WateringCanItem.setWaterLevel(handStack, waterLevel - toAdd);
            potBE.setChanged();
            level.sendBlockUpdated(pos, state, state, 3); // Client-Update!

            player.displayClientMessage(Component.translatable(
                "block.plant_pot.watered"), true);

            player.playSound(net.minecraft.sounds.SoundEvents.BUCKET_EMPTY, 1.0f, 1.0f);
            return InteractionResult.SUCCESS;
        }

        // ═══════════════════════════════════════════════════════════
        // 3. PFLANZEN - TABAK
        // ═══════════════════════════════════════════════════════════
        if (handStack.getItem() instanceof TobaccoSeedItem seedItem) {
            if (!potData.hasSoil()) {
                player.displayClientMessage(Component.translatable(
                    "block.plant_pot.needs_soil_first"
                ), true);
                return InteractionResult.FAIL;
            }

            if (potData.hasPlant()) {
                player.displayClientMessage(Component.translatable(
                    "block.plant_pot.has_plant"
                ), true);
                return InteractionResult.FAIL;
            }

            if (potData.getWaterLevel() < 10) {
                player.displayClientMessage(Component.translatable(
                    "block.plant_pot.too_little_water"
                ), true);
                return InteractionResult.FAIL;
            }

            // Pflanze Samen
            potData.plantSeed(seedItem.getTobaccoType());
            de.rolandsw.schedulemc.achievement.AchievementTracker.trackPlantPlanted(player.getUUID());
            de.rolandsw.schedulemc.managers.TutorialManager.complete(player.getUUID(), de.rolandsw.schedulemc.managers.TutorialManager.TutorialStep.START_PRODUCTION);
            potBE.setChanged();
            level.sendBlockUpdated(pos, state, state, 3); // Client-Update!
            handStack.shrink(1);

            // Platziere Pflanzen-Block oberhalb des Topfes
            TobaccoPlantBlock.growToStage(level, pos, 0, seedItem.getTobaccoType());

            player.displayClientMessage(Component.translatable(
                "block.plant_pot.tobacco_planted",
                seedItem.getTobaccoType().coloredName()
            ), false);

            player.playSound(net.minecraft.sounds.SoundEvents.CROP_PLANTED, 1.0f, 1.0f);
            return InteractionResult.SUCCESS;
        }

        // ═══════════════════════════════════════════════════════════
        // 3b. PFLANZEN - CANNABIS
        // ═══════════════════════════════════════════════════════════
        if (handStack.getItem() instanceof CannabisSeedItem cannabisSeedItem) {
            if (!potData.hasSoil()) {
                player.displayClientMessage(Component.translatable(
                    "block.plant_pot.needs_soil_first"
                ), true);
                return InteractionResult.FAIL;
            }

            if (potData.hasPlant()) {
                player.displayClientMessage(Component.translatable(
                    "block.plant_pot.has_plant"
                ), true);
                return InteractionResult.FAIL;
            }

            if (potData.getWaterLevel() < 10) {
                player.displayClientMessage(Component.translatable(
                    "block.plant_pot.too_little_water"
                ), true);
                return InteractionResult.FAIL;
            }

            // Pflanze Cannabis-Samen
            potData.plantCannabisSeed(CannabisSeedItem.getStrain(handStack));
            de.rolandsw.schedulemc.achievement.AchievementTracker.trackPlantPlanted(player.getUUID());
            de.rolandsw.schedulemc.managers.TutorialManager.complete(player.getUUID(), de.rolandsw.schedulemc.managers.TutorialManager.TutorialStep.START_PRODUCTION);
            de.rolandsw.schedulemc.managers.TutorialManager.complete(player.getUUID(), de.rolandsw.schedulemc.managers.TutorialManager.TutorialStep.START_ILLEGAL_PRODUCTION);
            potBE.setChanged();
            level.sendBlockUpdated(pos, state, state, 3);
            handStack.shrink(1);

            // Platziere Cannabis-Pflanzen-Block oberhalb des Topfes
            CannabisPlantBlock.growToStage(level, pos, 0, CannabisSeedItem.getStrain(handStack));

            player.displayClientMessage(Component.translatable(
                "block.plant_pot.cannabis_planted_strain",
                CannabisSeedItem.getStrain(handStack).coloredName()
            ), false);

            player.playSound(net.minecraft.sounds.SoundEvents.CROP_PLANTED, 1.0f, 1.0f);
            return InteractionResult.SUCCESS;
        }

        // ═══════════════════════════════════════════════════════════
        // 3c. PFLANZEN - KOKA
        // ═══════════════════════════════════════════════════════════
        if (handStack.getItem() instanceof CocaSeedItem cocaSeedItem) {
            if (!potData.hasSoil()) {
                player.displayClientMessage(Component.translatable(
                    "block.plant_pot.needs_soil_first"
                ), true);
                return InteractionResult.FAIL;
            }

            if (potData.hasPlant()) {
                player.displayClientMessage(Component.translatable(
                    "block.plant_pot.has_plant"
                ), true);
                return InteractionResult.FAIL;
            }

            if (potData.getWaterLevel() < 10) {
                player.displayClientMessage(Component.translatable(
                    "block.plant_pot.too_little_water"
                ), true);
                return InteractionResult.FAIL;
            }

            // Pflanze Koka-Samen
            potData.plantCocaSeed(cocaSeedItem.getCocaType());
            de.rolandsw.schedulemc.achievement.AchievementTracker.trackPlantPlanted(player.getUUID());
            de.rolandsw.schedulemc.managers.TutorialManager.complete(player.getUUID(), de.rolandsw.schedulemc.managers.TutorialManager.TutorialStep.START_PRODUCTION);
            de.rolandsw.schedulemc.managers.TutorialManager.complete(player.getUUID(), de.rolandsw.schedulemc.managers.TutorialManager.TutorialStep.START_ILLEGAL_PRODUCTION);
            potBE.setChanged();
            level.sendBlockUpdated(pos, state, state, 3);
            handStack.shrink(1);

            // Platziere Koka-Pflanzen-Block oberhalb des Topfes
            CocaPlantBlock.growToStage(level, pos, 0, cocaSeedItem.getCocaType());

            player.displayClientMessage(Component.translatable(
                "block.plant_pot.coca_planted",
                cocaSeedItem.getCocaType().coloredName()
            ), false);

            player.playSound(net.minecraft.sounds.SoundEvents.CROP_PLANTED, 1.0f, 1.0f);
            return InteractionResult.SUCCESS;
        }

        // ═══════════════════════════════════════════════════════════
        // 3d. PFLANZEN - MOHN
        // ═══════════════════════════════════════════════════════════
        if (handStack.getItem() instanceof PoppySeedItem poppySeedItem) {
            if (!potData.hasSoil()) {
                player.displayClientMessage(Component.translatable(
                    "block.plant_pot.needs_soil_first"
                ), true);
                return InteractionResult.FAIL;
            }

            if (potData.hasPlant()) {
                player.displayClientMessage(Component.translatable(
                    "block.plant_pot.has_plant"
                ), true);
                return InteractionResult.FAIL;
            }

            if (potData.getWaterLevel() < 10) {
                player.displayClientMessage(Component.translatable(
                    "block.plant_pot.too_little_water"
                ), true);
                return InteractionResult.FAIL;
            }

            // Pflanze Mohn-Samen
            potData.plantPoppySeed(poppySeedItem.getPoppyType());
            de.rolandsw.schedulemc.achievement.AchievementTracker.trackPlantPlanted(player.getUUID());
            de.rolandsw.schedulemc.managers.TutorialManager.complete(player.getUUID(), de.rolandsw.schedulemc.managers.TutorialManager.TutorialStep.START_PRODUCTION);
            de.rolandsw.schedulemc.managers.TutorialManager.complete(player.getUUID(), de.rolandsw.schedulemc.managers.TutorialManager.TutorialStep.START_ILLEGAL_PRODUCTION);
            potBE.setChanged();
            level.sendBlockUpdated(pos, state, state, 3);
            handStack.shrink(1);

            // Platziere Mohn-Pflanzen-Block oberhalb des Topfes
            PoppyPlantBlock.growToStage(level, pos, 0, poppySeedItem.getPoppyType());

            player.displayClientMessage(Component.translatable(
                "block.plant_pot.poppy_planted",
                poppySeedItem.getPoppyType().coloredName()
            ), false);

            player.playSound(net.minecraft.sounds.SoundEvents.CROP_PLANTED, 1.0f, 1.0f);
            return InteractionResult.SUCCESS;
        }

        // ═══════════════════════════════════════════════════════════
        // 3e. PFLANZEN - KAFFEE
        // ═══════════════════════════════════════════════════════════
        if (handStack.getItem() instanceof CoffeeSeedlingItem coffeeSeedlingItem) {
            if (!potData.hasSoil()) {
                player.displayClientMessage(Component.translatable("block.plant_pot.needs_soil_first"), true);
                return InteractionResult.FAIL;
            }
            if (potData.hasPlant()) {
                player.displayClientMessage(Component.translatable("block.plant_pot.has_plant"), true);
                return InteractionResult.FAIL;
            }
            if (potData.getWaterLevel() < 10) {
                player.displayClientMessage(Component.translatable("block.plant_pot.too_little_water"), true);
                return InteractionResult.FAIL;
            }
            potData.plantCoffeeSeed(coffeeSeedlingItem.getCoffeeType());
            de.rolandsw.schedulemc.achievement.AchievementTracker.trackPlantPlanted(player.getUUID());
            de.rolandsw.schedulemc.managers.TutorialManager.complete(player.getUUID(), de.rolandsw.schedulemc.managers.TutorialManager.TutorialStep.START_PRODUCTION);
            potBE.setChanged();
            level.sendBlockUpdated(pos, state, state, 3);
            handStack.shrink(1);
            CoffeePlantBlock.growToStage(level, pos, 0, coffeeSeedlingItem.getCoffeeType());
            player.displayClientMessage(Component.translatable("block.plant_pot.coffee_planted",
                coffeeSeedlingItem.getCoffeeType().coloredName()), true);
            player.playSound(net.minecraft.sounds.SoundEvents.CROP_PLANTED, 1.0f, 1.0f);
            return InteractionResult.SUCCESS;
        }

        // ═══════════════════════════════════════════════════════════
        // 3f. PFLANZEN - WEINREBE
        // ═══════════════════════════════════════════════════════════
        if (handStack.getItem() instanceof GrapeSeedlingItem grapeSeedlingItem) {
            if (!potData.hasSoil()) {
                player.displayClientMessage(Component.translatable(
                    "block.plant_pot.needs_soil_first"
                ), true);
                return InteractionResult.FAIL;
            }

            if (potData.hasPlant()) {
                player.displayClientMessage(Component.translatable(
                    "block.plant_pot.has_plant"
                ), true);
                return InteractionResult.FAIL;
            }

            if (potData.getWaterLevel() < 10) {
                player.displayClientMessage(Component.translatable(
                    "block.plant_pot.too_little_water"
                ), true);
                return InteractionResult.FAIL;
            }

            BlockPos plantPos = pos.above();
            BlockState aboveState = level.getBlockState(plantPos);
            if (!aboveState.isAir()) {
                player.displayClientMessage(Component.translatable(
                    "block.plant_pot.space_above_blocked"
                ), true);
                return InteractionResult.FAIL;
            }

            potData.plantGrapeSeed(grapeSeedlingItem.getWineType());

            de.rolandsw.schedulemc.achievement.AchievementTracker.trackPlantPlanted(player.getUUID());

            de.rolandsw.schedulemc.managers.TutorialManager.complete(player.getUUID(), de.rolandsw.schedulemc.managers.TutorialManager.TutorialStep.START_PRODUCTION);
            potBE.setChanged();
            level.sendBlockUpdated(pos, state, state, 3);
            handStack.shrink(1);
            GrapevineBlock.growToStage(level, pos, 0, grapeSeedlingItem.getWineType());

            player.displayClientMessage(Component.translatable(
                "block.plant_pot.grape_planted",
                grapeSeedlingItem.getWineType().getDisplayName()
            ), false);
            player.playSound(net.minecraft.sounds.SoundEvents.CROP_PLANTED, 1.0f, 1.0f);
            return InteractionResult.SUCCESS;
        }

        // ═══════════════════════════════════════════════════════════
        // 3g. IMPFEN - PILZE (Sporen-Spritze)
        // ═══════════════════════════════════════════════════════════
        if (handStack.getItem() instanceof SporeSyringeItem syringeItem) {
            if (!potData.hasMist()) {
                player.displayClientMessage(Component.translatable(
                    "block.plant_pot.mist_not_present"
                ), true);
                return InteractionResult.FAIL;
            }

            if (potData.hasPlant()) {
                player.displayClientMessage(Component.translatable(
                    "block.plant_pot.culture_already_present"
                ), true);
                return InteractionResult.FAIL;
            }

            // Impfe mit Sporen
            potData.plantMushroomSpore(syringeItem.getMushroomType());
            de.rolandsw.schedulemc.achievement.AchievementTracker.trackPlantPlanted(player.getUUID());
            de.rolandsw.schedulemc.managers.TutorialManager.complete(player.getUUID(), de.rolandsw.schedulemc.managers.TutorialManager.TutorialStep.START_PRODUCTION);
            de.rolandsw.schedulemc.managers.TutorialManager.complete(player.getUUID(), de.rolandsw.schedulemc.managers.TutorialManager.TutorialStep.START_ILLEGAL_PRODUCTION);
            potBE.setChanged();
            level.sendBlockUpdated(pos, state, state, 3);
            handStack.shrink(1);

            player.displayClientMessage(Component.translatable(
                "block.plant_pot.mushroom_spores_inoculated",
                syringeItem.getMushroomType().coloredName()
            ), false);

            player.playSound(net.minecraft.sounds.SoundEvents.BREWING_STAND_BREW, 1.0f, 1.5f);
            return InteractionResult.SUCCESS;
        }

        // ═══════════════════════════════════════════════════════════
        // HINWEIS: Ernte erfolgt jetzt durch Rechtsklick auf die Pflanze!
        // Die Ernte-Mechanik wurde in die jeweiligen PlantBlock-Klassen verschoben.
        // NUR PILZE werden noch hier geerntet (Shift+Rechtsklick auf Topf),
        // da Pilze keinen sichtbaren Pflanzen-Block haben.
        // ═══════════════════════════════════════════════════════════

        // ═══════════════════════════════════════════════════════════
        // ERNTEN - PILZE (Shift+Rechtsklick auf Topf)
        // ═══════════════════════════════════════════════════════════
        if (handStack.isEmpty() && player.isShiftKeyDown() && potData.hasMushroomPlant()) {
            var mushroom = potData.getMushroomPlant();

            if (!mushroom.canHarvest()) {
                if (!mushroom.isFullyGrown()) {
                    Component phase = Component.translatable(mushroom.isIncubating()
                        ? "block.plant_pot.phase_incubation" : "block.plant_pot.phase_fruiting");
                    player.displayClientMessage(Component.translatable(
                        "block.plant_pot.mushroom_not_ready",
                        phase,
                        (mushroom.getGrowthStage() * 100 / 7)
                    ), false);
                } else {
                    player.displayClientMessage(Component.translatable(
                        "block.plant_pot.mushroom_substrate_exhausted"
                    ), true);
                }
                return InteractionResult.FAIL;
            }

            // Verifikation und Korrektur der Ressourcen (Pilze nutzen MIST statt Erde!)
            verifyAndCorrectMushroomResources(potData, 100, 33);

            // Ernte Pilze
            int yield = mushroom.getHarvestYield();
            int remainingFlushes = mushroom.getRemainingFlushes() - 1;
            var harvested = potData.harvestMushroom();

            if (harvested != null) {
                // Golden Pot Qualitätsboost
                var quality = harvested.getQuality();
                if (potType.hasQualityBoost()) {
                    quality = quality.upgrade();
                }
                if (de.rolandsw.schedulemc.gang.GangEffects.rollQualityUpgrade(player.getUUID())) {
                    quality = quality.upgrade();
                }
                var lamp = potBE.matchingClimateLamp();
                if (lamp != null && level.random.nextDouble() < lamp.getQualityBonus()) {
                    quality = quality.upgrade();
                }

                ItemStack freshMushrooms = FreshMushroomItem.create(
                    harvested.getType(),
                    quality,
                    yield
                );

                player.getInventory().add(freshMushrooms);
                if (!freshMushrooms.isEmpty()) {
                    popResource(level, pos, freshMushrooms);
                }
                de.rolandsw.schedulemc.achievement.AchievementTracker.trackProduction(player.getUUID(), yield, quality);
                potBE.setChanged();
                level.sendBlockUpdated(pos, state, state, 3);

                Component flushInfo = remainingFlushes > 0 ?
                    Component.translatable("block.plant_pot.mushroom_remaining_flushes", remainingFlushes) :
                    Component.translatable("block.plant_pot.mushroom_last_flush");

                Component qualityBoostMsg = potType.hasQualityBoost()
                    ? Component.translatable("block.plant_pot.quality_boost") : Component.empty();
                player.displayClientMessage(Component.translatable(
                    "block.plant_pot.mushroom_harvested",
                    yield,
                    quality.coloredName(),
                    flushInfo
                ).append(qualityBoostMsg), false);

                player.playSound(net.minecraft.sounds.SoundEvents.FUNGUS_BREAK, 1.0f, 1.0f);
                return InteractionResult.SUCCESS;
            }
        }

        return InteractionResult.PASS;
    }

    /**
     * Verifiziert und korrigiert die Ressourcen nach der Pilz-Ernte
     * Pilze verwenden MIST statt Erde!
     */
    private void verifyAndCorrectMushroomResources(de.rolandsw.schedulemc.production.data.PlantPotData potData,
                                                    int targetWater, int targetMist) {
        double remainingWater = potData.getWaterLevelExact();
        double remainingMist = potData.getSoilLevelExact(); // Mist wird in soilLevel gespeichert
        int maxWater = potData.getMaxWater();
        double consumedWater = maxWater - remainingWater;
        double consumedMist = targetMist - remainingMist;
        double waterDiff = targetWater - consumedWater;
        double mistDiff = targetMist - consumedMist;

        if (Math.abs(waterDiff) > 0.01) {
            potData.setWaterLevel(Math.max(0, remainingWater - waterDiff));
        }
        if (Math.abs(mistDiff) > 0.01) {
            potData.setSoilLevel(Math.max(0, remainingMist - mistDiff));
        }
    }
}
