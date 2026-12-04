package com.resik.client.api;

import android.content.Context;
import android.content.SharedPreferences;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import java.util.concurrent.TimeUnit;

public class ApiClient {
    private static final String BASE_URL = "http://43.157.243.87:8081/api/";

    public static String getBaseUrl() {
        return BASE_URL;
    }

    private static ResikApi api;
    private static SharedPreferences prefs;

    public static void init(Context context) {
        prefs = context.getSharedPreferences("resik_prefs", Context.MODE_PRIVATE);

        HttpLoggingInterceptor interceptor = new HttpLoggingInterceptor();
        interceptor.setLevel(HttpLoggingInterceptor.Level.BODY);

        OkHttpClient client = new OkHttpClient.Builder()
                .addInterceptor(chain -> {
                    Request original = chain.request();
                    String token = getToken();
                    if (token != null && !token.isEmpty() && original.header("Authorization") == null) {
                        Request authed = original.newBuilder()
                                .header("Authorization", "Bearer " + token)
                                .build();
                        return chain.proceed(authed);
                    }
                    return chain.proceed(original);
                })
                .addInterceptor(interceptor)
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .build();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        api = retrofit.create(ResikApi.class);
    }

    public static void ensureInit(Context context) {
        if ((api == null || prefs == null) && context != null) {
            init(context.getApplicationContext());
        }
    }

    public static ResikApi getApi() {
        return api;
    }

    public static void saveToken(String token) {
        if (prefs != null) prefs.edit().putString("token", token).apply();
    }

    public static String getToken() {
        return prefs != null ? prefs.getString("token", null) : null;
    }

    public static void saveUserId(Long id) {
        if (prefs != null && id != null) prefs.edit().putLong("userId", id).apply();
    }

    public static Long getUserId() {
        return prefs != null ? prefs.getLong("userId", -1) : -1L;
    }

    public static void saveRole(String role) {
        if (prefs != null && role != null) prefs.edit().putString("role", role).apply();
    }

    public static String getRole() {
        return prefs != null ? prefs.getString("role", "MASYARAKAT") : "MASYARAKAT";
    }

    public static String getAuthHeader() {
        return "Bearer " + getToken();
    }

    public static boolean isLoggedIn() {
        return getToken() != null;
    }

    public static void logout() {
        if (prefs != null) prefs.edit().clear().apply();
    }
}
