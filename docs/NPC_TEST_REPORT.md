# NPC-Testbericht

Stand: 2026-12-23. Testwelt „Startpunkt neu“ mit der Stadt aus `/city build`.
Quellen: `wiki/features/NPC-System.md`, `wiki/Commands.md`, `wiki/features/Police-Crime-System.md`,
`wiki/features/Towing-System.md`, Code unter `npc/`, `towing/`, `commands/`.

Die Oberflächen wurden mit einem vorübergehenden Testtreiber bedient (danach wieder gelöscht).

Zeichen: ✅ in Ordnung · ❌ Fehler · ⚠️ nur teilweise geprüft / Abweichung · ⬜ nicht getestet

## 1 Automatische Tests

| Test | Ergebnis |
|---|---|
| `gradlew test` | ⚠️ 798 Tests, 1 Fehler (`AbstractPersistenceManagerTest`, Windows ignoriert Schreibschutz auf Ordnern), 71 übersprungen |
| `gradlew build -x test` | ✅ `build/libs/schedulemc-4.0.0-beta.jar` |
| `check-german-strings.sh` | ⬜ braucht Python, auf diesem Rechner nicht vorhanden |

## 2 Oberflächen

| Oberfläche | Ergebnis |
|---|---|
| Interaktionsmenü je NPC-Typ | ✅ nach Fehler 6 |
| Händler kaufen | ✅ alle Läden geöffnet, Kauf und Ausverkauft-Meldung geprüft |
| Händler verkaufen | ⚠️ Verhandlung öffnet; verkauft wird dort nur Tabak, kein Verkauf abgeschlossen; beim Baumarkt heißt es „Sell Tobacco“ |
| Dialog / Chat | ✅ nach Fehler 8 und 9 |
| Banking | ✅ Reiter, Abheben, Kredit tilgen; Überweisung und Dauerauftrag an sich selbst korrekt abgelehnt (zweiter Spieler fehlt) |
| Börse | ✅ Kauf und Verkauf |
| Kreditberater | ⚠️ vorzeitig tilgen geht; Texte liegen bei laufendem Kredit übereinander |
| Shop-Editor | ✅ Preis ändern und speichern |
| Stehlen | ⚠️ Auswahl und Minispiel öffnen; Minispiel nicht gespielt |
| NPC-Spawner | ✅ NPC erzeugt |
| NPC-Werkzeuge (Ort, Freizeit, Patrouille) | ✅ Auswahl per Linksklick, Zuhause, Freizeitort und Patrouillenpunkt gesetzt |
| Entity Remover | ✅ |
| Config NPC / Blocklisten / Polizei | ⚠️ öffnen, nichts geändert |
| Gefängnis-Bildschirm | ⬜ nicht gesehen |
| Abschlepp-Rechnung | ⬜ |

## 3 Befehle

| Befehl | Ergebnis |
|---|---|
| `/npc <name> info, movement, speed, schedule, leisure, inventory, wallet, warehouse info` | ✅ nach Fehler 2 |
| `/npc <name> warehouse set/clear` | ⬜ |
| `/npc <name> setshop` (steht im Wiki) | ❌ Befehl existiert nicht |
| `/companion list` | ✅ keine Begleiter vorhanden, übrige Unterbefehle ⬜ |
| `/bounty list, info` | ✅ · `history` gab keine Ausgabe · `place` ⬜ |
| `/crimerecord`, `/jailtime`, `/bail` | ✅ (`/bail` während der Sperrzeit abgelehnt) |
| `/prison list, cells, inmates, release` | ✅ |
| `/admintools help`, `/policedebug` | ✅ |

## 4 Verhalten

| Verhalten | Ergebnis |
|---|---|
| Arbeitsweg und Heimweg | ✅ 14/14 bei der Arbeit, 16/16 zu Hause, keine Hänger |
| Freizeit | ⬜ nicht gezielt beobachtet |
| Polizeistreife | ✅ |
| Verbrechen → Zeugen → Fahndung → SWAT | ✅ |
| Ergeben → Festnahme → Haft → Entlassung | ✅ nach Fehler 10 und 11 |
| NPC niederschlagen und Erholen | ⚠️ Niederschlagen geht, Erholen nicht abgewartet |
| Laden außerhalb der Arbeitszeit geschlossen | ✅ |
| Speichern und Laden | ✅ nach Fehler 2 bis 4 |

## 5 Gefundene Fehler

„nachgetestet“ = nach dem Fix im Spiel bestätigt.

