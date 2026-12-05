---
name: headless-client
description: Starting the test client (./gradlew runClient) in the cloud container without a screen, e.g. to look at rendering bugs on screenshots. Applies when a client check is really needed; often reading the code is enough.
---

# Starting the test client without a screen

Only do this when the code alone does not settle the question: starting takes several minutes, and the
software renderer (llvmpipe) is slow.

## What does not work and why

- Plain `Xvfb`: NeoForge's early window and Minecraft (SDL3, `GlBackend`) fail with
  "Couldn't find matching GLX visual".
- Reason: Minecraft requests an sRGB framebuffer (`SDL_GL_SetAttribute(22, 1)`), and the Xvfb GLX of
  Ubuntu 24.04 offers no sRGB config (`glxinfo` -> column "sr" never `y`).
- Vulkan is not available (no `VK_KHR_surface`).

## Recipe

**Erst alles installieren und `fml.toml` anpassen, dann starten.** Ein frischer Container hat weder `xdotool` noch die
EGL-Bibliothek; startet der Client vorher, bricht er nach Minuten mit „Failed to create window: Could not load EGL
library“ ab (T6 hat so zwei Startversuche verloren). `xdotool` findet apt erst nach `apt-get update`.
Gibt es `run/client/config/fml.toml` noch nicht, die Datei vor dem ersten Start mit `earlyWindowControl = false`
anlegen, statt einen Fehlstart abzuwarten.

```bash
apt-get update -q && apt-get install -y xdotool xvfb imagemagick mesa-utils libgl1-mesa-dri libglx-mesa0 libegl-mesa0 libegl1
mkdir -p run/client/config; grep -q earlyWindowControl run/client/config/fml.toml 2>/dev/null || echo 'earlyWindowControl = false' >> run/client/config/fml.toml
Xvfb :99 -screen 0 1280x720x24 +extension GLX +render -noreset &
# turn off the early window (fails on Xvfb); run/ is not in git
sed -i 's/earlyWindowControl = true/earlyWindowControl = false/' run/client/config/fml.toml
DISPLAY=:99 LIBGL_ALWAYS_SOFTWARE=1 SDL_VIDEO_FORCE_EGL=1 nohup ./gradlew runClient > <scratchpad>/client.log 2>&1 &
```

- `SDL_VIDEO_FORCE_EGL=1` is the crucial part: over EGL, Mesa provides sRGB and the context comes up.
- `run/client/config/fml.toml` only exists after the first start; if it is missing, start once, end it, then edit.
- Check readiness in the log (`Created: ... atlas` lines, no `Failed to create backend`), do not read the log in full.
- Screenshot: `DISPLAY=:99 import -window root -resize 1280x720 <scratchpad>/shot.png`, then look at it with Read.
- Input: `xdotool` (`mousemove`, `click 1`, `type`, `key`) on `DISPLAY=:99`.
- Shutdown: `pkill -f net.neoforged; pkill Xvfb`.

## In the game (tested: Twilight portal, Enchanting Plus table)

- The window is 854×480 in the 1280×720 screen; a screenshot scaled to 960×540 maps to the screen by ×1.333.
- Title → Singleplayer (≈637,323) → Game Mode twice = Creative (commands on) → Create New World (≈480,567); ~90 s.
- Commands: `xdotool key slash; xdotool type --delay 15 "<cmd>"; xdotool key Return`. Only near the player
  (otherwise "That position is not loaded"); results come in the log as `[CHAT]` lines.
- Look at a block with `tp @s x y z <yaw> <pitch>` (clicks do not turn the camera), right click `xdotool click 3`,
  pick hotbar slot with `xdotool key 3`.
- Drag in a GUI: `mousedown 1`, several `mousemove`, `mouseup 1`.
- A temporary `LOGGER.info` in the screen code shows what arrives (never commit it).

## Dem Testserver beitreten (Teil 16)

- Server starten (`run/server/server.properties` mit RCON, `online-mode=false`), dann im Root-`build.gradle` beim
  `client`-Run vorübergehend `programArguments.addAll('--quickPlayMultiplayer', 'localhost')` (nicht committen).
- Erster Start zeigt den Willkommens-/Barrierefreiheits-Bildschirm: „Continue“ klicken (bei 1280×720 etwa 638,567).
- „not white-listed“: `rcon whitelist add Dev`, dann im Server-Menü den LAN-Eintrag doppelklicken.
- Szene per RCON bauen, Spieler mit `tp Dev x y z <yaw> <pitch>` ausrichten (`facing` traf nicht zuverlässig),
  Ausschnitt: `import -window root -crop 854x480+213+120 shot.png`. Die Maus dreht die Kamera nicht (kein Fokus),
  Klicks (`xdotool click 3` = Rechtsklick auf das Fadenkreuz) und `key Escape` gehen.
