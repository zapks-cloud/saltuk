-keep class com.batoulapps.adhan.** { *; }
# الإبقاء على الأسماء (بلا تعتيم) لتفادي أي مشكلة انعكاس؛ الهدف تقليص الشيفرة غير المستخدمة فقط
-dontobfuscate
-dontwarn org.tukaani.xz.**
-keep class org.tukaani.xz.** { *; }
