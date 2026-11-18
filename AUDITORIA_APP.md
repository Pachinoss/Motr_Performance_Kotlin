# Auditoría técnica de Taller Performance

Fecha: 17 de noviembre de 2026.

## Alcance y criterio

Se ha revisado la app Android, su escena 3D y el contrato de la API PHP local.
La referencia visual es la web del taller, especialmente
`C:/xampp/htdocs/Proyectos/Taller_BD_cliente/public/js/scene.js`.
Esta revisión distingue el código comprobado, las pruebas ejecutadas y lo que
todavía requiere validación en un dispositivo o en el servidor publicado.
No contiene claves de MySQL, contraseñas de usuarios ni claves privadas de firma.

## Arquitectura actual

| Área | Implementación | Consecuencia |
| --- | --- | --- |
| Pantalla nativa | Kotlin, Compose y Material 3 dentro de `activity_main.xml` | El contenedor y el orden de las capas se controlan desde XML; los formularios y la navegación se escriben en Compose. |
| Fondo 3D | `AudiScene.kt`, `TallerSceneView.kt`, SceneView y Filament | El coche se dibuja detrás del contenido en una superficie independiente. |
| Estado | `TallerViewModel`, `StateFlow` y corrutinas | Las peticiones informan de carga y error sin ejecutar el transporte HTTP en el hilo de la interfaz. |
| Red | Retrofit, OkHttp, JSON y cookie de sesión | Android habla con PHP. La conexión a MySQL corresponde al servidor. |
| Cliente y administrador | Pantallas separadas y permisos comprobados en PHP | Ocultar un botón no es la barrera de seguridad: las rutas protegidas exigen la sesión y el rol adecuados. |
| Distribución | APK firmado con GermaXStudio | Las actualizaciones deben conservar esta misma clave privada. |

El proyecto declara `minSdk 26`, por lo que necesita Android 8.0 o posterior.
La configuración de compilación y destino utiliza API 37. El APK universal
incluye bibliotecas para ARM de 32 y 64 bits y para los emuladores x86/x86_64.
La presencia de esas bibliotecas no sustituye las pruebas de GPU en móviles reales.

## Correcciones realizadas

### Arranque de la versión firmada

Se reprodujo un cierre real del APK optimizado: una clase Kotlin obfuscada
extendía una clase no pública que había quedado en otro paquete. El registro
mostraba `IllegalAccessError` durante la creación de OkHttp y del ViewModel.
No era un fallo del icono ni un mensaje de conexión con MySQL.

Se retiró el `packageScope` personalizado y se mantuvo la optimización normal
de R8. La comprobación binaria del APK corregido pasó de una herencia ilegal a
cero; el arranque se comprobó después en emulador. El diagnóstico reutilizable
está en `build/startup-diagnostics/check-dex-super-access.ps1`. Es una comprobación
del contenido DEX, no una garantía general de que cualquier GPU pueda renderizar.

### Plataforma del coche

La plataforma nativa anterior usaba dos discos con materiales genéricos. La web
emplea materiales diferentes para la estructura, el acero, la goma y la señal roja.
La superficie superior necesitaba más rugosidad para evitar el aspecto claro y
reflectante bajo la iluminación de Filament.

Ahora cada parte tiene su propio material, con los colores y los valores de metal
y rugosidad de la referencia:

| Parte | Color base sRGB | Metal | Rugosidad |
| --- | --- | --- | --- |
| Cuerpo del plato | `#26292D` | 0,78 | 0,30 |
| Borde y guía de acero | `#92979C` | 0,88 | 0,24 |
| Superficie de goma | `#151719` | 0,12 | 0,86 |
| Aro rojo | `#E3262E` | 0,28 | 0,42 |

La reflectancia de la goma se reduce a 0,10 solo en el material nuevo de la
plataforma. La escena mantiene el postprocesado y su corrección de color.
Los aros son mallas planas de 64 segmentos: dos superficies adicionales de 128
triángulos cada una. No se añaden docenas de objetos para dibujar las marcas.

