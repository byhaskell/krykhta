# Крихта

Android-застосунок для двох батьків: спільний журнал догляду за малюком (годування, ліки, сон тощо)
з календарем і точними нагадуваннями. Дані синхронізуються через Firebase (безкоштовний тариф Spark).

## Вимоги

- JDK 17+ (перевірено з 21), Android SDK з платформою 37.1.
- Проєкт Firebase на тарифі Spark з увімкненими Authentication → Google та Firestore.

## Налаштування Firebase

1. Додайте Android-застосунок з пакетом `ua.krykhta` і SHA-1 ключа, яким підписуєте APK
   (debug: `keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android`).
2. Увімкніть Authentication → Sign-in method → Google.
3. Після цього завантажте `google-services.json` і покладіть у `app/` (файл не комітиться).
4. Розгорніть правила безпеки й індекс Firestore:

   ```sh
   cd firebase
   npx firebase-tools login
   npx firebase-tools deploy --only firestore --project <project-id>
   ```

   Без індексу (`events`: `typeId` ↑, `at` ↓) нагадування не працюватимуть.

## Збірка

```sh
./gradlew :app:testDebugUnitTest   # юніт-тести
./gradlew :app:assembleDebug       # APK: app/build/outputs/apk/debug/app-debug.apk
```

APK встановлюється напряму (без Google Play).
