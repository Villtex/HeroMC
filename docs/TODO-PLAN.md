# HeroMC – TODO-Plan (Restarbeiten nach Teil 27)

**Alle Teile T1–T14 sind erledigt, das Projekt ist abgeschlossen** (Teil 21, Immibis, entfällt).

Der eigentliche Port (Teile 1–27 in `docs/PLAN.md`) ist abgeschlossen. Dieser Plan sammelt alles, was in den
`mods/*/TODO.md` und in den Offen-Notizen von `docs/PLAN.md` noch offen ist, und teilt es in Teile T1–T14 auf, die
je in eine Session passen. Sagt der Nutzer „starte T<n>“, die Regeln unten und den Abschnitt T<n> lesen und genau
diesen Teil abarbeiten.

Nicht aufgenommen sind die **bewussten Abweichungen** der TODO-Dateien. Sie sind dokumentierte Entscheidungen, keine
Aufgaben.

## Regeln für jeden Teil

1. **Vorbereitung:** Den Nutzer an Modell und Aufwand aus der Übersicht erinnern, dann sofort anfangen. Branch nach
   `CLAUDE.md` („Branches“) holen. Den Abschnitt des Teils und die genannten TODO-Dateien lesen.
2. **Erst prüfen, dann bauen:** Manche Punkte können inzwischen erledigt sein. Im Code nachsehen (graphify zuerst),
   und Erledigtes nur abhaken.
3. **Bauen und prüfen** wie in `docs/PLAN.md`, „Regeln für jeden Teil“, Schritt 5. Server-Prüfungen nach dem Skill
   `server-tests-263`, Client-Prüfungen nach `headless-client`. Gibt es keinen Client, „nur im Code geprüft“ notieren.
4. **Abschluss:**
   - In der Quell-TODO-Datei Erledigtes streichen oder als erledigt markieren.
   - Hier den Status des Teils eintragen.
   - Skill-Check nach `CLAUDE.md`.
   - `graphify update .`, `CI=true ./gradlew pack`, committen, pushen.
5. Was sich als zu groß herausstellt, als eigenen Unterteil (z. B. T3b) hier eintragen, statt es halb liegen zu lassen.

## Übersicht

| Teil | Inhalt | Modell, Aufwand | Status |
|---|---|---|---|
| T1 | Aufräumen: veraltete TODO-Einträge abhaken | Sonnet 5.5, niedrig | erledigt |
| T2 | Mantle/Tinkers 3: Holz-Daten (Brennwert, Entrinden, Blumentöpfe) | Sonnet 5.5, mittel | erledigt |
| T2b | Tinkers 3: tote Datenkarten (Lohenblut-Eimer als Brennstoff, Kompostierbares) | Sonnet 5.5, mittel | erledigt |
| T3 | Tinkers 3: Client-Modelle und Modell-Lader | Opus 5.5, hoch | erledigt |
| T4 | Tinkers 3: Daten-Ausschlüsse und Lader ohne ItemStacks | Opus 5.5, mittel | erledigt |
| T5 | Tinkers 3: Gameplay-Reste | Opus 5.5, mittel | erledigt |
| T6 | Mantle: Bauwerk-Vorschau im Buch (Bild-im-Bild) | Fable 5.2, hoch | erledigt |
| T7 | Tinkers 1.4.3: Reste (Herzen, Hunger, Tooltips, Fluid-Capability) | Opus 5.5, mittel | erledigt |
| T8 | Project Zulu: Structure Placer, Spawner-Editor, Befehle | Opus 5.5, hoch | erledigt (Editor → T8b) |
| T8b | Project Zulu: Editor des Limited Mob Spawners | Opus 5.5, hoch | erledigt |
| T9 | Fehlende Renderer: LegendGear, Falling Meteors | Opus 5.5, hoch | erledigt |
| T10 | Kleine Client-Reste: BetterStorage, Reliquary, Damage Indicators, MapWriter | Opus 5.5, mittel | erledigt |
| T11 | Twilight Forest: Boggard, Turm-Schneemann, `CommandTFLocate`, Abgleich | Opus 5.5, hoch | erledigt |
| T12 | Client-Sichtprüfung: Tinkers 1.4.3 und Tinkers 3 | Opus 5.5, mittel | erledigt (Rest → T12b) |
| T12b | Client-Sichtprüfung: Tinkers-Reste (Kanal, Kanonen, Haken, Tasten, Hover) | Sonnet 5.5, mittel | erledigt (Rest → T12c) |
| T12c | Tinkers-Reste im Bild: Schleiminsel, Kanal 1.4.3 mit Flüssigkeit, JEI-Kategorien 1.4.3 | Sonnet 5.5, niedrig | erledigt |
| T13 | Client-Sichtprüfung: Twilight Forest | Opus 5.5, mittel | erledigt (Rest → T13b) |
| T13b | Twilight-Forest-Reste im Bild: Lich-Klone, Hydra-Tod/Mörser, Turm-Geräte mit Spieler | Sonnet 5.5, mittel | erledigt |
| T14 | Client-Sichtprüfung: übrige Mods | Sonnet 5.5, mittel | erledigt |

Reihenfolge: T1 zuerst, weil es die Listen der anderen Teile verkürzt. Danach ist die Reihenfolge frei. Die
Sichtprüfungen T12–T14 am besten nach den Teilen, die dieselben Mods ändern (T3/T5/T7 vor T12, T11 vor T13, T9/T10
vor T14).

---

## T1 – Aufräumen: veraltete TODO-Einträge abhaken

Quellen: `mods/twilightforest/TODO.md`, `mods/mantle/TODO.md`, `mods/tconstruct3/TODO.md`.

Viele Einträge stammen aus frühen Unterteilen und wurden später erledigt, stehen aber noch als offen da.

- **Twilight Forest, „Einhängepunkte“ (24a–24e):** Bei der Vorprüfung schon vorhanden: `TFBlocks.GROWER` (gesetzt in
  `TwilightForest.java`), `TowerTermite`, `OreMagnet.doMagnet`, `hydra_trophy`, Fortschritte (15 Dateien, auch
  `hunter.json`), `TFChunkGenerator.spawnOriginalMobs`. Noch im Code bestätigen:
  - Bauwerke in `TFPopulator`, `TFFeature`-Spawnlisten, Biom-Spawns,
  - Labyrinthbrecher in `MazestoneBlock.SPARED`, Amulette, Boss-Spawner,
  - Ur-Ghast in der Ghast-Falle, Hydra-Einhängepunkte (`TAB_ITEMS`, `registerOld`, `setHomeTo`).
  Die Abschnitte dann auf „erledigt“ kürzen.
