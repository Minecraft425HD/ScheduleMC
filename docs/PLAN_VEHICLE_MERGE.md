# Plan: Neuen Fahrzeugmod mit ScheduleMC verschmelzen

Stand: 2026-12-25 (Version 3, mit deinen Anmerkungen) · Status: **Plan, noch nichts umgesetzt.**
Quelle: `C:\Users\lucka\Downloads\Fahrzeuge_Mod` (Mod `fahrzeuge` 1.0.0) · Ziel: Paket `de.rolandsw.schedulemc.vehicle`
Folgeplan (TODO): [Boots- und Flugzeughändler](PLAN_BOAT_AIRCRAFT_DEALERS.md)

## 1. Ergebnis in einem Satz

Die 17 neuen Fahrzeuge ersetzen die 5 alten vollständig. Alles, was die alten Fahrzeuge in der Mod können
(Tanken, Schlüssel, Kennzeichen, Ausbauten, Werkstatt, Abschleppen, Händler, Missionen, Polizei, NPC-Fahrten),
funktioniert mit den neuen. Weg fallen CoreLib, das Zusammensetzen aus Einzelteilen, die Stoßstangen, die Container
und das Zerlegen oder Aufnehmen von Fahrzeugen.

## 2. Bestandsaufnahme

### 2.1 Neuer Mod (ca. 7.000 Zeilen, davon ca. 5.000 erzeugter Modellcode)

| Bereich | Inhalt |
|---|---|
| Fahrzeuge | 15 Landfahrzeuge (u. a. Motorrad, Quad, Polizei, Krankenwagen), Boot, Flugzeug |
| Fahren | Client des Fahrers rechnet (wie beim Boot), Stufen fahren, Wheelie, Flugzeug hebt ab |
| Kollision | Hitbox aus vielen Kästen (Multipart), passt zur Form; Fahrzeuge stoßen aneinander |
| Sitze | 2 bis 4 je Fahrzeug, Insassen neigen sich mit |
| Darstellung | eigenes Quadermodell mit Glas, drehende Räder, Lenkrad, Propeller, Auspuffrauch, Außenkamera |
| Sonstiges | Hupe (Taste H), Setzen per Item, Abbauen durch Draufschlagen (Item zurück) |
| Test | eingebauter Selbsttest, der je Fahrzeug alle Funktionen im Spiel durchspielt |
| **Fehlt** | Speichern (außer Position/Drehung), Besitzer, Schlüssel, Tank, Motorstart, Batterie, Schaden, Kofferraum, Lack, Kennzeichentext, Werkstatt, Motorgeräusche |

Die Modelle sind laut Kommentar aus `.bbmodel`-Dateien mit `entity.js` erzeugt. **Diese Quellen liegen nicht im Ordner.**
Gebraucht werden sie nur, wenn die Modelle später geändert werden sollen.

### 2.2 Vorhandenes System (107 Dateien, ca. 15.000 Zeilen)

Ein Entity-Typ, zusammengesetzt aus Teilen (Karosserie, Motor, Reifen, Tank, Stoßstange, Container, Kennzeichen),
gezeichnet mit CoreLib-OBJ-Modellen, Steuerung über eigene Pakete, Server rechnet die Bewegung.

Funktionen: Motorstart mit Batterie (R), Sprit nach Strecke und Leerlauf, Öl, Temperatur, Schaden und Alterung nach
Kilometerstand, Rauch, Kollisionsschaden an Fahrzeug und Lebewesen, Hupe, Motorgeräusche, Kofferraum,
Truck-Container (Items/Flüssigkeit), Schlüssel und Abschließen, Kennzeichen, 5 Lackfarben, Sommer-/Winterreifen
(Wagenheber), Reparaturset, Kanister, Zapfsäule mit Rechnung, Werkstatt (Reparatur, Batterie, Öl, Motor, Tank,
Reifen, Stoßstange, Farbe, Container), Händler mit Stellplätzen, Abschlepphof, Wiedereinsteigen nach Neuanmeldung.

### 2.3 Verknüpfungen mit dem Rest der Mod

