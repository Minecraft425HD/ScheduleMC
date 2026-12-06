# Plan: Tür-Schloss-Mechanik (Abbauen, Knacken, Sprengen, Zurücksetzen)

Stand: 2026-12-06 · Status: **Plan, noch nichts davon umgesetzt** (außer dem Bereinigungs-Sicherheitsnetz aus Commit `16bdafc`).

Dieser Plan beschreibt, wie Türen mit Schloss sich verhalten sollen, abhängig davon, **wer** die Tür **wo** abbaut,
knackt oder sprengt. Er ist so aufgebaut, dass er Punkt für Punkt abgearbeitet werden kann. Offene Entscheidungen stehen
gesammelt in Abschnitt 12; für jede gibt es eine empfohlene Vorgabe, damit nach deiner Freigabe sofort gebaut werden kann.

---

## 1. Auftrag in einem Satz

1. **Eigenes Grundstück:** Wer dort eine Tür mit Schloss abbaut, bekommt die Tür **und** das Schloss als Item. Der Schloss-Eintrag
   (Code/Lock-ID) verschwindet.
2. **Fremde und öffentliche Grundstücke:** Die Tür wird dort nicht abgebaut. Wird sie **geknackt** (Dietrich, Hacking-Tool,
   Code-Eingabe) oder **gesprengt**, wird sie danach wieder **zurückgesetzt**, sonst funktioniert die Tür-Mechanik (Einbruch,
   Mission, Wiederholung) nur ein einziges Mal.

---

## 2. Ist-Zustand (nach Code-Lesen, mit Fundstellen)

| Thema | Ist-Zustand | Datei |
|---|---|---|
| Speicher | `LockManager`: Map `dim:x:y:z` (immer **untere** Türhälfte) → `LockData`; Datei `schedulemc_locks.json` | `lock/LockManager.java` |
| Eintrag | `lockId`, `type`, Besitzer (oder `NO_OWNER` bei Admin), Position, Dimension, Code, Code-Rotation, `authorizedPlayers`, `placedTime` | `lock/LockData.java` |
| Schloss-Typen | SIMPLE, SECURITY, HIGH_SECURITY (Alarm), COMBINATION (nur Code), DUAL (Schlüssel + Code, Alarm) | `lock/LockType.java` |
| Schloss setzen | `DoorLockItem.useOn`: überall, auch auf **fremden/öffentlichen Plots**; Admin (OP 2) setzt Schlösser ohne Besitzer | `lock/items/DoorLockItem.java` |
| Tür abbauen (Spieler) | Auf fremden/öffentlichen Plots **abgebrochen** (`BlockProtectionHandler`), auf eigenem Plot erlaubt. **Bis Commit `16bdafc` blieb der Eintrag stehen, jetzt wird er gelöscht, aber ohne Drop** | `events/BlockProtectionHandler.java`, `lock/DoorLockHandler.java` |
| Explosion | `PlotProtectionHandler.onExplosion` leert in **jedem** Plot die Liste der betroffenen Blöcke (Welt-Schutz fest `true`). Außerhalb von Plots zerstört eine Explosion die Tür normal | `region/PlotProtectionHandler.java` |
| Dietrich | `LockPickItem`: Chance je Schloss-Typ; bei Erfolg wird die Tür **umgeschaltet** (auf/zu), das Schloss bleibt unverändert; Alarm nur bei Fehlschlag und nur HIGH_SECURITY/DUAL | `lock/items/LockPickItem.java` |
| Hacking | `HackingToolItem` (Cracker/Bypass/Omni): 50 % Chance, bei Erfolg Tür auf, nach 60 Ticks per `TickTask` zu; Schloss bleibt | `lock/items/HackingToolItem.java` |
| Code-Eingabe | `CodeEntryPacket`: richtiger Code öffnet die Tür, Auto-Close per `TickTask`. **Kein Limit für Fehlversuche** (Brute-Force möglich) | `lock/network/CodeEntryPacket.java` |
| Schlüssel | `KeyItem` trägt `lockId`; gültig nur, solange `isKeyValidForLock` das Schloss findet. Nach Löschen des Eintrags sind Schlüssel automatisch wertlos, bleiben aber im Inventar | `lock/items/KeyItem.java`, `LockManager.isKeyValidForLock` |
| `/lock remove` | Entfernt nur den Eintrag. Kein Schloss-Item zurück, keine Prüfung, ob die Tür noch da ist | `lock/LockCommand.java` |
| Explosionsquellen im Spiel | `ThrownWeaponGrenade` (Stärke 3, `MOB`), `ReductionKettleBlockEntity` (Stärke 4, `BLOCK`, Unfall), Vanilla-TNT/Creeper | `weapon/entity/ThrownWeaponGrenade.java` |
| Missions-Schlösser | Admin-Schlösser (`NO_OWNER`) werden für Szenarien/Missionen genutzt; Missions-Objectives referenzieren `lock_id` | `lock/items/DoorLockItem.java`, `secretdoors/mission/*` |
| Sicherheitsnetz (neu) | Break-Event, Explosion und ein 30-Sekunden-Check entfernen Einträge, deren Tür weg ist | `lock/DoorLockHandler.java` |

