# NewPipeExtractor's JavaScript engine is reached through reflection.
-keep class !org.mozilla.javascript.optimizer.**,!org.mozilla.javascript.engine.**,!org.mozilla.javascript.tools.**,org.mozilla.javascript.** { *; }
-keep class org.mozilla.classfile.ClassFileWriter
-dontwarn org.mozilla.javascript.tools.**

# Rhino 1.8.1 contains optional JVM JavaBeans, JSR-223 and JIT integrations.
# Android has none of these APIs. NewPipe v0.27.1 JavaScript.java explicitly
# uses interpreted mode and initSafeStandardObjects; it does not use them.
# Keep this scoped and validate extraction on the minified QA APK.
-dontwarn java.beans.**
-dontwarn javax.script.**
-dontwarn jdk.dynalink.**
