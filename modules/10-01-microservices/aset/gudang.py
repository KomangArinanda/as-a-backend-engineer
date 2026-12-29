"""Service gudang tiruan. Bila berkas gudang.lambat ada, jawaban ditunda sekian detik."""
import os
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer


class Gudang(BaseHTTPRequestHandler):
    def do_GET(self):
        if os.path.exists("gudang.lambat"):
            with open("gudang.lambat") as f:
                time.sleep(float(f.read()))
        isi = b"2 hari"
        try:
            self.send_response(200)
            self.send_header("Content-Type", "text/plain")
            self.send_header("Content-Length", str(len(isi)))
            self.end_headers()
            self.wfile.write(isi)
        except OSError:
            pass  # penanya sudah berhenti menunggu


if __name__ == "__main__":
    ThreadingHTTPServer.request_queue_size = 64
    ThreadingHTTPServer(("127.0.0.1", 59012), Gudang).serve_forever()