- **Mantle „Offen für spätere Teile“:**
  - Erledigt sind vermutlich: Item-NBT von `SingleItemHandler`, Lebensmittel-Effekte, Item-Modelle, Spawn-Eier.
  - Brennwerte, Entrinden und Blumentöpfe gehen nach T2.
- **Tinkers 3 „Für die nächsten Teile“:** Die Einträge aus 27e–27i gegen den Stand nach 27k prüfen:
  - `menuFactory`, Bottle-Tags, `MaterialItem.verifyTag`, `FluidDataSerializer`,
  - Effekte der Modifikatoren, `GuiUtil.renderFluidTank`, Tank im Werkzeug-Inventar,
  - Köpfe des Schleimschädels, Trim-Palette.
  Den Rest in eine kurze Liste „offen“ zusammenziehen.
- **`data-enabled.txt`:** Die 8 Ausschlüsse sind Recycling-Rezepte für Twilight-Forest-Rüstungen (arctic/yeti), die es
  im 1.5.2-TF nicht gibt. Dauerhaft ausgeschlossen lassen und das im Kommentar dort festhalten.

Prüfung: nur Doku. Den Bau nur laufen lassen, wenn Code angefasst wurde.

Stand: erledigt. Nur Doku, kein Code geändert. Erledigte Einhängepunkte (Twilight Forest, Mantle, Tinkers 3) abgehakt oder
auf eine Zeile gekürzt, Rest in kurze „Offen“-Listen mit Verweis auf T-Teile; `data-enabled.txt`: Arktis-/Yeti-Ausschlüsse
dauerhaft. Neu aufgenommen: menuFactory, Kreativ-Tab-Items (T5), Bottle-Tag (T4).

## T2 – Mantle/Tinkers 3: Holz-Daten

Quelle: `mods/mantle/TODO.md` („Offen für spätere Teile“).

- **Brennwerte:** `data/neoforge/data_maps/item/furnace_fuels.json` in `mods/tconstruct3` kennt nur den Lohenblut-Eimer.
  Nachtragen für die Holz-Sets Greenheart, Skyroot, Bloodshroom (Werte aus den 1.20.1-`Burnable*Item`-Aufrufen:
  Holz 300, Knopf 100, Schild 200 …). Die Bedingung `worldgen152:world_type` `legacy: false` beibehalten.
- **Entrinden:** Es gibt keine Strippable-Daten. Einträge in die Datenkarte `neoforge:transformable` bzw. das
  26.3-Gegenstück für Stämme → entrindete Stämme, Holz → entrindetes Holz (in `api-263-lookup` nachsehen).
- **Entflammbarkeit:** `data_maps/block/flammable.json` gibt es schon. Prüfen, ob alle Holzblöcke drinstehen.
- **Blumentöpfe:** Prüfen, ob die Tinkers-Setzlinge in Töpfe gehen (Supplier-Konstruktor von `FlowerPotBlock`).
  Wenn nicht, Topf-Blöcke an den Vanilla-Topf anmelden.
- **Fluid-Transfer im Spiel:** `FluidContainerTransferManager` mit FakePlayer auslösen (Eimer in Tank, Flasche aus Tank).

Prüfung: Testserver (Integrated), Crafter/Ofen über RCON. Skill `wood-sets-263`.

Stand: erledigt. Entscheidungen:
- **Brennwerte:** keine Holz-Brennwerte. Im Original sind alle vier Sets (greenheart, skyroot, bloodshroom, enderbark) mit
  `registerWood(..., false)` angelegt (nicht brennbar, alle Items in `minecraft:non_flammable_wood`); `setWoodFireInfo` wird nie
  aufgerufen. Am Server: Planken/Stämme/Zäune/Türen/Knöpfe = 0 Brennzeit. Nur die Schilder brennen (200, wie 1.20.1 über
  `#signs`): `signProps.cookingFuel(...)` in `BlockDeferredRegister.registerWood`.
- **Entflammbarkeit:** `flammable.json` auf Original gekürzt: Blätter/Gras/Farn der Nicht-Nether-Typen (earth, sky, ender) 30/60,
  sky/ender-Ranken 15/100; die falschen Holzeinträge (5/20, 5/5) entfernt. Am Server geprüft.
- **Entrinden:** 26.3 hat kein `getToolModifiedState`/`AXE_STRIP`, sondern die Datenkarte `neoforge:transformables`
  (Transformer `minecraft:axe`, `copy_properties` mit `axis`). Neu `data_maps/block/transformables.json` (8 Einträge,
  Bedingung `legacy: false`); `StrippableLogBlock` behält nur den Supplier. Mit FakePlayer und Eisenaxt am Server geprüft.
- **Blumentöpfe:** nichts nötig: NeoForge (`NeoForgeRegistryCallbacks.BlockCallbacks`) trägt jeden `FlowerPotBlock` mit
  Supplier-Konstruktor in die Topf-Tabelle ein; `getFullPot` liefert für alle 5 Setzlinge und den Farn den Topf. Kommentar angepasst.
- **Fluid-Transfer:** Flasche aus dem Tank (`FillFluidContainerTransfer`, Wasser → Flasche, Tank 2000 → 1500) geprüft. Für
  Eimer gibt es in Mantle keinen Eintrag (Eimer laufen über die Item-Capability), `getTransfer` liefert dort null.
- Offen/neu: `furnace_fuels.json` (Lohenblut-Eimer) und `compostables.json` in `tconstruct3` sind tot (Datenkarten gibt es in
  26.3 nicht, WARN beim Start); siehe `mods/mantle/TODO.md`.

## T2b – Tinkers 3: tote Datenkarten

Aus T2. `mods/tconstruct3/src/main/resources/data/neoforge/data_maps/item/furnace_fuels.json` (Lohenblut-Eimer 30000)
und `compostables.json` wirken nicht: 26.3 kennt diese Datenkarten nicht (WARN beim Serverstart).

- **Brennwert:** Lohenblut-Eimer über die Item-Komponente `cooking_fuel` (`Item.Properties#cookingFuel`, ggf. eigener
  `ContextIntProvider` für 30000) statt Datenkarte; nur in Hexxit Integrated wirksam lassen, wenn möglich.
- **Kompost:** 26.3-Weg für Kompostierbares nachschlagen (`api-263-lookup`) und die Werte aus dem Original
  (`TinkerWorld.commonSetup`: Blätter 0,35/Nether 0,85, Setzlinge/Gras/Samen 0,35, Farn 0,65, Ranken 0,5, Wurzeln 0,4) eintragen.
