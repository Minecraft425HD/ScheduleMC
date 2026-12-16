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

- ✅ `PoliceCombatRules` (rein, getestet): Feuermodus (1★ nur Gummimunition bei Gegenwehr, 2–4★ scharf bei Gegenwehr, 5★ Schießbefehl
  ohne Festnahme), Waffenklassen Gummimunition/Pistole/SMG/Schrotflinte/Gewehr nach Stufe, Trefferchance (Entfernung, Tempo, Stufe),
  Rückzug unter 30 % Leben bis 60 % (Hysterese), Rollen (Druck/Deckung/Flanke), Flankenpositionen, SWAT-Zahl (4★: 2, 5★: 4).
- ✅ `PoliceCombatGoal` (jeden Tick): Druck halten, Deckung suchen (Block mit Sichtschutz, 10–25 Blöcke; schaut zyklisch hervor),
  Flanke anlaufen, Rückzug und langsame Erholung außer Sicht; Zustandsautomat um COMBAT/RETREAT erweitert.
- ✅ Gegenwehr = Angriff auf Polizisten (60 s) oder ab 2★ gezogene Waffe. Sternezuwachs durch Verhalten lief bereits über
  `NPCKnockoutHandler`/`CrimeReporter` (Angriff auf die Polizei).
- ✅ SWAT (Director, ab 4★, zusätzlich zu den Streifen): 40 statt 20 Leben, Gewehr/Schrotflinte, Name „SWAT“.
- ✅ Config: `combat_enabled`, `combat_damage_multiplier`, `combat_accuracy_multiplier`, `swat_enabled`; `flanking_enabled` wird jetzt gelesen.
- ⚠️ Schadenswerte/Trefferchancen sind rechnerisch gesetzt, **nicht im Spiel balanciert**. 12 Beamte mit Gewehr bei 5★ sind sehr tödlich.
- ✅ Die Polizei benutzt die **echten Waffen des Mods** (`weapon/gun`): Pistole (auch mit Gummimunition `AMMO_RUBBER` bei 1★: Verlangsamung + Schwäche),
  MP5, Schrotflinte (5 Schrote), AK47; gleiche `WeaponBulletEntity`-Geschosse, Basisschaden, Reichweite und Schussgeräusch wie beim Spieler
  (`GunItem.shootAs`). Treffer sind **physikalisch** (Streuung `PoliceCombatRules.spread`, kein Vorhalten), nicht gewürfelt. Waffe wird sichtbar in die
  Hand genommen (`NPCHeldItemLayer`, Arme zielen) und danach weggesteckt. Geschosse der Polizei treffen nur Spieler (Zivilisten/Beamte in der Schusslinie bleiben unverletzt).
- ✅ Beamte haben ein **Magazin** (Größe der echten Waffe: Pistole 15, MP5 30, Schrotflinte 8, AK47 30) und **laden nach**
  (Pistole 2 s, MP5 2,5 s, AK47 2,75 s, Schrotflinte 3,5 s, mit Reload-Sound); beim Nachladen gehen sie in Deckung, schießen nicht.
  Das KI-Feuertempo ist ein eigener Wert (nicht der Waffen-Cooldown). Reservemunition ist unbegrenzt; Aufsätze/Feuermodi des Spielers werden nicht genutzt.
- ⚠️ `combat_damage_multiplier` steht auf 0,6 (Basisschaden der Mod-Waffen: Pistole 6, MP5 5, AK47 8, Schrotflinte 5×4). Nicht im Spiel balanciert.
- ✅ Gummimunition war beim Spieler doppelt skaliert (×0,3 in `GunItem` und im Geschoss); korrigiert: nur noch im Geschoss (Spieler und Polizei gleich).
- ✅ Skins vorbereitet (`PoliceSkins`, `docs/POLICE_SKINS.md`): `police_officer.png` (Director-Streifen + neue Wach-Polizisten mit Platzhalter-Skin) und
  `police_swat.png` (SWAT) nur noch in `src/main/resources/assets/schedulemc/skins/` ablegen; Config `officer_skin`/`swat_skin`; Rückfall-Kette solange die Dateien fehlen.
- ⚠️ SWAT-„Rüstungsoptik“ nur über den Skin (das NPC-Modell kennt weder zweite Skin-Schicht noch Rüstungs-Layer). Bereits gespeicherte Wach-Polizisten behalten ihren Skin.
- ⚠️ Die Skin-Dateinamen sind nur in der Config-Datei einstellbar, nicht im Config-Screen (kein Textfeld-Widget).
- ⚠️ Tod durch Polizeischüsse nutzt den normalen Spieler-Tod; „Sterne nach dem Tod verlieren“ und Waffenverlust gehören zu Phase 9.
- ⚠️ „Verletzte werden nicht beschossen“ aus dem Plan nicht umgesetzt (es gibt keinen Niedergeschlagen-Zustand für Spieler).
- ⚠️ Bei 5★ gibt es keine Festnahme; ohne Kapitulation (Phase 9) bleibt nur Flucht oder Tod.
- ⚠️ Deckung wird nur im 8-Block-Umkreis des Polizisten gesucht; ohne Treffer läuft er stattdessen zum Ziel.
- ⚠️ Dauerfeuer (SMG) wird durch die Unverwundbarkeits-Ticks des Spielers teilweise geschluckt.
- ⚠️ Schüsse zählen als Geräusch (Zivilisten werden ängstlich), aber nicht als Verbrechen der Polizei und lösen keine NPC-Fluchtwellen aus.
- ⚠️ Polizisten schießen nicht auf Zivilisten und nicht auf andere Spieler als das Fahndungsziel.

