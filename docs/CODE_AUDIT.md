# Vollprüfung des Quellcodes

Begonnen 24.12.2026. Ziel: jede Java-Datei gelesen, Fehler repariert und getestet.

Status je Datei: `[ ]` offen, `[x]` gelesen und in Ordnung, `[F]` Fehler gefunden und behoben, `[?]` Entscheidung nötig (unten erklärt).

## Befunde

### Behoben
- Maschinen: Ausgang wurde nach dem Entnehmen nicht bemerkt, zweite Zutat ging beim Neuladen verloren
- Tabakfass Shift-Klick und gemischte Sorten; Traubenmuehle, Honigschleudern, Conche, Weinfass, Kaffeeverpackung
- Inhalt ging beim Abbauen verloren; Trockengestelle ebenso
- Maischebottich nahm leeren Eimer als Wasser; Molkekessel gab Eimer nicht zurueck
- Kaeselaib stapelte nicht (Keller fassten nur 1); Verpackungsstation ohne Wirkung; tote Slots; Balken ueber 100%
- Abfuellart-Pakete ohne Abstandspruefung
- Kaffee: Nassaufbereitung immer Arabica, Roester ohne Fortschritt, Ernte an oberer Pflanzenhaelfte verloren
- Schokolade: Tafelgroesse/Datum ignoriert, Mehrfachverpacken, Rohschluessel im Namen, Kuehltunnel nahm alles, Balken hinter Slots
- Honig: Reife nach Sekunden statt Minuten, Alter beim Umlegen verloren
- Tabak: Auspacken wandelte Sorten um, Verpackung ging verloren, Verkauf ohne Geld, Platzhalterwerte im Verhandlungsfenster, fehlende Abstandspruefungen, Flasche an fremden Pflanzen
- Cannabis/Koka/Mohn: Ernte doppelt; Cannabis: Qualitaet ueber Mischen aufwertbar, Inhalte beim Abbauen verloren, Loesungsmittel ging verloren, Trimmstation mischte Sorten
- Anzeige-Slots (11 Menues): Zahlentaste kopierte Items beliebig oft; diese Fenster liessen die Schnellleiste ausserhalb des Hintergrunds
- Koka: Entnahme mischte Sorten/Qualitaeten, Crack-Kocher wertete Qualitaet auf, Brennstoff verschwendet, Inhalte beim Abbauen verloren
- Mohn: wie Koka (Mischen, Verschwendung, Verlust beim Abbauen); Ritzmesser-Rezept fehlte
- 40 Maschinen holten nach Strom-/Wasserausfall die ganze Ausfallzeit nach
- Minigames Reduktionskessel, Mikrodosierer, Tablettenpresse wirkten nur auf dem Client (Meth/LSD/MDMA nicht herstellbar)
- Meth: Qualitaet ueber Mischen aufwertbar, Inhalte beim Abbauen verloren, Reinheit im Tooltip sprang, feste Texte
- LSD: Presse konnte mehr als 64 Blotter erzeugen (beim Speichern verloren), Nachlegen kurz vor Ende, Inhalte beim Abbauen verloren; Tooltip versprach Konsum
- MDMA: Qualitaet ueber Nachlegen aufwertbar, Nachlegen kurz vor Ende, Inhalte beim Abbauen verloren
- KRITISCH: 124 Bloecke (alle Maschinen, Toepfe, Lampen, Gestelle) liessen beim Abbauen nichts fallen (keine Beute-Tabellen); im Spiel geprueft, 150 Varianten liefern genau 1 Item
- Pilze: mittlere/grosse Klimalampe wurde nach dem Neuladen zur kleinen
- KRITISCH: Pflanzen verloren beim Neuladen Daten, wenn wenig Erde uebrig war; Duenger/Booster wirkten bei jedem Laden erneut; Wachstum begann wieder bei null
- Pilze wuchsen im Dunkeln nicht; Klimalampen ohne Wirkung (Boni jetzt aktiv, Licht gedimmt); volle Taschen verloren die Ernte
- Waffen: Schusszahl/Slot ungeprueft vom Client, Spezialmunition ohne Besitz, Auswahl ging beim Nachladen verloren, FOV dauerhaft 70, Dauerfeuer nach Neustart, feste Texte
- Nebenkosten: Statistik lud Chunks nach, verschwundene Verbraucher zaehlten weiter, Kategorien deutsch
- Auswahlwerkzeug: Volumen falsch bei Ecken in umgekehrter Richtung
- KRITISCH (modifizierter Client): Menge 0 gab ein Fahrzeug gratis; totes NPC-Aktionspaket (Entfuehren/Anwerben/Missionen ohne Pruefung) entfernt; Bestehlen/Kaufen/Boerse/NPC-Erzeugen/Bankschalter von ueberall; NaN-Betraege; Code-Schloesser durchprobierbar
- Fahrzeuge: fremde Fahrzeuge in der Werkstatt aenderbar, Tanken/Lenken ohne Pruefung, Reifenstapel verschwand; Nebenkosten-Schulden gingen an den Kaeufer ueber
- Apartments: Kaution folgte der aktuellen Miete (Geldschleife), bei Raeumung verloren
- Befehle: /gang create und accept ohne Level und Gebuehr, /lock code durchprobierbar aus jeder Entfernung
- Blockkoordinaten bei negativen Werten falsch gerundet (Nebenkostenbefehl, Flucht, Fahrzeug, Suche)
- Kredite buchten nach jedem Neustart eine Rate extra; Raten erst beim Abschluss gespeichert; Sparstrafe ignorierte Config; Dauerauftrag zeigte UUIDs
- Geld aus dem Dispo an andere (Dauerauftrag, Gang-Kasse, Sparkonto, Kopfgeld, Miete, Grundstueckskauf) gesperrt; Einkaeufe im Dispo bleiben (Entscheidung offen)
- Krankenhaus-Spawn und Gebuehr nicht gespeichert, ohne Spawn Teleport nach 0/64/0; Shop-Konten nie gespeichert
- Explosionen von aussen zerstoerten Grundstuecksbloecke; Eimer (Wasser/Lava) waren ungeschuetzt. (Maschinen/Faesser auf gekauften Grundstuecken waren durch BlockProtectionHandler schon geschuetzt.)
- Verschlossene Tueren: auf fremden Grundstuecken griff kein Dietrich/Schluessel/Code, weil der Grundstuecksschutz zuerst abbrach
- Lager: ausverkaufte Artikel wurden nie nachgeliefert; doppelt belegte Faecher bezahlt, nicht beliefert; Client sah geleerte Faecher/Verkaeufer weiter
- /market zeigte immer 0 Artikel (kein Handel gemeldet, Takt nie aufgerufen)
- Lager-Fenster: Knoepfe ueber Text/ausserhalb, Statistik und NPC-Liste nicht scrollbar, Verkaeuferliste lief ueber
- Abschleppen: Stellplaetze wurden nie frei, Fahren ohne Spritverbrauch, doppelte Zaehlung, Mitgliedschaft nie verlaengert/nicht kuendbar, deutsche Gebietstitel fest im Code
- KRITISCH: Tuerschloesser umgehbar (Werkzeug/falscher Schluessel oeffnete Holztueren), Schluessel fuer Holztueren nie herstellbar, Doppelschloss ohne Schluessel per Code
- Geheimtueren/Schalter/Aufzug: Fremde konnten Tarnung aendern und Aufzuege anbinden; "getrennt"-Meldung bei voller Verknuepfungsliste
- Erfolge/Level-Meldungen wurden auf dem Server uebersetzt bzw. waren fest Englisch; Drogenverkauf zaehlte nicht fuer "Grossverdiener"
- KRITISCH: Verbrechensdaten/Fahndung wurden nie gespeichert, Erfolgsfortschritt ging beim Beenden verloren
- Blockschutz suchte alle 30 s die ganze Weltgrenze nach NPCs ab (Ruckler)
- Gang: Rauswurf nach 6 Minuten statt 6 Wochen, Stellvertreter konnte Boss degradieren, Gebiete/Kasse aufgeloester Gangs verloren, langer Gebietsname sprengte Sync
- Gang-Auftraege zahlten anders als angezeigt, Bonus nie ausgezahlt; Namensschilder mit Gang-Info riesig und unausgerichtet
- KRITISCH: Story-Missionen verschwanden nach jedem Neustart samt Fortschritt; ohne Zaehlbedingung nie abschliessbar
- Offen: Der Missionseditor bietet ~180 Bausteine an, das Spiel fuehrt ~17 aus (Editor warnt jetzt beim Speichern)
- Schuldhaft mit 0 Euro Kaution freikaufbar; Festnahme ohne Gefaengnis teleportierte nach 0/0/0
- Offen: Gang-Szenarien "aktiv in Rotation" werden nirgends ausgefuehrt

### Noch offen aus den Befunden
- Fest eingebaute Namen in Enums (Altersstufe, Verfahren) uebersetzen; Reifehoehlen zeigen kein Alter

## Arbeitsstand (zum Weitermachen nach Unterbrechung)

- Hilfsskripte im Zwischenordner C:/Users/lucka/AppData/Local/Temp/claude/s/541751508851/scratchpad: show.pl, dump.pl (dump_<paket>.txt: alle Dateien platzsparend), mark.sh <paket> (hakt ab), worldbackup3 (saubere Testwelt)
- Testtreiber src/main/java/de/rolandsw/schedulemc/devtest/ (NpcTestDriver, CycleTest): NIE committen, am Ende loeschen. Aktionen ueber run/npctest/in.txt, "cycle" testet alle Maschinen zweimal
- Committet ohne devtest: git add -A -- . ':!src/main/java/de/rolandsw/schedulemc/devtest'
- Gelesen: beer, wine, cheese, coffee, chocolate, honey, tobacco, cannabis. Offen in economy: EconomyCycle, GlobalEconomyTracker, PriceManager, RateLimiter, TransactionHistory, AntiExploitManager, BlockShopCatalog, ClientBankDataCache, Sync/RequestBankData, ATMScreen. Als naechstes: region (PlotRegion, Index, Cache, Sync), market, util, warehouse, data, towing, territory, lock, secretdoors, achievement, level, messaging, events, player, world, config, mission, gang, npc, client, mapview, vehicle, Wurzeldateien
- Spaeter im Spiel zu pruefen: cycle-Test erneut, Abbau-Drops, verschobene Balken, Verhandlungsfenster, Verpackungstische
- Fuer den Abschlussbericht: gruenes Bier braucht 15 MC-Tage (5 h) im Reifetank; 1 Honig-Reifetag jetzt 100 Ticks (meine Wahl); Kaffeepakete 16/32/64 (meine Wahl)

## Dateien

### ModCreativeTabs.java
- [x] ModCreativeTabs.java (677)

### ScheduleMC.java
- [x] ScheduleMC.java (1032)

### achievement
- [x] achievement/Achievement.java (78)
- [x] achievement/AchievementCategory.java (38)
- [x] achievement/AchievementDefaults.java (86)
- [x] achievement/AchievementManager.java (698)
- [x] achievement/AchievementTier.java (46)
- [x] achievement/AchievementTracker.java (278)
- [x] achievement/PlayerAchievements.java (98)

### achievement/client
- [x] achievement/client/ClientAchievementCache.java (225)

### achievement/network
- [x] achievement/network/AchievementData.java (97)
- [x] achievement/network/AchievementNetworkHandler.java (85)
- [x] achievement/network/RequestAchievementConfigPacket.java (52)
- [x] achievement/network/RequestAchievementDataPacket.java (87)
- [x] achievement/network/SaveAchievementConfigPacket.java (71)
- [x] achievement/network/SyncAchievementConfigPacket.java (49)
- [x] achievement/network/SyncAchievementDataPacket.java (81)

### beer
- [x] beer/BeerAgeLevel.java (56)
- [x] beer/BeerProcessingMethod.java (41)
- [x] beer/BeerQuality.java (100)
- [x] beer/BeerType.java (112)

### beer/blockentity
- [x] beer/blockentity/AbstractBeerFermentationTankBlockEntity.java (230)
- [x] beer/blockentity/AbstractBrewKettleBlockEntity.java (232)
- [x] beer/blockentity/AbstractConditioningTankBlockEntity.java (221)
- [x] beer/blockentity/BeerBlockEntities.java (95)
- [x] beer/blockentity/BottlingStationBlockEntity.java (350)
- [x] beer/blockentity/LargeBeerFermentationTankBlockEntity.java (43)
- [x] beer/blockentity/LargeBrewKettleBlockEntity.java (43)
- [x] beer/blockentity/LargeConditioningTankBlockEntity.java (43)
- [x] beer/blockentity/MaltingStationBlockEntity.java (214)
- [x] beer/blockentity/MashTunBlockEntity.java (234)
- [x] beer/blockentity/MediumBeerFermentationTankBlockEntity.java (43)
- [x] beer/blockentity/MediumBrewKettleBlockEntity.java (43)
- [x] beer/blockentity/MediumConditioningTankBlockEntity.java (43)
- [x] beer/blockentity/SmallBeerFermentationTankBlockEntity.java (43)
- [x] beer/blockentity/SmallBrewKettleBlockEntity.java (43)
- [x] beer/blockentity/SmallConditioningTankBlockEntity.java (43)

### beer/blocks
- [x] beer/blocks/BeerBlocks.java (134)
- [x] beer/blocks/BottlingStationBlock.java (52)
- [x] beer/blocks/LargeBeerFermentationTankBlock.java (53)
- [x] beer/blocks/LargeBrewKettleBlock.java (52)
- [x] beer/blocks/LargeConditioningTankBlock.java (52)
- [x] beer/blocks/MaltingStationBlock.java (52)
- [x] beer/blocks/MashTunBlock.java (52)
- [x] beer/blocks/MediumBeerFermentationTankBlock.java (53)
- [x] beer/blocks/MediumBrewKettleBlock.java (52)
- [x] beer/blocks/MediumConditioningTankBlock.java (52)
- [x] beer/blocks/SmallBeerFermentationTankBlock.java (53)
- [x] beer/blocks/SmallBrewKettleBlock.java (52)
- [x] beer/blocks/SmallConditioningTankBlock.java (52)

### beer/items
- [x] beer/items/BeerBottleItem.java (197)
- [x] beer/items/BeerItems.java (207)

### beer/menu
- [x] beer/menu/BeerMenuTypes.java (71)
- [x] beer/menu/BottlingStationMenu.java (87)
- [x] beer/menu/LargeBeerFermentationTankMenu.java (86)
- [x] beer/menu/LargeBrewKettleMenu.java (86)
- [x] beer/menu/LargeConditioningTankMenu.java (90)
- [x] beer/menu/MaltingStationMenu.java (85)
- [x] beer/menu/MashTunMenu.java (86)
- [x] beer/menu/MediumBeerFermentationTankMenu.java (86)
- [x] beer/menu/MediumBrewKettleMenu.java (86)
- [x] beer/menu/MediumConditioningTankMenu.java (90)
- [x] beer/menu/SmallBeerFermentationTankMenu.java (86)
- [x] beer/menu/SmallBrewKettleMenu.java (86)
- [x] beer/menu/SmallConditioningTankMenu.java (90)

