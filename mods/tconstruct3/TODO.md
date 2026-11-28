# Tinkers' Construct 3.12.1 – offen (Teil 27)

Stand nach 27g (Tische, gemeinsame Inhalte, Flüssigkeiten). Ausführlich: Skill `tinkers3-263`, Bericht des Konverters `tools/convert_report.md`.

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
- **27h (Werkzeuge):** `ModifiableItem` (todo; Item-API von 26.3: `use` → `InteractionResult`, Attribut-Komponente,
  Enchantments, Haltbarkeit über `minecraft:max_damage`, das `ToolStack.setStats` schon setzt), Rüstung/Fernkampf
  (`library/tools/item/{armor,ranged}`), `IndestructibleItemEntity`, `ArmorUtil`, Material-Blöcke
  (`library/tools/part/block`), `TinkerTools`/`TinkerModifiers` an Stelle der Platzhalter (Registrierungen der
  Definitionsmodule stehen schon in `TinkerTools.registerSerializers`). In Legacy-Welten fehlen alle Definitionen:
  „Missing tool definition“ dann nicht als ERROR loggen (oder Prüfung über `HexxitWorldType`).
  `MobEquipment` baut beim Laden `ItemStack`s → vor dem Einschalten von `mob_equipment` auf ersten Gebrauch umstellen.
- **27i:** Gussformen `PartCastItem`, `CastItemObject`, `ItemDeferredRegisterExtension.registerCast` (todo),
  `smeltery`-Pakete im `TinkerNetwork`, Platten-Attrappen im Teile-Tab. Komponente `tconstruct3:tank` (Konverter
  vorläufig) festlegen.
- **27j:** `trim_material` (16) auf das 26.3-Format; `EnderSlimeTeleportEvent` (todo, braucht `EnderSlimeEntity`);
  Geoden-Klänge (`Sounds` mit `GeodeItemObject.BudSize` sind da); `minecraft:geode`/`ore`/`tree`-Features prüfen.
- **27k:** Integrated-Features von 1.4.3 abschalten; JEI/Kreativ-Tabs über `HexxitWorldType.onClientChange` neu
  aufbauen (der Teile-Tab `tconstruct3:tool_parts` ist in Legacy noch sichtbar).

## In 27d gestrichen (in 3.12.1 veraltet oder doppelt)

- `json/condition` (`TagNotEmptyCondition`, `TagIntersectionPresentCondition`, `TagDifferencePresentCondition`):
  zum Entfernen markiert, in den Daten unbenutzt (Mantle-Bedingungen statt dessen).
- `json/loot/TagPreferenceLootEntry`: zum Entfernen markiert (`mantle:tag_preference`).
- `json/loot/HasLootContextSetCondition`: gleich wie `mantle:has_context_set`; `TinkerCommons` registriert Mantles
  Codec zusätzlich unter `tconstruct3:has_context_set` (1× in den Daten).
- `common/recipe/LoadableFinishedRecipe` (Datagen).
- `Config`: „Feuer-/Explosionsschutz auf alle Slots“ (Enchantment-Slots sind in 26.3 Daten, ggf. 27h als JSON).
