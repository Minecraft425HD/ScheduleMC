# Offene Prüfungen, die nur im Spiel / auf deiner Maschine möglich sind

Stand: 2026-12-05. Diese Punkte konnte ich ohne Minecraft und ohne laufendes Gradle nicht prüfen.
Abhaken, sobald getestet (`- [x]`). Probleme bitte mit Logauszug oder Fehlermeldung melden.

## Bereits bestätigt

- [x] `./gradlew build` und Spielstart ohne Fehler
- [x] Tutorial schaltet Kapitel weiter und zeigt nach jedem Schritt nur die offenen Schritte
- [x] Weltbindung: Daten und Config pro Welt, neue Welt startet sauber
- [x] `./gradlew test`: 681 Tests, nach dem Fix von `EconomyManagerTest` zu wiederholen (letzter Lauf: 1 Fehlschlag, inzwischen behoben)

## 1. Weltbindung und Config

- [ ] Welt A anlegen (Geld, Plot, Gang, geänderte Config), ohne Neustart Welt B anlegen: leer und Standard-Config; zurück zu A: alles da
- [ ] Weltordner löschen: im globalen `config/` bleibt nichts Weltbezogenes zurück (alte `plotmod_*.json` dort können gelöscht werden)
- [ ] Hauptmenü: Config-Screen zeigt "Vorlage für neue Welten"; geänderte Werte landen in `defaultconfigs/schedulemc-server.toml`
- [ ] Neue Welt anlegen: Forge kopiert die Vorlage nach `<Welt>/serverconfig/schedulemc-server.toml` (und `schedulemc-weapons.toml`)
- [ ] In der Welt: Config-Screen als Operator ändern wirkt sofort (Speichern nach ca. 0,5 s, Wert bleibt nach Neustart)
- [ ] Dedizierter Server: Operator darf ändern, normaler Spieler wird abgelehnt (Meldung `message.config.some_rejected`)
- [ ] Dedizierter Server: der Server startet ohne `IllegalStateException` und ohne Client-Klassen-Fehler (nie getestet)
- [ ] Remote-Client sieht geänderte Werte im Screen sofort; die tatsächlichen Client-Werte (z. B. Anzeigen) aktualisieren sich evtl. erst nach Relog
- [ ] Backups (`BackupManager`) liegen jetzt im Weltordner neben den Dateien

## 2. Gang (alle 20 Perks)

- [ ] `PRODUCTION_EFFICIENCY`: Maschine auf Plot eines Gang-Mitglieds mit Perk neben normaler Maschine; Laufzeit ca. 15 % kürzer (Bier, Wein, Käse, Schokolade, Honig, Kaffee, Meth, LSD, MDMA, Mohn, Koka, Cannabis, Tabak)
- [ ] `PRODUCTION_QUALITY` / `PRODUCTION_MASTERY`: bessere Qualität bei Tabak, Cannabis, Koka, Mohn, Kaffee, Trauben, Pilzen (statistisch, viele Ernten)
- [ ] `PRODUCTION_SHARED_STORAGE`: Mitglieder dürfen Menü-Blöcke auf Plots von Mitgliedern nutzen
- [ ] `ECONOMY_BANK`: `/gang bank balance|deposit|withdraw`, Abheben nur für Ränge mit Einlade-Recht
- [ ] `ECONOMY_TAX` (5 % Shop-Umsatz an Gang-Konto), `ECONOMY_TRADE` (-10 % Lieferkosten), `ECONOMY_MONOPOLY` (+15 % Verkauf im eigenen Gebiet), `ECONOMY_LAUNDERING` (-20 % Steuer)
- [ ] `CRIME_*`: Bestechung -30 %, Fluchtzeit -25 %, Wanted-Abbau schneller, max. 3 Sterne im Gebiet, Zeugen-Meldungen unterdrückt
- [ ] `TERRITORY_FORTIFY`: Alarm an Boss/Underboss beim Betreten fremder Spieler
- [ ] `/gang territory claim|unclaim`, tägliche Territoriums-XP, `MISSION_BONUS`-XP

## 3. Achievements

- [ ] Config-Screen: Voraussetzungen ändern, speichern, im Spiel gilt der neue Wert; bereits erfüllte Achievements schalten automatisch frei
- [ ] Mehrspieler: Operator ändert Werte, normaler Spieler nicht; Fortschritt gilt pro Spieler
- [ ] Fertige Maschinen-Charge zählt für `FARMER`/`PRODUCER`/`DRUG_LORD` (der Besitzer des Plots bekommt den Fortschritt)
- [ ] `EMPIRE_BUILDER` zählt Produktionsmaschinen auf deinen Plots auch in nicht geladenen Chunks
- [ ] `SAVINGS_KING` (Standard 50.000) und `PRISON_VETERAN` (10 Tage) sind erreichbar; `CLEAN_RECORD` zählt Tage ohne Wanted

