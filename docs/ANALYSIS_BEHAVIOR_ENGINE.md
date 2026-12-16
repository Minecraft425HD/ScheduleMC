# Analyse der NPC-Behavior-Engine (Stand 2026-12-14)

Geprüft: `npc/life/behavior/*` (Engine 427, Aktionen 461, Aktion 166, State 144, Priorität 95 Zeilen) samt aller Aufrufer
(`CustomNPCEntity`, `WitnessManager`, `TradeEventHelper`, `NPCActionPacket`, `NPCProximityChecker`, `NPCStatusHandler`),
des Life-Systems (`NPCLifeData`, `NPCNeeds`, `NPCEmotions`, `NPCTraits`, `NPCMemory`) und der Goal-Klassen (`npc/goals`).
Alles ist **aus dem Code gelesen, nichts im Spiel beobachtet**; Wirkungen unten sind Schlussfolgerungen.

## 1. Aufbau heute

- `NPCBehaviorEngine` je NPC, getickt in `CustomNPCEntity.tick()` (jeden Tick), Entscheidung alle 10 Ticks.
- Prioritätsmodell: `BehaviorPriority` (LOWEST…OVERRIDE) + `canOverride` (nur strikt höhere Priorität darf unterbrechen).
- Registriert sind nur **fünf** Aktionen (`StandardActions`): Flee, AlertPolice, Investigate, Hide, Idle.
- Von außen ausgelöst über `onWitnessCrime`, `onThreatened`, `onSuspiciousActivity`, `onPlayerInteract`.
- Parallel läuft das **Vanilla-Goal-System** (`MoveToHome/Work/LeisureGoal`, Polizei-Goals, `QuestEscortGoal` …): Tagesablauf und
  Polizei. Die Engine kennt die Goals nicht, die Goals kennen die Engine nicht.
- Life-Daten (Bedürfnisse, Emotionen, Persönlichkeit, Gedächtnis) sind brauchbar und teils getestet (`NPCNeedsTest`, `NPCEmotionsTest`).
  Für Engine, Aktionen, Traits, Memory gibt es **keine** Tests.

## 2. Befunde (nach Schwere)

### A. Fehler / wirkungslose Teile
1. **Elf von fünfzehn `BehaviorState`-Werten werden nie gesetzt**: WORKING, TRAVELING, TRADING, PATROLLING, WAITING, SOCIALIZING,
   DRIVING, PURSUING, SLEEPING (und CONVERSING nur halb, siehe 3). Aktionen dafür gibt es nicht; Arbeit, Heimweg, Freizeit und Handel
   laufen ausschließlich über Goals. Folgen:
   - `WitnessManager.findWitnesses` prüft `!= SLEEPING` — die Prüfung greift nie (Schlafende zählen als Zeugen; NPCs schlafen aber ohnehin nicht).
   - **Meine O4-Anzeigen „Zzz...“ und „Handelt...“ erscheinen deshalb nie** (nur Flucht/Verstecken/Alarm kommen vor). Ehrliche Korrektur.
   - `NPCNeeds.startSleeping/stopSleeping` und das Bedürfnis ENERGY (Zerfall, „kritisch“) haben keinen Aufrufer: Energie sinkt, ohne Folgen
     außer `isWillingToTalk` = false bei kritischer Energie (der NPC wird dauerhaft gesprächsunwillig, ohne je zu ruhen).
2. **`AlertPoliceAction` tut nichts Wirksames.** Sie braucht `targetEntity` als Spieler, aber `onWitnessCrime` setzt für ALERTING nie ein
   Ziel (und `end()` setzt es zurück). Ergebnis: Der NPC bleibt 10 s stehen. Die echte Polizeimeldung läuft über `WitnessManager`/`WitnessCallRules`.
   Der Code in der Aktion (`police.setTarget`, ASSAULT-Meldung) ist ein Überbleibsel des alten Polizeisystems und würde bei Aktivierung doppelt melden.
3. **`CONVERSING` bleibt hängen**: `onPlayerInteract` setzt nur das Feld; Idle läuft weiter (`bestAction == currentAction`), also wird der Zustand nie
   zurückgesetzt. Außerdem ruft niemand `onPlayerInteract` auf (nur Definition).
