"""Genera la firma sonora de la ficha con resonancias metálicas."""
from pathlib import Path
import math
import struct
import wave

RATE = 22050
DURATION = 1.05
OUT = Path(__file__).resolve().parents[1] / "assets/casino/audio/brand_reveal.wav"
tones = ((0, 147, .48, 14), (0, 671, .16, 34), (.08, 440, .25, 5),
         (.19, 554.37, .25, 5), (.31, 659.26, .30, 4), (.43, 880, .24, 3),
         (.44, 1108.73, .12, 3), (.46, 1865, .09, 12))
samples = bytearray()
for i in range(round(RATE * DURATION)):
    t = i / RATE
    value = 0.0
    for onset, hz, gain, decay in tones:
        age = t - onset
        if age < 0:
            continue
        phase = math.tau * hz * age
        value += gain * min(1, age / .008) * math.exp(-decay * age) * (
            math.sin(phase) + .17 * math.sin(phase * 2.01))
    samples.extend(struct.pack("<h", round(28000 * math.tanh(value) * min(1, (DURATION - t) / .09))))
with wave.open(str(OUT), "wb") as effect:
    effect.setparams((1, 2, RATE, 0, "NONE", "not compressed"))
    effect.writeframes(samples)
