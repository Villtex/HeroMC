# Tinkers' Construct 3.12.1 – offen (Teil 27)

Stand nach T1 (Aufräumen nach 27k). Ausführlich: Skill `tinkers3-263`, Bericht des Konverters `tools/convert_report.md`.

## Wo der Code liegt

- `src/main/java`: portiert und im Build (27d: `library/{json,utils,module,materials,tools,modifiers-Kern,events}`,
  `common` ohne Multiblock, `tools/stats`, `tools/TinkerToolParts`, Platzhalter `tools/TinkerTools`,
  `shared/TinkerEffects`, `shared/TinkerCommons` mit nur dem, was die Bibliothek braucht).
- `todo/java`: Originalquellen nach `tools/forge_to_neo.py`, noch nicht portiert (nicht im Build). Paketweise nach
  `src/main/java` holen. Für große Zwischenstände, die noch nicht bauen: Ordner `wip/java` und
  `./gradlew :tconstruct3:compileJava -Pwip` (Build-Schalter in `build.gradle`).
- Gekennzeichnete Lücken im Code: `grep -rn "TODO 27[e-k]" src/main/java`.

## Offen

Erledigt und im Code geprüft (T1): `FluidDataSerializer`, `MaterialItem.verifyTag`/`verifyTagAfterLoad`, `GuiUtil.renderFluidTank`,
Effekte der Modifikatoren (`TinkerEffects`), Köpfe des Schleimschädels, Trim-Palette/`trim_material`, `ToolModel.registerSmallTool`,
Modifikator-Modelle (`trim`, `banner`, `overslime`, `slimeskull`, `smashing_fluid`), Lader `material_block` und `gui`, `mob_equipment`,
Händler, `Config.toolTweaks`, Extra-Herzen, Tank im Werkzeug-Inventar (`ToolContainerScreen`/`ToolContainerMenu`,
`ToolContainerFluidUpdatePacket`).

Erledigt und im Client geprüft (T3): Block-Lader `tank` (`TankModel`, auch Item-Modell mit Flüssigkeit) und `fluid_texture`
(`FluidTextureModel`, Abfluss/Steuerung), Abkühl-Einblendung des Gussstücks, `ERROR_BLOCK` durch Wände, `maxSmelteryItemQuads`
zählt Quads, `slimy_mud_*` (Item-Definitionen ohne Modell übersprungen), Soul-Glass-Overlay, `ToolStack.fromRendering` ohne Warnung.
Abweichung: `Config.tankFluidModel` wirkt nicht mehr, Tanks zeichnen die Flüssigkeit immer im Block-Renderer (nur Laternen im Modell).

- `ToolInventoryCapability.menuFactory` wird nie gesetzt (`ToolContainerMenu::new`, TODO 27h): Werkzeug-Inventar öffnet nicht (T5).
- `TinkerModifiers.addTabItems` (`TinkerCommons`) und `ModifierCrystalItem.addVariants` (`TinkerToolParts`) fehlen im Kreativ-Tab (TODO 27h, T5).
- EFLN-Explosion, `EntityMovementChangePacket`, Kuchen-Tooltip, Huckepack-Symbole, Geoden-Klänge, Features geode/ore/tree,
  Punch-Knockback, Trims an Vanilla-Rüstungs-Icons, Befehle `generate …`, `wandererAncientToolWeight` (T5).
- `GeneratePartTexturesPacket`/Sprite-Transformer: nur für Addon-Materialien, bewusste Abweichung (nicht portiert).
- Bauwerk-Vorschau im Buch (T6). Client-Sichtprüfung der Bildschirme, Modelle, JEI-Kategorien (T12).

## T4 (Daten-Ausschlüsse, Lader ohne ItemStacks)

