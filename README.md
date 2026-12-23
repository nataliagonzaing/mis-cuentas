# Mis cuentas

App para seguir ingresos, tarjetas y cuotas desde el celular. Funciona sin internet y sin crear una cuenta.

- **App para Android:** [descargar el APK](https://github.com/nataliagonzaing/mis-cuentas/releases/latest) (Android 10 o más nuevo).
- **Versión web:** https://nataliagonzaing.github.io/mis-cuentas/ (en Chrome: menú ⋮ → *Instalar app*).

Cada versión guarda sus propios datos. Para pasar de una a otra: *Guardar copia* y *Restaurar copia*.

![Capturas de la app con datos de ejemplo](capturas/app.png)

## Qué hace

- Uno o varios empleos, con ícono o logo, sueldo por mes y extras como el aguinaldo.
- Tarjetas con cierre, vencimiento y resumen pagado o pendiente.
- Compras en cuotas con el mes de cada una y hasta cuándo se pagan.
- Gastos de otras personas aparte, con lo que falta que devuelvan.
- Proyección de los próximos 12 meses y simulador de compras en cuotas.
- Evolución de ingresos y gastos, con promedios y gastos por categoría.
- Avisos de vencimiento en la app de Android.
- Tema oscuro o claro y botón para ocultar los importes.

## Privacidad

Los datos se guardan solo en el dispositivo. Con un PIN se cifran (AES-GCM, clave derivada con PBKDF2). La copia de seguridad es un archivo sin cifrar: conviene guardarla en un lugar privado.

La app de Android no tiene permiso de internet, así que no puede enviar datos a ningún lado.

## Cómo está hecha

HTML, CSS y JavaScript sin librerías. Es una PWA: `sw.js` guarda los archivos para abrir sin conexión. Al publicar cambios hay que subir el número de versión en ese archivo.

La app de Android (`android/`) lleva esos mismos archivos adentro y los muestra en un WebView. GitHub Actions la prueba en un emulador, la firma y la publica.

Tipografía: Figtree (licencia SIL OFL). Los logos pertenecen a sus dueños y se usan solo para identificar cada tarjeta.
