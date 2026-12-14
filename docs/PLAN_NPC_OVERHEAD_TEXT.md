# Plan: Texte über den Köpfen (Status, Sprechblasen, Reaktionen)

Status: **O1 umgesetzt** (siehe Abschnitt 6), O2–O5 offen. Ziel: ein einziges, allgemeines System für alles, was über einem NPC (später auch über
Spielern) erscheinen soll — Statusanzeigen („ergibt sich“, „ruft die Polizei“), Sprechblasen (NPC-Antworten, Zurufe) und
Kurz-Reaktionen („!“, „?“). Löst u. a. die fehlende Hände-hoch-Animation, ohne Animationen zu bauen.

## 1. Ist-Stand (geprüft)

- `CustomNPCRenderer.render` zeichnet den Namen immer über `renderNameTag` (`shouldShowName` = `true`); sonst nichts über dem Kopf.
- NPC-Antworten laufen nur im Dialog-Screen (`DialogueManager` → Packets) oder als Chat (`sendSystemMessage`).
- Zustände sind nur serverseitig sichtbar (Polizei: `PoliceStateMachine`, Zeugen: `WitnessManager`, Emotionen: `NPCEmotions`).
- `CustomNPCEntity` hat `SynchedEntityData` (Name, Skin, Typ, Kategorie) → bewährter Weg für Zustand, der automatisch an alle
  Spieler in Reichweite geht.

## 2. Bausteine

### 2.1 Datenmodell (rein, ohne Minecraft-Klassen → testbar)
- `OverheadKind`: `STATUS` (dauerhaft, genau eine je Entität, wird ersetzt), `SPEECH` (Sprechblase, zeitlich, Warteschlange),
  `REACTION` (Symbol, ca. 1–2 s).
- `OverheadMessage(kind, key, args, priority, durationTicks, style)`; `style` = Farbe + Rahmen (Warnung rot, Polizeifunk blau,
  Rede weiß, Gedanke grau/kursiv).
- `OverheadRules` (rein): Priorität ersetzt niedrigere, gleiche Meldung wird nicht doppelt gestapelt, max. 2 Blasen je NPC,
  Textlänge/Zeilen begrenzen, Dauer aus Textlänge (z. B. 40 Ticks + 2 Ticks je Zeichen, 40–200 Ticks), Ablauf/Fade.

### 2.2 Übertragung (Server → Client)
- **STATUS über `SynchedEntityData`** (ein Int: Status-ID + ein Int Argument). Vorteile: kommt automatisch bei jedem
  Spieler an, auch beim späteren Dazukommen oder Chunk-Laden; keine Strings im Netz; Sprache wird beim Client aufgelöst.
- **SPEECH/REACTION per Packet** `NPCOverheadPacket(entityId, kind, langKey, args, duration, style)` nur an Spieler, die die
  Entität gerade tracken (`PacketDistributor.TRACKING_ENTITY`). Flüchtig, nicht gespeichert.
- Wichtig (CLAUDE.md): **keine deutschen/hartkodierten Texte** — gesendet werden nur Lang-Schlüssel + Argumente
  (`Tx.c`-Vorlagen). Jeder Client übersetzt in seiner Sprache.

### 2.3 Anzeige (Client)
- `NPCOverheadRenderer` wird in `CustomNPCRenderer.render` nach dem Namensschild aufgerufen (später auch für Spieler über
  `RenderLivingEvent.Post`). Billboard wie das Namensschild: Translation (0, Höhe + 0,5 + Stapelversatz), `cameraOrientation`,
  Skalierung −0,025, halbtransparenter Hintergrund, Zeilenumbruch bei ~120 px, max. 3 Zeilen, Fade-in/out (je 5–10 Ticks).
- Reihenfolge von unten nach oben: Name → Status → Sprechblasen. Nicht anzeigen bei: unsichtbar, tot, zu weit
  (Standard 24 Blöcke, Sprechblasen 16), Spieler im GUI-Dialog mit genau diesem NPC (Antwort steht schon im Screen).
- `NPCOverheadClient`: Map `entityId → aktive Blasen` mit Ablaufzeit (Client-Gametime), Aufräumen bei Entity-Entfernung/Level-Wechsel,
  harte Obergrenze (z. B. 64 aktive Einträge) gegen Spam.
- Verdeckung: Status/Warnungen „durch Wände“ sichtbar (wichtig fürs Gameplay: „📞“), Sprechblasen normal verdeckt.

