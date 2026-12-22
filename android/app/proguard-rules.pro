# Keep JNI bridge class and native method names intact for Rust FFI
-keep class io.github.baynobu.salahlite.core.SalahCoreBridge {
    native <methods>;
}

# Remove verbose logging calls in release builds
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
    public static int i(...);
}
