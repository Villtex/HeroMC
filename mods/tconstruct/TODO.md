# Tinkers' Construct – offen nach Teil 25f (Port abgeschlossen)

**Teil 27a:** 1.4.3 gilt nur noch in Hexxit Legacy (Integrated bekommt Tinkers 3.12.1, `mods/tconstruct3`). Rezepte und
Entity-Beute tragen `worldgen152:world_type` `legacy:true` (`tools/legacy_condition.py`). `tools/gen.py` ist hinter den
Handänderungen aus 26b/26e zurück (c:-Tags, Integrated-Features, Rezepte über Tags): nicht neu laufen lassen, ohne es
vorher nachzuziehen.

Stand nach 25a (Werkzeug-Kern) und 25b (Werkzeuge im Einsatz, Darstellung). Was die nächsten Unterteile brauchen oder nachholen müssen.

## Nach 25b – kleine Abweichungen und Offenes

- Bei normalen Schlägen (Vanilla-Angriff + combat152) kommen Zusatzschaden der Modifikatoren, Sprint-Ausfall des
  Langschwerts und Schadensfaktor nach Krit und Blocken des Ziels (im Original davor); Rückstoß-Modifikator ohne die
  0,1 nach oben. Sense und geworfener Dolch nutzen die ganze 1.5.2-Formel (`ToolCombat.attack`), dort ohne
  Verzauberungsschaden (Tinkers-Werkzeuge sind nicht verzauberbar außer über Lapis/Seide).
- Meißel-Stufen der späteren Teile: `Detailing.add(...)` für Obsidian/Sandstein/Barren → Multi-Ziegel (multiBrick 0–13,
  multiBrickFancy 0–15, 25f), Geschwindigkeitsblöcke (speedBlock 0–6, 25f); die versengten Blöcke sind mit 25c eingetragen;
  die Gegenstands-Zutaten (Eisenbarren, Gold, Lapis, Diamant, Redstone, Knochen, Schleim, Fleischblock, Endstein,
  Aluminium) brauchen dann eigene Einträge, weil `Detailing` heute nur Blöcke kennt.
- Erledigt mit 25f (abgehakt in T7): JEI für die Meißel-Rezepte.
- Trankwerfer: das Geräusch "launcher_clank" fehlt im Archiv, ersetzt durch das Armbrust-Laden.
- Pfeile, die einen Mob treffen, landen wie im Original in einem leeren Ausrüstungs-Slot (sichtbar in der Hand).
- Erledigt mit 25e: Enthaupten (Köpfe). Erledigt mit 25f: Meißel-Stufen für Ziegel/Brownstone (auch aus Items), JEI-Kategorie Meißel.

## Nach 25c – Schmelzerei

- Erledigt: Gussformen, Metallteile durch Gießen, Werkzeugschmieden-Rezepte, leere Gussformen, Metallblöcke, Erze, Grout.
- Erledigt mit 25f: klares Glas gießen/schmelzen, Tanks mit klarem Glas, Brownstone aus Kies + Zinn. Beute der Doppelstufen
  und Tanks auf das 26.3-Format (`modifier`/`condition`) korrigiert.
- Erledigt mit 25d: Erzbeeren schmelzen (16 mB bei 100°) und im Ofen (Klumpen), Rezept für blauen Schleimschlamm.
- Erledigt mit 26e (abgehakt in T7): Fluid-Capability (`Capabilities.Fluid.BLOCK`) für Tanks, Abfluss, Gießblöcke und
  Kanäle über `smeltery.LiquidHandler` (`ItemCapabilities`).
- Fluss-Blöcke alter Welten (1313/1314) werden geschmolzenes Eisen (die Art stand in einer TileEntity).

## Nach 25d – Welt

- Schleiminseln: Form, Erosion und Bäume zog das Original aus `new Random()` ohne Seed (nicht seed-fest); hier eine eigene
  `Random` je Chunk aus Welt-Seed und Chunk (`SlimeIslandGen.islandRandom`). Rarität, Becken und Gras nutzen wie im Original
  die gemeinsame Zufallsfolge.
- Blauer Schleim: keine natürlichen Spawns (das Original las „Activate Blue Slime Spawns“ nie und meldete keinen Spawn an);
  er kommt nur aus flüssigem blauem Schleim (Zufallsticks statt der Fluid-Ticks des Originals). Reiter aus `initCreature`
  (Skelett/Creeper, Königsschleim mit Gefolge) gibt es nur beim Spawn-Ei des Originals (`TitleIcon`, 25e).
- Erledigt mit 25e: leerer Kanister und Herzkanister mit Wirkung.
- Tüftler (Beruf 78943): Handel 14 Kolben → Aluminium-Beerenbusch, 23 Kolben → Eisen-Beerenbusch (was `addToListWithCheck`
  vom Original übrig ließ), beide gleich auf Stufe 1/2 statt eines je Stufe. Ohne Arbeitsblock; Strukturdorfbewohner kommen
  mit Stufe 2.
