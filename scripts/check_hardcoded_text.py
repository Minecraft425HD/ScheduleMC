#!/usr/bin/env python3
"""
Guard: user-visible text must not be hard-coded in src/main/java.

A string literal with real words inside the arguments of a UI/chat sink (Component.literal, sendSuccess,
sendSystemMessage, drawString, Button.builder ...) is a violation: use Component.translatable(key) or
Tx.c / Tx.s (util/Tx.java), whose text doubles as the key and the fallback, and add en_us/de_de entries.

Usage: scripts/check_hardcoded_text.py [--list]    (exit code 1 on violations; baseline in scripts/hardcoded_text_baseline.txt)
"""
import os, re, sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'java')
SINKS = {'Component.literal', 'literal', 'sendSuccess', 'sendError', 'sendFailure', 'sendSystemMessage', 'displayClientMessage',
         'drawString', 'drawCenteredString', 'addLore', 'setHint', 'setMessage', 'setValue', 'drawScaledText', 'drawLine', 'renderTooltip', 'setTooltip', 'Tooltip.create', 'create'}
SAFE = ('Tx.c', 'Tx.s', 'translatable', 'translatableWithFallback', 'LOGGER', 'LOG', 'info', 'warn', 'error', 'debug', 'trace',
        'Exception', 'IllegalArgumentException', 'IllegalStateException', 'RuntimeException', 'ConfigLabel.t', 'ConfigLabel.render',
        'getString', 'equals', 'startsWith', 'endsWith', 'contains', 'equalsIgnoreCase', 'get', 'put', 'getOrDefault', 'containsKey',
        'ResourceLocation', 'fromNamespaceAndPath', 'tryParse', 'define', 'comment', 'defineInRange', 'push', 'translation', 'path', 'of',
        'getBoolean', 'getInt', 'getString', 'getDouble', 'getLong', 'putString', 'putInt', 'putBoolean', 'putDouble', 'putLong', 'contains',
        'hasUUID', 'getCompound', 'getList', 'forName', 'valueOf', 'register', 'literal_command', 'Commands.literal', 'Commands.argument', 'then')
ALLOW = {'kWh', 'mB', 'XP', 'NPC', 'ID', 'UUID'}
SKIP_PATH = ('/mapview/', 'client/gui/config/ConfigLabel.java', 'util/Tx.java')
MIN = re.compile(r'[A-Za-zÄÖÜäöüß]{3,}')

def tokens(src):
    i, n = 0, len(src)
    while i < n:
        c = src[i]
        if src.startswith('//', i):
            j = src.find('\n', i); i = n if j < 0 else j; continue
        if src.startswith('/*', i):
            i = src.find('*/', i) + 2; continue
        if c == '"':
            if src.startswith('"""', i):
                j = src.find('"""', i + 3); yield ('str', src[i:j + 3], i); i = j + 3; continue
            j = i + 1
            while src[j] != '"':
                if src[j] == '\\': j += 1
                j += 1
            yield ('str', src[i + 1:j], i); i = j + 1; continue
        if c == "'":
            j = i + 1
            while src[j] != "'":
                if src[j] == '\\': j += 1
                j += 1
            yield ('chr', src[i:j + 1], i); i = j + 1; continue
        if c.isalpha() or c == '_':
            j = i
            while j < n and (src[j].isalnum() or src[j] in '_.$'): j += 1
            yield ('id', src[i:j], i); i = j; continue
        yield ('op', c, i); i += 1

def violations(path):
    src = open(path, encoding='utf-8').read()
    stack, out, last_id = [], [], ''
    hist, decls, used = [], [], set()  # variable-routed texts: String x = "prose"; ... sink(x)
    for kind, val, pos in tokens(src):
        if not (kind == 'op' and val.isspace()):
            hist = (hist + [(kind, val)])[-4:]
        if kind == 'id':
            last_id = val
            if stack and '.' not in val and any((c in SINKS or c.split('.')[-1] in SINKS) for c in stack) \
                    and not any((c in SAFE or c.split('.')[-1] in SAFE) for c in stack):
                used.add(val)
        elif kind == 'op':
            if val == '(':
                stack.append(last_id); last_id = ''
            elif val == ')':
                if stack: stack.pop()
            elif val in ';{}':
                stack = []; last_id = ''
            elif val not in '.':
                pass
        elif kind == 'str':
            text = re.sub('§.', '', val.replace('\\u00A7', '§').replace('\\u00a7', '§'))
            text = re.sub(r'\\u[0-9a-fA-F]{4}|\\.', ' ', text)
            if not MIN.search(text) or val.strip() in ALLOW: continue
            if re.fullmatch(r'[a-z0-9_.:/\-\[\]]+', val) or re.fullmatch(r'[A-Z0-9_]+', val): continue
            if len(hist) >= 4 and hist[0] == ('id', 'String') and hist[1][0] == 'id' and hist[2] == ('op', '='):
                decls.append((hist[1][1], src.count('\n', 0, pos) + 1, val[:70]))
            chain = list(reversed(stack))
            verdict = None
            for callee in chain:
                short = callee.split('.')[-1]
                if callee in SAFE or short in SAFE or callee.endswith(('.translatable', '.c', '.s')) and ('Tx' in callee or 'translat' in callee):
                    verdict = 'ok'; break
                if callee in SINKS or short in SINKS:
                    verdict = 'bad'; break
            if verdict == 'bad':
                line = src.count('\n', 0, pos) + 1
                out.append((line, val[:70]))
    for name, line, text in decls:
        if name in used:
            out.append((line, 'via variable ' + name + ': ' + text))
    return out

