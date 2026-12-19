# ReMoticons: context for whoever works in this repository

Forge 1.7.10 client mod: an emote wheel and its editor (Akashiic's improved emotes mod). Same build conventions as
[Kunftig](https://github.com/Akashiic/Kunftig) (GTNH convention, Jabel, Java 8 bytecode, spotless).

## Where things are

* `emote/` (pure): `Emote` (id, lang key, icon path), `EmoteRegistry` (built-in emotes), `EmoteSearch` (accent and
  case folding).
* `wheel/` (pure): `WheelGeometry` (slot 0 at the top, clockwise; hit test), `WheelLayout` (8 slots, an emote on the
  wheel once, config form).
* `client/`: `KeyHandler` (Z, held; release is read from the device because a screen stops key bindings),
  `WheelConfig` (`config/remoticons.cfg`), `Emotes.play` posts `EmotePlayEvent` (no animations yet).
* `client/gui/`: `GuiEmoteWheel`, `GuiEmoteEditor`, `WheelRenderer` (shared by both), `Ui` (every texture path and
  its drawn fallback), `Draw` (sectors, discs, nine-slice), `Hints` (labels with a key cap).

## Rules

* **Every texture is optional**: `Ui.has` checks the resource packs and the screens draw the piece in code when it is
  missing. The artist's list is `docs/ASSETS.md`; its sizes and radii are the constants in `Ui` and `WheelRenderer`
  (change both together). Textures are drawn at half size (made at 2x). Emote icons are white and tinted in code.
* No text in textures: all text comes from `lang/` (pt_BR and en_US).
* `./gradlew spotlessApply build -x javadoc` must pass; runtime code targets Java 8 bytecode.
* What is not verified in game is written as "to be checked".
