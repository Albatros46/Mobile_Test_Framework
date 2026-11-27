# Test edilen uygulamaları apps/ altına indirir: My Demo App (Android apk + iOS simülatör uygulaması) ve Wikipedia (Android).
# Yayımlanan SHA-256 ile eşleşmeyen dosya kabul edilmez. İsteğe bağlı APK_CACHE_DIR: ';' ile ayrılmış birden fazla
# klasör olabilir, aynı adlı dosya önce oralarda aranır ve karması doğrulanmadan yayımlanmaz.
$ErrorActionPreference = 'Stop'
$apps = Join-Path $PSScriptRoot '..\apps'
New-Item -ItemType Directory -Force $apps | Out-Null
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12

function Save-Verified([string[]]$urls, [string]$target, [string]$sha256) {
    $part = "$target.part"
    $name = Split-Path $target -Leaf

    # Var olan dosya yalnızca karması tutuyorsa korunur.
    if (Test-Path $target) {
        if ((Get-FileHash $target -Algorithm SHA256).Hash -eq $sha256) {
            return
        }
        # Bozuk ya da eski dosya silinir ve aşağıda yeniden indirilir.
        Remove-Item $target -Force
        Write-Warning "SHA-256 of $name does not match the published value, downloading again"
    }

    if (Test-Path $part) { Remove-Item $part -Force }

    # Önbellek klasörlerinde aynı adlı dosya varsa indirmeden kopyalanır; karma yayımlamadan önce denetlenir.
    if ($env:APK_CACHE_DIR) {
        foreach ($dir in ($env:APK_CACHE_DIR -split ';' | Where-Object { $_ })) {
            $cached = Join-Path $dir $name
            if (Test-Path $cached) {
                Copy-Item $cached $part -Force
                if ((Get-FileHash $part -Algorithm SHA256).Hash -eq $sha256) {
                    Move-Item $part $target -Force
                    return
                }
                Remove-Item $part -Force
                Write-Warning "Cached $cached does not match the published SHA-256, skipped"
            }
        }
    }

    $saved = $false
    foreach ($url in $urls) {
        if (Test-Path $part) { Remove-Item $part -Force }
        try {
            if ($url -notmatch '^https://') { throw "Refusing non-https URL" }
            # En fazla 5 yönlendirme izlenir; son adres https değilse reddedilir.
            # Adres okunamazsa aşağıdaki SHA-256 denetimi koruma olarak kalır.
            $resp = Invoke-WebRequest -Uri $url -OutFile $part -UseBasicParsing -MaximumRedirection 5 -PassThru
            $final = $null
            try {
                $base = $resp.BaseResponse
                if ($base) {
                    $prop = $base.PSObject.Properties['ResponseUri']
                    if ($prop -and $prop.Value) { $final = [string]$prop.Value }
                    if (-not $final) {
                        $req = $base.PSObject.Properties['RequestMessage']
                        if ($req -and $req.Value -and $req.Value.RequestUri) {
                            $final = [string]$req.Value.RequestUri
                        }
                    }
                }
            } catch {
                $final = $null
            }
            if ($final -and -not $final.StartsWith('https://', [System.StringComparison]::OrdinalIgnoreCase)) {
                throw "Refusing non-https final URI $final"
            }
            if ((Get-FileHash $part -Algorithm SHA256).Hash -ne $sha256) {
                throw "SHA-256 does not match the published value"
            }
            Move-Item $part $target -Force
            $saved = $true
            break
        } catch {
            if (Test-Path $part) { Remove-Item $part -Force }
            Write-Warning "Download from $url failed: $($_.Exception.Message)"
        }
    }
    if (-not $saved) { throw "Could not download $name" }
}

# My Demo App, Android: apk olduğu gibi kullanılır
$apk = Join-Path $apps 'mda-2.3.0-27.apk'
Save-Verified @('https://github.com/saucelabs/my-demo-app-android/releases/download/2.3.0/mda-2.3.0-27.apk') `
    $apk 'BD3A3D6F2D50E076B2701ED2CC6A0CA82157B40A7033CF5BE9F5D084B6591EC8'

# My Demo App, iOS: simülatör zip'i Payload/My Demo App.app içerir; testlerin kullandığı ada taşınır.
# Zip her çalıştırmada doğrulanır ve uygulama klasörü her seferinde ondan yeniden açılır,
# böylece önceden var olan klasör karma denetimini atlatamaz.
$iosApp = Join-Path $apps 'SauceLabs-Demo-App.app'
$zip = Join-Path $apps 'SauceLabs-Demo-App.Simulator.zip'
Save-Verified @('https://github.com/saucelabs/my-demo-app-ios/releases/download/2.3.0/SauceLabs-Demo-App.Simulator.zip') `
    $zip '576285B16A750115BD8A294E4C50C86A88BCF28BA3D167C09E4223E7C91E9F18'
$extract = Join-Path $apps 'ios-extract'
foreach ($old in @($extract, $iosApp)) { if (Test-Path $old) { Remove-Item $old -Recurse -Force } }
Expand-Archive -Path $zip -DestinationPath $extract -Force
Move-Item (Join-Path $extract 'Payload\My Demo App.app') $iosApp
Remove-Item $extract -Recurse -Force

# Wikipedia, F-Droid kararlı sürüm; F-Droid /repo'dan kaldırsa da arşiv adresi hâlâ sunar
$wikipedia = Join-Path $apps 'org.wikipedia_50619.apk'
Save-Verified @('https://f-droid.org/repo/org.wikipedia_50619.apk', 'https://f-droid.org/archive/org.wikipedia_50619.apk') `
    $wikipedia 'CE0CD4A602BC6AE28D1B9E84623346A807B01D28A728A2F1DAC10C5A6F37F367'

"OK: $apk"
"OK: $iosApp"
"OK: $wikipedia"
