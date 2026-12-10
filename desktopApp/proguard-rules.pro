# Optional integrations referenced by dependency classes but not used by this desktop app.
-dontwarn jakarta.mail.**
-dontwarn jakarta.servlet.**
-dontwarn javax.servlet.**
-dontwarn org.apache.avalon.**
-dontwarn org.apache.log.**
-dontwarn org.apache.log4j.**
-dontwarn org.apache.logging.log4j.**
-dontwarn org.bouncycastle.**
-dontwarn org.conscrypt.**
-dontwarn com.oracle.svm.core.annotate.**
-dontwarn org.freedesktop.secret.**
-dontwarn org.gnome.keyring.**
-dontwarn org.graalvm.nativeimage.**
-dontwarn org.openjsse.**
-dontwarn org.tukaani.xz.**
-dontwarn org.jetbrains.compose.reload.**

# ProGuard does not model signature-polymorphic MethodHandle calls used by these classes.
-dontwarn com.conamobile.pdfkmp.viewer.TrackpadMagnify_jvmKt
-dontwarn org.apache.pdfbox.io.IOUtils

# Optional platform implementations with version-specific DBus and Log4j signatures.
-dontwarn com.github.javakeyring.internal.kde.KWalletBackend
-dontwarn org.apache.commons.logging.impl.Log4jApiLogFactory$LogAdapter

# The app uses ServiceLoader and reflection for Ktor, logging, and Linux DBus.
# ProGuard cannot reliably discover these references, so retain dependency classes.
-dontshrink
-dontoptimize
