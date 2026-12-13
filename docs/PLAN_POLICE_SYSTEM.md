# Plan: Gesamtes Polizeisystem (Verbrechen, Polizei-KI, Strafen, Balance)

Stand: 2026-12-13 · Status: **Analyse und Plan, noch nichts umgesetzt.**
Dieser Plan ersetzt und erweitert `docs/PLAN_CRIME_TRIGGERS.md` (dort stehen die Einzelanalysen der 14 Verbrechens-Typen).
Alle Befunde sind gegen den Code geprüft. Was ich **nicht** im Spiel testen kann, ist als „im Spiel prüfen“ markiert.

---

## 0. Zuerst: Ich habe Polizei-Funktionen gelöscht, ohne es anzukündigen

Im Dead-Code-Commit `846448b` habe ich Polizei-Methoden entfernt, die nie aufgerufen wurden. Das waren aber
**fertig geschriebene, nur nie verdrahtete Funktionen**. Genau das hattest du bemängelt, und hier habe ich es wieder getan:

| Gelöscht | Was es war | Konfig-Option, die dazu gehört |
|---|---|---|
| `PoliceRoadblock.createRoadblock` samt `MAX_ROADBLOCKS_PER_PLAYER`, Breite/Höhe | Straßensperre aus Barrier-Blöcken (3×2, Kreuzung, 2 pro Spieler) | `roadblock_enabled`, `max_roadblocks`, `roadblock_duration_seconds` |
| `PoliceBackupSystem.assignFlankingPositions`, `getFlankPosition`, `hasFlankPosition`, `clearFlankPositions` | Umzingeln: 4 Positionen links/rechts/hinten, 15 Blöcke Abstand | `flanking_enabled` |
| `PoliceVehiclePursuit.POLICE_SPEED_MULTIPLIER` | Tempo-Faktor für Polizeiautos | `vehicle_speed_multiplier` |
| `NPCPoliceData.removePatrolPoint`, `clearPatrolPoints` | Patrouillenpunkte entfernen | – |

Der Code liegt unverändert in der Git-Historie (`git show 846448b^:<Pfad>`) und wird in **Phase 2 und 3** wiederhergestellt
und angebunden. Wichtig: Auch `PoliceRoadblock.tick` und `PoliceVehiclePursuit.tick` werden im gesamten Code nirgends aufgerufen
(auch nicht vor meiner Löschung). Die Funktionen waren also schon vorher nicht angeschlossen.

Konsequenz für künftige Aufräumarbeiten: Vor jeder Löschung zeige ich vorher die Liste solcher „halbfertigen Features“.

---

## 1. Ist-Analyse: Der Ablauf heute

```
Tat ──► [Wanted-Weg]  addWantedLevel(Sterne)          ──┐
   └──► [Zeugen-Weg]  registerCrime → Zeugen melden     ├─► Sterne (max 5), Auto-Kopfgeld ab 3
                       (+1 Stern, nur mit Polizei <50) ──┘
Polizist in 32 Blöcken, Spieler hat Sterne:
   Stufe 1–2 → Verwarnung (10 s stehen bleiben) · Stufe 3+ → verfolgen
   in Reichweite 2 Blöcke 5 s lang → Festnahme
Festnahme: 500 €/Stern aus Bargeld, Raid-Scan, Gefängnis 60 s/Stern, Kaution 1000 €/Stern
Entkommen: 15 s/Stern verstecken, ≥40 Blöcke Abstand oder Gebäude ohne Sicht → ALLE Sterne weg
Abbau: −1 Stern je 12 Spielstunden (≈10 Minuten echte Zeit), Gang-Perks verändern das
```

### 1.1 Komponentenstatus

