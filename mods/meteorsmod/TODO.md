# Falling Meteors – offen und bewusste Abweichungen

Port begonnen von einem Subagenten (Kern, Blöcke, Items, Entities, Krater, Ereignisse), in der Hauptsession
fertiggestellt (Netzwerk, Client, Ressourcen, Prüfung, Fallgeschwindigkeit des Meteoriten).

## Client-Prüfung offen
Im Client gesehen (T9): Schildstrahl, Beacon-Strahl des Schilds auf Stufe 5, Schild-Partikel, Timer-Modell,
Raumhelm der Kometenkatze. Weiter nur im Code: Meteor-Modell, Alien Creeper, Detektor-Nadeln, Rüstungen am Spieler.

## Nicht portiert (Client)
~~Schildstrahl, Raumhelm der Kometenkatze, Meteor-Timer-Modell, Partikelbilder aus particles.png~~ (T9:
`MeteorsRenderers`, `ShieldParticle`).

## Bewusste Abweichungen
- Konfiguration als STARTUP-Config mit den Pack-Werten (`MeteorsConfig`).
- Pakete MetSettings und MetChunk entfallen (nur für Tooltips); der Rest ist eine Sync-Nutzlast (`MeteorNetwork`).
- Cold Touch und Magnetization: Kosten des Originals (min 40 über max 31), also nie am Zaubertisch, wie damals.
- Blockdrops nach Hitze als Loot-Tabellen (Glück als uniform_bonus_count genähert).
- Sounds .wav → .ogg beim Asset-Import (ffmpeg).
