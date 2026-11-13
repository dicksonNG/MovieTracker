import SwiftUI
import Shared
@main
struct iOSApp: App {
    init() {

    let apiKey = Bundle.main.object(forInfoDictionaryKey: "TMDB_API_KEY") as? String ?? ""



    // 🟢 只要上面 import 啱咗 shared，呢度 .shared.initialize 就能大通車！

    MovieTrackerConfig.shared.initialize(key: apiKey)

    }
    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
