"""Generate the game's original procedural PCM sound bank (Python standard library)."""
import math
import random
import struct
import wave
from pathlib import Path

RATE = 22050
OUT = Path(__file__).resolve().parents[1] / "assets/casino/audio"
OUT.mkdir(parents=True, exist_ok=True)
SCORES = {
    "chip": (0.075, [(0, 810, .065, .28), (.008, 1360, .045, .15)], .13),
    "collision": (.09, [(0, 380, .08, .27), (.035, 980, .05, .12)], .23),
    "stack": (.21, [(0, 240, .15, .22), (.06, 630, .14, .16)], .12),
    "count": (.12, [(0, 392, .115, .34), (.008, 784, .09, .09)], .01),
    "welcome": (.55, [(0, 392, .19, .20), (.09, 494, .20, .20), (.18, 587, .20, .18), (.27, 784, .28, .22)], 0),
    "door": (.48, [(0, 130, .20, .24), (.12, 185, .16, .14), (.3, 392, .18, .16)], .12),
    "hover": (.055, [(0, 760, .05, .11)], .018),
    "press": (.085, [(0, 300, .070, .23), (.012, 680, .07, .13)], .08),
    "select": (.15, [(0, 440, .07, .18), (.045, 659, .10, .18)], .04),
    "transition": (.23, [(0, 185, .19, .12), (.055, 277, .16, .12)], .14),
    "payment": (.24, [(0, 523, .12, .16), (.075, 262, .16, .22)], .10),
    "victory": (.76, [(0, 523, .20, .23), (.105, 659, .20, .24), (.21, 784, .22, .25), (.32, 1047, .40, .25), (.32, 659, .41, .11)], 0),
    "loss": (.42, [(0, 370, .17, .18), (.12, 247, .26, .21)], .025),
    "refund": (.32, [(0, 330, .17, .16), (.10, 392, .22, .19)], .025),
    "character": (.29, [(0, 247, .10, .19), (.065, 370, .20, .20)], .065),
    "dialogue": (.10, [(0, 580, .06, .17), (.04, 660, .055, .10)], .025),
}

def note(t, start, hz, length, amplitude):
    age = t - start
    if not 0 <= age < length:
        return 0
    envelope = min(age / .008, 1) * (1 - age / length) ** 2
    angle = 2 * math.pi * hz * age
    return amplitude * envelope * (math.sin(angle) + .19 * math.sin(angle * 2) + .08 * math.sin(angle * 3))

def write(name, duration, score, noise):
    rng = random.Random(name)
    samples = bytearray()
    for i in range(round(RATE * duration)):
        t = i / RATE
        value = sum(note(t, *event) for event in score)
        value += noise * rng.uniform(-1, 1) * min(t / .006, 1) * math.exp(-t * 28)
        samples.extend(struct.pack("<h", round(32767 * math.tanh(value))))
    with wave.open(str(OUT / (name + ".wav")), "wb") as audio:
        audio.setparams((1, 2, RATE, 0, "NONE", "not compressed"))
        audio.writeframes(samples)

for name, (duration, score, noise) in SCORES.items():
    write(name, duration, score, noise)

# Sixteen beats of an original muted bass and syncopated brass loop, with zero-crossing loop ends.
loop = []
for bar, (bass, harmony) in enumerate([(98, (196, 233, 294)), (87, (175, 220, 262)),
                                      (110, (220, 262, 330)), (73.4, (196, 247, 294))]):
    start = 2.4 * bar
    for beat, hz in enumerate((bass, bass * 1.5, bass * 2, bass * 1.5)):
        loop.append((start + .6 * beat, hz, .46, .14))
    for beat in (.34, 1.31, 1.82):
        loop.extend((start + beat, hz, .38, .042) for hz in harmony)
write("lobby-loop", 9.6, loop, 0)

# Midnight Circuit: an original sixteen-bar casino groove, summed on a circular timeline.
# Notes and reverb tails wrap into the next pass instead of being clipped at the seam.
import subprocess
import tempfile