### beer/network
- [x] beer/network/BeerNetworking.java (44)
- [x] beer/network/ProcessingMethodPacket.java (42)

### beer/screen
- [x] beer/screen/BottlingStationScreen.java (90)
- [x] beer/screen/LargeBeerFermentationTankScreen.java (91)
- [x] beer/screen/LargeBrewKettleScreen.java (91)
- [x] beer/screen/LargeConditioningTankScreen.java (69)
- [x] beer/screen/MaltingStationScreen.java (91)
- [x] beer/screen/MashTunScreen.java (91)
- [x] beer/screen/MediumBeerFermentationTankScreen.java (91)
- [x] beer/screen/MediumBrewKettleScreen.java (91)
- [x] beer/screen/MediumConditioningTankScreen.java (69)
- [x] beer/screen/SmallBeerFermentationTankScreen.java (91)
- [x] beer/screen/SmallBrewKettleScreen.java (91)
- [x] beer/screen/SmallConditioningTankScreen.java (69)

### cannabis
- [x] cannabis/CannabisQuality.java (72)
- [x] cannabis/CannabisStrain.java (95)

### cannabis/blockentity
- [x] cannabis/blockentity/CannabisBlockEntities.java (41)
- [x] cannabis/blockentity/CuringJarBlockEntity.java (186)
- [x] cannabis/blockentity/HashPressBlockEntity.java (211)
- [x] cannabis/blockentity/OilExtractorBlockEntity.java (268)
- [x] cannabis/blockentity/TrimStationBlockEntity.java (187)

### cannabis/blocks
- [x] cannabis/blocks/CannabisBlocks.java (84)
- [x] cannabis/blocks/CannabisPlantBlock.java (345)
- [x] cannabis/blocks/CuringJarBlock.java (75)
- [x] cannabis/blocks/HashPressBlock.java (75)
- [x] cannabis/blocks/OilExtractorBlock.java (75)
- [x] cannabis/blocks/TrimStationBlock.java (57)

### cannabis/data
- [x] cannabis/data/CannabisPlantData.java (133)

### cannabis/items
- [x] cannabis/items/CannabisItems.java (48)
- [x] cannabis/items/CannabisOilItem.java (99)
- [x] cannabis/items/CannabisSeedItem.java (61)
- [x] cannabis/items/CuredBudItem.java (114)
- [x] cannabis/items/DriedBudItem.java (80)
- [x] cannabis/items/FreshBudItem.java (80)
- [x] cannabis/items/HashItem.java (99)
- [x] cannabis/items/TrimItem.java (84)
- [x] cannabis/items/TrimmedBudItem.java (95)

### cannabis/menu
- [x] cannabis/menu/CannabisMenuTypes.java (33)
- [x] cannabis/menu/CuringJarMenu.java (228)
- [x] cannabis/menu/HashPressMenu.java (234)
- [x] cannabis/menu/OilExtractorMenu.java (292)
- [x] cannabis/menu/TrimStationMenu.java (251)

### cannabis/screen
- [x] cannabis/screen/CuringJarScreen.java (134)
- [x] cannabis/screen/HashPressScreen.java (168)
- [x] cannabis/screen/OilExtractorScreen.java (190)
- [x] cannabis/screen/TrimStationScreen.java (200)

### cheese
- [x] cheese/CheeseAgeLevel.java (51)
- [x] cheese/CheeseProcessingMethod.java (34)
- [x] cheese/CheeseQuality.java (97)
- [x] cheese/CheeseType.java (85)

### cheese/blockentity
- [x] cheese/blockentity/AbstractAgingCaveBlockEntity.java (170)
- [x] cheese/blockentity/AbstractCheesePressBlockEntity.java (191)
- [x] cheese/blockentity/CheeseBlockEntities.java (76)
- [x] cheese/blockentity/CurdlingVatBlockEntity.java (219)
- [x] cheese/blockentity/LargeAgingCaveBlockEntity.java (39)
- [x] cheese/blockentity/LargeCheesePressBlockEntity.java (38)
- [x] cheese/blockentity/MediumAgingCaveBlockEntity.java (39)
- [x] cheese/blockentity/MediumCheesePressBlockEntity.java (38)
- [x] cheese/blockentity/PackagingStationBlockEntity.java (248)
- [x] cheese/blockentity/PasteurizationStationBlockEntity.java (172)
- [x] cheese/blockentity/SmallAgingCaveBlockEntity.java (39)
- [x] cheese/blockentity/SmallCheesePressBlockEntity.java (38)

### cheese/blocks
- [x] cheese/blocks/CheeseBlocks.java (101)
- [x] cheese/blocks/CurdlingVatBlock.java (52)
- [x] cheese/blocks/LargeAgingCaveBlock.java (54)
- [x] cheese/blocks/LargeCheesePressBlock.java (53)
- [x] cheese/blocks/MediumAgingCaveBlock.java (54)
- [x] cheese/blocks/MediumCheesePressBlock.java (53)
- [x] cheese/blocks/PackagingStationBlock.java (56)
- [x] cheese/blocks/PasteurizationStationBlock.java (52)
- [x] cheese/blocks/SmallAgingCaveBlock.java (54)
- [x] cheese/blocks/SmallCheesePressBlock.java (53)

### cheese/items
- [x] cheese/items/CheeseCurdItem.java (51)
- [x] cheese/items/CheeseItems.java (72)
- [x] cheese/items/CheeseWheelItem.java (117)
- [x] cheese/items/RennetItem.java (12)

### cheese/menu
- [x] cheese/menu/CheeseMenuTypes.java (58)
- [x] cheese/menu/CurdlingVatMenu.java (78)
- [x] cheese/menu/LargeAgingCaveMenu.java (73)
- [x] cheese/menu/LargeCheesePressMenu.java (77)
- [x] cheese/menu/MediumAgingCaveMenu.java (73)
- [x] cheese/menu/MediumCheesePressMenu.java (77)
- [x] cheese/menu/PackagingStationMenu.java (79)
- [x] cheese/menu/PasteurizationStationMenu.java (77)
- [x] cheese/menu/SmallAgingCaveMenu.java (73)
- [x] cheese/menu/SmallCheesePressMenu.java (77)

### cheese/network
- [x] cheese/network/CheeseNetworking.java (44)
- [x] cheese/network/ProcessingMethodPacket.java (37)

### cheese/screen
- [x] cheese/screen/CurdlingVatScreen.java (89)
- [x] cheese/screen/LargeAgingCaveScreen.java (69)
- [x] cheese/screen/LargeCheesePressScreen.java (89)
- [x] cheese/screen/MediumAgingCaveScreen.java (69)
- [x] cheese/screen/MediumCheesePressScreen.java (89)
- [x] cheese/screen/PackagingStationScreen.java (89)
- [x] cheese/screen/PasteurizationStationScreen.java (89)
- [x] cheese/screen/SmallAgingCaveScreen.java (69)
- [x] cheese/screen/SmallCheesePressScreen.java (89)

### chocolate
- [x] chocolate/ChocolateAgeLevel.java (89)
- [x] chocolate/ChocolateProcessingMethod.java (52)
- [x] chocolate/ChocolateQuality.java (100)
- [x] chocolate/ChocolateType.java (116)

### chocolate/blockentity
- [x] chocolate/blockentity/AbstractConchingMachineBlockEntity.java (303)
- [x] chocolate/blockentity/AbstractMoldingStationBlockEntity.java (264)
- [x] chocolate/blockentity/ChocolateBlockEntities.java (111)
- [x] chocolate/blockentity/CoolingTunnelBlockEntity.java (189)
- [x] chocolate/blockentity/EnrobingMachineBlockEntity.java (235)
- [x] chocolate/blockentity/GrindingMillBlockEntity.java (193)
- [x] chocolate/blockentity/LargeConchingMachineBlockEntity.java (44)
- [x] chocolate/blockentity/LargeMoldingStationBlockEntity.java (51)
- [x] chocolate/blockentity/MediumConchingMachineBlockEntity.java (44)
- [x] chocolate/blockentity/MediumMoldingStationBlockEntity.java (51)
- [x] chocolate/blockentity/PressingStationBlockEntity.java (197)
- [x] chocolate/blockentity/RoastingStationBlockEntity.java (197)
- [x] chocolate/blockentity/SmallConchingMachineBlockEntity.java (44)
- [x] chocolate/blockentity/SmallMoldingStationBlockEntity.java (51)
- [x] chocolate/blockentity/TemperingStationBlockEntity.java (214)
- [x] chocolate/blockentity/WinnowingMachineBlockEntity.java (196)
- [x] chocolate/blockentity/WrappingStationBlockEntity.java (251)

### chocolate/blocks
- [x] chocolate/blocks/ChocolateBlocks.java (162)
- [x] chocolate/blocks/CoolingTunnelBlock.java (49)
- [x] chocolate/blocks/EnrobingMachineBlock.java (49)
- [x] chocolate/blocks/GrindingMillBlock.java (49)
- [x] chocolate/blocks/LargeConchingMachineBlock.java (49)
- [x] chocolate/blocks/LargeMoldingStationBlock.java (49)
- [x] chocolate/blocks/MediumConchingMachineBlock.java (49)
- [x] chocolate/blocks/MediumMoldingStationBlock.java (49)
- [x] chocolate/blocks/PressingStationBlock.java (49)
- [x] chocolate/blocks/RoastingStationBlock.java (49)
- [x] chocolate/blocks/SmallConchingMachineBlock.java (49)
- [x] chocolate/blocks/SmallMoldingStationBlock.java (49)
- [x] chocolate/blocks/TemperingStationBlock.java (49)
- [x] chocolate/blocks/WinnowingMachineBlock.java (49)
- [x] chocolate/blocks/WrappingStationBlock.java (49)

### chocolate/items
- [x] chocolate/items/ChocolateBarItem.java (193)
- [x] chocolate/items/ChocolateItems.java (240)

### chocolate/menu
- [x] chocolate/menu/ChocolateMenuTypes.java (78)
- [x] chocolate/menu/CoolingTunnelMenu.java (89)
- [x] chocolate/menu/EnrobingMachineMenu.java (91)
- [x] chocolate/menu/GrindingMillMenu.java (89)
- [x] chocolate/menu/LargeConchingMachineMenu.java (95)
- [x] chocolate/menu/LargeMoldingStationMenu.java (91)
- [x] chocolate/menu/MediumConchingMachineMenu.java (93)
- [x] chocolate/menu/MediumMoldingStationMenu.java (91)
- [x] chocolate/menu/PressingStationMenu.java (91)
- [x] chocolate/menu/RoastingStationMenu.java (89)
- [x] chocolate/menu/SmallConchingMachineMenu.java (91)
- [x] chocolate/menu/SmallMoldingStationMenu.java (91)
- [x] chocolate/menu/TemperingStationMenu.java (89)
- [x] chocolate/menu/WinnowingMachineMenu.java (91)
- [x] chocolate/menu/WrappingStationMenu.java (93)

### chocolate/network
- [x] chocolate/network/ChocolateNetworking.java (44)
- [x] chocolate/network/ProcessingMethodPacket.java (42)

### chocolate/screen
- [x] chocolate/screen/CoolingTunnelScreen.java (91)
- [x] chocolate/screen/EnrobingMachineScreen.java (91)
- [x] chocolate/screen/GrindingMillScreen.java (91)
- [x] chocolate/screen/LargeConchingMachineScreen.java (91)
- [x] chocolate/screen/LargeMoldingStationScreen.java (92)
- [x] chocolate/screen/MediumConchingMachineScreen.java (91)
- [x] chocolate/screen/MediumMoldingStationScreen.java (92)
- [x] chocolate/screen/PressingStationScreen.java (91)
- [x] chocolate/screen/RoastingStationScreen.java (91)
- [x] chocolate/screen/SmallConchingMachineScreen.java (91)
- [x] chocolate/screen/SmallMoldingStationScreen.java (92)
- [x] chocolate/screen/TemperingStationScreen.java (91)
- [x] chocolate/screen/WinnowingMachineScreen.java (91)
- [x] chocolate/screen/WrappingStationScreen.java (91)

### client
- [ ] client/ClientLanguageSync.java (46)
- [ ] client/ClientModEvents.java (225)
- [ ] client/HotbarTooltipOverlay.java (120)
- [ ] client/InventoryBlockHandler.java (46)
- [ ] client/KeyBindings.java (37)
- [ ] client/PlotInfoClientHandler.java (22)
- [ ] client/PlotInfoHudOverlay.java (233)
- [ ] client/PlotInfoScreen.java (354)
- [ ] client/QualityFrameHidingModel.java (130)
- [ ] client/QualityHandRenderHandler.java (33)
- [ ] client/QualityItemColors.java (506)
- [ ] client/SmartphoneKeyHandler.java (66)
- [ ] client/SmartphonePlayerHandler.java (24)
- [ ] client/SmartphoneProtectionHandler.java (66)
- [ ] client/SmartphoneTracker.java (48)
- [ ] client/TobaccoPotHudOverlay.java (566)
- [ ] client/UpdateNotificationHandler.java (180)
- [ ] client/WantedLevelOverlay.java (173)

### client/gui
- [ ] client/gui/ConfigScreen.java (18)

### client/gui/config
- [ ] client/gui/config/AchievementConfigScreen.java (289)
- [ ] client/gui/config/AdvancedEconomyConfigScreen.java (442)
- [ ] client/gui/config/ClientConfigScreen.java (147)
- [ ] client/gui/config/ConfigCategoryScreen.java (224)
- [ ] client/gui/config/ConfigIO.java (151)
- [ ] client/gui/config/ConfigLabel.java (72)
- [ ] client/gui/config/DynamicPricingConfigScreen.java (145)
- [ ] client/gui/config/EconomyConfigScreen.java (355)
- [ ] client/gui/config/EconomyPricesConfigScreen.java (384)
- [ ] client/gui/config/NPCBlockListConfigScreen.java (286)
- [ ] client/gui/config/NPCConfigScreen.java (137)
- [ ] client/gui/config/PlotBlockRestrictionConfigScreen.java (338)
- [ ] client/gui/config/PlotConfigScreen.java (193)
- [ ] client/gui/config/PoliceConfigScreen.java (481)
- [ ] client/gui/config/ProductionBlockCatalogScreen.java (464)
- [ ] client/gui/config/StealingConfigScreen.java (135)
- [ ] client/gui/config/TobaccoConfigScreen.java (430)
- [ ] client/gui/config/UtilityBlockListConfigScreen.java (207)
- [ ] client/gui/config/WarehouseConfigScreen.java (93)
- [ ] client/gui/config/WorkshopConfigScreen.java (147)

