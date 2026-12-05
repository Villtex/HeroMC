# Twilight Forest – offen und Abweichungen

Stand nach T13 (Client-Sichtprüfung, Abschnitt „T13“ unten). Die Reste (T13b) sind unten unter „T13b – Rest im Bild geprüft“ erledigt.

## Einhängepunkte

Erledigt (geprüft in T1): Strukturen in `TFPopulator.populate`, `TFFeature.structureEnabled`/Spawnlisten, Biom-Spawns, Fortschritte.

## Abweichungen

- Portalsuche am Ziel über den POI-Index statt Block für Block in 401 × 401 Spalten: findet nur Portale in Chunks, die
  es schon gibt (das Original erzeugte dabei 625 Chunks). Wahl wie im Original (unterste Portalzeile, nächster
  Abstand, nur y < 128).
- Funken über dem Diamanten: Partikel `effect` statt „spell“.
- Lichtwerte des Himmels (Sonnenwinkel 81°, Himmelslicht 13) nachgebildet, nicht verglichen.
- Himmel (TFSkyRenderer): keine Sonne, kein Mond, kein Morgenrot (`TFClient.sky`, Render-Zustand nach dem Extrahieren).
  Die Sterne drehen sich mit der **Spielzeit** statt der Weltzeit (die Dimension hat in 26.3 eine feste Zeit, ohne Uhr);
  `/time set` dreht sie deshalb nicht mit.
- Magisches Laub ohne die UV-Drehungen von `RenderBlockTFMagicLeaves` (Laub-Textur mit Tönung, Animation).
- `CommandTFLocate` („tflocate“, schrieb die Monsterliste der Spielerstelle auf die Konsole) ist jetzt
  `/twilightforest locate` (OP 2, `TFCommand`): Biom, Bauwerk der Stelle (`getNearestFeature`), nächster
  Bauwerks-Chunk mit Art und die Monsterliste der Stelle im Chat; `/twilightforest locate <art> [zellen]` sucht den
  nächsten Bauwerks-Chunk einer Art (Ringe aus Zellen von 16 × 16 Chunks, Standard 64). Geht aus jeder Dimension
  (x/z der Quelle im Zwielichtwald).
- Graskolorierung: Dunkler Wald und Sumpf (Farbtabelle bei Temperatur/Regen, `& 0xFEFEFE`, plus Tönung, halbiert) und
  Feuersumpf (feste Farben) stehen als `grass_color`/`foliage_color` in den Biomen (`tools/gen.py`, `COLORS`). Der
  Verzauberte Wald zog bei jedem Aufruf eine Zufallsfarbe; das gibt es in 26.3 nicht, er hat die Farbe der Tabelle.
- Boggard: im Original „[NYI]“, registriert (Mob-Id 201), aber ohne Ei, nirgends gespawnt und ohne Spawner-Eintrag.
  Er gehört nicht zum Spiel und ist nicht portiert, auch nicht als leere Registrierung: Welten von 1.5.2 lassen sich
  in 26.3 ohnehin nicht laden, eine alte Id braucht also niemand.
- Turm-Schneemann: gibt es in Twilight Forest 1.18.1 (der Version des Packs) nicht, erst in späteren Versionen.
  Nichts zu portieren.

## Prüfung

- Kern gegen Spiel: `tools/expect.sh 1234 twilight find 120` + `verify_blocks.py`: 0 Abweichungen.
- Kern gegen Original (T11): `tools/original_twilight.sh 540 -12 -12 28 12` (Hilfsmod im 1.5.2-Server erzeugt
  1025 Chunks von Dim 7), `compare_original.py .cache/original/hexxit/world 1234 twilight`: 612 Chunks, Biome
  156.672 von 156.672 gleich, Grundgestein 100 %, Geländehöhe 91 %; der Große Hohlhügel bei Chunk 0/0 mit allen 16
  Spawnern und 7 Truhen an derselben Stelle. Gefunden und behoben: Artifice, ChocoCraft (Gysahl), LegendGear
  (Sträucher) und WildCaves 3 (Höhlen) generierten im Port nur in Dim 0, im Original überall außer 1/−1.
  Bleibende Abweichung (6,4 % der Blöcke) wie in der Oberwelt (7,1 %): Forge 1.5.2 hielt die Generatoren in einem
  `HashSet`, ihre Reihenfolge wechselte je Start. CoFH-Erze, Marmor, Blumen liegen deshalb woanders (Mengen
  symmetrisch), und das Gelände, das die TF-Dekoration danach liest, ändert sich: Bäume und Hohlbäume mit
  Spinnen-Spawnern ziehen dann andere Zufallszahlen. Schleiminseln (nicht seed-fest) und Battle Towers (das Original
  teilte die Turmliste mit der Oberwelt) können nicht gleich liegen.
- Kern gegen Spiel nach T11: `expect.sh 1234 twilight find 120` + `verify_blocks.py`: 237.497 Blöcke, 640
  Biom-Proben, 106 Spawner/Truhen gleich; ein WildCaves-Schädel, den Höhlenwasser im Spiel wegspült.
- Himmel, Nebel, Sterne, Helligkeit, Portal, Wasser- und Grasfarben: im Bild geprüft (T13).

## Teil 24b – Dekoration (Kern)

