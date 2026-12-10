$ErrorActionPreference = 'Stop'

# 安心桌面 构建脚本（不依赖 Gradle，直接用 aapt2 + javac + d8 + apksigner）

$root   = $PSScriptRoot
$ksPass = $env:QUIDDRE_KS_PASS
if (-not $ksPass) { throw '请先设置环境变量 QUIDDRE_KS_PASS（签名库口令），仓库里不保存任何口令' }
$src    = Join-Path $root 'app\src\main'
$work   = Join-Path $root 'build'
$dist   = Join-Path $root 'dist'

$sdk      = 'C:\android-sdk'
$bt       = Join-Path $sdk 'build-tools\34.0.0'
$androidJar = Join-Path $sdk 'platforms\android-34\android.jar'
$jdk      = 'C:\tools\jdk\jdk-17.0.21.1+2'

if (-not (Test-Path $androidJar)) { throw "找不到 android.jar: $androidJar" }
if (-not (Test-Path "$jdk\bin\javac.exe")) { throw "找不到 JDK: $jdk" }

$env:JAVA_HOME = $jdk
$env:PATH = "$jdk\bin;$env:PATH"

if (Test-Path $work) { Remove-Item $work -Recurse -Force }
New-Item -ItemType Directory -Force -Path $work, "$work\gen", "$work\classes", "$work\dex", $dist | Out-Null

Write-Host '[1/7] 编译资源'
& "$bt\aapt2.exe" compile --dir "$src\res" -o "$work\res.zip"
if ($LASTEXITCODE -ne 0) { throw 'aapt2 compile 失败' }

Write-Host '[2/7] 链接资源并生成 R.java'
& "$bt\aapt2.exe" link -o "$work\base.apk" `
    -I "$androidJar" `
    --manifest "$src\AndroidManifest.xml" `
    -R "$work\res.zip" `
    --java "$work\gen" `
    --min-sdk-version 26 `
    --target-sdk-version 34 `
    --auto-add-overlay
if ($LASTEXITCODE -ne 0) { throw 'aapt2 link 失败' }

Write-Host '[3/7] 编译 Java'
$sources = @()
$sources += Get-ChildItem -Path "$src\java" -Recurse -Filter *.java | ForEach-Object { $_.FullName }
$sources += Get-ChildItem -Path "$work\gen" -Recurse -Filter *.java | ForEach-Object { $_.FullName }
& "$jdk\bin\javac.exe" -encoding UTF-8 -nowarn -source 8 -target 8 `
    -bootclasspath "$androidJar" -d "$work\classes" $sources 2>&1 | Out-String | Write-Host
if ($LASTEXITCODE -ne 0) { throw 'javac 失败' }

Write-Host '[4/7] dex'
$classes = Get-ChildItem -Path "$work\classes" -Recurse -Filter *.class | ForEach-Object { $_.FullName }
& "$bt\d8.bat" --release --lib "$androidJar" --min-api 26 --output "$work\dex" $classes 2>&1 | Out-String | Write-Host
if ($LASTEXITCODE -ne 0) { throw 'd8 失败' }

Write-Host '[5/7] 打进 apk'
Copy-Item "$work\base.apk" "$work\unsigned.apk" -Force
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [System.IO.Compression.ZipFile]::Open("$work\unsigned.apk", 'Update')
$entry = $zip.CreateEntry('classes.dex', [System.IO.Compression.CompressionLevel]::Optimal)
$in = [System.IO.File]::OpenRead("$work\dex\classes.dex")
$out = $entry.Open()
$in.CopyTo($out)
$out.Close(); $in.Close(); $zip.Dispose()

Write-Host '[6/7] 对齐'
& "$bt\zipalign.exe" -f 4 "$work\unsigned.apk" "$work\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw 'zipalign 失败' }

Write-Host '[7/7] 签名'
$ks = Join-Path $root 'elderhome.keystore'
if (-not (Test-Path $ks)) {
    & "$jdk\bin\keytool.exe" -genkeypair -v -keystore $ks -alias elderhome `
        -keyalg RSA -keysize 2048 -validity 10000 `
        -storepass $ksPass -keypass $ksPass `
        -dname "CN=ElderHome, OU=Agnes, O=Agnes, L=Shenzhen, C=CN" 2>&1 | Out-Null
}
$apk = Join-Path $dist 'QuiddreOldOS-1.0.apk'
& "$bt\apksigner.bat" sign --ks $ks --ks-pass pass:elderhome --key-pass pass:elderhome `
    --min-sdk-version 26 --out $apk "$work\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw 'apksigner 失败' }

Write-Host ''
Write-Host ('构建完成: ' + $apk)
Write-Host ('体积: ' + [math]::Round((Get-Item $apk).Length / 1KB, 1) + ' KB')