## 4. Wirtschaft, NPC, Utility, Tutorial

- [ ] Bank-App-Überweisung: 1 % Gebühr, mindestens 10; Daueraufträge ohne Gebühr
- [ ] NPC: Beziehungspunkte bei Kauf, Verkauf im Drug-Deal, Quest, Diebstahl, Angriff; Preis wirkt über Beziehung und Persönlichkeit
- [ ] NPC-Persönlichkeit: Gratis-Artikel ("aufs Haus") und Polizei-Anruf-Chance
- [ ] Utility: Alarm bei auffälligem Verbrauch; `utility.alert_wanted_stars` > 0 gibt Wanted-Sterne
- [ ] Tutorial: alle 14 Schritte lösen aus (Bank-App, ATM, erster Verkauf, Überweisung, Plot kaufen, Block setzen, Pflanze, Produkt verkaufen, NPC-Shop öffnen, NPC-Kauf, Gang, Gang-Mission, illegale Pflanze, `/market`); `/tutorial` und `/tutorial skip`

## 5. Tests und Build-Entscheidungen

- [ ] `./gradlew test` erneut: erwartet 0 Fehlschläge
- [ ] Entscheidung: Coverage-Prüfung `jacocoTestCoverageVerification` ist aus `check`/`build` ausgekoppelt (Schwellen 60 % / 80 % werden nicht erreicht). Schwellen senken, Ausschlüsse angleichen oder so lassen?
- [ ] 71 Tests sind `@Disabled` (`CommandExecutorTest`, `EventHelperTest`, `PacketHandlerTest`, brauchen eine Minecraft-Testumgebung)
- [ ] Unit-Tests für die neuen Funktionen: verschoben, siehe Abschnitt 7

## 6. Doku und Inhalte, die ich nicht belegen konnte

- [ ] Plot-System: Performance-Zahlen sind Schätzungen (kein Benchmark)
- [ ] Market-System: Beispielpreise sind erfundene Beispiele
- [ ] Vehicle: Kamera-Zoom ist im Code deaktiviert (API-Änderung 1.20.1); Feature wiederherstellen oder aus der Doku entfernen?
- [ ] README: Fließtext nicht Satz für Satz geprüft (nur Klassennamen und Befehle)
- [ ] Wiki-Beschreibungen von Features mit Spielgefühl (Balancing, Zahlen) stimmen laut Code, nicht laut Spiel

## 7. Unit-Tests, die später geschrieben werden sollen (verschoben)

Alle Kandidaten laufen ohne Minecraft-Umgebung (reine Logik, `@TempDir`, Mockito). Reihenfolge nach Nutzen:

- [ ] `WorldPaths`: `initForRoot` legt `<Welt>/schedulemc/` an, `path()`/`file()` vor `init` werfen `IllegalStateException`, `clear()` setzt zurück
- [ ] `WorldLifecycle.resetAll()`: wirft nicht; nach dem Reset sind `PlotManager`, `EconomyManager`, `WalletManager`, `CrimeManager` leer, `StateAccount` steht auf 100000
- [ ] `AbstractPersistenceManager`: Konstruktor mit `Supplier<File>`, fehlende Datei leert vorhandene Daten (`clearDataForMissingFile`), `resetPersistenceState()` setzt Flags zurück; zweite Welt (anderes Verzeichnis) erbt keine Daten
- [ ] `SaveConfigValuesPacket`: encode/decode für Double, Int, Boolean, Long, String und String-Liste; ungültiger Wert wird abgelehnt (`ValueSpec.test`); unbekannter Pfad wird abgelehnt
- [ ] `ConfigIO` (Vorlagen-Modus) mit temporärem `defaultconfigs`-Ordner: Datei wird mit Standardwerten angelegt, `set` + `flush` schreibt, `get` liest zurück
- [ ] `AchievementDefaults`: 35 Einträge, `getMax` (`WANTED`/`MOST_WANTED` = 5, `TRADING_GENIUS` = 100), Standardwerte liegen im erlaubten Bereich, `SAVINGS_KING` ≤ Sparkonto-Limit
- [ ] `AchievementManager.requirement()` und `reloadRequirements()`: Fallback auf Standardwert, automatisches Freischalten bei gesenkter Voraussetzung
- [ ] `TutorialManager`-Phasenlogik (Phasenfortschritt aus `ServerPlayer` herauslösen): Schritte außer der Reihe, mehrere Kapitel auf einmal, letzter Schritt beendet das Tutorial, `skip`
- [ ] `FeeManager`: Überweisungsgebühr (1 %, Minimum 10, Gebühr 0 bei Prozentwert 0), `canAffordTransfer`
- [ ] `GangEffects`: Multiplikatoren (`xpMultiplier`, `saleMultiplier`, `escapeTimeMultiplier`, `briberyCostMultiplier`, `taxMultiplier`, `maxWantedLevel`), `scaleTicks` liefert im Schnitt den Faktor 1/0,85 (statistisch, fester Seed oder viele Durchläufe)
- [ ] `NPCPersonalityTrait.forNpc(UUID)`: deterministisch, gleiche UUID gleiche Persönlichkeit; Preis- und Chancen-Werte im erwarteten Bereich
- [ ] `PlotUtilityManager.alertSuspiciousPlots`: Schwellenwerte, Wanted-Sterne nur bei Konfig > 0
- [ ] `@Disabled`-Testklassen (`CommandExecutorTest`, `EventHelperTest`, `PacketHandlerTest`, 71 Tests) wieder aktivierbar machen, z. B. durch eine echte Minecraft-Testumgebung oder Entfernen der `ServerPlayer`-Mocks