**Folgerung:** Auf fremden/öffentlichen Plots kann eine Tür derzeit **weder abgebaut noch gesprengt** werden. Knacken öffnet sie
nur ein einziges Mal; das Schloss bleibt, die Tür bleibt dort geschlossen/geöffnet wie zuletzt. Genau das macht die
Einbruchs-Mechanik unbrauchbar.

---

## 3. Begriffe (damit alle Regeln eindeutig sind)

- **Tür-Position**: immer die untere Hälfte. Obere Hälfte wird in jeder Eingangsstelle normalisiert.
- **Beziehung Spieler → Tür** (wird zentral in einer Klasse `DoorAccess` berechnet, nirgends sonst):
  - `OWN`: Plot an der Tür-Position existiert und `plot.hasAccess(uuid, pos)` (Besitzer, Trusted, Mieter, Apartment-Mieter), **oder** kein Plot da und der Spieler ist im Schloss autorisiert (Besitzer/`authorized`).
  - `FOREIGN`: Plot existiert, Spieler hat keinen Zugriff, Plot hat einen Besitzer/Mieter.
  - `PUBLIC`: Plot ist `isPublic()` oder Typ `PUBLIC/GOVERNMENT/SHOP/PRISON/...` (Staatsbesitz).
  - `WILDERNESS`: kein Plot und Spieler nicht autorisiert.
  - `ADMIN`: OP Level 2 (überschreibt alles).
- **Lock-Herkunft**: `PLAYER` (Besitzer-UUID) oder `ADMIN/MISSION` (`NO_OWNER`).
- **Breach (Aufbruch)**: Zeitfenster, in dem ein Schloss durch Knacken/Sprengen überwunden ist. Danach folgt der **Reset**.
- **Reset**: Tür geschlossen, Schloss wieder scharf, Code neu gewürfelt (falls Code-Schloss), Breach-Zustand gelöscht, gesprengte Tür wiederhergestellt.

---

## 4. Soll-Verhalten als Matrix

### 4.1 Tür abbauen (Spieler, Abbau-Event)

| Beziehung | Abbau erlaubt? | Tür-Drop | Schloss-Drop | Eintrag | Sonstiges |
|---|---|---|---|---|---|
| OWN (Besitzer/Trusted/Mieter/Apartment) | ja | ja, wie Vanilla (Eisentür braucht Spitzhacke, Creative: kein Drop) | **ja**, passendes Schloss-Item des Typs | gelöscht | Schlüssel/Code werden wertlos |
| OWN, aber Schloss gehört einem **anderen** (z. B. früherer Mieter) | ja | ja | ja, Item landet am Boden | gelöscht | Plot-Besitzer darf immer entfernen |
| FOREIGN / PUBLIC | **nein** (bleibt wie heute abgebrochen) | – | – | unverändert | Meldung wie bisher |
| WILDERNESS (kein Plot) | ja (kein Schutz) | ja | ja | gelöscht | Wer die Tür abbaut, bekommt das Schloss (Diebstahl möglich, bewusst) |
| ADMIN | ja | ja (nicht in Creative) | ja, außer Missions-Schloss | gelöscht | bei Missions-Schloss Hinweis an Admin: „Mission X nutzt diese lock_id“ |

### 4.2 Knacken (Dietrich, Hacking-Tool, Code-Eingabe)

