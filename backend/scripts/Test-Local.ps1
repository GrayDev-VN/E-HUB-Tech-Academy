param(
    [Parameter(Mandatory)]
    [string]$VideoFile
)

$ErrorActionPreference = 'Stop'
$video = Get-Item -LiteralPath $VideoFile
if ($video.PSIsContainer -or $video.Extension -ne '.webm' -or $video.Length -le 16) {
    throw 'Specify a WebM video fixture larger than 16 bytes.'
}

$backend = Split-Path $PSScriptRoot -Parent
$root = Split-Path $backend -Parent
$compose = @('compose', '--project-directory', $root, '-f', (Join-Path $root 'docker-compose.yaml'))
$suffix = [Guid]::NewGuid().ToString('N').Substring(0, 12)
$database = "ehub_refactor_test_$suffix"
$bucket = "ehub-media-test-$suffix"

$dockerEndpoint = $env:DOCKER_HOST
if (-not $dockerEndpoint) {
    $dockerEndpoint = docker context inspect --format '{{.Endpoints.docker.Host}}'
    if ($LASTEXITCODE -ne 0) { throw 'Cannot inspect the active Docker context.' }
}
if ($dockerEndpoint -notmatch '^(?:npipe|unix)://') {
    throw 'Select the local Docker Desktop context before running the test suite.'
}

function Get-ComposeValue {
    param([string[]]$Arguments)
    $value = & docker @compose @Arguments
    if ($LASTEXITCODE -ne 0 -or -not $value) {
        throw 'Cannot read local Docker Compose configuration. Start PostgreSQL and MinIO first.'
    }
    return ($value | Out-String).Trim()
}

function Get-PublishedPort {
    param([string]$Service, [string]$ContainerPort)
    $binding = Get-ComposeValue -Arguments @('port', $Service, $ContainerPort)
    if ($binding -notmatch ':(\d+)\s*$') {
        throw "Cannot find a published port for $Service."
    }
    return $Matches[1]
}

$postgresPort = Get-PublishedPort -Service postgres -ContainerPort 5432
$minioPort = Get-PublishedPort -Service minio -ContainerPort 9000
$dbUser = Get-ComposeValue -Arguments @('exec', '-T', 'postgres', 'printenv', 'POSTGRES_USER')
$psql = $compose + @('exec', '-T', 'postgres', 'psql', '-X', '-v', 'ON_ERROR_STOP=1', '-U', $dbUser)

$secretBytes = New-Object byte[] 32
$random = [System.Security.Cryptography.RandomNumberGenerator]::Create()
try { $random.GetBytes($secretBytes) } finally { $random.Dispose() }

$testEnvironment = @{
    SPRING_DATASOURCE_URL = "jdbc:postgresql://localhost:$postgresPort/$database"
    SPRING_DATASOURCE_HIKARI_JDBC_URL = "jdbc:postgresql://localhost:$postgresPort/$database"
    SPRING_DATASOURCE_USERNAME = $dbUser
    SPRING_DATASOURCE_PASSWORD = Get-ComposeValue -Arguments @('exec', '-T', 'postgres', 'printenv', 'POSTGRES_PASSWORD')
    MINIO_ENDPOINT = "http://localhost:$minioPort"
    MINIO_ROOT_USER = Get-ComposeValue -Arguments @('exec', '-T', 'minio', 'printenv', 'MINIO_ROOT_USER')
    MINIO_ROOT_PASSWORD = Get-ComposeValue -Arguments @('exec', '-T', 'minio', 'printenv', 'MINIO_ROOT_PASSWORD')
    MINIO_BUCKET = $bucket
    EHUB_MEDIA_TEST_VIDEO = $video.FullName
    EHUB_JWT_SECRET_BASE64 = [Convert]::ToBase64String($secretBytes)
    PAYOS_ENABLED = 'false'
    APP_PAYOS_ENABLED = 'false'
    EHUB_MAIL_FROM = 'test@example.invalid'
    SPRING_MAIL_HOST = '127.0.0.1'
    SPRING_MAIL_PORT = '1'
}
$previousEnvironment = @{}
$created = $false

Push-Location $backend
try {
    & docker @psql -d postgres -c "CREATE DATABASE $database"
    if ($LASTEXITCODE -ne 0) { throw "Cannot create $database." }
    $created = $true

    # PowerShell 5.1 otherwise sends non-ASCII seed text through a lossy encoding.
    $OutputEncoding = [System.Text.UTF8Encoding]::new($false)
    $schema = Get-ChildItem -LiteralPath (Join-Path $backend 'src/main/resources/db/manual') -Filter 'V*.sql' |
        Sort-Object { [int]($_.Name -replace '^V(\d+).*$', '$1') }
    foreach ($file in $schema) {
        Get-Content -LiteralPath $file.FullName -Encoding UTF8 -Raw | & docker @psql -d $database
        if ($LASTEXITCODE -ne 0) { throw "Schema setup failed in $($file.Name)." }
    }

    foreach ($name in $testEnvironment.Keys) {
        $previousEnvironment[$name] = [Environment]::GetEnvironmentVariable($name, 'Process')
        [Environment]::SetEnvironmentVariable($name, $testEnvironment[$name], 'Process')
    }

    & .\gradlew.bat test
    if ($LASTEXITCODE -ne 0) { throw 'Gradle tests failed. See backend/build/reports/tests/test/index.html.' }

    $summary = @{ tests = 0; failures = 0; errors = 0; skipped = 0 }
    foreach ($report in Get-ChildItem -Path 'build/test-results/test/TEST-*.xml') {
        $suite = ([xml](Get-Content -LiteralPath $report.FullName -Raw)).testsuite
        foreach ($key in @($summary.Keys)) { $summary[$key] += [int]$suite.$key }
    }
    Write-Output "Tests: $($summary.tests), failures: $($summary.failures), errors: $($summary.errors), skipped: $($summary.skipped)"
    if ($summary.tests -eq 0 -or $summary.skipped -gt 0) { throw 'Expected the full suite, including the MinIO tests.' }
} finally {
    foreach ($name in $previousEnvironment.Keys) {
        [Environment]::SetEnvironmentVariable($name, $previousEnvironment[$name], 'Process')
    }
    Pop-Location
    if ($created) {
        & docker @psql -d postgres -c "DROP DATABASE $database"
        if ($LASTEXITCODE -ne 0) { Write-Warning "Could not remove temporary database $database." }
    }
}