- `gen/TFDecorator` (TFBiomeDecorator + Dunkelwald), Werte je Biom in `gen/TFBiomes` (Konstruktoren der TFBiome*,
  `getRandomWorldGenForTrees/Grass`, was `decorate()` danach anhängt). Bäume in `gen/TFTrees`, kleine Bauten
  (ruinList) in `gen/TFRuins`, Wurzeln/Beeren/Myzel/Feuerdüsen/Pinguine/Pflanzen in `gen/TFPlants`, Truhen in
  `gen/TFTreasure` (nur Tabellen 9 Keller und 14 Baumversteck; die übrigen 14 Tabellen mit 24d/24e).
- Die nächste Bauwerks-Art (`TFFeature.getNearestFeature`) legt `TFPopulator` in `world.chunkState` ab
  (`TFDecorator.NEAR_FEATURE`), Dekorator und Feuersumpf lesen sie dort.
- Mobs der Dekoration (Pinguine im Gletscher, Raben am Monolithen): Zufallszahlen werden gezogen, gespawnt wird erst
  mit 24c (`gen/TFMobs.spawn`). Spawner der Blätterverliese („TwilightForest.Swarm Spider“) und Hexenhütten
  („TwilightForest.Skeleton Druid“) zeigen bis 24c auf Höhlenspinne/Skelett (`OldGameIds.registerEntity`).
- Abweichungen, die das Original selbst hat und die bleiben: `TFGenFallenSmallLog` setzt wegen fehlender `break`
  immer Tropenholz (17:3); `TFTreasure` Typ 3 trägt `add(sapling, 1, 4)` als Gewicht 4 statt Metadaten 4 ein.
- `worldgen152` erweitert: `OldBlockInfo.registerAdded` (onBlockAdded von Mod-Blöcken: Kleintiere suchen sich eine
  Seite oder fallen ab), `registerLeaves(id, opaque, normal, lightOpacity)`, `OldTreeGens.BigTree(log, leaves, meta,
  replaceable)` für die große Regenbogeneiche.
- Setzlinge: `TFSaplings` lässt die Generatoren über `OldLiveGen` wachsen (Reichweiten gemessen).

## Teil 24b – Spielseite

Blöcke, Items, Block-Entities, Renderer, Daten (`tools/gen.py`) und alte Ids (`TFBlocks.registerOldBlocks`) sind da.
Offen bzw. vereinfacht:

### Einhängepunkte für andere Teile

Erledigt (geprüft in T1): `TFBlocks.GROWER`, `TowerWoodBlock.TERMITE`, `MazestoneBlock.SPARED`, Erzmagnet, Amulette.

### Abweichungen

- Kritter mit Metadaten 0 (von der Generierung gesetzt): statt `onBlockAdded` sucht `updateShape` eine Stütze
  (Reihenfolge x-1, x+1, z-1, z+1, unten, oben), das läuft über `OldBlockStates.registerConnecting`. Folge: Steht
  die Stütze eines Kritters im Spiel nicht mehr, hängt er sich an eine andere Stütze, falls es eine gibt, statt
  abzufallen. Metadaten 0 gelten bis dahin als „auf dem Boden“.
- Zikadengesang und die kleinen Glühwürmchen laufen nur auf dem Client (das Original spielte den Gesang über den
  Server ab); Glühen des Glühwürmchens mit `RenderTypes.eyes` (additiv) statt GL-Blending mit Alpha.
- Partikel: „hugesmoke“ → `LARGE_SMOKE`, „largeflame“ → `FLAME`, „leafrune“ → `ENCHANT`, „townaura“ → `MYCELIUM`.
- Feuerdüse: Das Original setzte „popping“ ohne Meldung an den Client (Flag 0); hier sehen Clients das Knacken.
- Baum der Verwandlung: Biome sind heute 4 × 4 × 4 Blöcke groß, es wird die ganze 4 × 4-Säule (alle Höhen) zum
  Verzauberten Wald, danach `resendBiomesForChunks` für den Chunk.
- Sortierbaum: Gruppierung über die Kreativ-Tabs von 26.3 (erster Kategorie-Tab, der das Item zeigt; Aufbau einmal
  über `CreativeModeTabs.tryRebuildTabContents`), Items ohne Tab nach Mod-Namespace; gleiche Items: gleiche
  Komponenten statt id+damage. Nur einfache Truhen (`Blocks.CHEST`), wie `Block.chest` im Original.
- Erzmagnet: „Erz“ = `#c:ores` (ohne Kohle), Lebenswurzelblock, oder Block-Id mit dem Wort „ore“. Ersetzt werden nur
  Erde, Gras, Kies, Stein (bzw. Netherrack), kein Tiefenschiefer.
- Magische Kerne: Metadaten 4/8 (liegend, aktiv) werden wie stehend aktiv gezeigt; Rechtsklick schaltet immer um
  (das Original nur bei 0 und 12). Von der Generierung gesetzte Kerne bekommen ihren ersten Tick über einen
  Zufallstick.
- Rinden-Blöcke (`*_wood`, Metadaten 12) lassen wie `BlockLog.damageDropped` den Stamm fallen.
- Nagastein: Kopf (0..3) und Körper (4..15) sind zwei Blöcke mit Eigenschaft `meta` = alte Metadaten; Einpassen bei
  Platzieren und Nachbaränderung wie im Original (`determineOrientation` des Kolbens nachgebaut).
- Laub fällt mit der Distanz von Vanilla (7) statt im Umkreis 4 von 1.5.2; Schere gibt das Laub.

### Client-Prüfung (T13 erledigt, siehe Abschnitt „T13“)

