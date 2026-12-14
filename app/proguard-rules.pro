# Reglas de R8 para la versión de Play Store.

# Datos guardados en JSON (kotlinx.serialization): se conservan las clases y sus serializadores
# para que los archivos y las copias de seguridad de versiones anteriores se sigan leyendo.
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod
-keep,includedescriptorclasses class com.fitrank.app.data.**$$serializer { *; }
-keepclassmembers class com.fitrank.app.data.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class com.fitrank.app.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.fitrank.app.data.** { *; }

# Informes de errores legibles en Play Console (se sube el mapping.txt).
-keepattributes SourceFile, LineNumberTable
-renamesourcefileattribute SourceFile