| Beziehung | Erfolg | Danach |
|---|---|---|
| OWN | gar nicht nötig; Besitzer öffnet ohne Check | – |
| FOREIGN / PUBLIC / WILDERNESS | Tür öffnet für das **Breach-Fenster** (Vorgabe 10 s), Tür-Hilfsstatus `BREACHED` | **Reset**: nach Ablauf schließt die Tür, Schloss ist wieder scharf, Code rotiert neu, Schlüssel bleiben gültig |
| Fehlschlag | wie bisher (Dietrich/Hacking verschleißt, Alarm bei HIGH_SECURITY/DUAL) | – |

Wichtig: Das Schloss wird beim Knacken **nicht entfernt**. Sonst wäre jede öffentliche/Missions-Tür nach dem ersten
Einbruch dauerhaft offen und der Besitzer müsste ein neues Schloss kaufen.

### 4.3 Sprengen

| Beziehung / Ort | Verhalten |
|---|---|
| Explosion durch **Spieler** (Granate, TNT, später C4) in der Nähe einer gesperrten Tür auf FOREIGN/PUBLIC/WILDERNESS | Tür wird **gesprengt**: Partikel/Sound, Tür-Block verschwindet temporär. Nach der **Restore-Zeit** (Vorgabe 120 s) kommt exakt derselbe Block-Zustand zurück, Schloss scharf, Code neu |
| Gesperrte Tür **ohne** Schloss | wie bisher: Plot-Schutz verhindert Schaden, außerhalb Plots vanilla |
| Explosion durch Creeper/Kessel/Mob auf Plots | bleibt vom Plot-Schutz **verhindert** (unverändert) |
| Wildnis, Explosion zerstört Tür normal | wie vanilla: Tür-Drop nach Explosions-Regel, **Schloss-Drop ja**, Eintrag gelöscht (kein Restore, weil kein Schutzgebiet) |
| Eigenes Plot, Explosion durch eigenen Spieler | Plot-Schutz bleibt, nichts passiert (Eintrag bleibt) |

Die Sprengung wird **vor** dem Leeren der Block-Liste durch `PlotProtectionHandler` erfasst (Handler-Priorität HIGHEST),
damit der Plot-Schutz für alle anderen Blöcke unverändert bleibt.

### 4.4 Rechtsklick-Verhalten während Breach

- Tür ist für **alle** Spieler benutzbar (Breach öffnet die Tür, nicht den Spieler). Das Fenster ist kurz.
- Nach Reset gelten wieder die normalen Regeln (Schlüssel / Code / Besitzer).

### 4.5 Admin- und Missions-Schlösser (`NO_OWNER`)

- Werden **nie** durch Knacken/Sprengen entfernt, nur zurückgesetzt (Abschnitt 4.2/4.3). Sonst bräuchte jede Mission nach einem Versuch einen Admin.
- Admin-Abbau löscht den Eintrag (mit Warnung bei laufender Mission).
- Missions-Fortschritt wird durch Knacken **nicht** automatisch gewertet, das bleibt Sache des Szenarios (lock_id/Code).

---

## 5. Technischer Aufbau

### 5.1 Neue/geänderte Klassen

| Klasse | Aufgabe |
|---|---|
| `lock/DoorAccess` (neu) | `Relation resolve(ServerPlayer, ServerLevel, BlockPos lower, LockData)` liefert OWN/FOREIGN/PUBLIC/WILDERNESS/ADMIN. Einzige Stelle mit Plot-Logik |
| `lock/DoorBreachService` (neu) | `breach(level, lower, cause, player)`, `reset(level, lock)`, `blast(level, lower, explosion)`, `restoreBlasted(...)` |
| `lock/DoorDropService` (neu) | `dropOnRemove(level, lower, lock, player, creative)`: gibt das Schloss-Item des Typs zurück (über `LockType → Item`-Mapping) |
| `lock/LockData` | Neue Felder: `breachedUntilGameTime` (long), `pendingRestoreState` (BlockState-NBT, optional), `placedPlotId` (String, nur Info/Audit) |
| `lock/LockManager` | Neue Methoden `markBreached`, `clearBreach`, `getBreached()`, Persistenz der neuen Felder (Abwärtskompatibel: fehlende Felder = Standard) |
| `lock/DoorLockHandler` | Break-Event: bei OWN/WILDERNESS/ADMIN → Drop + Eintrag löschen; Explosion: Erfassen vor Plot-Schutz; Tick: Breach-Reset und Restore-Fälligkeit; Interaktion: Breach-Status berücksichtigen |
| `lock/items/*` | Dietrich, Hacking-Tools und `CodeEntryPacket` rufen bei Erfolg `DoorBreachService.breach(...)` statt eigener Auto-Close-Logik (eine einzige Stelle) |
| `lock/LockConfig` (neu) | Per-Welt-Servereinstellungen (siehe 5.4) |
| `lock/items/LockItems` | Methode `itemFor(LockType)` für Drop und Anzeige |

