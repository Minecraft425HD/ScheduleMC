# Prüfliste Oberflächen

Stand je Fenster: offen → geprüft (alle Schaltflächen im Spiel) → gestaltet (neuer Stil). Fehler stehen in der Spalte Befund.

Stand 23.12.2026: „geöffnet“ heißt, das Fenster wurde im Spiel per Screenshot angesehen, aber nicht jede Schaltfläche gedrückt. „gestaltet = ja“ ohne Prüfung heißt: auf den gemeinsamen Stil umgestellt und kompiliert, im Spiel noch nicht angesehen.

## Handy

| Fenster | geprüft | gestaltet | Befund |
|---|---|---|---|
| CombinationLockScreen (`client/screen`) | durchgeklickt | offen | 23.12.: im Spiel geöffnet und bedient, Darstellungsfehler behoben |
| ConfirmDialogScreen (`client/screen`) | geöffnet | ja |  |
| InputDialogScreen (`client/screen`) | geöffnet | ja |  |
| SmartphoneScreen (`client/screen`) | ja | ja | Öffnen der ersten/letzten App geprüft |
| AchievementAppScreen (`client/screen/apps`) | teilweise | ja | Befunde vom 23.12. behoben (Kopf, Knöpfe, Beschnitt) |
| BankAppScreen (`client/screen/apps`) | teilweise | ja | Befunde vom 23.12. behoben (Kopf, Knöpfe, Beschnitt) |
| ChatScreen (`client/screen/apps`) | teilweise | ja | {player_name} behoben; Antworten anklicken offen |
| ContactDetailScreen (`client/screen/apps`) | durchgeklickt | ja | 23.12.: im Spiel geöffnet und bedient, Darstellungsfehler behoben |
| ContactsAppScreen (`client/screen/apps`) | teilweise | ja | Ohne Mitspieler nicht prüfbar |
| CrimeStatsAppScreen (`client/screen/apps`) | teilweise | ja | Befunde vom 23.12. behoben (Kopf, Knöpfe, Beschnitt) |
| DealerAppScreen (`client/screen/apps`) | ja | ja | War Platzhalter; zeigt jetzt Verkäufer in Reichweite |
| GangAppScreen (`client/screen/apps`) | teilweise | ja | Befunde vom 23.12. behoben (Kopf, Knöpfe, Beschnitt) |
| MembershipSelectionScreen (`client/screen/apps`) | teilweise | ja | Befunde vom 23.12. behoben (Kopf, Knöpfe, Beschnitt) |
| MessagesAppScreen (`client/screen/apps`) | ja | ja | Scrollrichtung war verkehrt, behoben |
| MissionsAppScreen (`client/screen/apps`) | teilweise | ja | Befunde vom 23.12. behoben (Kopf, Knöpfe, Beschnitt) |
| OrderAppScreen (`client/screen/apps`) | ja | ja | Es gibt kein Bestellsystem, App ist immer leer |
| PlotAppScreen (`client/screen/apps`) | teilweise | ja | Rohe Namen wie "City TOWING_SERVICE"; Kaufen offen |
| ProducerLevelAppScreen (`client/screen/apps`) | teilweise | ja | Kategorien offen |
| ProductsAppScreen (`client/screen/apps`) | ja | ja | War Platzhalter; zeigt jetzt mitgeführte Ware |
| SettingsAppScreen (`client/screen/apps`) | teilweise | ja | Schalter und Regler offen |
| TowingServiceAppScreen (`client/screen/apps`) | teilweise | ja | Befunde vom 23.12. behoben (Kopf, Knöpfe, Beschnitt) |
| TowingYardSelectionScreen (`client/screen/apps`) | durchgeklickt | ja | 23.12.: im Spiel geöffnet und bedient, Darstellungsfehler behoben |

## Karte und Minimap

| Fenster | geprüft | gestaltet | Befund |
|---|---|---|---|
| ForgeEvents (`mapview/integration/forge/forge`) | offen | offen |  |
| BaseMapScreen (`mapview/presentation/screen`) | offen | offen |  |
| MapOptionsScreen (`mapview/presentation/screen`) | geöffnet | ja |  |
| PopupScreen (`mapview/presentation/screen`) | offen | offen |  |
| WorldMapScreen (`mapview/presentation/screen`) | geöffnet | ja |  |

## Missionseditor

| Fenster | geprüft | gestaltet | Befund |
|---|---|---|---|
| ScenarioEditorScreen (`client/screen/apps`) | geöffnet | ja |  |

## Fahrzeuge, Abschleppen, Lager

