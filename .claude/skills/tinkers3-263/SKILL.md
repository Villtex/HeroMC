---
name: tinkers3-263
description: Beim Arbeiten an Tinkers' Construct 3.12.1 und Mantle (mods/tconstruct3, mods/mantle, Teile 27a–27k) benutzen – Mod-ID tconstruct3 neben 1.4.3 (tconstruct), Quellen vom Tag holen, Daten-Konverter convert_data.py und sein Bericht, Daten ordnerweise einschalten (data-enabled.txt), Welttyp-Regel (1.4.3 nur Hexxit Legacy, 3.12.1 nur Integrated) in Daten und Code über worldgen152:world_type und HexxitWorldType, Assets aus dem Tag mit umbenanntem Namensraum. Ab 27d: Werkzeugdaten als Datenkomponenten (ToolStack, ToolDataComponents), Tinkers-IDs als ResourceId mit .location(), Ersatz für LazyOptional/Tier/Capabilities, Platzhalter TinkerTools/TinkerCommons, große Ports stufenweise mit -Pwip und die Lombok-Falle bei Fehlern im Klassenkopf. Ab 27e: Modifikator-Module, Werkzeug-Capabilities über ItemAccess, keine ItemStacks beim Datenladen (ItemOutput, LazyTagHolderSet), Ausschlüsse in data-enabled.txt. Auch für Client-Code von Mantle/Tinkers auf 26.3: GUI-Umbau (tools/gui_to_extract.py), Bildschirme, Handbücher, Modell-Lader und Blockstate-Modelle, Flüssigkeits-Modelle, Block-Renderer mit Submit-Pipeline. Ab 27f: Rezept-Typen (Serializer mit Typ, eigene Zutaten als ICustomIngredient, Werkbank-Rezepte mit Codec, fehlende Tags/Items brechen das Laden ab). Ab 27f2: Item-Modelle der Tinkers-Items (items/*.json aus dem Asset-Import, tconstruct3:tool/material, TinkerSprites, Prüfen mit item_model-Stöcken). Ab 27g: Block-Entities mit Item-Komponenten (Textur, Material, Farbe, Inhalt), Item-Handler über Mantle ItemHandlers, Tags mit optionalen Einträgen, Nahrung als Consumable, Brauen/Kessel/Oxidieren/Brennwert als Daten, Flüssigkeits-Layer/-Tönung, umgekehrte Flüssigkeiten. Ab 27h2: Rüstung zeichnen (TinkerArmorLayer, Ausrüstungs-Asset), Entity-Renderer, eigene ItemDisplayContext als Enum-Erweiterung, fehlende Netzwerk-Pakete. Ab 27i: Forge-Capabilities von Block-Entities (Brücke TinkerCapabilities), Item-Flüssigkeiten über ItemFluidHandlerAdapter, onRemove/neighborChanged-Ersatz, Block-Entity-Renderer mit Render-State, leere Rezept-Eingaben und RecipeMap, Ausschlüsse aus dem Log erzeugen.
---

# Tinkers' Construct 3.12.1 + Mantle auf 26.3 (Teil 27)

## Zwei Versionen, ein Spiel

| | 1.4.3 (Teil 25) | 3.12.1 (Teil 27) |
|---|---|---|
| Mod-ID | `tconstruct` (`mods/tconstruct`) | `tconstruct3` (`mods/tconstruct3`), Bibliothek `mantle` (`mods/mantle`) |
| gilt in | Hexxit Legacy | Hexxit Integrated (jeder andere Welttyp) |
| Paket | `tconstruct` | `slimeknights.tconstruct`, `slimeknights.mantle` (Originalnamen behalten) |

Beide sind immer registriert. **Daten:** Ladebedingung `{"type":"worldgen152:world_type","legacy":true|false}` als
erstes Element von `"neoforge:conditions"`. **Code:** `hexxit.worldgen152.HexxitWorldType`:
- `isLegacy(MinecraftServer)`, `isLegacy(Level)` (Client-Level: was der Server geschickt hat)
- `clientLegacy()` (Paket `worldgen152:world_type` beim Betreten; vorher und nach dem Verlassen `true`)
- `onClientChange(Consumer<Boolean>)` für Client-Caches
- seit 27k: `exclusiveNamespace(ns, legacy)` + `hiddenOnClient(ns|stack)` – Kreativ-Tabs und JEI blenden einen
  Namensraum in der anderen Welt aus (generisch in `worldgen152`, kein Code je Mod). 1.4.3-Code fragt
  `tconstruct.TConstruct.active()` (Server-Welt, sonst Client-Wert).
Ereignis-Handler, die ohne Daten wirken, prüfen zuerst den Welttyp und tun in der falschen Welt nichts.

1.4.3-Seite: `mods/tconstruct/tools/legacy_condition.py` setzt `legacy:true` an Rezepte, Entity-Beute,
Fortschritte, Beute-Modifier (`gen.py` ruft `with_condition` in `write()`). Block-Beute, Tags, Dorfbewohner-Handel,
Biom-Modifier/Features (Integrated-Features aus 26b/26c) bleiben ohne Bedingung; die Features fallen erst in 27k weg.
Achtung: `gen.py` ist hinter den Handänderungen von 26b/26e zurück – **nicht neu laufen lassen** (löscht c:-Tags,
Integrated-Features); stattdessen `legacy_condition.py` nach Handänderungen ausführen.

## Quellen und Assets

```
python3 tools/reference_tc3.py     # .reference/tc3/{tconstruct,mantle,mantle-1.21} (git, flach, nicht im Repo)
```
- `tconstruct` = Tag `v3.12.1.231`, `mantle` = `v1.11.117` (maßgeblich), `mantle-1.21` = Zweig `1.21` (NeoForge 1.21.1,
  Datenkomponenten; nur als Hilfe beim Umbau).
- Assets holt der Build (`buildSrc/.../ImportTagAssets.groovy`, Einstellungen `tag_assets_*` in `gradle.properties`):
  `src/{main,generated}/resources/assets` → `build/generated/tag-assets`, dabei `assets/tconstruct/` → `assets/tconstruct3/`,
  `tconstruct:` → `tconstruct3:` in Textdateien, in Sprachdateien die Schlüssel (`item.tconstruct.x` → `item.tconstruct3.x`).
  Im Code also immer `TConstruct.MOD_ID`/`getResource`, nie `"tconstruct"` als Text.

## Daten: Konverter

```
python3 mods/tconstruct3/tools/convert_data.py
```
schreibt `mods/tconstruct3/src/converted/data/**` und `mods/mantle/src/converted/data/**` (eingecheckt, komplett neu
geschrieben) und den Bericht `mods/tconstruct3/tools/convert_report.md`. Regeln stehen oben im Skript; das Wichtigste:
- Ordner 26.3 (`recipe`, `loot_table`, `advancement`, `structure`, `tags/item` …), `data/forge/tags` → `data/c/tags`,
  `forge:`-Tags → `c:` (Tabelle `TAG_RENAME`), `forge:`-Typen → `neoforge:`/`minecraft:` (`FORGE_IDS`, auch Attribute).
