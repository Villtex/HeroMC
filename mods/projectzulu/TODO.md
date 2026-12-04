# Project Zulu – offene Punkte

## Paket World (Teil 11)

- ~~**Structure Placer**~~ erledigt (T8): `item.world.StructurePlacerItem`, vier Items
  (`oasis|pyramid|labyrinth|cemetary_structure_placer`, alte ID 5097 + 256 mit Damage 0–3), Bogen-Animation, beim
  Loslassen vor 16 Ticks `ZuluWorldGen.placeStructure` über `OldLiveGen.build` (schreibt auch Türen,
  Doppeltruhen, Tile-Daten und Entities). Abweichung: der Friedhof nimmt wie in der Weltgenerierung einen Zufall aus
  Seed und Position statt `world.rand`.
- ~~**Limited Mob Spawner, Editor**~~ erledigt (T8b): `client/world/LimitedMobSpawnerScreen` (+ `SpawnerEditorModel`,
  `NbtNode`, `NameNode`), Rechtsklick im Kreativmodus, Pakete `OpenLimitedMobSpawnerPayload`/`LimitedMobSpawnerEditPayload`
  (Server prüft Kreativmodus und Reichweite). Spawn-Eier setzen den Mob weiterhin. Bewusste Abweichungen: Mobs und
  Sounds als IDs von heute (Namensraum als erster Ordner), Compounds/Listen als SNBT statt „Name:Typ,…“, der
  Debug-Knopf zeigt „Debug: On“ statt grau, „Recreate NBT“ lässt die UUID weg (und der Spawner entfernt sie beim
  Übertragen), `SpawnSound` ist eine Sound-ID; eigene Sounddateien aus `config/Project Zulu/CustomResources` werden
  nicht geladen.
- ~~**ProjectZulu|Dungeon-Befehle**~~ `/playsound`, `/streamsound`, `/spawnentity`, `/placeblock`: bewusste Abweichung
  (T8). Keine Vorlage und kein Bauwerk des Packs nutzt sie (keine Befehlsblöcke); Vanilla `/playsound`, `/summon` und
  `/setblock` decken sie ab, `/playsound` hieße zudem wie der Vanilla-Befehl.
- ~~**Schweben der Strukturmobs**~~ erledigt (T8): `ShouldHover` wird in `MimicEntity`/`HauntedArmorEntity`
  gespeichert; nach dem Laden schweben sie wieder 200 Ticks.
