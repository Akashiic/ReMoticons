"""The Eclipse sound set: each interface gesture composed from the instruments of dsp.py.

Harmony: D major with a lydian colour (G#). The signature is a three-note motif:
  opening   A5 - D6 - E6   (a fourth up, then a step: a question, an open sus2)
  closing   E6 - D6 - A5   (the same notes going home, softer, as an answer)
  saving    A5 - D6 - F#6  (the question resolved on the major third, over a low D)
Using an emote rings the fifth D6+A6; the wheel's slots ring the D major pentatonic around the circle.

Every function returns raw float audio at dsp.SR; build.py masters it. `style` selects one of the three studied
directions (A celestial, B adventurer's journey, C arcane eclipse) or the final blend (F).
"""

import numpy as np

from dsp import (SR, air, click, hall_ir, harp, lowpass, highpass, midi, modal, place, shimmer, silence, space,
                 thump, peaking)

D_LYDIAN_HIGH = [86, 88, 90, 92, 93, 95, 97, 98]  # D6 E6 F#6 G#6 A6 B6 C#7 D7
D_PENTA_HIGH = [86, 88, 90, 93, 95, 98]
WHEEL_SLOT_NOTES = [86, 88, 90, 93, 95, 93, 90, 88]  # D6 E6 F#6 A6 B6 A6 F#6 E6: a closed loop, top slot is home
EDITOR_HOVER_NOTES = [86, 90, 93, 88, 95]


def note(rng, inst, m, at, buf, gain, decay, hardness=0.5, **kw):
    place(buf, modal(inst, midi(m), decay, rng, hardness=hardness, **kw), at, gain)


# ------------------------------------------------------------------------------------------------ 01 wheel_open

def wheel_open(rng, style="F"):
    buf = silence(1.2)
    if style == "A":  # celestial: glass, glock and star dust, no strings
        place(buf, air(0.42, rng, 1200, 9000, width=1.0, shape="rise"), 0.0, 0.16)
        for i, m in enumerate([81, 86, 88]):
            note(rng, "crystal", m, 0.07 + i * 0.075, buf, 0.55 - i * 0.05, 0.42, 0.7)
            note(rng, "glock", m + 12, 0.075 + i * 0.075, buf, 0.12, 0.12, 0.6)
        place(buf, shimmer(0.7, rng, D_LYDIAN_HIGH, density=90, rise=200), 0.12, 0.16)
        ir = hall_ir(rng, rt60=1.2, damping=0.4)
        return space(buf, ir, 0.26)
    if style == "B":  # adventurer's journey: harp motif, celesta doubling, wind chimes in a breeze
        place(buf, air(0.5, rng, 500, 3000, width=1.2, shape="swell", flutter=0.4), 0.0, 0.14)
        place(buf, harp(midi(50), rng, dur=1.0, brightness=0.3), 0.02, 0.22)
        for i, m in enumerate([69, 74, 76]):
            place(buf, harp(midi(m), rng, dur=0.9, brightness=0.5), 0.06 + i * 0.08, 0.5)
            note(rng, "celesta", m + 12, 0.062 + i * 0.08, buf, 0.32, 0.3, 0.35)
        for k in range(5):
            note(rng, "chime", rng.choice([86, 90, 93, 95]), 0.2 + rng.uniform(0, 0.4), buf, 0.08, 0.35, 0.6)
        ir = hall_ir(rng, rt60=0.9, damping=0.6)
        return space(buf, ir, 0.18)
    if style == "C":  # arcane eclipse: a bowl in the dark, golden metal, lydian colour, wider space
        place(buf, air(0.55, rng, 300, 2200, width=0.8, shape="swell", flutter=0.35), 0.0, 0.18)
        note(rng, "bowl", 62, 0.03, buf, 0.4, 0.7, 0.25)
        note(rng, "gold", 74, 0.1, buf, 0.18, 0.18, 0.5)
        for i, m in enumerate([81, 86, 92]):
            note(rng, "crystal", m, 0.1 + i * 0.09, buf, 0.42, 0.45, 0.45)
        place(buf, shimmer(0.6, rng, [86, 92, 93, 97], density=40, rise=-100), 0.2, 0.1)
        ir = hall_ir(rng, rt60=1.5, damping=0.65)
        return space(buf, ir, 0.3)
    # F: the blend. Breath of the journey (B) carrying the glass motif (A), set in the golden dark (C).
    place(buf, air(0.36, rng, 600, 5200, width=1.0, shape="rise", flutter=0.3), 0.0, 0.15)
    place(buf, harp(midi(50), rng, dur=0.8, brightness=0.3, sustain=0.978), 0.035, 0.16)  # low D: ground of the journey
    place(buf, harp(midi(57), rng, dur=0.8, brightness=0.35, sustain=0.99), 0.06, 0.1)     # its fifth
    for i, m in enumerate([81, 86, 88]):                                      # the motif A5 D6 E6
        at = 0.09 + i * 0.07
        note(rng, "crystal", m, at, buf, 0.5 - i * 0.04, 0.15 + 0.035 * i, 0.6)
        note(rng, "celesta", m - 12, at + 0.002, buf, 0.22, 0.16, 0.35)          # velvet underside
    note(rng, "gold", 74, 0.23, buf, 0.1, 0.16, 0.55)                            # the frame answering
    place(buf, shimmer(0.4, rng, [86, 88, 90, 93, 95], density=60, rise=150, curve="decay"), 0.2, 0.09)
    ir = hall_ir(rng, rt60=0.85, damping=0.55)
    return space(buf, ir, 0.2)


