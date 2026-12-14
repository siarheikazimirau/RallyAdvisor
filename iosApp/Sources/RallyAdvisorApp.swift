import SwiftUI
import shared

class AppDelegate: NSObject, UIApplicationDelegate {
    // Recce stays upright on the wheel; every other screen follows the phone.
    func application(_ application: UIApplication, supportedInterfaceOrientationsFor window: UIWindow?) -> UIInterfaceOrientationMask {
        IosApp.shared.portraitOnly ? .portrait : .allButUpsideDown
    }
}

@main
struct RallyAdvisorApp: App {
    @UIApplicationDelegateAdaptor(AppDelegate.self) var delegate

    var body: some Scene {
        WindowGroup {
            ComposeView().ignoresSafeArea()
        }
    }
}

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
