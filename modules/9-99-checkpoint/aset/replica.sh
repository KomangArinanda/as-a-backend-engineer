# Menyalakan replica. Bila folder data masih kosong, salin dulu seluruh data primary.
set -e
mkdir -p "$PGDATA"
chown -R postgres:postgres /var/lib/postgresql
chmod 700 "$PGDATA"
if [ ! -s "$PGDATA/PG_VERSION" ]; then
  gosu postgres pg_basebackup -d "host=primary user=replikator application_name=replica1" -D "$PGDATA" -R -X stream
fi
# Replica yang sibuk ditiru dengan menunda penerapan perubahan.
exec gosu postgres postgres -c recovery_min_apply_delay=2s
