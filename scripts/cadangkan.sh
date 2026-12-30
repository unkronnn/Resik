#!/bin/sh
# Dijalankan di dalam kontainer "cadangan". Pakai: cadangkan.sh harian | sekali
set -eu
umask 077
TUJUAN=/cadangan

cadangkan() {
    nama="$TUJUAN/resik-$(date +%Y%m%d-%H%M%S).dump"
    # Ditulis ke nama sementara dulu, jadi cadangan yang terpotong tidak pernah terlihat seperti cadangan utuh.
    if pg_dump -Fc -f "$nama.sementara" && pg_restore -l "$nama.sementara" > /dev/null; then
        mv "$nama.sementara" "$nama"
        echo "Cadangan selesai: $nama"
        # Yang lama dibuang hanya setelah yang baru berhasil.
        find "$TUJUAN" -name "resik-*.dump" -mtime "+${SIMPAN_HARI:-14}" -delete
    else
        rm -f "$nama.sementara"
        echo "CADANGAN GAGAL" >&2
        return 1
    fi
}

case "${1:-harian}" in
    sekali) cadangkan ;;
    harian) while true; do if cadangkan; then sleep 86400; else sleep 600; fi; done ;;
    *) echo "Pakai: harian atau sekali" >&2; exit 2 ;;
esac
