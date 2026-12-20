# ReMoticons: context for whoever works in this repository

Forge 1.7.10 client mod: an emote wheel and its editor (Akashiic's improved emotes mod). Same build conventions as
[Kunftig](https://github.com/Akashiic/Kunftig) (GTNH convention, Jabel, Java 8 bytecode, spotless).

## Where things are

* `emote/` (pure): `Emote` (id, lang key, icon path, server name, players), `EmoteRegistry` (the emotes the server
  sent; empty until then; `BUILT_IN` are the ids the mod has icons and names for), `EmoteSearch` (accent and case
  folding).
* **The emote engine** (guide in `docs/MOTOR.md`, Portuguese): emotes live only on the server, in
  `<server folder>/remoticons/emotes_server/` (created, subfolders read), as Blockbench `.animation.json`; clients
  download them sealed with a key of that connection (`engine/Seal`: Diffie-Hellman group 14 + AES-128-GCM, JDK
  only) and keep them **in memory only** (`engine/Download`); nothing of an emote is written to the player's disk,
  and the old `.minecraft/remoticons/cache/` is deleted at start. `Wire.PROTOCOL` is 6 (5 added `Wire.Grab`: the carrier, waiting, clicks a player to pick him up, `Sessions.grab`, `LocalPlayer.onClick`, config `grab` = permission/everyone/nobody, permission `remoticons.carregar.forcar`; 6 added `"forcar": true` in the `.emote.json`, `EmoteDef.forced`, the same click puts the player in the next free role of any interaction, notices `pull_*`). `engine/` (pure): `AnimationFile` (Bedrock parser),
  `Animation`, `Channel`, `EmoteDef` (id after the last dot, roles `@role`, `@wait`), `EmoteLibrary` (folder scan),
  `Wire` (the `remoticons` channel's messages), `Sessions` (who plays what, interactions: wait, join, place, end),
  `Placement`. `server/`: `ServerEngine`, `ServerConfig` (`config/remoticons-server.cfg`), `EmoteCommand`
  (`/remoticons dar|tirar|liberartudo|ver|reload|list`). `client/engine/`: `ClientEngine` (catalog, files in memory, plays), `EmoteRender` (the `root`
  around the player's draw), `LocalPlayer` (holds the keys in an interaction), `JoinPrompt` (the hold-F prompt, in the middle of the body, over a
  waiting player), `Carry` (the carry emote on the client). Either side may lack the mod (`@NetworkCheckHandler`).
* **The carry emote** (`"carry": true` in the `.emote.json`, two roles; like Carry On's player carry): the one who
  joins is mounted on the starter by the server (`Sessions` `Effects.mount`/`dismount`), while it waits the starter walks freely (Sessions holds nobody in a carry) and only a `carry@wait` in the file is drawn, bones only (`Playing.walkingWait`; no `@wait` = no pose, `Playing.poseless`), once someone is picked up the carrier walks freely,
  Shift+Z (Sneak with the wheel's key, `engine/LeaveKeys`) ends it for either and puts the rider down in front of him; Shift alone does nothing (the rider's Sneak binding is held up, since vanilla dismounts a rider who sneaks), and Z with Shift down does not open the wheel. With futura3d API 9 both play `carryon:player`/`carryon:princess`
  (`FuturaBridge.setCarryOn`) and the keyframes are skipped; vanilla plays the file's keyframes. The rider's height and
  place come from `mixin/.../EntityMountedOffsetMixin` (the rider's eyes where his head is drawn, `Carry.riderEyes`: the carried role's root and body through `body/EyeShift`, or futura3d's default `carryon:princess` pose; client world
  only, the integrated server keeps vanilla). The catalog carries the flag. A carry follows its carrier's teleports and world changes (`Sessions.checkCarry`, `Effects.bring`); on Crucible `server/BukkitTeleports` (reflection, a `Proxy` stand-in plugin) cancels the carried player's own teleports and marks the carrier's; Velocity server switches are out of scope (Gabriel, 2026-12-20).
* `mixin/` (UniMixins, client): `EntityRendererCameraMixin` moves the camera to where the emote puts the eyes (`body/EyeShift`, `client/engine/EmoteCamera`: root and the `body` bone, only the emote's own motion; not in a carry). `ModelBipedEmoteMixin` poses the vanilla biped through `body/BipedSolver`. Vanilla never
  resets the head's, body's and arms' rotation points and one model draws every player, so the mixin puts back the
  points it moved at the start of the next `setRotationAngles` (without that, a bent body turned again every frame).
* `wheel/` (pure): `WheelGeometry` (slot 0 at the top, clockwise; hit test), `WheelLayout` (8 slots, an emote on the
  wheel once, config form).
* `client/`: `KeyHandler` (Z, held; release is read from the device because a screen stops key bindings; futura3d's
  roulette also defaults to Z and is unbound from it once, see `docs/ANATOMIA.md`; Tab in the wheel opens that roulette),
  `WheelConfig` (`config/remoticons.cfg`, wheel, its size `wheel.scale` and sound volume; slots keep any id; the wheel is 0.75 of its first size since 2026-12-20, `GuiEmoteWheel.radius`), `Sfx` (the UI sounds of `sounds.json`: hover
  cooldown, takes, voice limit; the files are Gabriel's "Horizonte" set, `art/sfx/horizonte/`; the earlier "Eclipse"
  generator `art/sfx/eclipse/build.py` writes over them), `Emotes.play` posts `EmotePlayEvent` and asks the server to play it (`ClientEngine.use`).
* `body/` (pure): the emote skeleton and Yes Steve Model's anatomy (3D Futura Engine): `Bone` (names of the
  animation files, YSM hierarchy: `body` bends at the waist and carries head and arms), `Rig` (bone names in vanilla
  and YSM), `BoneNames` (any spelling), `Pose`, `Retarget`. `client/FuturaBridge` reaches futura3d by reflection
  (`FuturaModels.setBonePose`). `BipedSolver`: the pose on the vanilla biped. Blockbench degrees are
  `rotateAngle` radians as they are (no sign flips). Guide in `docs/ANATOMIA.md`; Blockbench template
  `docs/emote-rig/`.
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
  missing. The artist's list is `docs/ASSETS-HD.md` (sizes, @6x: `Ui.HD_DENSITY` texture pixels a GUI unit; the wheel
  is sized for 4K) over `docs/ASSETS.md` (what each piece is); its sizes and radii are the constants in `Ui`,
  `WheelRenderer` and `GuiEmoteEditor` (change them together). A nine-slice file of the old declared size is drawn as
  before; any other size is read as @6x (`Draw.nineSlice`). Textures get mipmaps (`Draw.smooth`). Emote icons are
  white and tinted in code.
* **Text is `client/gui/HdFont`** (Spectral, OFL, `assets/remoticons/font/`), not the vanilla font: go through
  `Draw.text`/`heading`/`centeredText`/`centeredHeading` and measure with `Draw.width`. `-Dremoticons.vanillaFont=true`
  falls back.
* **Unlocks** (protocol 4): emotes start locked; `engine/Unlocks` (pure, the `remoticons/desbloqueios.txt` file),
  `server/UnlockStore`, `server/BukkitPerms` (`remoticons.todos`, `remoticons.emote.<id>` by reflection), `Wire.Owned`,
  `/remoticons dar|tirar|liberartudo|ver`. The editor has two tabs (`GuiEmoteEditor`: Meus Emotes = the wheel, Emotes
  = catalog with locks and a preview, `ClientEngine.preview`, drawn in screens only through `EmoteRender`).
* No text in textures: all text comes from `lang/` (pt_BR and en_US).
* `./gradlew spotlessApply build -x javadoc` must pass; runtime code targets Java 8 bytecode.
* What is not verified in game is written as "to be checked".
* Seeing it run: `runClient` under `xvfb-run -a -s "-screen 0 1280x800x24 +extension RANDR"` with
  `LIBGL_ALWAYS_SOFTWARE=1` (LWJGL 2 needs `xrandr`). A throwaway harness that launches a flat world and saves
  screenshots must set `gameSettings.pauseOnLostFocus = false`: the integrated server pauses when the headless window
  has no focus and never answers the client's packets.
