"""Synthesis engine of the Eclipse sound set: modal instruments, plucked strings, air, shimmer and a small hall.

Everything is rendered offline at 48 kHz in float64; nothing here runs in the game. Every instrument takes a numpy
Generator so a sound is reproducible from its seed, and two seeds give two natural takes of the same gesture.
"""

import numpy as np
import scipy.signal as ss

SR = 48000


def midi(m):
    """Frequency of a MIDI note."""
    return 440.0 * 2 ** ((m - 69) / 12.0)


def silence(seconds):
    return np.zeros(int(round(seconds * SR)))


def place(buf, sound, at, gain=1.0):
    """Adds a sound into a buffer at a time in seconds, growing nothing: what passes the end is dropped."""
    i = int(round(at * SR))
    if i >= len(buf):
        return buf
    e = min(len(buf), i + len(sound))
    buf[i:e] += gain * sound[: e - i]
    return buf


# ------------------------------------------------------------------------------------------------ modal instruments
#
# A struck object rings at its modes: each partial has its own ratio, level and decay. Real objects are never exact:
# partials are a few cents off, degenerate modes split into two close frequencies that beat slowly, high partials die
# first, and the strike itself is a short burst of noise shaped by how hard the mallet is.

INSTRUMENTS = {
    # ratios, relative levels, relative decays (1 = the fundamental's), strike brightness (Hz) and hardness
    "crystal": dict(  # a small cut-crystal bell: bowl modes, long and pure, slowly beating
        ratios=[1.0, 2.405, 4.33, 6.72, 9.51],
        levels=[1.0, 0.42, 0.20, 0.08, 0.035],
        decays=[1.0, 0.62, 0.36, 0.2, 0.12],
        beat=0.0018,
        strike=7000,
    ),
    "glock": dict(  # a glockenspiel bar: free-free bar modes, bright, fast-dying overtones
        ratios=[1.0, 2.756, 5.404, 8.933],
        levels=[1.0, 0.33, 0.1, 0.035],
        decays=[1.0, 0.3, 0.14, 0.08],
        beat=0.0006,
        strike=9000,
    ),
    "celesta": dict(  # a felt hammer on a bar over a tuned resonator: round, almost harmonic, velvet attack
        ratios=[1.0, 2.0, 3.93, 9.2],
        levels=[1.0, 0.1, 0.13, 0.02],
        decays=[1.0, 0.55, 0.3, 0.1],
        beat=0.0009,
        strike=2600,
    ),
    "chime": dict(  # a wind-chime tube: bar modes, slightly stretched, long shimmering beat
        ratios=[1.0, 2.76, 5.43, 8.99],
        levels=[1.0, 0.5, 0.22, 0.08],
        decays=[1.0, 0.55, 0.3, 0.16],
        beat=0.0032,
        strike=6000,
    ),
    "gold": dict(  # a small noble-metal ornament: dense, irregular, short modes; the frames of the interface
        ratios=[1.0, 1.473, 2.088, 2.56, 3.371, 4.12, 5.27],
        levels=[1.0, 0.7, 0.5, 0.38, 0.22, 0.12, 0.06],
        decays=[1.0, 0.8, 0.6, 0.5, 0.35, 0.25, 0.15],
        beat=0.004,
        strike=5000,
    ),
    "bowl": dict(  # a temple singing bowl struck softly: warm, few modes, very slow beat
        ratios=[1.0, 2.71, 5.15, 8.1],
        levels=[1.0, 0.35, 0.12, 0.04],
        decays=[1.0, 0.7, 0.45, 0.3],
        beat=0.0025,
        strike=2200,
    ),
}


