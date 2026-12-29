"""Joins the test's server through the menu, with the mouse, in versions that can't be told to at the start."""
import subprocess
import time


def join(window):
    time.sleep(3)  # The loading screen fades out first.
    # Back to the first menu, if an earlier try got stuck on the way.
    subprocess.run(["xdotool", "key", "--delay", "300", "Escape", "Escape"])
    (x, y, width, height), _ = window
    # The menus are drawn at twice their size, in points from the window's corner.
    middle, down = width // 4, height // 2
    for what, at in (("Multiplayer", down // 4 + 48 + 34), ("Direct Connect", down - 52 + 10), ("Join Server", down // 4 + 96 + 12 + 10)):
        subprocess.run(["xdotool", "mousemove", str(x + middle * 2), str(y + at * 2), "sleep", "0.2", "mousedown", "1", "sleep", "0.1", "mouseup", "1"])
        time.sleep(1)
    print("     clicked through the menu to the server", flush=True)
