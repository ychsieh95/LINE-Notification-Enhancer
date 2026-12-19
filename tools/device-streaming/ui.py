#!/usr/bin/env python3
"""Drives a connected device step by step and saves ordered screenshots for the user guide.

Run through ui.sh. Commands are chained in one call so each round trip to the remote device is short:

  ui.sh -s SERIAL --locale en-US texts                         # list on-screen text with tap points
  ui.sh -s SERIAL --locale en-US tap 'Notification access' shot 01-notification-access/03-app-list

Commands:
  texts                 print visible text and content descriptions with their centers
  tap REGEX             tap the first node whose text or description matches (exact match preferred)
  tapn REGEX N          tap the Nth match (1-based)
  tapxy X Y             tap a point
  scrollto REGEX        swipe up until a node matches (at most 8 swipes)
  swipeup | swipedown   one swipe
  back | home           key events
  start ARGS...;        am start with ARGS up to a lone ';'
  wait SECONDS          sleep
  shot FLOW/NN-NAME     save LOCALE/FLOW/NN-NAME.png and .xml under the device directory

Every action that changes the screen is appended to LOCALE/actions.log with the coordinates it used,
as a record of the path. Do not replay those coordinates in another language: wrapped labels move rows,
so drive each language by its own on-screen text instead.
"""
import os
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from datetime import datetime, timezone

ADB = os.environ['DS_ADB']
SERIAL = os.environ['DS_SERIAL']
OUTPUT = os.environ['DS_OUTPUT']
PAUSE = float(os.environ.get('DS_PAUSE', '1.5'))


def adb(*args, binary=False, check=True):
    result = subprocess.run([ADB, '-s', SERIAL, *args], capture_output=True)
    if check and result.returncode != 0:
        sys.exit(f'adb {" ".join(args)} failed: {result.stderr.decode(errors="replace").strip()}')
    return result.stdout if binary else result.stdout.decode(errors='replace').replace('\r', '')


def prop(name):
    return adb('shell', 'getprop', name).strip()


def slug(value):
    return re.sub(r'^-+|-+$', '', re.sub(r'[^a-z0-9.]+', '-', value.lower()))


def device_dir():
    return os.path.join(OUTPUT, slug(prop('ro.product.manufacturer')), slug(prop('ro.product.model')),
                        f'android-{prop("ro.build.version.release")}-api-{prop("ro.build.version.sdk")}')


def dump():
    for _ in range(3):
        out = adb('exec-out', 'uiautomator', 'dump', '/dev/tty', check=False)
        start, end = out.find('<?xml'), out.rfind('</hierarchy>')
        if start >= 0 and end > start:
            return out[start:end + len('</hierarchy>')]
        time.sleep(1)
    sys.exit('UI Automator dump failed')