### client/gui/theme
- [ ] client/gui/theme/UiButton.java (87)
- [ ] client/gui/theme/UiSlider.java (28)
- [ ] client/gui/theme/UiTheme.java (41)

### client/network
- [ ] client/network/SmartphoneNetworkHandler.java (38)
- [x] client/network/SmartphoneStatePacket.java (38)

### client/screen
- [ ] client/screen/CombinationLockScreen.java (172)
- [ ] client/screen/ConfirmDialogScreen.java (111)
- [ ] client/screen/InputDialogScreen.java (157)
- [ ] client/screen/SmartphoneScreen.java (144)

### client/screen/apps
- [ ] client/screen/apps/AchievementAppScreen.java (489)
- [ ] client/screen/apps/BankAppScreen.java (831)
- [ ] client/screen/apps/ChatScreen.java (447)
- [ ] client/screen/apps/ContactDetailScreen.java (137)
- [ ] client/screen/apps/ContactsAppScreen.java (81)
- [ ] client/screen/apps/CrimeStatsAppScreen.java (614)
- [ ] client/screen/apps/DealerAppScreen.java (52)
- [ ] client/screen/apps/GangAppScreen.java (1153)
- [ ] client/screen/apps/MembershipSelectionScreen.java (185)
- [ ] client/screen/apps/MessagesAppScreen.java (134)
- [ ] client/screen/apps/MissionsAppScreen.java (338)
- [ ] client/screen/apps/OrderAppScreen.java (23)
- [ ] client/screen/apps/PlotAppScreen.java (927)
- [ ] client/screen/apps/ProducerLevelAppScreen.java (547)
- [ ] client/screen/apps/ProductsAppScreen.java (50)
- [ ] client/screen/apps/ScenarioEditorScreen.java (1461)
- [ ] client/screen/apps/SettingsAppScreen.java (1027)
- [ ] client/screen/apps/TowingServiceAppScreen.java (395)
- [ ] client/screen/apps/TowingYardSelectionScreen.java (253)

### client/screen/phone
- [ ] client/screen/phone/PhoneScreen.java (141)

### coca
- [x] coca/CocaType.java (95)
- [x] coca/CrackQuality.java (81)

### coca/blockentity
- [x] coca/blockentity/AbstractExtractionVatBlockEntity.java (348)
- [x] coca/blockentity/AbstractRefineryBlockEntity.java (367)
- [x] coca/blockentity/BigExtractionVatBlockEntity.java (26)
- [x] coca/blockentity/BigRefineryBlockEntity.java (21)
- [x] coca/blockentity/CocaBlockEntities.java (71)
- [x] coca/blockentity/CrackCookerBlockEntity.java (265)
- [x] coca/blockentity/MediumExtractionVatBlockEntity.java (26)
- [x] coca/blockentity/MediumRefineryBlockEntity.java (21)
- [x] coca/blockentity/SmallExtractionVatBlockEntity.java (21)
- [x] coca/blockentity/SmallRefineryBlockEntity.java (21)

### coca/blocks
- [x] coca/blocks/BigExtractionVatBlock.java (57)
- [x] coca/blocks/BigRefineryBlock.java (59)
- [x] coca/blocks/CocaBlocks.java (139)
- [x] coca/blocks/CocaPlantBlock.java (344)
- [x] coca/blocks/CrackCookerBlock.java (77)
- [x] coca/blocks/MediumExtractionVatBlock.java (57)
- [x] coca/blocks/MediumRefineryBlock.java (59)
- [x] coca/blocks/SmallExtractionVatBlock.java (57)
- [x] coca/blocks/SmallRefineryBlock.java (59)

### coca/data
- [x] coca/data/CocaPlantData.java (133)

### coca/items
- [x] coca/items/BakingPowderItem.java (27)
- [x] coca/items/CocaItems.java (77)
- [x] coca/items/CocaPasteItem.java (101)
- [x] coca/items/CocaSeedItem.java (36)
- [x] coca/items/CocaineItem.java (86)
- [x] coca/items/CrackRockItem.java (104)
- [x] coca/items/FreshCocaLeafItem.java (100)

### coca/menu
- [x] coca/menu/CocaMenuTypes.java (23)
- [x] coca/menu/CrackCookerMenu.java (253)
- [x] coca/menu/ExtractionVatMenu.java (235)
- [x] coca/menu/RefineryMenu.java (239)

### coca/screen
- [x] coca/screen/CrackCookerScreen.java (266)
- [x] coca/screen/ExtractionVatScreen.java (162)
- [x] coca/screen/RefineryScreen.java (165)

### coffee
- [x] coffee/CoffeeGrindSize.java (39)
- [x] coffee/CoffeeQuality.java (89)
- [x] coffee/CoffeeRoastLevel.java (48)
- [x] coffee/CoffeeType.java (99)

### coffee/blockentity
- [x] coffee/blockentity/AbstractCoffeeRoasterBlockEntity.java (238)
- [x] coffee/blockentity/CoffeeBlockEntities.java (68)
- [x] coffee/blockentity/CoffeeGrinderBlockEntity.java (159)
- [x] coffee/blockentity/CoffeePackagingTableBlockEntity.java (290)
- [x] coffee/blockentity/LargeCoffeeRoasterBlockEntity.java (24)
- [x] coffee/blockentity/MediumCoffeeRoasterBlockEntity.java (24)
- [x] coffee/blockentity/SmallCoffeeRoasterBlockEntity.java (24)
- [x] coffee/blockentity/WetProcessingStationBlockEntity.java (206)

### coffee/blocks
- [x] coffee/blocks/CoffeeBlocks.java (139)
- [x] coffee/blocks/CoffeeGrinderBlock.java (33)
- [x] coffee/blocks/CoffeePackagingTableBlock.java (33)
- [x] coffee/blocks/CoffeePlantBlock.java (239)
- [x] coffee/blocks/LargeCoffeeRoasterBlock.java (33)
- [x] coffee/blocks/MediumCoffeeRoasterBlock.java (33)
- [x] coffee/blocks/SmallCoffeeRoasterBlock.java (52)
- [x] coffee/blocks/WetProcessingStationBlock.java (52)

### coffee/data
- [x] coffee/data/CoffeePlantData.java (37)

### coffee/items
- [x] coffee/items/BrewedCoffeeItem.java (52)
- [x] coffee/items/CoffeeCherryItem.java (50)
- [x] coffee/items/CoffeeItems.java (144)
- [x] coffee/items/CoffeeSeedlingItem.java (37)
- [x] coffee/items/EspressoItem.java (55)
- [x] coffee/items/GreenCoffeeBeanItem.java (50)
- [x] coffee/items/GroundCoffeeItem.java (145)
- [x] coffee/items/PackagedCoffeeItem.java (26)
- [x] coffee/items/RoastedCoffeeBeanItem.java (133)

### coffee/menu
- [x] coffee/menu/CoffeeGrinderMenu.java (48)
- [x] coffee/menu/CoffeeMenuTypes.java (47)
- [x] coffee/menu/CoffeePackagingTableMenu.java (163)
- [x] coffee/menu/LargeCoffeeRoasterMenu.java (48)
- [x] coffee/menu/MediumCoffeeRoasterMenu.java (48)
- [x] coffee/menu/SmallCoffeeRoasterMenu.java (48)
- [x] coffee/menu/WetProcessingStationMenu.java (48)

### coffee/network
- [x] coffee/network/CoffeeNetworking.java (56)
- [x] coffee/network/CoffeePackageRequestPacket.java (48)
- [x] coffee/network/GrindSizePacket.java (42)
- [x] coffee/network/RoasterLevelPacket.java (43)

### coffee/screen
- [x] coffee/screen/CoffeeGrinderScreen.java (173)
- [x] coffee/screen/CoffeePackagingTableScreen.java (148)
- [x] coffee/screen/LargeCoffeeRoasterScreen.java (174)
- [x] coffee/screen/MediumCoffeeRoasterScreen.java (174)
- [x] coffee/screen/SmallCoffeeRoasterScreen.java (178)
- [x] coffee/screen/WetProcessingStationScreen.java (113)

### commands
- [x] commands/AdminCommand.java (90)
- [x] commands/CityCommand.java (33)
- [x] commands/CommandExecutor.java (193)
- [x] commands/CompanionCommand.java (148)
- [x] commands/EconomyAdminCommand.java (167)
- [x] commands/HealthCommand.java (359)
- [x] commands/MoneyCommand.java (239)
- [x] commands/PerfCommand.java (84)
- [x] commands/PlotCommand.java (1202)
- [x] commands/PoliceDebugCommand.java (77)

### config
- [x] config/ClientConfig.java (27)
- [x] config/ConfigHooks.java (26)
- [x] config/DeliveryPriceConfig.java (122)
- [x] config/Fuel.java (38)
- [x] config/FuelConfig.java (46)
- [x] config/ModConfigHandler.java (1418)
- [x] config/ServerConfig.java (315)
- [x] config/TobaccoConfig.java (194)

### config/network
- [x] config/network/ClientLanguagePacket.java (35)
- [x] config/network/SaveConfigValuesPacket.java (150)

### data
- [x] data/DailyReward.java (96)

### economy
- [x] economy/AntiExploitManager.java (221)
- [x] economy/BlockShopCatalog.java (106)
- [x] economy/CreditLoan.java (181)
- [x] economy/CreditLoanManager.java (298)
- [x] economy/CreditScore.java (227)
- [x] economy/CreditScoreManager.java (251)
- [x] economy/DailyRevenueRecord.java (46)
- [x] economy/EconomicEvent.java (71)
- [x] economy/EconomyController.java (732)
- [x] economy/EconomyCycle.java (326)
- [x] economy/EconomyCyclePhase.java (184)
- [x] economy/EconomyManager.java (489)
- [x] economy/FeeManager.java (97)
- [x] economy/GlobalEconomyTracker.java (324)
- [x] economy/InterestManager.java (216)
- [x] economy/ItemCategory.java (138)
- [x] economy/Loan.java (124)
- [x] economy/LoanManager.java (275)
- [x] economy/MemoryCleanupManager.java (127)
- [x] economy/OverdraftManager.java (572)
- [x] economy/PlayerJoinHandler.java (178)
- [x] economy/PlotTaxService.java (144)
- [x] economy/PriceBounds.java (87)
- [x] economy/PriceManager.java (450)
- [x] economy/RateLimiter.java (91)
- [x] economy/RecurringPayment.java (121)
- [x] economy/RecurringPaymentEventHandler.java (32)
- [x] economy/RecurringPaymentInterval.java (47)
- [x] economy/RecurringPaymentManager.java (341)
- [x] economy/RiskPremium.java (188)
- [x] economy/SavingsAccount.java (143)
- [x] economy/SavingsAccountManager.java (368)
- [x] economy/ShopAccount.java (196)
- [x] economy/ShopAccountManager.java (86)
- [x] economy/StateAccount.java (149)
- [x] economy/TaxManager.java (321)
- [x] economy/Transaction.java (102)
- [x] economy/TransactionHistory.java (286)
- [x] economy/TransactionType.java (58)
- [x] economy/UnifiedPriceCalculator.java (150)
- [x] economy/WalletManager.java (244)
- [x] economy/WarehouseMarketBridge.java (277)
- [x] economy/WarehouseStockLevel.java (76)

### economy/blockentity
- [x] economy/blockentity/ATMBlockEntity.java (157)
- [x] economy/blockentity/CashBlockEntity.java (47)

### economy/blocks
- [x] economy/blocks/ATMBlock.java (213)
- [x] economy/blocks/CashBlock.java (145)
- [x] economy/blocks/EconomyBlocks.java (60)

### economy/commands
- [x] economy/commands/HospitalCommand.java (72)
- [x] economy/commands/StateCommand.java (108)

### economy/events
- [x] economy/events/CashSlotRestrictionHandler.java (194)
- [x] economy/events/CreditScoreEventHandler.java (55)
- [x] economy/events/RespawnHandler.java (114)

### economy/items
- [x] economy/items/CashItem.java (147)

### economy/menu
- [x] economy/menu/ATMMenu.java (61)
- [x] economy/menu/EconomyMenuTypes.java (21)

### economy/network
- [x] economy/network/ATMTransactionPacket.java (90)
- [x] economy/network/ClientBankDataCache.java (545)
- [x] economy/network/EconomyNetworkHandler.java (56)
- [x] economy/network/RequestATMDataPacket.java (50)
- [x] economy/network/RequestBankDataPacket.java (205)
- [x] economy/network/SyncATMDataPacket.java (63)
- [x] economy/network/SyncFullBankDataPacket.java (387)

### economy
- [x] economy/package-info.java (61)

### economy/screen
- [x] economy/screen/ATMScreen.java (267)

### events
- [x] events/BlockProtectionHandler.java (783)
- [x] events/InventoryRestrictionHandler.java (78)
- [x] events/ModEvents.java (243)
- [x] events/PlayerDisconnectHandler.java (94)

### fan
- [x] fan/FanTier.java (37)

### fan/blocks
- [x] fan/blocks/FanBlock.java (119)
- [x] fan/blocks/FanBlocks.java (63)
- [x] fan/blocks/TallFanBlock.java (113)

### gang
- [x] gang/Gang.java (374)
- [x] gang/GangCommand.java (523)
- [x] gang/GangEffects.java (209)
- [x] gang/GangLevelRequirements.java (92)
- [x] gang/GangManager.java (679)
- [x] gang/GangMemberData.java (80)
- [x] gang/GangPerk.java (120)
- [x] gang/GangRank.java (85)
- [x] gang/GangReputation.java (77)
- [x] gang/GangXPSource.java (54)

### gang/client
- [x] gang/client/ClientGangCache.java (111)
- [x] gang/client/GangNametagRenderer.java (124)
- [x] gang/client/GangTabListHandler.java (55)

### gang/mission
- [x] gang/mission/GangMission.java (152)
- [x] gang/mission/GangMissionHooks.java (103)
- [x] gang/mission/GangMissionManager.java (551)
- [x] gang/mission/MissionTemplate.java (155)
- [x] gang/mission/MissionType.java (87)

### gang/network
- [x] gang/network/GangActionPacket.java (347)
- [x] gang/network/GangNetworkHandler.java (98)
- [x] gang/network/GangSyncHelper.java (101)
- [x] gang/network/OpenScenarioEditorPacket.java (130)
- [x] gang/network/PlayerGangInfo.java (124)
- [x] gang/network/RequestGangDataPacket.java (137)
- [x] gang/network/RequestGangListPacket.java (94)
- [x] gang/network/SaveScenarioPacket.java (59)
- [x] gang/network/SyncAllPlayerGangInfoPacket.java (59)
- [x] gang/network/SyncGangDataPacket.java (302)
- [x] gang/network/SyncGangListPacket.java (100)

