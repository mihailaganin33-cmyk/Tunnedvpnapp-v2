# TunnedVPN 2.0.0 — Android-клиент подписок Tunned VPN

## APK
GitHub → Actions → "Build APK" → Run workflow → артефакт `Tunned-apk`
(ядро libv2ray.aar workflow скачивает само) или Android Studio + `libv2ray.aar` в `app/libs/`.

## Настроить перед сборкой
`app/src/main/java/app/tunned/vpn/data/Models.kt → TunnedPolicy`:
- `SITE_URL` — адрес сайта Tunned VPN (кнопка «Купить подписку»).
- `ALLOWED_HOSTS` — домены панели подписок (строгая проверка «только Tunned VPN»).

Код ни разу не компилировался и не запускался на устройстве.
