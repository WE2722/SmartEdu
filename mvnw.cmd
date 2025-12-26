@REM ----------------------------------------------------------------------------
@REM Licensed to the Apache Software Foundation (ASF) under one
@REM or more contributor license agreements.  See the NOTICE file
@REM distributed with this work for additional information
@REM regarding copyright ownership.  The ASF licenses this file
@REM to you under the Apache License, Version 2.0 (the
@REM "License"); you may not use this file except in compliance
@REM with the License.  You may obtain a copy of the License at
@REM
@REM    https://www.apache.org/licenses/LICENSE-2.0
@REM
@REM Unless required by applicable law or agreed to in writing,
@REM software distributed under the License is distributed on an
@REM "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
@REM KIND, either express or implied.  See the License for the
@REM specific language governing permissions and limitations
@REM under the License.
@REM ----------------------------------------------------------------------------

@REM ----------------------------------------------------------------------------
@REM Apache Maven Wrapper startup batch script, version 3.2.0
@REM ----------------------------------------------------------------------------

@IF "%__MVNW_ARG0_NAME__%"=="" (SET __MVNW_ARG0_NAME__=%~nx0)
@SET __MVNW_CMD__=
@SET __MVNW_ERROR__=
@SET __MVNW_PSMODULEP_SAVE__=%PSModulePath%
@SET PSModulePath=
@FOR /F "usebackq tokens=1* delims==" %%A IN (`powershell -noprofile "& {$scriptDir='%~dp0'; $script='%__MVNW_ARG0_NAME__%'; icm -ScriptBlock ([Scriptblock]::Create((Get-Content -Raw '%~f0telecharger'))) -NoNewScope}"`) DO @(
  IF "%%A"=="MVN_CMD" (set __MVNW_CMD__=%%B) ELSE IF "%%B"=="" (echo.%%A) ELSE (echo.%%A=%%B)
)
@SET PSModulePath=%__MVNW_PSMODULEP_SAVE__%
@SET __MVNW_PSMODULEP_SAVE__=
@SET __MVNW_ARG0_NAME__=
@SET MVNW_USERNAME=
@SET MVNW_PASSWORD=
@IF NOT "%__MVNW_CMD__%"=="" (%__MVNW_CMD__% %*)
@echo Cannot start Maven Wrapper. >&2
@echo   Check if PowerShell is available or update maven-wrapper.properties >&2
@exit /b 1

:telecharger
$ErrorActionPreference = "Stop"
if ($env:MVNW_VERBOSE -eq "true") {
  $VerbosePreference = "Continue"
}

# calculate distributionUrl, currentVersion and targetVersion
$distributionUrl = "https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.6/apache-maven-3.9.6-bin.zip"
$wrapperUrl = "https://repo.maven.apache.org/maven2/org/apache/maven/wrapper/maven-wrapper/3.2.0/maven-wrapper-3.2.0.jar"
$MVNW_REPO_URL = $env:MVNW_REPOURL
if (-not $MVNW_REPO_URL) {
  $MVNW_REPO_URL = "https://repo.maven.apache.org/maven2"
}
$distributionUrl = (Get-Content -Raw "$scriptDir/.mvn/wrapper/maven-wrapper.properties" | ConvertFrom-StringData).distributionUrl
if (-not $distributionUrl) {
  Write-Error "Could not find maven.distributionUrl property in .mvn/wrapper/maven-wrapper.properties"
}
$wrapperUrl = (Get-Content -Raw "$scriptDir/.mvn/wrapper/maven-wrapper.properties" | ConvertFrom-StringData).wrapperUrl
Write-Verbose "Distribution URL: $distributionUrl"
Write-Verbose "Wrapper URL: $wrapperUrl"

# calculate various directories
$MAVEN_PROJECTBASEDIR = $scriptDir
$MAVEN_USER_HOME = $env:MAVEN_USER_HOME
if (-not $MAVEN_USER_HOME) {
  $MAVEN_USER_HOME = "$env:USERPROFILE/.m2"
}
$MAVEN_HOME = "$MAVEN_USER_HOME/wrapper/dists/apache-maven-3.9.6"
$MAVEN_WRAPPER_JAR = "$MAVEN_USER_HOME/wrapper/dists/maven-wrapper-3.2.0.jar"

# download the wrapper if necessary
if (-not (Test-Path -LiteralPath $MAVEN_WRAPPER_JAR)) {
  $MAVEN_WRAPPER_JAR_DIR = Split-Path $MAVEN_WRAPPER_JAR
  if (-not (Test-Path -LiteralPath $MAVEN_WRAPPER_JAR_DIR)) {
    Write-Verbose "Creating directory $MAVEN_WRAPPER_JAR_DIR"
    New-Item -ItemType Directory -Force -Path $MAVEN_WRAPPER_JAR_DIR | Out-Null
  }
  Write-Verbose "Downloading from: $wrapperUrl"
  Write-Verbose "Downloading to: $MAVEN_WRAPPER_JAR"

  $webclient = New-Object System.Net.WebClient
  if ($env:MVNW_USERNAME -and $env:MVNW_PASSWORD) {
    $webclient.Credentials = New-Object System.Net.NetworkCredential($env:MVNW_USERNAME, $env:MVNW_PASSWORD)
  }
  [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
  $webclient.DownloadFile($wrapperUrl, $MAVEN_WRAPPER_JAR)
}
Write-Verbose "Using Maven Wrapper from: $MAVEN_WRAPPER_JAR"

# find the Java executable
$JAVA_HOME_ENV = $env:JAVA_HOME
if (-not $JAVA_HOME_ENV) {
  $JAVACMD = "java"
} else {
  $JAVACMD = "$JAVA_HOME_ENV/bin/java"
}

# run the maven wrapper main class
$jarPath = $MAVEN_WRAPPER_JAR
$JAVA_ARGS = @("-classpath", $jarPath, "org.apache.maven.wrapper.MavenWrapperMain", "-Dmaven.multiModuleProjectDirectory=$MAVEN_PROJECTBASEDIR")

# echo command if verbose
if ($env:MVNW_VERBOSE -eq "true") {
  Write-Host $JAVACMD $JAVA_ARGS $args
}

# return the command
"MVN_CMD=$JAVACMD"
