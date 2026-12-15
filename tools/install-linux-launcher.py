"""Instala el lanzador de Graph Syndicate en el menú de aplicaciones del usuario."""
import argparse
import os
from pathlib import Path
import shutil
from zipfile import ZipFile


def exec_argument(value):
    # Exec procesa primero los escapes del archivo y después los del comando.
    escaped = "".join("\\" + c if c in '\\"$`' else c for c in value)
    return '"' + escaped.replace("\\", "\\\\").replace("%", "%%") + '"'


root = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("jar", nargs="?", type=Path,
                    default=root / "lwjgl3/build/libs/GraphSyndicate-1.0.0.jar")
args = parser.parse_args()
jar = args.jar.resolve()
with ZipFile(jar) as archive:
    icon = archive.read("casino/brand/icon-256.png")

data = Path(os.environ.get("XDG_DATA_HOME") or Path.home() / ".local/share")
install = data / "graph-syndicate"
applications = data / "applications"
install.mkdir(parents=True, exist_ok=True)
applications.mkdir(parents=True, exist_ok=True)
installed_jar = install / "GraphSyndicate.jar"
if jar != installed_jar.resolve():
    shutil.copyfile(jar, installed_jar)
icon_path = install / "graph-syndicate-emblema.png"
icon_path.write_bytes(icon)

launcher = applications / "graph-syndicate.desktop"
launcher.write_text(
    "[Desktop Entry]\n"
    "Type=Application\n"
    "Name=Graph Syndicate\n"
    f"Exec=java -jar {exec_argument(str(installed_jar))}\n"
    f"Icon={str(icon_path).replace(chr(92), chr(92) * 2)}\n"
    "Terminal=false\n"
    "Categories=Game;\n"
    "StartupWMClass=Graph Syndicate\n",
    encoding="utf-8",
)
print(launcher)
