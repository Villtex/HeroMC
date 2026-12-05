# Mantle 1.11.117 auf 26.3 – Stand nach Teil 27c

Stand: Kern (27b) und Client (27c) portiert und bauen (`mods/mantle/src/main`). Gestrichene Klassen liegen in `mods/mantle/todo/dropped/` (nicht kompiliert); die Bauwerk-Vorschau der Bücher
(früher `todo-27k/`) ist seit T6 portiert. Vorgehen je Paket: nach `src/main/java` verschieben, kompilieren,
`python3 tools/fix_by_errors.py <log>` laufen lassen, Rest von Hand (Skill `tinkers3-263`, Abschnitt „Port-Werkzeuge“).

## Fertig (src/main)
- `util` (ohne Client), `data` (Loadables, Lader, Prädikate, Registries, Datamaps), `network` (NetworkWrapper auf
  NeoForge-Payloads), `config`, `recipe` (ICommonRecipe/Container auf RecipeInput, Serializer-Fabriken, Rezept-ID per
  Mixin, RecipeHelper, Bedingungen `mantle:tag_filled|tag_empty|tag_combination_filled`, `mantle:crafting_shaped_retextured`,
  ItemOutput/FluidOutput/SizedIngredient/EntityIngredient/FluidIngredient), `fluid/compat` (IFluidHandler-Brücke),
  `MantleData` (Komponenten), `client/SafeClientAccess`, `TooltipKey`.
- **Zutaten-Typen** `mantle:potion`, `mantle:potion_display`, `mantle:fluid_container` als `ICustomIngredient`
  (JSON im 1.20.1-Format, so wie der Konverter es liefert).
- **Flüssigkeits-Transfer** (`FluidTransferHelper`, `fluid/transfer`, Lader `mantle/fluid_transfer` über
  `AddServerReloadListenersEvent`, Paket), `datagen/MantleTags` (nur die Tag-Schlüssel). Daten `data/mantle/mantle/fluid_transfer/` eingeschaltet.
- **Beute**: Bedingungen (`block_tag`, `has_context_set`, …), Funktionen (`set_fluid`, `fill_retextured_block`),
  Eintrag `tag_preference`, Beute-Modifier `add_entry`/`replace_item` (Funktionen als Holder-Liste), `LootTableInjector`
  als Welt-Registry (lädt vor den Beute-Tabellen, `LootPool#entries` per Reflection).
- **registration**: `RegistryObject<T>` (Ersatz für Forge, auf `DeferredHolder`), `RegistrationContext` + Mixins
  `ItemPropertiesMixin`/`BlockPropertiesMixin` (Registry-ID vor dem Bauen, sonst „Item id not set“; Block-Items mit
  `block.`-Beschreibung), alle Deferred-Register, Objekte (`ItemObject`, `EnumObject`, `WoodBlockObject`, `FluidObject` …).
- **block/item/inventory**: Schilder auf den Vanilla-Blockentity-Typen (`BlockEntityTypeAddBlocksEvent`),
  `inventory/compat` (IItemHandler-Brücke auf die 26.3-Transfer-API), `ConstantFluidContainerWrapper` als
  `ItemAccessResourceHandler`, `IFluidContainerItem` (Ersatz für `initCapabilities`), Tooltip-Items mit Brücke zur
  1.20.1-Methode `appendHoverText(stack, level, List, flag)`, Inventar-Blöcke droppen über `preRemoveSideEffects`.

## Gestrichen (todo/dropped/, Tinkers 3.12.1 braucht es nicht)
- `registration/adapter` (bekommt fertig gebaute Objekte; 26.3 braucht die ID vor dem Bauen).
- `InvertedFluid` und `FluidDeferredRegister#invertedFlowing` (aufwärts fließende Flüssigkeit, Flüssigkeits-Interna von
  26.3 komplett anders). `InvertedFluidType` bleibt (nur die Client-Textur, 27c).
