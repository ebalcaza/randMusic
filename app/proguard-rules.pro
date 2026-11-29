# =====================================================================
# Reglas de R8/ProGuard para el build "release".
# ---------------------------------------------------------------------
# Las librerías usadas (Media3, Room, Compose, Coil) ya traen sus propias
# reglas, y el módulo :data aporta las suyas (data/consumer-rules.pro).
# TIP: si al instalar el APK release algo falla pero en debug funciona,
# probablemente R8 eliminó una clase usada por reflexión: agregá aquí
#   -keep class com.paquete.Clase { *; }
# =====================================================================