GER = re.compile(r'[äöüÄÖÜß]|\b(nicht|wurde|werden|für|fuer|beim|wird|kein|keine|bereits|erfolgreich|gefunden|geladen|gespeichert|du|dein|deine|dir|und|oder|der|die|das|ein|eine|mit|von|auf|ist|sind|zu|zum|zur|im|vom|nach|noch|mehr|alle|alles|spieler|geld|strafe|fehler|erstellt|neu|neue|bitte|musst|hast|bist|gesetzt|entfernt|gelöscht|geloescht|ueber|koennen|gehört|hinzugefügt|verfügbar|ungültig|besitzer|schloss|schlüssel|schluessel|gehe|liefere|zahle|kaufe|verkaufe|sie|ihre|ihren|ich|wir|ihr)\b', re.I)

def german_literals(path):
    """German user text hidden in data (enum constructors, templates ...): counted against a baseline."""
    src = open(path, encoding='utf-8').read()
    out, last = 0, 0
    stmt_start = 0
    for kind, val, pos in tokens(src):
        if kind == 'op' and val in ';{}':
            stmt_start = pos + 1
        elif kind == 'str':
            stmt = src[stmt_start:pos]
            if re.search(r'LOGGER|\.(info|warn|error|debug|trace)\(|Exception\(|throw |\.comment\(|defineInRange|\.define\(|translatable|ConfigLabel', stmt):
                continue
            text = val.replace('\\u00A7', '§').replace('\\u00a7', '§')
            text = re.sub('§.', '', text)
            text = re.sub(r'\([A-Z_]+(?:/[A-Za-z_]+)+\)', '', text)  # enum tokens in editor labels
            if len(text.split()) >= 2 and GER.search(text) and re.search(r'[a-z]{3}', text):
                out += 1
                if '--german' in sys.argv: print('  GER', path.split('schedulemc/',1)[-1], repr(text[:90]))
    return out

def main():
    listing = '--list' in sys.argv
    total, files = 0, {}
    for root, _, fs in os.walk(ROOT):
        for f in fs:
            if not f.endswith('.java'): continue
            p = os.path.join(root, f)
            rel = os.path.relpath(p, ROOT).replace(os.sep, '/')
            if any(s in '/' + rel for s in SKIP_PATH): continue
            v = violations(p)
            if v: files[rel] = v; total += len(v)
    if listing:
        for rel, v in sorted(files.items(), key=lambda x: -len(x[1])):
            print(len(v), rel)
            for line, s in v[:8]: print('   ', line, repr(s))
    german = 0
    for root, _, fs in os.walk(ROOT):
        for f in fs:
            if f.endswith('.java'):
                rel = os.path.relpath(os.path.join(root, f), ROOT).replace(os.sep, '/')
                if not any(sk in '/' + rel for sk in SKIP_PATH):
                    german += german_literals(os.path.join(root, f))
    gbase_file = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'german_data_baseline.txt')
    gbase = int(open(gbase_file).read().strip()) if os.path.exists(gbase_file) else 0
    print(f'[hardcoded-text] German texts in data/templates: {german} (baseline: {gbase})')
    if german > gbase:
        print('FEHLER: neue deutsche Klartexte im Code. Englisch + Sprachschluessel (Tx.c / translatable) verwenden.'); sys.exit(1)
    base_file = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'hardcoded_text_baseline.txt')
    baseline = int(open(base_file).read().strip()) if os.path.exists(base_file) else 0
    print(f'[hardcoded-text] user-visible literals in sinks: {total} (baseline: {baseline})')
    if total > baseline:
        print('FEHLER: neue fest eingebaute Texte. Nutze Component.translatable / Tx.c / Tx.s und pflege en_us/de_de.'); sys.exit(1)
    sys.exit(0)

if __name__ == '__main__':
    main()