- `ArmorTooltipItem` (26.3 hat kein `ArmorItem`), `HarvestTiersCommand` (keine Werkzeug-Stufen), `MissingMappingsEvent`/
  `ObjectHolder`-Teile von `RegistrationHelper`/`MantleRegistrations`.

## 27b erledigt
- `command` (ohne `command/client`, das ist 27c) und `MantleEvents` sind portiert, die Registrierungen aus dem alten
  `Mantle.java` (Prädikat-Lader, `TagPreference.init`, `MantleCommand.init`, Konfiguration) stehen in `Mantle`.

## Offen
- Nichts Mantle-spezifisches mehr offen aus T2. Erledigt in T2b: `furnace_fuels.json`/`compostables.json` ersetzt durch
  Item-Komponenten (`shared/TinkerItemComponents`, Daten `data/tconstruct3/context_int_provider`).
- `registerWood(..., flammable=true)`: `Burnable*Item` ignorieren die Brennzeit (kein Aufrufer, alle 4 Sets sind `false`).

Erledigt in T2: Entrinden (Datenkarte `neoforge:transformables`), Blumentöpfe (NeoForge trägt sie selbst ein),
Entflammbarkeit (nur Blätter/Gras/Farn/Ranken wie im Original), Schilder brennen (200), Fluid-Transfer am Testserver geprüft.

Erledigt (geprüft in T1): Item-NBT von `SingleItemHandler` (`write(ValueOutput)`), Lebensmittel-Effekte (`TinkerFood` mit
`Consumable`/`ApplyStatusEffectsConsumeEffect`), Item-Modelle (`ImportTagAssets.writeItemDefinitions`).

## Abweichungen
- **Spawn-Eier**: Farben gibt es nicht mehr (Texturen), `registerWithEgg` ignoriert sie.

## Hinweise
- **Keine ItemStacks beim Reload**: 26.3 bindet Item-Komponenten erst nach allen Reload-Listenern („Components not
  bound yet“). Lader, die `ItemOutput`/`ItemStack` lesen, parsen deshalb erst beim ersten Gebrauch (Vorbild:
  `FluidContainerTransferManager.ensureLoaded`). Gilt für alle Tinkers-Lader.

## 27c erledigt (Client)
- Bildschirm-Hilfen, Handbuch-Engine (Bücher, Seiten-Typen, Buch-Pakete und -Items, `/mantle book open`),
  Flüssigkeits-Tooltips/-Texturen, Render-Helfer (Submit-Pipeline), Modell-Lader, HUD (Nebenhand-Angriff, Gauge).
- Einzelheiten und Entscheidungen: `docs/PLAN.md`, Teil 27c – Stand; Muster im Skill `tinkers3-263` („Client 26.3“).

## Offen aus 27c
- **Bauwerk-Vorschau in Büchern:** erledigt (T6). `ContentStructure` liest die Struktur-NBT selbst (Datafixer, Block-IDs
  erst im Namensraum der Datei), `StructureElement` gibt einen `StructureRenderState` an den PiP-Renderer
  `StructurePictureRenderer` (registriert in `MantleClient`), `TemplateLevel` ist nur noch ein `BlockAndTintGetter`.
  Wie im Original: Blockmodelle voll beleuchtet, ohne Flüssigkeiten und Block-Entity-Renderer. Im Client geprüft
  (Schmelzerei, Gießerei, Drehen, Aufbau-Animation). `/mantle book open <buch> "<abschnitt>.<seite>"` öffnet eine Seite.
- **Extra-Herzen:** erledigt (27k-Rest), `client/ExtraHeartRenderHandler` über `RenderGuiLayerEvent.Pre` (`player_health`), nur Integrated.
- **Item-Modelle**: 26.3 braucht `assets/<ns>/items/<id>.json`. Für Tische mit Holztextur (`mantle:retextured` am
  Item), `mantle:nbt_key` (Varianten über `minecraft:select` auf einer Komponente) und alle Tinkers-Items legen 27f–27h
  die Item-Definitionen an; die Modell-Lader backen bis dahin das Standard-Aussehen.
