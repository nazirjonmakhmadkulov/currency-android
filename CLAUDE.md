# CLAUDE.md

Этот файл содержит указания для Claude Code (claude.ai/code) при работе с кодом в этом репозитории.

## Проект

«Курсы валют Таджикистана» — Android-приложение, которое показывает курсы валют Национального банка Таджикистана (nbt.tj),
исторические графики, конвертер валют, виджет и периодическую фоновую синхронизацию с уведомлением. Публикуется как
`com.developer.valyutaapp` в Google Play, Huawei AppGallery и RuStore.

Многомодульный Android-проект на Gradle Kotlin DSL. UI — классический **Views/XML** (Fragments, ViewBinding,
RecyclerView); Compose-плагины подключены по конвенции, но Compose-UI пока нет. DI — **Hilt** повсюду.

- Gradle 9.6 (wrapper), toolchain JDK 17, AGP 9.5.1, Kotlin 2.4.21, KSP, compileSdk/targetSdk 37, minSdk 24
  (в библиотеках по умолчанию 23).
- Каталог версий: `gradle/libs.versions.toml`. Добавляйте все зависимости/версии туда; build-скрипты используют
  алиасы `libs.*`.
- Включён `TYPESAFE_PROJECT_ACCESSORS`, поэтому в build-скриптах модули указываются как `projects.core.data`,
  `projects.feature.home` и т.п.

## Обязательная локальная настройка

`app/build.gradle.kts` читает **`local.properties` на этапе конфигурации**, поэтому любая сборка падает, если этих
ключей нет:

- `unitId1`, `unitId2` — ID баннерных блоков Yandex Mobile Ads (`BuildConfig.UNIT_ID1/2`)
- `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` — подпись release (keystore ожидается в `app/store_key.jks`,
  файл в git-ignore)
- `sdk.dir` — обычно записывается Android Studio

`app/google-services.json` закоммичен. `app/store_key.jks` — нет.

## Команды

```bash
# Собрать debug-приложение (один store-флейвор; флейворы — google/huawei/rustore)
./gradlew :app:assembleCurrencyProdGoogleDebug

# Собрать все debug-варианты / полная проверка (то, что запускает CI)
./gradlew build
./gradlew :app:assembleDebug

# Release AAB для конкретного магазина
./gradlew :app:bundleCurrencyProdGoogleRelease

# Установить на подключённое устройство/эмулятор
./gradlew :app:installCurrencyProdGoogleDebug

# Юнит-тесты (у библиотечных модулей нет флейворов; у app-вариантов используется полное имя флейвора)
./gradlew :core:data:testDebugUnitTest
./gradlew :app:testCurrencyProdGoogleDebugUnitTest

# Один тест
./gradlew :core:data:testDebugUnitTest --tests "com.developer.data.ExampleUnitTest"

# Instrumented-тесты (нужно устройство)
./gradlew :core:data:connectedDebugAndroidTest

# ktlint — плагин подключён только в :app
./gradlew :app:ktlintCheck
./gradlew :app:ktlintFormat
```

Test source sets есть в каждом модуле, но сейчас содержат только сгенерированные IDE шаблоны `ExampleUnitTest` /
`ExampleInstrumentedTest`; осмысленного набора тестов пока нет. `kotlinx-coroutines-test` подключён в `core:common`,
`core:data` и `core:network`.

CI (`.github/workflows/android-ci.yml`) запускается на PR в `master` с JDK 17: `./gradlew build`, затем
`./gradlew bundleRelease`, и подписывает AAB.

## Product flavors

У `app` три измерения флейворов, поэтому имена вариантов объединяют все три, например `currencyProdGoogleDebug`:

- `bundle`: `currency` (единственный)
- `type`: `prod` (единственный)
- `store`: `google`, `huawei` (суффикс версии `.hms`), `rustore` (суффикс версии `.ru`)

Store-флейворы задают `BuildConfig.MARKET_URL`, который используется экраном настроек. У feature/библиотечных модулей
флейворов **нет**. Source sets `app/src/{google,huawei,rustore}` сконфигурированы в `app/build.gradle.kts`, но на
диске пока отсутствуют.

## Архитектура

```
:app                     MainActivity + единый NavHost/bottom nav, Yandex ads, app widget, DI-квалификаторы
:feature:{home, favorite, converter, currencies, chart, setting}
:sync                    периодическая синхронизация курсов через WorkManager + уведомление
:core:domain             модели, интерфейсы репозиториев, use cases, AppSettings/LocaleManager
:core:data               реализации репозиториев, маппинг DTO <-> Entity <-> domain  (api-depends database/network/domain/common)
:core:database           Room DB (CurrencyDatabase v2, fallbackToDestructiveMigration)
:core:network            Retrofit service + SimpleXML DTOs + OkHttp
:core:datastore          делегаты свойств SharedPreferences (несмотря на название — не DataStore)
:core:designsystem       BaseAdapter/BaseViewHolder/BaseDiffUtil, декорации списков, хелперы Flow/lifecycle + inset
:core:ui                 трекер статуса сети + NetworkStatusViewModel
:core:navigation         граф navigation.xml + Safe Args; features получают отсюда сгенерированные *Directions/*Args
:core:notification       билдер уведомлений, используется :sync
:core:common             константы, утилиты дат/форматирования, обёртка Result, DI-квалификаторы
:build-logic/convention  конвенционные плагины, применяемые build-скриптами модулей
```

