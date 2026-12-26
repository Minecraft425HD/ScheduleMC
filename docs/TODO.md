# Offene Punkte

Stand: 2026-12-26. Dies ist die einzige To-do-Liste des Projekts.
Aufwand: **S** unter einem Tag, **M** ein bis drei Tage, **L** mehr.

Bewusst so gelassene Punkte stehen in [CLAUDE.md](../CLAUDE.md) und gehören nicht hierher.

## 1. Wartet auf eine Entscheidung

| # | Punkt | Empfehlung |
|---|---|---|
| A8 | Polizeifunk-Scanner: ein Item, mit dem ein Spieler den Funk mithört. | Bauen, wenn gewünscht (M). |
| A1 | NPC-Gehirn (ein Entscheider je NPC). Die bekannten Fehler sind einzeln behoben; für die Leistung bringt es kaum etwas. | Nicht bauen. |
| P1 | Plan „Geräusche“ (unten). | Freigeben oder ändern. |
| P2 | Plan „Boots- und Flugzeughändler“ (unten), kommt als letztes. | Freigeben oder ändern. |

## 2. Plan P1: Polizei ermittelt bei Geräuschen (M)

Zeugen hören Schüsse und Schlägereien schon (`PerceptionService.noise`). Die Polizei soll darauf reagieren.

1. **Auslöser:** Schuss (80 Blöcke), Explosion (96), Schlägerei (24), Alarmanlage (64). Schallgedämpfte Waffen: 16.
2. **Reaktion:** Die ein bis zwei nächsten freien Beamten laufen zum Ort, sehen sich 20 Sekunden um und gehen zurück. Ab 2 Geräuschen in 1 Minute am selben Ort kommen sie im Polizeiauto.
3. **Folgen:** Kein Stern durch das Geräusch allein. Findet der Beamte dort einen Spieler mit gezogener Waffe, wird er verwarnt; bei Weigerung 1 Stern.
4. **Grenzen:** Je Ort höchstens ein Einsatz alle 2 Minuten, höchstens 2 Einsätze gleichzeitig (Serverlast).
5. **Config:** an/aus, Reichweiten, Zahl der Beamten.
6. **Tests:** Regeln als reine Klasse mit Unit-Tests, danach im Spiel.

Zu klären: Soll ein Schalldämpfer die Polizei ganz fernhalten?

## 3. Plan P2: Boots- und Flugzeughändler (L)

1. **Händler:** `MerchantCategory` um `BOAT_DEALER` und `AIRCRAFT_DEALER` erweitern. Kauf wie beim Autohändler mit Besitzer, Schlüssel und Kennzeichen.
2. **Mengen:** 1 Boot je Tag, 2 je Woche; 1 Flugzeug je Woche; Lager höchstens 20.
3. **Gelände:** `CityBuilder` baut am Stadtrand einen Hafen (Wasserbecken mindestens 30×30, Steg, Händlerhaus) und einen Flugplatz (Startbahn 80×15, Hangar mit Garagentor, Händlerhaus). Nur auf freier Fläche, nie über Grundstücke.
4. **Infrastruktur:** Zapfsäule am Steg und am Hangar; Reparatur in der Werkstatt am Platz; Abschleppplätze für beide.
5. **Reihenfolge:** Händler und Kauf, dann Gelände, dann Versorgung, dann Test auf dem Server.

Zu klären: Sollen bestehende Städte nachgerüstet werden (eigener Befehl) oder nur neue?

## 4. Offene Arbeiten

| # | Punkt | Aufwand |
|---|---|---|
| H1 | Modell für den Polizeihubschrauber; zurzeit ein Platzhalter aus Blöcken. | M |
| K1 | Lackiererei, Garagentor und Blitzer werden von `/city` noch nicht gebaut; sie werden von Hand gesetzt. | M |
| K2 | Bereits gesetzte Schwarzmarkthändler führen das Kennzeichen noch nicht (nur neue). | S |
| K3 | Größenvarianten: Bei Maschinen mit echten Unterschieden (Tabak-Trockenregal, Verpackungstisch, Conching, Reifekammer) ist der Code weiter dreifach. | M |

## 5. Im Spiel noch nicht geprüft

- Zwei Spieler gleichzeitig: verschiedene Sprachen, Achievements, Tutorial, Utility-Alarm, NPC-Beziehungen, Gang-Handel und -Lager.
- Gang-Perks, die nur im eigenen Gebiet oder an Maschinen wirken (Verkauf, Produktion, Verbrechensschutz, Gebietsalarm).
- Änderungsrechte der Config auf dem dedizierten Server; Config-Vorlage im Hauptmenü.
- Balance über längere Zeit: Polizeikampf, Strafen, Preise, Zeiten.
- NPC: Verkaufsangebot, Diebstahl, Zahlentasten im Gesprächsmenü.
- Grundstückskauf in der Handy-App, Antworten im Chat.
- 10 Verstöße am Blitzer bis zur Haft (Regel nur per Unit-Test geprüft).