| Stelle | Nutzt | Anpassung |
|---|---|---|
| `towing/` (Anfrage, App, Hof) | Besitzer, Schaden, Motor, Kennzeichen, Teleport, Hof-Status | neues Entity; Liege- und Abstellplätze für Boot und Flugzeug kommen mit den Händlern (TODO) |
| `mission/scenario` `TravelBlocks`, `CrimeBlocks`, `CombatBlocks` | Fahrzeugtyp über Karosserieklasse, Tempo, Sprit, Schaden | Kategorie je Fahrzeugtyp statt Klasse |
| `gang/scenario`, `ScenarioEditorScreen` | Auswahlliste `vehicle_type` | Liste + Übersetzungen anpassen |
| `MissionEventBridge` | gefahrene Kilometer | unverändert möglich |
| `npc` Händler (`MerchantShopDefaults`, `PurchaseItemPacket`, `MerchantShopScreen`, `OpenMerchantShopPacket`) | Fahrzeug-Items, Kauf, Tankrechnung | neue Items, Sortiment, Verkaufsgrenze |
| `npc/driving`, `NPCVehicleLayer`, `NPCSirenLayer` | altes OBJ, Farbe | neue Modelle, NPC sitzt, Blaulicht und Staatskennzeichen am Polizeiauto |
| `npc/events` `PoliceVehiclePursuit`, `TrafficViolationHandler` | Anfahren von NPCs als Straftat | Anfahrschaden muss erhalten bleiben |
| `npc/items/EntityRemoverItem` | Klick auf Fahrzeug | Treffer auf Hitbox-Teil → Elternfahrzeug |
| `weapon/` Kugeln, Granaten | treffen Entities | dürfen Fahrzeuge nicht „abbauen“ |
| `warehouse/`, `delivery/` | Lagerbestand und Lieferungen | Fahrzeuge höchstens 20 je Modell, mit Einkaufspreis |
| `world/CityBuilder`, `CityPopulator` | Zapfsäulen, Händler-/Hof-Stellplätze, Lagerbestand | Stellplätze drehen (siehe 7) |
| `economy` (`EconomyController`, `ItemCategory`), `config` (Preise, `ModConfigHandler`, Config-Screens) | Preis-Schlüssel `VEHICLE_*` | neue Schlüssel je Fahrzeug |
| `level/Unlockable` | Level-Sperren | tatsächlich prüfen (heute wirkungslos) |
| `client/SmartphoneKeyHandler` | Handy bei laufendem Motor gesperrt | neues Entity |
| `ScheduleMC`, `ModCreativeTabs`, `WorldLifecycle`, Speicher-Manager | Registrierung, Laden/Speichern | neue Registrierung |
| `vehicle/` Zapfsäule, Werkstatt, `FuelBillManager`, `FuelStationRegistry`, `VehicleSpawnRegistry`, `VehicleOwnershipTracker` | bleiben | Fahrzeugzugriffe anpassen; Werkstatt erkennt nach Fahrzeuggröße |

## 3. Architektur der Verschmelzung (von dir bestätigt)

**Basis ist das neue Entity (Modelle, Fahrphysik, Sitze, Hitbox). Die Funktionen der alten Komponenten werden darauf
übertragen.**

- `VehicleType` (Enum, aus `Fahrzeugtyp` + `FahrzeugDaten`): Maße, Sitze, Fahrwerte, Kategorie (für Missionen),
  Kofferraum-Plätze, Tankgröße, Reifenfamilie, Lackierbarkeit, Schild-Flächen, Motorklang.
- Ein Entity-Typ je Fahrzeug (wie im neuen Mod), eine gemeinsame Basisklasse mit Komponenten
  (`Fuel`, `Battery`, `Damage`, `Security`, `Inventory`).
- **Bewegung rechnet der Client des Fahrers** (ruckelfrei auch mit Ping). Der Server prüft mit:
  Motor aus / kein Sprit / in der Werkstatt gesperrt → Position zurücksetzen; unplausibles Tempo → zurücksetzen.
  Sprit, Kilometer, Temperatur, Anfahrschaden rechnet der Server aus der tatsächlichen Bewegung.
  Werte, die der Client zum Fahren braucht (Motor an, Höchsttempo, Sperre), werden synchronisiert.
- Geparkte Fahrzeuge rechnet der Server (Schwerkraft, Wasser).
- Alle Bezeichner, Registry-Namen, Sprach-Schlüssel, NBT-Schlüssel und Asset-Namen auf **Englisch** (CLAUDE.md).
  Deutsche Werte bleiben in `de_de.json`, Kommentare dürfen deutsch sein.

### 3.1 Funktionsabgleich

