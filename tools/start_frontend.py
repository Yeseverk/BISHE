from pathlib import Path
import os
import subprocess

root = Path(__file__).resolve().parents[1]
frontend = root / "frontend"
log = root / "frontend.log"
cmd = os.environ.get("COMSPEC", "cmd.exe")
with log.open("w", encoding="utf-8") as output:
    process = subprocess.Popen([cmd, "/c", "npm", "run", "dev"], cwd=frontend, stdout=output, stderr=subprocess.STDOUT)
print(f"frontend pid={process.pid}")
print("url=http://127.0.0.1:5200")