Erledigt: Modifikator-Daten, `tinkering/tags/modifiers/`, Gießrezepte `encyclopedia`/`mighty_smelting`, `LayoutIcon`,
`mob_equipment` waren schon in 27e–27j an. Neu: Bottle-Typ (`Bottle`) in `TagPredicate.legacyTag` aus Creates Komponente
`create:potion_fluid_bottle_type` (nur mit Create, per Registry-ID), BlockItem-Prüfung in `BlockItemProviderModule` (über
`ItemOutput.getItem()`, das Mantle jetzt auch für faule Stapel kennt), Brau-Rezepte (Schleimflaschen, Trank des Erfahrenen/
Abprallens/Schwebens/der Enderstörung mit Lang/Stark und Wurf-/Verweiltrank) als `recipe/brewing` in `src/main/resources`.
Abgleich `TinkerModifiers`/`TinkerTables` mit dem Original: gleiche Registrierungen.
Zusätzlich eingeschaltet: Fortschritte, `mantle/loot_injectors` (alte Werkzeuge u. a. in Truhen, nur Integrated: der Injektor
lässt Namensräume der anderen Welt weg, `HexxitWorldType.excluded`), `recipe/compat`, Startbuch, `mantle/remove_recipes`,
`function/`. Am Testserver geprüft (Integrated/Legacy, Braustand, Truhen-Beute, Swasher mit Lava).
Abweichungen: Fortschritte prüfen Tanks/Laternen ohne Flüssigkeit (Tank-Komponente baut beim Laden einen `FluidStack`), die
Brennofen-Fortschritte verweisen auf das echte Rezept (Original nennt ein nicht vorhandenes). Nicht an: `command/` (Befehle
`generate …`, nicht portiert).

## In 27d gestrichen (in 3.12.1 veraltet oder doppelt)

- `json/condition` (`TagNotEmptyCondition`, `TagIntersectionPresentCondition`, `TagDifferencePresentCondition`):
  zum Entfernen markiert, in den Daten unbenutzt (Mantle-Bedingungen statt dessen).
- `json/loot/TagPreferenceLootEntry`: zum Entfernen markiert (`mantle:tag_preference`).
- `json/loot/HasLootContextSetCondition`: gleich wie `mantle:has_context_set`; `TinkerCommons` registriert Mantles
  Codec zusätzlich unter `tconstruct3:has_context_set` (1× in den Daten).
- `common/recipe/LoadableFinishedRecipe` (Datagen).
- `Config`: „Feuer-/Explosionsschutz auf alle Slots“ (Enchantment-Slots sind in 26.3 Daten, ggf. 27h als JSON).

## Teil 27j

Offen aus 27j (Hauptsession):
- **Händler:** erledigt (27k-Rest), siehe unten.
- **EFLN:** Explosion bricht nicht mehr alle Blöcke in einer Kugel (Block-Teil von `ServerExplosion` privat), Vanilla-Form
  mit EFLN-Schaden; gilt auch für `ProjectileExplosionModule` (TODO dort).
- **Paket** `EntityMovementChangePacket` (TinkerNetwork, TODO 27j) nicht registriert; Kuchen-Tooltips fehlen.
- ~~Blockmodelle `slimy_mud_*`~~ erledigt (T3: Item-Definitionen ohne Modell werden beim Import übersprungen).
- Kein `expect.sh`-Lauf für Legacy (Legacy-Generatoren nur um den Tag-Filter `worldgen152:integrated_only` ergänzt;
  Legacy-Server ohne 3.12.1-Inseln, -Kobalt, -Geoden geprüft).

Beim Kompilieren von `wip/java` (world, gadgets) vereinfacht oder weggefallen:
- **Enderman-Kopf** (`EndermanHeadItem`): `isEnderMask` gibt es nicht mehr; Endermen prüfen den Item-Tag
  `minecraft:gaze_disguise_equipment` → `tconstruct3:enderman_head` steht per Daten in diesem Tag (`src/main/resources`).
- **Kuchen** (`FoodCakeBlock`): Effekt-Tooltip des Kuchen-Items fehlt (Blöcke haben keinen Tooltip mehr).
- **Huckepack-Effekt** (`PiggyBackPackItem.CarryPotionEffect`): Symbol je Stufe (carry, carry_2, carry_3) braucht
  einen Client-Effekt-Renderer; Effekt-Tick läuft in 26.3 nur am Server.
- **Fallschienen-Schiene** (`DropperRailBlock`): `onMinecartPass` fehlt in NeoForge 26.3 → über `entityInside` der Schiene.
- **Gepanzerte Schleime** (`ArmoredSlimeEntity`): Teilen läuft über Vanillas `convertTo` (Hooks `getSplitCount` /
  `setUpSplitCube`) statt eigener `remove`-Kopie; Plünderung über `EnchantmentHelper.processEquipmentDropChance`.
- **Ender-Schleim**: Teleport nach Treffer in einer Kopie von `AbstractCubeMob#dealDamage` (kein `doEnchantDamageEffects`).
- **Kongelierter Schleim**: Abprallen über `bounceRestitution(1.0)` (Nicht-Lebewesen 0.8 von Vanilla; XP-Kugeln
  prallen jetzt auch ab).
- **Schicker Rüstungsständer**: `brokenByPlayer` ist privat → der beim Zerschlagen gedroppte Vanilla-Ständer wird in
  `hurtServer` gegen das eigene Item getauscht.
