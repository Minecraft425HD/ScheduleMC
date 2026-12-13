# Plan v2: Polizeisystem nach dem Vorbild von GTA 5

> **Offene Punkte & Einschränkungen aller Phasen:** siehe [`POLICE_OPEN_ITEMS.md`](POLICE_OPEN_ITEMS.md).

Stand: 2026-12-13 · Status: **Analyse und Plan, noch nichts umgesetzt.** Ersetzt die erste Fassung (Commit `b7423a8`).
Ergänzt `docs/PLAN_CRIME_TRIGGERS.md` (Einzelanalyse der 14 Verbrechens-Typen).
Befunde sind gegen den Code geprüft. Was ich hier nicht im Spiel testen kann, ist als „im Spiel prüfen“ markiert.

---

## 0. Zuerst: Ich habe Polizei-Funktionen gelöscht, ohne es anzukündigen

Im Dead-Code-Commit `846448b` habe ich nie aufgerufene Polizei-Methoden entfernt. Das waren **fertig geschriebene, nur
nicht verdrahtete Funktionen** (genau das, was du schon einmal bemängelt hattest):

| Gelöscht | Was es war |
|---|---|
| `PoliceRoadblock.createRoadblock` (+ Breite/Höhe/Max-Konstanten) | Straßensperre aus Barrier-Blöcken, 3×2, Kreuzung, max. 2 pro Spieler |
| `PoliceBackupSystem.assignFlankingPositions`, `getFlankPosition`, `hasFlankPosition`, `clearFlankPositions` | Umzingeln über 4 Positionen (links/rechts/hinten, 15 Blöcke) |
| `PoliceVehiclePursuit.POLICE_SPEED_MULTIPLIER` | Tempofaktor Polizeiauto |
| `NPCPoliceData.removePatrolPoint`, `clearPatrolPoints` | Patrouillenpunkte entfernen |

Der Code liegt unverändert in `git show 846448b^:<Pfad>` und wird wiederhergestellt. Auch `PoliceRoadblock.tick` und
`PoliceVehiclePursuit.tick` werden im gesamten Code nirgends aufgerufen (schon vor meiner Löschung).
Künftig zeige ich solche Kandidaten **vor** dem Löschen.

---

## 1. Was heute da ist (Kurzfassung der Analyse)

Heutiger Ablauf: Tat → Sterne (zwei Wege, doppelt) → Polizist im 32-Block-Radius sieht **durch Wände** → Verwarnung (1–2★)
oder Verfolgung → 5 s in 2 Blöcken Abstand = Festnahme → 500 €/Stern und 60 s/Stern Haft → Verstecken 15 s/Stern löscht **alle** Sterne.

**Fehler, die unabhängig vom GTA-Ziel zuerst behoben werden müssen (Phase 1):**

| # | Befund |
|---|---|
| P1 | Zwei getrennte Verbrechenswege, Doppelzählung der Sterne und Rufstrafen, `CrimeRecord`-Historie lückenhaft |
| P2 | 14 `CrimeType`-Werte ohne Auslöser; MURDER wird als ARMED_VIOLENCE gemeldet; ASSAULT/AGGRAVATED unerreichbar (Wertebereich 0..1 gegen Schwellen 2.0/5.0) |
| P3 | Verstärkung (`callBackup`) wird erst **nach** der Festnahme gerufen, keine Obergrenze, jeder Polizist im Radius jagt gleichzeitig |
| P4 | „Doppelte Haftzeit“ wird nur im Fallback ohne Gefängnis angewendet, im Gefängnis ignoriert, obwohl sie dem Spieler gemeldet wird |
| P5 | Geldstrafe nur mit Portemonnaie in Slot 8; sonst zahlt der Spieler nichts |
| P6 | Verwarnungsstrafe wird berechnet und angezeigt, aber nie abgebucht |
| P7 | Verstecken löscht alle Sterne nach 15–75 s |
| P8 | Festnahme zahlt Kopfgeld an die UUID des Polizei-NPC; von Spielern ausgesetzte Kopfgelder verschwinden; Auto-Kopfgeld wächst bei jedem Verbrechen ab 3★ um 2000 € |
| P9 | Jede Verhaftung erfindet ein Verbrechen (Gerüchte, Angst, Rufstrafe) |
| P10 | Verfolgung per `navigation.moveTo` im Tick-Event parallel zu `PolicePatrolGoal`/`PoliceStationGoal` (im Spiel prüfen) |
| P11 | Erkennung nur per Radius, ohne Sichtlinie; gemeldete Taten schicken keine Polizei zum Tatort |
| P12 | Gefängnisflucht per Laufen wird serverseitig nicht geprüft (im Spiel prüfen) |
| P13 | `globalWantedLevel` wird bei jeder Festnahme auf den Wert eines einzelnen Spielers gesetzt |
| P14 | Strafen sind Sternformeln; Geldstrafe/Haft je Typ sind nur Anzeige; Kaution (1000 €/★) ist doppelt so hoch wie die Strafe (500 €/★) |
| P16 | 15 Polizei-Konfigoptionen werden von keinem Code gelesen (Warnung, Sperren, Sirene, Fahrzeugverfolgung, Tempolimit, Umzingeln, Beweis-Multiplikator …) |
| P18 | Deutsche Texte, die der Guard nicht findet (Fahrerflucht, Gerüchttexte, „Zeuge:“, „noch N Versuche uebrig“) |
| P20 | Keine Tests für Polizei-KI, Strafen, Verwarnung, Zeugen |

