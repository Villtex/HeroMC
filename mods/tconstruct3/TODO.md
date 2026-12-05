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

- Trims an den Vanilla-Rüstungs-Icons (T5 entschieden: Abweichung, siehe Abschnitt T5). Sichtprüfung der Rüstung am Körper in T12.
- `GeneratePartTexturesPacket`/Sprite-Transformer: nur für Addon-Materialien, bewusste Abweichung (nicht portiert).
- Bauwerk-Vorschau im Buch (T6). Client-Sichtprüfung der Bildschirme, Modelle, JEI-Kategorien (T12).

## T5 (Gameplay-Reste)

- **EFLN-Explosion:** wieder Kugel-Form. `CustomExplosion.calculateHitBlocks` ersetzt die Blockliste der Vanilla-
  `ServerExplosion` über `ExplosionEvent.Detonate` (NeoForge ruft es mit genau der Liste auf, die danach zerstört und
  angezündet wird); `EFLNExplosion` rechnet die Kugel wie 1.20.1 (Widerstand über den Rechner der Explosion). Gilt auch
  für `ProjectileExplosionModule` (EFLN-Markierung).
- `EntityMovementChangePacket` registriert (wird auch im Original nirgends verschickt).
- `EnderSlimeTeleportEvent`: Ender-Schleim löst es über `TeleportHelper` aus, Abbrechen wirkt; Listener gibt es auch
  im Original keine.
- **Kuchen:** Effekt-Tooltip über ein eigenes BlockItem (`TinkerGadgets.CAKE_ITEM` → `FoodCakeBlock.appendHoverText`).
- **Huckepack:** Symbol je Stufe über `gadgets/client/CarryEffectClientExtension` (`IClientMobEffectExtensions`,
  Sprites `tconstruct3:mob_effect/carry*` im GUI-Atlas).
- **Geoden-Klänge** und **Features geode/ore/tree:** waren schon portiert (`Sounds.makeClusterSounds` je Knospengröße);
  Feature-JSON wie Vanilla 26.3, am Server mit `place feature` geprüft.
- **Punch an Vanilla-Pfeilen:** Stärke als Entity-Daten `tconstruct3:punch` am Pfeil (`PunchModule`), Rückstoß wie
  Vanilla `doKnockback` in `LivingDamageEvent.Post` (deckt auch Enderference ab).
- **Werkzeug-Inventar** öffnet wieder (`ToolContainerMenu` direkt wie im Original, `menuFactory` entfernt).
- **Kreativ-Tab:** `TinkerModifiers.addTabItems` und `ModifierCrystalItem.addVariants` eingehängt.
- **Abweichung `generate …`-Befehle:** gestrichen (Datagen-Hilfen für Pack-Autoren), Quellen aus `todo/java` gelöscht.
- **Abweichung `wandererAncientToolWeight`:** Option entfernt; der Händler-Handel ist in 26.3 reine Daten
  (`villager_trade` im Tag `minecraft:wandering_trader/uncommon`) und kennt kein Gewicht.
- **Abweichung Trims an Vanilla-Rüstungs-Icons:** Die Item-Definitionen der Vanilla-Rüstungen wählen das Trim-Modell
  über feste `minecraft:select`-Fälle; Tinkers-Materialien ließen sich nur einhängen, wenn wir alle Vanilla-Rüstungs-
  Definitionen überschreiben (Konflikt mit Ressourcenpaketen und anderen Mods). Das Item-Symbol zeigt deshalb keinen
  Tinkers-Trim; am Körper kommt der Trim über die Ausrüstungs-Schicht.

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
- ~~**EFLN**-Kugel, Paket `EntityMovementChangePacket`, Kuchen-Tooltips~~ erledigt (T5).
- ~~Blockmodelle `slimy_mud_*`~~ erledigt (T3: Item-Definitionen ohne Modell werden beim Import übersprungen).
- Kein `expect.sh`-Lauf für Legacy (Legacy-Generatoren nur um den Tag-Filter `worldgen152:integrated_only` ergänzt;
  Legacy-Server ohne 3.12.1-Inseln, -Kobalt, -Geoden geprüft).

