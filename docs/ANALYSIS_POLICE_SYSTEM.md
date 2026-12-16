# Analyse Polizeisystem – alle Commits und Änderungen

Stand: 2026-12-16. Grundlage: `git log`, `git show --stat`, Lesen des aktuellen Codes.
**Nichts davon wurde im Spiel oder auf einem dedizierten Server getestet.** Zeilenzahlen und Dateizahlen sind aus Git bzw. dem Dateisystem.
Von den älteren Commits (vor 2026-12-13) kenne ich nur Titel; sie sind nicht inhaltlich neu geprüft.

## 1. Commits (chronologisch)

### Vorarbeit / Bereinigung
| Commit | Datum | Inhalt | Umfang |
|---|---|---|---|
| 08bd1ca | 2026-06-11 | Gesucht-Overlay und Versteck-Mechanik überarbeitet (nur Titel bekannt) | – |
| 4df5b8c | 2026-12-05 | i18n für Geld, Verbrechens-/Kopfgeld-Anzeigen über Lang-Keys (nur Titel bekannt) | – |
| 883039e | 2026-12-11 | `/crimerecord` registriert, Steckbrief-Tab in der Verbrechen-App (nur Titel bekannt) | – |
| 0a779b2 | 2026-12-13 | Fix: Geldstrafen und Bargeld-Scan nutzten veraltete `CashItem`-No-ops. Neu `PoliceCash`; Analysebericht angelegt | 8 Dateien |
| 7a5f6a3 | 2026-12-13 | Veralteter Code entfernt (u. a. Radius-Raid-Scan) | 13 Dateien |
| 846448b | 2026-12-13 | Toter Code entfernt. Polizeirelevant: `PoliceBackupSystem` −79 Zeilen, `PoliceRoadblock` −64, `CrimeEventHandler` −140, `WitnessReport` −42, `WitnessManager` −53, `CrimeType` −20, `BountyData`, `EvidenceManager` u. a. Wiederherstellbar per `git show 846448b^:<Pfad>` | viele |
| 369d886 | 2026-12-13 | Live-Kontostand für Inhaftierte (Kaution) wiederhergestellt, `UpdatePrisonBalancePacket` | 5 Dateien |

### Pläne (nur Dokumente)
5561417 (Auslöser-Plan), b7423a8 (erster Gesamtplan), db30103 (Neuschreibung nach GTA 5), 8e9404d (Fahrzeuge/Hubschrauber als TODO), 15d68ab (E5 PvP als TODO).

### Umsetzung
| Commit | Phase | Inhalt | Umfang |
|---|---|---|---|
| c2c1654 | 1a | Ein Einstieg `CrimeReporter`, Strafen nach Akte, Kopfgeld- und globale Fahndungs-Fixes | 26 Dateien, +486/−608 |
| 6854e32 | 1b | Auslöser, zeugenverzögerte Sterne, Kopfgeldjäger, unbrauchbare Verbrechenstypen entfernt | 24, +486/−17 |
| 8d91353 | 1 | Drogengesetz-Tabelle (Tabak 50 g, Cannabis 5 g, harte Drogen jede Menge), Raid-Scan-Fixes, erfundenes Ladendiebstahl/Raub rückgängig | 11 |
| ec92f78 | 1 | Meth, LSD, MDMA illegal und an NPCs verkaufbar | 6 |
| 35b89d6 | 1 | Drogengesetz-Grenzen, Sucht je Droge, fünf Polizei-Config-Optionen verdrahtet | 18 |
| 20e7c67 | 1 | Ladenraub (bewaffnet, Shift-Klick auf Händler, Kasse mit Deckel) | 9 |
| 08b8ea6 | 2 | Sichtkegel, Hören, unterbrechbare Zeugenanrufe | 21, +585/−203 |
| 0d00499 | 3 | Director, temporäre Streifen, Zustandsautomat, Verfolgungs-Goal | 14, +685/−120 |
| 30d30ba | 4 | GTA-Suchmodell, Sektorsuche, blinkende Sterne, Suchkreis auf Karte | 16 |
| c1741e4 | 4 | Suchkreis Minimap, Config-Faktoren, persistierte letzte Position; `SHOPLIFTING` und `callBackup` entfernt | 19 |
| d95bc11 | 5 | Kampfregeln, `PoliceCombatGoal` (Deckung/Flanke/Rückzug), Taser/Schusswaffen, SWAT | 22, +858/−27 |
| 8193cd1 | 5 | Echte Mod-Waffen, sichtbare Waffe, Skin-Vorbereitung | 20 |
| 0961f48 | 5 | Magazine/Nachladen; doppelte Gummimunitions-Skalierung behoben | 7 |
| 575a2ea | 9 | Taste H Ergeben, schnelleres Fesseln, Konfiszierung, Wasted, Sperrzone 5★, `illegal_weapons`-Fix | 19 |
| 4e5a343 | 10 | HUD-Zeile, Akte-Tab statt Fake-Kaution, `PoliceSentencing`, `PoliceRadio` | 16 |
| 0a94ec0 … 59626e8 | O1–O5 | Overhead-Textsystem (Polizei-Rufe, Festnahme-Countdown, Zeugenanrufe) | siehe `PLAN_NPC_OVERHEAD_TEXT.md` |