**Technische Ausgangslage für „wie GTA“ (alles geprüft):**

| Baustein | Ist-Zustand | Folge |
|---|---|---|
| Polizisten | feste, vom Admin gesetzte NPCs mit Wache/Patrouillenpunkten; **kein** dynamisches Spawnen | Director mit temporären Streifen nötig. Vorbild für Spawnen per Code: `CompanionManager` (`new CustomNPCEntity` + `addFreshEntity`) |
| NPC-„Fahren“ | **kein echtes Fahrzeug**: `NPCDrivingTask` setzt den NPC per `setPos` entlang eines Straßengraphen (0,6 Blöcke/Tick), keine Physik, keine Kollision | Sperren, Rammen, Einkesseln sind damit unmöglich |
| Echte Fahrzeuge | `EntityGenericVehicle` mit Physik, Reifen, Kennzeichen, Tank; **Fahrer ist fest `Player`** (`getDriver()`, 14 Aufrufe, `canPlayerDriveVehicle(Player)`); Eingaben (`setForward/Left/...`) existieren | KI-Fahrer braucht einen Umbau der Fahrer-Abstraktion; **erst als Prototyp prüfen** |
| NPC-Kampf | kein Angriffs-Goal, 20 HP, keine Waffe | Kampfmodul nötig. `WeaponBulletEntity` akzeptiert jeden `LivingEntity` als Schützen, Gummimunition (`AMMO_RUBBER`: Verlangsamung, Schwäche, 30 % Schaden) und Schalldämpfer existieren |
| Tod | `RespawnHandler`: Krankenhaus + Gebühr | entspricht „Wasted“, kann bleiben |
| Wahrnehmung | `PoliceSearchBehavior.hasLineOfSight`, Innenraum/Fenster-Erkennung | Sichtlinie vorhanden, **kein** Sichtkegel, keine Tageszeit, kein Gehör |
| Hubschrauber | **nicht vorhanden** (weder Entity noch Modell) | nur mit neuen Assets, siehe Phase 8 |
| Autolackiererei | `MessageWorkshopCheckout` (Lack, Reifen …) und Kennzeichen-Item | passt perfekt zu „Fahrzeug wechseln/umlackieren verwirrt die Polizei“ |

---

## 2. Verhalten wie in GTA 5 (Zielbild)

### 2.1 Wahrnehmung und Meldung
- **Ohne Zeugen kein Fahndungsstern.** Eine Tat zählt erst, wenn sie ein Polizist sieht oder ein Zeuge sie **meldet**.
- **Zeugen telefonieren:** Ein Zeuge braucht 3–6 s (Animation/Partikel), um die Polizei zu rufen. K.o., Tötung, Bedrohung
  oder Bestechung vor Ablauf bricht den Anruf ab (wie das Ausschalten eines Zeugen in GTA). Der Anruf wird im Chat/HUD des
  Täters sichtbar („Jemand ruft die Polizei“), damit Eingreifen möglich ist.