def nodes(xml):
    width, height = screen_size()
    for node in ET.fromstring(xml).iter('node'):
        x1, y1, x2, y2 = map(int, re.findall(r'-?\d+', node.get('bounds', '[0,0][0,0]')))
        if x2 <= x1 or y2 <= y1 or x2 <= 0 or y2 <= 0 or x1 >= width or y1 >= height:
            continue
        label = (node.get('text') or '').strip()
        desc = (node.get('content-desc') or '').strip()
        yield node, label, desc, ((x1 + x2) // 2, (y1 + y2) // 2)


_size = None


def screen_size():
    global _size
    if _size is None:
        match = re.findall(r'(\d+)x(\d+)', adb('shell', 'wm', 'size'))
        _size = tuple(map(int, match[-1])) if match else (1080, 2400)
    return _size


def find(regex, nth=1):
    pattern = re.compile(regex, re.I)
    exact, partial = [], []
    for node, label, desc, center in nodes(dump()):
        for value in (label, desc):
            if value and pattern.fullmatch(value):
                exact.append(center); break
            if value and pattern.search(value):
                partial.append(center); break
    matches = exact + [c for c in partial if c not in exact]
    return matches[nth - 1] if len(matches) >= nth else None


class Session:
    def __init__(self, locale):
        self.locale = locale
        self.base = device_dir()
        self.root = os.path.join(self.base, locale)
        os.makedirs(self.root, exist_ok=True)
        self.log_path = os.path.join(self.root, 'actions.log')

    def record(self, line):
        with open(self.log_path, 'a', encoding='utf-8') as log:
            log.write(line + '\n')

    def tapxy(self, x, y, note=''):
        adb('shell', 'input', 'tap', str(x), str(y))
        self.record(f'tapxy {x} {y}' + (f'  # {note}' if note else ''))
        time.sleep(PAUSE)
        print(f'tapped {note or ""} at {x},{y}')

    def swipe(self, direction):
        w, h = screen_size()
        y1, y2 = (int(h * 0.75), int(h * 0.3)) if direction == 'up' else (int(h * 0.3), int(h * 0.75))
        adb('shell', 'input', 'swipe', str(w // 2), str(y1), str(w // 2), str(y2), '400')
        self.record(f'swipe{direction}')
        time.sleep(PAUSE)

    def key(self, name):
        adb('shell', 'input', 'keyevent', name)
        self.record(name.replace('KEYCODE_', '').lower())
        time.sleep(PAUSE)

    def start(self, args):
        out = adb('shell', 'am', 'start', '-W', *args, check=False)
        if re.search(r'Error|Exception|unable to resolve|not exported|Permission Denial', out, re.I):
            sys.exit(f'am start failed: {out.strip()}')
        self.record('start ' + ' '.join(args) + ' ;')
        time.sleep(PAUSE)
        print('started', ' '.join(args))

    def shot(self, name):
        path = os.path.join(self.root, name + '.png')
        os.makedirs(os.path.dirname(path), exist_ok=True)
        data = adb('exec-out', 'screencap', '-p', binary=True)
        if not data.startswith(b'\x89PNG\r\n\x1a\n'):
            sys.exit(f'screencap did not return a PNG for {name} (the screen may be protected)')
        with open(path, 'wb') as image:
            image.write(data)
        with open(path[:-4] + '.xml', 'w', encoding='utf-8') as hierarchy:
            hierarchy.write(dump())
        activity = ''
        for line in adb('shell', 'dumpsys', 'activity', 'activities', check=False).splitlines():
            if 'ResumedActivity' in line:
                found = re.search(r'[\w.]+/[\w.$]+', line)
                if found:
                    activity = found.group(0); break
        index = os.path.join(self.root, 'index.tsv')
        if not os.path.exists(index):
            with open(index, 'w', encoding='utf-8') as tsv:
                tsv.write('file\tforeground_activity\tbuild_fingerprint\tcaptured_at\n')
        with open(index, 'a', encoding='utf-8') as tsv:
            tsv.write(f'{name}.png\t{activity or "unknown"}\t{prop("ro.build.fingerprint")}\t'
                      f'{datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")}\n')
        self.record(f'shot {name}')
        print(f'shot {self.locale}/{name}.png ({activity or "unknown"})')

    def texts(self):
        seen = set()
        for node, label, desc, (x, y) in nodes(dump()):
            if not label and not desc:
                continue
            flags = ''.join(f for f, attr in (('C', 'clickable'), ('✓', 'checked')) if node.get(attr) == 'true')
            if node.get('checkable') == 'true' and node.get('checked') != 'true':
                flags += '○'
            item = f'{x:4d},{y:4d} {flags:3s} {label}' + (f' ⟨{desc}⟩' if desc and desc != label else '')
            if item not in seen:
                seen.add(item); print(item)



def main(argv):
    locale = os.environ.get('DS_LOCALE', 'en-US')
    session = Session(locale)
    i = 0
    while i < len(argv):
        cmd = argv[i]; i += 1
        if cmd == 'texts': session.texts()
        elif cmd in ('tap', 'tapn'):
            regex = argv[i]; i += 1
            nth = 1
            if cmd == 'tapn': nth = int(argv[i]); i += 1
            center = find(regex, nth)
            if not center:
                print(f'NOT FOUND: /{regex}/ — on screen now:'); session.texts(); sys.exit(3)
            session.tapxy(*center, note=regex)
        elif cmd == 'tapxy': session.tapxy(int(argv[i]), int(argv[i + 1])); i += 2
        elif cmd == 'scrollto':
            regex = argv[i]; i += 1
            for _ in range(9):
                if find(regex): print(f'visible: /{regex}/'); break
                session.swipe('up')
            else:
                print(f'NOT FOUND after scrolling: /{regex}/'); session.texts(); sys.exit(3)
        elif cmd in ('swipeup', 'swipedown'): session.swipe(cmd[5:])
        elif cmd in ('back', 'home'): session.key('KEYCODE_' + cmd.upper())
        elif cmd == 'start':
            end = argv.index(';', i); session.start(argv[i:end]); i = end + 1
        elif cmd == 'wait': time.sleep(float(argv[i])); i += 1
        elif cmd == 'shot': session.shot(argv[i]); i += 1
        else: sys.exit(f'unknown command: {cmd}')


if __name__ == '__main__':
    main(sys.argv[1:])
