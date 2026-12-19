"""Renders, masters, measures and exports the Eclipse sound set.

    python3 build.py [out_dir]

Writes into the repository: the game's .ogg files and sounds.json (src/main/resources/assets/remoticons), the
lossless masters (masters/*.wav, 48 kHz 32-bit float) and the technical report (REPORT.json). Into out_dir (default
./out): the three studied directions, the preview of a whole session and the files of the demo page.
"""

import json
import os
import subprocess
import sys

import numpy as np
import soundfile as sf

import effects as fx
from dsp import SR
from master import decode, master, measure, to_44k

HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.abspath(os.path.join(HERE, "..", "..", ".."))
ASSETS = os.path.join(REPO, "src", "main", "resources", "assets", "remoticons")
GAME = os.path.join(ASSETS, "sounds", "eclipse")
MASTERS = os.path.join(HERE, "masters")
OUT = os.path.abspath(sys.argv[1]) if len(sys.argv) > 1 else os.path.join(HERE, "out")

# Loudness hierarchy (momentary max, LUFS): hover very discreet, pickup discreet, drop moderate, open present,
# save the most expressive; cancel soft; invalid noticeable but discreet. For scale: Minecraft's experience orb is
# about -17 and the level-up about -13 on the same meter, measured from the game's own files.
DEFAULT_EQ = [(3400, 1.1, -2.5), (7200, 1.4, -2.0)]
SOUNDS = [
    # id, artistic name, event in the game, render, length cap (s), loudness, mastering
    ("wheel_open", "Awakening of the Eclipse", "a roda aparece (segurar Z)",
     lambda r: fx.wheel_open(r), 0.8, -17.0, dict(hp=80, compress=True)),
    ("wheel_close", "Fading Moon", "a roda fecha sem emote",
     lambda r: fx.wheel_close(r), 0.5, -22.5, dict(hp=110)),
    ("emote_use", "Wish Granted", "um emote é usado",
     lambda r: fx.emote_use(r), 0.45, -18.5, dict(hp=60, compress=True)),
    ("center_hover", "Solar Whisper", "o cursor chega ao sol do centro",
     lambda r: fx.center_hover(r), 0.25, -26.5, dict(hp=130, eq=[(3400, 1.1, -3.0)])),
    ("editor_open", "Celestial Archive", "o editor abre",
     lambda r: fx.editor_open(r), 0.9, -17.5, dict(hp=80, compress=True)),
    ("editor_pickup", "Floating Star", "um emote começa a ser arrastado",
     lambda r: fx.editor_pickup(r), 0.25, -27.0, dict(hp=200)),
    ("editor_drop", "Constellation Bound", "um emote encaixa numa fatia",
     lambda r: fx.editor_drop(r), 0.35, -20.0, dict(hp=90, compress=True)),
    ("editor_save", "Blessing of the Journey", "salvar",
     lambda r: fx.editor_save(r), 0.95, -15.5, dict(hp=60, compress=True)),
    ("editor_cancel", "Returning Tide", "cancelar ou fechar o editor",
     lambda r: fx.editor_cancel(r), 0.35, -23.5, dict(hp=110)),
    ("editor_remove", "Stardust Return", "um emote sai da roda (botão direito ou arrastado para fora)",
     lambda r: fx.editor_remove(r), 0.3, -26.5, dict(hp=180)),
    ("editor_invalid", "Sealed Magic", "uma ação que não vale",
     lambda r: fx.editor_invalid(r), 0.25, -23.0, dict(hp=110, eq=[], shelf_db=0.0)),
]
for slot in range(8):
    for take in range(2):
        SOUNDS.append((f"wheel_hover_{slot}_{'ab'[take]}", "Starlight", f"o cursor entra na fatia {slot} (toque {'ab'[take]})",
                       (lambda s, t: lambda r: fx.wheel_hover(r, s, t))(slot, take), 0.15, -29.0,
                       dict(hp=250, eq=[(3600, 1.0, -3.0), (7000, 1.4, -2.5)], lowpass=8500)))
for v in range(5):
    SOUNDS.append((f"editor_hover_{v}", "Tiny Constellation", f"o mouse passa num cartão ou botão (variação {v + 1})",
                   (lambda k: lambda r: fx.editor_hover(r, k))(v), 0.11, -32.5, dict(hp=250, eq=[(3600, 1.0, -2.0)])))

# The brief's lengths, in milliseconds.
RANGES = {"wheel_open": (450, 800), "wheel_hover": (60, 150), "wheel_close": (250, 500), "emote_use": (220, 450),
          "center_hover": (120, 250), "editor_open": (500, 900), "editor_hover": (50, 110),
          "editor_pickup": (120, 250), "editor_drop": (180, 350), "editor_save": (550, 950),
          "editor_cancel": (180, 350), "editor_invalid": (120, 250), "editor_remove": (150, 300)}