## 4c. Phase 9 (Festnahme, Kapitulation, Konfiszierung) — dieser Stand

- ✅ Umgesetzt: Taste **H** „Hände hoch“ (`SurrenderPacket`, 30 s; endet bei Bewegung > `ArrestRules.STILL_SPEED` oder Angriff auf Polizei).
  Kapitulierte werden nicht beschossen, auch bei 5★ festnehmbar, −25 % Geldstrafe und Haftzeit.
- ✅ Fesseln dauert höchstens 3 s, wenn der Spieler stillsteht/verlangsamt ist/sich ergeben hat; sonst `arrest_cooldown_seconds`.
- ✅ Konfiszierung bei Festnahme: Waffen (Tag `illegal_weapons`), Munition/Magazine, illegale Drogen/Zwischenprodukte (nach `DrugLaw`;
  legale Mengen bleiben). Bargeld über die Geldstrafe.
- ✅ „Wasted“: Tod löscht die Sterne; Tod durch Polizeischüsse zieht die Waffen ein (kein Drop).
- ✅ Sperrzonen (Gefängnis, nicht öffentliche Regierungs-Plots) geben sofort 5★ ohne Zeugen.
- ✅ Bereits vorhanden und geprüft: Kaution (P14), Gefängnisflucht → `PRISON_ESCAPE` (P12), Kopfgeldfluss (P8).
- 🐞 **Fehler behoben:** Der Tag `illegal_weapons` listete fast nur nicht existierende Items (Messer, Brecheisen …) —
  Schusswaffen wurden deshalb weder beim Raid-Scan noch beim Waffen-Check des Ladenraubs erkannt. Jetzt echte Item-IDs.
- 📝 Keine „Hände hoch“-Animation; stattdessen Text über dem Kopf → Plan `docs/PLAN_NPC_OVERHEAD_TEXT.md` (Phase O5: Spieler-Overhead).
- 📝 **TODO:** Polizeistation als Sperrzone (5★ beim Betreten). Nicht möglich, solange Stationen keine Plot-Art sind (nur NPC-gebundene Positionen).
- ⚠️ Konfiszierte Ware wird vernichtet (keine Asservatenkammer, keine Rückgabe nach Haft). Items in Behältern im Inventar (Shulker) bleiben.
- ⚠️ Nichts davon wurde im Spiel getestet; nur die reine Logik hat Unit-Tests.

## 4d. Phase 10 (Client) — dieser Stand

- ✅ HUD: Zeile mit Kapitulations-Countdown bzw. Hinweis „[H] Ergeben“ (Sync über `WantedLevelSyncPacket.surrenderTicks`);
  Suchkreis/blinkende Sterne gab es seit Phase 4.
- ✅ Smartphone-App „Verbrechen“: Tab **Akte** ersetzt den Kautions-Tab (`RequestCriminalRecordPacket` → `CriminalRecordPacket`):
  offene Taten (neueste 50) und echte Strafvorschau (Geldstrafe, Haft, Kaution, Variante mit Kapitulation) aus `PoliceSentencing`,
  derselben Berechnung wie bei der Festnahme.
- 🐞 **Fehler behoben:** Der alte Kautions-Tab zeigte eine erfundene Kaution (1000 $ je Stern) und den Tipp „Kaution zahlen“ —
  beides gab es für Gesuchte nicht (Kaution gibt es nur im Gefängnis). Tab, Tipp und 15 tote Sprachschlüssel entfernt.
- ✅ Polizeifunk (`PoliceRadio`): gedrosselte Meldungen (30 s je Art) an den Gesuchten bei Verfolgung, Kampf, Rückzug und SWAT-Einsatz.
- 📝 **TODO:** Funk geht nur als Chatnachricht an den Gesuchten; Scanner-Item und Meldungen an Dritte fehlen.
- ✅ Akte ohne abgesessene Taten und ohne Raid-Geldstrafen (kommen erst bei der Festnahme) — bewusst so, erledigt.
- ✅ Akte lädt beim Öffnen/Aktualisieren, nicht live — bewusst so, erledigt.
- ⚠️ Nichts im Spiel getestet (GUI-Layout, Texte in der Spielschrift ungeprüft).

## 4e. Overhead-Texte (O1–O5)

Siehe `docs/PLAN_NPC_OVERHEAD_TEXT.md` (Abschnitt 6). Offen: 📝 ca. 40 Emoji-Zeichen oberhalb U+FFFF in den Sprachdateien (TODO);
⚠️ nichts im Spiel getestet/gemessen; ⚠️ keine Config-Screen-Zeilen für die `overhead_*`-Optionen.