- Erledigt mit T7: Tooltips der Erzbeeren und Busch-Items („Sweet Irony“ …, `tooltip.tconstruct.oreberry.*`).
- Schleimblätter zerfallen ohne Holz oder erstarrten Schleim im Umkreis 4
  (vereinfacht wie bei Natura).
- Musterkiste mit freien Mustern ("Add Patterns to Pattern Chests" = false im Pack) – nichts zu tun.
- Erledigt mit 25e: Handbuch-Rezepte.

## Nach 25e – Spieler

- Erledigt mit T7: farbige Herzen (`client/player/LegacyHearts`, nur Legacy): die Vanilla-Ebene `player_health` wird ersetzt,
  eine Reihe mit höchstens 10 Herzen wie in 1.5.2, darüber `newhearts.png` je weitere 20 Leben (nicht bei Gift/Wither).
  Absorption wie in Vanilla in der Reihe darüber; die farbigen Herzen wackeln mit (im Original nicht).
- Erledigt mit T7: TFoodStats (`player/FoodRegen`, nur Legacy): wie im Original nur nach einem Respawn bis zum nächsten
  Login, Heilung 1 je 80 Ticks ab Hunger 12 + 2 × Schwierigkeit. Abweichung: ab Hunger 18 heilt weiter Vanilla (mit dem
  Sättigungs-Schub bei 20 und Erschöpfung je Herz, die TFoodStats nicht hatte); ergänzt wird nur der Bereich darunter.
- Goldener Kopf Damage 1 (leuchtend, Regeneration IV …) hatte kein Rezept und keinen Kreativ-Eintrag: weggelassen.
- Rezepte Goldene Karotte bzw. Goldener Kopf aus Gold-Erzbeeren um einen Apfel haben dasselbe Raster wie der Goldene Apfel, der in 1.5.2
  immer gewann: nur der Goldene Apfel ist eingetragen.
- Knochenmehl am Schleimsetzling wirkte im Original nur im Kreativmodus (Metadaten-Prüfung); nicht nachgebaut.
- Erledigt mit 25f: Essenz-Extraktor.
- Erledigt mit 25f (Namen passen, Brownstone = `rough_brownstone`): Handbuch-Bilder von 25f-Blöcken (Klarglas, Brownstone, Punji, Barrikade, Zugbrücke, Feueranzünder) bleiben leer, bis es sie gibt
  (`client/manual/ManualIcons` sucht sie über den Namen: `clear_glass`, `brownstone`, `punji_sticks`, `oak_barricade`, `drawbridge`,
  `igniter` – in 25f diese Namen verwenden oder dort anpassen).

## Nach 25f – Deko, Fallen, Redstone

- Nicht portiert, weil im Original ohne Rezept und unfertig (Debug-Ausgaben, halbes Kristall-System `Crystallinity`):
  Lichtaggregator (1327), Lichtkristall (1335) mit Entity `Crystal`, Antilicht (1342). `dimension/*` war nie registriert.
- Rezept Kürbislaterne aus Kürbis + Steinfackel: im Original kaputt (Schlüssel `s` statt `w`, ergab Laterne aus einem Kürbis) –
  weggelassen.
- „logWood“ für die Eichenbarrikade: hier die übrigen Vanilla-Stämme (Tag `tconstruct:other_logs`), keine Stämme anderer Mods.
- Landmine: die Auslöseart stand im Tile Entity; alte Welten (1334) werden immer die Holz-Landmine (alles).
  Vier eigene Blöcke statt eines Items mit Damage. Die Raketen-/Feuerball-Kombination: ohne lebenden Auslöser fliegt
  der Feuerball ohne Besitzer.
- Zugbrücke: `drawbridgeState`-Tabelle vereinfacht: zurückgenommen wird, was als Item gleich dem im Slot ist, außer
  den „nie“-Blöcken (Grundgestein, Kolbenkopf, Spawner, Pflanzen, Portale, Kuchen); Wasser/Lava gibt es nicht als Item.
- Verbundenes Glas: Mehrteil-Modell aus der Original-Tabelle (`gen_deco.py` liest `GlassBlockConnected.java`); Ausrichtung
  der Randtexturen (v. a. Unterseite) nur im Client prüfbar.

## Client-Prüfung (T12)