No se han reasignado materiales a la carrocería, ni cambiado la luz global,
la exposición, las cámaras, el giro del coche o la animación del capó.

### Conservación del Audi original

`app/src/main/assets/Img/AudiA4.glb` y el `public/models/audi.glb` de la web tienen
el mismo SHA-256:

```text
9971C5F07BFED3162E8C8EF2557F730BA2EE3FF9C24CFB98187023EAEF5658C5
```

Esto prueba que el archivo 3D no se ha sustituido ni recoloreado. La representación
final puede variar entre Three.js y Filament por su iluminación, entorno y mapeo
tonal: conservar el modelo no equivale a una coincidencia de píxeles entre motores.

### Icono y pantalla de entrada

El icono adaptativo y el arranque utilizan el recurso existente `@drawable/logo`.
El logo se conserva completo, con margen sobre negro para soportar las máscaras
circulares de Android. La entrada de Android 12 y posteriores se define en
`values-v31/themes.xml`; las versiones anteriores usan `launch_screen.xml`.
No se añade una dependencia de splash ni se bloquea el inicio con un temporizador.

## Rendimiento y coste real

`TallerSceneView` limita la frecuencia objetivo a unos 30 fps durante carga,
arrastre y transiciones, y a 2 fps cuando la escena queda quieta. Las modificaciones
de cámara, giro o capó vuelven a solicitar renderizado activo. La superficie no
se renderiza si la vista está oculta, por ejemplo al mostrar el teclado.

La resolución 3D se limita a una densidad de 1,5 píxeles por dp, igual que el
límite de `devicePixelRatio` usado en la web. El fondo generado tiene un ancho
máximo de 720 píxeles y la imagen del motor se decodifica con muestreo reducido.
Las imágenes duplicadas se conservan fuera de los assets empaquetados; las
bibliotecas nativas se comprimen en el APK.

Estas medidas reducen trabajo de GPU, memoria temporal y descarga. No se ha
ejecutado un perfil comparativo con Perfetto ni un benchmark de fluidez. Los fps
reales dependen del refresco de pantalla, de la GPU y de la carga del dispositivo.
El tamaño del APK comprimido tampoco es el tamaño instalado ni la RAM necesaria:
el modelo, las texturas y las bibliotecas nativas se preparan al usar la app.

El JSON del GLB contiene 110 mallas/primitivas, 27 materiales y 68.423 triángulos
en sus geometrías. Es una cuenta del archivo original, no una medición de llamadas
de dibujo ni de fps. Una reducción futura de ese contenido requiere comprobar el
resultado visual: no se ha simplificado el Audi para resolver el color del plato.

## Red, acceso y seguridad

El repositorio obtiene una sesión y un token CSRF mediante `api/session`, guarda
las cookies en memoria y envía el token en las operaciones de escritura. Las
respuestas se validan antes de consumir su JSON. Los errores de transporte y de
sesión se presentan en la interfaz; una conexión fallida no debe cerrar la app.

El PHP local comprueba los métodos HTTP, el token CSRF y los roles antes de
despachar las rutas de cliente y administrador. Las operaciones de vehículos y
citas comprueban también su pertenencia al usuario en el servidor. Las excepciones
internas del backend se registran allí y producen un mensaje genérico de servicio
no disponible, sin enviar una traza PHP al cliente.

La app no incluye la contraseña de MySQL. Tampoco necesita conectarse al puerto
3306 del PC. La clave privada de firma se conserva fuera del contenido del APK y
su carpeta está excluida de Git.

La validación del servidor público y la selección del endpoint del APK final se
deben reflejar en la sección de comprobaciones de esta entrega. Una API PHP que
funciona en el PC no demuestra que esté desplegada y accesible desde Internet.

## Limitaciones y pendientes verificables

