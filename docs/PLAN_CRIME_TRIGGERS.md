# Plan: Verbrechens-Typen und ihre Auslöser (B1, inkl. B2)

Stand: 2026-12-13 · Status: **Analyse und Plan, noch nichts umgesetzt.**
Ziel: Jeder `CrimeType` ist entweder durch ein echtes Spielereignis erreichbar oder wird gestrichen. Dazu die
Grundlagen reparieren, damit Verbrechen einheitlich wirken. Alle Aussagen unten sind gegen den Code geprüft.

---

## 1. Ist-Zustand

### 1.1 Zwei getrennte Wege, die sich überlappen

| Weg | Was passiert | Wer ruft ihn auf |
|---|---|---|
| **Wanted-Weg** `CrimeManager.addWantedLevel(...)` | erhöht die Sterne; die Variante **mit** `CrimeType` nimmt `getWantedStars()` und legt einen `CrimeRecord` an, die Variante **ohne** Typ nimmt rohe Sterne und legt **keinen** Record an | Dietrich (+1), Hacking-Tool (+2), Diebstahl (+2), K.o./Angriff (1–4), Raid (bis +3), Smartphone-Schutz (+1), Zeugenmeldung (+1); **mit Typ nur:** `TrafficViolationHandler` (HIT_AND_RUN, RECKLESS_DRIVING) und `PoliceWarningSystem` (EVADING_POLICE) |
| **Zeugen-Weg** `WitnessManager.registerCrime(...)` | Zeugenberichte, NPC-Erinnerung und Angst, Gerücht, Fraktions-Ruf; später meldet ein Zeuge das Verbrechen (+1 Stern, wenn Polizei im Umkreis 50 Blöcke) | `CrimeEventHandler` (Angriff/Tötung), Hacking-Tool, Diebstahl, Verkehr, Raid, Verhaftung, Bestechung, NPC-Aktionen, Smartphone-Schutz |

Folgen:
- **Doppelzählung:** Diebstahl, K.o. und Smartphone-Schutz rufen beide Wege auf. Die Sterne kommen sofort **und**
  nochmal +1 über die Zeugenmeldung.
- **Doppelte Rufstrafe:** `registerCrime` zieht `FactionManager.onCrimeCommitted` (Schwere × 5 bei LAW) ab, danach
  zieht `NPCLifeSystemIntegration.onCrimeWitnessed` nochmal (Sterne × 2).
- **Lückenhafte Historie:** `CrimeRecord`/`/crimerecord` enthält nur Verkehrsdelikte und Flucht vor der Polizei.
- **Geldstrafe und Haftzeit eines Typs sind nur Anzeige** (`CrimeRecord`). Die echte Haft ergibt sich aus
  Sternen × Sekunden, die Kaution aus Sternen × 1000. Der Typ wirkt also über **Sterne, Record, Zeugen-Reaktion,
  Gerücht, Bestechungspreis**.

### 1.2 Fehler und Altlasten, die beim Anfassen sowieso auffallen

| # | Befund | Fundstelle |
|---|---|---|
| H1 | `CrimeEventHandler` nutzt `getAttackStrengthScale()` (Wert 0..1) und vergleicht ihn mit 2.0 und 5.0. **ASSAULT und AGGRAVATED_ASSAULT sind dort nie erreichbar**, es bleibt nur THREAT oder (mit Waffe) ARMED_VIOLENCE | `CrimeEventHandler.onEntityAttack` |
| H2 | Tötung eines NPC wird als `ARMED_VIOLENCE` gemeldet (Kommentar im Code: „oder MURDER wenn hinzugefügt“); `MURDER` existiert längst | `CrimeEventHandler.onLivingDeath` |
| H3 | Jede **Verhaftung** registriert ein erfundenes Verbrechen (Stufe 1 → Diebstahl, 2 → Ladendiebstahl, …). Das erzeugt neue Gerüchte, Angst bei Zeugen und Rufstrafen, obwohl der Spieler nur verhaftet wird | `PoliceAIHandler` (Zeilen ~518–537) |
| H4 | Der Raid meldet **immer** `DRUG_DEALING_LARGE`, unabhängig von der gefundenen Menge | `PoliceRaidPenalty` |
| H5 | Hacking-Tool meldet bei Alarm `PETTY_THEFT` statt eines Einbruchs; **erfolgreiche** Einbrüche (Dietrich/Hacking) lösen gar kein Verbrechen aus, nur Fehlschläge mit Alarm | `HackingToolItem`, `LockPickItem` |
| H6 | `TrafficViolationHandler` greift bei **jeder** Verletzung eines NPC durch einen Spieler, der in einem Fahrzeug sitzt (auch Schüsse aus dem Auto) | `TrafficViolationHandler` |
| H7 | Deutsche Texte, die der Guard nicht findet: `HIT_AND_RUN("Fahrerflucht", …)`, Gerüchttext „was at … beobachtet“ mit „einem Diebstahl/einem Angriff/…“ (`getCrimeDescription`), Erinnerung „Zeuge: …“, Rumor „… bei <ort>“, Hacking-Tool „(noch N Versuche uebrig)“ | `CrimeType`, `NPCLifeSystemIntegration`, `WitnessManager`, `HackingToolItem` |
| H8 | `WitnessManager.wantedPlayers` / `bounties` (B2) werden nur befüllt, nie gelesen oder geleert. Die echten Systeme sind `CrimeManager` (Sterne) und `BountyManager` (Kopfgeld, ab Stufe 3 automatisch) | `WitnessManager.addToWantedList` |
| H9 | Config `police.speed_limit_default` (GUI-Zeile „Tempolimit“) wird von **keinem** Code gelesen | `ModConfigHandler`, `PoliceConfigScreen` |
| H10 | `docs/PLAN_DOOR_LOCKS.md` §7 will einen neuen Typ `BREAKING_AND_ENTERING`; der passende Typ `BURGLARY` existiert schon | Plan-Doku |
| H11 | README nennt „drug possession, vehicle theft, lockpicking“ als Verbrechen. Davon gibt es nur Dietrich/Hacking (ohne Typ); Fahrzeugdiebstahl und Drogenbesitz gibt es nicht | `README.md` Abschnitt 4 |