## 5. Noch nicht begonnene Phasen

- 🚫 Phasen 6–8 Fahrzeuge/Helikopter.

## 6. Sonstiges aus früheren Arbeiten

- ⚠️ 49 rein testgenutzte Methoden bewusst behalten.
- ⏳ Optional: C1 (alle Tankrechnungen auf einmal zahlen), C2 (Admin-Befehle für gelöschte Methoden),
  C3 (hartkodierte englische Quest-Texte in `QuestManager`).
- ⏳ `docs/PLAN_DOOR_LOCKS.md` nicht umgesetzt; README-Verbrechensliste/Plan-Dokumente evtl. veraltet.
- ✅ Bewusst so gelassen (siehe `CLAUDE.md`): Bank-NPC ohne Quests, `PlotSyncHandler.relevantPlots` ungetestet,
  Nachrichten-Sync-Limit 50×100, nur Overworld.

## 7. TODOs aus der Polizei-Analyse (2026-12-16)

Details und Belege: `docs/ANALYSIS_POLICE_SYSTEM.md` (Abschnitt 3 und 6).
- 📝 F2 Dead-Code-Skript erkennt gleichnamige Methoden verschiedener Klassen nicht.
- 📝 F3 Alte Fahrzeugverfolgung noch aktiv (`PoliceAIHandler` PURSUE → `PoliceVehiclePursuit`); Entscheidung offen.
- 📝 F4 `PoliceRoadblock`: nur noch Aufräum-Restcode.
- 📝 F5 Behavior-Engine bei Polizei-NPCs (siehe `docs/PLAN_NPC_BRAIN.md`).
- 📝 F6 Diese Datei: Stand-Zeile "nach Phase 5", Widerspruch zu Sperrzonen (Abschnitt 4 vs. 4c), doppelte Zeile in Abschnitt 4.
- 📝 F7 Neustart-Zustand (Zeugenanruf, Suchzustand).
- 📝 F8 Balance im Spiel prüfen.
- 📝 F9 Overhead-Status SLEEPING/TRADING erst mit Brain-Phase B4.
- ✅ F1 behoben (Speicherleck bei entfernten Polizei-NPCs).

## 8. Unbewaffnete Gegenwehr (2026-12-16)

- ✅ Ansage im Kampf: "Waffe fallen lassen" nur mit gehaltener Waffe, sonst "Hör sofort auf!" (`event/overhead.police.stop_attacking`).
- ↩️ **Zurückgenommen:** Die Regel "Fäuste bis 3★ nur Gummimunition" (`fireMode(stars, resisting, armed)`) wurde wieder entfernt, nachdem der Polizist danach
  nach Faustschlägen/Schüssen nichts mehr tat. Es gilt wieder: 1★ Gummimunition, 2–4★ scharf bei Gegenwehr, 5★ Schießbefehl.
  Vom Besitzer im Spiel bestätigt: Mit der Rücknahme reagiert der Polizist wieder. `/policedebug` zeigt die letzte Entscheidung jedes Polizisten.
- 📝 **TODO (Ursache offen):** Der Zweig mit Gummimunition (`FireMode.NON_LETHAL`, `Weapon.RUBBER`) führte dazu, dass der Polizist scheinbar nichts tat. Warum, ist nicht geklärt
  (Verdacht: Schaden/Wirkung kaum sichtbar, oder der Zweig schießt nicht). Das betrifft auch 1★ bei Gegenwehr. Mit `/policedebug` und einem Test bei 1★ klären.
- ⚠️ Nicht im Spiel getestet.

## 9. Ergeben und Schieben (2026-12-16)

- 🐞 **Fehler behoben:** Wer von Polizisten geschoben wurde, verlor die Kapitulation (Tempo wurde aus der Positionsänderung gemessen).
  Jetzt zählt nur eigene Bewegung: Tempo wird nur gemessen, solange der Spieler eine Bewegungstaste drückt (`xxa`/`zza`);
  gilt auch für das schnelle Fesseln (`PoliceAIHandler`, "still").
- ⚠️ Nur Seitwärts-/Vorwärtseingabe zählt; Springen auf der Stelle, Fahrzeuge/Elytra sind nicht gesondert behandelt. Nicht im Spiel getestet
  (`xxa/zza` auf dem Server hängen vom Eingabepaket des Clients ab).

## 10. Suchkreis auf der Minimap (2026-12-16)

- 🐞 **Fehler behoben:** Der Suchkreis erschien auf der Minimap weit links neben der Karte. Ursache: Die Karte und das Navigationsziel zeichnen in einem
  eigenen Koordinatenraum (`scaleProj = Kartenskala / GUI-Skala`, `mapX/mapY = scWidth - 37`), die NPC-Marker und der Suchkreis wurden ohne diese Skalierung gezeichnet.
  `MapOverlayRenderer.renderNPCMarkers` skaliert jetzt mit `scaleProj`. Das betrifft auch die NPC-Marker der Minimap (bisher vermutlich ebenfalls verschoben).
- ⚠️ Nicht im Spiel getestet; die Ursache ist aus dem Code abgeleitet. Kartenrotation bleibt ungeprüft.
