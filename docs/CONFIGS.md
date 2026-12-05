# Pack-Konfiguration (`z-hexxit-configs`) im Port – Checkliste (Teil 23)

Quelle: `python3 tools/reference.py --only z-hexxit-configs` → `.reference/z-hexxit-configs/pack-files/config/`.
Regel des Projekts: Die Werte des Packs sind die Standardwerte des Ports. Block-, Item-, Biom-, Entity-, Trank- und
Verzauberungs-IDs entfallen (26.3 hat Registries). Alle Einträge, die Gelände, Erze, Pflanzen, Bauwerke und Beute
der Welt steuern, sind zusätzlich durch den Abgleich mit Welten des **originalen Hexxit-Servers** gedeckt
(`tools/compare_original.py`, Teile 2–19) und mit `expect.sh` + `verify_blocks.py` gegen das Spiel (Teil 23).

Geprüft mit einem Skript (Schlüsselname im Mod gesucht) und für alle Treffer ohne Namen von Hand im Code.

## Weltgenerierung (durch den Abgleich mit der Original-Welt bestätigt)

- [x] `extrabiomes/extrabiomes.cfg` → `ebxl`: alle Biome an, Dorf-Erlaubnis, Dekorationszahlen je Biom
  (`EbxlBiomes`, `extrabiomes.gen`), Module Amica/Cautia an.
- [x] `Natura.txt` → `natura`: alle „Generate …“-Schalter an, Seltenheiten und Höhen der Bäume, Büsche, Wolken
  (`natura.gen`), „Override Nether“ an (Teil 7b). „Enable wheat to flour recipe“ = false: kein Weizenmehl-Rezept,
  nur Gerstenmehl (`data/natura/recipe/barley_flour.json`).
- [x] `cofh/World.cfg` → `cofhcore`: Erz-Ersatz mit den Pack-Clustern (Kohle 20×16, Eisen 40×8 …, qCraft-Erz 4×5),
  flaches Grundgestein; Retrogen aus.
- [x] `TinkersWorkshop.txt` [worldgen] → `tconstruct`: Erze (Kupfer/Zinn/Aluminium/Kobalt/Ardit), Erzbeeren,
  Schleiminseln mit den Pack-Werten.
- [x] `WildCaves3.cfg` → `wildcaves3`: Wahrscheinlichkeiten je Höhlenart, 40 Versuche je Chunk, Höhe 80,
  Glühpilze bis 30; Tropfsteine nicht fest und ohne Fallschaden („Solid“/„damage“ = false, `StalactiteBlock`).
- [x] `Artifice.cfg` [worldgen] → `artifice`: Basalt-Schicht an, Marmor-Cluster an, Basalt-Cluster/Marmor-Schicht/
  Höhlen aus, Blumen und Lotus an.
- [x] `BattleTowers.cfg` → `battletowers`: Abstand, Seltenheit, erlaubte Biome (kein Twilight Forest, keine
  DimDoors-Dimensionen).
- [x] `Project Zulu/ProjectZuluStructureBiomeConfig.cfg`, `ProjectZuluConfig.cfg` (Pyramide/Labyrinth 9,
  Friedhof/Oase 3 Mindestabstand) → `projectzulu.gen`.
- [x] `Project Zulu/ProjectZuluMobBiomeConfig.cfg` → Mob-Spawns je Biom (`tools/biomes.py`, Teil 10/11).
- [x] `mods/ruins.txt` → `ruins`: liest die Datei selbst (`RuinsGen`, 6 Versuche, 3 %, 75 je Biom).
- [x] `DimDoors.cfg` → `dimensional-doors`: Riss-Generierung an, Limbo an, kein Hardcore-Limbo, Inventar zurück.
- [x] `TwilightForest.cfg` → `twilightforest`: Portal erlaubt (nicht nur Admins, nur Oberwelt), Entwerkbank an.
- [x] `LegendGear.cfg` → `legendgear`: alle Teile an, Mystische Sträucher 0,2/0,2/0,2/Jackpot 0,05 (`LGConfig`).
- [x] `Meteors.cfg`, `QuantumCraft.cfg` (Erz aus der Welt wie im Pack), `OffLawn.cfg` → Weltgenerierung der Mods.

## Spielwerte

