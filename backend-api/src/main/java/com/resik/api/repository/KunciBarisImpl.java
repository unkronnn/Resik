package com.resik.api.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;

import java.util.Optional;

abstract class KunciBarisImpl<T> implements KunciBaris<T> {

    @PersistenceContext
    private EntityManager em;
    private final Class<T> jenis;

    KunciBarisImpl(Class<T> jenis) { this.jenis = jenis; }

    @Override
    public Optional<T> findByIdForUpdate(Long id) {
        // Perubahan yang belum tersimpan di transaksi ini ditulis dulu supaya tidak hilang saat dibaca ulang.
        em.flush();
        T isi = em.find(jenis, id);
        if (isi == null) return Optional.empty();
        em.refresh(isi, LockModeType.PESSIMISTIC_WRITE);
        return Optional.of(isi);
    }
}
