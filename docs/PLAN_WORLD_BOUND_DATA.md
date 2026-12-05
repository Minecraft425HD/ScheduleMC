# Plan: Alle Daten und Config-Werte gehören in den Weltordner

Stand: 2026-12-05 · Status: **umgesetzt (2026-12-05), noch nicht im Spiel getestet** — Entscheidungen: keine Migration, Ordner `<Welt>/schedulemc/`, Dateien `plotmod_*` → `schedulemc_*`, Vorlage im Hauptmenü editierbar, Waffen-Config pro Welt

## 1. Ziel

Alles, was zu einer Welt gehört, liegt **im Speicherordner dieser Welt**:

- Konten, Kontostände, Kredite, Sparkonten, Steuern, Börse, Markt
- Plots, Gangs, Territorien, Missionen, Schlösser, Tutorial, Achievements, NPC-Daten, Fahrzeug-Daten usw.
- Die **Gameplay-Config-Werte** (Preise, Gebühren, Achievement-Voraussetzungen, Polizei, Produktion ...)

Wird der Weltordner gelöscht oder eine neue Welt angelegt, ist alles sauber leer. Im
`config/`-Ordner des Spiels bleiben nur noch **Client-Einstellungen** (Lautstärke, HUD, Map-Ansicht) und
Vorgabewerte für neue Welten.

## 2. Ist-Zustand (Befund aus dem Code)

1. **53 Datendateien liegen im globalen `config/`-Ordner** des Spiels (`config/plotmod_economy.json`,
   `plotmod_plots.json`, `schedulemc_gangs.json`, `state_account.json`, `npc_life_*.json`,
   `config/schedulemc/prisoners.json` ...). Sie gelten für *alle* Welten gleichzeitig. Eine neue Welt erbt
   deshalb Konten, Plots und Gangs der alten. Nur durch Löschen der Dateien startet man sauber.
2. **`PlayerSettingsManager`** nutzt den fest verdrahteten Pfad `world/data/player_settings.json` und
   trifft nur zu, wenn die Welt zufällig `world` heißt.
3. **Relative Pfade** (`new File("config/...")`) hängen vom Arbeitsverzeichnis des Prozesses ab, nicht vom
   Server. Rund 25 Klassen haben den Pfad als `static final` und legen ihn beim Laden der Klasse fest.
4. **Statischer Zustand lebt weiter**, wenn man im selben Spiel die Welt wechselt (z. B. `PlotManager`,
   `EconomyManager`, `WalletManager`, `StateAccount`, Caches). Selbst mit Weltordner würde Welt B die
   Daten von Welt A erben, bis das Spiel neu gestartet wird. Beim Beenden werden nur einige Manager
   zurückgesetzt (Gang, Tutorial, Lock, Missionen).
5. **Config ist global:** `ModConfigHandler.SPEC` und `WeaponConfig.SPEC` sind `Type.COMMON`, liegen also in
   `config/schedulemc-common.toml` und `config/schedulemc-weapons.toml` für alle Welten.
6. **Config-GUI schreibt vom Client:** Mehrere Screens (`UtilityBlockListConfigScreen`,
   `ProductionBlockCatalogScreen`, `StealingConfigScreen` ...) rufen `COMMON.X.set(...)` und `SPEC.save()`
   direkt im Client auf. Das funktioniert nur im lokalen Spiel und nicht auf einem dedizierten Server.
   Die GUI ist außerdem als Mod-Listen-Config-Screen registriert, also schon im Hauptmenü ohne Welt erreichbar.
7. **Bereits weltgebunden (kein Handlungsbedarf):** `data/schedulemc_warehouses.dat`,
   `NPCLifeSystemSavedData`, `VehicleOwnershipTracker` (SavedData), `NPCVehicleAssignment`.

## 3. Zielstruktur

```
<Welt>/
  serverconfig/
    schedulemc-common.toml      <- Gameplay-Config (Type.SERVER, von Forge verwaltet)
    schedulemc-weapons.toml
  schedulemc/
    economy/…   gang/…   npc/…   ...   (alle bisherigen JSON-Dateien)
    backups/                    <- BackupManager legt Sicherungen hier ab
config/ (global, bleibt)
  schedulemc-client.toml        <- nur Client-Einstellungen
  mapview.properties
defaultconfigs/                 <- optional: Vorgabewerte, die Forge in jede neue Welt kopiert
  schedulemc-common.toml
```

Ordnername und Dateinamen: Dateinamen bleiben zunächst unverändert (kein Risiko, einfacher Diff). Eine
Umbenennung `plotmod_*` → `schedulemc_*` ist optional (siehe offene Entscheidungen).

