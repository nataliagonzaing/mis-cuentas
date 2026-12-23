# Mis cuentas

App para seguir ingresos, tarjetas y cuotas desde el celular. Funciona sin internet y sin crear una cuenta.

**Usarla:** https://nataliagonzaing.github.io/mis-cuentas/ (en Chrome: menú ⋮ → *Instalar app*)

![Capturas de la app con datos de ejemplo](capturas/app.png)

## Qué hace

- Uno o varios empleos, con ícono o logo, sueldo por mes y extras como el aguinaldo.
- Tarjetas con cierre, vencimiento y resumen pagado o pendiente.
- Compras en cuotas con el mes de cada una y hasta cuándo se pagan.
- Gastos de otras personas aparte, con lo que falta que devuelvan.
- Proyección de los próximos 12 meses.
- Tema oscuro o claro y botón para ocultar los importes.

## Privacidad

Los datos se guardan solo en el dispositivo. Con un PIN se cifran (AES-GCM, clave derivada con PBKDF2). La copia de seguridad es un archivo sin cifrar: conviene guardarla en un lugar privado.

## Cómo está hecha

HTML, CSS y JavaScript sin librerías. Es una PWA: `sw.js` guarda los archivos para abrir sin conexión. Al publicar cambios hay que subir el número de versión en ese archivo.

Tipografía: Figtree (licencia SIL OFL). Los logos pertenecen a sus dueños y se usan solo para identificar cada tarjeta.