- **Schicker Rahmen**: `DATA_ROTATION` und `setRotation(int, boolean)` privat → Accessor per Reflection, 16 Stellungen
  nach dem Laden wiederhergestellt.
- **Creeper-Köpfe** (`WorldEvents.creeperKill`): `canDropMobsSkull/increaseDroppedSkulls` weg → Feld `droppedSkulls` per
  Reflection. Alternative: Tinkers-Köpfe in die Beutetabelle `minecraft:charged_creeper` (Daten).
- **Wurfgeschosse** (Glowball, EFLN, Shuriken): keine eigenen Spawn-Daten mehr, das Item synchronisiert 26.3 selbst.

Client (world, gadgets) auf 26.3, vereinfacht oder offen:
- **Schleim-Rüstung** (`SlimeArmorLayer`): Helm mit dem Kopf-Modell des Spieler-Rüstungssatzes; Tinkers-Rüstung über den
  `ArmorModelManager`-Dispatcher, Vanilla-Rüstung über `EquipmentLayerRenderer` (Farbe, Verzierung, Glanz von dort),
  Köpfe mit ihrem Schädelmodell (Spielerköpfe ohne Skin des Profils), sonst Kopf-Item. Eigene Armor-Modelle anderer Mods
  (`IClientItemExtensions.getHumanoidArmorModel`) greifen nur, soweit `EquipmentLayerRenderer` sie selbst abfragt.
- **Schleim-Außenhülle:** Vanillas `SlimeOuterLayer` nimmt in 26.3 immer die Vanilla-Textur → eigene Außenschicht in
  `TinkerSlimeRenderer`. Terracube-Schatten wächst jetzt mit der Größe (Vanilla `AbstractCubeMobRenderer`).
- **`BlockModelSkullRenderer`** (Schleimschädel aus einem Block-Item) gestrichen: im Original nie registriert.
- **Schädel-Modelle** Drache/Piglin für den Schleimschädel: Verschiebung/Skalierung am Wurzelteil in `setupAnim`.
- **Item-Farben** der Schleim-Pflanzen: konstante Tönung in den erzeugten Item-Definitionen (`ImportTagAssets.ITEM_TINTS`),
  Block-Farben als `BlockTintSource` (Tint-Index 0) mit der Farbkarte je Position.
- **Schicker Rahmen:** Rahmenmodelle als Standalone-Modelle, Karten folgen der 26.3-Drehung; unsichtbarer Rahmen rückt den
  Inhalt nicht nach hinten (wie 1.20.1-Tinkers, anders als Vanilla). `RenderItemInFrameEvent` wird nicht gefeuert.
- **`RenderShuriken`** (veraltet) gestrichen, Shuriken nutzen `ThrownShurikenRenderer`.
- Im Client geprüft (Testserver, Teil 27j): Himmels-/Enderschleim, Terracube (mit Eisenhelm, Lohenkopf, Kürbis,
  Reisebrille), alle Tinkers-Köpfe als Block, Schleimgras/-blätter/-farn/-gras getönt, Rahmen (Gold, Diamant,
  Manyullyn hell, Klar leer/gefüllt, Netherit), Bambus-/Knochen-Ständer, Glowball, Schleim-/Lehm-Partikel ohne Fehler.
  Nicht im Bild geprüft: Schleimschädel mit Tinkers-Köpfen am Spieler, Karten im Rahmen, Klarer Rüstungsständer.

## Teil 27k – JEI

Portiert: `plugin/jei` komplett (15 Kategorien, Zutaten-Typen Modifikator/Material/Muster/Slot mit Codec, Werkbank-
Erweiterungen über `util/CraftingExtension`, Transfer, Tank-Handler, Subtypen, Laufzeit-Ausblenden mit `SmelteryCompat`),
dazu Mantles JEI-Plugin (Entity-Zutaten, Modul-Bereiche). Im Client geprüft (Testserver, Integrated): JEI startet ohne
Plugin-Fehler, Schmelzen, Gießtisch, Legieren, Materialien, Werkzeugbau, Werkzeug-Tinkering zeigen Rezepte.
Nebenbei behoben: Rezept-Sync (`ItemOutput` leer, faule Tags in Verbund-Zutaten), `mantle:water`-Tags, Kreativ-Absturz
durch doppelte Armbrust-Variante, Welttyp schon in der Konfigurationsphase (sonst fehlten die Tinkers-Items in JEI).

