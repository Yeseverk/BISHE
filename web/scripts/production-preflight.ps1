param(
    [switch]$RequireRedisPassword
)

$ErrorActionPreference = "Stop"
$failures = New-Object System.Collections.Generic.List[string]
$warnings = New-Object System.Collections.Generic.List[string]

function Get-EnvValue {
    param([string]$Name)
    return [Environment]::GetEnvironmentVariable($Name)
}

function Add-Failure {
    param([string]$Message)
    $failures.Add($Message) | Out-Null
}

function Add-Warning {
    param([string]$Message)
    $warnings.Add($Message) | Out-Null
}

function Require-Env {
    param([string]$Name)
    $value = Get-EnvValue $Name
    if ([string]::IsNullOrWhiteSpace($value)) {
        Add-Failure "$Name is required"
        return $null
    }
    return $value.Trim()
}

function Require-MinLength {
    param([string]$Name, [string]$Value, [int]$Length)
    if (-not [string]::IsNullOrWhiteSpace($Value) -and $Value.Length -lt $Length) {
        Add-Failure "$Name must be at least $Length characters"
    }
}

function Reject-DemoValue {
    param([string]$Name, [string]$Value)
    if (-not [string]::IsNullOrWhiteSpace($Value) -and $Value.ToLowerInvariant().Contains("demo")) {
        Add-Failure "$Name must not contain demo"
    }
}

function Require-OneOf {
    param([string[]]$Names)
    foreach ($name in $Names) {
        $value = Get-EnvValue $name
        if (-not [string]::IsNullOrWhiteSpace($value)) {
            return $value.Trim()
        }
    }
    Add-Failure ("one of " + ($Names -join ", ") + " is required")
    return $null
}

function Test-Aes256Key {
    param([string]$Value)
    if ([string]::IsNullOrWhiteSpace($Value)) {
        return $false
    }
    $trimmed = $Value.Trim()
    try {
        $decoded = [Convert]::FromBase64String($trimmed)
        if ($decoded.Length -eq 32) {
            return $true
        }
    } catch {
    }
    if ($trimmed.Length -ne 64) {
        return $false
    }
    for ($index = 0; $index -lt $trimmed.Length; $index++) {
        $code = [int][char]$trimmed[$index]
        $isDigit = $code -ge 48 -and $code -le 57
        $isUpperHex = $code -ge 65 -and $code -le 70
        $isLowerHex = $code -ge 97 -and $code -le 102
        if (-not ($isDigit -or $isUpperHex -or $isLowerHex)) {
            return $false
        }
    }
    return $true
}

$mode = Get-EnvValue "BISHE_PERSISTENCE_MODE"
if (-not [string]::IsNullOrWhiteSpace($mode) -and $mode.Trim().ToLowerInvariant() -ne "jdbc") {
    Add-Failure "BISHE_PERSISTENCE_MODE must be jdbc in production"
}

$adminToken = Require-Env "BISHE_ADMIN_TOKEN"
Require-MinLength "BISHE_ADMIN_TOKEN" $adminToken 32
Reject-DemoValue "BISHE_ADMIN_TOKEN" $adminToken

$paymentSecret = Require-Env "BISHE_PAYMENT_CALLBACK_SECRET"
Require-MinLength "BISHE_PAYMENT_CALLBACK_SECRET" $paymentSecret 32
Reject-DemoValue "BISHE_PAYMENT_CALLBACK_SECRET" $paymentSecret

$fieldKey = Require-Env "BISHE_FIELD_ENCRYPTION_KEY"
if (-not [string]::IsNullOrWhiteSpace($fieldKey) -and -not (Test-Aes256Key $fieldKey)) {
    Add-Failure "BISHE_FIELD_ENCRYPTION_KEY must be a 32-byte AES key encoded as Base64 or Hex"
}

$dbUser = Require-OneOf @("DB_USERNAME", "BISHE_DB_USERNAME")
$dbPassword = Require-OneOf @("DB_PASSWORD", "BISHE_DB_PASSWORD")
Reject-DemoValue "database password" $dbPassword

$redisUrl = Require-Env "BISHE_REDIS_URL"
if ($null -ne $redisUrl -and -not ($redisUrl.StartsWith("redis://") -or $redisUrl.StartsWith("rediss://"))) {
    Add-Failure "BISHE_REDIS_URL must start with redis:// or rediss://"
}

$redisPassword = Get-EnvValue "REDIS_PASSWORD"
if ($RequireRedisPassword -and [string]::IsNullOrWhiteSpace($redisPassword)) {
    Add-Failure "REDIS_PASSWORD is required when -RequireRedisPassword is set"
} elseif ([string]::IsNullOrWhiteSpace($redisPassword)) {
    Add-Warning "REDIS_PASSWORD is empty; only acceptable for private isolated Redis"
}

$smsProvider = Require-Env "BISHE_SMS_PROVIDER"
if ($null -ne $smsProvider -and $smsProvider.ToLowerInvariant() -ne "webhook") {
    Add-Failure "BISHE_SMS_PROVIDER must be webhook"
}

$smsUrl = Require-Env "BISHE_SMS_WEBHOOK_URL"
if ($null -ne $smsUrl -and -not $smsUrl.StartsWith("https://")) {
    Add-Failure "BISHE_SMS_WEBHOOK_URL must start with https://"
}

$smsSecret = Require-Env "BISHE_SMS_WEBHOOK_SECRET"
Require-MinLength "BISHE_SMS_WEBHOOK_SECRET" $smsSecret 32

$corsOrigins = Require-Env "BISHE_CORS_ALLOWED_ORIGINS"
if (-not [string]::IsNullOrWhiteSpace($corsOrigins)) {
    foreach ($origin in $corsOrigins.Split(",")) {
        $normalizedOrigin = $origin.Trim()
        if ([string]::IsNullOrWhiteSpace($normalizedOrigin)) {
            Add-Failure "BISHE_CORS_ALLOWED_ORIGINS contains an empty origin"
            continue
        }
        if ($normalizedOrigin -eq "*") {
            Add-Failure "BISHE_CORS_ALLOWED_ORIGINS must not contain wildcard *"
        }
        if (-not $normalizedOrigin.StartsWith("https://")) {
            Add-Failure "CORS origin must start with https://: $normalizedOrigin"
        }
        $lowerOrigin = $normalizedOrigin.ToLowerInvariant()
        if ($lowerOrigin.Contains("://localhost") -or $lowerOrigin.Contains("://127.0.0.1") -or $lowerOrigin.Contains("://[::1]")) {
            Add-Failure "CORS origin must not be a local development address: $normalizedOrigin"
        }
    }
}

$trustProxyHeaders = Get-EnvValue "BISHE_TRUST_PROXY_HEADERS"
if (-not [string]::IsNullOrWhiteSpace($trustProxyHeaders)) {
    $normalizedTrustProxyHeaders = $trustProxyHeaders.Trim().ToLowerInvariant()
    if ($normalizedTrustProxyHeaders -ne "true" -and $normalizedTrustProxyHeaders -ne "false") {
        Add-Failure "BISHE_TRUST_PROXY_HEADERS must be true or false"
    }
}

foreach ($warning in $warnings) {
    Write-Host "[WARN] $warning" -ForegroundColor Yellow
}

if ($failures.Count -gt 0) {
    Write-Host "[FAIL] production preflight failed" -ForegroundColor Red
    foreach ($failure in $failures) {
        Write-Host " - $failure" -ForegroundColor Red
    }
    exit 1
}

Write-Host "[OK] production preflight passed" -ForegroundColor Green