- Zutaten: `{"item"}`→`"id"`, `{"tag"}`→`"#tag"`, eigene Typen → `{"neoforge:ingredient_type": "tconstruct3:…", …}`
  (nur unter den Schlüsseln `ING_KEYS`). Flüssigkeits-/Mengen-Objekte (`fluid`, `amount`, `amount_needed`) bleiben in
  Mantle-Form → die Mantle-Lader (27b) lesen sie so.
- Ausgaben `{"item","count","nbt"}` → `{"id","count","components"}`; Tag-Ausgaben `{"tag",…}` bleiben (Mantle `ItemOutput`).
- NBT → Komponenten über `nbt_to_components` (`tic_*` → Werkzeug-Komponenten von 27d, `Material` → `tconstruct3:material`,
  `tic_display`/`tic_broken` → `{}`; `tank` noch vorläufig, 27i), Unbekanntes → `minecraft:custom_data` + Bericht.
- Beute/Fortschritte/Prädikate im 26.3-Format (`condition`/`modifier`/`type`, `minecraft:entity_type` …); eigene
  Item-Prädikate (`tconstruct:tool_stack`) → `"predicates": {"tconstruct3:tool_stack": …}` (als Item-Sub-Prädikat
  registrieren, 27d/27e).
- Welttyp-Bedingung `legacy:false` an allem in `gated()`: Rezepte, Nicht-Block-Beute, Fortschritte, Beute-Modifier,
  Biom-Modifier, Struktur-Sets, `tinkering/**`, `mantle/**`. `forge:conditional` → eine Datei je Alternative (`_alt1` …).
- Strukturvorlagen `.nbt` werden gelesen, Namen umbenannt, neu geschrieben.
Regel ändern → Skript laufen lassen → `git diff --stat` und Bericht ansehen. Nicht von Hand in `src/converted` ändern.

## Daten einschalten

`mods/<mod>/data-enabled.txt`: Pfad-Präfixe (z. B. `data/tconstruct3/tinkering/materials/`), nur diese kommen ins Jar
(Build-Task `convertedData`). Ein Teil schaltet ein, was sein Code liest **und** wofür alle Registry-Einträge
existieren – sonst bricht der Serverstart in Integrated ab (unbekannte Items in Rezepten/Tags). Tags erst einschalten,
wenn alle genannten Items/Blöcke registriert sind (Tags kennen keine Bedingung).
Zeilen mit `!pfad` schließen Dateien eines eingeschalteten Ordners wieder aus (seit 27e: Modifikatoren, deren Module
oder Items erst später kommen; Grund als Kommentar). Liste erzeugen: Server starten, `Failed to load … tconstruct3:x`
aus dem Log sammeln, nach Ursache gruppieren (unbekannter Loader → Teil des Loaders, fehlendes Item → dessen Teil).

## Prüfen

- Legacy/Integrated am Testserver: Skill `integrated-263` (`level-type=hexxit\:legacy`, Welt löschen).
- Rezept da/nicht da: Crafter + RCON (Skill `server-tests-263`), z. B. 1.4.3 `tconstruct:alubrass_ingot` aus 9
  `tconstruct:alubrass_nugget`: in Legacy ein Barren, in Integrated nichts.
- Log: `grep -c "worldgen152:world_type\|Couldn't parse" run/server/logs/latest.log` – keine Fehler der Bedingung.

## Tinkers-Bibliothek (seit 27d, `mods/tconstruct3/src/main/java/slimeknights/tconstruct/library`)

- **Werkzeugdaten = Komponenten** (`library/tools/nbt/ToolDataComponents`): `tconstruct3:materials|upgrades|modifiers|
  stats|multipliers|persistent_data|volatile_data|broken|display|material`, Werte in der NBT-Form von 1.20.1. `ToolStack`
  hält den `ItemStack` (`ToolStack.from(stack)` schreibt direkt hinein, `copyFrom`/`createTool` auf einer Kopie);
  `getPersistentData()` ist eine Kopie mit Änderungs-Hörer → nach `put…` steht es im Stack. Listen, die man aus
  den Daten holt und **in place** ändert, werden nicht zurückgeschrieben: wieder `put` aufrufen. Nie `stack.getTag()`
  – Schnellzugriffe ohne ToolStack in `ModifierUtil` (`getModifierLevel`, `checkVolatileFlag` …).
- **IDs:** `MaterialId`, `ModifierId`, `ToolStatId`, `MaterialStatsId`, `Pattern` sind `ResourceId` (hüllt einen
  `Identifier`, der in 26.3 final ist): `.location()` für Registries/Pakete/`Util.makeTranslationKey`;
  `fix_by_errors.py` setzt es von selbst. `Modifier`/`MaterialStatType` sind kein `IdAwareObject` mehr.
- **Ersatz für Weggefallenes:** `library.utils.LazyOptional` (forge_to_neo stellt um), `library.utils.Tier` +
  `TierSortingRegistry` (Ernte-Stufen über `incorrect_for_*_tool`-Tags), Entity-Daten als Attachments
  (`TinkerDataCapability.get(entity)` statt `getCapability(CAPABILITY)`, Register `ATTACHMENT_TYPES`),
  Werkzeug-Capabilities `ToolCapabilityProvider` mit `ItemCapability` (Provider + `registerCapability` +
  `registerItems` in `RegisterCapabilitiesEvent`), Enchantments in Hooks als `ResourceKey<Enchantment>`
  (`EnchantmentModifierHook.toMap/setEnchantments`), Attribute als `Holder<Attribute>`, Schaden über
  `ToolAttackUtil.hurt(entity, source, dmg)` (26.3 `hurt` ist void), `ModifierUtil.SHIELD_BLOCK`,
  `ModifierSets.isInSet`, `ArmorModuleBuilder.ARMOR_TYPES` (die vier Rüstungsteile; `ArmorType.values()` hat BODY).
- **Platzhalter:** `tools/TinkerTools`, `shared/TinkerCommons`, `shared/TinkerEffects` enthalten nur, was die
  Bibliothek braucht (Verweise per `RegistryObject.create`, Lader-Registrierungen). Der jeweilige Teil ersetzt sie
  durch das volle Original und behält die 26.3-Teile daraus.
- **Testen ohne Werkzeug-Items:** temporärer Befehl mit `ToolDefinition.create(id)` (vor dem Datenladen) und
  `ToolStack.createTool(Items.STICK, definition, MaterialNBT.of(...))`, Stack in eine Kiste, `save-all`, Neustart.

## 26.3-Muster aus 27e (Modifikatoren)

- **Kein `ItemStack` beim Datenladen** („Components not bound yet“, Serverstart bricht ab): Felder als Mantle
  `ItemOutput` (baut den Stapel beim ersten `get()`), nie `ItemStackLoadable` in Daten-Records. Tags in statischen
  Zutaten: `LazyTagHolderSet.ingredient(tag)` statt `Ingredient.of(tag)` (`forge_to_neo.py` stellt um).
