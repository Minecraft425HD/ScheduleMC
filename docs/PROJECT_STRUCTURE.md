# ScheduleMC - Vollstaendige Projektstruktur

> Aktualisiert am 2026-12-04 | Version 3.9.0-beta | automatisch erzeugt mit `python3 scripts/generate_project_tree.py full`
>
> **Gesamtstatistik (Stand Quellcode):**
> - Java-Quelldateien (main): 1.569
> - Java-Testdateien: 41
> - Ressourcen-Dateien (`src/main/resources`): 1.860
> - Verzeichnisse unter `assets/` und `data/` sind zu Dateizahlen zusammengefasst.

---

## Verzeichnisbaum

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
│   │   │   ├── achievement/
│   │   │   │   ├── client/
│   │   │   │   │   └── ClientAchievementCache.java
│   │   │   │   ├── network/
│   │   │   │   │   ├── AchievementData.java
│   │   │   │   │   ├── AchievementNetworkHandler.java
│   │   │   │   │   ├── RequestAchievementDataPacket.java
│   │   │   │   │   └── SyncAchievementDataPacket.java
│   │   │   │   ├── Achievement.java
│   │   │   │   ├── AchievementCategory.java
│   │   │   │   ├── AchievementManager.java
│   │   │   │   ├── AchievementTier.java
│   │   │   │   ├── AchievementTracker.java
│   │   │   │   └── PlayerAchievements.java
│   │   │   ├── api/
│   │   │   │   ├── achievement/
│   │   │   │   │   └── IAchievementAPI.java
│   │   │   │   ├── economy/
│   │   │   │   │   └── IEconomyAPI.java
│   │   │   │   ├── impl/
│   │   │   │   │   ├── AchievementAPIImpl.java
│   │   │   │   │   ├── EconomyAPIImpl.java
│   │   │   │   │   ├── MarketAPIImpl.java
│   │   │   │   │   ├── MessagingAPIImpl.java
│   │   │   │   │   ├── NPCAPIImpl.java
│   │   │   │   │   ├── PlotAPIImpl.java
│   │   │   │   │   ├── PoliceAPIImpl.java
│   │   │   │   │   ├── ProductionAPIImpl.java
│   │   │   │   │   ├── SmartphoneAPIImpl.java
│   │   │   │   │   ├── VehicleAPIImpl.java
│   │   │   │   │   └── WarehouseAPIImpl.java
│   │   │   │   ├── market/
│   │   │   │   │   └── IMarketAPI.java
│   │   │   │   ├── messaging/
│   │   │   │   │   └── IMessagingAPI.java
│   │   │   │   ├── npc/
│   │   │   │   │   └── INPCAPI.java
│   │   │   │   ├── plot/
│   │   │   │   │   └── IPlotAPI.java
│   │   │   │   ├── police/
│   │   │   │   │   └── IPoliceAPI.java
│   │   │   │   ├── production/
│   │   │   │   │   └── IProductionAPI.java
│   │   │   │   ├── smartphone/
│   │   │   │   │   └── ISmartphoneAPI.java
│   │   │   │   ├── vehicle/
│   │   │   │   │   └── IVehicleAPI.java
│   │   │   │   ├── warehouse/
│   │   │   │   │   └── IWarehouseAPI.java
│   │   │   │   ├── PlotModAPI.java
│   │   │   │   └── ScheduleMCAPI.java
│   │   │   ├── beer/
│   │   │   │   ├── blockentity/
│   │   │   │   │   ├── AbstractBeerFermentationTankBlockEntity.java
│   │   │   │   │   ├── AbstractBrewKettleBlockEntity.java
│   │   │   │   │   ├── AbstractConditioningTankBlockEntity.java
│   │   │   │   │   ├── BeerBlockEntities.java
│   │   │   │   │   ├── BottlingStationBlockEntity.java
│   │   │   │   │   ├── LargeBeerFermentationTankBlockEntity.java
│   │   │   │   │   ├── LargeBrewKettleBlockEntity.java
│   │   │   │   │   ├── LargeConditioningTankBlockEntity.java
│   │   │   │   │   ├── MaltingStationBlockEntity.java
│   │   │   │   │   ├── MashTunBlockEntity.java
│   │   │   │   │   ├── MediumBeerFermentationTankBlockEntity.java
│   │   │   │   │   ├── MediumBrewKettleBlockEntity.java
│   │   │   │   │   ├── MediumConditioningTankBlockEntity.java
│   │   │   │   │   ├── SmallBeerFermentationTankBlockEntity.java
│   │   │   │   │   ├── SmallBrewKettleBlockEntity.java
│   │   │   │   │   └── SmallConditioningTankBlockEntity.java
│   │   │   │   ├── blocks/
│   │   │   │   │   ├── BeerBlocks.java
│   │   │   │   │   ├── BottlingStationBlock.java
│   │   │   │   │   ├── LargeBeerFermentationTankBlock.java
│   │   │   │   │   ├── LargeBrewKettleBlock.java
│   │   │   │   │   ├── LargeConditioningTankBlock.java
│   │   │   │   │   ├── MaltingStationBlock.java
│   │   │   │   │   ├── MashTunBlock.java
│   │   │   │   │   ├── MediumBeerFermentationTankBlock.java
│   │   │   │   │   ├── MediumBrewKettleBlock.java
│   │   │   │   │   ├── MediumConditioningTankBlock.java
│   │   │   │   │   ├── SmallBeerFermentationTankBlock.java
│   │   │   │   │   ├── SmallBrewKettleBlock.java
│   │   │   │   │   └── SmallConditioningTankBlock.java
│   │   │   │   ├── items/
│   │   │   │   │   ├── BeerBottleItem.java
│   │   │   │   │   └── BeerItems.java
│   │   │   │   ├── menu/
│   │   │   │   │   ├── BeerMenuTypes.java
│   │   │   │   │   ├── BottlingStationMenu.java
│   │   │   │   │   ├── LargeBeerFermentationTankMenu.java
│   │   │   │   │   ├── LargeBrewKettleMenu.java
│   │   │   │   │   ├── LargeConditioningTankMenu.java
│   │   │   │   │   ├── MaltingStationMenu.java
│   │   │   │   │   ├── MashTunMenu.java
│   │   │   │   │   ├── MediumBeerFermentationTankMenu.java
│   │   │   │   │   ├── MediumBrewKettleMenu.java
│   │   │   │   │   ├── MediumConditioningTankMenu.java
│   │   │   │   │   ├── SmallBeerFermentationTankMenu.java
│   │   │   │   │   ├── SmallBrewKettleMenu.java
│   │   │   │   │   └── SmallConditioningTankMenu.java
│   │   │   │   ├── network/
│   │   │   │   │   ├── BeerNetworking.java
│   │   │   │   │   └── ProcessingMethodPacket.java
│   │   │   │   ├── screen/
│   │   │   │   │   ├── BottlingStationScreen.java
│   │   │   │   │   ├── LargeBeerFermentationTankScreen.java
│   │   │   │   │   ├── LargeBrewKettleScreen.java
│   │   │   │   │   ├── LargeConditioningTankScreen.java
│   │   │   │   │   ├── MaltingStationScreen.java
│   │   │   │   │   ├── MashTunScreen.java
│   │   │   │   │   ├── MediumBeerFermentationTankScreen.java
│   │   │   │   │   ├── MediumBrewKettleScreen.java
│   │   │   │   │   ├── MediumConditioningTankScreen.java
│   │   │   │   │   ├── SmallBeerFermentationTankScreen.java
│   │   │   │   │   ├── SmallBrewKettleScreen.java
│   │   │   │   │   └── SmallConditioningTankScreen.java
│   │   │   │   ├── BeerAgeLevel.java
│   │   │   │   ├── BeerProcessingMethod.java
│   │   │   │   ├── BeerQuality.java
│   │   │   │   └── BeerType.java
│   │   │   ├── cannabis/
│   │   │   │   ├── blockentity/
│   │   │   │   │   ├── CannabisBlockEntities.java
│   │   │   │   │   ├── CuringJarBlockEntity.java
│   │   │   │   │   ├── HashPressBlockEntity.java
│   │   │   │   │   ├── OilExtractorBlockEntity.java
│   │   │   │   │   └── TrimStationBlockEntity.java
│   │   │   │   ├── blocks/
│   │   │   │   │   ├── CannabisBlocks.java
│   │   │   │   │   ├── CannabisPlantBlock.java
│   │   │   │   │   ├── CuringJarBlock.java
│   │   │   │   │   ├── HashPressBlock.java
│   │   │   │   │   ├── OilExtractorBlock.java
│   │   │   │   │   └── TrimStationBlock.java
│   │   │   │   ├── data/
│   │   │   │   │   └── CannabisPlantData.java
│   │   │   │   ├── items/
│   │   │   │   │   ├── CannabisItems.java
│   │   │   │   │   ├── CannabisOilItem.java
│   │   │   │   │   ├── CannabisSeedItem.java
│   │   │   │   │   ├── CuredBudItem.java
│   │   │   │   │   ├── DriedBudItem.java
│   │   │   │   │   ├── FreshBudItem.java
│   │   │   │   │   ├── HashItem.java
│   │   │   │   │   ├── TrimItem.java
│   │   │   │   │   └── TrimmedBudItem.java
│   │   │   │   ├── menu/
│   │   │   │   │   ├── CannabisMenuTypes.java
│   │   │   │   │   ├── CuringJarMenu.java
│   │   │   │   │   ├── HashPressMenu.java
│   │   │   │   │   ├── OilExtractorMenu.java
│   │   │   │   │   └── TrimStationMenu.java
│   │   │   │   ├── screen/
│   │   │   │   │   ├── CuringJarScreen.java
│   │   │   │   │   ├── HashPressScreen.java
│   │   │   │   │   ├── OilExtractorScreen.java
│   │   │   │   │   └── TrimStationScreen.java
│   │   │   │   ├── CannabisQuality.java
│   │   │   │   └── CannabisStrain.java
│   │   │   ├── cheese/
│   │   │   │   ├── blockentity/
│   │   │   │   │   ├── AbstractAgingCaveBlockEntity.java
│   │   │   │   │   ├── AbstractCheesePressBlockEntity.java
│   │   │   │   │   ├── CheeseBlockEntities.java
│   │   │   │   │   ├── CurdlingVatBlockEntity.java
│   │   │   │   │   ├── LargeAgingCaveBlockEntity.java
│   │   │   │   │   ├── LargeCheesePressBlockEntity.java
│   │   │   │   │   ├── MediumAgingCaveBlockEntity.java
│   │   │   │   │   ├── MediumCheesePressBlockEntity.java
│   │   │   │   │   ├── PackagingStationBlockEntity.java
│   │   │   │   │   ├── PasteurizationStationBlockEntity.java
│   │   │   │   │   ├── SmallAgingCaveBlockEntity.java
│   │   │   │   │   └── SmallCheesePressBlockEntity.java
│   │   │   │   ├── blocks/
│   │   │   │   │   ├── CheeseBlocks.java
│   │   │   │   │   ├── CurdlingVatBlock.java
│   │   │   │   │   ├── LargeAgingCaveBlock.java
│   │   │   │   │   ├── LargeCheesePressBlock.java
│   │   │   │   │   ├── MediumAgingCaveBlock.java
│   │   │   │   │   ├── MediumCheesePressBlock.java
│   │   │   │   │   ├── PackagingStationBlock.java
│   │   │   │   │   ├── PasteurizationStationBlock.java
│   │   │   │   │   ├── SmallAgingCaveBlock.java
│   │   │   │   │   └── SmallCheesePressBlock.java
│   │   │   │   ├── items/
│   │   │   │   │   ├── CheeseCurdItem.java
│   │   │   │   │   ├── CheeseItems.java
│   │   │   │   │   ├── CheeseWheelItem.java
│   │   │   │   │   ├── MilkBucketItem.java
│   │   │   │   │   └── RennetItem.java
│   │   │   │   ├── menu/
│   │   │   │   │   ├── CheeseMenuTypes.java
│   │   │   │   │   ├── CurdlingVatMenu.java
│   │   │   │   │   ├── LargeAgingCaveMenu.java
│   │   │   │   │   ├── LargeCheesePressMenu.java
│   │   │   │   │   ├── MediumAgingCaveMenu.java
│   │   │   │   │   ├── MediumCheesePressMenu.java
│   │   │   │   │   ├── PackagingStationMenu.java
│   │   │   │   │   ├── PasteurizationStationMenu.java
│   │   │   │   │   ├── SmallAgingCaveMenu.java
│   │   │   │   │   └── SmallCheesePressMenu.java
│   │   │   │   ├── network/
│   │   │   │   │   ├── CheeseNetworking.java
│   │   │   │   │   └── ProcessingMethodPacket.java
│   │   │   │   ├── screen/
│   │   │   │   │   ├── CurdlingVatScreen.java
│   │   │   │   │   ├── LargeAgingCaveScreen.java
│   │   │   │   │   ├── LargeCheesePressScreen.java
│   │   │   │   │   ├── MediumAgingCaveScreen.java
│   │   │   │   │   ├── MediumCheesePressScreen.java
│   │   │   │   │   ├── PackagingStationScreen.java
│   │   │   │   │   ├── PasteurizationStationScreen.java
│   │   │   │   │   ├── SmallAgingCaveScreen.java
│   │   │   │   │   └── SmallCheesePressScreen.java
│   │   │   │   ├── CheeseAgeLevel.java
│   │   │   │   ├── CheeseProcessingMethod.java
│   │   │   │   ├── CheeseQuality.java
│   │   │   │   └── CheeseType.java
│   │   │   ├── chocolate/
│   │   │   │   ├── blockentity/
│   │   │   │   │   ├── AbstractConchingMachineBlockEntity.java
│   │   │   │   │   ├── AbstractMoldingStationBlockEntity.java
│   │   │   │   │   ├── ChocolateBlockEntities.java
│   │   │   │   │   ├── CoolingTunnelBlockEntity.java
│   │   │   │   │   ├── EnrobingMachineBlockEntity.java
│   │   │   │   │   ├── GrindingMillBlockEntity.java
│   │   │   │   │   ├── LargeConchingMachineBlockEntity.java
│   │   │   │   │   ├── LargeMoldingStationBlockEntity.java
│   │   │   │   │   ├── MediumConchingMachineBlockEntity.java
│   │   │   │   │   ├── MediumMoldingStationBlockEntity.java
│   │   │   │   │   ├── PressingStationBlockEntity.java
│   │   │   │   │   ├── RoastingStationBlockEntity.java
│   │   │   │   │   ├── SmallConchingMachineBlockEntity.java
│   │   │   │   │   ├── SmallMoldingStationBlockEntity.java
│   │   │   │   │   ├── TemperingStationBlockEntity.java
│   │   │   │   │   ├── WinnowingMachineBlockEntity.java
│   │   │   │   │   └── WrappingStationBlockEntity.java
│   │   │   │   ├── blocks/
│   │   │   │   │   ├── ChocolateBlocks.java
│   │   │   │   │   ├── CoolingTunnelBlock.java
│   │   │   │   │   ├── EnrobingMachineBlock.java
│   │   │   │   │   ├── GrindingMillBlock.java
│   │   │   │   │   ├── LargeConchingMachineBlock.java
│   │   │   │   │   ├── LargeMoldingStationBlock.java
│   │   │   │   │   ├── MediumConchingMachineBlock.java
│   │   │   │   │   ├── MediumMoldingStationBlock.java
│   │   │   │   │   ├── PressingStationBlock.java
│   │   │   │   │   ├── RoastingStationBlock.java
│   │   │   │   │   ├── SmallConchingMachineBlock.java
│   │   │   │   │   ├── SmallMoldingStationBlock.java
│   │   │   │   │   ├── TemperingStationBlock.java
│   │   │   │   │   ├── WinnowingMachineBlock.java
│   │   │   │   │   └── WrappingStationBlock.java
│   │   │   │   ├── items/
│   │   │   │   │   ├── ChocolateBarItem.java
│   │   │   │   │   └── ChocolateItems.java
│   │   │   │   ├── menu/
│   │   │   │   │   ├── ChocolateMenuTypes.java
│   │   │   │   │   ├── CoolingTunnelMenu.java
│   │   │   │   │   ├── EnrobingMachineMenu.java
│   │   │   │   │   ├── GrindingMillMenu.java
│   │   │   │   │   ├── LargeConchingMachineMenu.java
│   │   │   │   │   ├── LargeMoldingStationMenu.java
│   │   │   │   │   ├── MediumConchingMachineMenu.java
│   │   │   │   │   ├── MediumMoldingStationMenu.java
│   │   │   │   │   ├── PressingStationMenu.java
│   │   │   │   │   ├── RoastingStationMenu.java
│   │   │   │   │   ├── SmallConchingMachineMenu.java
│   │   │   │   │   ├── SmallMoldingStationMenu.java
│   │   │   │   │   ├── TemperingStationMenu.java
│   │   │   │   │   ├── WinnowingMachineMenu.java
│   │   │   │   │   └── WrappingStationMenu.java
│   │   │   │   ├── network/
│   │   │   │   │   ├── ChocolateNetworking.java
│   │   │   │   │   └── ProcessingMethodPacket.java
│   │   │   │   ├── screen/
│   │   │   │   │   ├── CoolingTunnelScreen.java
│   │   │   │   │   ├── EnrobingMachineScreen.java
│   │   │   │   │   ├── GrindingMillScreen.java
│   │   │   │   │   ├── LargeConchingMachineScreen.java
│   │   │   │   │   ├── LargeMoldingStationScreen.java
│   │   │   │   │   ├── MediumConchingMachineScreen.java
│   │   │   │   │   ├── MediumMoldingStationScreen.java
│   │   │   │   │   ├── PressingStationScreen.java
│   │   │   │   │   ├── RoastingStationScreen.java
│   │   │   │   │   ├── SmallConchingMachineScreen.java
│   │   │   │   │   ├── SmallMoldingStationScreen.java
│   │   │   │   │   ├── TemperingStationScreen.java
│   │   │   │   │   ├── WinnowingMachineScreen.java
│   │   │   │   │   └── WrappingStationScreen.java
│   │   │   │   ├── ChocolateAgeLevel.java
│   │   │   │   ├── ChocolateProcessingMethod.java
│   │   │   │   ├── ChocolateQuality.java
│   │   │   │   └── ChocolateType.java
│   │   │   ├── client/
│   │   │   │   ├── gui/
│   │   │   │   │   ├── config/
│   │   │   │   │   │   ├── AdvancedEconomyConfigScreen.java
│   │   │   │   │   │   ├── ClientConfigScreen.java
│   │   │   │   │   │   ├── ConfigCategoryScreen.java
│   │   │   │   │   │   ├── DynamicPricingConfigScreen.java
│   │   │   │   │   │   ├── EconomyConfigScreen.java
│   │   │   │   │   │   ├── EconomyPricesConfigScreen.java
│   │   │   │   │   │   ├── NPCBlockListConfigScreen.java
│   │   │   │   │   │   ├── NPCConfigScreen.java
│   │   │   │   │   │   ├── PlotBlockRestrictionConfigScreen.java
│   │   │   │   │   │   ├── PlotConfigScreen.java
│   │   │   │   │   │   ├── PoliceConfigScreen.java
│   │   │   │   │   │   ├── ProductionBlockCatalogScreen.java
│   │   │   │   │   │   ├── StealingConfigScreen.java
│   │   │   │   │   │   ├── TobaccoConfigScreen.java
│   │   │   │   │   │   ├── UtilityBlockListConfigScreen.java
│   │   │   │   │   │   ├── WarehouseConfigScreen.java
│   │   │   │   │   │   └── WorkshopConfigScreen.java
│   │   │   │   │   └── ConfigScreen.java
│   │   │   │   ├── network/
│   │   │   │   │   ├── SmartphoneNetworkHandler.java
│   │   │   │   │   └── SmartphoneStatePacket.java
│   │   │   │   ├── screen/
│   │   │   │   │   ├── apps/
│   │   │   │   │   │   ├── AchievementAppScreen.java
│   │   │   │   │   │   ├── BankAppScreen.java
│   │   │   │   │   │   ├── ChatScreen.java
│   │   │   │   │   │   ├── ContactDetailScreen.java
│   │   │   │   │   │   ├── ContactsAppScreen.java
│   │   │   │   │   │   ├── CrimeStatsAppScreen.java
│   │   │   │   │   │   ├── DealerAppScreen.java
│   │   │   │   │   │   ├── GangAppScreen.java
│   │   │   │   │   │   ├── MembershipSelectionScreen.java
│   │   │   │   │   │   ├── MessagesAppScreen.java
│   │   │   │   │   │   ├── MissionsAppScreen.java
│   │   │   │   │   │   ├── OrderAppScreen.java
│   │   │   │   │   │   ├── PlotAppScreen.java
│   │   │   │   │   │   ├── ProducerLevelAppScreen.java
│   │   │   │   │   │   ├── ProductsAppScreen.java
│   │   │   │   │   │   ├── ScenarioEditorScreen.java
│   │   │   │   │   │   ├── SettingsAppScreen.java
│   │   │   │   │   │   ├── TowingServiceAppScreen.java
│   │   │   │   │   │   └── TowingYardSelectionScreen.java
│   │   │   │   │   ├── CombinationLockScreen.java
│   │   │   │   │   ├── ConfirmDialogScreen.java
│   │   │   │   │   ├── InputDialogScreen.java
│   │   │   │   │   └── SmartphoneScreen.java
│   │   │   │   ├── ClientModEvents.java
│   │   │   │   ├── HotbarTooltipOverlay.java
│   │   │   │   ├── InventoryBlockHandler.java
│   │   │   │   ├── KeyBindings.java
│   │   │   │   ├── PlotInfoClientHandler.java
│   │   │   │   ├── PlotInfoHudOverlay.java
│   │   │   │   ├── PlotInfoScreen.java
│   │   │   │   ├── QualityFrameHidingModel.java
│   │   │   │   ├── QualityHandRenderHandler.java
│   │   │   │   ├── QualityItemColors.java
│   │   │   │   ├── SmartphoneKeyHandler.java
│   │   │   │   ├── SmartphonePlayerHandler.java
│   │   │   │   ├── SmartphoneProtectionHandler.java
│   │   │   │   ├── SmartphoneTracker.java
│   │   │   │   ├── TobaccoPotHudOverlay.java
│   │   │   │   ├── UpdateNotificationHandler.java
│   │   │   │   └── WantedLevelOverlay.java
│   │   │   ├── coca/
│   │   │   │   ├── blockentity/
│   │   │   │   │   ├── AbstractExtractionVatBlockEntity.java
│   │   │   │   │   ├── AbstractRefineryBlockEntity.java
│   │   │   │   │   ├── BigExtractionVatBlockEntity.java
│   │   │   │   │   ├── BigRefineryBlockEntity.java
│   │   │   │   │   ├── CocaBlockEntities.java
│   │   │   │   │   ├── CrackCookerBlockEntity.java
│   │   │   │   │   ├── MediumExtractionVatBlockEntity.java
│   │   │   │   │   ├── MediumRefineryBlockEntity.java
│   │   │   │   │   ├── SmallExtractionVatBlockEntity.java
│   │   │   │   │   └── SmallRefineryBlockEntity.java
│   │   │   │   ├── blocks/
│   │   │   │   │   ├── BigExtractionVatBlock.java
│   │   │   │   │   ├── BigRefineryBlock.java
│   │   │   │   │   ├── CocaBlocks.java
│   │   │   │   │   ├── CocaPlantBlock.java
│   │   │   │   │   ├── CrackCookerBlock.java
│   │   │   │   │   ├── MediumExtractionVatBlock.java
│   │   │   │   │   ├── MediumRefineryBlock.java
│   │   │   │   │   ├── SmallExtractionVatBlock.java
│   │   │   │   │   └── SmallRefineryBlock.java
│   │   │   │   ├── data/
│   │   │   │   │   └── CocaPlantData.java
│   │   │   │   ├── items/
│   │   │   │   │   ├── BakingPowderItem.java
│   │   │   │   │   ├── CocaineItem.java
│   │   │   │   │   ├── CocaItems.java
│   │   │   │   │   ├── CocaPasteItem.java
│   │   │   │   │   ├── CocaSeedItem.java
│   │   │   │   │   ├── CrackRockItem.java
│   │   │   │   │   └── FreshCocaLeafItem.java
│   │   │   │   ├── menu/
│   │   │   │   │   ├── CocaMenuTypes.java
│   │   │   │   │   ├── CrackCookerMenu.java
│   │   │   │   │   ├── ExtractionVatMenu.java
│   │   │   │   │   └── RefineryMenu.java
│   │   │   │   ├── screen/
│   │   │   │   │   ├── CrackCookerScreen.java
│   │   │   │   │   ├── ExtractionVatScreen.java
│   │   │   │   │   └── RefineryScreen.java
│   │   │   │   ├── CocaType.java
│   │   │   │   └── CrackQuality.java
│   │   │   ├── coffee/
│   │   │   │   ├── blockentity/
│   │   │   │   │   ├── AbstractCoffeeDryingTrayBlockEntity.java
│   │   │   │   │   ├── AbstractCoffeeRoasterBlockEntity.java
│   │   │   │   │   ├── CoffeeBlockEntities.java
│   │   │   │   │   ├── CoffeeGrinderBlockEntity.java
│   │   │   │   │   ├── CoffeePackagingTableBlockEntity.java
│   │   │   │   │   ├── LargeCoffeeRoasterBlockEntity.java
│   │   │   │   │   ├── MediumCoffeeRoasterBlockEntity.java
│   │   │   │   │   ├── SmallCoffeeRoasterBlockEntity.java
│   │   │   │   │   └── WetProcessingStationBlockEntity.java
│   │   │   │   ├── blocks/
│   │   │   │   │   ├── CoffeeBlocks.java
│   │   │   │   │   ├── CoffeeGrinderBlock.java
│   │   │   │   │   ├── CoffeePackagingTableBlock.java
│   │   │   │   │   ├── CoffeePlantBlock.java
│   │   │   │   │   ├── LargeCoffeeRoasterBlock.java
│   │   │   │   │   ├── MediumCoffeeRoasterBlock.java
│   │   │   │   │   ├── SmallCoffeeRoasterBlock.java
│   │   │   │   │   └── WetProcessingStationBlock.java
│   │   │   │   ├── data/
│   │   │   │   │   └── CoffeePlantData.java
│   │   │   │   ├── items/
│   │   │   │   │   ├── BrewedCoffeeItem.java
│   │   │   │   │   ├── CoffeeCherryItem.java
│   │   │   │   │   ├── CoffeeItems.java
│   │   │   │   │   ├── CoffeeSeedlingItem.java
│   │   │   │   │   ├── EspressoItem.java
│   │   │   │   │   ├── GreenCoffeeBeanItem.java
│   │   │   │   │   ├── GroundCoffeeItem.java
│   │   │   │   │   ├── PackagedCoffeeItem.java
│   │   │   │   │   └── RoastedCoffeeBeanItem.java
│   │   │   │   ├── menu/
│   │   │   │   │   ├── CoffeeGrinderMenu.java
│   │   │   │   │   ├── CoffeeMenuTypes.java
│   │   │   │   │   ├── CoffeePackagingTableMenu.java
│   │   │   │   │   ├── LargeCoffeeRoasterMenu.java
│   │   │   │   │   ├── MediumCoffeeRoasterMenu.java
│   │   │   │   │   ├── SmallCoffeeRoasterMenu.java
│   │   │   │   │   └── WetProcessingStationMenu.java
│   │   │   │   ├── network/
│   │   │   │   │   ├── CoffeeNetworking.java
│   │   │   │   │   ├── CoffeePackageRequestPacket.java
│   │   │   │   │   ├── GrindSizePacket.java
│   │   │   │   │   └── RoasterLevelPacket.java
│   │   │   │   ├── screen/
│   │   │   │   │   ├── CoffeeGrinderScreen.java
│   │   │   │   │   ├── CoffeePackagingTableScreen.java
│   │   │   │   │   ├── LargeCoffeeRoasterScreen.java
│   │   │   │   │   ├── MediumCoffeeRoasterScreen.java
│   │   │   │   │   ├── SmallCoffeeRoasterScreen.java
│   │   │   │   │   └── WetProcessingStationScreen.java
│   │   │   │   ├── CoffeeGrindSize.java
│   │   │   │   ├── CoffeeProcessingMethod.java
│   │   │   │   ├── CoffeeQuality.java
│   │   │   │   ├── CoffeeRoastLevel.java
│   │   │   │   └── CoffeeType.java
│   │   │   ├── commands/
│   │   │   │   ├── AdminCommand.java
│   │   │   │   ├── CommandExecutor.java
│   │   │   │   ├── HealthCommand.java
│   │   │   │   ├── MoneyCommand.java
│   │   │   │   └── PlotCommand.java
│   │   │   ├── config/
│   │   │   │   ├── ClientConfig.java
│   │   │   │   ├── DeliveryPriceConfig.java
│   │   │   │   ├── Fuel.java
│   │   │   │   ├── FuelConfig.java
│   │   │   │   ├── ModConfigHandler.java
│   │   │   │   ├── ServerConfig.java
│   │   │   │   └── TobaccoConfig.java
│   │   │   ├── data/
│   │   │   │   └── DailyReward.java
│   │   │   ├── economy/
│   │   │   │   ├── blockentity/
│   │   │   │   │   ├── ATMBlockEntity.java
│   │   │   │   │   └── CashBlockEntity.java
│   │   │   │   ├── blocks/
│   │   │   │   │   ├── ATMBlock.java
│   │   │   │   │   ├── CashBlock.java
│   │   │   │   │   └── EconomyBlocks.java
│   │   │   │   ├── commands/
│   │   │   │   │   ├── HospitalCommand.java
│   │   │   │   │   └── StateCommand.java
│   │   │   │   ├── events/
│   │   │   │   │   ├── CashSlotRestrictionHandler.java
│   │   │   │   │   ├── CreditScoreEventHandler.java
│   │   │   │   │   └── RespawnHandler.java
│   │   │   │   ├── items/
│   │   │   │   │   └── CashItem.java
│   │   │   │   ├── menu/
│   │   │   │   │   ├── ATMMenu.java
│   │   │   │   │   └── EconomyMenuTypes.java
│   │   │   │   ├── network/
│   │   │   │   │   ├── ATMTransactionPacket.java
│   │   │   │   │   ├── ClientBankDataCache.java
│   │   │   │   │   ├── EconomyNetworkHandler.java
│   │   │   │   │   ├── RequestATMDataPacket.java
│   │   │   │   │   ├── RequestBankDataPacket.java
│   │   │   │   │   ├── SyncATMDataPacket.java
│   │   │   │   │   ├── SyncBankDataPacket.java
│   │   │   │   │   └── SyncFullBankDataPacket.java
│   │   │   │   ├── screen/
│   │   │   │   │   └── ATMScreen.java
│   │   │   │   ├── AntiExploitManager.java
│   │   │   │   ├── BatchTransactionManager.java
│   │   │   │   ├── BlockShopCatalog.java
│   │   │   │   ├── CreditLoan.java
│   │   │   │   ├── CreditLoanManager.java
│   │   │   │   ├── CreditScore.java
│   │   │   │   ├── CreditScoreManager.java
│   │   │   │   ├── DailyRevenueRecord.java
│   │   │   │   ├── EconomicEvent.java
│   │   │   │   ├── EconomyController.java
│   │   │   │   ├── EconomyCycle.java
│   │   │   │   ├── EconomyCyclePhase.java
│   │   │   │   ├── EconomyManager.java
│   │   │   │   ├── FeeManager.java
│   │   │   │   ├── GlobalEconomyTracker.java
│   │   │   │   ├── InterestManager.java
│   │   │   │   ├── ItemCategory.java
│   │   │   │   ├── Loan.java
│   │   │   │   ├── LoanManager.java
│   │   │   │   ├── MemoryCleanupManager.java
│   │   │   │   ├── OverdraftManager.java
│   │   │   │   ├── package-info.java
│   │   │   │   ├── PlayerJoinHandler.java
│   │   │   │   ├── PlotTaxService.java
│   │   │   │   ├── PriceBounds.java
│   │   │   │   ├── PriceManager.java
│   │   │   │   ├── RateLimiter.java
│   │   │   │   ├── RecurringPayment.java
│   │   │   │   ├── RecurringPaymentEventHandler.java
│   │   │   │   ├── RecurringPaymentInterval.java
│   │   │   │   ├── RecurringPaymentManager.java
│   │   │   │   ├── RiskPremium.java
│   │   │   │   ├── SavingsAccount.java
│   │   │   │   ├── SavingsAccountManager.java
│   │   │   │   ├── ShopAccount.java
│   │   │   │   ├── ShopAccountManager.java
│   │   │   │   ├── StateAccount.java
│   │   │   │   ├── TaxManager.java
│   │   │   │   ├── Transaction.java
│   │   │   │   ├── TransactionHistory.java
│   │   │   │   ├── TransactionType.java
│   │   │   │   ├── UnifiedPriceCalculator.java
│   │   │   │   ├── WalletManager.java
│   │   │   │   ├── WarehouseMarketBridge.java
│   │   │   │   └── WarehouseStockLevel.java
│   │   │   ├── events/
│   │   │   │   ├── BlockProtectionHandler.java
│   │   │   │   ├── InventoryRestrictionHandler.java
│   │   │   │   ├── ModEvents.java
│   │   │   │   └── PlayerDisconnectHandler.java
│   │   │   ├── fan/
│   │   │   │   ├── blocks/
│   │   │   │   │   ├── FanBlock.java
│   │   │   │   │   ├── FanBlocks.java
│   │   │   │   │   └── TallFanBlock.java
│   │   │   │   └── FanTier.java
│   │   │   ├── gang/
│   │   │   │   ├── client/
│   │   │   │   │   ├── ClientGangCache.java
│   │   │   │   │   ├── GangNametagRenderer.java
│   │   │   │   │   └── GangTabListHandler.java
│   │   │   │   ├── mission/
│   │   │   │   │   ├── GangMission.java
│   │   │   │   │   ├── GangMissionManager.java
│   │   │   │   │   ├── MissionTemplate.java
│   │   │   │   │   └── MissionType.java
│   │   │   │   ├── network/
│   │   │   │   │   ├── GangActionPacket.java
│   │   │   │   │   ├── GangNetworkHandler.java
│   │   │   │   │   ├── GangSyncHelper.java
│   │   │   │   │   ├── OpenScenarioEditorPacket.java
│   │   │   │   │   ├── PlayerGangInfo.java
│   │   │   │   │   ├── RequestGangDataPacket.java
│   │   │   │   │   ├── RequestGangListPacket.java
│   │   │   │   │   ├── SaveScenarioPacket.java
│   │   │   │   │   ├── SyncAllPlayerGangInfoPacket.java
│   │   │   │   │   ├── SyncGangDataPacket.java
│   │   │   │   │   └── SyncGangListPacket.java
│   │   │   │   ├── scenario/
│   │   │   │   │   ├── MissionScenario.java
│   │   │   │   │   ├── ObjectiveType.java
│   │   │   │   │   ├── ScenarioManager.java
│   │   │   │   │   ├── ScenarioObjective.java
│   │   │   │   │   └── ScenarioTemplates.java
│   │   │   │   ├── Gang.java
│   │   │   │   ├── GangCommand.java
│   │   │   │   ├── GangLevelRequirements.java
│   │   │   │   ├── GangManager.java
│   │   │   │   ├── GangMemberData.java
│   │   │   │   ├── GangPerk.java
│   │   │   │   ├── GangRank.java
│   │   │   │   ├── GangReputation.java
│   │   │   │   └── GangXPSource.java
│   │   │   ├── gui/
│   │   │   │   └── PlotMenuGUI.java
│   │   │   ├── honey/
│   │   │   │   ├── blockentity/
│   │   │   │   │   ├── AbstractAgingChamberBlockEntity.java
│   │   │   │   │   ├── AdvancedBeehiveBlockEntity.java
│   │   │   │   │   ├── ApiaryBlockEntity.java
│   │   │   │   │   ├── BeehiveBlockEntity.java
│   │   │   │   │   ├── BottlingStationBlockEntity.java
│   │   │   │   │   ├── CentrifugalExtractorBlockEntity.java
│   │   │   │   │   ├── CreamingStationBlockEntity.java
│   │   │   │   │   ├── FilteringStationBlockEntity.java
│   │   │   │   │   ├── HoneyBlockEntities.java
│   │   │   │   │   ├── HoneyExtractorBlockEntity.java
│   │   │   │   │   ├── LargeAgingChamberBlockEntity.java
│   │   │   │   │   ├── MediumAgingChamberBlockEntity.java
│   │   │   │   │   ├── ProcessingStationBlockEntity.java
│   │   │   │   │   └── SmallAgingChamberBlockEntity.java
│   │   │   │   ├── blocks/
│   │   │   │   │   ├── AdvancedBeehiveBlock.java
│   │   │   │   │   ├── ApiaryBlock.java
│   │   │   │   │   ├── BeehiveBlock.java
│   │   │   │   │   ├── BottlingStationBlock.java
│   │   │   │   │   ├── CentrifugalExtractorBlock.java
│   │   │   │   │   ├── CreamingStationBlock.java
│   │   │   │   │   ├── FilteringStationBlock.java
│   │   │   │   │   ├── HoneyBlocks.java
│   │   │   │   │   ├── HoneyExtractorBlock.java
│   │   │   │   │   ├── LargeAgingChamberBlock.java
│   │   │   │   │   ├── MediumAgingChamberBlock.java
│   │   │   │   │   ├── ProcessingStationBlock.java
│   │   │   │   │   └── SmallAgingChamberBlock.java
│   │   │   │   ├── items/
│   │   │   │   │   ├── HoneyItems.java
│   │   │   │   │   └── HoneyJarItem.java
│   │   │   │   ├── menu/
│   │   │   │   │   ├── AdvancedBeehiveMenu.java
│   │   │   │   │   ├── ApiaryMenu.java
│   │   │   │   │   ├── BeehiveMenu.java
│   │   │   │   │   ├── BottlingStationMenu.java
│   │   │   │   │   ├── CentrifugalExtractorMenu.java
│   │   │   │   │   ├── CreamingStationMenu.java
│   │   │   │   │   ├── FilteringStationMenu.java
│   │   │   │   │   ├── HoneyExtractorMenu.java
│   │   │   │   │   ├── HoneyMenuTypes.java
│   │   │   │   │   ├── LargeAgingChamberMenu.java
│   │   │   │   │   ├── MediumAgingChamberMenu.java
│   │   │   │   │   ├── ProcessingStationMenu.java
│   │   │   │   │   └── SmallAgingChamberMenu.java
│   │   │   │   ├── network/
│   │   │   │   │   ├── HoneyNetworking.java
│   │   │   │   │   └── ProcessingMethodPacket.java
│   │   │   │   ├── screen/
│   │   │   │   │   ├── AdvancedBeehiveScreen.java
│   │   │   │   │   ├── ApiaryScreen.java
│   │   │   │   │   ├── BeehiveScreen.java
│   │   │   │   │   ├── BottlingStationScreen.java
│   │   │   │   │   ├── CentrifugalExtractorScreen.java
│   │   │   │   │   ├── CreamingStationScreen.java
│   │   │   │   │   ├── FilteringStationScreen.java
│   │   │   │   │   ├── HoneyExtractorScreen.java
│   │   │   │   │   ├── LargeAgingChamberScreen.java
│   │   │   │   │   ├── MediumAgingChamberScreen.java
│   │   │   │   │   ├── ProcessingStationScreen.java
│   │   │   │   │   └── SmallAgingChamberScreen.java
│   │   │   │   ├── HoneyAgeLevel.java
│   │   │   │   ├── HoneyProcessingMethod.java
│   │   │   │   ├── HoneyQuality.java
│   │   │   │   └── HoneyType.java
│   │   │   ├── items/
│   │   │   │   ├── ModItems.java
│   │   │   │   └── PlotSelectionTool.java
│   │   │   ├── level/
│   │   │   │   ├── client/
│   │   │   │   │   └── ClientProducerLevelCache.java
│   │   │   │   ├── network/
│   │   │   │   │   ├── LevelUpNotificationPacket.java
│   │   │   │   │   ├── ProducerLevelNetworkHandler.java
│   │   │   │   │   ├── RequestProducerLevelDataPacket.java
│   │   │   │   │   ├── SyncProducerLevelDataPacket.java
│   │   │   │   │   └── UnlockableData.java
│   │   │   │   ├── LevelRequirements.java
│   │   │   │   ├── ProducerLevel.java
│   │   │   │   ├── ProducerLevelData.java
│   │   │   │   ├── Unlockable.java
│   │   │   │   ├── UnlockCategory.java
│   │   │   │   └── XPSource.java
│   │   │   ├── lock/
│   │   │   │   ├── items/
│   │   │   │   │   ├── BypassModuleItem.java
│   │   │   │   │   ├── CodeCrackerItem.java
│   │   │   │   │   ├── DoorLockItem.java
│   │   │   │   │   ├── HackingToolItem.java
│   │   │   │   │   ├── KeyItem.java
│   │   │   │   │   ├── KeyRingItem.java
│   │   │   │   │   ├── LockItems.java
│   │   │   │   │   ├── LockPickItem.java
│   │   │   │   │   └── OmniHackItem.java
│   │   │   │   ├── network/
│   │   │   │   │   ├── CodeEntryPacket.java
│   │   │   │   │   ├── LockNetworkHandler.java
│   │   │   │   │   └── OpenCodeEntryPacket.java
│   │   │   │   ├── DoorLockHandler.java
│   │   │   │   ├── LockCommand.java
│   │   │   │   ├── LockData.java
│   │   │   │   ├── LockManager.java
│   │   │   │   └── LockType.java
│   │   │   ├── lsd/
│   │   │   │   ├── blockentity/
│   │   │   │   │   ├── DistillationApparatusBlockEntity.java
│   │   │   │   │   ├── FermentationTankBlockEntity.java
│   │   │   │   │   ├── LSDBlockEntities.java
│   │   │   │   │   ├── MicroDoserBlockEntity.java
│   │   │   │   │   └── PerforationPressBlockEntity.java
│   │   │   │   ├── blocks/
│   │   │   │   │   ├── DistillationApparatusBlock.java
│   │   │   │   │   ├── FermentationTankBlock.java
│   │   │   │   │   ├── LSDBlocks.java
│   │   │   │   │   ├── MicroDoserBlock.java
│   │   │   │   │   └── PerforationPressBlock.java
│   │   │   │   ├── items/
│   │   │   │   │   ├── BlotterItem.java
│   │   │   │   │   ├── BlotterPaperItem.java
│   │   │   │   │   ├── ErgotCultureItem.java
│   │   │   │   │   ├── ErgotItem.java
│   │   │   │   │   ├── LSDItems.java
│   │   │   │   │   ├── LSDSolutionItem.java
│   │   │   │   │   └── LysergicAcidItem.java
│   │   │   │   ├── menu/
│   │   │   │   │   ├── LSDMenuTypes.java
│   │   │   │   │   └── MicroDoserMenu.java
│   │   │   │   ├── screen/
│   │   │   │   │   └── MicroDoserScreen.java
│   │   │   │   ├── BlotterDesign.java
│   │   │   │   └── LSDDosage.java
│   │   │   ├── managers/
│   │   │   │   ├── DailyRewardManager.java
│   │   │   │   ├── NPCEntityRegistry.java
│   │   │   │   ├── NPCNameRegistry.java
│   │   │   │   ├── RentManager.java
│   │   │   │   └── TutorialManager.java
│   │   │   ├── mapview/
│   │   │   │   ├── config/
│   │   │   │   │   ├── MapOption.java
│   │   │   │   │   ├── MapViewConfiguration.java
│   │   │   │   │   └── WorldMapConfiguration.java
│   │   │   │   ├── core/
│   │   │   │   │   ├── event/
│   │   │   │   │   │   ├── ChunkProcessEvent.java
│   │   │   │   │   │   ├── EventBridgeAdapter.java
│   │   │   │   │   │   ├── MapChangeListener.java
│   │   │   │   │   │   ├── MapEvent.java
│   │   │   │   │   │   ├── MapEventBus.java
│   │   │   │   │   │   ├── SettingsManager.java
│   │   │   │   │   │   ├── SubSettingsManager.java
│   │   │   │   │   │   └── WorldChangedEvent.java
│   │   │   │   │   └── model/
│   │   │   │   │       ├── AbstractMapData.java
│   │   │   │   │       ├── BiomeData.java
│   │   │   │   │       ├── BlockModel.java
│   │   │   │   │       └── MapChunk.java
│   │   │   │   ├── data/
│   │   │   │   │   ├── cache/
│   │   │   │   │   │   ├── BlockPositionCache.java
│   │   │   │   │   │   ├── ComparisonRegionCache.java
│   │   │   │   │   │   ├── EmptyRegionCache.java
│   │   │   │   │   │   └── RegionCache.java
│   │   │   │   │   ├── persistence/
│   │   │   │   │   │   ├── AsyncPersistenceManager.java
│   │   │   │   │   │   ├── CompressedImageData.java
│   │   │   │   │   │   ├── CompressedMapData.java
│   │   │   │   │   │   └── CompressionUtils.java
│   │   │   │   │   └── repository/
│   │   │   │   │       └── MapDataRepository.java
│   │   │   │   ├── entityrender/
│   │   │   │   │   ├── variants/
│   │   │   │   │   │   ├── DefaultEntityVariantData.java
│   │   │   │   │   │   ├── DefaultEntityVariantDataFactory.java
│   │   │   │   │   │   ├── HorseVariantDataFactory.java
│   │   │   │   │   │   └── TropicalFishVariantDataFactory.java
│   │   │   │   │   ├── EntityVariantData.java
│   │   │   │   │   └── EntityVariantDataFactory.java
│   │   │   │   ├── integration/
│   │   │   │   │   ├── forge/forge/
│   │   │   │   │   │   ├── mixins/
│   │   │   │   │   │   │   └── MixinRenderPipelines.java
│   │   │   │   │   │   ├── ForgeEvents.java
│   │   │   │   │   │   ├── ForgeModApiBridge.java
│   │   │   │   │   │   ├── ForgePacketBridge.java
│   │   │   │   │   │   ├── MapViewSettingsChannelHandlerForge.java
│   │   │   │   │   │   └── MapViewWorldIdChannelHandlerForge.java
│   │   │   │   │   ├── minecraft/
│   │   │   │   │   │   ├── mixins/
│   │   │   │   │   │   │   ├── AccessorEnderDragonRenderer.java
│   │   │   │   │   │   │   ├── APIMixinChatListenerHud.java
│   │   │   │   │   │   │   ├── APIMixinMinecraftClient.java
│   │   │   │   │   │   │   ├── APIMixinNetHandlerPlayClient.java
│   │   │   │   │   │   │   ├── MixinChatHud.java
│   │   │   │   │   │   │   ├── MixinInGameHud.java
│   │   │   │   │   │   │   └── MixinWorldRenderer.java
│   │   │   │   │   │   └── MinecraftAccessor.java
│   │   │   │   │   ├── network/
│   │   │   │   │   │   ├── MapViewSettingsS2C.java
│   │   │   │   │   │   ├── WorldIdC2S.java
│   │   │   │   │   │   └── WorldIdS2C.java
│   │   │   │   │   ├── DebugRenderState.java
│   │   │   │   │   ├── Events.java
│   │   │   │   │   ├── ModApiBridge.java
│   │   │   │   │   └── PacketBridge.java
│   │   │   │   ├── navigation/graph/
│   │   │   │   │   ├── NavigationOverlay.java
│   │   │   │   │   ├── NavigationPathOverlay.java
│   │   │   │   │   ├── NavigationTarget.java
│   │   │   │   │   ├── RoadBlockDetector.java
│   │   │   │   │   ├── RoadGraph.java
│   │   │   │   │   ├── RoadGraphBuilder.java
│   │   │   │   │   ├── RoadNavigationService.java
│   │   │   │   │   ├── RoadNode.java
│   │   │   │   │   ├── RoadPathRenderer.java
│   │   │   │   │   └── RoadSegment.java
│   │   │   │   ├── npc/
│   │   │   │   │   ├── NPCActivityStatus.java
│   │   │   │   │   └── NPCMapRenderer.java
│   │   │   │   ├── presentation/
│   │   │   │   │   ├── component/
│   │   │   │   │   │   ├── OptionButton.java
│   │   │   │   │   │   ├── OptionSlider.java
│   │   │   │   │   │   ├── PopupButton.java
│   │   │   │   │   │   ├── PopupComponent.java
│   │   │   │   │   │   └── TextButton.java
│   │   │   │   │   ├── renderer/
│   │   │   │   │   │   ├── MapLightingState.java
│   │   │   │   │   │   ├── MapOverlayRenderer.java
│   │   │   │   │   │   └── MapViewRenderer.java
│   │   │   │   │   └── screen/
│   │   │   │   │       ├── BaseMapScreen.java
│   │   │   │   │       ├── IPopupScreen.java
│   │   │   │   │       ├── MapOptionsScreen.java
│   │   │   │   │       ├── PopupScreen.java
│   │   │   │   │       └── WorldMapScreen.java
│   │   │   │   ├── service/
│   │   │   │   │   ├── coordination/
│   │   │   │   │   │   ├── LifecycleService.java
│   │   │   │   │   │   ├── RenderCoordinationService.java
│   │   │   │   │   │   └── WorldStateService.java
│   │   │   │   │   ├── data/
│   │   │   │   │   │   ├── ConfigNotificationService.java
│   │   │   │   │   │   ├── DimensionService.java
│   │   │   │   │   │   ├── MapDataManager.java
│   │   │   │   │   │   └── WorldMapData.java
│   │   │   │   │   ├── render/
│   │   │   │   │   │   ├── strategy/
│   │   │   │   │   │   │   ├── ChunkScanStrategy.java
│   │   │   │   │   │   │   ├── ChunkScanStrategyFactory.java
│   │   │   │   │   │   │   ├── GridScanStrategy.java
│   │   │   │   │   │   │   └── SpiralScanStrategy.java
│   │   │   │   │   │   ├── ColorCalculationService.java
│   │   │   │   │   │   ├── ColorUtils.java
│   │   │   │   │   │   ├── LightingCalculator.java
│   │   │   │   │   │   └── OptiFineColorLoader.java
│   │   │   │   │   └── scan/
│   │   │   │   │       ├── BiomeScanner.java
│   │   │   │   │       ├── BlockStateAnalyzer.java
│   │   │   │   │       └── HeightCalculator.java
│   │   │   │   ├── textures/
│   │   │   │   │   ├── IIconCreator.java
│   │   │   │   │   ├── Sprite.java
│   │   │   │   │   ├── Stitcher.java
│   │   │   │   │   ├── StitcherException.java
│   │   │   │   │   └── TextureAtlas.java
│   │   │   │   ├── util/
│   │   │   │   │   ├── AllocatedTexture.java
│   │   │   │   │   ├── ARGBCompat.java
│   │   │   │   │   ├── BackgroundImageInfo.java
│   │   │   │   │   ├── BiomeColors.java
│   │   │   │   │   ├── BlockDatabase.java
│   │   │   │   │   ├── ChunkCache.java
│   │   │   │   │   ├── DimensionContainer.java
│   │   │   │   │   ├── DynamicMoveableTexture.java
│   │   │   │   │   ├── EasingUtils.java
│   │   │   │   │   ├── FloatBlitRenderState.java
│   │   │   │   │   ├── FourColoredRectangleRenderState.java
│   │   │   │   │   ├── GLUtils.java
│   │   │   │   │   ├── ImageHelper.java
│   │   │   │   │   ├── LayoutVariables.java
│   │   │   │   │   ├── MapViewCachedOrthoProjectionMatrixBuffer.java
│   │   │   │   │   ├── MapViewGuiGraphics.java
│   │   │   │   │   ├── MapViewHelper.java
│   │   │   │   │   ├── MapViewPipelines.java
│   │   │   │   │   ├── MapViewRenderTypes.java
│   │   │   │   │   ├── MessageUtils.java
│   │   │   │   │   ├── MutableBlockPos.java
│   │   │   │   │   ├── ReflectionUtils.java
│   │   │   │   │   ├── ScaledDynamicMutableTexture.java
│   │   │   │   │   ├── TextUtils.java
│   │   │   │   │   └── WorldUpdateListener.java
│   │   │   │   └── MapViewConstants.java
│   │   │   ├── market/
│   │   │   │   ├── DynamicMarketManager.java
│   │   │   │   ├── MarketCommand.java
│   │   │   │   ├── MarketData.java
│   │   │   │   └── SeasonalPriceModifier.java
│   │   │   ├── mdma/
│   │   │   │   ├── blockentity/
│   │   │   │   │   ├── DryingOvenBlockEntity.java
│   │   │   │   │   ├── MDMABlockEntities.java
│   │   │   │   │   ├── PillPressBlockEntity.java
│   │   │   │   │   └── ReactionKettleBlockEntity.java
│   │   │   │   ├── blocks/
│   │   │   │   │   ├── DryingOvenBlock.java
│   │   │   │   │   ├── MDMABlocks.java
│   │   │   │   │   ├── PillPressBlock.java
│   │   │   │   │   └── ReactionKettleBlock.java
│   │   │   │   ├── items/
│   │   │   │   │   ├── BindingAgentItem.java
│   │   │   │   │   ├── EcstasyPillItem.java
│   │   │   │   │   ├── MDMABaseItem.java
│   │   │   │   │   ├── MDMACrystalItem.java
│   │   │   │   │   ├── MDMAItems.java
│   │   │   │   │   ├── PillDyeItem.java
│   │   │   │   │   └── SafroleItem.java
│   │   │   │   ├── menu/
│   │   │   │   │   ├── MDMAMenuTypes.java
│   │   │   │   │   └── PillPressMenu.java
│   │   │   │   ├── screen/
│   │   │   │   │   └── PillPressScreen.java
│   │   │   │   ├── MDMAQuality.java
│   │   │   │   ├── PillColor.java
│   │   │   │   └── PillDesign.java
│   │   │   ├── messaging/
│   │   │   │   ├── network/
│   │   │   │   │   ├── DialogueStatePacket.java
│   │   │   │   │   ├── MessageNetworkHandler.java
│   │   │   │   │   ├── ReceiveMessagePacket.java
│   │   │   │   │   └── SendMessagePacket.java
│   │   │   │   ├── Conversation.java
│   │   │   │   ├── HeadRenderer.java
│   │   │   │   ├── Message.java
│   │   │   │   ├── MessageManager.java
│   │   │   │   ├── MessageNotificationOverlay.java
│   │   │   │   └── NPCMessageTemplates.java
│   │   │   ├── meth/
│   │   │   │   ├── blockentity/
│   │   │   │   │   ├── ChemicalMixerBlockEntity.java
│   │   │   │   │   ├── CrystallizerBlockEntity.java
│   │   │   │   │   ├── MethBlockEntities.java
│   │   │   │   │   ├── ReductionKettleBlockEntity.java
│   │   │   │   │   └── VacuumDryerBlockEntity.java
│   │   │   │   ├── blocks/
│   │   │   │   │   ├── ChemicalMixerBlock.java
│   │   │   │   │   ├── CrystallizerBlock.java
│   │   │   │   │   ├── MethBlocks.java
│   │   │   │   │   ├── ReductionKettleBlock.java
│   │   │   │   │   └── VacuumDryerBlock.java
│   │   │   │   ├── items/
│   │   │   │   │   ├── CrystalMethItem.java
│   │   │   │   │   ├── EphedrineItem.java
│   │   │   │   │   ├── IodineItem.java
│   │   │   │   │   ├── MethItem.java
│   │   │   │   │   ├── MethItems.java
│   │   │   │   │   ├── MethPasteItem.java
│   │   │   │   │   ├── PseudoephedrineItem.java
│   │   │   │   │   ├── RawMethItem.java
│   │   │   │   │   └── RedPhosphorusItem.java
│   │   │   │   ├── menu/
│   │   │   │   │   ├── MethMenuTypes.java
│   │   │   │   │   └── ReductionKettleMenu.java
│   │   │   │   ├── screen/
│   │   │   │   │   └── ReductionKettleScreen.java
│   │   │   │   └── MethQuality.java
│   │   │   ├── mission/
│   │   │   │   ├── client/
│   │   │   │   │   ├── ClientMissionCache.java
│   │   │   │   │   └── PlayerMissionDto.java
│   │   │   │   ├── editor/
│   │   │   │   │   └── MissionEditorSecretDataCollector.java
│   │   │   │   ├── network/
│   │   │   │   │   ├── MissionActionPacket.java
│   │   │   │   │   ├── MissionNetworkHandler.java
│   │   │   │   │   ├── RequestMissionsPacket.java
│   │   │   │   │   ├── RequestPlayerMissionsPacket.java
│   │   │   │   │   ├── SavePlayerMissionPacket.java
│   │   │   │   │   ├── SyncMissionsPacket.java
│   │   │   │   │   └── SyncPlayerMissionsPacket.java
│   │   │   │   ├── proximity/
│   │   │   │   │   └── NPCProximityChecker.java
│   │   │   │   ├── scenario/
│   │   │   │   │   └── PlayerMissionScenarioExecutor.java
│   │   │   │   ├── MissionCategory.java
│   │   │   │   ├── MissionDefinition.java
│   │   │   │   ├── MissionEventBridge.java
│   │   │   │   ├── MissionRegistry.java
│   │   │   │   ├── MissionStatus.java
│   │   │   │   ├── PlayerMission.java
│   │   │   │   └── PlayerMissionManager.java
│   │   │   ├── multiblock/
│   │   │   │   ├── IMultiblockBooster.java
│   │   │   │   └── MultiblockHelper.java
│   │   │   ├── mushroom/
│   │   │   │   ├── blockentity/
│   │   │   │   │   ├── ClimateLampBlockEntity.java
│   │   │   │   │   ├── MushroomBlockEntities.java
│   │   │   │   │   └── WaterTankBlockEntity.java
│   │   │   │   ├── blocks/
│   │   │   │   │   ├── ClimateLampBlock.java
│   │   │   │   │   ├── ClimateLampTier.java
│   │   │   │   │   ├── MushroomBlocks.java
│   │   │   │   │   ├── TemperatureMode.java
│   │   │   │   │   └── WaterTankBlock.java
│   │   │   │   ├── data/
│   │   │   │   │   └── MushroomPlantData.java
│   │   │   │   ├── items/
│   │   │   │   │   ├── DriedMushroomItem.java
│   │   │   │   │   ├── FreshMushroomItem.java
│   │   │   │   │   ├── ManureBagItem.java
│   │   │   │   │   ├── MushroomItems.java
│   │   │   │   │   └── SporeSyringeItem.java
│   │   │   │   └── MushroomType.java
│   │   │   ├── network/
│   │   │   │   └── AbstractPacket.java
│   │   │   ├── npc/
│   │   │   │   ├── bank/
│   │   │   │   │   ├── StockMarketData.java
│   │   │   │   │   ├── StockTradingTracker.java
│   │   │   │   │   └── TransferLimitTracker.java
│   │   │   │   ├── client/
│   │   │   │   │   ├── model/
│   │   │   │   │   │   └── CustomNPCModel.java
│   │   │   │   │   ├── renderer/
│   │   │   │   │   │   ├── CustomNPCRenderer.java
│   │   │   │   │   │   ├── CustomSkinManager.java
│   │   │   │   │   │   ├── NPCSirenLayer.java
│   │   │   │   │   │   └── NPCVehicleLayer.java
│   │   │   │   │   ├── screen/
│   │   │   │   │   │   ├── BankerScreen.java
│   │   │   │   │   │   ├── CreditAdvisorScreen.java
│   │   │   │   │   │   ├── MerchantShopScreen.java
│   │   │   │   │   │   ├── NPCInteractionScreen.java
│   │   │   │   │   │   ├── NPCSpawnerScreen.java
│   │   │   │   │   │   ├── ShopEditorScreen.java
│   │   │   │   │   │   ├── StealingScreen.java
│   │   │   │   │   │   └── StockMarketScreen.java
│   │   │   │   │   ├── ClientNPCNameCache.java
│   │   │   │   │   └── NPCClientEvents.java
│   │   │   │   ├── commands/
│   │   │   │   │   ├── AdminToolsCommand.java
│   │   │   │   │   └── NPCCommand.java
│   │   │   │   ├── crime/
│   │   │   │   │   ├── evidence/
│   │   │   │   │   │   ├── Evidence.java
│   │   │   │   │   │   └── EvidenceManager.java
│   │   │   │   │   ├── prison/
│   │   │   │   │   │   ├── client/
│   │   │   │   │   │   │   └── PrisonScreen.java
│   │   │   │   │   │   ├── network/
│   │   │   │   │   │   │   ├── ClientPrisonScreenHandler.java
│   │   │   │   │   │   │   ├── ClosePrisonScreenPacket.java
│   │   │   │   │   │   │   ├── OpenPrisonScreenPacket.java
│   │   │   │   │   │   │   ├── PayBailPacket.java
│   │   │   │   │   │   │   ├── PrisonNetworkHandler.java
│   │   │   │   │   │   │   └── UpdatePrisonBalancePacket.java
│   │   │   │   │   │   ├── PrisonCell.java
│   │   │   │   │   │   ├── PrisonCommand.java
│   │   │   │   │   │   ├── PrisonEventHandler.java
│   │   │   │   │   │   └── PrisonManager.java
│   │   │   │   │   ├── BountyCommand.java
│   │   │   │   │   ├── BountyData.java
│   │   │   │   │   ├── BountyManager.java
│   │   │   │   │   ├── CrimeManager.java
│   │   │   │   │   ├── CrimeRecord.java
│   │   │   │   │   └── CrimeRecordCommand.java
│   │   │   │   ├── data/
│   │   │   │   │   ├── BankCategory.java
│   │   │   │   │   ├── MerchantCategory.java
│   │   │   │   │   ├── MerchantShopDefaults.java
│   │   │   │   │   ├── NPCData.java
│   │   │   │   │   ├── NPCLocationData.java
│   │   │   │   │   ├── NPCPersonality.java
│   │   │   │   │   ├── NPCPoliceData.java
│   │   │   │   │   ├── NPCScheduleData.java
│   │   │   │   │   ├── NPCShopData.java
│   │   │   │   │   ├── NPCType.java
│   │   │   │   │   ├── ServiceCategory.java
│   │   │   │   │   ├── ShopEntry.java
│   │   │   │   │   └── ShopInventory.java
│   │   │   │   ├── driving/
│   │   │   │   │   ├── NPCDrivingScheduler.java
│   │   │   │   │   ├── NPCDrivingTask.java
│   │   │   │   │   └── NPCVehicleAssignment.java
│   │   │   │   ├── entity/
│   │   │   │   │   ├── component/
│   │   │   │   │   │   ├── ActivityTrackingComponent.java
│   │   │   │   │   │   ├── DrivingComponent.java
│   │   │   │   │   │   ├── NPCComponent.java
│   │   │   │   │   │   ├── NPCComponentHolder.java
│   │   │   │   │   │   └── TradingComponent.java
│   │   │   │   │   ├── CustomNPCEntity.java
│   │   │   │   │   └── NPCEntities.java
│   │   │   │   ├── events/
│   │   │   │   │   ├── EntityRemoverHandler.java
│   │   │   │   │   ├── IllegalActivityScanner.java
│   │   │   │   │   ├── NPCDailySalaryHandler.java
│   │   │   │   │   ├── NPCKnockoutHandler.java
│   │   │   │   │   ├── NPCNameSyncHandler.java
│   │   │   │   │   ├── NPCStealingHandler.java
│   │   │   │   │   ├── PoliceAIHandler.java
│   │   │   │   │   ├── PoliceBackupSystem.java
│   │   │   │   │   ├── PoliceDoorBlockHandler.java
│   │   │   │   │   ├── PoliceRaidPenalty.java
│   │   │   │   │   ├── PoliceRoadblock.java
│   │   │   │   │   ├── PoliceSearchBehavior.java
│   │   │   │   │   ├── PoliceVehiclePursuit.java
│   │   │   │   │   ├── PoliceWarningSystem.java
│   │   │   │   │   ├── RoomScanner.java
│   │   │   │   │   └── TrafficViolationHandler.java
│   │   │   │   ├── goals/
│   │   │   │   │   ├── MoveToHomeGoal.java
│   │   │   │   │   ├── MoveToLeisureGoal.java
│   │   │   │   │   ├── MoveToWorkGoal.java
│   │   │   │   │   ├── PolicePatrolGoal.java
│   │   │   │   │   └── PoliceStationGoal.java
│   │   │   │   ├── items/
│   │   │   │   │   ├── EntityRemoverItem.java
│   │   │   │   │   ├── NPCItems.java
│   │   │   │   │   ├── NPCLeisureTool.java
│   │   │   │   │   ├── NPCLocationTool.java
│   │   │   │   │   ├── NPCPatrolTool.java
│   │   │   │   │   └── NPCSpawnerTool.java
│   │   │   │   ├── life/
│   │   │   │   │   ├── behavior/
│   │   │   │   │   │   ├── BehaviorAction.java
│   │   │   │   │   │   ├── BehaviorPriority.java
│   │   │   │   │   │   ├── BehaviorState.java
│   │   │   │   │   │   ├── NPCBehaviorEngine.java
│   │   │   │   │   │   └── StandardActions.java
│   │   │   │   │   ├── companion/
│   │   │   │   │   │   ├── CompanionBehavior.java
│   │   │   │   │   │   ├── CompanionData.java
│   │   │   │   │   │   ├── CompanionEventHandler.java
│   │   │   │   │   │   ├── CompanionManager.java
│   │   │   │   │   │   └── CompanionType.java
│   │   │   │   │   ├── core/
│   │   │   │   │   │   ├── EmotionState.java
│   │   │   │   │   │   ├── MemoryType.java
│   │   │   │   │   │   ├── NeedType.java
│   │   │   │   │   │   ├── NPCEmotions.java
│   │   │   │   │   │   ├── NPCLifeData.java
│   │   │   │   │   │   ├── NPCMemory.java
│   │   │   │   │   │   ├── NPCNeeds.java
│   │   │   │   │   │   └── NPCTraits.java
│   │   │   │   │   ├── dialogue/
│   │   │   │   │   │   ├── DefaultDialogueTrees.java
│   │   │   │   │   │   ├── DialogueAction.java
│   │   │   │   │   │   ├── DialogueCondition.java
│   │   │   │   │   │   ├── DialogueConsequenceSystem.java
│   │   │   │   │   │   ├── DialogueContext.java
│   │   │   │   │   │   ├── DialogueHelper.java
│   │   │   │   │   │   ├── DialogueManager.java
│   │   │   │   │   │   ├── DialogueNode.java
│   │   │   │   │   │   ├── DialogueOption.java
│   │   │   │   │   │   ├── DialogueTree.java
│   │   │   │   │   │   └── NPCDialogueProvider.java
│   │   │   │   │   ├── economy/
│   │   │   │   │   │   ├── DynamicPriceManager.java
│   │   │   │   │   │   ├── MarketCondition.java
│   │   │   │   │   │   ├── NegotiationSystem.java
│   │   │   │   │   │   ├── PriceModifier.java
│   │   │   │   │   │   └── TradeEventHelper.java
│   │   │   │   │   ├── quest/
│   │   │   │   │   │   ├── Quest.java
│   │   │   │   │   │   ├── QuestEventHandler.java
│   │   │   │   │   │   ├── QuestManager.java
│   │   │   │   │   │   ├── QuestObjective.java
│   │   │   │   │   │   ├── QuestProgress.java
│   │   │   │   │   │   ├── QuestReward.java
│   │   │   │   │   │   ├── QuestType.java
│   │   │   │   │   │   └── RedemptionQuestManager.java
│   │   │   │   │   ├── social/
│   │   │   │   │   │   ├── Faction.java
│   │   │   │   │   │   ├── FactionManager.java
│   │   │   │   │   │   ├── FactionRelation.java
│   │   │   │   │   │   ├── NPCInteractionManager.java
│   │   │   │   │   │   ├── NPCSocialInteractionManager.java
│   │   │   │   │   │   ├── Rumor.java
│   │   │   │   │   │   ├── RumorNetwork.java
│   │   │   │   │   │   └── RumorType.java
│   │   │   │   │   ├── witness/
│   │   │   │   │   │   ├── BriberySystem.java
│   │   │   │   │   │   ├── CrimeEventHandler.java
│   │   │   │   │   │   ├── CrimeType.java
│   │   │   │   │   │   ├── WitnessManager.java
│   │   │   │   │   │   └── WitnessReport.java
│   │   │   │   │   ├── world/
│   │   │   │   │   │   ├── WorldEvent.java
│   │   │   │   │   │   ├── WorldEventManager.java
│   │   │   │   │   │   └── WorldEventType.java
│   │   │   │   │   ├── NPCLifeConstants.java
│   │   │   │   │   ├── NPCLifeSystemEvents.java
│   │   │   │   │   ├── NPCLifeSystemIntegration.java
│   │   │   │   │   └── NPCLifeSystemSavedData.java
│   │   │   │   ├── menu/
│   │   │   │   │   ├── BankerMenu.java
│   │   │   │   │   ├── CreditAdvisorMenu.java
│   │   │   │   │   ├── MerchantShopMenu.java
│   │   │   │   │   ├── NPCInteractionMenu.java
│   │   │   │   │   ├── NPCMenuTypes.java
│   │   │   │   │   ├── NPCSpawnerMenu.java
│   │   │   │   │   ├── ShopEditorMenu.java
│   │   │   │   │   ├── StealingMenu.java
│   │   │   │   │   └── StockMarketMenu.java
│   │   │   │   ├── network/
│   │   │   │   │   ├── ApplyCreditLoanPacket.java
│   │   │   │   │   ├── BankDepositPacket.java
│   │   │   │   │   ├── BankTransferPacket.java
│   │   │   │   │   ├── BankWithdrawPacket.java
│   │   │   │   │   ├── ClientCreditScreenHandler.java
│   │   │   │   │   ├── CreateRecurringPaymentPacket.java
│   │   │   │   │   ├── DeleteRecurringPaymentPacket.java
│   │   │   │   │   ├── DeltaSyncNPCNamesPacket.java
│   │   │   │   │   ├── NPCActionPacket.java
│   │   │   │   │   ├── NPCNetworkHandler.java
│   │   │   │   │   ├── OpenBankerMenuPacket.java
│   │   │   │   │   ├── OpenCreditAdvisorMenuPacket.java
│   │   │   │   │   ├── OpenMerchantShopPacket.java
│   │   │   │   │   ├── OpenStealingMenuPacket.java
│   │   │   │   │   ├── OpenStockMarketMenuPacket.java
│   │   │   │   │   ├── PauseRecurringPaymentPacket.java
│   │   │   │   │   ├── PayFuelBillPacket.java
│   │   │   │   │   ├── PurchaseItemPacket.java
│   │   │   │   │   ├── RepayCreditLoanPacket.java
│   │   │   │   │   ├── RequestCreditDataPacket.java
│   │   │   │   │   ├── RequestStockDataPacket.java
│   │   │   │   │   ├── ResumeRecurringPaymentPacket.java
│   │   │   │   │   ├── SavingsDepositPacket.java
│   │   │   │   │   ├── SavingsWithdrawPacket.java
│   │   │   │   │   ├── SelectDialogueOptionPacket.java
│   │   │   │   │   ├── SpawnNPCPacket.java
│   │   │   │   │   ├── StartDialoguePacket.java
│   │   │   │   │   ├── StealingAttemptPacket.java
│   │   │   │   │   ├── StockTradePacket.java
│   │   │   │   │   ├── SyncCreditDataPacket.java
│   │   │   │   │   ├── SyncNPCBalancePacket.java
│   │   │   │   │   ├── SyncNPCDataPacket.java
│   │   │   │   │   ├── SyncNPCNamesPacket.java
│   │   │   │   │   ├── SyncStockDataPacket.java
│   │   │   │   │   ├── UpdateShopItemsPacket.java
│   │   │   │   │   ├── WantedLevelSyncPacket.java
│   │   │   │   │   └── WantedListSyncPacket.java
│   │   │   │   ├── pathfinding/
│   │   │   │   │   ├── NPCNodeEvaluator.java
│   │   │   │   │   └── NPCPathNavigation.java
│   │   │   │   └── personality/
│   │   │   │       ├── NPCPersonalityTrait.java
│   │   │   │       ├── NPCRelationship.java
│   │   │   │       └── NPCRelationshipManager.java
│   │   │   ├── player/
│   │   │   │   ├── network/
│   │   │   │   │   ├── ClientPlayerSettings.java
│   │   │   │   │   ├── PlayerSettingsNetworkHandler.java
│   │   │   │   │   ├── PlayerSettingsPacket.java
│   │   │   │   │   └── SyncPlayerSettingsPacket.java
│   │   │   │   ├── PlayerSettings.java
│   │   │   │   ├── PlayerSettingsManager.java
│   │   │   │   ├── PlayerTracker.java
│   │   │   │   └── ServiceContact.java
│   │   │   ├── poppy/
│   │   │   │   ├── blockentity/
│   │   │   │   │   ├── CookingStationBlockEntity.java
│   │   │   │   │   ├── HeroinRefineryBlockEntity.java
│   │   │   │   │   ├── OpiumPressBlockEntity.java
│   │   │   │   │   ├── PoppyBlockEntities.java
│   │   │   │   │   └── ScoringMachineBlockEntity.java
│   │   │   │   ├── blocks/
│   │   │   │   │   ├── CookingStationBlock.java
│   │   │   │   │   ├── HeroinRefineryBlock.java
│   │   │   │   │   ├── OpiumPressBlock.java
│   │   │   │   │   ├── PoppyBlocks.java
│   │   │   │   │   ├── PoppyPlantBlock.java
│   │   │   │   │   └── ScoringMachineBlock.java
│   │   │   │   ├── data/
│   │   │   │   │   └── PoppyPlantData.java
│   │   │   │   ├── items/
│   │   │   │   │   ├── HeroinItem.java
│   │   │   │   │   ├── MorphineItem.java
│   │   │   │   │   ├── PoppyItems.java
│   │   │   │   │   ├── PoppyPodItem.java
│   │   │   │   │   ├── PoppySeedItem.java
│   │   │   │   │   ├── RawOpiumItem.java
│   │   │   │   │   └── ScoringKnifeItem.java
│   │   │   │   ├── menu/
│   │   │   │   │   ├── CookingStationMenu.java
│   │   │   │   │   ├── HeroinRefineryMenu.java
│   │   │   │   │   ├── OpiumPressMenu.java
│   │   │   │   │   ├── PoppyMenuTypes.java
│   │   │   │   │   └── ScoringMachineMenu.java
│   │   │   │   ├── screen/
│   │   │   │   │   ├── CookingStationScreen.java
│   │   │   │   │   ├── HeroinRefineryScreen.java
│   │   │   │   │   ├── OpiumPressScreen.java
│   │   │   │   │   └── ScoringMachineScreen.java
│   │   │   │   └── PoppyType.java
│   │   │   ├── production/
│   │   │   │   ├── blockentity/
│   │   │   │   │   ├── AbstractItemHandlerBlockEntity.java
│   │   │   │   │   ├── AbstractProcessingBlockEntity.java
│   │   │   │   │   ├── PlantPotBlockEntity.java
│   │   │   │   │   └── UnifiedProcessingBlockEntity.java
│   │   │   │   ├── blocks/
│   │   │   │   │   ├── AbstractPlantBlock.java
│   │   │   │   │   ├── AbstractProcessingBlock.java
│   │   │   │   │   └── PlantPotBlock.java
│   │   │   │   ├── config/
│   │   │   │   │   ├── ProductionConfig.java
│   │   │   │   │   └── ProductionRegistry.java
│   │   │   │   ├── core/
│   │   │   │   │   ├── DrugType.java
│   │   │   │   │   ├── GenericPlantData.java
│   │   │   │   │   ├── GenericQuality.java
│   │   │   │   │   ├── PotType.java
│   │   │   │   │   ├── ProductionQuality.java
│   │   │   │   │   ├── ProductionStage.java
│   │   │   │   │   └── ProductionType.java
│   │   │   │   ├── data/
│   │   │   │   │   └── PlantPotData.java
│   │   │   │   ├── events/
│   │   │   │   │   └── ProductionEventManager.java
│   │   │   │   ├── growth/
│   │   │   │   │   ├── AbstractPlantGrowthHandler.java
│   │   │   │   │   ├── CannabisGrowthHandler.java
│   │   │   │   │   ├── CocaGrowthHandler.java
│   │   │   │   │   ├── CoffeeGrowthHandler.java
│   │   │   │   │   ├── GrapeGrowthHandler.java
│   │   │   │   │   ├── MushroomGrowthHandler.java
│   │   │   │   │   ├── PlantGrowthHandler.java
│   │   │   │   │   ├── PlantGrowthHandlerFactory.java
│   │   │   │   │   ├── PoppyGrowthHandler.java
│   │   │   │   │   └── TobaccoGrowthHandler.java
│   │   │   │   ├── items/
│   │   │   │   │   └── PackagedDrugItem.java
│   │   │   │   ├── nbt/
│   │   │   │   │   ├── CannabisPlantSerializer.java
│   │   │   │   │   ├── CannabisPlantSerializer.java.disabled
│   │   │   │   │   ├── CocaPlantSerializer.java
│   │   │   │   │   ├── CocaPlantSerializer.java.disabled
│   │   │   │   │   ├── CoffeePlantSerializer.java
│   │   │   │   │   ├── GrapePlantSerializer.java
│   │   │   │   │   ├── MushroomPlantSerializer.java
│   │   │   │   │   ├── MushroomPlantSerializer.java.disabled
│   │   │   │   │   ├── PlantSerializer.java
│   │   │   │   │   ├── PlantSerializerFactory.java
│   │   │   │   │   ├── PoppyPlantSerializer.java
│   │   │   │   │   ├── PoppyPlantSerializer.java.disabled
│   │   │   │   │   └── TobaccoPlantSerializer.java
│   │   │   │   └── ProductionSize.java
│   │   │   ├── region/
│   │   │   │   ├── blocks/
│   │   │   │   │   ├── PlotBlocks.java
│   │   │   │   │   └── PlotInfoBlock.java
│   │   │   │   ├── network/
│   │   │   │   │   ├── PlotAbandonPacket.java
│   │   │   │   │   ├── PlotDescriptionPacket.java
│   │   │   │   │   ├── PlotNetworkHandler.java
│   │   │   │   │   ├── PlotPurchasePacket.java
│   │   │   │   │   ├── PlotRatingPacket.java
│   │   │   │   │   ├── PlotRenamePacket.java
│   │   │   │   │   ├── PlotSalePacket.java
│   │   │   │   │   ├── PlotTrustPacket.java
│   │   │   │   │   └── PlotUtilityBillingPacket.java
│   │   │   │   ├── package-info.java
│   │   │   │   ├── PlotArea.java
│   │   │   │   ├── PlotCache.java
│   │   │   │   ├── PlotChunkCache.java
│   │   │   │   ├── PlotManager.java
│   │   │   │   ├── PlotProtectionHandler.java
│   │   │   │   ├── PlotRegion.java
│   │   │   │   ├── PlotSpatialIndex.java
│   │   │   │   └── PlotType.java
│   │   │   ├── secretdoors/
│   │   │   │   ├── blockentity/
│   │   │   │   │   ├── DoorFillerBlockEntity.java
│   │   │   │   │   ├── ElevatorBlockEntity.java
│   │   │   │   │   ├── HiddenSwitchBlockEntity.java
│   │   │   │   │   └── SecretDoorBlockEntity.java
│   │   │   │   ├── blocks/
│   │   │   │   │   ├── AbstractSecretDoorBlock.java
│   │   │   │   │   ├── DoorFillerBlock.java
│   │   │   │   │   ├── ElevatorBlock.java
│   │   │   │   │   ├── HatchBlock.java
│   │   │   │   │   ├── HiddenSwitchBlock.java
│   │   │   │   │   └── SecretDoorBlock.java
│   │   │   │   ├── client/
│   │   │   │   │   ├── DoorFillerBlockEntityRenderer.java
│   │   │   │   │   ├── ElevatorBlockEntityRenderer.java
│   │   │   │   │   ├── HiddenSwitchBlockEntityRenderer.java
│   │   │   │   │   ├── SecretDoorBlockEntityRenderer.java
│   │   │   │   │   └── SecretDoorClientEventHandler.java
│   │   │   │   ├── items/
│   │   │   │   │   └── RemoteControlItem.java
│   │   │   │   ├── mission/
│   │   │   │   │   ├── SecretBlockRegistry.java
│   │   │   │   │   ├── SecretCodeGenerator.java
│   │   │   │   │   └── SecretDoorMissionAccessManager.java
│   │   │   │   ├── SecretDoorCommand.java
│   │   │   │   ├── SecretDoorEventHandler.java
│   │   │   │   └── SecretDoors.java
│   │   │   ├── territory/
│   │   │   │   ├── network/
│   │   │   │   │   ├── ClientMapScreenOpener.java
│   │   │   │   │   ├── OpenMapEditorPacket.java
│   │   │   │   │   ├── SetTerritoryPacket.java
│   │   │   │   │   ├── SyncTerritoriesPacket.java
│   │   │   │   │   ├── SyncTerritoryDeltaPacket.java
│   │   │   │   │   └── TerritoryNetworkHandler.java
│   │   │   │   ├── MapCommand.java
│   │   │   │   ├── Territory.java
│   │   │   │   ├── TerritoryManager.java
│   │   │   │   ├── TerritoryTracker.java
│   │   │   │   └── TerritoryType.java
│   │   │   ├── tobacco/
│   │   │   │   ├── blockentity/
│   │   │   │   │   ├── AbstractDryingRackBlockEntity.java
│   │   │   │   │   ├── AbstractFermentationBarrelBlockEntity.java
│   │   │   │   │   ├── AbstractPackagingTableBlockEntity.java
│   │   │   │   │   ├── BigDryingRackBlockEntity.java
│   │   │   │   │   ├── BigFermentationBarrelBlockEntity.java
│   │   │   │   │   ├── GrowLightSlabBlockEntity.java
│   │   │   │   │   ├── LargePackagingTableBlockEntity.java
│   │   │   │   │   ├── MediumDryingRackBlockEntity.java
│   │   │   │   │   ├── MediumFermentationBarrelBlockEntity.java
│   │   │   │   │   ├── MediumPackagingTableBlockEntity.java
│   │   │   │   │   ├── SinkBlockEntity.java
│   │   │   │   │   ├── SmallDryingRackBlockEntity.java
│   │   │   │   │   ├── SmallFermentationBarrelBlockEntity.java
│   │   │   │   │   ├── SmallPackagingTableBlockEntity.java
│   │   │   │   │   └── TobaccoBlockEntities.java
│   │   │   │   ├── blocks/
│   │   │   │   │   ├── AbstractDryingRackBlock.java
│   │   │   │   │   ├── AbstractPackagingTableBlock.java
│   │   │   │   │   ├── BigDryingRackBlock.java
│   │   │   │   │   ├── BigFermentationBarrelBlock.java
│   │   │   │   │   ├── GrowLightSlabBlock.java
│   │   │   │   │   ├── LargePackagingTableBlock.java
│   │   │   │   │   ├── MediumDryingRackBlock.java
│   │   │   │   │   ├── MediumFermentationBarrelBlock.java
│   │   │   │   │   ├── MediumPackagingTableBlock.java
│   │   │   │   │   ├── SinkBlock.java
│   │   │   │   │   ├── SmallDryingRackBlock.java
│   │   │   │   │   ├── SmallFermentationBarrelBlock.java
│   │   │   │   │   ├── SmallPackagingTableBlock.java
│   │   │   │   │   ├── TobaccoBlocks.java
│   │   │   │   │   └── TobaccoPlantBlock.java
│   │   │   │   ├── business/
│   │   │   │   │   ├── BusinessMetricsUpdateHandler.java
│   │   │   │   │   ├── DemandLevel.java
│   │   │   │   │   ├── NegotiationEngine.java
│   │   │   │   │   ├── NegotiationScoreCalculator.java
│   │   │   │   │   ├── NegotiationState.java
│   │   │   │   │   ├── NPCAddictionProfile.java
│   │   │   │   │   ├── NPCBusinessMetrics.java
│   │   │   │   │   ├── NPCPurchaseDecision.java
│   │   │   │   │   ├── NPCResponse.java
│   │   │   │   │   ├── PriceCalculator.java
│   │   │   │   │   ├── Purchase.java
│   │   │   │   │   └── TobaccoBusinessConstants.java
│   │   │   │   ├── data/
│   │   │   │   │   └── TobaccoPlantData.java
│   │   │   │   ├── entity/
│   │   │   │   │   └── ModEntities.java
│   │   │   │   ├── events/
│   │   │   │   │   └── TobaccoBottleHandler.java
│   │   │   │   ├── items/
│   │   │   │   │   ├── DriedTobaccoLeafItem.java
│   │   │   │   │   ├── FermentedTobaccoLeafItem.java
│   │   │   │   │   ├── FreshTobaccoLeafItem.java
│   │   │   │   │   ├── PackagingBagItem.java
│   │   │   │   │   ├── PackagingBoxItem.java
│   │   │   │   │   ├── PackagingJarItem.java
│   │   │   │   │   ├── SoilBagItem.java
│   │   │   │   │   ├── TobaccoBottleItem.java
│   │   │   │   │   ├── TobaccoItems.java
│   │   │   │   │   ├── TobaccoSeedItem.java
│   │   │   │   │   └── WateringCanItem.java
│   │   │   │   ├── menu/
│   │   │   │   │   ├── BigDryingRackMenu.java
│   │   │   │   │   ├── BigFermentationBarrelMenu.java
│   │   │   │   │   ├── LargePackagingTableMenu.java
│   │   │   │   │   ├── MediumDryingRackMenu.java
│   │   │   │   │   ├── MediumFermentationBarrelMenu.java
│   │   │   │   │   ├── MediumPackagingTableMenu.java
│   │   │   │   │   ├── ModMenuTypes.java
│   │   │   │   │   ├── SmallDryingRackMenu.java
│   │   │   │   │   ├── SmallFermentationBarrelMenu.java
│   │   │   │   │   ├── SmallPackagingTableMenu.java
│   │   │   │   │   └── TobaccoNegotiationMenu.java
│   │   │   │   ├── network/
│   │   │   │   │   ├── ClientTobaccoScreenHandler.java
│   │   │   │   │   ├── LargePackageRequestPacket.java
│   │   │   │   │   ├── MediumPackageRequestPacket.java
│   │   │   │   │   ├── ModNetworking.java
│   │   │   │   │   ├── NegotiationPacket.java
│   │   │   │   │   ├── NegotiationResponsePacket.java
│   │   │   │   │   ├── OpenTobaccoNegotiationPacket.java
│   │   │   │   │   ├── PurchaseDecisionSyncPacket.java
│   │   │   │   │   ├── ReloadBlockCatalogPacket.java
│   │   │   │   │   ├── ReloadEconomyPricesPacket.java
│   │   │   │   │   └── SmallPackageRequestPacket.java
│   │   │   │   ├── screen/
│   │   │   │   │   ├── BigDryingRackScreen.java
│   │   │   │   │   ├── BigFermentationBarrelScreen.java
│   │   │   │   │   ├── LargePackagingTableScreen.java
│   │   │   │   │   ├── MediumDryingRackScreen.java
│   │   │   │   │   ├── MediumFermentationBarrelScreen.java
│   │   │   │   │   ├── MediumPackagingTableScreen.java
│   │   │   │   │   ├── SmallDryingRackScreen.java
│   │   │   │   │   ├── SmallFermentationBarrelScreen.java
│   │   │   │   │   ├── SmallPackagingTableScreen.java
│   │   │   │   │   └── TobaccoNegotiationScreen.java
│   │   │   │   ├── TobaccoQuality.java
│   │   │   │   └── TobaccoType.java
│   │   │   ├── towing/
│   │   │   │   ├── menu/
│   │   │   │   │   ├── TowingInvoiceMenu.java
│   │   │   │   │   └── TowingMenuTypes.java
│   │   │   │   ├── network/
│   │   │   │   │   ├── ChangeMembershipPacket.java
│   │   │   │   │   ├── PayTowingInvoicePacket.java
│   │   │   │   │   ├── RequestTowingPacket.java
│   │   │   │   │   └── TowingNetworkHandler.java
│   │   │   │   ├── screen/
│   │   │   │   │   └── TowingInvoiceScreen.java
│   │   │   │   ├── MembershipData.java
│   │   │   │   ├── MembershipManager.java
│   │   │   │   ├── MembershipTier.java
│   │   │   │   ├── TowingInvoiceData.java
│   │   │   │   ├── TowingServiceRegistry.java
│   │   │   │   ├── TowingTransaction.java
│   │   │   │   ├── TowingYardManager.java
│   │   │   │   └── TowingYardParkingSpot.java
│   │   │   ├── util/
│   │   │   │   ├── AbstractPersistenceManager.java
│   │   │   │   ├── BackupManager.java
│   │   │   │   ├── CircuitBreaker.java
│   │   │   │   ├── ConfigCache.java
│   │   │   │   ├── EventHelper.java
│   │   │   │   ├── GsonHelper.java
│   │   │   │   ├── HealthCheckManager.java
│   │   │   │   ├── HotReloadableConfig.java
│   │   │   │   ├── IncrementalSaveManager.java
│   │   │   │   ├── InputValidation.java
│   │   │   │   ├── LocaleHelper.java
│   │   │   │   ├── ModConstants.java
│   │   │   │   ├── MoneyFormat.java
│   │   │   │   ├── package-info.java
│   │   │   │   ├── PacketHandler.java
│   │   │   │   ├── PerformanceMonitor.java
│   │   │   │   ├── PersistenceHelper.java
│   │   │   │   ├── RateLimiter.java
│   │   │   │   ├── SaveableWrapper.java
│   │   │   │   ├── ServiceRegistry.java
│   │   │   │   ├── SmokeEmitter.java
│   │   │   │   ├── ThreadPoolManager.java
│   │   │   │   ├── TickThrottler.java
│   │   │   │   ├── UUIDHelper.java
│   │   │   │   ├── VersionChecker.java
│   │   │   │   └── VersionedData.java
│   │   │   ├── utility/
│   │   │   │   ├── commands/
│   │   │   │   │   └── UtilityCommand.java
│   │   │   │   ├── IUtilityConsumer.java
│   │   │   │   ├── PlotUtilityData.java
│   │   │   │   ├── PlotUtilityManager.java
│   │   │   │   ├── UtilityCategory.java
│   │   │   │   ├── UtilityConsumptionData.java
│   │   │   │   ├── UtilityEventHandler.java
│   │   │   │   └── UtilityRegistry.java
│   │   │   ├── vehicle/
│   │   │   │   ├── blocks/
│   │   │   │   │   ├── tileentity/
│   │   │   │   │   │   ├── render/
│   │   │   │   │   │   │   └── TileentitySpecialRendererFuelStation.java
│   │   │   │   │   │   ├── TileEntityBase.java
│   │   │   │   │   │   ├── TileEntityFuelStation.java
│   │   │   │   │   │   └── TileEntityWorkshop.java
│   │   │   │   │   ├── BlockBase.java
│   │   │   │   │   ├── BlockFuelStation.java
│   │   │   │   │   ├── BlockFuelStationTop.java
│   │   │   │   │   ├── BlockOrientableHorizontal.java
│   │   │   │   │   ├── BlockWorkshop.java
│   │   │   │   │   └── ModBlocks.java
│   │   │   │   ├── entity/
│   │   │   │   │   ├── model/
│   │   │   │   │   │   └── GenericVehicleModel.java
│   │   │   │   │   └── vehicle/
│   │   │   │   │       ├── base/
│   │   │   │   │       │   ├── EntityGenericVehicle.java
│   │   │   │   │       │   └── EntityVehicleBase.java
│   │   │   │   │       ├── components/
│   │   │   │   │       │   ├── BatteryComponent.java
│   │   │   │   │       │   ├── DamageComponent.java
│   │   │   │   │       │   ├── FuelComponent.java
│   │   │   │   │       │   ├── InventoryComponent.java
│   │   │   │   │       │   ├── PhysicsComponent.java
│   │   │   │   │       │   ├── SecurityComponent.java
│   │   │   │   │       │   └── VehicleComponent.java
│   │   │   │   │       ├── parts/
│   │   │   │   │       │   ├── Part.java
│   │   │   │   │       │   ├── PartBody.java
│   │   │   │   │       │   ├── PartBumper.java
│   │   │   │   │       │   ├── PartChassisBase.java
│   │   │   │   │       │   ├── PartChromeBumper.java
│   │   │   │   │       │   ├── PartContainer.java
│   │   │   │   │       │   ├── PartEngine.java
│   │   │   │   │       │   ├── PartLicensePlateHolder.java
│   │   │   │   │       │   ├── PartLimousineChassis.java
│   │   │   │   │       │   ├── PartLuxusChassis.java
│   │   │   │   │       │   ├── PartModel.java
│   │   │   │   │       │   ├── PartNormalMotor.java
│   │   │   │   │       │   ├── PartOffroadChassis.java
│   │   │   │   │       │   ├── PartPerformance2Motor.java
│   │   │   │   │       │   ├── PartPerformanceMotor.java
│   │   │   │   │       │   ├── PartRegistry.java
│   │   │   │   │       │   ├── PartSportBumper.java
│   │   │   │   │       │   ├── PartTank.java
│   │   │   │   │       │   ├── PartTankContainer.java
│   │   │   │   │       │   ├── PartTireBase.java
│   │   │   │   │       │   ├── PartTransporterBack.java
│   │   │   │   │       │   ├── PartTruckChassis.java
│   │   │   │   │       │   ├── PartVanChassis.java
│   │   │   │   │       │   ├── TireSeasonType.java
│   │   │   │   │       │   └── TireType.java
│   │   │   │   │       └── VehicleFactory.java
│   │   │   │   ├── events/
│   │   │   │   │   ├── BlockEvents.java
│   │   │   │   │   ├── KeyEvents.java
│   │   │   │   │   ├── PlayerEvents.java
│   │   │   │   │   ├── RenderEvents.java
│   │   │   │   │   ├── SoundEvents.java
│   │   │   │   │   └── VehicleSessionHandler.java
│   │   │   │   ├── fluids/
│   │   │   │   │   └── ModFluids.java
│   │   │   │   ├── fuel/
│   │   │   │   │   ├── FuelBillManager.java
│   │   │   │   │   └── FuelStationRegistry.java
│   │   │   │   ├── gui/
│   │   │   │   │   ├── ContainerBase.java
│   │   │   │   │   ├── ContainerFactoryTileEntity.java
│   │   │   │   │   ├── ContainerFuelStation.java
│   │   │   │   │   ├── ContainerVehicle.java
│   │   │   │   │   ├── ContainerVehicleInventory.java
│   │   │   │   │   ├── ContainerWorkshop.java
│   │   │   │   │   ├── GuiFuelStation.java
│   │   │   │   │   ├── GuiTireChange.java
│   │   │   │   │   ├── GuiVehicle.java
│   │   │   │   │   ├── GuiVehicleInventory.java
│   │   │   │   │   ├── GuiWorkshop.java
│   │   │   │   │   ├── SlotMaintenance.java
│   │   │   │   │   └── TileEntityContainerProvider.java
│   │   │   │   ├── items/
│   │   │   │   │   ├── InternalVehiclePartItem.java
│   │   │   │   │   ├── ItemBattery.java
│   │   │   │   │   ├── ItemCarJack.java
│   │   │   │   │   ├── ItemDieselCanister.java
│   │   │   │   │   ├── ItemKey.java
│   │   │   │   │   ├── ItemRepairKit.java
│   │   │   │   │   ├── ItemSpawnVehicle.java
│   │   │   │   │   ├── ItemVehiclePart.java
│   │   │   │   │   ├── IVehiclePart.java
│   │   │   │   │   ├── ModItems.java
│   │   │   │   │   └── VehicleSpawnTool.java
│   │   │   │   ├── mixins/
│   │   │   │   │   ├── GuiMixin.java
│   │   │   │   │   └── SoundOptionsScreenMixin.java
│   │   │   │   ├── net/
│   │   │   │   │   ├── MessageCenterVehicle.java
│   │   │   │   │   ├── MessageCenterVehicleClient.java
│   │   │   │   │   ├── MessageContainerOperation.java
│   │   │   │   │   ├── MessageControlVehicle.java
│   │   │   │   │   ├── MessageCrash.java
│   │   │   │   │   ├── MessageOpenTireChange.java
│   │   │   │   │   ├── MessageStartFuel.java
│   │   │   │   │   ├── MessageStarting.java
│   │   │   │   │   ├── MessageSyncTileEntity.java
│   │   │   │   │   ├── MessageTireSwap.java
│   │   │   │   │   ├── MessageVehicleGui.java
│   │   │   │   │   ├── MessageVehicleHorn.java
│   │   │   │   │   ├── MessageWorkshopCheckout.java
│   │   │   │   │   ├── MessageWorkshopPayment.java
│   │   │   │   │   ├── MessageWorkshopUpgrade.java
│   │   │   │   │   ├── UpgradeType.java
│   │   │   │   │   └── WorkshopCartItem.java
│   │   │   │   ├── sounds/
│   │   │   │   │   ├── ModSounds.java
│   │   │   │   │   ├── SoundLoopHigh.java
│   │   │   │   │   ├── SoundLoopIdle.java
│   │   │   │   │   ├── SoundLoopStart.java
│   │   │   │   │   ├── SoundLoopStarting.java
│   │   │   │   │   ├── SoundLoopTileentity.java
│   │   │   │   │   └── SoundLoopVehicle.java
│   │   │   │   ├── util/
│   │   │   │   │   ├── SereneSeasonsCompat.java
│   │   │   │   │   ├── UniqueBlockPosList.java
│   │   │   │   │   └── VehicleUtils.java
│   │   │   │   ├── vehicle/
│   │   │   │   │   ├── VehicleOwnershipTracker.java
│   │   │   │   │   ├── VehiclePurchaseHandler.java
│   │   │   │   │   └── VehicleSpawnRegistry.java
│   │   │   │   ├── Main.java
│   │   │   │   ├── MixinConnector.java
│   │   │   │   └── VehicleConstants.java
│   │   │   ├── warehouse/
│   │   │   │   ├── client/
│   │   │   │   │   └── ClientWarehouseNPCCache.java
│   │   │   │   ├── commands/
│   │   │   │   │   └── WarehouseCommand.java
│   │   │   │   ├── menu/
│   │   │   │   │   ├── WarehouseMenu.java
│   │   │   │   │   └── WarehouseMenuTypes.java
│   │   │   │   ├── network/
│   │   │   │   │   ├── packet/
│   │   │   │   │   │   ├── AddItemToSlotPacket.java
│   │   │   │   │   │   ├── AddSellerPacket.java
│   │   │   │   │   │   ├── AutoFillPacket.java
│   │   │   │   │   │   ├── ClearSlotPacket.java
│   │   │   │   │   │   ├── ModifySlotPacket.java
│   │   │   │   │   │   ├── RemoveSellerPacket.java
│   │   │   │   │   │   ├── UpdateSettingsPacket.java
│   │   │   │   │   │   └── UpdateSlotCapacityPacket.java
│   │   │   │   │   └── WarehouseNetworkHandler.java
│   │   │   │   ├── screen/
│   │   │   │   │   └── WarehouseScreen.java
│   │   │   │   ├── ExpenseEntry.java
│   │   │   │   ├── WarehouseBlock.java
│   │   │   │   ├── WarehouseBlockEntity.java
│   │   │   │   ├── WarehouseBlocks.java
│   │   │   │   ├── WarehouseManager.java
│   │   │   │   └── WarehouseSlot.java
│   │   │   ├── weapon/
│   │   │   │   ├── attachment/
│   │   │   │   │   ├── Attachment.java
│   │   │   │   │   ├── BaseAttachmentItem.java
│   │   │   │   │   ├── ScopeAttachment.java
│   │   │   │   │   ├── SilencerAttachment.java
│   │   │   │   │   └── WeaponAttachments.java
│   │   │   │   ├── client/
│   │   │   │   │   └── WeaponClientSetup.java
│   │   │   │   ├── config/
│   │   │   │   │   └── WeaponConfig.java
│   │   │   │   ├── entity/
│   │   │   │   │   ├── ThrownWeaponGrenade.java
│   │   │   │   │   ├── WeaponBulletEntity.java
│   │   │   │   │   └── WeaponEntities.java
│   │   │   │   ├── grenade/
│   │   │   │   │   ├── FlashGrenadeItem.java
│   │   │   │   │   ├── FragGrenadeItem.java
│   │   │   │   │   ├── GrenadeItem.java
│   │   │   │   │   ├── GrenadeType.java
│   │   │   │   │   └── SmokeGrenadeItem.java
│   │   │   │   ├── gun/
│   │   │   │   │   ├── Ak47Item.java
│   │   │   │   │   ├── GunItem.java
│   │   │   │   │   ├── GunProperties.java
│   │   │   │   │   ├── Mp5Item.java
│   │   │   │   │   ├── PistolItem.java
│   │   │   │   │   ├── RevolverItem.java
│   │   │   │   │   ├── ShotgunItem.java
│   │   │   │   │   └── SniperItem.java
│   │   │   │   ├── handler/
│   │   │   │   │   ├── WeaponClientEventHandler.java
│   │   │   │   │   └── WeaponServerEventHandler.java
│   │   │   │   ├── item/
│   │   │   │   │   └── WeaponItems.java
│   │   │   │   ├── melee/
│   │   │   │   │   ├── BaseballBatItem.java
│   │   │   │   │   ├── CombatKnifeItem.java
│   │   │   │   │   ├── MacheteItem.java
│   │   │   │   │   └── MeleeWeaponItem.java
│   │   │   │   ├── network/
│   │   │   │   │   ├── WeaponFirePacket.java
│   │   │   │   │   ├── WeaponPackets.java
│   │   │   │   │   ├── WeaponReloadPacket.java
│   │   │   │   │   ├── WeaponSetAmmoTypePacket.java
│   │   │   │   │   ├── WeaponStartAutoFirePacket.java
│   │   │   │   │   └── WeaponStopAutoFirePacket.java
│   │   │   │   ├── particle/
│   │   │   │   │   └── WeaponParticles.java
│   │   │   │   ├── render/
│   │   │   │   │   └── WeaponBulletRenderer.java
│   │   │   │   ├── sound/
│   │   │   │   │   └── WeaponSounds.java
│   │   │   │   ├── upgrade/
│   │   │   │   │   ├── AutoFireUpgradeItem.java
│   │   │   │   │   ├── BaseFireModeUpgradeItem.java
│   │   │   │   │   ├── BurstFireUpgradeItem.java
│   │   │   │   │   ├── FireModeUpgradeType.java
│   │   │   │   │   └── SingleFireUpgradeItem.java
│   │   │   │   └── util/
│   │   │   │       └── WeaponNBT.java
│   │   │   ├── wine/
│   │   │   │   ├── blockentity/
│   │   │   │   │   ├── AbstractAgingBarrelBlockEntity.java
│   │   │   │   │   ├── AbstractFermentationTankBlockEntity.java
│   │   │   │   │   ├── AbstractWinePressBlockEntity.java
│   │   │   │   │   ├── CrushingStationBlockEntity.java
│   │   │   │   │   ├── LargeAgingBarrelBlockEntity.java
│   │   │   │   │   ├── LargeFermentationTankBlockEntity.java
│   │   │   │   │   ├── LargeWinePressBlockEntity.java
│   │   │   │   │   ├── MediumAgingBarrelBlockEntity.java
│   │   │   │   │   ├── MediumFermentationTankBlockEntity.java
│   │   │   │   │   ├── MediumWinePressBlockEntity.java
│   │   │   │   │   ├── SmallAgingBarrelBlockEntity.java
│   │   │   │   │   ├── SmallFermentationTankBlockEntity.java
│   │   │   │   │   ├── SmallWinePressBlockEntity.java
│   │   │   │   │   ├── WineBlockEntities.java
│   │   │   │   │   └── WineBottlingStationBlockEntity.java
│   │   │   │   ├── blocks/
│   │   │   │   │   ├── CrushingStationBlock.java
│   │   │   │   │   ├── GrapevineBlock.java
│   │   │   │   │   ├── LargeAgingBarrelBlock.java
│   │   │   │   │   ├── LargeFermentationTankBlock.java
│   │   │   │   │   ├── LargeWinePressBlock.java
│   │   │   │   │   ├── MediumAgingBarrelBlock.java
│   │   │   │   │   ├── MediumFermentationTankBlock.java
│   │   │   │   │   ├── MediumWinePressBlock.java
│   │   │   │   │   ├── SmallAgingBarrelBlock.java
│   │   │   │   │   ├── SmallFermentationTankBlock.java
│   │   │   │   │   ├── SmallWinePressBlock.java
│   │   │   │   │   ├── WineBlocks.java
│   │   │   │   │   └── WineBottlingStationBlock.java
│   │   │   │   ├── data/
│   │   │   │   │   └── GrapePlantData.java
│   │   │   │   ├── items/
│   │   │   │   │   ├── GrapeItem.java
│   │   │   │   │   ├── GrapeSeedlingItem.java
│   │   │   │   │   ├── WineBottleItem.java
│   │   │   │   │   ├── WineGlassItem.java
│   │   │   │   │   └── WineItems.java
│   │   │   │   ├── menu/
│   │   │   │   │   ├── CrushingStationMenu.java
│   │   │   │   │   ├── LargeAgingBarrelMenu.java
│   │   │   │   │   ├── LargeFermentationTankMenu.java
│   │   │   │   │   ├── LargeWinePressMenu.java
│   │   │   │   │   ├── MediumAgingBarrelMenu.java
│   │   │   │   │   ├── MediumFermentationTankMenu.java
│   │   │   │   │   ├── MediumWinePressMenu.java
│   │   │   │   │   ├── SmallAgingBarrelMenu.java
│   │   │   │   │   ├── SmallFermentationTankMenu.java
│   │   │   │   │   ├── SmallWinePressMenu.java
│   │   │   │   │   ├── WineBottlingStationMenu.java
│   │   │   │   │   └── WineMenuTypes.java
│   │   │   │   ├── network/
│   │   │   │   │   ├── ProcessingMethodPacket.java
│   │   │   │   │   └── WineNetworking.java
│   │   │   │   ├── screen/
│   │   │   │   │   ├── CrushingStationScreen.java
│   │   │   │   │   ├── LargeAgingBarrelScreen.java
│   │   │   │   │   ├── LargeFermentationTankScreen.java
│   │   │   │   │   ├── LargeWinePressScreen.java
│   │   │   │   │   ├── MediumAgingBarrelScreen.java
│   │   │   │   │   ├── MediumFermentationTankScreen.java
│   │   │   │   │   ├── MediumWinePressScreen.java
│   │   │   │   │   ├── SmallAgingBarrelScreen.java
│   │   │   │   │   ├── SmallFermentationTankScreen.java
│   │   │   │   │   ├── SmallWinePressScreen.java
│   │   │   │   │   └── WineBottlingStationScreen.java
│   │   │   │   ├── WineAgeLevel.java
│   │   │   │   ├── WineProcessingMethod.java
│   │   │   │   ├── WineQuality.java
│   │   │   │   └── WineType.java
│   │   │   ├── ModCreativeTabs.java
│   │   │   ├── package-info.java
│   │   │   └── ScheduleMC.java
│   │   └── resources/
│   │       ├── assets/schedulemc/
│   │       │   ├── blockstates  (167 files)
│   │       │   ├── lang  (2 files)
│   │       │   ├── mapview  (7 files)
│   │       │   ├── models  (870 files)
│   │       │   ├── particles  (3 files)
│   │       │   ├── skins  (2 files)
│   │       │   ├── sounds  (30 files)
│   │       │   ├── sounds.json
│   │       │   └── textures  (766 files)
│   │       ├── data/
│   │       │   └── schedulemc  (7 files)
│   │       ├── META-INF/
│   │       │   └── mods.toml
│   │       ├── log4j2.xml
│   │       ├── pack.mcmeta
│   │       ├── schedulemc-server.toml
│   │       └── schedulemc.mixins.json
│   └── test/
│       ├── java/de/rolandsw/schedulemc/
│       │   ├── commands/
│       │   │   └── CommandExecutorTest.java
│       │   ├── economy/
│       │   │   ├── EconomyAPIExtendedTest.java
│       │   │   ├── EconomyManagerTest.java
│       │   │   ├── LoanManagerTest.java
│       │   │   ├── MemoryCleanupManagerTest.java
│       │   │   ├── OverdraftManagerTest.java
│       │   │   ├── SavingsAccountTest.java
│       │   │   ├── TaxManagerTest.java
│       │   │   ├── TransactionHistoryTest.java
│       │   │   └── WalletManagerTest.java
│       │   ├── gang/
│       │   │   ├── GangLevelRequirementsTest.java
│       │   │   ├── GangMissionTest.java
│       │   │   └── GangReputationTest.java
│       │   ├── integration/
│       │   │   ├── EconomyIntegrationTest.java
│       │   │   ├── NPCIntegrationTest.java
│       │   │   └── ProductionChainIntegrationTest.java
│       │   ├── mapview/
│       │   │   └── RoadGraphTest.java
│       │   ├── mission/
│       │   │   └── PlayerMissionTest.java
│       │   ├── npc/
│       │   │   ├── crime/
│       │   │   │   └── CrimeManagerTest.java
│       │   │   ├── life/core/
│       │   │   │   ├── NPCEmotionsTest.java
│       │   │   │   └── NPCNeedsTest.java
│       │   │   └── QuestTemplateTest.java
│       │   ├── production/
│       │   │   ├── nbt/
│       │   │   │   └── PlantSerializerTest.java
│       │   │   ├── GenericProductionSystemTest.java
│       │   │   ├── GenericQualityLookupTest.java
│       │   │   └── ProductionSizeTest.java
│       │   ├── region/
│       │   │   ├── PlotManagerTest.java
│       │   │   └── PlotSpatialIndexTest.java
│       │   ├── test/
│       │   │   ├── MinecraftTestBootstrap.java
│       │   │   └── TestEnvironment.java
│       │   ├── tobacco/
│       │   │   └── TobaccoQualityTest.java
│       │   ├── util/
│       │   │   ├── AbstractPersistenceManagerTest.java
│       │   │   ├── EventHelperTest.java
│       │   │   ├── InputValidationTest.java
│       │   │   └── PacketHandlerTest.java
│       │   ├── vehicle/
│       │   │   ├── FuelBillManagerTest.java
│       │   │   ├── TireTypeTest.java
│       │   │   ├── VehicleConstantsTest.java
│       │   │   ├── VehicleOilTest.java
│       │   │   └── VehicleOwnershipTrackerTest.java
│       │   └── warehouse/
│       │       └── WarehouseSlotTest.java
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

---

## Dokumentationsstatus

- Zuletzt gegen den aktuellen Repository-Stand abgeglichen am **2026-12-04**.
- Diese Datei wurde im Rahmen der Vollständigkeits-Aktualisierung überarbeitet.
- Referenz für Live-Metriken: `docs/REPO_METRICS.md` (neu generiert).
