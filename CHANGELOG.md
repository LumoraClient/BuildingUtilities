# Änderungen

## 1.3.0 (2026-12-25)

- **Block Replacer, Zäune und Mauern:** Gibt es in REPLACE keinen Zaun aus dem Material in deiner Hand, wird der Zaun
  zur Mauer (Eichenholzzaun + Diorit = Dioritmauer), und umgekehrt die Mauer zum Zaun (Dioritmauer +
  Eichenholzbretter = Eichenholzzaun). Gibt es beides nicht, wird er wie bisher zum Block in der Hand.
- **Block Replacer, Regale (Shelves):** REPLACE tauscht die Holzsorte und behält Drehung und Verbindung
  (Eichenholzregal + Birkenholzbretter = Birkenholzregal), mit allen Holzsorten des Spiels. Das geht auch, wenn
  „Blöcke mit Inhalt schützen“ an ist; Items im Regal fallen dabei heraus, wie beim Abbauen von Hand.
- Braucht weiterhin Lumora 0.3.73 (Lumora API 1.12).

## 1.2.1 (2026-11-18)

- **Tinker entfernt:** das Werkzeug, sein Fenster, seine Taste, sein HUD-Element und seine Texte sind raus. Die anderen
  Werkzeuge bleiben unverändert, die HUD-Elemente behalten ihre bisherigen Startplätze.
- **Block Replacer mit Treppen:** Mit einer Treppe in der Hand richtet sie sich nach der Fläche, auf die du schaust.
  Auf der Oberseite eines Blocks wird sie normal gesetzt (untere Hälfte), auf der Unterseite umgedreht (obere Hälfte),
  in DEFAULT und REPLACE. Eine umgedrehte Treppe wird so auch umgedreht, wenn du dieselbe Treppe in der Hand hast. An
  den Seiten und mit anderen Blöcken in der Hand bleibt alles wie bisher.
- Braucht weiterhin Lumora 0.3.73 (Lumora API 1.12).

## 1.2.0 (2026-11-18)

- **Phantom / NoClip** (eigene Taste): beim Fliegen im Kreativmodus durch Blöcke fliegen. In der eigenen Welt
  (Einzelspieler, LAN-Host) lässt Lumora dich durch; auf anderen Servern nur, wenn der Server es zulässt, sonst
  schaltet sich NoClip mit einer Meldung ab.
- **Block Replacer:** REPLACE behält Form und Block-States und tauscht das Material (Steinmauer + Diorit =
  Dioritmauer); gibt es die Form nicht, wird der Block zum Block aus der Hand. Ist der Block schon das Ziel, passiert in
  beiden Modi nichts. Die Ersetzungsregeln sind entfernt.
- **Hotbar-Pool** geht in jedem Spielmodus.
- **Color Picker:** Filter F/S/O/T und Item-Feld für die Farbe eines Hotbar-Items.
- **Fast Place / Fast Break** mit eigenen Tasten.
- **HUD:** ein Element pro Werkzeug im Widget-Design des Clients.
- Braucht Lumora 0.3.73 (Lumora API 1.12).

## 1.1.0 (2026-11-18)

- Tinker, Color Picker, Hotbar-Pool mit Farbverlauf und Item-Suche.
- Braucht Lumora 0.3.72 (Lumora API 1.11).

## 1.0.0 (2026-11-18)

- Erste Version: Interaction Control, Block Picker, Fast Place / Fast Break und Block Replacer.
- Braucht Lumora 0.3.71 (Lumora API 1.10).
