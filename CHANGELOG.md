# Registro de cambios

## [0.3.0] - Etapa 3: acceso seguro
- PIN de administrador de 6 dígitos con teclado propio, confirmación y rechazo de PIN triviales.
- Verificador: PBKDF2-HMAC-SHA256 con sal + HMAC con clave en Android Keystore. Nunca se guarda el PIN.
- Espera progresiva tras intentos fallidos (PIN: 5 libres, luego 30 s y se duplica hasta 1 h).
- Código de emergencia generado al azar (16 caracteres), de un solo uso, con bloqueo más estricto.
- Pantalla de bloqueo al abrir y tras 30 s en segundo plano; recuperación con código de emergencia.
- Interruptor real "Pedir PIN al abrir" en el Panel; desactivarlo exige el PIN.
- Registro local de eventos de acceso (últimos 50). Migrará a Room en la Etapa 6.
- Pantallas sensibles bloquean capturas de pantalla.
- Tipografía nueva (Sora y Manrope, licencia OFL) y animaciones en los pasos de configuración.

## [0.2.0] - Etapa 2: interfaz
- Tema naranja y blanco, navegación, panel, diagnóstico, configuración inicial.

## [0.1.0] - Etapa 1
- Proyecto base y GitHub Actions.
