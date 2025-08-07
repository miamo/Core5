# Setup script for Java and Android development environment
# Run this script as Administrator to set environment variables permanently

Write-Host "Setting up Java and Android development environment..." -ForegroundColor Green

# Set JAVA_HOME
$javaHome = "C:\Program Files\Java\jdk-24"
[Environment]::SetEnvironmentVariable("JAVA_HOME", $javaHome, "Machine")
Write-Host "JAVA_HOME set to: $javaHome" -ForegroundColor Yellow

# Add Java to PATH
$currentPath = [Environment]::GetEnvironmentVariable("PATH", "Machine")
if ($currentPath -notlike "*$javaHome\bin*") {
    $newPath = "$currentPath;$javaHome\bin"
    [Environment]::SetEnvironmentVariable("PATH", $newPath, "Machine")
    Write-Host "Added Java to PATH" -ForegroundColor Yellow
} else {
    Write-Host "Java already in PATH" -ForegroundColor Yellow
}

# Set ANDROID_HOME
$androidHome = "$env:LOCALAPPDATA\Android\Sdk"
if (Test-Path $androidHome) {
    [Environment]::SetEnvironmentVariable("ANDROID_HOME", $androidHome, "Machine")
    Write-Host "ANDROID_HOME set to: $androidHome" -ForegroundColor Yellow
} else {
    Write-Host "Android SDK not found at: $androidHome" -ForegroundColor Red
    Write-Host "Please install Android Studio or set ANDROID_HOME manually" -ForegroundColor Red
}

Write-Host "Environment setup complete!" -ForegroundColor Green
Write-Host "Please restart your terminal/IDE for changes to take effect." -ForegroundColor Cyan
