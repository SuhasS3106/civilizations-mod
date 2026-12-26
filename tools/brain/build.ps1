$ErrorActionPreference = 'Stop'
$vswhere = "${env:ProgramFiles(x86)}\Microsoft Visual Studio\Installer\vswhere.exe"
$studio = & $vswhere -latest -property installationPath
$compiler = Get-ChildItem "$studio\VC\Tools\MSVC" | Sort-Object Name | Select-Object -First 1
$nvcc = Join-Path $env:CUDA_PATH 'bin\nvcc.exe'
$out = Join-Path $PSScriptRoot '..\..\build\brains'
New-Item -ItemType Directory -Force $out | Out-Null
& $nvcc -O3 -std=c++17 -use_fast_math -ccbin "$($compiler.FullName)\bin\Hostx64\x64" -o "$out\trainer.exe" "$PSScriptRoot\trainer.cu"
exit $LASTEXITCODE
