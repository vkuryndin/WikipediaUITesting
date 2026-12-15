New-Item -ItemType Directory -Force build/ci-diagnostics | Out-Null
$browser = Join-Path ${env:ProgramFiles(x86)} 'Microsoft\Edge\Application\msedge.exe'
if (-not (Test-Path $browser)) {
  $browser = Join-Path $env:ProgramFiles 'Microsoft\Edge\Application\msedge.exe'
}
(Get-Item $browser).VersionInfo.ProductVersion | Tee-Object -FilePath build/ci-diagnostics/browser.txt
& (Join-Path $env:EDGEWEBDRIVER 'msedgedriver.exe') --version | Tee-Object -FilePath build/ci-diagnostics/driver.txt
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
& .\gradlew.bat --no-daemon --offline test '-Dweb.browser=edge' '-Dweb.headless=true' '-Dweb.mobile.emulation=false' '-PwebForks=1'
exit $LASTEXITCODE
