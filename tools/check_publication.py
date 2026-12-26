"""Check the Git publication boundary, including already tracked files.

Run before committing or pushing: python -I tools/check_publication.py
This checks file selection, not third-party license compliance.
"""
from pathlib import Path
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[1]


def ignored(paths):
    result = subprocess.run(
        ['git', 'check-ignore', '--no-index', '--stdin', '-z'],
        input=('\0'.join(paths) + '\0').encode('utf-8'), capture_output=True, cwd=ROOT,
    )
    if result.returncode not in (0, 1):
        raise RuntimeError(result.stderr.decode('utf-8', errors='replace'))
    return set(filter(None, result.stdout.decode('utf-8').split('\0')))


def main():
    allowed = {
        'README.md', 'README.en.md', 'SOURCE.md', 'LICENSE', 'NOTICE', 'build.gradle',
        'gradle/wrapper/gradle-wrapper.jar',
        'src/main/java/io/github/xiaolinwqiang/createpoweredsmelting/Example.java',
        'src/main/resources/assets/createpoweredsmelting/example.json',
        'src/main/resources/assets/createpoweredsmelting/示例.json',
        'models/casting_table.bbmodel', 'models/preview_casting_table.png',
        'tools/check_publication.py',
    }
    blocked = {
        'local-only/models/powered_crucible.bbmodel', 'local-only/第三方.java',
        'local-only/git-backups/history.bundle', 'opensource/src/Example.java',
        'dependencies/create/src/Example.java', 'libs/create.jar',
        'build/moddev/artifacts/minecraft-sources.jar', '.gradle/cache.bin',
        'run/saves/world/level.dat', '.eclipse/configurations/Client.launch',
        '.vscode/launch.json', '.idea/workspace.xml', '.env',
        'models/powered_crucible.bbmodel', 'models/powered_crucible_icon.bbmodel',
        'models/review-0.1.1/verification.json',
        'tools/__pycache__/nbt.cpython-313.pyc', 'tools/dependency.jar',
    }
    if ignored(sorted(allowed | blocked)) != blocked:
        print('FAIL: Git ignore rules do not match the publication boundary')
        return 1
    tracked = subprocess.check_output(
        ['git', 'ls-files', '-z'], cwd=ROOT,
    ).decode('utf-8').rstrip('\0').split('\0')
    assert tracked and all(tracked), 'No tracked files were checked'
    forbidden = ignored(tracked)
    if forbidden:
        print('FAIL: ignored material is still tracked:\n' + '\n'.join(sorted(forbidden)))
        return 1
    print(f'PASS: publication ignore cases and {len(tracked)} tracked files')
    return 0


if __name__ == '__main__':
    sys.exit(main())