Im Client geprüft (Testserver, Hexxit Legacy): alle Tische/Stationen als Blockmodell, Werkzeugstation, Schmiede,
Teilbauer, Schablonentisch, Musterkiste, Werkbank-Station, Bratpfanne, Landmine und Zugbrücke (GUI), Essenz-Extraktor (Buch,
Chat-Anzeige), Schmelzerei (Blöcke, Inhalt in Lagen, GUI mit Flüssigkeiten und Lava-Tank, Abfluss/Hahn/Gießtisch),
Tarnung von Zugbrücke (Moosbruchstein) und Landmine (Gras mit Biom-Tönung), Klarglas verbunden (Scheiben wie im Original
`PaneBase` einzeln), Büsche je Stufe (reif mit Erz), Schleimgras/-blätter/-setzling/-gras, Barrikade, Punji, Steinfackel,
flüssige Metalle/Schleim/Glas, Blauer Schleim und Königsschleim (Bossleiste), Werkzeuge aus Schichten im Kreativ-Reiter,
Bögen, Pfeile, Trankwerfer, Bogen-Spannzustände, Rüstungs-Tab mit Leerplatz-Bildern, Handbuch (Layout 412×200, Blättern,
Werkzeug-Seiten), in Legacy kein `tconstruct3` in JEI/Kreativsuche.
Behoben in T12: Pfeil-/Dolch-Renderer lag um 90° verdreht (1.5.2 spiegelte das Icon, `ToolProjectileRenderer`), JEI-Liste
überdeckte die Seitenpanels von Werkzeugstation/Schmiede, Teilbauer und Schablonentisch (`extraAreas` + Gui-Handler,
nur im Code geprüft).

## T12b (Client, Testserver Hexxit Legacy)

Im Bild geprüft: Bratpfanne als Item (Hand und Tooltip), geworfener Dolch (steckt als Modell im Boden, Halten ~1 s wirft),
Trockengestell mit Rindfleisch (Rechtsklick), Rucksack-Tab, Taste O (Rüstungs-Tab mit Zusatz-Slots), Essenzkristall
(Item und Tooltip), Tüftler-Dorfbewohner mit Handelsfenster (Holz gegen Erze), Eingabe-Slots je Werkzeug in der
Werkzeugstation (Kurzbogen, Breitschwert, Schlachtschild, Mattock), JEI-Kategorie „Casting Table“ (Zinnbarren,
Geschmolzene-Bronze-Eimer) und Herd-Rezepte, Hover-Tooltips (Trick siehe Skill `headless-client`).
Nur im Code geprüft: Schmelzerei-Scrollen ab 3 Lagen (`SmelteryScreen`, Scrollleiste bei `layers() > 2`).
Nicht im Bild: Kanal mit Flüssigkeit (nur der Block gesetzt), Schleiminsel (`/place feature tconstruct:slime_islands`
liefert immer „Failed“, die Generatoren laufen nur über die Chunk-Brücke), JEI-Kategorien Schmelzen, Legieren,
Trockengestell, Werkzeugbau, Modifikatoren, Meißel (nur die Registrierung im Code gesehen).
Hinweis zum Prüfen: ein Werkzeug ohne `tconstruct:tool`-Komponente (`give tconstruct:dagger`) zeigt kein Symbol; Stapel aus dem
Kreativ-Suchreiter holen oder Komponente mit `head/handle/stats/durability` per `item replace` setzen.

## T12c (Client, Testserver Hexxit Legacy, Seed 1234)

Im Bild geprüft: Schleiminsel (Chunk gefunden mit `tools/expect.sh 1234 slimeislands 2` -> Inseln bei 224,32 und -64,176;
bei 224,32 im Bild: Schleimgras, Schleimteich, blaue Schleimbäume), Kanal mit geschmolzenem Eisen (Tank per
`data merge block … {Liquid:{id:"tconstruct:molten_iron",amount:4000}}`, drei Kanäle `casting_channel[west=true,east=true]`
daneben, Rechtsklick auf den Kanal am Tank; Flüssigkeit im Kanal und im Tankfenster zu sehen), JEI Schmelzen, Legieren,
Trockengestell (Leder), Werkzeugbau, Modifikatoren, Meißel (Katalysator-Reiter über Rechtsklick auf Controller, Trockengestell,
Werkzeugstation, Meißel in der JEI-Liste).
Behoben: JEI „Alloying“ zeigte die Flüssigkeiten als leere Kästen mit Streifen (Kapazität fest 144, die Mengen sind 1 bis 3);
jetzt gilt der größte Betrag der Zeile als voll (`LiquidCategory.capacity`). JEI-Reiter „Chisel“ ohne Symbol (Werkzeug ohne
`tconstruct:tool`-Komponente): Symbol ist jetzt ein gebautes Werkzeug (`TinkerCategory` mit `ItemStack`-Symbol).
Hilfsmittel: `SlimeIslandGen.built` (Hook für `tools/expect.sh`), Modus `slimeislands <anzahl>`.
Hinweis: Inseln liegen bei y 100 bis 152; nicht mit `execute if block` an einem Punkt suchen (Ränder ausgehöhlt), sondern ins
Bild fliegen (Spectator, ab ca. y 135, Wolken stören unterhalb von 192 nicht).
Nur im Code: nichts. Nicht im Bild: nichts mehr offen.
