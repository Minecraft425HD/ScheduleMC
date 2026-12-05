#!/usr/bin/env bash
# World-data guard: world-bound data must live in <world>/schedulemc/ (util/WorldPaths), never in the global
# config/ folder, otherwise a new world would inherit the data of another one.
# Allowed exceptions: client-side code (client/, mapview/) and util/InputValidation, which only whitelists prefixes.
cd "$(dirname "$0")/.."
hits=$(grep -rnE 'new File\("config|resolve\("config"\)|"config/|getServerDirectory\(\)' src/main/java \
  --include=*.java \
  | grep -vE '^src/main/java/de/rolandsw/schedulemc/(client|mapview)/|/util/InputValidation\.java|^\S+:[0-9]+:\s*(//|\*)' || true)
if [ -n "$hits" ]; then
  echo "FEHLER: world-bound data must use WorldPaths (<world>/schedulemc/), found global config/server dir access:"
  echo "$hits" | head -20
  exit 1
fi
echo "OK: no world-bound data outside <world>/schedulemc/."
