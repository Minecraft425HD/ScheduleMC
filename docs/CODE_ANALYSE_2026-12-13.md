# Code-Analyse 2026-12-13

Drei Analysen über den gesamten Quelltext (Stand nach Commit `58a4b96`): Client-Zugriffe auf Server-Daten,
toter Code inklusive `@Deprecated`, deutsche Namen im Code. Vollständige Listen:
`CODE_ANALYSE_2026-12-13_LISTEN.md`. Alles ist Heuristik über Namens-Vorkommen und wurde **nicht im Spiel getestet**.

---

## 1. Client-Zugriffe auf Server-Daten

**Problem:** Die Manager sind statische Singletons. Auf einem dedizierten Server ist ihr Zustand im Client leer.
Auch Entities existieren zweimal (Server und Client): der Client kennt nur `SynchedEntityData`, nicht den Rest.

**Vorgehen (vollständig, nicht nur über Importe):**
1. 298 Client-Dateien (Pfade `client|screen|gui|renderer|overlay|hud`, `extends Screen`, `Dist.CLIENT`, `net.minecraft.client`, `@OnlyIn`)
   gegen 179 Klassen mit statischem Zustand oder Singleton geprüft (`clientscan.py`).
2. Alle 99 `AbstractContainerScreen`-Klassen: Menü, Datenquelle (`ContainerData`/`DataSlot`, Block-Entity-Sync, Entity) und
   aufgerufene Getter geprüft (`screenscan.py`); 81 nutzen `ContainerData`, die 18 ohne wurden einzeln gelesen.
3. Die 12 einfachen `Screen`-Klassen außerhalb der Apps, alle Tooltips (`appendHoverText`), alle `BlockEntityRenderer`
   (4 Secret-Door-Renderer + Tankstelle), alle `Dist.CLIENT`-Event-Handler und Overlays.

**Gefunden und behoben (alle gepusht):**

| Bereich | Fehler | Behebung |
|---|---|---|
| Plot-App „verfügbar“, Plot-Daten weit weg | Client kannte nur Plots im Umkreis | Angebots-Plots + Abschlepphöfe immer (Abschnitt 17) |
| Abschlepphof-Auswahl/Kosten, Mitgliedschaft | Parkplätze und Mitgliedschaft nur auf dem Server | Zusammenfassung im `PlotSyncPacket` |
| Bank-App Daueraufträge/Kredit | Zugriff über `mc.level.getServer()` (auf dem Client null) | `ClientBankDataCache` |
| Kontostand (Einstellungen, Werkstatt) | `EconomyManager` auf dem Client leer | `ClientBankDataCache.currentBalance` |
| Nachrichten, Chat, Kontakte | `MessageManager`/`PlayerTracker` leer | `PhoneSyncPacket` |
| Verbrechens-App | `CrimeManager.getWantedLevel` leer | `getClientWantedLevel` |
| Lagerhaus 7-Tage-Umsatz | `ShopAccountManager` leer | Block-Entity-Update-Tag |
| Zahlungstermin | Server-Zeitstempel gegen Client-Uhr | relative Zeiten (auch Nachrichtenzeiten) |
| **NPC-Menüs (neu)** | `SyncNPCDataPacket` existierte, wurde aber **nirgends gesendet**. Der Client-NPC hatte nur Standarddaten: Arbeitszeiten (Kaufen-Button), Missionsliste (Missions-Button blieb unsichtbar), Dialogtexte, Inventar (Stehlen-Bildschirm), Persönlichkeit (Verhandlung). Betrifft auch Einzelspieler, weil der Client dort eine eigene Entity-Kopie hat. | `CustomNPCEntity.sendDataTo(player)` vor dem Öffnen von Interaktions-, Stehlen- und Verhandlungs-Menü |
| Stehlen-Menü über `OpenStealingMenuPacket` | schrieb das Wallet nicht in den Puffer, das Client-Menü liest es (Absturz beim Öffnen). Das Paket wird derzeit nirgends gesendet. | Wallet wird mitgeschrieben |

**Geprüft und in Ordnung:** Konfiguration (`ModConfig.Type.SERVER`, von Forge synchronisiert), Kraftstoff-/NPC-Namen-Registries
(nur Server-Pakete), Wanted-Liste und Overlay, Gang-Cache, Secret-Door-Block-Entities (alle mit `getUpdateTag`),
Tooltips (nur `CashItem`, liest den Client-Cache), Fermentationsfässer und Lagerhaus (Block-Entity-Sync vorhanden).