- **Item-Capabilities von Werkzeugen** bekommen einen `ItemAccess`: `ToolAccessHandlers` ändert eine Kopie und
  tauscht sie per `access.exchange(..., transaction)` zurück. Menüs/Code mit dem echten Stapel nutzen direkt
  `new ToolInventoryCapability(() -> ToolStack.from(stack))`.
- **Ersatz:** Heilen `EffectCures`, Attribut-Modifikatoren `AttributeIds.of(uuid)`, Item-NBT Mantle `ItemNbt`,
  Rechte `MantleCommand.hasPermission(player, 2)`, Explosionen `CustomExplosion` (Rechner statt Unterklasse).
- **Rezepte:** `RecipeType getType()`/`RecipeSerializer getSerializer()` als Rohtyp (`fix_by_errors.py`), Werkbank-
  Rezepte mit `CraftingInput`, `CustomRecipe()` ohne Argumente, ID selbst halten.
- **Konverter:** `tool`/`match` in `tinkering/**` sind Prädikate; Attribut-IDs/-Operationen auf 26.3 (nur in
  Objekten mit `attribute`, Tinkers-Stat-Operationen behalten `multiply_base`).
- **Testen ohne Werkzeuge:** Stat-Boni greifen nur bei Items in `tconstruct3:modifiable/*` – im Test einen Welt-
  Datapack mit `minecraft:stick` in diesen Tags anlegen (`datapack enable "file/…"`, `reload`).

## 26.3-Muster aus 27f (Rezept-Typen)

- **Typ je Serializer:** Mantle `TypeAwareRecipeSerializer` ist ein Handle neben dem 26.3-`RecipeSerializer` (Record):
  `LoadableRecipeSerializer.of(loader, type)` legt es unter `TYPED_SERIALIZER` in den Kontext; das Rezept gibt
  `serializer.serializer()` aus `getSerializer()` zurück. Lombok-Felder `RecipeType`/`RecipeSerializer` als Rohtyp.
- **Eigene Zutaten** = `ICustomIngredient` + `RecordLoadable`, Typen in `library/recipe/ingredient/TinkerIngredients`
  (JSON `{"neoforge:ingredient_type": "tconstruct3:material", …}`, verschachtelt über `"match"` oder `"item"`/`"tag"`).
  `Ingredient.EMPTY` → `IngredientLoadable.empty()`, Vergleich `EmptyIngredient.isEmpty(i)`; `instanceof X` →
  `i.isCustom() && i.getCustomIngredient() instanceof X`; `Ingredient.of(tag)` → `LazyTagHolderSet.ingredient(tag)`.
- **Werkbank-Rezepte mit Zusatzfeldern** (`ShapedMaterialsRecipe`): eigener `MapCodec` aus `Recipe.CommonInfo`,
  `CraftingRecipe.CraftingBookInfo`, `ShapedRecipePattern.Data` (Tasten für `"parts"`), `ItemStackTemplate` plus
  `StreamCodec`; Speichern als JSON nicht nötig (kein Datagen). `getSerializer()` als Roh-Cast.
- **26.3 bricht das ganze Laden ab**, wenn ein Rezept ein unbekanntes Item, eine unbekannte Flüssigkeit oder ein
  Tag nennt, das niemand anlegt (`Registry loading errors` im Log, Server stoppt). Mantles `IngredientLoadable` macht
  `"#tag"` deshalb lazy (auch in Listen, `neoforge:difference/intersection/compound`). Unbekannte Items/Fluide: Datei
  mit `!` in `data-enabled.txt` ausschließen; Liste aus dem Log (`>> Errors in element …`) erzeugen.
- **Auch `FluidStack` nicht beim Laden bauen** („Components not bound yet“): Mantle `FluidOutput` baut ihn beim ersten
  `get()`. Flüssigkeits-NBT → Komponenten: `ICastingContainer.getFluidComponents()`, Tränke über `PotionContents`
  (`PotionCastingRecipe.potionComponents/potionId`).
- **Rezepte sind in 26.3 eine Daten-Registry** und entstehen vor allen Reload-Listenern. Caches, die Rezept-
  Konstruktoren füllen (`DuelSidedListener` in `RecipeCacheInvalidator`), leeren sich deshalb nur vorgemerkt beim
  ersten Rezept des nächsten Ladens; sofort leeren (wie 1.20.1 am Server) löscht die frischen Einträge.
- **Platzhalter** `smeltery/TinkerSmeltery`, `tables/TinkerTables` registrieren alle Serializer der Bibliothek und
  verweisen auf Blöcke/Items späterer Teile per `RegistryObject.create` (`.get()` beim `new ItemStack`).

## Große Ports in Stufen (seit 27d)

- Unfertiges nach `mods/<mod>/wip/java`: nur `./gradlew :<mod>:compileJava -Pwip` kompiliert es, der normale Build
  bleibt grün und Zwischenstände lassen sich pushen. Fertig → nach `src/main/java` verschieben.
- **Lombok läuft gar nicht, solange es Fehler im Klassenkopf gibt** (`cannot inherit from final`, fehlende Klassen in
  `extends`/`implements`/Importen): dann fehlen alle generierten Konstruktoren/Getter und es gibt Hunderte
  Folgefehler. Erst diese Fehler beheben (`-XprintRounds` über `-PjavacRounds` zeigt, ob Runden laufen).

## Port-Werkzeuge Forge 1.20.1 → NeoForge 26.3 (seit 27b, auch für Tinkers-Code)

1. Original-Dateien kopieren, `python3 tools/forge_to_neo.py <dir>` (Pakete, `ResourceLocation`→`Identifier`,
   `RegistryObject`→`DeferredHolder`, `ForgeRegistries.X`→`BuiltInRegistries.X`, `ToolAction`→`ItemAbility`,
   `isClientSide`→`isClientSide()`, Forge-Fluid-API → `slimeknights.mantle.fluid.compat`, `NetworkEvent`/
   `NetworkDirection` → Mantle-Shims, `CraftingHelper` → `slimeknights.mantle.util.CraftingHelper`,
   `SimpleJsonResourceReloadListener` → `slimeknights.mantle.data.listener.JsonReloadListener`). Neue Regeln dort ergänzen.
2. Kompilieren: `CI=true ./gradlew :<mod>:compileJava -q > log 2>&1` (alle Fehler, `-Xmaxerrs`), dann
   `python3 tools/fix_by_errors.py log` (NBT-Getter → `getIntOr(k, 0)` usw., `ResourceKey.location()` →
   `identifier()`, `registry.get(id)` → `getValue`, `getHolder` → `get`). Wiederholen, Rest von Hand.
3. Große Pakete stufenweise: noch nicht portierte Quellen in einen nicht kompilierten Ordner (`mods/<mod>/todo/`),
   paketweise nach `src/main/java` holen. So bleibt jeder Zwischenstand baubar.
4. Lombok/JSR-305: `mod_uses_lombok=true`, Mixins: `mod_mixins=<name>.mixins.json` in `gradle.properties`.

