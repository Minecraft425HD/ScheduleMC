# Plan: NPC-Brain (Modernisierung der Behavior Engine)

Stand: 2026-12-16. **Status: PAUSIERT** – wird später fortgesetzt, vorher werden die bisherigen Änderungen vom Nutzer angenommen. Grundlage: `docs/ANALYSIS_BEHAVIOR_ENGINE.md` (inkl. Anhang Bewegungsprüfung).
Alles hier ist Code-Analyse bzw. Planung. **Nichts davon wurde im Spiel gemessen.**
Zahlen zur Leistung sind Schätzungen und als solche markiert.

---

## 1. Was ist mit "Brain" gemeint?

Ein **Brain** ist kein neues Fremdsystem, sondern der **eine** Entscheider pro NPC. Heute gibt es zwei, die sich nicht kennen:

| Heute | Problem |
|---|---|
| `NPCBehaviorEngine` (je NPC, entscheidet alle 10 Ticks: Flee/Hide/Investigate/Alert/Idle) | bewegt über `navigation`, kennt Goals nicht |
| Goals (Home/Work/Leisure/QuestEscort/Police…) in `registerGoals` | bewegen über `navigation`, kennen Engine nicht |

Das Brain ersetzt die Engine und übernimmt die Entscheidung "Was tut der NPC gerade?". Es besteht aus:

1. **`NPCBrain`** (reines Java, kein Minecraft-Import, voll unit-testbar): hält die aktuelle **Activity**, Zeitstempel, Cooldowns,
   und entscheidet anhand eines Eingabe-Snapshots (Tageszeit, Bedürfnisse, Emotionen, Ereignisse, Sicherheit).
2. **`Activity`** (Enum, ersetzt `BehaviorState`): IDLE, HOME, WORK, LEISURE, TRAVEL(Fahren), INVESTIGATE, FLEE, HIDE, CONVERSE, TRADE, SLEEP,
   COMPANION, POLICE(Orders), KNOCKED_OUT. Jede Activity hat: Priorität, unterbrechbar ja/nein, Höchstdauer, Bewegungsziel-Art.
   `BehaviorState` bleibt als **abgeleiteter** Wert erhalten (Statusanzeige, `WitnessManager`), wird nicht mehr von Hand gesetzt.
3. **`BrainGoal`** (ein einziges Goal mit MOVE-Flag): der **einzige Besitzer der Navigation**. Es liest `brain.currentActivity()` /
   `brain.movementTarget()` und ruft `moveTo/stop` auf. Niemand sonst ruft für normale Fortbewegung `navigation` auf.
4. **Events** (Zeuge, Bedrohung, Verdacht, Spieler-Interaktion) gehen weiter über dieselben vier Aufrufer, nur ins Brain statt in die Engine.

"Brain pro NPC" heißt: eine kleine Java-Instanz mit wenigen Feldern. Die Engine existiert heute schon pro NPC
(`CustomNPCEntity`-Konstruktor, Zeile ~134). **Es kommt also kein zusätzliches Objekt pro NPC hinzu, es ersetzt das bestehende.**

---

## 2. Leistung: Belastet es, wenn jeder NPC ein Brain hat?

**Kurz:** Nicht mehr als heute, wenn es richtig gebaut wird. Es hat heute schon jeder NPC eine Engine; sie läuft derzeit sogar teurer als nötig.

Ist-Zustand (aus dem Code):
- `behaviorEngine.tick()` läuft **jeden Tick** für jeden geladenen NPC, die Entscheidung alle 10 Ticks (`DECISION_INTERVAL`).
- Zusätzlich: `lifeData.tick` (Bedürfnisse/Emotionen alle `UPDATE_INTERVAL` Ticks) und ein Safety-Update mit
  `level.getEntitiesOfClass(CustomNPCEntity…)` (`NPCLifeData` ~Zeile 169) – das ist der teuerste bekannte Teil, weil er pro NPC eine Umkreissuche macht.
- Die Goals rufen alle 100 Ticks `moveTo` auf (Pfadberechnung ist in Minecraft der teuerste Teil von Bewegung).
- Chunk-Grenze: NPCs in nicht geladenen Chunks ticken gar nicht (Vanilla). Kosten entstehen nur für NPCs nahe Spielern.