### 2.4 Server-API
- `NPCOverhead.status(npc, OverheadStatus)` / `clearStatus(npc)`.
- `NPCOverhead.say(npc, langKey, args...)`, `NPCOverhead.react(npc, Reaction)`.
- Drosselung je NPC und Art (vorhandene `CrimeThrottle` wiederverwenden), globales Limit je Spieler (z. B. 20 Blasen/10 s).

### 2.5 Konfiguration
Server: `overhead_enabled`, `overhead_speech_enabled`, `overhead_max_distance`, `overhead_speech_max_distance`.
Client (Barrierefreiheit): Textgröße, Hintergrund an/aus, Sprechblasen aus. Jede Option muss gelesen werden (Coverage-Test).

## 3. Erste Einsatzfälle (Zuordnung)

| Bereich | Anzeige |
|---|---|
| Polizei | „STOP!“-Zuruf, „Hände hoch!“, Nachladen („…“), Rückzug/„Verstärkung!“, Festnahme-Fortschritt |
| Spieler (Phase O5) | „Ergibt sich“ über dem Kopf des Spielers (für alle sichtbar), Gesucht-Sterne optional |
| Zeugen | „Ruft Polizei“ (sichtbar → Täter kann eingreifen), „Flieht“, „Schreit“ |
| NPC-Dialog | Antworten/Begrüßung/Verhandlung auch als Sprechblase (optional), Ablehnung beim Handel |
| Ladenraub | Verkäufer: Angst-Reaktion, „Nimm alles!“, Alarm |
| Quests | „!“ / „?“ über Questgebern (löst Markierungsfrage) |
| Leben/Bedürfnisse | Schlafen („Zzz“), Hunger, Arbeit, Emotionen aus `NPCEmotions` |
| Drogenhandel | Dealer-Angebote, Kunden-Reaktionen |

## 4. Phasen

| Phase | Inhalt | Prüfung |
|---|---|---|
| **O1 Kern** | `OverheadRules` + Tests, `SynchedEntityData`-Status, `NPCOverheadPacket`, Renderer, Client-Cache, Konfig, Lang-Schlüssel | Unit-Tests der Regeln; Build/Guards |
| **O2 Polizei & Zeugen** | Zurufe/Status der Polizei-KI und Zeugen auf das System umstellen (Chat-Meldungen bleiben, wo sie Info für den Spieler sind) | Tests Zustand→Anzeige-Mapping (rein) |
| **O3 Dialog & Quests** | NPC-Antworten als Blasen, „!“/„?“-Marker | Mapping-Tests |
| **O4 Leben/Handel/Drogen** | Emotionen, Schlaf, Bedürfnisse, Dealer, Ladenraub | Mapping-Tests |
| **O5 Spieler & Feinschliff** | Spieler-Overhead (Kapitulation), Performance-Messung, Abstands-/Verdeckungsfeinschliff | Messung im Spiel |

Jede Phase endet wie bisher mit Build, allen Tests, Guards und ehrlicher Meldung; Spielbarkeit wurde bisher nie im Spiel getestet.

## 5. Risiken und offene Entscheidungen

- ❓ **Symbole/Emoji:** Die Standardschrift von Minecraft deckt nicht jedes Unicode-Zeichen ab. Sichere Zeichen: `! ? … ♥ ★ ☆`.
  Bereits genutzt und **ungeprüft** im Spiel: `✋ ⚠ ✗ ✓` in Chat/HUD. Alternative: eigene kleine Icon-Texturen (Sprite-Atlas).
- ❓ Sollen NPC-Antworten **zusätzlich** zum Dialog-Screen über dem Kopf erscheinen oder nur außerhalb des Screens?
- ❓ Status der Spieler (O5): für alle sichtbar oder nur für Polizei? (Datenschutz-/Spielgefühl-Frage.)
- ⚠️ Viele NPCs gleichzeitig: Renderkosten (Text + Hintergrund je Frame) → Distanzcull, Komponenten-Cache, Obergrenze.
- ⚠️ Mehrsprachigkeit: Texte mit Argumenten werden beim Client gebaut; Längen/Umbruch daher erst dort berechnet.
- ⚠️ Sprechblasen dürfen den Chat nicht ersetzen, wo der Text Information zum Nachlesen ist (Strafen, Beträge).
- 🚫 Keine Animationen/Skelettposen in diesem Plan (Hände-hoch-Pose bliebe separat und optional).

## 6. Entscheidungen und Stand O1