| Funktion | Heute | Neu nach Umbau |
|---|---|---|
| Fahren WASD, Sprung, Sprint | eigene Tasten | Minecraft-Bewegungstasten (respektiert deine Belegung) |
| Motor starten (R), Batterie | ja | übertragen |
| Fahrzeug-Menü (I), Kofferraum (Shift+Rechtsklick) | ja | übertragen |
| Hupe (H) | Sound | vorhandener Hup-Sound, Tonhöhe je Fahrzeugtyp; Note-Block-Hupe entfällt |
| „Gerade ausrichten“ (Leertaste) | ja | **entfällt** (Leertaste = Steigen beim Flugzeug) |
| Motorgeräusche (3 Motoren) | ja | übertragen, je Motorstufe |
| Sprit, Zapfsäule, Kanister, Rechnung | ja | übertragen; Erkennung an der Zapfsäule über die Hitbox-Teile |
| Schaden, Öl, Temperatur, Alterung, Rauch, Crash | ja | übertragen |
| Anfahren von Lebewesen | ja | übertragen (mit Schadensquelle für Polizei) |
| Schlüssel, Abschließen | ja | übertragen |
| Kennzeichen | ja | übertragen, für alle Fahrzeuge (siehe 3.3) |
| Lackfarben (5) | 5 Texturen | 5 Farbvarianten werden erzeugt; Polizei und Krankenwagen fest |
| Motor-, Tank-, Reifen-Ausbau | ja | erhalten (siehe 3.2) |
| Stoßstangen-Ausbau | nur Optik | **entfällt** |
| Container am Truck (Items/Diesel) | ja | **entfällt**, dafür mehr Kofferraum |
| Fahrzeug zerlegen (Reparaturset) | ja | **entfällt** (siehe 3.4) |
| Werkstatt, Abschlepphof, Versicherungen | ja | übertragen |
| Wiedereinsteigen nach Anmelden | ja | übertragen |
| Wheelie, Boot, Flugzeug, mehr Sitze | – | neu |

### 3.2 Ausbauten (ohne Stoßstange und Container)

| Ausbau | Stufen | Gilt für |
|---|---|---|
| Motor | 1–3, ändert Tempo, Beschleunigung, Verbrauch, Klang (wie heute) | alle 17, auch Boot und Flugzeug |
| Tank | 1–3 | alle 17 |
| Reifen Straße | Standard, Sport, Premium, Winter; Sommer-/Winterwechsel mit Wagenheber | PKW, Transporter, Motorrad, Polizei, Krankenwagen |
| Reifen Gelände | Offroad, Allterrain, Heavy Duty (ganzjährig) | SUV, Geländewagen, Offroader, beide Pickups, Quad |
| Lack | weiß, schwarz, rot, blau, gelb | alle außer Polizei und Krankenwagen |

Boot und Flugzeug haben keinen Reifenausbau. Ausbauten werden als Werte am Fahrzeug gespeichert; die vorhandenen
Reifen-Items bleiben.

Weil die Container wegfallen, hätte der Transporter keinen Laderaum mehr. Er bekommt deshalb 12 Kofferraum-Plätze
(so viele hat heute der Container), die Pickups je 6.

### 3.3 Kennzeichen (gleiche Logik wie heute)

- **Vergabe:** 3 Buchstaben aus dem Spielernamen (Umlaute umgewandelt, notfalls mit X aufgefüllt) + laufende Nummer
  mit eigenem Zehnerblock je Spieler, z. B. `MIN-001`. Gespeichert wie bisher im `VehicleOwnershipTracker`.
- **Gilt für alle Fahrzeuge, auch Boot und Flugzeug.** Beim Kauf als Item steht das Kennzeichen schon im Item.
- **Staatskennzeichen:** Polizeiauto `ST-P 001`, Krankenwagen `ST-R 001`, fortlaufend. Kann nie mit einem
  Spielerkennzeichen zusammenfallen (dort stehen immer 3 Buchstaben vor dem Strich). Auch das Polizeiauto der NPCs
  zeigt eines.
- **Schild-Item entfällt:** Man bekam es nur durch Zerlegen eines Fahrzeugs. Jedes Fahrzeug behält sein Kennzeichen.
- **Anzeige:** 12 Modelle haben Schilder vorne und hinten, Motorrad und Quad hinten. Offroader bekommt vorne eines
  dazu. **Boot und Flugzeug haben im Modell keine Schilder, sie werden ergänzt** (Boot: beide Seiten am Bug,
  Flugzeug: beide Rumpfseiten). Die aufgemalten Platzhalter-Striche in den Texturen werden durch ein leeres weißes
  Schild ersetzt, darauf kommt der Text.

