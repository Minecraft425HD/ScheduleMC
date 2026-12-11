# Aufräumplan: Fahrzeugsystem (`vehicle/`)

> **Hinweis (2026-12-11):** Die Mixin-Klassen, `MixinConnector`, `schedulemc.mixins.json` und die Mixin-Gradle-Abhängigkeiten wurden entfernt. Aussagen zu Mixins in diesem Dokument sind historisch.

Stand: 2026-12-07 · Status: **Plan, nichts umgesetzt.**
Ergänzt `docs/PLAN_VEHICLE_BODIES.md` (neue Modelle). Dieser Plan macht das System erst sauber, damit neue Modelle danach leicht gehen.

> Annahme: „Aufräumen“ bezieht sich auf das Fahrzeugsystem, weil dort gerade die Probleme aufgefallen sind. Falls du das **ganze Projekt** meinst, ist Abschnitt 12 die Vorlage, nach der ich dasselbe Raster auf die anderen Systeme anwende.

---

## 1. Zahlen zum Ist-Zustand

| Messwert | Wert |
|---|---|
| Java-Dateien im Paket `vehicle/` | 114 (15 881 Zeilen) |
| Größte Dateien | `EntityGenericVehicle` 1 220 · `GuiWorkshop` 1 196 · `TileEntityFuelStation` 900 · `PhysicsComponent` 782 · `MessageWorkshopCheckout` 388 · `InventoryComponent` 376 |
| Unterpakete | `entity` 36 · `gui` 13 · `net` 17 · `items` 11 · `blocks` 10 · `events` 6 · `sounds` 7 · `util` 3 · `vehicle` 3 · `fuel` 2 · `mixins` 2 · `fluids` 1 |
| Tests | 5 Dateien (`VehicleOwnershipTracker`, `VehicleOil`, `TireType`, `FuelBillManager`, `VehicleConstants`), **keiner für Karosserien, Teile, Spawn, Netzwerk** |
| TODO/FIXME | 5 |
| Karosserien | 5, jede mit **fünf** verschiedenen Namen (Abschnitt 3) |
| Doppelte Spawn-Listen | 3 Stellen |
| Netzwerk-Nachrichten | 15 registriert, IDs 0–21 mit Lücken (5, 7, 8, 9, 11, 12, 15) |

---

## 2. Fundliste (alles, was ich gefunden habe)

### A. Naming-Chaos (hoher Aufwand-Nutzen-Faktor)
- **A1** Jede Karosserie heißt je nach Ebene anders (Tabelle in Abschnitt 3).
- **A2** Config-Felder uneinheitlich: `limousineChassisEfficiency` aber `vanChassisFuelEfficiency`; Config-Pfade `limousine_chassis`/`van_chassis`/`luxus_chassis`/`truck_chassis`/`offroad_chassis`.
- **A3** Veraltete Bezeichnungen aus der Zeit der Holz-Modelle: `OAK`, `BIG_OAK`, `WHITE_SUV`, `WHITE_TRANSPORTER`, `vehicle.type.oak`.
- **A4** Bauteil-Klassen heißen `Luxus`/`Offroad`, die Spielnamen „Sportwagen“/„SUV“.
- **A5** Alte Mojang-/Mod-Namen: `TileEntity*`, `Gui*`, `Container*`, `Main`, `ModItems`, `ModBlocks` statt Forge-1.20-Namen (`BlockEntity`, `Screen`, `Menu`).
- **A6** Lang-Schlüssel mit Waisen: `vehicle_name.sports`, `.truck`, `.van`, `.limousine` werden nie benutzt (der Code sucht `.wood`, `.big_wood`, `.sport`, `.transporter`, `.suv`).

