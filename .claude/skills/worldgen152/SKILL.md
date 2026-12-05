---
name: worldgen152
description: "Beim Portieren der Weltgenerierung eines Hexxit-Mods benutzen: eigene Generatoren (IWorldGenerator), Erze, Bäume, Biome, Biom-Dekoratoren, Terrain-Events, Dungeon-Beute oder generierte Blöcke eines 1.5.2-Mods in mods/worldgen152 einhängen und mit tools/expect.sh und tools/verify_blocks.py prüfen."
---

# Weltgenerierung eines 1.5.2-Mods in worldgen152 einhängen

Die Welt wird nicht mit Features von heute erzeugt. `mods/worldgen152` rechnet sie in reinem Java so aus,
wie 1.5.2 es tat, und schreibt nur das Ergebnis in den Chunk. Ein Mod-Generator wird deshalb **als Java-Port
seines Originals in den Kern eingehängt**, nicht als `PlacedFeature` oder Biome Modifier.

## Aufbau

| Original | Hier (`hexxit.worldgen152.core.populate`) |
|---|---|
| `World` (was Generatoren davon brauchen) | `OldWorld` |
| `WorldGenerator` | `OldGen` |
| `ChunkProviderGenerate.populate` + `GameRegistry.generateWorld` | `OldPopulator` |
| `BiomeDecorator` | `OldDecorator` |
| `WorldGenMinable`, `WorldGenTrees`, ... | `OldOreGens`, `OldTreeGens`, `OldPlantGens`, `OldLakeGens`, `OldDungeonGen` |
| `ChestGenHooks`, `DungeonHooks` | `OldLoot` |
| `TerrainGen`-Events, `registerWorldGenerator` | `OldTerrainGen` |
| `Block`-Eigenschaften (Material, Lichtdurchlass) | `OldBlockInfo` |
| `MapGenStructure`, `StructureComponent`, `Component*` | `core.structure`: `OldStructures` und die Klassen mit den Namen des Originals |

Spielseite (`hexxit.worldgen152`): `OldBlockStates` (ID + Metadaten → Blockzustand), `OldGameIds` (alte Item-IDs,
Mob-Namen, Verzauberungen), `OldChunkWriter` (schreibt in den Chunk).

## Regel 1: Kern-Klassen ohne Spielklassen

Alles, was die Blöcke bestimmt, liegt in einer Klasse **ohne `net.minecraft`-Importe**, wie `EbxlBiomes` in
`mods/ebxl`. Nur so kann `tools/expect.sh` sie mit `javac` übersetzen und die Welt ohne Spiel vorhersagen.
Die Mod-Klasse ruft diese Registrierung im Konstruktor auf und meldet daneben die Blockzustände an.

Neuer Mod mit Weltgenerierung heißt deshalb auch: seine Kern-Klasse in `tools/expect.sh` (javac-Zeile) und den
`register()`-Aufruf in `tools/java/Expect.java` ergänzen. Sonst stimmt die Vorhersage nicht mit dem Server überein.

## Generator anmelden

```java
// IWorldGenerator: läuft nach der Vanilla-Population des Chunks. Erstes Argument: FML-ID des Originals (@Mod modid)
OldTerrainGen.registerWorldGenerator("WildCaves3", "wildcaves3:caves", (random, chunkX, chunkZ, world) -> {
    int x = chunkX * 16 + random.nextInt(16);   // Koordinaten und Zufallsaufrufe 1:1 aus dem Original
    new OldOreGens.Minable(BLOCK_ID, META, 8, 1).generate(world, random, x, y, z);
});

// TerrainGen-Events; false = Result.DENY (Vanilla-Schritt fällt aus und zieht keine Zufallszahlen)
OldTerrainGen.addListener("ExtrabiomesXL", new OldTerrainGen.Listener() {
    @Override public boolean generateOre(OldWorld w, Random r, int x, int z, OldTerrainGen.Ore type) { ... }
});
```

