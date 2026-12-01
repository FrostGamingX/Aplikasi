# ===================================================================
#  BeHealthy - Script Cek Koneksi Database & API
#  Jalankan:  .\cek_koneksi.ps1
# ===================================================================

$ErrorActionPreference = "Continue"

# Ambil dari local.properties
$localProps = @{}
$lp = Join-Path $PSScriptRoot "local.properties"
if (Test-Path $lp) {
    Get-Content $lp | ForEach-Object {
        if ($_ -match '^\s*([^#=\s]+)\s*=\s*(.*)$') { $localProps[$matches[1]] = $matches[2].Trim() }
    }
}

$projectId   = "behealthy-6ee8c"
$apiKey      = "AIzaSyDB0bO4xZ0FvofhqgxIW6Z3yGbzBuVQ3iw"   # dari app/google-services.json
$newsKey     = if ($localProps.ContainsKey("NEWS_API_KEY")) { $localProps["NEWS_API_KEY"] } else { "" }
$groqKey     = if ($localProps.ContainsKey("GROQ_API_KEY")) { $localProps["GROQ_API_KEY"] } else { "" }
$groqModel   = if ($localProps.ContainsKey("GROQ_MODEL"))   { $localProps["GROQ_MODEL"] } else { "qwen/qwen3.8-27b" }
$geminiKey1  = if ($localProps.ContainsKey("GEMINI_API_KEY")) { $localProps["GEMINI_API_KEY"] } else { "" }
$geminiKey2  = if ($localProps.ContainsKey("GEMINI_SECOND_API_KEY")) { $localProps["GEMINI_SECOND_API_KEY"] } else { "" }
$geminiModel = if ($localProps.ContainsKey("GEMINI_MODEL")) { $localProps["GEMINI_MODEL"] } else { "gemini-3.8-flash" }

function Get-Api {
    param($Url, $Method = "GET", $Body = $null, $Headers = @{})
    $curlArgs = @("-s", "-o", "$env:TEMP\cek_out.txt", "-w", "%{http_code}", "-X", $Method)
    # Argumen dengan spasi perlu dibungkus kutip agar tidak terpecah (Windows PowerShell)
    foreach ($h in $Headers.GetEnumerator()) { $curlArgs += @("-H", "`"$($h.Key): $($h.Value)`"") }

    if ($Body) {
        $tmp = "$env:TEMP\cek_body.json"
        [System.IO.File]::WriteAllText($tmp, $Body, (New-Object System.Text.UTF8Encoding $false))
        $curlArgs += @("-H", "Content-Type: application/json")
        $curlArgs += @("--data-binary", "@$tmp")
    }
    $raw = & curl.exe @curlArgs $Url 2>$null
    $code = ($raw | Select-Object -Last 1)
    $resp = Get-Content "$env:TEMP\cek_out.txt" -Raw -ErrorAction SilentlyContinue
    return @{ Code = "$code"; Body = "$resp" }
}

function Show-Result {
    param($Name, $Code, $Ok, $Detail = "")
    $icon = if ($Ok) { "[OK]  " } else { "[GAGAL]" }
    $color = if ($Ok) { "Green" } else { "Red" }
    Write-Host ("{0} {1,-34} HTTP {2}  {3}" -f $icon, $Name, $Code, $Detail) -ForegroundColor $color
}

function Test-GeminiKey {
    param($Label, $Key)
    if ([string]::IsNullOrWhiteSpace($Key)) {
        Write-Host ("[GAGAL] {0,-34} -        API key tidak diisi" -f $Label) -ForegroundColor Red
        return
    }
    $body = '{"contents":[{"parts":[{"text":"ok"}]}],"generationConfig":{"maxOutputTokens":5}}'
    $r = $null
    # Retry sampai 3x karena Gemini kadang balas 503 "high demand" (bersifat sementara)
    for ($i = 1; $i -le 3; $i++) {
        $r = Get-Api "https://generativelanguage.googleapis.com/v1beta/models/$geminiModel`:generateContent?key=$Key" "POST" $body
        if ($r.Code -eq "200" -or $r.Code -eq "400") { break }   # 400 = key invalid, tidak perlu retry
        Start-Sleep -Seconds 3
    }
    $detail = "model: $geminiModel"
    if ($r.Code -eq "503") { $detail = "503 high demand (server overload sementara)" }
    elseif ($r.Body -match "API_KEY_INVALID" -or $r.Body -match "API key not valid") { $detail = "API key TIDAK valid" }
    elseif ($r.Body -match "no longer available") { $detail = "Model tidak tersedia, ganti GEMINI_MODEL" }
    Show-Result $Label $r.Code ($r.Code -eq "200") $detail
}


Write-Host "`n=== BeHealthy - Cek Koneksi (project: $projectId) ===`n" -ForegroundColor Cyan

# 1. Firestore
$r = Get-Api "https://firestore.googleapis.com/v1/projects/$projectId/databases/(default)/documents/users"
if ($r.Code -eq "404" -and $r.Body -match "does not exist") {
    Show-Result "Cloud Firestore" $r.Code $false "Database (default) BELUM dibuat di project $projectId"
} elseif ($r.Code -eq "403") {
    Show-Result "Cloud Firestore" $r.Code $true "ADA & aktif (403 = rules menolak akses anonim - normal)"
} elseif ($r.Code -eq "200") {
    Show-Result "Cloud Firestore" $r.Code $true "ADA & dapat diakses"
} else {
    Show-Result "Cloud Firestore" $r.Code $false $r.Body
}

# 2. Firebase Auth - Email/Password
$body = '{"email":"cek_koneksi_dummy@example.com","password":"dummy123456","returnSecureToken":true}'
$r = Get-Api "https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=$apiKey" "POST" $body
if ($r.Body -match "PASSWORD_LOGIN_DISABLED") {
    Show-Result "Firebase Auth (email/password)" $r.Code $false "Provider Email/Password NONAKTIF"
} elseif ($r.Body -match "INVALID_LOGIN_CREDENTIALS") {
    Show-Result "Firebase Auth (email/password)" $r.Code $true "AKTIF (email dummy ditolak = normal)"
} else {
    Show-Result "Firebase Auth (email/password)" $r.Code $false $r.Body
}

# 3. News API
$r = Get-Api "https://newsapi.org/v2/everything?q=health&language=id&pageSize=1&apiKey=$newsKey"
Show-Result "NewsAPI (artikel)" $r.Code ($r.Code -eq "200") $(if ($r.Code -eq "200") { "OK" } else { "Gagal" })

# 4. Groq API
$body = "{`"model`":`"$groqModel`",`"messages`":[{`"role`":`"user`",`"content`":`"hi`"}]}"
$r = Get-Api "https://api.groq.com/openai/v1/chat/completions" "POST" $body @{ Authorization = "Bearer $groqKey" }
$detail = "model: $groqModel"
if ($r.Body -match "model_not_found") { $detail = "Model '$groqModel' TIDAK TERSEDIA di akun ini" }
Show-Result "Groq AI (chat dokter)" $r.Code ($r.Code -eq "200") $detail

# 5. Gemini API - 2 key (rotasi otomatis di AiChatService)
Test-GeminiKey "Gemini AI - key utama" $geminiKey1
Test-GeminiKey "Gemini AI - key cadangan" $geminiKey2

Remove-Item "$env:TEMP\cek_out.txt", "$env:TEMP\cek_body.json" -ErrorAction SilentlyContinue
Write-Host ""