- Tote JSON-Dateien entfernen, wenn ersetzt. Prüfung am Testserver (Ofen, Komposter mit FakePlayer).

Stand: erledigt. Beides sind Item-Komponenten, gesetzt über `ModifyDefaultComponentsEvent` in
`slimeknights.tconstruct.shared.TinkerItemComponents` (statt in jeder Registrierung); die Werte (`ContextIntProvider`) sind ein
Schlüssel in der Daten-Registry `context_int_provider`:
- **Brennwert:** Lohenblut-Eimer `cooking_fuel` mit `data/tconstruct3/context_int_provider/cooking/time_blazing_blood_bucket.json`
  (30000 geteilt durch den Reduktionsfaktor, Aufbau wie `time_lava_bucket`). Am Server per `FuelHelper.getBurnTime` mit Ofen:
  30000 (Lavaeimer 20000, Kohle 1600). Weitere Brennwerte hatte das Original nicht (nur `FluidEvents.onFurnaceFuel`).
- **Kompost:** Komponente `compostable`. Vanilla-Schlüssel wo passend (Farn 0,65 = `medium`, Ranken 0,5 = `low_medium`, Blätter
  Nether 0,85 = `medium_high`, Kuchen 1,0 = `always_add_one`), neu `compostable/chance_35.json` (Blätter, Setzlinge, Gras, Samen)
  und `chance_40.json` (Enderrinden-Wurzeln). Alle 34 Items mit 20.000 Würfen im Komposter (FakePlayer, `insertItem`) ausgezählt:
  Abweichung unter 1 Prozentpunkt vom Original. Die Werte der alten `compostables.json` stimmten (Kuchen waren dort auch 1,0).
- Tote Dateien `data_maps/item/furnace_fuels.json` und `compostables.json` gelöscht; WARN beim Start weg.
- Komponenten lassen sich nicht per Welttyp abschalten; in Hexxit Legacy sind die Items ohnehin nicht erhältlich.

## T3 – Tinkers 3: Client-Modelle und Modell-Lader

Quelle: `mods/tconstruct3/TODO.md` (27f2, 27g2, 27i, 27j).

- Block-Modell-Lader `tank`, `fluid_texture`, `material_block`, `gui` (`UniqueGuiModel`). Ohne sie meldet das
  Client-Log „Failed to load model“.
- Modifikator-Modelle `trim`, `banner`, `overslime`, `slimeskull`, `smashing_fluid` registrieren
  (`todo/java/.../library/client/modifiers`).
- `ToolModel.registerSmallTool` für die Gieß-/Schmelz-Anzeigen.
- Flüssigkeit im Tank-Item-Modell: eigenes Item-Modell mit `TinkerSprites.fluidQuads`.
- Flüssigkeitsfläche von Abfluss und Steuerung (1.20.1 `FluidTextureModel`).
- Abkühl-Einblendung des Gussstücks (1.20.1 `CastingItemRenderTypeBuffer`).
- Fehlerblock der Schmelzerei durch Wände (`ERROR_BLOCK`).
- `maxSmelteryItemQuads` zählt Items statt Quads.
- Blockmodelle `tconstruct3:block/slimy_mud_*` fehlen (Assets/Lader prüfen).
- `TinkerClient`: Soul-Glass-Overlay.
- `ToolStack.from` warnt bei Test-Stöcken mit `item_model` bei jedem Bild: still machen, wenn das Item kein Werkzeug ist.

Prüfung: Client-Log ohne „Failed to load model“ für `tconstruct3:`, Screenshots von Tank, Schmelzerei und Gießtisch.
Skill `tinkers3-263` (Client-Abschnitte).

Stand: erledigt, im Client geprüft (Xvfb, Szene per RCON). Kein „Failed to load model“ für `tconstruct3:`, keine
`ToolStack`-Warnungen. Gesehen: Tank-Items mit Lava/Gold/Wasser in Hand und Leiste, Laternen, Tanks und Anzeigen mit
Flüssigkeit, Fenster der Steuerung und Abfluss mit geschmolzenem Gold, roter Fehlerblock durch Wände, Gießbecken mit
Eisen: Flüssigkeit → orange getöntes Gussstück, das ausblendet → Eisenblock.
- `material_block`, `gui`, Modifikator-Modelle und `registerSmallTool` waren schon da (T1).
- Neu: `TankModel` (Blockstate-Typ und Item-Modell `tconstruct3:tank`) und `FluidTextureModel` (`tconstruct3:fluid_texture`,
  Items über `mantle:retextured`), beide als `DynamicBlockStateModel`. Der Asset-Import bildet sie nicht mehr auf
  `gui`/`mantle:retextured` ab.
- Abweichung: `Config.tankFluidModel` wirkt nicht. Tanks, Schmelzer und Proxy-Tanks zeichnen die Flüssigkeit immer im
  Block-Renderer (`ITankBlockEntity.isFluidInModel` = false). Nur Laternen (`render_fluid_in_model`) haben sie im Modell.
- Abkühlung: `CastingBlockEntityRenderer.applyCooling` tönt die Quads des Item-Zustands (Access Transformer auf
  `ItemStackRenderState`) und macht sie durchscheinend.
- `ERROR_BLOCK`: eigene Pipeline ohne Tiefentest (`TinkerRenderTypes`, `RegisterRenderPipelinesEvent`).
- `slimy_mud_*`: die Modelle fehlen auch im Original-Tag; der Import schreibt keine Item-Definitionen mehr für Modelle, deren
  Eltern im selben Namensraum fehlen.
- Soul-Glass-Overlay war schon portiert (`CommonsClientEvents.extractBlockOverlay`).

## T4 – Tinkers 3: Daten-Ausschlüsse und Lader ohne ItemStacks

Quelle: `mods/tconstruct3/TODO.md` (27e, 27g).

- Modifikator-Daten und -Rezepte, die noch aus sind, sowie `tinkering/tags/modifiers/`: einzeln einschalten,
  Ladefehler im Log sammeln, beheben. T1 klärt vorher, was wirklich noch fehlt.
- Gießrezepte, die beim Laden `ItemStack`s bauen (`ItemCastingRecipe`: `encyclopedia`, `mighty_smelting`), auf
  `ItemOutput` umstellen und einschalten.