| Fenster | geprüft | gestaltet | Befund |
|---|---|---|---|
| TowingInvoiceScreen (`towing/screen`) | durchgeklickt | ja | 23.12.: im Spiel geöffnet und bedient, Darstellungsfehler behoben |
| GuiFuelStation (`vehicle/gui`) | geöffnet | ja |  |
| GuiTireChange (`vehicle/gui`) | durchgeklickt | ja | 23.12.: im Spiel geöffnet und bedient, Darstellungsfehler behoben |
| GuiVehicle (`vehicle/gui`) | geöffnet | ja |  |
| GuiVehicleInventory (`vehicle/gui`) | offen | ja |  |
| GuiWorkshop (`vehicle/gui`) | durchgeklickt | ja | 23.12.: im Spiel geöffnet und bedient, Darstellungsfehler behoben |
| WarehouseScreen (`warehouse/screen`) | geöffnet | ja |  |

## Getränke und Lebensmittel

| Fenster | geprüft | gestaltet | Befund |
|---|---|---|---|
| BottlingStationScreen (`beer/screen`) | geöffnet | ja |  |
| LargeBeerFermentationTankScreen (`beer/screen`) | geöffnet | ja |  |
| LargeBrewKettleScreen (`beer/screen`) | geöffnet | ja |  |
| LargeConditioningTankScreen (`beer/screen`) | geöffnet | ja |  |
| MaltingStationScreen (`beer/screen`) | geöffnet | ja |  |
| MashTunScreen (`beer/screen`) | geöffnet | ja |  |
| MediumBeerFermentationTankScreen (`beer/screen`) | geöffnet | ja |  |
| MediumBrewKettleScreen (`beer/screen`) | geöffnet | ja |  |
| MediumConditioningTankScreen (`beer/screen`) | geöffnet | ja |  |
| SmallBeerFermentationTankScreen (`beer/screen`) | geöffnet | ja |  |
| SmallBrewKettleScreen (`beer/screen`) | geöffnet | ja |  |
| SmallConditioningTankScreen (`beer/screen`) | geöffnet | ja |  |
| CurdlingVatScreen (`cheese/screen`) | geöffnet | ja |  |
| LargeAgingCaveScreen (`cheese/screen`) | geöffnet | ja |  |
| LargeCheesePressScreen (`cheese/screen`) | geöffnet | ja |  |
| MediumAgingCaveScreen (`cheese/screen`) | geöffnet | ja |  |
| MediumCheesePressScreen (`cheese/screen`) | geöffnet | ja |  |
| PackagingStationScreen (`cheese/screen`) | geöffnet | ja |  |
| PasteurizationStationScreen (`cheese/screen`) | geöffnet | ja |  |
| SmallAgingCaveScreen (`cheese/screen`) | geöffnet | ja |  |
| SmallCheesePressScreen (`cheese/screen`) | geöffnet | ja |  |
| CoolingTunnelScreen (`chocolate/screen`) | geöffnet | ja |  |
| EnrobingMachineScreen (`chocolate/screen`) | geöffnet | ja |  |
| GrindingMillScreen (`chocolate/screen`) | geöffnet | ja |  |
| LargeConchingMachineScreen (`chocolate/screen`) | geöffnet | ja |  |
| LargeMoldingStationScreen (`chocolate/screen`) | geöffnet | ja |  |
| MediumConchingMachineScreen (`chocolate/screen`) | geöffnet | ja |  |
| MediumMoldingStationScreen (`chocolate/screen`) | geöffnet | ja |  |
| PressingStationScreen (`chocolate/screen`) | geöffnet | ja |  |
| RoastingStationScreen (`chocolate/screen`) | geöffnet | ja |  |
| SmallConchingMachineScreen (`chocolate/screen`) | geöffnet | ja |  |
| SmallMoldingStationScreen (`chocolate/screen`) | geöffnet | ja |  |
| TemperingStationScreen (`chocolate/screen`) | geöffnet | ja |  |
| WinnowingMachineScreen (`chocolate/screen`) | geöffnet | ja |  |
| WrappingStationScreen (`chocolate/screen`) | geöffnet | ja |  |
| CoffeeGrinderScreen (`coffee/screen`) | geöffnet | ja |  |
| CoffeePackagingTableScreen (`coffee/screen`) | geöffnet | ja |  |
| LargeCoffeeRoasterScreen (`coffee/screen`) | geöffnet | ja |  |
| MediumCoffeeRoasterScreen (`coffee/screen`) | geöffnet | ja |  |
| SmallCoffeeRoasterScreen (`coffee/screen`) | geöffnet | ja |  |
| WetProcessingStationScreen (`coffee/screen`) | geöffnet | ja |  |
| AdvancedBeehiveScreen (`honey/screen`) | geöffnet | ja |  |
| ApiaryScreen (`honey/screen`) | geöffnet | ja |  |
| BeehiveScreen (`honey/screen`) | geöffnet | ja |  |
| BottlingStationScreen (`honey/screen`) | geöffnet | ja |  |
| CentrifugalExtractorScreen (`honey/screen`) | geöffnet | ja |  |
| CreamingStationScreen (`honey/screen`) | geöffnet | ja |  |
| FilteringStationScreen (`honey/screen`) | geöffnet | ja |  |
| HoneyExtractorScreen (`honey/screen`) | geöffnet | ja |  |
| LargeAgingChamberScreen (`honey/screen`) | geöffnet | ja |  |
| MediumAgingChamberScreen (`honey/screen`) | geöffnet | ja |  |
| ProcessingStationScreen (`honey/screen`) | geöffnet | ja |  |
| SmallAgingChamberScreen (`honey/screen`) | geöffnet | ja |  |
| CrushingStationScreen (`wine/screen`) | geöffnet | ja |  |
| LargeAgingBarrelScreen (`wine/screen`) | geöffnet | ja |  |
| LargeFermentationTankScreen (`wine/screen`) | geöffnet | ja |  |
| LargeWinePressScreen (`wine/screen`) | geöffnet | ja |  |
| MediumAgingBarrelScreen (`wine/screen`) | geöffnet | ja |  |
| MediumFermentationTankScreen (`wine/screen`) | geöffnet | ja |  |
| MediumWinePressScreen (`wine/screen`) | geöffnet | ja |  |
| SmallAgingBarrelScreen (`wine/screen`) | geöffnet | ja |  |
| SmallFermentationTankScreen (`wine/screen`) | geöffnet | ja |  |
| SmallWinePressScreen (`wine/screen`) | geöffnet | ja |  |
| WineBottlingStationScreen (`wine/screen`) | geöffnet | ja |  |