- **Sichtkegel statt Radius:** 120° Blickfeld, Sichtweite Tag 40 / Nacht 25 / Regen −20 %, Nahbereich 8 Blöcke rundum.
  Sichtlinie per Raycast (vorhanden). Fenster und offene Türen zählen wie heute.
- **Gehör:** Schüsse 60 Blöcke, **mit Schalldämpfer 15**, Explosionen 100, Handgemenge 20. Gehörte Ereignisse lösen
  „Ermitteln am Ort“ aus, nicht sofort Sterne.
- **Fahrzeug-Erkennung:** Die Polizei merkt sich **Kennzeichen und Lack**. Neues Kennzeichen oder Umlackieren in der Werkstatt
  setzt die Fahrzeugerkennung zurück; zu Fuß bleibt man erkannt, bis die Suche endet.

### 2.2 Stern-Logik (GTA-Prinzip)
- Sterne leuchten **dauerhaft**, solange Polizei dich sieht, und **blinken**, solange sie dich sucht (HUD-Änderung).
- Während einer Verfolgung steigen Sterne durch Verhalten: Polizist angreifen (+1), Polizist töten (+2), Polizeifahrzeug rammen/zerstören (+1),
  Festnahme verweigern/fliehen (+1), Schüsse in der Stadt (+1 bei Zeugen). Obergrenze 5.
- **Entkommen wie in GTA:** Erfolgreiches Entkommen entfernt **alle** Sterne, verlangt aber je Stufe mehr:

| Sterne | Außer Sicht seit | Außerhalb Suchradius | Suche dauert höchstens |
|---|---|---|---|
| 1 | 20 s | 40 Blöcke | 60 s |
| 2 | 30 s | 60 | 90 s |
| 3 | 45 s | 80 | 120 s |
| 4 | 60 s | 100 | 150 s |
| 5 | 90 s | 120 | 180 s |

  Der **Suchradius** wächst mit der Zeit seit der letzten Sichtung (Start 15 Blöcke um den letzten bekannten Ort, bis zum Maximum der Stufe)
  und wird dem Spieler auf der Karte (`mapview` ist vorhanden) als Kreis angezeigt, wie die Suchzone in GTA.
- Versteckorte: Gebäude ohne Sichtlinie zählt (wie heute), **Sperrzonen** (Government, Prison, Polizeiwache) bringen sofort 5★.

### 2.3 Polizeiaufgebot nach Stufe
| Sterne | Einheiten (gleichzeitig) | Verhalten | Waffen |
|---|---|---|---|
| 1 | 2 (1 zu Fuß, 1 Streifenwagen) | verwarnen, festnehmen, nicht schießen | Taser/Gummimunition |
| 2 | 4 | Verfolgung, bei Gegenwehr Schusswaffen, Deckung | Pistole |
| 3 | 6 | Verstärkung, Rammen/PIT, Straßensperre, Spike-Strip, Sperren vor dem Fahrzeug | Pistole, MP5 |
| 4 | 8 + **SWAT** | Umzingeln, Sperren ×2, Suche im Raster, gepanzerte Beamte (mehr HP) | MP5, Schrotflinte, AK |
| 5 | 12 + SWAT | **Schießbefehl**, kein Festnehmen, keine Verwarnung, keine Bestechung | AK, Schrotflinte, Granaten (optional) |

Alle Zahlen sind Startwerte in der Config.

### 2.4 Taktik
- **Zu Fuß:** anrufen („Stehen bleiben!“), annähern bis 2 Blöcke, festnehmen; ab 2★ bei Gegenwehr in **Deckung** gehen
  (nächster Block mit Sichtschutz zum Ziel, auf Distanz 10–25), feuern, **flankieren** (wiederhergestellte 4 Positionen),
  bei <30 % HP zurückziehen, Verletzte werden nicht beschossen. Die Treffsicherheit hängt von Entfernung, Tempo des Ziels und Stufe ab.
- **Fahrzeuge:** Streifenwagen jagen mit Sirene (Config wird gelesen), halten Abstand, rammen/PIT bei ≥3★, **blockieren** die
  Fahrtrichtung, steigen bei Stillstand aus und umstellen. **Straßensperren** werden **vor** dem Ziel gebaut (Wegprognose aus
  Fahrtrichtung und Straßengraph), **Spike-Strips** zerstören Reifen (Reifenschaden des Fahrzeugs existiert).
