# Tinkers' Construct 3.12.1 – offen (Teil 27)

Stand nach 27i (Schmelzerei und Gießerei). Ausführlich: Skill `tinkers3-263`, Bericht des Konverters `tools/convert_report.md`.

## Wo der Code liegt

- `src/main/java`: portiert und im Build (27d: `library/{json,utils,module,materials,tools,modifiers-Kern,events}`,
  `common` ohne Multiblock, `tools/stats`, `tools/TinkerToolParts`, Platzhalter `tools/TinkerTools`,
  `shared/TinkerEffects`, `shared/TinkerCommons` mit nur dem, was die Bibliothek braucht).
- `todo/java`: Originalquellen nach `tools/forge_to_neo.py`, noch nicht portiert (nicht im Build). Paketweise nach
  `src/main/java` holen. Für große Zwischenstände, die noch nicht bauen: Ordner `wip/java` und
  `./gradlew :tconstruct3:compileJava -Pwip` (Build-Schalter in `build.gradle`).
- Gekennzeichnete Lücken im Code: `grep -rn "TODO 27[e-k]" src/main/java`.

## Für die nächsten Teile

- **Aus 27e offen:** Modifikator-Daten, die `data-enabled.txt` mit `!` ausschließt (je Teil wieder freischalten,
  Grund steht dabei), `tinkering/tags/modifiers/`, Modifikator-Rezepte (Rezeptdaten aus, brauchen 27g/27h),
  `ToolInventoryCapability.menuFactory = ToolContainerMenu::new` (27h), EFLN-Explosion (27j, `ProjectileExplosionModule`),
  Flasche/Bottle der Trank-Flüssigkeiten in `TagPredicate.legacyTag` (27g), `LayoutIcon` baut beim Laden einen
  `ItemStack` (vor dem Einschalten der Tisch-Layouts in 27g auf `ItemOutput` umstellen), BlockItem-Prüfung von
  `BlockItemProviderModule` (entfiel mit `ItemOutput`), `TinkerModifiers`/`TinkerTables` aus dem Original ergänzen.
- **Aus 27f2 offen (Client):** Block-Modell-Lader `tank`, `fluid_texture` (27i), `material_block`, `gui`
  (`UniqueGuiModel`, 27g) – ihre Modelldateien geben bis dahin „Failed to load model“ im Client-Log; Modifikator-
  Modelle `trim`/`banner` (in `todo/java/.../library/client/modifiers`), `overslime`, `slimeskull`, `smashing_fluid`
  mit 27h in `LibraryClientEvents` bzw. den Werkzeug-Client-Events registrieren; `ToolModel.registerSmallTool` für die
  Gieß-/Schmelz-Anzeigen (27i); Item-Tints (Schleimgras, -blätter …) als eigene `items/*.json` mit ihren Blöcken
  (Ausnahme in `ImportTagAssets.writeItemDefinitions` ergänzen, sonst doppelt im Jar); `GeneratePartTexturesPacket`/Sprite-Transformer (nur für
  Addon-Materialien); `MaterialItem.verifyTag` (27h). Werkzeuge rufen `ToolStack.from` beim Zeichnen: auf
  Nicht-Werkzeugen (Test-Stöcke mit `item_model`) warnt das bei jedem Bild, mit echten Werkzeugen nicht.
- **Rezept-Daten:** eingeschaltet ist nur `recipe/tools/materials/` (47 Dateien mit `!` aus, Items/Flüssigkeiten von
  27g–27j). Mit jedem Teil die passenden Rezept-Ordner einschalten und die Ausschlüsse abbauen: Server starten,
  `>> Errors in element …` unter `Registry loading errors` im Log sammeln (26.3 bricht sonst den Start ab).
  `IDisplayCraftingTinkering`/`VanillaFilteredRecipe` sind portiert, aber ohne JEI-Plugin (27k).
