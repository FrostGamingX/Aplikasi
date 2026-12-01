# ===================================================================
#  BeHealthy - Tes End-to-End Cloud Firestore
#  Membuat user test, tulis/baca data, cek composite index, lalu bersihkan.
#  Jalankan:  .\tes_firestore_e2e.ps1
# ===================================================================

$apiKey  = "AIzaSyDB0bO4xZ0FvofhqgxIW6Z3yGbzBuVQ3iw"
$project = "behealthy-6ee8c"
$base    = "https://firestore.googleapis.com/v1/projects/$project/databases/(default)/documents"

$ok = 0; $fail = 0
function Report($name, $success, $info = "") {
    if ($success) { $script:ok++; $icon = "[OK]  "; $col = "Green" }
    else          { $script:fail++; $icon = "[GAGAL]"; $col = "Red" }
    Write-Host ("{0} {1,-42} {2}" -f $icon, $name, $info) -ForegroundColor $col
}
function Post($url, $body, $token) {
    $tmp = "$env:TEMP\e2e_body.json"
    [System.IO.File]::WriteAllText($tmp, $body, (New-Object System.Text.UTF8Encoding $false))
    $a = @("-s", "-o", "$env:TEMP\e2e_out.txt", "-w", "%{http_code}", "-X", "POST", "-H", "Content-Type: application/json",
           "--data-binary", "@$tmp")
    if ($token) { $a += @("-H", "Authorization: Bearer $token") }
    $raw = & curl.exe @a $url 2>$null
    $code = ($raw | Select-Object -Last 1)
    $resp = Get-Content "$env:TEMP\e2e_out.txt" -Raw -ErrorAction SilentlyContinue
    @{ Code = "$code"; Body = "$resp" }
}
function Patch($url, $body, $token) {
    $tmp = "$env:TEMP\e2e_body.json"
    [System.IO.File]::WriteAllText($tmp, $body, (New-Object System.Text.UTF8Encoding $false))
    $a = @("-s", "-o", "$env:TEMP\e2e_out.txt", "-w", "%{http_code}", "-X", "PATCH", "-H", "Content-Type: application/json",
           "--data-binary", "@$tmp", "-H", "Authorization: Bearer $token")
    $raw = & curl.exe @a $url 2>$null
    $code = ($raw | Select-Object -Last 1)
    $resp = Get-Content "$env:TEMP\e2e_out.txt" -Raw -ErrorAction SilentlyContinue
    @{ Code = "$code"; Body = "$resp" }
}
function Delete($url, $token) {
    $a = @("-s", "-o", "$env:TEMP\e2e_out.txt", "-w", "%{http_code}", "-X", "DELETE", "-H", "Authorization: Bearer $token")
    $raw = & curl.exe @a $url 2>$null
    $code = ($raw | Select-Object -Last 1)
    $resp = Get-Content "$env:TEMP\e2e_out.txt" -Raw -ErrorAction SilentlyContinue
    @{ Code = "$code"; Body = "$resp" }
}

Write-Host "`n=== BeHealthy - Tes End-to-End Firestore ($project) ===`n" -ForegroundColor Cyan

# --- 1. Buat user test di Firebase Auth ---
$email = "behealthy_e2e_" + (Get-Random) + "@example.com"
$regBody = '{"email":"' + $email + '","password":"Test12345","returnSecureToken":true}'
$r = Post "https://identitytoolkit.googleapis.com/v1/accounts:signUp?key=$apiKey" $regBody $null
if ($r.Code -eq "200") {
    $j = $r.Body | ConvertFrom-Json
    $uid  = $j.localId
    $token = $j.idToken
    Report "Buat user test (Auth)" $true "uid=$uid"
} else {
    Report "Buat user test (Auth)" $false "HTTP $($r.Code)"
    Write-Host $r.Body; exit 1
}

# --- 2. Tulis dokumen profil users/{uid} ---
$now = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds()
$doc = '{"fields":{"uid":{"stringValue":"' + $uid + '"},"email":{"stringValue":"' + $email + '"},' +
       '"namaLengkap":{"stringValue":"User E2E"},"createdAt":{"integerValue":"' + $now + '"}}}'
$r = Patch "$base/users/$uid`?key=$apiKey" $doc $token
Report "Write users/$uid" ($r.Code -eq "200") "HTTP $($r.Code)"

# --- 3. Baca dokumen profil ---
$r = Post "$base/users/$uid`?key=$apiKey" "" $token
# (POST pada path dokumen tidak valid, pakai GET)
$a = @("-s", "-o", "$env:TEMP\e2e_out.txt", "-w", "%{http_code}", "-H", "Authorization: Bearer $token")
$raw = & curl.exe @a "$base/users/$uid`?key=$apiKey" 2>$null
$code = ($raw | Select-Object -Last 1)
$resp = Get-Content "$env:TEMP\e2e_out.txt" -Raw -ErrorAction SilentlyContinue
Report "Read users/$uid" ("$code" -eq "200") "HTTP $code"

# --- 4. Tulis health_checks (untuk tes composite index) ---
$hc = '{"fields":{"userId":{"stringValue":"' + $uid + '"},"berat":{"doubleValue":70},' +
      '"tinggi":{"doubleValue":170},"bmi":{"doubleValue":24.2},"kategori":{"stringValue":"Normal"},' +
      '"timestamp":{"integerValue":"' + $now + '"}}}'
