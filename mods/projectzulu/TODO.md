# Project Zulu – offene Punkte

## Paket World (Teil 11)

- ~~**Structure Placer**~~ erledigt (T8): `item.world.StructurePlacerItem`, vier Items
  (`oasis|pyramid|labyrinth|cemetary_structure_placer`, alte ID 5097 + 256 mit Damage 0–3), Bogen-Animation, beim
  Loslassen vor 16 Ticks `ZuluWorldGen.placeStructure` über `OldLiveGen.build` (schreibt auch Türen,
  Doppeltruhen, Tile-Daten und Entities). Abweichung: der Friedhof nimmt wie in der Weltgenerierung einen Zufall aus
  Seed und Position statt `world.rand`.
- **Limited Mob Spawner, Editor** (→ T8b in `docs/TODO-PLAN.md`): `GuiLimitedMobSpawner` (NBT-Baum, Spawn-Listen, Debug-Modus, Pakete) fehlt. Ersatz:
  ein Spawn-Ei setzt den Mob (Interface `Spawner`); Werte sonst per `/data`. `SpawnSound` einer SpawnData (Datei aus
  `config/Project Zulu/CustomResources`) wird nicht abgespielt.
- ~~**ProjectZulu|Dungeon-Befehle**~~ `/playsound`, `/streamsound`, `/spawnentity`, `/placeblock`: bewusste Abweichung
  (T8). Keine Vorlage und kein Bauwerk des Packs nutzt sie (keine Befehlsblöcke); Vanilla `/playsound`, `/summon` und
  `/setblock` decken sie ab, `/playsound` hieße zudem wie der Vanilla-Befehl.
- ~~**Schweben der Strukturmobs**~~ erledigt (T8): `ShouldHover` wird in `MimicEntity`/`HauntedArmorEntity`
  gespeichert; nach dem Laden schweben sie wieder 200 Ticks.