beat = .5
length = round(16 * 4 * beat * RATE)
left = [0.0] * length
right = [0.0] * length
noise = random.Random("Midnight Circuit")

def layer(at, duration, pan, waveform):
    start = round(at * beat * RATE)
    for i in range(round(duration * RATE)):
        value = waveform(i / RATE)
        pos = (start + i) % length
        left[pos] += value * (1 - .46 * max(0, pan))
        right[pos] += value * (1 - .46 * max(0, -pan))

def synth(at, midi, duration, gain, voice, pan=0):
    frequency = 440 * 2 ** ((midi - 69) / 12)
    def wave_at(t):
        phase = 2 * math.pi * frequency * t
        env = min(t / .008, 1) * max(0, 1 - t / duration) ** (1.6 if voice == "bass" else 2.4)
        if voice == "keys":
            signal = math.sin(phase + .55 * math.exp(-5 * t) * math.sin(phase * 2)) + .15 * math.sin(phase / 2)
        elif voice == "lead":
            signal = math.sin(phase + .12 * math.sin(t * 34)) + .24 * math.sin(phase * 3)
        else:
            signal = math.sin(phase) + .33 * math.sin(phase * 2) + .13 * math.sin(phase * 3)
        return signal * env * gain
    layer(at, duration, pan, wave_at)

chords = [
    (38, (53, 57, 60, 64)), (43, (53, 57, 59, 64)), (48, (52, 55, 59, 62)), (45, (55, 59, 61, 65)),
    (38, (53, 57, 60, 65)), (43, (53, 56, 59, 63)), (48, (52, 57, 59, 64)), (47, (54, 57, 60, 63)),
]
motifs = ((69, 72, 76, 74), (71, 74, 77, 76), (67, 71, 76, 74), (69, 73, 77, 79))
for bar in range(16):
    origin = bar * 4
    bass, chord = chords[bar % len(chords)]
    for offset, transpose in ((0, 0), (.75, 12), (1.5, 7), (2.25, 12), (3.25, 0), (3.75, 7)):
        synth(origin + offset, bass + transpose, .22, .22, "bass")
    for offset, gain in ((.5, .081), (1.73, .065), (2.5, .075), (3.47, .068)):
        for index, pitch in enumerate(chord):
            synth(origin + offset, pitch, .44, gain, "keys", (index - 1.5) / 3)
    if bar % 4 != 0:
        for index, pitch in enumerate(motifs[bar % len(motifs)]):
            position = origin + (.25, 1.0, 1.77, 2.65)[index]
            synth(position, pitch, .38, .105, "lead", .28)
            synth(position + .7, pitch, .32, .022, "lead", -.56)
    for hit in (0, 1.52, 2, 3.46):
        layer(origin + hit, .16, 0, lambda t: .30 * math.sin(2 * math.pi * (51*t + 1.1*(1-math.exp(-45*t)))) * math.exp(-22*t))
    for hit in (1, 3):
        layer(origin + hit, .10, -.17, lambda t: noise.uniform(-1, 1) * .14 * math.exp(-39*t))
    for hit in range(8):
        layer(origin + hit * .5 + (.03 if hit % 2 else 0), .047, .47,
              lambda t: noise.uniform(-1, 1) * .075 * math.exp(-85*t))

music_folder = OUT.parents[1] / "audio" / "music"
music_folder.mkdir(parents=True, exist_ok=True)
with tempfile.TemporaryDirectory() as tmp:
    source = Path(tmp) / "midnight-circuit.wav"
    with wave.open(str(source), "wb") as stream:
        stream.setparams((2, 2, RATE, 0, "NONE", "not compressed"))
        stream.writeframes(b"".join(
            struct.pack("<hh", round(30000 * math.tanh(a)), round(30000 * math.tanh(b)))
            for a, b in zip(left, right)))
    subprocess.run(["ffmpeg", "-nostdin", "-v", "error", "-y", "-i", str(source), "-c:a", "libvorbis",
                    "-q:a", "5", str(music_folder / "midnight-circuit.ogg")], check=True)

