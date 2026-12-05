# Damage Indicators – offen

- **Bewusst nur die Haut „Default“** (T10 entschieden). Das Original brachte drei Häute mit (Default, WoWLike,
  Minimal) und konnte weitere aus `DITextures/<name>/skin.cfg` laden; das Pack nutzt `Default`, ihre Maße stehen fest
  in `client/Portrait.java`. Keine `SkinGui`.
- **Einstell-GUI:** `RepositionGui` ist portiert (`client/RepositionScreen`, Taste `.` wie im Original): Schalter für
  Bild, Effekte und Schadenszahlen, Maßstab in Prozent (10–200, das Original ließ 0 zu), Bild mit der Maus verschieben,
  gespeichert beim Schließen. Im Client geprüft. Ohne Farbwähler (Farben in der Konfiguration), ohne „Select Skin…“
  und „Advanced“: `AdvancedGui` und die Konfiguration je Mob-Klasse (`DIAdvancedCompatibility`, Namens-Überschreibung,
  Maßstab je Mob, „IgnoreThisMob“) fehlen bewusst.
- **Bewusste Abweichungen:**
  - Die Zahlen zeichnet die HUD-Ebene, projiziert auf den Bildschirm, nicht eine Partikel-Entity mit eigener
    Schriftart-Textur (`CustomFontRender` baute zur Laufzeit ein Bild aus der Schrift des Texturenpakets).
  - Die Größe wächst wie im Original 8 % je Bild bis zum Dreifachen und schrumpft dann um 4 %, gerechnet mit
    etwa drei Bildern je Tick.
  - `Enable_Depth_Test=false` des Packs heißt hier: Zahlen für Mobs in Sichtlinie liegen immer vorn.
  - Die Vorschau im Bild ist auf den Kasten zugeschnitten (`g.entity` kennt die Pose nicht) und etwas kleiner
    als im Original, damit auch lange Mobs (Kuh, Chocobo) ganz hineinpassen.
- **Mob-Effekte kommen vom Server** (`DINetwork`, alle zwei Ticks, 30 Blöcke), weil 26.3 dem Client nur die
  eigenen Effekte schickt. Der Bereich steht fest; das Original hatte ihn in der Server-Konfiguration.
- Client-Prüfung erledigt (Bild, Lebensbalken, Effekt-Kasten mit Countdown, Schadenszahl). Mehrteiler-Mobs (T10):
  Teile (`PartEntity`: Enderdrache, Hydra, Naga) zählen für den Mob selbst, wie `EntityDragonPart` im Original;
  Enderdrache im Client geprüft. Sehr große Mobs erscheinen in der Vorschau sehr klein (Größe nach dem Hitbox-Maß).
