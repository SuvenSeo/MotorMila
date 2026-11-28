<#
.SYNOPSIS
  Run Motormila locally with a real, signed-in ADMIN account so you can test
  every page end to end (Pro desk, admin console, dealer tools, Pro gates).

.DESCRIPTION
  Starts the FastAPI backend (127.0.0.1:8000, local SQLite copy of the data) and
  the Vite dev server (http://localhost:8080) with backend auth switched on.

  * The account is LOCAL ONLY. It lives in this process's environment and a local
    SQLite file. It is NOT your production login: choose any password you like.
  * Your password is typed into this terminal as a SecureString, hashed with bcrypt
    here, and only the hash is handed to the backend. It is never written to disk,
    printed, or put on a command line.
  * Role = admin, plan = enterprise, status = active, and PRO_ACCESS_ENFORCED=true,
    so the Pro gate is real: signed out you get 401/403, signed in as admin you get in.
  * A token-signing secret is generated once and kept in %LOCALAPPDATA%\motormila-dev,
    so a restart does not sign you out.
  * Ctrl+C stops both servers.

.EXAMPLE
  powershell -ExecutionPolicy Bypass -File scripts\dev-local-admin.ps1

.EXAMPLE
  # Automation / smoke test only (plain-text password on the command line):
  powershell -File scripts\dev-local-admin.ps1 -Email test@example.test -TestPassword 'x' -NoOpen
#>
param(
  [string]$Email = "suvenseoras@gmail.com",
  [string]$TestPassword,
  [string]$PasswordFile,
  [string]$DisplayName = "Local Admin",
  [int]$ApiPort = 8000,
  [int]$WebPort = 8080,
  [switch]$NoOpen,
  [switch]$OpenPro,
  [switch]$NoProGate
)

$ErrorActionPreference = "Stop"
$repo = Split-Path -Parent $PSScriptRoot
$backend = Join-Path $repo "backend"
$py = Join-Path $backend ".venv\Scripts\python.exe"
$uvicorn = Join-Path $backend ".venv\Scripts\uvicorn.exe"
$stateDir = Join-Path $env:LOCALAPPDATA "motormila-dev"
New-Item -ItemType Directory -Force -Path $stateDir | Out-Null

function Test-PortBusy([int]$Port) {
  $null -ne (Get-NetTCPConnection -State Listen -LocalPort $Port -ErrorAction SilentlyContinue)
}

foreach ($p in @($ApiPort, $WebPort)) {
  if (Test-PortBusy $p) {
    $owner = Get-NetTCPConnection -State Listen -LocalPort $p | Select-Object -First 1
    throw "Port $p is already in use (process id $($owner.OwningProcess)). Stop it first, or pass -ApiPort / -WebPort."
  }
}
if (-not (Test-Path $uvicorn)) { throw "Backend virtualenv missing at $uvicorn. Create it per README.md first." }
if (-not (Test-Path (Join-Path $repo "node_modules"))) { throw "node_modules missing. Run npm install in $repo first." }

# ---- credentials (local only) -------------------------------------------------
if ($PasswordFile) {
  # Local-only password kept in a git-ignored file (keeps it off the command line).
  $plain = (Get-Content -LiteralPath $PasswordFile -Raw).Trim()
  $TestPassword = $plain
} elseif ($TestPassword) {
  $plain = $TestPassword
} else {
  Write-Host ""
  Write-Host "Local admin account for $Email" -ForegroundColor Cyan
  Write-Host "This is a LOCAL-ONLY login. Pick any password; it does not touch production." -ForegroundColor DarkGray
  $s1 = Read-Host "Password" -AsSecureString
  $s2 = Read-Host "Repeat password" -AsSecureString
  $b1 = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($s1)
  $b2 = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($s2)
  try {
    $plain = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($b1)
    $again = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($b2)
  } finally {
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($b1)
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($b2)
  }
  if ($plain -ne $again) { throw "Passwords did not match." }
}
if ($plain.Length -lt 8 -and -not $TestPassword) { throw "Use at least 8 characters." }

# Hash with the backend's own bcrypt, handing the password over via a short-lived env var.
$env:MM_LOCAL_PW = $plain
try {
  $hash = (& $py -c "import os,bcrypt;print(bcrypt.hashpw(os.environ['MM_LOCAL_PW'].encode(),bcrypt.gensalt(12)).decode())").Trim()
} finally {
  Remove-Item Env:MM_LOCAL_PW -ErrorAction SilentlyContinue
  $plain = $null
}
if (-not $hash.StartsWith('$2')) { throw "bcrypt hashing failed." }

# Stable signing secret so restarts keep you signed in.
$secretFile = Join-Path $stateDir "token-secret.txt"
if (-not (Test-Path $secretFile)) {
  $bytes = New-Object byte[] 32
  [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
  [IO.File]::WriteAllText($secretFile, (($bytes | ForEach-Object { $_.ToString("x2") }) -join ""))
}
$secret = (Get-Content $secretFile -Raw).Trim()

$user = [ordered]@{
  email = $Email.ToLower().Trim()
  password_hash = $hash
  name = $DisplayName
  plan = "enterprise"
  subscription_status = "active"
  role = "admin"
}
$authUsers = ConvertTo-Json -InputObject @($user) -Compress

# ---- backend ------------------------------------------------------------------
$env:DATABASE_URL = "sqlite:///./motormila.db"
$env:SQLITE_FAILOVER = "false"
$env:ALLOW_SQLITE_FALLBACK = "true"
$env:PRO_ACCESS_ENFORCED = $(if ($NoProGate) { "false" } else { "true" })
$env:APP_ACCESS_ENFORCED = "false"
$env:AUTH_COOKIE_SECURE = "false"
$env:AUTH_TOKEN_SECRET = $secret
$env:AUTH_USERS = $authUsers
$env:OWNER_EMAILS = $user.email

$logOut = Join-Path $stateDir "backend.log"
$logErr = Join-Path $stateDir "backend.err.log"
Write-Host "Starting backend on 127.0.0.1:$ApiPort (logs: $logErr)" -ForegroundColor Cyan
$api = Start-Process -FilePath $uvicorn `
  -ArgumentList @("app.main:app", "--host", "127.0.0.1", "--port", "$ApiPort") `
  -WorkingDirectory $backend -PassThru -NoNewWindow `
  -RedirectStandardOutput $logOut -RedirectStandardError $logErr

# The secrets are now in the child's environment; drop them from this shell.
Remove-Item Env:AUTH_USERS, Env:AUTH_TOKEN_SECRET -ErrorAction SilentlyContinue

try {
  $ready = $false
  for ($i = 0; $i -lt 90; $i++) {
    if ($api.HasExited) { throw "Backend exited early. See $logErr" }
    try {
      $r = Invoke-WebRequest -Uri "http://127.0.0.1:$ApiPort/health" -UseBasicParsing -TimeoutSec 2
      if ($r.StatusCode -eq 200) { $ready = $true; break }
    } catch { }
    Start-Sleep -Milliseconds 700
  }
  if (-not $ready) { throw "Backend did not become healthy in time. See $logErr" }

  # ---- frontend -----------------------------------------------------------------
  $env:VITE_ENABLE_BACKEND_AUTH = "true"
  Remove-Item Env:VITE_API_URL -ErrorAction SilentlyContinue

  Write-Host ""
  Write-Host "Backend ready. Starting the site at http://localhost:$WebPort" -ForegroundColor Green
  Write-Host "  Sign in:  http://localhost:$WebPort/sign-in   ($($user.email), role admin, plan enterprise)"
  Write-Host "  Pro desk: http://localhost:$WebPort/pro"
  Write-Host "  Admin:    http://localhost:$WebPort/admin"
  Write-Host "  Ctrl+C stops everything." -ForegroundColor DarkGray
  Write-Host ""

  if (-not $NoOpen) {
    $target = if ($OpenPro) { "/pro" } else { "/sign-in" }
    Start-Job -ArgumentList $WebPort, $target -ScriptBlock {
      param($port, $target)
      for ($i = 0; $i -lt 60; $i++) {
        try { Invoke-WebRequest -Uri "http://localhost:$port/" -UseBasicParsing -TimeoutSec 2 | Out-Null; break } catch { Start-Sleep -Seconds 1 }
      }
      Start-Process "http://localhost:$port$target"
    } | Out-Null
  }

  Push-Location $repo
  try {
    & npm.cmd run dev -- --port $WebPort --strictPort
  } finally {
    Pop-Location
  }
} finally {
  if ($api -and -not $api.HasExited) {
    Write-Host "Stopping backend..." -ForegroundColor DarkGray
    & taskkill.exe /PID $api.Id /T /F | Out-Null
  }
}