- `LayoutIcon` (Tisch-Layouts) ohne `ItemStack` beim Laden.
- Bottle-Typ der Trank-Flüssigkeiten in `TagPredicate.legacyTag` (TODO 27g).
- BlockItem-Prüfung von `BlockItemProviderModule`.
- Brau-Rezepte mit Schleimblöcken als `recipe/brewing`-Daten.
- `mob_equipment` (Tinkers-Werkzeuge für Mobs).
- `TinkerModifiers`/`TinkerTables`: Abgleich mit dem Original, ob Registrierungen fehlen.

Prüfung: Testserver Integrated bis `Done` ohne `Registry loading errors`. Rezepte über RCON/Crafter. Skill `tinkers3-263`.

**Status: erledigt.** Modifikator-Daten/-Tags, Gießrezepte, `LayoutIcon`, `mob_equipment` waren schon an (27e–27j). Neu:
Bottle-Typ, BlockItem-Prüfung, 59 Brau-Rezepte, Abgleich ohne Lücken; dazu Fortschritte, Beute-Injektionen (Welttyp im
Injektor), Compat-Rezepte, Startbuch eingeschaltet. Am Testserver geprüft (Integrated und Legacy, Braustand, Truhen).
Details: `mods/tconstruct3/TODO.md`, Abschnitt T4.

## T5 – Tinkers 3: Gameplay-Reste

Quelle: `mods/tconstruct3/TODO.md` (27h, 27j, 27k-Rest).

- **EFLN-Explosion:** Die Kugel-Zerstörung des Originals nachbauen (eigene Blockliste statt des privaten Block-Teils
  von `ServerExplosion`), auch in `ProjectileExplosionModule`.
- `EntityMovementChangePacket` in `TinkerNetwork` registrieren (steht als `TODO 27j` auskommentiert).
- `EnderSlimeTeleportEvent` gibt es schon. Prüfen, ob Listener (Modifikatoren) es auslösen bzw. abfangen.
- Effekt-Tooltip des Kuchen-Items (`FoodCakeBlock`), über ein eigenes BlockItem oder `ItemTooltipEvent`.
- Huckepack-Effekt: Symbol je Stufe (`carry`, `carry_2`, `carry_3`) über einen Client-Effekt-Renderer.
- Geoden-Klänge (`GeodeItemObject.BudSize`).
- Features `minecraft:geode`/`ore`/`tree` prüfen.
- Punch-Knockback an Vanilla-Pfeilen.
- Trims an den Rüstungs-Icons: Vanilla-Item-Modelle kennen keine fremden Trim-Materialien. Fälle für
  `tconstruct3:*` in die Item-Definitionen der Vanilla-Rüstungen einhängen, oder die Lücke als Abweichung notieren.
- Befehle `generate …` (Datagen-Hilfen, `todo/java`): entscheiden, ob portieren oder streichen (Hilfe nur für
  Pack-Autoren). Empfehlung: streichen und in TODO.md als Abweichung notieren.
- `ToolInventoryCapability.menuFactory = ToolContainerMenu::new` setzen (TODO 27h), sonst öffnet das Werkzeug-Inventar nicht.
- Kreativ-Tab: `TinkerModifiers.addTabItems` (in `TinkerCommons`) und `ModifierCrystalItem.addVariants` (in `TinkerToolParts`) einhängen.
- `wandererAncientToolWeight` für die Händler-Werkzeuge nutzen oder streichen.

Prüfung: Testserver mit FakePlayer-Befehl (EFLN, Pfeile), Client für Tooltip, Symbole und Trims.

**Status: erledigt.** EFLN-Kugel (auch `ProjectileExplosionModule`), Punch an Vanilla-Pfeilen, Kuchen-Tooltip,
Huckepack-Symbole, Werkzeug-Inventar, Kreativ-Tab, `EntityMovementChangePacket` portiert. Geoden-Klänge, Features und
`EnderSlimeTeleportEvent` waren schon fertig. Gestrichen und als Abweichung notiert: `generate …`-Befehle,
`wandererAncientToolWeight`, Tinkers-Trims an Vanilla-Rüstungs-Icons. Am Testserver geprüft (Integrated): EFLN sprengt
genau die Kugel (34 Blöcke), `place feature` für Geode/Kobalt/Schleimbaum, Pfeil mit Punch 3 stößt 5,2 statt 2,0 Blöcke.
Tooltip, Symbole, Tab und Werkzeug-Inventar nur im Code geprüft (Client-Sicht in T12). Details: `mods/tconstruct3/TODO.md`, Abschnitt T5.

## T6 – Mantle: Bauwerk-Vorschau im Buch

Quellen: `mods/mantle/TODO.md` („Offen aus 27c“), `mods/mantle/todo-27k/`.

- `ContentStructure`, `StructureElement`, `client/book/structure` portieren.
- Eigener Picture-in-Picture-Renderer (`RegisterPictureInPictureRenderersEvent`) mit einer Vorlagen-Welt
  (Template-Level mit den Blöcken der Struktur-NBT), drehbar mit der Maus wie im Original.
- Tinkers nutzt die Vorschau auf 2 Buchseiten (Schmelzerei, Gießerei).

Prüfung: Client-Screenshots beider Seiten. Danach `todo-27k/` löschen. Neues Wissen (PiP-Renderer) in
`client-render-263` oder `tinkers3-263` festhalten.

**Stand (erledigt):** Vorschau portiert, `todo-27k/` gelöscht. PiP-Renderer `StructurePictureRenderer` mit
`StructureRenderState`, Blöcke über `ModelBlockRenderer` gegen ein schlankes `TemplateLevel` (`BlockAndTintGetter`
statt Fake-`Level`), Textur wird nur bei Änderung (Drehung, Animationsschritt) neu gezeichnet. Zwei Fallen: die
Struktur-NBT von Tinkers 3 nennt `tconstruct:`-Blöcke, die es auch im 1.4.3-Port gibt (IDs zuerst im Namensraum der
Datei suchen), und nach dem Datafixer heißen die Paletten-Schlüssel `id`/`properties`. Im Client geprüft: beide Seiten,
Drehen mit der Maus, Aufbau-Animation. Neu: `/mantle book open <buch> "<abschnitt>.<seite>"`. Wissen im Skill
`client-render-263` („3D im GUI: Picture-in-Picture“).

## T7 – Tinkers 1.4.3: Reste

Quelle: `mods/tconstruct/TODO.md`.

- **Farbige Herzen** (`newhearts.png`, schon im Jar): nach dem Muster von Mantles `ExtraHeartRenderHandler`
  (`RenderGuiLayerEvent.Pre`, `player_health`), aber nur in Hexxit Legacy.
