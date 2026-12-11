# Plan: Fahrzeug-Namen vereinheitlichen, Doppelcode entfernen, toten Code und Fehler beseitigen

> **Hinweis (2026-12-11):** Die Mixin-Klassen, `MixinConnector`, `schedulemc.mixins.json` und die Mixin-Gradle-Abhängigkeiten wurden entfernt. Aussagen zu Mixins in diesem Dokument sind historisch.

Stand: 2026-12-07 · Status: **Plan, nichts umgesetzt.**
Gehört zu `docs/PLAN_VEHICLE_CLEANUP.md` (Rahmen) und `docs/PLAN_VEHICLE_BODIES.md` (neue Modelle) und vertieft dort **Phase 1 bis 3**.
Alle Befunde wurden im Code nachgeprüft (Dateien/Zeilen jeweils genannt). Was ich nicht im Spiel prüfen konnte, ist als **„im Spiel prüfen“** markiert.

---

## 0. Kurzfassung

| Block | Befund | Zielzustand |
|---|---|---|
| A Namen | 5 Karosserien × 9 Ebenen mit uneinheitlichen Namen; 4 Stellen verlassen sich auf Namensbestandteile (`contains("transporter")`) | Pro Karosserie **ein** technischer Name (`limousine`, `van`, `sports_car`, `truck`, `suv`), alles andere daraus abgeleitet |
| B Doppelcode | Standard-Teileliste 3×; Item→Karosserie-Kette; 5 Hilfsmethoden 2×; 14 `instanceof`-/String-Sonderfälle | Eine `DefaultVehicleParts`, Fähigkeiten als Methoden an `PartBody` |
| C Toter Code/Fehler | 2 tote Netzwerk-Nachrichten (504 Zeilen), Mixin-Konfiguration vermutlich **nie geladen**, tote Klassen/Assets, NPC-Textur fehlt, **Reifen-Auswahl in der Werkstatt für SUV/Truck vermutlich vertauscht** | Beseitigt oder bewusst entschieden |

Ablauf: **C zuerst (Fehler und Ballast weg), dann B (Duplikate), dann A (Namen)**, weil A nur sicher geht, wenn B schon alle Sonderfälle auf Methoden umgestellt hat.

---

## A. Namens-Chaos

### A1. Ist-Matrix (alle Ebenen)

| Ebene | Limousine | Van | Sportwagen | Truck | SUV |
|---|---|---|---|---|---|
| 1 Spielname (EN/DE) | Limousine | Van | Sports Car / Sportwagen | Truck | SUV |
| 2 Part-ID (gespeichert) | `limousine_chassis` | `van_chassis` | `luxus_chassis` | `truck_chassis` | `offroad_chassis` |
| 3 Klasse | `PartLimousineChassis` | `PartVanChassis` | `PartLuxusChassis` | `PartTruckChassis` | `PartOffroadChassis` |
| 4 Kurzname im Code (`translationKey`) | `wood` | `big_wood` | `sport` | `transporter` | `suv` |
| 5 Textur-Dateien | `vehicle_wood_*` (Weiß = `oak`) | `vehicle_big_wood_*` (Weiß = `oak`) | `vehicle_sport_*` | `vehicle_transporter_*` | `vehicle_suv_*` |
| 6 OBJ-Modell | `wood_body` | `wood_body_big` | `sport_body` | `transporter_body` | `suv_body` |
| 7 Item-Registry | `limousine` | `van` | `sports_car` | `truck` | `suv` |
| 8 Java-Konstante | `SPAWN_VEHICLE_OAK` | `SPAWN_VEHICLE_BIG_OAK` | `SPAWN_VEHICLE_WHITE_SPORT` | `SPAWN_VEHICLE_WHITE_TRANSPORTER` | `SPAWN_VEHICLE_WHITE_SUV` |
| 9 Preis-/Unlock-Schlüssel | `VEHICLE_OAK` | `VEHICLE_BIG_OAK` | `VEHICLE_SPORT` | `VEHICLE_TRANSPORTER` | `VEHICLE_SUV` |
| (10) Anzeige im Preis-Screen | `vehicle.type.oak` | `…big_oak` | `…sport` | `…transporter` | `…suv` |
| (11) API-Typ (`spawnVehicle`) | `limousine` | `van` | `sports_car` | `truck` | `suv` |
| (12) Config-Pfad / Java-Feld | `limousine_chassis` / `limousineChassisEfficiency` | `van_chassis` / `vanChassisFuelEfficiency` | `luxus_chassis` / `luxusChassis…` | `truck_chassis` / `truckChassis…` | `offroad_chassis` / `offroadChassis…` |
| (13) Lang-Namen | `vehicle_name.wood` | `…big_wood` | `…sport` | `…transporter` | `…suv` (+ Waisen `.limousine`, `.van`, `.sports`, `.truck`) |

