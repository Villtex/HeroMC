# LegendGear – offen und bewusste Abweichungen

## Client-Prüfung offen
Im Client gesehen (T9): Sockel mit Schwert, Himmelsstrahl, Sternenstein-Hülle, Enderbomben-Ring, Regenbogen-Kugeln,
Ziffern auf Köcher/Bombentasche, Bombe. Nur im Code geprüft: Hakenkette und Widerhaken, Sternenstrahl-Stern
(GrindStar), Portal-Verzerrung von Spiegel/Ender-Rückruf, Luftsteuerung der Wirbelwindstiefel, Blinken der Bombe,
Partikel (Runen, Funken, Flammenwirbel), Spiegel-/Enterhaken-Modelle, Krug-Modell, Sternenstrahl-Fackel, Stirnband
und Stiefel am Spieler, Spezialrezepte in JEI.

## Nicht portiert (Client)
- ~~Schwert im Sockel, Himmelsstrahl, Sternenstein-Hülle~~ (T9: `PedestalRenderer`, `SkybeamRenderer`,
  `StarstoneRenderer`, additive Pipeline `LGRenderTypes`).
- ~~Enderbomben-Ring, Sternenstrahl-Stern, Hakenkette~~ (T9: `LGEntityRenderers`).
- ~~Regenbogen-Erfahrungskugeln, Ziffern auf Köcher/Bombentasche, Portal-Verzerrung, blinkende Bombe~~ (T9; Ziffern
  als Item-Modell mit `legendgear:ammo_digit`, Balken entfernt; Portal über `portalEffectIntensity`).
- Mystischer Samen „leuchtend bei Gewitter“: im Original ohne sichtbare Wirkung (ein Icon, `hasEffect` immer an),
  daher nichts zu tun.

## Bewusste Abweichungen
- Konfiguration fest auf die Werte der Pack-`LegendGear.cfg` (`LGConfig`, `LGWorldGen`). BombableBlocks des Packs:
  Pflasterstein, TNT und 2461 (die alte Standard-ID des Krugs; im Pack ist der Krug 1179) – der Krug ist also wie im Pack
  nicht sprengbar.
- Köcher/Bombentasche zählen in der Komponente `legendgear:ammo` statt im Item-Schaden; der Spiegel merkt sich „draußen“
  in Custom Data + Custom Model Data.
- Monster-Beute: „experienceValue >= 5“ als `Enemy`; Ender-Medaillon lädt beim Zorn eines Endermans
  (`EndermanAngerEvent`, nur wenn er den Spieler noch nicht jagt) statt beim Anstarr-Geräusch.
- Wirbelwindstiefel: doppelte Laufgeschwindigkeit als Attribut-Modifikator; die doppelte Luftsteuerung (T9) als
  zusätzliches `moveRelative` auf dem Client in `LGEvents.windBoots`.
- Sprung-Erkennung (JumpNoticeHandler) serverseitig aus der letzten Client-Eingabe, keine eigenen Pakete.
- Medaillon-Schwert: Auslösen beim Start eines Schlags (`isSwinging`-Flanke) statt swingProgressInt == 1.
- Pyro-Amulett/Phönixfeder: Unverwundbarkeit über `setInvulnerableTime`. Aero-Amulett liest den Pfeilschaden per
  Reflection (`baseDamage`).
- Fangei und Ikarusflügel waren im Original nie registriert und fehlen hier auch.