# Layered one-shots: exponentially damped modes, filtered transients and short room reflections.
EFFECT_DESIGN = {
    # duration, (onset, frequency, decay, level, sweep), noise level, noise decay
    "chip_select": (.095, [(0, 1420, 46, .37, 0), (0, 2310, 67, .16, 0)], .11, 89),
    "chip": (.113, [(0, 345, 39, .34, 0), (.012, 1250, 43, .27, -390)], .35, 69),
    "collision": (.14, [(0, 445, 28, .29, 0), (.021, 921, 35, .25, 0), (.045, 1350, 58, .19, 0)], .29, 75),
    "chip_remove": (.155, [(0, 960, 25, .20, -2900), (.055, 323, 37, .31, 0)], .37, 32),
    "bet_commit": (.19, [(0, 129, 17, .49, -190), (.018, 486, 23, .29, 680), (.038, 971, 45, .14, 0)], .17, 48),
    "wheel_drive": (.27, [(0, 105, 11, .25, 380), (.043, 175, 17, .24, 950), (.077, 645, 20, .15, 580)], .32, 20),
    "ball_tick": (.058, [(0, 693, 64, .34, 0), (.001, 1420, 87, .22, -480), (0, 238, 58, .20, 0)], .19, 118),
    "wheel_result": (.18, [(0, 142, 18, .52, -150), (0, 897, 37, .27, 0), (.023, 1490, 64, .18, 0)], .26, 45),
    "balance_tick": (.072, [(0, 403, 34, .21, 160), (.008, 840, 49, .23, 0)], .05, 75),
    "hover": (.047, [(0, 1180, 72, .19, -1600)], .09, 90),
    "press": (.075, [(0, 266, 36, .37, 100), (.006, 815, 62, .19, 0)], .11, 82),
    "window_open": (.18, [(0, 259, 17, .28, 950), (.038, 525, 26, .19, 1200)], .18, 36),
    "window_close": (.16, [(0, 489, 18, .22, -1500), (.033, 244, 27, .26, -580)], .15, 42),
    "error": (.18, [(0, 217, 20, .31, -60), (0, 279, 22, .20, 0), (.069, 170, 34, .22, 0)], .08, 44),
    "loss": (.32, [(0, 247, 10, .25, -90), (.10, 185, 15, .23, -90)], .07, 27),
    "victory": (.60, [(0, 392, 12, .22, 0), (.09, 493.88, 11, .20, 0), (.18, 587.33, 10, .20, 0),
                      (.25, 783.99, 10, .19, 0), (.25, 987.77, 11, .15, 0), (.29, 1655, 35, .19, 0),
                      (.34, 2010, 43, .15, 0)], .10, 32),
}
for name, (duration, modes, grit, decay) in EFFECT_DESIGN.items():
    rng = random.Random("casino-" + name)
    samples = []
    filtered = 0.0
    for i in range(round(duration * RATE)):
        t = i / RATE
        body = 0.0
        for onset, frequency, damping, level, sweep in modes:
            age = t - onset
            if age >= 0:
                phase = 2 * math.pi * (frequency * age + sweep * age * age * .5)
                body += min(1, age / .002) * math.exp(-damping * age) * level * (
                    .83 * math.sin(phase) + .17 * math.sin(phase + .35 * math.sin(phase * 2)))
        raw = rng.uniform(-1, 1)
        filtered += .23 * (raw - filtered)
        body += (raw - filtered * .72) * grit * math.exp(-decay * t) * min(1, t / .002)
        room = samples[i - 299] * .13 if i >= 299 else 0.0
        samples.append((body + room) * min(1, (duration - t) / .018))
    with wave.open(str(OUT / (name + ".wav")), "wb") as effect:
        effect.setparams((1, 2, RATE, 0, "NONE", "not compressed"))
        effect.writeframes(b"".join(struct.pack("<h", round(28500 * math.tanh(sample))) for sample in samples))
