import AppKit
let args = Array(CommandLine.arguments.dropFirst())
let out = args.last!; let ins = args.dropLast().map { NSImage(contentsOfFile: $0)! }
let h: CGFloat = 1200; let ws = ins.map { $0.size.width * h / $0.size.height }
let W = ws.reduce(0,+) + CGFloat(ins.count-1)*20
let rep = NSBitmapImageRep(bitmapDataPlanes: nil, pixelsWide: Int(W), pixelsHigh: Int(h), bitsPerSample: 8, samplesPerPixel: 4, hasAlpha: true, isPlanar: false, colorSpaceName: .deviceRGB, bytesPerRow: 0, bitsPerPixel: 0)!
NSGraphicsContext.saveGraphicsState(); NSGraphicsContext.current = NSGraphicsContext(bitmapImageRep: rep)
NSColor.gray.setFill(); NSRect(x:0,y:0,width:W,height:h).fill()
var x: CGFloat = 0
for (i,im) in ins.enumerated() { im.draw(in: NSRect(x:x,y:0,width:ws[i],height:h)); x += ws[i]+20 }
NSGraphicsContext.restoreGraphicsState()
try! rep.representation(using: .png, properties: [:])!.write(to: URL(fileURLWithPath: out))
