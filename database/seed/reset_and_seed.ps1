<#
.SYNOPSIS
    Resets all BlueMoon development business tables and seeds a clean, consistent dataset.
    NEVER run against a production database.
#>
$ErrorActionPreference = 'Stop'

$repoRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$envFile = Join-Path $repoRoot 'backend\.env'
$seedSql = Join-Path $PSScriptRoot 'dev_seed.sql'

if (-not (Test-Path $envFile)) {
    throw "Missing backend/.env file at $envFile"
}

Get-Content $envFile | Where-Object { $_ -match '^\s*[^#].*=' } | ForEach-Object {
    $k, $v = $_ -split '=', 2
    [Environment]::SetEnvironmentVariable($k.Trim(), $v.Trim(), 'Process')
}

$dbUrl = $env:DB_URL
if ($dbUrl -notmatch 'localhost:5432/bluemoon') {
    throw "SAFETY ABORT: Refusing to reset non-local database ($dbUrl). Only localhost:5432/bluemoon is allowed."
}

$psql = 'C:\Program Files\PostgreSQL\18\bin\psql.exe'
if (-not (Test-Path $psql)) {
    $psql = 'psql'
}

$env:PGPASSWORD = $env:DB_PASSWORD
$env:PGCLIENTENCODING = 'UTF8'

$dbUser = if ($env:DB_USERNAME) { $env:DB_USERNAME } else { 'postgres' }

Write-Host "Target database verified: $dbUrl (development)" -ForegroundColor Cyan
Write-Host "Applying transactional reset & seed from $seedSql ..." -ForegroundColor Cyan

& $psql -h localhost -p 5432 -U $dbUser -d bluemoon -v ON_ERROR_STOP=1 -f $seedSql
if ($LASTEXITCODE -ne 0) {
    throw "Seed script failed with exit code $LASTEXITCODE"
}

Write-Host "Seed completed successfully. Row counts:" -ForegroundColor Green
& $psql -h localhost -p 5432 -U $dbUser -d bluemoon -c "SELECT table_name, (xpath('/row/cnt/text()', query_to_xml(format('SELECT count(*) AS cnt FROM %I.%I', table_schema, table_name), false, true, '')))[1]::text::int AS row_count FROM information_schema.tables WHERE table_schema = 'public' ORDER BY table_name;"
