import os, sys
from pathlib import Path
from zipfile import ZipFile
root = None
def prepare(base, archive):
    global root
    root = Path(base) / "marketlab"
    root.mkdir(parents=True, exist_ok=True)
    with ZipFile(archive) as z:
        z.extractall(root)
    (root / "data").mkdir(exist_ok=True)
    holdings = root / "data" / "holdings.json"
    if not holdings.exists():
        holdings.write_text('{"stocks":[],"mutual_funds":[]}', encoding="utf-8")
    sys.path.insert(0, str(root / "backend"))
    os.chdir(root)
def serve():
    import uvicorn
    import main
    uvicorn.run(main.app, host="127.0.0.1", port=8080, loop="asyncio", http="h11", ws="none", log_config=None)