### B. Doppelter und toter Code
- **B1** Standard-Teileliste dreifach: `ItemSpawnVehicle`, `VehiclePurchaseHandler.spawnVehicle`, `VehicleAPIImpl.spawnVehicle`.
- **B2** `MixinConnector` verweist auf `vehicle.mixins.json`, das es nicht gibt (die Datei heißt `schedulemc.mixins.json`): toter Code oder Fehlkonfiguration.
- **B3** `vehicle/util/UniqueBlockPosList` wird nirgends benutzt.
- **B4** `Main.onRegisterCommands` ist leer („DISABLED: CommandVehicleDemo requires JEI“), Legacy-Konstruktor `Main()` ohne Aufrufer.
- **B5** `schedulemc.mixins.json`: leere Liste `mixins`, `compatibilityLevel` „JAVA_8“ bei Java 21.
- **B6** `SoundOptionsScreenMixin` verwendet Vanilla-Schlüssel `options.generic_value`/`options.percent_value` (Gegencheck nötig, ob die Mixin noch gebraucht wird).
- **B7** Orphan-Assets: `textures/gui/gui_generator.png`, `models/item/bio_diesel.json`, `worker_spawn_egg_model.json`, `path_staff_model.json` (kein Code/Item verweist darauf).
- **B8** `NPCVehicleLayer` lädt `vehicle_wood_white.png`, vorhanden ist nur `vehicle_wood_oak.png`.

### C. Struktur
- **C1** Zentrale God-Klassen: `EntityGenericVehicle` (1 220 Z.), `GuiWorkshop` (1 196 Z.), `TileEntityFuelStation` (900 Z.), `PhysicsComponent` (782 Z.).
- **C2** Sonderregeln per `instanceof` verstreut: `PartTruckChassis` in 6 weiteren Dateien, `PartLuxusChassis` in 2, der Offroad-Sonderfall (große Reifen) steckt zusätzlich fest in `ItemSpawnVehicle`.
- **C3** Zwei Registrierungs-Hauptklassen im selben Mod: `ScheduleMC` und `vehicle/Main` (eigene `SimpleChannel`, eigene Registries, eigener Mod-Bus).
- **C4** Netzwerk-IDs mit Lücken, keine zentrale Liste mit Zweck/Richtung.
- **C5** Teile-Liste im Fahrzeug fest auf 15 Slots begrenzt (`VehicleFactory`: `i < 15`).

### D. Texte und Sprache
- **D1** `VehiclePurchaseHandler`: Rahmen und Symbole als `Component.literal("═════")`/„🚗“ (Emoji, in der Minecraft-Schrift nicht darstellbar, siehe die LSD-/Ecstasy-Symbole).
- **D2** `getVehicleName` nimmt den Hover-Namen als Text; Sprache hängt von Item-Namen ab.
- **D3** Texte für Unlocks („Vehicle Suv“) in `gui.app.level.unlock.vehicle_*.desc` fehlen/sind Rohtext (EN heute: „Vehicle Suv“).
- **D4** Preisanzeige und Namen in `EconomyPricesConfigScreen` mit Alt-Namen („Oak (Small)“, „Big Oak“).

### E. Daten und Konfiguration
- **E1** Fahrzeugwerte in der Server-Config (je Welt) **und** im Code als Standard in den Konstruktoren.
- **E2** Preise an drei Orten: `EconomyController`, `ModConfigHandler` (Standardliste), `MerchantShopDefaults`.
- **E3** Level-Sperre nur für Sport/SUV/Transporter (`Unlockable`), Limousine/Van frei: Regel steht nirgends zentral.

### F. Tests und Prüfung
- **F1** Keine Tests für: Teile-Validierung, Karosserie-Werte, Spawn-Listen, Preis/Level-Konsistenz, Lang-Schlüssel, Assets.
- **F2** Kein Skript prüft Modelle/Texturen.

### G. Doku und Lizenz
- **G1** Keine Wiki-Seite „Fahrzeug-Modelle“; Karosserien nur beiläufig in `wiki/Items.md`/`FAQ.md`.
- **G2** Der Code hat Herkunftsspuren eines Fremdprojekts (`de.maxhenkel.corelib`, 52 Dateien nutzen die Bibliothek; Namen wie `EntityGenericVehicle`, `Main`, `TileEntity*`). Attribution/Lizenz muss in `LICENSE`/README/`mods.toml` korrekt und aktuell sein, **ich prüfe das, ich ändere nichts Rechtliches ohne dich**.