- [x] `DimDoors.cfg` [loot]/[crafting]: nur Dimensionstür, Realitätsstoff, Riss-Klinge, -Entferner und -Signatur in
  der Beute, die übrigen fünf nicht (`DDLoot`); alle Rezepte an.
- [x] `InfernalMobs.cfg` → `infernalmobs`: alle 26 Modifikatoren an, keine Mobs „immer infernal“, Monolith und die
  übrigen `permittedentities=false` ausgeschlossen (`IMConfig`, Tag `infernalmobs:forbidden`).
- [x] `TinkersWorkshop.txt` → `tconstruct`: Hunger bleibt, keine Heilung über Essen, Vanilla-Werkzeugrezepte bleiben,
  Bronze-Ausbeute nicht auf 2 Barren gesenkt (`SmelteryRecipes`), Nekrotisch heilt bei jedem Treffer, alle Werkzeug-Materialien an. „Spawn Weight for Blue Slime“ = 8
  hatte im Original keine Wirkung (wurde nie gelesen, `mods/tconstruct/TODO.md`).
- [x] `Artifice.cfg` [general]/[recipes] → alle Teile und Rezepte an, Münzen schmelzen aus (kein Rezept), Stahl über
  den Ofen.
- [x] `cofh/Core.cfg` → `cofhcore`: Köpfe mit 5 % (`HeadDrops`); Umhänge/Skins entfallen (Online-Dienst von 2013).
- [x] `AsgardShield_Core.cfg`, `ASAddon_ColorAPI.cfg` → Schildfarben (`ASConfig.DEFAULT_COLORS`).
- [x] `HarkenScythe_Core.cfg` → nur IDs und Augment-Zuordnungen; alle Teile an.
- [x] `eplus.cfg` → `enchantingplus`: Mod an, Partikel, alle Verzauberungen (auch fremder Mods) erlaubt.
- [x] `Backpack.cfg`, `BetterStorage.cfg`, `BiblioCraft.cfg`, `ChestTransporter.cfg`, `SoulShards.cfg`,
  `More Bows.cfg`, `hexxitgear.cfg`, `xreliquary.cfg`, `secretroomsmod.cfg`, `chocobo_config.txt` → nur IDs bzw.
  Schalter auf Standard; im Port so umgesetzt.
- [x] `TreeCapitator.cfg` → `treecapitator`: Baum- und Axt-Listen (als Daten-Registry `treecapitator:tree`).

## Anzeige (Client)

- [x] `DamageIndicatorsMod.cfg` → Portrait bei 15/15, Haut „Default“ (`DamageIndicatorsMod`).
- [x] `DIAdvancedCompatibility/CombinedConfig.cfg` → Mob-Größen und -Lagen im Portrait (Teil 22).
- [x] `MapWriter.cfg` → Kategorien `options`, `smallMap`, `largeMap`, `fullScreenMap` (Teil 22).
- [x] `mod_ArmorBarMod.cfg`, `mod_BuffBarMod.cfg` (Versatz 10/−28), `mod_BackTools.cfg`, `ObsidiPlates.cfg`
  (verhüllt mit Alpha 0,11 über `neoforge_data.color`), `Project Zulu` Namensschild 0,85.
- [x] `InvTweaks.cfg`, `InvTweaksRules.txt` (`D LOCKED` + Standardbaum), `InvTweaksTree.txt` → `inventorytweaks`.
- [x] `sct/hexxitgear/lang/en_US.lang`, `shukaro/artifice/lang/en_US.lang` → Namen in den `en_us.json` der Mods.

## Nicht übernommen (bewusst)

- `NEI*.cfg`, `CodeChickenCore.cfg`: NEI entfällt, JEI ersetzt es.
- `forge.cfg`, `forgeChunkLoading.cfg`, `mod_bspkrsCore.bsprop.cfg` (Update-Prüfung, Prüfsumme), `eplus.cfg`
  [version], `cofh/Capes.cfg`, `cofh/Skins.cfg`: Laufzeit-Einstellungen von Forge 1.5.2 oder Online-Dienste ohne
  Gegenstück in 26.3.
- `immibis.cfg`, `immibis-microblocks.cfg`: Teil 21 (Immibis's Microblocks) ist noch nicht portiert.
- `DimDoors_Custom_schematics/`: nur eine Anleitung, keine eigenen Vorlagen im Pack.

## Abweichungen

Keine gefunden. Offen bleibt nur, was an Teil 21 hängt (Mikroblöcke).
