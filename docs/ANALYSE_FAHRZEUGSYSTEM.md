# Analyse des gesamten Fahrzeugsystems (Fahrzeuge, Händler/Markt, Modelle, Texturen, Code)

> **Hinweis (2026-12-11):** Die Mixin-Klassen, `MixinConnector`, `schedulemc.mixins.json` und die Mixin-Gradle-Abhängigkeiten wurden entfernt. Aussagen zu Mixins in diesem Dokument sind historisch.

Stand: 2026-12-08 · **Nur Analyse, es wurde nichts am Spiel geändert.**
Die Vorgängerpläne (`PLAN_VEHICLE_*.md`) waren Aufräumpläne. Dieses Dokument ist die **Bestandsaufnahme dahinter**: Was gibt es wirklich, wie sieht es aus, wie hängt es zusammen, wo ist es kaputt, schwach oder unfertig. Erst auf dieser Grundlage lässt sich sinnvoll planen.

---

## 0. Methode und Grenzen (damit du weißt, wie belastbar das ist)

| Was | Wie geprüft |
|---|---|
| **Alle 5 Karosserien + alle Fahrzeugteil-Modelle** (11 OBJ-Dateien) | automatisch ausgelesen (Punkte, UVs, Flächen, Maße, Material) **und** mit einem selbst gebauten Renderer zusammengesetzt und angesehen (Bilder in `docs/vehicle-analysis/`) |
| **Alle Fahrzeug-Texturen** (25 Karosserie-PNGs, 7 Rad-, 2 Stoßstangen-, 2 Container-, 22 Item-/Block-/GUI-Dateien) | Größe, Farbanzahl, Transparenz, Layout-Vergleich der Farbvarianten, Ansicht |
| **Code** (114 Java-Dateien, ~16 000 Zeilen im Paket `vehicle/`, dazu die Verbindungsstellen in `npc/`, `economy/`, `config/`, `level/`, `api/`) | Teile, Registrierung, Spawn, Händler-Kauf, Werkstatt, Tankstelle, Physik-Formeln, Konfiguration, Netzwerk, Sounds, Lang, Tests: **gelesen**. Die sehr großen Klassen (`EntityGenericVehicle` 1 220 Z., `GuiWorkshop` 1 196 Z., `TileEntityFuelStation` 900 Z., `PhysicsComponent` 782 Z.) habe ich **an den relevanten Stellen** gelesen, **nicht Zeile für Zeile** |
| **Spielverhalten** | **nicht** im Spiel geprüft (Gradle/Minecraft laufen hier nicht). Aussagen darüber sind als **„belegt (Code)“** oder **„vermutet, im Spiel prüfen“** gekennzeichnet |

Die Renderer-Skripte liegen in `scripts/vehicle_analysis/` und können jederzeit wieder laufen.

---

## 1. Die wichtigsten Ergebnisse (nach Wirkung sortiert)

### Kritisch (das Feature funktioniert so nicht wie gedacht)

| # | Fund | Beleg |
|---|---|---|
| K1 | **Der Autohändler verkauft standardmäßig nichts.** Alle 5 Fahrzeuge stehen mit Lagerbestand **0** und „nicht unbegrenzt“ im Shop (`MerchantShopDefaults.setupCarDealerShop`). Kauf geht nur, wenn ein Warehouse die Fahrzeug-Items vorrätig hat. **Es gibt kein Rezept und keine andere Möglichkeit, diese Items herzustellen** (`data/` enthält keine Rezepte). Außer über den Creative-Tab bekommt man sie nicht | belegt: `NPCData.canSellItemFromWarehouse`, `data/`-Ordner, `ModCreativeTabs` |
| K2 | **Die Level-Sperren für Fahrzeuge greifen nirgends.** `Unlockable.VEHICLE_SUV` (22), `VEHICLE_TRANSPORTER` (22), `VEHICLE_SPORT` (25) werden nur in der Level-App angezeigt. Der Händler prüft `requiredLevel` der Shop-Einträge, und die Fahrzeug-Einträge haben **0**. Niemand ruft `ProducerLevel.isUnlocked(…VEHICLE_*)` auf | belegt (Code-Suche) |
| K3 | **Weiße NPC-Fahrzeuge haben vermutlich eine fehlende Textur.** `NPCVehicleLayer` lädt `vehicle_wood_white.png`, die Datei heißt `vehicle_wood_oak.png`. 20 % aller NPCs haben ein Auto, die Standardfarbe ist 0 (Weiß); nur die Polizei (Blau) ist sicher | belegt (Dateien), Auswirkung im Spiel prüfen |
| K4 | **Die Reifen-Auswahl in der Werkstatt ist für Truck und SUV vermutlich vertauscht** (Truck bekommt große, SUV kleine Reifen angeboten; die Karosserien lassen aber das Gegenteil zu) | belegt (Code), im Spiel prüfen |
| K5 | **Die Mixin-Konfiguration wird vermutlich nie geladen** (nicht in `mods.toml`, nicht im Jar-Manifest). Dann wirken XP-Leisten-Ausblendung im Fahrzeug und der Sound-Regler „Fahrzeuge“ nicht | belegt (Konfiguration), im Spiel prüfen |

### Hoch (sichtbar schwach oder unfertig)

