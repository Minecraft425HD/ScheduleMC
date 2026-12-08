# Fahrzeugsystem: Karosserien (Bodies), Bestand, neue Modelle hinzufügen

Stand: 2026-12-07 · Status: **Bestandsaufnahme + Plan, nichts davon umgesetzt.**
Alle Angaben stammen aus dem Code und den Asset-Dateien dieses Branches (Dateipfade jeweils dabei).

---

## 1. Welche Karosserien (Bodies) gibt es? – genau 5

Registriert in `vehicle/entity/vehicle/parts/PartRegistry.java`. Jede Karosserie ist eine Klasse `Part…Chassis` (Basis `PartChassisBase` → `PartBody` → `PartModel`) mit einem OBJ-Modell.

| # | Interne ID | Klasse | Spiel-Name (EN/DE) | Spawn-Item | OBJ-Modell | Weiß-Textur (Größe) | Maße Modell (Blöcke) |
|---|---|---|---|---|---|---|---|
| 1 | `limousine_chassis` | `PartLimousineChassis` | Limousine | `limousine` | `wood_body.obj` (32 Punkte, 56 Flächen) | `vehicle_wood_oak.png` (64×128) | B 1,13 · L 1,75 · H 1,31 |
| 2 | `van_chassis` | `PartVanChassis` | Van / Transporter klein | `van` | `wood_body_big.obj` (32/56) | `vehicle_big_wood_oak.png` (128×128) | B 1,50 · L 2,19 · H 1,31 |
| 3 | `luxus_chassis` | `PartLuxusChassis` | Sportwagen | `sports_car` | `sport_body.obj` (52/96) | `vehicle_sport_white.png` (128×128) | B 1,13 · L 1,88 · H 1,06 |
| 4 | `truck_chassis` | `PartTruckChassis` | Truck (nimmt Container/Tank-Modul auf) | `truck` | `transporter_body.obj` (84/178) | `vehicle_transporter_white.png` (128×256) | B 1,75 · L 2,38 · H 1,25 |
| 5 | `offroad_chassis` | `PartOffroadChassis` | SUV (nur große Reifen) | `suv` | `suv_body.obj` (106/180) | `vehicle_suv_white.png` (64×64) | B 1,25 · L 2,00 · H 1,13 |

Dazu gehören die Teile, die an **jeder** Karosserie hängen: Rad-Modelle `wheel.obj` (klein) und `big_wheel.obj` (groß), Stoßstange `wood_bumper.obj`, Kennzeichen `license_plate.obj`, Container `container.obj`, Tank-Modul `tank_container.obj`.

### 1.1 Technische Werte je Karosserie

| Wert | Limousine | Van | Sportwagen | Truck | SUV |
|---|---|---|---|---|---|
| Räder | 4 | 4 | 4 | **6** | 4 |
| Reifentyp | klein | klein | klein | klein | **groß** (`canFitWheel`) |
| Radposition x (links/rechts) | ±0,594 | ±0,781 | ±0,594 | ±0,906 | ±0,688 |
| Radposition z (vorn/hinten) | −0,5 / +0,5 | −0,81 / +0,625 | −0,56 / +0,5 | −1,0 / +0,19 / +0,75 | −0,625 / +0,625 |
| Radhöhe y | 0,25 | 0,25 | 0,25 | 0,25 | 0,3125 |
| Sitze (Spielerpositionen) | 1 | 2 | 1 | 2 | 1 |
| Innenslots | 4 | 6 | 3 | 0 (+12 mit Container) | 6 |
| Hitbox Breite × Höhe | 1,3 × 1,6 | 1,625 × 1,6 | 1,4 × 1,2 | 2,0 × 1,51 | 1,5 × 1,4 |
| Kennzeichen-Offset (y, z) | 0,4375 / 0,906 | 0,4375 / 1,03 | 0,4375 / 0,906 | 0,4375 / 1,09 | 0,375 / 1,03 |
| Stoßstangen-Offset | z −0,906 | z −1,22 | z −0,906 | z −1,09 | z −1,03 |
| Standard-Beschleunigung / Höchsttempo | 1,0 / 0,9 | 0,95 / 0,85 | 1,0 / 1,0 | 0,8 / 0,765 | 0,8 / 0,7 |
| Spritverbrauchsfaktor | 0,8 | 0,7 | 0,9 | 0,6 | 0,6 |
| Wendigkeit (min. Drehgeschwindigkeit) | automatisch aus Radstand | automatisch | 1,1 | automatisch | 1,1 |
| Stoßstange erlaubt | ja | ja | **nein** | **nein** | ja |
| Schilder/Halter | ja | ja | ja | ja | ja |
| Standard-Preis beim Händler | 5 000 | 7 500 | 15 000 | 12 000 | 10 000 |
| Level-Freischaltung | – | – | 25 (`VEHICLE_SPORT`) | 22 (`VEHICLE_TRANSPORTER`) | 22 (`VEHICLE_SUV`) |

