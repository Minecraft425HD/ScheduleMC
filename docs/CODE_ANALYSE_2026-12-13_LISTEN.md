# Code-Analyse 2026-12-13 – vollständige Listen

Automatisch erzeugt (Heuristik: Namens-Vorkommen über Quelltext, Tests und Ressourcen). Bewertung und Vorbehalte: `CODE_ANALYSE_2026-12-13.md`.

## A. Ungenutzte private Member (42)

- `client/TobaccoPotHudOverlay.java` – field `SEGMENT_WIDTH`
- `client/gui/config/PlotBlockRestrictionConfigScreen.java` – method `replaceCurrentToken`
- `client/gui/config/UtilityBlockListConfigScreen.java` – field `LIST_BOTTOM_PADDING`
- `client/gui/config/UtilityBlockListConfigScreen.java` – field `ROW_HEIGHT`
- `client/screen/SmartphoneScreen.java` – field `BORDER_SIZE`
- `client/screen/SmartphoneScreen.java` – field `CLOSE_ICON`
- `client/screen/SmartphoneScreen.java` – field `MARGIN_BOTTOM`
- `client/screen/apps/AchievementAppScreen.java` – field `BORDER_SIZE`
- `client/screen/apps/AchievementAppScreen.java` – field `MARGIN_BOTTOM`
- `client/screen/apps/BankAppScreen.java` – field `BORDER_SIZE`
- `client/screen/apps/BankAppScreen.java` – field `MARGIN_BOTTOM`
- `client/screen/apps/ContactsAppScreen.java` – field `BORDER_SIZE`
- `client/screen/apps/ContactsAppScreen.java` – field `MARGIN_BOTTOM`
- `client/screen/apps/CrimeStatsAppScreen.java` – field `BORDER_SIZE`
- `client/screen/apps/CrimeStatsAppScreen.java` – field `MARGIN_BOTTOM`
- `client/screen/apps/DealerAppScreen.java` – field `BORDER_SIZE`
- `client/screen/apps/DealerAppScreen.java` – field `MARGIN_BOTTOM`
- `client/screen/apps/MessagesAppScreen.java` – field `BORDER_SIZE`
- `client/screen/apps/MessagesAppScreen.java` – field `MARGIN_BOTTOM`
- `client/screen/apps/OrderAppScreen.java` – field `BORDER_SIZE`
- `client/screen/apps/OrderAppScreen.java` – field `MARGIN_BOTTOM`
- `client/screen/apps/PlotAppScreen.java` – field `BORDER_SIZE`
- `client/screen/apps/PlotAppScreen.java` – field `MARGIN_BOTTOM`
- `client/screen/apps/ProducerLevelAppScreen.java` – field `LOGGER`
- `client/screen/apps/ProductsAppScreen.java` – field `BORDER_SIZE`
- `client/screen/apps/ProductsAppScreen.java` – field `MARGIN_BOTTOM`
- `client/screen/apps/ScenarioEditorScreen.java` – field `MISSION_TYPES`
- `client/screen/apps/SettingsAppScreen.java` – field `BORDER_SIZE`
- `client/screen/apps/SettingsAppScreen.java` – field `MARGIN_BOTTOM`
- `economy/RecurringPaymentEventHandler.java` – field `LOGGER`
- `economy/items/CashItem.java` – field `LOGGER`
- `mapview/presentation/renderer/MapLightingState.java` – field `lastLightmapValues`
- `market/DynamicMarketManager.java` – method `getItemDisplayName`
- `npc/client/screen/MerchantShopScreen.java` – field `C_BTN_BUY`
- `npc/client/screen/MerchantShopScreen.java` – field `C_BTN_BUY_DIS`
- `npc/client/screen/MerchantShopScreen.java` – field `C_BTN_BUY_HOV`
- `npc/client/screen/ShopEditorScreen.java` – field `TEXTURE`
- `npc/client/screen/StealingScreen.java` – field `TEXTURE`
- `production/nbt/GrapePlantSerializer.java` – field `LOGGER`
- `warehouse/screen/WarehouseScreen.java` – field `ITEM_SELECTION_VISIBLE_ROWS`
- `warehouse/screen/WarehouseScreen.java` – field `deliveryIntervalInput`
- `warehouse/screen/WarehouseScreen.java` – field `slotCapacityInput`

## B. Öffentliche/geschützte Methoden ohne jede Referenz (812)

Der Name kommt im gesamten Repo (Quelltext, Tests, Ressourcen) nur an der Deklaration vor.

**achievement/AchievementManager.java**
- `getAllPlayerData`
- `resetPlayerAchievements`

**achievement/PlayerAchievements.java**
- `getProgressPercentage`
- `getUnlockTimestamp`
- `getUnlockTimestamps`
- `getUnlockedAchievements`

**beer/BeerAgeLevel.java**
- `isInRange`

**beer/BeerProcessingMethod.java**
- `isBottled`
- `isCanned`
- `isDraft`

**beer/BeerType.java**
- `getBitterness`
- `getOriginalGravity`
- `isAle`
- `isDarkBeer`
- `isLightBeer`
- `isWheatBeer`

**beer/blockentity/AbstractBrewKettleBlockEntity.java**
- `getBrewingProgressValue`

**cannabis/CannabisQuality.java**
- `fromCuringTime`
- `fromTrimScore`

**cannabis/blockentity/TrimStationBlockEntity.java**
- `extractSomething`

**chocolate/ChocolateAgeLevel.java**
- `daysToTicks`

**chocolate/ChocolateProcessingMethod.java**
- `getRecommendedIngredients`
- `isFilled`
- `isMixed`
- `isPlain`

**chocolate/ChocolateType.java**
- `isDarkChocolate`
- `isMilkChocolate`
- `isRubyChocolate`
- `isWhiteChocolate`

**client/screen/InputDialogScreen.java**
- `setInitialFocus`

**coca/blockentity/CrackCookerBlockEntity.java**
- `getCookProgress`
- `isWaitingForRemove`

**coffee/CoffeeRoastLevel.java**
- `getRoastTemperature`

**coffee/CoffeeType.java**
- `getAltitudeBonus`
- `getSeedlingPrice`

**coffee/blockentity/AbstractCoffeeRoasterBlockEntity.java**
- `getRoastingPercentage`

**coffee/blockentity/CoffeePackagingTableBlockEntity.java**
- `getGrams`
- `getPackagingPercentage`
- `getSelectedSize`

**coffee/items/CoffeeItems.java**
- `getGreenBeanForType`
- `getTypeFromCherry`

**config/DeliveryPriceConfig.java**
- `getAllPrices`

**config/FuelConfig.java**
- `getSubValues`
- `setObject`

**data/DailyReward.java**
- `getLastClaimTime`
- `setLastClaimTime`
- `setLongestStreak`
- `setTotalClaims`

**economy/AntiExploitManager.java**
- `isDailyLimitReached`

**economy/CreditLoan.java**
- `getGuarantorUUID`
- `getInterestRateString`
- `setGuarantorUUID`

**economy/CreditScore.java**
- `getAverageBalance`
- `getFirstLoginDay`
- `getMissedPayments`
- `getOnTimePayments`
- `getTotalAmountRepaid`
- `getTotalLoansCompleted`
- `getTotalLoansDefaulted`

**economy/CreditScoreManager.java**
- `getScore`

**economy/DailyRevenueRecord.java**
- `getDayNumber`

**economy/EconomyController.java**
- `getCycleMultiplier`
- `getDeliveryCostMultiplier`
- `getGlobalWantedLevel`
- `getHarmonizedSalary`
- `registerMarketData`
- `setRefPrice`

**economy/EconomyCycle.java**
- `getCompletedCycles`
- `getCycleInfo`
- `getTotalDaysElapsed`

**economy/EconomyCyclePhase.java**
- `getBuyPriceMultiplier`

**economy/FeeManager.java**
- `canAffordATMFee`
- `getFeeInfo`

**economy/GlobalEconomyTracker.java**
- `getActivePlayerCount`
- `getAveragePlayerWealth`
- `getCategoryPurchaseVolume`
- `getCategoryRevenue`
- `getCategorySalesVolume`
- `getDailyPlayerEarnings`
- `getDailyTransactionVolume`
- `getInflationRate`
- `getTotalMoneySupply`
- `getTotalTransactionVolume`
- `isDeflationHigh`
- `isInflationHigh`

**economy/InterestManager.java**
- `calculateNextInterest`
- `getDaysUntilNextPayout`

**economy/ItemCategory.java**
- `getSupplyDemandSensitivity`
- `isFinishedProduct`
- `isProductionEquipment`

**economy/OverdraftManager.java**
- `getOverdraftInfo`

**economy/PriceBounds.java**
- `clampWithEvent`
- `getPricePosition`

**economy/PriceManager.java**
- `getFinalPrice`
- `getMultiplierAsPercentage`

**economy/RateLimiter.java**
- `getSecondsUntilNextTransaction`

**economy/RecurringPaymentInterval.java**
- `fromDisplayName`

**economy/RiskPremium.java**
- `getFormattedRiskInfo`
- `resetRaidData`

**economy/SavingsAccount.java**
- `getLockPeriodWeeks`

**economy/SavingsAccountManager.java**
- `closeSavingsAccount`
- `getMinDeposit`

**economy/ShopAccount.java**
- `get7DayExpenses`
- `get7DayRevenue`
- `getRevenueHistory`
- `getShopBalance`
- `getTodayRecord`

**economy/ShopAccountManager.java**
- `getAllShopIds`
- `removeAccount`

**economy/TaxManager.java**
- `payTaxDebt`

**economy/TransactionHistory.java**
- `checkAndRotate`
- `clearAllTransactions`

**economy/UnifiedPriceCalculator.java**
- `calculateAgedProductPrice`
- `calculateDailyProfit`
- `calculateDrugReferencePrice`
- `calculateNetProfit`
- `calculateSimplePrice`

**economy/WarehouseMarketBridge.java**
- `findSlotForItem`
- `getMarketOverview`

**economy/blockentity/CashBlockEntity.java**
- `canAddValue`

**economy/blocks/CashBlock.java**
- `createBlock`
- `getCashBlock`

**economy/menu/ATMMenu.java**
- `getATM`

**economy/network/ClientBankDataCache.java**
- `getMaxTransferLimit`
- `isDataStale`
- `updateStockData`

**events/ModEvents.java**
- `getAchievementId`
- `getDelta`
- `getNewBalance`
- `getNewLevel`
- `getNewOwner`
- `getOldBalance`
- `getOldLevel`
- `getPreviousOwner`
- `isIncreased`

**gang/Gang.java**
- `cleanExpiredInvites`
- `ownsTerritory`

**gang/client/ClientGangCache.java**
- `getAllPlayerInfos`

**gang/mission/GangMissionManager.java**
- `getCompletedCount`
- `getTotalCompleted`
- `getTotalCount`
- `isBonusComplete`
- `onMoneyEarned`
- `onPerkUnlocked`
- `resetWeeklyStats`

**gang/mission/MissionType.java**
- `getIntervalMs`

**gang/network/PlayerGangInfo.java**
- `getPlayerProgress`

**gang/scenario/ScenarioManager.java**
- `deleteScenario`
- `getActiveScenarios`
- `toggleActive`

**honey/HoneyAgeLevel.java**
- `determineAgeLevelFromTicks`

**honey/HoneyProcessingMethod.java**
- `getProcessingTicks`
- `requiresSpecialEquipment`

**honey/HoneyType.java**
- `isAcaciaHoney`
- `isForestHoney`
- `isManukaHoney`
- `isWildflowerHoney`

**items/PlotSelectionTool.java**
- `hasCompleteSelection`
- `setPosition2`

**level/LevelRequirements.java**
- `getFullXPTable`

**level/ProducerLevel.java**
- `getTopPlayers`

**level/client/ClientProducerLevelCache.java**
- `getAllUnlockables`

**level/network/UnlockableData.java**
- `getCategoryOrdinal`

**lock/LockData.java**
- `removeAuthorized`

**lock/LockManager.java**
- `isKeyValidForLock`

**lock/items/DoorLockItem.java**
- `getLockType`

**lock/items/KeyItem.java**
- `copyKey`
- `getBlankTier`

**lock/items/KeyRingItem.java**
- `removeKey`

**lsd/blockentity/PerforationPressBlockEntity.java**
- `getLsdSolution`
- `setDesign`

**managers/DailyRewardManager.java**
- `resetStreak`

**managers/NPCNameRegistry.java**
- `unregisterByEntityId`

**managers/RentManager.java**
- `getRentedPlots`

**managers/TutorialManager.java**
- `getOrder`
- `getPlayDays`
- `getPlayerPhase`

**mapview/MapViewConstants.java**
- `getEvents`
- `isFabulousGraphicsOrBetter`
- `isSystemMacOS`
- `moveScoreboard`
- `onChat`
- `onSendChatMessage`

**mapview/config/MapViewConfiguration.java**
- `getKeyBindingDescription`
- `setKeyBinding`

**mapview/config/WorldMapConfiguration.java**
- `setCacheSize`
- `setOutputImages`

**mapview/core/event/EventBridgeAdapter.java**
- `postWorldChanged`
- `subscribeListener`

**mapview/core/event/MapEventBus.java**
- `clearAllListeners`
- `getListenerCount`
- `getTotalEventsDispatched`
- `unsubscribe`

**mapview/core/event/WorldChangedEvent.java**
- `getOldWorld`
- `isWorldNull`

**mapview/integration/minecraft/MinecraftAccessor.java**
- `yCoordDouble`

**mapview/navigation/graph/NavigationOverlay.java**
- `getGraphStats`
- `getNavigationService`
- `navigateToNPC`
- `renderFullscreen`

**mapview/navigation/graph/NavigationPathOverlay.java**
- `getPathColor`
- `hasActivePath`
- `updateProgress`

**mapview/navigation/graph/NavigationTarget.java**
- `forNPC`
- `forPOI`
- `getEntityUUID`
- `getMillisSinceLastUpdate`
- `getPoiId`

**mapview/navigation/graph/RoadBlockDetector.java**
- `addRoadBlock`
- `getRoadBlockCount`
- `getRoadBlocks`
- `removeRoadBlock`

**mapview/navigation/graph/RoadGraph.java**
- `clearCache`
- `findNearestRoadPoint`
- `getNodeById`

**mapview/navigation/graph/RoadGraphBuilder.java**
- `updateGraphForChunk`

**mapview/navigation/graph/RoadNavigationService.java**
- `getCurrentPathIndex`
- `getSimplifiedPath`

**mapview/navigation/graph/RoadNode.java**
- `getConnectionCount`
- `getNeighbors`
- `getSegmentTo`
- `isConnectedTo`
- `manhattanDistanceTo`
- `removeSegment`

**mapview/navigation/graph/RoadPathRenderer.java**
- `renderAccurate`

**mapview/navigation/graph/RoadSegment.java**
- `containsPoint`
- `distanceToPoint`
- `getPathPoints`
- `getPointCount`
- `getPointIndex`

**mapview/presentation/component/PopupComponent.java**
- `getClickedDirectX`
- `getClickedDirectY`

**mapview/presentation/renderer/MapViewRenderer.java**
- `getPercentX`
- `getPercentY`
- `newWorldName`

**mapview/presentation/screen/WorldMapScreen.java**
- `isEditing`

**mapview/service/coordination/WorldStateService.java**
- `getCurrentWorld`

**mapview/service/data/DimensionService.java**
- `enteredWorld`
- `getDimensions`
- `populateDimensions`

**mapview/service/data/MapDataManager.java**
- `checkPermissionMessages`
- `getWorldUpdateListener`

**mapview/service/data/WorldMapData.java**
- `isRegionLoaded`

**mapview/service/render/ColorCalculationService.java**
- `getColorPicker`

**mapview/service/render/strategy/ChunkScanStrategyFactory.java**
- `setDefault`

**mapview/textures/Sprite.java**
- `setIconHeight`
- `setIconWidth`

**mapview/textures/TextureAtlas.java**
- `getAtlasSpriteIncludingYetToBeStitched`
- `getFailedImage`
- `getIconAt`
- `getImageHeight`
- `getImageWidth`
- `getMissingImage`
- `registerEmptyIcon`
- `registerFailedIcon`
- `registerIconForResource`
- `registerMaskedIcon`
- `stitchNew`

**mapview/util/DynamicMoveableTexture.java**
- `getIndex`

**mapview/util/EasingUtils.java**
- `easeInBack`
- `easeInCirc`
- `easeInCubic`
- `easeInExpo`
- `easeInOutBack`
- `easeInOutCirc`
- `easeInOutCubic`
- `easeInOutExpo`
- `easeInOutQuad`
- `easeInOutQuart`
- `easeInOutQuint`
- `easeInOutSine`
- `easeInQuad`
- `easeInQuart`
- `easeInQuint`
- `easeInSine`
- `easeOutBack`
- `easeOutCirc`
- `easeOutCubic`
- `easeOutQuad`
- `easeOutQuart`
- `easeOutQuint`
- `easeOutSine`

**mapview/util/ImageHelper.java**
- `addCharacter`
- `createNativeImageFromIdentifier`
- `eraseArea`
- `flipHorizontal`
- `into128`
- `intoSquare`
- `percentageOfEdgePixelsThatAreSolid`
- `trimCentered`
- `validateImage`

**mapview/util/ReflectionUtils.java**
- `classExists`
- `getFieldsByType`

**mapview/util/TextUtils.java**
- `asFormattedString`
- `descrubName`
- `scrubCodes`
- `scrubName`
- `scrubNameRegex`

**mapview/util/WorldUpdateListener.java**
- `clearListeners`
- `notifyObservers`

**market/DynamicMarketManager.java**
- `onItemBoughtFromNPC`
- `onItemSoldToNPC`
- `setBasePrice`
- `setDecayRates`
- `setMaxPriceMultiplier`
- `setMinPriceMultiplier`
- `setSupplyDemandFactor`
- `unregisterItem`

**market/MarketData.java**
- `getFormatted`
- `getSupplyDemandRatio`

**market/SeasonalPriceModifier.java**
- `getRawModifier`
- `getSeasonReport`

**mdma/PillColor.java**
- `getHexColor`

**mdma/blockentity/PillPressBlockEntity.java**
- `cycleColor`
- `getMinigameProgress`

**messaging/HeadRenderer.java**
- `renderEntityHead`
- `renderNPCHead`

**messaging/MessageManager.java**
- `deleteAllMessages`
- `deleteMessage`
- `getTotalMessageCount`
- `markAllAsRead`
- `saveMessages`

**meth/MethQuality.java**
- `fromTemperaturePerformance`

**meth/blockentity/ReductionKettleBlockEntity.java**
- `hasActivePlayer`

**mushroom/MushroomType.java**
- `getSporePrice`

**mushroom/data/MushroomPlantData.java**
- `getFlushCount`
- `getRequiredMaxLight`

**network/AbstractPacket.java**
- `readOptionalBlockPos`
- `readStringList`
- `readUUIDList`
- `writeOptionalBlockPos`
- `writeStringList`
- `writeUUIDList`

**npc/bank/StockTradingTracker.java**
- `getAverageHoldingAge`
- `getLosingTrades`
- `getNetProfit`
- `getProfitableTrades`
- `getSuccessRate`
- `getTaxFreeTrades`
- `getTaxSavings`
- `getTotalLoss`
- `getTotalProfit`
- `getTotalTaxPaid`
- `getTotalTrades`

**npc/bank/TransferLimitTracker.java**
- `getTodayTransferred`

