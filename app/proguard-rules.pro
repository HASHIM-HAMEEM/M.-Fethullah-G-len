# Keep Compose runtime & standard Android entrypoints intact while stripping unused code
-keepclassmembers class * {
    @androidx.compose.runtime.Composable <methods>;
}
-dontwarn java.lang.invoke.StringConcatFactory
