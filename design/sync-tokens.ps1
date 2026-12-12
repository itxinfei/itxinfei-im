#Requires -Version 5
<#
  心飞前端 token 分发脚本（唯一入口）
  真源：design/tokens.json
  产出：四端各一份生成文件，header 标明「勿手改」。改样式的流程只有一条：
        改 design/tokens.json → pwsh design/sync-tokens.ps1 → 提交生成文件

  为什么不用 npm 共享包：四个工程各自独立打包（Vite / uni-app / 静态原型），
  跨目录 import 在静态原型 serve root 外会 404，生成副本更稳。生成文件仍然「单一数据源」。
#>
$ErrorActionPreference = 'Stop'

$root = Split-Path -Parent $PSScriptRoot

function Read-Tokens {
  param([string]$Path)
  (Get-Content -LiteralPath $Path -Raw -Encoding UTF8 | ConvertFrom-Json)
}

# ---- px → rpx：750rpx 设计稿 = 375pt，1px = 2rpx ----
function ConvertTo-Rpx {
  param([string]$Value)
  if ($null -eq $Value) { return $null }
  $v = [string]$Value
  if ($v -match '^(-?\d+(?:\.\d+)?)px$') {
    $n = [double]$matches[1] * 2
    if ($n -eq [math]::Floor($n)) { return ('{0}rpx' -f [int]$n) }
    return ('{0}rpx' -f $n)
  }
  return $v
}

function Emit-Var {
  param([System.Text.StringBuilder]$Sb, [string]$Name, [string]$Value, [bool]$Rpx)
  if ($null -eq $Value -or $Value -eq '') { return }
  $out = if ($Rpx) { ConvertTo-Rpx $Value } else { $Value }
  [void]$Sb.AppendLine("  --xf-$Name`: $out;")
}

function Build-TokenBlock {
  param($Tokens, [string]$Selector, [bool]$Rpx)
  $sb = [System.Text.StringBuilder]::new()
  [void]$sb.AppendLine("$Selector {")

  # 颜色
  $keys = $Tokens.color.PSObject.Properties.Name
  if ($keys.Count) {
    [void]$sb.AppendLine('  /* 品牌与语义色 */')
    foreach ($k in $keys) { Emit-Var -Sb $sb -Name $k -Value $Tokens.color.$k -Rpx $false }
  }
  # 间距 / 圆角 / 字号
  [void]$sb.AppendLine('  /* 间距 4/8/12/16/24/32/36/48 */')
  foreach ($k in $Tokens.space.PSObject.Properties.Name) { Emit-Var -Sb $sb -Name "space-$k" -Value $Tokens.space.$k -Rpx $Rpx }
  foreach ($k in $Tokens.radius.PSObject.Properties.Name) { Emit-Var -Sb $sb -Name "radius-$k" -Value $Tokens.radius.$k -Rpx $Rpx }
  [void]$sb.AppendLine('  /* 字号 12/13/14/16/18/20/24 */')
  foreach ($k in $Tokens.fontSize.PSObject.Properties.Name) { Emit-Var -Sb $sb -Name "fs-$k" -Value $Tokens.fontSize.$k -Rpx $Rpx }
  foreach ($k in $Tokens.lineHeight.PSObject.Properties.Name) { Emit-Var -Sb $sb -Name "lh-$k" -Value $Tokens.lineHeight.$k -Rpx $false }
  foreach ($k in $Tokens.fontWeight.PSObject.Properties.Name) { Emit-Var -Sb $sb -Name "fw-$k" -Value $Tokens.fontWeight.$k -Rpx $false }
  # 阴影 / 尺寸 / 动效 / 层级
  foreach ($k in $Tokens.shadow.PSObject.Properties.Name) { Emit-Var -Sb $sb -Name "shadow-$k" -Value $Tokens.shadow.$k -Rpx $false }
  [void]$sb.AppendLine('  /* 结构尺寸 */')
  foreach ($k in $Tokens.size.PSObject.Properties.Name) { Emit-Var -Sb $sb -Name "size-$k" -Value $Tokens.size.$k -Rpx $Rpx }
  foreach ($k in $Tokens.motion.PSObject.Properties.Name) { Emit-Var -Sb $sb -Name $k -Value $Tokens.motion.$k -Rpx $false }
  [void]$sb.AppendLine("  --xf-font: $($Tokens.font.family);")
  [void]$sb.AppendLine("  --xf-font-mono: $($Tokens.font.mono);")
  foreach ($k in $Tokens.zIndex.PSObject.Properties.Name) { Emit-Var -Sb $sb -Name "z-$k" -Value $Tokens.zIndex.$k -Rpx $false }

  [void]$sb.AppendLine('}')
  return $sb.ToString()
}

function Build-AliasBlock {
  param([hashtable]$Map, [string]$Selector)
  $sb = [System.Text.StringBuilder]::new()
  [void]$sb.AppendLine("$Selector {")
  foreach ($k in ($Map.Keys | Sort-Object)) {
    [void]$sb.AppendLine("  $k`: var(--xf-$($Map[$k]));")
  }
  [void]$sb.AppendLine('}')
  return $sb.ToString()
}