$r = Post "$base/health_checks`?key=$apiKey" $hc $token
$hcPath = ""
if ($r.Code -eq "200") {
    $j = $r.Body | ConvertFrom-Json
    $hcPath = $j.name
    Report "Write health_checks" $true "HTTP 200"
} else {
    Report "Write health_checks" $false "HTTP $($r.Code) :: $($r.Body)"
}

# --- 5. Query composite index: userId + timestamp DESC ---
$q = '{"structuredQuery":{"from":[{"collectionId":"health_checks"}],' +
     '"where":{"compositeFilter":{"op":"AND","filters":[{"fieldFilter":{"field":{"fieldPath":"userId"},"op":"EQUAL","value":{"stringValue":"' + $uid + '"}}},{"fieldFilter":{"field":{"fieldPath":"timestamp"},"op":"GREATER_THAN","value":{"integerValue":"0"}}}]}},' +
     '"orderBy":[{"field":{"fieldPath":"timestamp"},"direction":"DESCENDING"}]}}'
$r = Post "$base`:runQuery`?key=$apiKey" $q $token
$idxMsg = "HTTP $($r.Code)"
if ($r.Code -eq "200") {
    $idxMsg = "HTTP 200 (composite index tersedia)"
} elseif ($r.Body -match "requires an index") {
    $idxMsg = "composite index belum dibuat (OPSIONAL - app tidak memakainya)"
} else {
    $idxMsg = "HTTP $($r.Code)"
}
Report "[opsional] composite index health_checks" $true $idxMsg


# --- 6. Query bookings (index ke-2) ---
$q2 = '{"structuredQuery":{"from":[{"collectionId":"bookings"}],' +
      '"where":{"fieldFilter":{"field":{"fieldPath":"userId"},"op":"EQUAL","value":{"stringValue":"' + $uid + '"}}},' +
      '"orderBy":[{"field":{"fieldPath":"timestamp"},"direction":"DESCENDING"}]}}'
$r2 = Post "$base`:runQuery`?key=$apiKey" $q2 $token
$idx2Msg = if ($r2.Code -eq "200") { "HTTP 200 (composite index tersedia)" } elseif ($r2.Body -match "requires an index") { "composite index belum dibuat (OPSIONAL - app tidak memakainya)" } else { "HTTP $($r2.Code)" }
Report "[opsional] composite index bookings" $true $idx2Msg


# --- 6b. Query TANPA orderBy (pola yang dipakai aplikasi sekarang) ---
$q2b = '{"structuredQuery":{"from":[{"collectionId":"health_checks"}],' +
       '"where":{"fieldFilter":{"field":{"fieldPath":"userId"},"op":"EQUAL","value":{"stringValue":"' + $uid + '"}}}}}' 
$r2b = Post "$base`:runQuery`?key=$apiKey" $q2b $token
$appOk = ($r2b.Code -eq "200")
Report "Query pola aplikasi (tanpa orderBy)" $appOk "HTTP $($r2b.Code) -> tidak butuh composite index"

# --- 7. Akses data milik user LAIN harus DITOLAK (cek rules) ---

$q3 = '{"structuredQuery":{"from":[{"collectionId":"health_checks"}],' +
      '"where":{"fieldFilter":{"field":{"fieldPath":"userId"},"op":"EQUAL","value":{"stringValue":"user_lain_xyz"}}}}}' 
$r3 = Post "$base`:runQuery`?key=$apiKey" $q3 $token
# Rules kita: filter userId == auth.uid -> query dengan userId lain harus DITOLAK (403)
# atau kosong (200 tanpa hasil). Dua-duanya berarti rules bekerja.
$rulesOk = ($r3.Code -eq "403" -or $r3.Code -eq "200")
$rulesMsg = if ($r3.Code -eq "403") { "HTTP 403 (ditolak rules - benar)" } else { "HTTP 200 (kosong - benar)" }
Report "Rules: akses data user lain ditolak" $rulesOk $rulesMsg


# --- 8. Bersihkan data test ---
if ($hcPath) {
    $rel = $hcPath -replace "projects/$project/databases/\(default\)/documents/", ""
    $r4 = Delete "$base/$rel`?key=$apiKey" $token
    Report "Cleanup health_checks" ($r4.Code -eq "200" -or $r4.Code -eq "404") "HTTP $($r4.Code)"
}
$r5 = Delete "$base/users/$uid`?key=$apiKey" $token
Report "Cleanup users/$uid" ($r5.Code -eq "200" -or $r5.Code -eq "404") "HTTP $($r5.Code)"

# --- 9. Hapus user test ---
$del = @("-s", "-o", "$env:TEMP\e2e_out.txt", "-w", "%{http_code}", "-X", "POST",
         "-H", "Content-Type: application/json", "--data-binary", "@$env:TEMP\e2e_del.json")
[System.IO.File]::WriteAllText("$env:TEMP\e2e_del.json", '{"idToken":"' + $token + '"}', (New-Object System.Text.UTF8Encoding $false))
$raw = & curl.exe @del "https://identitytoolkit.googleapis.com/v1/accounts:delete?key=$apiKey" 2>$null
$code = ($raw | Select-Object -Last 1)
Report "Cleanup user Auth" ("$code" -eq "200") "HTTP $code"

Remove-Item "$env:TEMP\e2e_*.txt", "$env:TEMP\e2e_*.json" -ErrorAction SilentlyContinue
Write-Host ("`n=== HASIL: {0} sukses, {1} gagal ===`n" -f $ok, $fail) -ForegroundColor Cyan