**npc/client/renderer/CustomSkinManager.java**
- `isSkinLoaded`
- `unloadAllSkins`
- `unloadSkin`

**npc/crime/BountyData.java**
- `getBountyId`
- `getExpiresAt`
- `getFormattedExpiresAt`
- `setExpiresAt`

**npc/crime/CrimeRecord.java**
- `getFineAmount`
- `getFormattedServedDate`
- `getRecordId`
- `getServedTimestamp`
- `getWantedLevelAdded`

**npc/crime/evidence/Evidence.java**
- `getWitnessUUID`

**npc/crime/evidence/EvidenceManager.java**
- `addPoliceReport`
- `addWitnessTestimony`
- `getEvidenceCount`

**npc/crime/prison/PrisonCell.java**
- `getCurrentInmate`
- `getInmateSince`
- `getReleaseTime`
- `setCellNumber`
- `setSecurityLevel`

**npc/crime/prison/PrisonManager.java**
- `addCellToPrison`

**npc/data/MerchantShopDefaults.java**
- `setupProductionShop`

**npc/data/NPCData.java**
- `getCurrentDialog`
- `getDialogEntries`
- `getResponse`
- `setLookAtPlayer`
- `setMerchantCategory`
- `setMissionIds`
- `setNpcType`
- `setResponse`

**npc/data/NPCPoliceData.java**
- `clearPatrolPoints`
- `removePatrolPoint`

**npc/data/NPCShopData.java**
- `getSellShop`

**npc/data/ShopEntry.java**
- `setRequiredLevel`
- `setStock`

**npc/driving/NPCDrivingScheduler.java**
- `getActiveDrivingCount`

**npc/driving/NPCDrivingTask.java**
- `getCurrentIndex`
- `getDestination`
- `getPathLength`

**npc/driving/NPCVehicleAssignment.java**
- `registerPoliceNPC`

**npc/entity/CustomNPCEntity.java**
- `getCaptiveFollower`
- `getComponents`
- `getEmotionIntensity`
- `isMissionVulnerable`
- `setLifeSystemEnabled`
- `setPersonality`

**npc/entity/component/ActivityTrackingComponent.java**
- `getCurrentStatus`

**npc/entity/component/DrivingComponent.java**
- `setDriveTarget`

**npc/entity/component/NPCComponentHolder.java**
- `getAllComponents`
- `getComponentCount`
- `getComponentList`
- `hasComponent`
- `removeComponent`

**npc/entity/component/TradingComponent.java**
- `setTradeCooldown`

**npc/events/IllegalActivityScanner.java**
- `generateReport`

**npc/events/NPCNameSyncHandler.java**
- `broadcastNameUpdate`

**npc/events/PoliceBackupSystem.java**
- `assignFlankingPositions`
- `clearFlankPositions`
- `getFlankPosition`
- `hasFlankPosition`

**npc/events/PoliceRaidPenalty.java**
- `canPayFine`

**npc/events/PoliceRoadblock.java**
- `createRoadblock`

**npc/events/RoomScanner.java**
- `calculateRoomVolume`

**npc/life/NPCLifeSystemEvents.java**
- `isSystemActive`
- `setSystemActive`

**npc/life/NPCLifeSystemIntegration.java**
- `getCompanionManager`
- `getDebugInfo`
- `getDialogueManager`
- `getFactionManager`
- `getInteractionManager`
- `getPriceManager`
- `getRumorNetwork`
- `getWitnessManager`
- `getWorldEventManager`
- `onCompanionRecruited`
- `onCompanionReleased`
- `onNPCDeath`
- `onQuestCompleted`
- `onQuestFailed`
- `onWorldEventStarted`

**npc/life/behavior/BehaviorAction.java**
- `canBeOverriddenBy`
- `getSecondsRunning`
- `getTargetEntity`
- `getTicksRunning`
- `setMaxDuration`

**npc/life/behavior/BehaviorPriority.java**
- `fromValue`
- `isAtLeast`

**npc/life/behavior/BehaviorState.java**
- `canConverse`
- `canFollowSchedule`
- `getHigherPriority`

**npc/life/behavior/NPCBehaviorEngine.java**
- `forceState`
- `getActionHistory`
- `getAvailableActions`
- `getCurrentAction`
- `getEmergencyTicksRemaining`
- `getLastInteractingPlayer`
- `isInEmergency`
- `resetToIdle`
- `unregisterAction`

**npc/life/companion/CompanionBehavior.java**
- `setCurrentTarget`

**npc/life/companion/CompanionData.java**
- `getAttackDamage`
- `isInventoryFull`
- `setWaiting`

**npc/life/companion/CompanionManager.java**
- `getActiveEntity`
- `transferCompanion`

**npc/life/companion/CompanionType.java**
- `getUtilityMultiplier`

**npc/life/core/EmotionState.java**
- `getIconIndex`

**npc/life/core/MemoryType.java**
- `getDefaultImportance`
- `getRetentionDays`

**npc/life/core/NPCLifeData.java**
- `getAgeInDays`
- `getDetailedStatus`
- `getNpcEntity`
- `hasCriticalNeeds`

**npc/life/core/NPCMemory.java**
- `forgetPlayer`
- `getCrimeCount`
- `getHelpCount`
- `getHighlights`
- `getLastInteraction`
- `getMemoriesAbout`
- `getMemoriesOfType`
- `getNegativeInteractions`
- `getPositiveInteractions`
- `getReputationTags`
- `getSummariesFor`
- `getTotalInteractions`
- `getTotalTradeValue`
- `getTotalTradeVolume`
- `hasMemoryOf`
- `knows`

**npc/life/core/NPCTraits.java**
- `wouldKeepSecret`

**npc/life/core/NeedType.java**
- `getDecayPerHour`

**npc/life/dialogue/DialogueAction.java**
- `giveTempDiscount`
- `hasBribableReport`

**npc/life/dialogue/DialogueCondition.java**
- `hasNoActiveMission`
- `hasNotVisitedNode`
- `isFirstConversation`

**npc/life/dialogue/DialogueContext.java**
- `getFlags`
- `getVisitedNodes`
- `hasExceededNodeLimit`
- `hasVariable`

**npc/life/dialogue/DialogueManager.java**
- `assignTreeToNPC`
- `removeTreeFromNPC`
- `unregisterTree`

**npc/life/dialogue/DialogueNode.java**
- `addOptions`
- `getAutoNextDelay`
- `getConditionalTexts`
- `getEntryActions`
- `getEntryCondition`
- `getImageId`
- `speaker`

**npc/life/dialogue/DialogueOption.java**
- `addActions`
- `enabledWhen`
- `getActions`
- `getDisabledReason`
- `getEnabledCondition`
- `getIconId`
- `getProcessedDisabledReason`
- `getProcessedText`
- `getProcessedTooltip`
- `getTooltip`
- `getVisibilityCondition`

**npc/life/dialogue/DialogueTree.java**
- `addTags`
- `getNode`
- `getNodeIds`
- `getStartCondition`
- `getStartNodeId`
- `getTags`
- `hasNode`
- `setStartNode`
- `toTreeString`

**npc/life/dialogue/NPCDialogueProvider.java**
- `createDynamicDialogue`

**npc/life/economy/DynamicPriceManager.java**
- `calculatePriceWithNPC`
- `getMarketReport`
- `removeTemporaryModifier`
- `resetCategoryCondition`
- `setCategoryCondition`
- `triggerMarketCrisis`
- `triggerShortage`
- `triggerSurplus`

**npc/life/economy/MarketCondition.java**
- `isBuyerFavorable`
- `isSellerFavorable`

**npc/life/economy/NegotiationSystem.java**
- `getFinishReason`
- `getOriginalPrice`

**npc/life/economy/PriceModifier.java**
- `calculateFinalPrice`
- `calculateNPCModifier`
- `getPriceBreakdown`

**npc/life/quest/Quest.java**
- `getTimeLimitDays`
- `setPrerequisite`

**npc/life/quest/QuestEventHandler.java**
- `reportManualProgress`

**npc/life/quest/QuestProgress.java**
- `failQuest`
- `getActiveQuestCount`
- `hasActiveQuest`
- `hasCompletedQuest`
- `hasFailedQuest`

**npc/life/quest/QuestReward.java**
- `getEstimatedValue`
- `getFactionRewards`
- `getItems`

**npc/life/quest/QuestType.java**
- `getExpectedDuration`
- `getRewardMultiplier`

**npc/life/quest/RedemptionQuestManager.java**
- `getAvailableFactions`

**npc/life/social/Faction.java**
- `isFriendlyTo`
- `wouldReportCrime`
- `wouldTradeWithUnderground`

**npc/life/social/FactionManager.java**
- `getBestFaction`
- `getPlayerMemberFaction`
- `getPlayerOverview`
- `getWorstFaction`

**npc/life/social/FactionRelation.java**
- `getReputationToNextLevel`
- `setKnown`
- `wouldAttack`

**npc/life/social/NPCInteractionManager.java**
- `broadcastWarning`
- `converse`
- `executeNPCTrade`
- `findNearbyNPCs`
- `greet`
- `initiateNPCTrade`

**npc/life/social/Rumor.java**
- `getCredibility`
- `getDaysRemaining`
- `getExpirationDay`
- `getSourceNPC`
- `getSpreadCount`
- `recordSpread`
- `setExpirationDay`

**npc/life/social/RumorNetwork.java**
- `calculateReputationFromRumors`
- `getMostSevereRumor`
- `getRumorsKnownByNPC`
- `getRumorsOfType`
- `hasCrimeRumors`
- `hasNegativeRumors`
- `removeNetwork`

**npc/life/witness/BriberySystem.java**
- `shouldRetry`

**npc/life/witness/CrimeEventHandler.java**
- `registerDrugDealing`
- `registerDrugUse`
- `registerEvadingPolice`
- `registerFraud`
- `registerRobbery`
- `registerTheft`
- `registerTrespassing`
- `registerVandalism`

**npc/life/witness/CrimeType.java**
- `getBaseReportChance`
- `isDrugRelated`
- `isPropertyCrime`
- `isTrafficRelated`

**npc/life/witness/WitnessManager.java**
- `getBounty`
- `isRepeatOffender`
- `isWanted`
- `reduceBounty`
- `removeFromWantedList`

**npc/life/witness/WitnessReport.java**
- `getBribeAmount`
- `getGameDay`
- `getMinimumBribeAmount`
- `getReportId`
- `getVictimUUID`
- `getWitnessCredibility`
- `isUsableAsEvidence`

**npc/life/world/WorldEvent.java**
- `getRadius`
- `setEpicenter`
- `setIntensity`
- `setRadius`

**npc/life/world/WorldEventManager.java**
- `getCombinedMoodEffect`
- `getEvent`
- `isCrisisActive`
- `isEventActive`
- `startLocalEvent`

**npc/life/world/WorldEventType.java**
- `getMinDuration`

**npc/menu/MerchantShopMenu.java**
- `getMerchant`

**npc/network/DeltaSyncNPCNamesPacket.java**
- `getNames`
- `getOperation`

**npc/pathfinding/NPCPathNavigation.java**
- `isBlockWalkable`

**npc/personality/NPCPersonalityTrait.java**
- `shouldCallPolice`
- `shouldGiveFreeItem`

**npc/personality/NPCRelationship.java**
- `getTimesHelped`
- `getTimesStolen`
- `getTotalSales`

**npc/personality/NPCRelationshipManager.java**
- `getNPCRelationships`
- `getTopFriendlyRelationships`
- `getTopHostileRelationships`
- `getTotalRelationships`
- `removeNPCRelationships`
- `removePlayerRelationships`
- `removeRelationship`

**player/PlayerSettingsManager.java**
- `updateSettings`

**player/PlayerTracker.java**
- `getServiceContacts`

**production/blockentity/PlantPotBlockEntity.java**
- `getGrowLightQualityBonus`

**production/core/PotType.java**
- `getConsumptionMultiplier`
- `getMaxPlants`

**production/data/PlantPotData.java**
- `addSoilForPlants`
- `getSoilPercentage`
- `getWaterPercentage`
- `setSoil`

**production/growth/PlantGrowthHandlerFactory.java**
- `hasHandler`

**region/PlotArea.java**
- `getRentalEndDate`
- `getRentalStartDate`
- `getRenterUUIDAsUUID`
- `setId`
- `setRentalEndDate`
- `setRentalStartDate`

**region/PlotCache.java**
- `getHits`
- `getInvalidations`
- `getMaxSize`
- `getMisses`

**region/PlotManager.java**
- `getAvailablePlots`
- `getPlotsForRent`
- `getPlotsForSale`
- `getTopRatedPlots`
- `getTotalPlotVolume`
- `hasPlot`
- `removePlotAt`
- `resetCacheStatistics`

**region/PlotProtectionHandler.java**
- `getPlotInfo`

**region/PlotRegion.java**
- `getCreationTime`
- `getEffectiveOwnerUUID`
- `getLastVisited`
- `getRentedSubAreas`
- `getVisitCount`
- `incrementVisitCount`
- `isInSubArea`
- `removeRating`
- `setCreationTime`
- `setLastVisited`
- `setPlotId`
- `setPublic`

**region/PlotType.java**
- `isPrison`

**secretdoors/SecretDoorEventHandler.java**
- `resizeDoor`

**secretdoors/blockentity/ElevatorBlockEntity.java**
- `removeLinkedStation`

**secretdoors/blockentity/HiddenSwitchBlockEntity.java**
- `unlinkDoor`

**secretdoors/mission/SecretDoorMissionAccessManager.java**
- `grantTemporaryLockAccess`
- `revokeTemporaryLockAccess`

**territory/Territory.java**
- `getLastModified`

**territory/TerritoryManager.java**
- `clearTerritoriesByType`
- `getAllTerritories`
- `getTerritoriesByOwner`
- `getTerritoriesByType`

**territory/TerritoryTracker.java**
- `cleanupAll`

**tobacco/blockentity/AbstractDryingRackBlockEntity.java**
- `extractAllDriedLeaves`
- `getAverageDryingPercentage`

**tobacco/blockentity/AbstractFermentationBarrelBlockEntity.java**
- `extractAllFermentedLeaves`

**tobacco/blockentity/AbstractPackagingTableBlockEntity.java**
- `getConsumerPos`

**tobacco/business/NPCAddictionProfile.java**
- `decreasePreference`
- `getInterestLevel`
- `getPriceToleranceMultiplier`
- `increasePreference`
- `isInterestedIn`

**tobacco/business/NPCBusinessMetrics.java**
- `setDemand`
- `setLastPurchaseDay`

**tobacco/business/NPCPurchaseDecision.java**
- `getDealHistoryScore`
- `getDemandScore`
- `getMoodScore`
- `getRandomBonus`
- `getReputationScore`
- `getSatisfactionScore`
- `getTimeScore`

**tobacco/business/NegotiationEngine.java**
- `getMaxAcceptable`
- `getMinAcceptable`

**tobacco/business/NegotiationScoreCalculator.java**
- `getAddictionScore`
- `getGlobalRepScore`
- `getGlobalReputation`
- `getNpcRelationScore`
- `getPersonalityScore`
- `getWalletScore`

**tobacco/business/NegotiationState.java**
- `calculatePriceZone`
- `canContinue`
- `completeDeal`
- `getHeat`
- `getLastCounterOffer`
- `getMoodPercent`
- `hasEnded`
- `isAborted`
- `isDealMade`
- `isLastRound`
- `nextRound`
- `setNPCResponse`

**tobacco/business/Purchase.java**
- `fromNBT`
- `toNBT`

**tobacco/items/WateringCanItem.java**
- `createEmpty`

**tobacco/menu/TobaccoNegotiationMenu.java**
- `containsDrugType`
- `getDrugTypeInSlot`
- `getPlayerInventory`
- `getSelectedSlot`

**tobacco/network/PurchaseDecisionSyncPacket.java**
- `getNpcWallet`

**tobacco/screen/TobaccoNegotiationScreen.java**
- `updateScoreData`

**towing/MembershipData.java**
- `resetTows`

**towing/MembershipManager.java**
- `sendPaymentWarnings`

**towing/TowingServiceRegistry.java**
- `addAllTowingServicesToPlayer`
- `getTowingServicesForPlayer`
- `playerHasService`

**towing/TowingTransaction.java**
- `getMembershipTier`
- `getPlayerPaid`
- `getTotalCost`

**towing/TowingYardManager.java**
- `cleanupOldTransactions`
- `getAverageRevenue`
- `getPlayerVehicles`
- `getSpot`
- `getSpotsAtYard`
- `getTowingCount`
- `getUnpaidInvoice`
- `removeParkingSpot`

**towing/TowingYardParkingSpot.java**
- `getSpotId`

**util/AbstractPersistenceManager.java**
- `getGson`

**util/ConfigCache.java**
- `getEconomyStartBalance`

**util/GsonHelper.java**
- `getCompact`
- `getPretty`
- `isProduction`

**util/HealthCheckManager.java**
- `isAllHealthy`

**util/IncrementalSaveManager.java**
- `getCurrentlySaving`
- `getFullSaves`
- `getIncrementalSaves`
- `getTotalSaves`
- `setBatchSize`
- `setSaveInterval`

**util/InputValidation.java**
- `sanitize`
- `toComponent`
- `validateDialogText`
- `validatePacketString`
- `validatePath`

**util/MoneyFormat.java**
- `formatOneDecimal`

**util/PerformanceMonitor.java**
- `getCompactReport`
- `printReport`
- `recordOperationMs`

**util/PersistenceHelper.java**
- `saveWithTransform`

**util/ThreadPoolManager.java**
- `submitAsync`
- `submitComputation`
- `submitIO`
- `submitRender`

**utility/IUtilityConsumer.java**
- `getCustomConsumption`
- `onUtilityBilled`

**utility/PlotUtilityData.java**
- `getOutstandingElectricityKwh`
- `getOutstandingWaterLiters`

**utility/PlotUtilityManager.java**
- `getPlotDataAt`
- `scanPlotsForConsumers`

**utility/UtilityConsumptionData.java**
- `waterOnly`

**utility/UtilityRegistry.java**
- `getAllConsumers`

**vehicle/blocks/tileentity/TileEntityFuelStation.java**
- `getShopPlotId`
- `getStorage`
- `getTotalFueledThisSession`
- `getTradeAmount`
- `setFuelCounter`
- `setStorage`

**vehicle/entity/vehicle/base/EntityGenericVehicle.java**
- `getHomeSpawnPoint`
- `getVehicleUUID`
- `getWorkshopPosition`

**vehicle/entity/vehicle/base/EntityVehicleBase.java**
- `setBoundingBox`
- `setRot`
- `setXRot`

**vehicle/entity/vehicle/parts/PartModel.java**
- `getModel`

**vehicle/events/RenderEvents.java**
- `onRenderExperienceBar`

**vehicle/fuel/FuelStationRegistry.java**
- `getAllFuelStations`
- `getIdByPosition`
- `unregisterFuelStation`

**vehicle/gui/ContainerWorkshop.java**
- `getWorkshop`

**vehicle/net/WorkshopCartItem.java**
- `getDisplayKey`

**vehicle/vehicle/VehicleOwnershipTracker.java**
- `getVehicleCount`

**vehicle/vehicle/VehicleSpawnRegistry.java**
- `getOccupyingVehicleId`
- `isSpawnPointFree`
- `removeSpawnPoint`

**warehouse/WarehouseBlockEntity.java**
- `getAllSlots`
- `getEmptySlotCount`
- `getFillRate`