Beim Kompilieren von `wip/java` (world, gadgets) vereinfacht oder weggefallen:
- **Enderman-Kopf** (`EndermanHeadItem`): `isEnderMask` gibt es nicht mehr; Endermen prüfen den Item-Tag
  `minecraft:gaze_disguise_equipment` → `tconstruct3:enderman_head` steht per Daten in diesem Tag (`src/main/resources`).
- ~~**Kuchen**-Tooltip, **Huckepack**-Symbole~~ erledigt (T5); Effekt-Tick läuft in 26.3 nur am Server.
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
  Nicht im Bild geprüft: Schleimschädel mit Tinkers-Köpfen am Spieler, Karten im Rahmen. Klarer Rüstungsständer: T12 geprüft.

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
- T12 im Bild geprüft: Werkzeugbau, Teile-Tausch, Legieren, Entity-Schmelzen, Gießerei, Brennstoff, Schmelzen,
  Modifikatoren, Block-Tags; Hexxit Legacy blendet alles `tconstruct3` aus (JEI-Suche `@tconstruct3` leer).
  Noch nicht im Bild: Abtrennen, Teilebauer, Arbeitstisch, Werkbank-Erweiterungen, Transfer-Knöpfe, Tank-Klick.
- **Brennstoff-Dauer am Client (T12, erledigt):** Der Brennwert ist in 26.3 ein `context_int_provider` der
  Server-Registry und am Client nicht auflösbar. `smeltery/network/SyncFuelDurationsPacket` rechnet ihn beim Login und
  bei `/reload` (OnDatapackSyncEvent) für alle Items mit `cooking_fuel` in einem Heizer (ohne Schnellkochen) aus und
  schickt ihn; `FuelHelper` nimmt am Client diese Werte (sonst 200 Ticks). JEI „Smeltery Fuel“ zeigt Holzkohle 80 s.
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
  zweite Händler. Preis frei gewählt (Original nicht zur Hand), `Config.wandererAncientToolWeight` in T5 entfernt.
- **Trim-Materialien:** 16 × `trim_material` im 26.3-Format (`palette_id` `tconstruct3:trim/<name>`, Konverter), Paletten
  nach `textures/palettes/trim/` und Atlanten auf `minecraft:trim_base` (ImportTagAssets), `provides_trim_material` an den
  Barren/Kristallen (`TinkerMaterials.addTrimMaterials`). Am Server geprüft (Kobaltbarren → `tconstruct3:cobalt`).
  Vanilla-Rüstungs-Icons ohne Tinkers-Trims: Abweichung (T5). Sichtprüfung am Körper in T12.
- **verifyTagAfterLoad:** Werkzeuge und Teile im Inventar und in der Endertruhe beim Einloggen und nach Daten-Reload
  (`ToolEvents.verifyTools`); Stapel in Kisten erst beim Benutzen.
- **Config.toolTweaks:** entfällt (Feuer-/Explosionsschutz-Slots sind in 26.3 Verzauberungsdaten).
- **Extra-Herzen** (Mantle): portiert, im Client geprüft (60 Leben = eine gelbe Reihe, Absorption darüber).

## T12 – Client-Sichtprüfung

Im Client geprüft (Testserver, Integrated): alle Tische, Ambosse, Arbeitstisch, Kisten, Schmelzer, Legierer, Gießtisch/
-becken, Laterne, Tanks, Messgeräte als Blockmodell; Bildschirme von Werkbank-Station, Teilbauer, Tüftlerstation, Amboss,
Arbeitstisch, Tüftler-/Teilekiste, Schmelzer, Schmelzerei; Schmelzerei-Inhalt, Hahnstrahl in das Becken (die Hahn-Hitbox
ist wie im Original ein hohles Rohr), verbundenes Klar-/Seelen-/Seared-Seelenglas und Scheibe, Reisende-, Platten- und
Schleimrüstung am Ständer, Klarer und Knochen-Rüstungsständer, Werkzeuge mit Materialfarben in JEI, Buch „Materials and
You“ mit den Symbolen „Tier 1 General/Ranged“ und „Basic Ammo“.
Behoben: Kreativinventar stürzte ab (Muster doppelt im Reiter „General“, dadurch fehlte der Reiter auch in JEI);
Schmelzerei-Bildschirm abgedunkelt und mit dem Hauptfenster über dem Seiteninventar (26.3 ruft `extractBackground`
außerhalb des Positions-Tauschs von `MultiModuleScreen`); unübersetzte Einheiten im Flüssigkeits-Tooltip
(`gui.tconstruct.fluid.*`, auch `stat.tconstruct.slot` und Buch-Suffixe: ImportTagAssets benennt jetzt Lang-Schlüssel in
allen JSON-Assets um).
## T12b (Client, Testserver Integrated)