- `./gradlew --stop` (auch von Subagents) beendet laufenden Server und Client mit.

## Erfahrungen aus Teil 22

- Beitritt ohne Klicken im Menü: im Root-`build.gradle` beim `client`-Run
  `programArguments.addAll('--quickPlayMultiplayer', 'localhost', '--username', 'Dev')` (nicht committen,
  nach dem Test `git checkout build.gradle`). Danach einmal „Continue“ bei 638,567 klicken.
- **Rechtsklick (`xdotool click 3`) wird erst nach einem vorangegangenen `click 1` zugestellt** (Fokus). Also
  erst links in die GUI klicken, dann rechts. Tastatureingaben gehen sonst ins Spiel statt in den Dialog.
- Szene bauen: `tp Dev <x> <y> <z> <yaw> <pitch>`, Mob mit `{NoAI:1b,NoGravity:1b}` auf feste Koordinaten
  (`NoAI` allein verhindert das Fallen nicht). Ins Fadenkreuz zielen heißt Neigung ausrechnen, nicht raten.
- Nachts stürzt der Client an Mod-Entities ab, die auf dem Client `move()` rufen: `gamerule doDaylightCycle false`
  und `time set noon` setzen, dann bleibt die Szene stabil und hell genug für Screenshots.
- Ausschnitt vergrößern: `import` kennt `-scale` nicht, deshalb `import -window root shot.png` und danach
  `convert shot.png -crop BxH+X+Y -scale 250% zoom.png`.

## Einzelspielerwelt direkt laden (Teil 26e)

- Welt des Testservers kopieren: `cp -r run/server/world run/client/saves/t`, im Root-`build.gradle` beim `client`-Run
  vorübergehend `programArguments.addAll('--quickPlaySingleplayer', 't', '--username', 'Dev')`, danach `git checkout build.gradle`.
- Fenster bei 1280×720: Spielbild 854×480 bei +213+120. „Continue“ 638,567; im Spiel `key Escape` → Pausenmenü,
  „World Options…“ etwa 800,425. Laden dauert mit llvmpipe einige Minuten (Ladebalken abwarten).

## Sodium und Iris im Testclient

- `runClient` lädt Sodium (eigenes Source-Set `clientRun` im Root-`build.gradle`, nur der Client-Run; der Server bleibt
  ohne). Vanilla-Renderer zum Vergleich: `./gradlew runClient -Psodium_iris=false`. Versionen in `gradle.properties`.
- Darstellungsfehler erst gegen Vanilla gegenprüfen: dieselbe Szene, dieselbe `tp`-Position, Ausschnitte mit
  `convert a.png b.png -append cmp.png` vergleichen. Animierte Dinge (Glühwürmchen pulsiert, Wasser) mit einer
  Bildserie (`import -window root -crop WxH+X+Y` in einer Schleife) statt einem Einzelbild.
- Iris mit Shaderpack: Pack nach `run/client/shaderpacks/`, in `run/client/config/iris.properties`
  `shaderPack=<datei>.zip`. Stand 26.3.0.102: Iris 1.11.7 stürzt in `FrontendRenderPass.validateDraw` ab, auch ohne
  Hexxit-Mods. Gegenprobe ohne eigene Mods: vorübergehender Run mit `loadedMods = []` und eigenem `gameDirectory`.
- Bei `tutorialStep:none` in `run/client/options.txt` verdeckt kein Tutorial-Hinweis die rechte Bildhälfte.

## Erfahrungen aus Teil 27g2

- Offline-Server: `whitelist add Dev` hilft nicht (falsche UUID) → `rcon whitelist off`, dann in der Serverliste den
  Eintrag doppelklicken (bei 1280×720 etwa 480,290, „Back to Server List“ 638,416).
- Fokus ohne Linksklick in die Welt (der baut im Kreativmodus den Block im Fadenkreuz ab): `key Escape`, dann
  „Back to Game“ (638,275) anklicken; danach kommt `click 3` an.
- Nur den Client beenden: Java-Prozess mit Arbeitsverzeichnis `run/client` killen
  (`for p in $(pgrep java); do [ "$(readlink /proc/$p/cwd)" = "$PWD/run/client" ] && kill $p; done`), der Server läuft weiter.