### 5.2 Ablauf Abbauen (OWN/WILDERNESS/ADMIN)

1. `BlockEvent.BreakEvent` (Priorität LOWEST, damit Schutz-Handler zuerst entscheiden; abgebrochene Events kommen nicht an).
2. Block ist `DoorBlock`? Untere Hälfte bestimmen. `LockData` holen. Keins → nichts tun.
3. `DoorAccess.resolve` → bei FOREIGN/PUBLIC gar nicht erst hier (Schutz hat abgebrochen).
4. `DoorDropService.dropOnRemove`: `Block.popResource(level, lowerPos, new ItemStack(LockItems.itemFor(type)))` (nicht in Creative, nicht bei Missions-Schloss).
5. `LockManager.removeLockForce(posKey)`.
6. Offene Breach-/Restore-Daten zu dieser Tür verwerfen.
7. Ein Log-Eintrag (INFO) mit Lock-ID, Spieler, Position.

### 5.3 Ablauf Knacken (FOREIGN/PUBLIC/WILDERNESS)

1. Erfolg bei Dietrich/Hack/Code → `DoorBreachService.breach(level, lower, lockData, player, Cause.PICK|HACK|CODE)`.
2. `breach`: Tür öffnen (`setOpen`), `lockData.breachedUntil = gameTime + breachTicks`, Sound.
3. Tick (alle 20 Ticks, wie das Sicherheitsnetz): für jedes gebreachte Schloss `now >= breachedUntil` → `reset`.
4. `reset`: Tür schließen (falls Block noch Tür), `breachedUntil = 0`, Code-Schloss: `rotateCode()`, `markDirty()`.
5. Persistenz: `breachedUntil` ist in der Lock-Datei, überlebt Neustart; der Tick holt beim Start verpasste Resets nach.
6. **Kein `TickTask`** mehr (geht bei Neustart verloren; heute so beim Hacking und bei der Code-Eingabe).

### 5.4 Ablauf Sprengen

1. `ExplosionEvent.Detonate` mit Priorität HIGHEST: `getAffectedBlocks()` nach `DoorBlock` mit Schloss durchsuchen **und** Tür(en) im Radius (Sprengstärke × 1,0 Blöcke) erfassen, auch wenn der Plot-Schutz später die Liste leert.
2. Nur wenn die Explosion von einem **Spieler** stammt (`getIndirectSourceEntity()`/`getExploder()` auflösen auf `Player`). Creeper/Kessel/Mob nicht.
3. Pro Tür: Block-Zustand der **unteren und oberen** Hälfte merken (`BlockState` als NBT in `pendingRestoreState`), beide Blöcke entfernen (ohne Drop), Partikel/Sound, `restoreAt = gameTime + restoreTicks`.
4. Lock-Eintrag bleibt bestehen (nur markiert „gesprengt“).
5. Tick: bei `now >= restoreAt` Chunk geladen? → Blöcke wieder setzen (untere + obere Hälfte, gleiche Ausrichtung), Schloss scharf, Code neu. Chunk nicht geladen → beim Laden des Chunks nachholen (`ChunkEvent.Load` oder nächster Tick-Check).
6. Falls inzwischen etwas anderes in die Position gebaut wurde: Restore überspringen und Eintrag bereinigen (Standard-Check „keine Tür mehr da“).
7. Server-Neustart: `pendingRestoreState` wird mit dem Lock gespeichert, der Tick holt Restore nach.
8. Auf WILDERNESS ohne Plot ohne Restore (vanilla-Zerstörung), siehe 4.3.

