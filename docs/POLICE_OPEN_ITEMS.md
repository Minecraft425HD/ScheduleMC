# Polizei-System — Offene Punkte, Einschränkungen, ehrliche Hinweise

Stand: nach Phase 5 (Kampf). Zugehöriger Plan: `docs/PLAN_POLICE_SYSTEM.md`,
Auslöser: `docs/PLAN_CRIME_TRIGGERS.md`.

**Legende:** ⏳ offen (geplant) · 🚫 bewusst zurückgestellt (Entscheidung des Besitzers) ·
❓ Entscheidung nötig · ⚠️ bekannte Einschränkung (gebaut, aber mit Lücke) · ✅ erledigt (zur Doku)

## 0. Allgemein — gilt für ALLE Phasen

- ⚠️ **Nichts davon wurde im Spiel oder auf einem dedicated Server getestet.** Geprüft wurde nur per
  Build, Unit-Tests (reine Logikklassen) und die Guard-Skripte. Besonders ungetestet: Sichtkegel,
  Zeugenanrufe, Ladenraub, Director-Spawn/-Despawn, zielbasierte Verfolgung über weite Strecken,
  Sucherlebnis (Sektoren/Kreis/Blinken), Sucht-Wachstum, Config-Screen-Zeilen.
- ⚠️ Werte (Radien, Zeiten, Preise, Einheitenzahlen) sind auf dem Papier balanciert, nicht im Spiel.

## 1. Phase 1 (Auslöser, Drogengesetz, Beweise)

- ✅ `CrimeType.SHOPLIFTING` gelöscht (Entscheidung des Besitzers 2026-12-14; es gibt keinen Ladendiebstahl).
- 🚫 `GANG_VIOLENCE` (E5, PvP) — zurückgestellt.
- 🚫 `TRAFFIC_VIOLATION` — hängt an den Fahrzeugen, zurückgestellt.
- ⚠️ Ladenraub: Beute wird **neu erzeugt**, nicht aus `ShopAccount`/Besitzer abgebucht (Entscheidung 2026-12-14: so lassen).
  Shift+Waffe+Klick auf Händler bedeutet jetzt Raub statt Taschendiebstahl.
- ⚠️ Zwischenprodukt-Liste (`DrugLaw.INTERMEDIATES`) wurde von mir festgelegt; nicht gegengeprüft mit dem Besitzer.
  Zwischenprodukte werden nur bei Inventar-Scans gezählt (nicht in Containern/Räumen).
- ⚠️ Auspacken von LSD/MDMA verliert das Löschblatt-/Pillen-Design (Standard SKULL / TESLA+PINK).
- ⚠️ `NegotiationEngine` / `TobaccoNegotiationScreen` haben noch Tabak-Sonderfälle, nicht auf LSD/MDMA geprüft.
- ⚠️ Raid-Scanner-Eigenheiten unverändert: `hasIllegalActivity()` ist auch bei Gold-/Diamantblöcken,
  Waffen und jedem Shulker-Inhalt wahr.
- ⚠️ Beweis-Multiplikator ist jetzt aktiv (Spanne 0,5–2,0; ohne Beweise neutral 1,0) — Haftzeiten ändern sich spürbar.

## 2. Phase 2 (Wahrnehmung, Zeugen)

- ⏳ **Fahrzeug-Erkennung (Kennzeichen/Lack)** nicht gebaut (hängt an den zurückgestellten Fahrzeugphasen).
- ⏳ **Polizei ermittelt Geräusche nicht** („Ermitteln am Ort“): nur Zivilisten reagieren (FEARFUL). Braucht Director/Investigate-Zustand.
- ⚠️ Polizisten sehen im 120°-Kegel: wer wegschaut, sieht nur auf ≤ 8 Blöcke.
- ⚠️ Ein laufender Zeugenanruf startet nach Server-Neustart wieder bei 3 s.

## 3. Phase 3 (Director, Zustandsautomat, Verfolgung)

