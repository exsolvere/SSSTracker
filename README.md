# SSSTracker

**Nama:** Axel Christian Nugraha
**NIM:** L0125075
**Kelas:** C

## Program yang dibuat

SSSTracker (Stupid Simple Stock Tracker) adalah aplikasi desktop Java Swing untuk mencatat stok barang. KISS (Keep It Stupid Simple).

Fitur:

- Tambah, ubah, dan hapus barang (CRUD)
- Daftar barang tampil di tabel, dengan nama, stok, dan harga
- Kolom pencarian untuk menyaring barang berdasarkan nama
- Stok 5 atau kurang tampil berwarna orange
- Ringkasan di bawah tabel: jumlah barang, jumlah yang hampir habis, dan nilai total stok

## Cara menjalankan

Butuh JDK 8 atau lebih baru.

```
javac SSSTracker.java
java SSSTracker
```

Jalankan dari folder yang sama dengan `stok.csv`.

## Cara pakai

1. Isi nama, stok, dan harga, lalu klik **Tambah**.
2. Klik satu baris di tabel untuk memuat datanya ke form. Ubah isinya, lalu klik **Ubah**, atau klik **Hapus** untuk membuangnya.
3. Ketik di kolom **Cari barang** untuk menyaring tabel.

## Format file

```
nama,stok,harga
Beras 5 kg,24,68000
```
## Screenshot Aplikasi

![App Screenshot](./assets/ss1.png)
![App Screenshot](./assets/ss2.png)