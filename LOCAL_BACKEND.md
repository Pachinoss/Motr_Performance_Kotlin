# Desarrollo con la base local

El archivo principal apptaller.apk se conecta ahora a la web publicada por HTTPS.
Estas instrucciones son solo para desarrollo local; el móvil no necesita XAMPP
ni el PC para usar el APK principal. El APK local se exporta con otro nombre.

La versión debug usa la API PHP de este PC. MySQL permanece detrás del servidor.
La configuración de conexión y el hash de administración están en el archivo
privado .env del backend. El APK no contiene contraseñas de MySQL.

## Arranque

1. Mantén iniciado el servicio MySQL80.
2. Abre PowerShell y ejecuta el servidor. La terminal debe permanecer abierta.

```powershell
& 'C:/xampp/htdocs/Proyectos/Taller_BD_cliente/bin/start-android-server.ps1'
```

3. Ejecuta la app debug desde Android Studio. El emulador accede al PC mediante
   http://10.0.2.2:8787/Taller_BD_cliente/.
4. En Cuenta puedes acceder como cliente o pulsar Acceso de administración.
   El usuario de administración es el configurado en ADMIN_USERNAME del backend.

Las cuentas de cliente corresponden a la tabla usuarios de motor_performance_v2.
La clave de MySQL y la clave de cada cliente se gestionan de forma independiente.

## Teléfono Android por USB

Conecta el teléfono con depuración USB y comprueba su identificador con adb devices.
Ejecuta el enlace local y genera el APK indicando el servidor para ese dispositivo.

```powershell
adb -s ID_DEL_TELEFONO reverse tcp:8787 tcp:8787
.\gradlew.bat :app:assembleDebug '-PtallerApiUrl=http://127.0.0.1:8787/Taller_BD_cliente/'
```

Instala ese APK mientras el servidor y el enlace USB estén activos.

## Backend y publicación

Se añadieron GET api/session y GET api/adminDashboard al backend PHP local.
La segunda ruta exige una sesión de administrador. Se mantienen las rutas
existentes de acceso, vehículos y citas y la validación CSRF.

El servidor de desarrollo escucha únicamente en 127.0.0.1. La versión release
usa el servidor HTTPS público. Para usar estas funciones en una versión
publicada hay que desplegar también los cambios PHP en ese servidor.

## Rendimiento

El visor usa 30 fps durante las transiciones y el arrastre, y 2 fps en reposo.
La resolución de la superficie 3D tiene un límite de 1,5 píxeles por dp.
Las imágenes originales duplicadas se conservan en app/original-images y no
se empaquetan dos veces. Las bibliotecas nativas se comprimen en el APK y Android
las prepara durante la instalación.