# ------------------------------------------------------------------------------------------------ 02 wheel_hover

def wheel_hover(rng, slot, take):
    """Starlight: one star touched. Take 0 leads with crystal, take 1 with a glockenspiel bar; both carry a faint
    golden ring. The note follows the slot around the circle."""
    m = WHEEL_SLOT_NOTES[slot]
    buf = silence(0.25)
    if take == 0:
        note(rng, "crystal", m, 0.0, buf, 0.8, 0.075, 0.5)
        note(rng, "glock", m + 12, 0.001, buf, 0.07, 0.03, 0.4)
    else:
        note(rng, "glock", m, 0.0, buf, 0.7, 0.06, 0.45)
        note(rng, "crystal", m, 0.002, buf, 0.3, 0.08, 0.35)
    note(rng, "gold", m - 24, 0.0, buf, 0.05, 0.05, 0.4)
    return buf


# ------------------------------------------------------------------------------------------------ 03 wheel_close

def wheel_close(rng, style="F"):
    buf = silence(0.9)
    if style == "A":
        place(buf, air(0.32, rng, 7000, 1500, width=1.0, shape="fall"), 0.0, 0.14)
        for i, m in enumerate([88, 86, 81]):
            note(rng, "crystal", m, 0.02 + i * 0.06, buf, 0.38 - 0.08 * i, 0.22, 0.55)
        return space(buf, hall_ir(rng, rt60=0.9, damping=0.45), 0.22)
    if style == "B":
        place(buf, air(0.35, rng, 2500, 500, width=1.2, shape="fall", flutter=0.4), 0.0, 0.16)
        for i, m in enumerate([76, 74, 69]):
            place(buf, harp(midi(m), rng, dur=0.6, brightness=0.35), 0.02 + i * 0.065, 0.36 - 0.07 * i)
        return space(buf, hall_ir(rng, rt60=0.7, damping=0.6), 0.16)
    if style == "C":
        place(buf, air(0.38, rng, 2000, 300, width=0.8, shape="fall"), 0.0, 0.18)
        note(rng, "bowl", 62, 0.0, buf, 0.25, 0.35, 0.2)
        for i, m in enumerate([92, 86, 81]):
            note(rng, "crystal", m, 0.03 + i * 0.07, buf, 0.3 - 0.06 * i, 0.25, 0.4)
        return space(buf, hall_ir(rng, rt60=1.2, damping=0.65), 0.25)
    place(buf, air(0.3, rng, 5000, 700, width=1.0, shape="fall", flutter=0.3), 0.0, 0.14)
    for i, m in enumerate([88, 86, 81]):                                       # the motif going home
        at = 0.015 + i * 0.06
        note(rng, "crystal", m, at, buf, 0.36 - 0.07 * i, 0.2 - 0.03 * i, 0.42)
        note(rng, "celesta", m - 12, at + 0.003, buf, 0.16 - 0.03 * i, 0.14, 0.3)
    return space(buf, hall_ir(rng, rt60=0.9, damping=0.6), 0.18)


# ------------------------------------------------------------------------------------------------ 04 emote_use