- UV-Drehungen der Nagastein-Seiten (uvRotate 1 → 90°, 2 → 270°, 3 → 180°, Seitenzuordnung East=Nord-, West=Süd-,
  North=West-, South=Ost-Fläche angenommen).
- Magisches Laub: die UV-Drehungen von `RenderBlockTFMagicLeaves` (teils positionsabhängig) fehlen.
- Moosfleck und Kleefleck: feste Modelle (Teppich 1..15 bzw. Deckel auf 2/16) statt der zufälligen Einzüge und
  Moos-Büschel von `RenderBlockTFPlants`; die Umrissform rechnet die Einzüge wie das Original.
- Kritter-Modelle (Drehung je Seite, Gier, Mondwurm-Wellen), Glühwürmchen-Partikel (UV 20..30 × 0..10 der
  64 × 32-Textur), Farben aller getönten Blöcke, Animation der drei Laub-Texturen (16 Bilder à 2 Ticks).

## Teil 24c – Mobs

`TFEntities` (Typen, Attribute, Spawn-Regeln, Eier mit alter Id 7309:Mob-Id, Drop-Items, Sounds), Klassen in
`entity/` (Tiere in `entity/passive`, Geschosse in `entity/projectile`, Ziele in `entity/ai`), Modelle und Renderer in
`client/entity/` (Geometrie mit `tools/modelbase_to_layer.py`), Daten in `tools/gen_mobs.py` (Namen, Eier, Texturen,
Sounds, Loot, Biom-Spawnlisten), Spawn-Logik `world/TFSpawns` (getPossibleCreatures).

### Einhängepunkte für andere Teile

Erledigt (geprüft in T1): Bauwerks-Spawnlisten mit `spawnListIndexAt`, Diener/Ghast-Falle, Zerbröselhorn, Eisenholz-Werkzeuge,
Fortschritte, Minoshroom, treuer Zombie, Lich-Diener. Boggard und Turm-Schneemann: siehe „Abweichungen“ oben (T11).

### Abweichungen

- KI auf heutigen Goals; Geschwindigkeiten als Faktor der 1.5.2-moveSpeed. Nahkampf rechnet 1.5.2 (`TFMonster`:
  getAttackStrength = 2 + Waffe von 1.5.2, außer wo ein Mob ihn festlegt), Rüstung nach heutiger Formel.
- Spinnen (Schwarm, Hecke, König, Brütling): Ziele statt der alten Aktions-KI (Sprung + Biss), jagen in jedem Licht.
- Wölfe: heutige Wolf-Klasse, dauerhaft wütend (Zorn-Ende nie erreicht), nicht zähmbar; Nebelwolf blendet nur im
  Dunkeln (Helligkeit < 0,1 nach 1.5.2-Tabelle).
- Kettengoblin: Kettenblock und Glieder sind keine Entities, nur gezeichnet; der Treffer prüft die 0,75er-Box am Block.
- Klemmkäfer: trägt die Beute als Passagier 0,9 vor sich (heutiges Reiten, Absteigen mit Schleichen möglich).
- Sumpf/Dunkelwald geben ihre Monster 1 von 20 Mal frei; die Freigabe gilt für den Rest des Ticks im selben Chunk
  (heute fragt der Spawner die Liste mehrmals ab).
- Schaf-Fell des Bighorns: heutige Farben (`DyeColor`), Fell-Textur des heutigen Schafs.
- Ruhm/Erfolge und Despawn-Zeiten der alten `entityAge`-Zähler: nachgebildet, wo einfach (Turm-Ghast altert außerhalb
  des Turms schneller).

### Client-Prüfung (T13 erledigt, siehe Abschnitt „T13“)

- Alle Modelle (Geometrie per Werkzeug, Animationen von Hand), besonders Fragewidder-Bänder/-Linien, Mückenschwarm
  (halbe Größe über Teil-Skalierung), Todesbuch, Schleimkäfer-Würfel (durchscheinend), Nebelwolf (Transparenz),
  Geist (zweite Textur additiv statt mit Alpha 0,5), Glühwürmchen (Billboard, additiv), Jungtier-Köpfe.
- Turm und Festung (Subagent, nur kompiliert): Turm-Ghast fest 4,5-fach (der Client kannte den attackCounter nie);
  Kettenblock/-glieder mit dem Licht des Goblins, Kettenwinkel zwischen den Ticks geschätzt; Speerarm des oberen Ritters
  mit dem 1.5.2-Fehler (Modell-Skalierung statt partialTick); Termite mit dem heutigen Silberfischchen-Modell.
- `OldBiped`: der Hut ist in 26.3 ein Kind des Kopfes (HumanoidModel sucht ihn dort); alle Zweibeiner prüfen.


## Teil 24d – Strukturen A

Kern in `gen/structure` (Klassen mit den Namen des Originals, per Skript aus den Quellen übersetzt, Block-Konstanten als
alte IDs): `MapGenTFMajorFeature` (Starts je `OldWorld` über `worldState`, Reichweite 8 Chunks), `StructureTFMajorFeatureStart`,
`StructureTFComponent`, Hohle Hügel, Heckenlabyrinth, Naga-Hof, Quest-Hain, Lich-Turm (`ComponentTFTower*`), Labyrinth
(`ComponentTFMaze*`, `TFMaze`, `ComponentTFMinotaurMaze`). Truhen: alle 16 Tabellen in `gen/TFTreasure`, Zufallsverzauberung
`gen/OldEnchanting`. Bilder: `worldgen152` `OldPainting` (Kopie der Rechnung aus `betterdungeons.gen.BDPainting`).
Einhängepunkt: `TFPopulator.populate` ruft `generateStructuresInChunk` als Erstes; `TFWorld.spawnListIndexAt` für `TFSpawns`.

