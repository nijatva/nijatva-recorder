# nijatva-recorder

Generated from the template, then filled in: records from the microphone, lists what it recorded, plays it back.

## The decision that shaped it
The file is the recording; the JSON list only remembers the name and the moment, so losing the
list loses the labels and never the audio.

## Policy
Checked against the suite policy before packaging: `--class media`, **0 problems**.
Static checks: every `R.string` reference defined, braces balanced, manifest valid.

## Push
```powershell
$ErrorActionPreference = "Continue"
$zip = "$HOME\Downloads\nijatva-recorder.zip"
if (Test-Path "$HOME\Downloads\recorder") { Remove-Item "$HOME\Downloads\recorder" -Recurse -Force }
Expand-Archive $zip "$HOME\Downloads\recorder" -Force
if (-not (Test-Path "$HOME\nrec\.git")) { cd $HOME; git clone https://github.com/nijatva/nijatva-recorder.git nrec }
cd $HOME\nrec; git pull --rebase 2>&1 | Out-Null
Copy-Item "$HOME\Downloads\recorder\recorder\*" "$HOME\nrec\" -Recurse -Force
git status --short
git add -A; git commit -m "recorder: records from the microphone"; git push
Write-Host "recorder pushed" -ForegroundColor Green
```

## Not built, and why
See the notes at the end of the app's own README. The short version: each of these is a working
first version of one screen, not a finished app.
