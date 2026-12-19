# ReMoticons: context for whoever works in this repository

Forge 1.7.10 client mod: an emote wheel and its editor (Akashiic's improved emotes mod). Same build conventions as
[Kunftig](https://github.com/Akashiic/Kunftig) (GTNH convention, Jabel, Java 8 bytecode, spotless).

## Where things are

* `emote/` (pure): `Emote` (id, lang key, icon path), `EmoteRegistry` (built-in emotes), `EmoteSearch` (accent and
  case folding).
* `wheel/` (pure): `WheelGeometry` (slot 0 at the top, clockwise; hit test), `WheelLayout` (8 slots, an emote on the
  wheel once, config form).
* `client/`: `KeyHandler` (Z, held; release is read from the device because a screen stops key bindings; futura3d's
  roulette also defaults to Z and is unbound from it once, see `docs/ANATOMIA.md`; Tab in the wheel opens that roulette),
  `WheelConfig` (`config/remoticons.cfg`, wheel and sound volume), `Sfx` (the UI sounds of `sounds.json`: hover
  cooldown, takes, voice limit; the files are Gabriel's "Horizonte" set, `art/sfx/horizonte/`; the earlier "Eclipse"
  generator `art/sfx/eclipse/build.py` writes over them), `Emotes.play` posts `EmotePlayEvent` (no animations yet).
* `body/` (pure): the emote skeleton and Yes Steve Model's anatomy (3D Futura Engine): `Bone` (names of the
  animation files, YSM hierarchy: `body` bends at the waist and carries head and arms), `Rig` (bone names in vanilla
  and YSM), `BoneNames` (any spelling), `Pose`, `Retarget`. `client/FuturaBridge` reaches futura3d by reflection
  (`FuturaModels.setBonePose`). Guide in `docs/ANATOMIA.md`; Blockbench template `docs/emote-rig/`.
* `anim/` (pure): `Ease`, `Spring`, `Particles`, and `Clock` (UI seconds; can be frozen to film the screens frame by
  frame).
* `client/gui/`: `GuiEmoteWheel`, `GuiEmoteEditor`, `WheelRenderer` (shared by both), `Ui` (every texture path and
  its drawn fallback), `Draw` (sectors, discs, nine-slice), `Hints` (labels with a key cap), `WheelFx` (a wheel's moving state: sliding selector,
  lit and popping slots, stardust and bursts), `Sparkles`, `WheelAfterglow` (the wheel's way out, drawn on the HUD
  after its screen closed so the player moves at once).
* Light effects use additive blending (`Draw.additive`); `Draw.alpha` fades whole screens. Text goes through
  `Draw.text` (the font renderer treats alpha under 4 as opaque). Forge event handlers must be public classes.

## Rules

* **Every texture is optional**: `Ui.has` checks the resource packs and the screens draw the piece in code when it is
  missing. The artist's list is `docs/ASSETS.md`; its sizes and radii are the constants in `Ui` and `WheelRenderer`
  (change both together). Textures are drawn at half size (made at 2x). Emote icons are white and tinted in code.
* No text in textures: all text comes from `lang/` (pt_BR and en_US).
* `./gradlew spotlessApply build -x javadoc` must pass; runtime code targets Java 8 bytecode.
* What is not verified in game is written as "to be checked".