**Nicht Feld für Feld geprüft:**
- Die Fahrzeug-GUIs (`GuiVehicle`, `GuiWorkshop`, `GuiFuelStation`, `GuiTireChange`) nutzen das eigene Sync-System des
  Fahrzeug-Moduls (`TileEntityBase.synchronize`, `MessageSyncTileEntity`, Entity-Daten). Ich habe nur bestätigt, dass dieses System existiert und die
  Werkstatt-GUI nach dem Umbau nur noch den Bank-Cache nutzt.
- Der `SyncNPCDataPacket`-Sync und die neuen Pakete sind nicht im Spiel getestet.

---

## 2. Toter Code (Stand nach den Korrekturen in Abschnitt 2.4)

| Kategorie | Anzahl | Bemerkung |
|---|---|---|
| Tote Klassen | 0 | `dead3.py` |
| Ungenutzte Imports | 1 | |
| Ungenutzte private Member | 42 | überwiegend in `client/` (29) |
| Öffentliche/geschützte Methoden ohne jede Referenz | 812 | npc 294, mapview 123, economy 78, tobacco 47, region 32, util 26, vehicle 23, towing 17 |
| Methoden, die nur Tests aufrufen | 47 | |
| Öffentliche/geschützte Felder und Konstanten ohne Referenz | 282 | |
| Texturen ohne Referenz | 29 | davon 20 `vehicle_*`: werden in `PartBody` aus Typ und Farbe zusammengesetzt (Fehlalarm) |
| Modelle ohne Referenz | 5 | `slope`, `block_big`, `bio_diesel`, `worker_spawn_egg_model`, `path_staff_model` |
| Übersetzungsschlüssel ohne direkte Referenz | 2083 | davon 253 `config.label.*` (über `ConfigLabel` per CRC erzeugt, vermutlich genutzt) und 55 alte `network.*`; 274 weitere sind durch Präfix-Konkatenation möglicherweise dynamisch genutzt |

**Vorbehalte:** Methoden, die nur per Reflection, Gson, Forge-Annotation oder Interface aufgerufen werden, erscheinen als „ohne Referenz“ (z. B. `on*`, `handle*`, `register*`).
Getter/Setter und API-artige Hilfsmethoden (z. B. in `mapview`) sind eher Ausbau-Reserve als Müll. Die 812 sind **Kandidaten, keine Löschliste**; jede Gruppe müsste einzeln bewertet werden.
Lang-Schlüssel mit Präfix-Konkatenation (`"enum.quality." + name`) lassen sich nur grob erkennen.

### 2.1 Echte Orphan-Ressourcen (ohne `vehicle_*`)
Texturen: `gui/merchant_shop`, `gui/gui_generator`, `item/spaetburgunder_grapes`, `item/mdma_kristall`, `item/fermentations_tank`, `item/lsd_loesung`,
`item/fresh_{peruanisch,kolumbianisch,bolivianisch}_coca_leaf`, `item/{indisch,tuerkisch}_poppy_pod`, `item/New Piskel.png`, `particle/grenade_smoke_puff`.
Die meisten sind Reste vor der Umbenennung ins Englische (die aktuellen Items nutzen andere Dateinamen).

### 2.2 `@Deprecated` (vollständig)

| Stelle | Aufrufer | Bewertung |
|---|---|---|
| `CashItem.create/setValue/getValue/addValue/removeValue` (5×) | 8 Aufrufe | **Fehler:** alle waren No-ops bzw. lieferten immer 0. Folgen: (a) die Polizei-Strafe bei Verhaftung wurde nie vom Bargeld abgezogen und `cash_confiscated` ohne Wirkung gemeldet, der Spieler bekam immer doppelte Haftzeit; (b) die Bargeld-Kontrolle (`IllegalActivityScanner`) fand nie Bargeld. **Behoben:** `PoliceCash` nutzt den `WalletManager`; die 5 Methoden sind gelöscht; Test `PoliceCashTest`. |
| `IllegalActivityScanner.scanArea` | `PoliceAIHandler:560` | noch genutzt, Ersatz `scanRoomBased` – Umstellung offen |
| `IncrementalSaveManager.registerShutdownHook` | keiner | kann gelöscht werden |
| `DeliveryPriceConfig.getPrice(Item)` | keiner | kann gelöscht werden |
| `NPCNameSyncHandler.broadcastNameUpdate` | keiner | kann gelöscht werden |
| `PlantPotData.addSoilForPlants` | keiner | kann gelöscht werden |
| `AsyncPersistenceManager.executorService`, `saveExecutorService` | je 1 | prüfen, dann auf `ThreadPoolManager` umstellen |
| `QualityFrameHidingModel.getQuads` (alte Signatur) | Interface-Methode | muss bleiben |