**Entschieden (Nutzer):** NPC-Antworten erscheinen **zusätzlich** zum Dialog-Screen über dem Kopf (Dialogsystem wird später
modernisiert); der Status von Spielern ist **für alle sichtbar**; Symbole prüfen, bei Mangel Alternative oder Text.

**Abweichung vom Plan (2.2):** Alles läuft über **ein** Packet `NPCOverheadPacket` (kein `SynchedEntityData`). Dadurch gilt
dasselbe für NPCs und Spieler (Spieler haben keinen eigenen Datenwert). Statusanzeigen leben 50 Ticks und werden vom Server
jede Sekunde erneuert, solange der Zustand gilt; wer später dazukommt, sieht sie spätestens nach einer Sekunde.
Empfänger: alle Spieler im Umkreis `overhead_max_distance` (Standard 24, Konfig `npc`-Abschnitt).

**Umgesetzt in O1:** `OverheadRules` (rein, getestet), `OverheadStatus`, `NPCOverheadPacket`, `NPCOverheadClient` (Cache, max. 64
Entitäten), `NPCOverheadRenderer` (Billboard über dem Namensschild, Zeilenumbruch 120 px, max. 3 Zeilen, Ein-/Ausblenden,
Status durch Wände sichtbar), Spieler-Anzeige über `RenderLivingEvent.Post`, Server-API `NPCOverhead.status/clearStatus/say`,
Konfig `overhead_enabled`, `overhead_speech_enabled`, `overhead_max_distance`.
Erste Anwendungen (Teil von O2): „Hände hoch!“ über dem Spieler, „Ruft die Polizei…“ über dem Zeugen, „Lädt nach…“ über dem
Beamten, „STOPP! Polizei!“-Zuruf.

**Symbolprüfung (Minecraft 1.20.1, Standardschrift):**
- Eigene Bitmap-Glyphen: `! ? … ♥ ★ ☆ ⚠ ✔ ✘ ☠ ⚔ ⚡ ♪ ❤`.
- Über Unifont (nur Basisebene U+0000–U+FFFF, einfarbig, 8×16 statt Proportionalschrift): `✋ ✓ ✗ ☎ ✖ ⚙ ↻ ━`.
  Gegengeprüft mit Unifont 15.1 (alle vorhanden); die Unifont-Datei von Minecraft selbst liegt nicht im Projekt, daher
  **nicht im Spiel gesehen**.
- **Fehlen sicher:** alles oberhalb U+FFFF (Farb-Emoji wie 📞 🚓 💰 🔫 …) → Kästchen. Deshalb nutzt das Overhead-System nur
  Text und Basisebenen-Zeichen („Ruft die Polizei...“ statt 📞).
- 🐞 **Bestehender Fund:** Die Sprachdateien enthalten ca. 40 verschiedene Zeichen oberhalb U+FFFF (z. B. 💰 📊 🏠 🔒 🚗 📱 🔫),
  vor allem in Handy-Apps/Config-Menüs. Diese erscheinen mit der Standardschrift vermutlich als Kästchen. **Nicht geändert**
  (außerhalb dieses Features) — Entscheidung nötig: ersetzen (Text/Basisebenen-Zeichen) oder Icon-Texturen.

**O3 umgesetzt:**
- NPC-Dialogantworten erscheinen zusätzlich als Sprechblase (`NPCOverhead.sayLiteral`, gehookt in `StartDialoguePacket.sendNPCMessage`,
  also Begrüßung und jede Antwort). Text ist auf 110 Zeichen am Wortende gekürzt (Rest steht im Dialog/Chat).
- Quest-Marker „!“ (Auftrag annehmbar) und „?“ (Quest abgebbar), nur für den betroffenen Spieler sichtbar
  (`NPCOverhead.statusTo`, `QuestMarkerHandler`, alle 2 s für NPCs in Reichweite, Regeln in `QuestMarkerRules` getestet).
  Nur Typen mit Dialogbaum (MERCHANT, POLICE, CITIZEN, DRUG_DEALER); Bank bewusst nie (CLAUDE.md).
- ⚠️ Der Dialogtext ist in der Sprache des **Gesprächspartners** übersetzt und geht so an alle Umstehenden (Server übersetzt
  freie Dialogtexte, siehe `DialogueContext.processText`); Umstehende mit anderer Sprache sehen diese Sprache.