Nicht umgesetzt (Entscheidung des Besitzers): Plan-Phasen 6–8 (Fahrzeuge/Hubschrauber), E5 PvP `GANG_VIOLENCE`, `TRAFFIC_VIOLATION`, Polizeistation als Sperrzone, Funk-Scanner/Dritte.

## 2. Ist-Zustand (Code)
- ~4.900 Zeilen in 29 Dateien mit "Police" im Pfad. Größte: `PoliceAIHandler` 850, `PoliceSearchBehavior` 530, `PoliceConfigScreen` 478, `PoliceDirector` 244, `PolicePatrolGoal` 236, `PoliceCombatGoal` 222.
- Crime-Paket 29 Dateien; 19 Testdateien zu Polizei/Verbrechen/Zeugen. Getestet sind nur reine Logikklassen (u. a. `PoliceCombatRulesTest`, `PoliceDirectorPlanTest`, `SearchModelTest`, `ArrestRulesTest`, `PoliceMagazineTest`, `PoliceStateMachineTest`).
  Ungetestet: `PoliceAIHandler`, Director-Spawn/Despawn, `PoliceCombatGoal`, Streifen-/Stations-Goals.
- Führung: `PoliceOrders` (Verfolgen/Kampfbefehl) steuert die Goals; Entscheidungen im `PoliceAIHandler`, Zustandsautomat `PoliceStateMachine`.

## 3. Befunde aus dieser Prüfung

| # | Befund | Beleg | Schwere |
|---|---|---|---|
| F1 | ✅ **BEHOBEN (2026-12-16):** `CustomNPCEntity.remove` ruft für Polizei-NPCs `PoliceAIHandler.cleanupNPC` (räumt jetzt auch `PoliceOrders`). **Ursprünglich: Speicher-/Zustandsleck (klein):** `PoliceAIHandler.cleanupNPC` (räumt `PoliceCombat.magazines`/`lastNoise`) hat **keinen Aufrufer**. `PoliceDirector.forget` und `EntityRemoverItem` rufen nur `PoliceBackupSystem.cleanupNPC`/`PoliceSearchBehavior.cleanupNPC`. Pro entfernter Polizei-Einheit bleiben Magazin- und Lärm-Einträge stehen. `CustomNPCEntity.remove` räumt nichts Polizeispezifisches auf. | `PoliceAIHandler:845`, `PoliceDirector:216-219`, `CustomNPCEntity:915` | niedrig |
| F2 | **Mein Dead-Code-Skript hat F1 nicht gefunden**, weil drei Klassen eine Methode `cleanupNPC` haben und die Prüfung nur nach dem Namen sucht. Der Wert "PUBLIC METHODS 0" ist deshalb bei gleichnamigen Methoden nicht belastbar. | `dead4.py` | Hinweis |
| F3 | **Alte Fahrzeugverfolgung ist noch aktiv**, obwohl Fahrzeuge "TODO" sind: im Zustand PURSUE startet `PoliceVehiclePursuit.startVehiclePursuit`, wenn der Spieler im Fahrzeug sitzt und der Beamte ein zugewiesenes Fahrzeug hat und 30–200 Blöcke entfernt ist. Das ist Altcode, nicht Teil des neuen Plans, und die Optionen `vehicle_*` werden nicht gelesen. | `PoliceAIHandler:425-427`, `PoliceVehiclePursuit:179-193` | mittel (Verhalten unklar) |
| F4 | `PoliceRoadblock` hat nach der Löschung von `createRoadblock` nur noch das Aufräumen, wird aber weiter beim Logout und bei Festnahme aufgerufen. Harmlos, aber Restcode. | `PlayerDisconnectHandler:64`, `PoliceAIHandler:526` | niedrig |
| F5 | **Polizei-NPCs haben auch eine Behavior-Engine** und können bei Angst/Zeugen fliehen, während Polizei-Goals (Prio 1) sie führen. Löst sich mit dem NPC-Brain-Plan (Entscheidung 3). | `ANALYSIS_BEHAVIOR_ENGINE.md` | mittel (aus Code abgeleitet) |
| F6 | **Dokumentation widersprüchlich:** `POLICE_OPEN_ITEMS.md` trägt "Stand: nach Phase 5"; Abschnitt 4 sagt "Sperrzonen … nicht umgesetzt", Abschnitt 4c "umgesetzt"; die Zeile "Gebäude ohne Sichtlinie zählen weiter als Versteck" steht doppelt. | `POLICE_OPEN_ITEMS.md` | niedrig |
| F7 | Zustand nach Neustart: Zeugenanruf beginnt neu bei 3 s; Suchzustand wird nur teilweise persistiert (Timer und letzte Position). Bereits dokumentiert. | Open Items §2, §4 | bekannt |
| F8 | Balance nicht geprüft: 12 Beamte mit Gewehr bei 5★ "sehr tödlich", Schadensfaktor 0,6, Trefferstreuung, Sucht-/Strafwerte. Alles rechnerisch. | Open Items §0, §4b | bekannt |
| F9 | Overhead-Statusanzeige für Polizei funktioniert nur, wo `OverheadStatus` explizit gesetzt wird; SLEEPING/TRADING feuern nie (Engine setzt sie nicht). | `PLAN_NPC_OVERHEAD_TEXT.md` | bekannt |