Wo die echten Kosten liegen (Schätzung, nicht gemessen):
1. **Pfadberechnung** (`moveTo`) – deutlich teurer als jede Entscheidungslogik. Heute berechnen Engine und Goals teils doppelt/gegeneinander neu.
   Mit einem Besitzer der Navigation fällt das eher **weniger** an.
2. **Umkreissuchen** (`getEntitiesOfClass`) – pro NPC pro Intervall. Das wird im Brain zentral und seltener (siehe LOD).
3. Reine Entscheidungslogik (ein paar Vergleiche alle 10 Ticks) ist vernachlässigbar.

Maßnahmen im Plan, damit es nicht teurer wird:
- **Level of Detail (LOD)** nach Abstand zum nächsten Spieler (Distanz ohnehin schon für Overhead verwendet):
  nah (≤ 32 Blöcke): Entscheidung alle 10 Ticks · mittel (≤ 64): alle 40 Ticks · fern: alle 100–200 Ticks, keine Umkreissuche, nur Zeitplan.
  Grenzen als Config-Option, Standardwerte festgelegt, nicht hart verdrahtet.
- **Brain-Tick nur wenn nötig:** `tick()` reduziert auf Zähler + laufende Aktion; Entscheiden nur im Intervall.
- **Umkreissuchen** nur im Entscheidungsintervall und nur auf Basis eines gemeinsamen, pro Sekunde geteilten Caches (Polizei-Cache existiert bereits).
- **Keine neuen Objekte pro Tick** (kein `new` in der Hot-Path-Schleife, `Entry`/Snapshots wiederverwenden).
- **Perf-Befehl:** Es gibt bereits den geplanten Perf-Befehl (PerformanceMonitor). Brain-Tickzeit wird dort messbar gemacht
  (Nanosekunden pro Brain-Tick, Summe pro Sekunde), damit "schneller/langsamer" zahlenbasiert statt geschätzt belegt wird.
- **Messung vor/nach:** B0 beginnt mit einer Baseline-Messung (z. B. 100 NPCs, Server-Tickzeit) vor jeder Änderung.

Ehrliche Einschränkung: Ich kann in dieser Umgebung keinen Server mit Spielern laufen lassen. Die Messung muss auf deinem Server/Client
passieren; ich baue nur die Messpunkte ein.

---

## 3. Entscheidungen (offen – bitte beantworten)

1. **Tagesplan ins Brain (B3) oder in den Goals lassen?**
   Empfehlung: ins Brain. Nur dann gibt es keinen Konflikt zwischen "Flieh" und "Geh nach Hause".
   Preis: größte Änderung (Home/Work/Leisure-Goals werden ersetzt).
2. **Echtes Schlafen** (SLEEP-Activity, Bett/Zuhause, Overhead "Zzz...") oder nur "steht zu Hause"? Empfehlung: SLEEP als Activity, ohne Bett-Block-Pflicht.
3. **Polizei-NPCs:** Brain aus (Empfehlung; `PoliceOrders` führt allein) oder nur Angst/Zeugen-Reaktionen?

---

## 4. Phasen (jede Phase einzeln committen, verifizieren, dann nächste)

### B0 – Baseline + Sofort-Korrekturen (kein neuer Aufbau)
- Perf-Messpunkt + Baseline.
- Guards am Anfang von `NPCBehaviorEngine.tick`: kein Ticken bei `isDriving()`, `IsKnockedOut`, Companion aktiv, Police-NPC (je nach Entscheidung 3).
- Investigate nur noch auf Ereignis + Wahrscheinlichkeit statt Dauerschleife.
- `AlertPoliceAction` entfernen (tut nur 10 s lang Stehen; echte Alarme laufen über `WitnessManager`). **Vorher Bestätigung von dir, siehe Prozessregel.**
- `CONVERSING`/`TRADING` sauber setzen und zurücksetzen (heute setzt `onPlayerInteract` ohne Aufrufer nie).
- Einmaliger Würfelwurf pro Auslöser, keine Selbstverstärkung der Angst in `startEmergency`.
- Tests: Engine-Logik soweit rein testbar (Investigate-Bedingung, Prioritäten).