| Komponente | Datei | Status |
|---|---|---|
| Erkennung + Verfolgung + Festnahme | `PoliceAIHandler` | läuft, aber stark vereinfacht (1.2) |
| Verwarnung | `PoliceWarningSystem` | läuft, Strafe wird **nicht abgebucht** (P6) |
| Suche nach verlorenem Ziel | `PoliceSearchBehavior` | läuft (Innenraum/Fenster/Sichtlinie) |
| Verstärkung | `PoliceBackupSystem` | **wirkungslos**: wird erst **nach** der Festnahme aufgerufen (P3) |
| Umzingeln | (gelöscht, siehe 0) | nie verdrahtet |
| Straßensperren | `PoliceRoadblock` | Erstellung gelöscht, `tick` nie aufgerufen |
| Fahrzeugverfolgung | `PoliceVehiclePursuit` | startet, `tick` nie aufgerufen, Config nicht gelesen |
| Sirene | `setSirenActive` | wird gesetzt, Config nicht gelesen |
| Raid / Durchsuchung | `IllegalActivityScanner`, `PoliceRaidPenalty` | läuft |
| Beweise | `EvidenceManager` | nur „auf frischer Tat“ bei Festnahme; Strafmultiplikator wird **nirgends** genutzt |
| Kopfgeld | `BountyManager` | Fehler (P8) |
| Gefängnis | `PrisonManager` | läuft; Flucht per Laufen nicht geprüft (P12) |
| Fahndungsliste Client | `WantedListBroadcaster`, `CrimeStatsAppScreen` | läuft; Mindeststufe aus Config wird nicht gelesen |
| Patrouille/Wache | `PolicePatrolGoal`, `PoliceStationGoal` | läuft, Interaktion mit Verfolgung ungeprüft (P10) |

### 1.2 Befunde (nach Schwere)

**Kritisch (Spiel funktioniert falsch)**

| # | Befund | Beleg |
|---|---|---|
| P1 | Zwei getrennte Verbrechenswege mit Doppelzählung von Sternen und Rufstrafen; `CrimeRecord`-Historie lückenhaft | `CrimeManager`, `WitnessManager` |
| P2 | Fast alle `CrimeType`-Werte ohne Auslöser, falsche Typen (MURDER wird ARMED_VIOLENCE; ASSAULT/AGGRAVATED nie erreichbar wegen Wertebereich 0..1 vs. 2.0/5.0) | siehe `PLAN_CRIME_TRIGGERS.md` |
| P3 | `PoliceBackupSystem.callBackup` wird nur in `arrestPlayer` aufgerufen, also wenn der Spieler schon verhaftet ist. Verstärkung hilft nie bei der Verfolgung. Zusätzlich gibt es **keine Obergrenze**: jeder Polizist im Radius jagt gleichzeitig | `PoliceAIHandler` |
| P4 | „Doppelte Haftzeit bei unbezahlter Strafe“ gilt nur im Fallback ohne Gefängnis. Mit Gefängnis meldet der Spieler-Text „doppelte Haftzeit“, `imprisonPlayer` ignoriert sie | `PoliceAIHandler.arrestPlayer`, `PrisonManager.imprisonPlayer` |
| P5 | Geldstrafe wird nur abgezogen, wenn Slot 8 ein Portemonnaie (`CashItem`) enthält. Ohne Portemonnaie zahlt der Spieler gar nichts | `arrestPlayer` |
| P6 | Verwarnung „nur Geldstrafe“: Strafe wird berechnet und angezeigt, aber nie abgebucht; Spieler kommt mit −1 Stern davon | `PoliceWarningSystem.checkWarningStatus` |
| P7 | Entkommen löscht **alle** Sterne nach 15–75 s Verstecken. Bei 5 Sternen sind 75 s ein sehr billiger Ausweg | `CrimeManager.checkEscapeSuccess` |
| P8 | `claimBounty` bei Festnahme zahlt das Kopfgeld an die **UUID des Polizei-NPC** (Geld verschwindet bzw. entsteht auf einem Konto, das niemand nutzt). Von Spielern ausgesetzte Kopfgelder werden so verbrannt; echte Kopfgeldjäger gehen leer aus. Außerdem wächst das Auto-Kopfgeld bei **jedem** Verbrechen ab 3 Sternen um 2000 € | `PoliceAIHandler`, `BountyManager` |
| P9 | Jede Verhaftung registriert ein erfundenes Verbrechen (Stufe → Typ), mit neuen Gerüchten, Angst und Rufstrafe | `arrestPlayer` |

**Hoch**

