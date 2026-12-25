#!/usr/bin/env python3
"""A virtual Android TV, to try the launcher before it goes on the real one.

    tools/virtual_tv.py create         download Android TV 11 and create the TV (once; about 4 GB on disk)
    tools/virtual_tv.py start          turn it on, without a window, and wait until it is ready
    tools/virtual_tv.py install        build the launcher and install it
    tools/virtual_tv.py check          use it as a person would, and say what fails
    tools/virtual_tv.py shot out.png   save what is on its screen
    tools/virtual_tv.py stop           turn it off
    tools/virtual_tv.py delete         remove it and its Android TV image

Android 11 is what Fire OS 8 is built on. An empty app with the name of Amazon's home (launcher/fakeamazon) answers
the Home key, as Amazon's does on a Fire TV. Waking the television over HDMI, Amazon's Settings and the remote's TV
key can only be tried on the stick: see docs/updating.md.
"""
import base64
import http.server
import json
import os
import re
import shutil
import socket
import struct
import subprocess
import sys
import tempfile
import threading
import time
import urllib.request
from pathlib import Path

NAME = 'tvtest30'
IMAGE = 'system-images;android-30;android-tv;x86'
DEVICES = Path(os.environ.get('ANDROID_AVD_HOME', '~/.android/avd')).expanduser()
PORT = 5580
SERIAL = f'emulator-{PORT}'
APP = 'com.gathin.tvhome'
HOME_SERVICE = f'{APP}/{APP}.TvAccessibilityService'
LAUNCHER = Path(__file__).resolve().parent.parent / 'launcher'
APK = LAUNCHER / 'app/build/outputs/apk/virtualTv/app-virtualTv.apk'
FAKE_AMAZON = LAUNCHER / 'fakeamazon/build/outputs/apk/debug/fakeamazon-debug.apk'
PAGE_COLOUR = (0xC8, 0x32, 0x96)   # of the test page: nothing else on screen has it


# ---- The Android SDK and the TV ----

def first_dir(*candidates):
    for c in candidates:
        if c and Path(c).expanduser().is_dir():
            return Path(c).expanduser()
    return None


def sdk():
    """The Android SDK that holds the TV's image, or else the one to download it into."""
    candidates = [os.environ.get('VIRTUAL_TV_SDK'), os.environ.get('ANDROID_HOME'), '~/.local/share/android-sdk',
                  '~/Android/Sdk', '~/Library/Android/sdk']
    found = [Path(c).expanduser() for c in candidates if c and (Path(c).expanduser() / 'cmdline-tools').is_dir()]
    if not found:
        sys.exit('No Android SDK with its command-line tools: set VIRTUAL_TV_SDK to one.')
    return next((s for s in found if (s / IMAGE.replace(';', '/')).is_dir()), found[0])


def environment(android, *javas):
    """For the Android tools, which otherwise disagree on where the SDK and the virtual devices are."""
    java = os.environ.get('JAVA_HOME') or first_dir(*(f'/usr/lib/jvm/java-{v}-openjdk' for v in javas))
    return dict(os.environ, ANDROID_HOME=str(android), ANDROID_SDK_ROOT=str(android), ANDROID_AVD_HOME=str(DEVICES),
                **({'JAVA_HOME': str(java)} if java else {}))


def sdk_tool(name, *args):
    """sdkmanager or avdmanager."""
    tool = sorted(sdk().glob('cmdline-tools/*/bin/' + name))[-1]
    subprocess.run([tool, *args], env=environment(sdk(), 21, 17), check=True)