def checks(name, m):
    """Pass/fail of the technical checks for one file."""
    base = next(k for k in RANGES if name.startswith(k))
    lo, hi = RANGES[base]
    return {
        "length_in_brief": bool(lo <= m["duration_ms"] <= hi + 1),
        "no_clipping": bool(m["clipped_samples"] == 0 and m["true_peak_dbtp"] < -1.0),
        "no_dc": bool(abs(m["dc_offset"]) < 1e-3),
        "clean_start": bool(m["first_ms_dbfs"] < -20),
        "clean_end": bool(m["last_5ms_dbfs"] < -50),
        "top_end_tamed": bool(m["air_above_8k_db"] < -20),
    }


DIRECTIONS = {
    "A": "Celestial",
    "B": "Adventurer's Journey",
    "C": "Arcane Eclipse",
    "F": "Final (mistura)",
}
STUDIED = [
    ("wheel_open", fx.wheel_open, 0.8, -17.0, dict(hp=80, compress=True)),
    ("wheel_close", fx.wheel_close, 0.5, -22.5, dict(hp=110)),
    ("emote_use", fx.emote_use, 0.45, -18.5, dict(hp=60, compress=True)),
    ("editor_open", fx.editor_open, 0.9, -17.5, dict(hp=80, compress=True)),
    ("editor_save", fx.editor_save, 0.95, -15.5, dict(hp=60, compress=True)),
]


def event_key(name):
    """eclipse.wheel_hover.3.a for wheel_hover_3_a, eclipse.editor_hover.2 for editor_hover_2, else eclipse.<id>."""
    for base in ("wheel_hover", "editor_hover"):
        if name.startswith(base + "_"):
            return "eclipse." + base + "." + name[len(base) + 1 :].replace("_", ".")
    return "eclipse." + name


def seed(name):
    return sum((i + 1) * ord(c) for i, c in enumerate(name)) + 1717


def encode(x44, path):
    tmp = path + ".tmp.wav"
    sf.write(tmp, x44.astype(np.float32), 44100, subtype="FLOAT")
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", tmp, "-ac", "1", "-c:a", "libvorbis", "-q:a", "6", path],
                   check=True)
    os.remove(tmp)


def render(name, fn, cap, lufs, spec):
    rng = np.random.default_rng(seed(name))
    x, pre = master(fn(rng), dict(spec, max=cap, lufs=lufs))
    return x, pre


def main():
    os.makedirs(GAME, exist_ok=True)
    os.makedirs(MASTERS, exist_ok=True)
    os.makedirs(os.path.join(OUT, "directions"), exist_ok=True)
    report = {}
    events = {}
    for name, art, when, fn, cap, lufs, spec in SOUNDS:
        x, pre = render(name, fn, cap, lufs, spec)
        sf.write(os.path.join(MASTERS, name + ".wav"), x.astype(np.float32), SR, subtype="FLOAT")
        ogg = os.path.join(GAME, name + ".ogg")
        x44 = to_44k(x)
        encode(x44, ogg)
        m = measure(decode(ogg)[: len(x44)], 44100)
        m.update(artistic=art, event=when, limiter_input_peak_dbfs=round(pre, 2), master_wav=f"masters/{name}.wav",
                 ogg=f"sounds/eclipse/{name}.ogg")
        m["checks"] = checks(name, m)
        report[name] = m
        key = event_key(name)
        events[key] = {"category": "player", "sounds": [{"name": f"remoticons:eclipse/{name}", "stream": False}]}
        print(f"{name:22s} {m['duration_ms']:6.0f} ms  peak {m['peak_dbfs']:6.1f}  tp {m['true_peak_dbtp']:6.1f}  "
              f"M {m['lufs_m_max']:6.1f}  pres {m['presence_2k5_6k_db']:6.1f}  air {m['air_above_8k_db']:6.1f}  "
              f"lim_in {pre:5.1f}  end {m['last_5ms_dbfs']:6.1f}")
    with open(os.path.join(ASSETS, "sounds.json"), "w") as f:
        json.dump(dict(sorted(events.items())), f, indent=2)
        f.write("\n")
    with open(os.path.join(HERE, "REPORT.json"), "w") as f:
        json.dump(report, f, indent=2, ensure_ascii=False)
        f.write("\n")
    # The studied directions, mastered the same way, for comparison only (not in the game).
    for name, fn, cap, lufs, spec in STUDIED:
        for d in "ABCF":
            rng = np.random.default_rng(seed(name))
            x, _ = master(fn(rng, d), dict(spec, max=cap, lufs=lufs))
            encode(to_44k(x), os.path.join(OUT, "directions", f"{name}_{d}.ogg"))
    failed = {n: [k for k, v in m["checks"].items() if not v] for n, m in report.items()}
    failed = {n: f for n, f in failed.items() if f}
    print("events:", len(events), "| failed checks:", failed or "none")


if __name__ == "__main__":
    main()