- ⚠️ „!“-Prüfung ist leicht (`QuestManager.hasAvailableOffer`: gecachte Angebote, keine aktive Quest dieses Gebers, Platz im
  Questlog, Ruf ausreichend). Sie erzeugt bewusst keine Quests; ein „!“ kann daher erscheinen, obwohl die Generierung beim
  Ansprechen doch nichts liefert (selten).
- ⚠️ Marker zeigen sich nur bei Spielern in `overhead_max_distance` und nur bei aktivem `overhead_enabled`; nichts im Spiel getestet.

**O2 fertig:** Festnahme-Fortschritt („Nimmt fest... N s“ über dem Beamten, Countdown ersetzt den alten Wert),
Rückzug („Ich brauche Verstärkung!“ beim Übergang in den Rückzug), Kampf-Zurufe („Waffe fallen lassen!“/„Feuer frei!“),
Zeugen-Zurufe („Hilfe! Ruft die Polizei!“ bei Gewalt, sonst „Hey! Das hab ich gesehen!“).
⚠️ Der Zeuge ruft beim Beobachten (nicht beim Fliehen): die Fluchtbewegung selbst bleibt Sache der Behavior-Engine.

**O4 umgesetzt (Entscheidung Nutzer: „Arbeitet…“ weglassen, Emotionen nur als Text und nur wenn für den Spieler relevant):**
- `NPCStatusRules` (rein, getestet) + `NPCStatusHandler` (jede Sekunde je Spieler, jeder sieht seine eigene Anzeige):
  Verhalten → „Zzz...“ (Schlaf), „Flieht!“ (Flucht/Verstecken), „Schlägt Alarm!“, „Handelt...“. Arbeit/Warten/Gehen ohne Anzeige.
- Emotionen als Text („Wütend“, „Ängstlich“, „Misstrauisch“) nur bei aktiver negativer Emotion und nur für Spieler
  innerhalb 8 Blöcken; Freude/Trauer nie. Verhaltensstatus geht vor Emotion.
- Handel: Verhandlungs-Antworten der Händler (Erfolg, Geduld verloren, „bewegt sich nicht“, Deal) und die Antworten der
  Drogenkunden beim Verkauf (`NegotiationPacket`) auch als Sprechblase; Letztere werden serverseitig in der Sprache des
  Verkäufers gerendert (`ServerLang.render`/`trKey`).
- Ladenraub: Verkäufer ruft „Nimm es! Tu mir nur nichts!“ und zeigt „Ruft die Polizei...“.
- ⚠️ Bedürfnisse (Energie/Sicherheit) bekommen keine eigene Anzeige: Schlaf und Flucht decken die Folgen ab.
- ⚠️ Dealer-Angebote laufen über den Dialog (O3) bzw. die Verkaufsverhandlung; es gibt keine eigene Dealer-Ansage.
- ⚠️ Pro Spieler und NPC ein Scan/Sekunde in `overhead_max_distance`; Performance ungemessen (→ O5).

**O5 umgesetzt (ohne Spieltest, nur Code-Maßnahmen):**
- Spieler-Anzeige („Hände hoch!“) gab es schon seit O1/O2.
- Ein NPC-Scan je Spieler und Sekunde für Status **und** Quest-Marker (vorher zwei Scans); Marker nur jede zweite Sekunde geprüft.
- Unveränderte Statusanzeigen werden nur alle 35 Ticks erneuert (Anzeige lebt 50) statt jede Sekunde: weniger Pakete
  (`OverheadRules.shouldResend`, getestet).
- Globale Obergrenze: höchstens 40 Sprechblasen/Sekunde im Server (`OverheadRules.RateLimit`, getestet); dazu je NPC/Text 3 s Sperre.
- Client: Zeilenumbruch je Eintrag zwischengespeichert (LRU 128) statt je Bild neu; Cache wird beim Verlassen der Welt geleert.
- ⚠️ **Nicht gemessen** (kein Spiel): tatsächliche Bildrate mit vielen NPCs, Lesbarkeit, Höhe über dem Namensschild,
  Verdeckung. Das ist beim ersten Spieltest zu prüfen.
- ⚠️ Keine Konfig-Zeilen in den Config-Screens (nur Datei).
- 📝 **TODO:** ca. 40 Emoji-Zeichen oberhalb U+FFFF in den Sprachdateien (💰 📊 🏠 🔒 🚗 📱 🔫 …) erscheinen in der
  Standardschrift vermutlich als Kästchen → ersetzen (Text/Basisebenen-Zeichen) oder Icon-Texturen. Nicht Teil dieses Features.

**Stand:** O1–O5 abgeschlossen.
