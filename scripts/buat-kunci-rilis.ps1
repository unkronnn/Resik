# Membuat kunci rilis Android. Password diketik sendiri dan hanya tersimpan di android-client/keystore.properties (tidak ikut git).
param([string]$Keytool = "keytool")
$ErrorActionPreference = "Stop"
$android = Join-Path (Split-Path $PSScriptRoot) "android-client"
$kunci = Join-Path $android "resik-release-key.jks"
$isi = Join-Path $android "keystore.properties"
if ((Test-Path $kunci) -or (Test-Path $isi)) { throw "Kunci rilis sudah ada. Skrip ini tidak pernah menimpanya." }

function Read-Sandi($tanya) {
    $p = [Runtime.InteropServices.Marshal]::SecureStringToBSTR((Read-Host $tanya -AsSecureString))
    try { [Runtime.InteropServices.Marshal]::PtrToStringBSTR($p) } finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($p) }
}
$sandi = Read-Sandi "Password kunci rilis (huruf dan angka, minimal 12)"
if ($sandi -notmatch '^[A-Za-z0-9]{12,}$') { throw "Pakai huruf dan angka saja, minimal 12 karakter." }
if ($sandi -cne (Read-Sandi "Ulangi password")) { throw "Password tidak sama." }

# Lewat variabel lingkungan supaya password tidak terlihat di daftar proses.
$env:RESIK_KUNCI = $sandi
try {
    & $Keytool -genkeypair -keystore $kunci -storetype PKCS12 -alias resik -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=Resik" -storepass:env RESIK_KUNCI -keypass:env RESIK_KUNCI
    if ($LASTEXITCODE -ne 0) { throw "keytool gagal." }
    [IO.File]::WriteAllText($isi, "storeFile=resik-release-key.jks`nstorePassword=$sandi`nkeyAlias=resik`nkeyPassword=$sandi`n")
    Write-Host "Kunci rilis jadi. SHA-1 untuk login Google:"
    & $Keytool -list -v -keystore $kunci -alias resik -storepass:env RESIK_KUNCI | Select-String "SHA1:"
} finally { Remove-Item Env:RESIK_KUNCI }
Write-Host "Simpan resik-release-key.jks dan password-nya di dua tempat berbeda."