Направление зависимостей: features зависят от `core:common`, `core:navigation`, `core:designsystem`, `core:domain`,
`core:ui` — они добавляются автоматически конвенционным плагином `currency.android.feature`. Features **не** зависят
от `core:data`; `core:data` подключает `:app`, поэтому реализации репозиториев во время работы поставляются через
Hilt `@Binds` в `:app`. Любой новый модуль с `@Inject`/`@HiltViewModel` должен применять `currency.hilt` (он
подключает KSP + hilt-android).

### Конвенционные плагины (`build-logic/convention`)

Build-файлы модулей намеренно тонкие. Ключевые плагины в `gradle/libs.versions.toml`:

- `currency.android.application` / `.library` — базовая Android-конфигурация (compileSdk 37, minSdk 23, Java 17,
  desugaring, базовые библиотеки)
- `currency.android.application.compose` / `.library.compose` — настройка Compose-компилятора (текущим UI не
  используется)
- `currency.android.feature` — применяет library + hilt + serialization и подключает общие зависимости features
- `currency.hilt` — применяет KSP и Hilt compiler/runtime
- `currency.android.room` — Room + KSP с директорией схем
- `currency.android.application.firebase` — Firebase BoM, analytics, Crashlytics (загрузка маппинга отключена)

Если зависимость нужна всем features, добавляйте её в `AndroidFeatureConventionPlugin.kt`, а не в build-файл
каждой фичи. Чтобы добавить feature-модуль: `include(":feature:x")`, примените `currency.android.feature` +
`currency.android.library.compose`, задайте `namespace`, добавьте его destination в
`core/navigation/src/main/res/navigation/navigation.xml` и `implementation(projects.feature.x)` в `:app`.

### Потоки данных

- **Курсы:** `MainActivity`/`HomeFragment`/`SyncWorker` → `CurrencyUseCase` → `CurrencyRemoteRepositoryImpl` →
  `CurrencyService` (Retrofit, XML НБТ) → upsert в Room → доменные модели отдаются как `Flow` через
  `CurrencyLocalRepositoryImpl`. Ошибки сети проглатываются и возвращается пустой список.
- **Значения по умолчанию:** при первой вставке USD/EUR/RUB (`valId` 840/978/810) помечаются как избранные и как
  валюты конвертера.
- **История/графики:** `HistoryUseCase` → `CurrencyRemoteRepositoryImpl.getHistories` → `HistoryDao`; график рисуется
  через MPAndroidChart.
- **Настройки:** `AppSettings` оборачивает SharedPreferences (файл `"currency"`) через делегаты из `core:datastore` —
  тема (`AppCompatDelegate`), язык (`LocaleManager`, применяется в `attachBaseContext`) и автообновление. Переключатель
  автообновления запускает/отменяет `:sync`.
- **Синхронизация:** `Sync` (в `com.developer.sync.initializers`) ставит в очередь уникальный периодический
  `DelegatingWorker` каждые 12 ч; `DelegatingWorker` резолвит настоящий `@HiltWorker SyncWorker` через Hilt
  `EntryPoint` + `HiltWorkerFactory`. Он получает курсы и показывает ongoing-уведомление.
- **Виджет:** `AppWidget` + `WidgetService` (модуль app) рендерят `res/layout/app_widget.xml`; данные выбора валют
  виджета хранятся в **PaperDB**, отдельно от Room/SharedPreferences.

### Сетевой API НБТ

Base URL `https://nbt.tj/` и `PATH_EXP = "xmlout"` находятся в `core/common/Constant.kt`. Эндпоинты
(`core/network/retrofit/CurrencyService.kt`):

- `{lang}/kurs/export_xml.php?date=yyyy-MM-dd&export=xmlout`
- `{lang}/kurs/export_xml_dynamic.php?d1=…&d2=…&cn=…&cs=…&export=xmlout`

DTO используют **SimpleXML** (`org.simpleframework.xml`) — каждому полю нужны обе аннотации, `@field:` и `@param:`,
потому что Retrofit использует `SimpleXmlConverterFactory`. Ответы могут быть пустыми списками, если на дату нет
данных.

## Соглашения репозитория

- Стиль Kotlin задан `.editorconfig` (ktlint official, отступ 4 пробела, лимит 120 символов). Правило ktlint про
  wildcard-импорты отключено, но IDE настроена использовать star-импорты только при более чем 99 именах — поэтому
  придерживайтесь существующего стиля явных импортов.
- Форматирование в библиотечных/feature-модулях не подключено к задачам ktlint; соблюдайте тот же стиль вручную.
- Все предупреждения по умолчанию не считаются ошибками; передайте `-PwarningsAsErrors=true`, чтобы включить
  строгий режим.
- Navigation actions/arguments генерируются Safe Args из `core/navigation/src/main/res/navigation/navigation.xml`;
  destinations ссылаются по ID из меню bottom-nav (`app/src/main/res/menu/bottom_nav_menu.xml`), и эти ID должны
  совпадать с ID в графе.
- `Timber` доступен везде (поставляется как `api` библиотечными конвенциями); `CurrencyApp` высаживает `DebugTree`
  в debug-сборках.