def emote_use(rng, style="F"):
    buf = silence(0.8)
    if style == "A":
        note(rng, "crystal", 86, 0.0, buf, 0.6, 0.22, 0.75)
        note(rng, "crystal", 93, 0.004, buf, 0.45, 0.2, 0.75)
        place(buf, shimmer(0.4, rng, D_PENTA_HIGH, density=110, curve="decay"), 0.01, 0.2)
        return space(buf, hall_ir(rng, rt60=0.9, damping=0.45), 0.18)
    if style == "B":
        place(buf, harp(midi(62), rng, dur=0.6, brightness=0.45), 0.0, 0.35)
        place(buf, harp(midi(69), rng, dur=0.6, brightness=0.45), 0.012, 0.3)
        note(rng, "celesta", 86, 0.004, buf, 0.45, 0.2, 0.45)
        note(rng, "chime", 93, 0.03, buf, 0.12, 0.25, 0.6)
        return space(buf, hall_ir(rng, rt60=0.7, damping=0.6), 0.14)
    if style == "C":
        place(buf, thump(midi(38), rng, dur=0.22), 0.0, 0.35)
        note(rng, "gold", 74, 0.0, buf, 0.3, 0.12, 0.6)
        note(rng, "crystal", 86, 0.006, buf, 0.4, 0.2, 0.5)
        note(rng, "crystal", 92, 0.01, buf, 0.25, 0.18, 0.5)
        return space(buf, hall_ir(rng, rt60=1.1, damping=0.65), 0.22)
    place(buf, thump(midi(50), rng, dur=0.16, drop=0.25), 0.0, 0.22)             # velvet impact, low D
    note(rng, "crystal", 86, 0.003, buf, 0.55, 0.2, 0.62)                       # the fifth D6 + A6
    note(rng, "crystal", 93, 0.009, buf, 0.38, 0.17, 0.62)
    note(rng, "celesta", 74, 0.004, buf, 0.22, 0.16, 0.35)
    place(buf, shimmer(0.36, rng, [93, 95, 98, 90], density=80, curve="decay", rise=-150), 0.02, 0.12)
    place(buf, air(0.22, rng, 4500, 1800, width=1.0, shape="fall", flutter=0.2), 0.01, 0.05)
    return space(buf, hall_ir(rng, rt60=0.8, damping=0.55), 0.15)


# ------------------------------------------------------------------------------------------------ 05 center_hover

def center_hover(rng):
    """Solar whisper: the hover's crystal touch, but warmer and lower, with a golden sun under it."""
    buf = silence(0.4)
    note(rng, "bowl", 74, 0.0, buf, 0.5, 0.12, 0.3)
    note(rng, "gold", 74, 0.002, buf, 0.18, 0.07, 0.4)
    note(rng, "crystal", 81, 0.008, buf, 0.32, 0.1, 0.4)
    place(buf, shimmer(0.18, rng, [81, 86, 90], density=60, curve="decay"), 0.01, 0.07)
    return space(buf, hall_ir(rng, rt60=0.6, damping=0.6), 0.12)


# ------------------------------------------------------------------------------------------------ 06 editor_open

def editor_open(rng, style="F"):
    buf = silence(1.3)
    if style == "A":
        place(buf, air(0.5, rng, 1000, 8000, width=1.0, shape="swell"), 0.0, 0.14)
        for i, m in enumerate([81, 86, 88, 93]):
            note(rng, "crystal", m, 0.05 + i * 0.06, buf, 0.42, 0.35, 0.65)
        place(buf, shimmer(0.8, rng, D_LYDIAN_HIGH, density=90, rise=250), 0.15, 0.15)
        return space(buf, hall_ir(rng, rt60=1.2, damping=0.4), 0.26)
    if style == "B":
        place(buf, air(0.55, rng, 400, 2500, width=1.3, shape="swell", flutter=0.45), 0.0, 0.16)
        for i, m in enumerate([62, 66, 69, 74, 78, 81]):
            place(buf, harp(midi(m), rng, dur=1.0, brightness=0.45), 0.02 + i * 0.04, 0.32)
        note(rng, "celesta", 88, 0.28, buf, 0.35, 0.35, 0.4)
        return space(buf, hall_ir(rng, rt60=0.9, damping=0.6), 0.18)
    if style == "C":
        place(buf, air(0.6, rng, 250, 1800, width=0.9, shape="swell", flutter=0.3), 0.0, 0.18)
        for i, fc in enumerate([2300, 3100, 2600]):
            place(buf, click(rng, fc), 0.02 + i * 0.05, 0.12)
        note(rng, "gold", 62, 0.04, buf, 0.22, 0.25, 0.5)
        note(rng, "bowl", 50, 0.04, buf, 0.3, 0.6, 0.25)
        for i, m in enumerate([80, 81, 86, 92]):
            note(rng, "crystal", m, 0.22 + i * 0.07, buf, 0.3, 0.35, 0.45)
        return space(buf, hall_ir(rng, rt60=1.5, damping=0.65), 0.3)
    # F: a golden mechanism turns (C), the harp opens the archive in lydian (B), glass and stars answer (A)
    place(buf, air(0.55, rng, 450, 3800, width=1.1, shape="swell", flutter=0.35), 0.0, 0.14)
    for i, fc in enumerate([2400, 3200, 2750]):
        place(buf, click(rng, fc, dur=0.004), 0.01 + i * 0.045, 0.06)
    note(rng, "gold", 62, 0.03, buf, 0.12, 0.2, 0.5)
    for i, m in enumerate([62, 69, 74, 76, 80]):                               # D A D E G#: lydian arpeggio
        place(buf, harp(midi(m), rng, dur=0.8, brightness=0.45, sustain=0.99), 0.05 + i * 0.038, 0.24)
    note(rng, "crystal", 81, 0.25, buf, 0.36, 0.18, 0.6)                         # A5 then E6: the archive opens
    note(rng, "crystal", 88, 0.31, buf, 0.32, 0.21, 0.6)
    note(rng, "celesta", 76, 0.312, buf, 0.18, 0.2, 0.35)
    place(buf, shimmer(0.45, rng, [86, 88, 90, 92, 93], density=60, rise=120, curve="decay"), 0.3, 0.09)
    return space(buf, hall_ir(rng, rt60=0.9, damping=0.55), 0.2)


