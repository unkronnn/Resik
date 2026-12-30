#!/bin/bash
# Memperbarui server Resik yang sudah berjalan. Jalankan di server: sudo bash perbarui-server.sh [branch]
# Migrasi dicoba dulu di salinan database. Bila pergantian versi gagal, versi dan data lama dikembalikan.
set -Eeuo pipefail

REF="${1:-main}"
REPO="https://github.com/unkronnn/Resik.git"
CAP="$(date +%Y%m%d-%H%M%S)"
UJI_DB="resik_uji_migrasi"
UJI_API="resik_uji_api"
TAHAP="periksa"
COMMIT_LAMA=""

berhenti() { echo "BERHENTI: $*" >&2; exit 1; }
[ "$(id -u)" = 0 ] || berhenti "jalankan dengan sudo"

# SSH yang terputus di tengah jalan tidak boleh meninggalkan server setengah jadi.
trap '' HUP PIPE
LOG="/var/log/resik-perbarui-$CAP.log"
(umask 077; : > "$LOG")
exec > >(tee -a "$LOG") 2>&1

sql() { docker exec -i resik_db psql -v ON_ERROR_STOP=1 -qAt -U resik -d "${1}"; }
tunggu() { # url, jumlah percobaan
    local i
    for ((i = 0; i < $2; i++)); do
        if curl -fsS -m 5 "$1" > /dev/null 2>&1; then return 0; fi
        sleep 4
    done
    return 1
}
g() { sudo -u "$PEMILIK" -H git -C "$DIR" "$@"; }
bersihkan_uji() {
    docker rm -f "$UJI_API" > /dev/null 2>&1 || true
    echo "DROP DATABASE IF EXISTS $UJI_DB WITH (FORCE);" | sql postgres > /dev/null 2>&1 || true
}

kembalikan() {
    set +e
    echo "== Mengembalikan versi lama"
    docker logs --tail 40 resik_api
    docker rm -f resik_api resik_cadangan > /dev/null 2>&1
    docker start resik_db > /dev/null 2>&1
    for _ in $(seq 1 20); do docker exec resik_db pg_isready -U resik > /dev/null 2>&1 && break; sleep 2; done
    # Database yang gagal tidak dihapus, hanya diganti namanya.
    if sql postgres <<SQL
SELECT pg_terminate_backend(pid) FROM pg_stat_activity WHERE datname = 'resik';
ALTER DATABASE resik RENAME TO "resik_gagal_$CAP";
CREATE DATABASE resik;
SQL
    then
        docker exec -i resik_db pg_restore -U resik -d resik --exit-on-error < "$DUMP" || echo "PEMULIHAN DATA GAGAL. Cadangan: $DUMP"
    else
        echo "PEMULIHAN DATA GAGAL. Cadangan: $DUMP"
    fi
    echo "ALTER USER resik PASSWORD '$SANDI_LAMA';" | sql postgres
    g reset -q --keep "$COMMIT_LAMA"
    docker tag "resik-lama:$CAP" "$NAMA_IMAGE"
    docker compose up -d --no-build --force-recreate db api
    if tunggu http://127.0.0.1:8081/api/sampah 45; then echo "Versi lama sudah hidup lagi."; else echo "VERSI LAMA BELUM MENJAWAB. Kirim $LOG"; fi
}
selesai() {
    local kode=$?
    trap - EXIT
    if [ "$kode" != 0 ]; then
        case "$TAHAP" in
            ganti) kembalikan ;;
            uji)
                docker logs --tail 40 "$UJI_API" 2> /dev/null || true
                bersihkan_uji
                docker start resik_api > /dev/null || true
                g reset -q --keep "$COMMIT_LAMA" || true
                echo "Gagal sebelum pergantian. Layanan dan data yang berjalan tidak berubah." ;;
            *) echo "Belum ada yang berubah." ;;
        esac
        echo "Catatan lengkap: $LOG"
    fi
    exit "$kode"
}
trap selesai EXIT
trap 'exit 130' INT TERM

echo "== 1/6 Memeriksa server"
for p in docker git curl openssl; do command -v "$p" > /dev/null || berhenti "$p belum terpasang"; done
docker compose version > /dev/null || berhenti "docker compose belum terpasang"
[ "$(docker inspect -f '{{.State.Running}}' resik_api 2> /dev/null)" = true ] || berhenti "kontainer resik_api tidak berjalan di server ini"
[ "$(docker inspect -f '{{.State.Running}}' resik_db 2> /dev/null)" = true ] || berhenti "kontainer resik_db tidak berjalan"
DIR="$(docker inspect -f '{{index .Config.Labels "com.docker.compose.project.working_dir"}}' resik_api)"
[ -d "$DIR/.git" ] || berhenti "folder '$DIR' bukan salinan git"
cd "$DIR"
PEMILIK="$(stat -c %U "$DIR")"
if [ -n "$(g status --porcelain --untracked-files=no)" ]; then
    g status --short --untracked-files=no
    berhenti "ada berkas yang diubah langsung di server (daftar di atas)"