| # | Befund |
|---|---|
| P10 | Verfolgung läuft in einem `LivingTickEvent` mit `navigation.moveTo(...)`, parallel zu `PolicePatrolGoal`/`PoliceStationGoal` (Ziel-System). Beide steuern dieselbe Navigation; **im Spiel prüfen**, ob Patrouille die Verfolgung überschreibt |
| P11 | Erkennung nur nach Radius (32 Blöcke), ohne Sichtlinie draußen. Die Polizei weiß also durch Wände, wer Sterne hat. Gemeldete Taten schicken **keine** Polizei zum Tatort (Zeugenmeldung erhöht nur den Stern) |
| P12 | Gefängnisflucht: Teleport wird blockiert, Weglaufen aus der Zelle wird serverseitig nirgends geprüft (nur Effekte: Langsamkeit, Sprung blockiert). **Im Spiel prüfen** |
| P13 | `EconomyController.setGlobalWantedLevel(...)` wird bei jeder Festnahme/jedem Raid auf den Wert des **einzelnen** Spielers gesetzt. Die globale Wirtschaft hängt also von der letzten Festnahme ab |
| P14 | Strafen sind starre Formeln (500 €/Stern, 60 s/Stern, Kaution 1000 €/Stern) und ignorieren die Taten. Geldstrafe und Haftzeit je `CrimeType` existieren, sind aber nur Anzeige |
| P15 | Kaution (1000 €/Stern) ist doppelt so hoch wie die Geldstrafe (500 €/Stern). Wer Kaution zahlt, zahlt mehr als jemand, der die Haft absitzt, verliert aber nichts an Zeit |

**Mittel**

| # | Befund |
|---|---|
| P16 | 13 Polizei-Konfigoptionen werden von **keinem** Code gelesen (GUI zeigt Regler ohne Wirkung): `warning_enabled`, `warning_timeout_seconds`, `traffic_violations_enabled`, `speed_limit_default`, `vehicle_pursuit_enabled`, `vehicle_speed_multiplier`, `siren_enabled`, `siren_sound_radius`, `roadblock_enabled`, `max_roadblocks`, `roadblock_duration_seconds`, `flanking_enabled`, `container_scan_depth`, `evidence_multiplier_enabled`, `wanted_posters_min_level` (15 Stück, alle schon vor meinen Änderungen unbenutzt) |
| P17 | Bestechung (`BriberySystem`) und Kopfgeldjagd hängen am alten Typ-System; Preise skalieren nach `baseBounty` des Typs, der bei den meisten Taten falsch ist |
| P18 | Deutsche Texte, die der Guard nicht findet (Fahrerflucht, Gerüchttexte, „Zeuge:“, „noch N Versuche uebrig“) |
| P19 | `PoliceRaidPenalty` meldet immer DRUG_DEALING_LARGE und berechnet Geldstrafe als 10 % vom Bankkonto (min. 1000 €) zusätzlich zur Festnahmestrafe: zwei unabhängige Strafen für dasselbe |
| P20 | Keine Tests für Polizei-KI, Strafberechnung, Verwarnung, Zeugen (nur `CrimeManagerTest`) |

---

## 2. Zielbild

Prinzipien:
1. **Ein Weg für jedes Verbrechen** (`CrimeReporter`): Record, Sterne, Zeugen, Rufstrafe genau einmal.
2. **Die Polizei reagiert auf Informationen** (gemeldete Tat, Sichtung), nicht auf bloße Nähe.
3. **Strafe folgt der Tat**: Geldstrafe und Haft kommen aus den Records, nicht aus einem Sternfaktor.
4. **Eskalation nach Sternen** mit klaren Stufen; höhere Stufen bringen mehr Mittel (Verstärkung, Fahrzeuge, Sperren).
5. **Jede Zahl liegt in einer Konfig** und wird im Code gelesen. Keine toten Regler mehr.
6. **Alles Logische ist ohne Minecraft testbar** (reine Berechnungsklassen), die KI hängt als dünne Schicht darüber.

### 2.1 Eskalationsstufen (Startwerte, per Config änderbar)

| Sterne | Reaktion | Max. Polizisten | Mittel |
|---|---|---|---|
| 1 | Verwarnung (10 s stehen bleiben). Folgt der Spieler: Geldstrafe wird **abgebucht**, −1 Stern. Flucht: +1 Stern `EVADING_POLICE` | 1 | – |
| 2 | Verwarnung nur bei gewaltfreier Tat, sonst Verfolgung | 2 | – |
| 3 | Verfolgung, Verstärkung wird **zu Beginn** der Verfolgung gerufen, Polizeiautos mit Sirene | 3 | Fahrzeuge |
| 4 | Verstärkung, Umzingeln (4 Flankenpositionen), Straßensperren (max. 2, 5 min) vor Fahrzeugen | 5 | Fahrzeuge, Sperren, Flanken |
| 5 | Alle Polizisten im 100-Block-Radius, keine Verwarnung, Sirenenradius größer | 8 | alles |

Verstärkung ruft **ein Dispatcher** (`PoliceDispatcher`): wählt freie Polizisten nach Entfernung, beachtet Obergrenze,
setzt Cooldown (verhindert Dauerrufen), gibt Polizisten nach Ende der Verfolgung zurück zur Patrouille.