### 3.4 Fahrzeuge kann niemand aufnehmen

- **Kein Spieler**, auch nicht der Besitzer oder ein Admin, kann ein aufgestelltes Fahrzeug wieder zum Item machen:
  nicht durch Draufschlagen, nicht mit dem Reparaturset.
- Waffen und Explosionen beschädigen Fahrzeuge nur. Auch bei vollem Schaden bleibt das Fahrzeug stehen und kann
  repariert oder abgeschleppt werden.
- Das Reparaturset bleibt zum Reparieren im Fahrzeug-Menü (wie heute ab 90 % Schaden).
- Ein Admin kann ein verirrtes Fahrzeug mit dem vorhandenen Entfernen-Werkzeug **löschen**. Dabei entsteht kein Item.
- Items gibt es nur zum erstmaligen Aufstellen (Kreativmenü, später Boots- und Flugzeughändler).

## 4. Sortiment, Preise und Verfügbarkeit

Die alten Fahrzeuge werden so ersetzt: Limousine → Kleinwagen, Van → Kombi, Truck → Transporter,
SUV → SUV, Sportwagen → Sportwagen.

| Fahrzeug | Preis € | Level | Kofferraum | Verkauf | je Tag / Woche |
|---|---|---|---|---|---|
| Motorrad | 3.000 | – | 0 | Autohändler | 2 / 6 |
| Quad | 4.000 | – | 2 | Autohändler | 2 / 6 |
| Kleinwagen | 5.000 | – | 4 | Autohändler | 2 / 6 |
| Kompaktwagen | 7.000 | – | 4 | Autohändler | 2 / 6 |
| Kombi | 7.500 | – | 6 | Autohändler | 2 / 6 |
| Pickup (klein) | 8.000 | – | 6 | Autohändler | 2 / 6 |
| SUV | 10.000 | 22 | 6 | Autohändler | 1 / 3 |
| Cabrio | 11.000 | 25 | 3 | Autohändler | 1 / 3 |
| Offroader | 11.000 | 22 | 4 | Autohändler | 1 / 3 |
| Transporter | 12.000 | 22 | 12 | Autohändler | 1 / 3 |
| Pickup (groß) | 12.500 | 22 | 6 | Autohändler | 1 / 3 |
| Geländewagen | 13.000 | 22 | 6 | Autohändler | 1 / 3 |
| Sportwagen | 15.000 | 25 | 3 | Autohändler | 1 / 2 |
| Motorboot | 20.000 | 25 | 6 | Bootshändler (TODO) | 1 / 2 |
| Flugzeug | 75.000 | 30 | 6 | Flugzeughändler (TODO) | – / 1 |
| Polizeiauto, Krankenwagen | – | – | 4 / 8 | nicht käuflich (Admin) | – |

**Lagerbestand:** höchstens **20 je Fahrzeugmodell** (heute 1.024). Die Stadt startet mit vollem Lager, die
Lieferung alle 3 Tage füllt nur bis 20 auf. Der Einkaufspreis ist wie bei anderen Waren 60 % des Verkaufspreises
(heute 5 € je Fahrzeug).

**Verkaufsgrenze:** Zusätzlich gelten die Zahlen „je Tag / Woche“ je Händler und Modell. Tag und Woche sind
**Minecraft-Tage** (1 Tag = 20 Minuten, Woche = 7 Tage). Der Stand wird gespeichert, die Zahlen sind in der Config
änderbar, und der Händler zeigt an, wie viele noch zu haben sind.

Bis es Boots- und Flugzeughändler gibt, sind Boot und Flugzeug nur über das Kreativmenü (Admin) zu bekommen.

## 5. Fahrtempo

Höchsttempo in km/h je Motorstufe. Der Sportwagen liegt mit dem besten Motor bei 54, alle anderen darunter.

| Fahrzeug | Motor 1 | Motor 2 | Motor 3 |
|---|---|---|---|
| Sportwagen | 40 | 47 | 54 |
| Motorrad, Polizeiauto, Flugzeug | 38 | 45 | 52 |
| Cabrio | 37 | 44 | 51 |
| Kleinwagen, Kompaktwagen | 36 | 42 | 49 |
| Kombi, Krankenwagen | 34 | 40 | 46 |
| SUV, Geländewagen, Offroader, beide Pickups | 31 | 36 | 42 |
| Transporter | 30 | 36 | 41 |
| Quad, Motorboot | 28 | 33 | 38 |