- **TFoodStats:** Heilung ab Hunger 12 + 2 × Schwierigkeit statt 18, z. B. über ein Tick-Event, das die
  Vanilla-Heilung ergänzt. Nur Legacy.
- Tooltips der Erzbeeren-Busch-Items.
- Fluid-Capability für die Tinkers-Flüssigkeiten in Tanks und Schmelzerei (Transfer-API), damit Rohre anderer Mods
  greifen. Skill `compat-263`.
- Meißel-Rezepte in JEI. Prüfen: 25f nennt eine JEI-Kategorie Meißel, ggf. nur abhaken.

Prüfung: Testserver Legacy, Client für die Herzen.

**Status: erledigt.** Farbige Herzen (`client/player/LegacyHearts`: eine Reihe wie in 1.5.2, `newhearts.png` je weitere
20 Leben, nicht bei Gift/Wither), TFoodStats (`player/FoodRegen`: nach einem Respawn bis zum nächsten Login Heilung ab
Hunger 12 + 2 × Schwierigkeit, ab 18 weiter Vanilla), Tooltips der Erzbeeren und Busch-Items. Fluid-Capability (26e)
und Meißel in JEI (25f) waren schon da, nur abgehakt. Geprüft am Legacy-Testserver mit Client: 50 Leben = 5 grüne über
gelben Herzen in einer Reihe, Gift zeigt die Vanilla-Giftherzen, Tooltips „Tastes like Creeper“/„Sweet Irony“, nach dem
Respawn heilt Hunger 15 auf „Einfach“ 1 Leben je 80 Ticks.

## T8 – Project Zulu: Structure Placer, Spawner-Editor, Befehle

Quelle: `mods/projectzulu/TODO.md`.

- **Structure Placer** (4 Varianten: Oase, Pyramide, Labyrinth, Friedhof). Ablauf nach der TODO-Datei. Vorher
  `OldLiveGen` so erweitern, dass es neben Blöcken auch Tile-Daten (Truhen, Spawner, `OldTile.Mod`) und Entities
  schreibt. Das nützt auch anderen Mods: Wissen in `worldgen152`-Skill eintragen.
- **Schweben der Strukturmobs:** `setHovering` in `MimicEntity`/`HauntedArmorEntity` speichern.
- **Limited Mob Spawner, Editor** (`GuiLimitedMobSpawner`): Menü nach `menu-gui-263`, Pakete Client → Server.
  Wenn zu groß: als T8b abspalten.
- Dungeon-Befehle `/playsound`, `/streamsound`, `/spawnentity`, `/placeblock`: prüfen, ob die Vorlagen sie
  brauchen. Sonst als Abweichung streichen.

Prüfung: Testserver, Placer über FakePlayer, Ergebnis mit `/data` und Blockabfragen.

**Status: erledigt.** Structure Placer (4 Items; `OldLiveGen.generate`/`build` schreiben jetzt auch Türen, Doppeltruhen,
Tile-Daten und Entities), `ShouldHover` gespeichert, Dungeon-Befehle als Abweichung gestrichen (keine Vorlage nutzt
sie, Vanilla-Befehle decken sie ab). Der Editor ist zu groß für diesen Teil: T8b. Geprüft am Testserver (Placer
direkt und über FakePlayer, Truhen, Spawner, Grabsteine, Mimics).

## T8b – Project Zulu: Editor des Limited Mob Spawners

Quelle: `mods/projectzulu/TODO.md`, Original `projectzulu.common.dungeon` (`GuiLimitedMobSpawner`, `GUISelectionList`,
`GUINBTList`, `GuiScrollingList`, `SpawnerFields`, `CreatureFields`, `NBTTree`/`NBTNode`/`Node`, `NBTHelper`,
`PacketManagerMobSpawner`; zusammen ~2.000 Zeilen).

- Rechtsklick im Kreativmodus öffnet den Editor (`BlockLimitedMobSpawner.onBlockActivated`). Reiner Client-Bildschirm,
  kein Container: Werte des Spawners (Seite 0) und je Eintrag der Spawn-Liste (Mob, Gewicht, NBT-Baum der Mob-Daten,
  Sound), Debug-Modus, „Save & Quit“ schickt die ganze NBT an den Server (Paket Client → Server nach
  `menu-gui-263`, Server prüft Kreativmodus und Entfernung, dann `loadWithComponents`).
- Optional: `SpawnSound` einer SpawnData abspielen (Datei aus `config/Project Zulu/CustomResources`), sonst als
  Abweichung notieren.

Prüfung: Paket über einen temporären Befehl (FakePlayer) auslösen und mit `/data get block` prüfen; Bildschirm nach
`headless-client` oder „nur im Code geprüft“.

**Status: erledigt.** Editor als reiner Client-Bildschirm mit den Texturen des Originals (`textures/gui/mob_spawner.png`,
`creature_list.png` über `original-assets.txt`), Modell ohne Bildschirmklassen (`SpawnerEditorModel`), Spawn-Sound
abgespielt. Geprüft: Modell und Paket am Testserver (FakePlayer: Werte, NBT-Wert ändern, ungültiger Eintrag
verworfen, Überlebensmodus abgewiesen, Debug an/zurücksetzen), Bildschirm im Headless-Client. Dabei gefunden und
behoben: der Anzeige-Mob im Spawner-Renderer hatte keine Entity-ID und brachte den Client zum Absturz.

## T9 – Fehlende Renderer: LegendGear, Falling Meteors

Quellen: `mods/legendgear/TODO.md`, `mods/meteorsmod/TODO.md`. Skill `client-render-263`.

- **LegendGear:**
  - Schwert im Sockel, Himmelsstrahl, Sternenstein-Hülle (Block-Entity-Renderer).
  - Enderbomben-Ring, Sternenstrahl-Stern, Hakenkette (Entity-Renderer).
  - Regenbogen-Erfahrungskugeln.
  - Ziffern auf Köcher/Bombentasche (Item-Dekorator).
  - Portal-Verzerrung von Spiegel und Ender-Rückruf.
  - Leuchtender mystischer Samen bei Gewitter, blinkende Bombe.
- **Falling Meteors:**
  - Schildstrahl (Block-Entity-Renderer), Raumhelm der Kometenkatze.
  - Meteor-Timer-Modell (statt halber Stufe).
  - Partikelbilder aus `particles.png`.
- **Wirbelwindstiefel:** Die doppelte Luftsteuerung nachrüsten, wenn einfach.