| # | Fund |
|---|---|
| H1 | **5 von 7 Reifen-Texturen sind Platzhalter** in grellen Testfarben (Sport = Magenta, Premium = Cyan, All-Terrain = Gelb, Heavy-Duty = Orange, Winter = einfarbig Hellblau). Dasselbe bei den Item-Icons: Sport-, Premium-, Heavy-Duty-Reifen = einfarbig dunkelgrau, Winterreifen = einfarbig hellblau, Wagenheber = einfarbig grau |
| H2 | **Fahrzeug-Item-Icons sind einfarbige Silhouetten** (Limousine/Van: **eine** Farbe; Limousine, SUV und Truck sehen fast gleich aus) |
| H3 | **Alle Fahrzeug-Texturen sind flache Farbflächen ohne Details** (Limousine/Van: 5 Farben insgesamt, keine Lichter, Türgriffe, Kühlergrill, Felgen am Modell). Lackfarben sind **reine Primärfarben** (Rot = 255/0/0, Blau = 4/0/255, Schwarz = 0/0/0) und verlieren die feinen Grauschattierungen der Weiß-Textur |
| H4 | **Alle Modelle sind sehr einfache Klötzchen** (32 bis 106 Punkte, 56 bis 180 Dreiecke). Keine Radkästen, keine Scheinwerfer als Geometrie, keine Spiegel, keine Türen. Der SUV hat **offene Seiten** (keine Türwände) |
| H5 | **NPC-Fahrzeuge sehen alle gleich aus** (immer Limousine, nur Farbe wählbar) |
| H6 | **Tankstellen-Preisanzeige ist 100× falsch** (zeigt „10,00 € pro 10 mB“, abgerechnet werden 0,10 €). Dazu feste deutsche Wörter („Tag“/„Nacht“) und Emoji „⛽“ im Chat |
| H7 | **Tankgröße-Namen passen nicht zur Größe:** Teile heißen `tank_15l`/`30l`/`50l`, die Kapazität ist 5,5/7,5/10 Liter |
| H8 | **Zwei Fahrzeug-Config-Tags zeigen ins Leere:** Die Config erwartet `#vehicle:fuel_station` und `#vehicle:drivable_blocks`, das Projekt liefert nur `schedulemc:fuel_station`. `vehicle:drivable_blocks` gibt es gar nicht (Straßen-Bonus wirkt nur auf Luft, Standardwerte aber auf 1,0, daher ohne Folge) |

### Mittel / Niedrig (Ordnung und Wartung)

M1 Namens-Chaos (9 Ebenen je Karosserie) · M2 Teileliste 3× kopiert · M3 14 Sonderfälle per `instanceof`/Namens-Text · M4 504 Zeilen tote Netzwerk-Nachrichten · M5 tote Klassen/Assets · M6 Preis nur als Zahl an 3 Orten · M7 keine Tests für Karosserien/Teile · M8 Preis/Leistung der Fahrzeuge unausgewogen (Abschnitt 7) · M9 kein Wiederverkauf, kein Fahrzeuglimit pro Spieler (Abschnitt 6).

---

## 2. Die Modelle

### 2.1 Karosserien

Alle fünf: **eine** Mesh-Gruppe, nur Dreiecke, UVs und Normalen vorhanden, keine kaputten Indizes, keine degenerierten Flächen. Maße in Blöcken (Breite × Länge × Höhe), Vorderseite = +Y im OBJ.

| Karosserie | Datei | Punkte / Dreiecke | UV-Punkte | Maße | Oberfläche | Besonderheit |
|---|---|---|---|---|---|---|
| **Limousine** | `wood_body.obj` | 32 / 56 | 104 | 1,13 × 1,75 × 1,31 | 18,9 | zwei Quader (Haube + Kabine), Fenster vorn/hinten/seitlich |
| **Van** | `wood_body_big.obj` | 32 / 56 | 104 | 1,50 × 2,19 × 1,31 | 28,0 | **gleiche Geometrie wie Limousine**, nur größer; zwei Seitenfenster je Seite |
| **Sportwagen** | `sport_body.obj` | 52 / 96 | 128 | 1,13 × 1,88 × 1,06 | 14,1 | **offener Roadster** mit freistehender Frontscheibe (eine senkrechte Glasfläche) |
| **Truck** | `transporter_body.obj` | 84 / 178 | 242 | 1,75 × 2,38 × 1,25 | 37,0 | Fahrerhaus vorn, **offene Pritsche** mit Seitenwänden, 3 Achsen, „H“-Logo an der Front |
| **SUV** | `suv_body.obj` | 106 / 180 | 321 | 1,25 × 2,00 × 1,13 | 19,0 | **offene Seiten** (Jeep-Stil), Windschutzscheibe, **Reserverad am Heck als Teil des Modells**, 2 Materialien |

Bilder: `docs/vehicle-analysis/limousine_views.png`, `van_views.png`, `sports_car_views.png`, `truck_views.png`, `suv_views.png` (je 6 Ansichten: vorn/hinten Schräg, Seite, Front, Heck, Draufsicht) und `suv_sides.png` (beide Seiten des SUV).

Beobachtungen aus den Bildern:
1. **Limousine und Van sind dasselbe Modell** in zwei Größen (gleiche 32 Punkte). Auch Fenster sind nur aufgeklebte Flächen.
2. Alle Fahrzeuge sehen „Spielzeugauto“ aus: **kein Radkasten**, die Räder sind flache Scheiben außen an der Seite (Raddicke nur 0,06 Block), ragen aber exakt bündig an die Karosserie.
3. **Die Hitbox** (`width`/`height` in den Klassen) ist größer als das Modell (Limousine 1,3 × 1,6 gegen Modell 1,13 × 1,56), also Fahrzeuge bleiben an Kanten ein Stück vor dem Modell hängen. Das ist beabsichtigt (Räder), aber nirgends begründet.
4. **Kein Fahrzeug hat sichtbare Scheinwerfer, Rücklichter, Spiegel, Türgriffe, Auspuff**. Die Stoßstange ist ein getrenntes Teil (`wood_bumper.obj`, 8 Punkte).