Mantle-Ersatz für weggefallene 26.3-APIs (Tinkers benutzt diese):
- **Netzwerk:** `NetworkWrapper` (Pakete im Mod-Konstruktor registrieren), Handler bekommt `NetworkEvent.Context`.
- **Rezepte:** `ICommonRecipe` (`getId`, `getResultItem(RegistryAccess)`, `assemble(C, RegistryAccess)`,
  `getIngredients`, `getGroup`), Eingaben `IRecipeContainer`/`ISingleStackContainer`/`IEmptyContainer` sind
  `RecipeInput`. `LoadableRecipeSerializer.of(loadable[, type])` → `RecipeSerializer` (Record); Rezept-ID beim Laden
  in `ContextKey.ID` (Mixin `PendingRegistrationMixin` → `RecipeIdContext`). Rezepte am Client: `RecipeHelper.recipeMap(level)`
  (nur Typen, die der Server per `OnDatapackSyncEvent#sendRecipes` schickt).
- **Lader:** `JsonReloadListener` (Gson-Form, verwirft Dateien mit falschen `neoforge:conditions`), Registry-Zugriff
  beim JSON-Lesen über `ContextKey.registryOps(context)`; `CodecLoadable` nutzt das.
- **Flüssigkeiten:** `fluid.compat.IFluidHandler`/`FluidTank`; Block/Item-Lookup `FluidHandlers.getBlockHandler`,
  `getItemHandler`; anderen Mods anbieten mit `FluidHandlers.asResourceHandler(tank)` in `RegisterCapabilitiesEvent`.
- **Daten:** Item-NBT → Komponenten (`MantleData`, `LegacyNbt.toComponents` für alte `"nbt"`), `MobType` als
  `slimeknights.mantle.data.predicate.entity.MobType` (über Entity-Tags), Enchantments nur als `ResourceKey`.
- **Registrierung:** `slimeknights.mantle.registration.RegistryObject<T>` ersetzt Forges `RegistryObject` (auf
  `DeferredHolder`; `forge_to_neo.py` stellt den Import um). Mantles Register führen jeden Konstruktor in
  `RegistrationContext` aus, die Mixins `ItemPropertiesMixin`/`BlockPropertiesMixin` setzen damit die Registry-ID
  (26.3 braucht sie vor dem Bauen). Eigene `DeferredRegister` von Tinkers ohne Mantle brauchen `setId` selbst.
- **Keine ItemStacks während eines Reloads** (Item-Komponenten sind erst danach gebunden, „Components not bound yet“):
  Lader mit `ItemOutput` parsen beim ersten Gebrauch (`FluidContainerTransferManager.ensureLoaded`).
- **Item-Fähigkeiten:** `IFluidContainerItem` (statt `initCapabilities`), `ConstantFluidContainerWrapper` ist ein
  `ItemAccessResourceHandler`; Blöcke: `inventory.compat.ItemHandlers`/`fluid.compat.FluidHandlers`.
- **Daten statt Code in 26.3:** Brennwerte `neoforge:furnace_fuels`, Entrinden `neoforge:transformable`,
  Entflammbarkeit `neoforge:flammable`; Schilder hängen an den Vanilla-Typen (`BlockEntityTypeAddBlocksEvent`).
- Tooltips: `TooltipItem`/`BlockTooltipItem` rufen die 1.20.1-Form `appendHoverText(stack, level, List, flag)` auf,
  Unterklassen überschreiben weiter diese.

## Client 26.3 (seit 27c, Mantle-Client; gilt für Tinkers 27f–27k)

- **GUI:** nach `forge_to_neo.py` noch `python3 tools/gui_to_extract.py <dir>` (blit nach Argumentzahl, extract-Methoden,
  Maus/Tasten-Records, 2D-Pose). Danach von Hand: `setColor`/`setShaderColor` → Farbe als letztes `blit`-Argument
  (`ARGB.colorFromFloat`), `RenderSystem` weg, Tooltips sind `setTooltipForNextFrame` in **Bildschirm**koordinaten
  (`pose().transformPosition`). **Textfarbe ohne Alpha wird nicht gezeichnet** (`0x404040`, Farben aus Daten):
  `TextDataRenderer.opaque(c)`. Bildschirmgröße/Slots ändern: Access Transformer von Mantle gilt auch für `tconstruct3`.
- **Module-Bildschirme:** `ModuleScreen.extractBackground` ist leer (kein Abdunkeln je Modul), Slot-Hover über
  `MultiModuleScreen.isHoveringSlot`.
- **Bücher:** Items `{"type":"forge:nbt","item","nbt"}` → `IngredientData.nbtStackFactory` (in 27d für `Material` auf die
  Tinkers-Komponente setzen). Rezeptseiten brauchen Rezepte am Client: Typen mit `OnDatapackSyncEvent#sendRecipes`.
- **Block-Renderer:** `BlockEntityRenderer<T,S>` mit Render-State; Items mit `RenderingHelper.resolveItem` im Extract,
  `renderItem(pose, collector, state, renderItem, light)` im Submit; Flüssigkeiten mit `FluidRenderer.renderCuboids/
  renderScaledCuboid(pose, SubmitNodeCollector, …)` (intern `submitCustomGeometry`, Typ `MantleRenderTypes.FLUID`).
- **Flüssigkeits-Texturen/Tönung** kommen aus `FluidModel` (`FluidRenderer.getModel/getStillSprite/getColor`), nicht aus
  `IClientFluidTypeExtensions`. Mantle registriert Modelle für alle Fluid-Typen mit `mantle/fluid_texture`-JSON.
- **Modelle:** eigene Lader = `UnbakedModelLoader` (NeoForge `ModelEvent.RegisterLoaders`), Vanilla-Teil lesen mit
  `ColoredBlockModel.readVanilla(json, ctx)`, Geometrie als `ExtendedUnbakedGeometry`. Alles, was Welt/Blockentity braucht,
  ist ein Blockstate-Modell (`RegisterBlockStateModels`, `"type"` im Blockstate); der Asset-Import setzt `"type"` für die
  Lader in `ImportTagAssets.BLOCKSTATE_LOADERS` – neue Tinkers-Lader mit Weltbezug (Tank, fluid_texture) dort eintragen.
  Texturwechsel zur Laufzeit: Flächen beim Laden einzeln backen, dann `QuadRetexture.addSwapped` (Vorbild
  `RetexturedModel`, `ConnectedBlockStateModel`). Item-Quads aus Sprites: `MantleItemLayerModel.getQuadsForSprite`.
- **Item-Modelle:** 26.3 braucht `assets/<ns>/items/<id>.json` je Item; Varianten über `minecraft:select`/`condition`,
  dynamische Modelle als eigenes `ItemModel.Unbaked` (`RegisterItemModelsEvent`). Die 1.20.1-Assets haben keine.
- **Fallen** (alle in 27c gefunden): `ItemStack` in statischen Initialisierern von Client-Klassen („Components not bound
  yet“); leere `Ingredient` verboten → `IngredientLoadable.empty()` (`mantle:empty`); eigene Brigadier-Argumente
  registrieren (`ArgumentTypeDeferredRegister`), sonst trennt der Server beim Beitritt („Invalid player data“);
  Entities nie `move()` auf dem Client. Client-Probleme zeigen sich nur im echten Client (Skill `headless-client`).

