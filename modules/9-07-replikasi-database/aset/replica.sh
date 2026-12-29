# Menyalakan replica. Bila folder data masih kosong, salin dulu seluruh data primary.
set -e
mkdir -p "$PGDATA"
chown -R postgres:postgres /var/lib/postgresql
chmod 700 "$PGDATA"
if [ ! -s "$PGDATA/PG_VERSION" ]; then
  # -R membuat replica tahu alamat primary dan bahwa ia harus terus mengikuti.
  gosu postgres pg_basebackup -d "host=primary user=replikator application_name=replica1" -D "$PGDATA" -R -X stream
fi
exec gosu postgres postgres