- Der zweite Parameter ist der Feature-Name für den Welttyp Integrated (Skill `integrated-263`); jeder neue
  Generator braucht dazu `worldgen/feature/` + `worldgen/placed_feature/` im Mod.
- **Reihenfolge = Ladereihenfolge der Mods im Original.** Alle Generatoren eines Chunks teilen sich *eine*
  Zufallsfolge (`fmlRandom`, einmal pro Chunk gesetzt). Ein Generator mehr oder in anderer Reihenfolge verschiebt
  alle folgenden. `OldTerrainGen` sortiert nach der FML-ID (`OldTerrainGen.LOAD_ORDER`, aus dem FML-Log), weil
  NeoForge die Mod-Konstruktoren parallel ausführt; innerhalb eines Mods zählt die Anmeldereihenfolge. Folge: Jeder
  neue Generator verschiebt die Funde der späteren Mods (Sonnenblumen-Chunks von offLawn lagen nach Hexxit Gear
  woanders). Kandidaten-Chunks deshalb erst suchen, wenn alle Generatoren des Teils drin sind.
- `new Random()` ohne Seed im Original (Wild Caves `Utils.weightedChoise`): nicht seed-fest. Ersatz: eine `Random`
  je Chunk aus Welt-Seed und Chunk (`WildCavesGen.choices`), getrennt von der gemeinsamen Folge; unter „Offen“ notieren.
- Eigene `Random`-Objekte des Originals (`new Random(seed)`, `world.rand`) genau nachbauen. `world.rand` war nicht
  seed-fest: dafür einen festen Ersatz wählen und im Plan unter „Offen“ notieren.
- `MathHelper.sin/cos` → `OldMath.sin/cos` (Tabelle), `floor_double` → `OldMath.floor`. `Math.sin` nur, wo das
  Original `Math.sin` benutzte.
- Generatoren dürfen keinen Zustand zwischen Chunks behalten. Kacheln werden in mehreren Threads gerechnet.
  Originale mit Zustand über Chunks: Mindestabstand zu schon gebauten Bauten (Battle Towers) → Raster mit einem
  Kandidaten-Chunk je Zelle aus dem Seed (`BTWorldGen.isCandidate`, Zellgröße so, dass die Dichte zur gemessenen
  Erfolgsquote passt); „die letzten N Bauten“/einmalige Vorlagen (Ruins) → nur innerhalb des Chunks. Unter „Offen“.

## Blöcke anmelden

Jeder Block, der in einem generierten Chunk vorkommen kann, braucht **zwei** Einträge mit der ID aus der
Pack-Konfiguration (`z-hexxit-configs`):

```java
OldBlockInfo.registerCube(id, OldBlockInfo.Material.ROCK);   // oder registerLog, registerLeaves, register(...)
OldBlockStates.register(id, () -> MY_BLOCK.get().defaultBlockState());      // alle Metadaten gleich
OldBlockStates.registerMeta(id, meta -> ...);                               // je Metadatenwert
```

Fehlt einer, bricht die Generierung mit einer Meldung ab, die die ID nennt. Laub bekommt seine Distanz zum Stamm
vom `OldChunkWriter`, wenn der Block ein `LeavesBlock` ist und mit `registerLeaves`/`registerLog` gemeldet wurde.
Terrain-Blöcke der Deckschicht müssen IDs unter 256 haben (Byte-Array des Originals).

Für `verify_blocks.py` die ID in `MODS` (oder `block()`, wenn Metadaten zählen) eintragen.

## Biome und Dekoratoren

```java
OldBiome biome = OldBiomes.register(new OldBiome(id, "Name", "modid:pfad")).height(..).climate(..).surface(..);
OldBiomes.addToOverworld(biome);                 // WorldType.addNewBiome, Reihenfolge wie im Original
biome.decorator.treesPerChunk = 7;               // Felder wie BiomeDecorator
biome.decorator = new MyDecorator();             // eigener Dekorator (Unterklasse von OldDecorator)
biome.trees = (world, random) -> ...;            // getRandomWorldGenForTrees
biome.grass = random -> ...;                     // getRandomWorldGenForGrass
biome.afterDecoration((b, world, random, x, z) -> ...);   // wie decorate() mit super-Aufruf zuerst
```