Die Tempo-/Verbrauchswerte stehen zusätzlich in der Server-Config je Welt (`vehicle.parts.<name>_chassis.*`, in `config/ServerConfig.java`), die Slotanzahl ebenfalls (`…inventory_slots`).

### 1.2 Lackfarben

5 Farben: Weiß (0), Schwarz (1), Rot (2), Blau (3), Gelb (4) (`EntityGenericVehicle.getPaintColorName`). Weiß verwendet die Textur, die im Konstruktor der Karosserie in `PartRegistry` angegeben ist; alle anderen Farben laden automatisch `textures/entity/vehicle_<translationKey>_<farbe>.png`.
Vorhandene Dateien: je Karosserie `black`, `blue`, `red`, `yellow` + die Weiß-Textur (`wood`/`big_wood` heißen dort `oak`).

---

## 2. Wie das Rendern und die Werte zusammenhängen (damit neue Modelle passen)

1. **Koordinatensystem der OBJ-Dateien** (Blender-Standard, wird in `PartModel` um −90° um X gedreht):
   - **X = links/rechts** (Breite), **Y = vorn/hinten**, **Z = oben**.
   - **Vorne = +Y im OBJ**, hinten = −Y. Die Karosserie ist so gebaut, dass der Boden bei **Z = 0** liegt und das Modell mittig zu X = 0 und Y = 0 sitzt.
   - Einheit: **1,0 = 1 Block** (16 Pixel). Die Limousine ist 1,125 Blöcke breit.
   - Die Karosserie wird zusätzlich um **4/16 Block angehoben** (Offset im Konstruktor), weil die Räder darunter sitzen.
2. **Spiel-Koordinaten** (alle Offsets in den Klassen): Y = oben, **Z = vorn ist negativ**, X = links/rechts. Räder, Sitze, Kennzeichen und Stoßstange werden dort **in Blöcken** angegeben (meist als `n/16`).
3. **Hitbox:** `width`/`height` in der Klasse bestimmen die Kollisionsbox, nicht das OBJ. Sie sollte so groß sein wie das Modell inklusive Räder (Beispiel Limousine: Modell 1,13 breit, Hitbox 1,3 wegen der Räder).
4. **Textur:** UV-Layout kommt aus dem OBJ (`vt`). Die Farbvarianten sind **gleich große PNGs mit demselben UV-Layout**, nur umgefärbt.
5. **Material (`.mtl`):** wird mitgeliefert (Blender-Export), die Farbe kommt aber nur aus der PNG.
6. **Teile-Zuordnung:** Jedes Fahrzeug ist eine Liste von Teil-Items (Karosserie, Motor, Reifen, Stoßstange, Tank, Kennzeichen, Halter). Die Karosserie bestimmt per `validate(...)` die erlaubte Radzahl, Motoren, Stoßstange usw.
7. **Speichern:** Teile werden über ihre interne ID (`PartRegistry.getIdFor`) im Fahrzeug gespeichert. **IDs nie umbenennen**, sonst verschwinden Karosserien in bestehenden Welten.

---

## 3. So fügst du ein neues Fahrzeug hinzu (Schritt für Schritt)

Heute sind dafür **elf Stellen** nötig (siehe 5.: das soll deutlich weniger werden). Beispiel: neue Karosserie `pickup`.

