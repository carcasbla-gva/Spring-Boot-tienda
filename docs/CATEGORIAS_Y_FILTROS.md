# Categorías y filtros del catálogo

## Qué incluye

Los productos tienen ahora una categoría y un estado de disponibilidad administrables. En el catálogo (`/product`) se puede combinar una categoría con un precio mínimo y/o máximo; los límites son inclusivos. También se puede activar **Solo disponibles**. El formulario envía los filtros como parámetros GET, así que los resultados se pueden compartir mediante la URL. El botón **Limpiar** vuelve al catálogo completo.

Categorías disponibles:

- Perros
- Gatos
- Alimentación
- Juguetes
- Descanso
- Paseo
- Viaje
- Otros

Las tarjetas muestran la categoría y desactivan la acción de compra cuando un producto no está disponible. Las recomendaciones tampoco incluyen esos productos. El endpoint de detalle JSON incluye los campos `category` y `available`.

## Administración

Al crear o editar un producto, el panel `/admin/products` permite seleccionar una categoría y marcar si está disponible para la venta. La selección de categoría se valida en el servidor; no se aceptan categorías enviadas fuera de la lista admitida. Un producto desactivado no se puede añadir al carrito; si ya estaba en un carrito, se retira al abrir el checkout y se muestra un aviso.

## Compatibilidad con productos existentes

La columna `category` se añade mediante la actualización de esquema de JPA que ya usa el proyecto. En el arranque, los productos heredados sin categoría reciben una categoría aproximada a partir de su nombre; los que no coinciden con una regla quedan en **Otros**. Esta asignación inicial solo afecta a registros sin categoría y puede corregirse desde administración.

## Disponibilidad y límites actuales

La disponibilidad es un estado manual (disponible/no disponible), no un contador de existencias. Los productos existentes se consideran disponibles por defecto. El proyecto todavía no controla unidades ni descuenta inventario tras un pedido; para eso habría que añadir una cantidad de stock, validarla en el carrito y confirmar la operación de forma transaccional.

## Ejemplos

- `/product?category=Gatos`
- `/product?minPrice=10&maxPrice=30`
- `/product?availableOnly=true`
- `/product?category=Gatos&minPrice=20&maxPrice=30`

Si el precio mínimo supera al máximo, el catálogo muestra un aviso y no devuelve productos.