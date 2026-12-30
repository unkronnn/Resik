package com.resik.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public class PenjemputanDtos {

    public record CreateRequest(
        LocalDate tanggalJemput,
        String waktuJemput,
        String alamat,
        String catatan,
        BigDecimal latitude,
        BigDecimal longitude,
        List<DetailRequest> details,
        Long lokasiId,
        UUID fotoId,
        /** Hanya berlaku untuk staf yang membuatkan penjemputan bagi warga. */
        Long userId
    ) {
        public CreateRequest(LocalDate tanggalJemput, String waktuJemput, String alamat, String catatan,
                             BigDecimal latitude, BigDecimal longitude, List<DetailRequest> details) {
            this(tanggalJemput, waktuJemput, alamat, catatan, latitude, longitude, details, null, null, null);
        }
    }

    public record DetailRequest(
        Long sampahId,
        BigDecimal estimasiBerat
    ) {}

    public record TimbangRequest(
        Long penjemputanId,
        List<TimbangDetail> details,
        UUID fotoBuktiId
    ) {
        public TimbangRequest(Long penjemputanId, List<TimbangDetail> details) {
            this(penjemputanId, details, null);
        }
    }

    /** Isi detailId untuk rincian yang sudah ada, atau sampahId untuk jenis sampah tambahan yang ditemukan petugas. */
    public record TimbangDetail(
        Long detailId,
        BigDecimal beratAktual,
        Long sampahId
    ) {
        public TimbangDetail(Long detailId, BigDecimal beratAktual) {
            this(detailId, beratAktual, null);
        }
    }
}
