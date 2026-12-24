import ComposeApp
import GoogleMaps
import UIKit

/// Makes Google maps for the Compose screens (TinMap). Registered in the AppDelegate when the app has a maps key.
final class GoogleMapFactory: NativeMapFactory {
    func create() -> NativeMap { GoogleMapBridge() }
}

/// One Google map. Kotlin sends what to show as JSON (TinMap.ios.kt, encodeForSwift): pins, the route, whether to
/// show the phone's position, the design's colours and the map style.
final class GoogleMapBridge: NSObject, NativeMap {
    private let map: GMSMapView
    private var markers: [GMSMarker] = []
    private var line: GMSPolyline?
    private var styled = false
    /// The points last fitted, so the camera only moves when they change (the person can pan in between).
    private var fitted: [[Double]] = []

    override init() {
        let options = GMSMapViewOptions()
        options.camera = GMSCameraPosition(latitude: 9.8965, longitude: 8.8583, zoom: 13)
        map = GMSMapView(options: options)
        map.settings.compassButton = false
        map.settings.myLocationButton = false
        map.settings.indoorPicker = false
        super.init()
    }

    func view() -> UIView { map }

    func show(json: String) {
        guard let data = json.data(using: .utf8),
              let content = try? JSONSerialization.jsonObject(with: data) as? [String: Any] else { return }
        let colors = content["colors"] as? [String: String] ?? [:]
        let ink = UIColor(hex: colors["ink"]), yellow = UIColor(hex: colors["yellow"]), white = UIColor(hex: colors["white"])

        if !styled, let style = content["style"] as? String {
            map.mapStyle = try? GMSMapStyle(jsonString: style)
            styled = true
        }
        let top = CGFloat((content["topInset"] as? NSNumber)?.doubleValue ?? 0)
        map.padding = UIEdgeInsets(top: top, left: 0, bottom: 0, right: 0)
        map.isMyLocationEnabled = (content["myLocation"] as? Bool) ?? false

        markers.forEach { $0.map = nil }
        markers = []
        var points: [[Double]] = []
        for pin in content["pins"] as? [[String: Any]] ?? [] {
            guard let lat = (pin["lat"] as? NSNumber)?.doubleValue, let lng = (pin["lng"] as? NSNumber)?.doubleValue else { continue }
            let marker = GMSMarker(position: CLLocationCoordinate2D(latitude: lat, longitude: lng))
            marker.iconView = pinView(pin["kind"] as? String ?? "", ink: ink, yellow: yellow, white: white)
            marker.groundAnchor = CGPoint(x: 0.5, y: 0.5)
            marker.map = map
            markers.append(marker)
            points.append([lat, lng])
        }

        line?.map = nil
        line = nil
        let route = (content["route"] as? [[NSNumber]] ?? []).map { $0.map { $0.doubleValue } }.filter { $0.count == 2 }
        if route.count >= 2 {
            let path = GMSMutablePath()
            route.forEach { path.add(CLLocationCoordinate2D(latitude: $0[0], longitude: $0[1])) }
            let polyline = GMSPolyline(path: path)
            polyline.strokeColor = ink
            polyline.strokeWidth = 5
            polyline.map = map
            line = polyline
            points += route
        }

        if points != fitted {
            fitted = points
            if points.count >= 2 {
                var bounds = GMSCoordinateBounds()
                points.forEach { bounds = bounds.includingCoordinate(CLLocationCoordinate2D(latitude: $0[0], longitude: $0[1])) }
                map.animate(with: GMSCameraUpdate.fit(bounds, withPadding: 56))
            } else if let only = points.first {
                map.animate(toLocation: CLLocationCoordinate2D(latitude: only[0], longitude: only[1]))
                map.animate(toZoom: 15)
            } else if (content["hasCenter"] as? Bool) == true, let c = content["center"] as? [NSNumber], c.count == 2 {
                map.animate(toLocation: CLLocationCoordinate2D(latitude: c[0].doubleValue, longitude: c[1].doubleValue))
                map.animate(toZoom: 15)
            }
        }
    }

    /// The designs' markers: pickup a yellow dot with an ink ring, drop-off an ink square, the car ink with a yellow
    /// edge, you an ink dot with a white ring.
    private func pinView(_ kind: String, ink: UIColor, yellow: UIColor, white: UIColor) -> UIView {
        let v = UIView()
        switch kind {
        case "Pickup":
            v.frame = CGRect(x: 0, y: 0, width: 22, height: 22)
            v.backgroundColor = yellow
            v.layer.cornerRadius = 11
            v.layer.borderWidth = 4
            v.layer.borderColor = ink.cgColor
        case "Dropoff":
            v.frame = CGRect(x: 0, y: 0, width: 20, height: 20)
            v.backgroundColor = ink
            v.layer.cornerRadius = 5
            v.layer.borderWidth = 3
            v.layer.borderColor = white.cgColor
        case "Car":
            v.frame = CGRect(x: 0, y: 0, width: 26, height: 26)
            v.backgroundColor = ink
            v.layer.cornerRadius = 8
            v.layer.borderWidth = 3
            v.layer.borderColor = yellow.cgColor
            let dot = UIView(frame: CGRect(x: 9, y: 9, width: 8, height: 8))
            dot.backgroundColor = yellow
            dot.layer.cornerRadius = 4
            v.addSubview(dot)
        default:
            v.frame = CGRect(x: 0, y: 0, width: 20, height: 20)
            v.backgroundColor = ink
            v.layer.cornerRadius = 10
            v.layer.borderWidth = 4
            v.layer.borderColor = white.cgColor
        }
        return v
    }
}

private extension UIColor {
    /// "#rrggbb" from the theme (sent by Kotlin); black if missing.
    convenience init(hex: String?) {
        var value: UInt64 = 0
        Scanner(string: (hex ?? "#000000").replacingOccurrences(of: "#", with: "")).scanHexInt64(&value)
        self.init(red: CGFloat((value >> 16) & 0xFF) / 255, green: CGFloat((value >> 8) & 0xFF) / 255,
                  blue: CGFloat(value & 0xFF) / 255, alpha: 1)
    }
}
