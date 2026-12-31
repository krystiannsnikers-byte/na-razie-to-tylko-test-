#!/usr/bin/env bash
# Starts a real Minecraft client with the mod and collects screenshots. Run inside the prepared project folder.
set -uo pipefail
mkdir -p run/config run/saves
echo "eula=true" > run/eula.txt
printf 'level-type=minecraft\\:flat\ngamemode=creative\nonline-mode=false\nspawn-protection=0\n' > run/server.properties
printf 'onboardAccessibility:false\npauseOnLostFocus:false\ntutorialStep:none\nguiScale:2\nrenderDistance:6\nskipMultiplayerWarning:true\n' > run/options.txt
echo '{"apiUrl":"http://127.0.0.1:9","hudEnabled":true,"showLogo":true,"performanceEnabled":false}' > run/config/biki-mod.json

gradle runServer --no-daemon > server.log 2>&1 &
for _ in $(seq 1 150); do grep -q 'Done (' server.log && break; sleep 4; done
pkill -TERM -f 'fabric.dli.env=server' || true
sleep 20
if [ ! -f run/world/level.dat ]; then echo "Nie udało się utworzyć świata testowego"; tail -60 server.log; exit 1; fi
rm -rf run/saves/smoke && cp -r run/world run/saves/smoke

# ViaFabricPlus next to the mod (1.21.1), to be sure they get along.
if grep -q '^minecraft_version=1.21.1$' gradle.properties; then
  url=$(curl -fsS -A 'ziple-ci' 'https://api.modrinth.com/v2/project/viafabricplus/version?game_versions=%5B%221.21.1%22%5D&loaders=%5B%22fabric%22%5D' | python3 -c 'import json,sys; v=json.load(sys.stdin); v.sort(key=lambda x:(x["version_type"]!="release")); print([f for f in v[0]["files"] if f["primary"]][0]["url"])')
  mkdir -p run/mods && curl -fsSL -o run/mods/viafabricplus.jar "$url" && echo "ViaFabricPlus: $url"
fi

timeout 900 xvfb-run -a -s "-screen 0 1280x720x24" gradle runClient -Psmoke --no-daemon > client.log 2>&1
code=$?
grep -E 'Mixin apply failed|InjectionError|Critical injection|could not find any targets|Exception caught|Reported exception' client.log | head -20
ls run/screenshots 2>/dev/null
if [ $code -ne 0 ] || [ ! -f run/screenshots/20-block.png ]; then
  echo "Test gry nie przeszedł (kod $code)"; grep -n -B3 -A40 'Exception\|Crash' client.log | head -120; tail -40 client.log; exit 1
fi