### Einhängepunkte für andere Teile

Erledigt (geprüft in T1): `makeFirstComponent` (Hydra-Höhle, Dunkler Turm mit y-1, Ritter-Festung), Boss-Spawner, Minoshroom
(`TFBosses`, kein Ausschluss mehr in `tools/java/Expect.java`).

### Abweichungen

- Hohle Bäume (`MapGenTFHollowTree`, `ComponentTFHollowTree*`, `ComponentTFLeafSphere`) nicht portiert: im Original toter
  Code (`canSpawnStructureAtCoords` immer false, nirgends benutzt). Die hohlen Bäume der Dekoration sind seit 24b da.
- Überlappende Starts werden nach Chunk x, dann z gebaut (im Original Reihenfolge einer HashMap).
- Zufallsverzauberung nur mit den Vanilla-Verzauberungen von 1.5.2 (im Original standen auch die der anderen Mods des
  Packs in der Liste, etwa Feurige Aura 206).
- Pflanzkübel im Lich-Turm: `growTree`/`fertilizeMushroom` liefen mit `world.rand` (nicht seed-fest); hier ein Zufall aus
  Seed und Position.
- Bilder und Fackeln im Lich-Turm: `getRandomWallSpot` ohne Treffer warf im Original eine NullPointerException (beim
  Hauptturm nie, er liegt in einem Population-Feld); hier wird der Platz übersprungen. Kollisionsboxen der Treppen ohne
  Eckformen, Zäune immer volle 1,5 hoch (`OldPainting`).
- `nullifySkyLight`/`updateAllLightTypes`: der Kern hat keine Lichtwerte (nur Licht und Mob-Spawns betroffen).


## Teil 24e – Strukturen B

Kern in `gen/structure`: Dunkler Turm (`ComponentTFDarkTower*`, `StructureDecoratorDarkTower`, `EnumDarkTowerDoor`),
Ritter-Festung (`ComponentTFStronghold*`, `StructureTFStronghold*`, `TFStrongholdPieces`, `TFStrongholdPieceWeight`,
`StructureTFDecoratorStronghold`), `ComponentTFHydraLair`. Spielseite in `TFTower` und `block/Tower*`, `block/*BlockEntity`
(Baumeister, Rückbauer, Ghast-Falle, Reaktor). Daten in `tools/gen.py` (Abschnitt Teil 24e).

### Einhängepunkte für andere Teile

Erledigt (geprüft in T1): Ur-Ghast-Falle, Karminit-Rezepte, Fortschritte.

### Abweichungen

- `TFStrongholdPieces`: Gewichte und `lastPieceMade` waren statisch (das erste Teil einer Festung hing von der zuvor
  gebauten ab, und Threads teilten sie); hier gehören sie zu einer Festung.
- `MaxNearbyEntities` der Mini-Ghast-Spawner = Schwierigkeit beim Erzeugen; hier fest 1 (leicht, Vorgabe von 1.5.2).
- Bäume in Festung und Turm und der Platz des Schlüssels in der Truhe: `world.rand` → Zufall aus Seed und Position.
- `MapGenTFMajorFeature.REACH` 10 statt 8 (die unteren Festungsteile reichen bis 112 Blöcke vom Eingang).
- Spiel: ein Block je Metadaten (BE kommt und geht mit dem Block). Partikel „ghasttrap“ → `portal` (lila statt rot),
  „hugesmoke“ → `LARGE_SMOKE`; die Fallen-Sounds starten nur bei Tick 1/30/80 (1.5.2 rief sie jeden Tick auf).
  Reaktortrümmer: feste Kombination aus Grundgestein/Netherrack/Obsidian/Portal statt Zufall je Fläche und Bild,
  volle Hitbox statt Zufallsgrenzen. Bau-, Rückbau- und Fallenzustand wird nicht gespeichert (wie 1.5.2).
- Rückbauer vergleicht wie 1.5.2 nur den Block (nicht die Zustände); die Bedingung „replaceBlockID == 4“ des Originals
  (Bruchstein statt Metadaten 4) ist beibehalten.

### Client-Prüfung (T13, Rest → T13b)

- Modelle und Durchsichtigkeit der Turmblöcke, Ghast-Fallen-Deckel, Funken (`sparkle`), Partikel der Falle und des
  Rückbauers; Bilderrahmen in der Turmschmiede; Karminit-Baumeister und Turmschlüssel mit einem Spieler.


## Teil 24f – Bosse und Ausrüstung

Items in `TFItems` (Werkzeuge, Rüstungen, Essen, Materialien, Sonder-Items in `item/`), Bosse in `TFBosses` (+ `TFHydra`),
Entwerkbank in `TFUncrafting` (`block/UncraftingMenu`, `client/gui/UncraftingScreen`, `compat/TwilightForestJeiPlugin`),
Amulette in `TFEventListener`, Feurige Aura in `TFEnchantment`, Daten in `tools/gen_items.py` (und `gen_hydra.py`).

### Abweichungen