---

## 2. Bewertung der 14 Typen ohne Auslöser

Legende: **BAUEN** = klares Spielereignis vorhanden · **BAUEN (Entscheidung)** = geht, braucht aber deine
Vorgabe · **STREICHEN** = es gibt keine passende Spielmechanik.

| Typ | Sterne/Tage | Spielmechanik vorhanden? | Empfehlung | Auslöser |
|---|---|---|---|---|
| `MURDER` | 3 / 7 | ja: NPC wird von Spieler getötet | **BAUEN** (trivial) | `CrimeEventHandler.onLivingDeath` statt `ARMED_VIOLENCE` |
| `POLICE_ASSAULT` | 5 / 14 | ja: Angriff/K.o. auf Polizei-NPC | **BAUEN** | `CrimeEventHandler` + `NPCKnockoutHandler` (dort heute 4 Sterne und `ARMED_VIOLENCE`) |
| `BURGLARY` | 2 / 3 | ja: Dietrich, Hacking-Tool, Code-Cracker, Bypass, OmniHack auf Tür eines **fremden** Plots | **BAUEN** | bei Erfolg (nicht nur bei Alarm); ersetzt das geplante `BREAKING_AND_ENTERING` |
| `TERRORISM` | 5 / 20 | ja: Splittergranate (`ThrownWeaponGrenade.explode`) | **BAUEN** | Detonation mit NPC im Radius oder in einem Plot; Cooldown |
| `PRISON_ESCAPE` | 4 / 10 | teilweise: Teleport wird blockiert, **Verlassen der Zelle per Laufen wird nirgends geprüft** | **BAUEN** | Tick prüft Abstand zur Zelle; Rückteleport + Sterne. Zelle muss vorher im Spiel auf Fluchtwege geprüft werden |
| `DRUG_DEALING_SMALL` | 2 / 4 | ja: Verkauf gepackter Drogen an NPC (`NegotiationPacket`, alle Nicht-Tabak-Sorten) und Raid | **BAUEN (Entscheidung)** | siehe 2.1 |
| `VANDALISM` | 1 / 1 | nur als **Versuch**: Abbau/Platzieren auf fremden Plots wird von `BlockProtectionHandler` abgebrochen | **BAUEN (Entscheidung)** | siehe 2.2 |
| `ARSON` | 3 / 6 | nur als Versuch (Feuerzeug/Lavaeimer/TNT auf fremdem Plot) | **BAUEN (Entscheidung)**, nur zusammen mit VANDALISM | siehe 2.2 |
| `TRESPASSING` | 1 / 1 | schwach: Plots haben keine Wände, Gehen über Privatplots ist erlaubt | **BAUEN (Entscheidung)** oder streichen | siehe 2.3 |
| `GANG_VIOLENCE` | 3 / 5 | nur wenn PvP gewollt ist (Spieler gegen Spieler anderer Gang) | **BAUEN (Entscheidung)** | siehe 2.4 |
| `TRAFFIC_VIOLATION` | 1 / 0 | Tempolimit-Config existiert, wird aber nicht gelesen (H9); Geschwindigkeit des Fahrzeugs ist verfügbar | **BAUEN (Entscheidung)** | siehe 2.5 |
| `FRAUD` | 1 / 2 | keine Betrugs-Mechanik; nächstes Ereignis ist die Schuldenhaft (`OverdraftManager` → `imprisonPlayerForDebt`) | **STREICHEN** (oder nur Record bei Schuldenhaft) | siehe 2.6 |
| `BLACK_MARKET` | 1 / 2 | kein Schwarzmarkt-Handel; überlappt mit Drogenhandel | **STREICHEN** | – |
| `DRUG_USE` | 1 / 1 | **nein**: es gibt keine konsumierbaren Drogen (nur Kaffee, Wein, Honig sind essbar) | **STREICHEN** | – |