Offen / vereinfacht:
- **Weggelassen:** `ShapedMaterialExtension` (veraltetes `ShapedMaterialRecipe` erscheint als normales Formrezept),
  Mantles `RetexturableRecipeExtension` (Fokus-Verknüpfung Textur ↔ Ergebnis fehlt), `ClickableIngredient`,
  `IRecipeTooltipReplacement`, `PotionSubtypeInterpreter` (Trank-Subtypen über `POTION_CONTENTS`), `ImmersiveEngineering`,
  `craftingtweaks`, `jsonthings`, `DietPlugin`.
- **Werkzeug-Gießen in JEI:** erledigt (27k-Rest), siehe unten.
- Nicht im Bild geprüft: Modifikatoren, Abtrennen, Entity-Schmelzen, Gießerei, Brennstoff, Teilebauer, Arbeitstisch,
  Werkbank-Erweiterungen (Materials/Overslime/Reparatur), Transfer-Knöpfe, Tank-Klick in Schmelzerei-Bildschirmen,
  Hexxit Legacy (alles tconstruct3 ausgeblendet?).
- `SlotIngredientRenderer`: Slot-Symbole fest aus `models/item/creative_slot.json` übernommen (keine Overrides mehr).
- Entity-Darstellung (`EntityIngredientRenderer`) und das halbtransparente Werkzeug in „Werkzeugbau“ nur kurz gesehen.

## 27k-Rest (erledigt)

- **Werkzeug-Gießen in JEI:** Ursache war, dass `tconstruct3:data` (Material-Flüssigkeiten `material_fluid`, Modifikator-
  Bergung) nicht zum Client ging → `MaterialCastingLookup` im Client leer, alle `ToolCastingRecipe`-Anzeigen leer (nicht
  nur slime_skull/slimelytra/plate_shield). Jetzt in `TinkerSmeltery` mitgeschickt; Caches werden beim Abmelden geleert
  (`ClientPlayerNetworkEvent.LoggingOut` → `RecipeCacheInvalidator.reload(true)`). Becken-Gießen ohne Gussform
  (`fake_storage_block_casting`) darf in der Anzeige keine Gussform haben (`DisplayCastingRecipe.Builder.build`).
- **Trank-Flüssigkeit:** Farbe je Stapel über `FluidTextureManager.setStackTint` (`FluidClientEvents`), Trank-Eimer mit
  Tint-Quelle `minecraft:potion` (ImportTagAssets). Im Client geprüft (JEI: Schnelligkeit hellblau).
- **Buch-Symbole:** altes NBT im Buch (`Material`, `tic_materials`, `tic_display`, `Damage`) → Komponenten
  (`TinkerBook.legacyBookStack` als `IngredientData.nbtStackFactory`). Im Client geprüft.
- **Händler-Werkzeuge:** `villager_trade` `tconstruct3:wandering_trader/ancient_*` (5 alte Werkzeuge, Zufallsmaterialien
  über `tconstruct3:add_tool_data`, 32 Smaragde, nur Integrated) im Tag `minecraft:wandering_trader/uncommon`; etwa jeder
  zweite Händler. Preis frei gewählt (Original nicht zur Hand), `Config.wandererAncientToolWeight` ungenutzt.
- **Trim-Materialien:** 16 × `trim_material` im 26.3-Format (`palette_id` `tconstruct3:trim/<name>`, Konverter), Paletten
  nach `textures/palettes/trim/` und Atlanten auf `minecraft:trim_base` (ImportTagAssets), `provides_trim_material` an den
  Barren/Kristallen (`TinkerMaterials.addTrimMaterials`). Am Server geprüft (Kobaltbarren → `tconstruct3:cobalt`).
  Offen: Vanilla-Rüstungs-Icons haben keine Fälle für fremde Trim-Materialien (Item-Symbol ohne Trim, Rüstung am Körper ok?),
  Sichtprüfung im Client.
- **verifyTagAfterLoad:** Werkzeuge und Teile im Inventar und in der Endertruhe beim Einloggen und nach Daten-Reload
  (`ToolEvents.verifyTools`); Stapel in Kisten erst beim Benutzen.
- **Config.toolTweaks:** entfällt (Feuer-/Explosionsschutz-Slots sind in 26.3 Verzauberungsdaten).
- **Extra-Herzen** (Mantle): portiert, im Client geprüft (60 Leben = eine gelbe Reihe, Absorption darüber).

Noch offen: Bauwerk-Vorschau im Buch (`mods/mantle/todo-27k`, braucht Bild-im-Bild-Renderer mit Vorlagen-Welt),
Befehle `generate …` (Datagen-Hilfen für Pack-Autoren, in `todo/java`).