### gang/scenario
- [x] gang/scenario/MissionScenario.java (173)
- [ ] gang/scenario/ObjectiveType.java (940)
- [x] gang/scenario/ScenarioManager.java (226)
- [x] gang/scenario/ScenarioObjective.java (93)
- [ ] gang/scenario/ScenarioTemplates.java (1148)

### honey
- [x] honey/HoneyAgeLevel.java (77)
- [x] honey/HoneyProcessingMethod.java (52)
- [x] honey/HoneyQuality.java (100)
- [x] honey/HoneyType.java (104)

### honey/blockentity
- [x] honey/blockentity/AbstractAgingChamberBlockEntity.java (149)
- [x] honey/blockentity/AdvancedBeehiveBlockEntity.java (191)
- [x] honey/blockentity/ApiaryBlockEntity.java (191)
- [x] honey/blockentity/BeehiveBlockEntity.java (193)
- [x] honey/blockentity/BottlingStationBlockEntity.java (299)
- [x] honey/blockentity/CentrifugalExtractorBlockEntity.java (218)
- [x] honey/blockentity/CreamingStationBlockEntity.java (225)
- [x] honey/blockentity/FilteringStationBlockEntity.java (232)
- [x] honey/blockentity/HoneyBlockEntities.java (95)
- [x] honey/blockentity/HoneyExtractorBlockEntity.java (228)
- [x] honey/blockentity/LargeAgingChamberBlockEntity.java (42)
- [x] honey/blockentity/MediumAgingChamberBlockEntity.java (42)
- [x] honey/blockentity/ProcessingStationBlockEntity.java (260)
- [x] honey/blockentity/SmallAgingChamberBlockEntity.java (42)

### honey/blocks
- [x] honey/blocks/AdvancedBeehiveBlock.java (49)
- [x] honey/blocks/ApiaryBlock.java (49)
- [x] honey/blocks/BeehiveBlock.java (49)
- [x] honey/blocks/BottlingStationBlock.java (49)
- [x] honey/blocks/CentrifugalExtractorBlock.java (49)
- [x] honey/blocks/CreamingStationBlock.java (49)
- [x] honey/blocks/FilteringStationBlock.java (49)
- [x] honey/blocks/HoneyBlocks.java (123)
- [x] honey/blocks/HoneyExtractorBlock.java (49)
- [x] honey/blocks/LargeAgingChamberBlock.java (49)
- [x] honey/blocks/MediumAgingChamberBlock.java (49)
- [x] honey/blocks/ProcessingStationBlock.java (49)
- [x] honey/blocks/SmallAgingChamberBlock.java (49)

### honey/items
- [x] honey/items/HoneyItems.java (165)
- [x] honey/items/HoneyJarItem.java (217)

### honey/menu
- [x] honey/menu/AdvancedBeehiveMenu.java (76)
- [x] honey/menu/ApiaryMenu.java (76)
- [x] honey/menu/BeehiveMenu.java (76)
- [x] honey/menu/BottlingStationMenu.java (79)
- [x] honey/menu/CentrifugalExtractorMenu.java (78)
- [x] honey/menu/CreamingStationMenu.java (77)
- [x] honey/menu/FilteringStationMenu.java (78)
- [x] honey/menu/HoneyExtractorMenu.java (78)
- [x] honey/menu/HoneyMenuTypes.java (71)
- [x] honey/menu/LargeAgingChamberMenu.java (77)
- [x] honey/menu/MediumAgingChamberMenu.java (77)
- [x] honey/menu/ProcessingStationMenu.java (78)
- [x] honey/menu/SmallAgingChamberMenu.java (76)

### honey/network
- [x] honey/network/HoneyNetworking.java (44)
- [x] honey/network/ProcessingMethodPacket.java (42)

### honey/screen
- [x] honey/screen/AdvancedBeehiveScreen.java (78)
- [x] honey/screen/ApiaryScreen.java (76)
- [x] honey/screen/BeehiveScreen.java (78)
- [x] honey/screen/BottlingStationScreen.java (92)
- [x] honey/screen/CentrifugalExtractorScreen.java (92)
- [x] honey/screen/CreamingStationScreen.java (92)
- [x] honey/screen/FilteringStationScreen.java (92)
- [x] honey/screen/HoneyExtractorScreen.java (92)
- [x] honey/screen/LargeAgingChamberScreen.java (69)
- [x] honey/screen/MediumAgingChamberScreen.java (69)
- [x] honey/screen/ProcessingStationScreen.java (92)
- [x] honey/screen/SmallAgingChamberScreen.java (68)

### items
- [x] items/ModItems.java (35)
- [x] items/PlotSelectionTool.java (149)

### level
- [x] level/LevelRequirements.java (154)
- [x] level/ProducerLevel.java (369)
- [x] level/ProducerLevelData.java (200)
- [x] level/UnlockCategory.java (46)
- [x] level/Unlockable.java (161)
- [x] level/XPSource.java (95)

### level/client
- [x] level/client/ClientProducerLevelCache.java (197)

### level/network
- [x] level/network/LevelUpNotificationPacket.java (78)
- [x] level/network/ProducerLevelNetworkHandler.java (59)
- [x] level/network/RequestProducerLevelDataPacket.java (87)
- [x] level/network/SyncProducerLevelDataPacket.java (123)
- [x] level/network/UnlockableData.java (70)

### lock
- [x] lock/DoorLockHandler.java (252)
- [x] lock/LockCommand.java (228)
- [x] lock/LockData.java (109)
- [x] lock/LockManager.java (261)
- [x] lock/LockType.java (133)

### lock/items
- [x] lock/items/BypassModuleItem.java (43)
- [x] lock/items/CodeCrackerItem.java (43)
- [x] lock/items/DoorLockItem.java (119)
- [x] lock/items/HackingToolItem.java (158)
- [x] lock/items/KeyItem.java (308)
- [x] lock/items/KeyRingItem.java (279)
- [x] lock/items/LockItems.java (55)
- [x] lock/items/LockPickItem.java (126)
- [x] lock/items/OmniHackItem.java (50)

### lock/network
- [x] lock/network/CodeEntryPacket.java (149)
- [x] lock/network/LockNetworkHandler.java (42)
- [x] lock/network/OpenCodeEntryPacket.java (55)

### lsd
- [x] lsd/BlotterDesign.java (50)
- [x] lsd/LSDDosage.java (111)

### lsd/blockentity
- [x] lsd/blockentity/DistillationApparatusBlockEntity.java (180)
- [x] lsd/blockentity/FermentationTankBlockEntity.java (181)
- [x] lsd/blockentity/LSDBlockEntities.java (41)
- [x] lsd/blockentity/MicroDoserBlockEntity.java (237)
- [x] lsd/blockentity/PerforationPressBlockEntity.java (304)

### lsd/blocks
- [x] lsd/blocks/DistillationApparatusBlock.java (53)
- [x] lsd/blocks/FermentationTankBlock.java (53)
- [x] lsd/blocks/LSDBlocks.java (88)
- [x] lsd/blocks/MicroDoserBlock.java (54)
- [x] lsd/blocks/PerforationPressBlock.java (53)

### lsd/items
- [x] lsd/items/BlotterItem.java (100)
- [x] lsd/items/BlotterPaperItem.java (29)
- [x] lsd/items/ErgotCultureItem.java (29)
- [x] lsd/items/ErgotItem.java (29)
- [x] lsd/items/LSDItems.java (46)
- [x] lsd/items/LSDSolutionItem.java (90)
- [x] lsd/items/LysergicAcidItem.java (31)

### lsd/menu
- [x] lsd/menu/LSDMenuTypes.java (21)
- [x] lsd/menu/MicroDoserMenu.java (136)

### lsd/screen
- [x] lsd/screen/MicroDoserScreen.java (243)

### managers
- [x] managers/DailyRewardManager.java (325)
- [x] managers/NPCEntityRegistry.java (262)
- [x] managers/NPCNameRegistry.java (287)
- [x] managers/RentManager.java (230)
- [x] managers/TutorialCommand.java (33)
- [x] managers/TutorialManager.java (322)

### mapview
- [ ] mapview/MapViewConstants.java (142)

### mapview/config
- [ ] mapview/config/MapOption.java (37)
- [ ] mapview/config/MapViewConfiguration.java (270)
- [ ] mapview/config/WorldMapConfiguration.java (125)

### mapview/core/event
- [ ] mapview/core/event/ChunkProcessEvent.java (39)
- [ ] mapview/core/event/EventBridgeAdapter.java (20)
- [ ] mapview/core/event/MapChangeListener.java (12)
- [ ] mapview/core/event/MapEvent.java (44)
- [ ] mapview/core/event/MapEventBus.java (73)
- [ ] mapview/core/event/SettingsManager.java (11)
- [ ] mapview/core/event/SubSettingsManager.java (10)

### mapview/core/model
- [ ] mapview/core/model/AbstractMapData.java (426)
- [ ] mapview/core/model/BiomeData.java (199)
- [ ] mapview/core/model/BlockModel.java (367)
- [ ] mapview/core/model/MapChunk.java (109)

### mapview/data/cache
- [ ] mapview/data/cache/BlockPositionCache.java (20)
- [ ] mapview/data/cache/EmptyRegionCache.java (83)
- [ ] mapview/data/cache/RegionCache.java (909)

### mapview/data/persistence
- [ ] mapview/data/persistence/AsyncPersistenceManager.java (40)
- [ ] mapview/data/persistence/CompressedImageData.java (199)
- [ ] mapview/data/persistence/CompressedMapData.java (687)
- [ ] mapview/data/persistence/CompressionUtils.java (51)
- [ ] mapview/data/persistence/MapStorage.java (24)

### mapview/data/repository
- [ ] mapview/data/repository/MapDataRepository.java (270)

### mapview/integration
- [ ] mapview/integration/DebugRenderState.java (19)
- [ ] mapview/integration/Events.java (7)
- [ ] mapview/integration/PacketBridge.java (4)

### mapview/integration/forge/forge
- [ ] mapview/integration/forge/forge/ForgeEvents.java (129)
- [ ] mapview/integration/forge/forge/ForgePacketBridge.java (11)
- [x] mapview/integration/forge/forge/MapViewSettingsChannelHandlerForge.java (14)
- [x] mapview/integration/forge/forge/MapViewWorldIdChannelHandlerForge.java (14)

### mapview/integration/minecraft
- [ ] mapview/integration/minecraft/MinecraftAccessor.java (54)

### mapview/integration/network
- [ ] mapview/integration/network/MapViewSettingsS2C.java (56)
- [ ] mapview/integration/network/WorldIdC2S.java (19)
- [ ] mapview/integration/network/WorldIdS2C.java (50)

### mapview/navigation/graph
- [ ] mapview/navigation/graph/NavigationOverlay.java (269)
- [ ] mapview/navigation/graph/NavigationPathOverlay.java (172)
- [ ] mapview/navigation/graph/NavigationTarget.java (276)
- [ ] mapview/navigation/graph/RoadBlockDetector.java (204)
- [ ] mapview/navigation/graph/RoadGraph.java (359)
- [ ] mapview/navigation/graph/RoadGraphBuilder.java (275)
- [ ] mapview/navigation/graph/RoadNavigationService.java (509)
- [ ] mapview/navigation/graph/RoadNode.java (158)
- [ ] mapview/navigation/graph/RoadPathRenderer.java (385)
- [ ] mapview/navigation/graph/RoadSegment.java (189)

### mapview/npc
- [ ] mapview/npc/NPCActivityStatus.java (50)
- [ ] mapview/npc/NPCMapRenderer.java (322)
- [ ] mapview/npc/SearchCircleRenderer.java (86)

### mapview/presentation/component
- [ ] mapview/presentation/component/OptionButton.java (23)
- [ ] mapview/presentation/component/PopupButton.java (27)
- [ ] mapview/presentation/component/PopupComponent.java (129)

### mapview/presentation/renderer
- [ ] mapview/presentation/renderer/MapLightingState.java (179)
- [ ] mapview/presentation/renderer/MapOverlayRenderer.java (113)
- [ ] mapview/presentation/renderer/MapViewRenderer.java (1671)

### mapview/presentation/screen
- [ ] mapview/presentation/screen/BaseMapScreen.java (68)
- [ ] mapview/presentation/screen/IPopupScreen.java (12)
- [ ] mapview/presentation/screen/MapOptionsScreen.java (62)
- [ ] mapview/presentation/screen/PopupScreen.java (74)
- [ ] mapview/presentation/screen/WorldMapScreen.java (1513)

### mapview/service/coordination
- [ ] mapview/service/coordination/LifecycleService.java (88)
- [ ] mapview/service/coordination/RenderCoordinationService.java (77)
- [ ] mapview/service/coordination/WorldStateService.java (91)

### mapview/service/data
- [ ] mapview/service/data/ConfigNotificationService.java (23)
- [ ] mapview/service/data/DimensionService.java (60)
- [ ] mapview/service/data/MapDataManager.java (221)
- [ ] mapview/service/data/WorldMapData.java (1038)

### mapview/service/render
- [ ] mapview/service/render/ColorCalculationService.java (691)
- [ ] mapview/service/render/ColorUtils.java (37)
- [ ] mapview/service/render/LightingCalculator.java (114)
- [ ] mapview/service/render/OptiFineColorLoader.java (651)

### mapview/service/render/strategy
- [ ] mapview/service/render/strategy/ChunkScanStrategy.java (32)
- [ ] mapview/service/render/strategy/ChunkScanStrategyFactory.java (40)
- [ ] mapview/service/render/strategy/GridScanStrategy.java (28)
- [ ] mapview/service/render/strategy/SpiralScanStrategy.java (59)

### mapview/service/scan
- [ ] mapview/service/scan/BiomeScanner.java (32)
- [ ] mapview/service/scan/BlockStateAnalyzer.java (76)
- [ ] mapview/service/scan/HeightCalculator.java (42)

### mapview/textures
- [ ] mapview/textures/IIconCreator.java (5)
- [ ] mapview/textures/Sprite.java (119)
- [ ] mapview/textures/Stitcher.java (304)
- [ ] mapview/textures/StitcherException.java (9)
- [ ] mapview/textures/TextureAtlas.java (161)