Prüfung: Client-Screenshots. Danach die Punkte aus „Client-Prüfung offen“ beider Mods gleich mit ansehen.

**Status: erledigt.** LegendGear: Block-Entity-Renderer für Sockel (Schwert schräg, wie 1.5.2 gespiegelt),
Himmelsstrahl und Sternenstein-Hülle; eigene additive Pipeline (`LGRenderTypes`) auch für die Sternschnuppe samt
Einschlagstrahl; Entity-Renderer für Bombe (blinkt über Custom Model Data), Enderbomben-Ring, GrindStar-Strahl,
Enterhaken mit Kette; Regenbogen-Kugeln (Config `PRISMATIC_XP`); Ziffern auf Köcher/Bombentasche als Item-Modell
(`legendgear:ammo_digit`, Eigenschaft + Tönung); Portal-Verzerrung über `portalEffectIntensity`; Luftsteuerung der
Wirbelwindstiefel. Der mystische Samen hat im Original keine sichtbare Gewitter-Wirkung. Meteors: Schildstrahl und
Beacon-Strahl (Stufe 5), Timer-Modell mit drehenden Splittern, Raumhelm als Katzen-Layer, Schild-Partikel aus
`particles.png`. Im Client gesehen bis auf Hakenkette, GrindStar und Portal-Verzerrung (nur Code).

## T10 – Kleine Client-Reste

Quellen: `mods/betterstorage`, `xreliquary`, `damageindicators`, `mapwriter` (je `TODO.md`).

- **BetterStorage:**
  - Hervorhebung des Slots am Rüstungsständer (Block-Umriss je Slot).
  - Tooltip „Bound backpack …“ des Ender-Rucksacks.
  - Inventory Tweaks: Screens anmelden, nur wenn es einen 26.3-Port gibt, sonst streichen.
  - Frienderman und Endertruhe: Zufallsweg im Testserver beobachten.
- **Reliquary:** Blinzel-Bilder von Salamander- und Gespensterauge (Overlay 0–3 alle 80 Ticks), z. B. über eine
  Item-Modell-Eigenschaft mit der Spielzeit.
- **Damage Indicators:**
  - Weitere Häute (WoWLike, Minimal) und eine Auswahl, oder bewusst bei „Default“ bleiben.
  - Einstell-GUIs: mindestens das Verschieben (`RepositionGui`).
  - Verhalten mit Mehrteiler-Mobs (Enderdrache, Hydra, Naga) prüfen.
- **MapWriter:**
  - Untergrundkarte (im Pack aus, niedrige Priorität: streichen oder nachbauen).
  - Spur (`playerTrailEnabled`) kurz im Client prüfen.

**Status: erledigt.**
- BetterStorage: Slot-Hervorhebung am Rüstungsständer (`client/ArmorStandHighlight`, im Client geprüft), Tooltips des
  getragenen (Ender-)Rucksacks (`BSClient.onTooltip`, nur im Code geprüft: Hover geht im Client ohne Bildschirm nicht),
  Inventory Tweaks gestrichen (kein 26.3-Port, nicht im Pack), Frienderman nimmt die Endertruhe am Testserver von selbst.
- Reliquary: Blinzeln über die Item-Modell-Eigenschaft `xreliquary:eye_blink`, im Client geprüft.
- Damage Indicators: bewusst nur die Haut „Default“; `RepositionScreen` (Taste `.`) mit Schaltern, Maßstab und
  Verschieben, im Client geprüft; Teile von Mehrteiler-Mobs zählen für den Mob (Enderdrache im Client geprüft).
- MapWriter: Untergrundkarte gestrichen; Spur im Code ans Original angeglichen (immer sammeln, nur eingeschaltet
  zeichnen, Deckkraft wie `Trail.addMarker`), im Client nicht angesehen (im Pack aus).

## T11 – Twilight Forest: Mobs und Abgleich

Quelle: `mods/twilightforest/TODO.md`. Skill `twilight-forest-263`, `mobs-263`.

- **Boggard** (im Original „[NYI]“, ohne Ei, nirgends gespawnt): entscheiden, ob er registriert bleibt. Er gehört
  nicht zum Spiel, also nur die Registrierung für alte Welten behalten und das notieren.
- **Turm-Schneemann:** portieren, falls er im Original spawnt. Sonst wie Boggard behandeln.
- `CommandTFLocate`: als `/twilightforest locate` (nächstes Bauwerk über `TFFeature.getNearestFeature`) für Tests.
- Graskolorierung der TF-Biome prüfen.
- **Kern gegen Original:** Der 1.5.2-Server erzeugt ohne Spieler keine Chunks der Dimension 7. Versuchen, im
  Referenz-Server einen FakePlayer oder ein Lade-Ticket in Dim 7 zu setzen, dann `tools/expect.sh` vergleichen.
  Wenn das nicht geht, als dauerhafte Lücke notieren.
- **Hydra am Server** (Abschnitt „Ohne Spieler zu prüfen“):
  - 7 Köpfe, Speichern/Laden,
  - Kopf töten und Nachwachsen,
  - `loot spawn` mit Trophäe.

**Status: erledigt.** Boggard („[NYI]“, nie gespawnt) bleibt unportiert, ohne Platzhalter: 1.5.2-Welten lassen sich
in 26.3 nicht laden. Einen Turm-Schneemann gibt es in Twilight Forest 1.18.1 nicht. `/twilightforest locate [art
[zellen]]` (`TFCommand`). Gras-/Laubfarben von Dunklem Wald, Sumpf und Feuersumpf wie im Original (Verzauberter
Wald: Zufallsfarben ohne Gegenstück). Kern gegen Original erstmals möglich: Hilfsmod `tools/original/TFGenMod.java`
erzeugt im 1.5.2-Server Chunks von Dim 7 (`tools/original_twilight.sh`); Biome 100 %, Hohlhügel mit allen Spawnern
und Truhen bitgenau. Dabei gefunden: Artifice, ChocoCraft, LegendGear und WildCaves 3 generierten im Port nur in
Dim 0, im Original auch im Zwielichtwald, behoben. Rest wie in der Oberwelt (Generator-Reihenfolge des
`HashSet`), Einzelheiten in `mods/twilightforest/TODO.md`. Hydra am Server geprüft (Köpfe, Nachwachsen,
Speichern/Laden, Beute).

## T12 – Client-Sichtprüfung: Tinkers 1.4.3 und Tinkers 3