- Verzauberte Rezepte (addEnchantedRecipe): Ergebnis mit Verzauberungs-Komponente; die Werkzeuge/Rüstungen im Kreativ-Tab
  wie getSubItems verzaubert (Feuerschwert dort Feueraspekt I, aus dem Rezept II wie im Original).
- Stahlblatt-Rüstung hat wie im Original die Werte von Eisenholz (ARMOR_STEELEAF ist toter Code).
- Zepter brechen nicht (Schaden bleibt beim Maximum, nachladbar); Horn, Fächer, Magnet, Mondwurm-Königin zerbrechen bei
  Schaden = Maximum (1.5.2: Maximum + 1).
- Feuer-Spitzhacke: ersetzt die Drops des Blocks (BlockDropsEvent) statt sie zu unterdrücken und neu zu erzeugen.
- Lebensentzug: Ziel wie im Original durch Wände (nur Entities, keine Blöcke im Weg geprüft).
- Verwandlungspulver: wirkt vor der eigenen Interaktion des Ziels (sonst würde der Dorfbewohner handeln).
- Amulett des Lebens: prüft den Schaden nach Rüstung/Resistenz (LivingDamageEvent.Pre) statt der 1.5.2-Nachrechnung;
  Amulett der Bewahrung III behält auch die Nebenhand.
- Lich: die Partikelspuren der KI (Teleport, Diener, Mob-Platzen) sieht man hier; in 1.5.2 liefen sie nur auf dem Server
  (unsichtbar). Goldene Beute: 2..4 Würfe (der Plünderungs-Bonus des Originals fehlt), Verzauberung Stufe 10..39.
- Naga: Körpersegmente sind Part-Entities (in 1.5.2 eigene, nicht gespeicherte Entities beider Seiten); ihre eigene
  Bewegung (moveEntity vor dem Kopf) entfällt, sie stehen danach ohnehin an der vom Kopf gesetzten Stelle.
- Ur-Ghast: Feuerbälle sind Vanilla-Feuerbälle mit eigenem Treffer (16 Schaden, Explosion 1 mit Feuer); Tränen als
  fallende Item-Partikel statt EntityTFBossTearFX; Wetter über `setWeatherParameters` der Oberwelt wie im Original.
- Trophäen: ein stehender und ein Wandblock je Boss (wie Köpfe heute); Drehung nach heutiger Schädel-Logik.
- Entwerkbank: Rezeptsuche nur auf dem Server; Kosten und kaputte Teile als Container-Daten. Erstes passendes
  geformtes Rezept in der Reihenfolge des Rezept-Managers (1.5.2: Reihenfolge der Rezeptliste). Kopiert nur Name und
  Reparaturkosten (1.5.2 das ganze NBT). Beim Neu-Herstellen wird die Eingabe wie im Original 9 × verringert.
- Fortschritte: „Portal“ auch bei der Ankunft (BlockTFPortal vergab beide), Karten über „Rezept hergestellt“ oder
  „Karte im Inventar“, Jäger über ein Entity-Tag `#twilightforest:hunter_prey`.

### Client-Prüfung (T13, Rest → T13b)

- Rüstungstexturen, Item-Modelle (Magnet/Mondwurm-Königin wechseln beim Benutzen), Modelle und Renderer von Naga
  (Kopf doppelt groß, Segmente), Lich (Kragen, Umhang, Schildgürtel, Klone grau-durchsichtig), Diener (grün),
  Minoshroom (Kuh-Körper, Pilze), Ur-Ghast (12,5-fach), Trophäen, Amulett-Effekt, treuer Zombie (grün), Entwerkbank-GUI.

### Hydra


Stand: Entities, Client, Daten fertig und übersetzt; **nichts davon im Spiel geprüft** (kein Server-/Client-Lauf),
alles nur durch Lesen des Codes gegen 1.5.2 abgeglichen.

#### Aufbau

- `entity/boss/hydra/Hydra` (EntityTFHydra, `Mob` + `Enemy`), `HydraHeadContainer` (Zustandsmaschine der Köpfe),
  `HydraHead` (EntityTFHydraHead: echte Entity `twilightforest:hydra_head`, gespeichert, per Teilname „head0..6“ wieder
  gefunden), `HydraPart` (NeoForge-`PartEntity`: Körper, Schwanz und je Kopf 5 Halsglieder = 37 Teile),
  `HydraMortar` (`twilightforest:hydra_mortar`, eigener Flug wie EntityThrowable von 1.5.2).
- Client: `client/entity/hydra/*` – Körper-Renderer, Kopf-Renderer zeichnet wie RenderTFHydraHead auch die fünf Hälse,
  Mörser-Renderer, eigenes Partikel `twilightforest:large_flame` (EntityTFLargeFlameFX, Flammenatem).
- Registrierung nur in `TFHydra` (Entities, Ei, 5 Sounds, Partikel, Attribute), Daten in `tools/gen_hydra.py`
  (schreibt `sounds.json` nach gen_mobs.py noch einmal mit den Hydra-Sounds).

#### Einzuhängen

Erledigt (geprüft in T1): `TAB_ITEMS`, `registerOld`, `setHomeTo`, `hydra_trophy`, Fortschritt „Jäger“.

#### Bewusste Abweichungen von 1.5.2

- Brüllen beim Nachwachsen (Zustand 16): 1.5.2 startete den Sound jeden Tick 50-mal neu (`didRoar` wurde nie gesetzt),
  hier einmal je Brüllen.
