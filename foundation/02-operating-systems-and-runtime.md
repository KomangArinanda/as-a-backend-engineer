# 02 --- Operating Systems & Runtime

**Prioritas:** Wajib

## Tujuan

Peserta memahami lingkungan eksekusi aplikasi dan hubungan antara kode,
runtime, operating system, serta resource mesin.

## Materi

  Materi                Hal yang harus dipahami
  --------------------- ------------------------------------------
  Operating System      Process, thread, scheduling
  Memory                RAM, stack, heap, memory leak
  Concurrency           Concurrency, parallelism, race condition
  File System           File permission, ownership, directory
  Linux                 Shell, command, environment variables
  Runtime               JVM, Go runtime, garbage collection
  Resource Management   CPU, RAM, disk, file descriptor
  Signals               SIGTERM, SIGKILL, graceful shutdown

## Kompetensi akhir

Peserta mampu menjelaskan bagaimana aplikasi berjalan sebagai process,
menggunakan thread dan memory, serta mengidentifikasi penyebab umum
aplikasi lambat atau berhenti.

## Praktik yang disarankan

-   Jalankan aplikasi backend sebagai process di Linux.
-   Amati process dan penggunaan resource dengan `ps`, `top`/`htop`,
    `free`, dan `df`.
-   Periksa port dan socket dengan `ss`.
-   Pelajari permission menggunakan `chmod`, `chown`, dan user/group.
-   Kirim SIGTERM dan amati graceful shutdown.
-   Simulasikan aplikasi yang menggunakan memory berlebihan dan amati
    dampaknya.

## Pertanyaan evaluasi

1.  Apa perbedaan process dan thread?
2.  Apa perbedaan concurrency dan parallelism?
3.  Apa fungsi stack dan heap?
4.  Apa yang terjadi ketika aplikasi menerima SIGTERM?
5.  Apa kemungkinan penyebab file descriptor habis?
6.  Apa peran garbage collector pada runtime?
