package com.resik.api.service;

import com.resik.api.entity.Berkas;
import com.resik.api.repository.BerkasRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.UUID;

/**
 * Gambar selalu didekode lalu dikodekan ulang menjadi JPEG: berkas yang bukan gambar ditolak,
 * sedangkan metadata EXIF (termasuk lokasi GPS) dan muatan tersembunyi ikut terbuang.
 */
@Service
public class BerkasService {

    private static final int SISI_MAKS = 1280;
    private static final long PIKSEL_MAKS = 40_000_000L;

    private final BerkasRepository repo;

    public BerkasService(BerkasRepository repo) {
        this.repo = repo;
    }

    @Transactional
    public UUID simpan(Long pemilikId, byte[] mentah) {
        if (mentah == null || mentah.length == 0) throw new IllegalArgumentException("Berkas gambar kosong");
        byte[] jpeg = keJpeg(mentah);
        return repo.save(new Berkas(UUID.randomUUID(), pemilikId, "image/jpeg", jpeg)).getId();
    }

    /** Memastikan pengguna hanya menautkan foto yang ia unggah sendiri. */
    public UUID pastikanMilik(UUID id, Long pemilikId) {
        if (id == null) return null;
        if (!repo.existsByIdAndPemilikId(id, pemilikId)) throw new IllegalArgumentException("Foto tidak ditemukan");
        return id;
    }

    private byte[] keJpeg(byte[] mentah) {
        try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(mentah))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) throw new IllegalArgumentException("Berkas harus berupa gambar JPG atau PNG");
            ImageReader reader = readers.next();
            try {
                reader.setInput(in, true, true);
                // Ukuran dibaca dari header dulu supaya "bom gambar" tidak menghabiskan memori.
                int w = reader.getWidth(0);
                int h = reader.getHeight(0);
                if ((long) w * h > PIKSEL_MAKS) throw new IllegalArgumentException("Resolusi gambar terlalu besar");
                BufferedImage asal = reader.read(0);
                double skala = Math.min(1.0, (double) SISI_MAKS / Math.max(w, h));
                int tw = Math.max(1, (int) Math.round(w * skala));
                int th = Math.max(1, (int) Math.round(h * skala));
                BufferedImage hasil = new BufferedImage(tw, th, BufferedImage.TYPE_INT_RGB);
                Graphics2D g = hasil.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g.drawImage(asal, 0, 0, tw, th, Color.WHITE, null);
                g.dispose();
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                ImageIO.write(hasil, "jpg", out);
                return out.toByteArray();
            } finally {
                reader.dispose();
            }
        } catch (IOException e) {
            throw new IllegalArgumentException("Berkas gambar rusak atau tidak didukung");
        }
    }
}