Quellen: `mods/tconstruct/TODO.md` („Client-Prüfung offen“ 25b–25f), `mods/tconstruct3/TODO.md` (27g2, 27h2, 27i,
27j, 27k), `mods/mantle/TODO.md`. Skill `headless-client`.

- **Tinkers 1.4.3 (Welt Hexxit Legacy):**
  - Werkzeugmodelle, Bogen-Spannzustände, Pfeil- und Dolch-Renderer, Bratpfanne.
  - Alle GUIs, Tische, Schmelzerei mit Renderern.
  - Flüssigkeiten, Busch-Modelle, Schleimwelt, Handbuch, Tabs.
  - Verbundenes Glas, Zugbrücke/Landmine (Tarnung, GUIs), Barrikaden.
- **Tinkers 3 (Welt Hexxit Integrated):**
  - Bildschirme der Tische, Schmelzerei, Legierer.
  - Kanal, Kanonen, Werkzeug-Tank.
  - Angelhaken, Flüssigkeitsstrahl, Werkzeug-Inventar, Tasten, Ladebalken, Abbau-Umrisse.
  - Schleimschädel mit Köpfen am Spieler, Karten im Rahmen, Klarer Rüstungsständer.
  - JEI-Kategorien, die noch nicht im Bild geprüft sind.
  - Buch-Symbole „Tier 1 General/Ranged“, „Basic Ammo“.
  - Legacy: ist alles `tconstruct3` ausgeblendet?
- **Mantle:** verbundenes Glas, Tische mit Holz, Gauge-Tooltip, Nebenhand-Anzeige.

Jeden gefundenen Fehler sofort beheben, wenn klein. Sonst als neuen Unterteil hier eintragen.

**Stand T12 (erledigt):** Geprüft und Befunde in `mods/tconstruct/TODO.md`, `mods/tconstruct3/TODO.md` („T12“) und
`mods/mantle/TODO.md`. Behoben: Absturz beim Öffnen des Kreativinventars (Tinkers-3-Muster doppelt im Reiter
„General“), Schmelzerei-Bildschirm von Tinkers 3 (Abdunklung, Lage von Fenster/Flüssigkeiten), unübersetzte
Flüssigkeits-Einheiten (ImportTagAssets benennt Lang-Schlüssel in JSON-Assets um), Tinkers-1.4.3-Pfeile um 90° verdreht,
JEI über den Seitenpanels von Werkzeugstation, Teilbauer und Schablonentisch. Nachgezogen: JEI-Brennstoffdauer
fester Brennstoffe (Server schickt die Brennwerte, `SyncFuelDurationsPacket`; Holzkohle 80 s). Rest → T12b.

## T12b – Client-Sichtprüfung: Tinkers-Reste

Quellen: `mods/tconstruct/TODO.md` und `mods/tconstruct3/TODO.md` (jeweils „Noch nicht im Bild (T12b)“), `mods/mantle/TODO.md`.
Skill `headless-client` (Abschnitt „Erfahrungen aus T12“).

- **Tinkers 1.4.3 (Legacy):** JEI-Ausschlussbereiche an Werkzeugstation/Teilbauer/Schablonentisch im Bild, Dolch im Flug,
  Bratpfanne (Item, Anzeigen), Kanal, Trockengestell mit Inhalt, Schmelzerei-Scrollen ab 3 Lagen, Rucksack-Tab, Taste O,
  Essenzkristall, Schleiminsel, Tüftler-Handel, JEI-Kategorien.
- **Tinkers 3 (Integrated):** Kanal, Kanonen, Werkzeug-Tank, Angelhaken, Flüssigkeitsstrahl, Werkzeug-Inventar, Tasten,
  Ladebalken, Abbau-Umrisse, Karten im Rahmen, Schleimschädel mit Köpfen am Spieler, Legierer mit Heizer, Foundry;
  JEI: Abtrennen, Teilebauer, Arbeitstisch, Werkbank-Erweiterungen, Transfer-Knöpfe.
- **Hover-Tooltips** (Gauge, Nebenhand, Werte-Panels): unter Xvfb kommt keine Mausbewegung an; nur im Code prüfen oder
  einen Weg finden (z. B. Mausposition beim Klick merken, Skill T10).

**Stand T12b (erledigt, Rest → T12c):** Im Bild geprüft, Einzelheiten in `mods/tconstruct/TODO.md`, `mods/tconstruct3/TODO.md`
(je „T12b“) und `mods/mantle/TODO.md`. Beide ungeprüften Fixes aus dem Zwischenstand bestätigt (Flüssigkeit im
Werkzeugkopf, Gauge-Tooltip im HUD). Tinkers 3: Kanal, Kanonen, Werkzeug-Inventar, Ladebalken, Hammer-Umriss, Angelhaken,
Karten im Rahmen, Schleimschädel am Spieler und Ständer, Foundry- und Heizer-Bildschirm, JEI Abtrennen/Teilebauer/Werkbank.
Tinkers 1.4.3: Bratpfanne, geworfener Dolch, Trockengestell, Rucksack-Tab, Taste O, Essenzkristall, Tüftler-Handel,
Eingabe-Slots je Werkzeug, JEI Casting Table. Behoben: JEI „Severing“ zeigte „?“ statt des Mobs
(`EntityIngredientRenderer`, Entity-ID unzugewiesen), Rechtsklick mit Gegenstand in der Hand öffnete die Taschen der
Reisenden Weste (`ClientInteractionHandler`, Prüfung auf leere Hand); beides im Bild bestätigt. Nur im Code: Schmelzerei-
Scrollen ab 3 Lagen, Tasten Z/I. Hover-Tooltips gehen doch (Trick im Skill `headless-client`, „Erfahrungen aus T12b“).
**Offen → T12c:** Schleiminsel (nicht auslösbar), Kanal 1.4.3 mit Flüssigkeit, übrige JEI-Kategorien 1.4.3 (Schmelzen,
Legieren, Trockengestell, Werkzeugbau, Modifikatoren, Meißel), Nebenhand-Anzeige (Mantle), Foundry mit Inhalt.

## T12c – Tinkers-Reste im Bild (klein)

Quellen: die „T12b“-Abschnitte in `mods/tconstruct/TODO.md`, `mods/tconstruct3/TODO.md`, `mods/mantle/TODO.md`.
Schleiminsel über `tconstruct:slime_islands` sehen (ein Weltgenerator-Test mit `tools/expect.sh` oder ein Chunk, in dem
`SlimeIslandGen` zuschlägt), Kanal 1.4.3 mit Flüssigkeit (Schmelzerei + Hahn), JEI-Kategorien 1.4.3 einzeln anklicken
(Items über das Kreativ-Suchfeld und `item replace` holen), Nebenhand-Anzeige und Foundry mit Inhalt.