- Bei schwarzem Bild: `run/client/crash-reports/` ansehen; ein Absturz in einem Bildschirm beendet den Client.

## Erfahrungen aus T10 (Maus in Bildschirmen)

- Unter Xvfb kommt **keine Mausbewegung** im Spiel an: `mouseX/mouseY` in `extractRenderState` bleiben auf der
  Fenstermitte (bei 854×480 und GUI-Maßstab 2: 200,150). Klicks (`mousedown`/`mouseup`) tragen aber die richtige
  Position im `MouseButtonEvent`. Hover-Tooltips lassen sich deshalb nicht prüfen („nur im Code geprüft“ notieren).
- Ziehen im eigenen Bildschirm prüfbar machen: Position in `mouseDragged` **und** `mouseReleased` aus `event.x()/y()`
  übernehmen (nicht nur aus der Mausposition beim Zeichnen); dann `mousedown 1` am Start, `mousemove`, `mouseup 1`.
- Item-Animationen (Overlays nach Spielzeit): Bildserie der Hotbar (`import -crop 50x24+X+Y` in einer Schleife,
  dann `montage … -tile 8x5 -scale 300%`) und mit Read ansehen.

## Erfahrungen aus T12 (Tinkers-Sichtprüfung)

- Gamerules heißen in 26.3 anders: `gamerule minecraft:advance_time false`, `minecraft:spawn_mobs`, `minecraft:advance_weather`.
- Welttyp wechseln: Server stoppen, `run/server/world` wegschieben, in `server.properties` `level-type=hexxit\:legacy`
  setzen oder löschen (Integrated), neu starten. Szene auf einer Plattform hoch in der Luft bauen (`fill … smooth_stone`).
- Ansichten ohne Schwerkraft und ohne Hand: `gamemode spectator Dev`; für GUIs/Klicks zurück auf `creative`.
- **Linksklick in die Welt baut im Kreativmodus den Block im Fadenkreuz ab.** „Back to Game“ (638,275) nur klicken, wenn
  das Pausenmenü sicher offen ist (ein `Escape` ohne offenen Bildschirm öffnet es, mit offenem schließt es ihn).
- Zielen: Neigung aus Augenhöhe (+1,62) und Abstand ausrechnen. Tische mit Beinen nur an der Platte treffen; Hohl-Hitboxen
  (Tinkers-3-Hahn) nicht in der Mitte – der Strahl geht durch und trifft den Block dahinter. Gegenprobe, welcher Block
  getroffen wird: Linksklick im Kreativmodus und `execute if block … minecraft:air`.
- `setblock` meldet Multiblöcken nichts: nachträglich gesetzte Abflüsse/Tanks erst nach Neu-Setzen des Controllers verbunden.
- Ausschnitte aus `import -crop`-Bildern: `convert a.png +repage -crop WxH+X+Y +repage -scale 200% z.png` (ohne `+repage`
  zählt der Versatz vom alten Bildschirm).
- Items mit Komponenten in eine andere Welt mitnehmen: `data get entity Dev Inventory[{Slot:1b}]` speichern, `Slot`
  entfernen und als `summon item … {Item:<snbt>}` bzw. `summon <pfeil> … {item:<snbt>,Motion:[…]}` wieder erzeugen.
- JEI im Bild: Suchfeld unten rechts (bei 1280×720 etwa 943,567), Linksklick auf ein Item = Rezepte, Rechtsklick = Verwendung,
  Reiter oben anklicken. Kreativsuche: Kompass-Reiter (811,202).

## Erfahrungen aus T12b (Hover, Klicks, Items holen)

- **Klicks kommen nur an, wenn vorher `xdotool mousemove 640 360` lief** (sonst gehen `click 3`/`key` ins Leere, auch ohne Fokusverlust).
  Danach `key 1`..`9` für die Schnellleiste, `click 3`; Halten mit `mousedown 3; sleep 1.2; mouseup 3` (Dolch, Bogen).
- **Hover-Tooltips gehen:** die Maus steht in Bildschirmen fest in der Mitte (bei 854×480 und Maßstab 2: GUI 213,120). Das Item
  dorthin legen: erst Bildschirm öffnen, am Rand ein Feld finden, das die Mitte trifft (Inventar: `inventory.4`), dann
  `item replace entity Dev inventory.4 from entity Dev hotbar.0`, kurz warten, Screenshot. Tooltips von JEI-Liste und Werkzeugstation
  kamen so ins Bild.
