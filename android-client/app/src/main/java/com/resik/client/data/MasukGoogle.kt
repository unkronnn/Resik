package com.resik.client.data

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.CancellationException

object MasukGoogle {
    /** Membuka pemilih akun Google dan mengembalikan ID token. Token diperiksa server, bukan di sini. */
    suspend fun token(c: Context, clientId: String): String {
        val nonce = Api.ambil<Nonce>("/auth/google/nonce").nonce
        val opsi = GetSignInWithGoogleOption.Builder(clientId).setNonce(nonce).build()
        val hasil = try {
            CredentialManager.create(c).getCredential(c, GetCredentialRequest.Builder().addCredentialOption(opsi).build()).credential
        } catch (e: GetCredentialCancellationException) {
            throw CancellationException("Dibatalkan pengguna")
        } catch (e: NoCredentialException) {
            throw ApiGalat(0, "Belum ada akun Google di HP ini.")
        } catch (e: GetCredentialException) {
            android.util.Log.w("Resik", "Login Google gagal: ${e.type}")
            throw ApiGalat(0, "Login Google belum bisa dipakai di HP ini. Masuk dengan password dulu.")
        }
        if (hasil !is CustomCredential || hasil.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) throw ApiGalat(0, "Jawaban Google tidak dikenal.")
        return GoogleIdTokenCredential.createFrom(hasil.data).idToken
    }
}