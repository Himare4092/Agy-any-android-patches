"""Build the Morphe DEX extension with JDK 21 and Android SDK 36."""
import hashlib
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import urllib.request
import zipfile

ROOT = Path(__file__).resolve().parents[1]
SDK = Path(os.environ.get("ANDROID_HOME") or os.environ["ANDROID_SDK_ROOT"])
ANDROID = SDK / "platforms/android-36/android.jar"
D8 = SDK / "build-tools/36.1.0" / ("d8.bat" if os.name == "nt" else "d8")
URL = "https://repo.maven.apache.org/maven2/com/github/mwiede/jsch/0.2.24/jsch-0.2.24.jar"
DIGEST = "a5a1780b951e7f0e746e95617ea73c082c495ae6179912196f00a28daea101fd"
output = ROOT / "patches/build/extensionResources/extensions/galaxy.mpe"
output.parent.mkdir(parents=True, exist_ok=True)
with tempfile.TemporaryDirectory() as tmp:
    work = Path(tmp)
    dependency = work / "jsch.jar"
    urllib.request.urlretrieve(URL, dependency)
    if hashlib.sha256(dependency.read_bytes()).hexdigest() != DIGEST:
        raise ValueError("Unexpected JSch checksum")
    classes = work / "classes"
    classes.mkdir()
    subprocess.run(["javac", "--release", "11", "-cp", os.pathsep.join(map(str, (ANDROID, dependency))),
                    "-d", str(classes), *map(str, (ROOT / "extension/src").rglob("*.java"))], check=True)
    jar = work / "runtime.jar"
    with zipfile.ZipFile(jar, "w") as combined, zipfile.ZipFile(dependency) as original:
        for name in original.namelist():
            if name.endswith(".class") and not name.startswith("META-INF/") and name != "module-info.class":
                combined.writestr(name, original.read(name))
        for file in classes.rglob("*.class"):
            combined.write(file, file.relative_to(classes))
    subprocess.run([str(D8), "--lib", str(ANDROID), "--min-api", "36", "--output", str(work), str(jar)], check=True)
    shutil.copyfile(work / "classes.dex", output)


