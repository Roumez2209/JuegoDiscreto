"""Genera los efectos originales de SLOT como PCM mono de 16 bits."""
import math
import random
import struct
import wave
from pathlib import Path

RATE = 22050
OUT = Path(__file__).resolve().parents[1] / "assets/casino/audio"


def write(name, duration, signal):
    rng = random.Random(name)
    samples = bytearray()
    for index in range(round(duration * RATE)):
        t = index / RATE
        fade = min(1, t / .025, (duration - t) / .09)
        samples.extend(struct.pack("<h", round(29000 * math.tanh(signal(t, rng) * fade))))
    with wave.open(str(OUT / f"{name}.wav"), "wb") as file:
        file.setparams((1, 2, RATE, 0, "NONE", "not compressed"))
        file.writeframes(samples)


def sine(cycles):
    return math.sin(math.tau * cycles)


def run(t, rng):
    # Los trenes de impulsos de cada rodillo desaparecen al bloquearse.
    body = 0.0
    for teeth, stop, tone in ((28, 2.4, 84), (23, 3.55, 106), (19, 5.25, 133)):
        active = max(0, min(1, (stop - t) / .20))
        phase = (teeth * (t + .10 * (1 - math.exp(-5 * t)))) % 1
        body += active * (sine(tone * t + .28 * sine(9 * t)) * .20
                          + (.23 * sine((tone + 465) * t) + .31 * rng.uniform(-1, 1))
                          * math.exp(-phase * 9))
    startup = .77 * sine(82 * t - 62 * t * t) * math.exp(-10 * t)
    axle = .27 * sine(51 * t) * max(0, min(1, (5.25 - t) * 5))
    return body + startup + axle


def lock(t, rng):
    return (.73 * sine(119 * t - 76 * t * t) * math.exp(-22 * t)
            + .38 * sine(947 * t) * math.exp(-31 * t)
            + .43 * rng.uniform(-1, 1) * math.exp(-43 * t))


def suspense(t, rng):
    pulse = math.exp(-((t * 4.2 + 1.35 * t * t) % 1) * 8)
    return pulse * (.24 * sine(147 * t) + .15 * sine(294 * t + 45 * t * t)
                    + .16 * rng.uniform(-1, 1))


def fanfare(t, rng):
    melody = (72, 76, 79, 84, 81, 84, 88, 91, 88, 86, 84, 91, 96)
    value = .09 * rng.uniform(-1, 1) * math.exp(-9 * (t % .29)) * math.exp(-.7 * t)
    for i, pitch in enumerate(melody):
        age = t - i * .228
        if not 0 <= age < 1.22:
            continue
        hz = 440 * 2 ** ((pitch - 69) / 12)
        value += min(1, age / .012) * math.exp(-age * (2.7 if i >= 10 else 6.7)) * (
            .34 * sine(hz * age) + .13 * sine(2 * hz * age) + .10 * sine(hz * age / 2)
        )
    if t < .85:
        value += .60 * sine(69 * t - 18 * t * t) * math.exp(-6 * t)
    return value


write("slot_motor", 5.48, run)
write("slot_lock", .26, lock)
write("slot_suspense", 1.74, suspense)
write("slot_jackpot", 4.15, fanfare)


def triumph(t, rng):
    # Llamada grave, respuesta de metales y acorde sostenido para el final.
    score = ((0, 48), (.16, 55), (.36, 60), (.58, 64), (.81, 67), (1.08, 72),
             (1.35, 76), (1.59, 79), (1.95, 77), (2.21, 76), (2.45, 74),
             (2.75, 72), (2.75, 84), (2.75, 79), (2.75, 64), (2.75, 48))
    value = .13 * rng.uniform(-1, 1) * math.exp(-14 * (t % .27)) * math.exp(-.65 * t)
    for onset, midi in score:
        age = t - onset
        if not 0 <= age < 1.8:
            continue
        hz = 440 * 2 ** ((midi - 69) / 12)
        env = min(1, age / .034) * math.exp(-age * (1.9 if onset >= 2.75 else 4.4))
        value += env * (.29 * sine(hz * age) + .12 * sine(2 * hz * age) + .07 * sine(3 * hz * age))
    return value


write("casino_triumph", 4.55, triumph)