`world.bigTree()` liefert die große Eiche des aktuellen Chunks. Dekoratoren sind zwischen Threads geteilt:
keine Felder für laufende Daten, alles über Parameter.

## Truhen und Spawner

`world.setBlock(x, y, z, 54)` und danach `world.setTile(x, y, z, chest)`; Inhalt über `OldLoot.Category.fill`.
Neue Beute: `OldLoot.DUNGEON_CHEST.add("FmlId", new OldStack(itemId, damage, 1), min, max, weight)` (Einträge der
Mods folgen den Vanilla-Einträgen in Ladereihenfolge; die Reihenfolge entscheidet die gewichtete Ziehung) und die
Übersetzung in `OldGameIds.registerItem`. Schädel: `setBlock(x, y, z, 144, 1)` + `setTile(..., new OldTile.Skull(art,
drehung))`, `verify_blocks.py` prüft sie über die `K`-Zeilen. Dungeon-Mobs: `OldLoot.addDungeonMob` und `OldGameIds.registerEntity`.
Entität mit Variante aus dem Konstruktor des Originals (Golem je Turmtyp): eigener Name je Variante und
`OldGameIds.registerEntity(name, id, entity -> …)`; der Chunk-Writer ruft die Initialisierung vor dem Einfügen.

## Strukturen

Eigene Bauteile erben von `StructureComponent` (Namen und Hilfsmethoden wie im Original: `fillWithBlocks`,
`placeBlockAtCurrentPosition`, `getMetadataWithOffset`). Bauteile dürfen sich Zustand merken, sie werden je Kachel
neu erzeugt. Mod-Biome für Dörfer, Festungen und Spawn: `OldStructures.VILLAGE_BIOMES`, `STRONGHOLD_BIOMES`,
`SPAWN_BIOMES`. Eigene Dorfblöcke je Biom: `OldStructures.villageBlocks`. Dorf-Bauteile eines Mods
(`IVillageCreationHandler`): `OldStructures.VILLAGE_HANDLERS`. Entitäten: `world.spawnEntity(new
OldEntity...)`, neue Arten brauchen einen Fall in `OldChunkWriter.entity`. Strukturen laufen vor den Seen und
ziehen aus derselben Zufallsfolge wie die Population.

## Dorf-Bauteile, Dorfbewohner und Truhen eines Mods (Tinkers' Construct, Teil 25d)

- Bauteil: Unterklasse von `ComponentVillage` in `<mod>/gen` (Vorbild `tconstruct.gen.ComponentToolWorkshop`) und ein
  `OldStructures.VillageHandler` (Gewicht wie `getVillagePieceWeight`, zieht aus dem Dorf-Zufall), in Registrierungsreihenfolge
  an `OldStructures.VILLAGE_HANDLERS` anhängen. Schon die Gewichte ändern den Grundriss aller Dörfer.
- Zufall genau wie im Original: `getItems(random)`/`getCount(random)` werden als Argumente **vor** der Prüfung
  `isVecInside` gezogen.
- Eigene Truhenkategorie (`new ChestGenHooks(name, …, min, max)`): `OldLoot.newCategory(min, max)`, Einträge mit
  `add(fmlId, …)`, Inhalt eines Mod-Behälters mit `OldLoot.generate(random, items, slots, count)` in ein eigenes
  `OldTile.Mod`-Record; Spielseite `OldModData.registerTile(Klasse, (tile, be, registries) -> …)`, für `verify_blocks.py`
  eine `C`-Zeile in `tools/java/Expect.java`.