### A) Modell erstellen (Blender)
1. Neues Modell in Blender, **Maßstab 1 Einheit = 1 Block**, Boden bei Z = 0, mittig, **Front zeigt nach +Y**.
2. Richtwerte einhalten: Breite 1,1–1,8, Länge 1,7–2,5, Höhe 1,0–1,6 Blöcke. Radausschnitt ca. 0,3 Blöcke.
3. UV-Map anlegen (ein Material, eine Textur). Texturgröße 64×64 bis 128×256, Pixelraster beibehalten.
4. Export als **Wavefront OBJ** mit Normalen, UVs, Dreiecken und Material-Datei (`.mtl`). Die genauen Export-Einstellungen sind im Repo nicht dokumentiert; die vorhandenen Dateien (`wood_body.obj` usw.) sind das Vorbild. Die Achsen-Regeln aus Abschnitt 2 gelten, und das Prüfskript aus Phase 3 soll Abweichungen finden.
5. Dateien nach `src/main/resources/assets/schedulemc/models/entity/pickup_body.obj` und `pickup_body.mtl`.

### B) Texturen
1. Weiß: `textures/entity/vehicle_pickup_white.png` (gleiche Größe wie das UV-Layout).
2. Farben: `vehicle_pickup_black.png`, `_red.png`, `_blue.png`, `_yellow.png` (gleiche Datei, nur umgefärbt).
3. Item-Symbol: `textures/item/pickup.png` (16×16) und `models/item/pickup.json` (Kopie von `models/item/limousine.json`, nur die Textur ändern).

### C) Java
4. **Klasse** `PartPickupChassis` (Kopie von `PartLimousineChassis`): Modell, Textur, `translationKey = "pickup"`, Radpositionen, Sitzpositionen, Kennzeichen-/Stoßstangen-Offset, `width`, `height`, `getInternalInventorySize()`, optional `canFitWheel(...)`.
5. **Registrieren** in `PartRegistry`: `PICKUP_CHASSIS = register("pickup_chassis", new PartPickupChassis(<Weiß-Textur>, "white"))`.
6. **Spawn-Item** in `vehicle/items/ModItems.java`: `SPAWN_VEHICLE_PICKUP = register("pickup", () -> new ItemSpawnVehicle(PartRegistry.PICKUP_CHASSIS))`.
7. **Standard-Bauteile** (Reifenzahl/-art, Stoßstange ja/nein) in **drei** Klassen eintragen: `items/ItemSpawnVehicle.java`, `vehicle/VehiclePurchaseHandler.spawnVehicle` und `api/impl/VehicleAPIImpl.spawnVehicle`.
8. **Server-Config** in `config/ServerConfig.java`: Verbrauch, Beschleunigung, Höchsttempo, Slotanzahl (`vehicle.parts.pickup_chassis.*`) und die Config-Label-Texte.
9. **Preis**: `economy/EconomyController.registerProduct("VEHICLE_PICKUP", …)`, Standardliste in `config/ModConfigHandler` (Zeile mit `VEHICLE_OAK=…`), Anzeigeliste in `client/gui/config/EconomyPricesConfigScreen`, Händler-Eintrag in `npc/data/MerchantShopDefaults`.
10. **Level-Freischaltung** (optional): neue Konstante in `level/Unlockable` (z. B. `VEHICLE_PICKUP(20, …)`) plus Text.
11. **Creative-Tab**: `ModCreativeTabs` (Zeile mit `SPAWN_VEHICLE_…`).
12. **Texte** in `en_us.json` **und** `de_de.json`: `item.schedulemc.pickup`, `vehicle_name.pickup` („%s Pickup“), `vehicle_short_name.pickup`, `vehicle.type.pickup`, Unlock-Beschreibung.
13. **Sonderregeln** falls nötig: Stoßstange verboten (`MessageWorkshopCheckout`), Container erlaubt (`PartContainer`/`PartTankContainer` prüfen `PartTruckChassis`).

### D) Prüfen
1. Gradle-Build, Spiel starten, Item aus dem Creative-Tab spawnen.
2. Räder sitzen am Radausschnitt, Spieler sitzt auf dem Sitz, Kennzeichen am Heck, Stoßstange vorn.
3. Alle 5 Farben im Werkstatt-GUI, Fahrverhalten, Tanken, Inventar, Speichern/Laden, Mehrspieler.
4. Händler kauft/verkauft, Level-Sperre, Preis im Admin-Screen änderbar.

---

