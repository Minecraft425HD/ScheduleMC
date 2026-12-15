# Plan: NPC-Brain (Modernisierung der Behavior Engine)

Stand: 2026-12-15. Grundlage: `docs/ANALYSIS_BEHAVIOR_ENGINE.md` (inkl. Anhang Bewegungsprüfung).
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
