import ComposeApp
import FirebaseCore
import FirebaseMessaging
import GoogleMaps
import UIKit
import UserNotifications

class AppDelegate: NSObject, UIApplicationDelegate, UNUserNotificationCenterDelegate, MessagingDelegate {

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
        // Push notifications (Firebase) when GoogleService-Info.plist is in the app; the permission prompt comes from
        // the app (when booking, or when a driver goes online), not at launch
        if Bundle.main.path(forResource: "GoogleService-Info", ofType: "plist") != nil {
            FirebaseApp.configure()
            Messaging.messaging().delegate = self
            UNUserNotificationCenter.current().delegate = self
            application.registerForRemoteNotifications()
        }
        return true
    }

    func application(_ application: UIApplication, didRegisterForRemoteNotificationsWithDeviceToken deviceToken: Data) {
        Messaging.messaging().apnsToken = deviceToken
    }

    // The Firebase token the backend pushes to (sent to it by the app while someone is logged in)
    func messaging(_ messaging: Messaging, didReceiveRegistrationToken fcmToken: String?) {
        if let token = fcmToken { PushEvents.shared.onToken(token: token) }
    }

    // A push while the app is open: shown in the app (a request takes the driver to Home), not as a banner
    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
        withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void
    ) {
        PushEvents.shared.onReceived(data: strings(notification.request.content))
        completionHandler([])
    }

    // Silent pushes (logged in on another phone, account suspended): the app logs out, nothing is shown
    func application(
        _ application: UIApplication,
        didReceiveRemoteNotification userInfo: [AnyHashable: Any],
        fetchCompletionHandler completionHandler: @escaping (UIBackgroundFetchResult) -> Void
    ) {
        var data: [String: String] = [:]
        for (key, value) in userInfo {
            if let k = key as? String, let v = value as? String { data[k] = v }
        }
        if PushEvents.shared.isSilent(data: data) { PushEvents.shared.onReceived(data: data) }
        completionHandler(.noData)
    }

        // A tapped notification opens its screen
    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse,
        withCompletionHandler completionHandler: @escaping () -> Void
    ) {
        PushEvents.shared.onTap(data: strings(response.notification.request.content))
        completionHandler()
    }

    /// The push's data (type, rideId) plus its title and body, as the shared code reads them.
    private func strings(_ content: UNNotificationContent) -> [String: String] {
        var data: [String: String] = [:]
        for (key, value) in content.userInfo {
            if let k = key as? String, let v = value as? String { data[k] = v }
        }
        if data["title"] == nil { data["title"] = content.title }
        if data["body"] == nil { data["body"] = content.body }
        return data
    }
}
