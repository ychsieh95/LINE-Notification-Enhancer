#!/usr/bin/env python3
"""Write the GitHub release description for a version to standard output.

Uses docs/release-notes/VERSION.md if it exists, or the version's entries in the bilingual app history.
"""
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
HISTORY = ROOT / 'docs/update-history/app'
NOTES = ROOT / 'docs/release-notes'


def changes(language, version):
    text = (HISTORY / f'README.{language}.md').read_text(encoding='utf-8')
    match = re.search(rf'^## {re.escape(version)} \(\d{{4}}-\d{{2}}-\d{{2}}\)\n(.*?)(?=^## |\Z)', text, re.M | re.S)
    if not match or not match.group(1).strip():
        sys.exit(f'No released entries for {version} in the {language} app history')
    return match.group(1).strip()


def main():
    if len(sys.argv) != 2:
        sys.exit('Usage: python3 tools/release-notes.py VERSION')
    version = sys.argv[1]
    custom = NOTES / f'{version}.md'
    if custom.is_file():
        body = custom.read_text(encoding='utf-8').strip()
    else:
        body = (f"## What's changed\n\n{changes('en-US', version)}\n\n"
                f"## 更新內容\n\n{changes('zh-TW', version)}")
    install = (NOTES / 'install.md').read_text(encoding='utf-8').strip()
    print(f'{body}\n\n{install}')


if __name__ == '__main__':
    main()
