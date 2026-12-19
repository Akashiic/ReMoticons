"""Mastering and measurement of the Eclipse set (offline, 48 kHz float)."""

import subprocess

import numpy as np
import scipy.signal as ss
from pedalboard import Compressor, Pedalboard

from dsp import SR, highpass, peaking, shelf

# ITU-R BS.1770 K-weighting at 48 kHz
_K1 = ([1.53512485958697, -2.69169618940638, 1.19839281085285], [1.0, -1.69065929318241, 0.73248077421585])
_K2 = ([1.0, -2.0, 1.0], [1.0, -1.99004745483398, 0.99007225036621])


def momentary_max(x, sr=SR):
    """Highest momentary loudness (400 ms window, 10 ms hop) in LUFS; short sounds are padded with silence, as the
    ear hears them in the game."""
    if sr != 48000:
        x = ss.resample_poly(x, 160, 147) if sr == 44100 else x
    y = ss.lfilter(*_K1, x)
    y = ss.lfilter(*_K2, y)
    w = int(0.4 * 48000)
    y = np.concatenate([y, np.zeros(w)])
    c = np.concatenate([[0], np.cumsum(y**2)])
    hop = 480
    ms = [(c[i + w] - c[i]) / w for i in range(0, len(y) - w + 1, hop)]
    return -0.691 + 10 * np.log10(max(max(ms), 1e-12))


def db(v):
    return 20 * np.log10(max(v, 1e-12))


def true_peak(x, sr):
    up = ss.resample_poly(x, 4, 1)
    return db(np.abs(up).max())


def band_ratio(x, sr, lo, hi):
    """Share of the energy between two frequencies, in dB."""
    f, p = ss.welch(x, sr, nperseg=min(2048, len(x)))
    tot = p.sum() + 1e-20
    return 10 * np.log10(p[(f >= lo) & (f < hi)].sum() / tot + 1e-20)


def limit(x, ceiling_db, lookahead=0.002, release=0.05):
    """A look-ahead peak limiter that only acts above the ceiling (no make-up gain, no colour below it)."""
    c = 10 ** (ceiling_db / 20)
    a = np.abs(x)
    if a.max() <= c:
        return x
    need = np.minimum(1.0, c / np.maximum(a, 1e-12))
    la = int(lookahead * SR)
    # hold the lowest gain over the look-ahead window, then release smoothly
    from scipy.ndimage import minimum_filter1d
    g = minimum_filter1d(need, size=2 * la + 1, origin=0)
    coef = np.exp(-1 / (release * SR))
    out = np.empty_like(g)
    cur = 1.0
    for i, v in enumerate(g):
        cur = v if v < cur else v + (cur - v) * coef
        out[i] = cur
    return x * out


def master(x, spec):
    """EQ, gentle dynamics, level to the sound's place in the hierarchy, a safety limiter, and clean edges."""
    x = x - x.mean()
    x = highpass(x, spec.get("hp", 90), order=2)
    # Taming the bells: the 2.5 to 5 kHz bite and the glassy top, per sound.
    for fc, q, g in spec.get("eq", [(3400, 1.1, -2.5), (7200, 1.4, -2.0)]):
        x = peaking(x, fc, q, g)
    x = shelf(x, spec.get("shelf_hz", 9000), spec.get("shelf_db", -4.0), high=True)
    if spec.get("lowpass", 13000):
        b, a = ss.butter(2, spec.get("lowpass", 13000) / (SR / 2))
        x = ss.lfilter(b, a, x)
    x = x.astype(np.float32)
    x = x / max(1e-9, np.abs(x).max()) * 0.5
    if spec.get("compress", False):
        thr = db(np.abs(x).max()) - 12
        x = Pedalboard([Compressor(threshold_db=thr, ratio=1.8, attack_ms=4, release_ms=80)])(x, SR)
    x = x.astype(np.float64)
    # Level: the target is the sound's momentary loudness; the limiter only guards the ceiling.
    x *= 10 ** ((spec["lufs"] - momentary_max(x)) / 20)
    pre_peak = db(np.abs(x).max())
    x = limit(x, -1.5)
    # Edges: start on the first audible sample, end where the tail has died or at the sound's length, faded.
    a = np.abs(x)
    pk = a.max()
    env = np.convolve(a, np.ones(240) / 240, mode="same")
    start = max(0, int(np.argmax(a > pk * 10 ** (-45 / 20))) - int(0.0005 * SR))
    alive = np.nonzero(env > pk * 10 ** (-58 / 20))[0]
    end = min(len(x), alive[-1] + int(0.01 * SR) if len(alive) else len(x), start + int(spec["max"] * SR))
    x = x[start:end].copy()
    fi = int(0.0006 * SR)
    x[:fi] *= np.sin(np.linspace(0, np.pi / 2, fi)) ** 2
    peak_i = int(np.argmax(np.abs(x)))
    fo = int(np.clip((len(x) - peak_i) * 0.35, 0.02 * SR, 0.18 * SR))
    fo = min(fo, len(x) - 1)
    x[-fo:] *= np.cos(np.linspace(0, np.pi / 2, fo)) ** 2
    return x, pre_peak


def to_44k(x):
    return ss.resample_poly(x, 147, 160)


def decode(path, sr=44100):
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", path, "-f", "f32le", "-ac", "1", "-ar", str(sr), "-"],
                         capture_output=True, check=True).stdout
    return np.frombuffer(raw, np.float32).astype(np.float64)


def measure(x, sr):
    """Technical checks of one file."""
    a = np.abs(x)
    e1 = int(0.001 * sr)
    e5 = int(0.005 * sr)
    return dict(
        duration_ms=round(len(x) / sr * 1000, 1),
        peak_dbfs=round(db(a.max()), 2),
        true_peak_dbtp=round(true_peak(x, sr), 2),
        rms_dbfs=round(db(np.sqrt((x**2).mean())), 2),
        lufs_m_max=round(momentary_max(x, sr), 2),
        dc_offset=float(f"{x.mean():.2e}"),
        clipped_samples=int((a >= 0.999).sum()),
        presence_2k5_6k_db=round(band_ratio(x, sr, 2500, 6000), 1),
        air_above_8k_db=round(band_ratio(x, sr, 8000, sr / 2), 1),
        first_ms_dbfs=round(db(np.sqrt((x[:e1] ** 2).mean())), 1),
        last_5ms_dbfs=round(db(np.sqrt((x[-e5:] ** 2).mean())), 1),
        end_sample=float(f"{abs(x[-1]):.1e}"),
    )
