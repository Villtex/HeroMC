# SecretRoomsMod – offen und bewusste Abweichungen

## Client-Prüfung (T14, im Bild)
Tarn-Modell: Geisterblock in Steinziegel-, Gras-, Bretter- und Laubwand nicht zu erkennen (Gras und Laub mit der Tönung
des Nachbarn), Einwegglas (`facing=north` zeigt Glas von Süden und den kopierten Block von Norden, wie im Code), geheime
Tür, Falltür (Platte in der Wand, Rest durchsichtig, weil ein Falltür-Block dünn ist), Treppe; `/srm-show` („Camo blocks
made obvious“) zeigt Tür, Hebel, Knopf, Glas, Truhe mit eigenem Modell; Einweg-Taste schaltet auf „OneWayBlock facing set
to Away“ (die Belegung in `options.txt` stand auf Ziffernblock 4, Vorgabe ist Backslash; per `xdotool` kam KP_4 an).
Nur im Code geprüft: Tür im geöffneten Zustand.

## Bewusste Abweichungen
- Es wird nur der Blockzustand kopiert, nicht die Block-Entity-Daten (copyTE). Kopiert werden volle Würfel mit Modell
  ohne Block-Entity (1.5.2 nahm auch Halbstufen und andere Standard-Blöcke).
- Bei mehreren gleichwertigen Nachbarn nimmt die Wahl den ersten (unten, oben, West, Ost, Nord, Süd); im Original
  zufällig, weil `BlockHolder.equals(Object)` immer falsch war.
- Die Tarnung wird im ersten Tick nach dem Setzen gewählt (`onLoad`), damit sie auch bei `/setblock` und Vorlagen greift.
- Tarnblöcke sind immer lichtundurchlässig (1.5.2: Lichtdurchlässigkeit des kopierten Blocks).
- Der Knopf ist zwei Blöcke (Stein, Holz) statt Damage 0/1; beide bleiben 30 Ticks gedrückt wie im Original.
- Die Treppe hat immer die untere Form (das Original kannte keine umgedrehte Treppe).
- Mit `/srm-show` zeigen Fackelhebel und feste Luft weiterhin nichts Eigenes (Original: TorchLever- bzw.
  SolidAir-Textur).
- Wasserflasche in den Feste-Luft-Rezepten als Komponenten-Zutat (Trank „Wasser“).
