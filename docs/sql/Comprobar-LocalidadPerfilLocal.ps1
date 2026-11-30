param(
    [switch]$Migrar,
    [string]$MySqlUser = 'root',
    [string]$CorreoTrabajador = 'trabajador.movil@example.test',
    [string]$CorreoCliente = 'cliente.movil@example.test',
    [string]$LocalidadEsperada,
    [int]$RadioEsperado
)

$ErrorActionPreference = 'Stop'
$dotnet = 'http://localhost:8080'
$java = 'http://127.0.0.1:8081'
if ((Get-Service MySQL80).Status -ne 'Running') { throw 'MySQL80 no esta activo.' }
$instalacion = (Get-ItemProperty 'HKLM:/SYSTEM/CurrentControlSet/Services/MySQL80').ImagePath
if ($instalacion -notmatch '^\s*"([^"]+)"') { throw 'No se encontro el ejecutable de MySQL80.' }
$mysql = Join-Path (Split-Path -Parent $Matches[1]) 'mysql.exe'

function Consultar-Local {
    param([string]$Uri, [string]$Nombre, [hashtable]$Headers, [string]$Cuerpo)
    $opciones = @{ Uri = $Uri; UseBasicParsing = $true; TimeoutSec = 15; MaximumRedirection = 0 }
    if ($Headers) { $opciones.Headers = $Headers }
    if ($Cuerpo) {
        $opciones.Method = 'Post'
        $opciones.Body = $Cuerpo
        $opciones.ContentType = 'application/json'
    }
    try {
        $respuesta = Invoke-WebRequest @opciones
        Write-Host "$Nombre -> HTTP $([int]$respuesta.StatusCode)"
        return ($respuesta.Content | ConvertFrom-Json)
    } catch {
        $estado = $_.Exception.Response.StatusCode
        if ($null -ne $estado) { throw "$Nombre -> HTTP $([int]$estado)" }
        throw "$Nombre -> No se obtuvo respuesta HTTP"
    }
}

function Abrir-SesionLocal {
    param([string]$Correo, [string]$Rol)
    $claveSesion = Read-Host "Contrasena .NET local de $Rol ($Correo)" -AsSecureString
    try {
        $cuerpo = @{ correo = $Correo; password = [Net.NetworkCredential]::new('', $claveSesion).Password } | ConvertTo-Json -Compress
        $login = Consultar-Local "$dotnet/api/users/login" "Inicio de sesion $Rol" -Cuerpo $cuerpo
        if (!$login.token) { throw "No se obtuvo una sesion de $Rol." }
        $headers = @{ Authorization = "Bearer $($login.token)" }
        $usuario = Consultar-Local "$dotnet/api/users/me" "Identidad $Rol" -Headers $headers
        if ($usuario.rol -ne $Rol -or [int]$usuario.id -le 0) { throw "La cuenta no tiene el rol $Rol." }
        return @{ Id = [int]$usuario.id; Headers = $headers }
    } finally {
        $claveSesion.Dispose()
        Remove-Variable cuerpo -ErrorAction SilentlyContinue
    }
}