- **27g2 (Client der Tische):** Bildschirme im echten Client prüfen (Maus/Tasten auf SDL3, Widgets, Transparenz über
  `ElementScreen.drawColored`), `MaterialBlockModel`/`UniqueGuiModel` (Ambosse, Fake-Block, `gui`), `items/tinkers_chest.json`
  mit Dye-Tönung, `TinkerClient` (todo: Soul-Glass-Overlay), Fluid-Transparenz (`FluidClientEvents`).
- **Aus 27g offen:** Befehle `shared/command` (todo, 27h), Bücher (`TinkerBookItem.books`, 27k), Brau-Rezepte mit
  Schleimblöcken (27j, als `recipe/brewing`-Daten wie die Flaschen), `GuiUtil.renderFluidTank` (27i), Gießrezepte bauen
  beim Laden `ItemStack`s (`ItemCastingRecipe`, 27i: encyclopedia/mighty_smelting ausgeschlossen), Effekte der
  Modifikatoren (`TinkerEffects.bleeding` usw., Platzhalter bis 27h), `FluidDataSerializer` (27h).
- **27h2 erledigt (Client):** offen: Tank im Werkzeug-Inventar (27i), Tinkers-Köpfe des Schleimschädels (27j),
  Palette `trims/color_palettes/trim_palette` der importierten Atlanten auf 26.3 (`trim_base`?), Client-Sichtprüfung
  von Angelhaken, Flüssigkeitsstrahl, Werkzeug-Inventar, Tasten, Ladebalken, Abbau-Umrissen. Aus 27h weiter offen:
  `mob_equipment`, Befehle `shared/command` (27k), Punch-Knockback an Vanilla-Pfeilen, `Config.toolTweaks`,
  `verifyTagAfterLoad` (27k).
- **27i erledigt:** offen: Flüssigkeit im Tank-Item-Modell (eigenes Item-Modell mit `TinkerSprites.fluidQuads` statt
  `tconstruct3:gui`), Flüssigkeitsfläche von Abfluss/Steuerung (1.20.1 `FluidTextureModel`, jetzt `mantle:retextured`),
  Abkühl-Einblendung des Gussstücks (1.20.1 `CastingItemRenderTypeBuffer`), Fehlerblock durch Wände (`ERROR_BLOCK`),
  `maxSmelteryItemQuads` zählt Items statt Quads; Client-Sicht: Schmelzerei-/Legierer-Bildschirm, Kanal, Kanonen,
  Werkzeug-Tank. `mob_equipment`/Befehle weiter 27k.
- **27j:** `trim_material` (16) auf das 26.3-Format; `EnderSlimeTeleportEvent` (todo, braucht `EnderSlimeEntity`);
  Geoden-Klänge (`Sounds` mit `GeodeItemObject.BudSize` sind da); `minecraft:geode`/`ore`/`tree`-Features prüfen.
- **27k erledigt:** 1.4.3 nur in Legacy (Features, Dorfhäuser, Code-Rezepte, Spielerereignisse), Ausblenden über
  `HexxitWorldType.exclusiveNamespace` (Kreativ-Tabs `worldgen152/client/WorldTypeVisibility`, JEI
  `worldgen152/compat/WorldTypeJeiPlugin`), Handbücher (`library/client/book`), Befehle `/tconstruct3`, Schleimbäume für
  TreeCapitator. Offen: Bauwerk-Vorschau im Buch (`mods/mantle/todo-27k`, braucht Bild-im-Bild-Renderer), Befehle
  `generate …` (Datagen-Werkzeuge, in `todo/java`), `Config.toolTweaks`, `verifyTagAfterLoad`, Händler-Werkzeuge (27j),
  Extra-Herzen von Mantle (`mods/mantle/todo-27k`). Im Client gesehen: Abschnitts-Symbole „Tier 1 General/Ranged“ und
  „Basic Ammo“ im Buch-Index sehen nach Platzhalter aus (prüfen); Trank-Flüssigkeiten (`tconstruct3:potion`) in JEI
  magenta.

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
- Blockmodelle `tconstruct3:block/slimy_mud_*` fehlen im Client-Log (Modell-Lader/Assets prüfen).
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
