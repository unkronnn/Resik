#!/bin/bash
set -e

echo "============================================"
echo "  RESIK - Bank Sampah Digital Deployment"
echo "============================================"

REPO_URL="https://github.com/unkronnn/resik.git"
APP_DIR="/opt/resik"

# Install Docker if not present
if ! command -v docker &> /dev/null; then
    echo "[1/6] Installing Docker..."
    curl -fsSL https://get.docker.com | sh
    systemctl enable docker
    systemctl start docker
else
    echo "[1/6] Docker already installed."
fi

# Install docker-compose if not present
if ! docker compose version &> /dev/null; then
    echo "[2/6] Installing Docker Compose plugin..."
    apt-get update -qq && apt-get install -y -qq docker-compose-plugin
else
    echo "[2/6] Docker Compose already installed."
fi

# Clone or pull repo
if [ -d "$APP_DIR" ]; then
    echo "[3/6] Updating existing deployment..."
    cd "$APP_DIR"
    git pull origin main
else
    echo "[3/6] Cloning repository..."
    git clone "$REPO_URL" "$APP_DIR"
    cd "$APP_DIR"
fi

# Rahasia dibuat acak untuk pemasangan baru, tidak pernah ditimpa
if [ ! -f .env ]; then
    if docker volume ls -q | grep -q "resik_pgdata$"; then
        echo "Database lama ditemukan tetapi .env belum ada."
        echo "Ikuti bagian \"Memperbarui server yang sudah berjalan\" di docs/DEPLOY.md."
        exit 1
    fi
    umask 077
    printf "DB_PASSWORD=%s\nJWT_SECRET=%s\n" "$(openssl rand -hex 24)" "$(openssl rand -hex 48)" > .env
    echo "Berkas .env dibuat dengan rahasia acak."
fi

# Build and start
echo "[4/6] Building and starting containers..."
docker compose config --quiet
docker compose build
docker compose up -d

# Wait for health
echo "[5/6] Waiting for API to start..."
sleep 15

# Health check
echo "[6/6] Health check..."
if curl -s http://localhost:8081/api/sampah | grep -q "id"; then
    echo ""
    echo "============================================"
    echo "  DEPLOYMENT BERHASIL!"
    echo "============================================"
    echo "  API: port 8081, jalur /api"
    echo "  PostgreSQL: localhost:5433, hanya dari dalam server"
    echo "============================================"
else
    echo "  Waiting for API..."
    sleep 15
    if curl -s http://localhost:8081/api/sampah | grep -q "id"; then
        echo "  API is now running!"
    else
        echo "  WARNING: API might still be starting. Check: docker compose logs"
    fi
fi
