# Infernal Mobs – offen

- **Client-Prüfung erledigt (T14, im Bild):** Zombie mit `entitiesAlwaysInfernal` (Konfiguration wird zur Laufzeit neu geladen): Name „Ultra Fireballsy Zombie of First Aid“ oben in Gold, darunter die Modifikator-Zeilen (Ghastly Regen Ender Weakness Webber Sapper), Lebensleiste 120/120 im Pack-HUD, schwarze Zauber-Wirbel (`entity_effect`) um den Mob.

## Bewusste Abweichungen vom Original

- Leben: statt das Leben per Reflection über das Maximum zu setzen, ein `max_health`-Modifikator
  (`infernalmobs:health`, Obergrenze des Attributs 1024). Regen/Lifesteal/1UP heilen bis zu diesem Maximum.
  Ein vom Speicherstand geladener Rare-Mob behält sein gespeichertes Leben (das Original setzte es beim
  Nachladen wieder auf voll, sobald ein Client danach fragte).
- Pakete 1/4 (Modifikatoren und Leben an den Client) durch ein synchronisiertes Data Attachment ersetzt, das Leben
  kommt vom Mob selbst. Pakete 2/3 (Blastoff/Gravity) sind serverseitige Bewegung mit `needsSync`.
- Konfiguration: Entity-Namen-Abschnitte als Listen von Entity-IDs (`forbiddenEntities`, `entitiesAlwaysInfernal`),
  `useSimpleEntityClassnames` entfällt. Beuteliste mit Item-IDs statt Zahlen-IDs; unbekannte Items werden einmal
  geloggt und übersprungen. `disableGUIoverlay` ist eine Client-Einstellung (`InfernalMobs-client.toml`), der Rest
  eine synchronisierte Server-Einstellung (`InfernalMobs.toml`).
- Alchemist wirft die Tränke der 26.3-Hexe (Wurftrank Schaden, Langsamkeit, Gift, Schwäche) statt der alten
  Schadenswerte 32732/32698/32660/32696 (bei Langsamkeit/Schwäche war dort Stufe II gesetzt).
- Anzeigename: übersetzter Entity-Name statt `EntityList.getEntityString` (den das Original wegen `split(".")` nie kürzte).
- Partikel: fünf `entity_effect`-Partikel je Tick statt eines je 10 ms gerenderten Frames.
- LivingHurtEvent → `LivingIncomingDamageEvent`; Treffer, die 1.5.2 wegen der Unverwundbarkeitszeit verworfen hätte,
  lösen keine Modifikatoren aus, ein verschachtelter Gegentreffer auf einen Mob, dessen Modifikatoren gerade laufen
  (Vengeance gegen Vengeance), wird verworfen.
