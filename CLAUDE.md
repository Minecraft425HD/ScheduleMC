# ScheduleMC — Hinweise für Claude

Diese Datei enthält Entscheidungen und Ausschlüsse, die bei zukünftigen Analysen
oder Refactoring-Scans NICHT erneut vorgeschlagen werden sollen.

---

## Bewusst übersprungene Refactorings

### Beer/Wine size-variant Konsolidierung (Supplier-Pattern)
**Status:** ABGELEHNT — nicht erneut vorschlagen

**Betrifft:**
- `beer/blockentity/Abstract*BlockEntity` + Small/Medium/Large-Subklassen
  (BrewKettle, BeerFermentationTank, ConditioningTank)
- `wine/blockentity/Abstract*BlockEntity` + Small/Medium/Large-Subklassen
  (WinePress, AgingBarrel, FermentationTank)

**Begründung:**
Das Supplier-Pattern wurde in Sprint 6 erfolgreich auf die Tobacco-Klassen
angewendet (DryingRack, FermentationBarrel), weil deren Subklassen **ausschließlich**
2 Config-Getter (@Override) enthielten und vollständig eliminierbar waren.

Die Beer/Wine-Subklassen überschreiben dagegen **4 Methoden**:
- `getCapacity()` / `getSpeedMultiplier()` — Werte
- `getDisplayName()` — klassenindividueller Übersetzungsschlüssel
- `createMenu()` — klassenindividueller Menü-Typ

Da `getDisplayName()` und `createMenu()` pro Größe unterschiedlich sind, blieben
die Subklassen auch nach dem Refactoring bestehen (nur kürzer). Der Basiskonstruktor
würde durch ein `String`-Argument und eine `TriFunction`-Fabrik aufgebläht. Der
Aufwand überwiegt den Nutzen bei weitem. Die ~43-zeiligen Subklassen sind klar und
wartbar — so sollen sie bleiben.

---

### NPC God-Class Aufteilung (NPCData + CustomNPCEntity)
**Status:** ABGESCHLOSSEN — nicht erneut vorschlagen

**Betrifft:**
- `npc/data/NPCData.java` (971 → 409 Zeilen)
- `npc/entity/CustomNPCEntity.java` (971 Zeilen)

**Umgesetzte Aufteilung von NPCData:**
- `NPCLocationData` — home, work, leisure (bis 10), assignedWarehouse
- `NPCShopData` — buyShop, sellShop
- `NPCScheduleData` — workStartTime, workEndTime, homeTime + isWithinWorkingHours()
- `NPCPoliceData` — policeStation, patrolPoints (bis 16), currentPatrolIndex, Timing
- `ShopInventory` / `ShopEntry` — als Top-Level-Klassen ausgelagert

**Abgeschlossen in:** Sprint auf Branch `claude/deepscan-repository-3Vkpv` (2026-03-24)
Alle 29 Call-Site-Dateien migriert. NBT-Keys identisch — Spielstände bleiben kompatibel.

---

## Quest-Geber Bank (2026-12-12)

**Status:** BEWUSST SO GELASSEN — nicht erneut vorschlagen

BANK-NPCs haben keinen Dialogbaum (nur MERCHANT, POLICE, CITIZEN, DRUG_DEALER) und können deshalb
keine Quests vergeben, obwohl `QuestType.canBeGivenBy()` sie für NEGOTIATION vorsieht. Das bleibt so;
im Code ist es bei `QuestType` und `NPCDialogueProvider` gekennzeichnet.

---

## Dimension-System

**ScheduleMC nutzt genau eine Dimension (Overworld).**

- Es gibt keinen Nether- oder End-Support.
- Die Dimension-Switch-Logik in `PlotAppScreen.renderCurrentPlotTab()` (Overworld/Nether/End-Labels)
  ist toter Code — Nether/End werden nie aktiv sein.
- **Konsequenz:** Nicht vorschlagen, Multi-Dimension-Support zu ergänzen oder den Switch-Block
  zu einem echten Feature auszubauen. Der Code kann bei Bedarf auf den Overworld-Fall vereinfacht werden.
- **Festgehalten am:** 2026-04-16.

---

## Cannabis-Blöcke — Interaktionsmodell (ab 2026-04-17)

**Status:** IMPLEMENTIERT — Architekturentscheidung festhalten

**Betrifft:**
- `cannabis/blocks/TrimStationBlock` + `TrimStationBlockEntity`
- `cannabis/blocks/HashPressBlock`
- `cannabis/blocks/OilExtractorBlock`
- `cannabis/blocks/CuringJarBlock`

**Entscheidungen (Stand 2026-12-05, gegen den Code geprüft):**
- **Alle 4 Blöcke** öffnen per Rechtsklick ein Menü (`HashPressMenu`, `OilExtractorMenu`, `CuringJarMenu`, `TrimStationMenu`) mit visuellen Input/Output-Slots. Die frühere Shift+RK-Interaktion existiert nicht mehr.
- Items werden weiterhin direkt in den BlockEntity-Feldern gespeichert (kein Refactoring auf ItemStackHandler).
- Output wird in BE-Feldern gepuffert; beim Abbauen von HashPress, OilExtractor und CuringJar wird gepufferter Output gedroppt (beim Abbauen werden seit 24.12.2026 alle Inhalte inklusive Zutaten gedroppt, auch bei TrimStation).
- **Nicht vorschlagen:** TrimStation auf ItemStackHandler umzustellen — bewusst direktes Feld-Storage beibehalten.

---

## Plot-Sync: Auswahl nicht unit-getestet (2026-12-13)

**Status:** BEWUSST SO GELASSEN — nicht erneut vorschlagen

`PlotSyncHandler.relevantPlots` (welche Plots ein Spieler synchronisiert bekommt) ist nicht per Unit-Test
abgedeckt, weil es einen `ServerPlayer` braucht. Snapshot/Kompression/Apply sind getestet (`PlotSyncTest`).

---

## Nachrichten-Sync: Mengenlimit (2026-12-13)

**Status:** BEWUSST SO GELASSEN — nicht erneut vorschlagen

`PhoneSyncPacket` überträgt pro Spieler höchstens 50 Chats mit je 100 Nachrichten
(`MessageManager.SYNC_MAX_CONVERSATIONS` / `SYNC_MAX_MESSAGES`). Ältere Nachrichten bleiben auf dem Server
gespeichert, sind auf einem dedizierten Server aber im Client nicht sichtbar.


## Polizeistation als Sperrzone und Verbrechen zwischen Spielern (2026-12-26)

**Status:** ABGELEHNT — nicht erneut vorschlagen.

Die Polizeistation wird keine Sperrzone (kein Fahndungslevel beim Betreten), und es gibt keine Verbrechen zwischen
Spielern (der Verbrechenstyp `GANG_VIOLENCE` ist entfernt).

---

## Offene Punkte

Alle offenen Punkte stehen in `docs/TODO.md` – keine weiteren Analyse- oder Plandateien im Repository anlegen.
