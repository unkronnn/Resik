; Resik Desktop Admin — NSIS Windows Installer Script (v3.8.5)
; Prerequisites:
;   1. mvn -B package   (runs JUnit 5 tests & produces target/resik-desktop-1.0.0.jar)
;   2. jpackage --type app-image --name ResikAdmin --app-version 3.8.5 \
;        --icon src/main/resources/resik-icon.ico --input target \
;        --main-jar resik-desktop-1.0.0.jar --main-class com.resik.admin.Launcher \
;        --runtime-image <PATH_TO_JRE_17> --dest target/app-image
;   3. makensis packaging/resik-installer.nsi

!define APPNAME "Resik"
!define APPVERSION "3.8.5"

Name "${APPNAME} Admin ${APPVERSION}"
OutFile "..\target\Resik-Admin-Setup-v${APPVERSION}.exe"
InstallDir "$PROGRAMFILES64\${APPNAME}"
RequestExecutionLevel admin
ShowInstDetails show
SetCompressor /SOLID lzma

!include "MUI2.nsh"
!include "LogicLib.nsh"

!define ICON_SRC "..\src\main\resources\resik-icon.ico"
!define IMAGE_SRC "..\target\app-image\ResikAdmin"

!define MUI_ICON "${ICON_SRC}"
!define MUI_UNICON "${ICON_SRC}"
!define MUI_FINISHPAGE_RUN "$INSTDIR\ResikAdmin.exe"
!define MUI_FINISHPAGE_RUN_TEXT "Jalankan Resik Admin sekarang"

!insertmacro MUI_PAGE_WELCOME
!insertmacro MUI_PAGE_DIRECTORY
!insertmacro MUI_PAGE_INSTFILES
!insertmacro MUI_PAGE_FINISH
!insertmacro MUI_UNPAGE_WELCOME
!insertmacro MUI_UNPAGE_CONFIRM
!insertmacro MUI_UNPAGE_INSTFILES
!insertmacro MUI_LANGUAGE "English"

Function .onInit
    nsExec::Exec 'taskkill /F /IM ResikAdmin.exe /T'
    nsExec::Exec 'taskkill /F /IM javaw.exe /T'
    Sleep 400
    ReadRegStr $R0 HKLM "Software\Microsoft\Windows\CurrentVersion\Uninstall\${APPNAME}" "UninstallString"
    ${If} $R0 != ""
        ExecWait '"$R0" /S _?=$INSTDIR'
    ${EndIf}
FunctionEnd

Section "Install"
    SetOutPath "$INSTDIR"
    File /r "${IMAGE_SRC}\*.*"
    File "${ICON_SRC}"

    FileOpen $1 "$INSTDIR\resik-debug.bat" w
    FileWrite $1 '@echo off$\r$\n'
    FileWrite $1 'cd /d "%~dp0"$\r$\n'
    FileWrite $1 '"%~dp0runtime\bin\java.exe" -jar "%~dp0app\resik-desktop-1.0.0.jar"$\r$\n'
    FileWrite $1 'pause$\r$\n'
    FileClose $1

    CreateShortCut "$DESKTOP\Resik Admin.lnk" "$INSTDIR\ResikAdmin.exe" "" "$INSTDIR\resik-icon.ico"
    CreateDirectory "$SMPROGRAMS\Resik"
    CreateShortCut "$SMPROGRAMS\Resik\Resik Admin.lnk" "$INSTDIR\ResikAdmin.exe" "" "$INSTDIR\resik-icon.ico"
    CreateShortCut "$SMPROGRAMS\Resik\Resik Admin (Debug).lnk" "$INSTDIR\resik-debug.bat" "" "$INSTDIR\resik-icon.ico"
    CreateShortCut "$SMPROGRAMS\Resik\Uninstall Resik.lnk" "$INSTDIR\uninstall.exe" "" "$INSTDIR\resik-icon.ico"

    WriteUninstaller "$INSTDIR\uninstall.exe"
    WriteRegStr HKLM "Software\Microsoft\Windows\CurrentVersion\Uninstall\${APPNAME}" "DisplayName" "${APPNAME} Admin"
    WriteRegStr HKLM "Software\Microsoft\Windows\CurrentVersion\Uninstall\${APPNAME}" "DisplayVersion" "${APPVERSION}"
    WriteRegStr HKLM "Software\Microsoft\Windows\CurrentVersion\Uninstall\${APPNAME}" "Publisher" "Resik"
    WriteRegStr HKLM "Software\Microsoft\Windows\CurrentVersion\Uninstall\${APPNAME}" "UninstallString" "$INSTDIR\uninstall.exe"
    WriteRegStr HKLM "Software\Microsoft\Windows\CurrentVersion\Uninstall\${APPNAME}" "DisplayIcon" "$INSTDIR\resik-icon.ico"
SectionEnd

Section "Uninstall"
    nsExec::Exec 'taskkill /F /IM ResikAdmin.exe /T'
    Sleep 300
    Delete "$INSTDIR\ResikAdmin.exe"
    Delete "$INSTDIR\resik-debug.bat"
    Delete "$INSTDIR\resik-icon.ico"
    RMDir /r "$INSTDIR\app"
    RMDir /r "$INSTDIR\runtime"
    Delete "$INSTDIR\uninstall.exe"
    RMDir "$INSTDIR"
    Delete "$DESKTOP\Resik Admin.lnk"
    RMDir /r "$SMPROGRAMS\Resik"
    DeleteRegKey HKLM "Software\Microsoft\Windows\CurrentVersion\Uninstall\${APPNAME}"
SectionEnd
