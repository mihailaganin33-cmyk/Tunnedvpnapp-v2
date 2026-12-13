# TunnedVPN 2.0.0 — Android-клиент подписок Tunned VPN

## APK
GitHub → Actions → "Build APK" → Run workflow → артефакт `Tunned-apk`
(ядро libv2ray.aar workflow скачивает само) или Android Studio + `libv2ray.aar` в `app/libs/`.

## Настроить перед сборкой
`app/src/main/java/app/tunned/vpn/data/Models.kt → TunnedPolicy`:
- `SITE_URL` — адрес сайта Tunned VPN (кнопка «Купить подписку»).
- `ALLOWED_HOSTS` — домены панели подписок (строгая проверка «только Tunned VPN»).

Код ни разу не компилировался и не запускался на устройстве.

## 2.0.1
Исправлен запуск ядра (ключ XUDP — ровно 32 байта), реальный пинг через сервер, главный экран упрощён,
вкладки листаются свайпом, тема «Системная», запасные варианты запуска конфигов.