### mapview/util
- [ ] mapview/util/ARGBCompat.java (65)
- [ ] mapview/util/BiomeColors.java (199)
- [ ] mapview/util/BlockDatabase.java (148)
- [ ] mapview/util/ChunkCache.java (212)
- [ ] mapview/util/DimensionContainer.java (34)
- [ ] mapview/util/DynamicMoveableTexture.java (172)
- [ ] mapview/util/EasingUtils.java (13)
- [ ] mapview/util/GLUtils.java (56)
- [ ] mapview/util/ImageHelper.java (512)
- [ ] mapview/util/MapViewGuiGraphics.java (116)
- [ ] mapview/util/MapViewHelper.java (69)
- [ ] mapview/util/MapViewPipelines.java (40)
- [ ] mapview/util/MapViewRenderTypes.java (71)
- [ ] mapview/util/MessageUtils.java (14)
- [ ] mapview/util/MutableBlockPos.java (44)
- [ ] mapview/util/ReflectionUtils.java (61)
- [ ] mapview/util/ScaledDynamicMutableTexture.java (48)
- [ ] mapview/util/TextUtils.java (56)
- [ ] mapview/util/WorldUpdateListener.java (22)

### market
- [x] market/DynamicMarketManager.java (483)
- [x] market/MarketCommand.java (177)
- [x] market/MarketData.java (287)
- [x] market/SeasonalPriceModifier.java (240)

### mdma
- [x] mdma/MDMAQuality.java (84)
- [x] mdma/PillColor.java (44)
- [x] mdma/PillDesign.java (45)

### mdma/blockentity
- [x] mdma/blockentity/DryingOvenBlockEntity.java (184)
- [x] mdma/blockentity/MDMABlockEntities.java (35)
- [x] mdma/blockentity/PillPressBlockEntity.java (387)
- [x] mdma/blockentity/ReactionKettleBlockEntity.java (191)

### mdma/blocks
- [x] mdma/blocks/DryingOvenBlock.java (51)
- [x] mdma/blocks/MDMABlocks.java (75)
- [x] mdma/blocks/PillPressBlock.java (63)
- [x] mdma/blocks/ReactionKettleBlock.java (51)

### mdma/items
- [x] mdma/items/BindingAgentItem.java (28)
- [x] mdma/items/EcstasyPillItem.java (97)
- [x] mdma/items/MDMABaseItem.java (57)
- [x] mdma/items/MDMACrystalItem.java (55)
- [x] mdma/items/MDMAItems.java (46)
- [x] mdma/items/PillDyeItem.java (56)
- [x] mdma/items/SafroleItem.java (29)

### mdma/menu
- [x] mdma/menu/MDMAMenuTypes.java (21)
- [x] mdma/menu/PillPressMenu.java (173)

### mdma/screen
- [x] mdma/screen/PillPressScreen.java (303)

### messaging
- [x] messaging/Conversation.java (113)
- [x] messaging/HeadRenderer.java (72)
- [x] messaging/Message.java (39)
- [x] messaging/MessageManager.java (505)
- [x] messaging/MessageNotificationOverlay.java (128)

### messaging/network
- [x] messaging/network/DialogueStatePacket.java (92)
- [x] messaging/network/MarkConversationReadPacket.java (32)
- [x] messaging/network/MessageNetworkHandler.java (66)
- [x] messaging/network/PhoneSyncHandler.java (66)
- [x] messaging/network/PhoneSyncPacket.java (65)
- [x] messaging/network/ReceiveMessagePacket.java (60)
- [x] messaging/network/SendMessagePacket.java (106)

### meth
- [x] meth/MethQuality.java (94)

### meth/blockentity
- [x] meth/blockentity/ChemicalMixerBlockEntity.java (387)
- [x] meth/blockentity/CrystallizerBlockEntity.java (312)
- [x] meth/blockentity/MethBlockEntities.java (45)
- [x] meth/blockentity/ReductionKettleBlockEntity.java (510)
- [x] meth/blockentity/VacuumDryerBlockEntity.java (319)

### meth/blocks
- [x] meth/blocks/ChemicalMixerBlock.java (57)
- [x] meth/blocks/CrystallizerBlock.java (57)
- [x] meth/blocks/MethBlocks.java (95)
- [x] meth/blocks/ReductionKettleBlock.java (69)
- [x] meth/blocks/VacuumDryerBlock.java (57)

### meth/items
- [x] meth/items/CrystalMethItem.java (63)
- [x] meth/items/EphedrineItem.java (29)
- [x] meth/items/IodineItem.java (27)
- [x] meth/items/MethItem.java (94)
- [x] meth/items/MethItems.java (52)
- [x] meth/items/MethPasteItem.java (65)
- [x] meth/items/PseudoephedrineItem.java (30)
- [x] meth/items/RawMethItem.java (65)
- [x] meth/items/RedPhosphorusItem.java (30)

### meth/menu
- [x] meth/menu/MethMenuTypes.java (21)
- [x] meth/menu/ReductionKettleMenu.java (196)

### meth/screen
- [x] meth/screen/ReductionKettleScreen.java (303)

### mission
- [x] mission/MissionCategory.java (20)
- [x] mission/MissionDefinition.java (64)
- [x] mission/MissionEventBridge.java (196)
- [x] mission/MissionRegistry.java (401)
- [x] mission/MissionStatus.java (15)
- [x] mission/MissionTrackingStore.java (145)
- [x] mission/PlayerMission.java (138)
- [x] mission/PlayerMissionManager.java (323)

### mission/client
- [x] mission/client/ClientMissionCache.java (38)
- [x] mission/client/PlayerMissionDto.java (91)

### mission/editor
- [x] mission/editor/MissionEditorSecretDataCollector.java (72)

### mission/network
- [x] mission/network/MissionActionPacket.java (63)
- [x] mission/network/MissionNetworkHandler.java (85)
- [x] mission/network/RequestMissionsPacket.java (34)
- [x] mission/network/RequestPlayerMissionsPacket.java (84)
- [x] mission/network/SavePlayerMissionPacket.java (153)
- [x] mission/network/SyncMissionsPacket.java (54)
- [x] mission/network/SyncPlayerMissionsPacket.java (106)

### mission/proximity
- [x] mission/proximity/NPCProximityChecker.java (191)

### mission/scenario
- [x] mission/scenario/PlayerMissionScenarioExecutor.java (379)

### multiblock
- [x] multiblock/IMultiblockBooster.java (35)
- [x] multiblock/MultiblockHelper.java (151)

### mushroom
- [x] mushroom/MushroomType.java (108)

### mushroom/blockentity
- [x] mushroom/blockentity/ClimateLampBlockEntity.java (155)
- [x] mushroom/blockentity/MushroomBlockEntities.java (33)
- [x] mushroom/blockentity/WaterTankBlockEntity.java (199)

### mushroom/blocks
- [x] mushroom/blocks/ClimateLampBlock.java (98)
- [x] mushroom/blocks/ClimateLampTier.java (54)
- [x] mushroom/blocks/MushroomBlocks.java (72)
- [x] mushroom/blocks/TemperatureMode.java (51)
- [x] mushroom/blocks/WaterTankBlock.java (56)

### mushroom/data
- [x] mushroom/data/MushroomPlantData.java (211)

### mushroom/items
- [x] mushroom/items/DriedMushroomItem.java (80)
- [x] mushroom/items/FreshMushroomItem.java (76)
- [x] mushroom/items/ManureBagItem.java (178)
- [x] mushroom/items/MushroomItems.java (57)
- [x] mushroom/items/SporeSyringeItem.java (43)

### network
- [x] network/AbstractPacket.java (130)

### npc/bank
- [x] npc/bank/StockMarketData.java (379)
- [x] npc/bank/StockTradingTracker.java (431)
- [x] npc/bank/TransferLimitTracker.java (175)

### npc/client
- [ ] npc/client/ClientNPCNameCache.java (66)
- [ ] npc/client/NPCClientEvents.java (57)

### npc/client/model
- [ ] npc/client/model/CustomNPCModel.java (155)

### npc/client/renderer
- [ ] npc/client/renderer/CustomNPCRenderer.java (80)
- [ ] npc/client/renderer/CustomSkinManager.java (102)
- [ ] npc/client/renderer/NPCHeldItemLayer.java (42)
- [ ] npc/client/renderer/NPCSirenLayer.java (119)
- [ ] npc/client/renderer/NPCVehicleLayer.java (94)

### npc/client/screen
- [ ] npc/client/screen/BankerScreen.java (750)
- [ ] npc/client/screen/CreditAdvisorScreen.java (261)
- [ ] npc/client/screen/MerchantShopScreen.java (427)
- [ ] npc/client/screen/NPCInteractionScreen.java (290)
- [ ] npc/client/screen/NPCSpawnerScreen.java (324)
- [ ] npc/client/screen/NpcGui.java (86)
- [ ] npc/client/screen/ShopEditorScreen.java (316)
- [ ] npc/client/screen/StealingScreen.java (311)
- [ ] npc/client/screen/StockMarketScreen.java (406)

### npc/commands
- [x] npc/commands/AdminToolsCommand.java (89)
- [x] npc/commands/NPCCommand.java (1240)

### npc/crime
- [x] npc/crime/BountyCommand.java (224)
- [x] npc/crime/BountyData.java (171)
- [x] npc/crime/BountyHunterHandler.java (25)
- [x] npc/crime/BountyManager.java (402)
- [x] npc/crime/CrimeManager.java (576)
- [x] npc/crime/CrimeRecord.java (114)
- [x] npc/crime/CrimeRecordCommand.java (131)
- [x] npc/crime/CrimeThrottle.java (50)
- [x] npc/crime/PoliceBalance.java (99)
- [x] npc/crime/SearchGrid.java (34)
- [x] npc/crime/SearchModel.java (75)
- [x] npc/crime/ShopRobberyRules.java (45)
- [x] npc/crime/WantedListBroadcaster.java (88)

### npc/crime/evidence
- [x] npc/crime/evidence/Evidence.java (110)
- [x] npc/crime/evidence/EvidenceManager.java (236)

### npc/crime/prison
- [x] npc/crime/prison/PrisonCell.java (69)
- [x] npc/crime/prison/PrisonCommand.java (308)
- [x] npc/crime/prison/PrisonEventHandler.java (88)
- [x] npc/crime/prison/PrisonManager.java (604)

### npc/crime/prison/client
- [x] npc/crime/prison/client/PrisonScreen.java (313)

### npc/crime/prison/network
- [x] npc/crime/prison/network/ClientPrisonScreenHandler.java (62)
- [x] npc/crime/prison/network/ClosePrisonScreenPacket.java (40)
- [x] npc/crime/prison/network/OpenPrisonScreenPacket.java (67)
- [x] npc/crime/prison/network/PayBailPacket.java (34)
- [x] npc/crime/prison/network/PrisonNetworkHandler.java (71)
- [x] npc/crime/prison/network/UpdatePrisonBalancePacket.java (37)

### npc/data
- [x] npc/data/BankCategory.java (26)
- [x] npc/data/MerchantCategory.java (30)
- [x] npc/data/MerchantShopDefaults.java (203)
- [x] npc/data/NPCData.java (391)
- [x] npc/data/NPCLocationData.java (62)
- [x] npc/data/NPCPersonality.java (83)
- [x] npc/data/NPCPoliceData.java (142)
- [x] npc/data/NPCScheduleData.java (92)
- [x] npc/data/NPCShopData.java (27)
- [x] npc/data/NPCType.java (29)
- [x] npc/data/ServiceCategory.java (27)
- [x] npc/data/ShopEntry.java (91)
- [x] npc/data/ShopInventory.java (52)

### npc/driving
- [x] npc/driving/NPCDrivingScheduler.java (216)
- [x] npc/driving/NPCDrivingTask.java (90)
- [x] npc/driving/NPCVehicleAssignment.java (131)

### npc/entity
- [ ] npc/entity/CustomNPCEntity.java (981)
- [ ] npc/entity/NPCEntities.java (23)

### npc/entity/component
- [ ] npc/entity/component/ActivityTrackingComponent.java (113)
- [ ] npc/entity/component/DrivingComponent.java (99)
- [ ] npc/entity/component/NPCComponent.java (59)
- [ ] npc/entity/component/NPCComponentHolder.java (137)
- [ ] npc/entity/component/TradingComponent.java (117)

### npc/events
- [x] npc/events/ArrestRules.java (42)
- [x] npc/events/ConfiscationRules.java (13)
- [x] npc/events/EntityRemoverHandler.java (41)
- [x] npc/events/IllegalActivityScanner.java (336)
- [x] npc/events/NPCDailySalaryHandler.java (126)
- [x] npc/events/NPCKnockoutHandler.java (193)
- [x] npc/events/NPCNameSyncHandler.java (74)
- [x] npc/events/NPCStealingHandler.java (94)
- [x] npc/events/PoliceAIHandler.java (870)
- [x] npc/events/PoliceArrestEvents.java (69)
- [x] npc/events/PoliceBackupSystem.java (168)
- [x] npc/events/PoliceCash.java (49)
- [x] npc/events/PoliceCombat.java (160)
- [x] npc/events/PoliceCombatRules.java (129)
- [x] npc/events/PoliceConfiscation.java (103)
- [x] npc/events/PoliceDebug.java (30)
- [x] npc/events/PoliceDirector.java (244)
- [x] npc/events/PoliceDirectorPlan.java (69)
- [x] npc/events/PoliceDoorBlockHandler.java (68)
- [x] npc/events/PoliceMagazine.java (51)
- [x] npc/events/PoliceOrders.java (60)
- [x] npc/events/PoliceRadio.java (25)
- [x] npc/events/PoliceRaidPenalty.java (137)
- [x] npc/events/PoliceRoadblock.java (116)
- [x] npc/events/PoliceSearchBehavior.java (530)
- [x] npc/events/PoliceSentencing.java (29)
- [x] npc/events/PoliceSkins.java (62)
- [x] npc/events/PoliceStateMachine.java (59)
- [x] npc/events/PoliceSurrender.java (62)
- [x] npc/events/PoliceVehiclePursuit.java (202)
- [x] npc/events/PoliceWarningSystem.java (220)
- [x] npc/events/RestrictedZoneHandler.java (53)
- [x] npc/events/RoomScanner.java (208)
- [x] npc/events/ShopRobbery.java (103)
- [x] npc/events/TrafficViolationHandler.java (105)

### npc/goals
- [ ] npc/goals/MoveToHomeGoal.java (146)
- [ ] npc/goals/MoveToLeisureGoal.java (225)
- [ ] npc/goals/MoveToWorkGoal.java (151)
- [ ] npc/goals/PoliceCombatGoal.java (222)
- [ ] npc/goals/PolicePatrolGoal.java (195)
- [ ] npc/goals/PolicePursuitGoal.java (79)
- [ ] npc/goals/PoliceStationGoal.java (160)
- [ ] npc/goals/QuestEscortGoal.java (103)

