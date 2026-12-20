# 08 --- Observability & Production Operations

**Prioritas:** Wajib

## Tujuan

Peserta mampu mencari bukti dan menganalisis kondisi sistem ketika
aplikasi berjalan di production, termasuk ketika terjadi incident.

## Materi

  Materi                Hal yang harus dipahami
  --------------------- ---------------------------------
  Logging               Structured logging, log levels
  Metrics               CPU, RAM, latency, throughput
  Tracing               Distributed tracing
  Monitoring            Dashboard, alerting
  SLA / SLO / SLI       Reliability measurement
  Incident Management   Incident response
  Troubleshooting       Root cause analysis
  Performance           Latency, throughput, bottleneck
  Capacity Planning     Resource estimation

## Kompetensi akhir

Ketika production bermasalah, peserta tahu data apa yang perlu
diperiksa, bagaimana mempersempit kemungkinan penyebab, dan bagaimana
menyampaikan temuan secara jelas.

## Praktik yang disarankan

-   Tambahkan structured logging dengan correlation/request ID.
-   Buat dashboard sederhana untuk request rate, error rate, dan
    latency.
-   Tambahkan health/readiness check.
-   Ikuti trace sebuah request lintas komponen jika tooling tersedia.
-   Lakukan simulasi incident: API lambat, database tidak tersedia, atau
    disk hampir penuh.
-   Tulis ringkasan incident berisi impact, timeline, root cause, dan
    tindak lanjut.

## Pertanyaan evaluasi

1.  Apa perbedaan logs, metrics, dan traces?
2.  Mengapa log perlu memiliki correlation ID?
3.  Apa perbedaan liveness dan readiness?
4.  Bagaimana membedakan gejala dan root cause?
5.  Apa arti latency p95 dan p99?
6.  Apa manfaat post-incident review yang tidak menyalahkan individu?