---

## 3. Namens-Matrix der Karosserien (Ist)

| Spielname | Part-ID (gespeichert!) | Klasse | `translationKey` / Textur | Item (Registry) | Java-Konstante | Preis-Schlüssel | Anzeige im Preis-Screen | API-Typ | Config-Pfad |
|---|---|---|---|---|---|---|---|---|---|
| Limousine | `limousine_chassis` | `PartLimousineChassis` | `wood` · `vehicle_wood_*` (Weiß: `oak`) | `limousine` | `SPAWN_VEHICLE_OAK` | `VEHICLE_OAK` | „Oak (Small)“ | `limousine` | `vehicle.parts.limousine_chassis` |
| Van | `van_chassis` | `PartVanChassis` | `big_wood` · `vehicle_big_wood_*` | `van` | `SPAWN_VEHICLE_BIG_OAK` | `VEHICLE_BIG_OAK` | „Big Oak“ | `van` | `…van_chassis` |
| Sportwagen | `luxus_chassis` | `PartLuxusChassis` | `sport` · `vehicle_sport_*` | `sports_car` | `SPAWN_VEHICLE_WHITE_SPORT` | `VEHICLE_SPORT` | „Sport“ | `sports_car` | `…luxus_chassis` |
| Truck | `truck_chassis` | `PartTruckChassis` | `transporter` · `vehicle_transporter_*` | `truck` | `SPAWN_VEHICLE_WHITE_TRANSPORTER` | `VEHICLE_TRANSPORTER` | „Transporter“ | `truck` | `…truck_chassis` |
| SUV | `offroad_chassis` | `PartOffroadChassis` | `suv` · `vehicle_suv_*` | `suv` | `SPAWN_VEHICLE_WHITE_SUV` | `VEHICLE_SUV` | „SUV“ | `suv` | `…offroad_chassis` |

**Soll:** Pro Karosserie **ein** technischer Name (`limousine`, `van`, `sports_car`, `truck`, `suv`) und aus ihm alles andere abgeleitet. Alte Namen bleiben nur als **Aliase**, wo gespeicherte Daten daran hängen.

---

## 4. Unantastbar (Kompatibilität mit bestehenden Welten)

Diese Werte werden **nicht** umbenannt, höchstens um Aliase ergänzt (Projektregel „keine Rückwärtskompatibilität nötig“ gilt laut `CLAUDE.md`; ich empfehle trotzdem Vorsicht, weil du schon Welten und Konfigs aufgebaut hast):

1. Part-IDs in `PartRegistry` (`limousine_chassis`, `van_chassis`, `luxus_chassis`, `truck_chassis`, `offroad_chassis` …).
2. Registry-Namen der Items (`limousine`, `van`, `sports_car`, `truck`, `suv`, `*_tire`, `internal_vehicle_part`, `wagon_jack`, `fuel_station`, `workshop`).
3. Entity-Typ `schedulemc:vehicle`, NBT-Schlüssel des Fahrzeugs (`PaintColor` usw.).
4. Preis-Schlüssel in der gespeicherten Preis-Config (`VEHICLE_OAK` …) — nur **Anzeige** ändern.
5. Config-Pfade der Server-Config (`vehicle.parts.*`) — nur Java-Feldnamen vereinheitlichen.

Wenn du ausdrücklich **keine** Rücksicht auf alte Welten willst (laut `CLAUDE.md` ist das das Projektprinzip), kann die Umbenennung in Abschnitt 6 Schritt 5 vollständig durchgezogen werden. **Entscheidung G1 in Abschnitt 10.**

---

## 5. Leitregeln für alle Schritte

