# Runs the Glow Beauty Store Spring Boot Backend
$mvnCmd = Get-Command mvn -ErrorAction SilentlyContinue | Select-Object -ExpandProperty Source

if (-not $mvnCmd) {
    $cachedMvn = Get-ChildItem "$env:USERPROFILE\.m2\wrapper\dists\apache-maven-*\*\bin\mvn.cmd" -ErrorAction SilentlyContinue |
        Select-Object -First 1 -ExpandProperty FullName
    if ($cachedMvn) {
        $mvnCmd = $cachedMvn
    }
}

if (-not $mvnCmd) {
    Write-Error "Maven was not found on PATH or in $env:USERPROFILE\.m2\wrapper\dists."
    exit 1
}

Write-Host "Starting Glow Beauty Store Backend using $mvnCmd ..." -ForegroundColor Magenta
& $mvnCmd spring-boot:run
