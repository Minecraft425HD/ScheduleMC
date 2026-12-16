# Dead-Code-Analyse (2026-12-11)

Statische, skriptgestützte Analyse über alle 1592 Java-Dateien (`src/main` + `src/test`). **Kandidatenliste, nicht automatisch löschen** – Reflection, Gson, Forge-Registrierung und dynamisch gebaute Namen werden nicht erkannt. Nach jedem Löschen kompilieren.

## 1. Tote Klassen (keine Referenz aus lebendem Code) – 49 Dateien

Methode: paketbewusste Referenzauflösung (Import / gleiches Paket / Wildcard / FQN), iterativ: Klassen, die nur von toten Klassen referenziert werden, gelten ebenfalls als tot. `@EventBusSubscriber`/`@Mod`/`@Mixin`-Klassen gelten als lebendig.

| Datei | Zeilen | Hinweis |
|---|---|---|
| `cheese/items/MilkBucketItem.java` | 10 |  |
| `coffee/CoffeeProcessingMethod.java` | 42 |  |
| `economy/BatchTransactionManager.java` | 319 |  |
| `economy/WarehouseMarketBridge.java` | 264 |  |
| `economy/WarehouseStockLevel.java` | 56 |  |
| `gui/PlotMenuGUI.java` | 203 |  |
| `mapview/data/cache/ComparisonRegionCache.java` | 245 |  |
| `mapview/entityrender/EntityVariantData.java` | 13 |  |
| `mapview/entityrender/EntityVariantDataFactory.java` | 12 |  |
| `mapview/entityrender/variants/DefaultEntityVariantData.java` | 59 |  |
| `mapview/entityrender/variants/DefaultEntityVariantDataFactory.java` | 49 |  |
| `mapview/entityrender/variants/HorseVariantDataFactory.java` | 42 |  |
| `mapview/entityrender/variants/TropicalFishVariantDataFactory.java` | 12 |  |
| `mapview/integration/forge/forge/ForgeModApiBridge.java` | 11 |  |
| `mapview/presentation/component/OptionSlider.java` | 33 |  |
| `mapview/presentation/component/TextButton.java` | 75 |  |
| `mapview/util/AllocatedTexture.java` | 13 |  |
| `mapview/util/FloatBlitRenderState.java` | 56 |  |
| `mapview/util/FourColoredRectangleRenderState.java` | 53 |  |
| `messaging/NPCMessageTemplates.java` | 60 |  |
| `npc/crime/CrimeRecordCommand.java` | 127 |  |
| `npc/life/companion/CompanionBehavior.java` | 393 |  |
| `npc/life/economy/NegotiationSystem.java` | 320 |  |
| `npc/life/economy/PriceModifier.java` | 193 |  |
| `npc/life/quest/RedemptionQuestManager.java` | 193 |  |
| `npc/life/witness/BriberySystem.java` | 312 |  |
| `npc/network/WantedListSyncPacket.java` | 84 |  |
| `npc/pathfinding/NPCNodeEvaluator.java` | 80 |  |
| `production/blockentity/AbstractProcessingBlockEntity.java` | 271 |  |
| `production/blockentity/UnifiedProcessingBlockEntity.java` | 510 |  |
| `production/blocks/AbstractPlantBlock.java` | 188 |  |
| `production/blocks/AbstractProcessingBlock.java` | 67 |  |
| `production/config/ProductionConfig.java` | 315 | TEST-ONLY:GenericProductionSystemTest.java |
| `production/config/ProductionRegistry.java` | 489 | TEST-ONLY:GenericProductionSystemTest.java |
| `production/core/GenericPlantData.java` | 271 | TEST-ONLY:GenericProductionSystemTest.java |
| `production/core/GenericQuality.java` | 354 | TEST-ONLY:GenericProductionSystemTest.java,GenericQualityLookupTest.java |
| `production/core/ProductionStage.java` | 34 |  |
| `production/events/ProductionEventManager.java` | 362 |  |
| `region/PlotChunkCache.java` | 345 |  |
| `util/CircuitBreaker.java` | 295 |  |
| `util/HotReloadableConfig.java` | 306 |  |
| `util/LocaleHelper.java` | 52 |  |
| `util/PerformanceMonitor.java` | 201 |  |
| `util/ServiceRegistry.java` | 195 |  |
| `util/TickThrottler.java` | 46 |  |
| `util/VersionedData.java` | 142 |  |
| `vehicle/util/UniqueBlockPosList.java` | 30 |  |

Summe: ca. **8232 Zeilen**.

### Gruppen
- **Generisches Production-System** (`production/config/*`, `production/core/Generic*`, `ProductionStage`, `blockentity/AbstractProcessing*`, `UnifiedProcessingBlockEntity`, `blocks/AbstractPlant*`, `AbstractProcessingBlock`, `events/ProductionEventManager`): nur von Tests (`GenericProductionSystemTest`, `GenericQualityLookupTest`) genutzt. Entweder fertig verdrahten oder samt Tests entfernen.
- **NPC-Life-Subsysteme** (`CompanionBehavior`, `DialogueConsequenceSystem`, `NegotiationSystem`, `PriceModifier`, `RedemptionQuestManager`, `NPCSocialInteractionManager`, `BriberySystem`, `NPCNodeEvaluator`): ~2.200 Zeilen ohne Aufrufer.
- **MapView-Reste**: `EntityVariantData*`, `*VariantDataFactory`, `OptionSlider`, `TextButton`, `ComparisonRegionCache`, `AllocatedTexture`, `FloatBlitRenderState`, `FourColoredRectangleRenderState`, `ForgeModApiBridge`.
- **Util-Infrastruktur** (`CircuitBreaker`, `HotReloadableConfig`, `PerformanceMonitor`, `ServiceRegistry`, `TickThrottler`, `VersionedData`, `LocaleHelper`) – in `docs/` beschrieben, aber nie benutzt.
- **Economy/Region/GUI**: `BatchTransactionManager`, `WarehouseMarketBridge`, `WarehouseStockLevel`, `PlotChunkCache`, `PlotMenuGUI`, `WantedListSyncPacket`, `CrimeRecordCommand` (Befehl wird nirgends registriert), `NPCMessageTemplates`, `CoffeeProcessingMethod`, `MilkBucketItem`, `UniqueBlockPosList`.

Hinweis: `ProcessingMethodPacket`, `BottlingStation*` und `ModItems` existieren mehrfach in verschiedenen Paketen und sind **lebendig** (frühere Namensabgleiche meldeten sie fälschlich).

## 2. Ungenutzte private Member (nur Deklaration) – 55