def modal(name, freq, decay, rng, velocity=1.0, hardness=0.5, dur=None, detune_cents=4.0, hf_damp=0.55):
    """A struck modal instrument.

    decay: seconds for the fundamental to fall by 1/e. hardness 0..1 (felt to glass mallet) shapes how much the
    upper partials and the strike noise speak. hf_damp: how much faster partials above 2 kHz die.
    """
    spec = INSTRUMENTS[name]
    dur = dur or decay * 6.5
    n = int(dur * SR)
    t = np.arange(n) / SR
    out = np.zeros(n)
    for r, lev, dk in zip(spec["ratios"], spec["levels"], spec["decays"]):
        f = freq * r * 2 ** (rng.normal(0, detune_cents) / 1200)
        if f > 13000:
            continue
        tau = decay * dk * (2000.0 / max(f, 2000.0)) ** hf_damp
        lev = lev * (0.35 + 0.65 * hardness) ** (np.log2(r) if r > 1 else 0) * rng.uniform(0.85, 1.15)
        ph = rng.uniform(0, 2 * np.pi)
        env = np.exp(-t / tau)
        if spec["beat"] > 0:  # a split mode beating against its twin
            split = f * spec["beat"] * rng.uniform(0.5, 1.5)
            mix = rng.uniform(0.25, 0.45)
            out += lev * env * ((1 - mix) * np.sin(2 * np.pi * f * t + ph) + mix * np.sin(2 * np.pi * (f + split) * t))
        else:
            out += lev * env * np.sin(2 * np.pi * f * t + ph)
    # The mallet: a few milliseconds of band-limited noise, brighter for a harder mallet.
    k = int(SR * (0.004 + 0.006 * (1 - hardness)))
    burst = rng.standard_normal(k) * np.hanning(2 * k)[k:] ** 2
    fc = min(spec["strike"] * (0.5 + hardness), 16000)
    b, a = ss.butter(2, [max(fc * 0.25, 200) / (SR / 2), fc / (SR / 2)], "band")
    out[:k] += ss.lfilter(b, a, burst) * 0.6 * hardness
    # A soft attack (felt) rounds the first milliseconds; glass keeps a sharp edge.
    att = int(SR * (0.0006 + 0.004 * (1 - hardness)))
    out[:att] *= np.sin(np.linspace(0, np.pi / 2, att)) ** 2
    return velocity * out / max(1e-9, np.abs(out).max())


# ------------------------------------------------------------------------------------------------ plucked strings

def harp(freq, rng, dur=1.6, velocity=1.0, brightness=0.5, pluck_pos=0.18, sustain=0.996, body=True):
    """A gut-string harp note: Karplus-Strong with a fractional-delay allpass (in tune), a plucking-point comb and a
    soft wooden soundboard. The loop is an IIR filter, so the whole note is one lfilter call."""
    n = int(dur * SR)
    p = SR / freq - 0.5  # the averaging loop filter delays half a sample
    P = int(np.floor(p))
    frac = p - P
    c = (1 - frac) / (1 + frac)  # first-order allpass for the fraction
    a_lp = 0.5 + 0.45 * brightness  # loop low-pass: brighter strings lose their highs more slowly
    g = sustain ** (440.0 / freq) ** 0.35
    # Loop H(z) = g (a + (1-a) z^-1) (c + z^-1) / (1 + c z^-1) = N/D
    num = g * np.convolve([a_lp, 1 - a_lp], [c, 1.0])
    den = np.array([1.0, c])
    # y = x + z^-P H y  ->  y (D - z^-P N) = x D
    A = np.zeros(P + len(num))
    A[: len(den)] += den
    A[P : P + len(num)] -= num
    B = den
    k = P + 1
    exc = rng.uniform(-1, 1, k)
    exc = ss.lfilter([0.5 + 0.5 * brightness], [1, -(0.5 - 0.5 * brightness)], exc)  # finger softness
    d = max(1, int(pluck_pos * k))
    exc[d:] -= exc[:-d] * 0.9  # plucking point
    x = np.zeros(n)
    x[:k] = exc
    y = ss.lfilter(B, A, x)
    if body:  # two soft soundboard resonances and a little air
        for fc, q, gdb in ((210, 2.0, 3.5), (480, 2.5, 2.0)):
            y = peaking(y, fc, q, gdb)
    att = int(SR * 0.0015)
    y[:att] *= np.linspace(0, 1, att)
    return velocity * y / max(1e-9, np.abs(y).max())


# ------------------------------------------------------------------------------------------------ air and shimmer

