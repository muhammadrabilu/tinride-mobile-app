import AppKit
// crop <in> <out> <x> <y> <w> <h> <outWidth>: crop a pixel rect from the top-left, scale to outWidth.
// The output is always h × (outWidth / w) tall; parts outside the source stay white (no stretching).
let a = CommandLine.arguments
let rep = NSBitmapImageRep(data: try! Data(contentsOf: URL(fileURLWithPath: a[1])))!
let cg = rep.cgImage!
let x = Int(a[3])!, y = Int(a[4])!, w = Int(a[5])!, h = Int(a[6])!
let ow = Int(a[7])!; let s = Double(ow) / Double(w); let oh = Int(Double(h) * s)
let ch = min(h, cg.height - y), cw = min(w, cg.width - x)
let cut = cg.cropping(to: CGRect(x: x, y: y, width: cw, height: ch))!
let ctx = CGContext(data: nil, width: ow, height: oh, bitsPerComponent: 8, bytesPerRow: 0, space: CGColorSpaceCreateDeviceRGB(), bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue)!
ctx.setFillColor(NSColor.white.cgColor); ctx.fill(CGRect(x: 0, y: 0, width: ow, height: oh))
ctx.interpolationQuality = .high
let dh = Double(ch) * s
ctx.draw(cut, in: CGRect(x: 0, y: Double(oh) - dh, width: Double(cw) * s, height: dh))
try! NSBitmapImageRep(cgImage: ctx.makeImage()!).representation(using: .png, properties: [:])!.write(to: URL(fileURLWithPath: a[2]))