### 2.2 Teilemodelle

| Datei | Punkte / Dreiecke | Maße | Verwendung |
|---|---|---|---|
| `wheel.obj` | 40 / 60 | 0,06 × 0,5 × 0,5 | kleine Räder (Limousine, Van, Sportwagen, Truck) |
| `big_wheel.obj` | 56 / 84 | 0,13 × 0,63 × 0,63 | große Räder (SUV, nur Gelände-Reifen) |
| `wood_bumper.obj` | 8 / 12 | 1,0 × 0,06 × 0,13 | Stoßstange vorn (nur Limousine, Van, SUV) |
| `license_plate.obj` | 8 / 12 | 0,06 × 0,63 × 0,25 | Kennzeichen-Halter |
| `container.obj` | 8 / 12 | 1,25 × 0,94 × 0,75 | Fracht-Container (nur Truck) |
| `tank_container.obj` | 28 / 44 | 0,88 × 1,0 × 0,94 | Flüssigkeits-Tank (nur Truck) |

Die Räder sind in **Spielkoordinaten** gebaut, die Karosserie in **Blender-Koordinaten** (Z oben, wird in der Klasse um −90° gedreht). Das ist die Erklärung für viele Vorzeichen-Verwirrungen und gehört in die Modell-Anleitung.

### 2.3 Wie Teile am Fahrzeug sitzen (aus dem Code, im Bild geprüft)

| Teil | Position | Wo definiert |
|---|---|---|
| Rad | `wheelOffsets` (4 oder 6 je Karosserie), Vorderachse = kleinster Z-Wert | `Part…Chassis` |
| Stoßstange | `bumperOffset` (nur vorn) | `PartChassisBase` |
| Kennzeichen | `numberPlateOffset` (hinten) | `PartBody` |
| Sitze | `playerOffsets` (1 oder 2) | `PartBody` |
| Container | über `PartContainer`/`PartTankContainer`, nur Truck | Klassen |

---

## 3. Die Texturen

### 3.1 Karosserie-Texturen (25 Dateien)

| Karosserie | Weiß-Datei | Größe | genutzte Fläche | Farben im Bild | Bemerkung |
|---|---|---|---|---|---|
| Limousine | `vehicle_wood_oak.png` | 64×128 | 53 % | **5** | eine Fläche (232/231/231) + Fensterfarben |
| Van | `vehicle_big_wood_oak.png` | 128×128 | 38 % | **5** | wie oben |
| Sportwagen | `vehicle_sport_white.png` | 128×128 | 22 % | 9 | |
| Truck | `vehicle_transporter_white.png` | 128×256 | 28 % | 14 | enthält das „H“-Logo |
| SUV | `vehicle_suv_white.png` | 64×64 | 70 % | 25 | enthält das Reserverad |

Farbvarianten (Schwarz/Rot/Blau/Gelb):
- **Layout stimmt überall zu 100 % mit Weiß überein** (gleiche Transparenz-Maske). Das ist gut: Man kann jede Variante austauschen.
- **Aber** sie sind flache Einheitsfarben: Schwarz (0/0/0), Rot (255/0/0), Blau (4/0/255 bzw. 26/0/255 je nach Fahrzeug, also **nicht einheitlich**), Gelb (255/247/0). Die subtilen Grautöne der Weiß-Texturen (207/208/213/214) gehen verloren (Sportwagen-Schwarz hat 4 Farben statt 9).
- Es gibt **keine** weitere Lackfarbe (Grau, Grün, Orange, Silber …).
- Weiß heißt bei Limousine/Van `oak` (Holz-Altlast), bei den anderen `white`.

Bild: `docs/vehicle-analysis/body_textures.png` (die fünf Weiß-Texturen mit Layout) und `colors.png` (5 Fahrzeuge × 5 Farben).

Die Texturen sind **große leere Atlanten** mit wenigen Rechtecken (Bild zeigt es): Der meiste Platz bleibt ungenutzt. Das ist kein Fehler, aber es zeigt, dass die Modelle nie ausgemalt wurden.

### 3.2 Rad- und Stoßstangen-Texturen

| Datei | Größe | Inhalt | Bewertung |
|---|---|---|---|
| `wheel.png` | 8×8 | echte Pixel-Felge (11 Farben) | in Ordnung |
| `big_wheel.png` | 10×10 | echte Pixel-Felge (15 Farben) | in Ordnung |
| `sport_wheel.png` | 16×16 | **Magenta + Schwarz** | Platzhalter |
| `premium_wheel.png` | 16×16 | **Cyan + Schwarz** | Platzhalter |
| `winter_wheel.png` | 16×16 | **einfarbig Hellblau** | Platzhalter |
| `allterrain_wheel.png` | 16×16 | **Gelb + Schwarz** | Platzhalter |
| `heavyduty_wheel.png` | 16×16 | **Orange + Schwarz** | Platzhalter |
| `fender_chrome.png` | 16×16 | Grau + Schwarz | Platzhalter |
| `fender_sport.png` | 16×16 | Rot + Schwarz | Platzhalter |
| (Stoßstange Basis) | Vanilla `oak_planks` | Holzbrett | Holz-Altlast |
| `container_white.png` | 128×256 | Container | prüfen |
| `tank_container_white.png` | 64×64 | Tank | prüfen |

Bild: `part_textures.png`. Die Stoßstangen-Textur-Größen und die Magenta/Cyan/Gelb/Orange-Farben sind eindeutig **Debug-Farben**.

### 3.3 Item-Icons (16×16, außer wo angegeben)