# ------------------------------------------------------------------------------------------------ 07 editor_hover

def editor_hover(rng, variant):
    """Tiny constellation: a felt-soft celesta micro-touch, quieter and darker than the wheel's star."""
    m = EDITOR_HOVER_NOTES[variant]
    buf = silence(0.18)
    note(rng, "celesta", m, 0.0, buf, 0.7, 0.05, 0.22)
    note(rng, "crystal", m, 0.0015, buf, 0.12, 0.04, 0.3)
    return lowpass(buf, 6000)


# ------------------------------------------------------------------------------------------------ 08 editor_pickup

def editor_pickup(rng):
    """Floating star: a little breath lifts it (E6 to A6), and it hangs in the air."""
    buf = silence(0.4)
    place(buf, air(0.16, rng, 1500, 6000, width=0.9, shape="rise", flutter=0.0), 0.0, 0.12)
    note(rng, "crystal", 88, 0.03, buf, 0.3, 0.07, 0.4)
    note(rng, "crystal", 93, 0.075, buf, 0.42, 0.12, 0.5)
    note(rng, "glock", 105, 0.076, buf, 0.04, 0.03, 0.4)
    return space(buf, hall_ir(rng, rt60=0.5, damping=0.6), 0.1)


# ------------------------------------------------------------------------------------------------ 09 editor_drop

def editor_drop(rng):
    """Constellation bound: a gem seats in its setting (a soft click and a small body), the gold frame rings, a bell
    answers in harmony, a little light remains."""
    buf = silence(0.6)
    place(buf, click(rng, 1900, dur=0.005), 0.0, 0.22)
    place(buf, thump(midi(62), rng, dur=0.07, drop=0.15), 0.0, 0.2)
    note(rng, "gold", 74, 0.002, buf, 0.32, 0.11, 0.6)
    note(rng, "crystal", 86, 0.012, buf, 0.42, 0.16, 0.55)
    note(rng, "celesta", 81, 0.014, buf, 0.22, 0.12, 0.35)
    place(buf, shimmer(0.22, rng, [90, 93, 98], density=70, curve="decay"), 0.03, 0.07)
    return space(buf, hall_ir(rng, rt60=0.6, damping=0.6), 0.12)


# ------------------------------------------------------------------------------------------------ 10 editor_save

