#!/bin/bash
# HTTPS untuk server yang port 80-nya sudah dipakai nginx. Jalankan di server: sudo bash pasang-https.sh api.contoh.id
# Situs lain di nginx tidak diubah. Certbot akan menanyakan email dan persetujuan Let's Encrypt kepada Anda.
set -Eeuo pipefail

DOMAIN="${1:-}"
berhenti() { echo "BERHENTI: $*" >&2; exit 1; }
[ "$(id -u)" = 0 ] || berhenti "jalankan dengan sudo"
[[ "$DOMAIN" =~ ^[a-z0-9-]+(\.[a-z0-9-]+)+$ ]] || berhenti "tulis domainnya, misalnya: sudo bash pasang-https.sh api.contoh.id"

echo "== 1/4 Memeriksa"
command -v nginx > /dev/null || berhenti "nginx tidak ada. Pakai Caddy bawaan Resik, lihat docs/DEPLOY.md"
nginx -t 2> /dev/null || berhenti "konfigurasi nginx yang sekarang sudah bermasalah. Periksa dengan: nginx -t"
curl -fsS -m 10 http://127.0.0.1:8081/api/pengaturan/publik > /dev/null || berhenti "API Resik versi baru tidak menjawab di port 8081"
DIR="$(docker inspect -f '{{index .Config.Labels "com.docker.compose.project.working_dir"}}' resik_api)"
[ -f "$DIR/.env" ] || berhenti "$DIR/.env tidak ditemukan"
IP_DOMAIN="$(getent ahostsv4 "$DOMAIN" | awk 'NR==1 {print $1}')"
IP_SERVER="$(curl -4fsS -m 10 https://api.ipify.org || true)"
[ -n "$IP_DOMAIN" ] || berhenti "$DOMAIN belum punya catatan DNS"
[ -z "$IP_SERVER" ] || [ "$IP_DOMAIN" = "$IP_SERVER" ] || berhenti "$DOMAIN mengarah ke $IP_DOMAIN, bukan ke server ini ($IP_SERVER)"

SITUS="/etc/nginx/sites-available/resik"
AKTIF="/etc/nginx/sites-enabled/resik"
if [ ! -e "$SITUS" ]; then
    if nginx -T 2> /dev/null | grep -Eq "server_name[^;]*[[:space:]]${DOMAIN//./\\.}[[:space:];]"; then berhenti "$DOMAIN sudah dipakai situs lain di nginx"; fi

    echo "== 2/4 Menambahkan $DOMAIN ke nginx"
    cat > "$SITUS" <<NGINX
map \$http_upgrade \$resik_koneksi {
    default upgrade;
    ''      "";
}
server {
    listen 80;
    server_name $DOMAIN;
    client_max_body_size 6m;
    add_header Strict-Transport-Security "max-age=31536000" always;

    location / {
        proxy_pass http://127.0.0.1:8081;
        proxy_http_version 1.1;
        proxy_set_header Host \$host;
        # Ditimpa, bukan ditambah, supaya alamat pengunjung tidak bisa dipalsukan.
        proxy_set_header X-Forwarded-For \$remote_addr;
        proxy_set_header X-Forwarded-Proto \$scheme;
        proxy_set_header Upgrade \$http_upgrade;
        proxy_set_header Connection \$resik_koneksi;
        proxy_read_timeout 3600s;
    }
}
NGINX
    ln -s "$SITUS" "$AKTIF"
    if ! nginx -t; then rm -f "$AKTIF" "$SITUS"; berhenti "konfigurasi baru ditolak dan sudah dihapus lagi"; fi
    systemctl reload nginx
else
    echo "== 2/4 Situs resik sudah ada di nginx, dilewati"
fi

echo "== 3/4 Mengambil sertifikat"
if ! command -v certbot > /dev/null || ! certbot plugins 2> /dev/null | grep -q nginx; then
    apt-get update -qq
    apt-get install -y -qq certbot python3-certbot-nginx
fi
if command -v ufw > /dev/null && ufw status | grep -q '^Status: active' && ! ufw status | grep -Eq '^(443|443/tcp|Nginx Full|Nginx HTTPS) .*ALLOW'; then
    berhenti "firewall ufw belum membuka port 443. Jalankan 'sudo ufw allow 443/tcp', lalu ulangi skrip ini"
fi
certbot --nginx --redirect --keep-until-expiring -d "$DOMAIN"

echo "== 4/4 Memberi tahu API alamat barunya"
isi() { # kunci, nilai
    if grep -q "^$1=" "$DIR/.env"; then sed -i "s|^$1=.*|$1=$2|" "$DIR/.env"; else printf '%s=%s\n' "$1" "$2" >> "$DIR/.env"; fi
}
[ -z "$(tail -c 1 "$DIR/.env")" ] || echo >> "$DIR/.env"
isi PUBLIC_URL "https://$DOMAIN"
isi FORWARD_HEADERS native
cd "$DIR"
docker compose up -d api
for _ in $(seq 1 45); do
    if curl -fsS -m 5 "https://$DOMAIN/api/pengaturan/publik" > /dev/null 2>&1; then
        echo
        echo "BERHASIL. API Resik ada di https://$DOMAIN/api"
        exit 0
    fi
    sleep 4
done
docker compose logs --tail 40 api
berhenti "https://$DOMAIN belum menjawab"