## Item-Modelle der Tinkers-Items (seit 27f2, `library/client`)

- **Jedes Item braucht `items/<id>.json`:** `ImportTagAssets` schreibt sie aus `models/item/*.json`
  (`tag_assets_item_definitions=true`): Typ `tconstruct3:tool`/`material`/`fluid_container` nach Lader der Kette, sonst
  `minecraft:model`; 1.20.1-`overrides` → `minecraft:condition` auf `tconstruct3:predicate` (`TinkerItemProperties`,
  neue Eigenschaften dort mit `register(id, fn)`). Items mit Tints o. Ä. brauchen eine handgeschriebene Definition:
  dafür in `writeItemDefinitions` eine Ausnahme ergänzen (sonst liegt die Datei doppelt im Jar).
- **Dynamische Modelle:** Block-Modell-Lader liest die alte Datei (`DelegateUnbakedModel`), `ItemModel.Unbaked` holt sie
  mit `TinkerItemModel.find(resolved, X.class)`, Quads entstehen lazy beim Zeichnen (`TinkerItemModel.addLayer`, Cache
  im Modell; Identität für den GUI-Cache anhängen!). Sprites zur Laufzeit über `TinkerSprites` (`AtlasIds.ITEMS`/
  `BLOCKS`, nicht `TextureAtlas.LOCATION_*` – das wirft „Invalid atlas id“); Flüssigkeit in Maskenform:
  `TinkerSprites.fluidQuads`, Sprite tauschen mit Atlaswechsel: `TinkerSprites.swapSprite`.
- **Dateinamen der Texturen** bleiben `…_tconstruct_<material|modifier>` (Namensraum-Abbildung in
  `MaterialRenderInfo.getSuffix`/`ModifierModelManager.getModifierTexture`).
- **Eigene Quads mit `QuadBakingVertexConsumer`:** nach jedem `bakeQuad()` Sprite/Render-Typ/Licht neu setzen (26.3
  löscht sie; Vorbild `MantleItemLayerModel.QuadSink`).
- **Prüfen ohne Werkzeug-Items:** im Client per RCON `give Dev stick[item_model="tconstruct3:pickaxe",
  tconstruct3:materials=["tconstruct3:iron","tconstruct3:wood","tconstruct3:copper"],tconstruct3:upgrades=[{name:
  "tconstruct3:diamond",level:1}]]`, Teile `tconstruct3:pick_head[tconstruct3:material="tconstruct3:cobalt"]`;
  Schnellleiste ausschneiden: `convert shot.png -crop 370x40+455+550 -scale 300% bar.png` (1280×720).

## 26.3-Muster aus 27g (Tische, gemeinsame Inhalte, Flüssigkeiten)

- **Block-Entities:** `saveSynced/loadAdditional` mit `ValueOutput`/`ValueInput`; was 1.20.1 per Item-NBT übertrug, sind
  Item-Komponenten: `applyImplicitComponents`/`collectImplicitComponents`/`removeComponentsFromTag` (Vorbilder
  `RetexturedTableBlockEntity`, `MaterialBlockEntity`, `TinkersChestBlockEntity`, `AbstractChestBlockEntity`). Kein
  `setPlacedBy`/`getCloneItemStack` dafür. Beute: Konverter macht `copy_nbt` zu `copy_components` (Tabelle in
  `loot_function`). Inhalt fallen lassen ohne `InventoryBlockEntity`: `preRemoveSideEffects` → `InventoryBlock.onInventoryRemoved`.
- **Item-Handler:** BE-Handler als `Capabilities.Item.BLOCK` (`InventoryBlockEntity.registerItemCapability` bzw.
  `ItemHandlers.asResourceHandler`); Lesen mit `ItemHandlers.getBlockEntityHandler(be, side)` – liefert unseren
  Original-Handler zurück (instanceof-Prüfungen gehen weiter).
- **Tags:** der Konverter macht Einträge anderer Namensräume optional (`"required": false`) – Tags können vor ihren
  Items eingeschaltet werden. Vanilla-Werkbankrezepte brechen bei fehlenden Tags ab, Mantle-Rezepte nicht.
- **Rezepte am Client:** Typen, die Tische auf dem Client vorhersagen, mit `OnDatapackSyncEvent#sendRecipes` schicken;
  lesen mit `RecipeHelper.recipeMap(level)`. `getRecipeFor` liefert `RecipeHolder`. Werkbank: `asPositionedCraftInput`
  und Reste auf das 3×3-Gitter zurückrechnen (`CraftingStationBlockEntity#takeResult`).
- **Kein ItemStack beim Laden**, auch nicht in Rezept-Konstruktoren (`ShapedRetexturedRecipe` las sein Ergebnis per
  `assemble` → alle Rezepte still als Fehler aussortiert). Ausschluss-Liste nie ungeprüft nach Fehlertext übernehmen.
- **Nahrung:** `TinkerFood.Food(FoodProperties, Supplier<Consumable>)`, `apply(props)` beim Bauen des Items (Effekte
  sind Registry-Einträge). Trinken ohne Nahrung: `Consumables.defaultDrink()`; Tränke: `POTION_CONTENTS` +
  `POTION_DURATION_SCALE` + `usingConvertsTo`.
- **Daten statt Code:** Brauen `recipe/brewing` (`minecraft:brewing`), Brennwert `data_maps/item/furnace_fuels`, Kupfer
  `data_maps/block/oxidizables|waxables` (erzeugen Abschaben/Wachsen/Entwachsen), alles handgeschrieben in
  `src/main/resources` mit `worldgen152:world_type`-Bedingung. Kessel: `RegisterCauldronInteractionEvent.Interaction`.
- **Flüssigkeiten:** Layer/Transparenz kommt aus dem Fluid-Modell: `FluidTextureManager.setTranslucent(id)`; Tönung je
  Stapel (Trank): `setStackTint`. Nach oben fließend: Mantle `InvertedFluid` + Typ mit `IInvertedFluidType`.
- **Effekte:** `applyEffectTick` läuft nur am Server; Bewegungs-Effekte für Spieler über `EntityTickEvent.Post`
  (`AntigravityEffect`). Abprallen: `Properties.bounceRestitution` statt `updateEntityAfterFallOn`.
- **GUI-Reste nach `gui_to_extract.py`:** Maustasten ab 1 (`InputConstants.MOUSE_BUTTON_LEFT`), Widgets mit
  `MouseButtonEvent`/`extractRenderState`, Buttons `extractContents`, Slot-Hover `isHoveringSlot`, Shader-Farbe →
  `ElementScreen.drawColored(…, ARGB.white(a))`, Tasten `KEY_LSHIFT/LCONTROL/LGUI`, `Minecraft.getInstance().hasShiftDown()`.

## 26.3-Muster aus 27g2 (Client der Tische)

