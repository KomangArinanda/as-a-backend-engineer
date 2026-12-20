# 10 --- Learning Plan & Assessments

## Usulan program 12 minggu

Program ini merupakan urutan pengenalan. Durasi dapat disesuaikan dengan
tingkat kesulitan, pengalaman peserta, dan kebutuhan tim.

  Minggu   Domain                    Fokus
  -------- ------------------------- -----------------------------------------------
  01--02   Internet & Networking     DNS, HTTP, TCP/IP, TLS, API
  03       OS & Runtime              Linux, process, thread, memory
  04       Database                  SQL, indexing, transaction, locking
  05--06   Software Engineering      Git, architecture, design, testing
  07       Security                  OWASP, authentication, authorization
  08--09   Distributed Systems       Cache, queue, resilience, scalability
  10       DevOps & Infrastructure   Docker, CI/CD, deployment
  11       Observability             Logging, monitoring, tracing, troubleshooting
  12       Engineering Mindset       Ownership, communication, trade-offs

## Contoh assignment lintas domain

  Domain                Assignment
  --------------------- ---------------------------------------------------
  Internet              Trace HTTP request menggunakan curl dan Wireshark
  Networking            Debug aplikasi yang gagal terhubung ke database
  OS                    Investigasi process dan memory usage
  Database              Optimasi query yang lambat
  Security              Identifikasi vulnerability pada API
  Distributed Systems   Implementasi asynchronous processing
  DevOps                Deploy aplikasi ke Linux VM
  Observability         Investigasi simulasi production incident
  Engineering Mindset   Analisis requirement dan presentasi trade-off

## Benang merah: satu project sepanjang program

Gunakan satu project sederhana, misalnya sistem payment. Kembangkan
secara bertahap:

1.  Buat HTTP API dan pahami perjalanan request.
2.  Simpan transaksi dengan database dan pahami transaction boundary.
3.  Tambahkan authentication dan authorization.
4.  Tambahkan asynchronous processing untuk pekerjaan tertentu.
5.  Tambahkan caching jika ada use case yang tepat.
6.  Containerize dan deploy ke Linux VM.
7.  Tambahkan logging, metrics, health check, dan alert.
8.  Simulasikan incident dan lakukan root cause analysis.

Project ini tidak dimaksudkan untuk menghasilkan sistem payment
production-ready. Tujuannya adalah menghubungkan konsep yang dipelajari
menjadi satu gambaran sistem.

## Model penilaian kompetensi

Nilai peserta berdasarkan tiga level berikut:

  -----------------------------------------------------------------------
  Level                               Indikator
  ----------------------------------- -----------------------------------
  Understand                          Dapat menjelaskan konsep, alur
                                      kerja, dan trade-off dasar

  Operate                             Dapat menggunakan atau
                                      mengoperasikan komponen dalam
                                      skenario latihan

  Troubleshoot                        Dapat mengumpulkan bukti,
                                      mempersempit penyebab, dan
                                      menjelaskan solusi
  -----------------------------------------------------------------------

Fresh graduate tidak perlu langsung mahir merancang distributed system
berskala besar atau mengelola Kubernetes. Target awalnya adalah memahami
konsep, mampu mengoperasikan komponen dasar, dan tahu cara menyelidiki
masalah.

## Catatan untuk mentor

-   Utamakan pemahaman sebab-akibat dibanding hafalan definisi.
-   Gunakan demonstrasi dan praktik langsung.
-   Berikan skenario failure, bukan hanya happy path.
-   Minta peserta menjelaskan keputusan dan trade-off.
-   Nilai cara berpikir, komunikasi, dan proses investigasi---bukan
    hanya hasil akhir.
-   Sesuaikan kedalaman materi dengan stack dan sistem yang digunakan
    perusahaan.
