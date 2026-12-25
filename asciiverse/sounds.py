"""Makes the four sounds that replace upstream's (PATCHES.md): two menu clicks,
a refusal and the player's death. CC0, like upstream's own.

    python3 asciiverse/sounds.py src/main/resources/decklike/assets/audio/misc
"""
import math
import struct
import sys
import wave

RATE = 48000


def tone(start, end, seconds, loud, harmonics=(1, 0.3, 0.1)):
    """A plucked note that glides from one pitch to another."""
    samples, phase = [], 0.0
    for i in range(int(RATE * seconds)):
        t = i / (RATE * seconds)
        phase += 2 * math.pi * start * (end / start) ** t / RATE
        shape = min(1, i / (RATE * 0.003)) * math.exp(-5 * t) * min(1, (1 - t) * 10)
        samples.append(loud * shape * sum(
            h * math.sin((n + 1) * phase) for n, h in enumerate(harmonics)))
    return samples


def save(name, samples):
    with wave.open(f"{sys.argv[1]}/{name}.wav", "wb") as f:
        f.setparams((2, 2, RATE, 0, "NONE", ""))
        f.writeframes(b"".join(struct.pack(
            "<hh", *[int(32767 * max(-1, min(1, s)))] * 2) for s in samples))


save("menu_navigate", tone(620, 560, 0.05, 0.22))
save("menu_enter", tone(520, 540, 0.05, 0.25) + tone(780, 790, 0.09, 0.25))
save("invalid2", tone(210, 190, 0.08, 0.3, (1, 0, 0.4)) + tone(170, 150, 0.12, 0.3, (1, 0, 0.4)))
save("player_death", tone(330, 300, 0.16, 0.35, (1, 0.5, 0.3))
     + tone(247, 220, 0.18, 0.35, (1, 0.5, 0.3)) + tone(165, 70, 0.6, 0.4, (1, 0.5, 0.3)))