| Datei | Member | Art |
|---|---|---|
| `warehouse/screen/WarehouseScreen.java` | `slotCapacityInput` | field |
| `warehouse/screen/WarehouseScreen.java` | `deliveryIntervalInput` | field |
| `warehouse/screen/WarehouseScreen.java` | `ITEM_SELECTION_VISIBLE_ROWS` | field |
| `economy/RecurringPaymentEventHandler.java` | `LOGGER` | field |
| `economy/items/CashItem.java` | `LOGGER` | field |
| `npc/client/screen/ShopEditorScreen.java` | `TEXTURE` | field |
| `npc/client/screen/StealingScreen.java` | `TEXTURE` | field |
| `npc/client/screen/MerchantShopScreen.java` | `C_BTN_BUY` | field |
| `npc/client/screen/MerchantShopScreen.java` | `C_BTN_BUY_HOV` | field |
| `npc/client/screen/MerchantShopScreen.java` | `C_BTN_BUY_DIS` | field |
| `production/nbt/GrapePlantSerializer.java` | `LOGGER` | field |
| `client/TobaccoPotHudOverlay.java` | `SEGMENT_WIDTH` | field |
| `client/gui/config/UtilityBlockListConfigScreen.java` | `ROW_HEIGHT` | field |
| `client/gui/config/UtilityBlockListConfigScreen.java` | `LIST_BOTTOM_PADDING` | field |
| `client/gui/config/PlotBlockRestrictionConfigScreen.java` | `replaceCurrentToken` | method |
| `client/screen/SmartphoneScreen.java` | `BORDER_SIZE` | field |
| `client/screen/SmartphoneScreen.java` | `MARGIN_BOTTOM` | field |
| `client/screen/SmartphoneScreen.java` | `CLOSE_ICON` | field |
| `client/screen/apps/BankAppScreen.java` | `BORDER_SIZE` | field |
| `client/screen/apps/BankAppScreen.java` | `MARGIN_BOTTOM` | field |
| `client/screen/apps/MessagesAppScreen.java` | `BORDER_SIZE` | field |
| `client/screen/apps/MessagesAppScreen.java` | `MARGIN_BOTTOM` | field |
| `client/screen/apps/ProductsAppScreen.java` | `BORDER_SIZE` | field |
| `client/screen/apps/ProductsAppScreen.java` | `MARGIN_BOTTOM` | field |
| `client/screen/apps/PlotAppScreen.java` | `BORDER_SIZE` | field |
| `client/screen/apps/PlotAppScreen.java` | `MARGIN_BOTTOM` | field |
| `client/screen/apps/SettingsAppScreen.java` | `BORDER_SIZE` | field |
| `client/screen/apps/SettingsAppScreen.java` | `MARGIN_BOTTOM` | field |
| `client/screen/apps/AchievementAppScreen.java` | `BORDER_SIZE` | field |
| `client/screen/apps/AchievementAppScreen.java` | `MARGIN_BOTTOM` | field |
| `client/screen/apps/DealerAppScreen.java` | `BORDER_SIZE` | field |
| `client/screen/apps/DealerAppScreen.java` | `MARGIN_BOTTOM` | field |
| `client/screen/apps/ScenarioEditorScreen.java` | `MISSION_TYPES` | field |
| `client/screen/apps/OrderAppScreen.java` | `BORDER_SIZE` | field |
| `client/screen/apps/OrderAppScreen.java` | `MARGIN_BOTTOM` | field |
| `client/screen/apps/ContactsAppScreen.java` | `BORDER_SIZE` | field |
| `client/screen/apps/ContactsAppScreen.java` | `MARGIN_BOTTOM` | field |
| `client/screen/apps/CrimeStatsAppScreen.java` | `BORDER_SIZE` | field |
| `client/screen/apps/CrimeStatsAppScreen.java` | `MARGIN_BOTTOM` | field |
| `client/screen/apps/ProducerLevelAppScreen.java` | `LOGGER` | field |
| `mapview/presentation/renderer/MapLightingState.java` | `lastLightmapValues` | field |
| `commands/PlotCommand.java` | `buyPlot` | method |
| `commands/PlotCommand.java` | `buyPlotById` | method |
| `commands/PlotCommand.java` | `listPlots` | method |
| `commands/PlotCommand.java` | `setPlotDescription` | method |
| `commands/PlotCommand.java` | `listTrusted` | method |
| `commands/PlotCommand.java` | `sellPlot` | method |
| `commands/PlotCommand.java` | `unsellPlot` | method |
| `commands/PlotCommand.java` | `transferPlot` | method |
| `commands/PlotCommand.java` | `abandonPlot` | method |
| `commands/PlotCommand.java` | `cancelRent` | method |
| `commands/PlotCommand.java` | `rentPlot` | method |
| `commands/PlotCommand.java` | `rentPlotById` | method |
| `commands/PlotCommand.java` | `extendRent` | method |
| `market/DynamicMarketManager.java` | `getItemDisplayName` | method |

Besonders auffällig: 13 private Command-Handler in `commands/PlotCommand.java` (`buyPlot`, `sellPlot`, `rentPlot`, …) – dort ist offenbar eine Registrierung entfallen; prüfen ob Befehle fehlen oder die Methoden obsolet sind. Außerdem `BORDER_SIZE`/`MARGIN_BOTTOM` in allen Smartphone-App-Screens (Copy-Paste-Konstanten).

## 3. Ungenutzte Imports – 404 in 221 Dateien

Top-Dateien:

- `mapview/presentation/renderer/MapViewRenderer.java`: 15
- `production/blockentity/PlantPotBlockEntity.java`: 11
- `warehouse/screen/WarehouseScreen.java`: 8
- `mapview/presentation/screen/WorldMapScreen.java`: 8
- `tobacco/blocks/TobaccoPlantBlock.java`: 7
- `npc/commands/NPCCommand.java`: 6
- `mapview/data/persistence/AsyncPersistenceManager.java`: 6
- `vehicle/Main.java`: 5
- `npc/life/dialogue/DialogueManager.java`: 4
- `npc/life/quest/QuestManager.java`: 4
- `npc/life/world/WorldEventManager.java`: 4
- `npc/life/economy/DynamicPriceManager.java`: 4
- `npc/life/behavior/StandardActions.java`: 4
- `cannabis/blocks/TrimStationBlock.java`: 4
- `cannabis/blocks/OilExtractorBlock.java`: 4

Vollständig per Formatter/IDE „Optimize Imports“ bereinigbar.

## 4. Öffentliche Methoden, deren Name im gesamten Repo nur einmal vorkommt – 854

Niedrige Konfidenz (Getter für Gson/Reflection/API-Vollständigkeit möglich). Verteilung nach Paket:

- `npc`: 324
- `mapview`: 125
- `economy`: 87
- `tobacco`: 47
- `region`: 32
- `util`: 24
- `vehicle`: 20
- `towing`: 19
- `gang`: 15
- `market`: 12
- `beer`: 10
- `coffee`: 9
- `managers`: 9
- `events`: 9
- `chocolate`: 9

Dateien mit den meisten Kandidaten:

- `mapview/util/EasingUtils.java` (23): easeInSine, easeOutSine, easeInOutSine, easeInQuad, easeOutQuad, easeInOutQuad, easeInCubic, easeOutCubic …
- `npc/life/core/NPCMemory.java` (16): getTotalInteractions, getPositiveInteractions, getNegativeInteractions, getTotalTradeValue, getHighlights, getTotalTradeVolume, getCrimeCount, getHelpCount …
- `npc/life/dialogue/DialogueCondition.java` (15): npcIsHappy, npcIsAngry, npcIsFearful, npcIsSuspicious, playerDoesNotHaveTag, factionStandingAtLeast, npcCourageAtLeast, npcHonestyAtLeast …
- `npc/life/NPCLifeSystemIntegration.java` (14): getFactionManager, getRumorNetwork, getInteractionManager, getWitnessManager, getPriceManager, getDialogueManager, getCompanionManager, getWorldEventManager …
- `economy/GlobalEconomyTracker.java` (12): getTotalMoneySupply, getInflationRate, getAveragePlayerWealth, getDailyTransactionVolume, getTotalTransactionVolume, getActivePlayerCount, getCategorySalesVolume, getCategoryPurchaseVolume …
- `tobacco/business/NegotiationState.java` (12): nextRound, calculatePriceZone, completeDeal, setNPCResponse, canContinue, isLastRound, hasEnded, getHeat …
- `region/PlotRegion.java` (12): setPublic, setPlotId, removeRating, getCreationTime, setCreationTime, getLastVisited, setLastVisited, getVisitCount …
- `npc/life/dialogue/DialogueOption.java` (11): enabledWhen, addActions, getProcessedText, getProcessedDisabledReason, getProcessedTooltip, getVisibilityCondition, getEnabledCondition, getDisabledReason …
- `mapview/textures/TextureAtlas.java` (11): stitchNew, getIconAt, getAtlasSpriteIncludingYetToBeStitched, registerIconForResource, registerEmptyIcon, getMissingImage, getFailedImage, registerFailedIcon …
- `npc/bank/StockTradingTracker.java` (10): getTotalProfit, getTotalLoss, getTotalTrades, getProfitableTrades, getLosingTrades, getTotalTaxPaid, getTaxFreeTrades, getNetProfit …
- `towing/TowingYardManager.java` (9): removeParkingSpot, getSpotsAtYard, countTotalSpots, getPlayerVehicles, getSpot, getTowingCount, getAverageRevenue, cleanupOldTransactions …
- `events/ModEvents.java` (9): getOldBalance, getNewBalance, getDelta, getPreviousOwner, getNewOwner, getOldLevel, getNewLevel, isIncreased …
- `npc/life/dialogue/DialogueTree.java` (9): setStartNode, addTags, getNode, hasNode, getNodeIds, getStartNodeId, getStartCondition, getTags …
- `npc/life/behavior/NPCBehaviorEngine.java` (9): unregisterAction, forceState, resetToIdle, getActionHistory, getCurrentAction, isInEmergency, getEmergencyTicksRemaining, getLastInteractingPlayer …
- `mapview/util/ImageHelper.java` (9): validateImage, createNativeImageFromIdentifier, addCharacter, eraseArea, flipHorizontal, into128, intoSquare, trimCentered …
- `npc/data/NPCData.java` (8): setNpcType, setMerchantCategory, setMissionIds, getDialogEntries, getCurrentDialog, getResponse, setResponse, setLookAtPlayer
- `npc/life/economy/DynamicPriceManager.java` (8): setCategoryCondition, resetCategoryCondition, removeTemporaryModifier, calculatePriceWithNPC, triggerMarketCrisis, triggerSurplus, triggerShortage, getMarketReport
- `npc/life/witness/CrimeEventHandler.java` (8): registerTheft, registerRobbery, registerDrugUse, registerDrugDealing, registerVandalism, registerTrespassing, registerFraud, registerEvadingPolice
- `mapview/MapViewConstants.java` (8): isSystemMacOS, isFabulousGraphicsOrBetter, onChat, onSendChatMessage, moveScoreboard, getEvents, setModApiBride, getModApiBridge
- `region/PlotManager.java` (8): hasPlot, getAvailablePlots, getPlotsForSale, getPlotsForRent, getTopRatedPlots, removePlotAt, getTotalPlotVolume, resetCacheStatistics
- `market/DynamicMarketManager.java` (8): setBasePrice, unregisterItem, onItemSoldToNPC, onItemBoughtFromNPC, setSupplyDemandFactor, setMinPriceMultiplier, setMaxPriceMultiplier, setDecayRates
- `util/IncrementalSaveManager.java` (7): forceSaveAll, setSaveInterval, setBatchSize, getTotalSaves, getIncrementalSaves, getFullSaves, getCurrentlySaving
- `economy/CreditScore.java` (7): getTotalLoansCompleted, getTotalLoansDefaulted, getMissedPayments, getOnTimePayments, getFirstLoginDay, getTotalAmountRepaid, getAverageBalance
- `tobacco/business/NPCPurchaseDecision.java` (7): getMoodScore, getDemandScore, getReputationScore, getSatisfactionScore, getDealHistoryScore, getTimeScore, getRandomBonus
- `npc/personality/NPCRelationshipManager.java` (7): getNPCRelationships, removeRelationship, removePlayerRelationships, removeNPCRelationships, getTotalRelationships, getTopFriendlyRelationships, getTopHostileRelationships
- `npc/entity/CustomNPCEntity.java` (7): setPersonality, getComponents, setLifeSystemEnabled, getEmotionIntensity, setMissionVulnerable, isMissionVulnerable, getCaptiveFollower
- `npc/life/dialogue/DialogueNode.java` (7): addOptions, speaker, getConditionalTexts, getEntryActions, getEntryCondition, getAutoNextDelay, getImageId
- `npc/life/dialogue/DialogueAction.java` (7): makeHappy, makeAngry, makeSuspicious, makeFearful, giveTempDiscount, jumpToNode, trackMissionEvent
- `npc/life/social/RumorNetwork.java` (7): removeNetwork, getRumorsOfType, calculateReputationFromRumors, getRumorsKnownByNPC, hasNegativeRumors, hasCrimeRumors, getMostSevereRumor
- `npc/life/social/Rumor.java` (7): recordSpread, getDaysRemaining, getExpirationDay, setExpirationDay, getSourceNPC, getSpreadCount, getCredibility

## 5. Ressourcen
- **Texturen:** 27 von 779 PNGs sind nirgends namentlich referenziert (Liste unten). Die `vehicle_*_<farbe>.png` werden evtl. dynamisch zusammengesetzt – dann nicht tot.
- **Lang-Keys:** 3839 von 7283 Keys kommen nicht wörtlich im Code vor; die meisten (`item.schedulemc.*`, `block.*`) werden aus Registry-Namen abgeleitet. Nicht belastbar ohne Laufzeitprüfung; `command.plot.*`, `config.label.*`, `gui.npc.*` wären die ersten Kandidaten.

Unreferenzierte Texturen:

- `textures/gui/gui_generator.png`
- `textures/item/spaetburgunder_grapes.png`
- `textures/item/mdma_kristall.png`
- `textures/item/fresh_peruanisch_coca_leaf.png`
- `textures/item/indisch_poppy_pod.png`
- `textures/item/fresh_kolumbianisch_coca_leaf.png`
- `textures/item/fermentations_tank.png`
- `textures/item/lsd_loesung.png`
- `textures/item/tuerkisch_poppy_pod.png`
- `textures/item/fresh_bolivianisch_coca_leaf.png`
- `textures/item/New Piskel.png`
- `textures/entity/vehicle_transporter_red.png`
- `textures/entity/vehicle_big_wood_black.png`
- `textures/entity/vehicle_transporter_black.png`
- `textures/entity/vehicle_suv_red.png`
- `textures/entity/vehicle_suv_yellow.png`
- `textures/entity/vehicle_suv_blue.png`
- `textures/entity/vehicle_transporter_yellow.png`
- `textures/entity/vehicle_sport_black.png`
- `textures/entity/vehicle_big_wood_red.png`
- `textures/entity/vehicle_big_wood_yellow.png`
- `textures/entity/vehicle_sport_blue.png`
- `textures/entity/vehicle_sport_red.png`
- `textures/entity/vehicle_sport_yellow.png`
- `textures/entity/vehicle_suv_black.png`
- `textures/entity/vehicle_big_wood_blue.png`
- `textures/entity/vehicle_transporter_blue.png`