### B1 – Pure `NPCBrain`-Kern
- Neue Klassen in `npc/life/brain/`: `NPCBrain`, `Activity`, `BrainInput` (Snapshot), `BrainRules` (statische Entscheidungsregeln).
- Keine Minecraft-Importe → Unit-Tests ohne Bootstrap (Regel gegen Mockito/Bootstrap-Gift).
- Tests: Priorität/Override, Unterbrechbarkeit, Höchstdauer, Cooldowns, Ableitung `BehaviorState`.

### B2 – `BrainGoal` als einziger Navigations-Besitzer
- Ein Goal (MOVE|LOOK), Prio 4 (unterhalb Police/Escort/Companion).
- Flee/Hide/Investigate werden Aktionen, die nur ein **Ziel** liefern; `BrainGoal` macht `moveTo`.
- Pfad-Neuberechnung nur bei Zieländerung oder alle N Ticks, stuck-Erkennung zentral.
- `StandardActions` verlieren alle `navigation`-Aufrufe.
- Prioritätsregel mit QuestEscort/Police/Companion dokumentiert und getestet (Brain schweigt, solange ein höheres Goal läuft).

### B3 – Tagesplan ins Brain (nur bei Entscheidung 1 = ja)
- Home/Work/Leisure-Logik (Zeitfenster, Ziele, Fahren via `NPCDrivingScheduler`) wandert in Activities HOME/WORK/LEISURE/TRAVEL.
- Alte Goals `MoveToHome/Work/Leisure` werden gelöscht (nach Auflistung und Freigabe).
- Spielstände: laut CLAUDE.md keine Rückwärtskompatibilität nötig.

### B4 – Neue Zustände
- SLEEP, CONVERSE (während Dialog stehen bleiben), TRADE; Overhead-Status SLEEPING/TRADING feuern endlich (O4 ist heute wirkungslos).
- Bedürfnisse (Energie) steuern Schlafbedarf.

### B5 – LOD, Config, i18n
- LOD-Stufen konfigurierbar; Config-Zeilen im Screen (`ConfigLabel.t()`), Lang-Keys en/de.

### B6 – Aufräumen
- Tote Zustände/Methoden löschen (nur nach Auflistung + Freigabe), Guards (`dead3/dead4`) grün, Doku aktualisieren.

---

## 5. Risiken
- NPC-Verhalten ist ohne Spieltest schwer zu beurteilen → jede Phase hat eine **Testanleitung für dich** (Szenarien), ich markiere ungetestet klar.
- B2/B3 ändern, wie NPCs sich über den Tag bewegen; Fehler fallen als "NPCs stehen herum" oder "laufen im Kreis" auf.
- Fahrsystem (`NPCDrivingScheduler`) setzt Position direkt; Brain muss TRAVEL strikt von Fußbewegung trennen.

## 6. Abgrenzung
Kein Eingriff in Polizeisystem-Logik (`PoliceOrders`, Police-Goals), Dialogsystem, Overhead-Rendering.
Nicht vorschlagen laut CLAUDE.md: NPC-God-Class-Aufteilung, Multi-Dimension.

---

## 7. Vollständige Liste: Entscheidungen, Einschränkungen, Empfehlungen (Stand 2026-12-16)

