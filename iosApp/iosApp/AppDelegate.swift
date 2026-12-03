import ComposeApp
import UIKit

class AppDelegate: NSObject, UIApplicationDelegate {

    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        // Starts Koin before any Compose screen asks for something
        IosAppSetupKt.setUpMainApp()
        return true
    }
}