### 2.2 Erkennung (P11)
- **Sichtung:** Polizist sieht Spieler mit Sternen = Sichtlinie (`hasLineOfSight`, existiert) **und** ≤ Erkennungsradius.
  Radius hängt an den Sternen (z. B. 20/24/32/40/48 Blöcke; heute pauschal 32).
- **Meldung:** meldet ein Zeuge (`processReports`), wird der **nächste** freie Polizist zum Tatort geschickt
  (Zustand „Ermitteln“ → bei Eintreffen `PoliceSearchBehavior` vom Tatort aus). Ohne Meldung kein Auftrag.
- **Letzter bekannter Ort:** verliert die Polizei das Ziel, sucht sie dort (existiert).

### 2.3 Polizei-KI als Zustandsautomat (P10)
Pro Polizist ein Zustand `PATROL → INVESTIGATE → WARN → PURSUE → ARREST → SEARCH → RETURN`.
- Übergänge als **reine Funktion** `PoliceState.next(state, inputs)` (testbar ohne Entity).
- Bewegung läuft über ein Ziel (`PolicePursuitGoal`, höhere Priorität als Patrouille/Wache), nicht mehr über
  `navigation.moveTo` im Tick-Event. So gibt es keinen Konflikt mit `PolicePatrolGoal`.
- Cleanup an einer Stelle (Logout, NPC-Entfernung, Festnahme, Wanted=0).

### 2.4 Festnahme (P4, P5, P9, P14, P15)
- Festnahme-Dauer: Basis 5 s, bei **Handschellen-Verfolgung im Fahrzeug** nur wenn Fahrzeug steht oder Sperre getroffen wurde.
- Strafe aus Records: `Strafe = Σ ungesühnte Records`
  - Geldstrafe = Σ `CrimeType.fine` × Beweis-Faktor, **gedeckelt auf 35 % des Gesamtvermögens** (Konto + Bargeld), Mindestens 500 € je Stern.
    Gezahlt zuerst aus Bargeld, Rest vom Konto (kein Portemonnaie nötig).
  - Haft = Σ `prisonDays` × `jail_seconds_per_day` (Start: 20 s), min. 30 s, max. 15 min.
  - Reicht das Geld nicht für die Strafe, wird die Haft **wirklich** um 50 % verlängert (P4), nicht nur angekündigt.
  - Kaution = Geldstrafe × 1,25 (immer ≥ Strafe, aber nie mehr als +25 %), ab 33 % abgesessener Zeit (wie heute).
- Der Raid-Scan bleibt, aber seine Strafe wird **in die Festnahmestrafe eingerechnet** (P19) und nicht zusätzlich abgebucht.
- Verhaftung erzeugt **kein** neues Verbrechen mehr (P9).
- Beweise: `EvidenceManager` Faktor (0.8 bis 1.5) auf Geldstrafe; Beweise entstehen durch Zeugenberichte und Raid-Funde
  (heute nur „auf frischer Tat“).

### 2.5 Entkommen (P7)
- Erfolgreiches Verstecken entfernt **einen** Stern (nicht alle), danach beginnt der Timer von vorn.
- Verstecken braucht: keine Sichtlinie zu **allen** Polizisten **und** Abstand ≥ 40 Blöcke (draußen) oder Innenraum ohne Fensterblick.
- Sternabbau durch Zeit bleibt (12 Spielstunden pro Stern).

### 2.6 Kopfgeld (P8)
- Bei Festnahme durch **NPC-Polizei**: Auto-Kopfgeld wird gelöscht (kein Auszahlungskonto, kein Geldschöpfen);
  **von Spielern ausgesetzte** Kopfgelder werden an den Aussetzer **zurückerstattet** bzw. bleiben bestehen, bis ein Spieler sie einlöst.
- Auto-Kopfgeld wächst nicht mehr bei jedem Verbrechen: festes Kopfgeld = Sterne × 2000 € beim **Erreichen** der Stufe,
  fällt mit den Sternen wieder.
- Spieler-Kopfgeldjäger: Einlösen bei **Festnahme durch Spieler** (neue Aktion „Verhaften“, siehe Phase 5, optional) oder Tötung (PvP-Entscheidung E5).

### 2.7 Wirtschaftskopplung (P13)
`globalWantedLevel` = höchster Stern-Wert aller **online** Spieler (oder gleitender Mittelwert), berechnet im Tick-Intervall,
nicht mehr bei Festnahmen. Raids lösen weiterhin `RiskPremium.onRaidOccurred` aus.