- Eigener Beruf (`VillagerRegistry.registerVillagerType(n, …)`): `getVillagerType` liefert `n`, Spielseite
  `OldGameIds.registerProfession(n, key)`. 26.3: `VillagerProfession` (Record) mit `PoiType.NONE`, Handel als Daten
  (`data/<ns>/villager_trade/<beruf>/1/*.json`, `trade_set/<beruf>/level_N.json`). Der Chunk-Writer setzt Stufe 2:
  den Handel deshalb auch auf Stufe 2 legen, sonst haben Strukturdorfbewohner keine Angebote.

## Bäume im Spiel (Setzlinge)

`OldLiveGen.generate(level, gen, random, x, y, z, radius, height)` lässt einen `OldGen` in der echten Welt laufen
(Vorbild mit 2x2-Suche: `extrabiomes/block/EbxlSaplingBlock`). Zustand über Bäume hinweg: beim Generieren je
Chunk über `world.chunkState(key, Supplier)`. Laub weiter als 6 vom Stamm: `extrabiomes/block/EbxlLeavesBlock`.
Bäume, die nach unten wachsen oder Wurzeln schlagen: Überladung mit `depth` (`generate(..., radius, depth, height)`).
Reichweite eines Generators vorher messen (Gen in einer `OldWorld` 200-mal laufen lassen, geänderte Blöcke
ausmessen), sonst fehlen Teile still. Der Generator sieht Mod-Blöcke unter ihrer alten ID:Meta (Umkehrung von
`OldBlockStates`, IDs > 158), Netherrack 87, Seelensand 88, Myzel 110. Grenzen des Originals bleiben (Natura:
Weide nur unter y 128, Blutholz-Decke unter 120, Hopseed sucht Boden ab y 128 abwärts). Blöcke mit Verbindungen
(Saguaro): `OldBlockStates.registerConnecting(block)`, dann rechnet der Chunk-Writer sie per Post-Processing und
`OldLiveGen` per `updateFromNeighbourShapes` nach. Vorbild: `natura/Natura.java` (`grow`, `registerOldBlocks`).

**Ganze Bauwerke im Spiel** (Item, Befehl): `OldLiveGen.build` (wie `generate`, aber ohne Nachbar-Reaktionen beim
Schreiben, sonst fällt Gras/Fackeln ab und liegt als Item herum) schreibt außer Blöcken auch Türhälften,
Doppeltruhen, Tile-Daten (`world.setTile`: Truhen, Spawner, `OldTile.Mod` über `OldModData.registerTile`) und die
Entities aus `world.spawnEntity` im Kasten (über `OldGameIds.registerEntity(name, id, init)`, `addFreshEntity`).
Die Umgebung wird vorher in die `OldWorld` kopiert, der Builder sieht also echtes Gelände. Kasten großzügig wählen
(z. B. radius 32, depth 16, height 32). Vorbild: `projectzulu/item/world/StructurePlacerItem`. Liegt das Bauwerk
in einer leeren Welt (Taschendimension), stattdessen `OldLiveGen.place(level, world, box)` (Dimensional Doors).
Flags, die ein Mob nur im Speicher hielt (Schweben), in `addAdditionalSaveData` speichern, sonst sind sie nach
dem Chunk-Writer weg.

## Prüfen

```
tools/expect.sh 1234 find 260 > expect.txt        # ein Chunk je Biom
tools/expect.sh 1234 structures 220 > expect.txt  # Chunks an den nächsten Strukturen jeder Art
tools/expect.sh 1234 -36 -24 12 -8 > expect.txt   # bestimmte Chunks
python3 tools/verify_blocks.py expect.txt         # Server mit level-seed=1234 und level-type=hexxit\:legacy, muss 0 Abweichungen melden
```

`expect.sh` gibt auf stderr aus, wie viele Blöcke je ID die Population gesetzt hat. Taucht die ID des neuen
Erzes oder Baums dort nicht auf, liegt kein passender Chunk in der Auswahl: gezielt Chunks angeben. Die Datei
enthält vier volle Spalten je Chunk und jeden Block, den die Population geändert hat.