## Drogenproduktion

| Fenster | geprüft | gestaltet | Befund |
|---|---|---|---|
| CuringJarScreen (`cannabis/screen`) | geöffnet | ja |  |
| HashPressScreen (`cannabis/screen`) | geöffnet | ja |  |
| OilExtractorScreen (`cannabis/screen`) | geöffnet | ja |  |
| TrimStationScreen (`cannabis/screen`) | geöffnet | ja |  |
| CrackCookerScreen (`coca/screen`) | geöffnet | ja |  |
| ExtractionVatScreen (`coca/screen`) | geöffnet | ja |  |
| RefineryScreen (`coca/screen`) | geöffnet | ja |  |
| MicroDoserScreen (`lsd/screen`) | geöffnet | ja |  |
| PillPressScreen (`mdma/screen`) | geöffnet | ja |  |
| ReductionKettleScreen (`meth/screen`) | geöffnet | ja |  |
| CookingStationScreen (`poppy/screen`) | geöffnet | ja |  |
| HeroinRefineryScreen (`poppy/screen`) | geöffnet | ja |  |
| OpiumPressScreen (`poppy/screen`) | geöffnet | ja |  |
| ScoringMachineScreen (`poppy/screen`) | geöffnet | ja |  |
| BigDryingRackScreen (`tobacco/screen`) | geöffnet | ja |  |
| BigFermentationBarrelScreen (`tobacco/screen`) | geöffnet | ja |  |
| LargePackagingTableScreen (`tobacco/screen`) | geöffnet | ja |  |
| MediumDryingRackScreen (`tobacco/screen`) | geöffnet | ja |  |
| MediumFermentationBarrelScreen (`tobacco/screen`) | geöffnet | ja |  |
| MediumPackagingTableScreen (`tobacco/screen`) | geöffnet | ja |  |
| SmallDryingRackScreen (`tobacco/screen`) | geöffnet | ja |  |
| SmallFermentationBarrelScreen (`tobacco/screen`) | geöffnet | ja |  |
| SmallPackagingTableScreen (`tobacco/screen`) | geöffnet | ja |  |

## Übrige

