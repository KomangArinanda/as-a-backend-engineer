-- Endpoint pembelian flash sale (SQL yang dikirim aplikasi). Variabel: item, buyer, qty, jeda.
-- jeda = detik latensi aplikasi antara baca dan tulis.
SELECT stock AS q, (stock >= :qty) AS cukup FROM flash_items WHERE id = :item \gset
SELECT pg_sleep(:jeda) \g /dev/null
\if :cukup
  UPDATE flash_items SET stock = :q - :qty WHERE id = :item;
  INSERT INTO flash_orders (item_id, buyer, qty) VALUES (:item, :'buyer', :qty);
  \echo :buyer BERHASIL
\else
  \echo :buyer DITOLAK
\endif
