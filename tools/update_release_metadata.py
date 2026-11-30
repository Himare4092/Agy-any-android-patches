"""Update gradle.properties and patches-bundle.json during semantic-release."""
import datetime
import json
from pathlib import Path
import re
import sys

ROOT = Path(__file__).resolve().parents[1]
REPO = "Himare4092/Agy-any-android-patches"


def extract_latest_notes(changelog_path: Path, version: str) -> str:
    if not changelog_path.exists():
        return f"Release v{version}"
    text = changelog_path.read_text(encoding="utf-8")
    # Split on top-level/second-level release headings produced by @semantic-release/changelog.
    sections = re.split(r"(?m)^(?=#{1,2}\s+\[?\d+\.\d+\.\d+)", text)
    for sec in sections:
        sec = sec.strip()
        if sec and version in sec.splitlines()[0]:
            return sec
    return sections[0].strip() if sections and sections[0].strip() else f"Release v{version}"


def main() -> None:
    if len(sys.argv) < 2:
        raise SystemExit("Usage: update_release_metadata.py <version>")
    version = sys.argv[1].strip()
    (ROOT / "gradle.properties").write_text(f"version={version}\n", encoding="utf-8")

    bundle_path = ROOT / "patches-bundle.json"
    bundle = json.loads(bundle_path.read_text(encoding="utf-8"))
    bundle["version"] = version
    bundle["created_at"] = datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%S")
    bundle["description"] = extract_latest_notes(ROOT / "CHANGELOG.md", version)
    bundle["download_url"] = (
        f"https://github.com/{REPO}/releases/download/v{version}/patches-{version}.mpp"
    )
    bundle_path.write_text(json.dumps(bundle, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