### A2. Fallen, die beim Umbenennen lauern (alle belegt)

| # | Stelle | Problem |
|---|---|---|
| F1 | `GuiWorkshop` Zeilen 1054 und 1127, `MessageWorkshopCheckout` 315, `MessageWorkshopUpgrade` 282 | Truck wird per `body.getTranslationKey().contains("transporter") \|\| contains("delivery")` erkannt (`delivery` gibt es nirgends). **Wird `transporter` zu `truck`, bricht die Reifen-Auswahl still.** |
| F2 | `ServerConfig` | Java-Felder und Config-Pfade stehen zusammen (`vehicle.parts.luxus_chassis.*`). Pfad ändern = alte Welt-Config wird ignoriert (Standardwerte greifen) |
| F3 | `EconomyController.registerProduct("VEHICLE_OAK" …)`, `ModConfigHandler` (Standardliste Zeile ~1174), `EconomyPricesConfigScreen` | Preis-Schlüssel stehen in gespeicherten Preis-Configs |
| F4 | `PartRegistry.getById/getIdFor` | Part-IDs stehen in den NBT-Daten **jedes gespeicherten Fahrzeugs** |
| F5 | `NPCVehicleLayer` | hat die Limousine-Texturen und das OBJ **separat hart eingetragen** (kennt `BodyType` nicht) |
| F6 | `vehicle_name.*` / `vehicle_short_name.*` | Schlüssel wird aus `translationKey` zusammengesetzt, nicht aus Item/ID |
| F7 | `Unlockable` (`VEHICLE_SUV`, `VEHICLE_TRANSPORTER`, `VEHICLE_SPORT`) plus Lang `gui.app.level.unlock.vehicle_*.desc` | gleiche Alt-Namen |

### A3. Zielschema (ein Schlüssel, alles abgeleitet)

Technischer Schlüssel je Karosserie (**kleingeschrieben, englisch, Singular**): `limousine`, `van`, `sports_car`, `truck`, `suv`.

| Ableitung | Schema | Beispiel Sportwagen |
|---|---|---|
| Part-ID | `<key>_chassis` | `sports_car_chassis` (alt: `luxus_chassis` bleibt als Alias lesbar) |
| Klasse | `Part<Key>Chassis` | `PartSportsCarChassis` |
| Textur | `vehicle_<key>_<farbe>.png`, Weiß = `white` | `vehicle_sports_car_white.png` |
| OBJ | `<key>_body.obj/.mtl` | `sports_car_body.obj` |
| Item | `<key>` | `sports_car` (unverändert) |
| Java-Konstante | `SPAWN_VEHICLE_<KEY>` | `SPAWN_VEHICLE_SPORTS_CAR` |
| Preis-/Unlock-Schlüssel | `VEHICLE_<KEY>` | `VEHICLE_SPORTS_CAR` |
| Lang | `vehicle_name.<key>`, `vehicle_short_name.<key>`, `vehicle.type.<key>`, `gui.app.level.unlock.vehicle_<key>.desc` | |
| Config | `vehicle.parts.<key>_chassis.*`, Felder `<keyCamel>Chassis{FuelEfficiency,Acceleration,MaxSpeed,InventorySlots}` | `sportsCarChassisFuelEfficiency` |
| API | `<key>` (zusätzlich Alias `sport`, `sports`, `offroad`, `transporter`) | |

Material-Label „white“ bleibt (`vehicle_variant.*`). Die Lackfarben-Namen bleiben `white/black/red/blue/yellow`.

### A4. Umbenennungstabelle (genau, mit Aufwand)