- XP (511): 1.5.2 fragte bei deathTime 200 `recentlyHit` ab, das 100 Ticks nach dem letzten Treffer abgelaufen war –
  die Hydra gab nie XP. Hier gibt es sie bei deathTime 200, wenn ein Spieler sie getötet hat.
- Beute: 1.5.2 warf `rand(3 + looting) + 5`-mal **Stapel zu 5** Hydra-Koteletts (dropItem(id, 5)). Umgesetzt als
  5–7 Würfe zu 5 Stück plus 0..5 Stück je Looting-Stufe (gleicher Mittelwert, nicht in Fünferschritten).
- Körper/Schwanz schieben nur Nicht-Spieler weg: in 1.5.2 kam addVelocity auf dem Server nie beim Spieler an
  (kein Geschwindigkeitspaket ohne Treffer). Die 16×12-Box der Hydra selbst schiebt nichts (`pushEntities` leer).
- Blöcke zerstören: zusätzlich zu Obsidian/Endstein/Grundgestein bleiben alle unzerstörbaren Blöcke (Härte < 0) stehen;
  Spielregel mobGriefing wird wie in 1.5.2 nicht gefragt. „Fester Boden“ (Material.isSolid) = `BlockState.isSolid()`.
- Mörser-Explosion mit `ExplosionInteraction.MOB` (beachtet mobGriefing; 1.5.2 zerstörte immer).
- Schaden: 1.5.2 rechnete in ganzen Zahlen; hier wird der float-Schaden erst gerundet, dann /8 gerundet (Panzer).
  Schwache Treffer (< 4) machen dadurch wie früher 0 Schaden.
- `/kill` wirkt auf Hydra und Köpfe (sonst wäre die Hydra unverwundbar gegen Befehle); ein Kopf stirbt dabei allein.
- Die Beine (EntityDragonPart „leg“) wurden in 1.5.2 nie platziert (lagen bei 0,0,0) und sind weggelassen.
- Halsglieder: kein eigener Schatten (1.5.2 zeichnete unter jedem Glied einen); Gieren der Glieder interpoliert
  (1.5.2 hinkte einen Tick hinterher, ohne Interpolation).
- Größe der Köpfe (4×4 aktiv, sonst 1×1) aus dem synchronisierten Kopfzustand statt aus dem (auf dem Client nie
  aktualisierten) Container-Zustand.
- Sounds der Köpfe (Feueratem, Brüllen, Warnung) nur vom Server (1.5.2 spielte sie zusätzlich lokal auf dem Client).
- Mörser-Aufblitzen: Weiß-Overlay wie beim TNT statt zweitem untexturiertem, additiv geblendetem Durchgang.
- Boss-Leiste über `ServerBossEvent` (rosa, wie die alte BossStatus-Leiste), sichtbar für alle, die die Hydra verfolgen
  (1.5.2: nur solange sie gezeichnet wurde).
- Gegner-Suche wie 1.5.2 mit nächstem Spieler in 48 (auch Kreativ); Nebenziele: alle LivingEntity in 20 außer
  Zuschauern, Hydra und Köpfen.

#### Im Client zu prüfen (T13: Modelle, Rot beim Tod, Flammen, Treffer geprüft; Rest → T13b)

- Modelle (Körper, Kopf mit Kiefer/Krause, Hals, Mörser): Lage, Drehrichtung von Kopf-Gieren/-Nicken, Kiefer öffnet
  nach unten, Hälse verbinden Körper und Kopf ohne Lücken, Halsglieder drehen in die richtige Richtung.
- Sterbender Kopf kippt 90° zur Seite und verschwindet nach 20 Ticks, Explosionen wandern den Hals entlang.
- Rotes Aufleuchten beim Treffer (Körper, Köpfe, Hälse) und 200 Ticks lang beim Tod der Hydra.
- Flammenatem (Partikel `large_flame`, 5-fach groß), Mörser schwillt/blinkt und brennt, Boss-Leiste.
- Treffen der Teile mit Nahkampf und Pfeilen (PartEntity-IDs: Server vergibt sie fortlaufend nach der Hydra,
  der Client setzt id + 1 … id + 37 – wie beim Enderdrachen).

#### Ohne Spieler zu prüfen (Server)

Geprüft in T11 (Testserver, RCON):
- `/summon twilightforest:hydra` → 7 Köpfe `hydra_head` (head0–head6), `NumHeads` 3, `SpawnHeads` danach 0. Nach
  Neustart weiter genau 7 Köpfe, `NumHeads` und Leben erhalten, Köpfe an der Hydra, Schaden wirkt weiter.
- Kopf head0 mit 1000 Schaden (geschlossenes Maul: 1000 / 8 = 125 > 120): Hydra 360 → 235, aktive Köpfe 3 → 2,
  nach dem Sterben wächst er nach und ein zweiter kommt dazu (2 → 3 → 4).
- `loot spawn … kill @e[type=twilightforest:hydra,limit=1]`: Hydra-Koteletts, Feuerblut, Hydra-Trophäe.

### Karten


Klassen: `TFMaps` (Register, Biomfarben, Kartendaten mit genauer Mitte), `item/TFFilledMapItem`, `MagicMapItem`,
`MazeMapItem`, `EmptyMagicMapItem`, `EmptyMazeMapItem`, Client `client/TFMapsClient`. Daten in `tools/gen_items.py`.

#### Bewusste Abweichungen

