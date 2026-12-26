"""Print GitHub Release Markdown for the two final Powered Smelting assets."""
import argparse
import hashlib
from pathlib import Path
import sys


ROOT = Path(__file__).resolve().parents[1]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("changes", nargs="+", help="One change per argument")
    args = parser.parse_args()
    if any(not item.strip() or len(item.splitlines()) != 1 for item in args.changes):
        parser.error("Each change must be a non-empty single line")

    properties = {}
    for line in (ROOT / "gradle.properties").read_text(encoding="utf-8").splitlines():
        key, sep, value = line.partition("=")
        if sep:
            properties[key.strip()] = value.strip()
    version = properties["mod_version"]
    prefix = f"{properties['mod_id']}-{properties['minecraft_version']}-{version}"
    folder = ROOT / "build" / f"release-{version}"
    sums = []
    for suffix in (".jar", "-source.zip"):
        path = folder / (prefix + suffix)
        if not path.is_file() or not path.stat().st_size:
            parser.error(f"Missing or empty release asset: {path}")
        digest = hashlib.sha256(path.read_bytes()).hexdigest()
        sums.append(f"{digest}  {path.name}")

    sys.stdout.reconfigure(encoding="utf-8")
    print("## 更新内容\n")
    for item in args.changes:
        print(f"- {item.strip()}")
    print("\n## SHA256SUMS\n\n```text")
    print(*sums, sep="\n")
    print("```")


if __name__ == "__main__":
    main()