- ⚠️ Temporäre Streifen nur zu Fuß und ohne Rollen (Blocker/Flanker/Sucher).
- ⚠️ Skin temporärer Polizisten fällt auf `default.png` zurück, wenn keine Stations-Polizei in der Nähe ist.
- ✅ Altes `callBackup`/`canCallBackup` entfernt (Entscheidung 2026-12-14: zwei Systeme braucht es nicht); der Director ist allein zuständig.
- ✅ SWAT/gepanzerte Einheiten: siehe Phase 5.
- 🚫 Fahrzeug-Config-Optionen (`vehicle_pursuit_enabled`, `vehicle_speed_multiplier`, `siren_*`, `roadblock_*`,
  `traffic_violations_enabled`, `speed_limit_default`) und `flanking_enabled` werden **noch nicht gelesen**
  (in `PoliceConfigCoverageTest.DEFERRED` gelistet).
- ✅ Wiederhergestellt in Phase 5: `NPCPoliceData.removePatrolPoint/clearPatrolPoints` (jetzt am Patrouillen-Werkzeug nutzbar,
  der Hinweis auf den nie vorhandenen Befehl `/npc reset patrol` wurde ersetzt) und das Flanking (als reine Funktion
  `PoliceCombatRules.flankOffset`, nicht als wörtliche Kopie der alten `PoliceBackupSystem`-Methoden).
- ⏳ Weiter gelöscht, Wiederherstellung mit Phase 7 via `git show 846448b^:<Pfad>`: `PoliceRoadblock.createRoadblock`,
  `PoliceVehiclePursuit.POLICE_SPEED_MULTIPLIER`.

## 4. Phase 4 (Suchmodell) — dieser Stand

- ✅ `SearchModel` (Tabellen 20/30/45/60/90 s · 40/60/80/100/120 Blöcke · 60/90/120/150/180 s), wachsender Radius ab 15 Blöcken,
  Entkommen = (außer Sicht ≥ Mindestzeit **und** ≥ Radius von letzter bekannter Position) **oder** Suchhöchstdauer erreicht.
- ✅ Raster-/Sektorsuche (`SearchGrid`), blinkende Sterne (Suche) vs. dauerhaft (Sichtkontakt), Suchkreis auf der Vollbild-Weltkarte.
- ✅ Suchkreis auf Minimap (mit Kartenrotation wie die NPC-Marker), Minimap-Vollbild und Weltkarte — ⚠️ aber ungetestet im Spiel,
  v. a. Rotation/Skalierung der Minimap sind nur rechnerisch an die NPC-Marker angelehnt.
- ✅ Zeiten/Radien konfigurierbar: `search_out_of_sight_factor`, `search_max_radius_factor`, `search_max_duration_factor`
  (Faktoren 0,25–4 auf die Plan-Tabellen) und `search_radius` (= Startradius, Standard 15). Die frühere Option
  `search_duration_seconds` entfiel; Einheiten suchen so lange wie das Suchmodell erlaubt. Die Tabellen pro Stern selbst bleiben Konstanten.
- ✅ Letzte bekannte Position wird mit dem Such-Timer persistiert (`schedulemc_crimes.json`, Feld `lastKnown`).
- ⚠️ Der Escape-Timer (persistiert) bedeutet jetzt „Sichtung verloren seit“.
- ⚠️ Die Suchkreis-Konfig wird serverseitig je Tick aus der Config gelesen; der Client erhält Radius/Mittelpunkt/Mindestzeit per Paket.
- ⚠️ Die Bewegungsrichtungs-Suche wurde durch die Sektorsuche ersetzt (Richtung des Spielers wird nicht mehr genutzt).
- ⚠️ Gebäude ohne Sichtlinie zählen weiter als Versteck (wie zuvor); kein „Polizei betritt Gebäude“.
- ⚠️ Sperrzonen (Regierung/Gefängnis/Wache) → sofort 5★ gehört zu Phase 9, nicht umgesetzt.
- ⚠️ Gebäude ohne Sichtlinie zählen weiter als Versteck (wie zuvor); kein „Polizei betritt Gebäude“.

## 4b. Phase 5 (Kampf) — dieser Stand