Das prüft Kern gegen Spiel. Kern gegen Original prüft `python3 tools/compare_original.py
.cache/original/hexxit/world 1234`: Es liest die Region-Dateien einer Welt des echten Hexxit-Servers und zählt
die Abweichungen je Block-ID. Nach dem Port eines Mod-Generators müssen dessen IDs dort aus der Liste fallen.
Welt erzeugen: `tools/original_server.sh hexxit 420` (Einrichtung in `docs/PLAN.md`, Teil 2).
Andere Dimensionen erzeugt der 1.5.2-Server nur um Spieler. `tools/original_twilight.sh 540 x0 z0 x1 z1` baut den
Hilfsmod `tools/original/TFGenMod.java` (Standardpaket, obfuskierte Namen: `iz` WorldServer, `iy.c` loadChunk) ins
Pack, der 100 Ticks nach dem Start ein Chunk-Rechteck von Dim 7 lädt und speichert (`-Dtfgen.dim` für andere
Dimensionen, z. B. −1); Vergleich mit `compare_original.py <welt> 1234 twilight`.
**Dimension prüfen:** `GameRegistry.generateWorld` lief in jeder Dimension. Ein Generator, der im Original nur 1 und
−1 ausnimmt (Blacklist, `isSurfaceWorld`, `canRespawnHere`), läuft auch im Zwielichtwald: im Port dann
`dimension() == 1 || dimension() == -1` statt `!= 0`, sonst verschiebt sich die gemeinsame Zufallsfolge dort.

**Original-Abgleich und Reihenfolge:** Forge 1.5.2 hielt die Generatoren in einem `HashSet`, ihre Reihenfolge
wechselte von Start zu Start. Gegen eine Original-Welt stimmen deshalb nur Generatoren ohne die gemeinsame
Zufallsfolge exakt (CoFHs flaches Grundgestein, Artifices Basaltschicht mit eigenem `XSRandom`); alles andere zeigt
sich nur als symmetrische Mengen (`1 -> 16` ≈ `16 -> 1`). Vanilla-Erze gibt es im Pack nicht: CoFH World
(`mods/cofhcore`, `cofh.gen.CoFHWorldGen`) verweigert die Erz-Events und erzeugt sie mit den Pack-Werten. Erze, die
ein Mod über `config/cofh/WorldCustomGen.txt` bekam (qCraft QOre), mit `CoFHWorldGen.addCustomFeature` anmelden.

Seltenes fehlt meist in der `find`-Auswahl: Kandidaten mit einer kleinen Klasse gegen `BiomeLayout` suchen
(`layout.biomeAt(cx * 16, cz * 16).name` in einer Schleife; mit `expect.sh`s javac-Zeile übersetzen), an
`expect.sh` geben, in der Ausgabe nach der ID suchen (`awk '$4==917'`). 1.500 Chunks rechnet `expect.sh` in etwa
30 s. Generatoren mit `y = nextInt(128)` (offLawn) treffen die Oberfläche selten: etwa 1 Fund je 50 passende Chunks. Manche Originale fragen das Biom an (x, x).
Testserver braucht `pause-when-empty-seconds=-1`, sonst lädt er ohne Spieler nach 60 s keine Chunks mehr.

## Nether

`GameRegistry.generateWorld` lief in jeder Dimension: Jeder angemeldete Generator wird auch für Nether-Chunks
aufgerufen (`OldNetherPopulator`), mit derselben gemeinsamen Zufallsfolge. Deshalb im Port genau wie im Original
abfragen: `world.dimension()` (0 oder -1), `world.isHellWorld()`; `world.getBiome` liefert dort immer `OldBiomes.HELL`
(„Hell“, Temperatur 2.0, Regen 0.0). Dimensions-Blacklists der Pack-Konfiguration als `if (world.dimension() != 0) return;`
(Vorbild `WildCavesGen`). Ein Zweig, der im Original vor der Biomprüfung Zufallszahlen zieht, zieht sie auch im Nether.
Terrain-Events dort: `Populate.NETHER_LAVA`, `FIRE`, `GLOWSTONE`, `Decorate.SHROOM`. Erz in Netherrack, das auch
Tainted Soil ersetzt: `new OldOreGens.Minable(id, meta, n, 87, 253)`. Der Nether hat keine Höhenkarte und kein
Himmelslicht; Generatoren mit `getHeightValue`/`canBlockSeeTheSky` dort einzeln gegen das Original prüfen.

