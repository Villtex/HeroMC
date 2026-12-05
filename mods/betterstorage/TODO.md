# BetterStorage – offene Punkte

- [x] 1. network, entity (Frienderman), recipe (Key/Lock/Combo), Build grün
- [x] 2. Client: Blockrenderer (Truhe, Spind, Rüstungsständer, Rucksack), Rucksack am Spieler, Screens, Item-Farben, Frienderman-Renderer
- [x] 3. Ressourcen: Blockstates, Modelle, Sprache, Rezepte, Loot, Texturen (original-assets.txt), JEI-Plugin
- [x] 4. Abgleich mit Registry/CommonProxy, Dungeon-Beute, OldGameIds
- [x] Prüfung: pack, Testserver, Verhalten (Crafter-Rezepte, Kisten-Stapel, Schloss/Schlüssel, Rucksack, Frienderman-Tausch)
- [x] Rüstungsständer: Hervorhebung des Slots unter dem Cursor (`client/ArmorStandHighlight`, ersetzt den Block-Umriss; T10, im Client geprüft)
- [x] ~~Inventory Tweaks: Screens anmelden~~ gestrichen (T10): Inventory Tweaks hat keinen 26.3-Port und ist nicht im Pack
- [x] Tooltips des getragenen Rucksacks und Ender-Rucksacks („Contains items …“, „Bound backpack …“) über `ItemTooltipEvent` in `BSClient` (T10, nur im Code geprüft: im Client ohne Bildschirm kommt die Mausbewegung nicht an)
- [ ] Client-Prüfung offen: Blockrenderer (Ausrichtung, Deckel), Rucksack am Spieler/Frienderman, Item-Darstellungen, Screens, JEI
- [x] Frienderman nimmt die Endertruhe von selbst (T10, Testserver: Steinkasten mit 16 Endertruhen, nach unter 4 Minuten eine Truhe genommen, Ender-Rucksack an seinem Platz abgelegt)