### 5.5 Konfiguration (SERVER-Config je Welt, im Spiel editierbar wie die anderen)

| Schlüssel | Vorgabe | Bedeutung |
|---|---|---|
| `breachSeconds` | 10 | wie lange die Tür nach Knacken offen ist |
| `restoreSeconds` | 120 | Wiederherstellungszeit gesprengter Türen |
| `allowBlasting` | true | Türen auf Fremd/Öffentlich sprengbar |
| `dropLockOnBreak` | true | Schloss-Item beim Abbau droppen |
| `blastWantedLevel` | 3 | Fahndungsstufen für Sprengung |
| `pickWantedLevelOnSuccess` | 1 | Fahndungsstufe bei erfolgreichem Einbruch auf Fremd/Öffentlich |
| `purgeIntervalSeconds` | 30 | Intervall des Sicherheitsnetzes |
| `codeAttemptLimit` | 5 | Fehlversuche je Zeitfenster bei Code-Eingabe |

Alle mit Config-Label (`ConfigLabel`) und en/de-Texten, damit sie im Admin-Screen erscheinen.

---

## 6. Weitere Auslöser, die Schlösser betreffen (jede Kleinigkeit)

| Auslöser | Verhalten |
|---|---|
| Plot **verkauft/übertragen** | Schlösser des alten Besitzers im Plot entfernen, Items an alte Position droppen oder (Vorgabe) schlicht verfallen lassen (Entscheidung E4) |
| Plot **vermietet/Miete endet** | Schlösser des Mieters verfallen analog, Besitzer-Schlösser bleiben |
| Plot **gelöscht** (`/plot remove`) | alle Schlösser im Plot-Gebiet entfernen |
| Plot-**Typ** zu PUBLIC/SHOP/… gewechselt | Spieler-Schlösser entfernen, Admin-Schlösser bleiben |
| Trusted-Spieler entfernt | Autorisierung im Schloss bleibt; kein Eingriff (Besitzer kann `/lock authorize` widerrufen) |
| `/lock remove` | Gibt das Schloss-Item zurück (Inventar, sonst Boden) und prüft vorher, ob die Tür existiert |
| `/lock admin remove` | wie `/lock remove`, ohne Item |
| Tür per Kolben/Wasser/Befehl/anderer Mod entfernt | Sicherheitsnetz löscht Eintrag (Item geht verloren, kein Verursacher) |
| `/clone`, `/setblock`, WorldEdit | gleiche Wirkung wie oben, kein Sonderpfad |
| Doppeltür | jede Tür hat eigenes Schloss; Abbau/Knacken betrifft nur die berührte Tür |
| Modifizierte Türen (`DoorBlock`-Unterklassen) | werden wie Vanilla-Türen behandelt, Restore setzt den gemerkten `BlockState` |
| Trapdoor/Fence Gate | **nicht** Teil dieses Plans (heute nicht sperrbar) |
| Dimension | Projekt nutzt nur Overworld (siehe CLAUDE.md); Schlüssel enthält trotzdem die Dimension |
| Chunk nicht geladen | nie als „Tür fehlt“ werten, nur geladene Chunks prüfen (bereits so) |
| Creative-Abbau | Tür und Schloss droppen nicht, Eintrag wird gelöscht |
| Spieler bricht Tür mit Spitzhacke vs. Faust | Tür-Drop folgt Vanilla-Regeln (Eisentür ohne Spitzhacke: kein Tür-Drop). Das Schloss droppt **immer** |
| Mehrere Spieler zugleich | `ConcurrentHashMap` im Manager reicht, Breach-Felder `volatile` |
| Server-Stop während Breach/Restore | beim Speichern wird ein ausstehender Restore **sofort** ausgeführt oder sauber persistiert (Vorgabe: persistieren) |

---

## 7. Strafen, Alarm, Zeugen