| Alt | Neu | Treffer (Dateien) |
|---|---|---|
| `SPAWN_VEHICLE_OAK` | `SPAWN_VEHICLE_LIMOUSINE` | 5 |
| `SPAWN_VEHICLE_BIG_OAK` | `SPAWN_VEHICLE_VAN` | 5 |
| `SPAWN_VEHICLE_WHITE_SPORT` | `SPAWN_VEHICLE_SPORTS_CAR` | 5 |
| `SPAWN_VEHICLE_WHITE_TRANSPORTER` | `SPAWN_VEHICLE_TRUCK` | 5 |
| `SPAWN_VEHICLE_WHITE_SUV` | `SPAWN_VEHICLE_SUV` | 5 |
| `VEHICLE_OAK` / `VEHICLE_BIG_OAK` | `VEHICLE_LIMOUSINE` / `VEHICLE_VAN` | 12 / 9 |
| `VEHICLE_SPORT` / `VEHICLE_TRANSPORTER` | `VEHICLE_SPORTS_CAR` / `VEHICLE_TRUCK` | 6 / 6 |
| `vehicle.type.oak` / `.big_oak` / `.sport` / `.transporter` | `vehicle.type.limousine` / `.van` / `.sports_car` / `.truck` | 5 / 3 / – / – |
| `LUXUS_CHASSIS` / `luxus_chassis` / `PartLuxusChassis` / `luxusChassis*` | `SPORTS_CAR_CHASSIS` / `sports_car_chassis` / `PartSportsCarChassis` / `sportsCarChassis*` | 6 / 10 / 11 / 11 |
| `OFFROAD_CHASSIS` / `offroad_chassis` / `PartOffroadChassis` / `offroadChassis*` | `SUV_CHASSIS` / `suv_chassis` / `PartSuvChassis` / `suvChassis*` | 6 / 10 / 6 / 11 |
| `translationKey` `wood`, `big_wood`, `sport`, `transporter` | `limousine`, `van`, `sports_car`, `truck` | 6 Dateien (`big_wood`) |

Gesamtaufwand: gut 100 Textstellen in rund 25 Dateien, plus Dateiumbenennung (A5).

### A5. Dateien umbenennen (`git mv`, Inhalt unverändert)

Texturen (`textures/entity/`), 25 Dateien:
`vehicle_wood_oak.png`→`vehicle_limousine_white.png`, `vehicle_wood_{black,blue,red,yellow}.png`→`vehicle_limousine_*.png`;
`vehicle_big_wood_oak.png`→`vehicle_van_white.png`, `vehicle_big_wood_*`→`vehicle_van_*`;
`vehicle_sport_*`→`vehicle_sports_car_*`; `vehicle_transporter_*`→`vehicle_truck_*`; `vehicle_suv_*` bleibt.
Modelle (`models/entity/`): `wood_body`→`limousine_body`, `wood_body_big`→`van_body`, `sport_body`→`sports_car_body`, `transporter_body`→`truck_body`, `suv_body` bleibt (jeweils `.obj` **und** `.mtl`; in der OBJ-Datei steht `mtllib <name>.mtl`, die Zeile muss mitgeändert werden). Optional `wood_bumper`→`bumper`.
Item-Symbole bleiben (`limousine`, `van`, `sports_car`, `truck`, `suv`).

### A6. Kompatibilität (Entscheidung)

`CLAUDE.md` sagt „keine Rückwärtskompatibilität nötig“. Empfehlung trotzdem:
1. **Part-IDs als Alias lesbar**: `PartRegistry.getById("luxus_chassis")` und `("offroad_chassis")` liefern die neue Karosserie; geschrieben wird nur noch die neue ID. Kostet zwei Zeilen, schützt vorhandene Test-Fahrzeuge.
2. **Config-/Preis-Schlüssel:** keine Alias-Logik; alte Welt-Configs fallen auf Standardwerte zurück (in `TODO_USER_VERIFICATION` vermerken: Fahrzeugwerte/-preise in den Welten prüfen).
3. **API-Typ-Strings:** Alt-Namen als Alias (`sport`, `sports`, `offroad`, `transporter`) für externe Aufrufer.

### A7. Umsetzungsschritte A (jeweils ein Commit)

