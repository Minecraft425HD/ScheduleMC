# Fahrzeug-Analyse-Skripte

Werkzeuge, mit denen `docs/ANALYSE_FAHRZEUGSYSTEM.md` entstanden ist (Python 3, `numpy`, `Pillow`).

- `objlib.py`: liest OBJ-Dateien (Punkte, UVs, Flächen) und liefert Kennzahlen.
- `scene.py`: einfacher Software-Renderer mit Textur und Beleuchtung (Kameras: Azimut/Höhe).
- `bodies.py`: baut die fünf Fahrzeuge aus den Daten der `Part…Chassis`-Klassen zusammen (Räder, Stoßstange, Kennzeichen).
- `facecov.py`: findet Flächen, deren Textur überwiegend durchsichtig ist.

Beispiel (aus dem Projektordner):

```bash
python3 scripts/vehicle_analysis/facecov.py
```
