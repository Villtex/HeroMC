# Falling Meteors – offen und bewusste Abweichungen

Port begonnen von einem Subagenten (Kern, Blöcke, Items, Entities, Krater, Ereignisse), in der Hauptsession
fertiggestellt (Netzwerk, Client, Ressourcen, Prüfung, Fallgeschwindigkeit des Meteoriten).

## Client-Prüfung (T9 und T14)
Im Client gesehen (T9): Schildstrahl, Beacon-Strahl des Schilds auf Stufe 5, Schild-Partikel, Timer-Modell,
Raumhelm der Kometenkatze.
Im Client gesehen (T14): fallender Meteor (dunkler Block mit Rauchspur, danach Krater mit Feuer, Meteorgestein, Eis),
Alien Creeper (lila Kristallkörper mit blauem Leuchten), Kometenkatze, Frezarite-Rüstung am Spieler (Rückansicht),
Detektor-Nadeln (Absturz-, Nähe-, Zeitdetektor drehen sich).
**Behoben (T14):** `FallingMeteor.tick` rief auf dem Client `move()`; 26.3 wirft dort `IllegalStateException`
(„Attempted to move entity on a logical side not permitted to simulate movement“) und beendet den Client, sobald ein
Meteor in Sichtweite fällt. Der Client setzt die Position jetzt selbst (`setPos` mit der Bewegung), nur der Server ruft `move()`.

## Nicht portiert (Client)
~~Schildstrahl, Raumhelm der Kometenkatze, Meteor-Timer-Modell, Partikelbilder aus particles.png~~ (T9:
`MeteorsRenderers`, `ShieldParticle`).

## Bewusste Abweichungen
- Konfiguration als STARTUP-Config mit den Pack-Werten (`MeteorsConfig`).
- Pakete MetSettings und MetChunk entfallen (nur für Tooltips); der Rest ist eine Sync-Nutzlast (`MeteorNetwork`).
- Cold Touch und Magnetization: Kosten des Originals (min 40 über max 31), also nie am Zaubertisch, wie damals.
- Blockdrops nach Hitze als Loot-Tabellen (Glück als uniform_bonus_count genähert).
- Sounds .wav → .ogg beim Asset-Import (ffmpeg).