## 4. Beim Lesen gefundene Probleme (gehören zur Aufräumarbeit)

| # | Fund | Wirkung |
|---|---|---|
| P1 | `NPCVehicleLayer` lädt `vehicle_wood_white.png`, die Datei heißt aber `vehicle_wood_oak.png` (Limousine) | NPC-Fahrzeug zeigt vermutlich eine fehlende Textur |
| P2 | Spawn-Logik für Standard-Fahrzeuge steht **dreifach** im Code (`ItemSpawnVehicle`, `VehiclePurchaseHandler`, `VehicleAPIImpl`) und unterscheidet sich im Detail (Kennzeichen, Tank, Stoßstange müssen je Stelle einzeln geprüft werden) | Jede neue Karosserie muss an drei Stellen gepflegt werden, Fehler sind vorprogrammiert |
| P3 | Preis-Schlüssel (`VEHICLE_OAK`, `VEHICLE_BIG_OAK`, …) und Anzeige-Namen (`vehicle.type.oak`, `big_oak`) benutzen die alten Holz-Namen, die Fahrzeuge heißen jetzt Limousine/Van | Verwirrend, kein Funktionsfehler |
| P4 | Interne Namen gemischt (`wood`, `big_wood`, `sport`, `transporter`, `suv`, `luxus`, `offroad`, `truck`, `limousine`, `van`) | Fünf Namenssysteme für dieselbe Karosserie |
| P5 | Sonderregeln als `instanceof PartTruckChassis/PartLuxusChassis` in GUI, Checkout, Entity | Neue Karosserie mit Sonderfall erfordert Code an mehreren Stellen |
| P6 | Wiki/Doku kennt kaum Karosserien (`wiki/Items.md`, `wiki/FAQ.md` nur beiläufig) | Es gibt keine Modell-Anleitung für Mitwirkende |

---

## 5. Plan: Neue Karosserien einfach machbar machen (Datengetrieben)

Ziel: **Eine** Stelle pro neuer Karosserie statt elf. Ablauf, jeweils ein Commit, bestehende Welten bleiben kompatibel (interne IDs unverändert).

### Phase 0 – Absicherung
- Test, der **jede** registrierte Karosserie prüft: OBJ und alle fünf Texturen vorhanden, Radanzahl = `wheelOffsets.length`, Hitbox ≥ Modell, Lang-Schlüssel (`vehicle_name`, `vehicle_short_name`, `item.schedulemc.*`) vorhanden, Preis-Eintrag vorhanden, Item-Modell vorhanden.
- P1 beheben (NPC-Textur).

### Phase 1 – `BodyDefinition` (eine Beschreibung pro Karosserie)
- Neue Klasse `BodyDefinition` (Builder) mit: `id`, `translationKey`, OBJ, Weiß-Textur, Farbschema, Radzahl und -positionen, Reifenklasse (klein/groß), Sitzpositionen, Kennzeichen-/Stoßstangenpositionen, Hitbox, Inventar, Standardwerte (Verbrauch/Tempo/Beschleunigung), Regeln (`allowsBumper`, `allowsContainer`), Standard-Teileliste, Preis, Level, Item-Name.
- `PartRegistry` erzeugt aus einer Definition: den `Part`, das Spawn-Item, den Preis-Eintrag, die Server-Config, den Creative-Tab-Eintrag und die Lang-Schlüssel-Prüfung.
- Die fünf vorhandenen Karosserien werden **zuerst** 1:1 in Definitionen übersetzt (gleiche IDs, gleiche Werte, Test beweist Gleichheit).

### Phase 2 – Doppelte Logik entfernen
- `ItemSpawnVehicle`, `VehiclePurchaseHandler.spawnVehicle`, `VehicleAPIImpl.spawnVehicle` nutzen alle `BodyDefinition.defaultParts()`.
- Sonderregeln (`PartTruckChassis`/`PartLuxusChassis`-Abfragen) wandern in Definition-Flags (`allowsBumper`, `allowsContainer`, `seasonTires`).

