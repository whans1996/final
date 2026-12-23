# 발표 PC 준비: 브라우저 설치, 시연 계정·주소 묻기, 바탕화면 아이콘 3개(발표·시연·시연 녹화) 만들기.
# 다시 실행해도 된다: 이미 있는 값은 Enter로 그대로 둔다. 비밀번호는 화면·파일에 남기지 않고 이 Windows 사용자의 환경변수에만 둔다.
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
Set-Location $root
function Say($t) { Write-Host "`n$t" -ForegroundColor Cyan }
function Ask($q, $old) { $a = Read-Host "$q$(if ($old) { " [$old]" })"; if ($a) { $a.Trim() } else { $old } }

Say '1/4 프로그램 확인'
if (-not (Get-Command node -ErrorAction SilentlyContinue)) {
  Write-Host 'Node.js가 없습니다. https://nodejs.org 에서 24 버전을 설치한 뒤 이 파일을 다시 실행하세요.' -ForegroundColor Yellow
  exit 2
}
Push-Location frontend
if (-not (Test-Path 'node_modules\playwright')) { Write-Host '부품을 받습니다 (몇 분)'; cmd /c 'npm ci'; if ($LASTEXITCODE) { exit 2 } }
cmd /c 'npx playwright install chromium'
if ($LASTEXITCODE) { Write-Host '시연용 브라우저를 받지 못했습니다. 인터넷을 확인하세요.' -ForegroundColor Yellow; exit 2 }
Pop-Location

Say '2/4 시연할 주소 (그대로면 Enter)'
$dir = Join-Path $env:USERPROFILE '.vibenote'
New-Item -ItemType Directory -Force $dir | Out-Null
$file = Join-Path $dir 'demo.args'
$old = if (Test-Path $file) { Get-Content $file -TotalCount 1 } else { '' }
function Old($name, $default) { if ($old -match "$name\s+(\S+)") { $Matches[1] } else { $default } }
$site = Ask '왜이코드 주소' (Old '--base' 'https://waycode-app.duckdns.org')
$url = Ask '시연에 넣을 GitHub 저장소 주소' (Old '--url' '')
$id = Ask '시연 계정이 미리 분석해 둔 분석 번호 (주소 /analyses/ 뒤의 숫자)' (Old '--fallback' '8')
$picks = Ask '확인 문제에서 고를 정답 번호 (1번 문제부터 쉼표로)' (Old '--picks' $(if ($id -eq '8') { '2,1,1' } else { '' }))
if (-not $url -or $id -notmatch '^\d+$') { Write-Host '저장소 주소와 분석 번호가 있어야 합니다.' -ForegroundColor Yellow; exit 2 }
if ($picks -and $picks -notmatch '^\d+(,\d+)*$') { Write-Host '정답 번호는 2,1,1처럼 적습니다.' -ForegroundColor Yellow; exit 2 }
[IO.File]::WriteAllText($file, "--url $url --fallback $id $(if ($picks) { "--picks $picks " })--base $site --api $site`r`n")

Say '3/4 시연 계정'
$mail = Ask '이메일' ([Environment]::GetEnvironmentVariable('DEMO_EMAIL', 'User'))
[Environment]::SetEnvironmentVariable('DEMO_EMAIL', $mail, 'User')
$has = [Environment]::GetEnvironmentVariable('DEMO_PASSWORD', 'User')
$sec = Read-Host "비밀번호 (입력한 글자는 보이지 않습니다)$(if ($has) { ' [그대로면 Enter]' })" -AsSecureString
if ($sec.Length) {
  $p = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($sec)
  try { [Environment]::SetEnvironmentVariable('DEMO_PASSWORD', [Runtime.InteropServices.Marshal]::PtrToStringBSTR($p), 'User') }
  finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($p) }
}
$env:DEMO_EMAIL = $mail
$env:DEMO_PASSWORD = [Environment]::GetEnvironmentVariable('DEMO_PASSWORD', 'User')

Say '4/4 바탕화면 아이콘'
$desk = [Environment]::GetFolderPath('Desktop')
$shell = New-Object -ComObject WScript.Shell
foreach ($i in @(@('발표', 'present-launch.cmd', ''), @('시연', 'demo-launch.cmd', ''), @('시연 녹화', 'demo-launch.cmd', '--record'))) {
  $l = $shell.CreateShortcut((Join-Path $desk "$($i[0]).lnk"))
  $l.TargetPath = Join-Path $PSScriptRoot $i[1]; $l.Arguments = $i[2]; $l.WorkingDirectory = $root; $l.WindowStyle = 1
  $l.Save()
  Write-Host "  $($i[0])"
}
node scripts/present.mjs --check
if ($LASTEXITCODE) {
  Write-Host "`n아직 끝나지 않았습니다. 위 ⚠️ 줄을 고친 뒤 이 파일을 다시 실행하세요." -ForegroundColor Yellow
  exit 2
}
Write-Host "`n끝났습니다. '시연 녹화'를 한 번 눌러 예비 영상을 만들어 두세요." -ForegroundColor Green