1. `BodyType`-Enum (Schlüssel, Textur-Basis, Part-ID, Lang-Schlüssel, Alias-Liste) anlegen, **noch ungenutzt**, mit Test, der die Zielschema-Regeln prüft.
2. F1 beheben (Sonderfälle auf Methoden, siehe B4), damit Namen frei werden.
3. Texturen/Modelle per `git mv` umbenennen, Konstruktoren/`NPCVehicleLayer` auf `BodyType.texture(color)` stellen.
4. Klassen/Konstanten/Felder umbenennen (IDE-artig per Skript, danach Syntaxcheck).
5. Config-Felder und -Pfade, Preis-/Unlock-Schlüssel, Lang-Schlüssel in en/de.
6. Aliase (Part-IDs, API) + Test, der alle alten IDs auflöst.
7. Lang-Waisen entfernen (`vehicle_name.sports/.truck/.van/.limousine` nach Gegenprobe).
8. Docs/Wiki/README: Namen angleichen.

---

## B. Doppelter Code

### B1. Standard-Teileliste: drei Kopien

| Stelle | Datei | Besonderheiten |
|---|---|---|
| 1 | `vehicle/items/ItemSpawnVehicle.java` | Kennzeichen leer; Wagen bekommt Besitzer/UUID; Ausrichtung |
| 2 | `vehicle/vehicle/VehiclePurchaseHandler.java` (`spawnVehicle`) | Kennzeichen mit generiertem Text; Item→Karosserie über **if-Kette** (5×) |
| 3 | `api/impl/VehicleAPIImpl.java` (`spawnVehicle`) | **kein Kennzeichen-Item** (nur Halter), kein Besitzer, keine Ausrichtung; Typ als String-`switch` |

Inhaltlich gleich: Karosserie, `NORMAL_MOTOR`, Reifen (Offroad: 4× `OFFROAD_TIRE`; Truck: **6×** `STANDARD_TIRE`; sonst 4× `STANDARD_TIRE`), Stoßstange `FENDER_BASIC` **nicht** bei Truck und Sportwagen, `TANK_15L`, Halter.

**Ziel:** `DefaultVehicleParts.forBody(PartBody body, String plateText)` liefert die Liste; Regeln kommen aus der Karosserie (B4):
- Reifenanzahl = `body.wheelOffsets.length` (heute fest verdrahtet: Truck 6, sonst 4);
- Reifenart = `body.defaultTire()` (SUV groß, sonst klein);
- Stoßstange nur wenn `body.allowsBumper()`;
- Motor `NORMAL_MOTOR`, Tank `TANK_15L`, Halter immer.
- Die drei Aufrufer behalten ihre Eigenheiten (Position, Ausrichtung, Besitzer), nur die Liste kommt zentral.
- Der API-Weg bekommt (Entscheidung E3) ein leeres Kennzeichen-Item, damit Fahrzeuge aus dem API-Weg und aus dem Spawn-Item gleich aufgebaut sind.

Zusatz: `VehiclePurchaseHandler` nutzt künftig `ItemSpawnVehicle.getBodyPart()` (neuer Getter) statt der Kette `spawnVehicleItem == ModItems.SPAWN_VEHICLE_…`; `VehicleAPIImpl` nutzt `BodyType.fromKey(type)` statt `switch`.

### B2. Zwei Werkstatt-Nachrichten mit identischer Logik

| Nachricht | Netz-ID | Zeilen | Wird gesendet? |
|---|---|---|---|
| `MessageWorkshopCheckout` | 19 | 388 | **ja** (2 Aufrufe) |
| `MessageWorkshopUpgrade` | 17 | 329 | **nein** (0 Aufrufe) |
| `MessageWorkshopPayment` | 16 | 175 | **nein** (0 Aufrufe) |

`Upgrade` und `Checkout` enthalten dieselben Hilfsmethoden `getMotorByLevel`, `getTankByLevel`, `getTireByIndex`, `getFenderByLevel` (der Motor-Vergleich ist wörtlich gleich). Die beiden toten Nachrichten sind Altlast der älteren Werkstatt (Block C).
**Ziel:** Hilfsmethoden einmal in `WorkshopPartCatalog` (Motor-/Tank-/Reifen-/Stoßstangen-Stufe → `Part`), `Checkout` nutzt sie; `Upgrade`/`Payment` entfallen (C2).

### B3. Sonderfälle per `instanceof` und Namens-Text (vollständige Liste)

