# BuildingUtilities für Lumora

Bauwerkzeuge für den **Kreativmodus** in **Minecraft 26.1 und neuer**, als Addon für den Lumora Client
(Lumora API 1.11, ab Lumora 0.3.72).

Alles ist eine normale Spielaktion, die du im Kreativmodus auch mit Maus, Tastatur und Kreativ-Inventar machen
könntest; das Addon nimmt dir nur die Handgriffe ab. Es nutzt keine Befehle, braucht keine OP-Rechte und kein
Server-Plugin und umgeht keine Server-Prüfungen. Außerhalb des Kreativmodus schalten sich die Werkzeuge ab.

## Werkzeuge

| Werkzeug | Was es tut |
|---|---|
| **Interaction Control** (Taste G) | Ein Rechtsklick auf Türen, Kisten, Hebel, Werkbänke … benutzt sie nicht, sondern setzt den Block in der Hand daneben, wie mit Schleichen. Wahlweise nur für bestimmte Blöcke. |
| **Block Picker** (mittlere Maustaste) | Nimmt den anvisierten Block in die Hand, auf Wunsch mit Drehung und Variante (Block-States); nutzt einen vorhandenen Hotbar-Slot. |
| **Fast Place / Fast Break** | Kürzere Wartezeit zwischen zwei gesetzten oder abgebauten Blöcken bei gehaltener Maustaste. |
| **Block Replacer** (eigene Taste) | DEFAULT: der anvisierte Block wird zum Block in der Hand. REPLACE: Regeln wie `stone > andesite, dirt > grass_block`. Blöcke mit Inhalt sind geschützt. |
| **Tinker** (eigene Taste, leere Hand) | Wie der Debug-Stick ohne ihn: Rechtsklick öffnet ein Fenster mit den Block-States (Drehung, Hälfte, Verbindungen …); Übernehmen baut den Block ab und setzt ihn neu. Blöcke mit Inhalt sind gesperrt. |
| **Color Picker** (eigene Taste) | Farbe des anvisierten Blocks (Texturmittel) mit Vorschau, R/G/B, H/S/V und Hex; ähnliche Blöcke nach Toleranz, Filter Concrete/Wool/Terracotta/Andere; Klick legt den Block in die Hotbar. |
| **Hotbar-Pool** (eigene Taste + Fenster) | Jeder gesetzte Block kommt zufällig aus einem Hotbar-Slot, gewichtet pro Slot. Mit Farbverlauf (1D/2D/3D) zwischen Start- und Endpunkt (grün/rot markiert), Übergang mischt die Grenzen. |
| **Item-Suche** (eigene Taste) | Kreativ-Items nach Name oder ID suchen, „Nur Blöcke“, Klick legt das Item in den gewählten Hotbar-Slot. |

Ein HUD-Widget „Bauwerkzeuge“ zeigt, welche Werkzeuge gerade an sind.

## Bauen

```bash
./gradlew build
```

Das Addon liegt danach in `addon/build/libs/lumora-building-utilities-<version>.jar`. Zum Installieren in den Ordner
`addons` der Instanz kopieren oder im Lumora-Hub hinzufügen. Nötig ist ein Lumora Client mit API 1.10.

`lumora-api/` ist eine Kopie der öffentlichen Lumora API als Quellcode, damit das Projekt ohne externe Repositories
baut; zur Laufzeit stellt der Client die API bereit.

## Lizenz

GPL-3.0, siehe [LICENSE](LICENSE).
