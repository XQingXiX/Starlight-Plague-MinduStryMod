"""Synthesize original mono rail SFX. Run manually with numpy, scipy and libsndfile and cffi."""
from pathlib import Path
from cffi import FFI

import numpy as np
from scipy import signal
from scipy.io import wavfile

ffi = FFI()
ffi.cdef("""
    typedef struct { long long frames; int samplerate, channels, format, sections, seekable; } SF_INFO;
    void *sf_open(const char *, int, SF_INFO *);
    int sf_command(void *, int, void *, int);
    long long sf_writef_double(void *, const double *, long long);
    int sf_close(void *);
""")
sf = ffi.dlopen("libsndfile.so.1")
ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / 'sounds'
RATE = 44100
OUT.mkdir(exist_ok=True)
rng = np.random.default_rng(316)
t = np.arange(RATE*2)/RATE


def pulse(start, end, slide, decay, delay=0, attack=.0004):
    x = np.maximum(t-delay, 0)
    phase = end*x + (start-end)*slide*(1-np.exp(-x/slide))
    return np.sin(2*np.pi*phase)*np.exp(-x/decay)*(1-np.exp(-x/attack))


def noise(lo, hi, decay, delay=0, attack=.0003):
    sos = signal.butter(2, [lo, hi], 'bandpass', fs=RATE, output='sos')
    n = signal.sosfilt(sos, rng.normal(size=len(t)))
    x = np.maximum(t-delay, 0)
    return n/n.std()*np.exp(-x/decay)*(1-np.exp(-x/attack))


def export(tier, kind, x, length, peak):
    return write_clip(OUT / f'starlight-rail-{tier}-{kind}.ogg', x, length, peak)


def write_clip(path, x, length, peak):
    # Trim subsonic energy and round off the tail before encoding.
    x = signal.sosfilt(signal.butter(2, 38, 'highpass', fs=RATE, output='sos'), x)
    x = np.tanh(x[:round(length*RATE)])
    x[-640:] *= np.linspace(1, 0, 640)**2
    x *= peak/max(abs(x))
    # Write floating-point samples directly so quiet wind-ups retain their gain.
    info = ffi.new("SF_INFO *", dict(samplerate=RATE, channels=1, format=0x200060))
    stream = sf.sf_open(bytes(path), 0x20, info)
    if not stream:
        raise IOError(path)
    try:
        sf.sf_command(stream, 0x1300, ffi.new("double *", .72), ffi.sizeof("double"))
        if sf.sf_writef_double(stream, ffi.from_buffer("double[]", x), len(x)) != len(x):
            raise IOError(path)
    finally:
        sf.sf_close(stream)
    return x


def main():
    # Bolt latch, then a short magnetic snap. No bass bed on the two light tanks.
    fire = [
        .56*noise(1300,7900,.008)+.62*pulse(910,227,.009,.029)
        +.32*noise(280,1600,.022)+.17*pulse(2180,1130,.008,.009,.002)
        +.19*noise(1500,4800,.008,.042),
        .66*noise(930,5800,.006)+.79*pulse(540,173,.005,.016)
        +.35*noise(250,950,.012)+.28*pulse(1630,780,.004,.009)
        +.29*noise(810,3100,.004,.023),
        .7*noise(1200,8700,.014)+.67*pulse(615,123,.009,.059)
        +.38*noise(115,840,.048)+.26*pulse(2250,450,.021,.038)
        +sum(.31*noise(1600,9100,.005,d) for d in (.019,.046,.062,.098))
        +.15*pulse(1420,640,.011,.032,.062),
        .74*noise(530,5700,.023)+.89*pulse(275,89,.017,.084)
        +.69*noise(85,510,.071)+.23*pulse(950,256,.011,.052)
        +sum(.36*noise(300,3200,.023,d) for d in (.009,.016,.028,.043))
        +.26*noise(140,650,.09,.065,.012)+.33*noise(590,3200,.016,.13),
        .78*noise(780,6500,.022)+.86*pulse(251,63,.023,.154)
        +.72*noise(82,630,.095)+.44*pulse(940,164,.013,.059)
        +.54*noise(55,265,.19,.042,.02)+.37*noise(370,1650,.074,.049)
        +.45*pulse(164,76,.035,.086,.073)+.27*noise(540,3400,.024,.21)
        +.28*noise(70,550,.14,.235,.016)
    ]
    demo = np.zeros(RATE*10)
    for i,f in enumerate(fire):
        tier = i+1
        shot = export(tier,'shot',f,[.15,.075,.28,.49,.96][i],.78)
        # Hits stay behind the muzzle transient, even at point blank.
        decay = [.013,.009,.029,.05,.138][i]
        freq = [396,307,219,138,76][i]
        hit = .53*noise(freq*.75,4200,decay*.46)+.51*noise(freq*.7,freq*4,decay)
        hit += .36*pulse(freq*2.3,freq,.012,decay)
        if tier==3:
            hit += .34*noise(2300,7700,.009,.031)+.24*pulse(1890,650,.009,.018)
        if tier>=4:
            hit += .37*noise(85,440,decay,.022)+.21*noise(220,900,decay,.077)
        impact = export(tier,'hit',hit,[.083,.062,.19,.31,.79][i],.66)
        origin = round(RATE*(2*i+.15))
        delay = [24,35,25,37,52][i]/60
        if tier>=3:
            # A quiet capacitor swell ends just before discharge, even at minimum pitch.
            length = delay*.935
            phase = 2*np.pi*[0,0,218,137,98][i]*(t+.64*t*t/length)
            swell = np.sin(phase)+.4*np.sin(phase*2.01)+.18*np.sin(phase*3.02)
            swell += .29*noise(680,3200,2)
            swell *= np.minimum(t/length,1)**1.8
            swell *= np.clip((length-t)/.049,0,1)
            wind = export(tier,'charge',swell,length,[0,0,.075,.10,.135][i])
            demo[origin:origin+len(wind)] += wind
        start = origin+round(delay*RATE)
        for j in range(3 if tier==2 else 1):
            a = start+round(j*.05*RATE)
            b = a+round(.19*RATE)
            demo[a:a+len(shot)] += shot*[.56,.49,.71,.78,.94][i]
            demo[b:b+len(impact)] += impact*[.22,.18,.29,.21,.56][i]
    wavfile.write(ROOT/'dist'/'tank-audio-t1-t5.wav',RATE,(demo.clip(-1,1)*32767).astype(np.int16))


if __name__ == '__main__':
    main()
