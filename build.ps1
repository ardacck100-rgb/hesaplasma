# Hesaplasma.apk derler. Android Studio ve SDK'si kurulu olmali; internet gerekmez.
# Kullanim: powershell -ExecutionPolicy Bypass -File build.ps1
$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { "$env:LOCALAPPDATA\Android\Sdk" }
$env:JAVA_HOME = "$env:ProgramFiles\Android\Android Studio\jbr"
$jbin = "$env:JAVA_HOME\bin"
$env:PATH = "$jbin;$env:PATH"
$tools = (Get-ChildItem "$sdk\build-tools" -Directory | Sort-Object { [version]$_.Name } | Select-Object -Last 1).FullName
$android = (Get-ChildItem "$sdk\platforms" -Directory | Sort-Object { [version]($_.Name -replace '^android-(\d+)$', '$1.0' -replace '^android-', '') } | Select-Object -Last 1).FullName + '\android.jar'
$main = "$root\app\src\main"
# Ara dosyalar TEMP'te: uzun klasor yollarinda Windows'un 260 karakter sinirina takilmamak icin.
$out = "$env:TEMP\hesaplasma-build"
if (Test-Path $out) { Remove-Item $out -Recurse -Force }
foreach ($d in 'gen', 'classes', 'test', 'dex') { New-Item -ItemType Directory -Force "$out\$d" | Out-Null }

function Invoke-Step([string]$name, [scriptblock]$run) {
    Write-Host "- $name"
    $global:LASTEXITCODE = 0
    $ErrorActionPreference = 'Continue'
    & $run
    if ($LASTEXITCODE -ne 0) { throw "$name basarisiz (kod $LASTEXITCODE)" }
}

$core = 'Money', 'Model', 'Ledger' | ForEach-Object { "$main\java\com\hesaplasma\$_.java" }
Invoke-Step 'Testler derleniyor' { & "$jbin\javac.exe" --release 17 -encoding UTF-8 -d "$out\test" $core "$root\app\src\test\java\com\hesaplasma\LedgerTest.java" }
Invoke-Step 'Testler' { & "$jbin\java.exe" -cp "$out\test" com.hesaplasma.LedgerTest }
Invoke-Step 'Kaynaklar derleniyor' { & "$tools\aapt2.exe" compile --dir "$main\res" -o "$out\res.zip" }
Invoke-Step 'Kaynaklar baglaniyor' {
    & "$tools\aapt2.exe" link -o "$out\app.apk" -I $android --manifest "$main\AndroidManifest.xml" --java "$out\gen" `
        --min-sdk-version 26 --target-sdk-version 36 --version-code 1 --version-name 1.0 "$out\res.zip"
}
$src = @(Get-ChildItem "$main\java" -Recurse -Filter *.java) + @(Get-ChildItem "$out\gen" -Recurse -Filter *.java) | ForEach-Object FullName
Invoke-Step 'Java derleniyor' { & "$jbin\javac.exe" -source 17 -target 17 -Xlint:-options -Xlint:-deprecation -encoding UTF-8 -classpath $android -d "$out\classes" $src }
Invoke-Step 'Paketleniyor' { & "$jbin\jar.exe" cf "$out\classes.jar" -C "$out\classes" . }
Invoke-Step 'Dex' { & "$tools\d8.bat" --release --min-api 26 --lib $android --output "$out\dex" "$out\classes.jar" }
Invoke-Step 'Dex ekleniyor' { & "$jbin\jar.exe" uf "$out\app.apk" -C "$out\dex" classes.dex }
Invoke-Step 'Hizalaniyor' { & "$tools\zipalign.exe" -f 4 "$out\app.apk" "$out\aligned.apk" }
# Anahtari silme: ayni anahtarla imzalanmayan yeni surum eskisinin ustune kurulamaz.
$key = "$root\hesaplasma.keystore"
if (-not (Test-Path $key)) {
    Invoke-Step 'Imza anahtari olusturuluyor' {
        & "$jbin\keytool.exe" -genkeypair -keystore $key -storepass hesaplasma -keypass hesaplasma -alias app -keyalg RSA -keysize 2048 -validity 10000 -dname 'CN=Hesaplasma'
    }
}
Invoke-Step 'Imzalaniyor' { & "$tools\apksigner.bat" sign --ks $key --ks-pass pass:hesaplasma --out "$root\Hesaplasma.apk" "$out\aligned.apk" }
Remove-Item "$root\Hesaplasma.apk.idsig" -ErrorAction SilentlyContinue
Write-Host "Hazir: Hesaplasma.apk ($([math]::Round((Get-Item "$root\Hesaplasma.apk").Length / 1KB)) KB)"
