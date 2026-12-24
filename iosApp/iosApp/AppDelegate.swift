import ComposeApp
import GoogleMaps
import UIKit

class AppDelegate: NSObject, UIApplicationDelegate {

    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        // Starts Koin before any Compose screen asks for something
        IosAppSetupKt.setUpMainApp()
        // Google maps when the build has a key (GMS_API_KEY in Secrets.xcconfig); otherwise screens show the drawn map
        if let key = Bundle.main.object(forInfoDictionaryKey: "GMSApiKey") as? String, !key.isEmpty, !key.hasPrefix("$(") {
            GMSServices.provideAPIKey(key)
            IosMaps.shared.factory = GoogleMapFactory()
        }
        return true
    }
}