Prüfen: `tools/expect.sh 1234 nether -8 -8 -7 -8 ...` oder `nether structures 60`, dann `verify_blocks.py` (die Datei
trägt die Dimension in der ersten Zeile). Die Population des Nethers war im Original nicht seed-fest (`docs/PLAN.md`,
Teil 7b), ein Abgleich mit Original-Welten ist dort nicht möglich.

## Stolperfallen

- **`setBlock` mit 4 Argumenten (Flag 3)** löste in 1.5.2 Nachbar-Updates aus (`onNeighborBlockChange` mit der
  **alten** Block-ID; auch `setBlockToAir` ist Flag 3): Pflanzen ohne Boden verschwinden, Türhälften reichen weiter,
  Seerosen/Fackeln fallen ab. Der Kern macht das nicht von selbst: eigenes Modell wie `projectzulu/gen/ZuluUpdates.java`.
- **Block mit Tile-Entity, der stehen bleibt, aber seine Daten verliert** (Project Zulus `HandleBlockPlacement`):
  `world.removeTile(x, y, z)`. Einzelnes Item aus einer Beutekategorie (`ChestGenHooks.getOneItem`):
  `OldLoot.<KATEGORIE>.oneItem(random)`.

- **Versatz +8.** Population arbeitet auf dem 16×16-Feld, das 8 Blöcke in +x/+z verschoben ist. Die meisten
  Generatoren rechnen `x + nextInt(16) + 8`, Erze nur `x + nextInt(16)` (`WorldGenMinable` addiert die 8 selbst).
  Genau übernehmen, was im Original steht.
- **Reichweite.** Eine Kachel sind 8×8 Chunks, populiert wird mit Rand 4 davor und 3 danach. Ein Generator,
  der weiter als etwa 2 Chunks über seinen Chunk hinaus schreibt oder liest, wird an Kachelgrenzen abgeschnitten.
  Seltene große Bauten nicht über `MARGIN_LOW`/`MARGIN_HIGH` (kostet jede Kachel), sondern mit
  `OldTerrainGen.registerReach(fmlId, maxAbstand, (seed, layout, cx, cz) -> new Reach(minX, minZ, maxX, maxZ))`
  anmelden: nur aus Seed und Biom-Layout entscheiden, ob Chunk (cx, cz) weit schreibt, sonst `null`; Kacheln in der
  Nähe werden dann mit breiterem Rand populiert. Vorbild `betterdungeons.gen.BDWorldGen.reach` (Eishöhle +6, Vulkan
  −4..+5, Burgen der Mauer −5 in z).
- **Kurzschluss-Auswertung.** `a || random.nextInt(2) != 0 && b` zieht nur manchmal eine Zufallszahl. Bedingungen
  nicht umstellen.
- **`setBlock` gibt bei unverändertem Block `false` zurück** und ruft sonst `onBlockAdded` nach: Lava neben Wasser
  wird Obsidian, Truhen richten sich aus. Nachbar-Updates gibt es nicht (Flag 2).
- **Fließende IDs 8 und 10** bedeuten „Quelle, die loslaufen soll“. Für stehendes Wasser 9, für Lava 11 setzen.
- **Licht** ist nur das Himmelslicht der eigenen Spalte (`world.skyLight`), Blocklicht gibt es nicht.
- **Höhen:** `getHeightValue` (oberster lichtdämpfender Block + 1), `getTopSolidOrLiquidBlock` (geht durch Wasser
  und Laub), `getPrecipitationHeight`. Nicht verwechseln, das Original unterscheidet sie.
- **Frische Welt.** Vor dem Abgleich `run/server/world` löschen. Der Abgleich friert die Welt ein (`tick freeze`);
  in einer Welt, die schon gelaufen ist, sind Kies gefallen, Lava geflossen und Türen geöffnet.