1. Kleine Commits, je einer pro Schritt, jeder baut und besteht Tests.
2. **Erst Test, dann Umbau** (Verhalten festnageln).
3. Keine Funktionsänderung in Aufräum-Commits (Optik, Werte, Preise bleiben identisch).
4. Syntaxcheck, Guards (`check_hardcoded_text.py`, `check-german-strings.sh`, `quality_guard.sh`, `check-world-paths.sh`), Lang-Parität nach jedem Schritt.
5. `./gradlew build test` bei dir nach jeder Phase (hier läuft Gradle nicht).
6. Nichts löschen, was nicht belegt ungenutzt ist (Code-Suche + Asset-Suche + Lang-Suche, wie beim Tooltip-Aufräumen).

---

## 6. Phasen

### Phase 0 – Sicherheitsnetz (Tests, keine Verhaltensänderung)
1. `BodyRegistryTest`: für jede Karosserie `wheelOffsets.length` = Radzahl, Hitbox ≥ Modell-Bounding-Box, OBJ + MTL + Weiß-Textur + 4 Farbtexturen vorhanden.
2. `VehicleSpawnPartsTest`: Standard-Teileliste jeder Karosserie liefert ein gültiges Fahrzeug (`PartRegistry.isValid`) und ist in allen drei Spawn-Wegen **identisch** (hält die Gleichheit fest, bevor Phase 2 sie zusammenführt).
3. `VehicleLangTest`: für jede Karosserie existieren `item.schedulemc.<id>`, `vehicle_name.<key>`, `vehicle_short_name.<key>`, `vehicle_variant.*` in en **und** de.
4. `VehiclePriceTest`: Preis-Eintrag in `EconomyController`, `ModConfigHandler`, `MerchantShopDefaults` gleich.
5. `NetworkIdTest`: keine doppelten Nachrichten-IDs.

### Phase 1 – Sofort-Korrekturen (klein, sicher)
1. **B8** `NPCVehicleLayer`: richtige Weiß-Textur (`vehicle_wood_oak.png`) bzw. zentrale Texturauflösung.
2. **B2/B4/B5** `MixinConnector`, `Main()`, leeres `onRegisterCommands`, leere `mixins`-Liste, `compatibilityLevel` prüfen und bereinigen (vorher belegen, dass nichts über `mods.toml`/Mixin-Konfiguration geladen wird).
3. **B3** `UniqueBlockPosList` entfernen (nach Gegenprobe).
4. **B7** Orphan-Assets entfernen (nach Gegenprobe über Code, JSON, Lang).
5. **D1** Emoji/Zierzeilen in `VehiclePurchaseHandler` durch übersetzbare, schriftsichere Texte ersetzen.
6. **A6** Lang-Waisen `vehicle_name.sports/.truck/.van/.limousine` und passende `short_name`-Einträge entfernen, **nachdem** Phase 3 die Schlüssel vereinheitlicht hat (vorher nicht!).

### Phase 2 – Doppelten Code zusammenführen (B1, C2)
1. Neue Klasse `VehicleSpawnParts` mit `defaultParts(PartBody body)`; die drei Aufrufer nutzen sie.
2. Sonderregeln in `PartBody`/Subklassen als Methoden statt `instanceof`: `allowsBumper()`, `allowsContainer()`, `supportsSeasonTires()`, `requiredWheelClass()`, `defaultWheelCount()`. Aufrufer in `GuiWorkshop`, `MessageWorkshopCheckout`, `MessageContainerOperation`, `EntityGenericVehicle`, `PartContainer`, `PartTankContainer`, `PartBumper` stellen auf diese Methoden um.
3. Nach diesem Schritt ist eine neue Karosserie ohne Änderung an Aufrufern möglich.

### Phase 3 – Namen vereinheitlichen (A1–A4, E2)
1. Zentrale Klasse `BodyType` (Enum oder Definition aus `PLAN_VEHICLE_BODIES.md`, Phase 1) mit einem technischen Namen pro Karosserie und allen abgeleiteten Namen.
2. Java-Konstanten umbenennen: `SPAWN_VEHICLE_LIMOUSINE`, `…_VAN`, `…_SPORTS_CAR`, `…_TRUCK`, `…_SUV`.
3. Config-Feldnamen vereinheitlichen (`xxxChassisFuelEfficiency`, `…Acceleration`, `…MaxSpeed`, `…InventorySlots`), Config-Pfade bleiben.
4. Preis-Anzeige im Admin-Screen: Alt-Namen („Oak (Small)“ …) durch Spielnamen ersetzen; Schlüssel bleiben (Aliase).
5. Textur-Basisname je Karosserie in `BodyType` ablegen, die Konstruktoren der Karosserien bekommen nur noch den `BodyType`.
6. Preise nur noch aus **einer** Tabelle lesen (`EconomyController` ist die Wahrheit, Shop und Config-Standardliste leiten sich davon ab).