| Item | Befund |
|---|---|
| `limousine`, `van` | **eine** Farbe (208/214/215): reine Silhouette |
| `sports_car`, `suv`, `truck` | 4 bis 6 fast gleiche Grautöne, kaum unterscheidbar (Bild `items.png`) |
| `standard_tire`, `offroad_tire` | echte Pixel-Reifen |
| `allterrain_tire` | **32×32** (alle anderen 16×16, inkonsistent), 216 Farben |
| `sport_tire`, `premium_tire`, `heavyduty_tire` | **einfarbig dunkelgrau (64/64/64)**: Platzhalter |
| `winter_tire` | **einfarbig hellblau**: Platzhalter |
| `wagon_jack` | **einfarbig grau**: Platzhalter |
| `starter_battery`, `diesel_canister` | echte Icons (Kanister 32×32) |
| `internal_vehicle_part` | interne Hilfsitem-Textur (nicht für Spieler gedacht) |

### 3.4 GUI- und Block-Texturen

`gui_vehicle.png`, `gui_workshop.png`, `gui_fuel_station.png`, `towing_invoice.png` je 256×256; Tankstelle: 7 Texturen (`fuel_station*`), Werkstatt: `workshop.png`; Diesel: `diesel_still/flowing.png` (animiert, mit `.mcmeta`). Nicht verwendet: `gui_generator.png`.

### 3.5 Sounds (26 Ereignisse, alle vorhanden)

Motor (normal/Performance/Performance 2, je start/starting/idle/high/stop/fail = 18 Dateien), `vehicle_horn/crash/lock/unlock`, Tankstelle (`fuel_station`, 3 Tankwart-Ansagen), `generator`, `ratchet_1…3`. Jedes registrierte Fahrzeug-Sound-Ereignis hat eine Datei, jede Datei wird verwendet. **Auffälligkeit:** Der Code nennt die Motor-Klassen intern `SPORT_ENGINE_*`/`TRUCK_ENGINE_*`, die Dateien heißen `performance_motor_*`/`performance_2_motor_*` (Namens-Unterschied, funktioniert).

---

## 4. Das Teile-System (alle Teile)

Fahrzeug = Liste von Teil-Items (max. 15 Plätze, `VehicleFactory`).

| Gruppe | Teile (Part-ID) | Werte |
|---|---|---|
| **Karosserie** (genau 1) | `limousine_chassis`, `van_chassis`, `luxus_chassis`, `truck_chassis`, `offroad_chassis` | Abschnitt 1 + 7 |
| **Motor** (genau 1) | `normal_motor`, `performance_motor`, `performance_2_motor` | max. Tempo 0,55 / 0,65 / 0,75; Beschleunigung 0,030 / 0,035 / 0,040; Verbrauch 5,5 / 7,0 / 8,5 l pro 10 km; Effizienz 0,5 / 0,25 / 0,15 |
| **Reifen** (so viele wie Räder) | klein: `standard_tire`, `sport_tire`, `premium_tire`, `winter_tire`; groß: `offroad_tire`, `allterrain_tire`, `heavyduty_tire` | Gummi-/Haftung (rotation 105–140, Stufenhöhe 0,5–1,4), Jahreszeit (Sommer/Winter/Ganzjahr) |
| **Tank** (genau 1) | `tank_15l`, `tank_30l`, `tank_50l` | **5,5 / 7,5 / 10 Liter** (Namen passen nicht, H7) |
| **Stoßstange** (max. 1) | `fender_basic`, `fender_chrome`, `fender_sport` | nur Optik + Werkstatt-Upgrade (250/500 €) |
| **Module** | `cargo_module` (12 Slots, nur Truck), `fluid_module` (100 000 mB, nur Truck), `license_sign_mount` (Halter) | Container-Einbau 7 500 € |
| **Kennzeichen** | Text-Item (aus `VehicleOwnershipTracker`: `XXX-NNN`) | |

Zusätzliche Fahrzeug-Items: `wagon_jack` (Reifenwechsel-GUI), Reparatur-Set (Standard 5 Einheiten), Diesel-Kanister (1 000 mB), Starter-Batterie, Spawn-Werkzeug, Tankstelle, Werkstatt, Diesel-Eimer/Flüssigkeit.

---

## 5. Der Code (Überblick, Aufgabenverteilung)

114 Dateien, 15 995 Zeilen.

| Paket | Dateien | Aufgabe |
|---|---|---|
| `entity/vehicle/base` | 2 | `EntityGenericVehicle` (1 220 Z., Fahrzeug-Entity), `EntityVehicleBase` |
| `entity/vehicle/components` | 7 | Physik (782 Z.), Inventar, Batterie, Schaden, Kraftstoff, Temperatur … |
| `entity/vehicle/parts` | 25 | alle Teile + `PartRegistry` (Abschnitt 4) |
| `entity/model`, `entity/vehicle/VehicleFactory` | 2 | Rendering per OBJ (`GenericVehicleModel`), Fahrzeug-Erzeugung aus Teile-Liste |
| `net` | 17 | 15 Netzwerk-Nachrichten (IDs 0–21, Lücken 5, 7, 8, 9, 11, 12, 15), 2 davon tot |
| `gui` | 13 | Fahrzeug-GUI, Inventar, Werkstatt (1 196 Z.), Tankstelle, Reifenwechsel |
| `items` | 11 | Spawn-Item, Teile-Item, Reifen, Wagenheber, Kanister, Batterie … |
| `blocks` | 10 | Tankstelle, Werkstatt, Block-Entities, Renderer |
| `events` | 6 | Tasten, Rendering, Sound, Sitzungs-Events |
| `fuel` | 2 | Tankrechnungen (`FuelBillManager`), Tankstellen-Register |
| `vehicle` | 3 | Kauf (`VehiclePurchaseHandler`), Spawn-Punkte (`VehicleSpawnRegistry`), Besitz-Zähler |
| `sounds` | 7 | Sound-Ereignisse |
| `mixins` | 2 | `GuiMixin` (XP-Leiste), `SoundOptionsScreenMixin` (Sound-Regler) |
| Außerhalb von `vehicle/` | | `npc/driving` (NPC-Fahrzeuge), `towing/` (Abschleppdienst), `economy/` (Preise, Rechnungen), `api/impl/VehicleAPIImpl` (Spawn für Fremdmods), `level/Unlockable` |