| # | Stelle | Prüfung | Bedeutung | Ersatz (Methode an `PartBody`) |
|---|---|---|---|---|
| 1 | `MessageWorkshopCheckout:154` | nicht Truck und nicht Luxus | Stoßstange erlaubt | `allowsBumper()` |
| 2 | `GuiWorkshop:378`, `648`, `754` | `!isTruck && !isSport` | Stoßstangen-Bereich sichtbar | `allowsBumper()` |
| 3 | `GuiWorkshop:364-367`, `394-397` | `isTruck` | Container-Tab/-Knöpfe | `supportsExternalContainer()` |
| 4 | `MessageContainerOperation:64` | `instanceof PartTruckChassis` | Container nur für Truck | `supportsExternalContainer()` |
| 5 | `PartContainer:33,38`, `PartTankContainer:33,38` | `instanceof PartTruckChassis` | Container-Validierung | `supportsExternalContainer()` |
| 6 | `EntityGenericVehicle:463` | `instanceof PartTruckChassis` | Außen-Slots nur mit Container | `supportsExternalContainer()` |
| 7 | `EntityGenericVehicle:266` → `MessageOpenTireChange` → `GuiTireChange` | `isTruck` | Jahreszeitenwechsel nicht für Truck | `supportsSeasonTireSwap()` |
| 8 | `GuiWorkshop:380`, `687`, `848` | `!isTruck` | Reifen-Saisonwechsel-Knopf | `supportsSeasonTireSwap()` |
| 9 | `PartTruckChassis.validate` (`PartTransporterBack`) | Truck-spezifisch | zweiter Container-Typ | im Truck belassen (Teil der Klasse) |
| 10 | `PartBumper.validate` | zählt `PartChassisBase` | Stoßstange braucht Chassis | `allowsBumper()` zusätzlich prüfen |
| 11 | `ItemSpawnVehicle:54,59` | `== OFFROAD_CHASSIS`/`TRUCK_CHASSIS` | Reifenart/-anzahl | `defaultTire()`, Radzahl |
| 12 | `GuiWorkshop:1054,1127`, `MessageWorkshopCheckout:315`, `MessageWorkshopUpgrade:282` | Name enthält „transporter“ | **Reifensatz** (Straße oder Gelände) | `tireSetClass()` / `defaultTire()` |
| 13 | `PartOffroadChassis.canFitWheel` | große Reifen | Reifenpassung | `requiredWheelClass()` (ersetzt `canFitWheel`) |

Neue Methoden (alle mit Standardwert in `PartBody`, Überschreibung nur dort, wo es abweicht):
`allowsBumper()` (Standard `true`, Truck und Sportwagen `false`) · `supportsExternalContainer()` (nur Truck) · `supportsSeasonTireSwap()` (alle außer Truck) · `defaultTire()` / `requiredWheelClass()` (SUV groß, sonst klein) · `defaultWheelCount()` (= Radpositionen).

### B4. Umsetzungsschritte B (jeweils ein Commit, vorher Tests)

1. Test `BodyRulesTest`: legt für **jede** Karosserie die heutigen Werte fest (Reifenzahl/-art, Stoßstange, Container, Saisonwechsel, Reifensatz).
2. Methoden an `PartBody` + Überschreibungen, Test grün (Verhalten identisch).
3. Aufrufer 1–11 umstellen, Test grün.
4. `DefaultVehicleParts` + Umstellung der drei Spawn-Stellen, Test „alle drei Wege liefern dieselbe Liste“ (Kennzeichen-Unterschied bewusst).
5. `WorkshopPartCatalog` einführen, `Checkout` darauf umstellen.
6. Punkt 12 (Reifensatz) **nach** Klärung von C5 umstellen.

---

## C. Toter Code und Fehler

### C1. Mixin-Konfiguration: vermutlich nie geladen (wichtigster Fund)

Befund:
- `src/main/resources/schedulemc.mixins.json` listet nur `vehicle.mixins.GuiMixin` und `vehicle.mixins.SoundOptionsScreenMixin`.
- Weder `mods.toml` (kein `[[mixins]]`) noch das Jar-Manifest in `build.gradle` (kein `MixinConfigs`) verweisen auf diese Datei.
- `vehicle/MixinConnector` (einziger Verweis im Code) lädt `vehicle.mixins.json`, **die Datei gibt es nicht**; außerdem ist die Klasse nirgends als Connector eingetragen.
- Im Code gibt es weitere Mixin-Klassen (mapview), die in der JSON **nicht** stehen: `AccessorEnderDragonRenderer`, `MixinInGameHud`, `MixinWorldRenderer`, `MixinChatHud`, `MixinRenderPipelines`; drei `APIMixin…`-Klassen sind auskommentiert. README und `docs/PROJECT_STRUCTURE.md` nennen `MixinConnector` als Mixin-Integration.
- `compatibilityLevel` steht auf `JAVA_8`, `mixins`-Liste leer.