- Sportwagen, Kleinwagen, Kombi und Transporter fahren genau so schnell wie heute ihre Vorgänger (Sportwagen,
  Limousine, Van, Truck). Der SUV wird etwas schneller (heute 28 bis 38).
- Lenkung, Bremsen und Wheelie kommen aus dem neuen Mod. Flugzeug: Abhebetempo sinkt von 47 auf 26 km/h,
  Steig- und Sinkrate entsprechend.

## 6. Was entfernt wird

### CoreLib (Abhängigkeit komplett weg)

| CoreLib-Teil | Verwendung | Ersatz |
|---|---|---|
| `OBJModel*`, `OBJEntityRenderer` | Fahrzeug-, Teile- und NPC-Fahrzeugmodelle | neues Modellsystem |
| `net.Message`, `CommonRegistry` | 13 Pakete, Registrierung | Forge `SimpleChannel`, `DeferredRegister` |
| `ScreenBase`, `ClientRegistry` | 4 Menüs | `AbstractContainerScreen`, `MenuScreens` |
| `ConfigBase`, `DynamicConfig`, `TagUtils` | Fahrzeug-Config, Kraftstoffliste | `ForgeConfigSpec` |
| `ITickableBlockEntity`, `SimpleBlockEntityTicker`, `DirectionalVoxelShape`, `IItemBlock` | Zapfsäule, Werkstatt | kleine eigene Klassen |
| `ItemUtils`, `MathUtils`, `Rotation`, `CachedValue`, `DataSerializerItemList` | Hilfen | Vanilla bzw. entfällt |

Dazu: `build.gradle` (Abhängigkeit und Repository `maven.maxhenkel.de`), `mods.toml` (Pflicht-Abhängigkeit `corelib`).
Spieler und Server brauchen CoreLib danach nicht mehr.

### Code und Dateien
Teile-Klassen (`entity/vehicle/parts`, `VehicleFactory`, interne Teile-Items), Container samt Paket,
Werkstatt-Angebot und Flüssigkeitstank, das Zerlegen mit dem Reparaturset, alte Komponenten-Klassen nach dem
Übertragen, `GenericVehicleModel`, Steuer-/Zentrier-Pakete, Spieler-Skalierung beim
Rendern, Gras-Loot-Haken (Loot-Tabelle existiert nicht), Stoßstangen, ungenutzte Config-Werte, alte OBJ/MTL-Modelle,
Fahrzeug- und Radtexturen, alte Item-Icons und Sprach-Schlüssel, die Tests zu entfernten Klassen. Aus dem neuen Mod
nicht übernommen: `FahrzeugeMod`-Registrierung und eigener Namensraum.

## 7. Fehler, die dabei mit behoben werden

1. **Kein Schlüssel beim Kauf:** Überlebens-Spieler können ihr Fahrzeug nie abschließen (Schlüssel gibt es nur im
   Kreativmenü). → Kauf liefert Schlüssel.
2. **Jeder kann jedes Fahrzeug mitnehmen** (neuer Mod: Draufschlagen; heute: Reparaturset bei unverschlossenem
   Fahrzeug). → niemand mehr, siehe 3.4.
3. **Händlerbestand passt nicht:** Ohne Lager steht er auf 0, mit Lager wie in der Stadt füllt ihn die Lieferung auf
   1.024 je Modell, für 5 € je Fahrzeug. Gehört der Autohandel einem Spieler, kann er zu diesem Preis nachbestellen.
   → höchstens 20 und 60 % Einkaufspreis, siehe 4.
4. **Level-Sperren wirkungslos** (nur in der App angezeigt). → Händler prüft sie.
5. ~~Spritpreis wird 100-fach falsch angezeigt~~ — beim Umsetzen geprüft: kein Fehler. Angezeigt wird 10 € je
   1.000 mB, und so wird auch abgerechnet.
6. **NPC-Fahrzeuge in Weiß ohne Textur** (`vehicle_wood_white.png` fehlt). → entfällt mit neuen Modellen.
7. **Stellplätze zu eng für die neuen Größen:** Händler- und Hof-Stellplätze liegen 4 Blöcke auseinander und quer;
   4,8 Blöcke lange Fahrzeuge überlappen. → Ausrichtung längs, im Stadtbau anpassen.