---

## 6. Status / Nachlauf (Stand 2026-12-11)

**Erledigt**
- 414 ungenutzte Imports entfernt (Commit `1ffa9d1`), Build + Tests grün.
- 13 nicht registrierte `PlotCommand`-Handler + 2 verwaiste Helfer entfernt (Commit `bcfd553`), Build + Tests grün. Die Befehle `/plot buy|sell|unsell|rent|extend|cancelrent|transfer|abandon|list|trusted|description` sind seitdem nicht mehr im Code.

**Nachlauf (offen): verwaiste Lang-Keys aus `PlotCommand`** – 36 Keys in `en_us.json` und `de_de.json` werden nach dem Löschen nirgends mehr wörtlich referenziert und können entfernt werden (vorher prüfen, ob Keys dynamisch zusammengesetzt werden):

- `command.plot.abandon.error`
- `command.plot.abandon.success`
- `command.plot.buy.already_owned`
- `command.plot.buy.error`
- `command.plot.buy.error_id`
- `command.plot.buy.not_enough_money`
- `command.plot.buy.success`
- `command.plot.description.error`
- `command.plot.description.success`
- `command.plot.list.blocks`
- `command.plot.list.for_sale`
- `command.plot.list.free`
- `command.plot.list.header`
- `command.plot.list.none`
- `command.plot.list.occupied`
- `command.plot.not_found`
- `command.plot.rentcancel.error`
- `command.plot.rentcancel.success`
- `command.plot.rentextend.error`
- `command.plot.rentextend.not_enough_money`
- `command.plot.rentextend.not_renting`
- `command.plot.rentextend.success`
- `command.plot.rentplot.error`
- `command.plot.rentplot.error_id`
- `command.plot.rentplot.not_available`
- `command.plot.rentplot.not_enough_money`
- `command.plot.rentplot.success`
- `command.plot.sell.error`
- `command.plot.sell.success`
- `command.plot.transfer.error`
- `command.plot.transfer.success`
- `command.plot.trustlist.error`
- `command.plot.trustlist.header`
- `command.plot.trustlist.none`
- `command.plot.unsell.error`
- `command.plot.unsell.success`

## 7. Bewertung Gruppe 2 – brauchen wir die Klassen? Wären sie integriert nützlich?

| Klasse | Bewertung | Begründung |
|---|---|---|
| `LocaleHelper` | **löschen** | Widerspricht der Sprachkonvention (`selectLocalized(locale, textDE, textEN)` = hartkodierte DE/EN-Strings). Ersatz existiert: `ServerLang`, `PlayerLanguage`, Lang-Keys. |
| `TickThrottler` | **löschen** | Es gibt ~60 Stellen mit einfachem Modulo-Muster (`tick % N == 0`), die ohne Objekt auskommen. Der Throttler hält pro Instanz einen Zähler – kein Vorteil, nur ein Zusatzobjekt. |
| `VersionedData` | **löschen** | Zweck ist Migration alter Spielstände. CLAUDE.md: „Keine Rückwärtskompatibilität nötig“. Persistenz läuft über `AbstractPersistenceManager` (47 Nutzer). |
| `ServiceRegistry` | **löschen** | Überschneidung mit `WorldLifecycle` (zentraler Reset aller Manager); 54 Singletons per `getInstance`. Eine zweite Registry würde nur eine parallele Wahrheit erzeugen. |
| `HotReloadableConfig` | **löschen** | Konfiguration läuft über Forge-`ForgeConfigSpec` (`ServerConfig`, `TobaccoConfig`, `WeaponConfig`) mit `ConfigCache`. Ein eigener WatchService-Thread bringt Risiko ohne Gewinn. |
| `CircuitBreaker` | **löschen (oder bewusst zurückstellen)** | Schützt vor ausfallenden externen Systemen. ScheduleMC hat keine (alles In-Process); `HealthCheckManager` deckt die Überwachung ab. |
| `PerformanceMonitor` | **einzige mit Potenzial** | Es gibt ~190 verstreute `System.nanoTime()`-Messungen (z. B. `IncrementalSaveManager`) und keinen Admin-Befehl dafür. Integriert (Save-Dauer, Tick-Hotspots, Perf-Befehl) wäre es nützlich. Nur behalten, wenn dieser Befehl gebaut wird – sonst löschen. |
| `ForgeModApiBridge` (+ `ModApiBridge`, `MapViewConstants.get/setModApiBridge`) | **löschen (3 Teile)** | Die Bridge wird nirgends gesetzt, `getModApiBridge()` wird nirgends gelesen. Das gesamte Feature ist doppelt tot. |
| `entityrender/*` (`EntityVariantData*`, `Default*`, `Horse*`, `TropicalFish*`) | **löschen** | VoxelMap-Port für Mob-Icons im Radar. MapView hat keinen Radar und keinen Aufrufer. Integration wäre ein neues Feature, kein Wiederanschluss. |
| `OptionSlider`, `TextButton` | **löschen** | `OptionButton`/`PopupButton` werden genutzt; diese beiden nirgends. |
| `ComparisonRegionCache` | **löschen** | Nur `RegionCache` wird vom WorldMap benutzt; der Vergleichs-Cache wird nicht gebraucht. |
| `AllocatedTexture`, `FloatBlitRenderState`, `FourColoredRectangleRenderState` | **löschen** | Leere bzw. ungenutzte Render-Hüllen aus dem Port (`AllocatedTexture` hat leeren Konstruktor und leeres `load`). |

**Zusammenfassung:** Nur `PerformanceMonitor` ist als Integration sinnvoll. `ARCHITECTURE.md` und `DEVELOPER_GUIDE.md` beschreiben `TickThrottler`, `VersionedData`, `PerformanceMonitor` als „Used by …“, obwohl nichts sie nutzt – diese Doku-Abschnitte müssen beim Löschen mit korrigiert werden.

## 8. Umsetzung Gruppe 2 (Stand 2026-12-11)

