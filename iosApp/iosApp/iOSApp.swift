import SwiftUI
import Shared

@main
struct iOSApp: App {
    init() {
        // Both keys come from the git-ignored Secrets.xcconfig via Info.plist build settings.
        let tmdbKey = Bundle.main.object(forInfoDictionaryKey: "TMDB_API_KEY") as? String ?? ""
        let serpApiKey = Bundle.main.object(forInfoDictionaryKey: "SERPAPI_API_KEY") as? String ?? ""
        MovieTrackerConfig.shared.initialize(key: tmdbKey, serpApiKey: serpApiKey)
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
