#!/usr/bin/env python3
"""The built web game starts with a gamepad already connected (it once stopped on the loading screen, see web WebPads).

Loads the release build in headless Chrome with one fake pad visible from the first script on. The pads' poll asks for the
pad every frame once the game has started its pad support; before the fix the game asked once and died. Run it by hand
after ./gradlew buildWeb when WebPads, WebLauncher or the gdx-teavm version changes; it needs Chrome (or CHROME=<path>).
"""
import functools
import http.server
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import threading

WEBAPP = Path(__file__).resolve().parent.parent / 'web/build/dist/js/release/webapp'
MAC_CHROME = '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome'
TIMEOUT_SECONDS = 90
POLLS = 60
FAKE_PAD = """<script>(function () {
  var pad = {id: 'Fake pad', index: 0, connected: true, mapping: 'standard', timestamp: 1, axes: [0, 0, 0, 0], buttons: []};
  for (var i = 0; i < 17; i++) pad.buttons.push({pressed: false, touched: false, value: 0});
  var calls = 0, group = console.groupCollapsed;
  Navigator.prototype.getGamepads = function () { if (++calls === %d) fetch('/pad-ok'); return [pad, null, null, null]; };
  console.groupCollapsed = function (text) {
    if (/Fatal Error/.test(text)) fetch('/pad-fatal?' + encodeURIComponent(text));
    return group.apply(console, arguments);
  };
})();</script>""" % POLLS


class Handler(http.server.SimpleHTTPRequestHandler):
    result = None
    done = threading.Event()

    def do_GET(self):
        path = self.path.partition('?')[0]
        if path.startswith('/pad-'):
            # The first report wins.
            if not Handler.done.is_set():
                Handler.result = self.path
                Handler.done.set()
            self.send_response(204)
            self.end_headers()
        elif path in ('/', '/index.html'):
            html = (Path(self.directory) / 'index.html').read_text(encoding='utf-8')
            body = html.replace('<head>', '<head>' + FAKE_PAD, 1).encode()
            self.send_response(200)
            self.send_header('Content-Type', 'text/html; charset=utf-8')
            self.send_header('Content-Length', str(len(body)))
            self.end_headers()
            self.wfile.write(body)
        else:
            super().do_GET()

    def log_message(self, *args):
        pass


def main():
    webapp = Path(sys.argv[1]).resolve() if len(sys.argv) > 1 else WEBAPP
    index = webapp / 'index.html'
    if not index.is_file() or '<head>' not in index.read_text(encoding='utf-8'):
        sys.exit(f'No built page with a <head> in {webapp}: run ./gradlew buildWeb first')
    chrome = os.environ.get('CHROME') or shutil.which('google-chrome') or shutil.which('chromium') or MAC_CHROME
    if not Path(chrome).is_file():
        sys.exit('Chrome not found: set CHROME to its path')
    server = http.server.ThreadingHTTPServer(('127.0.0.1', 0), functools.partial(Handler, directory=str(webapp)))
    threading.Thread(target=server.serve_forever, daemon=True).start()
    with tempfile.TemporaryDirectory(ignore_cleanup_errors=True) as profile:
        browser = subprocess.Popen(
            [chrome, '--headless=new', '--no-first-run', f'--user-data-dir={profile}', '--enable-unsafe-swiftshader',
             '--window-size=960,640', f'http://127.0.0.1:{server.server_port}/'],
            stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        try:
            Handler.done.wait(TIMEOUT_SECONDS)
        finally:
            browser.terminate()
            browser.wait()
            server.shutdown()
    if Handler.result != '/pad-ok':
        sys.exit(f'FAIL: the web game does not start with a pad connected: {Handler.result or "no pad poll in time"}')
    print('The web game starts with a pad connected.')


if __name__ == '__main__':
    main()
