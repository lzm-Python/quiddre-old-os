Add-Type -AssemblyName System.Drawing

$root = $PSScriptRoot
$res  = Join-Path $root 'app\src\main\res'

$dens = @{
    'mdpi'    = 48
    'hdpi'    = 72
    'xhdpi'   = 96
    'xxhdpi'  = 144
    'xxxhdpi' = 192
}

function New-Icon([int]$s, [string]$path) {
    $bmp = New-Object System.Drawing.Bitmap($s, $s)
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $g.Clear([System.Drawing.Color]::Transparent)

    $r = [float]($s * 0.22)
    $rect = New-Object System.Drawing.RectangleF(0, 0, $s, $s)
    $gp = New-Object System.Drawing.Drawing2D.GraphicsPath
    $gp.AddArc(0, 0, $r * 2, $r * 2, 180, 90)
    $gp.AddArc($s - $r * 2, 0, $r * 2, $r * 2, 270, 90)
    $gp.AddArc($s - $r * 2, $s - $r * 2, $r * 2, $r * 2, 0, 90)
    $gp.AddArc(0, $s - $r * 2, $r * 2, $r * 2, 90, 90)
    $gp.CloseFigure()

    $green = [System.Drawing.Color]::FromArgb(46, 158, 91)
    $g.FillPath((New-Object System.Drawing.SolidBrush($green)), $gp)

    $white = New-Object System.Drawing.SolidBrush([System.Drawing.Color]::White)
    $roof = @(
        (New-Object System.Drawing.PointF([float]($s * 0.50), [float]($s * 0.20))),
        (New-Object System.Drawing.PointF([float]($s * 0.13), [float]($s * 0.50))),
        (New-Object System.Drawing.PointF([float]($s * 0.87), [float]($s * 0.50)))
    )
    $g.FillPolygon($white, $roof)
    $g.FillRectangle($white, [float]($s * 0.22), [float]($s * 0.47), [float]($s * 0.56), [float]($s * 0.33))

    $doorBrush = New-Object System.Drawing.SolidBrush($green)
    $g.FillRectangle($doorBrush, [float]($s * 0.435), [float]($s * 0.60), [float]($s * 0.13), [float]($s * 0.20))

    $g.Dispose()
    $bmp.Save($path, [System.Drawing.Imaging.ImageFormat]::Png)
    $bmp.Dispose()
}

foreach ($k in $dens.Keys) {
    $dir = Join-Path $res ("mipmap-" + $k)
    New-Item -ItemType Directory -Force -Path $dir | Out-Null
    New-Icon $dens[$k] (Join-Path $dir 'ic_launcher.png')
    Write-Host ("icon " + $k + " " + $dens[$k])
}
Write-Host '图标生成完毕'