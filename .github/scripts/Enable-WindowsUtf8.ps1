param(
    [string]$JavaHome = $env:JAVA_HOME,
    [string]$ScratchDirectory = $env:RUNNER_TEMP
)

$ErrorActionPreference = 'Stop'
$PSNativeCommandArgumentPassing = 'Standard'
if ([Environment]::OSVersion.Platform -ne [PlatformID]::Win32NT) { throw 'Windows is required' }
if (!$JavaHome -or !$ScratchDirectory) { throw 'JAVA_HOME and a scratch directory are required' }

# JDK 25 converts Windows command-line arguments through CP_ACP before main().
# Opt the disposable CI launchers into the standard Windows UTF-8 process mode:
# https://learn.microsoft.com/windows/win32/sbscs/application-manifests#activecodepage
# Preserve their existing manifests, including compatibility and UAC settings.
$sdkBin = Join-Path ${env:ProgramFiles(x86)} 'Windows Kits/10/bin'
$mt = Get-ChildItem (Join-Path $sdkBin '10.*/x64/mt.exe') -File |
    Sort-Object { [version]$_.Directory.Parent.Name } -Descending | Select-Object -First 1
if (!$mt) { throw 'The Windows SDK manifest tool (mt.exe) is required' }
$scratch = New-Item -ItemType Directory -Force (Join-Path $ScratchDirectory 'jdk-utf8-manifests')

foreach ($name in @('java', 'javac', 'jar', 'javadoc')) {
    $executable = (Resolve-Path (Join-Path $JavaHome "bin/$name.exe")).Path
    $manifestPath = Join-Path $scratch.FullName "$name.manifest"
    & $mt.FullName '-nologo' "-inputresource:$executable;#1" "-out:$manifestPath"
    if ($LASTEXITCODE) { throw "Could not extract $name's manifest" }
    $document = [System.Xml.XmlDocument]::new()
    $document.PreserveWhitespace = $true
    $document.Load($manifestPath)
    $namespaces = [System.Xml.XmlNamespaceManager]::new($document.NameTable)
    $namespaces.AddNamespace('a3', 'urn:schemas-microsoft-com:asm.v3')
    $namespaces.AddNamespace('w', 'http://schemas.microsoft.com/SMI/2019/WindowsSettings')
    $application = $document.DocumentElement.SelectSingleNode('a3:application', $namespaces)
    if (!$application) {
        $application = $document.CreateElement('application', 'urn:schemas-microsoft-com:asm.v3')
        [void]$document.DocumentElement.AppendChild($application)
    }
    $settings = $application.SelectSingleNode('a3:windowsSettings', $namespaces)
    if (!$settings) {
        $settings = $document.CreateElement('windowsSettings', 'urn:schemas-microsoft-com:asm.v3')
        [void]$application.AppendChild($settings)
    }
    $codePage = $settings.SelectSingleNode('w:activeCodePage', $namespaces)
    if (!$codePage) {
        $codePage = $document.CreateElement('activeCodePage', 'http://schemas.microsoft.com/SMI/2019/WindowsSettings')
        [void]$settings.AppendChild($codePage)
    }
    $codePage.InnerText = 'UTF-8'
    $document.Save($manifestPath)
    & $mt.FullName '-nologo' '-manifest' $manifestPath "-outputresource:$executable;#1"
    if ($LASTEXITCODE) { throw "Could not configure $name's manifest" }
}

$probe = Join-Path $scratch.FullName 'VerifyNativeUtf8.java'
$source = @'
class VerifyNativeUtf8 {
    public static void main(String[] args) {
        if (!java.nio.charset.Charset.forName(System.getProperty("native.encoding"))
                .equals(java.nio.charset.StandardCharsets.UTF_8)
                || !java.util.Arrays.equals(args, new String[]{"\uD83D\uDE42", "", "-cp", "two words"})) {
            throw new AssertionError("UTF-8 native argument roundtrip failed");
        }
        System.out.println("UTF-8 native code page and Unicode/empty arguments verified");
    }
}
'@
[IO.File]::WriteAllText($probe, $source, [Text.UTF8Encoding]::new($false))
& (Join-Path $JavaHome 'bin/java.exe') $probe ([char]::ConvertFromUtf32(0x1f642)) '' '-cp' 'two words'
if ($LASTEXITCODE) { throw 'The configured JDK failed the native UTF-8 probe' }