4. **Mutige NPCs „untersuchen“ dauerhaft.** `findBestAction` wählt in der Standard-Schleife die erste ausführbare Aktion; `Investigate.canExecute`
   ist deterministisch (`courage > 20 && honesty > -30`; Persönlichkeit ist normalverteilt σ=40 → grob ein Viertel der NPCs). Ohne Ziel wählt sie
   einen Zufallspunkt ±5 Blöcke, läuft hin, schaut 5 s umher und startet danach sofort neu. Die Wahrscheinlichkeit `INVESTIGATE_BASE_PROBABILITY` greift
   nur im Sonderzweig davor, nicht in der Schleife. Gleichzeitig läuft `navigation.moveTo` der Aktion gegen die Move-Goals → **Navigationskonflikt**
   (wer zuletzt `moveTo` ruft, gewinnt; Heimweg/Arbeit können abgebrochen werden). Wirkung im Spiel nicht beobachtet.
5. **Alarm-Würfel alle 10 Ticks**: `AlertPoliceAction.canExecute` ruft `wouldReport(5)` (Zufall) in jeder Entscheidung auf; solange eine Emotion
   aktiv ist, würfelt der NPC alle 0,5 s neu.
6. **Notfall-Modus ist Selbstverstärkung**: `startEmergency` löst bei jedem Start einer Notfall-Aktion FEARFUL 70 aus (hält die Angst am Leben →
   weitere Fluchten); `inEmergency` wird sonst nur zum Ignorieren von Interaktion benutzt, `canBeInterrupted=false` blockiert auch OVERRIDE.

### B. Architektur
7. **Zwei Entscheider für denselben Körper**: Goals (Zeitplan, Polizei) und Engine (Reaktionen) steuern beide die Navigation. Keine gemeinsame
   Priorität, keine Besitzregel. Polizei-NPCs haben ebenfalls eine Engine (Flucht bei Angst möglich), obwohl `PoliceOrders` sie steuert.
8. **Keine Trennung Logik/Minecraft**: Entscheidungslogik hängt an `CustomNPCEntity`, `Level`, `Navigation`; deshalb nicht testbar (0 Tests).
9. **Zustand = letzte Aktion**: kein Gedächtnis der Aktivität über Neustart; `currentState` wird bei jeder beendeten Aktion auf IDLE gesetzt, ohne zu wissen,
   was der Zeitplan gerade will.
10. **Kein Leistungsmodell**: Jeder NPC entscheidet alle 10 Ticks, auch ohne Spieler in der Nähe; `findBestAction` iteriert alle Aktionen mit `canExecute`.
11. **Feste Konstanten verstreut** (Flucht 30 Blöcke, Alarm 2 s/10 s, Untersuchen 5 s, Notfall 6000 Ticks, Cooldown 60), keine Config.
12. **Externe Auslöser sind Einzelmethoden** mit verstreuter Logik (Erinnerung, Tags, Emotion, Verhalten je Methode dupliziert; deutsche Strings in
    Erinnerungstexten „Zeuge: …“, „Bedrohung …“ und Anzeigenamen der Enums).

### C. Wartbarkeit
13. `registerDefaultActions()` ist leer (Kommentar statt Code); `StandardActions` als Sammelklasse mit 5 inneren Klassen (461 Zeilen).
14. `BehaviorState` mischt Zustand, Unterbrechbarkeit und Notfall-Flag; `canTrade()` ungenutzt.
15. `onThreatened` hat nur einen Aufrufer (`NPCActionPacket`, fester Wert 0,8); `onSuspiciousActivity` nur den Mission-Beschatten-Check.

## 3. Was gut ist (behalten)
- Bedürfnisse/Emotionen/Traits/Memory als Datenmodell, inkl. NBT und Tests für Needs/Emotions.
- Idee Priorität + Unterbrechung; Stuck-Erkennung in `FleeAction`.
- Anbindungen: Zeugen (`WitnessManager`), Handel (`TradeEventHelper`), Mission-Beschatten.

## 4. Vorschlag zur Modernisierung

**Ziel:** Ein Gehirn je NPC, das Zeitplan, Reaktionen und Notfälle in **einem** Modell entscheidet und die Navigation **allein** besitzt.

1. **Reine Entscheidungsschicht** (`NPCBrain`, ohne Minecraft): Eingabe `BrainInput` (Tageszeit, Bedürfnisse, Emotion, Traits, Bedrohung/Hinweis,
   Zeitplanwunsch, Gesprächs-/Handelsstatus, Distanz zum nächsten Spieler), Ausgabe `Decision(activity, target, reason)`. Voll testbar.