- Erfolgreicher Einbruch auf FOREIGN/PUBLIC/WILDERNESS: `CrimeType.BREAKING_AND_ENTERING` (neu) + Fahndungsstufe `pickWantedLevelOnSuccess`, `WitnessManager.registerCrime` wie bei `HackingToolItem.triggerAlarm`.
- Sprengung: höhere Stufe, `blastWantedLevel`, Zeugen im Umkreis, Geräusch weit hörbar.
- HIGH_SECURITY/DUAL: Alarm auch bei **Erfolg** (heute nur bei Fehlschlag), dazu Nachricht an den Besitzer (Chat, falls online, sonst Eintrag fürs Handy/Mail-System, falls vorhanden).
- Besitzer-Benachrichtigung: „Jemand ist bei deiner Tür bei X/Y/Z eingebrochen“, einmal je Breach, nicht je Versuch.
- Im Gefängnis (PRISON-Plot) gelten dieselben Regeln, Alarm ist dort immer an.

---

## 8. Texte und Übersetzungen

Alle neuen Meldungen als `Tx.c`/Lang-Einträge in **beiden** Sprachen, ohne feste Währungs- oder Sprachreste.

| Meldung (Kurzfassung) | Wo |
|---|---|
| Schloss-Drop/Abbau: **keine** Chat-Meldung (Du magst keine Hinweis-Spam-Texte); nur Item-Drop | – |
| „Tür aufgebrochen“ (nur Dietrich/Hack, vorhandene Meldungen bleiben) | Lock-Items |
| Besitzer-Alarm | Chat |
| Admin-Warnung bei Missions-Schloss | Chat (OP) |
| Konfig-Labels | `config.label.*` |

Aufräumen nebenbei (gefunden beim Lesen, gehört in dieselbe Arbeit):
- `HackingToolItem`: Rest „(noch %d Versuche uebrig)“ ist fest deutsch im Code (Variablen-Weg, der Guard fängt es nicht).
- `LockItems`: Rohlinge werden mit festem deutschem Namen („Kupfer-Rohling“, „Eisen-Rohling“, „Netherite-Rohling“) erzeugt.
- `DoorLockItem.appendHoverText` nutzt `Component.literal(lockType.getDisplayName())` (String, nicht übersetzbar zur Anzeigezeit).
- `KeyItem` Tooltips: noch pro Datei prüfen.

---

## 9. Tests

Reine Logik wird aus den Items herausgezogen, damit sie testbar ist (`DoorRules`, `BreachTimeline`):

1. `DoorRules.relation(...)`: Besitzer, Trusted, Mieter, Apartment-Mieter, Fremder, öffentlicher Plot, Wildnis, Admin.
2. `DoorRules.onBreak(relation, lockOrigin)` → {Drop+Löschen, Abbruch, Löschen ohne Drop}.
3. `BreachTimeline`: Breach-Start, Ablauf, Reset, Restart mitten im Fenster, Chunk nicht geladen, Tür inzwischen ersetzt.
4. `LockManager`: Persistenz mit/ohne neue Felder (alte Dateien laden), Race zwischen Break und Tick.
5. `DoorDropService.itemFor(type)` deckt alle `LockType` ab (Test schlägt fehl, wenn ein neuer Typ ohne Item dazukommt).
6. Config-Grenzwerte.

Manuelle Prüfpunkte kommen in `docs/TODO_USER_VERIFICATION.md` (Abschnitt „Türen“):
Abbau auf eigenem Grundstück (alle 5 Schloss-Typen), Mieter/Trusted/Apartment, Wildnis, Dietrich/Hacking/Code auf Fremd und Öffentlich mit anschließendem Reset, Sprengung mit Granate + Restore + Neustart mittendrin, Missions-Schloss, Doppeltür, Creative, Eisentür ohne Spitzhacke, Plot-Verkauf/Mietende, `/lock remove`, Mehrspieler/Dedicated Server.

---

## 10. Dokumentation

- `docs/CHANGELOG.md`, Wiki-Seite für Türschlösser (Abbau, Knacken, Sprengen, Reset), `docs/TODO_USER_VERIFICATION.md`.
- `CLAUDE.md` bekommt einen Abschnitt „Tür-Schlösser: Beziehung Spieler → Tür und Reset-Regeln“, damit künftige Änderungen nicht gegen diese Entscheidungen laufen.

---

## 11. Umsetzungsreihenfolge (jeweils ein eigener Commit)