Folge (wahrscheinlich, **im Spiel prüfen**): (1) Die XP-Leiste verschwindet im Fahrzeug nicht (GuiMixin), (2) in den Sound-Optionen fehlt der Regler „Fahrzeuge“ (SoundOptionsScreenMixin), (3) die Mapview-Mixins wirken nicht. `require = 0` in beiden Injektionen sorgt dafür, dass es **keinen Fehler** gibt, nur keine Wirkung.

Prüfung vor jeder Änderung:
1. Im Spiel Sound-Optionen öffnen (Regler „Vehicles“ vorhanden?), im Fahrzeug sitzen (XP-Leiste weg?), `latest.log` nach „Mixin“/„schedulemc.mixins“ durchsuchen.
2. Falls nichts davon wirkt: Konfiguration korrekt anmelden (`[[mixins]] config="schedulemc.mixins.json"` in `mods.toml`, Forge 47 unterstützt das) **oder** `MixinConfigs` im Manifest. `MixinConnector` danach löschen.
3. Mapview-Mixins einzeln bewerten (aktivieren oder entfernen) — das ist **eigener Plan** (Mapview), hier nur vermerkt.

Entscheidung E1: Aktivieren (Wirkung wiederherstellen) oder bewusst entfernen?

### C2. Tote Netzwerk-Nachrichten

| Klasse | Zeilen | Beleg |
|---|---|---|
| `MessageWorkshopPayment` | 175 | nur in `vehicle/Main` registriert (ID 16), nirgends erzeugt |
| `MessageWorkshopUpgrade` | 329 | nur in `Main` registriert (ID 17), nirgends erzeugt |

Aktion: Klassen löschen, Registrierung in `Main` entfernen, die IDs 16/17 als „frei, nicht wiederverwenden“ kommentieren. Vorher Gegenprobe über Reflection/API (keine Treffer außerhalb `vehicle/net/` und `Main`). Wirkung: −504 Zeilen, Doppelcode B2 verschwindet gleichzeitig.

### C3. Weitere tote Stellen (Beleg → Aktion)

| Fund | Beleg | Aktion |
|---|---|---|
| `vehicle/MixinConnector` | zeigt auf nicht vorhandene Datei, nirgends eingetragen | löschen (nach C1) |
| `vehicle/util/UniqueBlockPosList` | 0 Verweise im gesamten Projekt | löschen |
| `Main()` (Legacy-Konstruktor) | einziger Aufruf `new Main(modEventBus)` in `ScheduleMC:197` | Konstruktor ohne Argument löschen |
| `Main.onRegisterCommands` | Körper leer („CommandVehicleDemo requires JEI“) | Methode samt `@SubscribeEvent` löschen |
| `models/item/bio_diesel.json` | kein Item, kein Verweis | löschen |
| `models/item/worker_spawn_egg_model.json` | kein Spawn-Ei registriert | löschen |
| `models/item/path_staff.json` + `path_staff_model.json` | kein Item `path_staff`, nur die zwei Dateien verweisen aufeinander | löschen |
| `textures/gui/gui_generator.png` | kein Verweis | löschen |
| `textures/gui/apps/README.md` | liegt im Texturordner (landet im Jar) | nach `docs/` verschieben |
| Lang-Waisen `vehicle_name.sports/.truck/.van/.limousine` (+ `short_name`) | Code sucht diese Schlüssel nie | löschen nach A-Schritt 7 |
| `"delivery"`-Zweig in 4 Stellen | es gibt keine Karosserie mit diesem Namen | verschwindet mit B3-12 |
| Netzwerk-IDs 5, 7, 8, 9, 11, 12, 15 | nicht vergeben | als „reserviert/frei“ dokumentieren |