- Items ohne Komponenten zeigen kein Symbol (`give tconstruct:dagger`): aus dem Kreativ-Suchreiter holen (Kompass 811,202, Text
  tippen, Item anklicken, dann Schnellleistenfeld anklicken; Mod-fremde Treffer mit gleichem Namen aussortieren) oder die
  Komponente per `item replace … with tconstruct:dagger[tconstruct:tool={head:2,handle:0,stats:{…},durability:{…}}]` setzen.
- Tinkers 3: Werkzeug mit Flüssigkeit `tconstruct3:persistent_data={"tconstruct3:tank_fluid":{id:"minecraft:lava",amount:600}}` plus
  Modifikatoren `tank` und `tank_handler`; Behälter per `data merge block x y z {tank:{id:"minecraft:lava",amount:2000}}`.
- Hahn/Kanal/Kanone per Redstoneblock daneben auslösen (Rechtsklick geht zuerst an die Weste/Taschen). Kanal-Seiten:
  `seared_channel[west=in,east=out]`, unten `down=true`. Foundry: `fill … tconstruct3:scorched_bricks hollow`, Controller
  `foundry_controller[facing=north]` in die Wandmitte, `data get block` zeigt `multiblock` bei gültigem Aufbau.
- Plattform nicht größer denken als gefüllt: ein Schritt daneben im Überlebensmodus ist Absturz. `gamemode creative Dev` nach dem
  Wiederbeleben. Karten: Leere Karte per Rechtsklick nur im Überlebensmodus füllen (Kreativ tut nichts).
- Ansicht von vorn: `F5` zweimal. Spielerbild vergrößern: `convert a.png +repage -crop … -scale 180% z.png`.
- Entity-Bilder in JEI/Bildschirmen zeigen „?“, wenn `getId()` wirft: Entities, die nie in einer Welt waren, brauchen `setId`.


## Erfahrungen aus T12c (Chunk-Brücken-Strukturen, JEI-Reiter, Nebenhand)

- Generator der Chunk-Brücke im Bild finden: Hook `public static volatile Consumer<String> built` im Generator, Modus in
  `tools/java/Expect.java` (Beispiel `slimeislands`: `tools/expect.sh 1234 slimeislands 2`, ~40 s) liefert die Chunk-Ecken; dann
  `forceload add` um den Chunk, `gamemode spectator`, `tp` in 15 Blöcken Abstand leicht oberhalb schauen. Punktproben mit
  `execute if block` taugen nicht (ausgehöhlte Ränder).
- JEI-Reiter eines Katalysators: Item im Suchfeld (943,567) tippen, **Rechtsklick** auf den ersten Treffer (892,193) = Verwendungen,
  dann die Reiter oben anklicken (468, 516, 564, 612 bei y 192). Vor dem nächsten Suchen `Escape`, `ctrl+a` im Suchfeld.
- Foundry/Tank/Kanal-Inhalt per `data merge block` (Foundry: `tank:{fluids:[{id,amount}]}`), danach Controller neu setzen.
- Nebenhand-Anzeige: `attackIndicator` in `options.txt` ist wegen combat152 OFF; Test mit `integratedCombat152 = false` in Server-
  und Client-Config; combat152 schaltet den Attack Indicator dann selbst wieder ein (vorheriger Wert, sonst „Crosshair“).
- Im Überlebensmodus aus der Luft fallen = tot (Bildschirm „You Died“, Respawn 638,403). Zum Testen `gamemode creative`.

## Erfahrungen aus T13 (Szenen in einer Mod-Dimension)

- Alles mit `execute in <dim> run …` (tp, fill, summon, forceload, weather). `execute in <dim> run tp Dev ~ ~ ~` nimmt die
  Konsolen-Position und landet in der Oberwelt: immer feste Koordinaten. `time set` geht in Dimensionen ohne Uhr nicht.
- Mobs reihenweise: `summon … {NoAI:1b,NoGravity:1b,PersistenceRequired:1b}` mit 3 Blöcken Abstand, Kamera 8 Blöcke davor;
  `kill @e[type=!player,…]` lässt Beute fallen, die später als „schwebende Klümpchen“ im Bild liegt (kein Renderfehler).
- Mehrteilige Bosse (PartEntity) mit `NoAI` stellen ihre Teile serverseitig nicht nach: Treffer gehen ins Leere. Zum
  Treffertest ohne `NoAI` und mit `effect give Dev minecraft:resistance 1000 4 true`.
- Laub ohne Stamm zerfällt in der Szene: `[persistent=true]` setzen.
- Weißer Rand um ein Modell = Umrissfarbe `-1` in `submitModel` (Skill `client-render-263`).

