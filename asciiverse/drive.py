"""Plays Decklike for the preview: types into a tmux pane and reads it back.

    python3 -I drive.py SOCKET PANE      (record-preview.sh does this)
"""
import collections
import re
import subprocess
import sys
import time

SOCKET, PANE = sys.argv[1:]
START = time.time()
KEYS = {"7": (-1, -1), "8": (0, -1), "9": (1, -1), "4": (-1, 0), "6": (1, 0),
        "1": (-1, 1), "2": (0, 1), "3": (1, 1)}
SUITS = " ♥♠♣♦"


def tmux(*args):
    return subprocess.run(["tmux", "-L", SOCKET, *args], capture_output=True, text=True).stdout


def key(name, pause=0.4):
    tmux("send-keys", "-t", PANE, name)
    time.sleep(pause)


def screen():
    return tmux("capture-pane", "-p", "-t", PANE).split("\n")


def cards(rows):
    side = "\n".join(row[41:79] for row in rows)
    own = re.search(r"==CARDS==(.*?)==DISCARD==", side, re.S)
    found = re.findall(r"(\d+)([♥♠♣♦])", own[1]) if own else []
    return [(int(pip), SUITS.find(suit)) for pip, suit in found]


def path(start, goal, closed):
    queue, came = collections.deque([start]), {start: None}
    while queue:
        at = queue.popleft()
        if at == goal:
            break
        for k, (dx, dy) in KEYS.items():
            to = (at[0] + dx, at[1] + dy)
            if to not in came and to not in closed and 0 <= to[0] < 40 and 1 <= to[1] < 16:
                came[to] = (at, k)
                queue.append(to)
    step = None
    at = goal
    while came.get(at):
        at, step = came[at]
    return step


time.sleep(1.5)
key("Enter", 1)
key("Down", 0.5)
for _ in range(3):              # the other classes, and back to one
    key("Enter", 0.6)
key("Up", 0.4)
key("Enter", 1.5)
looked, step_first = False, False
stairs = {}                     # by layer: the player hides them
while time.time() - START < 48:
    rows = screen()
    text, last = "\n".join(rows), rows[23]
    if "Exit and try" in last or "LAYER" not in rows[0]:
        time.sleep(1.5)
        break
    if "sacrifice" in last:
        need = int(re.search(r"`(\d+)` pips", last)[1])
        total, chosen = 0, []
        for pip, suit in sorted(cards(rows)):
            if total < need:
                total += pip
                chosen.append(f"{pip}{' hscd'[suit]}")
        if total >= need and len(cards(rows)) - len(chosen) > 5:
            for card in " ".join(chosen):
                key("Space" if card == " " else card, 0.12)
            key("Enter", 1)
        else:
            key("Escape", 0.4)
        continue
    me = up = treasure = None
    closed, foes = set(), {}
    for y in range(1, 16):
        for x, c in enumerate(rows[y][1:41]):
            if c == "#":
                closed.add((x, y))
            elif c == "@":
                me = (x, y)
            elif c == "<":
                up = (x, y)
            elif c == "~":
                treasure = (x, y)
            elif c not in " Ω":
                foes[x, y] = c
    layer = re.search(r"LAYER (\d+)", rows[0])[1]
    up = stairs.setdefault(layer, up) if up else stairs.get(layer)
    if me is None:
        key("5")
        continue
    if not looked and foes:
        looked = True
        key("l", 1.2)
        key("Up", 1.0)
        key("Up", 1.0)
        key("Escape", 0.8)
        continue
    near = min([max(abs(x - me[0]), abs(y - me[1])) for x, y in foes] or [99])
    usable = [(pip, suit) for pip, suit in cards(rows) if suit >= near]
    if usable and near <= 2 and not step_first:
        key("f", 0.5)
        if "Pick a card" not in screen()[23] and "reach" not in screen()[23]:
            key("Enter", 0.5)
        if "Pick a card" in screen()[23]:
            pip, suit = max(usable, key=lambda card: (card[0], -card[1]))
            for c in f"{pip}{' hscd'[suit]}":
                key(c, 0.2)
            key("Enter", 0.6)
        step_first = "Attacked" not in screen()[23]
        continue
    step_first = False
    if me == up:
        key("<", 1.2)
        continue
    step = path(me, treasure or up or me, closed | set(foes))
    key(step or "5", 0.13)
time.sleep(0.5)
