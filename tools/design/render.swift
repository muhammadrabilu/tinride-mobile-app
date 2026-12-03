import AppKit
import WebKit
// render.swift <svg> <out.png> <fontDir> [scale]
let a = CommandLine.arguments
let svg = try! String(contentsOfFile: a[1], encoding: .utf8)
let fontDir = a[3]
let scale = a.count > 4 ? Double(a[4])! : 2.0
let faces = [("Regular",400),("SemiBold",600),("Bold",700),("ExtraBold",800)].map { n, w in
  "@font-face{font-family:'Plus Jakarta Sans';font-weight:\(w);src:url(data:font/ttf;base64,\(try! Data(contentsOf: URL(fileURLWithPath: "\(fontDir)/PlusJakartaSans-\(n).ttf")).base64EncodedString()));}" }.joined()
let html = "<html><head><style>\(faces) html,body{margin:0;background:#fff} svg{display:block;width:\(390*scale)px;height:auto}</style></head><body>\(svg)</body></html>"
class D: NSObject, WKNavigationDelegate {
  func webView(_ w: WKWebView, didFinish n: WKNavigation!) {
    w.evaluateJavaScript("document.querySelector('svg').getBoundingClientRect().height") { h, _ in
      let height = (h as? Double) ?? 844*scale
      w.frame = NSRect(x: 0, y: 0, width: 390*scale, height: height)
      DispatchQueue.main.asyncAfter(deadline: .now() + 0.8) {
        let c = WKSnapshotConfiguration(); c.rect = w.frame
        w.takeSnapshot(with: c) { img, _ in
          let rep = NSBitmapImageRep(data: img!.tiffRepresentation!)!
          try! rep.representation(using: .png, properties: [:])!.write(to: URL(fileURLWithPath: a[2])); exit(0) }
      }
    }
  }
}
let app = NSApplication.shared
let w = WKWebView(frame: NSRect(x: 0, y: 0, width: 390*scale, height: 3000*scale))
let d = D(); w.navigationDelegate = d
w.loadHTMLString(html, baseURL: URL(fileURLWithPath: fontDir))
app.run()