### Phase 4 – Strukturelle Entlastung (C1, C3, C4)
1. `EntityGenericVehicle` (1 220 Z.): Nur auslagern, was schon eine Komponente hat (`Physics`, `Fuel`, `Battery`, `Damage`, `Inventory`): verbleibende Blöcke (Interaktion, Teile-Verwaltung, Sync) in `VehicleInteractionComponent` und `VehiclePartsComponent`.
2. `GuiWorkshop` (1 196 Z.): Tabs/Panels in eigene Klassen (Teile, Lack, Reifen, Container, Warenkorb).
3. `TileEntityFuelStation` (900 Z.): Abrechnung (`FuelBillManager`), Zapfsäulen-Logik, GUI-Sync trennen.
4. `PhysicsComponent` (782 Z.): Reifen-/Straßenhaftung, Lenkung und Antrieb in Hilfsklassen mit Tests.
5. `vehicle/Main` in `VehicleModule` umbenennen und aus `ScheduleMC` aufrufen (ein Registrierungseinstieg), Netzwerk-IDs in einer Enum `VehiclePackets` mit Richtung/Zweck dokumentieren; Lücken bewusst lassen und dokumentieren.
6. Alte Namen `TileEntity*`/`Gui*`/`Container*` auf Forge-1.20-Namen (`*BlockEntity`, `*Screen`, `*Menu`) **nur**, wenn du das willst (Entscheidung G3); reine Umbenennung, großer Diff, keine Funktion.

### Phase 5 – Texte, Daten, Config (D, E)
1. Unlock-Texte (`gui.app.level.unlock.vehicle_*.desc`) in beiden Sprachen richtig formulieren.
2. Level-Sperre für **alle** Karosserien in `Unlockable` oder bewusst „frei“, Regel zentral dokumentieren.
3. Konsistenzprüfung Standardwerte (Code) gegen Server-Config (`ServerConfig`), damit Code-Standardwerte nicht mehr doppelt stehen.
4. `VehicleFactory`-Limit 15 dokumentieren oder konfigurierbar machen.

### Phase 6 – Werkzeuge und Doku (F, G)
1. `scripts/check_vehicle_models.py` (Modell-Prüfung: Maße, Boden bei Z=0, Front +Y, Dreiecke, UV, Texturgrößen, Vorschlag für Radpositionen).
2. Wiki-Seite „Fahrzeuge“ und „Fahrzeug-Modelle hinzufügen“, `docs/ARCHITECTURE.md` aktualisieren, `CHANGELOG`, `TODO_USER_VERIFICATION` (Abschnitt Fahrzeuge).
3. `CLAUDE.md`: Regeln „Part-IDs nie ändern“, „Neue Karosserien nur über `BodyType`“.
4. Lizenz-/Attributions-Check (G2): Liste der verwendeten Fremd-Bibliothek und ihrer Lizenz, Prüfung von `LICENSE`, README, `mods.toml`; Ergebnis als Bericht an dich, **keine** rechtlichen Änderungen ohne deine Freigabe.

---

## 7. Prüfung nach jeder Phase

1. Syntaxcheck, Guards, Lang-Parität, Unit-Tests.
2. Spielstart ohne Fehler im Log.
3. Alle 5 Karosserien × 5 Farben spawnen, fahren, tanken, Inventar, Werkstatt (Teile, Lack, Reifen, Container, Checkout), Händler-Kauf, Abschleppdienst, Speichern/Laden, Neustart.
4. Mehrspieler und dedizierter Server (Netzwerk, Sync, Spawn-Punkte).
5. NPC-Fahrzeuge sichtbar mit Textur.

