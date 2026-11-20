"""Launch Honcho in its own session and wait for graceful shutdown."""

import argparse
import os
import signal
import subprocess
import time
from pathlib import Path

PID_FILE = Path("logs/honcho.pid")


def start_services() -> None:
    if PID_FILE.exists():
        raise SystemExit("Run make down before starting again")
    with Path("logs/honcho.out").open("w") as output:
        process = subprocess.Popen(
            [".venv/bin/honcho", "start"],
            stdin=subprocess.DEVNULL,
            stdout=output,
            stderr=subprocess.STDOUT,
            start_new_session=True,
        )
    PID_FILE.write_text(str(process.pid))


def stop_services() -> None:
    if not PID_FILE.exists():
        return
    process_id = int(PID_FILE.read_text())
    try:
        os.kill(process_id, signal.SIGTERM)
        for _ in range(100):
            time.sleep(0.1)
            os.kill(process_id, 0)
    except ProcessLookupError:
        PID_FILE.unlink()
        return
    raise SystemExit("Honcho has not exited; inspect logs/honcho.out")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("action", choices=["start", "stop"])
    arguments = parser.parse_args()
    if arguments.action == "start":
        start_services()
    else:
        stop_services()
