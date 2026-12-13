# KVG CAMPUS 360 - MySQL 8 Backup Script (Windows PowerShell)
param(
    [string]$ContainerName = "kvg-campus-360-mysql",
    [string]$Database = "kvg_campus_360",
    [string]$BackupDir = "$PSScriptRoot\..\..\storage\backups"
)

if (-not (Test-Path $BackupDir)) {
    New-Item -ItemType Directory -Path $BackupDir -Force | Out-Null
}

$timestamp = Get-Date -Format "yyyyMMdd_HHmmss"
$outFile = Join-Path $BackupDir "${Database}_${timestamp}.sql"

if (-not $env:DB_ROOT_PASSWORD) {
    Write-Error "Set DB_ROOT_PASSWORD in environment before running backup."
    exit 1
}

docker exec $ContainerName mysqldump -u root "-p$($env:DB_ROOT_PASSWORD)" --single-transaction --routines --triggers $Database | Out-File -FilePath $outFile -Encoding utf8
if ($LASTEXITCODE -eq 0) {
    Write-Output "Backup saved to $outFile"
} else {
    Write-Error "Backup failed with exit code $LASTEXITCODE"
    exit $LASTEXITCODE
}
