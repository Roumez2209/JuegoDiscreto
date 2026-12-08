"""Build the original retro character and companion cues with Python's standard library."""
import math
from pathlib import Path
import struct
import wave

RATE = 22050
OUT = Path(__file__).resolve().parents[1] / "assets/casino/audio"

# Start, frequency, duration, signed sweep in Hz, tremolo frequency.
SCORES = {
    "profile_select": [(0, 420, .15, 85, 0), (.075, 680, .16, 60, 0)],
    "profile_confirm": [(0, 440, .19, 0, 0), (.07, 554, .20, 0, 0), (.14, 740, .28, 0, 0)],
    "profile_win": [(0, 392, .145, 0, 0), (.068, 523.25, .165, 0, 0),
                    (.14, 659.25, .195, 0, 0), (.218, 783.99, .215, 0, 0),
                    (.295, 1046.5, .365, 0, 0), (.295, 659.25, .29, 0, 0),
                    (.328, 1580, .10, -210, 18), (.392, 2093, .105, -240, 15)],
    "profile_loss": [(0, 293.66, .16, -22, 0), (.10, 196, .235, -34, 0)],
    "profile_react": [(0, 475, .17, 80, 0)],
    "cat_meow": [(0, 550, .32, -200, 9), (.035, 980, .22, -420, 7)],
    "cat_purr": [(0, 93, .58, -9, 26), (.04, 142, .49, -27, 28)],
    "cat_angry": [(0, 116, .29, -25, 23), (.02, 224, .16, -99, 13)],
    "cat_miau": [(0, 196, .30, 0, 0), (.11, 294, .27, 0, 0), (.22, 659, .28, -25, 0)],
    "cat_sleep": [(0, 330, .25, -105, 4), (.19, 235, .33, -40, 3)],
    "cat_wake": [(0, 290, .23, 175, 19), (.10, 410, .24, -195, 12)],
    "cat_laptop": [(0, 340, .06, -30, 0), (.08, 470, .07, -30, 0), (.17, 630, .17, 0, 0)],
    "cat_dumbbell": [(0, 140, .14, 85, 0), (.11, 550, .26, 240, 4)],
    "cat_chip": [(0, 1160, .065, -220, 0), (.055, 770, .14, -250, 0)],
    "cat_jump": [(0, 240, .23, 470, 0), (.19, 720, .11, -270, 0)],
    "cat_tap": [(0, 190, .09, -75, 0), (.10, 240, .08, -75, 0)],
    "cat_dance": [(i * .22, hz, .27, 0, 0) for i, hz in enumerate(
        (440, 554, 659, 740, 659, 554, 659, 880))],
    "tato_paw": [(0, 175, .16, 115, 26), (.075, 265, .14, -105, 19)],
    "tato_tail": [(0, 310, .12, 95, 10), (.13, 370, .15, -115, 10)],
    "tato_alert": [(0, 210, .13, 150, 31), (.17, 245, .14, 95, 26)],
    "tato_salute": [(0, 392, .17, 0, 0), (.10, 523, .20, 0, 0), (.21, 784, .24, -58, 7)],
    "tato_dance": [(i * .12, hz, .21, 0, 8) for i, hz in enumerate((330, 440, 494, 587, 494, 660, 587, 784))],
    "tato_jackpot": [(i * .13, hz, .25, 0, 4) for i, hz in enumerate((262, 392, 523, 659, 784, 1047, 1319))],
    "tato_comfort": [(0, 250, .29, -30, 12), (.24, 315, .29, -60, 8)],
}


def sample(time, event):
    onset, frequency, duration, sweep, tremolo = event
    age = time - onset
    if not 0 <= age < duration:
        return 0.0
    phase = math.tau * (frequency * age + sweep * age * age / (2 * duration))
    envelope = min(1, age / .01) * (1 - age / duration) ** 1.5
    pulse = .64 + .36 * math.cos(math.tau * tremolo * age)
    return .23 * envelope * pulse * (math.sin(phase) + .18 * math.sin(phase * 3))


def main():
    for name, score in SCORES.items():
        duration = max(start + length for start, _, length, _, _ in score)
        frames = bytearray()
        for index in range(math.ceil(duration * RATE)):
            value = sum(sample(index / RATE, event) for event in score)
            frames.extend(struct.pack("<h", round(32767 * math.tanh(value))))
        with wave.open(str(OUT / f"{name}.wav"), "wb") as sound:
            sound.setparams((1, 2, RATE, 0, "NONE", "not compressed"))
            sound.writeframes(frames)


if __name__ == "__main__":
    main()