### 2.3 Weitere Auffälligkeiten
- `OpenStealingMenuPacket` ist registriert, wird aber nie gesendet (toter Pfad; Bestehlen läuft über `NPCStealingHandler`).
- Alte `network.*`-Übersetzungsschlüssel mit deutschen Namensbestandteilen (z. B. `network.spawnnpc.willkommen_bei_der_bank`) sind Reste der Textmigration.

### 2.4 Zusätzlich in diesem Schritt behoben
- Quest-Geld geht ins Bargeld (`QuestReward.payCash`, Test `QuestRewardCashTest`).
- Preis-Events laufen auf Spieltagen und werden gespeichert (`PriceManager`/`EconomicEvent`, Test `PriceEventPersistenceTest`).
  Die Preiswelle (`getPriceMultiplier`) nutzt Spielzeit. Die drei Preis-Methoden von `PriceManager` haben außerhalb keinen Aufrufer.

---

## 3. Deutsche Namen im Code (Verstoß gegen die Sprachkonvention)

Gefunden über Vokabular aus `de_de.json`, Transliterationsmuster (`ue/ae/oe`) und Endungen (`-ung`, `-keit`, `-schaft`) auf allen Bezeichnern
(ohne Strings und Kommentare), Lang-Schlüsseln, Asset-Dateinamen, Registry-/NBT-/Konfigurations-Schlüsseln. `check-german-strings.sh` erfasst
nur Anzeige-Literale, nicht diese Namen. Keine Rückwärtskompatibilität nötig (CLAUDE.md), Umbenennen verändert also keine Migration.

### 3.1 Enum-Konstanten und Konstanten
| Bezeichner | Wo / Bemerkung |
|---|---|
| `EconomyCyclePhase`: `UEBERHITZUNG`, `REZESSION`, `ERHOLUNG` (`DEPRESSION`, `BOOM` sind international) | 14 Treffer im Code |
| `NPCPersonality.AUSGEWOGEN` | wird in `CustomNPCEntity` als Standard und per `name()` im Client-Sync gespeichert |
| Aktivitäts-/Kategorie-Enums: `BEWEGUNG`, `INTERAKTION`, `KAMPF`, `SOZIALES`, `SONSTIGES`, `SPEZIAL`, `WIRTSCHAFT`, `TECHNOLOGIE`, `LOGIK`, `UEBERLEBEN`, `UEBERSICHT`, `DAUERAUFTRAEGE`, `HISTORIE` | Gang-Szenarien, Apps, Tabs |
| Farben/Jahreszeiten/Symbole: `GELB`, `GRUEN`, `BLAU`, `LILA`, `SOMMER`, `HERBST`, `HERZ`, `SCHMETTERLING`, `DIAMANT` | `PillColor`, `PillDesign`, `SeasonalPriceModifier`, `OverdraftManager` |
| `FAHRZEUG`, `NOTDIENST`, `PANNENHILFE` | Service-/Shop-Kategorien |

### 3.2 Methoden, Felder, Klassenbestandteile
`renderHistorieTab`, `renderUebersichtTab`, `renderRivalen`, `renderZentrale`, `buildZentraleWidgets`, `setupPannenhilfeShop`, `setupNotdienstShop`,
`setupPersonalmanagementShop`, `historieTabButton`, `dauerauftraegeTabButton`, `uebersichtTabButton`, `isHistorie`, `isDauerauftraege`,
`cachedBilanzColor/Label/Str`, `reichweiteColor`, `bindeText`, `gesamt`, `bilanz`, `addPhosphor`, `phosphor`, `phosphorSlots`, `kasino`, `ofen`, `glas`, `apparat`,
`autobahnFlucht`, `fabrikSabotage`, `juwelenHeist`, `ladenRaub`, `netzwerkHack`, `politikerKorruption`, `mafiaAufstieg`, `autoKlau`, `entfuehrung`, `geiseldrama`,
`lieferjobStandard`, `reputationsaufbau`, `zeugenschutz`, `playerErsterAuftrag`, `playerKampfAuftrag`, `playerNotfallAuftrag`, `playerPolitikerSkandal`,
`playerRacheMission`, `playerTerritoriumAuftrag`, `playerSchmuggler`, `playerDetektiv`, `playerKronzeuge`, `playerUntergrundnetz`, `playerZeugenschutz`.
(Mischformen wie `ALLTERRAIN` sind englisch/deutsch gemischt; `tempInFarenheit` ist falsch geschrieben.)

