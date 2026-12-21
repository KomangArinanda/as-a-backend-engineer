# Katalog Modul

Dibuat otomatis oleh `maintainer/skills/lint-module/make-catalog.sh`. Jangan diedit tangan.

| id | judul | track | level | env | durasi | prasyarat | status | ringkasan |
|---|---|---|---|---|---|---|---|---|
| 1-01 | Maven dan Perannya di Project Spring Boot | 1 | W | any | 180m | [] | draft | Memahami Maven dan perannya di project Spring Boot: pom, dependency, parent dan starter, build lifecycle, lalu menjalankan executable jar di VPS. |
| 1-02 | Membuat dan Memakai Library Sendiri | 1 | W | any | 120m | [1-01] | draft | Membuat library Java kecil sebagai project Maven, memasangnya ke repository lokal dengan install, lalu memakainya dari project lain dan mengelola versinya. |
| 1-03 | Publish Library ke GitHub Packages | 1 | W | any | 120m | [1-02] | draft | Menerbitkan library ke repository remote (GitHub Packages) lewat deploy, mengelola kredensial di settings.xml, lalu memakainya dari project lain seperti library orang lain. |
| 2-01 | Java Dasar, Tipe Data, Alur Kontrol, Class, Collections, dan Exception | 2 | W | any | 300m | [] | draft | Memahami dasar Java yang sering jadi sumber bug di service: tipe data dan angka, alur kontrol, class dan record, interface, collections, serta exception, lalu menulis program kecil yang mengimpor data dengan aman. |
| 2-02 | Java Modern, Lambda, Stream, Optional, Enum, Waktu, dan Membaca Kode | 2 | W | any | 310m | [2-01] | draft | Menguasai fitur Java yang dipakai di hampir semua kode backend modern, seperti lambda, Stream, Optional, enum, java.time, dan cara membaca generics, static, serta final, lalu membuat laporan penjualan yang benar sampai ke zona waktu. |
| 2-03 | JVM dan Memori, Cara Kerja, Heap, dan Memory Leak | 2 | W | any | 240m | [1-01, 2-01] | draft | Memahami apa itu JVM dan cara kerjanya, area memori dan jenis OutOfMemoryError, memory leak dan GC, serta JIT warm-up dan class loading, lalu mendiagnosis service Java yang kehabisan memori. |
| 2-04 | Konkurensi di JVM, Race Condition, Thread Pool, dan Virtual Thread | 2 | W | any | 210m | [2-02, 2-03] | draft | Memahami race condition, operasi atomik, thread pool dengan antrean berbatas, CompletableFuture dengan timeout, dan virtual thread, lalu mendiagnosis service yang merusak data atau macet saat diakses paralel. |
| 2-05 | Design Pattern di Backend, Strategy, Factory, Builder, Singleton, dan Decorator | 2 | W | any | 300m | [2-01, 2-02] | draft | Mengenali dan memakai pola desain yang paling sering muncul di kode Spring Boot, yaitu Strategy, Factory, Builder, Singleton, dan Decorator (plus Observer dan Template Method), lalu merapikan kode pembayaran yang penuh if/else tanpa menimbulkan bug baru. |
