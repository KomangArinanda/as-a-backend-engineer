#!/usr/bin/env python3
"""Rakit atau cap ulang halaman materi HTML (maintainer).

  build-page.py new   <out.html> <source.md> <fragment.html> --title T --kicker K --meta M --idx N --total M
  build-page.py stamp <page.html> <source.md>

Cap berisi: waktu generate, commit dasar (HEAD), dan hash isi berkas sumber (.md).
Hash commit yang memuat halaman ini tidak bisa diketahui sebelum commit, jadi yang
dicap adalah dasar dan sumbernya. Lint membandingkan hash sumber untuk mendeteksi halaman usang.
"""
import argparse, datetime, html, os, re, subprocess, sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = Path(subprocess.run(["git", "-C", str(HERE), "rev-parse", "--show-toplevel"],
                           capture_output=True, text=True).stdout.strip() or HERE.parents[2])
MONTHS = ["Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des"]


def git(*args):
    r = subprocess.run(["git", "-C", str(ROOT), *args], capture_output=True, text=True)
    return r.stdout.strip() if r.returncode == 0 else ""


def stamp_blocks(src):
    src = Path(src).resolve()
    rel = os.path.relpath(src, ROOT)
    sha = git("hash-object", str(src))[:10]
    head = git("rev-parse", "--short", "HEAD") or "tanpa-git"
    dirty = bool(git("status", "--porcelain", "--", str(src)))
    now = datetime.datetime.now().astimezone()
    human = f"{now.day} {MONTHS[now.month-1]} {now.year}, {now:%H.%M} {now.tzname()}"
    base = head + ("+uncommitted" if dirty else "")
    note = " (sumber belum di-commit)" if dirty else ""
    h = ("<!--stamp:head:begin-->\n"
         f'<meta name="generated-at" content="{now.astimezone(datetime.timezone.utc):%Y-%m-%dT%H:%M:%SZ}">\n'
         f'<meta name="source-file" content="{html.escape(rel)}">\n'
         f'<meta name="source-sha" content="{sha}">\n'
         f'<meta name="base-commit" content="{base}">\n'
         "<!--stamp:head:end-->")
    f = ("<!--stamp:foot:begin-->\n"
         f'<p class="stamp">Dibuat {human} · sumber <code>{html.escape(rel)}</code> (sha {sha}) · '
         f'commit dasar {head}{note}</p>\n'
         "<!--stamp:foot:end-->")
    return h, f


def apply_stamp(page_text, src):
    h, f = stamp_blocks(src)
    t = re.sub(r"<!--stamp:head:begin-->.*?<!--stamp:head:end-->\n?", "", page_text, flags=re.S)
    t = re.sub(r"<!--stamp:foot:begin-->.*?<!--stamp:foot:end-->\n?", "", t, flags=re.S)
    if ".stamp{" not in t:
        t = t.replace("</style>", ".stamp{margin-top:28px;font-size:13px;color:var(--muted);border-top:1px solid var(--line);padding-top:12px}\n</style>", 1)
    t = t.replace("</head>", h + "\n</head>", 1)
    t = t.replace("</main>", f + "\n</main>", 1)
    return t


def main():
    ap = argparse.ArgumentParser()
    sp = ap.add_subparsers(dest="cmd", required=True)
    n = sp.add_parser("new")
    n.add_argument("out"); n.add_argument("source"); n.add_argument("fragment")
    n.add_argument("--title", required=True); n.add_argument("--kicker", required=True)
    n.add_argument("--meta", required=True); n.add_argument("--idx", type=int, required=True)
    n.add_argument("--total", type=int, required=True)
    s = sp.add_parser("stamp")
    s.add_argument("page"); s.add_argument("source")
    a = ap.parse_args()
    if a.cmd == "new":
        t = (HERE / "template.html").read_text()
        frag = Path(a.fragment).read_text()
        dots = '<div class="dots">' + "".join(f'<i class="on"></i>' if i < a.idx else "<i></i>" for i in range(a.total)) + "</div>"
        for k, v in {"{{TITLE}}": html.escape(f"{a.title} · {a.kicker}"), "{{H1}}": html.escape(a.title),
                     "{{KICKER}}": html.escape(a.kicker), "{{META}}": html.escape(a.meta), "{{DOTS}}": dots}.items():
            t = t.replace(k, v)
        t = t.replace("{{CONTENT}}", frag)
        Path(a.out).parent.mkdir(parents=True, exist_ok=True)
        Path(a.out).write_text(apply_stamp(t, a.source))
        print("ok    dibuat", a.out)
    else:
        p = Path(a.page)
        p.write_text(apply_stamp(p.read_text(), a.source))
        print("ok    dicap ulang", a.page)


if __name__ == "__main__":
    sys.exit(main())