def adb(*args, check=True, binary=False, timeout=60):
    done = subprocess.run([sdk() / 'platform-tools/adb', '-s', SERIAL, *map(str, args)], timeout=timeout,
                          stdin=subprocess.DEVNULL, stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
    if check and done.returncode:
        sys.exit(f"adb {' '.join(map(str, args))}: {done.stdout.decode(errors='replace').strip()}")
    return done.stdout if binary else done.stdout.decode(errors='replace').strip()


def sh(command, **kw):
    return adb('shell', command, check=False, **kw)


def wait_for(condition, seconds):
    """True as soon as the condition holds, False when the time is over."""
    end = time.monotonic() + seconds
    while time.monotonic() < end:
        if condition():
            return True
        time.sleep(0.4)
    return bool(condition())


def create():
    DEVICES.mkdir(parents=True, exist_ok=True)
    sdk_tool('sdkmanager', 'platform-tools', 'emulator', IMAGE)
    sdk_tool('avdmanager', 'create', 'avd', '--name', NAME, '--package', IMAGE, '--device', 'tv_1080p', '--force')
    config = DEVICES / f'{NAME}.avd/config.ini'
    kept = [line for line in config.read_text().splitlines() if not re.match(r'hw\.ramSize|disk\.dataPartition\.size', line)]
    config.write_text('\n'.join([*kept, 'hw.ramSize=1536', 'disk.dataPartition.size=4G', '']))   # memory as on a small stick


def start():
    if sh('getprop sys.boot_completed') != '1':
        log = open(Path(tempfile.gettempdir()) / 'virtual-tv.log', 'w')
        subprocess.Popen([sdk() / 'emulator/emulator', '-avd', NAME, '-port', str(PORT), '-no-window', '-no-audio',
                          '-no-boot-anim', '-no-snapshot', '-gpu', 'swiftshader_indirect'],
                         env=environment(sdk()), stdin=subprocess.DEVNULL, stdout=log, stderr=log, start_new_session=True)
        if not wait_for(lambda: sh('getprop sys.boot_completed') == '1', 300):
            sys.exit(f'The virtual TV did not start: see {log.name}')
    # Android would ask on screen before installing an app that does not come from a store
    sh('settings put global package_verifier_enable 0; settings put global verifier_verify_adb_installs 0')
    print('The virtual TV is on.')


def stop():
    adb('emu', 'kill', check=False)
    print('The virtual TV is off.')


def delete():
    stop()
    sdk_tool('avdmanager', 'delete', 'avd', '--name', NAME)
    sdk_tool('sdkmanager', '--uninstall', IMAGE)


# ---- The launcher ----

def install():
    android = os.environ.get('ANDROID_HOME') or first_dir('~/Android/Sdk', '~/Library/Android/sdk') or sdk()
    subprocess.run(['./gradlew', ':app:assembleVirtualTv', ':fakeamazon:assembleDebug', '-q', '--console=plain'],
                   cwd=LAUNCHER, env=environment(android, 17, 21), check=True)
    adb('install', '-r', FAKE_AMAZON, timeout=180)
    adb('install', '-r', '-g', APK, timeout=180)
    for permission in ('ACCESS_FINE_LOCATION', 'WRITE_SECURE_SETTINGS', 'READ_LOGS'):
        sh(f'pm grant {APP} android.permission.{permission}')
    sh(f'settings put secure screensaver_components {APP}/.ClockDream; settings put secure screensaver_enabled 1')
    # The Home key goes to Amazon's stand-in, never straight to the launcher: the same as on a Fire TV
    sh('pm disable-user --user 0 com.google.android.tvlauncher')
    sh('cmd package set-home-activity com.amazon.tv.launcher/.ui.HomeActivity_vNext')
    home_service_on()
    sh(f'am start -n {APP}/.MainActivity')
    print('The launcher is on the virtual TV.')


def home_service_on():
    """On, off, on: a force stop marks the service as crashed until Android sees it leave the list."""
    on = f'settings put secure enabled_accessibility_services {HOME_SERVICE}; settings put secure accessibility_enabled 1'
    sh(f'{on}; sleep 1; settings delete secure enabled_accessibility_services; sleep 1; {on}')
    if not wait_for(service_runs, 15):
        sys.exit('The Home service does not start. Look at: adb logcat -b crash')
    time.sleep(1)   # the launcher notes that it is on, to put it back after a force stop


def keys(*names):
    for name in names:
        sh(f'input keyevent KEYCODE_{name}')
        time.sleep(0.3)


def front():
    return sh('dumpsys window | grep mCurrentFocus')


def in_front(activity):
    return f'{APP}/{APP}.{activity}}}' in front()


def pid(process=APP):
    return sh(f'pidof {process}')


def view_visible(view_id):
    return re.search(rf'\{{[0-9a-f]+ V[^\n]* app:id/{view_id}\b', sh(f'dumpsys activity {APP}/.MainActivity')) is not None


def focused_view():
    """The id of the view that has the remote's focus."""
    views = re.findall(r'\{[0-9a-f]+ \S+ \.F\S* [^\n]*?app:id/(\w+)', sh(f'dumpsys activity {APP}/.MainActivity'))
    return views[-1] if views else ''


def service_runs():
    return 'Service[label=Home' in sh('dumpsys accessibility | grep "Bound services"')


def memory_mb():
    match = re.search(r'TOTAL(?: PSS)?:\s+(\d+)', sh(f'dumpsys meminfo {APP}'))
    return int(match[1]) / 1024 if match else 0


def screen_centre():
    """The colour in the middle of the screen. Android 11's raw screenshot: a 16-byte header, then 4 bytes per pixel."""
    raw = adb('exec-out', 'screencap', binary=True)
    width, height = struct.unpack('<II', raw[:8])
    at = 16 + 4 * (height // 2 * width + width // 2)
    return tuple(raw[at:at + 3])


def page_on_screen():
    return all(abs(a - b) < 12 for a, b in zip(screen_centre(), PAGE_COLOUR))


def serve_page():
    """Serves the test page and lets the virtual TV reach it as its own 127.0.0.1:3001."""
    class Page(http.server.BaseHTTPRequestHandler):
        def do_GET(self):
            self.send_response(200)
            self.send_header('Content-Type', 'text/html')
            self.end_headers()
            self.wfile.write(b'<body style="background:#%02x%02x%02x">' % PAGE_COLOUR)

        def log_message(self, *args):
            pass
    server = http.server.ThreadingHTTPServer(('127.0.0.1', 0), Page)
    threading.Thread(target=server.serve_forever, daemon=True).start()
    adb('reverse', 'tcp:3001', f'tcp:{server.server_port}')


def crash_page():
    """Kills the page's web engine, as Android does when memory runs out (Page.crash on the WebView's debug socket)."""
    port = int(adb('forward', 'tcp:0', f'localabstract:webview_devtools_remote_{pid(APP + ":page")}'))
    target = json.load(urllib.request.urlopen(f'http://127.0.0.1:{port}/json', timeout=5))[0]['webSocketDebuggerUrl']
    with socket.create_connection(('127.0.0.1', port), 5) as s:
        s.sendall(f'GET /{target.split("/", 3)[3]} HTTP/1.1\r\nHost: 127.0.0.1\r\nUpgrade: websocket\r\nConnection: Upgrade\r\n'
                  f'Sec-WebSocket-Key: {base64.b64encode(os.urandom(16)).decode()}\r\nSec-WebSocket-Version: 13\r\n\r\n'.encode())
        s.recv(4096)
        message = json.dumps({'id': 1, 'method': 'Page.crash'}).encode()
        s.sendall(bytes([0x81, 0x80 | len(message), 0, 0, 0, 0]) + message)   # one text frame; the mask is all zeros
        time.sleep(1)
    adb('forward', '--remove', f'tcp:{port}', check=False)


def check():
    failed = []

    def expect(what, ok, detail=''):
        print(f"  {'ok    ' if ok else 'FAILED'}  {what}{f' ({detail})' if detail else ''}", flush=True)
        if not ok:
            failed.append(what)

    serve_page()
    sh('logcat -b crash -c; input keyevent KEYCODE_WAKEUP')
    # As install leaves it: the random keys of the last check may have hidden every tile
    sh(f'am force-stop {APP}; run-as {APP} rm -f shared_prefs/tvhome_prefs.xml')
    sh(f'pm grant {APP} android.permission.WRITE_SECURE_SETTINGS')
    home_service_on()
    sh(f'am force-stop {APP}')
    sh(f'am start -n {APP}/.MainActivity')
    expect('opens on Home', wait_for(lambda: in_front('MainActivity'), 20))
    expect('a force stop does not lose the Home service: the launcher puts it back', wait_for(service_runs, 20))

    keys('DPAD_UP')
    if focused_view() != 'btnSettings':   # it starts from the Wi-Fi button
        keys('DPAD_RIGHT')
    keys('DPAD_CENTER')
    expect('Settings opens from the top bar', wait_for(lambda: view_visible('settingsOverlay'), 5))
    keys('BACK')
    expect('Back closes Settings', wait_for(lambda: not view_visible('settingsOverlay'), 5))

    sh('am start -n com.google.android.youtube.tv/com.google.android.apps.youtube.tv.activity.ShellActivity')
    expect('an app opens', wait_for(lambda: 'youtube' in front(), 30))
    pressed = time.monotonic()
    keys('HOME')
    expect("the Home key opens Amazon's home, and the launcher comes back", wait_for(lambda: in_front('MainActivity'), 15),
           f'{time.monotonic() - pressed:.1f} s')
    keys('BACK')
    expect('Back on Home opens the NAS page', wait_for(lambda: in_front('TvPageActivity') and page_on_screen(), 20))
    keys('DPAD_CENTER')
    expect('any key closes it', wait_for(lambda: in_front('MainActivity'), 5))

    launcher = pid()
    sh('am start -n com.android.systemui/.Somnambulator')
    expect('the screensaver shows the NAS page', wait_for(page_on_screen, 20))
    page = pid(APP + ':page')
    expect('the page has a process of its own', page not in ('', launcher))
    if page:
        crash_page()
        expect('when the page crashes the clock is back', wait_for(lambda: not page_on_screen(), 10))
    expect('and the launcher is still running', pid() == launcher)
    keys('DPAD_CENTER')
    expect('any key closes the screensaver', wait_for(lambda: in_front('MainActivity'), 5))
    expect('the page gives its memory back', wait_for(lambda: not pid(APP + ':page'), 15))
    size = memory_mb()
    expect('the launcher stays small', 0 < size < 80, f'{size:.0f} MB')

    # Without this permission the random keys cannot switch ADB off from Settings, which would end the test
    sh(f'pm revoke {APP} android.permission.WRITE_SECURE_SETTINGS')
    sh(f'am start -n {APP}/.MainActivity')
    launcher = pid()
    log = sh(f'monkey -p {APP} -c android.intent.category.HOME -c android.intent.category.LEANBACK_LAUNCHER -s 7 --throttle 25 '
             '--pct-nav 55 --pct-majornav 40 --pct-appswitch 5 --pct-syskeys 0 --pct-touch 0 --pct-motion 0 --pct-trackball 0 '
             '--pct-rotation 0 --pct-pinchzoom 0 --pct-flip 0 --pct-anyevent 0 --ignore-security-exceptions 600', timeout=120)
    sh(f'pm grant {APP} android.permission.WRITE_SECURE_SETTINGS')
    expect('600 random keys do not stop it', 'Events injected: 600' in log and pid() == launcher)
    crashes = sh(f'logcat -b crash -d | grep -A 12 "Process: {APP}"')
    expect('no crash in the log', not crashes)
    if crashes:
        print(crashes)
    print(f"{len(failed)} failed: {'; '.join(failed)}" if failed else 'Everything works.')
    return 1 if failed else 0


def shot(path):
    Path(path).write_bytes(adb('exec-out', 'screencap', '-p', binary=True))


if __name__ == '__main__':
    commands = {f.__name__: f for f in (create, start, install, check, shot, stop, delete)}
    if len(sys.argv) < 2 or sys.argv[1] not in commands or (sys.argv[1] == 'shot') != (len(sys.argv) == 3):
        sys.exit(__doc__)
    sys.exit(commands[sys.argv[1]](*sys.argv[2:]))