function Write-Out {
  param([string]$Path, [string]$Content)
  $dir = Split-Path -Parent $Path
  if (-not (Test-Path -LiteralPath $dir)) { New-Item -ItemType Directory -Path $dir | Out-Null }
  [IO.File]::WriteAllText($Path, $Content, [Text.UTF8Encoding]::new($false))
  Write-Host "  -> $($Path.Replace($root, ''))" -ForegroundColor DarkGray
}

function New-Header {
  param([string]$Target)
  @"
/* ============================================================
   心飞前端设计 Token —— 生成文件，禁止手改
   真源：design/tokens.json    生成：design/sync-tokens.ps1
   目标：$Target
   改色/改间距/改圆角只改真源，然后重跑脚本；四端会一起变。
   ============================================================ */

"@
}

$tokens = Read-Tokens (Join-Path $PSScriptRoot 'tokens.json')

# ---------------- 1. itxinfei-im-web（桌面/网页，px） ----------------
# web 存量写在 tokens.css 的 --dt-*，这里把颜色/背景/描边别名为统一值；
# 尺寸类（space/radius/fs/shadow）保持 web 原定义，避免既有布局位移。
$webAlias = [ordered]@{
  '--dt-brand'          = 'brand'
  '--dt-brand-hover'    = 'brand-hover'
  '--dt-brand-active'   = 'brand-active'
  '--dt-brand-light'    = 'brand-light'
  '--dt-brand-glow'     = 'brand-glow'
  '--dt-text-primary'   = 'text-primary'
  '--dt-text-regular'   = 'text-regular'
  '--dt-text-secondary' = 'text-secondary'
  '--dt-text-tertiary'  = 'text-tertiary'
  '--dt-text-inverse'   = 'text-inverse'
  '--dt-bg-body'        = 'bg-body'
  '--dt-bg-panel'       = 'bg-soft'      # web 的 panel 是浅灰底，语义对齐 bg-soft
  '--dt-bg-card'        = 'bg-card'
  '--dt-bg-hover'       = 'bg-hover'
  '--dt-bg-active'      = 'bg-active'
  '--dt-bg-sidebar'     = 'bg-sidebar'
  '--dt-bg-mask'        = 'bg-mask'
  '--dt-bg-viewer'      = 'bg-viewer'
  '--dt-border'         = 'border'
  '--dt-border-light'   = 'border-light'
  '--dt-success'        = 'success'
  '--dt-success-light'  = 'success-light'
  '--dt-warning'        = 'warning'
  '--dt-warning-light'  = 'warning-light'
  '--dt-danger'         = 'danger'
  '--dt-danger-light'   = 'danger-light'
  '--dt-unread'         = 'unread'
  '--dt-purple'         = 'purple'
  '--dt-purple-light'   = 'purple-light'
  '--dt-pink'           = 'pink'
  '--dt-pink-light'     = 'pink-light'
  '--dt-brown'          = 'gold'
  '--dt-brown-light'    = 'gold-light'
  '--dt-av-1'           = 'av-1'
  '--dt-av-2'           = 'av-2'
  '--dt-av-3'           = 'av-3'
  '--dt-av-4'           = 'av-4'
  '--dt-av-5'           = 'av-5'
  '--dt-av-6'           = 'av-6'
  '--dt-av-7'           = 'av-7'
  '--dt-av-8'           = 'av-8'
}
$webContent = (New-Header 'itxinfei-im-web') + (Build-TokenBlock $tokens ':root' $false) + "`n" +
  "/* 存量 --dt-* 别名（颜色/背景/描边收敛到统一值；尺寸类不别名，防止既有布局位移） */`n" +
  (Build-AliasBlock $webAlias ':root') + "`n" +
  @"
/* Element Plus 主题对齐 */
:root {
  --el-color-primary: var(--xf-brand);
  --el-border-radius-base: var(--xf-radius-md);
  --el-font-size-base: var(--xf-fs-base);
  --el-text-color-primary: var(--xf-text-primary);
  --el-text-color-regular: var(--xf-text-regular);
  --el-border-color: var(--xf-border);
  --el-fill-color-blank: var(--xf-bg-card);
}
"@
Write-Out (Join-Path $root 'itxinfei-im-web/src/styles/itxinfei-im-tokens.css') $webContent

