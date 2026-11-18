package com.example.taller.ui

internal const val HOME_INTRO = "Mantenimiento, diagnóstico y reparación de coches en nuestro taller de Moraleja de Enmedio."
internal const val SERVICES_INTRO = "Atendemos coches en Avenida Fuenlabrada 34, Nave 33. Puedes solicitar una cita para mantenimiento, reparación o diagnóstico electrónico y contarnos qué síntomas has notado. La solicitud queda pendiente hasta que el taller confirme la disponibilidad."
internal val homeServices = listOf(
    "Mantenimiento preventivo" to "Cambios de aceite, filtros y revisiones de mantenimiento según las necesidades de tu coche.",
    "Reparación mecánica" to "Revisamos y reparamos averías de motor, frenos, suspensión y transmisión tras evaluar el vehículo.",
    "Diagnóstico electrónico" to "Leemos códigos de avería y comprobamos sistemas eléctricos y de gestión del motor.",
)
internal val detailedServices = listOf(
    listOf("01 · Mantenimiento", "Cambio de aceite, filtros y revisiones", "El mantenimiento ayuda a detectar desgaste antes de que se convierta en una avería mayor. Puedes consultarnos por cambios de aceite y filtros, revisión de correas, batería, neumáticos o una revisión antes de la ITV. Indica el modelo de tu coche y el motivo de la visita al pedir cita.", "Pedir cita para mantenimiento →"),
    listOf("02 · Reparación", "Frenos, motor, suspensión y embrague", "Si notas ruidos al frenar, vibraciones, pérdida de potencia o problemas de dirección, describe cuándo ocurre y cómo se comporta el coche. Revisaremos el vehículo para determinar la causa y el trabajo necesario antes de preparar el presupuesto.", "Solicitar revisión del coche →"),
    listOf("03 · Diagnóstico", "Diagnóstico electrónico y códigos OBD", "Un testigo encendido o un código DTC orienta la búsqueda de la avería, pero no identifica por sí solo la pieza que falla. Podemos revisar los códigos y los sistemas relacionados para valorar el siguiente paso. Si tu lector OBD muestra un código, inclúyelo en la solicitud.", "Pedir cita de diagnóstico →"),
)
internal val faqGroups = listOf(
    "Citas" to listOf(
        "¿Cómo solicito una cita?" to "Entra en Solicitar cita, selecciona tu vehículo, indica qué le ocurre y elige la fecha y hora que prefieres. Si todavía no tienes cuenta, puedes registrarte antes de completar la solicitud. También puedes llamarnos al 919 515 580.",
        "¿Puedo seleccionar más de un problema?" to "Sí. Puedes elegir entre uno y cuatro servicios o problemas. Si no encuentras el que necesitas, selecciona «Otro» y descríbelo en el formulario.",
        "¿La cita queda confirmada al enviar el formulario?" to "No. La fecha y la hora son una preferencia. El taller revisará la solicitud y te confirmará la disponibilidad.",
        "¿Cómo cancelo o cambio una cita?" to "Puedes cancelar una cita desde tu panel de cliente. Para solicitar otra fecha, contacta con el taller por teléfono o desde la página de contacto.",
    ),
    "Cuenta y vehículos" to listOf(
        "¿Necesito una cuenta para pedir cita en la web?" to "Sí. La cuenta permite asociar la solicitud a tu vehículo y consultar tus citas. Si prefieres no registrarte, puedes pedir información o una cita por teléfono.",
        "¿Puedo añadir o modificar los datos de mi coche?" to "Sí. En el panel de cliente puedes añadir vehículos y consultar, editar o eliminar los que hayas guardado.",
        "¿Qué hago si olvidé mi contraseña?" to "Pulsa «¿Olvidaste tu contraseña?» en el inicio de sesión e introduce el correo de tu cuenta. Recibirás las instrucciones para crear una contraseña nueva.",
    ),
    "Diagnóstico y servicios" to listOf(
        "¿Qué es un código DTC y qué hago si no aparece?" to "Es un código de avería que puede mostrar un lector OBD. Puedes consultarlo en tu panel para obtener una orientación. Un código por sí solo no confirma la causa del problema; si no aparece o necesitas una valoración precisa, acude al taller para un diagnóstico.",
        "¿Reparáis vehículos que no sean coches?" to "La solicitud de cita de esta web está pensada para coches. Si tienes dudas sobre un vehículo concreto, consúltanos antes de desplazarte.",
        "¿Puedo conocer el precio antes de llevar el coche?" to "El importe depende del diagnóstico y del trabajo necesario. La web no cobra la solicitud de cita. Puedes describir el problema al pedirla o contactar con el taller para recibir información sobre el presupuesto.",
    ),
    "Contacto y visita" to listOf(
        "¿Cuál es el horario del taller?" to "Atendemos de lunes a viernes, de 9:30 a 14:00 y de 16:00 a 18:00.",
        "¿Dónde está el taller?" to "Estamos en Avenida Fuenlabrada 34, Nave 33, Moraleja de Enmedio (Madrid).",
        "¿Es obligatorio compartir mi ubicación para pedir cita?" to "No. Puedes denegar el permiso de ubicación del navegador y seguir utilizando el formulario.",
        "¿Cómo puedo hablar con el taller?" to "Llama al 919 515 580, escribe a motorperformancemp@icloud.com o utiliza el formulario de contacto.",
    ),
)
internal val legalLinks = listOf(
    "privacidad" to "Política de privacidad",
    "cookies" to "Política de cookies",
    "proteccion-datos" to "Protección de datos",
    "terminos" to "Términos y condiciones",
    "reembolsos" to "Cancelaciones y reembolsos",
    "aviso-legal" to "Aviso legal",
)
internal val socialLinks = listOf(
    "https://www.tiktok.com/@jadrian.naranjo?_r=1&_t=ZG-99jRZP0gzI0" to "Tiktok",
    "https://www.facebook.com/jaimeadrian.naranjoanchundia?mibextid=wwXIfr&rdid=F7rGKXcGgauQhk0g&share_url=https%3A%2F%2Fwww.facebook.com%2Fshare%2F1FrKjZKbfG%2F%3Fmibextid%3DwwXIfr#" to "Facebook",
    "https://www.instagram.com/jadrian.motor?stkn=MTRwZjQ1anlvcXBiMQ%3D%3D&utm_source=qr" to "Instagram",
)
internal data class BookingService(val key: String, val label: String, val detail: String, val minutes: Int)
internal val bookingGroups = listOf(
    "Mantenimiento y motor" to listOf(
        BookingService("mantenimiento", "Mantenimiento", "Revisiones del motor, cambio de aceite y filtros", 120),
        BookingService("motor", "Motor", "Pérdida de potencia o averías del motor", 120),
        BookingService("correas", "Correas de servicio y distribución", "Revisión y sustitución de correas", 120),
        BookingService("fap", "Filtro de partículas (FAP)", "Limpieza y vaciado del filtro de partículas", 120),
        BookingService("scr", "Sistema SCR / AdBlue", "Mantenimiento y sustitución del sistema SCR", 120),
        BookingService("egr", "Sistema EGR", "Mantenimiento y sustitución del sistema EGR", 120),
        BookingService("embrague", "Embrague", "Revisión y cambio de embrague", 120),
        BookingService("reparacion", "Sustitución de piezas", "Indica qué pieza necesitas revisar o sustituir", 120),
    ),
    "Seguridad y rodaje" to listOf(
        BookingService("frenos", "Frenos", "Cambio de discos y pastillas; ruidos, vibraciones o poca frenada", 30),
        BookingService("neumaticos", "Neumáticos", "Cambio, reparación de pinchazos, permutación y alineación", 30),
        BookingService("suspension", "Dirección y suspensión", "Amortiguadores, trapecios y rótulas de dirección", 30),
        BookingService("iluminacion", "Faros y bombillas", "Cambio de bombillas, reglaje y pulido de faros", 30),
        BookingService("escobillas", "Escobillas", "Cambio de escobillas limpiaparabrisas", 30),
        BookingService("bateria", "Batería y arranque", "Revisión y sustitución de batería; problemas de arranque", 30),
    ),
    "Tecnología y confort" to listOf(
        BookingService("diagnostico", "Diagnóstico electrónico / OBD", "Lectura de averías y testigos con LAUNCH con licencia", 45),
        BookingService("climatizacion", "Climatización", "Recarga de aire acondicionado, detección de averías y eliminación de malos olores", 45),
        BookingService("multimedia", "Radio y cámara trasera", "Cambio del sistema de radio e instalación de cámara trasera", 45),
    ),
    "Reprogramaciones" to listOf(
        BookingService("reprogramacion", "Reprogramación", "Consulta sobre software y electrónica del motor", 45),
        BookingService("dtc_off", "DTC off", "Consulta sobre gestión de códigos DTC", 45),
        BookingService("scr_off", "SCR off (AdBlue)", "Consulta sobre sistema SCR / AdBlue", 45),
        BookingService("dpf_off", "DPF off", "Consulta sobre filtro de partículas", 45),
        BookingService("egr_off", "EGR off", "Consulta sobre sistema EGR", 45),
        BookingService("flame", "Flame", "Consulta sobre programación Flame", 45),
        BookingService("pops_bang", "Pops and Bang", "Consulta sobre programación Pops and Bang", 45),
        BookingService("cat_off", "CAT off", "Consulta sobre catalizador", 45),
        BookingService("stage_123", "Stage 1, 2 y 3", "Indica en los detalles qué Stage te interesa", 45),
    ),
    "ITV y otros servicios" to listOf(
        BookingService("pre_itv", "Revisión pre-ITV", "Preparación y revisión del coche antes de la ITV", 30),
        BookingService("itv", "Gestión de ITV", "Solicitud para llevar tu coche a pasar la ITV", 30),
        BookingService("matriculas", "Placas de matrícula", "Sustitución de placas de matrícula", 30),
        BookingService("otro", "Otro problema", "Otros productos o servicios: describe lo que necesita tu coche", 30),
    ),
)

internal const val reprogrammingNotice = "Las modificaciones, ajustes y reprogramaciones realizadas por Motor Performance se efectúan bajo solicitud expresa del cliente. Algunas de estas modificaciones pueden requerir homologación o no estar autorizadas para la circulación por vía pública.\n\nEl cliente declara conocer estas circunstancias y asume la responsabilidad sobre el uso posterior del vehículo, así como sobre el cumplimiento de la normativa, homologaciones e inspecciones que puedan resultar aplicables.\n\nMotor Performance no se responsabiliza del uso indebido, no autorizado o contrario a la normativa que el cliente realice del vehículo una vez efectuado el servicio.\n\nEste aviso no limita las garantías legales ni excluye las responsabilidades que correspondan al taller por la prestación del servicio."