| Prioridad | Estado | Hallazgo | Efecto y siguiente paso |
| --- | --- | --- | --- |
| Alta | Pendiente de validación final | Acceso desde un móvil físico al servidor publicado | Comprobar `api/session`, los accesos cliente/admin y las rutas protegidas contra el endpoint que lleve el APK. No confundir apertura de la app con conectividad. |
| Media | Limitación actual | La sesión se guarda únicamente en memoria | Al terminar el proceso se pide acceso de nuevo. Si se requiere recordar la sesión, añadir persistencia protegida y reglas claras de expiración. |
| Media | Limitación actual | `vm.run` admite una petición global a la vez | Un asistente que tarde en responder puede impedir iniciar otra acción de datos hasta que termine. El hilo visual sigue disponible, pero conviene separar el estado de carga por función si se necesita concurrencia. |
| Media | Pendiente | Caducidad de sesión de administrador | El backend responde 403 al panel sin sesión admin y el ViewModel solo limpia el rol automáticamente ante 401. Conviene distinguir esa respuesta de un error CSRF y volver al acceso cuando caduque la sesión. El servidor sigue impidiendo el acceso. |
| Media | Pendiente | Pruebas en varias GPU y versiones reales de Android | La validación en emulador no cubre los controladores de móviles físicos, memoria baja o cambios de orientación repetidos. |
| Media | Pendiente | Cobertura automatizada de flujos completos | Las pruebas actuales no recorren por sí mismas registro, acceso, reserva, cancelación y administración de principio a fin. |
| Baja | Limitación actual | Contacto prepara un correo con `mailto:` | El usuario revisa y envía el mensaje en su app de correo. El botón no demuestra que el taller haya recibido un mensaje. |
| Baja | Limitación visual | La escena nativa no reproduce toda la geometría de la web | Se conservan plato y aros. La columna hidráulica, marcas y toros completos de la web no se han replicado todos; se prioriza una escena móvil ligera. |
| Baja | Pendiente | Configuración de copia de seguridad de plantilla | Si se añade persistencia de sesión o información sensible, revisar `backup_rules.xml` y `data_extraction_rules.xml` antes de habilitar su copia. |

La ubicación de una cita es aproximada, opcional y se solicita con permiso en
tiempo de uso. Se puede quitar antes de enviar. Rechazar el permiso no debe
impedir solicitar una cita. Los teléfonos, mapas y redes sociales abren acciones
externas a petición del usuario; su disponibilidad depende de las apps instaladas.

## Pruebas y evidencias

La batería unitaria existente contiene tres pruebas útiles de horarios y una
comprobación aritmética de la plantilla. Las de horarios comprueban que la
duración cabe en el turno, que se excluyen horas pasadas del mismo día y que se
rechazan fechas anteriores, fines de semana o servicios demasiado largos.
No equivalen a probar disponibilidad real del taller ni todas las reglas del servidor.

Las pruebas anteriores de esta sesión confirmaron el arranque del APK corregido,
la firma GermaXStudio y la eliminación de la herencia DEX ilegal. Las pruebas
locales de la API comprobaron sesión, CSRF, separación de roles y acceso a los
datos; no se conservó la cuenta temporal empleada en ellas.

**Validación de la entrega del 17 de noviembre:** pendiente de integrar los cambios
de navegación/red y de ejecutar la compilación y las comprobaciones finales.
Hasta que consten sus resultados, este documento no afirma que se haya verificado
la plataforma nueva en una captura ni el acceso a la API pública desde un teléfono.

## Mantenimiento recomendado

Mantener una única configuración clara para el endpoint de distribución, conservar
la misma firma en las actualizaciones y elevar `versionCode` al publicar nuevas
versiones. Repetir un arranque en frío del APK firmado cuando cambien R8, Kotlin
o las dependencias; compilar sin errores no basta para detectar el fallo de
acceso entre clases que se encontró aquí.

Para cambios visuales del coche, comparar primero la iluminación y los materiales
del entorno. No modificar el GLB original para compensar un error de exposición
o el brillo de la plataforma. Para problemas de fluidez, medir por separado
red, CPU, GPU y memoria antes de atribuirlos al tamaño del archivo APK.
