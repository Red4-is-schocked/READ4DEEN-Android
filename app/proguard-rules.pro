# Tink (used by androidx.security:security-crypto) references optional annotation classes.
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn org.joda.time.**
-keep class com.google.crypto.tink.** { *; }