Regel wie beim Tooltip-Aufräumen: **vor jedem Löschen** Code-, Resource- und Lang-Suche (inkl. zusammengesetzter Namen), danach Syntaxcheck und Lang-Parität. Die 16 Farb-Texturen (`vehicle_*_red/blue/…`) sind **nicht** tot, sie werden aus dem Farb-Suffix zusammengesetzt.

### C4. NPC-Fahrzeug lädt eine fehlende Textur

- `NPCVehicleLayer` verwendet `vehicle_wood_white.png` (Standard und Farbe 0), die Datei heißt aber `vehicle_wood_oak.png`.
- Folge: Ein weißes NPC-Fahrzeug erscheint mit der „fehlenden Textur“ (pink/schwarz). Die anderen vier Farben sind in Ordnung.
- Sofort-Fix (eigener kleiner Commit, vor allem anderen): Pfad auf `vehicle_wood_oak.png` stellen. Danach (A-Schritt 3) kommt die Textur aus `BodyType.LIMOUSINE.texture(color)`, und die Datei heißt `vehicle_limousine_white.png`.
- Zusätzlich: Das Layer hat Modell, Skalierung und Sitz-Offset fest eingebaut. Beim Umbau auf `BodyType` die Werte (Skalierung 0,7; Sitz −0,378) aus `PartLimousineChassis` lesen.

### C5. Reifen-Auswahl in der Werkstatt: vermutlich vertauscht (im Spiel prüfen)

Befund:
- `getTireByIndex` (Checkout, Upgrade) und `GuiWorkshop.getTireNameByIndex/getCurrentTireIndex` halten `isTruck` für wahr, wenn der Karosserie-Schlüssel „transporter“ enthält, also für den **Truck**. Dann bieten sie die **großen** Reifen (Offroad/All-Terrain/Heavy-Duty).
- Die Reifen-Validierung (`PartTireBase.validate` → `PartBody.canFitWheel`) lässt große Reifen aber **nur beim SUV** (`PartOffroadChassis`) zu, der Truck nimmt nur kleine.
- Gleichzeitig bekommt der Truck beim Spawn `STANDARD_TIRE` (klein), der SUV `OFFROAD_TIRE` (groß).

Mögliche Folgen: Im Werkstatt-Reifen-Upgrade bekommt der **Truck** große Reifen angeboten (Validierungsfehler „falscher Reifentyp“) und der **SUV** kleine (ebenfalls abgelehnt). Es kann sein, dass die Vorschau gar nicht das ausgibt, was ich lese; ich habe den Lauf nicht im Spiel gesehen.

Prüfung im Spiel: SUV und Truck in die Werkstatt, Reifen-Upgrade wählen, Checkout, Fahrzeug starten (`isValid`-Meldung beachten).
Behebung (nach Bestätigung): `defaultTire()`/`requiredWheelClass()` aus der Karosserie benutzen statt des Namens. Der Reifensatz folgt dann automatisch der Regel „passt die Karosserie?“, ohne Namenserkennung.

### C6. Kleinere Beobachtungen

- `VehiclePurchaseHandler`: Zierzeilen und „🚗“ als `Component.literal` (Emoji wird in der Minecraft-Schrift nicht dargestellt) → übersetzbare Zeile ohne Emoji.
- `VehicleFactory`: Teileliste auf 15 Plätze begrenzt (`i < 15`) → Konstante benennen und im Test absichern.
- `SoundOptionsScreenMixin` benutzt `options.generic_value`/`options.percent_value` (Vanilla-Schlüssel, korrekt, aber nur wirksam, wenn C1 gelöst ist).

---

## D. Reihenfolge (alle Commits einzeln, jeweils baufähig)

