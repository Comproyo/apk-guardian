# Segundo plano en APK Guardian

## Qué corre y cuándo
- **Revisión periódica** (WorkManager, cada hora, solo si la batería no está baja, sin internet): busca aplicaciones nuevas,
  cambios en la depuración USB y en el administrador. No hay servicio permanente.
- **Al abrir la app:** la misma revisión, además de los avisos en vivo mientras está abierta.
- **Avisos del sistema** (instalar o quitar apps, administrador): se registran si Android los entrega.
- **Tras reiniciar o actualizar la app:** se reprograma la revisión y se reactiva la protección web si estaba encendida.
- **Protección web:** es una VPN local; Android la mantiene mientras esté activa. Para máxima persistencia usa «VPN siempre activada».

## Aviso en tiempo real
Android 8 o superior no entrega «app instalada» a un receptor declarado en el manifiesto cuando la app está dormida.
Para recibirlo al instante hace falta un proceso vivo con un receptor registrado. APK Guardian lo hace de tres formas:
- Con la app abierta.
- Mientras la protección web (VPN) está encendida: Android mantiene vivo ese proceso.
- Con el servicio opcional «Vigilar instalaciones al instante» (Segundo plano y batería): notificación fija y silenciosa, apagado por defecto.

Sin ninguna de las tres, las instalaciones se detectan igualmente al abrir la app y en la revisión horaria.

## Protección web después de reiniciar
Se reactiva por varios caminos: al terminar el arranque, en la revisión horaria y al abrir la app. Cada intento comprueba si la VPN
llegó a encenderse y deja el resultado en el Historial («Teléfono reiniciado») y en la pantalla de Protección web.
La opción más fiable es «VPN siempre activada» en los ajustes de VPN de Android: el propio sistema la reinicia.
Algunos fabricantes impiden que una app arranque sola tras reiniciar; la guía de batería lo cubre.

## Limitaciones de Android
- **Doze y ahorro de batería:** con el teléfono quieto o el ahorro activo, Android agrupa y retrasa las tareas; la revisión puede tardar horas.
- **Intervalo mínimo:** 15 minutos para tareas periódicas. Aquí se usa 1 hora.
- **Detener a la fuerza:** si se detiene la app desde Ajustes, no corre nada hasta abrirla otra vez.
- **Avisos del sistema:** no siempre llegan con la app cerrada; por eso la revisión periódica es la red de seguridad.

## Diferencias entre fabricantes
Varios fabricantes añaden su propia gestión de batería que cierra apps en segundo plano. La pantalla «Segundo plano y batería»
muestra una guía según tu marca:

| Fabricante | Qué suele hacer falta |
|---|---|
| Samsung | Batería «Sin restricciones»; agregar a «Apps que nunca se suspenden»; apagar «Suspender apps no usadas». |
| Xiaomi, Redmi, POCO | «Inicio automático» activado; ahorro de batería «Sin restricciones»; fijar la app en Recientes. |
| Huawei, Honor | Inicio de aplicaciones en manual con los tres permisos activados. |
| OPPO, Realme, OnePlus | «Iniciar automáticamente»; permitir actividad en segundo plano; quitar la optimización. |
| Motorola | Batería «Sin restricciones»; quitar de las apps limitadas por la optimización adaptable. |
| Sony | Agregar a «Aplicaciones no optimizadas» en Ahorro de energía. |

El estado «LIMITADA POR EL FABRICANTE» aparece solo cuando la revisión lleva más de 3 horas sin ejecutarse, el fabricante es conocido por limitar
apps y la app sigue optimizada por la batería. No se declara a ciegas.

## Avisos
Apagados por defecto. Al activarlos, Android pide el permiso. Solo se avisa de eventos de importancia alta, con un único aviso a la vez.

## Huawei sin servicios de Google
Esta app no usa servicios de Google (ni Play Services ni Firebase): WorkManager, VPN local y avisos son componentes de Android.