| Fenster | geprüft | gestaltet | Befund |
|---|---|---|---|
| HotbarTooltipOverlay (`client`) | offen | offen |  |
| PlotInfoHudOverlay (`client`) | offen | offen |  |
| PlotInfoScreen (`client`) | geöffnet | ja |  |
| QualityHandRenderHandler (`client`) | offen | offen |  |
| TobaccoPotHudOverlay (`client`) | offen | offen |  |
| WantedLevelOverlay (`client`) | offen | offen |  |
| ConfigScreen (`client/gui`) | offen | offen |  |
| AchievementConfigScreen (`client/gui/config`) | durchgeklickt | ja | 23.12.: im Spiel geöffnet und bedient, Darstellungsfehler behoben |
| AdvancedEconomyConfigScreen (`client/gui/config`) | geöffnet | ja |  |
| ClientConfigScreen (`client/gui/config`) | geöffnet | ja |  |
| ConfigCategoryScreen (`client/gui/config`) | durchgeklickt | ja | 23.12.: im Spiel geöffnet und bedient, Darstellungsfehler behoben |
| DynamicPricingConfigScreen (`client/gui/config`) | geöffnet | ja |  |
| EconomyConfigScreen (`client/gui/config`) | geöffnet | ja |  |
| EconomyPricesConfigScreen (`client/gui/config`) | durchgeklickt | ja | 23.12.: im Spiel geöffnet und bedient, Darstellungsfehler behoben |
| NPCBlockListConfigScreen (`client/gui/config`) | durchgeklickt | ja | 23.12.: im Spiel geöffnet und bedient, Darstellungsfehler behoben |
| NPCConfigScreen (`client/gui/config`) | geöffnet | ja |  |
| PlotBlockRestrictionConfigScreen (`client/gui/config`) | durchgeklickt | ja | 23.12.: im Spiel geöffnet und bedient, Darstellungsfehler behoben |
| PlotConfigScreen (`client/gui/config`) | geöffnet | ja |  |
| PoliceConfigScreen (`client/gui/config`) | geöffnet | ja |  |
| ProductionBlockCatalogScreen (`client/gui/config`) | durchgeklickt | ja | 23.12.: im Spiel geöffnet und bedient, Darstellungsfehler behoben |
| StealingConfigScreen (`client/gui/config`) | geöffnet | ja |  |
| TobaccoConfigScreen (`client/gui/config`) | geöffnet | ja |  |
| UtilityBlockListConfigScreen (`client/gui/config`) | durchgeklickt | ja | 23.12.: im Spiel geöffnet und bedient, Darstellungsfehler behoben |
| WarehouseConfigScreen (`client/gui/config`) | durchgeklickt | ja | 23.12.: im Spiel geöffnet und bedient, Darstellungsfehler behoben |
| WorkshopConfigScreen (`client/gui/config`) | durchgeklickt | ja | 23.12.: im Spiel geöffnet und bedient, Darstellungsfehler behoben |
| ATMScreen (`economy/screen`) | geöffnet | ja |  |
| MessageNotificationOverlay (`messaging`) | offen | offen |  |
| PrisonScreen (`npc/crime/prison/client`) | geöffnet | ja |  |
| WeaponClientEventHandler (`weapon/handler`) | offen | offen |  |

## NPC

| Fenster | geprüft | gestaltet | Befund |
|---|---|---|---|
| BankerScreen (`npc/client/screen`) | durchgeklickt | ja | 23.12.: im Spiel geöffnet und bedient, Darstellungsfehler behoben |
| CreditAdvisorScreen (`npc/client/screen`) | durchgeklickt | ja | 23.12.: im Spiel geöffnet und bedient, Darstellungsfehler behoben |
| MerchantShopScreen (`npc/client/screen`) | durchgeklickt | ja | 23.12.: im Spiel geöffnet und bedient, Darstellungsfehler behoben |
| NPCInteractionScreen (`npc/client/screen`) | durchgeklickt | ja | 23.12.: im Spiel geöffnet und bedient, Darstellungsfehler behoben |
| NPCSpawnerScreen (`npc/client/screen`) | durchgeklickt | ja | 23.12.: im Spiel geöffnet und bedient, Darstellungsfehler behoben |
| ShopEditorScreen (`npc/client/screen`) | durchgeklickt | ja | 23.12.: im Spiel geöffnet und bedient, Darstellungsfehler behoben |
| StealingScreen (`npc/client/screen`) | durchgeklickt | ja | 23.12.: im Spiel geöffnet und bedient, Darstellungsfehler behoben |
| StockMarketScreen (`npc/client/screen`) | durchgeklickt | ja | 23.12.: im Spiel geöffnet und bedient, Darstellungsfehler behoben |
| TobaccoNegotiationScreen (`tobacco/screen`) | durchgeklickt | ja | 23.12.: im Spiel geöffnet und bedient, Darstellungsfehler behoben |