### 7.1 Entscheidungen, die der Nutzer treffen muss
| # | Frage | Empfehlung | Konsequenz |
|---|---|---|---|
| 1 | Tagesplan ins Brain (B3) oder in den Goals lassen? | Ins Brain | Nur so kein Konflikt "Flieh" vs. "Geh nach Hause". Größte Änderung. Sonst bleibt der Konflikt und braucht Zusatzabfragen. |
| 2 | Echtes Schlafen oder nur zu Hause stehen? | SLEEP-Activity ohne Bett-Pflicht | Aktiviert Overhead "Zzz". Bett-Pflicht bräuchte Pfadfindung und Fehlerfälle. |
| 3 | Brain bei Polizei-NPCs aus oder nur Angst/Zeugen? | Komplett aus | `PoliceOrders` führt allein. Beamte fliehen nie. |
| 4 | `AlertPoliceAction` löschen? | Ja | Steht nur 10 s still. Echte Alarme kommen von `WitnessManager`. Löschung nur nach Freigabe. |
| 5 | Begleiter: Brain aus oder Activity COMPANION? | Brain aus | Sonst Zittern durch zwei `moveTo` im selben Tick. |
| 6 | Investigate-Häufigkeit | Nur bei Ereignis, Wahrscheinlichkeit 0,3 | Statt Dauerschleife bei etwa jedem vierten NPC. |
| 7 | Flucht vs. Quest-Eskort | Eskort bleibt höher | Alternative: Flucht gewinnt, Quest muss das aushalten. |
| 8 | Händler außerhalb der Arbeit: Freizeit-Wandern | Wie bisher behalten | Entspricht dem heutigen Verhalten. |
| 9 | LOD 32/64 Blöcke, Intervalle 10/40/100–200 Ticks | Ja, als Config | Schätzwerte, nicht gemessen. |
| 10 | Config-Zeilen auch für `overhead_*` | Ja, in B5 | Fehlen heute. |
| 11 | Flucht-Parameter (60 s, 30 Blöcke, Speed 1,3) | Übernehmen, in Config heben | Heute feste Konstanten. |

Mindestens 1–4 werden für den Start benötigt. Bei den übrigen gilt die Empfehlung, sofern nichts anderes gesagt wird.

### 7.2 Einschränkungen und Risiken
1. Nichts ist im Spiel getestet, auch das heutige Engine-Verhalten stammt nur aus Code-Lesen.
2. Leistung nicht gemessen, alle Aussagen sind Schätzungen. Messung muss auf dem Server des Nutzers erfolgen.
3. B2/B3 ändern das sichtbare NPC-Verhalten. Rückgängig nur per Git.
4. Fahrsystem (`NPCDrivingTask`) setzt die Position pro Tick und stoppt die Navigation. TRAVEL muss strikt von Fußbewegung getrennt sein.
5. Companion, Polizei und Quest-Eskort behalten eigene Goals (einzige Ausnahmen vom "einen Besitzer").
6. Knockout nullt Bewegung jeden Tick und bleibt unabhängig. Das Brain respektiert KNOCKED_OUT nur.
7. Overhead-Status SLEEPING/TRADING bleiben bis B4 wirkungslos.
8. Es gibt kaum Tests (nur `NPCNeedsTest`, `NPCEmotionsTest`), keine für die Engine.
9. Mockito/Bootstrap-Konflikt: Testbares liegt in reinen Klassen ohne Items/statische Blöcke.
10. Keine Rückwärtskompatibilität nötig (CLAUDE.md).
11. Nicht Teil des Plans (CLAUDE.md): NPC-God-Class-Aufteilung, Multi-Dimension, Quest-Geber Bank.
12. Prozessregel: Löschungen (Alert-Aktion, alte Goals, tote Zustände) erst nach Auflistung und Freigabe.

### 7.3 Empfehlungen
- Reihenfolge: B0 → B1 → B2 → (B3 bei Entscheidung 1 = ja) → B4 → B5 → B6.
- Vor B0 eine Baseline-Messung (z. B. 100 NPCs, Server-Tickzeit) mit dem Perf-Befehl.
- Nach jeder Phase: Build, Tests, alle Guards, Testanleitung für den Nutzer, erst dann nächste Phase.
- Engine für Fahren, Bewusstlosigkeit, Begleiter und Polizei sofort per Guard abschalten (B0).
- Einen einzigen Besitzer der Navigation festlegen, bevor irgendetwas anderes umgebaut wird (B2).

### 7.4 Weitere offene Punkte außerhalb dieses Plans
- ~40 Emoji-Zeichen jenseits U+FFFF in den Lang-Dateien (TODO).
- Polizeistation-Sperrzone, Funk-Scanner-Item bzw. Meldungen an Dritte, Fahrzeuge/Hubschrauber (Plan-Phasen 6–8), E5 PvP `GANG_VIOLENCE`/`TRAFFIC_VIOLATION`.
- Keine Config-Zeilen für `overhead_*`.
- `docs/PLAN_DOOR_LOCKS.md` nicht umgesetzt.