## 4. Was nicht geprüft wurde
- Kein Spieltest: Sichtkegel, Zeugen, Director-Spawn, Suchkreis auf Minimap (v. a. Rotation), Kampf, Festnahme, GUI-Layout.
- Keine Last-/Leistungsmessung (Director, Suche mit Sektorraster, 12+ Beamte, Umkreissuchen).
- Ich habe nicht jede Zeile aller 29 Dateien neu gelesen, nur Aufräumpfade, Verdrahtung und die Stellen oben.

## 5. Empfohlene nächste Schritte (nur Vorschlag, nichts davon ist umgesetzt)
1. F1 beheben: Aufrufer für `PoliceAIHandler.cleanupNPC` in `PoliceDirector.forget` und `CustomNPCEntity.remove` (kleine Änderung, Test über reine Map-Logik schwierig).
2. F3 entscheiden: alte Fahrzeugverfolgung abschalten oder bewusst als Teil von Phase 7 behalten. Entscheidung des Besitzers nötig.
3. F6: Open-Items-Dokument bereinigen.
4. Dead-Code-Skript so erweitern, dass gleichnamige Methoden nach Klasse unterschieden werden.
5. Spieltest-Checkliste für Polizei erstellen und bei dir durchgehen (Priorität: Sichtkegel, Suche, Kampf, Ergeben).

## 6. Status der Befunde (Entscheidung des Besitzers 2026-12-16: "den Rest als TODO")

| # | Status |
|---|---|
| F1 | ✅ behoben (Commit 2e4e4e2) |
| F2 | 📝 TODO – Dead-Code-Skript unterscheidet gleichnamige Methoden nicht nach Klasse |
| F3 | 📝 TODO – alte Fahrzeugverfolgung (`PoliceVehiclePursuit`) ist noch aktiv; Entscheidung (abschalten oder mit Phase 7 behalten) steht aus |
| F4 | 📝 TODO – `PoliceRoadblock`-Restcode |
| F5 | 📝 TODO – Polizei-NPCs haben eine Behavior-Engine; wird mit dem NPC-Brain-Plan (Entscheidung 3) gelöst |
| F6 | 📝 TODO – `POLICE_OPEN_ITEMS.md` bereinigen (Stand-Zeile, Widerspruch Sperrzonen, doppelte Zeile) |
| F7 | 📝 TODO – Zustand nach Neustart (Zeugenanruf, Suchzustand nur teilweise persistiert) |
| F8 | 📝 TODO – Balance im Spiel prüfen |
| F9 | 📝 TODO – Overhead-Status SLEEPING/TRADING feuern erst mit B4 des Brain-Plans |