- **Suche:** verliert die Polizei das Ziel, gehen Einheiten zum letzten bekannten Ort, durchsuchen die Umgebung in einem Raster
  (`PoliceSearchBehavior` ist die Basis), Streifenwagen fahren Straßenknoten im Suchradius ab. Findet jemand das Ziel (Sichtkegel), springt die Stufe auf „gesehen“.
- **Reaktion auf Gewalt:** Polizisten erkennen Verbrechen **nicht nur am Spieler** (NPC-Gewalt, Leichen), melden sie und eilen hin.

### 2.5 Festnahme („Busted“) und Tod („Wasted“)
- **Busted:** Polizist in 2 Blöcken, Spieler ist bewegungsarm oder bewegungslos, 3–5 s Fesseln. **Kapitulieren** (neue Taste „Hände hoch“)
  stoppt die Schießerei und senkt die Strafe um 25 %. Beim Festnehmen werden **Waffen und Schwarzgeld konfisziert** (Raid-Scan existiert).
- **Wasted:** Tod = Krankenhaus + Gebühr (existiert). Sterne bleiben nach Tod **nicht** erhalten (wie in GTA), Waffen gehen verloren.
- **Strafe folgt der Tat:** Geldstrafe/Haft aus den `CrimeRecord`s (siehe Phase 1), nicht aus einem Sternfaktor.

### 2.6 Der Polizei-Director (das Herzstück)
Ein zentraler Dienst **`PoliceDirector`** (pro Server, Tick-Budget): beobachtet alle gesuchten Spieler, rechnet den **Soll-Bestand**
(Tabelle 2.3) und erzeugt die Einheiten:
- Spawnt **temporäre Streifen** außerhalb der Sicht (Abstand 60–90 Blöcke, auf/an Straßenknoten bzw. Wachen), nutzt zuerst vorhandene Wach-Polizisten.
- Weist Rollen zu (Verfolger, Sperrer, Flankierer, Sucher), verteilt sie über die Karte, beachtet globale Obergrenze (Start: 24 Beamte, 10 Fahrzeuge).
- **Despawnt** Streifen, wenn Sterne 0 sind oder sie weit weg und unsichtbar sind; Wach-Polizisten kehren zur Patrouille zurück.
- Einheiten sind **temporär** (`setPersistenceRequired` aus, nicht gespeichert), damit kein Müll in der Welt bleibt.
- Zonen: Stadt (hohe Dichte), Land (niedrig), Sperrzone (sofort 5★).

---

## 3. Architektur

```
CrimeReporter ──► WitnessCall (Anruf, abbrechbar) ──► Director.report(Tatort, Täter, Stufe)
PerceptionService (Sicht, Gehör, Fahrzeugerkennung) ──► Director.sighting(Spieler, Ort, Zeit)
SearchModel (letzter Ort, Radius, Zeit außer Sicht)  ──► Entkommen / Stufenabbau
PoliceDirector (Soll-Bestand, Spawn, Rollen, Despawn)
   └─ PoliceUnit pro Beamter: Zustandsautomat PATROL │ INVESTIGATE │ WARN │ PURSUE │ ARREST │ COMBAT │ COVER │ FLANK │ SEARCH │ RETURN
       ├─ PolicePursuitGoal / PoliceCombatGoal (Goals, höhere Priorität als Patrouille)
       └─ PoliceVehicleAI (Prototyp-abhängig, siehe 4)
PoliceCombat (Waffe, Treffsicherheit, Taser/Gummi/Scharf, Deckungssuche)
PoliceBalance (reine Funktionen: Soll-Bestand, Strafen, Radien, Zeiten – alles testbar)
```

Wichtige Entscheidungen:
- **Zustandsübergänge sind reine Funktionen** (`PoliceStateMachine.next(state, inputs)`), damit sie ohne Minecraft getestet werden.
- **Alle Zahlen in der Config**, und ein Test sorgt dafür, dass jede `POLICE_*`-Option im Hauptcode gelesen wird (löst P16 dauerhaft).
- **Verfolgung nur noch über Goals**, nicht mehr im Tick-Event (löst P10).

---

## 4. Die große technische Weiche: echte Polizeiautos

