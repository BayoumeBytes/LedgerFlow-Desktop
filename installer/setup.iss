[Setup]
AppId={{8e05bf1d-941a-40d7-adf3-f7aba3850915}}
AppName=LedgerFlow
AppVersion=1.0.5
DefaultDirName={pf}\LedgerFlow
DefaultGroupName=LedgerFlow
AllowNoIcons=yes
Uninstallable=yes
OutputDir=output
OutputBaseFilename=LedgerFlow-Setup-1.0.5

[Files]
Source: "..\desktopApp\build\compose\binaries\main-release\app\*"; DestDir: "{app}"; Flags: recursesubdirs createallsubdirs

[Icons]
Name: "{group}\LedgerFlow"; Filename: "{app}\Ledgerflow\LedgerFlow.exe"
Name: "{group}\Uninstall LedgerFlow"; Filename: "{uninstallexe}"

[Run]
Filename: "{app}\Ledgerflow\LedgerFlow.exe"; Description: "Launch LedgerFlow"; Flags: nowait postinstall skipifsilent