### 2.1 Drogenhandel (SMALL/LARGE)
Der Verkauf von Drogen an NPCs ist der Kern des Spiels. Würde jeder Verkauf Sterne bringen, wäre der Spielablauf
unspielbar. Vorschlag:
- Verkauf bei **Zeugen ohne Polizei**: nur `registerCrime(DRUG_DEALING_SMALL)` (Gerücht, Erinnerung, Zeugenbericht),
  **keine** sofortigen Sterne. Sterne kommen nur über die bestehende Zeugenmeldung (+1, wahrscheinlich nur bei Polizei).
- **Polizei in Sichtweite (z. B. 20 Blöcke)**: sofort die Sterne des Typs.
- **Raid:** Typ nach gefundener Menge (`ScanResult`): wenige Items/Pflanzen → SMALL, ab Schwelle → LARGE (statt immer LARGE, H4).
- Schwelle und Verhalten bei Zeugen sind konfigurierbar anzulegen.

### 2.2 Vandalismus und Brandstiftung
Es wird nichts tatsächlich zerstört (Plot-Schutz bricht alles ab). Vorschlag: ein **Versuchs-Zähler** je Spieler in
`BlockProtectionHandler`: ab 3 abgebrochenen Abbau-/Platzierungs-Versuchen in 60 s **und** einem Zeugen (NPC) im Umkreis
→ `VANDALISM`; Feuerzeug/Lavaeimer/TNT auf fremdem Plot → `ARSON`. Ohne Zeugen passiert nichts, so gibt es keinen Ärger
durch Fehlklicks. Admins (OP 2) sind ausgenommen (wie heute).

### 2.3 Hausfriedensbruch
Nur sinnvoll für **Sperrzonen**: Plots vom Typ `GOVERNMENT` und `PRISON` sowie Polizeiwache, plus Tür-Einbruch (siehe
BURGLARY). Auf normalen Privat-Plots wäre jedes Überqueren eine Straftat. Alternative: Typ streichen.
Bei Sperrzone: Eintritt prüfen im Spieler-Tick (Plot-Wechsel), Cooldown 60 s, Zeuge nötig.

### 2.4 Bandengewalt
Nur umsetzbar, wenn PvP erlaubt ist. Dann: Tötung/K.o. eines Spielers aus **anderer Gang** → `GANG_VIOLENCE` (Tötung
außerdem `MURDER`?). Wenn PvP auf deinem Server aus ist, **streichen**.

### 2.5 Verkehrsverstoß
Das ungenutzte Tempolimit macht das naheliegend: Fahrer fährt schneller als Limit **und** Polizei-NPC in
~30 Blöcken Sicht → `TRAFFIC_VIOLATION` (1 Stern), Cooldown 60 s. Dafür muss die Config `police.speed_limit_default`
sauber angebunden werden (Einheit klären: heute 0.5–2.0 ohne Dokumentation, Fahrzeug-Geschwindigkeit ist in Blöcken/Tick).
Alternative: Typ **und** Config-Zeile streichen.

### 2.6 Betrug
Einzige Anbindung wäre ein Record bei Schuldenhaft (`imprisonPlayerForDebt`). Ohne Sterne (die Haft ist schon die Strafe).
Sonst streichen.

---

## 3. Umsetzungsplan (Reihenfolge)

### Phase 0 – Grundlage (muss vor den Auslösern stehen)
1. **Ein Einstieg `CrimeReporter.commit(player, type, pos, victim, options)`** (neue Klasse, `npc/life/witness`):
   legt immer den `CrimeRecord` an, vergibt Sterne **einmal** (entweder sofort bei Polizei-Zeugen/Sperrzone/
   Tat vor Ort, oder später über die Zeugenmeldung, nie beides), ruft `registerCrime` und `onCrimeWitnessed`
   **ohne doppelte Rufstrafe** auf.