### npc/items
- [x] npc/items/EntityRemoverItem.java (123)
- [x] npc/items/NPCItems.java (30)
- [x] npc/items/NPCLeisureTool.java (278)
- [x] npc/items/NPCLocationTool.java (332)
- [x] npc/items/NPCPatrolTool.java (303)
- [x] npc/items/NPCSpawnerTool.java (66)

### npc/life
- [x] npc/life/NPCLifeConstants.java (234)
- [x] npc/life/NPCLifeSystemEvents.java (184)
- [x] npc/life/NPCLifeSystemIntegration.java (335)
- [x] npc/life/NPCLifeSystemSavedData.java (130)

### npc/life/behavior
- [x] npc/life/behavior/BehaviorAction.java (166)
- [x] npc/life/behavior/BehaviorPriority.java (95)
- [x] npc/life/behavior/BehaviorState.java (144)
- [x] npc/life/behavior/NPCBehaviorEngine.java (427)
- [x] npc/life/behavior/StandardActions.java (461)

### npc/life/companion
- [x] npc/life/companion/CompanionBehavior.java (430)
- [x] npc/life/companion/CompanionData.java (460)
- [x] npc/life/companion/CompanionEventHandler.java (338)
- [x] npc/life/companion/CompanionManager.java (616)
- [x] npc/life/companion/CompanionType.java (160)

### npc/life/core
- [x] npc/life/core/EmotionState.java (143)
- [x] npc/life/core/MemoryType.java (132)
- [x] npc/life/core/NPCEmotions.java (305)
- [x] npc/life/core/NPCLifeData.java (354)
- [x] npc/life/core/NPCMemory.java (592)
- [x] npc/life/core/NPCNeeds.java (331)
- [x] npc/life/core/NPCTraits.java (349)
- [x] npc/life/core/NeedType.java (53)

### npc/life/dialogue
- [x] npc/life/dialogue/DefaultDialogueTrees.java (234)
- [x] npc/life/dialogue/DialogueAction.java (898)
- [x] npc/life/dialogue/DialogueCondition.java (383)
- [x] npc/life/dialogue/DialogueContext.java (281)
- [x] npc/life/dialogue/DialogueManager.java (471)
- [x] npc/life/dialogue/DialogueNode.java (324)
- [x] npc/life/dialogue/DialogueOption.java (252)
- [x] npc/life/dialogue/DialogueTree.java (271)
- [x] npc/life/dialogue/NPCDialogueProvider.java (775)

### npc/life/economy
- [x] npc/life/economy/DynamicPriceManager.java (519)
- [x] npc/life/economy/MarketCondition.java (203)
- [x] npc/life/economy/NegotiatedDiscounts.java (170)
- [x] npc/life/economy/NegotiationSystem.java (345)
- [x] npc/life/economy/PriceModifier.java (177)
- [x] npc/life/economy/TradeEventHelper.java (301)

### npc/life/quest
- [ ] npc/life/quest/Quest.java (397)
- [ ] npc/life/quest/QuestEventHandler.java (317)
- [ ] npc/life/quest/QuestManager.java (973)
- [ ] npc/life/quest/QuestObjective.java (377)
- [ ] npc/life/quest/QuestProgress.java (358)
- [ ] npc/life/quest/QuestReward.java (338)
- [ ] npc/life/quest/QuestType.java (102)
- [ ] npc/life/quest/RedemptionQuestManager.java (420)

### npc/life/social
- [ ] npc/life/social/Faction.java (194)
- [ ] npc/life/social/FactionManager.java (422)
- [ ] npc/life/social/FactionRelation.java (263)
- [ ] npc/life/social/NPCInteractionManager.java (256)
- [ ] npc/life/social/Rumor.java (215)
- [ ] npc/life/social/RumorNetwork.java (267)
- [ ] npc/life/social/RumorType.java (153)

### npc/life/witness
- [ ] npc/life/witness/BriberySystem.java (326)
- [ ] npc/life/witness/CrimeReporter.java (105)
- [ ] npc/life/witness/CrimeType.java (199)
- [ ] npc/life/witness/PerceptionRules.java (64)
- [ ] npc/life/witness/PerceptionService.java (51)
- [ ] npc/life/witness/WitnessCallRules.java (28)
- [ ] npc/life/witness/WitnessManager.java (573)
- [ ] npc/life/witness/WitnessReport.java (343)

### npc/life/world
- [ ] npc/life/world/WorldEvent.java (300)
- [ ] npc/life/world/WorldEventManager.java (542)
- [ ] npc/life/world/WorldEventType.java (318)

### npc/menu
- [ ] npc/menu/BankerMenu.java (61)
- [ ] npc/menu/CreditAdvisorMenu.java (61)
- [ ] npc/menu/MerchantShopMenu.java (82)
- [ ] npc/menu/NPCInteractionMenu.java (50)
- [ ] npc/menu/NPCMenuTypes.java (40)
- [ ] npc/menu/NPCSpawnerMenu.java (44)
- [ ] npc/menu/ShopEditorMenu.java (190)
- [ ] npc/menu/StealingMenu.java (61)
- [ ] npc/menu/StockMarketMenu.java (61)

### npc/network
- [x] npc/network/ApplyCreditLoanPacket.java (137)
- [x] npc/network/BankDepositPacket.java (104)
- [x] npc/network/BankTransferPacket.java (200)
- [x] npc/network/BankWithdrawPacket.java (90)
- [x] npc/network/ClientCreditScreenHandler.java (36)
- [x] npc/network/CreateRecurringPaymentPacket.java (175)
- [x] npc/network/CriminalRecordPacket.java (85)
- [x] npc/network/DeleteRecurringPaymentPacket.java (71)
- [x] npc/network/DeltaSyncNPCNamesPacket.java (65)
- [x] npc/network/NPCActionPacket.java (186)
- [x] npc/network/NPCNetworkHandler.java (291)
- [x] npc/network/OpenBankerMenuPacket.java (54)
- [x] npc/network/OpenCreditAdvisorMenuPacket.java (66)
- [x] npc/network/OpenMerchantShopPacket.java (320)
- [x] npc/network/OpenStockMarketMenuPacket.java (53)
- [x] npc/network/PauseRecurringPaymentPacket.java (63)
- [x] npc/network/PurchaseItemPacket.java (391)
- [x] npc/network/RepayCreditLoanPacket.java (79)
- [x] npc/network/RequestCreditDataPacket.java (66)
- [x] npc/network/RequestCriminalRecordPacket.java (43)
- [x] npc/network/RequestStockDataPacket.java (78)
- [x] npc/network/ResumeRecurringPaymentPacket.java (63)
- [x] npc/network/SavingsDepositPacket.java (141)
- [x] npc/network/SavingsWithdrawPacket.java (123)
- [x] npc/network/SelectDialogueOptionPacket.java (90)
- [x] npc/network/SpawnNPCPacket.java (212)
- [x] npc/network/StartDialoguePacket.java (110)
- [x] npc/network/StealingAttemptPacket.java (423)
- [x] npc/network/StockTradePacket.java (314)
- [x] npc/network/SurrenderPacket.java (45)
- [x] npc/network/SyncCreditDataPacket.java (81)
- [x] npc/network/SyncNPCBalancePacket.java (53)
- [x] npc/network/SyncNPCDataPacket.java (48)
- [x] npc/network/SyncNPCNamesPacket.java (35)
- [x] npc/network/SyncStockDataPacket.java (157)
- [x] npc/network/UpdateShopItemsPacket.java (201)
- [x] npc/network/WantedLevelSyncPacket.java (68)
- [x] npc/network/WantedListSyncPacket.java (81)

### npc/overhead
- [ ] npc/overhead/NPCOverhead.java (110)
- [ ] npc/overhead/NPCOverheadClient.java (51)
- [ ] npc/overhead/NPCOverheadClientEvents.java (29)
- [x] npc/overhead/NPCOverheadPacket.java (57)
- [ ] npc/overhead/NPCOverheadRenderer.java (79)
- [ ] npc/overhead/NPCStatusHandler.java (57)
- [ ] npc/overhead/NPCStatusRules.java (39)
- [ ] npc/overhead/OverheadRules.java (129)
- [ ] npc/overhead/OverheadStatus.java (37)
- [ ] npc/overhead/QuestMarkerHandler.java (20)
- [ ] npc/overhead/QuestMarkerRules.java (22)

### npc/pathfinding
- [ ] npc/pathfinding/NPCNodeEvaluator.java (78)
- [ ] npc/pathfinding/NPCPathNavigation.java (36)
- [ ] npc/pathfinding/NPCTerrain.java (82)
- [ ] npc/pathfinding/NPCWalker.java (159)
- [ ] npc/pathfinding/WaypointData.java (58)
- [ ] npc/pathfinding/WaypointNetwork.java (133)

### npc/personality
- [ ] npc/personality/NPCPersonalityTrait.java (205)
- [ ] npc/personality/NPCRelationship.java (323)
- [ ] npc/personality/NPCRelationshipManager.java (312)

### npc/shop
- [ ] npc/shop/ShopPricing.java (77)

### package-info.java
- [ ] package-info.java (42)

### player
- [x] player/PlayerSettings.java (53)
- [x] player/PlayerSettingsManager.java (119)
- [x] player/PlayerTracker.java (300)
- [x] player/ServiceContact.java (57)

### player/network
- [x] player/network/ClientPlayerSettings.java (35)
- [x] player/network/PlayerSettingsNetworkHandler.java (57)
- [x] player/network/PlayerSettingsPacket.java (65)
- [x] player/network/SyncPlayerSettingsPacket.java (62)

### poppy
- [x] poppy/PoppyType.java (87)

### poppy/blockentity
- [x] poppy/blockentity/CookingStationBlockEntity.java (347)
- [x] poppy/blockentity/HeroinRefineryBlockEntity.java (346)
- [x] poppy/blockentity/OpiumPressBlockEntity.java (333)
- [x] poppy/blockentity/PoppyBlockEntities.java (37)
- [x] poppy/blockentity/ScoringMachineBlockEntity.java (317)

### poppy/blocks
- [x] poppy/blocks/CookingStationBlock.java (54)
- [x] poppy/blocks/HeroinRefineryBlock.java (54)
- [x] poppy/blocks/OpiumPressBlock.java (54)
- [x] poppy/blocks/PoppyBlocks.java (61)
- [x] poppy/blocks/PoppyPlantBlock.java (325)
- [x] poppy/blocks/ScoringMachineBlock.java (54)

### poppy/data
- [x] poppy/data/PoppyPlantData.java (146)

### poppy/items
- [x] poppy/items/HeroinItem.java (71)
- [x] poppy/items/MorphineItem.java (69)
- [x] poppy/items/PoppyItems.java (49)
- [x] poppy/items/PoppyPodItem.java (92)
- [x] poppy/items/PoppySeedItem.java (37)
- [x] poppy/items/RawOpiumItem.java (70)
- [x] poppy/items/ScoringKnifeItem.java (52)

### poppy/menu
- [x] poppy/menu/CookingStationMenu.java (278)
- [x] poppy/menu/HeroinRefineryMenu.java (225)
- [x] poppy/menu/OpiumPressMenu.java (221)
- [x] poppy/menu/PoppyMenuTypes.java (26)
- [x] poppy/menu/ScoringMachineMenu.java (187)

### poppy/screen
- [x] poppy/screen/CookingStationScreen.java (182)
- [x] poppy/screen/HeroinRefineryScreen.java (146)
- [x] poppy/screen/OpiumPressScreen.java (145)
- [x] poppy/screen/ScoringMachineScreen.java (148)

### production
- [x] production/ProductionSize.java (58)

### production/blockentity
- [x] production/blockentity/AbstractItemHandlerBlockEntity.java (87)
- [x] production/blockentity/PlantPotBlockEntity.java (268)

### production/blocks
- [x] production/blocks/PlantPotBlock.java (620)

### production/core
- [x] production/core/DrugAddiction.java (73)
- [x] production/core/DrugLaw.java (98)
- [x] production/core/DrugType.java (49)
- [x] production/core/PotType.java (85)
- [x] production/core/ProductionQuality.java (57)
- [x] production/core/ProductionType.java (111)

### production/data
- [x] production/data/PlantPotData.java (514)

### production/growth
- [x] production/growth/AbstractPlantGrowthHandler.java (84)
- [x] production/growth/CannabisGrowthHandler.java (36)
- [x] production/growth/CocaGrowthHandler.java (36)
- [x] production/growth/CoffeeGrowthHandler.java (33)
- [x] production/growth/GrapeGrowthHandler.java (33)
- [x] production/growth/MushroomGrowthHandler.java (67)
- [x] production/growth/PlantGrowthHandler.java (53)
- [x] production/growth/PlantGrowthHandlerFactory.java (61)
- [x] production/growth/PoppyGrowthHandler.java (36)
- [x] production/growth/TobaccoGrowthHandler.java (36)

### production/items
- [x] production/items/PackagedDrugItem.java (385)

### production/machine
- [x] production/machine/FedMachine.java (108)
- [x] production/machine/FeedMachineMenu.java (222)
- [x] production/machine/FeedMachineScreen.java (115)

### production/nbt
- [x] production/nbt/CannabisPlantSerializer.java (78)
- [x] production/nbt/CocaPlantSerializer.java (70)
- [x] production/nbt/CoffeePlantSerializer.java (70)
- [x] production/nbt/GrapePlantSerializer.java (59)
- [x] production/nbt/MushroomPlantSerializer.java (73)
- [x] production/nbt/PlantSerializer.java (39)
- [x] production/nbt/PlantSerializerFactory.java (49)
- [x] production/nbt/PoppyPlantSerializer.java (70)
- [x] production/nbt/TobaccoPlantSerializer.java (77)

### region
- [x] region/PlotArea.java (298)
- [x] region/PlotAreaAdapterFactory.java (49)
- [x] region/PlotCache.java (365)
- [x] region/PlotManager.java (770)
- [x] region/PlotProtectionHandler.java (208)
- [x] region/PlotRegion.java (673)
- [x] region/PlotSpatialIndex.java (200)
- [x] region/PlotType.java (49)

### region/blocks
- [x] region/blocks/PlotBlocks.java (44)
- [x] region/blocks/PlotInfoBlock.java (83)

### region/network
- [x] region/network/PlotAbandonPacket.java (103)
- [x] region/network/PlotDescriptionPacket.java (74)
- [x] region/network/PlotNetworkHandler.java (102)
- [x] region/network/PlotPurchasePacket.java (170)
- [x] region/network/PlotRatingPacket.java (82)
- [x] region/network/PlotRenamePacket.java (84)
- [x] region/network/PlotSalePacket.java (117)
- [x] region/network/PlotSyncHandler.java (128)
- [x] region/network/PlotSyncPacket.java (94)
- [x] region/network/PlotTrustPacket.java (125)
- [x] region/network/PlotUtilityBillingPacket.java (79)

