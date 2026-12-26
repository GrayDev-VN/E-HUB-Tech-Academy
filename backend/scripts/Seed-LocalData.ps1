param(
    [ValidateRange(1, 65535)][int]$Port = 8080,
    [switch]$ConfirmLocalTestDatabase
)

$ErrorActionPreference = 'Stop'
$backend = Split-Path $PSScriptRoot -Parent
$credentialsPath = Join-Path $backend '.env.seed-accounts'
$api = "http://localhost:$Port/api/v1"

# Đây là script ghi vào PostgreSQL local và cấp role ADMIN cho tài khoản đầu tiên.
# Không chạy nếu Docker context hoặc database chưa được xác nhận là môi trường test.
if (-not $ConfirmLocalTestDatabase) {
    throw 'Chỉ tiếp tục sau khi đã xác nhận PostgreSQL này là local test. Chạy lại với -ConfirmLocalTestDatabase.'
}
$confirmation = Read-Host 'Gõ SEED LOCAL TEST DATABASE để xác nhận database local test'
if ($confirmation -cne 'SEED LOCAL TEST DATABASE') {
    throw 'Không xác nhận. Không ghi dữ liệu.'
}

# Mật khẩu chỉ lưu trong file local đã được .gitignore, không in ra terminal.
$accounts = @()
if (Test-Path -LiteralPath $credentialsPath) {
    try {
        $accounts = @(Get-Content -LiteralPath $credentialsPath -Raw | ConvertFrom-Json)
    } catch {
        throw 'File .env.seed-accounts không phải JSON hợp lệ. Không ghi dữ liệu.'
    }
}

if ($accounts.Count -eq 0) {
    $accounts = foreach ($role in @('admin', 'learner')) {
        $email = Read-Host "Nhập email có thể nhận thư xác thực cho tài khoản $role"
        if ($email -notmatch '^[^\s@]+@[^\s@]+\.[^\s@]+$' -or $email -match '@[^\s@]*\.invalid$') {
            throw 'Cần dùng email test có thể nhận thư xác thực; không dùng example.invalid.'
        }
        $bytes = New-Object byte[] 24
        $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
        $rng.GetBytes($bytes)
        $rng.Dispose()
        [pscustomobject]@{
            email = $email.Trim().ToLowerInvariant()
            password = [Convert]::ToBase64String($bytes)
            displayName = "E-HUB Demo $role"
        }
    }
    if ($accounts[0].email -eq $accounts[1].email) {
        throw 'Admin và learner phải dùng hai email khác nhau. Không ghi dữ liệu.'
    }
    $accounts | ConvertTo-Json | Set-Content -LiteralPath $credentialsPath -Encoding UTF8
}
$accounts = @($accounts)
if ($accounts.Count -ne 2 -or
    $accounts[0].email -notmatch '^[^\s@]+@[^\s@]+\.[^\s@]+$' -or
    $accounts[1].email -notmatch '^[^\s@]+@[^\s@]+\.[^\s@]+$' -or
    $accounts[0].email -eq $accounts[1].email -or
    [string]::IsNullOrWhiteSpace($accounts[0].password) -or
    [string]::IsNullOrWhiteSpace($accounts[1].password)) {
    throw 'Unexpected local seed account file. No changes made.'
}
$adminEmailSql = $accounts[0].email.Replace("'", "''")
$learnerEmailSql = $accounts[1].email.Replace("'", "''")

$ids = @()
foreach ($account in $accounts) {
    try {
        $response = Invoke-WebRequest -UseBasicParsing -Uri "$api/auth/register" -Method Post `
            -ContentType 'application/json' -Body ($account | ConvertTo-Json)
        Write-Output "$($account.email): registration HTTP $($response.StatusCode)"
    } catch {
        if ($null -eq $_.Exception.Response -or [int]$_.Exception.Response.StatusCode -ne 409) { throw }
        Write-Output "$($account.email): already exists; checking credentials."
    }
    Read-Host "Xác thực email $($account.email) bằng nút trong thư, rồi nhấn Enter" | Out-Null
    $login = Invoke-RestMethod -Uri "$api/auth/login" -Method Post -ContentType 'application/json' `
        -Body (@{ email = $account.email; password = $account.password } | ConvertTo-Json)
    $ids += ([guid]$login.result.user.id).ToString()
}

# Bat buoc API va container cung nhin thay hai tai khoan vua dang nhap.
# Chi cap ADMIN cho tai khoan demo; khong doi tai khoan hay mat khau hien co khac.
$sql = @"
BEGIN;
DO `$`$
BEGIN
  IF (SELECT count(*) FROM users WHERE
      (id = '$($ids[0])' AND lower(email) = lower('$adminEmailSql')) OR
      (id = '$($ids[1])' AND lower(email) = lower('$learnerEmailSql'))) <> 2 THEN
    RAISE EXCEPTION 'API and local database do not match';
  END IF;
END;
`$`$;
UPDATE users SET role = 'ADMIN', token_version = token_version + 1, updated_at = CURRENT_TIMESTAMP
WHERE id = '$($ids[0])' AND role <> 'ADMIN';
INSERT INTO categories (id, name, slug, created_at) VALUES
  ('d09206a5-4b56-47cd-978e-1988f13b19ad', 'AI & Data Engineering - Demo', 'demo-ai-data', CURRENT_TIMESTAMP),
  ('ade19575-b8db-4435-9ac4-2b19ff9f5061', 'Frontend - Demo', 'demo-frontend', CURRENT_TIMESTAMP)
ON CONFLICT (slug) DO NOTHING;
COMMIT;
SELECT role, count(*) FROM users GROUP BY role;
SELECT count(*) AS categories FROM categories;
SELECT count(*) AS courses FROM courses;
"@
$sql | docker exec -i ehub-postgres sh -c 'exec psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -v ON_ERROR_STOP=1'
if ($LASTEXITCODE -ne 0) { throw 'Database seed failed.' }

foreach ($account in $accounts) {
    $login = Invoke-RestMethod -Uri "$api/auth/login" -Method Post -ContentType 'application/json' `
        -Body (@{ email = $account.email; password = $account.password } | ConvertTo-Json)
    $headers = @{ Authorization = "Bearer $($login.result.accessToken)" }
    $me = Invoke-RestMethod -Uri "$api/me" -Headers $headers
    Write-Output "$($account.email): login and /me OK, role=$($me.result.role)"
    if ($account.email -eq $accounts[0].email) {
        if ($me.result.role -ne 'ADMIN') { throw 'Admin role missing.' }
        $null = Invoke-RestMethod -Uri "$api/admin/categories" -Headers $headers
        Write-Output 'Admin categories: HTTP 200'
    } else {
        try {
            $null = Invoke-WebRequest -UseBasicParsing -Uri "$api/admin/categories" -Headers $headers
            throw 'Learner unexpectedly accessed admin API.'
        } catch {
            if ($null -eq $_.Exception.Response -or [int]$_.Exception.Response.StatusCode -ne 403) { throw }
            Write-Output 'Learner admin access: HTTP 403 (expected)'
        }
    }
}
Write-Output 'Credentials saved to backend/.env.seed-accounts (ignored by Git).'