### 2.8 Bestechung (P17)
Bestechungspreis aus Summe der offenen Record-Strafen statt aus `baseBounty` des Typs; Erfolgschance sinkt mit Sternen
(ab 5 Sternen unmöglich). Ein bestochener Zeuge wird aus allen Berichten gelöscht (existiert).

### 2.9 Spieler-Rückmeldung
Client-HUD zeigt Sterne, Entkommen-Timer (existiert) plus **Warnung „Polizei wurde gerufen“** und Strafenvorschau
(Fine/Haft) im Smartphone-App-Tab „Akte“ (neuer Sync-Paket mit den Records). Alle Texte über `Tx.c`.

---

## 3. Umsetzungsphasen

Jede Phase endet mit: Build, alle Tests, drei Guards (`check-german-strings`, `check-german-identifiers`, `check_hardcoded_text`),
`txmissing`, `missing`, `dead3`, `dead4`, Lang-Parität, Commit und Push. Nach jeder Phase kurzer Bericht.

### Phase 1 – Fundament (Verbrechen und Berechnung)
1. `CrimeReporter` (siehe `PLAN_CRIME_TRIGGERS.md` Phase 0): ein Einstieg, einmalige Sterne/Rufstrafe/Record.
2. `PoliceBalance` (neu, reine Funktionen): Geldstrafe, Haft, Kaution, Arrest-Dauer, Polizisten-Obergrenze je Stern, Escape-Dauer, Erkennungsradius.
3. Alle Zahlen in `ModConfigHandler` (**neue** Abschnittsoptionen) und im GUI-Screen; **die 15 toten Optionen werden angebunden** (P16).
4. Fehler P4–P9, P19: Strafe aus Records, Bargeld+Konto, echte Haftverlängerung, Verwarnungsstrafe abbuchen, Verhaftung ohne erfundenes Verbrechen, Raid in die Strafe einrechnen, Kopfgeld-Fix.
5. P18: deutsche Texte raus, Guard erweitern (Tests mit eingeschleusten Beispielen).
6. Verbrechens-Typen laut `PLAN_CRIME_TRIGGERS.md` Phase 1–3 (alle Auslöser bauen, DRUG_USE/BLACK_MARKET/FRAUD streichen).

### Phase 2 – Polizei-KI neu aufbauen
1. `PoliceState` + `PoliceStateMachine` (rein), `PolicePursuitGoal`, `PoliceDispatcher`.
2. Verstärkung zu Beginn der Verfolgung, Obergrenze nach Sternen, Rückkehr zur Patrouille.
3. Sichtung statt Radius, Meldung schickt Polizei zum Tatort.
4. Verwarnung/Eskalation nach 2.1; Sirenen- und Warnradius aus Config.
5. Entkommen nach 2.5, `CrimeManager.checkEscapeSuccess` anpassen.
6. Cleanup zentral.

### Phase 3 – Fahrzeuge, Sperren, Umzingeln (wiederhergestellt)
1. `PoliceRoadblock.createRoadblock` aus `846448b^` zurück, `tick` über `ModEvents`/Server-Tick einhängen, Sperren nur auf Straßenblöcken
   vor dem fahrenden Ziel (Wegprognose aus Fahrtrichtung), Entfernen bei Festnahme/Wanted 0/Ablauf.
2. `PoliceBackupSystem` Flanking aus `846448b^` zurück, an `PoliceDispatcher` und `PolicePursuitGoal` hängen.
3. `PoliceVehiclePursuit.tick` aufrufen, `vehicle_speed_multiplier` und `siren_*` lesen.
4. Festnahme im Fahrzeug (Sperre getroffen, Fahrzeug steht).

### Phase 4 – Gefängnis und Kopfgeld
1. `PRISON_ESCAPE`-Tick: Zelle verlassen → zurück + Sterne (nach deiner Prüfung der Fluchtwege).
2. Kaution nach 2.4, Anzeige live (existiert seit `369d886`).
3. Kopfgeldlogik nach 2.6, Auto-Kopfgeld fällt mit den Sternen.
4. Beweise nach 2.4 (Raid-Funde, Zeugenberichte).

### Phase 5 – Client und Rückmeldung
1. Akte-Tab (Records, Strafvorschau, Beweislage) mit Sync-Paket.
2. HUD-Hinweise „Polizei gerufen / Verstärkung unterwegs“.
3. `wanted_posters_min_level` anbinden.
4. Optional: „Festnehmen“ durch Spieler (Kopfgeldjagd).

