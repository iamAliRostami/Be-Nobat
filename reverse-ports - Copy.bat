@echo off
set ADB="D:\Android\sdk\platform-tools\adb.exe"
for /f "tokens=1,2" %%A in ('%ADB% devices') do (
    if "%%B"=="device" (
        %ADB% -s %%A reverse tcp:10810 tcp:10810
        echo Port 10810 forwarded for: %%A
    )
)
