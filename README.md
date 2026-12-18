# FreelanceFlow

Sistem penagihan invoice dan pelacak piutang klien untuk freelancer mahasiswa — dengan **AI Pemecah Brief Proyek** dan **Pengingat Pembayaran Telat**.

## Fitur
- **Dashboard** ringkasan bisnis (total ditagih, dibayar, piutang, jatuh tempo).
- **Manajemen Klien** (CRUD).
- **Manajemen Proyek** + brief klien.
- **Invoice**: buat/edit/kirim, item dinamis, pajak & diskon, cetak, status (Draft/Terkirim/Sebagian/Lunas/Jatuh Tempo).
- **Pembayaran**: catat pembayaran per invoice, status otomatis.
- **Pengingat Telat**: daftar invoice overdue + draft pesan penagihan sopan (siap salin/WhatsApp).
- **AI Pemecah Brief**: analisis brief jadi ringkasan, deliverable, timeline, estimasi harga, risiko, dan pertanyaan klarifikasi. Mendukung OpenAI-compatible API (opsional) dengan fallback analisis lokal.
- **Login** sederhana (username/password, BCrypt). Default: `admin` / `admin123`.

## Teknologi
- Java 21+, Spring Boot 3.3.x (Web, Thymeleaf, JDBC)
- PostgreSQL
- Maven

## Menjalankan secara lokal

### 1. Siapkan database PostgreSQL
```sql
CREATE DATABASE freelanceflow;
```

### 2. Konfigurasi environment
Salin `.env.example` menjadi `.env` (atau set environment variable). Minimal:
```properties
DB_HOST=localhost
DB_PORT=5432
DB_NAME=freelanceflow
DB_USER=postgres
DB_PASSWORD=postgres
APP_PORT=8080

ADMIN_USERNAME=admin
ADMIN_PASSWORD=admin123
ADMIN_FULLNAME=Administrator
```

Opsional untuk AI eksternal (OpenAI-compatible):
```properties
OPENAI_ENDPOINT=https://api.openai.com/v1/chat/completions
OPENAI_KEY=sk-...
OPENAI_MODEL=gpt-4o-mini
```
> Jika `OPENAI_ENDPOINT/KEY` kosong, fitur AI tetap berjalan memakai analisis lokal (fallback) sehingga aplikasi tetap bisa didemokan.

### 3. Jalankan
```bash
./mvnw spring-boot:run
```
Windows:
```powershell
.\mvnw.cmd spring-boot:run
```

Buka: http://localhost:8080

Login: `admin` / `admin123`

## Struktur
```
src/main/java/com/freelanceflow/
  config/        # konfigurasi, schema init, auth interceptor
  controller/    # web controllers
  model/         # entity/model
  repository/    # JDBC repositories
  service/       # business logic (auth, invoice, dashboard, AI brief)
src/main/resources/
  templates/     # Thymeleaf views
  static/css     # styling
  static/js      # interaksi (kalkulasi invoice, copy reminder)
```

## Catatan
- Password di-hash dengan BCrypt.
- Skema tabel dibuat otomatis saat aplikasi start (`CREATE TABLE IF NOT EXISTS`).
- Data utama disimpan di PostgreSQL sehingga tetap ada setelah restart.