- **Bildschirme:** `Screen.extractBackground` dunkelt in 26.3 ab. In `MultiModuleScreen`-Unterklassen zuerst
  `extractScreenBackground(...)`, dann eigene Textur, dann `extractModuleBackgrounds(...)` (statt zweimal `super`).
  Linke Maustaste ist `InputConstants.MOUSE_BUTTON_LEFT` (= 1), nie `== 0`. Entities nur zur Anzeige (Rüstungsständer):
  `setId(-1)`, sonst Absturz „entity ID before ID assignment“. Item mit BE-Daten: `getCloneItemStack` +
  `stack.applyComponents(be.collectComponents())`.
- **Block mit Material/Textur aus der BE:** Vorbild `library/client/model/tools/MaterialBlockModel` (Lader +
  Blockstate-Modell + Item-Modell in einer Klasse; Typ in `ImportTagAssets.BLOCKSTATE_LOADERS` und `ITEM_MODEL_TYPES`).
  Item-Modell eines Block-Modells: Quads mit `ModelRenderProperties.fromResolvedModel` + `applyToLayer`, Identität
  für den GUI-Cache anhängen. Retexturierte Items: `mantle:retextured`.
- **Atlas-Dateien:** ein unbekannter `"type"` in `atlases/*.json` verwirft die ganze Datei (GUI-Symbole fehlen,
  Magenta) – Sprite-Source registrieren (`RegisterSpriteSourcesEvent`), notfalls Platzhalter wie
  `tools/client/ShieldBannerModifierSpriteSource`.
- **Block-Overlay im Kopf:** `ExtractBlockScreenEffectEvent` (Typ `BLOCK`) + `setCustomRenderer` (Vorbild
  `shared/CommonsClientEvents`).

## 26.3-Muster aus 27h (Werkzeuge, Rüstung, Fernkampf)

- **Item-API:** kein `TieredItem`/`ArmorItem`. Werkzeuge auf `TooltipItem`, Attribute über `getDefaultAttributeModifiers`
  (`ItemAttributeModifiers`, Slot-Gruppen), Verzauberungen `getEnchantmentLevel(ItemInstance, Holder)`/`getAllEnchantments`,
  `use` → `InteractionResult`, `releaseUsing` → boolean, `inventoryTick(stack, ServerLevel, entity, EquipmentSlot)`,
  `damageItem(…, Consumer<ItemStack>)`. Seltenheit/Gleiter setzt `ToolStack.setVolatileModData` als Komponente.
  Rüstung: `equippable`-Komponente im Konstruktor → **eigene `new Item.Properties()` je Teil**, nie geteilte Properties.
- **Entities:** `defineSynchedData(Builder)`, `add/readAdditionalSaveData(ValueOutput/ValueInput)`, Pfeile mit
  `(type, owner, level, pickupStack, weapon)` und `getDefaultPickupItem()` (läuft im Feld-Initialisierer!),
  `hurt` ist void → `ToolAttackUtil.hurt`. Skript-Hilfen für solche Massenumbauten lagen im Scratchpad (Muster stehen
  jetzt in `tools/forge_to_neo.py`: Paket-Umzüge, `MobEffects`-Namen, Loot-Parameter).
- **Access Transformer:** Felder ja, aber **keine geschützten Methoden, die Vanilla-Unterklassen überschreiben**
  (Rekompilieren bricht, z. B. `AbstractArrow.doPostHurtEffects`) → Reflection.
- **Rezept-Daten:** Mantle `SizedIngredient` (Modifikator-/Entfern-/Recycling-Rezepte) liest String/Liste/Objekt; der
  Konverter lässt `inputs` als Liste und schreibt Mengen-Zutaten als `{"ingredient", "amount_needed"}`. Fehlerliste aus
  dem Log: `Errors in element …` + erste `Caused by` je Element, nach Ursache gruppieren, fehlende Items späterer Teile
  per `!` ausschließen.
- **Legacy-Welt:** Lader, die Daten erwarten, melden fehlende Einträge nur, wenn überhaupt Daten geladen wurden
  (`ToolDefinitionLoader`).

## 26.3-Muster aus 27h2 (Client der Werkzeuge)

- **Rüstung zeichnen:** kein `getGenericArmorModel` mehr. `library/client/armor/TinkerArmorLayer` hängt sich an jeden
  Renderer mit `HumanoidArmorLayer` (`EntityRenderersEvent.AddLayers`, Modelle per Reflection) und rendert die
  Schichten über `ArmorRenderContext.submit(renderType, light, color)`. Neue Rüstung: Dispatcher in
  `ArmorModelManager.registerDispatcher(item, …)` (FMLClientSetup). Das Item braucht ein Ausrüstungs-Asset mit
  mindestens einer Schicht (`tconstruct3:tinker_armor`, nur Schweinesattel) – ohne Asset fehlt der Stapel im
  Render-State und der Helm erscheint als Kopf-Item; leere `layers` lehnt 26.3 ab.
- **Entity-Renderer:** `EntityRenderer<T, State>` mit `extractRenderState`/`submit`; Items über
  `ItemModelResolver.updateForNonLiving` + `ItemStackRenderState.submit`. Vorbilder `tools/client/material/*`.
- **Eigene `ItemDisplayContext`:** NeoForge-Enum-Erweiterung in `META-INF/enumextensions.json` (das Build-Template
  setzt `enumExtensions`, sobald die Datei existiert); Rückfall-Parameter ist der **Enum-Name** (`"FIXED"`), sonst
  scheitern alle Modelle beim Laden.
- **Netzwerk:** Pakete, die ein Teil benutzt, in `TinkerNetwork.setup` registrieren – sonst „Packet … is not registered“
  erst, wenn ein Spieler in Reichweite ist (Server ohne Spieler merkt nichts; im Client prüfen).
- **Sonstiges:** Atlas-Sprite-Sources des Originals schachteln Felder unter `"value"` – Codec für beide Formen
  (`ShieldBannerModifierSpriteSource`). Item-Trims sind Paletten-Permutationen (Suffix aus `TrimMaterial.paletteId`).
  Private Vanilla-Zeichner (`Hud.extractSlot`, `renderPlayerArm`) per AT. Reload-Listener-IDs nur einmal vergeben
  (doppelte ID bricht den Client-Start ab).

## 26.3-Muster aus 27i (Schmelzerei)

- **Block-Capabilities:** `library/capability`: BE implementiert `ICapabilityBlockEntity` (1.20.1 `getCapability(cap, side)` mit
  `LazyOptional`, `ForgeCapabilities.FLUID_HANDLER/ITEM_HANDLER`), Aufrufe `TinkerCapabilities.get(be|stack, cap[, side])`
  (Skript-Muster: `x.getCapability(...)` → `TinkerCapabilities.get(x, ...)`, `super.getCapability` → `LazyOptional.empty()`),
  für fremde Mods `TinkerCapabilities.registerFluid/registerItem` im `RegisterCapabilitiesEvent`. `invalidateCaps` →
  `setRemoved` + `TinkerCapabilities.invalidate(this)`.
