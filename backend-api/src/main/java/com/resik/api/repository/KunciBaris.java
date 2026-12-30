package com.resik.api.repository;

import java.util.Optional;

/** Mengunci baris lalu membaca ulang isinya dari database. */
public interface KunciBaris<T> {

    /**
     * Kueri dengan @Lock saja tidak cukup: bila entitasnya sudah pernah dimuat di sesi yang sama, Hibernate mengembalikan
     * salinan lama walau barisnya terkunci, sehingga saldo atau status yang baru diubah permintaan lain bisa tertimpa.
     */
    Optional<T> findByIdForUpdate(Long id);
}