## Erfahrungen aus T13b (Kämpfe, Reichweite, Messen)

- **Spieler im Spectator oder Kreativ löst die KI von Bossen nicht aus** (Lich, Hydra stehen still): für Kämpfe
  `gamemode survival Dev` plus `effect give Dev minecraft:resistance 1000 4 true` / `regeneration` / `fire_resistance`.
- **Block-Klicks scheitern still, wenn der Block weiter als 4,5 Blöcke vom Auge weg ist** (Auge = y+1,62). Auch dann kommt
  nichts im Log. `tp` auf 2–3 Blöcke Abstand und Neigung ausrechnen (Fadenkreuz auf die Blockfläche), erst dann ist
  „geht nicht“ ein Befund. `click 3` kam an; `mousedown 3; sleep 0.3; mouseup 3` ist sicherer.
- Kamera in einer Reihe mit einer Blockreihe (gleiche z wie ein Baumeister-Strang) zeigt nur den ersten Block: von der
  Seite schauen.
- Schnelle Bildserien (Todesanimation, Funken): `for i in 1..16; do import -window root -crop 854x480+213+120 +repage f$i.png; done`
  ohne `sleep` (~10 Bilder/s), dann `montage … -tile 4x2 -geometry 420x236+2+2`.
- Trefferarten messen statt raten: Skript, das Leben vor und nach `damage <teil> 16 minecraft:generic` liest (RCON,
  `execute in <dim> run …`), z. B. Hydra-Kopf mit offenem/geschlossenem Maul (16 gegen 2). Unverwundbarkeitszeit beachten
  (`sleep 0.9` zwischen den Schlägen).
- Entities, die `/kill` nicht trifft (Lich mit Schild): `data merge entity @s {Health:0f}`. Mehrteil-Bosse beim Aufräumen
  nicht per `tp` in die Leere schicken (bleiben leben).
- Ein Server-Absturz beendet RCON stumm („Connection refused“): `run/server/crash-reports/` ansehen (Beispiel T13b:
  `StackOverflowError` in `LichBomb`). `./gradlew --stop` beendet auch den Client.

## Erfahrungen aus T14 (viele Mods in einem Lauf)

- Server (`run/server/server.properties` mit RCON, `level-type=hexxit\:legacy`) und Client (`--quickPlayMultiplayer localhost
  --username Dev`) laufen nebeneinander; Befehle per `tools/rcon.py` statt Chat-Tippen. Hilfsfunktionen im Scratchpad:
  `r` (rcon), `shot` (`import -crop 854x480+213+120`), `look x y z yaw pitch` (`tp Dev`), Pfade absolut (nach `cd` bricht ein relatives `tools/rcon.py`).
- Plattform bei y=199 aus `smooth_stone` (`fill` höchstens 32768 Blöcke), `forceload add` um die Szene, `gamemode spectator` für Ansichten.
- Ein Absturz des Clients zeigt sich als schwarzes Bild: `run/client/crash-reports/` ansehen. `Entity.move()` auf dem Client wirft
  `IllegalStateException` (Beispiel `FallingMeteor`); neu starten dauert mit warmem Gradle-Daemon nur ~2 Minuten.
- `Escape`-Zählung gerät leicht durcheinander (Pausenmenü statt Schließen): vor Klicks Screenshot, `key Escape` nur bei offenem Bildschirm.
- Mod-Konfiguration zur Laufzeit ändern (Infernal Mobs `entitiesAlwaysInfernal` in `run/server/config/*.toml`) wird ohne Neustart übernommen.
- Items mit Zustandsmodell (Reliquary-Pistole: `minecraft:damaged`, Tönung aus Custom Model Data) per
  `item replace … with <id>[minecraft:damage=3,minecraft:custom_model_data={colors:[…]}]` erzeugen, sonst zeigt `give` den Ruhezustand.
- JEI-Treffer in einer Kreativ-Ansicht liegen hinter dem „Move with W,A,S,D“-Hinweis: erster Treffer bei 893,243 (E-Inventar, Suchfeld 945,567),
  Info-Reiter nach dem Öffnen bei 516,192. Wirkungen (`effect clear Dev`) verdecken die Liste sonst.
- Schnell fliegende Dinge (Haken, Kugeln, Granaten) mit einer Bildserie ohne `sleep` aufnehmen und per `montage` ansehen.
- Tastenbelegungen stehen in `run/client/options.txt`; eine alte Belegung (SecretRooms: Ziffernblock 4) lässt die Vorgabetaste ins Leere laufen.