### 3.3 Interne String-Schlüssel (wirken wie Daten, nicht wie Anzeigetext)
- **NPC-Spieler-Tags** (`NPCLifeConstants`, `NPCDialogueProvider`, `NPCInteractionManager`, `WitnessManager`, `NPCBehaviorEngine`, `PriceModifier`, `NPCLifeData`, `TradeEventHelper`):
  `"Stammkunde"`, `"Dieb"`, `"Gesucht"`, `"Kriminell"`, `"Freund"`, `"Polizeispitzel"` (23 Stellen). Sie stehen im gespeicherten NPC-Gedächtnis und in Dialogbedingungen.
- **NBT-Schlüssel:** `IsLockedInWerkstatt`, `WerkstattX/Y/Z` (`EntityGenericVehicle`).
- **Zutaten-/Materialnamen als Schlüssel:** `Phosphor` (`ChemicalMixerBlockEntity`), `Mutterkorn` (`FermentationTankBlockEntity`), `Backpulver` (`CrackCookerBlockEntity`),
  `Kristall`, `Bindemittel` (`PillPressBlockEntity`), `Safrol` (`ReactionKettleBlockEntity`), `verbrechen` (`Rumor`), `kokain` (`TradeEventHelper`).

### 3.4 Übersetzungsschlüssel und Assets
- Schlüssel mit deutschen Segmenten (47): `block.meth.vakuum_*` (15), `block.lsd.mikro_*`, `block.chemical_mixer.*phosphor*`, `enum.generic_quality.{ausgezeichnet,befriedigend,…}`,
  `enum.pill_design.diamant`, `enum.service_category.pannenhilfe`, `enum.territorytype.farbe_*`, `gui.vehicle.wartung`, `lsd.quality.schwach`,
  `network.*` mit deutschen Slugs (z. B. `kein_leerer_slot_verfuegbar`).
- Asset-Dateien: `mdma_kristall.png`, `fermentations_tank.png` (beide ohne Referenz), `allterrain_tire` (Modell/Textur/Item, gemischt), `allterrain_wheel.png`.

### 3.5 Empfehlung
Umbenennung ist mechanisch, sollte aber in dieser Reihenfolge geschehen: (1) NPC-Tags und `AUSGEWOGEN` (persistiert, in Dialogbedingungen),
(2) `EconomyCyclePhase` und die Enums mit Lang-Schlüsseln (Lang-Keys mit umbenennen), (3) Methoden-/Feldnamen, (4) Assets.
Ein Guard `check-german-identifiers` (Wortliste aus 3.1–3.4) würde Rückfälle verhindern.

## Nachtrag: Deutsche Namen umbenannt (2026-12-13)

Umgesetzt: Enum-Konstanten (Wirtschaftszyklus, NPC-Persönlichkeit, Pillenfarben/-designs, Jahreszeiten,
Szenario-Kategorien, Banker-Tabs, Service-Kategorien), ~50 Methoden-/Feldnamen, NPC-Spieler-Tags (jetzt
über `NPCLifeConstants.PlayerTags`), NBT-Schlüssel (Werkstatt→Workshop, Zutaten), Lang-Schlüssel
(`vakuum_*`, `mikro_*` usw.; ungenutzte `network.*`-Reste gelöscht), `LSD_SCHWACH/STARK`→`LSD_WEAK/STRONG`,
zwei verwaiste Texturen gelöscht. Neuer Guard: `scripts/check-german-identifiers.sh`.
Mission-IDs (`main_*`, `side_*`) und `MissionCategory.MAIN/SIDE` ebenfalls umbenannt.
