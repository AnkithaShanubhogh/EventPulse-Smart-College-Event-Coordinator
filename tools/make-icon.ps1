# Generates a Windows .ico from the login hero artwork, focusing on the
# bright centre-right mass. Pure .NET/System.Drawing - no extra tools.
param(
    [string]$Source = "assets/login-hero.png",
    [string]$Target = "assets/eventpulse.ico"
)

Add-Type -AssemblyName System.Drawing

$srcPath = (Resolve-Path $Source).Path
$src = [System.Drawing.Image]::FromFile($srcPath)
$size = 256
$bmp = New-Object System.Drawing.Bitmap $size, $size
$g = [System.Drawing.Graphics]::FromImage($bmp)
$g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
$g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::HighQuality
$g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality

$side = [Math]::Min($src.Width, $src.Height)
$sx = [int](($src.Width - $side) * 0.60)
$sy = [int](($src.Height - $side) * 0.50)
$destRect = New-Object System.Drawing.Rectangle 0, 0, $size, $size
$srcRect = New-Object System.Drawing.Rectangle $sx, $sy, $side, $side
$g.DrawImage($src, $destRect, $srcRect, [System.Drawing.GraphicsUnit]::Pixel)
$g.Dispose()

$ms = New-Object System.IO.MemoryStream
$bmp.Save($ms, [System.Drawing.Imaging.ImageFormat]::Png)
$png = $ms.ToArray()
$bmp.Dispose()
$ms.Dispose()
$src.Dispose()

# ICO container with a single 256x256 PNG payload (supported since Vista).
$fs = [System.IO.File]::Create($Target)
$bw = New-Object System.IO.BinaryWriter $fs
$bw.Write([UInt16]0)      # reserved
$bw.Write([UInt16]1)      # type: icon
$bw.Write([UInt16]1)      # one image
$bw.Write([Byte]0)        # width 0 = 256
$bw.Write([Byte]0)        # height 0 = 256
$bw.Write([Byte]0)        # palette colours
$bw.Write([Byte]0)        # reserved
$bw.Write([UInt16]1)      # colour planes
$bw.Write([UInt16]32)     # bits per pixel
$bw.Write([UInt32]$png.Length)
$bw.Write([UInt32]22)     # offset: header (6) + one directory entry (16)
$bw.Write($png)
$bw.Close()
$fs.Close()

Write-Host ("Wrote {0} ({1} bytes)" -f $Target, $png.Length)
