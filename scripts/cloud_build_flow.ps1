[CmdletBinding()]
param()

$ErrorActionPreference = 'Stop'
python "$PSScriptRoot\cloud_build_flow.py" @args
exit $LASTEXITCODE