2. **Aktivitäten statt Zustände**: SLEEP, WORK, TRAVEL, LEISURE, HOME, TRADE, CONVERSE, INVESTIGATE, FLEE, HIDE, ALERT, IDLE. Jede mit Unterbrechbarkeit,
   Mindest-/Höchstdauer, Abkühlzeit. `BehaviorState` wird aus der Aktivität **abgeleitet** (ein Wahrheitsort; Overhead-Texte stimmen dann).
3. **Utility-Bewertung statt fester Prioritätsreihenfolge**: Jede Aktivität liefert einen Score aus Bedürfnissen/Emotion/Trait/Zeit; Hysterese und
   Zufall nur einmal je Anlass (nicht je Tick); Notfälle behalten harte Vorrangregeln.
4. **Ein Besitzer der Navigation**: ein `BrainGoal` führt die Entscheidung aus; `MoveToHome/Work/Leisure`-Logik wandert als Aktivitäten ins Gehirn
   (Zeitplan-Daten `NPCScheduleData` bleiben). Polizei-NPCs behalten `PoliceOrders`/Polizei-Goals, das Gehirn ist für sie aus oder nachrangig.
5. **Ereignis-API**: ein `BrainEvent` (Zeuge, Bedrohung, Geräusch, Handelsereignis, Gesprächsbeginn/-ende) mit Schwere und Quelle; ersetzt die vier
   `on…`-Methoden, die Erinnerung/Tags/Emotion zentral setzt.
6. **Schlaf wirklich einbauen**: Energie-Zerfall hat Folgen (Heimweg, Schlafen im Haus/Bett-Position, wecken bei Lärm/Spieler nah), `startSleeping` wird genutzt.
7. **Leistungsmodell**: Entscheidungstakt nach Spielernähe (nah 10, mittel 40, fern 100 Ticks, ohne Spieler in ~64 Blöcken nur Zeitplan-Spar-Modus).
8. **Konfiguration und i18n**: Konstanten in Config (Takt, Flucht-/Untersuchungsdauer, Alarmwahrscheinlichkeit), Anzeigenamen als Lang-Schlüssel statt
   deutscher Strings, Erinnerungstexte englisch/Schlüssel.
9. **Alten Alarmpfad entfernen** (Befund 2); Alarm = Zeugen-Anruf-System als einzige Quelle.
10. **Tests**: Entscheidungsschicht (Tabellentests: Zustand → Aktivität), Hysterese, Unterbrechungsregeln, Zeitplan-Übergänge, Notfall-Ende.

### Phasen
| Phase | Inhalt | Risiko |
|---|---|---|
| B0 | **Sofort-Fixes ohne Umbau**: Befund 4 (Untersuchen nur anlassbezogen + Wahrscheinlichkeit), 2 (Alarm-Aktion entfernen, Zeugensystem bleibt), 3 (CONVERSING/TRADING sauber setzen und beenden), 5 (Würfel einmal je Anlass), 6 (Notfall-Verstärkung entfernen) | niedrig |
| B1 | `NPCBrain`-Kern rein + Tests, `Activity`-Modell, Ableitung des `BehaviorState` | mittel |
| B2 | `BrainGoal`: Navigationsbesitz, Flucht/Verstecken/Untersuchen migrieren | mittel |
| B3 | Zeitplan (Heim/Arbeit/Freizeit) aus den Move-Goals ins Gehirn | höher (Verhalten aller NPCs) |
| B4 | Schlaf/Energie, Handels-/Gesprächszustand | mittel |
| B5 | Leistungsmodell (LOD), Config, i18n | niedrig |
| B6 | Aufräumen: alte Engine/Aktionen/`registerDefaultActions`, Tests, Doku | niedrig |

### Offene Entscheidungen
- ❓ Zeitplan ins Gehirn (B3) oder bei den Goals lassen und nur die Reaktionen modernisieren (B0–B2, B4–B6)? B3 ist der größte Eingriff.
- ❓ Sollen NPCs wirklich schlafen (im Haus verschwinden/liegen) oder nur „zu Hause stehen“?
- ❓ Polizei-NPCs: Gehirn ganz aus (empfohlen) oder nur für Zeugen-/Angstreaktionen?
- ⚠️ Nichts davon wurde im Spiel beobachtet; vor B3 wäre ein Spieltest des heutigen Verhaltens (Untersuchen-Wanderer, Zeitplan) sinnvoll.

