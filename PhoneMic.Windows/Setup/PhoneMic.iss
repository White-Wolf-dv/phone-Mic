; Phone Mic for Windows v1.3.0 — Inno Setup Installer Script
; Before compiling this script in Inno Setup:
;   dotnet publish -c Release -r win-x64 --self-contained false

#define MyAppName "Phone Mic"
#define MyAppVersion "1.3.1"
#define MyAppPublisher "White-Wolf-dv"
#define MyAppExeName "PhoneMic.exe"
#define PublishDir "..\bin\Release\net11.0-windows10.0.19041.0\win-x64\publish"

[Setup]
AppId={{E8A74C1B-5F93-4D62-9A2E-8C41B9D72F01}
AppName={#MyAppName}
AppVersion={#MyAppVersion}
AppVerName={#MyAppName} {#MyAppVersion}
AppPublisher={#MyAppPublisher}
DefaultDirName={autopf}\{#MyAppName}
DefaultGroupName={#MyAppName}
DisableProgramGroupPage=yes
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
PrivilegesRequired=admin
OutputDir=Output
OutputBaseFilename=PhoneMic-Setup-v{#MyAppVersion}-win-x64
SetupIconFile=..\Assets\icon.ico
UninstallDisplayIcon={app}\{#MyAppExeName}
Compression=lzma2/ultra64
SolidCompression=yes
WizardStyle=modern
CloseApplications=yes

[Languages]
Name: "english"; MessagesFile: "compiler:Default.isl"

[Tasks]
Name: "desktopicon"; Description: "{cm:CreateDesktopIcon}"; GroupDescription: "{cm:AdditionalIcons}"; Flags: unchecked
Name: "firewallrule"; Description: "Allow Phone Mic Wi-Fi Audio (UDP Port 5555) in Windows Firewall"; GroupDescription: "Network Configuration:"

[Files]
Source: "{#PublishDir}\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{autoprograms}\{#MyAppName}"; Filename: "{app}\{#MyAppExeName}"; IconFilename: "{app}\{#MyAppExeName}"
Name: "{autodesktop}\{#MyAppName}"; Filename: "{app}\{#MyAppExeName}"; IconFilename: "{app}\{#MyAppExeName}"; Tasks: desktopicon

[Run]
; باز کردن خودکار پورت UDP 5555 در فایروال ویندوز هنگام نصب
Filename: "netsh"; Parameters: "advfirewall firewall add rule name=""PhoneMic UDP 5555"" dir=in action=allow protocol=UDP localport=5555"; Flags: runhidden; Tasks: firewallrule
Filename: "{app}\{#MyAppExeName}"; Description: "{cm:LaunchProgram,{#StringChange(MyAppName, '&', '&&')}}"; Flags: nowait postinstall skipifsilent

[UninstallRun]
Filename: "netsh"; Parameters: "advfirewall firewall delete rule name=""PhoneMic UDP 5555"""; Flags: runhidden; RunOnceId: "RemovePhoneMicFirewall"
