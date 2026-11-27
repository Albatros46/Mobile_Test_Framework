# Mobile Test Framework · Appium, Cucumber, Android and iOS

[![mobile-framework](https://github.com/Albatros46/Mobile_Test_Framework/actions/workflows/mobile-framework.yml/badge.svg)](https://github.com/Albatros46/Mobile_Test_Framework/actions/workflows/mobile-framework.yml)
![Java 21](https://img.shields.io/badge/Java-21-blue)
![Appium 3.9](https://img.shields.io/badge/Appium-3.9-blue)
![Cucumber 8.0](https://img.shields.io/badge/Cucumber-8.0-blue)
![Android](https://img.shields.io/badge/Android-green)
![iOS](https://img.shields.io/badge/iOS-lightgrey)
![BrowserStack](https://img.shields.io/badge/BrowserStack-orange)

One framework that combines four earlier projects of mine: page objects for Android and iOS side by side, hybrid apps with WebView and deep links, scenarios in parallel on a device pool, and runs on a local device or on BrowserStack. A small core knows no app; apps plug in as modules.

## Modules

| Module | Contents |
| --- | --- |
| framework-core | config, driver matrix, device pool, contexts and deep links, waits, evidence, secret masking; knows no app — enforced by ArchUnit |
| app-mydemo | Sauce Labs My Demo App: catalog, product, cart, login, WebView screen; Android + iOS locators side by side |
| app-wikipedia | Wikipedia Android app: deep links with an allowlist, article WebView |
| tests | Cucumber scenarios, hooks, World, summary report |

## One configuration

| Key | Meaning |
| --- | --- |
| platform | `android` or `ios` |
| target | `local` or `browserstack` |
| devices | devices for the run (for example `iPhone 16`) |
| profile | profile name, read from `profiles/<name>.properties` |
| app | app under test |
| wait.seconds | wait time in seconds |
| browserstack.parallel | BrowserStack parallel setting |
| browserstack.build | BrowserStack build value |

Precedence: `-D` > environment variable > `profiles/<name>.properties` > default.

Credentials come only from `BROWSERSTACK_USERNAME` and `BROWSERSTACK_ACCESS_KEY`, and are masked everywhere.

## Driver matrix

| Platform | local | browserstack |
| --- | --- | --- |
| Android | UiAutomator2, systemPort 8200+i per device | `bstack:options` (shared; see below) |
| iOS | XCUITest, wdaLocalPort 8100+i, WebDriverAgent startup retries | `bstack:options` (shared; see below) |

BrowserStack: `bstack:options`, app uploaded once per run per app, session marked passed/failed. A failed session start is reported as one masked line without the cause chain.

## Core features

- Contexts: `NATIVE_APP` <-> `WEBVIEW_<package>` in a try-with-resources scope that always switches back.
- DeepLinks: `mobile: deepLink` with URL validation and an app allowlist.
- Stale-safe reads and typing.
- Android ANR dialog handling.
- Failure evidence: screenshot + page source, secrets masked.
- DevicePool: one device per scenario. A JUnit Platform listener sets the Cucumber parallelism to the device count.

## Tags

`@smoke`, `@android`, `@ios`, `@hybrid`, `@deeplink`, `@wikipedia`, `@known-bug`, `@cloud`.

Hooks skip a scenario when its platform/target tags do not match.

## Scenarios

21 scenarios in 8 feature files:

- `features/mydemo/catalog.feature`
- `features/mydemo/product.feature`
- `features/mydemo/cart.feature`
- `features/mydemo/login.feature`
- `features/mydemo/webview.feature`
- `features/mydemo/known-bugs.feature`
- `features/wikipedia/deeplink.feature`
- `features/wikipedia/article.feature`

Known bugs are kept as executable scenarios:

- MDA-03 (Android: tapping any catalog card other than the first crashes My Demo App 2.3.0)
- MDA-04 (iOS: the catalog price is exposed only as "Product Price" to accessibility)

Only the first catalog card is used elsewhere.

## Architecture rules

ArchUnit:

- core does not depend on app modules or on Cucumber and has no package cycles
- step classes do not use `AppiumDriver` / `WebDriver` directly
- app pages do not depend on the tests module

Locator coverage test: every element has an Android and an iOS locator unless `@OnlyOn` names a reason.

## Results

- Unit tests: 156 green without a device (framework-core 128, app-mydemo 5, app-wikipedia 7, tests 16).
- Android 15 emulator, local, through `scripts/ci-android.sh` (the same script CI uses): regular run 19 scenarios, 19 passed (about 11 minutes); known-bug run 1 scenario (MDA-03), 1 passed. The iOS-only MDA-04 is not part of the Android runs.
- Control run: with the add-to-cart tap removed the 3 cart scenarios failed; restored afterwards.
- iOS, CI on macOS 15 with an iPhone 16 simulator: 9 scenarios (the `@ios` ones, including the known bug MDA-04), 9 passed, about 9 minutes.
- Android in CI (API 35 emulator, same script as locally): green on the first run.
- BrowserStack runs only when the repository secrets exist and has not yet run on real devices.

## CI jobs

- unit
- android (emulator; `scripts/ci-android.sh` runs the regular scenarios, then the known-bug scenario in its own Maven call because it crashes the app; each run keeps its own reports under `results/`, and the job fails if either run fails or Appium does not start)
- ios (macOS simulator, `@ios` scenarios)
- gate + browserstack (skipped without secrets, values never printed)

## Run it

    npm ci
    scripts\download-apps.ps1

or `scripts/download-apps.sh`. SHA-256 checked, https only.

    scripts\create-emulator.ps1
    scripts\start-emulator.ps1 -AvdHome <folder>

Set `ANDROID_HOME`.

    npm run appium

Appium listens on 127.0.0.1, with chromedriver autodownload for WebViews.

    mvn test -Dgroups=unit
    mvn test -DexcludedGroups=unit -Dplatform=android -Dtarget=local

With tags:

    -Dcucumber.filter.tags="@smoke"

iOS (macOS with Xcode):

    -Dplatform=ios -Ddevices="iPhone 16"

BrowserStack: set the two environment variables (placeholders only) and `-Dtarget=browserstack`.

    BROWSERSTACK_USERNAME=<username>
    BROWSERSTACK_ACCESS_KEY=<access-key>

## Apps and licences

Sauce Labs My Demo App 2.3.0 is a third-party app owned by Sauce Labs. It is not included in this repository and is downloaded from the official release page at test time, for testing purposes only. No licence file is published in its repository, so no redistribution rights are assumed. This project is not affiliated with Sauce Labs. "Sauce Labs" and "My Demo App" are trademarks of Sauce Labs, Inc.

This project is an independent test project and is not affiliated with, endorsed by or sponsored by the Wikimedia Foundation. 'Wikipedia' is a trademark of the Wikimedia Foundation. The Wikipedia Android app (Apache-2.0, https://github.com/wikimedia/apps-android-wikipedia) is downloaded at test time from F-Droid (org.wikipedia, version code 50619, SHA-256 checked) and is not included in this repository. Article content shown in the app is available under CC BY-SA 4.0.

BrowserStack is a trademark of BrowserStack Inc.; this project is not affiliated with or endorsed by BrowserStack. For cloud runs the APK is uploaded to the user's own private BrowserStack account for testing only; follow the BrowserStack Terms of Service.

Demo login: the public account shown on the app's own login screen. Failure reports may contain screenshots of the apps, for diagnosis only.

## Structure

Code comments are in Turkish. Paths below are shortened: production code lives under `<module>/src/main/java/com/servet/mobile/`, test code under `<module>/src/test/java/com/servet/mobile/`.

- `app-mydemo/app/mydemo/MyDemoApp.java`
- `app-mydemo/app/mydemo/pages/AndroidIds.java`
- `app-mydemo/app/mydemo/pages/CartPage.java`
- `app-mydemo/app/mydemo/pages/CatalogPage.java`
- `app-mydemo/app/mydemo/pages/LoginPage.java`
- `app-mydemo/app/mydemo/pages/ProductPage.java`
- `app-mydemo/app/mydemo/pages/WebAddressPage.java`
- `app-mydemo/app/mydemo/pages/WebViewPage.java`
- `app-wikipedia/app/wikipedia/WikipediaApp.java`
- `app-wikipedia/app/wikipedia/WikipediaDeepLinks.java`
- `app-wikipedia/app/wikipedia/pages/ArticlePage.java`
- `app-wikipedia/app/wikipedia/pages/OnboardingPage.java`
- `app-wikipedia/app/wikipedia/pages/SearchPage.java`
- `framework-core/core/cloud/AppUploader.java`
- `framework-core/core/cloud/CloudCapabilities.java`
- `framework-core/core/cloud/SessionStatus.java`
- `framework-core/core/config/CloudDevice.java`
- `framework-core/core/config/Config.java`
- `framework-core/core/config/Platform.java`
- `framework-core/core/config/ProjectRoot.java`
- `framework-core/core/config/Target.java`
- `framework-core/core/context/Contexts.java`
- `framework-core/core/context/DeepLinks.java`
- `framework-core/core/device/AdbDevices.java`
- `framework-core/core/device/DeviceDiscovery.java`
- `framework-core/core/device/DeviceParallelism.java`
- `framework-core/core/device/DevicePool.java`
- `framework-core/core/device/DeviceSlot.java`
- `framework-core/core/driver/AppSpec.java`
- `framework-core/core/driver/DriverFactory.java`
- `framework-core/core/evidence/FailureEvidence.java`
- `framework-core/core/pages/BasePage.java`
- `framework-core/core/pages/OnlyOn.java`
- `framework-core/core/security/Secrets.java`
- `tests/tests/ArchitectureTest.java`
- `tests/tests/RunCucumberTest.java`
- `tests/tests/report/RunSummary.java`
- `tests/tests/report/RunSummaryTest.java`
- `tests/tests/report/SummaryJsonPlugin.java`
- `tests/tests/steps/LoginSteps.java`
- `tests/tests/steps/ShopSteps.java`
- `tests/tests/steps/WebViewSteps.java`
- `tests/tests/steps/WikipediaSteps.java`
- `tests/tests/support/Hooks.java`
- `tests/tests/support/ScenarioTags.java`
- `tests/tests/support/ScenarioTagsTest.java`
- `tests/tests/support/World.java`
- `tests/src/test/resources/features`
- `scripts/` (download-apps.ps1/.sh, create-emulator.ps1, start-emulator.ps1, ci-android.sh)
- `.github/workflows/mobile-framework.yml`

## Built from

- [Mobile_POM_Framework](https://github.com/Albatros46/Mobile_POM_Framework)
- [Hybrid_app_WebView](https://github.com/Albatros46/Hybrid_app_WebView)
- [Mobile_Cucumber_Parallel](https://github.com/Albatros46/Mobile_Cucumber_Parallel)
- [Mobile_Cloud_Devices](https://github.com/Albatros46/Mobile_Cloud_Devices)