8. **Tank-Namen** „15L/30L/50L“ bei 5,5/7,5/10 Litern.
9. **Abschlepp-App zeigt fremde Fahrzeuge**, deren Kennzeichen mit denselben 3 Buchstaben beginnt (abschleppen
   lassen sie sich nicht). → Liste nach Besitzer.

## 8. Umsetzung in Phasen (jede endet mit grünem Build und eigenem Commit)

| Phase | Inhalt | Fertig, wenn |
|---|---|---|
| 0 | Heutige Änderungen committen, neuer Branch `feature/vehicle-merge` | Stand gesichert |
| 1 | Neuen Mod ins Paket übernehmen, auf Englisch umbenennen, Namensraum `schedulemc`, Assets, Schild-Flächen (auch Boot, Flugzeug), Farbvarianten; alte Fahrzeuge noch parallel; Selbsttest übernehmen (nur Entwicklung) | Selbsttest für alle 17 grün (unsere Forge-Version 47.4.0) |
| 2 | Fahrzeugtypen, Speichern (NBT), Besitzer, Kennzeichen, Motorstart, Batterie, Sprit, Schaden, Alterung, Tempo, Anfahren, Server-Prüfung | dedizierter Server: fahren, tanken, Schaden, Cheat-Fälle abgewiesen |
| 3 | Bedienung: Kofferraum, Schlüssel, Kanister, Reparaturset, Wagenheber, Sounds; Aufnehmen unmöglich | alle Klick-Kombinationen geprüft |
| 4 | Verknüpfungen aus 2.3: Werkstatt mit den Ausbauten, Zapfsäule, Abschleppen, Händler mit Lager und Verkaufsgrenze, Stadt, NPC-Fahrten, Polizei, Missionen, Level, Preise, Menüs, Waffen | je Verknüpfung ein Test im Spiel |
| 5 | Altes entfernen, CoreLib raus, Sprache, Configs, Doku, Tests | Build ohne CoreLib, keine toten Verweise |
| 6 | Gesamtprüfung | siehe 9 |

**TODO danach:** Boots- und Flugzeughändler, siehe [eigener Plan](PLAN_BOAT_AIRCRAFT_DEALERS.md).

## 9. Prüfung

- **Selbsttest je Fahrzeug** (vorhandene Prüfungen): setzen, stehen/schwimmen, Hitbox von vier Seiten, einsteigen,
  alle Sitze, lenken, fahren, rückwärts, Speichern/Laden, Flug, Wheelie, Hupe, Rammen, Stufe, Wand, aussteigen.
  Ergänzt um: Besitzer, Kennzeichen, Schlüssel, Aufnehmen bei niemandem möglich (auch Waffen, Explosion, Besitzer,
  Admin), Sprit leer, Motor aus, jeder Ausbau, Höchsttempo je Motorstufe, Kofferraum, Farbe, Schaden.
- **Dedizierter Server** mit echtem Client und Testspielern: Verzögerung, zwei Fahrer, Mitfahrer, Neuanmeldung,
  Server-Neustart mit geparkten Fahrzeugen.
- **Leistung:** 20 Fahrzeuge, 20 Spieler, 60 NPCs; die Hitbox-Teile dürfen die Tickzeit nicht merklich erhöhen.
- **Bilder:** jedes Fahrzeug in jeder Farbe mit Kennzeichen, jedes Menü, Händler, Werkstatt, Zapfsäule.
- Unit-Tests für Fahrzeugtypen (jeder hat Item, Preis, Verkaufsgrenze, Übersetzung, Textur, Modell, Schild, Sitze),
  Kennzeichen-Vergabe, Lagergrenze und Verkaufsgrenze.
- Die Sprach-Prüfskripte brauchen Python (fehlt auf diesem PC); stattdessen eigene Suche nach deutschen Bezeichnern.

## 10. Risiken

- Client rechnet die Bewegung: ein manipulierter Client bleibt durch die Server-Prüfung begrenzt, nicht ausgeschlossen.
- Die Hitbox-Teile sind fest: NPCs können an geparkten Fahrzeugen hängen bleiben (wird geprüft).
- Grundstücksschutz beim Setzen (besonders Boot) wird geprüft.
- Alte Fahrzeuge und alte Fahrzeug-Items in bestehenden Welten verschwinden (keine Rückwärtskompatibilität,
  laut CLAUDE.md). Die Stadt danach mit `/city build` neu aufbauen.