def editor_save(rng, style="F"):
    buf = silence(1.4)
    if style == "A":
        for i, m in enumerate([81, 86, 90]):
            note(rng, "crystal", m, 0.03 + i * 0.1, buf, 0.45, 0.45, 0.7)
            note(rng, "glock", m + 12, 0.032 + i * 0.1, buf, 0.1, 0.12, 0.6)
        place(buf, shimmer(0.8, rng, D_PENTA_HIGH, density=100, rise=200), 0.2, 0.17)
        return space(buf, hall_ir(rng, rt60=1.3, damping=0.4), 0.26)
    if style == "B":
        for i, m in enumerate([50, 57, 62]):
            place(buf, harp(midi(m), rng, dur=1.2, brightness=0.35), i * 0.025, 0.22)
        for i, m in enumerate([69, 74, 78]):
            place(buf, harp(midi(m), rng, dur=1.0, brightness=0.5), 0.06 + i * 0.1, 0.42)
            note(rng, "celesta", m + 12, 0.062 + i * 0.1, buf, 0.3, 0.32, 0.4)
        for k in range(4):
            note(rng, "chime", rng.choice([86, 90, 93]), 0.3 + rng.uniform(0, 0.4), buf, 0.07, 0.4, 0.6)
        return space(buf, hall_ir(rng, rt60=1.0, damping=0.6), 0.2)
    if style == "C":
        note(rng, "bowl", 50, 0.0, buf, 0.4, 0.9, 0.25)
        note(rng, "gold", 62, 0.02, buf, 0.2, 0.25, 0.5)
        for i, m in enumerate([81, 86, 90]):
            note(rng, "crystal", m, 0.05 + i * 0.11, buf, 0.4, 0.5, 0.45)
        note(rng, "crystal", 92, 0.4, buf, 0.15, 0.4, 0.4)
        return space(buf, hall_ir(rng, rt60=1.6, damping=0.65), 0.3)
    # F: the motif resolved. Harp ground (B), glass and celesta motif with the golden frame (A + C), star dust.
    for i, m in enumerate([50, 57, 62]):
        place(buf, harp(midi(m), rng, dur=0.95, brightness=0.32, sustain=0.98), i * 0.022, 0.17)
    for i, m in enumerate([81, 86, 90]):                                       # A5 D6 F#6
        at = 0.05 + i * 0.095
        note(rng, "crystal", m, at, buf, 0.42 + 0.05 * i, 0.17 + 0.035 * i, 0.6)
        note(rng, "celesta", m - 12, at + 0.002, buf, 0.2, 0.2, 0.35)
        place(buf, harp(midi(m - 12), rng, dur=0.8, brightness=0.45, sustain=0.992), at + 0.004, 0.14)
    note(rng, "gold", 74, 0.24, buf, 0.1, 0.22, 0.5)
    note(rng, "crystal", 98, 0.3, buf, 0.12, 0.16, 0.55)                         # a high D, the blessing's glint
    place(buf, shimmer(0.5, rng, [86, 90, 93, 98], density=60, rise=180, curve="decay"), 0.26, 0.1)
    return space(buf, hall_ir(rng, rt60=1.0, damping=0.55), 0.2)


# ------------------------------------------------------------------------------------------------ 11 editor_cancel

def editor_cancel(rng):
    """Returning tide: a soft breath out and the fourth falling A5 to E5; a farewell, not a mistake."""
    buf = silence(0.6)
    place(buf, air(0.24, rng, 3500, 800, width=1.0, shape="fall", flutter=0.3), 0.0, 0.12)
    note(rng, "celesta", 81, 0.01, buf, 0.36, 0.12, 0.35)
    note(rng, "celesta", 76, 0.075, buf, 0.32, 0.16, 0.3)
    note(rng, "crystal", 88, 0.076, buf, 0.08, 0.12, 0.35)
    return space(buf, hall_ir(rng, rt60=0.7, damping=0.6), 0.14)


# ------------------------------------------------------------------------------------------------ 12 editor_invalid

def editor_invalid(rng):
    """Sealed magic: a muffled suspended fourth (D5 + G5) under a hand; held back, never alarming."""
    buf = silence(0.45)
    note(rng, "celesta", 74, 0.0, buf, 0.45, 0.06, 0.15)
    note(rng, "celesta", 79, 0.012, buf, 0.38, 0.055, 0.15)
    note(rng, "bowl", 62, 0.0, buf, 0.2, 0.08, 0.15)
    place(buf, thump(midi(45), rng, dur=0.08, drop=0.1), 0.0, 0.12)
    buf = lowpass(buf, 1900, order=2)
    return space(buf, hall_ir(rng, rt60=0.4, damping=0.7), 0.08)


# ------------------------------------------------------------------------------------------------ 13 editor_remove

def editor_remove(rng):
    """Stardust return (not in the brief; the editor also takes emotes off the wheel): the star lets go and drifts
    back to the archive as dust, a glint falling a fourth (A6 to E6), quieter than a drop."""
    buf = silence(0.5)
    place(buf, air(0.2, rng, 5000, 1500, width=0.9, shape="fall", flutter=0.0), 0.0, 0.1)
    note(rng, "crystal", 93, 0.0, buf, 0.3, 0.06, 0.45)
    note(rng, "crystal", 88, 0.05, buf, 0.26, 0.1, 0.4)
    place(buf, shimmer(0.18, rng, [88, 93, 95], density=70, curve="decay", rise=-250), 0.02, 0.08)
    return space(buf, hall_ir(rng, rt60=0.5, damping=0.6), 0.1)
