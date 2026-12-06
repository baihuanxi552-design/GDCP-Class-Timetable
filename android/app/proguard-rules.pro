# Keep Android entry points, AppWidget providers, and receivers
-keep class cn.gdcp.timetable.ScheduleApplication { *; }
-keep class cn.gdcp.timetable.JwImportActivity { *; }
-keep class cn.gdcp.timetable.*WidgetProvider { *; }
-keep class cn.gdcp.timetable.WidgetRefreshReceiver { *; }

# Keep AppRoute & all nested route objects un-obfuscated for miuix-nav / kotlinx.serialization
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod
-keep class cn.gdcp.timetable.AppRoute { *; }
-keep class cn.gdcp.timetable.AppRoute$** { *; }
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