- **Gelöscht:** `LocaleHelper`, `TickThrottler`, `VersionedData`, `ServiceRegistry`, `HotReloadableConfig`, `CircuitBreaker`, `ModApiBridge` + `ForgeModApiBridge` + Getter/Setter in `MapViewConstants`, `mapview/entityrender/*`, `OptionSlider`, `TextButton`, `ComparisonRegionCache`, `AllocatedTexture`, `FloatBlitRenderState`, `FourColoredRectangleRenderState`. Doku (`ARCHITECTURE.md`, `DEVELOPER_GUIDE.md`, `PROJECT_STRUCTURE.md`, `util/package-info.java`) angepasst.
- **`PerformanceMonitor` integriert:** neuer Befehl `/perf` (OP 2; `/perf`, `/perf reset`, `/perf on|off`), `ServerTickProfiler` (Operation `server_tick`), Messung in `IncrementalSaveManager` (`save.<name>`, `save_all`), Lang-Einträge en/de, Unit-Test `PerformanceMonitorTest`.
- **Verifikation:** `compileJava`, `compileTestJava`, `test` (662 Tests, 0 Fehler), Guards `check_hardcoded_text.py` und `check-german-strings.sh` sauber.

## 9. Neu entdeckt

- `npc/crime/CrimeRecordCommand` enthält ein vollständiges `dispatcher.register(...)`, wird aber in `ScheduleMC.onRegisterCommands` nie aufgerufen. Wahrscheinlich eine vergessene Registrierung (kein toter Code im eigentlichen Sinn) – klären, ob der Befehl gewollt ist.

## 10. Lang-Keys bereinigt (Stand 2026-12-11)

- Die 36 verwaisten `command.plot.*`-Keys aus Abschnitt 6 sind in `en_us.json` und `de_de.json` entfernt (je 7290 -> 7254 Einträge, beide Dateien weiterhin deckungsgleich). Vorher geprüft: keine wörtliche und keine dynamische Referenz in `src`, `scripts`, `docs`, `wiki`.
- Verifikation: `compileJava`, `compileTestJava`, `processResources`, `test` (662 Tests, 0 Fehler), Guard `check_hardcoded_text.py` sauber.
- **Offen:** Weitere ca. 110 `command.plot.*`-Keys (z. B. `command.plot.created`, `command.plot.header`, `command.plot.apartment.*.not_found`) sind ebenfalls nirgends mehr referenziert – Altbestand aus der Zeit vor der `Tx`-Umstellung. Nicht entfernt, weil nicht Teil der gelöschten Handler.

## 11. Restliche `command.plot.*`-Keys bereinigt

- 120 weitere unreferenzierte `command.plot.*`-Keys aus `en_us.json`/`de_de.json` entfernt (7254 -> 7134 Einträge, Dateien deckungsgleich).
- Prüfung: Key in keiner Datei des Repos (ohne Lang-Dateien) gefunden, keine Präfix-/Konkatenations-Literale, jeder im Code benutzte `command.plot`-Key existiert weiterhin, Vorher/Nachher-Vergleich aller `translatable`-Keys ohne neue Lücke.
- Verifikation: `clean compileJava compileTestJava processResources test` (662 Tests, 0 Fehler), beide I18N-Guards sauber.
- **Hinweis:** 18 `translatable("…")`-Literale enden auf einen Punkt (z. B. `enum.quality.`, `lock.tier.`) – das sind Präfixe dynamisch zusammengesetzter Keys, keine fehlenden Einträge. Lang-Keys dieser Familien dürfen nicht anhand wörtlicher Suche als tot eingestuft werden.

## 12. Weitere tote Einzelklassen entfernt

Gelöscht (alle ohne Referenz, jeweils ersetzt oder ohne Anschluss): `MilkBucketItem`, `CoffeeProcessingMethod`, `UniqueBlockPosList`, `NPCMessageTemplates`, `NPCNodeEvaluator` (NPCs nutzen `NPCPathNavigation`), `PlotMenuGUI` (ersetzt durch Plot-App), `PlotChunkCache` (ersetzt durch `PlotCache` in `PlotManager`) sowie die nach der MapView-Bereinigung verwaisten `BackgroundImageInfo`, `LayoutVariables`, `MapViewCachedOrthoProjectionMatrixBuffer`. Dazu 16 Lang-Keys (`coffee.process.*`, `npc.message.*`) in en/de.

Verifikation: `clean compileJava compileTestJava processResources test` (662 Tests, 0 Fehler), en/de-Parität (7118), kein neuer fehlender Key, beide I18N-Guards sauber.

## 13. Einbindung statt Löschen (Stand nach „alles einbinden“)

| Feature | Ergebnis |
|---|---|
| `CrimeRecordCommand` | in `ScheduleMC.onRegisterCommands` registriert |
| `WantedListSyncPacket` | umgebaut + registriert, `WantedListBroadcaster` (Server), 4. Tab „Wanted“ in `CrimeStatsAppScreen` |
| `WarehouseStockLevel`/`WarehouseMarketBridge` | Lagerfüllstand → Angebot/Nachfrage-Faktor im Shop-Preis (`EconomyController`), `/warehouse market`, Reset in `WorldLifecycle` |
| `BatchTransactionManager` | **gelöscht**: `markDirty()` ist nur ein Flag, der behauptete Batch-Gewinn existiert nicht; Rate-Limit hätte Einzahlungen verworfen |
| `PriceModifier` | Faktor in `PurchaseItemPacket` (Emotion/Fraktion/Markt/Tags), gemeinsam begrenzt auf 0,4–4,0 |
| `NegotiationSystem` | Händler-Dialog (Taktiken, Runden); Rabatt über neuen `NegotiatedDiscounts`-Speicher (10 min Echtzeit, max. 30 %, persistiert in `npc_life_discounts.json`), verbraucht nach erfolgreichem Kauf |
| `giveTempDiscount` | nutzt denselben Speicher (vorher nur Stub) |
| `BriberySystem` | Polizei-Dialog `bribe_offer` (100/250/500/1000), Geld wird vorab abgebucht und bei Nicht-Annahme erstattet; Ablehnung durch Polizei registriert `CrimeType.BRIBERY` |
| `RedemptionQuestManager` | Option „Wiedergutmachung“ bei Händler/Polizei/Bürger; Fortschrittsquellen: Spende (500), Hilfe/Lieferung je verschiedenem NPC, Patrouille ≥ 5 min; Persistiert in `npc_life_redemption.json` (Quests, Fortschritt, Cooldowns), Reset über `WorldLifecycle` |
| `CompanionBehavior` | `CompanionFollowGoal` wird beim `summon` am Entity registriert; `CompanionManager.tick` tickt Daten nur noch für Begleiter ohne Goal |
| `NPCSocialInteractionManager`, `DialogueConsequenceSystem` | **gelöscht**: Duplikate der lebenden `NPCInteractionManager` bzw. `DialogueAction`/`NPCMemory` |
| Generisches Production-System + `ProductionEventManager` | **gelöscht** (10 Klassen, ~3.150 Zeilen, 34 Tests, 25 Lang-Keys): von keiner Spiel-Klasse genutzt, Einbindung hieße alle Module umzuschreiben. Die geplanten Preis-Events gibt es bereits produktiv: `PriceManager` (12 Zufallsevents, 10 %/Tag) → `EconomyController.getEventMultiplier` → Verkaufspreis. Ein zweites Eventsystem hätte die Preise doppelt beeinflusst |

**Shop-Preis:** `ShopPricing` ist die einzige Preisberechnung; `OpenMerchantShopPacket` (Anzeige) und `PurchaseItemPacket` (Abbuchung) nutzen denselben Code (dynamischer Preis, alle Modifikatoren, Weltereignisse, Rabatt), der angezeigte Stückpreis ist exakt der abgebuchte. Vorher zeigte die GUI nur Basispreis × Personal-×-Weltereignis-Faktor.