---

## 8. Risiken

| Risiko | Gegenmaßnahme |
|---|---|
| Umbenennung bricht gespeicherte Fahrzeuge | Part-IDs/Registry-Namen unverändert, Aliase, Test, der alle IDs gegen eine eingefrorene Liste prüft |
| Netzwerk-Umbau desynchronisiert Client/Server | IDs unverändert, Test auf Duplikate, Mehrspieler-Prüfung |
| Große Datei-Aufteilung ändert Verhalten | zuerst Tests, nur verschieben, nie gleichzeitig ändern |
| Mixin-Aufräumen deaktiviert Funktion | vorher Wirkung der beiden Mixins im Spiel prüfen |
| Asset gelöscht, das dynamisch geladen wird | Suche auch nach zusammengesetzten Namen (Farb-Suffix etc.), bevor etwas gelöscht wird |

---

## 9. Reihenfolge und Aufwand (grobe Einschätzung)

| Phase | Inhalt | Aufwand | Verhaltensänderung |
|---|---|---|---|
| 0 | Tests | klein | keine |
| 1 | Sofort-Korrekturen | klein | NPC-Textur sichtbar korrekt |
| 2 | Doppelcode, Sonderregeln | mittel | keine |
| 3 | Namen vereinheitlichen | mittel | keine (nur Anzeige in Admin-Screen) |
| 4 | God-Klassen, Main, Pakete | groß | keine |
| 5 | Texte, Daten, Config | klein–mittel | Unlock-Texte |
| 6 | Werkzeuge, Doku | mittel | keine |

Empfehlung: Phase 0–3 und 5–6 zuerst (große Wirkung, geringes Risiko), Phase 4 zuletzt und nur Teile davon.

---

## 10. Entscheidungen, die ich von dir brauche

| # | Frage | Empfehlung |
|---|---|---|
| G1 | Namen auch in **gespeicherten** Daten umbenennen (Part-IDs, Preis-Schlüssel) oder Aliase? `CLAUDE.md` sagt „keine Rückwärtskompatibilität nötig“ | Aliase für Part-IDs und Registry-Namen behalten (kostet fast nichts), Rest frei umbenennen |
| G2 | `vehicle/Main` in `VehicleModule` umbenennen und aus `ScheduleMC` starten? | Ja, in Phase 4 |
| G3 | `TileEntity*`/`Gui*`/`Container*` auf `BlockEntity`/`Screen`/`Menu` umbenennen? | Ja, aber ganz am Ende, reine Umbenennung |
| G4 | Mixins (`GuiMixin`, `SoundOptionsScreenMixin`) behalten? | Erst im Spiel prüfen, was sie tun |
| G5 | Level-Regel für Limousine und Van? | Frei lassen (Einstiegsfahrzeuge) |
| G6 | Lizenz-Check (Fremd-Bibliothek) | Ja, nur als Bericht |

---

## 11. Was ich **nicht** anfasse

- Fahrphysik, Werte, Preise, Optik (außer dem NPC-Texturfehler).
- Gespeicherte Daten und Welt-Formate.
- Alles außerhalb von `vehicle/` und den damit verbundenen Config-/Lang-/Asset-Dateien.

---

## 12. Vorlage für ein Projekt-weites Aufräumen

Falls du das ganze Projekt meinst, gehe ich jedes System (Wirtschaft, NPCs, Gangs, Produktion, Karte, Locks, …) mit demselben Raster durch und liefere pro System eine eigene Fundliste:
1. Zahlen (Dateien, Zeilen, Tests), größte Dateien.
2. Naming-Matrix (wo heißt dasselbe unterschiedlich).
3. Doppelter/toter Code (Suche + Gegenprobe), verwaiste Assets und Lang-Schlüssel.
4. Struktur (God-Klassen, verstreute Sonderregeln, doppelte Registrierungen).
5. Texte/Sprache (Guards laufen bereits).
6. Tests und Doku.
7. Phasenplan mit Risiko und Aufwand, wie oben.
