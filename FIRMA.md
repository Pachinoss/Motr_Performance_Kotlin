# Firma GermaXStudio

El certificado de la app utiliza el nombre GermaXStudio y el alias germaxstudio.
El APK exportado es apptaller.apk, en la raíz del proyecto.
La versión 1.1.1 (código 4) incluye el logo original también en los iconos
cuadrados y redondos de todas las densidades, además del icono adaptativo
y la pantalla de entrada.

La clave privada y su configuración están en la carpeta signing, excluida de Git.
Conserva una copia privada de esa carpeta: se necesita la misma clave para firmar
las próximas actualizaciones. No compartas esa carpeta junto con el APK.

Para volver a generar el APK firmado conectado a la web publicada:

```powershell
.\gradlew.bat :app:exportApk
```

Esta variante utiliza la API HTTPS de tallermotor.loveslife.biz y tiene la
depuración desactivada. No necesita que el PC ni XAMPP permanezcan encendidos.
La variante local de desarrollo se genera con :app:exportLocalApk y se exporta
como apptaller-local.apk para no sobrescribir la app de producción.

El APK firmado con GermaXStudio tiene un certificado distinto del APK debug
anterior; Android los considera firmas diferentes.