Verifikation: Build + 673 Tests (0 Fehler), beide I18N-Guards sauber, keine neuen fehlenden Keys. Nichts davon wurde im Spiel getestet.

## 14. Erneute Gesamtanalyse (nach den Einbindungen)

Methodik wie zuvor (paketbewusst, Kommentare entfernt, Tests getrennt), zusätzlich Funktions- und Asset-Prüfungen.

| Prüfung | Ergebnis |
|---|---|
| Tote Top-Level-Klassen (transitiv) | **0** |
| Ungenutzte Imports | **0** |
| Nicht registrierte Befehle / Packets / Event-Handler | **0** (Treffer bei „Packets“ sind reine Daten-DTOs, die in anderen Packets benutzt werden) |
| TODO / FIXME | 0 / 0 (13 `@Deprecated`) |
| Ungenutzte private Member | 38 (siehe unten) |
| Öffentliche Methoden ohne Aufrufer (Name kommt nur 1× im Code vor) | 271 Nicht-Getter, 553 Getter/Setter (vorher > 1.000) |
| Lang-Keys en/de | Parität ok (7.122); ~2.000 Nicht-`t.`-Keys ohne wörtlichen Treffer, davon ein großer Teil dynamisch (`enum.*`, `config.label.*`, Präfix-Keys) – nicht automatisch löschbar |
| Texturen | 27 ohne Verweis (u. a. 21 `vehicle_*_<farbe>.png`, vermutlich dynamisch; `New Piskel.png`, `gui_generator.png`, einige Item-Texturen mit alten deutschen Namen) |
| Modelle | 4 ohne Verweis: `block_big`, `bio_diesel`, `worker_spawn_egg_model`, `path_staff_model` |

**Ungenutzte private Member (Kandidaten zum Löschen, gefahrlos):** `WarehouseScreen` (`slotCapacityInput`, `deliveryIntervalInput`, `ITEM_SELECTION_VISIBLE_ROWS`), `MerchantShopScreen` (`C_BTN_BUY*`), `ShopEditorScreen/StealingScreen.TEXTURE`, `SmartphoneScreen` und alle App-Screens (`BORDER_SIZE`, `MARGIN_BOTTOM`), `TobaccoPotHudOverlay.SEGMENT_WIDTH`, `UtilityBlockListConfigScreen` (2 Konstanten), `PlotBlockRestrictionConfigScreen.replaceCurrentToken`, `ScenarioEditorScreen.MISSION_TYPES`, `MapLightingState.lastLightmapValues`, `DynamicMarketManager.getItemDisplayName`.

### Wichtigste Funde: Funktionslücken statt toter Code

1. **Missionen, die nie abschließbar sind.** `MissionRegistry` nutzt Tracking-Keys, die nirgends ausgelöst werden (`MissionEventBridge.fireRobberyCompleted`, `fireItemSoldToNpc`, `fireTerritoryCapture`, `fireDistrictVisited`, `fireItemCrafted`, `fireKmDriven` haben keine Aufrufer). Betroffen: `robbery_completed`, `item_sold_to_npc`, `territory_captured`, `district_visited`, `item_crafted`, `km_driven` – zusammen 13 Missions-Definitionen (u. a. Zeilen 45, 65, 76, 87, 111, 120, 129, 183, 192, 285, 303, 312, 330).
2. **Miet-System ohne Einstieg.** `RentManager.rentPlot/extendRent/cancelRent/notifyExpiringRents/calculateRentIncome` werden nirgends aufgerufen (die Plot-Befehle dafür wurden in Abschnitt 4 entfernt, weil sie nie registriert waren). Nur `checkExpiredRents()` läuft – ohne dass je etwas vermietet werden kann.
3. **Quest-Fortschrittsquellen fehlen.** `QuestEventHandler.reportManualProgress/reportDelivery/reportInformationFound/reportEscortArrival/turnInQuest` ohne Aufrufer; Quests mit Liefer-/Eskorten-/Informations-Zielen können nicht erfüllt werden.
4. **NPC-Handelsereignisse nur teilweise.** `TradeEventHelper.processPurchase` wird benutzt, `processSale`, `processIllegalPurchase`, `processGift`, `processFailedTheft` nicht (Erinnerung/Emotion des NPC bei Verkauf an NPC, Geschenk, Diebstahl).
5. **Weitere Einzelfälle:** `MembershipManager.recordTow` (Abschlepp-Statistik zählt nie), `CompanionEventHandler`-Befehle (`summonCompanion`, `dismissCompanion`, `healCompanion`, `feedCompanion` …) ohne Aufrufer, `DialogueAction.makeHappy/makeAngry/…`, `jumpToNode`, `trackMissionEvent` ohne Dialog-Nutzung, `MessageManager.markAllAsRead/deleteMessage`, `EvidenceManager.addWitnessTestimony/addPoliceReport`, `PrisonManager.addCellToPrison`, `PriceManager.triggerEventManually/removeEvent` (kein Admin-Befehl), `AntiExploitManager.resetWarnings*`, `EconomyCycle.forcePhase` (kein Admin-Befehl).
6. **Mapview-Hilfsklassen:** `EasingUtils` (23 Funktionen), `ImageHelper`, `TextUtils`, `RoadSegment/RoadNode`-Geometrie ohne Aufrufer – reine Bibliothekscode-Reste.

Alle Punkte sind nur analysiert, nichts davon wurde geändert.


## 15. Einbindung der offenen Punkte aus Abschnitt 14 (2026-12-12)

Alle in der erneuten Analyse gefundenen "Features ohne Auslöser" wurden angebunden (nicht gelöscht).

**Missionen** – alle 14 Tracking-Keys aus `MissionRegistry` haben jetzt einen Auslöser:
`robbery_completed` (erfolgreicher Diebstahl in `StealingAttemptPacket`, Dietrich in `LockPickItem`),
`item_sold_to_npc` + `money_earned` (`NegotiationPacket`, Diebstahl-Beute), `territory_captured`
(`GangManager.claimTerritory`), `district_visited` (`TerritoryTracker` → `MissionEventBridge.onDistrictEntered`),
`item_crafted` (`PlayerEvent.ItemCraftedEvent`), `km_driven` (Fahrer-Strecke pro Tick), `npc_interaction_dealer`
(Interaktion mit `DRUG_DEALER`), `package_delivered` (Lieferquest-Übergabe).
Neuer persistenter Speicher `MissionTrackingStore` (`schedulemc_mission_tracking.json`): besuchte Stadtteile pro Spieler
(zählen nur einmal) und Rest-Kilometer; registriert in `ScheduleMC`, Reset in `WorldLifecycle`.

**Miet-System** – `RentManager` ist jetzt der einzige Weg zum Mieten: `PlotPurchasePacket` (RENT + neu EXTEND) ruft
`rentPlot`/`extendRent` auf (Konfig `RENT_ENABLED`, `MIN_RENT_DAYS`, `MAX_RENT_DAYS`, `MIN_RENT_PRICE` greifen jetzt);
neuer Button "Miete verlängern" im Plot-App; Befehle `/plot rental offer|rent|extend|cancel|list|income`;
Ablauf-Hinweis beim Login (`notifyExpiringRents`).