„Wie GTA“ lebt von Autoverfolgungen. Das heutige NPC-„Fahren“ ist ein Teleport entlang eines Straßengraphen und kann weder
rammen noch blockieren noch aufgehalten werden. Zwei Wege:

| | Weg A: echter KI-Fahrer | Weg B: bestehendes Pseudo-Fahren verbessern |
|---|---|---|
| Idee | Polizeiauto ist `EntityGenericVehicle` mit KI-Fahrer, der Gas/Lenkung per Regler setzt | NPC „fährt“ weiter per `setPos`, nur schneller, mit Sirene |
| Rammen, PIT, Einkesseln, Sperren wirken | **ja** | **nein** (läuft durch Barrieren) |
| Aufwand | hoch: `getDriver()`/Physik-Gates auf „Fahrer“ statt `Player` umbauen, Server-Simulation ohne Spieler-Client, Pfadregler | gering |
| Risiko | Physik ist auf den Spieler-Client ausgelegt; **vor dem Bau ein Prototyp** (1 Auto, KI fährt A→B, hält an einer Sperre) | Verfolgung wirkt nicht glaubwürdig |

**Empfehlung: Weg A, aber mit Prototyp als Tor.** Besteht der Prototyp nicht, bleibt Weg B als Rückfall und die Taktiken
„Rammen/Einkesseln“ entfallen (Sperren und Spike-Strips wirken dann nur auf echte Spielerfahrzeuge).

---

## 5. Phasen

> **Entscheidung 2026-12-13:** Fahrzeuge (Polizeiautos, Rammen, Einkesseln, Straßensperren, Spike-Strips) und Hubschrauber sind
> **TODO** und gehören nicht zum aktuellen Umfang. Die Polizei arbeitet vorerst zu Fuß (Phasen 1–5, 9, 10); das bestehende
> Pseudo-Fahren bleibt unverändert. Die gelöschten Methoden `createRoadblock` und `POLICE_SPEED_MULTIPLIER` werden erst mit Phase 7
> wiederhergestellt, das Flanking (Phase 5) und `removePatrolPoint/clearPatrolPoints` sofort.

Jede Phase endet mit: Build, alle Tests, die drei Guards, `txmissing`, `missing`, `dead3`, `dead4`, Lang-Parität, Commit, Push, Bericht.

| Phase | Inhalt | Ergebnis |
|---|---|---|
| **1 Fundament** | `CrimeReporter`, `PoliceBalance`, Fehler P1–P9, P13, P14, P18; Verbrechens-Typen laut `PLAN_CRIME_TRIGGERS.md`; Config-Anbindung aller toten Optionen | Strafen aus Records, ein Weg pro Verbrechen, keine toten Regler |
| **2 Wahrnehmung und Meldung** | Sichtkegel, Gehör (Schalldämpfer), Tageszeit; Zeugen-Anruf mit Abbruch; „Ohne Zeugen kein Stern“; Fahrzeugerkennung (Kennzeichen/Lack) | Heimlichkeit lohnt sich, Zeugen ausschalten wirkt |
| **3 Director + Zustandsautomat** | `PoliceDirector`, temporäre Streifen (Spawn/Despawn), `PoliceStateMachine`, `PolicePursuitGoal`, Soll-Bestand nach Stufe, Rollen | Polizei kommt dynamisch und koordiniert |
| **4 Suchmodell** | `SearchModel` (letzter Ort, wachsender Radius, Zeit), GTA-Entkommen, Raster-Suche, **blinkende Sterne** und Suchkreis auf der Karte | Entkommen fühlt sich an wie GTA |
| **5 Kampf** | `PoliceCombat`: Taser/Gummi (1★), scharf (ab 2★), Deckung, Flankieren (Wiederherstellung), Rückzug, Treffsicherheit, SWAT-Variante (mehr HP, andere Skins/Waffen), Verhalten bei Gegenwehr, Sternezuwachs durch Verhalten | Polizisten kämpfen taktisch statt zu laufen |
| **6 TODO (zurückgestellt): Prototyp Fahrzeuge** | KI-Fahrer-Prototyp (siehe 4); Entscheidung Weg A/B | Machbarkeit belegt oder Rückfall |
| **7 TODO (zurückgestellt): Fahrzeugtaktik** | (nach 6) Verfolgung, Rammen/PIT, Einkesseln, Straßensperren vor dem Ziel (Wiederherstellung), Spike-Strips, Sirene aus Config | Autoverfolgungen |
| **8 TODO (zurückgestellt): Luftunterstützung** | Beobachtungs-Hubschrauber mit Suchlicht, braucht **neues Modell und Textur** (Assets, die ich nicht erzeugen kann); alternativ „Spotter“ auf Dächern | nur wenn Assets da sind |
| **9 Festnahme, Gefängnis, Kopfgeld** | Busted/„Hände hoch“, Konfiszierung, Kaution, Kopfgeldfluss (P8), `PRISON_ESCAPE`, Sperrzonen-5★ | Abschluss der Kette |
| **10 Client** | HUD (blinkende Sterne, Anrufe, Suchzone), Smartphone-App „Akte“ mit Records/Strafvorschau, Scanner-Nachrichten („Einheit 3 verfolgt Verdächtigen“) | verständliche Rückmeldung |

