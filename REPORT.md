# TunnedVPN 2.0.0 — технический отчёт

Факты получены из файлов проекта (38 файлов `.kt`, 4939 строк; `.java` — 0; `.c/.cpp/.h` — 0; XML — 14; Gradle `.kts` — 3).

## Ответы
1. **Язык приложения:** Kotlin (весь код в `app/src/main/java/app/tunned/vpn`). Java и C++ в репозитории нет.
2. **Основная логика:** Kotlin: `data/` (подписки, хранилище), `core/` (ядро, пинг, гео), `vpn/` (сервис, монитор).
3. **Интерфейс:** Jetpack Compose (Material 3 + собственная система Soft Glassmorphism в `ui/Theme.kt`, `ui/Components.kt`). XML — только манифест, ресурсы и векторные значки.
4. **Языки:** Kotlin — всё приложение; XML — манифест, темы, значки; Gradle Kotlin DSL — сборка; Go — только внутри бинарного `libv2ray.aar` (не в репозитории, скачивается при сборке).
5. **VPN-ядро:** Xray-core (Go), собранный через gomobile в `libv2ray.aar` (2dust/AndroidLibXrayLite). Вызывается через reflection из `core/XrayCore.kt`; файловый дескриптор TUN даёт Android `VpnService` (`vpn/TunnedVpnService.kt`).
6. **Библиотеки:** Compose BOM 2024.12.01, material3, material-icons-extended, activity-compose 1.9.3, core-ktx 1.15.0, kotlinx-coroutines-android 1.9.0; платформенные `HttpURLConnection`, `org.json`.
7. **Архитектура:** один модуль, слои `data` → `core` → `vpn` → `ui`; состояние в синглтонах на `StateFlow` (`Store`, `VpnController`), без DI и ViewModel.
8. **API и подписки:** `data/Subscription.kt` делает один HTTP-запрос к ссылке подписки (заголовки `User-Agent: Tunned`, `x-hwid`, `x-device-*`), разбирает JSON Xray-конфигов или список ссылок, читает заголовки (`subscription-userinfo`, `profile-title`, `announce`, …). `data/Repo.kt` проверяет, что подписка от Tunned (`TunnedPolicy`), сохраняет серверы; id серверов стабильны между обновлениями. Отдельного серверного API авторизации в проекте нет.
9. **GeoIP/GeoSite:** `core/GeoFiles.kt` скачивает `geoip.dat` и `geosite.dat` с Loyalsoldier/v2ray-rules-dat (latest) в `filesDir/xray`; этот каталог передаётся ядру в `initCoreEnv`, поэтому ядро читает их при разборе правил `geosite:`/`geoip:` в конфиге панели. Проверка размера, запись через временный файл, повторной загрузки при каждом запуске нет, обновление раз в 14 дней или кнопкой (Настройки → Туннель). Если ядро не принимает правила, запускается упрощённая маршрутизация. Содержимое проверяется в Диагностике (поиск категорий youtube, category-ads-all, private).
10. **Изменённые файлы этапа:** `ui/Theme.kt`, `ui/Components.kt`, `ui/AppRoot.kt`, `ui/HomeScreen.kt`, `ui/ServersScreen.kt`, `ui/SettingsPages.kt`, `ui/ProviderSettingsScreen.kt`, `MainActivity.kt`, `data/Models.kt`, `data/Store.kt`, `data/Subscription.kt`, `data/Repo.kt`, `core/GeoFiles.kt`, `core/Diagnostics.kt`, `util/Fmt.kt`.
11. **Добавленные зависимости:** нет.
12. **Сборка APK:** GitHub → Actions → «Build APK» → Run workflow → артефакт `Tunned-apk`; либо Android Studio: положить `libv2ray.aar` в `app/libs/`, Build → Build APK. Workflow не менялся.
13. **Инструменты:** Android Studio (или JDK 17 + Gradle 8.9), Android SDK 35, GitHub.
14. **Windows:** на текущем коде целиком — нет (Compose Android, `VpnService`, `PackageManager`, `TrafficStats` — Android-специфичны). Можно: Xray-core работает на Windows (xray.exe + wintun, нужны права администратора); логику подписок, пинга и конфигов можно вынести в общий Kotlin-модуль, интерфейс сделать на Compose Multiplatform Desktop, сборку exe — на Windows-раннере GitHub Actions.
15. **Ограничения:** проект не компилировался и не запускался в моей среде; настоящего размытия фона (backdrop blur) нет — стекло имитируется полупрозрачностью поверх размытых градиентов; лицензию Loyalsoldier/v2ray-rules-dat я проверить не мог (из памяти — GPL-3.0), файлы не вшиты в APK, а скачиваются на устройство; режим TUN и Hysteria2 зависят от версии `libv2ray.aar`; истории подключений и отдельной вкладки статистики в проекте нет (на главном экране показываются реальные скорость, время и трафик сессии).

## Таблица
| Компонент | Технология |
|---|---|
| Основной язык | Kotlin |
| Язык интерфейса | Kotlin + Jetpack Compose (Material 3) |
| Основная логика | Kotlin, корутины, StateFlow |
| VPN-ядро | Xray-core (Go) через libv2ray.aar + Android VpnService |
| API | HTTP (HttpURLConnection), подписки Xray-JSON / ссылки, User-Agent Tunned |
| Архитектура | Один модуль: data → core → vpn → ui, синглтоны |
| Система сборки | Gradle 8.9 (Kotlin DSL), AGP 8.7.3, Kotlin 2.0.21 |
| GitHub Actions | `.github/workflows/build.yml` — assembleRelease, артефакт Tunned-apk |