**Quests** – Annehmen, Fortschritt und Abgabe sind über Dialoge erreichbar (`quest_offer`, `quest_status`,
`quest_turn_in` bei Händler, Polizei, Bürger, Untergrund). Auslöser: Lieferung (Items bei Annahme, Übergabe durch
Rechtsklick auf den Ziel-NPC), Eskorte (`QuestEscortGoal`: NPC folgt dem Spieler, Ankunft wird gemeldet),
Information ("Gerüchte" im Dialog), Verhandlung (Preisverhandlung im Dialog + Tabak-Verkauf).
Korrekturen: Liefer-/Eskort-/Verhandlungsziele wurden vorher fälschlich durch Aufheben, Ortsbesuch bzw. bloßes
Ansprechen erfüllt; Quest-Geld ging in einen nie gelesenen NBT-Wert (`wallet`) und wird jetzt über `EconomyManager`
ausgezahlt. Das Chat-Fenster zeigte nur 3 Dialogoptionen – jetzt 3 + "Mehr Optionen"-Seitenumschalter.

**NPC-Handel** – `processSale` (Tabak-Verkauf), `processIllegalPurchase` (Kauf illegaler Items im Shop),
`processFailedTheft` (misslungener Diebstahl), `processGift` (neue Dialogoption "Geschenk", Item in der Hand).

**Kleinere Fälle** – `MembershipManager.recordTow` beim Abschleppen; `/economyadmin event|phase|exploit`
(Preisereignisse, Wirtschaftszyklus, Warnstufen-Reset); `/companion list|summon|dismiss|heal|feed|order`;
Begleiter-Benachrichtigungen (vorher auskommentierte Stubs), Heilkosten über `EconomyManager` statt NBT-Wert,
Begleiter-XP bei Kills des Besitzers; Dialog-Emotionsaktionen/-bedingungen und `jumpToNode`/`trackMissionEvent`
in den Dialogbäumen verwendet (`trackMissionEvent` feuert jetzt den übergebenen Schlüssel).

**Verifikation:** Build + 650 Tests, 0 Fehler (vorher 642; +8 neue); `check_hardcoded_text.py` und
`check-german-strings.sh` sauber; Lang-Dateien für alle neuen Tx-Schlüssel in en_us/de_de; `dead3.py` = 0 tote Klassen;
jede der oben genannten Methoden hat nun mindestens einen Aufrufer. Nicht im Spiel getestet.

## 16. Nacharbeit zu Abschnitt 15 (2026-12-12)

- **Quest-Texte** (Titel, Beschreibungen, Ziele) sind jetzt über Lang-Keys übersetzt: die Texte bleiben englischer
  Quelltext, werden bei der Anzeige mit `Tx.p(playerUUID, text)` in die Sprache des Spielers übersetzt. Dynamische
  Texte ("Collect %d materials") wurden durch feste Texte ersetzt (Zähler steht im Fortschritt "x/y").
- **Dialog-Texte:** alle neuen Dialogzeilen haben en/de-Einträge; deutsche Literale `[Fliehen]`/`[Ergeben]` im Code
  durch englische Quelltexte ersetzt; `[Offer N]` als feste Literale (vorher zur Laufzeit zusammengesetzt, daher nie übersetzt).
- **Plot-Daten auf dem Client:** Auf einem Dedicated Server hatte der Client keine Plot-Daten (`PlotManager` ist
  ein reines Server-Singleton; Plot-App, HUD und Kaufen/Mieten-Buttons liefen nur in Singleplayer). Neu:
  `PlotSyncPacket` (gzip-JSON, Server → Client) + `PlotSyncHandler` (eigene/gemietete/vertraute Plots + Plots im
  Umkreis, alle 3 s bei Änderung, sofort nach Plot-Aktionen). In Singleplayer/LAN-Host wird nichts überschrieben.
- **Bewusst belassen:** BANK-NPCs ohne Dialogbaum (kann keine Quests vergeben) — in `QuestType`,
  `NPCDialogueProvider` und `CLAUDE.md` gekennzeichnet.
- **Utility-Daten (nachgezogen):** `PlotSyncPacket` überträgt zusätzlich die Utility-Daten (Verbrauch, offene
  Rechnungen, AutoPay) der Plots, auf die der Spieler Zugriff hat; `PlotUtilityManager.toSnapshotJson/applyClientSnapshot`.
  Rechnung bezahlen / AutoPay lösen sofort eine Neu-Synchronisation aus. Damit funktionieren Plot-App-Tabs und
  Settings-App auch auf Dedicated Servern.

## 17. Weit entfernte Plots auf dedizierten Servern (2026-12-13)

**Analyse:** Clientseitige Leser von Plot-/Abschleppdaten (`PlotAppScreen`, `SettingsAppScreen`,
`PlotInfoHudOverlay`, `PlotInfoBlock`, `TowingYardSelectionScreen`, `TowingServiceAppScreen`).
Lücken auf einem dedizierten Server:
- `PlotAppScreen` "verfügbare Plots" (kaufbar / zu verkaufen / zu vermieten) iteriert alle Plots, der Client kannte nur eigene + Umkreis 256.
- Abschlepphof-Auswahl und Kostenberechnung lasen `TowingYardManager` (Parkplätze) direkt: auf dem Client leer.
- Mitgliedschaft (`MembershipManager`) wurde clientseitig nie befüllt (immer NONE).

**Umsetzung:**
- `PlotSyncHandler.relevantPlots`: zusätzlich alle Abschlepphof-Plots (unbegrenzt) und Angebots-Plots (kaufbar, zu verkaufen, zu vermieten), nächste zuerst, max. `MAX_MARKET_PLOTS = 200`.
- `PlotSyncPacket` hat eine dritte Nutzlast: Hof-Zusammenfassung (`plotId -> [frei, gesamt]`) und die eigene Mitgliedschaft.
- `TowingYardManager.applyClientSummary` (nur wirksam solange lokal keine Parkplätze existieren), `MembershipManager.applyClientSnapshot`, `MembershipData.restore`.
- Sync-Anforderung nach `RequestTowingPacket`, `PayTowingInvoicePacket`, `ChangeMembershipPacket`.
- Einzelspieler/LAN: unverändert übersprungen (gemeinsame Statics).
- Test: `PlotSyncTest.towingYardSummaryAndMembershipSurviveTheSync`.

**Offen / Hinweis:** Die Auswahl der Plots (`relevantPlots`) ist nicht unit-getestet (braucht `ServerPlayer`).
Tage bis zur nächsten Zahlung nutzen die Client-Uhr gegenüber dem Server-Zeitstempel.
Weitere Client-Leser statischer Server-Daten (nicht Teil dieser Aufgabe): `EconomyManager.getBalance` (Settings/Workshop), `ShopAccountManager` (WarehouseScreen), Bank-App-Manager über `mc.level.getServer()`, `CrimeStatsAppScreen`, `ContactsAppScreen`.

## 18. Weitere Client-Bildschirme mit Server-Daten (2026-12-13)

