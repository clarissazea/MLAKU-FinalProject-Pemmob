$ErrorActionPreference = 'Stop'
$path = Join-Path $PSScriptRoot 'app\src\main\AndroidManifest.xml'
[xml]$manifest = Get-Content -LiteralPath $path -Raw
$ns = 'http://schemas.android.com/apk/res/android'
$app = $manifest.SelectSingleNode('/manifest/application')
if ($null -eq $app) { throw 'Application element not found' }
$app.SetAttribute('icon', $ns, '@mipmap/ic_launcher')
$app.SetAttribute('roundIcon', $ns, '@mipmap/ic_launcher_round')
$app.SetAttribute('label', $ns, 'Mlaku')
$manifest.Save($path)
Write-Host 'Mlaku launcher icon configured.'
