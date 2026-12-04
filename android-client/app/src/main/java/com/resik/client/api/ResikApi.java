package com.resik.client.api;

import com.resik.client.model.AuthResponse;
import com.resik.client.model.LoginRequest;
import com.resik.client.model.RegisterRequest;
import com.resik.client.model.Sampah;
import com.resik.client.model.Penjemputan;
import java.util.List;
import java.util.Map;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.PUT;
import retrofit2.http.Query;

public interface ResikApi {
    @POST("auth/register")
    Call<AuthResponse> register(@Body RegisterRequest request);

    @POST("auth/login")
    Call<AuthResponse> login(@Body LoginRequest request);

    @GET("sampah")
    Call<List<Sampah>> getAllSampah();

    @GET("sampah/search")
    Call<List<Sampah>> searchSampah(@Query("q") String keyword);

    @GET("sampah/kategori/{kategori}")
    Call<List<Sampah>> getSampahByKategori(@Path("kategori") String kategori);

    @POST("penjemputan")
    Call<Penjemputan> createPenjemputan(@Header("Authorization") String token, @Body Map<String, Object> body);

    @GET("penjemputan/my")
    Call<List<Penjemputan>> getMyPenjemputan(@Header("Authorization") String token);

    @GET("penjemputan")
    Call<List<Penjemputan>> getAllPenjemputan();

    @GET("penjemputan/qr/{qrCode}")
    Call<Penjemputan> getPenjemputanByQr(@Path("qrCode") String qrCode);

    @PUT("penjemputan/{id}/status")
    Call<Penjemputan> updatePenjemputanStatus(@Path("id") Long id, @Body Map<String, String> body);

    @POST("penjemputan/{id}/void")
    Call<Penjemputan> voidPenjemputan(@Path("id") Long id);

    @POST("penjemputan/timbang")
    Call<Map<String, Object>> timbangSampah(@Body Map<String, Object> body);

    @GET("user/me")
    Call<Map<String, Object>> getMe(@Header("Authorization") String token);

    @PUT("profil")
    Call<Map<String, Object>> updateProfil(@Header("Authorization") String token, @Body Map<String, String> body);

    @GET("dompet/saldo")
    Call<Map<String, Object>> getSaldo(@Header("Authorization") String token);

    @GET("dompet/riwayat")
    Call<List<Map<String, Object>>> getDompetRiwayat(@Header("Authorization") String token);

    @PUT("dompet/tarik")
    Call<Map<String, Object>> tarikSaldo(@Header("Authorization") String token, @Body Map<String, Object> body);

    @GET("leaderboard")
    Call<List<Map<String, Object>>> getLeaderboard();

    @GET("lokasi")
    Call<List<Map<String, Object>>> getLokasi();

    @GET("edukasi")
    Call<List<Map<String, Object>>> getEdukasi();

    @GET("laporan/lingkungan")
    Call<Map<String, Object>> getLaporanLingkungan(@Query("startDate") String startDate, @Query("endDate") String endDate);

    @GET("notifikasi")
    Call<List<Map<String, Object>>> getNotifikasi(@Header("Authorization") String token);

    @POST("chat")
    Call<Map<String, Object>> sendChat(@Body Map<String, Object> body);

    @GET("chat/{userId}")
    Call<List<Map<String, Object>>> getChats(@Path("userId") Long userId);
}