Auf einem dedizierten Server sind die statischen Manager des Clients leer. Alle Client-Leser wurden durchgesehen:

| Bildschirm | Vorher | Jetzt |
|---|---|---|
| Bank-App Daueraufträge/Kredit | `RecurringPaymentManager`/`CreditLoanManager` über `mc.level.getServer()` (auf dem Client null → leer) | `ClientBankDataCache` (bestehender `RequestBankDataPacket`-Sync) |
| Einstellungen, Werkstatt (Kontostand) | `EconomyManager.getBalance` | `ClientBankDataCache.currentBalance` (Einzelspieler live, sonst Sync; `RequestBankDataPacket(silent)` zählt nicht als Tutorial-Schritt, max. alle 3 s) |
| Nachrichten, Chat, Kontakte | `MessageManager`/`PlayerTracker` leer | neuer `PhoneSyncPacket` + `PhoneSyncHandler` (alle 2 s bei Änderung, sofort nach Nachrichten); bestehende `Conversation`-Objekte werden in place aktualisiert |
| Verbrechens-App (Fahndungsstufe) | `CrimeManager.getWantedLevel` | `getClientWantedLevel` (bestehender `WantedLevelSyncPacket`) |
| Lagerhaus (7-Tage-Umsatz) | `ShopAccountManager.getAccount` | mit dem Block-Entity-Update synchronisiert (`NetRevenue7`) |
| Abschlepp-Mitgliedschaft | Client-Uhr gegen Server-Zeitstempel | Server sendet relative Zeiten (`sinceStart`, `untilNext`); Client rechnet mit eigener Uhr |

Geprüft und unproblematisch: Konfiguration (`ModConfig.Type.SERVER`, wird von Forge synchronisiert), Kraftstoff-/NPC-Namen-Registries (nur Server-Pakete), `WantedListSyncPacket`.
Test: `PlotSyncTest.messagesAndContactsSurviveTheSyncAndUpdateOpenChatsInPlace`.
Nicht im Spiel getestet.

**Nachtrag (2026-12-13):**
- Gelesen-Status: `Conversation.lastReadTime` wird gespeichert (`ConversationData.lastReadTime`, alte Spielstände: alles gelesen), mit dem Sync übertragen und über `MarkConversationReadPacket` vom Client gesetzt (offener Chat markiert beim Tick als gelesen; eigene Nachrichten gelten als gelesen). Die Nachrichten-App zeigt ein Ungelesen-Abzeichen (vorher wurde der Status nirgends genutzt).
- Nachrichtenzeiten ("vor 5m") rechnen mit der Serverzeit (`MessageManager.serverNow()`, Offset aus `PhoneSyncPacket`).
- Daueraufträge: Empfängername wird serverseitig aufgelöst (online → Kontakt → Profil-Cache → gekürzte UUID).
- Das Mengenlimit des Nachrichten-Syncs (50 Chats x 100 Nachrichten) ist in `CLAUDE.md` als bewusst festgehalten.

## 19. @Deprecated-Aufräumen (2026-12-13)

Gelöscht (je 0 Aufrufer, per Suche über src/main + src/test belegt): `IncrementalSaveManager.registerShutdownHook`,
`DeliveryPriceConfig.getPrice(Item)`, `NPCNameSyncHandler.broadcastNameUpdate`, `PlantPotData.addSoilForPlants`,
`AsyncPersistenceManager.executorService/saveExecutorService` (+ ungenutztes `queue`; Aufrufer nutzen `getExecutorService()`).
`IllegalActivityScanner.scanArea` entfernt: Razzia scannt jetzt immer raumbasiert (`scanRoomBased`); die dadurch
funktionslosen Configs `police.raid_scan_radius` und `police.room_scan_enabled` samt GUI-Elementen/Lang-Keys/Doku entfernt.
Einziges verbleibendes `@Deprecated`: `QualityFrameHidingModel.getQuads` (Override der Forge-Schnittstelle, muss bleiben).

## 20. Toter Code gelöscht (2026-12-13, aus docs/CODE_ANALYSE_2026-12-13_LISTEN.md)

Verfahren je Kandidat (zweifach geprüft): (1) Bezeichner kommt in allen Quellen inkl. Tests/Ressourcen genau einmal vor;
(2) Reflection-Check: Methode überschreibt/implementiert keine Super-/Interface-Methode (Forge/MC/JDK);
(3) Compile + alle Tests; (4) nach dem Löschen taucht der Name nirgends mehr auf (auch nicht als String).
Kaskaden wurden bis zum Fixpunkt wiederholt. Gelöscht: ~880 Methoden, 42 private Member, ~290 Konstanten/Felder
(Registry-registrierende Felder bleiben), 2 Klassen, 9 nie gesendete Pakete (Pause/Resume/DeleteRecurringPayment,
PayFuelBill, OpenStealingMenu, SyncBankData, UpdatePrisonBalance, MessageWorkshopPayment/-Upgrade), 11 Texturen,
5 Modelle, ~1835 unreferenzierte Lang-Schlüssel (en/de identisch, 5371 Einträge).
Bewusst behalten: 49 Methoden, die nur Tests aufrufen (getestete API/Test-Hooks), `vehicle_*`-Texturen (dynamisch
nach Farbe gebildet), `grenade_smoke_puff` (in particles/*.json referenziert), 13 Registry-Felder.

## 21. Gang-Missionen vollständig verdrahtet (2026-12-13)

Vorher waren 18 von 30 Vorlagen unerreichbar, weil kein Spielereignis ihren Tracking-Schlüssel auslöste.
Jetzt (`gang/mission/GangMissionHooks`, `GangMissionManager.onMoneyEarned/onPerkUnlocked/trackDistinct`):

| Schlüssel | Ereignis |
|---|---|
| SELL, SELL_VARIETY | Dealer-Verkauf (`NegotiationPacket`), je Produkt+Variante nur einmal pro Mission; vergibt auch Gang-XP für Mitglieder-Verkäufe |
| EARN | `MissionEventBridge.fireMoneyEarned` (Verkauf, Beute) + Wochenstatistik `moneyEarned` |
| TIPS | Verhandlungspreis über dem fairen Preis (`NPCResponse.getFairPrice`) |
| TRADE, TRADE_VOLUME | Dealer-Verkauf, Börsenkauf/-verkauf (`StockTradePacket`), Übergabe/Bezahlung beim NPC |
| DELIVER | `MissionEventBridge.firePackageDelivered` (Quest-Lieferung, NPC-Übergabe) |
| HARVEST, PRODUCE, PRODUCE_QUALITY | Pflanzenernte (7 Pflanzenblöcke, Qualität ≥ Level 2) bzw. Maschinen-Ausgabe (Plot-Besitzer) |
| COLLECT | Abbau von Erzen und Baumstämmen (`BlockEvent.BreakEvent`) |
| UNLOCK_PERK | `GangActionPacket.handleUnlockPerk` |

Die Wochenstatistik wird beim wöchentlichen Mission-Reset zurückgesetzt. Test: `GangMissionEventsTest`
(jede INCREMENTAL-Vorlage ist über ihren Ereignispfad abschließbar; Distinct-Zähler persistent).