## 4. Umsetzung in Phasen

### Phase 1: Zentrale Pfad-Klasse

- Neue Klasse `util/WorldPaths`:
  - `init(MinecraftServer)` setzt `<Welt>/schedulemc/` (über `server.getWorldPath(LevelResource.ROOT)`),
    legt Ordner an.
  - `file(String name)` / `dir()` liefern Pfade; ohne `init` wird eine klare Exception geworfen, kein
    stilles Zurückfallen auf `config/`.
  - `clear()` beim Server-Stopp.
- Aufruf in `ServerAboutToStartEvent`, also **vor** dem Start aller Manager.
- Unit-Test mit temporärem Verzeichnis.

### Phase 2: Alle Manager auf `WorldPaths` umstellen (3 Gruppen)

| Gruppe | Beispiele | Änderung |
|--------|-----------|----------|
| A: bekommen schon `server` | `LoanManager`, `SavingsAccountManager`, `TaxManager`, `GangManager`, `QuestManager`, `FactionManager`, `AchievementManager`, `TutorialManager` u. a. (ca. 28) | `server.getServerDirectory()…resolve("config")` → `WorldPaths.file(...)` |
| B: `static final File` mit relativem Pfad | `PlotManager`, `EconomyManager`, `WalletManager`, `StateAccount`, `CrimeManager`, `MessageManager`, `DailyRewardManager`, `PlotUtilityManager`, `DynamicMarketManager`, `FuelBillManager`, `FuelStationRegistry`, `VehicleSpawnRegistry`, `PlayerTracker`, `NPCNameRegistry`, `TowingYardManager`, `MembershipManager`, `ProducerLevel`, `EconomyCycle`, `GlobalEconomyTracker`, `PrisonManager` (ca. 20) | Feld wird nicht mehr statisch festgelegt, sondern beim `initialize`/`loadData` aus `WorldPaths` aufgelöst |
| C: bekommen `configDir` | `GangMissionManager`, `ScenarioManager`, `PlayerMissionManager`, `LockManager` | in `ScheduleMC.java` `WorldPaths.dir()` statt `…/config` übergeben |

Zusätzlich:
- `PlayerSettingsManager`: festen Pfad `world/data/` ersetzen.
- `HealthCommand` (liest `config/plotmod_economy.json` und `plotmod_plots.json` direkt): auf `WorldPaths`.
- `BackupManager`: Sicherungen landen automatisch neben den Dateien, damit ebenfalls im Weltordner.
- `InputValidation`-Präfixliste (`config/`, `data/`, `backups/`) prüfen und anpassen.

### Phase 3: Zustand beim Weltwechsel zurücksetzen

- Jeder Manager mit statischem Zustand bekommt `reset()`. Eine zentrale Liste `WorldLifecycle` ruft alle bei
  `ServerStoppedEvent` auf (nach dem finalen Speichern in `onServerStopping`).
- Betroffen u. a.: `PlotManager` (plots, `plotCache`, `spatialIndex`), `EconomyManager`, `WalletManager`,
  `StateAccount`, `CrimeManager`, `MessageManager`, `DynamicMarketManager`, `PlotUtilityManager`,
  Fuel-/Vehicle-Registries, `NPCNameRegistry`, `PlayerTracker`, `ProducerLevel`, `EconomyCycle`,
  `GlobalEconomyTracker`, `PrisonManager`, Territory, `TransferLimitTracker`, Stock-Klassen.
- Wichtig, sonst bleibt das Problem im selben Spiel bestehen (Singleplayer: Welt verlassen, andere Welt öffnen).

### Phase 4: Config pro Welt

1. `ModConfigHandler.SPEC` und `WeaponConfig.SPEC` von `Type.COMMON` auf `Type.SERVER` umstellen
   (`ScheduleMC.java:334/336`). Forge legt sie dann pro Welt unter `<Welt>/serverconfig/` ab und
   synchronisiert sie auf dedizierten Servern zu den Clients. `CLIENT_SPEC` bleibt global.
2. **Zugriffszeitpunkt prüfen:** SERVER-Configs sind erst nach dem Serverstart geladen; `.get()` davor wirft
   `IllegalStateException`. Zu prüfen sind alle rund 140 Zugriffe (Registrierungs-/Konstruktor-/`static`-Code).
   Bisher unauffällig: `BlockShopCatalog` und `UtilityRegistry` lesen erst zur Laufzeit. Auffällig prüfen:
   `SoundLoopVehicle`, `TileEntityFuelStation`, Client-Code (Anzeigen, die Server-Werte lesen).
