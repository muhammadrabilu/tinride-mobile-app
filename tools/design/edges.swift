import AppKit
// edges <png> <xdp> <pxPerDp> <topPx> [minRun]: list y (dp) where the colour changes along column x, merging noise
let a = CommandLine.arguments
let rep = NSBitmapImageRep(data: try! Data(contentsOf: URL(fileURLWithPath: a[1])))!
let ppd = Double(a[3])!, top = Int(a[4])!, x = Int(Double(a[2])! * ppd)
func col(_ y: Int) -> (Int, Int, Int) {
    let c = rep.colorAt(x: x, y: y)!.usingColorSpace(.deviceRGB)!
    return (Int(c.redComponent*255), Int(c.greenComponent*255), Int(c.blueComponent*255))
}
var out: [String] = []; var lastY = -10
for y in (top+3)..<rep.pixelsHigh { let prev = col(y-3)
    let c = col(y)
    let d = abs(c.0-prev.0) + abs(c.1-prev.1) + abs(c.2-prev.2)
    if d > 30 && y - lastY > 3 { lastY = y; out.append(String(format: "%.1f %02X%02X%02X", Double(y-top)/ppd, c.0, c.1, c.2)) }
}
print(out.joined(separator: "\n"))