def air(dur, rng, f_start, f_end, width=0.9, shape="swell", velocity=1.0, flutter=0.25):
    """Magical air: noise whose spectrum is a moving band, shaped in the STFT so nothing clicks.

    width is the band's width in octaves; flutter adds a slow grainy breath to the level.
    """
    n = int(dur * SR)
    nper = 1024
    w = rng.standard_normal(n + nper)
    f, tt, Z = ss.stft(w, SR, nperseg=nper, noverlap=nper * 3 // 4)
    T = len(tt)
    prog = np.linspace(0, 1, T)
    centers = f_start * (f_end / f_start) ** prog
    lf = np.log2(np.maximum(f, 1.0))[:, None]
    lc = np.log2(centers)[None, :]
    mask = np.exp(-0.5 * ((lf - lc) / (width / 2.355 * 2)) ** 2)
    Z = Z * mask
    _, y = ss.istft(Z, SR, nperseg=nper, noverlap=nper * 3 // 4)
    y = y[:n]
    x = np.linspace(0, 1, n)
    if shape == "swell":
        env = np.sin(np.pi * x) ** 1.6
    elif shape == "rise":
        env = x**1.8 * np.exp(-((x - 0.82) ** 2) / 0.02) + 0.0
        env = np.maximum(env, (x**2) * (1 - x) * 4)
    elif shape == "fall":
        env = (1 - x) ** 2.2 * np.minimum(1, x * 25)
    else:
        env = np.ones(n)
    if flutter > 0:
        lfo = ss.lfilter([0.002], [1, -0.998], rng.standard_normal(n))
        lfo = lfo / max(1e-9, np.abs(lfo).max())
        env = env * (1 - flutter + flutter * (0.5 + 0.5 * lfo))
    y = y * env
    return velocity * y / max(1e-9, np.abs(y).max())


def shimmer(dur, rng, notes, density=60, grain=(0.006, 0.022), velocity=1.0, rise=0.0, curve="swell"):
    """Star dust: short Gaussian grains of high bell partials drawn from a scale, appearing and fading.

    density is grains per second at the peak; rise drifts the grains upward in cents over the sound.
    """
    n = int(dur * SR)
    out = np.zeros(n + int(SR * grain[1] * 2))
    x = np.linspace(0, 1, 200)
    if curve == "swell":
        dens = np.sin(np.pi * x) ** 1.2
    elif curve == "decay":
        dens = np.exp(-x * 4)
    else:
        dens = np.ones_like(x)
    count = int(density * dur * dens.mean())
    cdf = np.cumsum(dens)
    cdf /= cdf[-1]
    for _ in range(count):
        u = np.interp(rng.random(), cdf, x)
        at = int(u * n)
        gl = rng.uniform(*grain)
        m = int(gl * SR)
        f = midi(rng.choice(notes)) * rng.choice([1, 2, 2.756]) * 2 ** (rise * u / 1200)
        if f > 12000:
            f /= 2
        tg = np.arange(m) / SR
        win = np.exp(-0.5 * ((tg - gl / 2) / (gl / 6)) ** 2)
        amp = rng.uniform(0.3, 1.0) * (3000 / max(f, 3000)) ** 0.8
        out[at : at + m] += amp * win * np.sin(2 * np.pi * f * tg + rng.uniform(0, 6.28))
    out = out[:n]
    return velocity * out / max(1e-9, np.abs(out).max())


def thump(freq, rng, dur=0.18, velocity=1.0, drop=0.35):
    """A velvet low impact: a pitched body with a slight downward glide and a soft felt edge (not a boom)."""
    n = int(dur * SR)
    t = np.arange(n) / SR
    f = freq * (1 + drop * np.exp(-t / 0.012))
    ph = 2 * np.pi * np.cumsum(f) / SR
    y = (np.sin(ph) + 0.18 * np.sin(2 * ph) + 0.05 * np.sin(3 * ph)) * np.exp(-t / (dur / 4))
    k = int(SR * 0.004)
    y[:k] *= np.sin(np.linspace(0, np.pi / 2, k))
    w = rng.standard_normal(int(SR * 0.012))
    b, a = ss.butter(2, [300 / (SR / 2), 1800 / (SR / 2)], "band")
    y[: len(w)] += 0.25 * ss.lfilter(b, a, w) * np.linspace(1, 0, len(w)) ** 2
    return velocity * y / max(1e-9, np.abs(y).max())


def click(rng, fc=3000, dur=0.006, velocity=1.0):
    """A tiny mechanical tick of a golden mechanism: a damped resonant noise burst."""
    n = int(dur * SR) + int(SR * 0.02)
    w = np.zeros(n)
    k = int(dur * SR)
    w[:k] = rng.standard_normal(k) * np.hanning(2 * k)[k:]
    b, a = ss.iirpeak(fc / (SR / 2), 9)
    y = ss.lfilter(b, a, w)
    return velocity * y / max(1e-9, np.abs(y).max())


# ------------------------------------------------------------------------------------------------ space

def hall_ir(rng, rt60=1.1, predelay=0.012, damping=0.55, early=True, size=1.0):
    """A small celestial temple: sparse early reflections, then a diffuse tail whose highs die sooner (two bands)."""
    n = int(SR * (predelay + rt60 * 1.1))
    ir = np.zeros(n)
    p0 = int(predelay * SR)
    if early:
        for _ in range(14):
            d = p0 + int(rng.uniform(0.002, 0.045) * size * SR)
            ir[d] += rng.uniform(-1, 1) * 0.55 * np.exp(-(d - p0) / SR / 0.05)
    t = np.arange(n - p0) / SR
    noise = rng.standard_normal(n - p0)
    b, a = ss.butter(2, 2500 / (SR / 2))
    lo = ss.lfilter(b, a, noise)
    hi = noise - lo
    tail = lo * np.exp(-6.9 * t / rt60) + hi * np.exp(-6.9 * t / (rt60 * (1 - damping)))
    fade_in = 1 - np.exp(-t / 0.008)
    ir[p0:] += tail * fade_in * 0.35
    return ir / np.sqrt((ir**2).sum())


def space(x, ir, mix):
    """Wet/dry through an impulse response; the result is as long as the input plus the tail."""
    y = np.concatenate([x, np.zeros(len(ir))])
    wet = ss.fftconvolve(y, ir)[: len(y)]
    return (1 - mix) * y + mix * wet


# ------------------------------------------------------------------------------------------------ filters

def biquad_peaking(fc, q, gain_db):
    A = 10 ** (gain_db / 40)
    w = 2 * np.pi * fc / SR
    al = np.sin(w) / (2 * q)
    b = [1 + al * A, -2 * np.cos(w), 1 - al * A]
    a = [1 + al / A, -2 * np.cos(w), 1 - al / A]
    return np.array(b) / a[0], np.array(a) / a[0]


def peaking(x, fc, q, gain_db):
    b, a = biquad_peaking(fc, q, gain_db)
    return ss.lfilter(b, a, x)


def shelf(x, fc, gain_db, high=True, s=0.8):
    A = 10 ** (gain_db / 40)
    w = 2 * np.pi * fc / SR
    al = np.sin(w) / 2 * np.sqrt((A + 1 / A) * (1 / s - 1) + 2)
    cw = np.cos(w)
    if high:
        b = [A * ((A + 1) + (A - 1) * cw + 2 * np.sqrt(A) * al), -2 * A * ((A - 1) + (A + 1) * cw),
             A * ((A + 1) + (A - 1) * cw - 2 * np.sqrt(A) * al)]
        a = [(A + 1) - (A - 1) * cw + 2 * np.sqrt(A) * al, 2 * ((A - 1) - (A + 1) * cw),
             (A + 1) - (A - 1) * cw - 2 * np.sqrt(A) * al]
    else:
        b = [A * ((A + 1) - (A - 1) * cw + 2 * np.sqrt(A) * al), 2 * A * ((A - 1) - (A + 1) * cw),
             A * ((A + 1) - (A - 1) * cw - 2 * np.sqrt(A) * al)]
        a = [(A + 1) + (A - 1) * cw + 2 * np.sqrt(A) * al, -2 * ((A - 1) + (A + 1) * cw),
             (A + 1) + (A - 1) * cw - 2 * np.sqrt(A) * al]
    return ss.lfilter(np.array(b) / a[0], np.array(a) / a[0], x)


def highpass(x, fc, order=2):
    b, a = ss.butter(order, fc / (SR / 2), "high")
    return ss.lfilter(b, a, x)


def lowpass(x, fc, order=2):
    b, a = ss.butter(order, fc / (SR / 2))
    return ss.lfilter(b, a, x)


def env_ar(n, attack, release_tau):
    t = np.arange(n) / SR
    e = np.exp(-t / release_tau)
    k = max(1, int(attack * SR))
    e[:k] *= np.sin(np.linspace(0, np.pi / 2, k)) ** 2
    return e