Reihenfolge der Abhängigkeiten: 1 → 2 → 3 → 4 → 5 → 6 → 7 → 9 → 10; 8 optional.

---

## 6. Tests

- **Reine Logik** (ohne Minecraft): `PoliceBalance` (Tabellen je Stufe), `PoliceStateMachine` (alle Übergänge/Timeouts), `SearchModel`
  (Radius wächst, Entkommen nur wenn Zeit **und** Abstand), `CrimeReporter` (genau ein Record), Strafberechnung, Kopfgeld-Fluss ohne Geldschöpfung,
  Director-Plan (Soll gegen Ist, Obergrenzen, Despawn), Zeugen-Anruf (Abbruch).
- **Konfig-Test:** jede `POLICE_*`-Option wird im Hauptcode gelesen.
- **Szenario-Simulator:** typische Spielverläufe (Taschendieb, Dealer, Raub mit Zeugen, Schusswechsel, Flucht im Auto) und Prüfung auf Plausibilität.
- Alles mit Forge-Entities (Goals, Fahrzeuge, Kampf) wird per Quellcode-Prüfung belegt; die **Spiel-Checkliste** (Sicht, Anruf abbrechen, Verstärkung kommt,
  Deckung, Flanke, Sperre, Spike-Strip, Entkommen, Busted, Wasted, Kopfgeld, Performance mit 12 Beamten und 5 Spielern) musst du im Spiel abhaken.

---

## 7. Annahmen und Risiken

| # | Annahme (per Config oder Veto änderbar) |
|---|---|
| A1 | Polizei darf ab 2★ mit Schusswaffen auf Spieler schießen (1★ nur Taser/Gummi). Tod = Wasted (Krankenhaus). |
| A2 | Entkommen löscht **alle** Sterne (GTA), dafür härter je Stufe (Tabelle 2.2). |
| A3 | Temporäre Streifen werden dynamisch gespawnt; globale Obergrenze 24 Beamte. |
| A4 | Weg A (echte KI-Autos) wird per Prototyp geprüft, sonst Weg B. |
| A5 | Hubschrauber nur mit Assets (Phase 8), sonst entfällt er. |
| A6 | E1–E9 aus `PLAN_CRIME_TRIGGERS.md` wie dort empfohlen; E5 (PvP, `GANG_VIOLENCE`) ist **TODO (zurückgestellt)**: vorerst kein PvP-Verbrechen. |
| A7 | Strafen-Startwerte: 35 % Vermögensdeckel, 20 s Haft je Haft-Tag, max. 15 min, Kaution = Strafe × 1,25. |

**Risiken:** (1) Performance bei vielen Entities: Budget im Director, Messung mit `/perf`. (2) Die Balance ist ohne Spieltest nicht abschließend beurteilbar: alle Werte in der Config und
Simulator-Test. (3) KI-Fahrer ist das größte technische Risiko (Phase 6 entscheidet). (4) Temporäre NPCs und Blöcke der Straßensperren müssen bei Serverstopp
sauber entfernt werden (nicht persistieren, Sperren beim Stoppen zurücksetzen). (5) Anpassung an die Welt: Straßenknoten kommen aus dem Straßengraphen; ohne Graph
spawnen Streifen an Wachen und auf Straßenblöcken in der Nähe.
