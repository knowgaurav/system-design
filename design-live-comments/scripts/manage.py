"""Start and stop the local application group and Docker-only infrastructure."""

import argparse
import os
import shutil
import signal
import subprocess
import time
import urllib.error
import urllib.request
from pathlib import Path

LOG_DIRECTORY = Path("logs")
PID_FILE = LOG_DIRECTORY / "honcho.pid"
HEALTH_PORTS = (8000, 8101, 8102, 8103, 8201, 8202)


def docker_command(*arguments: str) -> None:
    docker = shutil.which("docker") or "/Applications/Docker.app/Contents/Resources/bin/docker"
    if not Path(docker).is_file():
        raise RuntimeError("Docker Desktop/Engine with Compose must be installed and running")
    environment = dict(os.environ)
    environment["PATH"] = str(Path(docker).parent) + os.pathsep + environment.get("PATH", "")
    subprocess.run([docker, "compose", *arguments], env=environment, check=True, timeout=120)


def stop_applications() -> None:
    if not PID_FILE.exists():
        return
    process_id = int(PID_FILE.read_text())
    command = subprocess.run(
        ["ps", "-p", str(process_id), "-o", "args="], capture_output=True, text=True, check=False
    )
    if "honcho" in command.stdout:
        try:
            os.killpg(process_id, signal.SIGTERM)
        except ProcessLookupError:
            pass
        for _ in range(50):
            if subprocess.run(
                ["ps", "-p", str(process_id)], capture_output=True, check=False
            ).returncode:
                break
            time.sleep(0.1)
        else:
            try:
                os.killpg(process_id, signal.SIGKILL)
            except ProcessLookupError:
                pass
    PID_FILE.unlink(missing_ok=True)


def wait_healthy() -> None:
    deadline = time.monotonic() + 30
    pending = set(HEALTH_PORTS)
    while pending and time.monotonic() < deadline:
        for port in tuple(pending):
            try:
                with urllib.request.urlopen(
                    f"http://127.0.0.1:{port}/health", timeout=0.5
                ) as response:
                    if response.status == 200:
                        pending.remove(port)
            except (urllib.error.URLError, TimeoutError):
                pass
        time.sleep(0.1)
    if pending:
        raise RuntimeError(f"Unhealthy ports: {sorted(pending)}; inspect logs/honcho.out")
    print("All six services healthy; Redis is running in Docker.")


def start_applications() -> None:
    if PID_FILE.exists():
        raise RuntimeError("Run make down before starting another application group")
    docker_command("up", "-d", "--wait")
    LOG_DIRECTORY.mkdir(exist_ok=True)
    for log_path in LOG_DIRECTORY.glob("*.jsonl"):
        log_path.unlink()
    with (LOG_DIRECTORY / "honcho.out").open("w") as output:
        process = subprocess.Popen(
            [".venv/bin/honcho", "start"],
            stdout=output,
            stderr=subprocess.STDOUT,
            start_new_session=True,
        )
    PID_FILE.write_text(str(process.pid))
    try:
        wait_healthy()
    except RuntimeError:
        stop_applications()
        docker_command("down")
        raise


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("action", choices=("up", "down", "infra", "health", "inspect-redis"))
    action = parser.parse_args().action
    if action == "up":
        start_applications()
    elif action == "down":
        stop_applications()
        docker_command("down")
    elif action == "infra":
        docker_command("up", "-d", "--wait")
    elif action == "inspect-redis":
        print("Redis Stream length:", flush=True)
        docker_command("exec", "-T", "redis", "redis-cli", "XLEN", "comments:ingest")
        print("Active regional Pub/Sub topics (empty after all viewers disconnect):", flush=True)
        docker_command("exec", "-T", "redis", "redis-cli", "PUBSUB", "CHANNELS", "comments:*")
        print("First retained event:", flush=True)
        docker_command(
            "exec", "-T", "redis", "redis-cli", "XRANGE", "comments:ingest", "-", "+", "COUNT", "1"
        )
    else:
        wait_healthy()


if __name__ == "__main__":
    main()
