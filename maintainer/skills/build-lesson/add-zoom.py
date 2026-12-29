#!/usr/bin/env python3
"""Menyisipkan skala layar besar (otomatis + tombol A+/A-) ke template dan halaman materi.

Tanpa argumen: template, home-template, dan semua halaman yang dilacak git.
Dengan argumen: hanya berkas/folder yang disebut. Aman dijalankan berulang.
"""
import re, subprocess, sys
from pathlib import Path

R = Path(__file__).resolve().parents[3]
BLOCK = """<!-- skala:mulai -->
<style>#skala{position:fixed;top:60px;right:12px;z-index:10;display:flex;flex-direction:column;gap:6px}#skala button{width:40px;height:40px;border-radius:8px;border:1px solid var(--line);background:var(--card);color:var(--fg);cursor:pointer;font:700 14px system-ui}@media (max-width:899px),print{#skala{display:none}}</style>
<div id="skala"><button type="button" data-z="1.15" title="Perbesar" aria-label="Perbesar">A+</button><button type="button" data-z="0.87" title="Perkecil" aria-label="Perkecil">A−</button></div>
<script>(function(){
var user=1;
function read(){try{user=parseFloat(localStorage.getItem('idp-zoom'))||1}catch(e){}}
function apply(){
  // outerWidth tidak berubah oleh zoom browser, jadi Ctrl +/- tetap bekerja.
  var w=window.outerWidth||innerWidth,z=Math.min(3,Math.max(1,w/1280))*user;
  z=Math.min(z,Math.max(1,innerWidth/760));
  document.documentElement.style.zoom=z;
}
document.querySelectorAll('#skala button').forEach(function(b){b.onclick=function(){
  user=Math.min(2.5,Math.max(0.6,user*parseFloat(b.dataset.z)));
  try{localStorage.setItem('idp-zoom',user)}catch(e){}
  apply();
}});
addEventListener('resize',apply);
addEventListener('storage',function(e){if(e.key==='idp-zoom'){read();apply()}});
read();apply();
})();</script>
<!-- skala:selesai -->
"""
OLD = re.compile(r'<!-- skala:mulai -->.*?<!-- skala:selesai -->\n', re.S)


def targets():
    if sys.argv[1:]:
        for arg in map(Path, sys.argv[1:]):
            path = arg if arg.is_absolute() else R / arg
            yield from (sorted(path.rglob('pages/*.html')) if path.is_dir() else [path])
        return
    yield R / 'maintainer/skills/build-lesson/template.html'
    listed = subprocess.run(['git', 'ls-files', 'modules/*/pages/*.html'], cwd=R, capture_output=True, text=True, check=True)
    yield from (R / name for name in listed.stdout.split())


count = 0
for page in targets():
    text = page.read_text()
    new = OLD.sub('', text)
    at = new.rfind('</body>')
    new = new[:at] + BLOCK + new[at:] if at >= 0 else new + BLOCK
    if new != text:
        page.write_text(new)
        count += 1
print(f'skala: {count} berkas diperbarui')
