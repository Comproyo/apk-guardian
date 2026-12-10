param([string]$Mensaje = "Actualizacion")
Set-Location $PSScriptRoot

git add -A
git diff --cached --quiet
if ($LASTEXITCODE -eq 0) { Write-Host "No hay cambios para subir."; exit }

git commit -m $Mensaje
git push origin main
if ($LASTEXITCODE -ne 0) { Write-Host "Error al subir. Revisa el mensaje de arriba."; exit 1 }

Write-Host "Subido. Compilacion en curso: https://github.com/Comproyo/apk-guardian/actions"

if (Get-Command gh -ErrorAction SilentlyContinue) {
    Start-Sleep -Seconds 8
    $id = gh run list --limit 1 --json databaseId --jq '.[0].databaseId'
    gh run watch $id --exit-status
    if ($LASTEXITCODE -eq 0) {
        $dest = "$HOME\Desktop\apk-debug"
        if (Test-Path $dest) { Remove-Item $dest -Recurse -Force }
        gh run download $id --name apk-guardian-debug --dir $dest
        Write-Host "APK listo en: $dest\app-debug.apk"
    } else {
        Write-Host "La compilacion fallo. Ejecuta: gh run view --log-failed"
    }
}