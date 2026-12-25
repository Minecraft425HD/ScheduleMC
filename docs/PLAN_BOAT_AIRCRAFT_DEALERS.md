# TODO-Plan: Bootshändler und Flugzeughändler

Stand: 2026-12-25 · Status: **TODO, noch nichts umgesetzt.** Kommt nach dem
[Fahrzeug-Umbau](PLAN_VEHICLE_MERGE.md), weil er dessen Boot, Flugzeug, Kennzeichen und Verkaufsgrenze braucht.

## TODO

- [ ] NPC-Händlerart `BOAT_DEALER` (Bootshändler)
- [ ] NPC-Händlerart `AIRCRAFT_DEALER` (Flugzeughändler)
- [ ] Kauf als Item mit Kennzeichen, Besitzer und Schlüssel
- [ ] Hafen mit Bootshändler in der Stadt
- [ ] Flugplatz mit Flugzeughändler in der Stadt
- [ ] Abschleppen für Boot und Flugzeug (Liegeplatz im Hafen, Abstellplatz am Flugplatz)
- [ ] Test im Spiel auf dem dedizierten Server

## 1. Verkauf

| | Bootshändler | Flugzeughändler |
|---|---|---|
| Ware | Motorboot | Flugzeug |
| Preis | 20.000 € | 75.000 € |
| Level | 25 | 30 |
| Verkaufsgrenze | 1 je Tag, 2 je Woche | 1 je Woche |
| Lagerbestand | höchstens 20 | höchstens 20 |
| Lieferung | als Item ins Inventar | als Item ins Inventar |

- Ist das Inventar voll, wird der Kauf vor dem Bezahlen abgelehnt.
- Das Item dient nur zum ersten Aufstellen. Danach kann niemand das Boot oder Flugzeug wieder aufnehmen.
- Kennzeichen (gleiche Logik wie bei Autos) und Besitzer stehen schon im Item; ein Schlüssel liegt bei.
- Der Händler verkauft wie alle anderen nur, wenn er auf seinem Arbeitsgrundstück steht.
- Admins können beide Händler auch ohne Stadt von Hand aufstellen.

## 2. Orte

Die Stadt hat heute kein Gewässer (nur ein kleines Wasserbecken) und keine freie Bahn. Beides muss
außerhalb des bebauten Gebiets neu gebaut werden; die genaue Lage wird am Gelände festgelegt.

**Hafen**
- Wasserbecken mit Steg, groß genug zum Wenden (mindestens 30 × 30 Blöcke, 2 tief)
- Händlergebäude als eigenes Grundstück
- Zapfsäule am Steg, vom Boot aus erreichbar
- Werkstatt, die auch ein schwimmendes Boot erkennt („Werft“)

**Flugplatz**
- Ebene Startbahn, ca. 80 × 15 Blöcke, mit freiem Anflug an beiden Enden
- Hangar mit Händler als eigenes Grundstück
- Zapfsäule und Werkstatt neben der Bahn
- Straße zur Stadt

## 3. Betroffene Stellen

| Stelle | Änderung |
|---|---|
| `npc/data/MerchantCategory` | zwei neue Arten |
| `npc/data/MerchantShopDefaults` | Sortiment |
| `npc/network/PurchaseItemPacket`, `npc/shop/ShopPricing` | Kauf als Item, Verkaufsgrenze |
| `warehouse/`, `delivery/DeliveryCatalog` | Höchstbestand 20, Einkaufspreis |
| `towing/` | Liege- und Abstellplätze |
| `economy/ItemCategory`, Preis-Config | Preise |
| `npc/entity/CustomNPCEntity` | Verhalten wie Autohändler |
| `world/CityPlan`, `CityBuilder`, `CityPopulator` | Hafen, Flugplatz, Händler mit Wohnung und Tagesablauf |
| `de_de.json`, `en_us.json` | Namen und Texte |
| Karte / Minimap | Orte sichtbar |

## 4. Reihenfolge

1. Händlerarten und Kauf (von Hand aufgestellte Händler reichen zum Testen).
2. Hafen im Stadtbau.
3. Flugplatz im Stadtbau.
4. Test: kaufen, Verkaufsgrenze, Boot setzen und fahren, Start und Landung, tanken, Werkstatt, Abschleppen.
