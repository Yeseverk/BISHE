from pathlib import Path
import os
import subprocess

root = Path(__file__).resolve().parents[1]
runner = root / "tools" / "run_backend.cmd"
cmd = os.environ.get("COMSPEC", "cmd.exe")
log = open(root / "backend.log", "ab", buffering=0)
process = subprocess.Popen([cmd, "/c", str(runner)], cwd=root, stdout=log, stderr=log)
print(f"backend pid={process.pid}")
print("url=http://127.0.0.1:8088")
