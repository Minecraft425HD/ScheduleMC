# Polizei-Skins einfügen

Alles ist vorbereitet: Du musst nur die PNG-Dateien ablegen, im Code ist nichts mehr zu ändern.

| Datei (Standardname) | Wird benutzt für |
|---|---|
| `police_officer.png` | Streifen des Polizei-Directors **und** neue Wach-Polizisten, die per Spawner mit Platzhalter-Skin (leer, `steve`, `alex`, `default.png`) gesetzt werden |
| `police_swat.png` | SWAT-Einheiten (ab 4 Sternen) |

**Ablage:** `src/main/resources/assets/schedulemc/skins/<Dateiname>`

**Format:** 64×64 Pixel, klassisches Steve-Layout (Kopf 0,0 · Körper 16,16 · Arme 40,16 · Beine 0,16 – so wie das Modell
`CustomNPCModel` es zeichnet). Es wird nur die **Grundschicht** gezeichnet; die zweite Schicht (Jacke/Ärmel/Hut) und echte
Rüstung gibt es beim NPC-Modell nicht. Weste, Helm und Rüstungsoptik der SWAT müssen also in die Grundschicht gemalt werden.

**Rückfall (solange eine Datei fehlt):** SWAT → `police_officer.png` → Skin einer Wach-Polizei in der Nähe → `default.png`.
Sobald die Datei im Ordner liegt (und mitgebaut wird), wird sie automatisch verwendet.

**Anderer Dateiname?** In der Config (`schedulemc-common`, Bereich Polizei): `officer_skin` und `swat_skin`.
Nur Dateinamen auf `.png`, keine Pfade.

**Bereits gespeicherte Wach-Polizisten** behalten ihren Skin; ändern kann man ihn weiter im NPC-Menü (Skin-Auswahl listet alles
aus dem Skin-Ordner).

**Waffe in der Hand:** Beamte ziehen im Kampf die echte Mod-Waffe (Pistole/MP5/Schrotflinte/AK47); sie wird in der rechten
Hand gezeichnet und die Arme zielen nach vorn.