### Phase 3 – Modell-Pipeline
- Ordner `docs/vehicle-models/` mit Blender-Vorlage-Anleitung (`.blend` als Vorlage mit Block-Raster, Radausschnitt-Hilfsobjekten, UV-Vorlage), Export-Einstellungen als Bild, Checkliste.
- Kleines Prüfwerkzeug `scripts/check_vehicle_models.py`: liest OBJ, meldet Maße, Boden bei Z = 0, Front +Y, Dreiecke, UV vorhanden, Texturgrößen, und schlägt Radpositionen vor (Mitte der Radöffnungen). In CI als Warnung.
- Anleitung in `wiki/` (Wiki-Seite „Fahrzeug-Modelle hinzufügen“) und `CLAUDE.md`-Hinweis.

### Phase 4 – Neue Modelle (Vorschlag, Reihenfolge nach Spielnutzen)

| Priorität | Modell | Rolle im Spiel | Räder | Sitze | Slots | Besonderheit |
|---|---|---|---|---|---|---|
| 1 | **Kompaktwagen** | günstiger Einstieg, Level 1 | 4 klein | 1 | 3 | billigster Preis, geringster Verbrauch |
| 2 | **Pickup** | Material/Pflanzen transportieren | 4 groß | 2 | 4 + offene Ladefläche (Container erlaubt) | Zwischenstufe zwischen SUV und Truck |
| 3 | **Taxi / Limousine-Variante** | Fahrgast-Dienst, Texturvariante der Limousine (gleiches Modell, andere Textur, Dachschild) | 4 klein | 2 | 2 | nur Textur + kleines Zusatzmodell |
| 4 | **Polizeiwagen** | NPC- und Spielerfraktion Polizei | 4 klein | 2 | 2 | Blaulicht-Zusatzmodell, nicht frei kaufbar |
| 5 | **Lieferwagen (Kastenwagen)** | Händler-Lieferungen, Drogen-Lieferfahrten | 4 klein | 2 | 8 | größerer Laderaum |
| 6 | **Abschleppwagen** | passend zum NPC `TOW_TRUCK_DRIVER` | 4 groß | 2 | 0 | Aufbau/Haken |
| 7 | **Bus (Minibus)** | mehrere Spieler | 4–6 | 6 | 0 | Mehrsitzer-Test des Sitzsystems |
| 8 | **Motorrad** *(optional, riskant)* | Schnell, wendig | **2** | 1–2 | 1 | `getWheelbase`/Physik prüfen, mehr Aufwand als Auto |

Für jedes Modell: Modell + 5 Farben + Item-Symbol + Werte + Preis + Level + Texte (Phase-1-Definition) + Eintrag in Händler und Creative-Tab.

### Phase 5 – Doku und Prüfung
- Wiki-Seiten „Fahrzeuge“ und „Fahrzeug-Modelle hinzufügen“, `CHANGELOG`, `TODO_USER_VERIFICATION` (alle Karosserien × alle Farben im Spiel ansehen, Werkstatt, Händler, Level, Neustart).
- Hinweis in `CLAUDE.md`: **Interne Part-IDs nie ändern** (Weltkompatibilität bei vorhandenen Spielständen), neue Karosserien nur über `BodyDefinition`.

---

## 6. Offene Fragen an dich

| # | Frage | Meine Empfehlung |
|---|---|---|
| F1 | Sollen die neuen Modelle **von dir** (Blender/Blockbench) kommen, oder sollen wir mit Platzhalter-Modellen (z. B. skalierte Variante vorhandener Karosserien) starten und echte später tauschen? | Platzhalter zuerst, damit Werte/Preis/Händler/Level testbar sind; Modelle später 1:1 austauschbar |
| F2 | Reihenfolge der neuen Fahrzeuge (Abschnitt 4) so ok? Motorrad ja/nein? | Motorrad vorerst weglassen |
| F3 | Sollen Polizeiwagen/Taxi eigene Karosserien sein oder nur Texturvarianten desselben Modells? | Texturvarianten + Zusatzmodell, spart UV- und Pflegeaufwand |
| F4 | Alte Preis-Schlüssel (`VEHICLE_OAK`, …) umbenennen? Das ändert gespeicherte Preis-Configs | Nein, Alias beibehalten, nur Anzeigenamen korrigieren |
| F5 | Soll es mehr als 5 Lackfarben geben (z. B. Grau, Grün, Orange)? | Ja, Farbliste datengetrieben machen, Textur-Pipeline per Skript aus der Weiß-Textur umfärben |
