# 需求统计自动汇总（07-需求清单总览 的唯一数据来源）
# 用法：pwsh docs/tools/req-stats.ps1
# 规则：只统计 08/09/10 中以"表格首列编号"或"编号开头的定义行"，跨文档镜像/引用不计入。
$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

$root = Split-Path -Parent $PSScriptRoot
$docDir = Join-Path $root '需求文档'
$files = @('08-IM 核心需求明细.md', '09-协同办公需求.md', '10-平台模块与管理后台需求.md')

# 期望基数（与 07 的分层表一致；修改需求数时必须同步这里和 07）
$expect = [ordered]@{
    'IM-S' = 10; 'IM-M' = 18; 'IM-D' = 12; 'IM-U' = 7; 'IM-SE' = 8; 'IM-C' = 10; 'IM-G' = 10
    'CO-C' = 10; 'CO-G' = 10; 'CO-F' = 6; 'CO-D' = 5; 'CO-S' = 6; 'PL-CA' = 8
    'PL-W' = 4; 'PL-T' = 6; 'PL-A' = 7; 'PL-C' = 12; 'PL-E' = 7; 'PL-AI' = 5; 'PL-S' = 9; 'PL-P' = 6
    'AD-M' = 10; 'AD-G' = 7; 'AD-MS' = 7; 'AD-A' = 4; 'AD-SC' = 7
    # 移动端（uniapp，见 09 F18）。模块码只用单个字母，避免 MB-C 把 MB-CT 这类前缀吞掉
    'MB-H' = 5; 'MB-C' = 8; 'MB-A' = 4; 'MB-W' = 3; 'MB-D' = 3; 'MB-S' = 3; 'MB-M' = 4; 'MB-T' = 5
}

$pat = '(?<![A-Za-z0-9_-])((?:IM|CO|PL|AD|MB)-[A-Z]{1,3}-\d{3})(?![0-9])'
$ids = @{}
foreach ($fn in $files) {
    $path = Join-Path $docDir $fn
    $lines = Get-Content -LiteralPath $path -Encoding UTF8
    for ($i = 0; $i -lt $lines.Count; $i++) {
        $trim = $lines[$i].Trim()
        foreach ($m in [regex]::Matches($lines[$i], $pat)) {
            $id = $m.Groups[1].Value
            $isDef = $false
            if ($trim -match '^\|') {
                $first = $trim.Trim('|').Split('|')[0].Trim()
                if ($first -eq $id) { $isDef = $true }
            }
            elseif ($trim -match "^$([regex]::Escape($id))\s") { $isDef = $true }
            if ($isDef) { $ids[$id] = "${fn}:$($i+1)" }
        }
    }
}

$total = 0
$bad = @()
foreach ($mod in $expect.Keys) {
    $mine = $ids.Keys | Where-Object { $_ -like "$mod-*" }
    $cnt = $mine.Count
    $total += $cnt
    if ($cnt -ne $expect[$mod]) { $bad += "$mod 期望 $($expect[$mod]) 实际 $cnt" }
    '{0,-6} {1,3} / {2,3}' -f $mod, $cnt, $expect[$mod]
}
"`n合计编号: $total  期望: $(($expect.Values | Measure-Object -Sum).Sum)"
if ($bad) { "`n差异："; $bad } else { "`n全部模块数量一致。" }
if ($total -ne 246) { "`n[FAIL] 总数不等于 246，请检查 08/09/10 是否新增/删除了未登记的编号。" } else { "`n[OK] 总数 246 与 07 统计口径一致。" }
