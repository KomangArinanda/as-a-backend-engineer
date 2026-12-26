# Klien yang mengirim seluruh body dulu, baru membaca jawaban.
import http.client
import os
import sys

body = (b'--B\r\nContent-Disposition: form-data; name="file"; filename="a.bin"\r\n\r\n'
        + b'\0' * 20_000_000 + b'\r\n--B--\r\n')
c = http.client.HTTPConnection("localhost", int(os.environ.get("APP_PORT", "58610")), timeout=30)
try:
    c.request("POST", sys.argv[1], body, {"Content-Type": "multipart/form-data; boundary=B"})
    print("status", c.getresponse().status)
except OSError as e:
    print("klien gagal:", type(e).__name__)