$claveMySql = Read-Host "Contrasena MySQL local para $MySqlUser" -AsSecureString
$pwdAnterior = [Environment]::GetEnvironmentVariable('MYSQL_PWD', 'Process')
$encodingAnterior = $OutputEncoding
try {
    $env:MYSQL_PWD = [Net.NetworkCredential]::new('', $claveMySql).Password
    $OutputEncoding = [Text.UTF8Encoding]::new($false)
    $argumentos = @('--no-defaults', '--protocol=TCP', '--host=127.0.0.1', '--port=3306',
        '--database=connectaoficios_dev', '--default-character-set=utf8mb4', '--batch', '--raw', '--skip-column-names',
        '--connect-timeout=5', "--user=$MySqlUser")
    $identidad = & $mysql @argumentos '--execute=SELECT DATABASE(), @@port, @@hostname, @@server_uuid;'
    if ($LASTEXITCODE -ne 0) { throw 'No se pudo verificar el destino MySQL.' }
    $destino = "$identidad" -split "\t"
    if ($destino.Length -ne 4 -or $destino[0] -ne 'connectaoficios_dev' -or $destino[1] -ne '3306' -or
        ($destino[2] -split '\.')[0] -ne $env:COMPUTERNAME -or $destino[3] -notmatch '^[0-9a-f-]{36}$') {
        throw 'El destino no es la base de desarrollo de este equipo.'
    }

    $consultaColumna = "SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='perfiles_trabajador' AND COLUMN_NAME='localidad_base';"
    if ($Migrar) {
        $guardia = @"
SET @destino_local = IF(DATABASE() = 'connectaoficios_dev' AND @@port = 3306
    AND @@server_uuid = '$($destino[3])', 'SELECT 1', 'DESTINO NO AUTORIZADO');
PREPARE destino_local FROM @destino_local;
EXECUTE destino_local;
DEALLOCATE PREPARE destino_local;
"@
        $sql = Get-Content -LiteralPath (Join-Path $PSScriptRoot 'localidad_base_perfil_trabajador.sql') -Raw
        (@($guardia, $sql) -join [Environment]::NewLine) | & $mysql @argumentos | Out-Null
        if ($LASTEXITCODE -ne 0) { throw 'La migracion local se detuvo.' }
        $columna = & $mysql @argumentos "--execute=$consultaColumna"
        if ($LASTEXITCODE -ne 0 -or "$columna" -ne '1') { throw 'No se confirmo la columna localidad_base.' }
        Write-Host 'Columna localidad_base verificada en connectaoficios_dev.'
        return
    }

    $columna = & $mysql @argumentos "--execute=$consultaColumna"
    if ($LASTEXITCODE -ne 0) { throw 'No se pudo consultar la estructura local.' }

    $trabajador = Abrir-SesionLocal $CorreoTrabajador 'Trabajador'
    $cliente = Abrir-SesionLocal $CorreoCliente 'Cliente'
    $campo = if ("$columna" -eq '1') { 'localidad_base' } else { 'NULL' }
    $sqlPerfil = @"
SELECT JSON_OBJECT('perfilId', id, 'trabajadorId', trabajador_id, 'zonaCatalogoId', zona_principal_id,
  'localidadHex', HEX(CONVERT($campo USING utf8mb4)), 'radioKm', radio_cobertura_km,
  'tieneCentro', latitud_base IS NOT NULL AND longitud_base IS NOT NULL)
FROM perfiles_trabajador WHERE trabajador_id = $($trabajador.Id);
"@
    $fila = & $mysql @argumentos "--execute=$sqlPerfil"
    if ($LASTEXITCODE -ne 0 -or !$fila) { throw 'No se pudo leer el perfil de ese trabajador en MySQL.' }
    $persistido = $fila | ConvertFrom-Json
    $localidadMySql = if ($null -ne $persistido.localidadHex) {
        $hex = [string]$persistido.localidadHex
        $bytes = [byte[]]@(for ($i = 0; $i -lt $hex.Length; $i += 2) { [Convert]::ToByte($hex.Substring($i, 2), 16) })
        [Text.Encoding]::UTF8.GetString($bytes)
    } else { $null }
    $persistido.PSObject.Properties.Remove('localidadHex')
    $persistido | Add-Member -NotePropertyName localidad -NotePropertyValue $localidadMySql
    $privado = Consultar-Local "$java/api/cobertura-trabajadores/mi-ubicacion" 'Ubicacion privada' -Headers $trabajador.Headers
    $publico = Consultar-Local "$java/api/perfiles-trabajador/trabajador/$($trabajador.Id)" 'Perfil publico como cliente' -Headers $cliente.Headers
    $camposPrivados = @($publico.PSObject.Properties.Name | Where-Object { $_ -match 'latitud|longitud|coordenadas' })
    $coincideNombre = ![string]::IsNullOrWhiteSpace($persistido.localidad) -and
        $persistido.localidad -ceq $privado.localidad -and $persistido.localidad -ceq $publico.localidadReferencia
    $coincideRadio = $null -ne $persistido.radioKm -and
        $persistido.radioKm -eq $privado.radioKm -and $persistido.radioKm -eq $publico.radioReferenciaKm

    [pscustomobject]@{
        ColumnaLocalidadBase = "$columna" -eq '1'
        MySql = $persistido
        ApiPrivada = @{ localidad = $privado.localidad; radioKm = $privado.radioKm }
        ApiPublica = @{ localidad = $publico.localidadReferencia; radioKm = $publico.radioReferenciaKm }
        CoincidePerfil = $persistido.perfilId -eq $publico.id -and [int]$publico.trabajadorId -eq $trabajador.Id
        CoincideLocalidad = $coincideNombre
        CoincideRadio = $coincideRadio
        CoincideLocalidadEsperada = if ($PSBoundParameters.ContainsKey('LocalidadEsperada')) { $persistido.localidad -ceq $LocalidadEsperada } else { $null }
        CoincideRadioEsperado = if ($PSBoundParameters.ContainsKey('RadioEsperado')) { $persistido.radioKm -eq $RadioEsperado } else { $null }
        CoordenadasEnApiPublica = $camposPrivados.Count -gt 0
    } | ConvertTo-Json -Depth 4
} finally {
    [Environment]::SetEnvironmentVariable('MYSQL_PWD', $pwdAnterior, 'Process')
    $OutputEncoding = $encodingAnterior
    $claveMySql.Dispose()
}