3. **Config-GUI:**
   - Im Hauptmenü (keine Welt geladen) einen Hinweis zeigen: "Welt betreten, um Einstellungen zu ändern".
   - Alle Screens, die direkt `set()` + `save()` rufen, auf ein gemeinsames Paket umstellen (Muster wie
     `SaveAchievementConfigPacket`: Berechtigung Stufe 2 oder Singleplayer-Besitzer, Server validiert und
     speichert). Betroffen: ca. 10 Screens.
4. `defaultconfigs/schedulemc-common.toml` als Vorlage für neue Welten dokumentieren (Admins können dort
   Server-weite Standardwerte setzen, die Forge beim Anlegen einer Welt kopiert).
5. Vehicle-`ServerConfig` steckt im selben `SPEC` und zieht mit um. `fuel` (`DynamicConfigType.SERVER`) ist
   bereits ein Server-Typ; Speicherort kurz verifizieren.

### Phase 5: Aufräumen und Doku

- Alle alten `config/plotmod_*.json`-Verweise in Wiki, `docs/` und `.gitignore` aktualisieren
  (betrifft ca. 20 Dateien, u. a. `CONFIGURATION.md`, `ARCHITECTURE.md`, `DEVELOPER_GUIDE.md`, Wiki-Seiten).
- Guard-Skript: kleines Skript (analog `check-german-strings.sh`), das `new File("config/` und
  `resolve("config")` im Quellcode verbietet.
- Changelog-Eintrag.

## 5. Test- und Abnahmeplan (manuell, da Gradle hier nicht läuft)

1. Singleplayer: Welt A anlegen, Geld, Plot, Gang, Tutorial-Fortschritt erzeugen, Config ändern, beenden.
2. **Ohne Neustart des Spiels** Welt B anlegen: alles leer, Config auf Standard.
3. Zurück zu Welt A: Daten und geänderte Config sind wieder da.
4. Weltordner A löschen: im `config/` des Spiels bleibt nichts Weltbezogenes zurück.
5. Dedizierter Server: Config-Änderung durch OP wirkt, Nicht-OP wird abgelehnt, Clients sehen die Werte.
6. Server mit zwei Weltnamen nacheinander starten (Level-Name wechseln).
7. `./gradlew build` und bestehende 681 Tests müssen grün bleiben. Neue Tests: `WorldPaths`, Reset-Liste.

## 6. Risiken

- **Frühe Config-Zugriffe** (Phase 4, Punkt 2) können beim Start abstürzen. Gegenmaßnahme: Audit plus Start-Test.
- **Vergessene Manager** halten Daten über Welten hinweg. Gegenmaßnahme: zentrale Liste und Guard-Skript.
- **Config-GUI-Umbau** ist der größte Einzelposten (ca. 10 Screens, ein gemeinsames Paket).
- **Bestehende Daten** im alten `config/` werden nach der Umstellung nicht mehr gelesen (siehe Entscheidung 1).

## 7. Offene Entscheidungen (bitte beantworten)

1. **Migration alter Daten:** Gemäß `CLAUDE.md` ist keine Rückwärtskompatibilität nötig. Empfehlung: **keine**
   Migration; die alten Dateien im `config/` werden ignoriert und können gelöscht werden. Alternative: einmaliger
   Import beim ersten Start einer Welt (Aufwand ca. +0,5 Tag, nur sinnvoll, wenn bestehende Welten behalten werden sollen).
2. **Ordnername:** `<Welt>/schedulemc/` (Empfehlung) oder `<Welt>/data/schedulemc/`.
3. **Dateinamen vereinheitlichen** (`plotmod_*` → `schedulemc_*`): ja oder erst später?
4. **Config im Hauptmenü:** nur Hinweis anzeigen (Empfehlung) oder zusätzlich eine globale Vorlage
   (`defaultconfigs`) im GUI editierbar machen?
5. **Waffen-Config** ebenfalls pro Welt (Empfehlung) oder global lassen?

## 8. Reihenfolge und Aufwand (Schätzung)

| Phase | Inhalt | Aufwand |
|-------|--------|---------|
| 1 | `WorldPaths` + Test | klein |
| 2 | 53 Dateien/Manager umstellen | mittel |
| 3 | Reset-Liste für statischen Zustand | mittel |
| 4 | Config auf SERVER + GUI-Pakete | groß |
| 5 | Doku, Guard-Skript, Changelog | klein |

Empfehlung: Phase 1-3 zuerst (löst das Hauptproblem "neue Welt erbt alte Daten"), danach Phase 4 getrennt
testen.