2. Alle heutigen Aufrufer darauf umstellen (Dietrich, Hacking, Diebstahl, K.o., Smartphone, Verkehr, Raid, Flucht,
   NPC-Aktionen, Bestechung). Verhalten bleibt gleich, nur ohne Doppelzählung. **Hier ändert sich die Balance:**
   Verbrechen bringen dann je einmal Sterne und Rufstrafe.
3. **Fehler H1–H3 beheben:** echte Schadenswerte aus `LivingHurtEvent` statt `getAttackStrengthScale`, `MURDER`
   statt `ARMED_VIOLENCE` bei Tötung, Verhaftung registriert **kein** erfundenes Verbrechen mehr.
4. **H7/H10:** deutsche Texte durch `Tx.c`/Lang-Schlüssel ersetzen (`CrimeType.displayName` auf Englisch),
   Guard `check-german-strings.sh` so erweitern, dass er diese Fälle findet (Test gegen eingeschleuste Beispiele).
5. **B2/H8:** `WitnessManager.wantedPlayers`/`bounties` entfernen. Ersatz ist `CrimeManager` + `BountyManager`.

### Phase 1 – Eindeutige Auslöser
`MURDER`, `POLICE_ASSAULT`, `BURGLARY`, `TERRORISM`.
Je Auslöser: Cooldown gegen Spam, Zeugen-/Polizei-Regel wie in Phase 0, Admin-Ausnahme, Test.

### Phase 2 – Auslöser mit Entscheidung (nach deiner Freigabe)
`DRUG_DEALING_SMALL/LARGE`, `VANDALISM` + `ARSON`, `TRESPASSING` (Sperrzonen), `GANG_VIOLENCE`,
`TRAFFIC_VIOLATION` (inkl. Tempolimit-Config), `PRISON_ESCAPE`.

### Phase 3 – Streichen und aufräumen
`DRUG_USE`, `BLACK_MARKET`, `FRAUD` (falls so entschieden): Enum-Werte, `getCrimeDescription`-Zweige, Lang-Schlüssel
(`enum.crime_type.*`), Doku; README-Abschnitt 4 an den Ist-Stand anpassen (H11). Keine Rückwärtskompatibilität nötig
(CLAUDE.md), bestehende Records mit entfernten Typen werden beim Laden verworfen.

### Tests
- Je Typ ein Test, dass der Auslöser den Typ meldet (Reporter-Schicht ohne Minecraft-Server testbar; Forge-Events bleiben
  wie bisher ungetestet und werden per Quellcode-Prüfung belegt).
- Test: ein Verbrechen erzeugt genau **einen** Record, Sterne **einmal**, Rufstrafe **einmal**.
- Test: Raid-Typ nach Menge; Versuchs-Zähler Vandalismus (Schwelle, Zeuge, Zeitfenster).
- Test, dass **jeder** `CrimeType` im Code einen Auslöser hat (Liste der erlaubten Ausnahmen leer) – so kann das
  Problem nicht wiederkommen.
- Verifikation wie immer: Build, alle Tests, drei Guards, `txmissing`, `missing`, `dead3`, `dead4`, Lang-Parität.

---

## 4. Entscheidungen, die ich von dir brauche

| # | Frage | Empfehlung |
|---|---|---|
| E1 | Phase 0 (Einstieg vereinheitlichen, Doppelzählung weg) umsetzen? Ändert die Balance (weniger Sterne bei Diebstahl/K.o.) | **Ja** |
| E2 | Drogenverkauf an NPCs: nur Zeugen/Gerücht, Sterne nur mit Polizei in Sicht (2.1)? | **Ja** |
| E3 | Vandalismus/Brandstiftung über Versuchs-Zähler mit Zeugen (2.2)? | **Ja** |
| E4 | Hausfriedensbruch nur in Sperrzonen (Government/Prison/Polizeiwache) (2.3)? | **Ja, sonst streichen** |
| E5 | Ist PvP auf dem Server erlaubt? Dann `GANG_VIOLENCE` bauen, sonst streichen | hängt von PvP ab |
| E6 | Tempolimit: Verkehrsverstoß bauen und Config anbinden, oder beides streichen (2.5)? | **bauen** |
| E7 | `POLICE_ASSAULT` hat 5 Sterne; heute gibt Polizei-K.o. 4. Sterne auf 4 senken oder bei 5 lassen? | **auf 4 senken** |
| E8 | `DRUG_USE`, `BLACK_MARKET`, `FRAUD` streichen (2.6: FRAUD optional als Record bei Schuldenhaft)? | **streichen** |
| E9 | `PRISON_ESCAPE`: Zelle vorher im Spiel auf Fluchtwege prüfen (kann ich hier nicht testen) | du prüfst, ich baue den Tick |