- **Buch-Export** (`/mantle book export_images|export_html`) gestrichen (Entwickler-Werkzeug, offscreen Framebuffer).
- **Mantle-Shader** (Nebel-Fix, Fullbright) gestrichen; `MantleRenderTypes` nimmt Vanilla-Typen.
- **Effekt-Tönung von Item-Symbolen** in Buch-Auswahlseiten (gesperrte Abschnitte) nur als Farbfläche (kein globaler
  Shader-Farbwert in 26.3).
- **Im Client geprüft (T12):** verbundenes Glas (Mantle-Verbundmodell), Tische mit Holz (Retextur), Flüssigkeiten in
  Schmelzerei/Tank. `MultiModuleScreen`: 26.3 ruft `extractBackground` vor `extractRenderState`, also ohne den Tausch
  auf `cornerX`/`realWidth`; Unterklassen, die mit `leftPos` zeichnen, tauschen selbst (siehe `HeatingStructureScreen`).
  T12b: Gauge-Tooltip im Bild bestätigt (HUD, Tinkers-3-Tank). Nebenhand-Anzeige: weder im Bild noch im Code in T12b geprüft.

## Hinweise für Tinkers (27d–27h)
- Konverter: `"neoforge:ingredient_type": "mantle:tag"/"mantle:set"/... sind Mantle-**Prädikate** (Schlüssel
  `ingredient`/`tools` in Modifikator-Daten), keine Zutaten – in `convert_data.py` ausnehmen.
- Rezept-ID: `ContextKey.ID` kommt aus `RecipeIdContext` (Mixin `PendingRegistrationMixin`), über das Netz schickt
  `LoadableRecipeSerializer` die ID von `ICommonRecipe#getId` mit.
- `TypeAwareRecipeSerializer` und `LoggingRecipeSerializer` gibt es nicht mehr (RecipeSerializer ist ein Record);
  `LoadableRecipeSerializer.of(loadable, type)` gibt `RecipeSerializer<T>`, der Typ steht in `LoadableRecipeSerializer.TYPE`.
- Datenkomponenten statt NBT: `ItemStackLoadable`/`FluidStackLoadable` lesen `id`/`components` (alt: `item`/`nbt`
  über `LegacyNbt`); `RetexturedHelper` über `mantle:block_texture`.

## T12c (Client, Testserver Hexxit Integrated)

Nebenhand-Anzeige (`MantleHud`, Abklingzeit des Angriffs mit der Nebenhand, Waagerechte Leiste **über** dem Fadenkreuz, bzw.
Symbol neben der Schnellleiste bei „Hotbar“) im Bild bestätigt: Dolch (`tconstruct3:dagger`, hat `duel_wielding`) in der
Nebenhand, Rechtsklick ins Leere; die Leiste erscheint für die Dauer der Abklingzeit. Voraussetzungen, die nicht Mantle betreffen:
1. `combat152` (Kampf 1.5.2, in Integrated Standard `integratedCombat152 = true`) addiert +1024 Angriffsgeschwindigkeit, die
   Nebenhand-Abklingzeit ist dann 0 und die Anzeige erscheint nie. Zum Prüfen `integratedCombat152 = false` in
   `run/server/config` und `run/client/config` (combat152-startup.toml).
2. `combat152` schaltet „Attack Indicator“ auf OFF und stellt ihn nicht wieder her (`Combat152.Client.init`, ClientTick). Nach
   Kampf 26.3 muss der Spieler ihn in den Optionen wieder einschalten (Sodium-Videoeinstellungen, „Attack Indicator“).
Das ist so gewollt (1.5.2-Kampf hat keine Abklingzeit), kein Mantle-Fehler. Offen (klein): Anzeige beim Wechsel auf Kampf 26.3
automatisch wieder auf den früheren Wert setzen (Combat152, nicht Mantle).