- **Vanilla-IDs, die neu dazukommen** (Melone 103 aus einem Mod-Generator), brauchen ebenfalls einen Eintrag in
  `OldBlockStates` und `verify_blocks.py`, sonst stürzt der Server beim Generieren ab.
- **26.3-Tags:** `grass_block` steht nicht mehr in `#minecraft:dirt` (`#minecraft:grass_blocks`). Böden für
  Pflanzen und Setzlinge ausdrücklich nennen.
- **Ranken ohne Halt** (Wild Caves hängt sie in die Luft) entfernt in 26.3 das erste Nachbar-Update, etwa wenn eine
  Schiene nebenan nachbearbeitet wird; `verify_blocks.py` zählt sie als „vines without hold gone“.
- **Vergleich am Server:** Der Abgleich stellt `random_tick_speed` auf 0. Blöcke, die fließendes Wasser erreicht,
  zählt er getrennt und nicht als Abweichung.

## Truhenbeute eines Mods (ChestGenHooks)

`ChestGenHooks.getInfo(...).addItem` → `OldLoot.<KATEGORIE>.add(mod, new OldStack(id + 256, meta, n), min, max, gewicht)`
in einer Klasse ohne Spielklassen unter `<mod>/gen`. Zusätzlich eintragen: Pfad in `tools/expect.sh` (find-Zeile) und
`<Klasse>.register();` in `tools/java/Expect.java`, sonst meldet `verify_blocks.py` CHEST MISMATCH. Die Bonus-Truhe
erzeugt worldgen152 nicht: dafür einen Global Loot Modifier. Vorbild `harkenscythe.gen.HSWorldGen`.

## Eigene Dimension (Dimensional Doors, Teil 15)

- Datenpack: `data/<ns>/dimension/<name>.json` + `dimension_type/<name>.json` (Attribute wie `bed_rule`,
  `sky_color`, `fog_color`), Biom ohne Spawns. 1.5.2-Gelände: eigener `ChunkGenerator` mit `MapCodec` im Register
  `Registries.CHUNK_GENERATOR` (Vorbild `dimdoors.world.LimboChunkGenerator`; 26.3 hat kein buildSurface/applyCarvers).
  Leere Dimension: `minecraft:flat` mit `layers: []`.
- Dimensionen, die das Original zur Laufzeit anlegte (Taschen): eine Ebene mit einem Raster-Feld je Tasche und einem
  Versatz zurück auf die Original-Koordinaten (`dimdoors.world.DDData`).
- Teleport: `entity.teleport(new TeleportTransition(level, pos, speed, yaw, pitch, Set.of(), DO_NOTHING))`; Respawn in
  eine andere Dimension: `PlayerRespawnPositionEvent.setTeleportTransition`. FakePlayer ändert bei
  Dimensionswechsel die Position nicht (FakePlayer-Netz), zum Prüfen reicht die Ebene.
- Beute, die ein Mod in fremden Kategorien änderte (DDLoot teilte dungeonChest an Ort und Stelle durch 10):
  `OldLoot.Category.divideWeights`.

## Mod-Dimension mit eigenem Gelände und Population (Twilight Forest, Teil 24a)

- Kern ohne Spielklassen in `<mod>/gen` (Vorlage `twilightforest.gen`): Layout (`TFLayout`, Layer aus
  `Layers.Zoom/Smooth/RiverMix/VoronoiZoom` + eigene `Layer`-Unterklassen), Gelände → `OldChunk.wide(cx, cz, cells,
  biomes)` mit `id << 4 | meta` (IDs bis 4095, z. B. Hecke 1356:1 im Gelände), Population als
  `OldDecoration.dimension(seed, terrain, dimId, populator)`; im Populator am Ende die Mod-Generatoren mit eigenem
  `modRandom` wie `OldPopulator` (`OldTerrainGen.generators()`, sie prüfen `world.dimension()` selbst). Biome mit
  `key = null` registrieren (sonst listet sie die Oberwelt-Biomquelle), Schlüssel im Mod (`TFBiomes.key`).
