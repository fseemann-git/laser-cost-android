# Especificación funcional — Laser Cost

## Propósito y límites
Aplicación Android nativa dedicada exclusivamente a calcular costos y cotizar trabajos de corte y grabado láser con múltiples máquinas configurables. No mezclar con PWA, Shopify ni otros proyectos.

## Máquinas y amortización
- No incluir una máquina preestablecida ni asumir que el usuario tiene una xTool D1.
- Permitir registrar varias máquinas con nombre, inversión inicial, plazo de recuperación, horas mensuales, costo de operación y mantenimiento por minuto y mano de obra por hora.
- Permitir agregar, editar y eliminar máquinas.
- Guardar los parámetros de cada máquina por separado.
- La cotización debe exigir seleccionar una máquina registrada.
- Los cálculos de amortización, operación y mano de obra deben usar exclusivamente los parámetros de la máquina seleccionada.
- Amortización/minuto = inversión / (meses × horas mensuales × 60).
- Aplicar amortización al tiempo valorizado (láser + preparación) cuando la máquina esté ocupada. No contar dos veces el mismo tiempo.
- La amortización representa recuperación de inversión, nunca una tarifa comercial por minuto.
- Si no hay máquinas registradas, impedir guardar una cotización e indicar que primero debe agregarse una máquina.


## Materiales
Guardar por cada combinación de material y espesor:
- Nombre y espesor.
- Ancho y alto de plancha en cm.
- Precio de compra en CLP.

Fórmulas:
- Superficie plancha = ancho × alto.
- Costo por cm² = precio plancha / superficie plancha.
- Área rectangular de pieza = ancho pieza × alto pieza.
- Costo material = costo/cm² × área pieza × cantidad × (1 + desperdicio/100).

Desperdicio inicial: 15%. Es estimación proporcional, no optimización real de anidamiento. Para piezas irregulares, advertir que el área rectangular puede sobreestimar el consumo. No duplicar el material extra.

## Producción y cotización
Entradas:
- Tipo: corte, grabado o corte + grabado.
- Tiempo total de láser del pedido (minutos).
- Tiempo de preparación (minutos).
- Operación y mantenimiento por minuto.
- Mano de obra por hora.
- Otros costos directos.
- Gastos indirectos (%).
- Margen de utilidad sobre precio neto.
- Cantidad.
- IVA configurable (19% por defecto, con opción de excluirlo).

Valores iniciales editables, no tarifas verificadas:
- Operación y mantenimiento: $10/min.
- Mano de obra: $5.000/h.
- Gastos indirectos: 10%.
- Margen: 35%.
- IVA: activado.

Fórmulas:
1. Tiempo valorizado = minutos láser + minutos preparación.
2. Amortización = tiempo valorizado × amortización/minuto.
3. Operación = tiempo valorizado × costo operativo/minuto.
4. Mano de obra = tiempo valorizado × valor hora / 60.
5. Costo directo = material + amortización + operación + mano de obra + otros.
6. Indirectos = costo directo × porcentaje indirecto.
7. Costo total = costo directo + indirectos.
8. Precio neto = costo total / (1 − margen).
9. IVA = precio neto × 19%, si está activado.
10. Precio total = precio neto + IVA.
11. Precio unitario = precio total / cantidad.

El margen es sobre el precio neto de venta, no recargo sobre costo. Debe limitarse a menos de 100%.

## Presentación
- Pesos chilenos, separador de miles y redondeo a pesos enteros en resultados de cotización.
- Mostrar costo/cm², costo material, amortización, operación y mantenimiento, mano de obra, otros costos e indirectos, costo total, utilidad, IVA, precio total y precio unitario.

## Criterios de validación
- No inventar precios, tiempos ni costos operativos. Si falta información, pedir solo lo imprescindible o dejarlo editable.
- Distinguir estimaciones de costos medidos.
- Tiempo de láser ingresado es el total del pedido, no por unidad, salvo indicación contraria.
- Recalcular resultados dependientes cuando cambien dimensiones, precio o cantidad.
- Verificar dimensiones, tiempos y cantidad antes de considerar real una cotización.