- ✅ `PoliceCombatRules` (rein, getestet): Feuermodus (1★ nur Taser bei Gegenwehr, 2–4★ scharf bei Gegenwehr, 5★ Schießbefehl
  ohne Festnahme), Waffenklassen Taser/Pistole/SMG/Schrotflinte/Gewehr nach Stufe, Trefferchance (Entfernung, Tempo, Stufe),
  Rückzug unter 30 % Leben bis 60 % (Hysterese), Rollen (Druck/Deckung/Flanke), Flankenpositionen, SWAT-Zahl (4★: 2, 5★: 4).
- ✅ `PoliceCombatGoal` (jeden Tick): Druck halten, Deckung suchen (Block mit Sichtschutz, 10–25 Blöcke; schaut zyklisch hervor),
  Flanke anlaufen, Rückzug und langsame Erholung außer Sicht; Zustandsautomat um COMBAT/RETREAT erweitert.
- ✅ Gegenwehr = Angriff auf Polizisten (60 s) oder ab 2★ gezogene Waffe. Sternezuwachs durch Verhalten lief bereits über
  `NPCKnockoutHandler`/`CrimeReporter` (Angriff auf die Polizei).
- ✅ SWAT (Director, ab 4★, zusätzlich zu den Streifen): 40 statt 20 Leben, Gewehr/Schrotflinte, Name „SWAT“.
- ✅ Config: `combat_enabled`, `combat_damage_multiplier`, `combat_accuracy_multiplier`, `swat_enabled`; `flanking_enabled` wird jetzt gelesen.
- ⚠️ Schadenswerte/Trefferchancen sind rechnerisch gesetzt, **nicht im Spiel balanciert**. 12 Beamte mit Gewehr bei 5★ sind sehr tödlich.
- ⚠️ Waffen sind Treffer-Würfe (Hitscan) mit Partikelspur und Vanilla-Sounds (Armbrust/Blitz); keine echten Waffen-Items/-Modelle, kein Munitionssystem.
- ⚠️ SWAT hat **keinen eigenen Skin und keine Rüstungsoptik** (Assets fehlen); nur Name, Leben und Waffen unterscheiden sich.
- ⚠️ Tod durch Polizeischüsse nutzt den normalen Spieler-Tod; „Sterne nach dem Tod verlieren“ und Waffenverlust gehören zu Phase 9.
- ⚠️ „Verletzte werden nicht beschossen“ aus dem Plan nicht umgesetzt (es gibt keinen Niedergeschlagen-Zustand für Spieler).
- ⚠️ Bei 5★ gibt es keine Festnahme; ohne Kapitulation (Phase 9) bleibt nur Flucht oder Tod.
- ⚠️ Deckung wird nur im 8-Block-Umkreis des Polizisten gesucht; ohne Treffer läuft er stattdessen zum Ziel.
- ⚠️ Dauerfeuer (SMG) wird durch die Unverwundbarkeits-Ticks des Spielers teilweise geschluckt.
- ⚠️ Schüsse zählen als Geräusch (Zivilisten werden ängstlich), aber nicht als Verbrechen der Polizei und lösen keine NPC-Fluchtwellen aus.
- ⚠️ Polizisten schießen nicht auf Zivilisten und nicht auf andere Spieler als das Fahndungsziel.

## 5. Noch nicht begonnene Phasen

- ⏳ Phase 9 Festnahme/Kopfgeld/Gefängnis (Sperrzonen-5★, Aufgeben-Taste).
- ⏳ Phase 10 HUD/Handy-App/Karte (u. a. Minimap-Suchkreis).
- 🚫 Phasen 6–8 Fahrzeuge/Helikopter.

## 6. Sonstiges aus früheren Arbeiten

- ⚠️ 49 rein testgenutzte Methoden bewusst behalten.
- ⏳ Optional: C1 (alle Tankrechnungen auf einmal zahlen), C2 (Admin-Befehle für gelöschte Methoden),
  C3 (hartkodierte englische Quest-Texte in `QuestManager`).
- ⏳ `docs/PLAN_DOOR_LOCKS.md` nicht umgesetzt; README-Verbrechensliste/Plan-Dokumente evtl. veraltet.
- ✅ Bewusst so gelassen (siehe `CLAUDE.md`): Bank-NPC ohne Quests, `PlotSyncHandler.relevantPlots` ungetestet,
  Nachrichten-Sync-Limit 50×100, nur Overworld.