# ---------------- 2. itxinfei-im-admin-ui（管理端，px） ----------------
$adminAlias = [ordered]@{
  '--c-brand'       = 'brand'
  '--c-brand-600'   = 'brand-hover'
  '--c-brand-300'   = 'brand-300'
  '--c-brand-50'    = 'brand-light'
  '--c-violet'      = 'purple'
  '--c-cyan'        = 'cyan'
  '--c-success'     = 'success'
  '--c-success-50'  = 'success-light'
  '--c-warn'        = 'warning'
  '--c-warn-50'     = 'warning-light'
  '--c-danger'      = 'danger'
  '--c-danger-50'   = 'danger-light'
  '--t-1'           = 'text-primary'
  '--t-2'           = 'text-regular'
  '--t-3'           = 'text-secondary'
  '--t-4'           = 'text-tertiary'
  '--bg-app'        = 'bg-body'
  '--bg-card'       = 'bg-card'
  '--bg-soft'       = 'bg-soft'
  '--bd-1'          = 'border'
  '--bd-2'          = 'border-light'
}
$adminContent = (New-Header 'itxinfei-im-admin-ui') + (Build-TokenBlock $tokens ':root' $false) + "`n" +
  "/* 存量 --c-* / --t-* / --bg-* / --bd-* 别名（只收颜色，间距与圆角阶梯保持各自现状） */`n" +
  (Build-AliasBlock $adminAlias ':root') + "`n"
Write-Out (Join-Path $root 'itxinfei-im-admin-ui/src/styles/itxinfei-im-tokens.css') $adminContent

# ---------------- 3. prototype（静态原型，px） ----------------
$protoAlias = [ordered]@{
  '--dt-brand'          = 'brand'
  '--dt-brand-hover'    = 'brand-hover'
  '--dt-brand-active'   = 'brand-active'
  '--dt-brand-light'    = 'brand-light'
  '--dt-bg-body'        = 'bg-body'
  '--dt-bg-panel'       = 'bg-panel'
  '--dt-bg-hover'       = 'bg-hover'
  '--dt-bg-active'      = 'bg-active'
  '--dt-bg-sidebar'     = 'bg-sidebar'
  '--dt-text-primary'   = 'text-primary'
  '--dt-text-regular'   = 'text-regular'
  '--dt-text-secondary' = 'text-secondary'
  '--dt-text-tertiary'  = 'text-tertiary'
  '--dt-text-placeholder' = 'text-tertiary'
  '--dt-border'         = 'border'
  '--dt-border-light'   = 'border'       # 原型里两者同值，统一到 border，避免分隔线消失
  '--dt-success'        = 'success'
  '--dt-success-light'  = 'success-light'
  '--dt-warning'        = 'warning'
  '--dt-warning-light'  = 'warning-light'
  '--dt-danger'         = 'danger'
  '--dt-danger-light'   = 'danger-light'
  '--dt-unread'         = 'unread'
  '--dt-radius-sm'      = 'radius-sm'
  '--dt-bubble-radius'  = 'radius-bubble'
  '--dt-avatar-chat'    = 'size-avatar-chat'
}
$protoContent = (New-Header 'prototype') + (Build-TokenBlock $tokens ':root' $false) + "`n" +
  "/* 存量 --dt-* 别名（原型是评审基准，语义与 web 端分开映射） */`n" +
  (Build-AliasBlock $protoAlias ':root') + "`n"
Write-Out (Join-Path $root 'prototype/itxinfei-im-tokens.css') $protoContent

# ---------------- 4. itxinfei-im-uniapp（H5/App，rpx） ----------------
# uniapp 的 token 挂在 page/.xf-app 上（小程序/H5 根节点），:root 在小程序端不生效
$appAlias = [ordered]@{
  '--c-brand'        = 'brand'
  '--c-brand-hover'  = 'brand-hover'
  '--c-brand-active' = 'brand-active'
  '--c-brand-light'  = 'brand-light'
  '--c-brand-glow'   = 'brand-glow'
  '--t-1'            = 'text-primary'
  '--t-2'            = 'text-regular'
  '--t-3'            = 'text-secondary'
  '--t-4'            = 'text-tertiary'
  '--bg-body'        = 'bg-body'
  '--bg-soft'        = 'bg-soft'
  '--bg-card'        = 'bg-card'
  '--bg-chip'        = 'bg-chip'
  '--bd-1'           = 'border'
  '--bd-2'           = 'border-light'
  '--c-success'      = 'success'
  '--c-success-light'= 'success-light'
  '--c-warning'      = 'warning'
  '--c-warning-light'= 'warning-light'
  '--c-danger'       = 'danger'
  '--c-danger-light' = 'danger-light'
  '--c-badge'        = 'danger'
  '--c-purple'       = 'purple'
  '--c-purple-light' = 'purple-light'
  '--c-cyan'         = 'cyan'
  '--c-cyan-light'   = 'cyan-light'
  '--c-pink'         = 'pink'
  '--c-pink-light'   = 'pink-light'
  '--c-gold'         = 'gold'
  '--c-gold-light'   = 'gold-light'
}
$appContent = (New-Header 'itxinfei-im-uniapp') + (Build-TokenBlock $tokens 'page, .xf-app' $true) + "`n" +
  "/* 存量 --c-* / --t-* / --bg-* / --bd-* 别名（rpx 端点，只收颜色） */`n" +
  (Build-AliasBlock $appAlias 'page, .xf-app') + "`n"
Write-Out (Join-Path $root 'itxinfei-im-uniapp/src/styles/itxinfei-im-tokens.scss') $appContent

Write-Host ''
Write-Host '同步完成：4 端 token 文件已刷新（真源 design/tokens.json）' -ForegroundColor Green
