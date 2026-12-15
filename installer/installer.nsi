Unicode true
!include "MUI2.nsh"
!define VID "fabric-loader-0.16.14-1.21.1"
!define UNKEY "Software\Microsoft\Windows\CurrentVersion\Uninstall\VIBECLIENT"
Name "VIBECLIENT"
OutFile "VIBECLIENT-Setup.exe"
RequestExecutionLevel user
InstallDir "$APPDATA\.vibeclient"

!define MUI_WELCOMEPAGE_TEXT "This adds VIBECLIENT (Minecraft 1.21.1) to your Minecraft Launcher.$\r$\n$\r$\nClose the Minecraft Launcher before continuing."
!define MUI_FINISHPAGE_TEXT "Done. Open VIBECLIENT from your desktop and press Play."
!insertmacro MUI_PAGE_WELCOME
!insertmacro MUI_PAGE_INSTFILES
!insertmacro MUI_PAGE_FINISH
!insertmacro MUI_UNPAGE_CONFIRM
!insertmacro MUI_UNPAGE_INSTFILES
!insertmacro MUI_LANGUAGE "English"

Section
  IfFileExists "$APPDATA\.minecraft\launcher_profiles.json" found
    MessageBox MB_ICONSTOP "Minecraft Launcher data wasn't found. Install Minecraft Java Edition, open the launcher once, then run this again." /SD IDOK
    Abort
  found:
  SetOutPath "$INSTDIR\mods"
  Delete "$INSTDIR\mods\vibeclient-*.jar"
  File "payload\mods\*.jar"
  SetOutPath "$INSTDIR"
  File "payload\vibeclient-launcher.exe"
  CreateShortcut "$DESKTOP\VIBECLIENT.lnk" "$INSTDIR\vibeclient-launcher.exe"
  CreateShortcut "$SMPROGRAMS\VIBECLIENT.lnk" "$INSTDIR\vibeclient-launcher.exe"
  SetOutPath "$APPDATA\.minecraft\versions\${VID}"
  File "payload\${VID}.json"
  InitPluginsDir
  File "/oname=$PLUGINSDIR\add-profile.ps1" "add-profile.ps1"
  nsExec::ExecToLog 'powershell -NoProfile -ExecutionPolicy Bypass -File "$PLUGINSDIR\add-profile.ps1" -McDir "$APPDATA\.minecraft" -GameDir "$INSTDIR" -VersionId "${VID}"'
  Pop $0
  StrCmp $0 "0" ok
    MessageBox MB_ICONSTOP "Couldn't add VIBECLIENT to the Minecraft Launcher (error $0)." /SD IDOK
    Abort
  ok:
  WriteUninstaller "$INSTDIR\Uninstall.exe"
  WriteRegStr HKCU "${UNKEY}" "DisplayName" "VIBECLIENT"
  WriteRegStr HKCU "${UNKEY}" "Publisher" "VIBE DEVELOPER"
  WriteRegStr HKCU "${UNKEY}" "UninstallString" '"$INSTDIR\Uninstall.exe"'
SectionEnd

Section "Uninstall"
  ; Leaves worlds, screenshots and settings in place.
  Delete "$INSTDIR\mods\vibeclient-*.jar"
  Delete "$INSTDIR\Uninstall.exe"
  Delete "$INSTDIR\vibeclient-launcher.exe"
  Delete "$DESKTOP\VIBECLIENT.lnk"
  Delete "$SMPROGRAMS\VIBECLIENT.lnk"
  DeleteRegKey HKCU "${UNKEY}"
SectionEnd
