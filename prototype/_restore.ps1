# 从会话记录重建 prototype HTML：按时间序重放 write / string_replace / multi_edit
$Files = @('dingtalk-mockup.html','dingtalk-approval.html','dingtalk-calendar.html','dingtalk-contacts.html','dingtalk-docs.html','dingtalk-mail.html','dingtalk-call.html','dingtalk-session-list.html','dingtalk-chat.html')
$OutDir = "D:\MyCode\im\prototype\_restore"
$ErrorActionPreference = 'Stop'
$jsonls = @(
  "C:\Users\itxinfei\.catpaw\projects\D--MyCode-im\7901160a-5b78-4e6d-b42d-a7e61ae577e7.jsonl",
  "C:\Users\itxinfei\.catpaw\projects\D--MyCode-im\76cc1589-2b8d-4a3e-914a-d701a400b89b.jsonl"
)
if(-not (Test-Path $OutDir)){ New-Item -ItemType Directory -Path $OutDir | Out-Null }

$state = @{}      # file -> content
$log = @{}        # file -> list of messages
foreach($f in $Files){ $state[$f] = $null; $log[$f] = (New-Object System.Collections.Generic.List[string]) }

function Apply-Replace($content, $old, $new, $file, $tag){
  if($null -eq $content){ return $null }
  $idx = $content.IndexOf($old)
  if($idx -lt 0){ $script:log[$file].Add("$tag MISS") | Out-Null; return $content }
  $cnt = ([regex]::Matches($content, [regex]::Escape($old))).Count
  if($cnt -gt 1){ $script:log[$file].Add("$tag DUP($cnt)") | Out-Null; return $content }
  $script:log[$file].Add("$tag ok") | Out-Null
  return $content.Remove($idx, $old.Length).Insert($idx, $new)
}

foreach($jf in $jsonls){
  $li = 0
  foreach($line in [IO.File]::ReadLines($jf)){
    $li++
    if($line -notmatch '"tool_use"'){ continue }
    if($line -notmatch 'prototype'){ continue }
    $o = $line | ConvertFrom-Json
    foreach($c in $o.message.content){
      if($c.type -ne 'tool_use'){ continue }
      $name = $c.toolName
      if($name -notin @('write','string_replace','multi_edit')){ continue }
      $p = $c.toolParams
      if($p -is [string]){ try{ $p = $p | ConvertFrom-Json }catch{ continue } }
      $fp = [string]$p.file_path
      if(-not $fp){ continue }
      $bn = Split-Path $fp -Leaf
      if($Files -notcontains $bn){ continue }
      $tag = "$([IO.Path]::GetFileName($jf)):$li $name"
      if($name -eq 'write'){
        $state[$bn] = [string]$p.contents
        $log[$bn].Add("$tag WRITE len=$($state[$bn].Length)") | Out-Null
      } elseif($name -eq 'string_replace'){
        $state[$bn] = Apply-Replace $state[$bn] ([string]$p.old_string) ([string]$p.new_string) $bn $tag
      } elseif($name -eq 'multi_edit'){
        foreach($e in $p.edits){
          $state[$bn] = Apply-Replace $state[$bn] ([string]$e.old_string) ([string]$e.new_string) $bn "$tag edit"
        }
      }
    }
  }
}

foreach($f in $Files){
  $content = $state[$f]
  $out = Join-Path $OutDir $f
  if($null -eq $content){
    Write-Output ("[$f] NO BASE (无 write 基线)")
  } else {
    [IO.File]::WriteAllText($out, $content, [Text.UTF8Encoding]::new($false))
    Write-Output ("[$f] restored len=$($content.Length) lines=$(($content -split "`n").Count)")
  }
  $miss = @($log[$f] | Where-Object { $_ -match 'MISS|DUP' })
  Write-Output ("   edits=$($log[$f].Count) miss=$($miss.Count)")
  if($miss.Count -gt 0){ $miss | Select-Object -First 8 | ForEach-Object { Write-Output ('   - ' + $_) } }
}