**warehouse/client/ClientWarehouseNPCCache.java**
- `hasNPC`
- `removeNPC`

**weapon/attachment/Attachment.java**
- `getSpreadMultiplier`

**weapon/gun/GunItem.java**
- `getAttachment`
- `hasAttachment`

**wine/WineType.java**
- `isRedWine`
- `isWhiteWine`

**wine/items/WineBottleItem.java**
- `getVolumeLiters`

## C. Methoden, die nur Tests aufrufen (47)

- `commands/CommandExecutor.java` – `executePlayerCommandWithMessage` (4× in Tests)
- `economy/AntiExploitManager.java` – `getDailySellVolume` (2× in Tests)
- `economy/AntiExploitManager.java` – `onDataLoadedForTest` (1× in Tests)
- `economy/EconomyManager.java` – `deleteAccount` (2× in Tests)
- `economy/EconomyManager.java` – `getFile` (2× in Tests)
- `economy/EconomyManager.java` – `setFile` (2× in Tests)
- `economy/MemoryCleanupManager.java` – `getOfflinePlayerCount` (8× in Tests)
- `economy/TransactionHistory.java` – `clearTransactions` (3× in Tests)
- `economy/TransactionHistory.java` – `getAllTransactions` (4× in Tests)
- `economy/TransactionHistory.java` – `getTransactionsBetween` (1× in Tests)
- `economy/TransactionHistory.java` – `getTransactionsByType` (4× in Tests)
- `gang/GangReputation.java` – `getStarCount` (1× in Tests)
- `gang/GangReputation.java` – `getStarsForLevel` (2× in Tests)
- `mapview/navigation/graph/RoadGraph.java` – `getNodeAt` (2× in Tests)
- `mapview/navigation/graph/RoadSegment.java` – `containsNode` (2× in Tests)
- `mission/MissionTrackingStore.java` – `getDrivenRemainder` (2× in Tests)
- `mission/MissionTrackingStore.java` – `getVisitedDistrictCount` (3× in Tests)
- `npc/crime/CrimeManager.java` – `decayWantedLevel` (6× in Tests)
- `npc/life/core/NPCEmotions.java` – `getBaselineEmotion` (2× in Tests)
- `npc/life/core/NPCEmotions.java` – `getRemainingTicks` (2× in Tests)
- `npc/life/core/NPCEmotions.java` – `setBaseline` (2× in Tests)
- `npc/life/core/NPCNeeds.java` – `getMostCritical` (6× in Tests)
- `npc/life/core/NPCNeeds.java` – `getOverallSatisfaction` (4× in Tests)
- `npc/life/core/NPCNeeds.java` – `isLow` (4× in Tests)
- `npc/life/core/NPCNeeds.java` – `setSafety` (15× in Tests)
- `npc/life/core/NPCNeeds.java` – `startSleeping` (3× in Tests)
- `npc/life/core/NPCNeeds.java` – `stopSleeping` (2× in Tests)
- `npc/life/core/NPCTraits.java` – `modify` (1× in Tests)
- `npc/life/dialogue/NPCDialogueProvider.java` – `getDialogueForType` (1× in Tests)
- `npc/life/quest/QuestReward.java` – `getMoney` (3× in Tests)
- `npc/life/quest/RedemptionQuestManager.java` – `putQuestForTest` (1× in Tests)
- `npc/life/world/WorldEventManager.java` – `endEvent` (2× in Tests)
- `npc/network/WantedListSyncPacket.java` – `getWantedCount` (1× in Tests)
- `npc/network/WantedListSyncPacket.java` – `getWantedPlayers` (2× in Tests)
- `production/nbt/PlantSerializerFactory.java` – `getSerializer` (5× in Tests)
- `region/PlotManager.java` – `clearAllPlots` (3× in Tests)
- `util/EventHelper.java` – `isEndPhase` (3× in Tests)
- `util/EventHelper.java` – `isServerPlayer` (5× in Tests)
- `util/EventHelper.java` – `isServerSide` (3× in Tests)
- `util/InputValidation.java` – `validatePercentage` (5× in Tests)
- `util/PacketHandler.java` – `handlePacket` (2× in Tests)
- `util/PacketHandler.java` – `handleServerPacketWithErrorHandler` (4× in Tests)
- `util/PerformanceMonitor.java` – `startTimer` (1× in Tests)
- `vehicle/entity/vehicle/components/DamageComponent.java` – `getOilLevel` (7× in Tests)
- `vehicle/entity/vehicle/components/DamageComponent.java` – `getOilPercentage` (6× in Tests)
- `vehicle/entity/vehicle/components/DamageComponent.java` – `isOilLow` (9× in Tests)
- `vehicle/fuel/FuelBillManager.java` – `cleanupOldBills` (2× in Tests)

## D. Öffentliche/geschützte Felder und Konstanten ohne Referenz (282)

**ModCreativeTabs.java**
- `PLOTMOD_TAB`
- `WEAPON_TAB`

**economy/UnifiedPriceCalculator.java**
- `DAILY_FOOD_COST`
- `DEFAULT_TAX_RATE`
- `ILLEGAL_TAX_RATE`

**economy/blocks/EconomyBlocks.java**
- `ATM_BLOCK_ITEM`
- `CASH_BLOCK_ITEM`

**mapview/data/persistence/AsyncPersistenceManager.java**
- `executorService`
- `saveExecutorService`

**mapview/util/MapViewPipelines.java**
- `GUI_TEXTURED_ANY_DEPTH_DST_ALPHA_PIPELINE`
- `GUI_TEXTURED_ANY_DEPTH_PIPELINE`

**meth/blockentity/ReductionKettleBlockEntity.java**
- `TEMP_COLD_MAX`

**npc/events/PoliceVehiclePursuit.java**
- `POLICE_SPEED_MULTIPLIER`

**npc/life/NPCLifeConstants.java**
- `ALERT_TRIGGER_DELAY`
- `ALLIED_FACTION_REP_SHARE_DIVISOR`
- `ALLY_THRESHOLD`
- `BASE_SAFETY_LEVEL`
- `BEHAVIOR_DECISION_INTERVAL`
- `BRAVE_THRESHOLD`
- `BRIBABLE`
- `BRIBERY_DISHONESTY_FACTOR`
- `BRIBERY_GREED_FACTOR`
- `BRIBE_ACCEPTED_REP_LOSS`
- `BRIBE_REJECTED_REP_LOSS_CITIZEN`
- `BRIBE_REJECTED_REP_LOSS_ORDER`
- `COLLECTION_BASE_ITEMS`
- `COLLECTION_EXPERIENCE`
- `COLLECTION_ITEMS_PER_DIFFICULTY`
- `COLLECTION_MONEY`
- `COMPANION_LOW_LOYALTY_REP_LOSS`
- `COMPANION_LOYALTY_CHECK_INTERVAL`
- `COMPANION_NEGLECT_THRESHOLD`
- `COMPANION_OWNER`
- `COMPANION_RECRUIT_REP`
- `COMPANION_RESPAWN_COOLDOWN`
- `COURAGEOUS_REPORT_BONUS`
- `CREDIBILITY_LOSS_PER_SPREAD`
- `CRIME_CITIZEN_REP_LOSS_MULT`
- `CRIME_MEMORY_IMPORTANCE_BONUS`
- `CRIME_MERCHANT_REP_LOSS_MULT`
- `CRIME_ORDER_REP_LOSS_MULT`
- `CRIME_SEVERITY_REPORT_BONUS`
- `CRIME_SUSPICIOUS_INTENSITY_MULT`
- `CRIME_UNDERGROUND_REP_GAIN_MULT`
- `CRISIS_MULTIPLIER`
- `DELIVERY_BASIC_MONEY`
- `DELIVERY_BASIC_REP`
- `DELIVERY_URGENT_MONEY`
- `DELIVERY_URGENT_REP`
- `DETECTION_RANGE`
- `DETECTION_RANGE_SQR`
- `DIFFICULTY_SCALING_FACTOR`
- `ELIMINATION_BASE_KILLS`
- `ELIMINATION_KILLS_PER_DIFFICULTY`
- `ELIMINATION_MONEY`
- `ELIMINATION_REP`
- `EMERGENCY_MODE_DURATION`
- `ENEMY_FACTION_CRIME_REP_DIVISOR`
- `ENEMY_FACTION_NEGATIVE_REP_DIVISOR`
- `ENEMY_THRESHOLD`
- `ESCORT_MONEY`
- `ESCORT_REP`
- `EXPERIENCE_LEVEL_BASE`
- `FEARFUL_INTENSITY_MULTIPLIER`
- `FEARFUL_THRESHOLD`
- `FEAR_THRESHOLD_MULTIPLIER`
- `FLEE_SAFETY_THRESHOLD`
- `FLEE_TARGET_DISTANCE`
- `FRIEND`
- `HIDE_COURAGE_THRESHOLD`
- `HIDE_SAFETY_THRESHOLD`
- `HIDE_SPOT_REACH_RADIUS_SQR`
- `HIDE_SPOT_SEARCH_RANGE_MAX`
- `HIDE_SPOT_SEARCH_RANGE_MIN`
- `HIDING_SAFETY_THRESHOLD`
- `HIGH_THRESHOLD`
- `INCAPACITY_HEALTH_RECOVERY_RATIO`
- `INITIAL_EXPERIENCE`
- `INITIAL_LEVEL`
- `INITIAL_LOYALTY`
- `INITIAL_SATISFACTION`
- `INVESTIGATE_COURAGE_THRESHOLD`
- `INVESTIGATE_HONESTY_THRESHOLD`
- `INVESTIGATE_OBSERVATION_DURATION`
- `INVESTIGATE_RANDOM_SEARCH_RADIUS`
- `INVESTIGATE_REACH_RADIUS_SQR`
- `INVESTIGATION_MONEY`
- `INVESTIGATION_REP`
- `LEVEL_UP_HEALTH_BONUS`
- `LEVEL_UP_LOYALTY_BONUS`
- `LOCATION_RANDOM_OFFSET_LARGE`
- `LOCATION_RANDOM_OFFSET_MEDIUM`
- `LOCATION_RANDOM_OFFSET_SMALL`
- `MAX_ALERT_POLICE_DURATION`
- `MAX_DAILY_SUMMARY_DAYS`
- `MAX_FLEE_DURATION_SECONDS`
- `MAX_HIDE_DURATION_SECONDS`
- `MAX_INVESTIGATE_DURATION_SECONDS`
- `MAX_PLAYER_PROFILES`
- `MAX_RUMOR_DURATION_DAYS`
- `MAX_TRANSACTION_REP_GAIN`
- `MEMORY_IMPORTANCE_BONUS`
- `MIN_CREDIBILITY_THRESHOLD`
- `NEEDS_UPDATE_INTERVAL`
- `NEGOTIATION_MONEY`
- `NEGOTIATION_REP`
- `NPC_DEATH_REP_LOSS_CITIZEN`
- `NPC_DEATH_REP_LOSS_MERCHANT`
- `NPC_DEATH_REP_LOSS_ORDER`
- `NPC_INTERACTION_COOLDOWN`
- `POLICE_CALLED`
- `QUEST_COMPLETER`
- `QUEST_DIFFICULT_EXTRA_REP`
- `QUEST_FAILED_REP_LOSS`
- `RANDOMIZE_STDDEV`
- `REINFORCEMENT_BONUS`
- `REPEAT_OFFENDER_THRESHOLD`
- `REPORT_CHANCE_MULTIPLIER`
- `RUMOR_BRIBE_REJECTED_DURATION`
- `RUMOR_BRIBE_REJECTED_IMPORTANCE`
- `RUMOR_COMPANION_RECRUIT_DURATION`
- `RUMOR_COMPANION_RECRUIT_IMPORTANCE`
- `RUMOR_NPC_DEATH_DURATION`
- `RUMOR_NPC_DEATH_IMPORTANCE`
- `RUMOR_QUEST_COMPLETE_DURATION`
- `RUMOR_QUEST_COMPLETE_IMPORTANCE`
- `RUMOR_TRADE_DURATION`
- `RUMOR_TRADE_IMPORTANCE`
- `SAFE_SAFETY_THRESHOLD`
- `SATISFACTION_DECAY_PER_SECOND`
- `SATISFACTION_INCREASE`
- `SEVERE_CRIME_FEARFUL_MULT`
- `SEVERITY_FOR_WANTED_LIST`
- `SHORTAGE_MULTIPLIER`
- `SPREAD_DECAY_FACTOR`
- `SURPLUS_MULTIPLIER`
- `SUSPICIOUS_INTENSITY_MULTIPLIER`
- `THREAT_CLOSE_DISTANCE`
- `THREAT_FEARFUL_INTENSITY_MULT`
- `THREAT_MEMORY_IMPORTANCE_BONUS`
- `THREAT_SAFETY_REDUCTION_MULT`
- `TICKS_PER_GAME_DAY`
- `TICKS_PER_HOUR`
- `TICKS_PER_SECOND`
- `TOTAL_ALERT_DURATION`
- `TRADE_MODIFIER_NEGATIVE`
- `TRADE_MODIFIER_POSITIVE`
- `TRADE_REP_THRESHOLD`
- `TRADE_RUMOR_THRESHOLD`
- `TRANSFER_LOYALTY_PENALTY`
- `UNDERGROUND_DELIVERY_MONEY`
- `UNDERGROUND_DELIVERY_REP`
- `UNFAIR_TRANSACTION_REP_LOSS`
- `VERY_BRAVE_THRESHOLD`
- `VERY_FEARFUL_THRESHOLD`
- `VIOLENT`

**npc/life/social/NPCInteractionManager.java**
- `MAX_CONCURRENT_INTERACTIONS`

**npc/life/witness/BriberySystem.java**
- `BASE_SUCCESS_CHANCE`

**region/blocks/PlotBlocks.java**
- `INDUSTRIAL_FLOOR_ITEM`
- `PLOT_INFO_BLOCK_ITEM`

**secretdoors/SecretDoors.java**
- `ELEVATOR_ITEM`
- `HATCH_ITEM`
- `HIDDEN_SWITCH_STONE_ITEM`
- `SECRET_DOOR_ITEM`

**tobacco/business/TobaccoBusinessConstants.java**
- `ABORT_RISK_IMPATIENT`
- `ABORT_RISK_NEUTRAL`
- `ABORT_RISK_PATIENT`
- `ABORT_RISK_VERY_IMPATIENT`
- `ABORT_RISK_VERY_PATIENT`
- `ABSURD_OFFER_THRESHOLD`
- `ACCEPT_CHANCE_BASE`
- `ACCEPT_CHANCE_REPUTATION_WEIGHT`
- `ACCEPT_CHANCE_SATISFACTION_WEIGHT`
- `ADDICTION_NORMALIZER`
- `ADDICTION_THRESHOLD`
- `ARREST_TIMER_TIMEOUT_MS`
- `BIG_COST`
- `BIG_MULTIPLIER`
- `BIG_PURCHASE_BONUS_1`
- `BIG_PURCHASE_BONUS_2`
- `BIG_PURCHASE_THRESHOLD_1`
- `BIG_PURCHASE_THRESHOLD_2`
- `BIG_SALE_THRESHOLD`
- `BIG_SLOTS`
- `BUDGET_POINTS_HIGH`
- `BUDGET_POINTS_LOW`
- `BUDGET_POINTS_MEDIUM`
- `BUDGET_POINTS_VERY_HIGH`
- `BUDGET_USAGE_HIGH`
- `BUDGET_USAGE_LOW`
- `BUDGET_USAGE_MEDIUM`
- `BUDGET_USAGE_VERY_HIGH`
- `COUNTER_OFFER_MULTIPLIER`
- `DEAL_HISTORY_BASE_SCORE`
- `DEAL_HISTORY_DAYS`
- `DEAL_HISTORY_MAX_SCORE`
- `DEFAULT_NEUTRAL_REPUTATION`
- `DEMAND_SCORE_HIGH`
- `DEMAND_SCORE_LOW`
- `DEMAND_SCORE_MEDIUM`
- `ESTIMATED_PRICE_PER_GRAM`
- `FINE_PER_WANTED_LEVEL`
- `FRIENDLY_DISCOUNT`
- `FRIENDLY_FREE_CHANCE`
- `FRIENDLY_POLICE_CHANCE`
- `GENEROUS_DISCOUNT`
- `GENEROUS_FREE_CHANCE`
- `GENEROUS_POLICE_CHANCE`
- `GREEDY_FREE_CHANCE`
- `GREEDY_POLICE_CHANCE`
- `GREEN_ZONE_MAX`
- `GREEN_ZONE_MIN`
- `HIGH_MULTIPLIER`
- `HIGH_OFFER_COUNTER_MULTIPLIER`
- `HOME_TIME`
- `HOSTILE_FREE_CHANCE`
- `HOSTILE_POLICE_CHANCE`
- `LOW_MULTIPLIER`
- `MAX_ACCEPTABLE_DISCOUNT`
- `MAX_GRAMS_REP_0`
- `MAX_GRAMS_REP_20`
- `MAX_GRAMS_REP_40`
- `MAX_GRAMS_REP_60`
- `MAX_GRAMS_REP_80`
- `MEDIUM_MULTIPLIER`
- `MIN_TRANSFER_FEE`
- `MOOD_FACTORS_COUNT`
- `NEGATIVE_RELATIONSHIP_FACTOR`
- `PER_ROUND_BASE`
- `POSITIVE_RELATIONSHIP_FACTOR`
- `PRICE_TOLERANCE_HIGH_INTEREST`
- `PRICE_TOLERANCE_LOW_INTEREST`
- `PRICE_TOLERANCE_MEDIUM_INTEREST`
- `PRICE_TOLERANCE_NO_INTEREST`
- `PRICE_TOLERANCE_VERY_HIGH_INTEREST`
- `RANDOM_BONUS_CENTER`
- `RANDOM_BONUS_RANGE`
- `REPUTATION_SCORE_MULTIPLIER`
- `ROLL_THRESHOLD_LIKELY_BUY`
- `ROLL_THRESHOLD_MAYBE_BUY`
- `ROLL_THRESHOLD_NO_BUY`
- `ROUND_FACTOR_FOR_ABORT`
- `SATISFACTION_SCORE_MULTIPLIER`
- `SCORE_BONUS_HIGH_INTEREST`
- `SCORE_BONUS_LOW_INTEREST`
- `SCORE_BONUS_MEDIUM_INTEREST`
- `SCORE_BONUS_NO_INTEREST`
- `SCORE_BONUS_VERY_HIGH_INTEREST`
- `SCORE_PERCENT_NORMALIZER`
- `SMALL_COST`
- `SMALL_MULTIPLIER`
- `SMALL_SLOTS`
- `SUSPICIOUS_FREE_CHANCE`
- `SUSPICIOUS_POLICE_CHANCE`
- `TIME_AFTERNOON_END`
- `TIME_EVENING_END`
- `TIME_MORNING_END`
- `TIME_NIGHT_END`
- `TIME_SCORE_AFTERNOON`
- `TIME_SCORE_EVENING`
- `TIME_SCORE_LATE_NIGHT`
- `TIME_SCORE_MORNING`
- `TIME_SCORE_NIGHT`
- `TRAIT_ROLL_FRIENDLY`
- `TRAIT_ROLL_GREEDY`
- `TRAIT_ROLL_NEUTRAL`
- `TRAIT_ROLL_SUSPICIOUS`
- `WORK_END_TIME`
- `YELLOW_ZONE_MAX`
- `YELLOW_ZONE_MIN`