- **Item-Flüssigkeiten:** alter `IFluidHandlerItem` bleibt, Item implementiert Mantle `IFluidContainerItem` und gibt
  `new ItemFluidHandlerAdapter(access, copy -> new OldHandler(copy))` zurück; Inhalt als Komponente `tconstruct3:tank`.
- **Blöcke:** `use` mit Hand → `useItemOn` (Rest `TRY_WITH_EMPTY_HAND`), `onRemove` → BE `preRemoveSideEffects`,
  `neighborChanged(fromPos)` → `updateShape(direction, neighborPos)`, Block-Tooltip → `RetexturedBlockItem`/Item-Klasse,
  `getLightBlock` → `getLightDampening`, Pfad-Typ `DAMAGE_FIRE` → `FIRE`. Brennwert: `FuelHelper.getBurnTime`, Rest-Item
  `FuelHelper.remainder`.
- **Rezepte finden:** `RecipeMap#getRecipesFor` überspringt Eingaben mit `isEmpty()` – Flüssigkeits-/Entity-Eingaben
  müssen `false` liefern (`IEmptyContainer`, `ICastingContainer`). Tag-Ausgaben wählen nach Mantle `tagPreferences`
  (`tconstruct3` vor `tconstruct`).
- **Renderer:** eigener Render-State je Renderer, Flüssigkeiten/Itemstapel im Extract kopieren bzw. auflösen
  (`RenderingHelper.resolveItem`), Vertex-Arbeit mit Weltbezug (Hahnstrahl, Kanal) in `submitCustomGeometry`;
  `getRenderBoundingBox` gehört zum Renderer. Neue Modell-Lader lassen sich im Asset-Import auf vorhandene abbilden
  (`ImportTagAssets.forgeToNeo`).
- **Ausschlüsse neu erzeugen:** alle `!`-Zeilen weg, Server starten, `>> Errors in element` + letzte `Caused by` parsen,
  Element → Datei, nur Fehler „Unknown registry key“ späterer Teile ausschließen, Rest beheben. Tinkers-eigene Lader
  (Modifikatoren, Fluid-Effekte) melden sich nicht dort – deren Ausschlüsse von Hand prüfen.


## 26.3-Muster aus 27j (Welt, Gadgets)

- **Features sind Records mit Codec** (`Feature` ist ein Interface, Registry `FEATURE_TYPE` hält `MapCodec`s, Daten liegen
  in `worldgen/feature/` – kein `configured_feature`). Eigene Feature-Klasse: Konfiguration als Feld, `place(level,
  generator, random, origin)`. Finale Vanilla-Features (`HugeFungusFeature`) nicht ableiten, sondern mit passenden Werten
  neu bauen und aufrufen. Setzlinge: `TreeGrower` (final, `WeightedList` aus `ResourceKey<Feature>`), Pilze `NetherFungusBlock`.
- **JSON-Formate Worldgen:** Blockzustand `"id"`/`{"id","properties"}`; **Provider immer als Objekt** – ein String ist ein
  Verweis in die Registry `block_state_provider` („Unbound values … minecraft:air“). Uniform-Int ohne `"value"`, Spawner
  `count` (Int-Provider), `WeightedList` als `{"data","weight"}`. Der Konverter erledigt das (`worldgen_263`, `spawners_263`).
- **Welttyp und Worldgen-Daten:** `worldgen152:world_type` taugt **nicht** für Biom-Modifier/Struktur-Sets/Features (beim
  Laden der Worldgen-Registries sind die Dimensionen unbekannt → immer „Integrated“). Stattdessen: Platzierungsfilter
  `{"type":"worldgen152:integrated_only"}` (Konverter hängt ihn an alle Tinkers-Platzierungen), Tags
  `worldgen152:integrated_only` (placed_feature, structure_set, entity_type) in `tconstruct3/src/main/resources/data/worldgen152/tags`,
  Strukturen prüfen `HexxitWorldType.isLegacy(ServerLifecycleHooks.getCurrentServer())` selbst (Legacy-End ist Vanilla).
- **Sonstiges:** `PlantType`/`canSustainPlant` weg (Pflanzen prüfen `mayPlaceOn`), Spawn-Platzierung
  `RegisterSpawnPlacementsEvent` + `SpawnPlacementTypes`, Schädel-BE `BlockEntityTypeAddBlocksEvent` mit
  `BlockEntityTypes.SKULL`, Endermen-Maske = Item-Tag `minecraft:gaze_disguise_equipment`, Kompost/Brennbarkeit
  Daten-Maps `neoforge:compostables`/`flammable`, Entity-Spawndaten (`IEntityWithComplexSpawn`) für Wurf-Items unnötig.
  Attachment statt Entity-Capability ohne Speichern: `AttachmentType.builder(holder -> …).build()`, Klasse im
  Mod-Konstruktor laden (sonst „Cannot register … after RegisterEvent“).

## 26.3-Muster aus 27k (JEI)

- **JEI 15 → 31:** `ForgeTypes` → `NeoForgeTypes`, `IIngredientSubtypeInterpreter` → `ISubtypeInterpreter#getSubtypeData`
  (`null` = kein Subtyp), Trank-Subtypen `registerFromDataComponentTypes(item, POTION_CONTENTS)`, `RecipeIngredientRole.CATALYST`
  → `CRAFTING_STATION`, `IRecipeSlotTooltipCallback` → nur `addRichTooltipCallback`, Helfer `getIdentifier` statt
  `getResourceLocation`/`getUniqueId`, `register(type, list, helper, renderer, Codec)` (Codec aus Loadable: Mantle `LoadableCodec`).
- **Werkbank:** `RecipeTypes.CRAFTING` nimmt `RecipeHolder<CraftingRecipe>`; JEI-15-Erweiterungen je Rezept über
  `plugin/jei/util/CraftingExtension` (Adapter mit Cache), eigene Anzeige-Rezepte mit `CategoryUtil.toHolders`.
  `Ingredient#getItems()` → `CategoryUtil.getItems` (über `display()`, zeigt Komponenten eigener Zutaten).
- **Katalysator mit Varianten:** `addCraftingStation(type, new SlotDisplay.Composite(...))`. GUI: `gui_to_extract.py` benennt
  `IIngredientRenderer#render` fälschlich um – zurück auf `render`; Alpha über `blit(…, ARGB.white(a))`.
- **Rezepte am Client** (`sendRecipes`): erst im Client mit **Server** (nicht Einzelspieler) prüfen – Fehler beim
  Kodieren/Dekodieren trennen die Verbindung (`Failed to encode/decode … neoforge:recipe_content`). Behoben in Mantle:
  leere `ItemOutput` im Netz, faule Tags (`LazyTagHolderSet`) in Verbund-Zutaten (`IngredientLoadable.forNetwork`).
- **Welttyp:** JEI baut seine Liste aus den Kreativ-Tabs beim Start → Welttyp kommt schon in der Konfigurationsphase
  (`HexxitWorldType`), `WorldTypeJeiPlugin` blendet erst nach allen `onRuntimeAvailable` aus.

