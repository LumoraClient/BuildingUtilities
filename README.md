# BuildingUtilities für Lumora

Bauwerkzeuge für den **Kreativmodus** in **Minecraft 26.1 und neuer**, als Addon für den Lumora Client
(Lumora API 1.16).

Alles ist eine normale Spielaktion, die du im Kreativmodus auch mit Maus, Tastatur und Kreativ-Inventar machen
könntest; das Addon nimmt dir nur die Handgriffe ab. Es nutzt keine Befehle, braucht keine OP-Rechte und kein
Server-Plugin und umgeht keine Server-Prüfungen. Außerhalb des Kreativmodus schalten sich die Werkzeuge ab; nur der
Hotbar-Pool geht in jedem Spielmodus, weil er nur den Hotbar-Slot wählt.

## Werkzeuge

| Werkzeug | Was es tut |
|---|---|
| **Interaction Control** (Taste G) | Ein Rechtsklick auf Türen, Kisten, Hebel, Werkbänke … benutzt sie nicht, sondern setzt den Block in der Hand daneben, wie mit Schleichen. Wahlweise nur für bestimmte Blöcke. |
| **Block Picker** (mittlere Maustaste) | Nimmt den anvisierten Block in die Hand, auf Wunsch mit Drehung und Variante (Block-States); nutzt einen vorhandenen Hotbar-Slot. |
| **Fast Place / Fast Break** (je eine eigene Taste) | Kürzere Wartezeit zwischen zwei gesetzten oder abgebauten Blöcken bei gehaltener Maustaste. |
| **Block Replacer** (eigene Taste) | DEFAULT: der anvisierte Block wird zum Block in der Hand. REPLACE: der Block behält Form und Drehung und bekommt das Material aus der Hand (Steinmauer + Diorit = Dioritmauer, Dioritstufe + Stein = Steinstufe, Eichenholzregal + Birkenholzbretter = Birkenholzregal), auch bei Türen, Schildern und Hängeschildern; gibt es keinen Zaun aus dem Material, wird es eine Mauer und umgekehrt; gibt es die Form gar nicht, wird er zum Block in der Hand. Mit einer Treppe in der Hand richtet sie sich nach der Fläche, auf die du schaust: Oberseite = normal, Unterseite = umgedreht. Ist der Block schon das, was er werden würde, passiert nichts. Blöcke mit Inhalt sind geschützt; nur Regale (Shelves), Schilder und Hängeschilder wechseln mit REPLACE trotzdem die Holzsorte: Items im Regal fallen heraus, der Text auf Schildern bleibt mit Rückseite, Farben, Leuchten und Wachs. In 26.1 und 26.2 erlaubt Minecraft das nur mit OP-Rechten, sonst nur einfachen Text auf der Vorderseite; andere Schilder bleiben dann unverändert. |
| **Phantom / NoClip** (eigene Taste) | Beim Fliegen durch Blöcke fliegen wie im Zuschauermodus. In der eigenen Welt (Einzelspieler, LAN-Host) lässt Lumora dich durch; auf anderen Servern nur, wenn der Server es zulässt. Setzt er dich zurück, schaltet sich NoClip mit einer Meldung ab. |
| **Color Picker** (eigene Taste) | Farbe des anvisierten Blocks (Texturmittel) mit Vorschau, R/G/B, H/S/V und Hex; oder die Farbe eines Items: ein Klick auf ein Item der Hotbar unten legt es ins Item-Feld. Ähnliche Blöcke nach Toleranz, Filter Concrete/Wool/Terracotta/Andere und F/S/O/T (volle Blöcke, feste, undurchsichtige, gleiche Textur auf allen Seiten); Klick legt den Block in die Hotbar. |
| **Hotbar-Pool** (eigene Taste + Fenster) | Jeder gesetzte Block kommt zufällig aus einem Hotbar-Slot, gewichtet pro Slot. Mit Farbverlauf (1D/2D/3D) zwischen Start- und Endpunkt (grün/rot markiert), Übergang mischt die Grenzen. |
| **Item-Suche** (eigene Taste) | Kreativ-Items nach Name oder ID suchen, „Nur Blöcke“, Klick legt das Item in den gewählten Hotbar-Slot. |

Für jedes Werkzeug gibt es ein eigenes HUD-Element (z. B. „Block Replacer REPLACE“, „Fast Place 1 t“), das nur
erscheint, solange das Werkzeug wirkt. Format, Farben, Hintergrund und Größe kommen vom Client (Widget-Design im Hub).

## Bauen

```bash
./gradlew build
```

Das Addon liegt danach in `addon/build/libs/lumora-building-utilities-<version>.jar`. Zum Installieren in den Ordner
`addons` der Instanz kopieren oder im Lumora-Hub hinzufügen. Nötig ist ein Lumora Client mit API 1.16.

`lumora-api/` ist eine Kopie der öffentlichen Lumora API als Quellcode, damit das Projekt ohne externe Repositories
baut; zur Laufzeit stellt der Client die API bereit.

## Lizenz

GPL-3.0, siehe [LICENSE](LICENSE).
