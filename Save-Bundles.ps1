$ErrorActionPreference = 'Stop'
$out = 'C:\Users\Mjstr\OneDrive\apk files'
New-Item -ItemType Directory -Force -Path $out | Out-Null
foreach ($edition in @('phone','watch')) {
 $file = Read-Host "Enter full path to the signed $edition AAB (blank to skip)"
 if (!$file) { continue }
 $file = $file.Trim('"')
 if (!(Test-Path -LiteralPath $file -PathType Leaf) -or [IO.Path]::GetExtension($file) -ne '.aab') { throw "Invalid AAB path: $file" }
 $jdk = 'C:\Program Files\Android\Android Studio\jbr\bin\jarsigner.exe'
 & $jdk -verify $file
 if ($LASTEXITCODE -ne 0) { throw "Bundle signature verification failed" }
 Copy-Item -LiteralPath $file -Destination (Join-Path $out "DME-Aviation-V5.15-$edition.aab") -Force
}