- **Speicher:** Kartendaten liegen in Vanilla-`MapItemSavedData` (`map_<n>`, Komponente `minecraft:map_id`), nicht in
  eigenen `magicmap_<n>`/`mazemap_<n>`. Alle Karten teilen sich also einen Zähler mit Vanilla-Karten.
- **Mitte:** wie 1.5.2 (Zauberkarte: auf 2048 gerundet, Labyrinthkarte: auf 128 gerundet + 10). Die Daten werden
  über den Codec angelegt, weil `createFresh` die Mitte auf sein eigenes Raster schieben würde.
- **Zauberkarte erkennen:** Die Pixel enthalten Biom-ID + 1 statt Kartenfarbe. Der Client erkennt eine Zauberkarte an
  der unsichtbaren Dekoration `twilightforest:magic_map` (auch auf dem Stapel in `minecraft:map_decorations`, damit
  sie im Rahmen nach einem Neustart da ist) und malt eine eigene Textur (Render-State-Modifier von NeoForge).
- **Biomfarben:** 1.5.2-Farben der TF-Biome (TFBiomeBase) und der Vanilla-Biome 0–22 (BiomeGenBase). Außerhalb des
  Zwielichtwalds wird das Biom über seinen worldgen152-Schlüssel (oder ein paar Vanilla-Schlüssel) auf die alte ID
  abgebildet; Biome anderer Mods ohne bekannte Farbe sind grau, Biome ganz ohne alte ID bleiben leer. Außerhalb
  des Zwielichtwalds wird je 4 × 4-Zelle in Meereshöhe gezählt (Biome von heute sind 3D, keine Spalten).
- **Bauwerks-Symbole:** Dekorationstypen `twilightforest:feature/<name>` (je TFFeature), gezeichnet von
  `TFMapsClient` aus `textures/gui/mapicons.png` (wie TFMagicMapRenderer). Sie stehen auch auf dem Stapel, damit sie
  einen Neustart überleben und im Rahmen erscheinen (1.5.2 zeigte im Rahmen die Vanilla-Darstellung ohne Symbole).
  Ein Symbol am äußersten Rand (relativ −64) sitzt dort, wo 1.5.2 es hatte; `checkExistingFeatures` entfällt
  (konnte nie etwas ändern, `generateFeatureFor` liefert nie „nichts“).
- **Höhenschicht der Labyrinthkarte** (`TFMazeMapData.yCenter`) ist die Komponente `twilightforest:maze_map_y` am
  Stapel; Kopien durch Klonen behalten sie.
- **Erzfarben:** Erze über die `c:ores/*`-Tags (Tiefenschiefer-Erze zählen wie normale); „Name enthält ore“ wird zu
  `c:ores` oder Registry-Name `*_ore`/`ore*` (Netherquarz-Erz wird dadurch rot).
- **Stapelgröße:** Gefüllte Karten stapeln bis 64 wie Vanilla (1.5.2: 1), weil das Klonen (Vanilla-Rezepttyp
  `crafting_transmute` mit bis zu 8 leeren Karten) sonst Stapel über dem Maximum erzeugen würde.
- **Klonen** ist das Daten-Rezept `<karte>_cloning` (`crafting_transmute`), kein eigener Rezepttyp.
- **Spieler-Symbol** außerhalb der Höhenschicht: nur wenn der Spieler auf der Karte steht, wird es zum weißen Punkt;
  außerhalb der Karte bleibt die Vanilla-Verfolgung.
- Leere Karten werden wie in 1.5.2 auch im Kreativmodus verbraucht; Fortschritt „done“ der drei Karten-Fortschritte
  wird beim Benutzen vergeben (zusätzlich: Rezept hergestellt oder Karte im Inventar).
- In der Hand: auch die Nebenhand zeichnet (wie Vanilla-Karten heute).

#### Im Client prüfen (T13 erledigt)

- Zauberkarte in der Hand und im Rahmen: Biomfarben, Schachbrett der leeren Pixel, Symbole (Lage, Größe, unter dem
  Spieler-Symbol), unsichtbare Markierung zeichnet nichts.
- Labyrinth-/Erzkarte: Farben der Schicht, Erze, weißer Punkt außerhalb der Schicht.
- Namen „Magische Karte #n“, Seltenheitsfarben.

#### Geprüft (Server, FakePlayer-Testbefehl, nicht eingecheckt)

- Leere Karten benutzen: Mitte, Maßstab, Höhe, Name „#n“; 32 Ticks in der Hand malen Biom-IDs + 1 (TF und
  Oberwelt), Bauwerks-Symbole an den Rasterpunkten (z. B. Hügel bei 0,0, Labyrinth bei 0,32), Labyrinth- und Erzkarte
  Farben der Schicht. Crafter: alle vier Rezepte, Klonen behält Name/Höhe, falsche leere Karte klont nicht.

## T13 – Client-Sichtprüfung

Testserver (Hexxit Legacy) + Headless-Client, Szene auf einer Plattform bei 1000/150/1000 im Zwielichtwald.

**Behoben:**
- Glühwürmchen-Block, -Partikel und die Glühwürmchen im Glas zeigten die Fehltextur: `firefly-tiny.png` steht in
  `original-assets.txt` zweimal (Partikel und Entity), `ImportOriginalAssets` nahm nur das letzte Ziel. Der Importer
  schreibt jetzt alle Ziele einer Quelldatei (betraf auch eine Tinkers-1.4.3-Textur).