**tobacco/menu/TobaccoNegotiationMenu.java**
- `HOTBAR_SLOT_END`

**util/InputValidation.java**
- `MAX_DESCRIPTION_LENGTH`

**util/ModConstants.java**
- `PROCESSING_SYNC_CYCLE`
- `PROCESSING_TICK_INTERVAL`

**vehicle/sounds/ModSounds.java**
- `FUEL_STATION_ATTENDANT`
- `GENERATOR`

**weapon/sound/WeaponSounds.java**
- `EMPTY_CLICK`

**weapon/util/WeaponNBT.java**
- `ATTACHMENT_ACCURACY`
- `ATTACHMENT_DAMAGE`
- `ATTACHMENT_SOUND`
- `ATTACHMENT_SPREAD`
- `ATTACHMENT_TYPE`

## E. Ressourcen ohne Referenz

### Texturen (29)

- `textures/gui/merchant_shop.png`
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
- `textures/particle/grenade_smoke_puff.png`

### Modelle (5)

- `models/block/slope.json`
- `models/block/block_big.json`
- `models/item/bio_diesel.json`
- `models/item/worker_spawn_egg_model.json`
- `models/item/path_staff_model.json`

## F. Übersetzungsschlüssel ohne direkte Referenz

### Mögliche dynamische Treffer (Präfix-Konkatenation im Code, 274)

- `achievement.category.combat`
- `achievement.category.drugs`
- `achievement.category.economy`
- `achievement.category.exploration`
- `achievement.category.social`
- `block.schedulemc.arabica_coffee_pot`
- `block.schedulemc.coffee_plant`
- `block.schedulemc.diesel`
- `block.schedulemc.excelsa_coffee_pot`
- `block.schedulemc.fuel_station_top`
- `block.schedulemc.liberica_coffee_pot`
- `block.schedulemc.robusta_coffee_pot`
- `block.schedulemc.workshop`
- `entity.schedulemc.vehicle`
- `enum.achievement_category.crime`
- `enum.achievement_category.desc.crime`
- `enum.achievement_category.desc.economy`
- `enum.achievement_category.desc.exploration`
- `enum.achievement_category.desc.production`
- `enum.achievement_category.desc.social`
- `enum.achievement_category.economy`
- `enum.achievement_category.exploration`
- `enum.achievement_category.production`
- `enum.achievement_category.social`
- `enum.achievement_tier.bronze`
- `enum.achievement_tier.diamond`
- `enum.achievement_tier.gold`
- `enum.achievement_tier.platinum`
- `enum.achievement_tier.silver`
- `enum.bank_category.banker`
- `enum.bank_category.credit_advisor`
- `enum.bank_category.stock_market`
- `enum.blotter_design.bicycle`
- `enum.blotter_design.eye`
- `enum.blotter_design.lightning`
- `enum.blotter_design.mandala`
- `enum.blotter_design.mushroom`
- `enum.blotter_design.skull`
- `enum.blotter_design.star`
- `enum.blotter_design.sun`
- `enum.climate_lamp_tier.large`
- `enum.climate_lamp_tier.medium`
- `enum.climate_lamp_tier.small`
- `enum.credit_loan_type.desc.premium`
- `enum.credit_loan_type.desc.standard`
- `enum.credit_loan_type.desc.starter`
- `enum.credit_loan_type.desc.vip`
- `enum.credit_loan_type.premium`
- `enum.credit_loan_type.standard`
- `enum.credit_loan_type.starter`
- `enum.credit_loan_type.vip`
- `enum.credit_rating.a`
- `enum.credit_rating.aa`
- `enum.credit_rating.aaa`
- `enum.credit_rating.b`
- `enum.credit_rating.bb`
- `enum.credit_rating.bbb`
- `enum.credit_rating.c`
- `enum.credit_rating.cc`
- `enum.credit_rating.ccc`
- `enum.credit_rating.d`
- `enum.crime_type.aggravated_assault`
- `enum.crime_type.armed_violence`
- `enum.crime_type.arson`
- `enum.crime_type.assault`
- `enum.crime_type.black_market`
- `enum.crime_type.bribery`
- `enum.crime_type.burglary`
- `enum.crime_type.drug_dealing_large`
- `enum.crime_type.drug_dealing_small`
- `enum.crime_type.drug_trafficking`
- `enum.crime_type.drug_use`
- `enum.crime_type.evading_police`
- `enum.crime_type.fraud`
- `enum.crime_type.gang_violence`
- `enum.crime_type.hit_and_run`
- `enum.crime_type.murder`
- `enum.crime_type.petty_theft`
- `enum.crime_type.police_assault`
- `enum.crime_type.prison_escape`
- `enum.crime_type.reckless_driving`
- `enum.crime_type.robbery`
- `enum.crime_type.shoplifting`
- `enum.crime_type.terrorism`
- `enum.crime_type.theft`
- `enum.crime_type.threat`
- `enum.crime_type.traffic_violation`
- `enum.crime_type.trespassing`
- `enum.crime_type.vandalism`
- `enum.demand_level.high`
- `enum.demand_level.low`
- `enum.demand_level.medium`
- `enum.manure_bag_type.large`
- `enum.manure_bag_type.medium`
- `enum.manure_bag_type.small`
- `enum.merchant_category.car_dealer`
- `enum.merchant_category.gas_station`
- `enum.merchant_category.grocery`
- `enum.merchant_category.hardware_store`
- `enum.merchant_category.illegal_dealer`
- `enum.merchant_category.staff_management`
- `enum.merchant_category.weapons_dealer`
- `enum.npc_type.bank`
- `enum.npc_type.citizen`
- `enum.npc_type.merchant`
- `enum.npc_type.police`
- `enum.npc_type.tow_truck_driver`
- `enum.pill_color.blau`
- `enum.pill_color.gelb`
- `enum.pill_color.gruen`
- `enum.pill_color.lila`
- `enum.pill_color.orange`
- `enum.pill_color.pink`
- `enum.pill_color.rot`
- `enum.pill_color.weiss`
- `enum.pill_design.diamant`
- `enum.pill_design.herz`
- `enum.pill_design.peace`
- `enum.pill_design.schmetterling`
- `enum.pill_design.skull`
- `enum.pill_design.star`
- `enum.pill_design.superman`
- `enum.pill_design.tesla`
- `enum.plot_type.commercial`
- `enum.plot_type.government`
- `enum.plot_type.industrial`
- `enum.plot_type.prison`
- `enum.plot_type.public`
- `enum.plot_type.residential`
- `enum.plot_type.shop`
- `enum.plot_type.towing_yard`
- `enum.quality.desc.good`
- `enum.quality.desc.legendary`
- `enum.quality.desc.poor`
- `enum.quality.desc.very_good`
- `enum.quality.good`
- `enum.quality.legendary`
- `enum.quality.poor`
- `enum.quality.very_good`
- `enum.service_category.notdienst`
- `enum.service_category.pannenhilfe`
- `enum.service_category.taxi`
- `enum.service_category.towing_service`
- `enum.soil_bag_type.large`
- `enum.soil_bag_type.medium`
- `enum.soil_bag_type.small`
- `enum.temperature_mode.cold`
- `enum.temperature_mode.off`
- `enum.temperature_mode.warm`
- `enum.transaction_type.admin_give`
- `enum.transaction_type.admin_set`
- `enum.transaction_type.admin_take`
- `enum.transaction_type.atm_deposit`
- `enum.transaction_type.atm_fee`
- `enum.transaction_type.atm_withdraw`
- `enum.transaction_type.bond_maturity`
- `enum.transaction_type.bond_purchase`
- `enum.transaction_type.daily_reward`
- `enum.transaction_type.death_fee`
- `enum.transaction_type.insurance_payment`
- `enum.transaction_type.insurance_payout`
- `enum.transaction_type.interest`
- `enum.transaction_type.interest_savings`
- `enum.transaction_type.loan_disbursement`
- `enum.transaction_type.loan_interest`
- `enum.transaction_type.loan_repayment`
- `enum.transaction_type.npc_purchase`
- `enum.transaction_type.other`
- `enum.transaction_type.overdraft_fee`
- `enum.transaction_type.overdraft_repay_savings`
- `enum.transaction_type.overdraft_repay_wallet`
- `enum.transaction_type.plot_purchase`
- `enum.transaction_type.plot_rent`
- `enum.transaction_type.plot_sale`
- `enum.transaction_type.prison_debt_cleared`
- `enum.transaction_type.savings_deposit`
- `enum.transaction_type.savings_withdraw`
- `enum.transaction_type.state_spending`
- `enum.transaction_type.state_subsidy`
- `enum.transaction_type.tax_income`
- `enum.transaction_type.tax_property`
- `enum.transaction_type.tax_sales`
- `enum.transaction_type.tax_speculation`
- `enum.transaction_type.tax_vat`
- `enum.transaction_type.transfer`
- `enum.transaction_type.transfer_fee`
- `enum.transaction_type.vehicle_purchase`
- `enum.transaction_type.workshop_fee`
- `gui.achievement_config.cat.crime`
- `gui.achievement_config.cat.economy`
- `gui.achievement_config.cat.exploration`
- `gui.achievement_config.cat.production`
- `gui.achievement_config.cat.social`
- `gui.achievement_config.unit.count`
- `gui.achievement_config.unit.days`
- `gui.achievement_config.unit.euro`
- `gui.achievement_config.unit.percent`
- `gui.achievement_config.unit.stars`
- `item.soil_bag.empty`
- `item.soil_bag.full`
- `item.soil_bag.large`
- `item.soil_bag.medium`
- `item.soil_bag.placed`
- `item.soil_bag.small`
- `lock.info.key_tier.0`
- `lock.info.key_tier.1`
- `lock.info.key_tier.2`
- `lock.info.key_tier.unknown`
- `lock.lock_tier.high_security`
- `lock.lock_tier.security`
- `lock.lock_tier.simple`
- `lock.origin.copy`
- `lock.origin.original`
- `lock.origin.stolen`
- `lock.tier.copper`
- `lock.tier.iron`
- `lock.tier.netherite`
- `lock.type.combination`
- `lock.type.dual`
- `lock.type.high_security`
- `lock.type.security`
- `lock.type.simple`
- `tobacco.negotiation.accept_1`
- `tobacco.negotiation.accept_2`
- `tobacco.negotiation.accept_3`
- `tobacco.negotiation.blocked`
- `tobacco.negotiation.compromise`
- `tobacco.negotiation.counter_1`
- `tobacco.negotiation.counter_2`
- `tobacco.negotiation.counter_3`
- `tobacco.negotiation.hint_annoyed`
- `tobacco.negotiation.hint_impatient`
- `tobacco.negotiation.meet_middle_1`
- `tobacco.negotiation.meet_middle_2`
- `tobacco.negotiation.mood_abort_1`
- `tobacco.negotiation.mood_abort_2`
- `tobacco.negotiation.mood_abort_3`
- `tobacco.negotiation.mood_abort_4`
- `tobacco.negotiation.mood_abort_5`
- `tobacco.negotiation.outrageous`
- `tobacco.negotiation.too_low`
- `tooltip.lsd.dosage.good.description`
- `tooltip.lsd.dosage.legendary.description`
- `tooltip.lsd.dosage.poor.description`
- `tooltip.lsd.dosage.very_good.description`
- `towing.membership.tier.bronze`
- `towing.membership.tier.gold`
- `towing.membership.tier.silver`
- `vehicle_name.big_wood`
- `vehicle_name.limousine`
- `vehicle_name.sport`
- `vehicle_name.sports`
- `vehicle_name.suv`
- `vehicle_name.transporter`
- `vehicle_name.truck`
- `vehicle_name.van`
- `vehicle_name.wood`
- `vehicle_short_name.big_wood`
- `vehicle_short_name.limousine`
- `vehicle_short_name.sport`
- `vehicle_short_name.sports`
- `vehicle_short_name.suv`
- `vehicle_short_name.transporter`
- `vehicle_short_name.truck`
- `vehicle_short_name.van`
- `vehicle_short_name.wood`
- `vehicle_variant.oak`
- `vehicle_variant.standard`
- `vehicle_variant.white`
- `warehouse.stock_level.empty`
- `warehouse.stock_level.high`
- `warehouse.stock_level.low`
- `warehouse.stock_level.normal`
- `warehouse.stock_level.overfilled`

### Ohne Referenz (2083)