### Tests (je Phase)
- **Reine Logik:** `PoliceBalance` (Tabelle: für jede Kombination Sterne × Taten die erwarteten Werte), `PoliceStateMachine`
  (alle Übergänge, Timeouts, Verlust des Ziels), `CrimeReporter` (genau ein Record, einmal Sterne), Warnstrafe, Haftverlängerung, Kopfgeld-Fluss
  (kein Geld aus dem Nichts: Summe vorher = Summe nachher), Dispatcher (Obergrenze, Cooldown, Rückgabe).
- **Konfig-Test:** jede `POLICE_*`-Option wird im Hauptcode gelesen (verhindert tote Regler).
- **Szenario-Simulator:** typische Spielverläufe (Taschendieb, Drogenhändler, Raubüberfall, Terror) durchrechnen und
  prüfen, dass Strafe ≤ Vermögensdeckel, Haft ≤ Maximum, Sterne sinken wie vorgesehen.
- Alles, was Forge-Entities braucht (Goals, Events), bleibt ungetestet und wird per Quellcode-Prüfung und einer **Spiel-Checkliste** für dich belegt.

### Spiel-Checkliste (kann ich hier nicht testen)
Verwarnung stehen bleiben/fliehen · Verfolgung zu Fuß und im Auto · Verstärkung trifft ein · Sperre entsteht und verschwindet ·
Umzingeln · Verstecken im Gebäude/draußen · Festnahme mit/ohne Portemonnaie · Raid · Gefängnis, Kaution, Flucht · Kopfgeld ·
Zeuge meldet → Polizei kommt zum Tatort · Patrouille nimmt nach Verfolgung wieder auf · Performance bei 8 Polizisten + 10 Spielern.

---

## 4. Annahmen (ich nehme diese Defaults, du kannst jederzeit widersprechen)

| # | Annahme | Quelle |
|---|---|---|
| E1 | Verbrechenseinstieg vereinheitlichen, Doppelzählung entfällt (weniger Sterne bei Diebstahl/K.o.) | `PLAN_CRIME_TRIGGERS.md` |
| E2 | Drogenverkauf an NPCs: nur Zeugen/Gerüchte, Sterne erst mit Polizei in Sichtweite | dito |
| E3 | Vandalismus/Brandstiftung nur über Versuchs-Zähler mit Zeugen | dito |
| E4 | Hausfriedensbruch nur in Sperrzonen (Government, Prison, Polizeiwache) | dito |
| E5 | PvP-abhängig: `GANG_VIOLENCE` **nur bauen, wenn PvP erlaubt ist** (offen!) | dito |
| E6 | Verkehrsverstoß bauen, Tempolimit-Config anbinden | dito |
| E7 | `POLICE_ASSAULT` 4 Sterne statt 5 | dito |
| E8 | `DRUG_USE`, `BLACK_MARKET`, `FRAUD` streichen | dito |
| E9 | Zelle auf Fluchtwege prüfst du im Spiel | dito |
| N1 | Strafen: Deckel 35 % Vermögen, 20 s Haft je Haft-Tag, max. 15 min, Kaution ×1,25 | neu, **Startwerte, per Config** |
| N2 | Entkommen entfernt 1 Stern statt aller | neu |
| N3 | Kopfgeld nicht an NPC-Polizei, Spieler-Kopfgelder werden erstattet | neu |
| N4 | `globalWantedLevel` = Maximum der Online-Spieler | neu |

Wo du etwas anders willst (vor allem N1: **die Zahlen**), ändert das nur die Config, nicht die Struktur.

---

## 5. Risiken
- Die Balance lässt sich ohne Spieltest nicht abschließend beurteilen. Deshalb alle Werte in der Config und ein Simulator-Test für Plausibilität.
- Polizei-KI mit vielen Entities kostet Serverzeit. Messen mit dem vorhandenen `PerformanceMonitor` und dem `/perf`-Befehl.
- Wiederherstellung von Sperren verändert Blöcke in der Welt. Nur auf Straßen, immer mit Original-Zustand, Bereinigung bei Serverstopp (persistieren oder sofort zurücksetzen).
- Umstellung von Event-KI auf Goals ist die größte Änderung (Phase 2). Rückfall: alter Handler bleibt bis Abschluss von Phase 2 im Git, jede Phase ist ein eigener Commit.