- Weißer Glüh-Umriss um Hydra-/Ur-Ghast-Trophäen, Mondwurm, Schleimkäfer-Würfel, Geist-Leuchten, Fragewidder-Linien:
  `submitModel(…, light, overlay, -1)` – das letzte Argument ist die Umrissfarbe. Block-Entities jetzt `0`, Layer
  `state.outlineColor`.
- Sonne (und Morgenrot) am Himmel: das Original zeichnete nur Himmelsfarbe und Sterne. `TFClient.sky`.

**Im Bild geprüft, in Ordnung:** Himmel/Nebel/Sterne/Helligkeit, Wolken; Portal (abgesenkt, Partikel); Wasserfarben
Sumpf (blassgrün) und Feuersumpf (rotbraun), Gras/Laub des Feuersumpfs; Nagastein (Gesichter aufrecht, je eine Seite);
magisches Laub, alle Laubfarben; Moos-/Kleefleck; Kritter (Glühwürmchen, Zikade, Mondwurm an Wand und Boden),
Glühwürmchenglas; Turmholz (Tönung), Turmgeräte, Ghast-Falle aktiv, Reaktor-Kernschmelze; alle Mobs außer Boggard (Hüte
von Redcap/Druide/Kobold, Fragewidder, Mückenschwarm, Todesbuch, Schleimkäfer, Nebelwolf, Turm-Ghast, Goblin mit Kette,
Ritter); Bosse Naga (Kopf, Segmente), Lich (Krone, Schildgürtel, Umhang), Minoshroom, Ur-Ghast, Hydra (Hälse, Köpfe,
Flammen, rotes Aufleuchten beim Tod); Boss-Leisten; Trophäen (Boden und Wand); alle Item-Modelle; vier Rüstungssätze am
Ständer; Entwerkbank-GUI (Rezept, XP-Kosten); Zauber-, Labyrinth- und Erzkarte in der Hand und im Rahmen (Biomfarben,
Bauwerks-Symbole, Schicht).
- Nahkampf-Treffer am Hydra-Körper kommen an (360 → 359, Panzer /8). Mit `NoAI:1b` stehen die Teile serverseitig still
  und sind nicht treffbar (kein Fehler, nur beim Testen beachten).
- Lich-Diener und treuer Zombie ohne Stärke brennen im Zwielichtwald (Himmelslicht 13 = Tag, wie 1.5.2).
- Magisches Laub ohne Stamm zerfällt (normale Blatt-Logik); zum Ansehen `[persistent=true]`.

### T13b – Rest im Bild geprüft

Headless-Client, Testplattform bei 1100..1140 / y200 im Zwielichtwald, Spieler `Dev` mit Resistenz/Feuerresistenz.

**Behoben:**
- Lich-Bombe: Server stürzte mit `StackOverflowError` ab, sobald eine Bombe explodierte. Die Explosion nennt die Bombe als
  Quelle und trifft sie selbst, `hurtServer` rief wieder `explode` auf. Jetzt wird die Bombe zuerst entfernt und
  `explode`/`hurtServer` kehren bei einer entfernten Bombe zurück (`LichBomb`). Mit Gegenprobe (`damage … by Dev` auf eine
  Bombe) ohne Absturz.

**Im Bild geprüft, in Ordnung:**
- Lich im Kampf (Spieler im Überlebensmodus, Kreativ zieht die KI nicht an): Klone (nackter Zweibeiner ohne Kragen und
  Umhang, grau), echter Lich mit Schildgürtel, Diener (grün), Bolzen, Feuer; eine Boss-Leiste (Klone zeigen keine).
- Amulett des Lebens (goldene Teile kreisen um den Spieler, Lichtstrahlen); Amulett der Bewahrung III (Server-Log, Inventar
  samt Hotbar nach dem Respawn zurück, Amulett verbraucht).
- Erzmagnet (Halten > 10 Ticks, Ader wandert zum ersten Stein, Symbol wechselt beim Halten); Mondwurm-Königin (schießt
  Mondwurm, Symbol wechselt zwischen zwei Modellen).
- Hydra im Kampf: sieben Köpfe, Flammenatem, Mörser fliegen; sterbende Köpfe werden rot, kippen zur Seite und lösen sich in
  Rauch auf, Explosionswolken am Hals; Kopf-Treffer: 16 Schaden = 2 bei geschlossenem, 16 bei offenem Maul (Messung
  über die Hydra-Leben, 70 Proben); Pfeile auf Körper/Hals treffen (1 Schaden je Pfeil); Mörser brennt, blitzt weiß, explodiert.
- Karminit-Baumeister (Redstone daneben, Spieler schaut in eine Richtung: Reihe aus durchsichtigen Baublöcken wächst in
  10-Tick-Schritten, verschwindet wieder, Baumeister läuft ab), Turmschlüssel (Schloss-Vanishing-Block wird grün),
  Vanishing-/Reappearing-Block (Spur), Funken (rote Partikel auf den Flächen), Bilderrahmen auf Turmholz
  (Karminit, Schlüssel, Diamant).
- `/kill` trifft den Lich nicht (Schild wie 1.5.2, kein Fehler); zum Entfernen im Test `data merge entity @s {Health:0f}`.

**Nur im Code geprüft:** Mörser-Anschwellen in den letzten 10 Ticks (Weißblitz war im Bild, die Größe nicht messbar);
Amulett der Bewahrung I/II (gleiche Logik wie III); Hover-Tooltips.