| # | Fehler | Status |
|---|---|---|
| 1 | NPCs schoben sich in Türen und auf Gehwegen gegenseitig fest | behoben, nachgetestet |
| 2 | `/npc`-Befehle fanden nach Neustart keinen NPC | behoben, nachgetestet |
| 3 | Gefängniszellen gingen beim Laden verloren | behoben, nachgetestet |
| 4 | Server-Absturz beim Verlassen der Welt | behoben, nachgetestet |
| 5 | Fahrzeugnamen als `item.schedulemc.*` angezeigt | behoben, im Spiel nicht angesehen |
| 6 | Menüknöpfe ohne Funktion oder beim falschen NPC | behoben, nachgetestet |
| 7 | Börse meldete „Goldbarren“ in der englischen Oberfläche | behoben, nachgetestet |
| 8 | Nach dem Schließen eines Chats zeigte jeder NPC das alte Gespräch | behoben, nachgetestet |
| 9 | „I want to buy something“ öffnete keinen Laden | behoben, nachgetestet |
| 10 | Nach dem Ergeben lief die Verwarnung weiter; ein zweiter Polizist brach die Festnahme ab | behoben, nachgetestet |
| 11 | Jede Haft war kaputt: zwei Haftsysteme teleportierten gegeneinander, Haftzeit stieg, neue Fahndung | behoben, nachgetestet |
| 12 | Drei Meldungen bestanden nur aus „§“ (Fluchtversuch, Hacken) | behoben, im Spiel nicht angesehen |
| 13 | Entlassungsgrund als Übersetzungsschlüssel angezeigt | behoben, im Spiel nicht angesehen |
| 14 | `/npc info` zeigte „NPC is already active in a town“ als Fehlerfarbe im Tagesplan | behoben, nachgetestet |

## 6 Offen, nicht geändert

- Die 10-Sekunden-Verwarnung läuft auch weiter, wenn die Polizei schon schießt. Man liest „You complied“ und wird
  trotzdem erschossen. Das hängt an den bewusst gewählten Schussregeln.
- Die Reiter im Banker-Bildschirm sind zu schmal, die Beschriftungen abgeschnitten.
- Beim Verlassen der Welt dauert das letzte Speichern etwa 10 Sekunden.
- Die Testwelt enthält durch die Tests Vorstrafen, Kopfgeld und einen geänderten Spielstand.

## 7 Layoutfehler in den NPC-Oberflächen (nicht geändert, für die Neugestaltung)

- Bank: Reiterbeschriftungen abgeschnitten.
- Kreditberater: Bei laufendem Kredit liegen Kreditbalken, Zinsen und Laufzeit übereinander.
- Shop-Editor: Hilfetext liegt unter „Save Shop“, Spaltenköpfe kaum lesbar.
- Börse: „24h Low“ liegt unter dem Mengenregler, Kontostand überlappt „Total“.
- NPC-Spawner: „Spawn NPC“ liegt außerhalb des Fensters, der Neuladen-Knopf verdeckt den Skin-Namen.
- Verhandlung: „Select an item“ ragt aus seinem Kasten.

Testwelt: Beim Testen der Werkzeuge wurden Zuhause und ein Freizeitort von Ben Hoffman sowie ein
Patrouillenpunkt von Officer Brandt geändert.

## Nachtrag: neue NPC-Oberflächen und Kaufregel

**Neues Design** (gemeinsamer Rahmen `NpcGui` / `NpcButton`): NPC-Menü, Laden, Bank und Kreditberater. Im Spiel auf
Deutsch und Englisch geprüft. Damit sind die Layoutfehler aus Abschnitt 7 für Bank und Kredit erledigt. Börse,
Verhandlung, Stehlen und Editor sind noch im alten Stil.

**Behoben:**
- Abschlepper-Laden: Die Rechnungszeile gab es nur beim Öffnen, nicht beim Kauf auf dem Server. Dadurch wurde eine andere
  Ware gekauft als angeklickt. Abschlepprechnungen lassen sich jetzt im Laden bezahlen.
- Mehrere Posten werden von unten nach oben gekauft, damit bezahlte Rechnungen die übrigen Zeilen nicht verschieben.

**Neue Regel:** Kaufen geht nur während der Arbeitszeit **und** wenn der Verkäufer auf dem Grundstück seines
Arbeitsorts steht (ohne Grundstück: höchstens 5 Blöcke vom Arbeitsort). Geprüft beim Öffnen und beim Kauf. Ein Verkäufer
ohne Arbeitsort verkauft nicht.

**Nicht im Spiel geprüft:** Zahlentasten im Menü, Tankrechnung, mehrere Tankrechnungen gleichzeitig.

## Nachtrag 2: restliche Fenster im neuen Stil

Börse, Verhandlung, Stehlen, Shop-Editor und NPC-Spawner nutzen jetzt `NpcGui` / `NpcButton`. Im Spiel auf Deutsch
geöffnet und angesehen. Damit sind auch die übrigen Layoutfehler aus Abschnitt 7 erledigt.

**Danach behoben (bestand schon vorher):**
- `textures/item/packaged_drug.png` war ein leerer Platzhalter; das Paket hat jetzt ein Bild.
- Die Verhandlung zeigt Persönlichkeit, Sorte und Qualität übersetzt statt als rohe Namen.

**Nicht im Spiel geprüft:** ein abgeschlossener Handel an der Börse, ein Verkaufsangebot, ein Diebstahlversuch,
Speichern im Editor und Spawnen nach dem Umbau, das Börsendiagramm nach der letzten Änderung.