**Stand T12c (erledigt):** Alles im Bild geprüft, Einzelheiten in `mods/tconstruct/TODO.md`, `mods/tconstruct3/TODO.md` und
`mods/mantle/TODO.md` (je „T12c“). Schleiminsel: neuer Modus `tools/expect.sh <seed> slimeislands <n>` (Hook
`SlimeIslandGen.built`) liefert die Chunks, Insel bei 224,32 (Seed 1234) im Bild. Kanal 1.4.3 mit Eisen, Foundry-Bildschirm
und -Block-Renderer mit drei Metallen, Nebenhand-Anzeige (nur sichtbar mit Kampf 26.3, siehe Mantle-TODO: combat152 setzt
Abklingzeit auf 0 und „Attack Indicator“ auf OFF) und alle JEI-Kategorien 1.4.3 (Schmelzen, Legieren, Trockengestell,
Werkzeugbau, Modifikatoren, Meißel). Behoben: JEI „Alloying“ (Flüssigkeitsbalken gegen feste Kapazität 144) und das Symbol des
Reiters „Chisel“. Kein Rest.

## T13 – Client-Sichtprüfung: Twilight Forest

Quelle: `mods/twilightforest/TODO.md`, alle Abschnitte „Client-Prüfung offen“ und „Im Client prüfen“.

- **Dimension:** Himmel, Nebel, Sterne, Helligkeit, Portal und Partikel, Wasserfarben.
- **Blöcke:**
  - Nagastein-UV-Drehungen, magisches Laub, Moos-/Kleefleck.
  - Kritter, Glühwürmchen.
  - Turmblöcke, Ghast-Falle.
- **Mobs:**
  - Alle Modelle, besonders Fragewidder, Mückenschwarm, Zweibeiner-Hüte (`OldBiped`).
  - Turm-Ghast.
  - Bosse: Naga, Lich, Minoshroom, Ur-Ghast, Hydra (Hälse, Kiefer, Treffer der Teile).
- **Ausrüstung:** Rüstungen, Item-Modelle, Trophäen, Entwerkbank-GUI, Karten (Zauber-, Labyrinth-, Erzkarte).

**Stand T13 (erledigt, Rest → T13b):** Im Bild geprüft, Einzelheiten in `mods/twilightforest/TODO.md` („T13“). Dimension,
Blöcke, alle Mobs und Bosse, Trophäen, Items, Rüstungen, Entwerkbank, alle drei Karten (Hand und Rahmen) in Ordnung.
Behoben: Glühwürmchen (Block, Partikel, Glas) mit Fehltextur – `ImportOriginalAssets` schrieb bei mehrfach genannter
Quelldatei nur das letzte Ziel; weißer Glüh-Umriss an Trophäen, Mondwurm, Schleimkäfer, Geist, Fragewidder
(`submitModel` mit Umrissfarbe `-1`, Stolperfalle im Skill `client-render-263`); Sonne und Morgenrot am Himmel (das
Original zeichnete nur Sterne, die sich mit der Zeit drehen; `TFClient.sky`).

## T13b – Twilight-Forest-Reste im Bild

Quelle: `mods/twilightforest/TODO.md`, „T13 – nicht im Bild“. Skill `headless-client` (Szene im Zwielichtwald:
`execute in twilightforest:twilight_forest run …`, Plattform hoch in der Luft, `forceload`).

- Lich im Kampf: Klone (grau, durchsichtig), Bomben, Diener; Amulett-Effekt; Magnet und Mondwurm-Königin beim Benutzen.
- Hydra im Kampf (ohne `NoAI`, Spieler mit Resistenz): sterbender Kopf kippt, Explosionen am Hals, Mörser, Kopf-Treffer
  mit offenem Maul, Pfeile auf Teile.
- Karminit-Baumeister und Turmschlüssel mit Spieler, Bilderrahmen in der Turmschmiede, Funken.

**Stand T13b (erledigt):** Alles Genannte im Bild geprüft (Einzelheiten in `mods/twilightforest/TODO.md`, „T13b“).
Behoben: Lich-Bombe ließ den Server mit `StackOverflowError` abstürzen (Explosion traf die eigene Bombe, `hurtServer`
rief wieder `explode`), `LichBomb` entfernt sich jetzt vor der Explosion. Nur im Code geprüft: Mörser-Größe beim
Anschwellen, Amulett der Bewahrung I/II, Hover-Tooltips.

## T14 – Client-Sichtprüfung: übrige Mods

Quellen: „Client-Prüfung offen“ in `betterstorage`, `infernalmobs`, `legendgear`, `meteorsmod`, `secretrooms`,
`xreliquary` (je `TODO.md`).

- **BetterStorage:** Blockrenderer (Ausrichtung, Deckel), Rucksack am Spieler und am Frienderman, Screens, JEI.
- **Infernal Mobs:** HUD (Name, Leiste, Modifikator-Zeilen), Partikel.
- **LegendGear:** Partikel, Item-Modelle, Krug, Sockel, Stirnband/Stiefel am Spieler, JEI-Spezialrezepte.
- **Falling Meteors:** Meteor-Modell, Alien Creeper, Kometenkatze, Detektor-Nadeln, Rüstungen.
- **SecretRooms:** Tarn-Modell, Tönung, `/srm-show`, Einweg-Taste.
- **Reliquary:** Billboards, Item-Tönungen, Kelch/Münze, Altar-Leuchten, JEI-Seiten.

**Stand T14 (erledigt):** Alle sechs Mods im Bild geprüft (Einzelheiten in den TODO.md von `betterstorage`, `infernalmobs`,
`legendgear`, `meteorsmod`, `secretrooms`, `xreliquary`). Behoben: Falling Meteors ließ den Client abstürzen, sobald ein
Meteor in Sichtweite fiel (`FallingMeteor.tick` rief auf dem Client `move()`, 26.3 wirft dort `IllegalStateException`);
der Client setzt die Position jetzt mit `setPos`. Nur im Code geprüft: Sternenstrahl-Stern (`GrindStarEntity` ohne Werfer),
Luftsteuerung der Wirbelwindstiefel, Schlüsselring-Screen, Spezialrezepte von LegendGear in JEI, Eiskugel-Textur und
Altar-Leuchten nach Tageszeit bei Reliquary, geöffnete Geheimtür, Hover-Tooltips.
