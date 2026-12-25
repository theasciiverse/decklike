"""Plays a short while of Decklike: a world with a typed seed, looking around, a
new window size, walking, saving, quitting, loading.

    python3 check.py PATH/TO/decklike [ANOTHER/decklike]

With two, the second loads what the first saved. Everything goes to a scratch
folder. Needs what play.py needs.
"""
import os
import pathlib
import sys
import tempfile
import time

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from play import WINDOWS, Play

UP, DOWN = "\x1b[A", "\x1b[B"
home = tempfile.mkdtemp()
env = {"HOME": home, "LOCALAPPDATA": home, "XDG_STATE_HOME": "" if WINDOWS else home}
state = pathlib.Path(home) / "decklike"
state.mkdir()
(state / "options.ini").write_text("[audio]\nmaster volume = 0\n")  # silent


def start(program):
    begin = time.time()
    game = Play([os.path.abspath(program)], cols=80, rows=24, env=env)
    game.wait(r"New Game", 60)
    print(f"ok: menu after {time.time() - begin:.1f} s")
    return game


def quit():
    if code := g.exit(15):
        g.fail(f"exit code {code}")
    time.sleep(0.5)
    if "Exception" in g.raw or "Error" in g.raw:
        g.fail("errors on the screen: " + g.raw[-900:])
    print("ok: quit", flush=True)


g = start(sys.argv[1])
for _ in range(3):
    g.send(DOWN)
g.send("\r")
g.wait(r"gitlab\.com/Absthistle/decklike")      # About
g.send(UP)
g.send(UP)
g.send("\r")                                    # Load, with nothing to load
g.send("\r")
g.send(UP)
g.send("\r")
if "New Game" in g.text():
    g.fail("not in the empty list")
g.send("\x1b", 1)
g.wait(r"New Game")
g.send(UP)
g.send("\r")
g.wait(r"Class \.+ Brawler")
g.send(DOWN)
g.send(DOWN)
g.send("\r")
g.send("77")
g.wait(r"Seed \.+ 77")
name = g.wait(r"New Game \.+ ([a-z ]+)")[1].strip()
g.send(UP)
g.send(UP)
g.send("\r")
g.wait(r"LAYER 0")
g.wait(r"@ Player")
g.wait(r"12 / 12 restorable")
g.send("l")
g.wait(r"\d cards")                             # somebody else's deck
g.send("\x1b", 1)
g.resize(100, 30)
if not any(len(line) > 90 for line in g.text().splitlines()):
    g.fail("the new size is not in use")
print("ok: size")
for step in "4646":
    g.send(step)
g.wait(r"LAYER 0")
before = [line[:40] for line in g.text().splitlines()[1:16]]
g.send("\x1b", 1)
g.wait(r"Save & Quit")
g.send(DOWN)
g.send(DOWN)
g.send("\r")
g.wait(r"New Game")
if not (state / "session" / name / "session.json").is_file():
    g.fail(f"no save for {name!r}")
print("ok: saved")
g.send("\x1b", 1)
quit()

g = start(sys.argv[-1])
g.resize(100, 30)
g.send(DOWN)
g.send("\r")
g.wait(name)
g.send("\r")
g.wait(r"@ Player")
if [line[:40] for line in g.text().splitlines()[1:16]] != before:
    g.fail("not the same map")
print("ok: loaded", flush=True)
g.send("\x1b", 1)
g.wait(r"Save & Quit")
g.send(DOWN)
g.send(DOWN)
g.send("\r")
g.wait(r"New Game")
g.send("\x1b", 1)
quit()
if (state / "decklike.log").exists():
    print((state / "decklike.log").read_text())
    g.fail("errors in decklike.log")
os._exit(0)