- Spielseite: eigener `ChunkGenerator` + `BiomeSource`, Terrain mit `old.cell(x, y, z)` → `OldBlockStates.get(id, meta)`,
  Population mit `OldChunkWriter.write`. Seed binden in `LevelEvent.Load` (Datapack-Dimensionen fehlen in
  `getWorldGenSettings().dimensions()`!), sonst „Parent chunk missing“.
- Biom-Dekoration der Dimension (Teil 24b): eigener Dekorator als Unterklasse von `OldDecorator` (Vorlage
  `twilightforest.gen.TFDecorator`), was das Original vor `super.decorate` tat davor, was es in seinem überschriebenen
  `decorate()` danach tat dahinter. Daten, die der Populator schon berechnet hat (nächstes Bauwerk), über
  `world.chunkState(key, …)` weitergeben. `onBlockAdded` von Mod-Blöcken (Kleintiere, die sich eine Wand suchen oder
  abfallen): `OldBlockInfo.registerAdded(id, (world, x, y, z) -> …)`. Seltene Bauten prüfen: Raster von Chunks an
  `expect.sh` geben, Chunks mit den seltenen IDs herausfiltern und nur diese mit `verify_blocks.py` abgleichen.
- Prüfen: `tools/expect.sh <seed> twilight find <r>` (Muster für weitere Dimensionen in `tools/java/Expect.java`),
  Blöcke der Dimension in `verify_blocks.py` (`mod_meta`) eintragen, Kern-Klassen in die javac-Zeile von `expect.sh`.

## Häufigkeit von Strukturen gegen das Original messen

Wenn der Nutzer meldet, im Original seien Bauten seltener/häufiger (gemessen für Ruins, Battle Towers, Better Dungeons):
- Original-Welt: `tools/original_server.sh hexxit 420` (Einrichtung `docs/PLAN.md` Teil 2), Spawn 329, 60 bei Seed
  1234; zweite Stichprobe per `tools/original_spawn.py <welt> 2000 2000` (Weltordner ohne `region/`, `DIM*`, `data/`).
  Ruins schreibt jede Ruine ins Log mit `disableRuinSpawnCoordsLogging=false` in `mods/ruins.txt` (vor dem ersten Start;
  die Welt kopiert sich die Datei als `world/ruins.txt`).
- Zählen: Tile-Entities je Chunk mit `region_chunks` aus `tools/compare_original.py` (Spawner mit `EntityId`, Truhen,
  `BetterDungeonSpwaner`, Golems in `Entities`). Port-Welt (26.3) liegt in `run/server/world/dimensions/minecraft/
  overworld/{region,entities}`, Wurzel ohne `Level`, `block_entities`; der NBT-Leser braucht dort Tag 12 (Long-Array).
  Gleiches Gebiet im Port: frische Welt, `forceload add` in Streifen ≤ 256 Chunks, 150 s warten, `save-all flush`.
- Erst die Vorhersage (`tools/expect.sh`) gegen das Spiel prüfen, dann gegen das Original. Reihenfolge von
  `File.listFiles()` (Linux-Server ≠ alphabetisch) ändert *welche* Bauten, nicht *wie viele*: Reihenfolge des Servers
  steht im Log („Registered dungeon: …“), vorübergehend im Port einsetzen und vergleichen.
- Abweichende Dichte kommt meist aus Zustand zwischen Chunks, den der Port auf den Chunk beschränkt hat (Ruins: letzte
  zehn Ruinen weltweit). Nachbilden als reine Funktion von Seed und Chunk (Randchunks werden in mehreren Kacheln
  gerechnet): Vorgeschichte über die Chunks davor in Ladereihenfolge, eigener Zufall, Geländeprüfung durch gemessene
  Erfolgsquote (Zähler vorübergehend einbauen). Vorbild `ruins.gen.RuinsGen.History`.