| # | Schritt | Block | Verhaltensänderung |
|---|---|---|---|
| 1 | NPC-Textur-Sofortfix | C4 | NPC-Fahrzeug weiß wieder sichtbar |
| 2 | Tests `BodyRulesTest`, `NetworkIdTest`, `VehicleAssetsTest` | B/A | keine |
| 3 | Mixin-Prüfung im Spiel, Entscheidung E1, Konfiguration reparieren **oder** entfernen | C1 | ggf. XP-Leiste/Sound-Regler wirken |
| 4 | Tote Nachrichten, `MixinConnector`, `UniqueBlockPosList`, leere Methoden in `Main` | C2/C3 | keine |
| 5 | Orphan-Assets entfernen, Lang-Waisen vorerst lassen | C3 | keine |
| 6 | Methoden an `PartBody`, Aufrufer umstellen (B3 1–11) | B3 | keine |
| 7 | `DefaultVehicleParts`, `WorkshopPartCatalog`, `getBodyPart()` | B1/B2 | API-Fahrzeug erhält Kennzeichen-Item (E3) |
| 8 | Reifen-Auswahl nach Regel statt Name (C5, B3-12) | C5 | Behebung des vermuteten Fehlers |
| 9 | `BodyType`, Dateien umbenennen, Klassen/Konstanten/Config/Preise/Lang | A | keine, außer Standard-Config bei geänderten Pfaden |
| 10 | Aliase, Lang-Waisen entfernen, Docs/Wiki | A | keine |

---

## E. Prüfung

**Automatisch** (nach jedem Schritt): Syntaxcheck, `check_hardcoded_text.py`, `check-german-strings.sh`, `quality_guard.sh`, `check-world-paths.sh`, Lang-Parität en/de, Unit-Tests (neu: `BodyRulesTest`, `NetworkIdTest`, `VehicleAssetsTest`: alle Texturen/Modelle/Lang-Schlüssel/Preise je `BodyType` vorhanden).
**Bei dir** (`./gradlew build test` und Spiel), Liste kommt in `docs/TODO_USER_VERIFICATION.md`:
1. Alle 5 Karosserien × 5 Farben sichtbar (Weiß, Schwarz, Rot, Blau, Gelb), auch als NPC-Fahrzeug.
2. Werkstatt: Teile, Reifen (SUV und Truck gesondert), Stoßstange, Lack, Container (nur Truck), Saisonwechsel.
3. Händlerkauf, Spawn-Item, Preise, Level-Sperren, Preis-Screen mit neuen Namen.
4. Sound-Regler „Fahrzeuge“ und XP-Leiste im Fahrzeug (Mixin).
5. Alte Welt laden: vorhandene Fahrzeuge unverändert (Alias der Part-IDs), Konfig-Werte der Fahrzeuge prüfen (neue Pfade).
6. Mehrspieler/dedizierter Server.

---

## F. Risiken

| Risiko | Gegenmaßnahme |
|---|---|
| Umbenennung der Part-IDs macht vorhandene Fahrzeuge unsichtbar | Alias, Test, der alte IDs auflöst |
| Texturumbenennung → Rosa-Schwarz-Textur | `VehicleAssetsTest` prüft alle Pfade vor dem Merge |
| Reifen-Umbau ändert Auswahl in der Werkstatt | erst im Spiel prüfen (C5), Test auf Regel „passt die Karosserie“ |
| Mixin aktivieren hat Nebenwirkungen (z. B. Mapview-Mixins) | nur die zwei Fahrzeug-Mixins aktivieren, Mapview getrennt |
| Löschen eines scheinbar toten Assets, das dynamisch geladen wird | Gegenprobe wie bei den Tooltips (Code, Resources, Lang, zusammengesetzte Namen) |
| Netzwerk-IDs verschieben sich | IDs nicht neu nummerieren, nur Lücken dokumentieren |

---

## G. Entscheidungen, die ich von dir brauche

| # | Frage | Empfehlung |
|---|---|---|
| E1 | Mixins aktivieren (XP-Leiste im Fahrzeug aus, Sound-Regler) oder entfernen? Erst im Spiel prüfen, ob sie heute wirken | Aktivieren, wenn sie heute nicht wirken; Mapview getrennt |
| E2 | Alias für alte Part-IDs (`luxus_chassis`, `offroad_chassis`)? | Ja |
| E3 | API-`spawnVehicle` bekommt ein Kennzeichen-Item wie die anderen Wege? | Ja |
| E4 | Config-Pfade (`vehicle.parts.luxus_chassis.*` → `sports_car_chassis`) wirklich ändern? (Alte Welt-Config fällt auf Standardwerte zurück) | Ja, einmal sauber, mit Hinweis in der TODO-Liste |
| E5 | Reifen-Auswahl (C5): nach Prüfung im Spiel direkt korrigieren? | Ja |
| E6 | Reihenfolge D so in Ordnung (zuerst Fehler/Ballast, dann Duplikate, zuletzt Namen)? | Ja |
