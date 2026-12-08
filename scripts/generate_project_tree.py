#!/usr/bin/env python3
"""Generates the project tree used in docs/PROJECT_STRUCTURE.md and README.md.

Usage: python3 scripts/generate_project_tree.py full|packages
  full     - every tracked file; resource directories (assets/data) are collapsed to counts
  packages - Java packages only (1 level below de/rolandsw/schedulemc) with file counts
"""
import subprocess, sys
from collections import defaultdict

mode = sys.argv[1] if len(sys.argv) > 1 else "full"
files = subprocess.check_output(["git", "ls-files"], text=True).splitlines()
files = [f for f in files if f != "gitignore" or True]

def tree():
    return defaultdict(tree)

root = tree()
COLLAPSE = ("src/main/resources/assets/schedulemc/", "src/main/resources/data/")
PKG = "src/main/java/de/rolandsw/schedulemc/"
PKGT = "src/test/java/de/rolandsw/schedulemc/"

def count_under(prefix):
    return sum(1 for f in files if f.startswith(prefix))

def add(parts, leaf):
    n = root
    for p in parts[:-1]:
        n = n[p]
    n[parts[-1]] = leaf

collapsed = {}
for f in files:
    if mode == "packages":
        if f.startswith(PKG) or f.startswith(PKGT):
            base = PKG if f.startswith(PKG) else PKGT
            rest = f[len(base):].split("/")
            if len(rest) > 1:
                key = base + rest[0]
                collapsed[key] = collapsed.get(key, 0) + 1
                continue
            add(f.split("/"), None); continue
        if f.startswith("src/main/resources/") or f.startswith("docs/") or f.startswith("wiki/"):
            if f.startswith("docs/") or f.startswith("wiki/"):
                add(f.split("/"), None); continue
            top = "/".join(f.split("/")[:4])
            collapsed[top] = collapsed.get(top, 0) + 1
            continue
        add(f.split("/"), None)
    else:
        hit = next((c for c in COLLAPSE if f.startswith(c)), None)
        if hit:
            rest = f[len(hit):].split("/")
            if len(rest) > 1:
                key = hit + rest[0]
                collapsed[key] = collapsed.get(key, 0) + 1
                continue
        add(f.split("/"), None)

for k, n in collapsed.items():
    add(k.rstrip("/").split("/"), f"__{n}")

# pretty-print
def render(n, prefix=""):
    out = []
    items = sorted(n.items(), key=lambda kv: (not isinstance(kv[1], dict) or kv[1] is None, kv[0].lower())) if False else sorted(n.items(), key=lambda kv: (0 if isinstance(kv[1], defaultdict) else 1, kv[0].lower()))
    for i, (k, v) in enumerate(items):
        last = i == len(items) - 1
        br = "└── " if last else "├── "
        if isinstance(v, defaultdict):
            # compress single-child chains of directories
            name = k; node = v
            while len(node) == 1:
                (ck, cv), = node.items()
                if isinstance(cv, defaultdict):
                    name += "/" + ck; node = cv
                else:
                    break
            out.append(prefix + br + name + "/")
            out += render(node, prefix + ("    " if last else "│   "))
        elif isinstance(v, str) and v.startswith("__"):
            out.append(f"{prefix}{br}{k}  ({v[2:]} file{'' if v[2:]=='1' else 's'})")
        else:
            out.append(prefix + br + k)
    return out

print("ScheduleMC/")
print("\n".join(render(root)))