### region
- [x] region/package-info.java (56)

### secretdoors
- [x] secretdoors/SecretDoorCommand.java (150)
- [x] secretdoors/SecretDoorEventHandler.java (141)
- [x] secretdoors/SecretDoors.java (129)

### secretdoors/blockentity
- [x] secretdoors/blockentity/DoorFillerBlockEntity.java (58)
- [x] secretdoors/blockentity/ElevatorBlockEntity.java (268)
- [x] secretdoors/blockentity/HiddenSwitchBlockEntity.java (251)
- [x] secretdoors/blockentity/SecretDoorBlockEntity.java (362)

### secretdoors/blocks
- [x] secretdoors/blocks/AbstractSecretDoorBlock.java (366)
- [x] secretdoors/blocks/DoorFillerBlock.java (153)
- [x] secretdoors/blocks/ElevatorBlock.java (402)
- [x] secretdoors/blocks/HatchBlock.java (39)
- [x] secretdoors/blocks/HiddenSwitchBlock.java (234)
- [x] secretdoors/blocks/SecretDoorBlock.java (15)

### secretdoors/client
- [x] secretdoors/client/DoorFillerBlockEntityRenderer.java (64)
- [x] secretdoors/client/ElevatorBlockEntityRenderer.java (38)
- [x] secretdoors/client/HiddenSwitchBlockEntityRenderer.java (44)
- [x] secretdoors/client/SecretDoorBlockEntityRenderer.java (44)
- [x] secretdoors/client/SecretDoorClientEventHandler.java (64)

### secretdoors/items
- [x] secretdoors/items/RemoteControlItem.java (261)

### secretdoors/mission
- [x] secretdoors/mission/SecretBlockRegistry.java (54)
- [x] secretdoors/mission/SecretCodeGenerator.java (23)
- [x] secretdoors/mission/SecretDoorMissionAccessManager.java (92)

### territory
- [x] territory/MapCommand.java (79)
- [x] territory/Territory.java (103)
- [x] territory/TerritoryManager.java (256)
- [x] territory/TerritoryTracker.java (175)
- [x] territory/TerritoryType.java (62)

### territory/network
- [x] territory/network/ClientMapScreenOpener.java (23)
- [x] territory/network/OpenMapEditorPacket.java (34)
- [x] territory/network/SetTerritoryPacket.java (102)
- [x] territory/network/SyncTerritoriesPacket.java (135)
- [x] territory/network/SyncTerritoryDeltaPacket.java (120)
- [x] territory/network/TerritoryNetworkHandler.java (79)

### tobacco
- [x] tobacco/TobaccoQuality.java (91)
- [x] tobacco/TobaccoType.java (99)

### tobacco/blockentity
- [x] tobacco/blockentity/AbstractDryingRackBlockEntity.java (400)
- [x] tobacco/blockentity/AbstractFermentationBarrelBlockEntity.java (449)
- [x] tobacco/blockentity/AbstractPackagingTableBlockEntity.java (416)
- [x] tobacco/blockentity/BigDryingRackBlockEntity.java (18)
- [x] tobacco/blockentity/BigFermentationBarrelBlockEntity.java (36)
- [x] tobacco/blockentity/GrowLightSlabBlockEntity.java (69)
- [x] tobacco/blockentity/LargePackagingTableBlockEntity.java (182)
- [x] tobacco/blockentity/MediumDryingRackBlockEntity.java (18)
- [x] tobacco/blockentity/MediumFermentationBarrelBlockEntity.java (36)
- [x] tobacco/blockentity/MediumPackagingTableBlockEntity.java (216)
- [x] tobacco/blockentity/SinkBlockEntity.java (67)
- [x] tobacco/blockentity/SmallDryingRackBlockEntity.java (18)
- [x] tobacco/blockentity/SmallFermentationBarrelBlockEntity.java (36)
- [x] tobacco/blockentity/SmallPackagingTableBlockEntity.java (314)
- [x] tobacco/blockentity/TobaccoBlockEntities.java (101)

### tobacco/blocks
- [x] tobacco/blocks/AbstractDryingRackBlock.java (188)
- [x] tobacco/blocks/AbstractPackagingTableBlock.java (197)
- [x] tobacco/blocks/BigDryingRackBlock.java (295)
- [x] tobacco/blocks/BigFermentationBarrelBlock.java (58)
- [x] tobacco/blocks/GrowLightSlabBlock.java (186)
- [x] tobacco/blocks/LargePackagingTableBlock.java (68)
- [x] tobacco/blocks/MediumDryingRackBlock.java (278)
- [x] tobacco/blocks/MediumFermentationBarrelBlock.java (58)
- [x] tobacco/blocks/MediumPackagingTableBlock.java (68)
- [x] tobacco/blocks/SinkBlock.java (97)
- [x] tobacco/blocks/SmallDryingRackBlock.java (91)
- [x] tobacco/blocks/SmallFermentationBarrelBlock.java (58)
- [x] tobacco/blocks/SmallPackagingTableBlock.java (68)
- [x] tobacco/blocks/TobaccoBlocks.java (254)
- [x] tobacco/blocks/TobaccoPlantBlock.java (314)

### tobacco/business
- [x] tobacco/business/BusinessMetricsUpdateHandler.java (71)
- [x] tobacco/business/DemandLevel.java (30)
- [x] tobacco/business/NPCAddictionProfile.java (232)
- [x] tobacco/business/NPCBusinessMetrics.java (257)
- [x] tobacco/business/NPCPurchaseDecision.java (319)
- [x] tobacco/business/NPCResponse.java (64)
- [x] tobacco/business/NegotiationEngine.java (601)
- [x] tobacco/business/NegotiationScoreCalculator.java (349)
- [x] tobacco/business/NegotiationState.java (232)
- [x] tobacco/business/PriceCalculator.java (82)
- [x] tobacco/business/Purchase.java (33)
- [x] tobacco/business/TobaccoBusinessConstants.java (159)

### tobacco/data
- [x] tobacco/data/TobaccoPlantData.java (138)

### tobacco/entity
- [x] tobacco/entity/ModEntities.java (15)

### tobacco/events
- [x] tobacco/events/TobaccoBottleHandler.java (131)

### tobacco/items
- [x] tobacco/items/DriedTobaccoLeafItem.java (92)
- [x] tobacco/items/FermentedTobaccoLeafItem.java (122)
- [x] tobacco/items/FreshTobaccoLeafItem.java (92)
- [x] tobacco/items/PackagingBagItem.java (27)
- [x] tobacco/items/PackagingBoxItem.java (27)
- [x] tobacco/items/PackagingJarItem.java (27)
- [x] tobacco/items/SoilBagItem.java (113)
- [x] tobacco/items/TobaccoBottleItem.java (78)
- [x] tobacco/items/TobaccoItems.java (127)
- [x] tobacco/items/TobaccoSeedItem.java (36)
- [x] tobacco/items/WateringCanItem.java (142)

### tobacco/menu
- [x] tobacco/menu/BigDryingRackMenu.java (123)
- [x] tobacco/menu/BigFermentationBarrelMenu.java (91)
- [x] tobacco/menu/LargePackagingTableMenu.java (94)
- [x] tobacco/menu/MediumDryingRackMenu.java (123)
- [x] tobacco/menu/MediumFermentationBarrelMenu.java (91)
- [x] tobacco/menu/MediumPackagingTableMenu.java (94)
- [x] tobacco/menu/ModMenuTypes.java (61)
- [x] tobacco/menu/SmallDryingRackMenu.java (123)
- [x] tobacco/menu/SmallFermentationBarrelMenu.java (92)
- [x] tobacco/menu/SmallPackagingTableMenu.java (116)
- [x] tobacco/menu/TobaccoNegotiationMenu.java (202)

### tobacco/network
- [x] tobacco/network/ClientTobaccoScreenHandler.java (63)
- [x] tobacco/network/LargePackageRequestPacket.java (46)
- [x] tobacco/network/MediumPackageRequestPacket.java (46)
- [x] tobacco/network/ModNetworking.java (93)
- [x] tobacco/network/NegotiationPacket.java (376)
- [x] tobacco/network/NegotiationResponsePacket.java (84)
- [x] tobacco/network/OpenTobaccoNegotiationPacket.java (113)
- [x] tobacco/network/PurchaseDecisionSyncPacket.java (71)
- [x] tobacco/network/ReloadBlockCatalogPacket.java (39)
- [x] tobacco/network/ReloadEconomyPricesPacket.java (40)
- [x] tobacco/network/SmallPackageRequestPacket.java (48)

### tobacco/screen
- [x] tobacco/screen/BigDryingRackScreen.java (103)
- [x] tobacco/screen/BigFermentationBarrelScreen.java (119)
- [x] tobacco/screen/LargePackagingTableScreen.java (131)
- [x] tobacco/screen/MediumDryingRackScreen.java (103)
- [x] tobacco/screen/MediumFermentationBarrelScreen.java (119)
- [x] tobacco/screen/MediumPackagingTableScreen.java (131)
- [x] tobacco/screen/SmallDryingRackScreen.java (103)
- [x] tobacco/screen/SmallFermentationBarrelScreen.java (149)
- [x] tobacco/screen/SmallPackagingTableScreen.java (128)
- [x] tobacco/screen/TobaccoNegotiationScreen.java (634)

### towing
- [x] towing/MembershipData.java (123)
- [x] towing/MembershipManager.java (383)
- [x] towing/MembershipTier.java (83)
- [x] towing/TowingInvoiceData.java (127)
- [x] towing/TowingServiceRegistry.java (43)
- [x] towing/TowingTransaction.java (101)
- [x] towing/TowingYardManager.java (576)
- [x] towing/TowingYardParkingSpot.java (93)

### towing/menu
- [x] towing/menu/TowingInvoiceMenu.java (118)
- [x] towing/menu/TowingMenuTypes.java (25)

### towing/network
- [x] towing/network/ChangeMembershipPacket.java (68)
- [x] towing/network/OpenTowingInvoicePacket.java (67)
- [x] towing/network/PayTowingInvoicePacket.java (98)
- [x] towing/network/RequestTowingPacket.java (188)
- [x] towing/network/TowingNetworkHandler.java (59)

### towing/screen
- [x] towing/screen/TowingInvoiceScreen.java (94)

### util
- [x] util/AbstractPersistenceManager.java (337)
- [x] util/BackupManager.java (203)
- [x] util/ConfigCache.java (120)
- [x] util/EventHelper.java (303)
- [x] util/GsonHelper.java (73)
- [x] util/HealthCheckManager.java (449)
- [x] util/IncrementalSaveManager.java (434)
- [x] util/InputValidation.java (257)
- [x] util/ModConstants.java (50)
- [x] util/MoneyFormat.java (45)
- [x] util/MoneyText.java (39)
- [x] util/NbtTypeAdapter.java (44)
- [x] util/PacketHandler.java (172)
- [x] util/PerformanceMonitor.java (196)
- [x] util/PersistenceHelper.java (262)
- [x] util/PlayerLanguage.java (32)
- [x] util/RateLimiter.java (212)
- [x] util/SaveableWrapper.java (60)
- [x] util/ServerLang.java (113)
- [x] util/ServerTickProfiler.java (34)
- [x] util/SmokeEmitter.java (168)
- [x] util/ThreadPoolManager.java (367)
- [x] util/Tx.java (50)
- [x] util/UUIDHelper.java (85)
- [x] util/VersionChecker.java (207)
- [x] util/WorldLifecycle.java (94)
- [x] util/WorldPaths.java (75)
- [x] util/package-info.java (50)

### utility
- [x] utility/IUtilityConsumer.java (24)
- [x] utility/PlotUtilityData.java (469)
- [x] utility/PlotUtilityManager.java (677)
- [x] utility/UtilityCategory.java (55)
- [x] utility/UtilityConsumptionData.java (65)
- [x] utility/UtilityEventHandler.java (130)
- [x] utility/UtilityRegistry.java (709)

### utility/commands
- [x] utility/commands/UtilityCommand.java (201)

### vehicle
- [ ] vehicle/Main.java (234)
- [ ] vehicle/VehicleConstants.java (168)

### vehicle/blocks
- [ ] vehicle/blocks/BlockBase.java (27)
- [ ] vehicle/blocks/BlockFuelStation.java (213)
- [ ] vehicle/blocks/BlockFuelStationTop.java (123)
- [ ] vehicle/blocks/BlockOrientableHorizontal.java (56)
- [ ] vehicle/blocks/BlockWorkshop.java (65)
- [ ] vehicle/blocks/ModBlocks.java (29)

### vehicle/blocks/tileentity
- [ ] vehicle/blocks/tileentity/TileEntityBase.java (110)
- [ ] vehicle/blocks/tileentity/TileEntityFuelStation.java (871)
- [ ] vehicle/blocks/tileentity/TileEntityWorkshop.java (265)

### vehicle/blocks/tileentity/render
- [ ] vehicle/blocks/tileentity/render/TileentitySpecialRendererFuelStation.java (75)

### vehicle/entity/model
- [ ] vehicle/entity/model/GenericVehicleModel.java (67)

### vehicle/entity/vehicle
- [ ] vehicle/entity/vehicle/VehicleFactory.java (44)

### vehicle/entity/vehicle/base
- [ ] vehicle/entity/vehicle/base/EntityGenericVehicle.java (1204)
- [ ] vehicle/entity/vehicle/base/EntityVehicleBase.java (286)

### vehicle/entity/vehicle/components
- [ ] vehicle/entity/vehicle/components/BatteryComponent.java (353)
- [ ] vehicle/entity/vehicle/components/DamageComponent.java (324)
- [ ] vehicle/entity/vehicle/components/FuelComponent.java (309)
- [ ] vehicle/entity/vehicle/components/InventoryComponent.java (375)
- [ ] vehicle/entity/vehicle/components/PhysicsComponent.java (782)
- [ ] vehicle/entity/vehicle/components/SecurityComponent.java (149)
- [ ] vehicle/entity/vehicle/components/VehicleComponent.java (70)

