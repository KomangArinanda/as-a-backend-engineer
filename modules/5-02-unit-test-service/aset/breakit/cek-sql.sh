#!/bin/sh
# Mengambil SQL_BARU_SEBELUM dari JdbcOrderRepository.java, mengganti ? dengan "24 jam lalu",
# lalu menjalankannya di database Compose. Jalankan dari ~/labs/spring/5-02.
F=src/main/java/lab/idp/toko/JdbcOrderRepository.java
SQL=$(python3 -I - "$F" <<'PY'
import re, sys
s = open(sys.argv[1]).read()
m = re.search(r'SQL_BARU_SEBELUM =(.*?);', s, re.S)
print(''.join(re.findall(r'"(.*?)"', m.group(1))).replace('?', "now() - interval '24 hours'"))
PY
)
echo "SQL: $SQL"
docker compose exec -T db psql -U idp -d idpspring -c "SELECT pelanggan FROM ($SQL) t ORDER BY pelanggan"
