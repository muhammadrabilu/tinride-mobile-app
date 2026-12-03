# Tinride

Kotlin Multiplatform app: Android and iOS from one Compose Multiplatform codebase, plus a desktop admin app. Same
architecture as Konfast (Gaskiya Solution Limited).

## Modules
- `composeApp/`: the phone app. `commonMain` holds almost everything; `androidMain` and `iosMain` hold only what
  must be platform code (`expect`/`actual`).
- `shared/`: code both the phone app and the admin app use: the theme and fonts (`shared.ui.theme`), the API
  envelope (`NetworkResponse`, `UIResponse`, `errorMessageOr`) and shared models.
- `adminDesktop/`: the desktop admin app (JVM, Compose Desktop) for the backend's admin API.
- `iosApp/`: the Xcode project; it builds `composeApp` as the `ComposeApp` framework.

## Design
- **Build every screen from its SVG in `docs/design/screens/` (`NN Name.svg`, 390 × 844).** Read the exact text,
  sizes, radii and colours from the file; where it differs from the PDF's general stylesheet, the SVG wins.
  `docs/details/Tin-Ride-Design-Spec.pdf` is the overview (tokens, business rules, flow).
- A screen is done when it overlays its SVG on the emulator (`tools/design/README.md`: `compare.sh`, `cols.sh`).
  Place text by baseline (`Modifier.paddingFromBaseline`) and boxes by their top edge at the SVG's coordinates;
  the last element's bottom padding is `designBottom(distance)`.
- Icons only from `TinIcons` / `TinArt` (generated from the SVGs by `tools/design/icons.sh`), not Material icons.
- `docs/design/design-spec.md` summarises both, maps them to code and tracks which of the 41 screens are built.
  Update its status table with each screen.
- API contracts the app expects live in `docs/api/` (e.g. `rides.md`); update them with the code.
- Colours only from `shared/.../ui/theme/Colors.kt` (`Yellow`, `Ink`, `Muted`, `Line`, `CardFill`, ...) or
  MaterialTheme; never hex in screens. Font: Plus Jakarta Sans via `MaterialTheme.typography`.
- Build screens from `shared/.../ui/component/` (`AppButton`, `SmallButton`, `BackButton`, `AppTextField`,
  `PhoneField`, `SegmentedTabs`, `AppCard`, `AppChip`, `Badge`, `AppToggle`, `HeroHeader`, `PageHeader`, `ListRow`,
  ...). Add a component there when a spec element repeats across screens.
- Screens with a dark (ink) header call `LightStatusBarIcons()`.
- Roles: passenger, driver and park use the phone app, each with its own bottom bar (`TopLevelDestination.forRole`);
  admin uses `adminDesktop`.

## Layers (composeApp, package `com.tinride`)
- `core/di`: Koin. `AppModule` (@ComponentScan) provides the HTTP clients and the database; `NativeModule`
  (expect/actual) provides platform pieces. Classes join Koin by annotation: `@Single` (repositories, services),
  `@Factory`, `@KoinViewModel` (view models).
- `core/util`: cross-cutting helpers: `Constance` (base URL: staging for debug builds, production for release),
  `NetworkInterceptor` (offline check, X-Platform/X-App-Build headers, 426 force update, 401 session replaced),
  `NetworkFailure` (user-facing network messages), `SessionEnd`, `ForceUpdate`, `AppToast`, `AppVault`.
- `data/local`: `CurrentUser` (tokens and the user in the encrypted vault), Room `AppDatabase` with DAOs.
- `data/repositories`: one per feature. Each exposes `StateFlow<UIResponse<T>>` and talks to the API through the
  right client: `@HttpClientAuth` (bearer token, refreshed on 401), `@HttpClientNoAuth`, `@HttpClientPlain`.
- `ui/screens/<feature>/`: a screen per file with its `@Serializable` route next to it (`XScreenDestination`), and a
  `@KoinViewModel` that only launches repository calls. Routes are registered in `ui/AppNavigation.kt`; bottom-bar
  tabs are `TopLevelDestination` (per role). `ui/screens/component/` has phone-only pieces (`BottomBar`, `ToastHost`);
  the design-system components are in `shared/.../ui/component/`.

## API conventions
- Every response is `{status, message, data}` (`NetworkResponse<T>`); read it with `response.netWorkResponse<T>()`.
- Show the server's `message` on failure with `response.errorMessageOr(fallback)`; for exceptions use
  `networkErrorMessage(e, action)`.

## Working rules
- Commit code and docs separately. Push only when asked.
- After each feature or phase, write a manual QA checklist at `docs/qa/<feature>.md` (what's new, what it touches,
  setup, numbered steps with expected results, sign-off table).
- Comments say why, not what. User-facing text is plain and tells people what to do next.
- New Room entity or column: raise `DB_VERSION` and add a Migration once the app has shipped.

## Checks
- `./gradlew :composeApp:assembleDebug` (Android)
- `./gradlew :composeApp:iosSimulatorArm64Test` (shared tests on iOS) and `./gradlew :shared:jvmTest`
- `./gradlew :adminDesktop:compileKotlinJvm`; run it with `./gradlew :adminDesktop:run`
- After changing anything Swift calls (MainViewController, IosAppSetup, bridges):
  `xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -sdk iphonesimulator -destination 'generic/platform=iOS Simulator' build`
  (Gradle doesn't see Swift call sites).
