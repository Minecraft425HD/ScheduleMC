#!/usr/bin/env bash
# Guard gegen deutsche Bezeichner: Java-Identifier (Klassen, Methoden, Felder, Enum-Konstanten),
# Lang-Schlüssel und Asset-Dateinamen müssen Englisch sein (siehe CLAUDE.md, Sprachkonvention).
# Kommentare und String-Werte werden NICHT geprüft (dafür: check-german-strings.sh).
cd "$(dirname "$0")/.."
exec python3 - <<'PYEOF'
import re, os, sys, json
# Deutsche Wortbestandteile (als ganze Tokens eines CamelCase-/snake_case-Bezeichners)
GERMAN = set('''
ueberhitzung rezession erholung ausgewogen sparsam gruen blau gelb lila weiss rot grau herz schmetterling diamant
fruehling sommer herbst bewegung interaktion kampf soziales sonstiges spezial wirtschaft technologie logik ueberleben
fahrzeug notdienst pannenhilfe uebersicht dauerauftraege dauerauftrag historie rivalen zentrale bilanz gesamt
reichweite phosphor mutterkorn backpulver kristall bindemittel safrol kasino ofen glas apparat werkstatt
vakuum mikro wartung schwach stark ausgezeichnet befriedigend verbrechen kokain stammkunde dieb gesucht kriminell
freund polizeispitzel auftrag mission_ aufstieg klau entfuehrung geiseldrama zeugenschutz kronzeuge rache
untergrundnetz schmuggler detektiv politiker notfall erster laden raub netzwerk hack autobahn flucht fabrik
juwelen lieferjob haupt neben kontakt grossauftrag lieferung coup geldkoenig kronzeuge stadtboss unterwelt
bankier erkunder gangchef gangmissionar gebietskontrolle geldwaescher handwerker legende millionaer polizeiflucht safeknacker spion strassenrennen vielbereist reputationsaufbau territorium skandal
'''.split())
GERMAN.discard('mission_')
GERMAN -= {'hack', 'laden', 'erster', 'rot'}   # englische Homographen (hack, laden=lade…, ...)
GERMAN |= {'rot'} if False else set()
def tokens(name):
    out = []
    for part in re.split(r'[_\W]+', name):
        out += [t.lower() for t in re.findall(r'[A-Z]+(?![a-z])|[A-Z]?[a-z]+|\d+', part)]
    return out
ident = re.compile(r'\b[A-Za-z_][A-Za-z0-9_]*\b')
hits = []
def check(where, name):
    bad = [t for t in tokens(name) if t in GERMAN]
    if bad:
        hits.append((where, name, bad))
for root, _, fs in os.walk('src/main/java'):
    for f in fs:
        if not f.endswith('.java'): continue
        p = os.path.join(root, f)
        s = open(p, encoding='utf-8').read()
        s = re.sub(r'/\*.*?\*/', lambda m: '\n' * m.group(0).count('\n'), s, flags=re.DOTALL)
        for i, line in enumerate(s.split('\n'), 1):
            line = re.sub(r'"(?:[^"\\]|\\.)*"', '""', line)
            line = line.split('//')[0]
            for n in set(ident.findall(line)):
                check(f'{p}:{i}', n)
# String-Literale, die wie technische IDs aussehen (snake_case): Mission-/Quest-IDs, NBT-/Config-Keys
idlit = re.compile(r'"([a-z][a-z0-9]*(?:_[a-z0-9]+)+)"')
for root, _, fs in os.walk('src/main/java'):
    for f in fs:
        if not f.endswith('.java'): continue
        p = os.path.join(root, f)
        s = re.sub(r'//[^\n]*', '', open(p, encoding='utf-8').read())
        for m in set(idlit.findall(s)):
            check(p, m)
# Lang-Schlüssel (nur Segmente vor dem Wert)
for lang in ('en_us', 'de_de'):
    p = f'src/main/resources/assets/schedulemc/lang/{lang}.json'
    for k in json.load(open(p, encoding='utf-8')):
        if k.startswith('t.'): continue   # generierte Schlüssel (Slug aus englischem Text)
        check(p, k)
# Asset-Dateinamen
for root, _, fs in os.walk('src/main/resources/assets'):
    for f in fs:
        if f.endswith(('.png', '.json', '.ogg', '.obj', '.mcmeta')) and not f.endswith('lang'):
            check(os.path.join(root, f), os.path.splitext(f)[0])
if hits:
    print(f"FEHLER: {len(hits)} deutsche Bezeichner (Sprachkonvention: alles Englisch):")
    for w, n, b in hits[:40]:
        print(f"  {w}: {n}  {b}")
    sys.exit(1)
print("OK: keine deutschen Bezeichner gefunden.")
PYEOF