Vollständige Dateiliste mit Zeilenzahl: **Anhang A**.

Tests: 5 Dateien (`VehicleOwnershipTrackerTest`, `VehicleOilTest`, `TireTypeTest`, `FuelBillManagerTest`, `VehicleConstantsTest`). **Keine Tests** für Karosserien, Teile, Spawn, Händler-Kauf, Werkstatt, Netzwerk.

Texte: 181 statische Lang-Schlüssel im Fahrzeugcode, alle in Englisch und Deutsch vorhanden (außer den beiden Vanilla-Schlüsseln der Sound-Mixin). 341 fahrzeugbezogene Einträge in den Sprachdateien. Feste Texte im Code: wenige Reste (Tankstelle: „Tag“/„Nacht“, „ID: “, Emoji „⛽“; Händlerkauf: Emoji „🚗“).

---

## 6. Der Fahrzeugmarkt (Händler, Kauf, Besitz, Service)

### 6.1 Ablauf eines Kaufs (Code)

1. Spieler öffnet den Shop des **Autohändler-NPC** (`MerchantCategory.CAR_DEALER`).
2. `PurchaseItemPacket` (Server) prüft: Item-Index, Stückzahl (max. 10 000), **Level** (nur wenn der Shop-Eintrag eines hat, bei Fahrzeugen **nicht**, K2), berechnet den **Preis serverseitig** (dynamischer Marktpreis × persönlicher Faktor × Beziehung × Persönlichkeit), prüft **Lagerbestand** (K1).
3. `VehiclePurchaseHandler.purchaseVehicle`: Abstand zum Händler max. 10 Blöcke (nur wenn Spawn-Punkte registriert sind), Guthaben prüfen, Geld abbuchen, **freien Spawn-Punkt** suchen (sonst Geld zurück), Fahrzeug spawnen, Besitzer/UUID setzen, Spawn-Punkt belegen, Kennzeichen `XXX-NNN` vergeben.
4. Händler-Lager wird um 1 Stück reduziert, Umsatz geht ans Shop-Konto.

Sicherheit: Der Preis kommt **nicht** vom Client, gut. Bei Stückzahl > 1 würde man mehrfach bezahlen, bekommt aber **nur ein** Fahrzeug (Client sendet vermutlich immer 1; prüfen).

### 6.2 Preise (heute)

| Fahrzeug | Händlerpreis | Preis-Schlüssel | Level-Eintrag (wirkungslos, K2) |
|---|---|---|---|
| Limousine | 5 000 | `VEHICLE_OAK` | – |
| Van | 7 500 | `VEHICLE_BIG_OAK` | – |
| SUV | 10 000 | `VEHICLE_SUV` | 22 |
| Truck | 12 000 | `VEHICLE_TRANSPORTER` | 22 |
| Sportwagen | 15 000 | `VEHICLE_SPORT` | 25 |

Preise stehen an **drei** Stellen (`EconomyController`, `ModConfigHandler`-Standardliste, `MerchantShopDefaults`).

### 6.3 Was es **nicht** gibt (belegt durch Code-Suche)

- **Kein Wiederverkauf / Verschrotten / Inzahlungnahme** von Fahrzeugen.
- **Kein Fahrzeuglimit pro Spieler** und keine Versicherung/Steuer/Zulassungsgebühr.
- **Keine Fahrzeug-Rezepte** (weder Fahrzeuge noch Reifen, Motoren, Tanks, Wagenheber): alles nur über Creative-Tab/Admin/Werkstatt-Kauf.
- Das **Kennzeichen** ist nur Text, es gibt keine Zulassung.

### 6.4 Service rund ums Fahrzeug

| Dienst | Werte (Standard) |
|---|---|
| Werkstatt | Inspektion 25 €, Reparatur 2 €/%, Batterie 0,5 €/%, Ölwechsel 15 €, Motor 500 € (Stufe 2) / 1 000 € (Stufe 3), Tank 200 / 400 €, Reifen 150 €, Lack 100 €, Stoßstange 250 / 500 €, Container-Einbau 7 500 € |
| Tankstelle | morgens 10, abends 5 pro 10 mB, **tatsächlich** 0,1 bzw. 0,05 € je 10 mB (also 10 € bzw. 5 € je Liter), Abrechnung per Rechnung (`FuelBillManager`), Tankwart-Sprüche |
| Abschleppdienst | Grundgebühr 100 €, 0,5 €/Block, Schadensminderung 10 %, Mitgliedschaft Bronze 50 € (33 %) / Silber 150 € (66 %) / Gold 300 € (100 %) alle 7 Tage |
| Alterung | Kilometerstufen 250 k/500 k/750 k/1 M Blöcke mit maximaler Gesundheit 100/75/50/25 % |
| Reifen-Jahreszeit | richtig 1,0 · falsch 0,5 · Ganzjahr 0,85 |
| NPC-Fahrzeuge | 20 % der NPCs, Polizei immer (Blau), alle als Limousine gerendert |
| Spawn-Punkte | `vehicle_spawns.json` je Welt, zugeordnet pro Händler-UUID |

