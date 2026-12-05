# Client-Prüfliste für den Nutzer (Teil 23)

Was sich im Cloud-Container nicht prüfen lässt: alles, was eine echte Maus, Tastatur, Ton oder ein Spielgefühl
braucht. Die Darstellung (Modelle, Bildschirme, HUD, JEI) ist in den Teilen 22 und T12–T14 schon auf Screenshots
geprüft. Diese Liste ist zum Abhaken beim ersten Spielen gedacht. Fehler bitte mit Mod, Schritt und, wenn möglich,
`logs/latest.log` melden.

**Installation:** ein Paket aus `build/modpack/` (`python3 tools/make_pack.py`) importieren, siehe `LIESMICH.txt`.
Java 25, 6 GB Speicher.

## 1. Start und Welt

- [ ] Spiel startet ohne Absturz, Titelbildschirm, Mod-Liste zeigt alle Hexxit-Mods.
- [ ] Neue Welt „Hexxit Integrated“ (Standard) und eine zweite „Hexxit Legacy (1.5.2)“ anlegen, beide laden.
- [ ] Legacy: Gelände sieht aus wie Hexxit 1.5.2 (EBXL-Biome, Battle Towers, Ruinen, Dungeons in der Nähe).
- [ ] Musik und Geräusche: Mob-Geräusche der Mods (Project Zulu, Harken Scythe, Chocobos) sind zu hören.
- [ ] Mit Sodium flüssig; `F3` zeigt Sodium. Optional ohne Sodium (Jar aus `mods/` nehmen) zum Vergleich.
- [ ] Mehrspieler: Server-Paket installieren, beitreten, 10 Minuten spielen ohne Verbindungsabbruch.

## 2. Tasten und Bedienung

- [ ] Inventory Tweaks: Sortieren (Taste R / Mittelklick), automatisches Nachfüllen von Werkzeugen und Blöcken.
- [ ] Backpacks: Taste B öffnet den getragenen Rucksack.
- [ ] Damage Indicators: Taste `.` (Portrait verschieben), Portrait und Schadenszahlen beim Kampf.
- [ ] MapWriter: M (Vollbildkarte), N (Kartenmodus), Komma (Markergruppe), Bild auf/ab (Zoom), Marker setzen und löschen.
- [ ] Tinkers' Construct 3 (Integrated): Tasten Z (Helm) und I (Hose), Bogen spannen.
- [ ] Tinkers' Construct 1.4.3 (Legacy): Taste O öffnet das Rüstungs-Inventar mit den Tabs.
- [ ] Hexxit Gear: Set-Boni mit vollem Set (Tribal, Thief, Scale, Sage) wirken.
- [ ] Secret Rooms: Einweg-Taste, Geheimtür öffnen und schließen (geöffneter Zustand).
- [ ] Tooltips beim Darüberfahren (Rucksack-Inhalt bei BetterStorage, Tinkers-Werkzeugwerte, Reliquary).

## 3. Kampf und Ausrüstung

- [ ] 1.5.2-Nahkampf: keine Abklingzeit, Klicken schnell hintereinander trifft, Blocken mit dem Schwert (Rechtsklick).
- [ ] More Bows: alle Bögen schießen, Spannzeit fühlt sich richtig an.
- [ ] Asgard Shield: Blocken, Guard-Leiste, Riesenschwerter.
- [ ] Harken Scythe: Sensen sammeln Seelen, Altäre.
- [ ] LegendGear: Bumerang, Enterhaken, Bomben, Wirbelwindstiefel (Luftsteuerung), Sternenstrahl.
- [ ] Xeno's Reliquary: Pistole laden und schießen, Seren, Münze.
- [ ] Tinkers' Construct 1.4.3 (Legacy): Werkzeug bauen, Schmelzerei mit mehr als 3 Lagen scrollen.
- [ ] Infernal Mobs: seltener Mob mit Modifikatoren, HUD-Leiste, Beute.

## 4. Welt und Mobs

- [ ] ChocoCraft: Chocobo zähmen, reiten (auch springen/fliegen je Farbe), Taschen.
- [ ] Project Zulu: Reittiere, Boss (Mummy-Pharao in der Pyramide).
- [ ] Twilight Forest: Portal bauen, Bosse Naga, Lich, Hydra; Turm-Geräte im Dunklen Turm.
- [ ] Dimensional Doors: Tür setzen, Tasche betreten, Limbo und zurück.
- [ ] Falling Meteors: Meteor fallen sehen (Schild, Detektor-Nadel).
- [ ] Better Dungeons / Battle Towers: Dungeon oder Turm durchlaufen, Boss und Truhen.
- [ ] Soul Shards: Seelensplitter laden, Käfig spawnt Mobs.

## 5. Bauen und Maschinen

- [ ] BiblioCraft: Regale, Tische, Druckerei; Feinlage der Gegenstände auf Regalen und Tischen.
- [ ] BetterStorage: Kistenstapel, Schloss und Schlüssel, Rüstungsständer.
- [ ] Enchanting Plus: Tisch öffnen, Verzauberung wählen und bezahlen.
- [ ] qCraft: Quantenblöcke wechseln beim Hinsehen mit und ohne Brille.
- [ ] Chest Transporter: Kiste mit Inhalt aufheben und absetzen.
- [ ] Obsidian Pressure Plates, offLawn, Wild Caves 3, Natura, EBXL: Blöcke setzen, Pflanzen wachsen.
- [ ] JEI: Rezepte und Verwendungen für Items aller Mods, eigene Kategorien (Tinkers, Backpacks, Reliquary).

## 6. Anzeigen

- [ ] ArmorBar und BuffBar über der Hotbar, Back Tools zeigt Werkzeuge am Rücken (auch bei anderen Spielern).
- [ ] Custom LAN Ports: „Für LAN öffnen“ mit eigenem Port.
