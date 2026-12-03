import AppKit
// overlay <a> <b> <out>: b drawn at 50% over a (same size)
let x = CommandLine.arguments
let a = NSImage(contentsOfFile: x[1])!, b = NSImage(contentsOfFile: x[2])!
let ra = a.representations.first as! NSBitmapImageRep
let w = ra.pixelsWide, h = ra.pixelsHigh
let ctx = CGContext(data: nil, width: w, height: h, bitsPerComponent: 8, bytesPerRow: 0, space: CGColorSpaceCreateDeviceRGB(), bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue)!
ctx.draw(ra.cgImage!, in: CGRect(x: 0, y: 0, width: w, height: h))
ctx.setAlpha(0.5)
ctx.draw((b.representations.first as! NSBitmapImageRep).cgImage!, in: CGRect(x: 0, y: 0, width: w, height: h))
try! NSBitmapImageRep(cgImage: ctx.makeImage()!).representation(using: .png, properties: [:])!.write(to: URL(fileURLWithPath: x[3]))
