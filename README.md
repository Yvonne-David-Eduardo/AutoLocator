# AutoLocator · SoftNova

Proyecto de Programación de Dispositivos Móviles (ISW211). Guarda la ubicación del estacionamiento y organiza gastos vehiculares. Los datos se conservan en Room (SQLite) y las fotos en el directorio privado de la aplicación.

## Integrantes.

- Angel David Merino Cristóbal
- Yvonne Aideé Guerra Martínez
- José Eduardo Calderón Tiempo


## Descripción general de la aplicación
AutoLocator es una aplicación para Android desarrollada por el equipo SoftNova. 
Permite guardar la ubicación del auto estacionado y llevar un registro de los gastos del vehículo. 
El usuario puede añadir fotos como referencia del lugar o como comprobante de un gasto. 
Los registros y las fotos se guardan en el teléfono y se pueden consultar sin conexión.


## Problema o necesidad que atiende

- **Recordar dónde quedó estacionado el auto.** En estacionamientos grandes o poco conocidos, puede ser difícil encontrar el vehículo al regresar. AutoLocator permite guardar su ubicación y agregar una foto del cajón, la columna o el nivel como referencia.
- **Llevar la cuenta de los gastos vehiculares.** Cuando los comprobantes están dispersos, cuesta saber cuánto se gasta en combustible, estacionamiento o mantenimiento. AutoLocator permite registrar esos gastos y consultar el total del mes.


## Funciones principales de AutoLocator.

### Inicio y navegación
- **Pantalla de arranque.** Muestra el logotipo de SoftNova antes de abrir la pantalla principal.
- **Navegación inferior.** Permite cambiar entre Inicio, Estacionar y Gastos.

**Al abrir la app por primera vez, el historial está vacío y no hay un estacionamiento activo.**

### Registrar estacionamiento
- **Obtener ubicación.** Usa la ubicación del teléfono, con permiso del usuario, para guardar dónde quedó estacionado el vehículo. El registro incluye la fecha y la hora.
- **Tomar una foto.** Permite agregar una foto opcional del cajón, la columna o cualquier detalle que ayude a encontrar el vehículo.
- **Consultar estacionamiento.** Muestra las coordenadas, la fecha, la hora y la foto del último estacionamiento activo, si se tomó una.
- **Abrir en mapas.** Envía las coordenadas guardadas a una aplicación de mapas para consultar cómo regresar al vehículo.
- **Finalizar estacionamiento.** Marca el registro como finalizado cuando el usuario recupera el vehículo.

### Gastos vehiculares
- **Registrar gasto.** Guarda el monto, la categoría y la fecha del gasto. También permite adjuntar una foto opcional del comprobante.
- **Ver historial.** Muestra los gastos del más reciente al más antiguo y permite abrir el detalle de cada uno.
- **Editar gasto.** Permite corregir el monto, la categoría o la fecha de un gasto guardado.
- **Eliminar gasto.** Pide confirmación antes de borrar el registro seleccionado.


## Cómo abrir y ejecutar AutoLocator.

1. Descarga y descomprime el ZIP o clona el repositorio.
2. En Android Studio, selecciona **Open** y abre la carpeta `AutoLocator`.
3. Cuando se abra el proyecto, espera a que termine la sincronización. Si Android Studio te pide configurar Java, selecciona **JDK 17** en **Gradle JDK**. Si te pide instalar el **SDK de Android 35**, puedes hacerlo desde **SDK Manager**.
4. En la barra superior, selecciona `app`, elige un teléfono con **Android 8.0 o posterior** y pulsa **Run**.


## Tecnologías utilizadas

- **Android Studio.** Se utilizó para desarrollar y compilar la aplicación.
- **Java 17.** Se usó para programar las funciones de estacionamiento y gastos.
- **XML y Material Components.** Se usaron para diseñar las pantallas, los formularios y la navegación.
- **Room y SQLite.** Guardan los registros de estacionamiento, los gastos y las referencias a las fotos en el teléfono.
- **Servicios de ubicación y cámara de Android.** Permiten obtener las coordenadas del estacionamiento y tomar fotos de referencia o de comprobantes.


## Evidencias visuales
**Figma como prototipado**

URL: https://www.figma.com/proto/L6J7XvT8HL8LKhtLtL8S7J/AutoLocator-%C2%B7-Prototipo-Android?node-id=2-6147&starting-point-node-id=10%3A327&t=sM9SXIT1JVDy92fz-1


## Contacto · SoftNova
AutoLocator es un proyecto desarrollado por SoftNova. 

Para consultas sobre la aplicación, comentarios o reportes de errores, puedes escribirnos a movilessoftnova@gmail.com.
