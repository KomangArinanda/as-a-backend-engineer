#!/bin/sh
# Sabotase Break-it. Jalankan dari ~/labs/dasar/0-04: sh <path>/rusak.sh 1|2|pulih
# Isi skenario sengaja disandikan. Mentee tidak perlu membuka berkas ini.
case "$PWD" in
  */labs/dasar/0-04) ;;
  *) echo "Berhenti: pindah dulu ke folder ~/labs/dasar/0-04"; exit 1 ;;
esac
case "$1" in
  1|2)
    [ -e "breakit/$1" ] && { echo "Skenario $1 sudah disiapkan. Jalankan pulih dulu."; exit 1; }
    if [ "$1" = 1 ]; then
      isi=cmVwbygpIHsKICBnaXQgaW5pdCAtcSAtYiBtYWluICIkMSIKICBnaXQgLUMgIiQxIiBjb25maWcgdXNlci5uYW1lICIkMiIKICBnaXQgLUMgIiQxIiBjb25maWcgdXNlci5lbWFpbCAiJDNAZXhhbXBsZS5jb20iCiAgZ2l0IC1DICIkMSIgY29uZmlnIGNvbW1pdC5ncGdzaWduIGZhbHNlCn0Kc2ltcGFuKCkgewogIGdpdCAtQyAiJDEiIGFkZCAtQQogIGdpdCAtQyAiJDEiIGNvbW1pdCAtcSAtbSAiJDIiCn0KbWtkaXIgLXAgYnJlYWtpdC8xICYmIGNkIGJyZWFraXQvMSB8fCBleGl0IDEKZ2l0IGluaXQgLXEgLS1iYXJlIC1iIG1haW4gZ3VkYW5nLmdpdApyZXBvIGtlcmphICJBbmRhIiBhbmRhCmVjaG8gJ2VjaG8gIj09PSBLYXNpciBXYXJ1bmcgPT09IicgPiBrZXJqYS9rYXNpci5zaApzaW1wYW4ga2VyamEgIlRhbWJhaCBwcm9ncmFtIGthc2lyIgplY2hvICJOYXNpIGdvcmVuZyAxNTAwMCIgPiBrZXJqYS9kYWZ0YXItaGFyZ2EudHh0CmVjaG8gIktVTkNJLUxBVElIQU4tNzc4OCIgPiBrZXJqYS9rdW5jaS1wZW1iYXlhcmFuLnR4dApzaW1wYW4ga2VyamEgIlRhbWJhaCBkYWZ0YXIgaGFyZ2EiCmVjaG8gImt1bmNpLXBlbWJheWFyYW4udHh0IiA+IGtlcmphLy5naXRpZ25vcmUKc2ltcGFuIGtlcmphICJBYmFpa2FuIGJlcmthcyBrdW5jaSIKZ2l0IC1DIGtlcmphIHJlbW90ZSBhZGQgb3JpZ2luIC4uL2d1ZGFuZy5naXQKZ2l0IC1DIGtlcmphIHB1c2ggLXEgLXUgb3JpZ2luIG1haW4K
    else
      isi=cmVwbygpIHsKICBnaXQgLUMgIiQxIiBjb25maWcgdXNlci5uYW1lICIkMiIKICBnaXQgLUMgIiQxIiBjb25maWcgdXNlci5lbWFpbCAiJDNAZXhhbXBsZS5jb20iCiAgZ2l0IC1DICIkMSIgY29uZmlnIGNvbW1pdC5ncGdzaWduIGZhbHNlCn0KbWtkaXIgLXAgYnJlYWtpdC8yICYmIGNkIGJyZWFraXQvMiB8fCBleGl0IDEKZ2l0IGluaXQgLXEgLS1iYXJlIC1iIG1haW4gZ3VkYW5nLmdpdApnaXQgaW5pdCAtcSAtYiBtYWluIGtlcmphCnJlcG8ga2VyamEgIkFuZGEiIGFuZGEKZWNobyAnZWNobyAiPT09IEthc2lyIFdhcnVuZyA9PT0iJyA+IGtlcmphL2thc2lyLnNoCmVjaG8gIk5hc2kgZ29yZW5nIDE1MDAwIiA+IGtlcmphL2RhZnRhci1oYXJnYS50eHQKZ2l0IC1DIGtlcmphIGFkZCAtQQpnaXQgLUMga2VyamEgY29tbWl0IC1xIC1tICJUYW1iYWggcHJvZ3JhbSBrYXNpciIKZ2l0IC1DIGtlcmphIHJlbW90ZSBhZGQgb3JpZ2luIC4uL2d1ZGFuZy5naXQKZ2l0IC1DIGtlcmphIHB1c2ggLXEgLXUgb3JpZ2luIG1haW4KZ2l0IGNsb25lIC1xIGd1ZGFuZy5naXQgdGVtYW4KcmVwbyB0ZW1hbiAiVGVtYW4iIHRlbWFuCmVjaG8gIkVzIHRlaCA1MDAwIiA+PiB0ZW1hbi9kYWZ0YXItaGFyZ2EudHh0CmdpdCAtQyB0ZW1hbiBjb21taXQgLXEgLWEgLW0gIlRlbWFuOiB0YW1iYWggZXMgdGVoIgpnaXQgLUMgdGVtYW4gcHVzaCAtcQplY2hvICdlY2hvICJUZXJpbWEga2FzaWgiJyA+PiBrZXJqYS9rYXNpci5zaApnaXQgLUMga2VyamEgY29tbWl0IC1xIC1hIC1tICJUYW1iYWggdWNhcGFuIHRlcmltYSBrYXNpaCIK
    fi
    echo "$isi" | base64 -d | sh && echo "Skenario $1 siap." ;;
  pulih)
    if [ -e breakit ]; then
      mv breakit "breakit-selesai-$(date +%s)-$$" && echo "Lab dipulihkan."
    else
      echo "Tidak ada yang perlu dipulihkan."
    fi ;;
  *) echo "pakai: rusak.sh 1|2|pulih"; exit 1 ;;
esac