1. `DoorAccess` + `DoorRules` + Tests (kein Verhaltenswechsel).
2. Abbau auf OWN/WILDERNESS/ADMIN: Drop + Löschen (ersetzt die jetzige Löschung ohne Drop).
3. `/lock remove` mit Item-Rückgabe und Türprüfung.
4. `DoorBreachService` (Breach/Reset) + Umbau Dietrich/Hacking/Code auf **einen** Pfad, `TickTask`-Reste entfernen, Persistenz.
5. Code-Eingabe: Fehlversuch-Limit.
6. Sprengen: Erfassung vor Plot-Schutz, temporäres Entfernen, Restore, Chunk-/Neustart-Fälle.
7. Strafen/Alarm/Zeugen/Besitzer-Benachrichtigung.
8. Plot-Ereignisse (Verkauf, Mietende, Löschen, Typwechsel).
9. Konfig + Admin-Screen-Labels, en/de-Texte, Aufräumen der Textreste aus Abschnitt 8.
10. Doku, Wiki, TODO-Liste, `CLAUDE.md`.

Jeder Schritt: Syntaxprüfung, Guards (`check_hardcoded_text.py`, `check-german-strings.sh`, `quality_guard.sh`), Lang-Parität, `./gradlew build test` bei dir.

---

## 12. Offene Entscheidungen (mit Empfehlung, bitte bestätigen oder ändern)

| # | Frage | Empfehlung |
|---|---|---|
| E1 | Was heißt „zurückgesetzt“ nach dem Knacken: Schloss **bleibt** und wird scharf (Reset), oder Schloss wird **gelöscht**? | **Reset**: Schloss bleibt, Code neu, Tür zu. Löschen würde öffentliche/Missions-Türen nach dem ersten Einbruch dauerhaft öffnen |
| E2 | Sprengen: Tür wird **temporär entfernt und kommt zurück**, oder bleibt kaputt? | Kommt zurück nach 120 s, Config einstellbar |
| E3 | Sollen Sprengungen auf **fremden Plots** überhaupt erlaubt sein, obwohl der Plot-Schutz heute jede Explosion blockt? | Ja, nur für **gesperrte Türen** und nur bei Spieler-Explosionen; alles andere bleibt geschützt |
| E4 | Plot verkauft/Miete endet: Schlösser des alten Besitzers löschen, Item zurückgeben oder verfallen lassen? | Eintrag löschen, Item am Türplatz droppen (der neue Besitzer findet es). Alternativ: verfallen (einfacher) |
| E5 | Schloss auf Fremd/Öffentlich setzen verbieten? Heute möglich | Verbieten für normale Spieler (nur OWN/WILDERNESS und Admin) |
| E6 | Breach-Fenster: für alle Spieler oder nur für den Einbrecher? | Für alle, 10 s, einfach und vorhersagbar |
| E7 | Brute-Force-Limit bei Code-Eingabe einführen (5 Fehlversuche, dann 60 s Sperre + Alarm)? | Ja |
| E8 | Neues Verbrechen `BREAKING_AND_ENTERING` anlegen? | Ja, sonst vermischt es sich mit `PETTY_THEFT` |
| E9 | Wildnis-Tür von Fremdem abgebaut: Schloss geht an den Abbauenden? | Ja (Diebstahl ist gewollt) |
| E10 | Missions-Schlösser: Knacken zählt automatisch als Missions-Schritt? | Nein, Szenario regelt das selbst |

---

## 13. Risiken und Gegenmaßnahmen

- **Explosion nach Plot-Schutz gelesen**: deshalb HIGHEST-Priorität und Kopie der Liste, Plot-Schutz arbeitet danach unverändert.
- **Restore überschreibt Spieler-Bau**: vorher prüfen, ob beide Positionen Luft/ersetzbar sind; sonst verwerfen und Eintrag bereinigen.
- **Verlorene Resets bei Absturz**: Zeitstempel in der Lock-Datei, Tick holt nach (keine `TickTask`s mehr).
- **Doppelte Drops**: Eintrag wird vor dem Drop atomar entfernt (`removeLockForce` liefert `true/false`), Drop nur bei `true`.
- **Spam im Chat**: nur Pflicht-Meldungen, Rest über Item-Drop und Geräusche.
- **Performance**: Tick prüft nur die Menge der gebreachten/gesprengten Schlösser, das Sicherheitsnetz läuft alle 30 s.
