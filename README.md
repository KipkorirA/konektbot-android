# Konektbot for Android

Put your Konektbot chat inside your Android app. It's the same chat as your website:
your assistant answers, your team replies from Konektbot, and each customer's chat is
kept between app launches. Links in the chat (WhatsApp, call, email) open in the right app.

No extra libraries. Android 5.0 (API 21) and up.

## 1. Add it

`settings.gradle`:

```groovy
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven { url 'https://jitpack.io' }
    }
}
```

`app/build.gradle`:

```groovy
dependencies {
    implementation 'com.github.KipkorirA:konektbot-android:1.1.0'
}
```

## 2. Your key

Konektbot → **Connect** → **Code**: copy the `data-key` value (it starts with `wk_`).

```java
Konektbot.init(this, "wk_…");   // once, e.g. in Application.onCreate()
```

## 3. Show it

A round chat button, in any layout:

```xml
<ke.havenways.konektbot.KonektbotButton
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    android:layout_gravity="bottom|end"
    android:layout_margin="16dp" />
```

Or open the chat from your own button or menu:

```java
Konektbot.open(context);
```

`button.setColor(0xFF1E3A8A)` changes the button colour.

Your app then shows in Konektbot under **Connect → Connections**.

## Sample

`sample/` is a one-screen app with the button:

```
./gradlew :sample:assembleDebug -PkonektbotKey=wk_…
```

---

Konektbot by [Havenways](https://havenways.co.ke) · hello@havenways.co.ke