### vehicle/entity/vehicle/parts
- [ ] vehicle/entity/vehicle/parts/Part.java (31)
- [ ] vehicle/entity/vehicle/parts/PartBody.java (179)
- [ ] vehicle/entity/vehicle/parts/PartBumper.java (45)
- [ ] vehicle/entity/vehicle/parts/PartChassisBase.java (19)
- [ ] vehicle/entity/vehicle/parts/PartChromeBumper.java (11)
- [ ] vehicle/entity/vehicle/parts/PartContainer.java (45)
- [ ] vehicle/entity/vehicle/parts/PartEngine.java (91)
- [ ] vehicle/entity/vehicle/parts/PartLicensePlateHolder.java (44)
- [ ] vehicle/entity/vehicle/parts/PartLimousineChassis.java (38)
- [ ] vehicle/entity/vehicle/parts/PartLuxusChassis.java (38)
- [ ] vehicle/entity/vehicle/parts/PartModel.java (48)
- [ ] vehicle/entity/vehicle/parts/PartNormalMotor.java (29)
- [ ] vehicle/entity/vehicle/parts/PartOffroadChassis.java (43)
- [ ] vehicle/entity/vehicle/parts/PartPerformance2Motor.java (29)
- [ ] vehicle/entity/vehicle/parts/PartPerformanceMotor.java (29)
- [ ] vehicle/entity/vehicle/parts/PartRegistry.java (132)
- [ ] vehicle/entity/vehicle/parts/PartSportBumper.java (11)
- [ ] vehicle/entity/vehicle/parts/PartTank.java (16)
- [ ] vehicle/entity/vehicle/parts/PartTankContainer.java (45)
- [ ] vehicle/entity/vehicle/parts/PartTireBase.java (154)
- [ ] vehicle/entity/vehicle/parts/PartTransporterBack.java (13)
- [ ] vehicle/entity/vehicle/parts/PartTruckChassis.java (53)
- [ ] vehicle/entity/vehicle/parts/PartVanChassis.java (39)
- [ ] vehicle/entity/vehicle/parts/TireSeasonType.java (14)
- [ ] vehicle/entity/vehicle/parts/TireType.java (32)

### vehicle/events
- [ ] vehicle/events/BlockEvents.java (44)
- [ ] vehicle/events/KeyEvents.java (104)
- [ ] vehicle/events/PlayerEvents.java (87)
- [ ] vehicle/events/RenderEvents.java (102)
- [ ] vehicle/events/SoundEvents.java (32)
- [ ] vehicle/events/VehicleSessionHandler.java (85)

### vehicle/fluids
- [ ] vehicle/fluids/ModFluids.java (89)

### vehicle/fuel
- [ ] vehicle/fuel/FuelBillManager.java (341)
- [ ] vehicle/fuel/FuelStationRegistry.java (173)

### vehicle/gui
- [ ] vehicle/gui/ContainerBase.java (17)
- [ ] vehicle/gui/ContainerFactoryTileEntity.java (38)
- [ ] vehicle/gui/ContainerFuelStation.java (22)
- [ ] vehicle/gui/ContainerVehicle.java (80)
- [ ] vehicle/gui/ContainerVehicleInventory.java (79)
- [ ] vehicle/gui/ContainerWorkshop.java (76)
- [ ] vehicle/gui/GuiFuelStation.java (292)
- [ ] vehicle/gui/GuiTireChange.java (283)
- [ ] vehicle/gui/GuiVehicle.java (314)
- [ ] vehicle/gui/GuiVehicleInventory.java (180)
- [ ] vehicle/gui/GuiWorkshop.java (1165)
- [ ] vehicle/gui/SlotMaintenance.java (80)
- [ ] vehicle/gui/TileEntityContainerProvider.java (54)

### vehicle/items
- [ ] vehicle/items/IVehiclePart.java (10)
- [ ] vehicle/items/InternalVehiclePartItem.java (71)
- [ ] vehicle/items/ItemBattery.java (114)
- [ ] vehicle/items/ItemCarJack.java (24)
- [ ] vehicle/items/ItemDieselCanister.java (253)
- [ ] vehicle/items/ItemKey.java (92)
- [ ] vehicle/items/ItemRepairKit.java (25)
- [ ] vehicle/items/ItemSpawnVehicle.java (117)
- [ ] vehicle/items/ItemVehiclePart.java (25)
- [ ] vehicle/items/ModItems.java (53)
- [ ] vehicle/items/VehicleSpawnTool.java (149)

### vehicle/net
- [x] vehicle/net/MessageCenterVehicle.java (65)
- [x] vehicle/net/MessageCenterVehicleClient.java (68)
- [x] vehicle/net/MessageContainerOperation.java (292)
- [x] vehicle/net/MessageControlVehicle.java (73)
- [x] vehicle/net/MessageCrash.java (61)
- [x] vehicle/net/MessageOpenTireChange.java (70)
- [x] vehicle/net/MessageStartFuel.java (59)
- [x] vehicle/net/MessageStarting.java (72)
- [x] vehicle/net/MessageSyncTileEntity.java (66)
- [x] vehicle/net/MessageTireSwap.java (172)
- [x] vehicle/net/MessageVehicleGui.java (56)
- [x] vehicle/net/MessageVehicleHorn.java (69)
- [x] vehicle/net/MessageWorkshopCheckout.java (388)
- [ ] vehicle/net/WorkshopCartItem.java (100)

### vehicle/sounds
- [ ] vehicle/sounds/ModSounds.java (98)
- [ ] vehicle/sounds/SoundLoopHigh.java (30)
- [ ] vehicle/sounds/SoundLoopIdle.java (36)
- [ ] vehicle/sounds/SoundLoopStart.java (18)
- [ ] vehicle/sounds/SoundLoopStarting.java (27)
- [ ] vehicle/sounds/SoundLoopTileentity.java (74)
- [ ] vehicle/sounds/SoundLoopVehicle.java (65)

### vehicle/util
- [ ] vehicle/util/SereneSeasonsCompat.java (180)
- [ ] vehicle/util/VehicleUtils.java (74)

### vehicle/vehicle
- [ ] vehicle/vehicle/VehicleOwnershipTracker.java (177)
- [ ] vehicle/vehicle/VehiclePurchaseHandler.java (324)
- [ ] vehicle/vehicle/VehicleSpawnRegistry.java (192)

### warehouse
- [x] warehouse/ExpenseEntry.java (70)
- [x] warehouse/WarehouseBlock.java (169)
- [x] warehouse/WarehouseBlockEntity.java (670)
- [x] warehouse/WarehouseBlocks.java (44)
- [x] warehouse/WarehouseManager.java (328)
- [x] warehouse/WarehouseSlot.java (150)

### warehouse/client
- [x] warehouse/client/ClientWarehouseNPCCache.java (49)

### warehouse/commands
- [x] warehouse/commands/WarehouseCommand.java (397)

### warehouse/menu
- [x] warehouse/menu/WarehouseMenu.java (69)
- [x] warehouse/menu/WarehouseMenuTypes.java (21)

### warehouse/network
- [x] warehouse/network/WarehouseNetworkHandler.java (92)

### warehouse/network/packet
- [x] warehouse/network/packet/AddItemToSlotPacket.java (155)
- [x] warehouse/network/packet/AddSellerPacket.java (165)
- [x] warehouse/network/packet/AutoFillPacket.java (63)
- [x] warehouse/network/packet/ClearSlotPacket.java (58)
- [x] warehouse/network/packet/ModifySlotPacket.java (81)
- [x] warehouse/network/packet/RemoveSellerPacket.java (62)
- [x] warehouse/network/packet/UpdateSettingsPacket.java (81)
- [x] warehouse/network/packet/UpdateSlotCapacityPacket.java (65)

### warehouse/screen
- [x] warehouse/screen/WarehouseScreen.java (1355)

### weapon/attachment
- [x] weapon/attachment/Attachment.java (25)
- [x] weapon/attachment/BaseAttachmentItem.java (16)
- [x] weapon/attachment/ScopeAttachment.java (35)
- [x] weapon/attachment/SilencerAttachment.java (35)
- [x] weapon/attachment/WeaponAttachments.java (18)

### weapon/client
- [x] weapon/client/WeaponClientSetup.java (185)

### weapon/config
- [x] weapon/config/WeaponConfig.java (48)

### weapon/entity
- [x] weapon/entity/ThrownWeaponGrenade.java (163)
- [x] weapon/entity/WeaponBulletEntity.java (168)
- [x] weapon/entity/WeaponEntities.java (28)

### weapon/grenade
- [x] weapon/grenade/FlashGrenadeItem.java (5)
- [x] weapon/grenade/FragGrenadeItem.java (5)
- [x] weapon/grenade/GrenadeItem.java (52)
- [x] weapon/grenade/GrenadeType.java (5)
- [x] weapon/grenade/SmokeGrenadeItem.java (5)

### weapon/gun
- [x] weapon/gun/Ak47Item.java (23)
- [x] weapon/gun/GunItem.java (470)
- [x] weapon/gun/GunProperties.java (55)
- [x] weapon/gun/Mp5Item.java (23)
- [x] weapon/gun/PistolItem.java (23)
- [x] weapon/gun/RevolverItem.java (17)
- [x] weapon/gun/ShotgunItem.java (32)
- [x] weapon/gun/SniperItem.java (17)

### weapon/handler
- [x] weapon/handler/WeaponClientEventHandler.java (268)
- [x] weapon/handler/WeaponServerEventHandler.java (44)

### weapon/item
- [x] weapon/item/WeaponItems.java (87)

### weapon/melee
- [x] weapon/melee/BaseballBatItem.java (26)
- [x] weapon/melee/CombatKnifeItem.java (9)
- [x] weapon/melee/MacheteItem.java (43)
- [x] weapon/melee/MeleeWeaponItem.java (25)

### weapon/network
- [x] weapon/network/WeaponFirePacket.java (42)
- [x] weapon/network/WeaponPackets.java (50)
- [x] weapon/network/WeaponReloadPacket.java (31)
- [x] weapon/network/WeaponSetAmmoTypePacket.java (49)
- [x] weapon/network/WeaponStartAutoFirePacket.java (39)
- [x] weapon/network/WeaponStopAutoFirePacket.java (27)

### weapon/particle
- [x] weapon/particle/WeaponParticles.java (22)

### weapon/render
- [x] weapon/render/WeaponBulletRenderer.java (66)

### weapon/sound
- [x] weapon/sound/WeaponSounds.java (24)

### weapon/upgrade
- [x] weapon/upgrade/AutoFireUpgradeItem.java (8)
- [x] weapon/upgrade/BaseFireModeUpgradeItem.java (12)
- [x] weapon/upgrade/BurstFireUpgradeItem.java (8)
- [x] weapon/upgrade/FireModeUpgradeType.java (18)
- [x] weapon/upgrade/SingleFireUpgradeItem.java (8)

### weapon/util
- [x] weapon/util/WeaponNBT.java (6)

### wine
- [x] wine/WineAgeLevel.java (49)
- [x] wine/WineProcessingMethod.java (35)
- [x] wine/WineQuality.java (97)
- [x] wine/WineType.java (117)

### wine/blockentity
- [x] wine/blockentity/AbstractAgingBarrelBlockEntity.java (129)
- [x] wine/blockentity/AbstractFermentationTankBlockEntity.java (216)
- [x] wine/blockentity/AbstractWinePressBlockEntity.java (231)
- [x] wine/blockentity/CrushingStationBlockEntity.java (208)
- [x] wine/blockentity/LargeAgingBarrelBlockEntity.java (30)
- [x] wine/blockentity/LargeFermentationTankBlockEntity.java (31)
- [x] wine/blockentity/LargeWinePressBlockEntity.java (39)
- [x] wine/blockentity/MediumAgingBarrelBlockEntity.java (30)
- [x] wine/blockentity/MediumFermentationTankBlockEntity.java (31)
- [x] wine/blockentity/MediumWinePressBlockEntity.java (39)
- [x] wine/blockentity/SmallAgingBarrelBlockEntity.java (30)
- [x] wine/blockentity/SmallFermentationTankBlockEntity.java (31)
- [x] wine/blockentity/SmallWinePressBlockEntity.java (39)
- [x] wine/blockentity/WineBlockEntities.java (88)
- [x] wine/blockentity/WineBottlingStationBlockEntity.java (266)

### wine/blocks
- [x] wine/blocks/CrushingStationBlock.java (49)
- [x] wine/blocks/GrapevineBlock.java (118)
- [x] wine/blocks/LargeAgingBarrelBlock.java (49)
- [x] wine/blocks/LargeFermentationTankBlock.java (49)
- [x] wine/blocks/LargeWinePressBlock.java (49)
- [x] wine/blocks/MediumAgingBarrelBlock.java (49)
- [x] wine/blocks/MediumFermentationTankBlock.java (49)
- [x] wine/blocks/MediumWinePressBlock.java (49)
- [x] wine/blocks/SmallAgingBarrelBlock.java (49)
- [x] wine/blocks/SmallFermentationTankBlock.java (49)
- [x] wine/blocks/SmallWinePressBlock.java (49)
- [x] wine/blocks/WineBlocks.java (85)
- [x] wine/blocks/WineBottlingStationBlock.java (49)

### wine/data
- [x] wine/data/GrapePlantData.java (30)

### wine/items
- [x] wine/items/GrapeItem.java (72)
- [x] wine/items/GrapeSeedlingItem.java (42)
- [x] wine/items/WineBottleItem.java (149)
- [x] wine/items/WineGlassItem.java (44)
- [x] wine/items/WineItems.java (161)

### wine/menu
- [x] wine/menu/CrushingStationMenu.java (75)
- [x] wine/menu/LargeAgingBarrelMenu.java (75)
- [x] wine/menu/LargeFermentationTankMenu.java (75)
- [x] wine/menu/LargeWinePressMenu.java (75)
- [x] wine/menu/MediumAgingBarrelMenu.java (75)
- [x] wine/menu/MediumFermentationTankMenu.java (75)
- [x] wine/menu/MediumWinePressMenu.java (75)
- [x] wine/menu/SmallAgingBarrelMenu.java (75)
- [x] wine/menu/SmallFermentationTankMenu.java (75)
- [x] wine/menu/SmallWinePressMenu.java (75)
- [x] wine/menu/WineBottlingStationMenu.java (76)
- [x] wine/menu/WineMenuTypes.java (66)

### wine/network
- [x] wine/network/ProcessingMethodPacket.java (42)
- [x] wine/network/WineNetworking.java (44)

### wine/screen
- [x] wine/screen/CrushingStationScreen.java (91)
- [x] wine/screen/LargeAgingBarrelScreen.java (91)
- [x] wine/screen/LargeFermentationTankScreen.java (91)
- [x] wine/screen/LargeWinePressScreen.java (91)
- [x] wine/screen/MediumAgingBarrelScreen.java (91)
- [x] wine/screen/MediumFermentationTankScreen.java (91)
- [x] wine/screen/MediumWinePressScreen.java (91)
- [x] wine/screen/SmallAgingBarrelScreen.java (91)
- [x] wine/screen/SmallFermentationTankScreen.java (91)
- [x] wine/screen/SmallWinePressScreen.java (91)
- [x] wine/screen/WineBottlingStationScreen.java (91)

### world
- [x] world/CityBuilder.java (275)
- [x] world/CityPlan.java (188)
- [x] world/CityPopulator.java (354)
- [x] world/CityWaypoints.java (68)
