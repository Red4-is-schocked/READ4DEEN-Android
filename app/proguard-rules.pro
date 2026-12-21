# Tink (used by androidx.security:security-crypto) mentions optional classes the app does not use.
-dontwarn com.google.api.client.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn org.joda.time.**
-keep class com.google.crypto.tink.** { *; }
