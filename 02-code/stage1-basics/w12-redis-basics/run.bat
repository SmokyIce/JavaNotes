@echo off
chcp 65001 > nul
cd /d "%~dp0"

if not exist out mkdir out
dir /s /b src\main\java\*.java > sources.txt

echo [1/2] javac ...
javac -encoding UTF-8 -cp "lib/*" -d out @sources.txt
if errorlevel 1 goto :eof

set TARGET=%1
if "%TARGET%"=="" set TARGET=day1.RedisTypes
echo %TARGET% | findstr /c:"." > nul
if errorlevel 1 (
  set FULL=com.newt.java48.w12.day1.%TARGET%
) else (
  set FULL=com.newt.java48.w12.%TARGET%
)

echo [2/2] java %FULL%
java -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8 -cp "out;lib/*" %FULL%
