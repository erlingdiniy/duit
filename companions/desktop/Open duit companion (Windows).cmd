@echo off
rem Opens the offline duit. companion in its own app window (Edge, else Chrome, else the default browser).
rem Nothing is installed and nothing goes online; the page has connect-src 'none'.
set "PAGE=%~dp0..\web\index.html"
for %%I in ("%PAGE%") do set "PAGE=%%~fI"
set "URL=file:///%PAGE:\=/%"
for %%B in ("%ProgramFiles(x86)%\Microsoft\Edge\Application\msedge.exe" "%ProgramFiles%\Microsoft\Edge\Application\msedge.exe" "%ProgramFiles%\Google\Chrome\Application\chrome.exe" "%LocalAppData%\Google\Chrome\Application\chrome.exe") do (
  if exist %%B ( start "" %%B --app="%URL%" --user-data-dir="%LocalAppData%\duit-companion\profile" & exit /b 0 )
)
start "" "%URL%"