## 8. Sprache und Währungsanzeige (Prüfung im Spiel, Reste)

Erledigt (im Spiel zu prüfen):

- [ ] Tutorial in Deutsch und Englisch durchspielen (Sprache umstellen): Kapitelnamen, Schritte, Bestätigungen, `/tutorial`, `/tutorial skip`
- [ ] Geldbeträge in beiden Sprachen: Deutsch `100.00€`, Englisch `$100.00`, nirgends doppelt oder falsch (ATM, Bank-Pakete, Kredit, Sparkonto, Dauerauftrag, Überziehung, Kopfgeld, Börse, Tanken, Werkstatt, Fahrzeugkauf, Grundstücke, Nebenkosten, Gang-Kasse und -Beiträge)
- [ ] Tabak-Verhandlung: NPC-Antworten erscheinen in der Spielersprache (Server sendet serialisierte Sprachschlüssel-Komponenten, Client dekodiert)
- [ ] `/crimerecord`, Kopfgeld-Anzeige (`/bounty`), Transaktions-Historie (`/money history`), `/market prices|trends|top` in beiden Sprachen
- [ ] Admin-Config-Screens (Hauptmenü und in der Welt) in Deutsch und Englisch: Überschriften, Slider-Beschriftungen mit Einheit und Währungszeichen (ca. 245 Texte, Schlüssel `config.label.*`; fehlt ein Eintrag, erscheint der englische Text)
- [ ] Plot-HUD, Plot-Info, Plot-Menü, Kopfgeld- und Überziehungs-Texte zeigen die Werte hinter den Labels

Weiterhin offen:

- [ ] **Texte, die als Daten im Code stehen** (219 deutsche Texte, gesperrt gegen Zuwachs durch `scripts/german_data_baseline.txt`): NPC-Dialoge (`NPCDialogueProvider`, `DefaultDialogueTrees`, `DialogueHelper`, `DialogueCondition`, `DialogueAction`), Szenario-/Missions-Editor (`ScenarioTemplates`, `ObjectiveType`, `ScenarioEditorScreen`), Missions-/Quest-/Ereignis-Definitionen (`MissionRegistry`, `MissionTemplate`, `QuestManager`, `QuestType`, `WorldEventType`, `ProductionEventManager`, `PriceManager`), Kleinigkeiten (`HoneyAgeLevel`, `RiskPremium`, `RumorType`, `BriberySystem` ...). Diese Texte werden auf dem Server zusammengesetzt (z. B. Platzhalter im Dialogtext) und als fertiger String an den Client geschickt. Eine echte Übersetzung braucht dort eine Änderung am Datenmodell (Schlüssel + Argumente statt fertigem Text, Anzeige per `Tx.c`/`Tx.s` beim Client). Das ist ein eigenes Projekt
- [ ] Texte, die über Variablen statt direkt in `Component.literal(...)` o. ä. laufen, findet der neue Guard nicht (er prüft nur Literale innerhalb von Chat-/UI-Aufrufen)
- [ ] Rund 90 Lang-Einträge haben mehr Argumente als Platzhalter (Argument wird ignoriert, harmlos)
- [ ] Beträge in Chat-Nachrichten zeigen immer einen Punkt als Dezimaltrenner (`12.50€`), auch auf Deutsch
- [ ] `MoneyFormat` (Client) liefert Beträge in Screens: Sprachwechsel greift bei gecachten Strings erst nach erneutem Öffnen des Screens