Im Bild geprüft: Gauge-Tooltip im HUD („Molten Iron … Capacity“, Mantle-Block-Tags eingeschaltet), Flüssigkeit im Werkzeugkopf
(Item-Modell, `TinkerSprites`), Kanal mit Lava (Hahn unter Tank, Redstone), Ladebalken am beschädigten Werkzeug, Kanonen
(Seared Fluid Cannon mit Lava feuert, Feuer-/Lava-Effekt am Ziel sichtbar), Werkzeug-Inventar (Reisende Weste öffnet 2×9-Fenster),
Abbau-Umriss des Hammers (3×3, mit anderem Werkzeug nur 1 Block), Angelhaken mit Schnur und Köder im Wasser, Karten im
Rahmen (Gold, Diamant, Klar, Manyullyn, Netherit, Invertiert-Gold), Schleimschädel am Spieler und Ständer (Blaze, Husk, Spinne,
Zombie-Piglin, Knightmetal-Kanonenkopf; Kopf mit Schleimfarbe getönt), Foundry-Bildschirm (Controller, 2×3 Seitenfenster, Tank-Tooltip
„Capacity: 600 ingots“) und Heizer-Bildschirm, JEI: Abtrennen („Severing“), Teilebauer, Arbeitstisch, Werkzeugstation,
Werkbank-Erweiterungen (Werkzeug-Rezepte).
Behoben: JEI „Severing“ zeigte „?“ statt der Mob-Figur (`EntityIngredientRenderer`: 26.3 wirft bei nicht gesetzter
Entity-ID, jetzt Dummy-ID), Rechtsklick mit Gegenstand in der Hand öffnete die Taschen der Weste (`ClientInteractionHandler`
prüft jetzt `event.getItemStack().isEmpty()`; nach Neubau im Bild bestätigt, siehe unten).
Nur im Code geprüft: Tasten Z (Helm) und I (Hose) in `ToolClientEvents` (Standard `key.keyboard.z`/`i`), Bogen-Spannen.
Nicht im Bild: Legierer-Bildschirm (der Legierer hat keinen eigenen, er arbeitet an Tanks), Foundry mit Inhalt, Werkzeug-Tank
Befüllen im Spiel (nur per Daten gesetzt), Transfer-Knöpfe und Werkbank-Erweiterung „Teilebauer“-Pfeile in JEI.

Noch offen: Bauwerk-Vorschau im Buch (`mods/mantle/todo-27k`, braucht Bild-im-Bild-Renderer mit Vorlagen-Welt, T6).

## T12c (Client, Testserver Hexxit Integrated)

Im Bild geprüft: Foundry mit Inhalt. Controller-Bildschirm mit drei Metallen (Eisen, Gold, Kupfer als Schichten, Tooltip
„111 blocks / 1 ingots“, Fortschrittsachse links als feine Strichleiste) und Block-Renderer von innen (Metalloberfläche im
Innenraum). Aufbau: `fill … tconstruct3:scorched_bricks hollow` 9x6x9, Controller `foundry_controller[facing=north]` in der
Wandmitte, nach `setblock` einmal neu setzen; Inhalt per `data merge block … {tank:{fluids:[{id:"tconstruct3:molten_iron",amount:90000}]}}`.
Offen/Beobachtung: Die blauen Strichmarken links am Tank des Foundry-Bildschirms (verschieden lang, bei Füllungen sichtbar)
nicht gegen das Original verglichen; sie sehen wie eine Tank-Skala aus.