---

## 7. Spielwerte und Balance (rechnerisch)

Höchsttempo = Motor × Karosserie, in Blöcken pro Sekunde (×20):

| | Normal-Motor | Performance | Performance 2 |
|---|---|---|---|
| Limousine (5 000 €) | 9,9 | 11,7 | 13,5 |
| Van (7 500 €) | 9,4 | 11,1 | 12,8 |
| SUV (10 000 €) | **7,7** | 9,1 | 10,5 |
| Truck (12 000 €) | **8,4** | 9,9 | 11,5 |
| Sportwagen (15 000 €) | 11,0 | 13,0 | 15,0 |

Erkenntnisse:
1. **Das teuerste Fahrzeug (Sportwagen, +10 000 € gegenüber der Limousine) ist nur 11 % schneller.** Ein Motor-Upgrade auf Stufe 3 kostet 1 500 € und bringt +36 %. Kein Fahrzeug ist „sein Geld wert“ über das Tempo.
2. **SUV und Truck sind langsamer als die billigste Limousine** und kosten 2 bis 2,4× so viel; ihre Vorteile (Slots, Container, Gelände) greifen kaum, weil Gelände/Straße standardmäßig nicht unterschieden werden (H8).
3. Spritkosten sind im Vergleich zu den Fahrzeugpreisen **marginal** (Tank voll ≈ 55 € bei 5,5 l): Treibstoff ist kein Spielelement.
4. Die Werkstatt-Preise (100 bis 1 500 €) sind niedrig gegen Fahrzeugpreise; Container (7 500 €) liegt auf Limousinen-Niveau.

---

## 8. Alle Funde im Detail (belegt, mit Fundort)

| # | Fund | Fundort | Typ |
|---|---|---|---|
| 1 | Händler: Bestand 0, nicht unbegrenzt | `npc/data/MerchantShopDefaults.java:159-163`, `NPCData.canSellItemFromWarehouse` | Fehler |
| 2 | Level-Sperre unwirksam | `level/Unlockable.java:107-111`, `PurchaseItemPacket:~137`, Shop-Einträge `requiredLevel = 0` | Fehler |
| 3 | NPC-Textur fehlt (Weiß) | `npc/client/renderer/NPCVehicleLayer.java:30-34` | Fehler |
| 4 | Reifensatz nach Namens-Text (`contains("transporter")`) | `GuiWorkshop:1054,1127`, `MessageWorkshopCheckout:315`, `MessageWorkshopUpgrade:282` | Fehler |
| 5 | Mixin nicht angemeldet | `schedulemc.mixins.json`, `mods.toml`, `build.gradle` | Fehler |
| 6 | Tankstellen-Anzeige 100× | `TileEntityFuelStation:297` gegen `:340` | Fehler |
| 7 | Config-Tags im falschen Namensraum | `ServerConfig:139,160` gegen `data/schedulemc/tags` | Fehler |
| 8 | Tote Nachrichten `MessageWorkshopPayment`/`Upgrade` (504 Z.) | `vehicle/Main.java` (nur Registrierung) | tot |
| 9 | `MixinConnector` zeigt auf nicht vorhandene Datei | `vehicle/MixinConnector.java` | tot |
| 10 | `UniqueBlockPosList` ungenutzt | `vehicle/util/` | tot |
| 11 | Verwaiste Assets: `bio_diesel.json`, `worker_spawn_egg_model.json`, `path_staff*.json`, `gui_generator.png` | `models/item`, `textures/gui` | tot |
| 12 | Tank-Teilenamen `15l/30l/50l` vs. 5,5/7,5/10 l | `PartRegistry`, `ServerConfig:162-164` | Namen |
| 13 | Namens-Chaos (9 Ebenen) | siehe `PLAN_VEHICLE_NAMING_DUPLICATES_DEADCODE.md` | Wartung |
| 14 | Standard-Teileliste 3× | `ItemSpawnVehicle`, `VehiclePurchaseHandler`, `VehicleAPIImpl` | Wartung |
| 15 | `getMotorByLevel/Tank/Tire/Fender` doppelt | `MessageWorkshopCheckout`, `MessageWorkshopUpgrade` | Wartung |
| 16 | Wegen Namens-Text in `PartBody` geprüft: Reifenpassung nur in `PartOffroadChassis.canFitWheel` | `PartBody`, `PartTireBase.validate` | Design |
| 17 | `ItemCategory.VEHICLE` Anzeigename „Fahrzeug“ fest deutsch im Code | `economy/ItemCategory.java:54-55` | Sprache |
| 18 | Tankstelle: „Tag“/„Nacht“, „ID: “, Emoji | `TileEntityFuelStation:285,290` | Sprache |
| 19 | Händlerkauf: Emoji „🚗“ und Zierzeilen als `literal` | `VehiclePurchaseHandler` | Sprache/Schrift |
| 20 | `allterrain_tire.png` 32×32 statt 16×16 | `textures/item` | Konsistenz |
| 21 | Blau uneinheitlich (4/0/255, 26/0/255, 15/0/255, 0/8/255) | Farbtexturen | Optik |
| 22 | Stoßstange nutzt Vanilla-`oak_planks` | `PartRegistry` | Optik |

---

## 9. Was daraus für die weitere Planung folgt

Die Vorgängerpläne hatten den Schwerpunkt bei Namen und Duplikaten. Nach dieser Analyse sind das **Wartungsthemen**. Die **Spielfunktion** hängt an anderem:

1. **Markt wiederherstellen (K1, K2):** Händler muss Fahrzeuge unbegrenzt oder planvoll liefern; Level-Sperren wirksam machen (oder bewusst streichen). Solange das nicht entschieden ist, sind neue Modelle nicht kaufbar.
2. **Optik (H1 bis H5):** Es sind weniger „neue Modelle“ nötig als **ausgearbeitete** Texturen: Reifen-/Stoßstangen-Texturen, Icons, Lackierung mit Schattierung, Scheinwerfer/Rücklichter als Textur auf den vorhandenen Modellen. Neue Karosserien lohnen erst danach.
3. **Fehler (K3 bis K5, H6, H8):** klein, sicher zu beheben, hohe Wirkung.
4. **Balance (Abschnitt 7):** Tempo/Preis/Slots neu ordnen, damit jedes Fahrzeug eine Rolle hat.
5. **Wartung (M1 bis M7):** erst danach, wie in den Plänen beschrieben.

---

## Anhang A: Dateiliste `vehicle/` (Zeilen, Art, Zweck)

| Datei | Zeilen | Art | Zweck (erster Satz des Kommentars) |
|---|---|---|---|
| `Main.java` | 242 | class |  |
| `MixinConnector.java` | 15 | class |  |
| `VehicleConstants.java` | 169 | class | Zentrale Konstanten für das Vehicle-System  Eliminiert Magic Numbers und verbessert Wartbarkeit |
| `blocks/BlockBase.java` | 28 | class |  |
| `blocks/BlockFuelStation.java` | 214 | class |  |
| `blocks/BlockFuelStationTop.java` | 124 | class |  |
| `blocks/BlockOrientableHorizontal.java` | 57 | class |  |
| `blocks/BlockWorkshop.java` | 67 | class |  |
| `blocks/ModBlocks.java` | 32 | class |  |
| `blocks/tileentity/TileEntityBase.java` | 111 | class |  |
| `blocks/tileentity/TileEntityFuelStation.java` | 901 | class |  |
| `blocks/tileentity/TileEntityWorkshop.java` | 267 | class |  |
| `blocks/tileentity/render/TileentitySpecialRendererFuelStation.java` | 76 | class |  |
| `entity/model/GenericVehicleModel.java` | 68 | class |  |
| `entity/vehicle/VehicleFactory.java` | 45 | class | Factory class for creating vehicle entities from parts |
| `entity/vehicle/base/EntityGenericVehicle.java` | 1221 | class | Main vehicle entity using component-based architecture |
| `entity/vehicle/base/EntityVehicleBase.java` | 288 | class |  |
| `entity/vehicle/components/BatteryComponent.java` | 355 | class | Manages battery, starting system, and exhaust particles for the vehicle |
| `entity/vehicle/components/DamageComponent.java` | 325 | class | Manages damage and temperature system for the vehicle |
| `entity/vehicle/components/FuelComponent.java` | 310 | class | Manages fuel storage and consumption for the vehicle |
| `entity/vehicle/components/InventoryComponent.java` | 377 | class | Manages all inventories: internal, external (cargo), parts, and fluid storage |
| `entity/vehicle/components/PhysicsComponent.java` | 783 | class | Manages physics, movement, controls, and sounds for the vehicle |
| `entity/vehicle/components/SecurityComponent.java` | 150 | class | Manages lock system and license plate for the vehicle |
| `entity/vehicle/components/VehicleComponent.java` | 72 | class | Base class for all vehicle components |
| `entity/vehicle/parts/Part.java` | 32 | class |  |
| `entity/vehicle/parts/PartBody.java` | 180 | class |  |
| `entity/vehicle/parts/PartBumper.java` | 46 | class |  |
| `entity/vehicle/parts/PartChassisBase.java` | 20 | class |  |
| `entity/vehicle/parts/PartChromeBumper.java` | 12 | class |  |
| `entity/vehicle/parts/PartContainer.java` | 46 | class |  |
| `entity/vehicle/parts/PartEngine.java` | 92 | class |  |
| `entity/vehicle/parts/PartLicensePlateHolder.java` | 45 | class |  |
| `entity/vehicle/parts/PartLimousineChassis.java` | 39 | class |  |
| `entity/vehicle/parts/PartLuxusChassis.java` | 39 | class |  |
| `entity/vehicle/parts/PartModel.java` | 53 | class |  |
| `entity/vehicle/parts/PartNormalMotor.java` | 30 | class |  |
| `entity/vehicle/parts/PartOffroadChassis.java` | 44 | class |  |
| `entity/vehicle/parts/PartPerformance2Motor.java` | 30 | class |  |
| `entity/vehicle/parts/PartPerformanceMotor.java` | 30 | class |  |
| `entity/vehicle/parts/PartRegistry.java` | 133 | class |  |
| `entity/vehicle/parts/PartSportBumper.java` | 12 | class |  |
| `entity/vehicle/parts/PartTank.java` | 17 | class |  |
| `entity/vehicle/parts/PartTankContainer.java` | 46 | class |  |
| `entity/vehicle/parts/PartTireBase.java` | 155 | class |  |
| `entity/vehicle/parts/PartTransporterBack.java` | 14 | class |  |
| `entity/vehicle/parts/PartTruckChassis.java` | 54 | class |  |
| `entity/vehicle/parts/PartVanChassis.java` | 40 | class |  |
| `entity/vehicle/parts/TireSeasonType.java` | 15 | enum | Reifentyp basierend auf Jahreszeit |
| `entity/vehicle/parts/TireType.java` | 33 | enum | Reifentyp mit Jahreszeit-Zuordnung und Rädergröße |
| `events/BlockEvents.java` | 45 | class |  |
| `events/KeyEvents.java` | 105 | class |  |
| `events/PlayerEvents.java` | 89 | class |  |
| `events/RenderEvents.java` | 168 | class |  |
| `events/SoundEvents.java` | 34 | class |  |
| `events/VehicleSessionHandler.java` | 86 | class | Handles player login/logout while sitting in a vehicle |
| `fluids/ModFluids.java` | 90 | class |  |
| `fuel/FuelBillManager.java` | 342 | class | Verwaltet alle Tankrechnungen  Nutzt AbstractPersistenceManager für robuste Datenpersistenz SICHERHEIT: Thread |
| `fuel/FuelStationRegistry.java` | 200 | class | Verwaltet Registrierung und IDs aller Zapfsäulen SICHERHEIT: Thread-safe Collections für concurrent access |
| `gui/ContainerBase.java` | 18 | class |  |
| `gui/ContainerFactoryTileEntity.java` | 39 | class |  |
| `gui/ContainerFuelStation.java` | 23 | class |  |
| `gui/ContainerVehicle.java` | 81 | class |  |
| `gui/ContainerVehicleInventory.java` | 80 | class |  |
| `gui/ContainerWorkshop.java` | 82 | class |  |
| `gui/GuiFuelStation.java` | 291 | class | Card-based fuel station GUI - fully programmatic rendering |
| `gui/GuiTireChange.java` | 289 | class | Wagenheber-GUI: Wechsel zwischen Sommer- und Winterreifen ohne Workshop |
| `gui/GuiVehicle.java` | 315 | class | Card-based vehicle GUI - fully programmatic rendering |
| `gui/GuiVehicleInventory.java` | 180 | class | Card-based vehicle inventory GUI - fully programmatic rendering. |
| `gui/GuiWorkshop.java` | 1197 | class |  |
| `gui/SlotMaintenance.java` | 81 | class | Universal maintenance slot that accepts diesel canisters, batteries, and repair kits |
| `gui/TileEntityContainerProvider.java` | 55 | class |  |
| `items/IVehiclePart.java` | 11 | interface |  |
| `items/InternalVehiclePartItem.java` | 72 | class | Single internal item that represents any non-tire vehicle part |
| `items/ItemBattery.java` | 115 | class |  |
| `items/ItemCarJack.java` | 25 | class |  |
| `items/ItemDieselCanister.java` | 255 | class |  |
| `items/ItemKey.java` | 93 | class |  |
| `items/ItemRepairKit.java` | 26 | class |  |
| `items/ItemSpawnVehicle.java` | 118 | class |  |
| `items/ItemVehiclePart.java` | 26 | class | Item for tire parts shown in the creative tab |
| `items/ModItems.java` | 55 | class |  |
| `items/VehicleSpawnTool.java` | 150 | class | Tool zum Setzen von Fahrzeug-Spawn-Punkten für Autohändler |
| `mixins/GuiMixin.java` | 24 | class |  |
| `mixins/SoundOptionsScreenMixin.java` | 46 | class |  |
| `net/MessageCenterVehicle.java` | 66 | class |  |
| `net/MessageCenterVehicleClient.java` | 69 | class |  |
| `net/MessageContainerOperation.java` | 294 | class |  |
| `net/MessageControlVehicle.java` | 74 | class |  |
| `net/MessageCrash.java` | 62 | class |  |
| `net/MessageOpenTireChange.java` | 71 | class |  |
| `net/MessageStartFuel.java` | 60 | class |  |
| `net/MessageStarting.java` | 73 | class |  |
| `net/MessageSyncTileEntity.java` | 67 | class |  |
| `net/MessageTireSwap.java` | 173 | class | Client → Server: Führt einen Saisonreifentausch mit dem Wagenheber durch |
| `net/MessageVehicleGui.java` | 57 | class |  |
| `net/MessageVehicleHorn.java` | 70 | class |  |
| `net/MessageWorkshopCheckout.java` | 389 | class | Processes a complete Workshop checkout: all selected services and upgrades are applied atomically and paid fro |
| `net/MessageWorkshopPayment.java` | 176 | class |  |
| `net/MessageWorkshopUpgrade.java` | 330 | class |  |
| `net/UpgradeType.java` | 10 | enum |  |
| `net/WorkshopCartItem.java` | 120 | class | Represents a single item in the Workshop shopping cart |
| `sounds/ModSounds.java` | 99 | class |  |
| `sounds/SoundLoopHigh.java` | 31 | class |  |
| `sounds/SoundLoopIdle.java` | 37 | class |  |
| `sounds/SoundLoopStart.java` | 19 | class |  |
| `sounds/SoundLoopStarting.java` | 28 | class |  |
| `sounds/SoundLoopTileentity.java` | 75 | class |  |
| `sounds/SoundLoopVehicle.java` | 67 | class |  |
| `util/SereneSeasonsCompat.java` | 181 | class | Kompatibilitäts-Schicht für Serene Seasons Mod |
| `util/UniqueBlockPosList.java` | 31 | class |  |
| `util/VehicleUtils.java` | 75 | class |  |
| `vehicle/VehicleOwnershipTracker.java` | 185 | class | Trackt Fahrzeug-Eigentümerschaft für Auto-LicensePlate Generierung Format: XXX-NNN wobei: - XXX = 3 Anfangsbuc |
| `vehicle/VehiclePurchaseHandler.java` | 325 | class | Handler für den Kauf von Fahrzeugen beim Autohändler Spawnt Fahrzeuge direkt am definierten Spawn-Punkt |
| `vehicle/VehicleSpawnRegistry.java` | 221 | class | Verwaltet Fahrzeug-Spawn-Punkte für Autohändler SICHERHEIT: Thread-safe Collections für concurrent access |
