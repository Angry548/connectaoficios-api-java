param([string]$MySqlUser = 'root')

$ErrorActionPreference = 'Stop'
if ((Get-Service MySQL80).Status -ne 'Running') { throw 'MySQL80 no esta activo.' }
$instalacion = (Get-ItemProperty 'HKLM:/SYSTEM/CurrentControlSet/Services/MySQL80').ImagePath
if ($instalacion -notmatch '^\s*"([^"]+)"') { throw 'No se encontro el ejecutable de MySQL80.' }
$mysql = Join-Path (Split-Path -Parent $Matches[1]) 'mysql.exe'
if (-not (Test-Path -LiteralPath $mysql)) { throw 'No se encontro mysql.exe.' }

$clave = Read-Host "Contrasena MySQL local para $MySqlUser" -AsSecureString
$pwdAnterior = [Environment]::GetEnvironmentVariable('MYSQL_PWD', 'Process')
$encodingAnterior = $OutputEncoding
try {
    $env:MYSQL_PWD = [Net.NetworkCredential]::new('', $clave).Password
    $OutputEncoding = [Text.UTF8Encoding]::new($false)
    $argumentos = @('--no-defaults', '--protocol=TCP', '--host=127.0.0.1', '--port=3306',
        '--database=connectaoficios_dev', '--batch', '--skip-column-names', '--connect-timeout=5',
        "--user=$MySqlUser")
    $datos = & $mysql @argumentos '--execute=SELECT DATABASE(), @@port, @@hostname, @@server_uuid, VERSION();'
    if ($LASTEXITCODE -ne 0) { throw 'No se pudo comprobar el destino MySQL.' }
    $destino = "$datos" -split "\t"
    if ($destino.Length -ne 5 -or $destino[0] -ne 'connectaoficios_dev' -or $destino[1] -ne '3306' -or
        ($destino[2] -split '\.')[0] -ne $env:COMPUTERNAME -or $destino[3] -notmatch '^[0-9a-f-]{36}$' -or
        $destino[4] -notmatch '^(\d+\.\d+\.\d+)' -or [version]$Matches[1] -lt [version]'8.0.16') {
        throw 'El destino no coincide con MySQL local o su version es anterior a 8.0.16.'
    }

    # El cliente en modo batch se detiene si la comprobacion falla en esta misma conexion.
    $guardia = @"
SET @guardia_local = IF(DATABASE() = 'connectaoficios_dev' AND @@port = 3306
    AND @@server_uuid = '$($destino[3])', 'DO 0', 'DESTINO NO AUTORIZADO');
PREPARE guardia_local FROM @guardia_local;
EXECUTE guardia_local;
DEALLOCATE PREPARE guardia_local;
"@
    $sql = Get-Content -LiteralPath (Join-Path $PSScriptRoot 'ubicacion_cobertura_trabajador.sql') -Raw
    $sqlServicio = Get-Content -LiteralPath (Join-Path $PSScriptRoot 'cobertura_geografica_servicio.sql') -Raw
    (@($guardia, $sql, $sqlServicio) -join [Environment]::NewLine) | & $mysql @argumentos
    if ($LASTEXITCODE -ne 0) { throw 'La migracion se detuvo. Revisa el error y vuelve a ejecutar el script.' }

    $verificacion = & $mysql @argumentos "--execute=SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='servicios' AND COLUMN_NAME IN ('latitud_cobertura','longitud_cobertura','radio_cobertura_km','localidad_cobertura'); SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='servicios' AND CONSTRAINT_NAME='ck_servicio_cobertura_geografica' AND ENFORCED='YES';"
    if ($LASTEXITCODE -ne 0 -or ($verificacion -join ',') -ne '4,1') {
        throw 'No se confirmaron las cuatro columnas y la restriccion de cobertura por servicio.'
    }
    Write-Host 'Cobertura verificada en connectaoficios_dev.'
} finally {
    [Environment]::SetEnvironmentVariable('MYSQL_PWD', $pwdAnterior, 'Process')
    $OutputEncoding = $encodingAnterior
    $clave.Dispose()
}