- `app.bank.amount_label`
- `app.bank.available`
- `app.bank.balance_label`
- `app.bank.expenses`
- `app.bank.income`
- `app.bank.limit`
- `app.bank.max`
- `app.bank.new_standing_order`
- `app.bank.recipient`
- `app.bank.recipient_name`
- `app.bank.statistics_title`
- `app.bank.transactions`
- `app.chat.back`
- `app.chat.online`
- `app.contacts.contact_1`
- `app.contacts.contact_2`
- `app.contacts.saved_contacts`
- `app.contacts.title`
- `app.crime_stats.back`
- `app.crime_stats.title`
- `app.dealer.available_dealers`
- `app.dealer.dealer_1`
- `app.dealer.dealer_2`
- `app.dealer.title`
- `app.order.active_orders`
- `app.order.no_orders`
- `app.order.title`
- `app.settings.abandon_info`
- `app.settings.abandon_plot`
- `app.settings.abandon_warning`
- `app.settings.account_balance_title`
- `app.settings.back`
- `app.settings.current`
- `app.settings.daily`
- `app.settings.days`
- `app.settings.description_title`
- `app.settings.electricity_warning`
- `app.settings.header`
- `app.settings.monthly`
- `app.settings.no_description`
- `app.settings.no_plot`
- `app.settings.no_property`
- `app.settings.no_trusted`
- `app.settings.not_your_plot`
- `app.settings.plot_count`
- `app.settings.plot_name_title`
- `app.settings.police_heat_info1`
- `app.settings.police_heat_info2`
- `app.settings.police_heat_threshold`
- `app.settings.police_heat_title`
- `app.settings.property_title`
- `app.settings.range`
- `app.settings.running_costs_title`
- `app.settings.sale_rent_title`
- `app.settings.stand_on_plot`
- `app.settings.status`
- `app.settings.tab_account`
- `app.settings.tab_notifications`
- `app.settings.tab_plot`
- `app.settings.threshold_info1`
- `app.settings.threshold_info2`
- `app.settings.thresholds_title`
- `app.settings.title`
- `app.settings.trusted_players_title`
- `app.settings.utility_warnings`
- `app.settings.utility_warnings_title`
- `app.settings.warnings_info1`
- `app.settings.warnings_info2`
- `app.settings.water_warning`
- `app.settings.weekly`
- `block.atm.no_money_for_fee`
- `block.atm.not_enough_cash`
- `block.atm.not_enough_money`
- `block.big_fermentation_barrel.header`
- `block.big_fermentation_barrel.progress`
- `block.big_fermentation_barrel.ready`
- `block.climate_lamp.auto_info`
- `block.crack_cooker.add_materials`
- `block.crack_cooker.bad_burnt`
- `block.crack_cooker.bad_early`
- `block.crack_cooker.baking_soda_added`
- `block.crack_cooker.baking_soda_count`
- `block.crack_cooker.cocaine_added`
- `block.crack_cooker.cocaine_grams`
- `block.crack_cooker.cooking_percent`
- `block.crack_cooker.cooking_progress`
- `block.crack_cooker.cooking_started`
- `block.crack_cooker.crack_removed`
- `block.crack_cooker.empty`
- `block.crack_cooker.fishscale`
- `block.crack_cooker.good`
- `block.crack_cooker.need_baking_soda`
- `block.crack_cooker.shift_to_start`
- `block.crack_cooker.standard`
- `block.crack_cooker.status_cocaine`
- `block.crack_cooker.status_grams`
- `block.crack_cooker.zone_good`
- `block.crack_cooker.zone_perfect`
- `block.crack_cooker.zone_too_early`
- `block.crack_cooker.zone_too_late`
- `block.crystallizer.collected`
- `block.crystallizer.crystal_size`
- `block.crystallizer.filled`
- `block.crystallizer.formation_rate`
- `block.crystallizer.full`
- `block.crystallizer.seed_added`
- `block.curing_jar.buds_added`
- `block.curing_jar.cured_buds`
- `block.curing_jar.days_left`
- `block.curing_jar.days_until_min`
- `block.curing_jar.early_removal`
- `block.curing_jar.empty`
- `block.curing_jar.perfect_buds`
- `block.curing_jar.status_curing`
- `block.curing_jar.status_days`
- `block.dryer.airflow`
- `block.dryer.complete_at`
- `block.dryer.humidity`
- `block.drying_oven.success`
- `block.energy.consumption`
- `block.energy.efficiency`
- `block.energy.generation`
- `block.energy.stored`
- `block.extraction.add_solvent`
- `block.extraction.rate`
- `block.extraction.solvent_level`
- `block.fermentation.barrel_full`
- `block.fermentation.capacity_max`
- `block.fermentation.empty`
- `block.fermentation.fermentation_complete`
- `block.fermentation.finished`
- `block.fermentation.leaf_added`
- `block.fermentation.processing`
- `block.fermentation.shift_extract`
- `block.fermentation_barrel.barrel_full`
- `block.fermentation_barrel.complete`
- `block.fermentation_barrel.duration`
- `block.fermentation_barrel.leaf_added`
- `block.fermentation_barrel.leaf_count`
- `block.fermentation_barrel.quality_chance`
- `block.fermentation_barrel.received`
- `block.fermentation_barrel.received_suffix`
- `block.fermentation_tank.success`
- `block.hash_press.empty`
- `block.hash_press.hash_removed`
- `block.hash_press.min_trim`
- `block.hash_press.pressing`
- `block.hash_press.pressing_percent`
- `block.hash_press.pressing_started`
- `block.hash_press.shift_to_start`
- `block.hash_press.status_expected`
- `block.hash_press.status_expected_grams`
- `block.hash_press.status_trim`
- `block.hash_press.trim_added`
- `block.hash_press.trim_grams`
- `block.lsd.lab.extremely_dangerous`
- `block.lsd.lab.safety_gear_required`
- `block.lsd.lab.synthesizing`
- `block.machine.broken`
- `block.machine.efficiency`
- `block.machine.maintenance_required`
- `block.machine.repaired`
- `block.machine.running`
- `block.machine.stopped`
- `block.machine.wear`
- `block.mdma.presser.pressing`
- `block.mdma.quality_check`
- `block.mdma.synthesizer.synthesizing`
- `block.medium_fermentation_barrel.ready`
- `block.meth.reducer.catalyst_needed`
- `block.meth.reducer.reducing`
- `block.meth.reducer.temperature_critical`
- `block.mixer.homogeneity`
- `block.mixer.rpm`
- `block.mixer.viscosity`
- `block.mushroom.grower.growing`
- `block.mushroom.grower.humidity_low`
- `block.mushroom.grower.substrate_depleted`
- `block.oil_extractor.buds_label`
- `block.oil_extractor.empty`
- `block.oil_extractor.expected_ml`
- `block.oil_extractor.expected_oil`
- `block.oil_extractor.extracting`
- `block.oil_extractor.extracting_percent`
- `block.oil_extractor.extraction_started`
- `block.oil_extractor.material_added`
- `block.oil_extractor.material_added_suffix`
- `block.oil_extractor.material_grams`
- `block.oil_extractor.min_material`
- `block.oil_extractor.oil_removed`
- `block.oil_extractor.shift_to_start`
- `block.oil_extractor.solvent_added`
- `block.oil_extractor.solvent_count`
- `block.oil_extractor.solvent_needed`
- `block.oil_extractor.status`
- `block.oil_extractor.status_grams`
- `block.oil_extractor.status_separator`
- `block.oil_extractor.trim_label`
- `block.pill_press.success`
- `block.plant_pot.already_wet`
- `block.plant_pot.cannabis_planted`
- `block.plant_pot.grape_planted_type`
- `block.plant_pot.mist_added`
- `block.plant_pot.mist_bag_full`
- `block.plant_pot.mist_cultures`
- `block.plant_pot.mist_enough_for`
- `block.plant_pot.no_water`
- `block.plant_pot.seed_planted`
- `block.plant_pot.soil_added_full`
- `block.plant_pot.soil_bag_empty`
- `block.plant_pot.soil_enough_for`
- `block.plant_pot.soil_level`
- `block.plant_pot.soil_plants`
- `block.plant_pot.soil_separator`
- `block.plant_pot.strain_label`
- `block.plant_pot.substrate_level`
- `block.plant_pot.variety_label`
- `block.plant_pot.water_level`
- `block.processing.batch_size`
- `block.processing.contamination_risk`
- `block.processing.cycles`
- `block.processing.energy_low`
- `block.processing.explosion_risk`
- `block.processing.ingredients_missing`
- `block.processing.output_full`
- `block.processing.pressure_high`
- `block.processing.pressure_low`
- `block.processing.quality_bonus`
- `block.processing.recipe_invalid`
- `block.processing.speed`
- `block.processing.success_rate`
- `block.processing.temperature_high`
- `block.processing.temperature_low`
- `block.processing.yield`
- `block.production.already_filled`
- `block.production.collected`
- `block.production.empty`
- `block.production.fill_status`
- `block.production.filled`
- `block.production.full`
- `block.production.processing`
- `block.production.product_not_collected`
- `block.production.ready`
- `block.production.status`
- `block.reaction_kettle.success`
- `block.reduction_kettle.already_filled`
- `block.reduction_kettle.collected`
- `block.reduction_kettle.filled`
- `block.reduction_kettle.title`
- `block.refinery.heat`
- `block.refinery.impurities`
- `block.refinery.stage`
- `block.scoring_machine.amount`
- `block.scoring_machine.content`
- `block.scoring_machine.content_separator`
- `block.scoring_machine.machine_full`
- `block.scoring_machine.opium_extracted`
- `block.scoring_machine.opium_ready`
- `block.scoring_machine.pod_added`
- `block.scoring_machine.pods`
- `block.scoring_machine.power`
- `block.scoring_machine.power_off`
- `block.scoring_machine.power_on`
- `block.scoring_machine.progress`
- `block.scoring_machine.progress_percent`
- `block.scoring_machine.title`
- `block.sink.can_filled`
- `block.sink.can_full`
- `block.sink.info_line1`
- `block.sink.info_line2`
- `block.sink.info_title`
- `block.sink.water_display`
- `block.small_fermentation_barrel.ready`
- `block.storage.access_denied`
- `block.storage.capacity`
- `block.storage.empty`
- `block.storage.full`
- `block.storage.locked`
- `block.storage.unlocked`
- `block.tobacco.cutter.cutting`
- `block.tobacco.dryer.drying`
- `block.tobacco.roller.rolling`
- `block.trim_station.bud_added`
- `block.trim_station.items_extracted`
- `block.trimming_station.buds_added`
- `block.trimming_station.output_taken`
- `block.upgrade.capacity`
- `block.upgrade.efficiency`
- `block.upgrade.installed`
- `block.upgrade.quality`
- `block.upgrade.removed`
- `block.upgrade.slot`
- `block.upgrade.speed`
- `block.vacuum_dryer.filled`
- `block.vacuum_dryer.full`
- `block.water_tank.not_enough_water`
- `block.water_tank.water_added`
- `button.vehicle.back`
- `button.vehicle.cancel`
- `button.vehicle.front`
- `button.vehicle.repair_vehicle`
- `button.vehicle.spawn_vehicle`
- `button.vehicle.submit`
- `coffee.grind.coarse`
- `coffee.grind.extra_fine`
- `coffee.grind.fine`
- `coffee.grind.medium`
- `coffee.quality.excellent`
- `coffee.quality.good`
- `coffee.quality.legendary`
- `coffee.quality.poor`
- `coffee.quality.very_good`
- `coffee.roast.dark`
- `coffee.roast.espresso`
- `coffee.roast.light`
- `coffee.roast.medium`
- `command.admin.backup_created`
- `command.admin.backup_restored`
- `command.admin.maintenance_disabled`
- `command.admin.maintenance_enabled`
- `command.admin.player_banned`
- `command.admin.player_kicked`
- `command.admin.player_unbanned`
- `command.admin.reload_failed`
- `command.admin.reload_success`
- `command.admin.whitelist_added`
- `command.admin.whitelist_removed`
- `command.backup.and`
- `command.backup.auto_info`
- `command.backup.available`
- `command.backup.entry`
- `command.backup.footer`
- `command.backup.header`
- `command.backup.last`
- `command.backup.max_info`
- `command.backup.more`
- `command.daily.already_claimed`
- `command.daily.error`
- `command.daily.streak.current`
- `command.daily.streak.header`
- `command.daily.streak.longest`
- `command.daily.streak.next`
- `command.daily.streak.total`
- `command.daily.success`
- `command.daily.success.plural`
- `command.economy.header`
- `command.error`
- `command.health.backup_and_more`
- `command.health.backup_auto_info`
- `command.health.backup_file_detail`
- `command.health.backup_file_info`
- `command.health.backup_footer`
- `command.health.backup_header`
- `command.health.backup_max_info`
- `command.health.backups_available`
- `command.health.divider`
- `command.health.economy_header`
- `command.health.last_error`
- `command.health.latest_backup`
- `command.health.logged`
- `command.health.logged_to_console`
- `command.health.plot_header`
- `command.hospital.info.fee`
- `command.hospital.info.footer`
- `command.hospital.info.header`
- `command.hospital.info.spawn`
- `command.hospital.setfee.success`
- `command.hospital.setspawn.success`
- `command.last_errors`
- `command.money.balance`
- `command.money.balance_negative`
- `command.money.balance_set`
- `command.money.error`
- `command.money.given`
- `command.money.not_enough`
- `command.money.pay.error`
- `command.money.pay.invalid_amount`
- `command.money.pay.not_enough_money`
- `command.money.pay.success.receiver`
- `command.money.pay.success.sender`
- `command.money.pay.to_self`
- `command.money.player_notified_give`
- `command.money.player_notified_set`
- `command.money.player_notified_take`
- `command.money.take.not_enough`
- `command.money.taken`
- `command.npc.info.header`
- `command.npc.info.home`
- `command.npc.info.home.not_set`
- `command.npc.info.home.set`
- `command.npc.info.inventory.header`
- `command.npc.info.inventory.slots`
- `command.npc.info.leisure.empty`
- `command.npc.info.leisure.header`
- `command.npc.info.movement`
- `command.npc.info.movement.disabled`
- `command.npc.info.movement.enabled`
- `command.npc.info.name`
- `command.npc.info.schedule.header`
- `command.npc.info.schedule.home_time`
- `command.npc.info.schedule.work_end`
- `command.npc.info.schedule.work_start`
- `command.npc.info.speed`
- `command.npc.info.type`
- `command.npc.info.wallet.amount`
- `command.npc.info.work`
- `command.npc.info.work.not_set`
- `command.npc.info.work.set`
- `command.npc.inventory.clear.success`
- `command.npc.inventory.clear_slot.success`
- `command.npc.inventory.empty`
- `command.npc.inventory.give.error`
- `command.npc.inventory.give.success`
- `command.npc.inventory.header`
- `command.npc.inventory.no_inventory`
- `command.npc.leisure.add.max_reached`
- `command.npc.leisure.add.success`
- `command.npc.leisure.clear.success`
- `command.npc.leisure.list.empty`
- `command.npc.leisure.list.header`
- `command.npc.leisure.remove.invalid_index`
- `command.npc.leisure.remove.success`
- `command.npc.movement.disabled`
- `command.npc.movement.enabled`
- `command.npc.movement.success`
- `command.npc.movement_disabled`
- `command.npc.movement_enabled`
- `command.npc.movement_set`
- `command.npc.no_npc`
- `command.npc.not_found`
- `command.npc.players_only`
- `command.npc.schedule.home.success`
- `command.npc.schedule.invalid_format`
- `command.npc.schedule.invalid_time`
- `command.npc.schedule.workend.success`
- `command.npc.schedule.workstart.success`
- `command.npc.speed.success`
- `command.npc.wallet.add.success`
- `command.npc.wallet.no_wallet`
- `command.npc.wallet.remove.not_enough`
- `command.npc.wallet.remove.success`
- `command.npc.wallet.set.success`
- `command.npc.wallet.success`
- `command.shop.additem.already_exists`
- `command.shop.additem.success`
- `command.shop.buy.cannot_buy`
- `command.shop.buy.error`
- `command.shop.buy.inventory_full`
- `command.shop.buy.no_stock`
- `command.shop.buy.not_enough_money`
- `command.shop.buy.not_found`
- `command.shop.buy.success`
- `command.shop.create`
- `command.shop.delete`
- `command.shop.info.buy_price`
- `command.shop.info.buyable.no`
- `command.shop.info.buyable.yes`
- `command.shop.info.header`
- `command.shop.info.id`
- `command.shop.info.name`
- `command.shop.info.not_found`
- `command.shop.info.sell_price`
- `command.shop.info.sellable.no`
- `command.shop.info.sellable.yes`
- `command.shop.info.stock.amount`
- `command.shop.info.stock.unlimited`
- `command.shop.item_added`
- `command.shop.item_removed`
- `command.shop.loss`
- `command.shop.menu`
- `command.shop.out_of_stock`
- `command.shop.price_updated`
- `command.shop.prices.buy`
- `command.shop.prices.empty`
- `command.shop.prices.footer`
- `command.shop.prices.header`
- `command.shop.prices.not_buyable`
- `command.shop.prices.not_sellable`
- `command.shop.prices.sell`
- `command.shop.profit`
- `command.shop.revenue`
- `command.shop.sell.cannot_sell`
- `command.shop.sell.error`
- `command.shop.sell.not_enough_items`
- `command.shop.sell.not_found`
- `command.shop.sell.success`
- `command.shop.setprice.not_found`
- `command.shop.setprice.success`
- `command.shop.stock_low`
- `command.shopinvest.no_shops`
- `command.tobacco.give.success`
- `command.tobacco.give.unknown`
- `command.tobacco.info.not_on_pot`
- `command.tobacco.stats.footer`
- `command.tobacco.stats.harvested`
- `command.tobacco.stats.header`
- `command.tobacco.stats.planted`
- `command.tobacco.stats.separator`
- `command.tobacco.stats.sold`
- `command.tobacco.stats.title`
- `command.utility.back_success`
- `command.utility.home_set`
- `command.utility.location_deleted`
- `command.utility.location_saved`
- `command.utility.spawn_set`
- `command.utility.teleport_failed`
- `command.utility.teleport_success`
- `command.utility.warp_created`
- `command.utility.warp_deleted`
- `command.vehicle.damaged`
- `command.vehicle.despawn`
- `command.vehicle.fuel_low`
- `command.vehicle.locked`
- `command.vehicle.refueled`
- `command.vehicle.repaired`
- `command.vehicle.spawn`
- `command.vehicle.unlocked`
- `command.warehouse.no_permission`
- `command.warehouse.not_found`
- `config.label.231_tobacco_options_now_scrollable_organ_14e935d2`
- `config.label.2_bank_system_bfa44a29`
- `config.label.2_general_settings_74ed5187`
- `config.label.2_savings_accounts_809f07f8`
- `config.label.2_tobacco_settings_3192dba3`
- `config.label.3_plot_block_restrictions_32217a85`
- `config.label.4_anti_exploit_47b81d20`
- `config.label.4_raids_scanning_56ee7967`
- `config.label.4_stealing_crime_0d02b6cd`
- `config.label.6_basic_economy_dc1fede4`
- `config.label.6_drying_racks_88c33be6`
- `config.label.6_light_requirements_09a81b34`
- `config.label.6_lvehicle_settings_f3b3ea98`
- `config.label.6_premium_grow_light_50f11da3`
- `config.label.6_produkt_referenzpreise_a23d3a42`
- `config.label.6_rent_system_6d146949`
- `config.label.6_roadblocks_593d1b52`
- `config.label.6_stock_market_78143f82`
- `config.label.6_warehouse_settings_d13748ec`
- `config.label.6_workshop_workshop_0274652a`
- `config.label.7complete_economy_money_system_16_option_8fe40bb9`
- `config.label.7land_property_system_c9fe5d94`
- `config.label.7npc_pathfinding_navigation_ecf1a8f2`
- `config.label.7remove_entries_block_is_no_longer_bille_e60a3baf`
- `config.label.7unified_dynamic_pricing_system_8_option_600eab42`
- `config.label.7vehicle_repair_upgrade_prices_3fd345f8`
- `config.label.7vehicle_stealing_mechanics_4e809409`
- `config.label.7warehouse_delivery_system_9fb7220e`
- `config.label.8all_changes_saved_immediately_26b1b7dc`
- `config.label.8scroll_to_see_all_options_393a7598`
- `config.label.8scroll_to_see_all_police_features_83c8c79b`
- `config.label.8scroll_to_see_all_tobacco_features_9fe8ca7a`
- `config.label.9_dynamic_pricing_8b74b29a`
- `config.label.9_pot_water_capacity_397ee6b6`
- `config.label.9_station_patrol_ad3a74ba`
- `config.label.a_basic_grow_light_74b1cab9`
- `config.label.a_level_system_fbf43f3e`
- `config.label.a_plot_settings_68d9f213`
- `config.label.a_produktionsblock_katalog_3e3275c7`
- `config.label.a_shop_multipliers_bd810782`
- `config.label.a_traffic_violations_1fd1820a`
- `config.label.aallow_533adb79`
- `config.label.account_fine_0f_a5ce5b4c`
- `config.label.advanced_economy_408cd29a`
- `config.label.aenabled_f194630a`
- `config.label.aon_2adbf350`
- `config.label.arrest_cooldown_ds_53964cb4`
- `config.label.arrest_distance_1f_blocks_230e3ec7`
- `config.label.arrival_distance_e_1f_blocks_06c93180`
- `config.label.asuggestion_b2ee43f4`
- `config.label.auto_evict_fa7771b5`
- `config.label.b_advanced_grow_light_a440d3d4`
- `config.label.b_client_settings_a465f74f`
- `config.label.b_recurring_payments_35016395`
- `config.label.b_shop_system_5865639f`
- `config.label.b_utility_consumer_blocks_49cd891f`
- `config.label.b_vehicles_pursuit_7634327b`
- `config.label.back_984c2ee0`
- `config.label.back_cdfc6e09`
- `config.label.backup_radius_d_blocks_f9dfa6bf`
- `config.label.base_xp_d_9827780d`
- `config.label.battery_e_0f_55c84805`
- `config.label.block_doors_2463af0b`
- `config.label.block_restrictions_6a79942f`
- `config.label.blocks_active_6f5c7f39`
- `config.label.buy_multiplier_1fx_785feb91`
- `config.label.c36_police_options_now_scrollable_organi_e7494cdf`
- `config.label.c_detection_arrest_9f30d6ff`
- `config.label.c_fermentation_barrels_9f7e1dbb`
- `config.label.c_ldebug_settings_2afc1cf7`
- `config.label.c_overdraft_dispo_e0b59b98`
- `config.label.c_police_settings_743cdf08`
- `config.label.c_risk_premium_98853c5b`
- `config.label.cannabis_2f_2aedb261`
- `config.label.cdeny_020f768d`
- `config.label.cdisabled_9bc7a552`
- `config.label.ceramic_d_cf081fe9`
- `config.label.client_settings_950ac0cc`
- `config.label.cocaine_2f_c6779ee8`
- `config.label.coff_442cc3ac`
- `config.label.comma_separated_ids_tab_autocomplete_dd578ec1`
- `config.label.comma_separated_ids_tab_autocomplete_mau_0519442c`
- `config.label.confiscation_2fx_f228a77d`
- `config.label.container_depth_d_a3d62081`
- `config.label.cycle_enabled_5997ef9e`
- `config.label.d_bottle_effects_7729a913`
- `config.label.d_economy_cycle_57b807dc`
- `config.label.d_npc_settings_2a569999`
- `config.label.d_tax_system_c9be4b7b`
- `config.label.d_warnings_wanted_1ab0f414`
- `config.label.daily_limit_0f_1a3aab34`
- `config.label.daily_reward_0f_b4793a6c`
- `config.label.debug_log_48592437`
- `config.label.default_price_e_d_b01dc69b`
- `config.label.delivery_interval_e_d_days_9471e0ed`
- `config.label.deposit_limit_0f_244bef31`
- `config.label.detection_radius_d_blocks_97f7e808`
- `config.label.diamond_base_0f_6e956fe3`
- `config.label.dispo_rate_0f_184242ad`
- `config.label.done_b01f4f95`
- `config.label.drying_time_d_ticks_3e5de2ce`
- `config.label.duration_ds_c691b17f`
- `config.label.dynamic_pricing_udps_25827216`
- `config.label.e34_advanced_economy_options_now_scrolla_f7c2a147`
- `config.label.e_achievements_cdf55bc1`
- `config.label.e_advanced_economy_395fa34b`
- `config.label.e_daily_rewards_65292490`
- `config.label.e_economy_settings_c7921850`
- `config.label.e_npc_road_block_lists_17b3ba72`
- `config.label.e_pot_soil_capacity_10840bb4`
- `config.label.e_ratings_system_9de0017e`
- `config.label.e_search_pursuit_9b8d8b32`
- `config.label.early_penalty_0f_421f7c7c`
- `config.label.economy_settings_f5b9bb5f`
- `config.label.emerald_base_0f_48922f43`
- `config.label.eutility_blocks_618aba90`
- `config.label.event_chance_0f_5f28830c`
- `config.label.evidence_multiplier_2a5b5380`
- `config.label.extra_rooms_d_bcdc62c0`
- `config.label.fender_lvl2_e_0f_e6e37c98`
- `config.label.fender_lvl3_e_0f_3b75a51d`
- `config.label.fermenting_d_ticks_1398efe8`
- `config.label.fertilizer_1fx_b17207bd`
- `config.label.flanking_ai_e84e205b`
- `config.label.food_cost_e_0f_7829d510`
- `config.label.gold_base_0f_0d27733e`
- `config.label.golden_d_9f479b9e`
- `config.label.growth_boost_1fx_d2af5298`
- `config.label.growth_speed_1fx_cc5f591f`
- `config.label.heroin_2f_81cc05d6`
- `config.label.illegal_cash_0f_42afb98a`
- `config.label.illegal_xp_1fx_272295a5`
- `config.label.indicator_speed_e_2f_6821697c`
- `config.label.indoor_hiding_3a3f8680`
- `config.label.inspection_e_0f_29bc5b90`
- `config.label.interest_rate_1f_f2fc468d`
- `config.label.iron_d_f250988d`
- `config.label.large_barrel_d_9517f5fe`
- `config.label.large_rack_d_32846e46`
- `config.label.legal_xp_1fx_1348e607`
- `config.label.levels_enabled_ba744ce6`
- `config.label.light_level_d_0837d1bd`
- `config.label.lock_period_d_weeks_deac2324`
- `config.label.max_attempts_e_d_3129e3d5`
- `config.label.max_change_0f_eeda5bbb`
- `config.label.max_days_d_34921895`
- `config.label.max_duration_d_days_cb5b8902`
- `config.label.max_level_d_6387b3ad`
- `config.label.max_mult_e_1fx_d27fd766`
- `config.label.max_per_player_0f_e497ee98`
- `config.label.max_per_player_d_3cda0bcf`
- `config.label.max_per_slot_e_d_items_10fad3f6`
- `config.label.max_price_e_0f_c1798f05`
- `config.label.max_rating_d_8c913e51`
- `config.label.max_roadblocks_d_47b43752`
- `config.label.max_room_size_d_78405b6a`
- `config.label.max_size_e_d_blocks_9b89141a`
- `config.label.max_streak_d_days_c4e298f7`
- `config.label.max_trusted_e_d_d8f9e714`
- `config.label.max_zone_e_1f_c2631d70`
- `config.label.medium_barrel_d_fda52036`
- `config.label.medium_rack_d_e4c35d90`
- `config.label.meth_2f_86c71250`
- `config.label.min_days_d_a4e1087f`
- `config.label.min_deposit_0f_0796aa6e`
- `config.label.min_duration_d_days_d81e6fa9`
- `config.label.min_fine_0f_bc6ea053`
- `config.label.min_light_level_d_45f9637a`
- `config.label.min_mult_e_1fx_81d9cf82`
- `config.label.min_price_0f_3a5dd69b`
- `config.label.min_price_e_0f_d23c69ae`
- `config.label.min_rating_d_35b7a520`
- `config.label.min_size_e_d_blocks_da9e2b9c`
- `config.label.min_zone_e_1f_d7e8c982`
- `config.label.motor_lvl2_e_0f_e7bf057a`
- `config.label.motor_lvl3_e_0f_3a29dcff`
- `config.label.multiple_ratings_d1d634c5`
- `config.label.npc_block_lists_d6bf7a87`
- `config.label.npc_navigation_settings_cad3fe50`
- `config.label.npc_walkable_cdafb518`
- `config.label.oil_change_e_0f_c5e6d6c6`
- `config.label.paint_e_0f_626c3221`
- `config.label.path_update_e_d_ticks_30311dad`
- `config.label.patrol_radius_d_blocks_2635d9fe`
- `config.label.patrol_wait_d_min_872ed370`
- `config.label.plot_block_restrictions_90272454`
- `config.label.plot_settings_ecc8883f`
- `config.label.police_settings_a7a94962`
- `config.label.poster_min_level_d_cab0f2f7`
- `config.label.property_tax_0f_chunk_048e0563`
- `config.label.quality_bonus_0f_d7dc4376`
- `config.label.quality_chance_0f_2323bf9c`
- `config.label.raid_radius_d_blocks_af2000d6`
- `config.label.ratings_enabled_2c411a87`
- `config.label.ref_income_e_0f_a718b623`
- `config.label.refund_e_0f_992cf8e0`
- `config.label.rent_enabled_1329a1ac`
- `config.label.repair_e_0f_60a88fa3`
- `config.label.require_light_55f15fc7`
- `config.label.road_blocks_00b098b6`
- `config.label.roadblocks_c1268c7e`
- `config.label.room_scan_fef60349`
- `config.label.sales_tax_0f_076e1428`
- `config.label.save_f55495e0`
- `config.label.scan_depth_d_0cfbcbbf`
- `config.label.scan_radius_e_d_blocks_67965c48`
- `config.label.schedulemc_configuration_b5d0fad2`
- `config.label.sd_decay_e_3f_944e70ce`
- `config.label.sd_factor_e_1f_f767756b`
- `config.label.search_duration_ds_01ead5c3`
- `config.label.search_radius_d_blocks_a6575ccd`
- `config.label.sell_cooldown_ds_368f205e`
- `config.label.sell_multiplier_1fx_002e08dd`
- `config.label.sell_penalty_0f_ff7ba0bc`
- `config.label.sell_threshold_d_1d74616f`
- `config.label.shop_enabled_f1369af6`
- `config.label.siren_enabled_f0b00aa4`
- `config.label.siren_radius_d_blocks_387ed661`
- `config.label.slot_count_e_d_94e66c14`
- `config.label.small_barrel_d_d89c993b`
- `config.label.small_rack_d_3caacca5`
- `config.label.speed_1fx_b12a8425`
- `config.label.speed_2fx_b36c3a7c`
- `config.label.speed_limit_0f_913fd4cb`
- `config.label.start_balance_0f_5bfe9ddc`
- `config.label.station_radius_d_blocks_4c80e838`
- `config.label.station_wait_d_min_ba1a6d13`
- `config.label.stealing_crime_settings_a84f75b6`
- `config.label.streak_bonus_0f_efceba7c`
- `config.label.suggestion_caad820a`
- `config.label.tank_lvl2_e_0f_7ed88020`
- `config.label.tank_lvl3_e_0f_a34e59a5`
- `config.label.target_update_ds_f8edb3c6`
- `config.label.temp_f475aa40`
- `config.label.terracotta_d_e9ce0efc`
- `config.label.third_person_b95ff6ef`
- `config.label.tires_e_0f_caaa8ea5`
- `config.label.tobacco_enabled_5f45c814`
- `config.label.tobacco_settings_15458ff2`
- `config.label.traffic_violations_62eb5f3b`
- `config.label.transfer_94668ab6`
- `config.label.transfer_limit_0f_bd2335a6`
- `config.label.udps_fbc2a794`
- `config.label.update_e_dmin_e4f5a060`
- `config.label.utility_consumer_blocks_586c4646`
- `config.label.vehicle_chase_7c996090`
- `config.label.volume_e_32c95530`
- `config.label.warehouse_settings_4e271401`
- `config.label.warning_timeout_ds_d43c4957`
- `config.label.warnings_903f8444`
- `config.label.workshop_workshop_settings_bccb5636`
- `config.label.xp_exponent_2f_6bdd7883`
- `config.label.zoom_e_c43cbf17`
- `container.schedulemc.atm`
- `container.schedulemc.large_packaging_table`
- `container.schedulemc.medium_packaging_table`
- `container.schedulemc.merchant_shop`
- `container.schedulemc.npc_interaction`
- `container.schedulemc.npc_spawner`
- `container.schedulemc.packaging_table`
- `container.schedulemc.shop_editor`
- `container.schedulemc.small_packaging_table`
- `container.schedulemc.stealing`
- `container.schedulemc.tobacco_negotiation`
- `enum.cannabis_quality.dank`
- `enum.cannabis_quality.desc.dank`
- `enum.cannabis_quality.desc.exotic`
- `enum.cannabis_quality.desc.mids`
- `enum.cannabis_quality.desc.schwag`
- `enum.cannabis_quality.desc.top_shelf`
- `enum.cannabis_quality.exotic`
- `enum.cannabis_quality.mids`
- `enum.cannabis_quality.schwag`
- `enum.cannabis_quality.top_shelf`
- `enum.crack_quality.desc.fishscale`
- `enum.crack_quality.desc.good`
- `enum.crack_quality.desc.poor`
- `enum.crack_quality.desc.standard`
- `enum.crack_quality.fishscale`
- `enum.crack_quality.good`
- `enum.crack_quality.poor`
- `enum.crack_quality.standard`
- `enum.generic_quality.ausgezeichnet`
- `enum.generic_quality.befriedigend`
- `enum.generic_quality.dank`
- `enum.generic_quality.desc.average_quality`
- `enum.generic_quality.desc.exceptional_connoisseur_grade_quality`
- `enum.generic_quality.desc.exceptional_quality_premium_product`
- `enum.generic_quality.desc.good_quality_with_strong_potency`
- `enum.generic_quality.desc.high_quality_with_consistent_properties`
- `enum.generic_quality.desc.inferior_cannabis_with_stems_and_seeds`
- `enum.generic_quality.desc.low_quality_with_impurities`
- `enum.generic_quality.desc.premium_quality`
- `enum.generic_quality.desc.solid_standard_market_quality`
- `enum.generic_quality.elite`
- `enum.generic_quality.exotic`
- `enum.generic_quality.goettlich`
- `enum.generic_quality.good`
- `enum.generic_quality.legendary`
- `enum.generic_quality.mids`
- `enum.generic_quality.mythisch`
- `enum.generic_quality.poor`
- `enum.generic_quality.premium`
- `enum.generic_quality.schwag`
- `enum.generic_quality.top_shelf`
- `enum.generic_quality.very_good`
- `enum.mdma_quality.`
- `enum.mdma_quality.desc.`
- `enum.mdma_quality.desc.good`
- `enum.mdma_quality.desc.poor`
- `enum.mdma_quality.desc.premium`
- `enum.mdma_quality.desc.standard`
- `enum.meth_quality.color.blue_sky`
- `enum.meth_quality.color.good`
- `enum.meth_quality.color.standard`
- `enum.meth_quality.desc.blue_sky`
- `enum.meth_quality.desc.good`
- `enum.meth_quality.desc.standard`
- `enum.plottype.gewerbeflaeche`
- `enum.plottype.oeffentlich`
- `enum.plottype.wohngebaeude`
- `enum.territorytype.farbe_10_hellgruen`
- `enum.territorytype.farbe_2_gruen`
- `enum.tobacco_quality.desc.good`
- `enum.tobacco_quality.desc.legendary`
- `enum.tobacco_quality.desc.poor`
- `enum.tobacco_quality.desc.very_good`
- `enum.tobacco_quality.good`
- `enum.tobacco_quality.legendary`
- `enum.tobacco_quality.poor`
- `enum.tobacco_quality.very_good`
- `event.combat.combat_ended`
- `event.combat.combat_tag`
- `event.combat.critical_hit`
- `event.combat.death`
- `event.combat.headshot`
- `event.combat.kill`
- `event.drug.contaminated`
- `event.drug.effect_ended`
- `event.drug.effect_started`
- `event.drug.production_failed`
- `event.drug.production_success`
- `event.drug.purity_low`
- `event.drug.quality_degraded`
- `event.drug.tolerance_increased`
- `event.economy.bankrupt`
- `event.economy.bonus_received`
- `event.economy.debt_cleared`
- `event.economy.debt_increased`
- `event.economy.millionaire`
- `event.economy.salary_received`
- `event.economy.tax_deducted`
- `event.plot.entered`
- `event.plot.left`
- `event.plot.pvp_disabled`
- `event.plot.pvp_enabled`
- `event.plot.raid_ended`
- `event.plot.raid_started`
- `event.plot.territory_captured`
- `event.plot.territory_lost`
- `event.police.backup_called`
- `event.police.caught`
- `event.police.chase_ended`
- `event.police.chase_started`
- `event.police.confiscated`
- `event.police.fine_issued`
- `event.police.wanted_decreased`
- `event.police.wanted_increased`
- `event.police.warrant_issued`
- `event.time.day_passed`
- `event.time.month_passed`
- `event.time.week_passed`
- `event.weather.clear`
- `event.weather.storm_warning`
- `fuel_station.admin.amount_text_field`
- `fuel_station.display_name`
- `fuel_station.fuel_buffer_amount`
- `fuel_station.fuel_buffer_type`
- `fuel_station.fuel_empty`
- `fuel_station.vehicle_fuel_type`
- `gui.achievement_app.back_button`
- `gui.achievement_app.categories`
- `gui.achievement_app.difficulty_label`
- `gui.achievement_app.earned`
- `gui.achievement_app.earned_suffix`
- `gui.achievement_app.empty_category`
- `gui.achievement_app.fast_complete_marker`
- `gui.achievement_app.hidden`
- `gui.achievement_app.hidden_progress`
- `gui.achievement_app.in_progress_status`
- `gui.achievement_app.overview`
- `gui.achievement_app.overview_button`
- `gui.achievement_app.refresh`
- `gui.achievement_app.refresh_button`
- `gui.achievement_app.reward_label`
- `gui.achievement_app.reward_prefix`
- `gui.achievement_app.reward_suffix`
- `gui.achievement_app.status_locked`
- `gui.achievement_app.status_unlocked`
- `gui.achievement_app.title`
- `gui.achievement_app.title_screen`
- `gui.achievement_app.total_progress`
- `gui.achievement_app.unlocked_status`
- `gui.app.achievement.overview`
- `gui.app.bank.amount`
- `gui.app.bank.amount_in_euro`
- `gui.app.bank.create_recurring`
- `gui.app.bank.credit`
- `gui.app.bank.player_name`
- `gui.app.bank.recipient`
- `gui.app.bank.to`
- `gui.app.bank.transactions`
- `gui.app.contacts.contact1`
- `gui.app.contacts.contact2`
- `gui.app.contacts.contact_1`
- `gui.app.contacts.contact_2`
- `gui.app.contacts.my_contacts`
- `gui.app.contacts.saved`
- `gui.app.contacts.saved_contacts`
- `gui.app.crime.bail`
- `gui.app.crime.info`
- `gui.app.crime.stars`
- `gui.app.crime.status`
- `gui.app.dealer.available`
- `gui.app.dealer.dealer1`
- `gui.app.dealer.dealer2`
- `gui.app.dealer.overview`
- `gui.app.gang.back`
- `gui.app.gang.balance`
- `gui.app.gang.level`
- `gui.app.gang.members`
- `gui.app.gang.no_gang`
- `gui.app.gang.no_gang.hint`
- `gui.app.gang.no_missions`
- `gui.app.gang.perk_points`
- `gui.app.gang.reputation`
- `gui.app.gang.tab_missions`
- `gui.app.gang.tab_overview`
- `gui.app.gang.tab_perks`
- `gui.app.gang.territory`
- `gui.app.gang.xp`
- `gui.app.messages.tap_to_chat`
- `gui.app.messages.to_chat`
- `gui.app.plot.prices`
- `gui.app.products.available`
- `gui.app.products.catalog`
- `gui.app.towing.membership.change_requested`
- `gui.app.towing.requested`
- `gui.atm.amount_label`
- `gui.atm.deposit`
- `gui.atm.deposit_all`
- `gui.atm.quick_100`
- `gui.atm.quick_1000`
- `gui.atm.withdraw`
- `gui.bank.history`
- `gui.bank.loans`
- `gui.bank.statements`
- `gui.bank.title`
- `gui.bank.transfer`
- `gui.coffee.capacity_cherries`
- `gui.common.all`
- `gui.common.cancel`
- `gui.common.close_red`
- `gui.common.confirm`
- `gui.common.npc`
- `gui.common.plus_1`
- `gui.common.plus_10`
- `gui.common.plus_64`
- `gui.common.settings`
- `gui.curing_jar.empty`
- `gui.curing_jar.info_curing_days`
- `gui.curing_jar.info_max_reached`
- `gui.curing_jar.info_weight_sep`
- `gui.daily_reward`
- `gui.dialog.back`
- `gui.dialog.cancel`
- `gui.dialog.close`
- `gui.dialog.confirm`
- `gui.dialog.finish`
- `gui.dialog.next`
- `gui.dialog.no`
- `gui.dialog.ok`
- `gui.dialog.yes`
- `gui.fermentation.medium_header`
- `gui.fermentation.progress_line`
- `gui.fermentation.small_header`
- `gui.fuel_station.stop_warning`
- `gui.hash_press.info_strain_sep`
- `gui.input_dialog.field`
- `gui.inventory.capacity`
- `gui.inventory.drop`
- `gui.inventory.equip`
- `gui.inventory.search`
- `gui.inventory.sort`
- `gui.inventory.title`
- `gui.inventory.unequip`
- `gui.inventory.use`
- `gui.inventory.weight`
- `gui.license_plate`
- `gui.main_menu.bank`
- `gui.main_menu.inventory`
- `gui.main_menu.profile`
- `gui.main_menu.quit`
- `gui.main_menu.settings`
- `gui.main_menu.shop`
- `gui.main_menu.title`
- `gui.map.location`
- `gui.map.marker`
- `gui.map.title`
- `gui.map.waypoint`
- `gui.map.zoom_in`
- `gui.map.zoom_out`
- `gui.map_options.title`
- `gui.micro_doser.button_no_acid`
- `gui.micro_doser.button_processing`
- `gui.micro_doser.button_start`
- `gui.micro_doser.dosage_display`
- `gui.micro_doser.label_175`
- `gui.micro_doser.label_300`
- `gui.micro_doser.label_50`
- `gui.negotiation.button.price_down`
- `gui.negotiation.button.price_down_big`
- `gui.negotiation.button.price_up`
- `gui.negotiation.button.price_up_big`
- `gui.npc.banker.4week_lock`
- `gui.npc.banker.accounts_overview`
- `gui.npc.banker.active_recurring`
- `gui.npc.banker.amount`
- `gui.npc.banker.amount_in_euro`
- `gui.npc.banker.cash`
- `gui.npc.banker.cash_balance`
- `gui.npc.banker.checking`
- `gui.npc.banker.checking_account`
- `gui.npc.banker.create`
- `gui.npc.banker.deposit`
- `gui.npc.banker.deposit_from_cash`
- `gui.npc.banker.deposit_from_checking`
- `gui.npc.banker.history`
- `gui.npc.banker.interval`
- `gui.npc.banker.recipient`
- `gui.npc.banker.recipient_name`
- `gui.npc.banker.recurring`
- `gui.npc.banker.recurring_payments`
- `gui.npc.banker.savings`
- `gui.npc.banker.savings_account`
- `gui.npc.banker.total`
- `gui.npc.banker.withdraw`
- `gui.npc.banker.withdraw_to_cash`
- `gui.npc.banker.withdraw_to_checking`
- `gui.npc.credit.active_loan`
- `gui.npc.credit.available_loans`
- `gui.npc.credit.balance`
- `gui.npc.credit.close`
- `gui.npc.credit.creditworthiness`
- `gui.npc.credit.interest`
- `gui.npc.credit.low_credit`
- `gui.npc.credit.repay_early`
- `gui.npc.credit.score`
- `gui.npc.credit.term`
- `gui.npc.credit.title`
- `gui.npc.female`
- `gui.npc.gender`
- `gui.npc.interaction.banking`
- `gui.npc.interaction.buy`
- `gui.npc.interaction.credit`
- `gui.npc.interaction.no_buyer`
- `gui.npc.interaction.no_seller`
- `gui.npc.interaction.stockmarket`
- `gui.npc.male`
- `gui.npc.merchant.bill_type`
- `gui.npc.merchant.buy`
- `gui.npc.merchant.item`
- `gui.npc.merchant.price`
- `gui.npc.merchant.quantity`
- `gui.npc.merchant.shop`
- `gui.npc.merchant.stock`
- `gui.npc.merchant.total_cost`
- `gui.npc.shop_editor.add_item`
- `gui.npc.shop_editor.remove_item`
- `gui.npc.shop_editor.save`
- `gui.npc.shop_editor.set_price`
- `gui.npc.shop_editor.title`
- `gui.npc.stealing.attempt`
- `gui.npc.stealing.npc_awareness`
- `gui.npc.stealing.police_risk`
- `gui.npc.stealing.success_chance`
- `gui.npc.stealing.title`
- `gui.npc.stock_market.all`
- `gui.npc.stock_market.balance`
- `gui.npc.stock_market.close`
- `gui.npc.stock_market.inventory`
- `gui.npc.stock_market.market`
- `gui.npc.stock_market.multiply`
- `gui.npc.stock_market.plus_1`
- `gui.npc.stock_market.plus_10`
- `gui.npc.stock_market.plus_64`
- `gui.npc.stock_market.price`
- `gui.npc.stock_market.tip`
- `gui.npc.stock_market.title`
- `gui.npc.stock_market.trading`
- `gui.npc_spawner.alex_standard`
- `gui.npc_spawner.default`
- `gui.npc_spawner.label_category`
- `gui.npc_spawner.label_name`
- `gui.npc_spawner.label_skin`
- `gui.npc_spawner.label_type`
- `gui.npc_spawner.name_taken`
- `gui.npc_spawner.npc_name`
- `gui.npc_spawner.spawn_button`
- `gui.npc_spawner.steve_standard`
- `gui.oil_extractor.buds`
- `gui.oil_extractor.button_start`
- `gui.oil_extractor.extracting`
- `gui.oil_extractor.hint_min_material`
- `gui.oil_extractor.hint_solvent_needed`
- `gui.oil_extractor.info_material`
- `gui.oil_extractor.info_oil`
- `gui.oil_extractor.info_quality_sep`
- `gui.oil_extractor.info_solvent`
- `gui.oil_extractor.menu_title`
- `gui.oil_extractor.oil_ready`
- `gui.oil_extractor.title`
- `gui.oil_extractor.trim`
- `gui.packaging_table.bags`
- `gui.packaging_table.boxes`
- `gui.packaging_table.jars`
- `gui.packaging_table.no_material`
- `gui.packaging_table.packets`
- `gui.pill_press.binder`
- `gui.pill_press.button_press`
- `gui.pill_press.button_pressed`
- `gui.pill_press.button_wait`
- `gui.pill_press.color_label`
- `gui.pill_press.crystals`
- `gui.pill_press.design_label`
- `gui.pill_press.result_good`
- `gui.pill_press.result_poor`
- `gui.pill_press.result_premium`
- `gui.pill_press.result_standard`
- `gui.pill_press.zone_early`
- `gui.pill_press.zone_late`
- `gui.pill_press.zone_perfect`
- `gui.plot.available_count`
- `gui.plot.build_streak`
- `gui.plot.buy_available`
- `gui.plot.buy_plots`
- `gui.plot.buy_sell_items`
- `gui.plot.click_to_open`
- `gui.plot.daily_command`
- `gui.plot.daily_reward_info`
- `gui.plot.manage_plots`
- `gui.plot.menu`
- `gui.plot.owned`
- `gui.plot.owned_plots`
- `gui.plot.plots_count`
- `gui.plot.rent_plots`
- `gui.plot.rent_temporary`
- `gui.plot.rented`
- `gui.plot.shop`
- `gui.plot.statistics`
- `gui.plot.to_rent_count`
- `gui.plot.top_10`
- `gui.plot.top_plots`
- `gui.plot.top_rated`
- `gui.plot.trusted_in`
- `gui.plot.your_stats`
- `gui.plot_info.apartment_price`
- `gui.plot_info.apartments_available`
- `gui.plot_info.apartments_rented`
- `gui.plot_info.apartments_title`
- `gui.plot_info.apartments_total`
- `gui.plot_info.available_apartments`
- `gui.plot_info.blocks`
- `gui.plot_info.buy`
- `gui.plot_info.click_to_rate`
- `gui.plot_info.close`
- `gui.plot_info.days`
- `gui.plot_info.days_left`
- `gui.plot_info.days_left_suffix`
- `gui.plot_info.for_rent`
- `gui.plot_info.for_sale`
- `gui.plot_info.id`
- `gui.plot_info.no_owner`
- `gui.plot_info.no_ratings`
- `gui.plot_info.nobody`
- `gui.plot_info.owner`
- `gui.plot_info.per_day`
- `gui.plot_info.per_month`
- `gui.plot_info.price`
- `gui.plot_info.price_suffix`
- `gui.plot_info.rating_average`
- `gui.plot_info.rating_count`
- `gui.plot_info.rating_out_of`
- `gui.plot_info.rating_title`
- `gui.plot_info.rent`
- `gui.plot_info.rent_apartment`
- `gui.plot_info.rent_per_day`
- `gui.plot_info.rent_price`
- `gui.plot_info.rented`
- `gui.plot_info.size`
- `gui.plot_info.title`
- `gui.plot_info.trusted_players`
- `gui.plot_info.your_rating`
- `gui.plotinfo.apartment_rent`
- `gui.plotinfo.apartments_available`
- `gui.plotinfo.apartments_rented`
- `gui.plotinfo.apartments_title`
- `gui.plotinfo.apartments_total`
- `gui.plotinfo.available_apartments`
- `gui.plotinfo.blocks`
- `gui.plotinfo.buy_button`
- `gui.plotinfo.click_to_rate`
- `gui.plotinfo.days`
- `gui.plotinfo.for_rent`
- `gui.plotinfo.for_sale`
- `gui.plotinfo.no_ratings`
- `gui.plotinfo.owner_name`
- `gui.plotinfo.per_month`
- `gui.plotinfo.rating_average`
- `gui.plotinfo.rating_title`
- `gui.plotinfo.ratings_count`
- `gui.plotinfo.rent_button`
- `gui.plotinfo.rent_price`
- `gui.plotinfo.rented`
- `gui.plotinfo.your_rating`
- `gui.plotmenu.buy_plots`
- `gui.plotmenu.buy_plots.available`
- `gui.plotmenu.buy_plots.desc`
- `gui.plotmenu.click_to_open`
- `gui.plotmenu.daily.command`
- `gui.plotmenu.daily.desc`
- `gui.plotmenu.daily.streak`
- `gui.plotmenu.own_plots`
- `gui.plotmenu.own_plots.count`
- `gui.plotmenu.own_plots.desc`
- `gui.plotmenu.rent_plots`
- `gui.plotmenu.rent_plots.available`
- `gui.plotmenu.rent_plots.desc`
- `gui.plotmenu.shop`
- `gui.plotmenu.shop.desc`
- `gui.plotmenu.stats`
- `gui.plotmenu.stats.desc`
- `gui.plotmenu.stats.owned`
- `gui.plotmenu.stats.rented`
- `gui.plotmenu.stats.trusted`
- `gui.plotmenu.top_plots`
- `gui.plotmenu.top_plots.desc`
- `gui.plotmenu.top_plots.top10`
- `gui.prison.bail_amount`
- `gui.prison.sentence`
- `gui.prison.serve_time`
- `gui.prison.time_remaining`
- `gui.prison.title`
- `gui.production.expected_quality`
- `gui.production.input`
- `gui.production.output`
- `gui.production.processing`
- `gui.production.progress`
- `gui.production.temperature`
- `gui.production.time`
- `gui.profile.achievements`
- `gui.profile.deaths`
- `gui.profile.experience`
- `gui.profile.kd_ratio`
- `gui.profile.kills`
- `gui.profile.level`
- `gui.profile.money_earned`
- `gui.profile.money_spent`
- `gui.profile.playtime`
- `gui.profile.reputation`
- `gui.profile.statistics`
- `gui.profile.title`
- `gui.reduction_kettle.progress_label`
- `gui.schedulemc.atm.account`
- `gui.schedulemc.atm.amount`
- `gui.schedulemc.atm.button.100`
- `gui.schedulemc.atm.button.1000`
- `gui.schedulemc.atm.button.deposit`
- `gui.schedulemc.atm.button.deposit_all`
- `gui.schedulemc.atm.button.withdraw`
- `gui.schedulemc.atm.cash`
- `gui.schedulemc.atm.title`
- `gui.schedulemc.npc_spawner.button.next`
- `gui.schedulemc.npc_spawner.button.prev`
- `gui.schedulemc.npc_spawner.button.spawn`
- `gui.schedulemc.npc_spawner.category`
- `gui.schedulemc.npc_spawner.name`
- `gui.schedulemc.npc_spawner.skin`
- `gui.schedulemc.npc_spawner.title`
- `gui.schedulemc.npc_spawner.type`
- `gui.schedulemc.packaging_table.button.10g`
- `gui.schedulemc.packaging_table.button.1g`
- `gui.schedulemc.packaging_table.button.20g`
- `gui.schedulemc.packaging_table.button.5g`
- `gui.schedulemc.packaging_table.title`
- `gui.schedulemc.shop_editor.title`
- `gui.schedulemc.stealing.title`
- `gui.schedulemc.tobacco.drying_rack.dry`
- `gui.schedulemc.tobacco.drying_rack.fresh`
- `gui.schedulemc.tobacco.drying_rack.large`
- `gui.schedulemc.tobacco.drying_rack.max_10`
- `gui.schedulemc.tobacco.drying_rack.max_6`
- `gui.schedulemc.tobacco.drying_rack.max_8`
- `gui.schedulemc.tobacco.drying_rack.medium`
- `gui.schedulemc.tobacco.drying_rack.small`
- `gui.schedulemc.tobacco.negotiation.button.offer`
- `gui.schedulemc.tobacco.negotiation.deal_acceptance`
- `gui.schedulemc.tobacco.negotiation.fair_price`
- `gui.schedulemc.tobacco.negotiation.fair_price_for`
- `gui.schedulemc.tobacco.negotiation.grams`
- `gui.schedulemc.tobacco.negotiation.impossible`
- `gui.schedulemc.tobacco.negotiation.likely`
- `gui.schedulemc.tobacco.negotiation.no_interest`
- `gui.schedulemc.tobacco.negotiation.no_tobacco`
- `gui.schedulemc.tobacco.negotiation.npc_money`
- `gui.schedulemc.tobacco.negotiation.possible`
- `gui.schedulemc.tobacco.negotiation.price`
- `gui.schedulemc.tobacco.negotiation.reputation`
- `gui.schedulemc.tobacco.negotiation.satisfaction`
- `gui.schedulemc.tobacco.negotiation.select_prompt`
- `gui.schedulemc.tobacco.negotiation.title`
- `gui.schedulemc.tobacco.negotiation.unlikely`
- `gui.schedulemc.tobacco.negotiation.very_likely`
- `gui.schedulemc.tobacco.negotiation.wants_to_buy`
- `gui.schedulemc.tobacco.negotiation.willingness`
- `gui.schedulemc.tobacco.packaging.bags`
- `gui.schedulemc.tobacco.packaging.jars`
- `gui.schedulemc.tobacco.packaging.large`
- `gui.schedulemc.tobacco.packaging.medium`
- `gui.schedulemc.tobacco.packaging.small`
- `gui.schedulemc.tobacco.packaging.stock`
- `gui.schedulemc.tobacco.packaging.unpack`
- `gui.settings.apply`
- `gui.settings.audio`
- `gui.settings.cancel`
- `gui.settings.controls`
- `gui.settings.language`
- `gui.settings.notifications`
- `gui.settings.privacy`
- `gui.settings.reset`
- `gui.settings.save`
- `gui.settings.title`
- `gui.settings.video`
- `gui.shop.buy`
- `gui.shop.cart`
- `gui.shop.category`
- `gui.shop.checkout`
- `gui.shop.discount`
- `gui.shop.sell`
- `gui.shop.stock`
- `gui.shop.title`
- `gui.shop.total`
- `gui.sign`
- `gui.sign.back`
- `gui.sign.front`
- `gui.small_packaging.bags_label`
- `gui.small_packaging.button_1g`
- `gui.small_packaging.button_5g`
- `gui.small_packaging.button_unpack`
- `gui.small_packaging.jars_label`
- `gui.small_packaging.title`
- `gui.smartphone.app.achievement`
- `gui.smartphone.app.achievements`
- `gui.smartphone.app.bank`
- `gui.smartphone.app.contacts`
- `gui.smartphone.app.crime`
- `gui.smartphone.app.dealer`
- `gui.smartphone.app.map`
- `gui.smartphone.app.messages`
- `gui.smartphone.app.order`
- `gui.smartphone.app.plot`
- `gui.smartphone.app.police`
- `gui.smartphone.app.products`
- `gui.smartphone.app.settings`
- `gui.smartphone.back`
- `gui.smartphone.close`
- `gui.territory_editor.chunk_coords`
- `gui.territory_editor.clear`
- `gui.territory_editor.close`
- `gui.territory_editor.name_hint`
- `gui.territory_editor.territory_removed`
- `gui.territory_editor.territory_set`
- `gui.territory_editor.title`
- `gui.territory_editor.zoom_in`
- `gui.territory_editor.zoom_out`
- `gui.territory_tracker.free_area`
- `gui.territory_tracker.unnamed`
- `gui.tobacco.offer`
- `gui.tobacco_negotiation.deal_acceptance`
- `gui.tobacco_negotiation.fair_price`
- `gui.tobacco_negotiation.grams_label`
- `gui.tobacco_negotiation.invalid_grams`
- `gui.tobacco_negotiation.invalid_input`
- `gui.tobacco_negotiation.invalid_price`
- `gui.tobacco_negotiation.no_interest`
- `gui.tobacco_negotiation.no_tobacco`
- `gui.tobacco_negotiation.npc_money`
- `gui.tobacco_negotiation.price_label`
- `gui.tobacco_negotiation.probability.impossible`
- `gui.tobacco_negotiation.probability.likely`
- `gui.tobacco_negotiation.probability.possible`
- `gui.tobacco_negotiation.probability.unlikely`
- `gui.tobacco_negotiation.probability.very_likely`
- `gui.tobacco_negotiation.purchase_willingness`
- `gui.tobacco_negotiation.reputation`
- `gui.tobacco_negotiation.satisfaction`
- `gui.tobacco_negotiation.select_amount_price`
- `gui.tobacco_negotiation.select_tobacco`
- `gui.tobacco_negotiation.title`
- `gui.tobacco_negotiation.wants_to_buy`
- `gui.trim_station.button_cut`
- `gui.trim_station.button_done`
- `gui.trim_station.button_start`
- `gui.trim_station.feedback_good`
- `gui.trim_station.feedback_miss`
- `gui.trim_station.feedback_perfect`
- `gui.trim_station.hint`
- `gui.trim_station.label_perfect`
- `gui.trim_station.label_poor`
- `gui.trim_station.stats`
- `gui.trimming_station.button_cut`
- `gui.trimming_station.button_done`
- `gui.trimming_station.button_start`
- `gui.trimming_station.hint`
- `gui.trimming_station.leaves`
- `gui.trimming_station.leaves_separator`
- `gui.trimming_station.result_bad`
- `gui.trimming_station.result_good`
- `gui.trimming_station.result_perfect`
- `gui.trimming_station.stats`
- `gui.trimming_station.strain_label`
- `gui.trimming_station.title`
- `gui.trimming_station.zone_bad`
- `gui.trimming_station.zone_perfect`
- `gui.vehicle.battery_display`
- `gui.vehicle.battery_label`
- `gui.vehicle.damage_display`
- `gui.vehicle.damage_label`
- `gui.vehicle.fuel_display`
- `gui.vehicle.fuel_label`
- `gui.vehicle.status.liter`
- `gui.vehicle.status.odometer`
- `gui.vehicle.status.volt`
- `gui.vehicle.status_header`
- `gui.vehicle.temperature_display`
- `gui.vehicle.temperature_label`
- `gui.vehicle.title`
- `gui.vehicle.truck.no_container`
- `gui.vehicle.workshop.condition.bad`
- `gui.vehicle.workshop.condition.good`
- `gui.vehicle.workshop.condition.medium`
- `gui.vehicle.workshop.locked`
- `gui.vehicle.workshop.no_vehicle`
- `gui.vehicle.workshop.paint`
- `gui.vehicle.workshop.paint.black`
- `gui.vehicle.workshop.paint.blue`
- `gui.vehicle.workshop.paint.red`
- `gui.vehicle.workshop.paint.white`
- `gui.vehicle.workshop.paint.yellow`
- `gui.vehicle.workshop.parts.body`
- `gui.vehicle.workshop.parts.engine`
- `gui.vehicle.workshop.parts.tires`
- `gui.vehicle.workshop.parts_status`
- `gui.vehicle.workshop.service.battery`
- `gui.vehicle.workshop.service.oil`
- `gui.vehicle.workshop.service.repair`
- `gui.vehicle.workshop.services`
- `gui.vehicle.workshop.status`
- `gui.vehicle.workshop.tab.repair`
- `gui.vehicle.workshop.tab.upgrades`
- `gui.vehicle.workshop.title`
- `gui.vehicle.workshop.upgrade.fender`
- `gui.vehicle.workshop.upgrade.fender_max`
- `gui.vehicle.workshop.upgrade.max`
- `gui.vehicle.workshop.upgrade.motor`
- `gui.vehicle.workshop.upgrade.motor_max`
- `gui.vehicle.workshop.upgrade.tank`
- `gui.vehicle.workshop.upgrade.tank_max`
- `gui.vehicle.workshop.upgrade.tire`
- `gui.vehicle.workshop.upgrade.tire_max`
- `gui.vehicle.workshop.upgrades_title`
- `gui.vehicle.workshop.vehicle`
- `gui.vehicle_battery`
- `gui.vehicle_damage`
- `gui.vehicle_fuel`
- `gui.vehicle_temperature_celsius`
- `gui.vehicle_temperature_farenheit`
- `gui.warehouse.auto_delivery`
- `gui.warehouse.avg_delivery`
- `gui.warehouse.clear`
- `gui.warehouse.delivery_interval`
- `gui.warehouse.items`
- `gui.warehouse.minus_100`
- `gui.warehouse.minus_1000`
- `gui.warehouse.more`
- `gui.warehouse.more_items`
- `gui.warehouse.net_revenue_7d`
- `gui.warehouse.no_npc_shop`
- `gui.warehouse.no_sellers_linked`
- `gui.warehouse.npc_shop`
- `gui.warehouse.plus`
- `gui.warehouse.plus_100`
- `gui.warehouse.plus_1000`
- `gui.warehouse.price_euro`
- `gui.warehouse.recent_deliveries`
- `gui.warehouse.refill`
- `gui.warehouse.sellers`
- `gui.warehouse.sellers_can_see`
- `gui.warehouse.slots_usage`
- `gui.warehouse.stock`
- `gui.warehouse.usage_percent`
- `gui.world_map.title`
- `hud.plot.and_more`
- `hud.plot.available`
- `hud.plot.blocks`
- `hud.plot.click_for_details`
- `hud.plot.click_options`
- `hud.plot.days`
- `hud.plot.more`
- `hud.plot.owner_name`
- `hud.plot.per_month`
- `hud.plot.rent_price`
- `hud.plot.total`
- `item.armor.durability`
- `item.armor.protection`
- `item.container.capacity`
- `item.cured_bud.suffix`
- `item.diesel_canister.empty`
- `item.diesel_canister.full`
- `item.diesel_canister.partial`
- `item.document.read`
- `item.drug.addiction_risk`
- `item.drug.duration`
- `item.drug.effects`
- `item.drug.overdose_risk`
- `item.drug.side_effects`
- `item.drug.tooltip.strain`
- `item.food.nutrition`
- `item.food.saturation`
- `item.ground_coffee.name`
- `item.hash.suffix`
- `item.key.opens`
- `item.rarity.common`
- `item.rarity.epic`
- `item.rarity.legendary`
- `item.rarity.rare`
- `item.rarity.uncommon`
- `item.schedulemc.allterrain_tire`
- `item.schedulemc.arabica_coffee_cherry`
- `item.schedulemc.arabica_coffee_seedling`
- `item.schedulemc.chardonnay_grape`
- `item.schedulemc.chocolate_mold_large`
- `item.schedulemc.chocolate_mold_medium`
- `item.schedulemc.chocolate_mold_small`
- `item.schedulemc.cocoa_beans`
- `item.schedulemc.cocoa_shell`
- `item.schedulemc.diesel_bucket`
- `item.schedulemc.diesel_canister`
- `item.schedulemc.excelsa_coffee_cherry`
- `item.schedulemc.excelsa_coffee_seedling`
- `item.schedulemc.foil_wrapper`
- `item.schedulemc.fuel_station`
- `item.schedulemc.full_diesel_can`
- `item.schedulemc.gift_box`
- `item.schedulemc.heavyduty_tire`
- `item.schedulemc.key`
- `item.schedulemc.liberica_coffee_cherry`
- `item.schedulemc.liberica_coffee_seedling`
- `item.schedulemc.limousine`
- `item.schedulemc.maintenance_kit`
- `item.schedulemc.merlot_grape`
- `item.schedulemc.milk_bucket`
- `item.schedulemc.offroad_tire`
- `item.schedulemc.packaged_tobacco`
- `item.schedulemc.packaged_tobacco.tooltip.quality`
- `item.schedulemc.packaged_tobacco.tooltip.weight`
- `item.schedulemc.pinot_noir_grape`
- `item.schedulemc.premium_tire`
- `item.schedulemc.refined_sugar`
- `item.schedulemc.riesling_grape`
- `item.schedulemc.robusta_coffee_cherry`
- `item.schedulemc.robusta_coffee_seedling`
- `item.schedulemc.spawn_tool`
- `item.schedulemc.sport_tire`
- `item.schedulemc.sports_car`
- `item.schedulemc.standard_front_fender`
- `item.schedulemc.standard_tire`
- `item.schedulemc.starter_battery`
- `item.schedulemc.suv`
- `item.schedulemc.truck`
- `item.schedulemc.van`
- `item.schedulemc.wagon_jack`
- `item.schedulemc.wheat_grain`
- `item.schedulemc.wine_glass`
- `item.schedulemc.winter_tire`
- `item.schedulemc.workshop`
- `item.tobacco_bottle.filled`
- `item.tobacco_bottle.not_enough`
- `item.tool.efficiency`
- `item.tool.speed`
- `item.tooltip.requirement`
- `item.tooltip.weight`
- `item.trimmed_bud.suffix`
- `item.watering_can.filled`
- `level.progress`
- `manager.achievement.progress`
- `manager.achievement.reward`
- `manager.achievement.unlocked`
- `manager.economy.deflation_rate`
- `manager.economy.growth`
- `manager.economy.inflation_rate`
- `manager.economy.market_boom`
- `manager.economy.market_crash`
- `manager.economy.recession`
- `manager.employment.demoted`
- `manager.employment.fired`
- `manager.employment.hired`
- `manager.employment.overtime`
- `manager.employment.promoted`
- `manager.employment.salary_decreased`
- `manager.employment.salary_increased`
- `manager.employment.shift_ended`
- `manager.employment.shift_started`
- `manager.insurance.claim_approved`
- `manager.insurance.claim_denied`
- `manager.insurance.coverage`
- `manager.insurance.policy_active`
- `manager.insurance.policy_expired`
- `manager.insurance.premium_due`
- `manager.license.expired`
- `manager.license.obtained`
- `manager.license.renewed`
- `manager.license.revoked`
- `manager.license.suspended`
- `manager.overdraft.interest_charged`
- `manager.overdraft.seizure_executed`
- `manager.overdraft.warning`
- `manager.property.condemned`
- `manager.property.maintenance_due`
- `manager.property.purchased`
- `manager.property.sold`
- `manager.property.value_decreased`
- `manager.property.value_increased`
- `manager.stock.bought`
- `manager.stock.dividend`
- `manager.stock.price_down`
- `manager.stock.price_up`
- `manager.stock.sold`
- `menu.towing_invoice`
- `message.bank.4_weeks`
- `message.bank.5_percent_per_week`
- `message.bank.active_recurring`
- `message.bank.all_bills_paid`
- `message.bank.already_has_loan`
- `message.bank.already_transferred_today`
- `message.bank.amount`
- `message.bank.attacks_you`
- `message.bank.balance`
- `message.bank.bill_count`
- `message.bank.bill_error`
- `message.bank.bill_new_balance`
- `message.bank.bill_no_bills`
- `message.bank.bill_not_enough`
- `message.bank.bill_paid`
- `message.bank.bill_total`
- `message.bank.days`
- `message.bank.deposit_added`
- `message.bank.effective_rate`
- `message.bank.free_slots`
- `message.bank.hint`
- `message.bank.including_credit`
- `message.bank.initial_deposit`
- `message.bank.interest`
- `message.bank.invalid_standing_order`
- `message.bank.loan_amount_label`
- `message.bank.lock_period`
- `message.bank.maximum_amount_label`
- `message.bank.mb_biodiesel`
- `message.bank.minimum_amount_label`
- `message.bank.minimum_deposit`
- `message.bank.money_received`
- `message.bank.new_checking`
- `message.bank.new_debt_label`
- `message.bank.new_savings`
- `message.bank.no_active_loan`
- `message.bank.not_banker`
- `message.bank.not_credit_advisor`
- `message.bank.not_enough_checking`
- `message.bank.old_checking_label`
- `message.bank.one_credit_counts`
- `message.bank.paid`
- `message.bank.payment_error`
- `message.bank.payment_id`
- `message.bank.payment_not_found`
- `message.bank.payment_paused`
- `message.bank.payment_resumed`
- `message.bank.per_transaction`
- `message.bank.purchased`
- `message.bank.recurring_deleted`
- `message.bank.recurring_paused`
- `message.bank.recurring_resumed`
- `message.bank.refueled`
- `message.bank.remaining_debt_label`
- `message.bank.repayment_amount_label`
- `message.bank.savings_created`
- `message.bank.savings_locked_time`
- `message.bank.sender_label`
- `message.bank.separator`
- `message.bank.standing_order_paused`
- `message.bank.standing_order_resumed`
- `message.bank.stolen`
- `message.bank.to_label`
- `message.bank.total_amount`
- `message.bank.total_cost`
- `message.bank.total_revenue`
- `message.bank.transfer`
- `message.bank.wanted_level`
- `message.bank.you_already_have`
- `message.big_extraction_vat.canister_empty`
- `message.big_extraction_vat.diesel_added`
- `message.big_extraction_vat.diesel_tank_full`
- `message.big_extraction_vat.leaves_added`
- `message.big_extraction_vat.paste_extracted`
- `message.big_extraction_vat.status`
- `message.big_extraction_vat.vat_full`
- `message.big_refinery.cocaine_extracted`
- `message.big_refinery.fuel_added`
- `message.big_refinery.fuel_tank_full`
- `message.big_refinery.paste_added`
- `message.big_refinery.refinery_full`
- `message.big_refinery.status`
- `message.blocks_on_top`
- `message.cash.balance`
- `message.cash.capacity_unlimited`
- `message.cash.hold_left`
- `message.cash.locked_slot_9`
- `message.cash.right_click`
- `message.cash.survives_death`
- `message.cash.wallet`
- `message.cash.wallet_empty`
- `message.common.days_suffix`
- `message.common.paid`
- `message.common.status_label`
- `message.common.total_label`
- `message.common.unpaid`
- `message.cooking_station.fuel_added`
- `message.cooking_station.fuel_tank_full`
- `message.cooking_station.morphine_extracted`
- `message.cooking_station.opium_added`
- `message.cooking_station.station_full`
- `message.cooking_station.status`
- `message.cooking_station.water_added`
- `message.cooking_station.water_tank_full`
- `message.fuel.bills_label`
- `message.fuel.open_label`
- `message.fuel.pump_prefix`
- `message.fuel.station_label`
- `message.heroin_refinery.fuel_added`
- `message.heroin_refinery.fuel_tank_full`
- `message.heroin_refinery.heroin_extracted`
- `message.heroin_refinery.morphine_added`
- `message.heroin_refinery.refinery_full`
- `message.heroin_refinery.status`
- `message.incomplete_structure`
- `message.inventory.open_here`
- `message.mdma.binder_added`
- `message.mdma.crystals_added`
- `message.mdma.drying_output`
- `message.mdma.pressing_output`
- `message.mdma.reaction_output`
- `message.medium_extraction_vat.canister_empty`
- `message.medium_extraction_vat.diesel_added`
- `message.medium_extraction_vat.diesel_tank_full`
- `message.medium_extraction_vat.leaves_added`
- `message.medium_extraction_vat.paste_extracted`
- `message.medium_extraction_vat.status`
- `message.medium_extraction_vat.vat_full`
- `message.medium_refinery.cocaine_extracted`
- `message.medium_refinery.fuel_added`
- `message.medium_refinery.fuel_tank_full`
- `message.medium_refinery.paste_added`
- `message.medium_refinery.refinery_full`
- `message.medium_refinery.status`
- `message.negotiation.response_prefix`
- `message.no_reciepe`
- `message.no_repair_items`
- `message.no_vehicle`
- `message.npc.cash`
- `message.npc.daily_income`
- `message.npc.day`
- `message.npc.knocked_out`
- `message.npc.prefix`
- `message.npc.purchase.insufficient`
- `message.npc.purchase.success`
- `message.npc.seconds`
- `message.npc.steal.attempt`
- `message.npc.steal.caught`
- `message.npc.steal.success`
- `message.npc.wallet`
- `message.npc.wanted_level`
- `message.npc.wanted_level_reset`
- `message.opium_press.diesel_added`
- `message.opium_press.diesel_tank_full`
- `message.opium_press.opium_extracted`
- `message.opium_press.pod_added`
- `message.opium_press.press_full`
- `message.opium_press.status`
- `message.parts.no_vehicle_part`
- `message.plot.abandon.success`
- `message.plot.abandoned`
- `message.plot.already_trusted_suffix`
- `message.plot.back_for_sale`
- `message.plot.buy_success`
- `message.plot.for_rent`
- `message.plot.for_sale`
- `message.plot.invalid_rating`
- `message.plot.listed_for_rent`
- `message.plot.not_enough_money_buy`
- `message.plot.not_enough_money_rent`
- `message.plot.now_for_sale`
- `message.plot.player_added`
- `message.plot.player_name_empty`
- `message.plot.player_not_found`
- `message.plot.player_not_found_prefix`
- `message.plot.player_removed`
- `message.plot.price_must_be_positive`
- `message.plot.purchased`
- `message.plot.rating_thanks`
- `message.plot.rename.success`
- `message.plot.rented`
- `message.plot.sale_ended`
- `message.plot.sale_listed`
- `message.plot.trust.added`
- `message.plot.trust.removed`
- `message.plot.trust_added_suffix`
- `message.plot.trust_updated`
- `message.police.arrest_in`
- `message.police.arrest_in_prefix`
- `message.police.arrest_in_progress`
- `message.police.arrest_progress`
- `message.police.arrested`
- `message.police.cannot_open_door`
- `message.police.cash_confiscated`
- `message.police.crime`
- `message.police.discovered_window`
- `message.police.double_sentence`
- `message.police.escape_attempt`
- `message.police.escape_prevented`
- `message.police.escaped`
- `message.police.escaped_star`
- `message.police.freed`
- `message.police.hide_to_use_doors`
- `message.police.hiding`
- `message.police.jail_time`
- `message.police.searching`
- `message.police.searching_area`
- `message.police.seen`
- `message.police.sentence`
- `message.police.spotted`
- `message.police.spotted_window`
- `message.police.stay_lawful`
- `message.police.stop`
- `message.police.too_close`
- `message.police.try_tomorrow`
- `message.police.wanted_reset`
- `message.police.you_were_seen`
- `message.schedulemc.plot.coordinates`
- `message.schedulemc.plot.position1`
- `message.schedulemc.plot.position2`
- `message.scoring_machine.machine_full`
- `message.scoring_machine.opium_extracted`
- `message.scoring_machine.pod_added`
- `message.scoring_machine.power_off`
- `message.scoring_machine.power_on`
- `message.scoring_machine.status`
- `message.shop.bill_paid_label`
- `message.shop.chest_not_found`
- `message.shop.created`
- `message.shop.exists`
- `message.shop.items_updated`
- `message.shop.max_partners`
- `message.shop.net_revenue_7days`
- `message.shop.no_shares`
- `message.shop.none_available`
- `message.shop.not_enough_stock`
- `message.shop.not_found`
- `message.shop.price_must_positive`
- `message.shop.purchase_error`
- `message.small_extraction_vat.canister_empty`
- `message.small_extraction_vat.diesel_added`
- `message.small_extraction_vat.diesel_tank_full`
- `message.small_extraction_vat.leaves_added`
- `message.small_extraction_vat.paste_extracted`
- `message.small_extraction_vat.status`
- `message.small_extraction_vat.vat_full`
- `message.small_refinery.cocaine_extracted`
- `message.small_refinery.fuel_added`
- `message.small_refinery.fuel_tank_full`
- `message.small_refinery.paste_added`
- `message.small_refinery.refinery_full`
- `message.small_refinery.status`
- `message.stealing.attempt`
- `message.stock.cost_label`
- `message.stock.insufficient_available`
- `message.stock.insufficient_shares`
- `message.stock.proceeds_label`
- `message.stock.purchased_amount_label`
- `message.stock.sold_amount_label`
- `message.stock.total_proceeds`
- `message.territory.removed_prefix`
- `message.territory.set_prefix`
- `message.tobacco.sale_success`
- `message.vehicle.label`
- `network.additemtoslot.item_zum_warehouse_hinzugefuegt`
- `network.additemtoslot.kein_leerer_slot_verfuegbar`
- `network.additemtoslot.ungueltiges_item`
- `network.additemtoslot.warehouse_nicht_gefunden`
- `network.applycreditloan.7benoetigt_e`
- `network.applycreditloan.7bezahle_diesen_zuerst_zurueck`
- `network.applycreditloan.7deine_bonitaet_reicht_nicht`
- `network.applycreditloan.7unbekannter_fehler_bei_der`
- `network.applycreditloan.clfehler_7du_hast_bereits`
- `network.applycreditloan.invalid_loan_type`
- `network.autofill.slots_aufgefuellt`
- `network.bankdeposit.deposit_error`
- `network.banktransfer.transfer_to`
- `network.banned`
- `network.createrecurringpayment.maximale_anzahl_erreicht`
- `network.data.corrupted`
- `network.data.validated`
- `network.handshake.failed`
- `network.handshake.success`
- `network.kicked`
- `network.modifyslot.hinzugefuegt`
- `network.opencreditadvisormenu.clfehler_7dieser_npc_ist`
- `network.opencreditadvisormenu.clfehler_7du_bist_zu`
- `network.packet.corrupted`
- `network.packet.received`
- `network.packet.sent`
- `network.packet.timeout`
- `network.payfuelbill.not_enough_money`
- `network.plotabandon.free_plot`
- `network.plottrust.ist_nicht_in_der`
- `network.plottrust.wurde_aus_der_trustliste`
- `network.plottrust.wurde_nie_auf_dem`
- `network.purchaseitem.cmaximale_kaufmenge_ist`
- `network.purchaseitem.fuer`
- `network.reconnecting`
- `network.repaycreditloan.7benoetigt_c`
- `network.repaycreditloan.clfehler_7kredit_konnte_nicht`
- `network.savingswithdraw.withdraw_error`
- `network.spawnnpc.danke_fuer_deinen_einkauf`
- `network.spawnnpc.schoenen_tag_noch`
- `network.spawnnpc.vielen_dank_fuer_ihr`
- `network.spawnnpc.was_moechtest_du_kaufen`
- `network.spawnnpc.willkommen_bei_der_bank`
- `network.spawnnpc.your_merchant`
- `network.stealingattempt.stealing_cooldown_gesetzt_fuer`
- `network.stealingattempt.stealing_item_gestohlen_x`
- `network.stealingattempt.stealing_keine_zeugen_in`
- `network.stealingattempt.stealing_money_from_npc`
- `network.stealingattempt.stealing_npc_attacks_player`
- `network.stocktrade.stock_purchase`
- `network.stocktrade.stock_sale`
- `network.updateshopitems.ashop_erfolgreich_aktualisiert`
- `network.updateshopitems.items_hinzugefuegt`
- `network.version.mismatch`
- `network.version.outdated`
- `npc.reputation.high`
- `npc.reputation.low`
- `npc.reputation.neutral`
- `npc.type.merchant`
- `npc.type.police`
- `npc.type.resident`
- `quest.repeatable`
- `screen.stock_market.avg_7d`
- `screen.stock_market.balance`
- `screen.stock_market.balance_label`
- `screen.stock_market.cost`
- `screen.stock_market.header_market`
- `screen.stock_market.header_price`
- `screen.stock_market.header_stock`
- `screen.stock_market.header_trade`
- `screen.stock_market.high_24h`
- `screen.stock_market.holdings`
- `screen.stock_market.low_24h`
- `screen.stock_market.max_buy`
- `screen.stock_market.own`
- `screen.stock_market.portfolio`
- `screen.stock_market.quantity`
- `screen.stock_market.select_diamond`
- `screen.stock_market.select_emerald`
- `screen.stock_market.select_gold`
- `screen.stock_market.sell_all`
- `screen.stock_market.stock_diamond`
- `screen.stock_market.stock_emerald`
- `screen.stock_market.stock_gold`
- `screen.stock_market.stock_market`
- `screen.stock_market.tip`
- `screen.stock_market.total_value`
- `screen.stock_market.trade_panel`
- `screen.stock_market.trading_dashboard`
- `soundCategory.vehicle`
- `t.collect_d_materials_a262b49f`
- `t.deliver_the_package_to_s_c8f40266`
- `t.eliminate_d_threats_1b59fdab`
- `t.s_d_days_left_7f8b2ab1`
- `t.so_what_do_you_say_80103f39`
- `t.start_negotiating_ac21cb71`
- `t.the_delivery_point_779229f9`
- `t.the_recipient_bbb49c2b`
- `t.tip_s_9d6518d4`
- `tobacco.quality.good`
- `tobacco.quality.legendary`
- `tobacco.quality.poor`
- `tobacco.quality.very_good`
- `tooltip.amount`
- `tooltip.cannabis.amount`
- `tooltip.cannabis.strain`
- `tooltip.damage`
- `tooltip.diesel`
- `tooltip.heroin.name`
- `tooltip.honey.name`
- `tooltip.honey.weight`
- `tooltip.item.quality`
- `tooltip.item.quality_booster`
- `tooltip.item.tobacco`
- `tooltip.opium.raw_opium`
- `tooltip.progress`
- `tooltip.vehicle.spawn_tool`
- `tooltip.wine.name`
- `validation.date.format`
- `validation.date.future`
- `validation.date.invalid`
- `validation.date.past`
- `validation.email.invalid`
- `validation.file.corrupted`
- `validation.file.not_found`
- `validation.file.too_large`
- `validation.file.wrong_type`
- `validation.input.alphanumeric_only`
- `validation.input.contains_special_chars`
- `validation.input.empty`
- `validation.input.invalid_format`
- `validation.input.only_letters`
- `validation.input.only_numbers`
- `validation.input.too_long`
- `validation.input.too_short`
- `validation.number.not_divisible`
- `validation.number.not_integer`
- `validation.number.not_positive`
- `validation.number.out_of_range`
- `validation.password.mismatch`
- `validation.password.no_lowercase`
- `validation.password.no_numbers`
- `validation.password.no_special`
- `validation.password.no_uppercase`
- `validation.password.too_weak`
- `validation.url.invalid`
- `validation.uuid.invalid`
- `vehicle.fuel_slot`
- `warehouse.packet.slots_filled`
- `workshop.container.cost`
- `workshop.container.install`
