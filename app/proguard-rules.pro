# 🧮 세일 & 환율 계산기 (SaleRateCalc) R8 / ProGuard 규칙
# release 빌드(isMinifyEnabled = true)에서 Room · kotlinx.serialization(타입 안전 내비게이션) ·
# org.json · Compose · Navigation 이 깨지지 않도록 최소 규칙만 둡니다.

# --- 공통: 주석·제네릭 서명 유지 ---
-keepattributes Signature,InnerClasses,EnclosingMethod
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,AnnotationDefault

# --- Room ---
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep public class * extends androidx.room.RoomDatabase { *; }
-dontwarn androidx.room.paging.**

# --- kotlinx.serialization (타입 안전 Compose Navigation 경로 직렬화) ---
-keepclasseswithmembers class * {
    @kotlinx.serialization.Serializable <methods>;
}
-keepclasseswithmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keep class kotlinx.serialization.** { *; }
-dontwarn kotlinx.serialization.**

# --- androidx.navigation (type-safe routes: @Serializable 경로 클래스 이름 유지) ---
-keep class com.jihoon.saleratecalc.ui.nav.** { *; }
-keepclassmembers class com.jihoon.saleratecalc.ui.nav.** { <fields>; }

# --- org.json (Android 플랫폼 제공; 리플렉션 경고만 억제) ---
-dontwarn org.json.**

# --- Compose ---
-dontwarn androidx.compose.**
-keep class androidx.compose.runtime.** { *; }

# --- 앱 데이터 모델 (Room 엔티티/업데이트 정보) ---
-keep class com.jihoon.saleratecalc.data.HistoryEntity { *; }
-keep class com.jihoon.saleratecalc.update.UpdateInfo { *; }
