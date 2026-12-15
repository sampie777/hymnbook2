# Hymnbook release rules.
#
# kotlinx.serialization serializers are generated companions that the code references directly, and
# Koin is wired with DSL lambdas (no reflection), so neither needs keep rules.
#
# OkHttp references platform classes that are absent on old Android API levels, which R8 reports as
# missing; they are only used when those APIs exist.
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
