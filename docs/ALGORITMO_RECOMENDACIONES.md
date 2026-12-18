# Recomendaciones y analítica de la tienda

## Qué registra la tienda

La medición está condicionada a que la persona acepte la analítica en el aviso de privacidad. Puede rechazarla o cambiar la preferencia desde el botón **Preferencias de privacidad**. Si no acepta, no se guarda ningún evento y se muestran recomendaciones generales.

Con consentimiento se registran cuatro eventos:

- `PRODUCT_VIEW`: se abre la vista rápida de un producto.
- `ADD_TO_CART`: se añade un producto al carrito.
- `CHECKOUT_STARTED`: se abre el checkout con un carrito que contiene artículos.
- `PURCHASE`: se confirma un pedido, con un evento por producto comprado.

Cada evento usa un UUID aleatorio ligado a la sesión HTTP actual. No se guarda IP, correo, nombre ni una relación con la cuenta del usuario para personalizar recomendaciones. La ventana de eventos usada para recomendaciones y el panel es de 30 días; los registros se purgan diariamente al superar 90 días por defecto, configurable con `ANALYTICS_RETENTION_DAYS`. El panel cuenta sesiones distintas, no personas ni visitas totales a todas las páginas.

## Algoritmo

Es un recomendador híbrido, determinista y basado en contenido colaborativo producto-producto:

1. **Perfil temporal de sesión.** Agrupa las interacciones recientes por producto. Una vista tiene peso `1`, añadir al carrito peso `3`; cada señal pierde peso con la antigüedad según `1 / (1 + días / 7)`. La suma por producto se limita a `6` para reducir el efecto de acciones repetidas. El checkout indica avance del embudo y la compra sirve para excluir productos adquiridos.
2. **Afinidad por pedidos.** Para cada pedido no cancelado, se consideran una sola vez los productos incluidos y se cuentan los pares que aparecen juntos. La cantidad comprada se usa para la popularidad, pero no multiplica artificialmente las coocurrencias.
3. **Puntuación.** Para cada producto candidato se suman, para cada producto de interés, `peso_de_sesión × pedidos_con_el_par / pedidos_con_el_producto_de_interés`. A la puntuación se añade `0,1 × ln(1 + unidades_vendidas)` para desempatar y dar una señal de popularidad.
4. **Exclusiones y fallback.** Se eliminan los productos ya presentes en el carrito y los comprados por esa sesión durante la ventana. Si no hay señales de sesión, se ordenan por unidades vendidas; los empates y productos sin ventas se ordenan por ID para que el resultado sea estable.

La lista se muestra en portada y catálogo. El embudo del dashboard administrativo agrega sesiones distintas para las cuatro etapas dentro de los últimos 30 días.

## Límites

- Las asociaciones reflejan pedidos históricos de toda la tienda; no implican causalidad ni usan categorías, margen o disponibilidad de inventario.
- Con pocos pedidos las recomendaciones se degradan de forma segura a popularidad y, finalmente, al orden estable del catálogo.
- No se enlazan sesiones distintas ni se mantiene un perfil entre visitas; al caducar la sesión se pierde la personalización.
- La retención predeterminada de 90 días debe revisarse con la política de privacidad del despliegue y ajustarse mediante `ANALYTICS_RETENTION_DAYS`; con valor `0` se desactiva la limpieza automática.