---

## Anhang: Bewegungs-Tiefenprüfung (nur Code gelesen, nichts im Spiel beobachtet)

Gelesen: `NPCBehaviorEngine`, `StandardActions`, `MoveToHome/Work/LeisureGoal`, `QuestEscortGoal`,
`NPCPathNavigation`, `CompanionBehavior`, `NPCDrivingScheduler/-Task`, `NPCKnockoutHandler`,
`CustomNPCEntity` (Konstruktor, `registerGoals`, `tick`), Aufrufer der Engine-Events.

### Wer bewegt einen NPC? (alle Quellen)

| Quelle | Mittel | Kennt die Engine? |
|---|---|---|
| Engine-Aktionen Flee/Hide/Investigate/AlertPolice | `navigation.moveTo/stop` | – |
| Goals Home/Work/Leisure (Prio 4–6) | `navigation.moveTo` bei `start()` + alle 100 Ticks | nein |
| `QuestEscortGoal` (Prio 1) | `moveTo(player)` alle 20 Ticks | nein |
| Polizei-Goals (Prio 1–3) + `PoliceOrders` | `moveTo/stop` | nein |
| `CompanionBehavior` (Goal, Prio 1) | `moveTo`, `teleportTo` | nein |
| `NPCDrivingScheduler/-Task` | `setPos` pro Tick, `navigation.stop()` | nein |
| `NPCKnockoutHandler` | `setDeltaMovement(0)`, `stop()` jeden Tick | nein |

### Befunde

1. **Die Engine prüft nie, ob der NPC gerade fährt, bewusstlos ist, Begleiter oder Polizist ist.**
   Sie tickt in `CustomNPCEntity.tick()` (Zeile ~325) für jeden NPC mit `lifeSystemEnabled && lifeData != null`.
2. **Fahren:** Während `isDriving()` setzt der Fahr-Task die Position und ruft jeden Schritt `navigation.stop()`.
   Löst die Engine Flee/Hide aus, ruft sie `moveTo` auf, das der Task im nächsten Schritt wieder stoppt.
   Der Zustand FLEEING/HIDING läuft trotzdem weiter (bis zu 60 s/120 s), die Statusanzeige zeigt "Flieht" obwohl der NPC im Auto sitzt.
3. **Bewusstlos:** Knockout nullt Bewegung und Navigation jeden Tick (+ Slowness 255), also bewegt sich der NPC nicht.
   Die Engine läuft aber weiter, wechselt Zustände und kann Fliehen anzeigen.
4. **Begleiter:** `CompanionBehavior` (Goal Prio 1) und die Engine arbeiten parallel. Ein Begleiter, der erschrickt, bekommt
   gleichzeitig `FleeAction` (moveTo 1.3) und `behaviorFollow` (moveTo Besitzer) – letzter Aufruf pro Tick gewinnt, das Ergebnis ist Zittern.
5. **Polizei-NPCs** haben ebenfalls eine Engine, obwohl `PoliceOrders` und die Polizei-Goals führen. Fear/Witness-Events können
   einen Beamten fliehen lassen (Konflikt mit Goal Prio 1).
6. **Goals ↔ Engine:** Beide ändern `navigation` ohne Besitzer. Engine-`moveTo` wird spätestens nach ≤100 Ticks durch das nächste
   Goal-`moveTo` (Home/Work/Leisure) überschrieben, Flee wird also nach höchstens 5 s unterbrochen, obwohl `canBeInterrupted=false`.
   Das Flag gilt nur innerhalb der Engine.
7. **Leisure-Goal** gilt für alle Nicht-Polizei-Typen außerhalb Arbeits-/Heimzeit, auch Händler außerhalb der Arbeit.
8. **Investigate-Dauerschleife** (siehe Hauptanalyse): ~¼ aller NPCs laufen deterministisch ständig Zufallspunkte ab,
   was gleichzeitig mit den Goals um die Navigation konkurriert.
9. Nicht gelesen/unbewertet: Verhalten der Pfadsuche in der Praxis (Hänger, Türen, Performance bei vielen NPCs) –
   dafür fehlen Beobachtungen im Spiel.

### Konsequenz für die Modernisierung
Vor B1–B3 muss **ein Besitzer der Navigation** feststehen (B2). B0 sollte zusätzlich die Engine für Fahren,
Bewusstlosigkeit, Begleiter und Polizei abschalten (reine Guards am Anfang von `tick()`).