fi
[ "$(df -Pm "$DIR" | awk 'NR==2 {print $4}')" -ge 3000 ] || berhenti "ruang disk kurang dari 3 GB"
COMMIT_LAMA="$(g rev-parse HEAD)"
NAMA_IMAGE="$(docker inspect -f '{{.Config.Image}}' resik_api)"
SANDI_LAMA="$(docker inspect -f '{{range .Config.Env}}{{println .}}{{end}}' resik_api | sed -n 's/^DATABASE_PASSWORD=//p')"
[[ "$SANDI_LAMA" =~ ^[A-Za-z0-9_-]+$ ]] || berhenti "password database lama tidak terbaca"
WARGA="$(echo 'SELECT count(*) FROM users;' | sql resik)"
echo "Folder $DIR, commit ${COMMIT_LAMA:0:7}, $WARGA akun"

echo "== 2/6 Mencadangkan database"
mkdir -p "$DIR/cadangan"
chmod 700 "$DIR/cadangan"
DUMP="$DIR/cadangan/sebelum-$CAP.dump"
docker exec resik_db pg_dump -Fc -U resik resik > "$DUMP"
docker exec -i resik_db pg_restore -l < "$DUMP" > /dev/null
echo "Tersimpan di $DUMP"

echo "== 3/6 Mengambil versi baru dan membangunnya (beberapa menit)"
docker tag "$(docker inspect -f '{{.Image}}' resik_api)" "resik-lama:$CAP"
TAHAP="uji"
g fetch -q "$REPO" "$REF"
g merge -q --ff-only FETCH_HEAD
if [ ! -f .env ]; then
    install -m 600 /dev/null .env
    printf "DB_PASSWORD=%s\nJWT_SECRET=%s\n" "$(openssl rand -hex 24)" "$(openssl rand -hex 48)" > .env
    chown "$PEMILIK" .env
    echo "Berkas .env dibuat dengan rahasia acak."
fi
SANDI_BARU="$(sed -n 's/^DB_PASSWORD=//p' .env | tail -n 1 | tr -d '\r')"
[[ "$SANDI_BARU" =~ ^[A-Za-z0-9_-]{16,}$ ]] || berhenti "DB_PASSWORD di .env harus huruf dan angka, minimal 16 karakter"
docker compose config --quiet
docker compose build --quiet api

echo "== 4/6 Mencoba migrasi di salinan database"
bersihkan_uji
echo "CREATE DATABASE $UJI_DB;" | sql postgres
docker exec -i resik_db pg_restore -U resik -d "$UJI_DB" --exit-on-error < "$DUMP"
docker compose run -d --no-deps --name "$UJI_API" \
    -e DATABASE_URL="jdbc:postgresql://db:5432/$UJI_DB" -e DATABASE_PASSWORD="$SANDI_LAMA" \
    -e MIDTRANS_SERVER_KEY= api > /dev/null
IP_UJI="$(docker inspect -f '{{range .NetworkSettings.Networks}}{{.IPAddress}}{{end}}' "$UJI_API")"
tunggu "http://$IP_UJI:8080/api/pengaturan/publik" 45 || berhenti "versi baru tidak menyala dengan salinan data"
[ "$(echo 'SELECT count(*) FROM users;' | sql "$UJI_DB")" -ge "$WARGA" ] || berhenti "jumlah akun berkurang setelah migrasi"
bersihkan_uji
echo "Migrasi aman."

echo "== 5/6 Mengganti versi (API mati sebentar)"
docker stop resik_api > /dev/null
if ! { docker exec resik_db pg_dump -Fc -U resik resik > "$DUMP.akhir" && docker exec -i resik_db pg_restore -l < "$DUMP.akhir" > /dev/null; }; then
    docker start resik_api > /dev/null
    berhenti "cadangan terakhir gagal"
fi
mv "$DUMP.akhir" "$DUMP"
TAHAP="ganti"
echo "ALTER USER resik PASSWORD '$SANDI_BARU';" | sql postgres
docker compose up -d

echo "== 6/6 Memastikan API hidup"
tunggu http://127.0.0.1:8081/api/pengaturan/publik 45 || berhenti "API versi baru tidak menjawab"
[ "$(echo 'SELECT count(*) FROM users;' | sql resik)" -ge "$WARGA" ] || berhenti "jumlah akun berkurang"
TAHAP="beres"
docker compose ps
echo
echo "BERHASIL. Resik berjalan di commit $(g rev-parse --short HEAD)."
echo "Cadangan sebelum pembaruan: $DUMP"
