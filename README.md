# DeritzStore

## Descripción del proyecto

DeritzStore es una aplicación móvil para gestionar las ventas de tenis colombianas.

La aplicación permitirá registrar clientes, productos y ventas, tanto al detalle como al por mayor.

En las ventas a crédito, el cliente podrá realizar un primer pago correspondiente al 50% del valor de la compra al momento de recibir el producto y cancelar el saldo restante un mes después.

La aplicación permitirá llevar un control de los pagos pendientes, ventas canceladas, clientes, productos y fechas de vencimiento.

## Funcionalidades principales

- Registro, edición, consulta y eliminación de clientes.
- Registro, edición, consulta y eliminación de productos.
- Registro de ventas al detalle.
- Registro de ventas al por mayor.
- Control de pagos en dos cuotas.
- Lista de ventas con filtros personalizados.
- Acceso a cámara o galería para agregar fotografías de productos o comprobantes.
- Uso de diálogos de confirmación.
- Registro y visualización de ubicaciones mediante mapa.

## Integrante

- Sharon Jacamo


## Mockups de la aplicación

A continuación se presentan los diseños preliminares de las principales pantallas de DeritzStore. Estos mockups representan la idea inicial de la interfaz y podrán ser modificados durante el desarrollo de la aplicación.

### 1. Pantalla de inicio

Esta pantalla presenta un resumen general de las ventas, pagos y pedidos registrados en DeritzStore.

![Pantalla de inicio](Panel%20DeritzStore_%20Resumen%20de%20ventas.png)

### 2. Gestión de clientes

Permite visualizar los clientes registrados, buscarlos y realizar las operaciones de consultar, editar y eliminar.

![Clientes](clientes.png)

### 3. Registro de productos y acceso a cámara o galería

Permite registrar un nuevo producto y agregar una fotografía utilizando la cámara del dispositivo o seleccionando una imagen desde la galería.

![Registro de producto](agrega_foto.png)

### 4. Registro de una nueva venta

Permite seleccionar el cliente y el producto, definir si la venta es al detalle o al por mayor y llevar el control del primer pago y del saldo pendiente.

![Nueva venta](entrega.png)

### 5. Lista de ventas con filtros personalizados

Permite consultar las ventas registradas y filtrarlas por estado, como pendientes, pagadas, vencidas o ventas al por mayor.

![Lista de ventas](r.png)

### 6. Detalle de una venta

Muestra la información completa de una venta, incluyendo cliente, producto, monto total, primer pago, saldo pendiente y fecha de vencimiento.

![Detalle de venta](e.png)

### 7. Ubicación mediante mapa

Permite visualizar la ubicación del cliente o lugar de entrega de un pedido.

![Mapa](ubicacion.png)

### 8. Dialog de confirmación

Se utilizarán cuadros de diálogo para confirmar acciones importantes, por ejemplo antes de eliminar un cliente.

![Dialog de confirmación](eliminar.png)

## Avance de prueba

Se realiza este cambio desde la rama prueba01 para comprobar el flujo de trabajo mediante Pull Request.


## Tarea 6 - Implementación de base de datos y funcionalidades

### Descripción de la tarea

En esta entrega se amplió la funcionalidad de DeritzStore mediante la implementación de una base de datos local utilizando Room y SQLite, con el objetivo de almacenar y administrar la información de la aplicación.

Se continuó trabajando con Kotlin, XML, Activities, ViewModels, Repository, Entity y DAO, siguiendo la estructura desarrollada durante el curso de Dispositivos Móviles.

### Funcionalidades implementadas

- **Gestión de clientes:** registro, consulta, búsqueda, actualización y eliminación de clientes.
- **Gestión de productos:** registro de productos con nombre, marca, talla, color, precios y existencias.
- **Fotografías:** acceso a la cámara del dispositivo y a la galería para agregar imágenes de productos y comprobantes.
- **Gestión de ventas:** registro y consulta de ventas, cálculo de totales y control de inventario.
- **Ventas al detalle y al por mayor:** aplicación de precios según la cantidad de productos adquiridos.
- **Gestión de pagos:** registro de pagos y abonos, consulta de saldos pendientes.
- **Gestión de entregas:** administración de direcciones y estados de entrega.
- **Mapa y ubicación:** visualización de ubicaciones y acceso a funciones de GPS y navegación.
- **Búsquedas:** localización de registros para consultar y modificar información.
- **Diálogos de confirmación:** confirmación antes de actualizar o eliminar registros.
- **Validaciones:** comprobación de datos requeridos en los formularios.
- **Base de datos Room:** implementación de entidades, interfaces DAO y repositorios para el almacenamiento local.


### Pruebas realizadas

Se compiló y ejecutó la aplicación en un dispositivo físico Xiaomi Android.

Se realizaron pruebas de navegación y de las funcionalidades principales de la aplicación. Se incorporó almacenamiento local mediante Room para conservar los registros de la tienda.


### Video de demostración - Tarea 6

Se realizó una grabación de la aplicación ejecutándose en un dispositivo Android, explicando las funcionalidades desarrolladas.

**Enlace del video:**

[Ver demostración de DeritzStore - Tarea 6](https://drive.google.com/file/d/1yIpbvDy3msHMPfFtxlMQI73mSiZDRPgj/view?usp=sharing)