## 26.3-Muster aus 27k (Bücher)
- Buch-Code: `forge_to_neo.py` + `gui_to_extract.py`, Rezepte über `RecipeHelper.recipeMap(level)`; Werkbank-Rezepte
  haben kein Ergebnis-Feld → `recipe.display()` (`ShapedCraftingRecipeDisplay`, `SlotDisplay.resolveForStacks(
  SlotDisplayContext.fromLevel(level))`). Zutaten-Items: `ingredient.items().map(ItemStack::new)`.
- Eigene Buch-Schrift nie die geteilte `BookScreen.getUniformFont()` (setzt `BookData.load` auf null → NPE beim
  Blättern), sondern `BookScreen.newUniformFont()`. Buch-JSON nutzt noch `tconstruct3:tag_not_empty` (registriert).
- Sprachschlüssel im Code: `"command.tconstruct."` → `"command.tconstruct3."` (der Asset-Import benennt nur die Dateien um).

## Rezepte im Client (27k-Rest)
- 26.3 schickt nur Rezepttypen, die per `OnDatapackSyncEvent#sendRecipes` angemeldet sind (`TinkerTables`, `TinkerSmeltery`).
  Caches, die sich beim Laden der Rezepte füllen (`MaterialCastingLookup` über `material_fluid` im Typ `tconstruct3:data`),
  sind im Client sonst leer → JEI-Anzeigen leer ohne Absturz. Prüfen: Meldung „no fluid casting matches conditions“.
- Altes NBT in Buch-JSON (`"type": "forge:nbt"`) läuft über `IngredientData.nbtStackFactory` (`TinkerBook.legacyBookStack`).

## 26.3-Muster aus T3 (Flüssigkeits-Modelle, Render-Typen)

- Flüssigkeit im Blockmodell: `CustomUnbakedBlockStateModel` (Codec in `RegisterBlockStateModels`, Blockstate `"type"`) →
  `DynamicBlockStateModel`, Daten über `level.getModelData(pos)`; Quads je (Flüssigkeit mit Menge 1, Stufe) cachen.
  Vorlagen: `library/client/model/block/TankModel.java`, `FluidTextureModel.java`.
- Quads aus `FluidRenderer.putTexturedQuad` sammeln: `QuadBakingVertexConsumer`-Unterklasse, die nach je 4 Ecken `bakeQuad`
  ruft (`TankModel.FluidQuadSink`). Flüssigkeit zum Item: eigenes `ItemModel.Unbaked` (`RegisterItemModelsEvent`).
- Asset-Import: neuer Lader braucht Einträge in `BLOCKSTATE_LOADERS` und `ITEM_MODEL_TYPES` (`ImportTagAssets.groovy`).
- Linien ohne Tiefentest: `RenderPipeline.builder(RenderPipelines.LINES_SNIPPET).withDepthStencilState(Optional.empty())`,
  in `RegisterRenderPipelinesEvent` registrieren, `RenderType.create` mit `RenderSetup` (`TinkerRenderTypes.ERROR_BLOCK`).
- Item im Block-Renderer tönen/durchscheinend: Quads in `ItemStackRenderState.layers[i].quads` (AT) mit neuem `MaterialInfo`
  (Transparency.TRANSLUCENT) und `BakedColors` ersetzen (`CastingBlockEntityRenderer.applyCooling`).
- Client-Test eines Blocks: Block nicht im selben Tick ersetzen (Client behält sonst die alte Block-Entity); neue Stelle nehmen.

## 26.3-Muster aus T4 (Fortschritte, Beute-Injektionen, Brauen)

- **Brauen** ist in 26.3 Daten je Flaschenart: `minecraft:brewing` mit `input` (`item` + `potion_contents.potions`),
  `reagent`, `output` (`id` + `components`). Für eigene Tränke je Grundrezept drei Dateien (Trank/Wurf/Verweil) plus
  Umwandlungen Schießpulver/Drachenatem je Variante (Vorbild Vanilla `data/minecraft/recipe/brewing`, Tinkers
  `tconstruct3/src/main/resources/data/tconstruct3/recipe/brewing`). Prüfen: Braustand per `data merge` mit `Fuel`.
- **Mantle-Beute-Injektionen** (`mantle/loot_injectors`) sind eine Welt-Registry: `worldgen152:world_type` sieht dort
  keine Dimensionen → der Injektor lässt Namensräume der anderen Welt beim Laden der Tabelle weg
  (`HexxitWorldType.excluded(ns, isLegacy(event.getRegistries()))`). Pool `main` gibt es in NeoForge 26.3 nur bei
  Tabellen mit einem Pool, sonst heißen unbenannte Pools `pool0`, `pool1` … (Rückfall in `LootTableInjection`).
- **Kein `FluidStack` in Daten-Registries** (Beute, Fortschritte): `mantle:set_fluid` hält `FluidOutput`; Item-Prädikate/
  Symbole mit `tconstruct3:tank` lässt der Konverter in Fortschritten weg. Bedingte Fortschritte (`{"advancements":[…]}`)
  teilt der Konverter wie `forge:conditional` in `_alt<n>`. Fortschritte, die auf fehlende Rezepte verweisen, brechen
  in 26.3 das Laden ab („Unbound values in registry … recipe“) → `BROKEN_RECIPE_REFS` im Konverter.
- `ItemOutput.getItem()` kennt auch faule Stapel (Item beim Laden geprüft) → Prüfungen auf die Item-Klasse beim Laden
  ohne Stapel möglich (`BlockItemProviderModule`).

## 26.3-Muster aus T5 (Explosionen, Pfeile, Effekt-Symbole)

- **Eigene Blockliste einer Explosion:** `ServerExplosion` hält die Berechnung privat, ruft aber in `hurtEntities`
  `ExplosionEvent.Detonate` mit genau der Liste auf, die danach zerstört/angezündet wird. `CustomExplosion` merkt sich die
  laufende Explosion und ersetzt die Liste über `calculateHitBlocks(explosion, vanilla)` (Vorbild `EFLNExplosion`).
- **Pfeil-Rückstoß** (`setKnockback` gibt es nicht mehr, Punch ist ein Verzauberungs-Effekt der Waffe): Wert als
  `arrow.getPersistentData()` und in `LivingDamageEvent.Post` wie Vanilla `doKnockback` schieben (`PunchModule`).
  Testen: `summon arrow … {Motion:[…],NeoForgeData:{"tconstruct3:punch":3}}` auf Zombie mit `movement_speed` 0 (NoAI-Mobs
  bewegen sich auch bei Rückstoß nicht).
- **Effekt-Symbol je Stufe:** `IClientMobEffectExtensions.extractHudIcon/extractInventoryIcon` bekommt das Rechteck des
  Symbols; Sprite `<ns>:mob_effect/<name>` im GUI-Atlas (`RegisterClientExtensionsEvent.registerMobEffect`).
- **Tooltip eines Blocks:** Blöcke haben keinen Tooltip mehr → eigenes `BlockTooltipItem` je Block (`TinkerGadgets.CAKE_ITEM`).
