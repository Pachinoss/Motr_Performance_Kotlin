# API publicada para la app Android

Estos tres archivos se prepararon a partir de los archivos actuales descargados
de la web. Conservan las funciones existentes de fotos, vehículos y administración.
No incluyen .env ni contraseñas y no modifican tablas de MySQL.

Las rutas añadidas son:

- GET /api/session: token CSRF y rol de la sesión actual.
- GET /api/adminDashboard: citas y consultas DTC, reservado al administrador.

Se mantienen /api/login, /api/adminLogin y las rutas existentes. Los accesos
utilizan las mismas cuentas y la misma configuración privada que la web.

Para futuras actualizaciones, conservar primero una copia del servidor y subir
AdminDashboardController.php, después AuthController.php y al final index.php.
Las credenciales FTP y MySQL nunca deben añadirse a recursos, código o assets del APK.

La API pública es https://tallermotor.loveslife.biz/. El dominio dpdns indicado
en la conversación no resolvía al comprobarlo; no se usa como destino del APK.
