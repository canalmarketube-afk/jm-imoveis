# Workers são criados por reflexão pelo WorkManager
-keep class * extends androidx.work.ListenableWorker { <init>(...); }
-keep class com.leadsimoveis.app.AcaoReceiver { *; }
-dontwarn org.jetbrains.annotations.**
