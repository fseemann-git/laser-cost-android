# Laser Cost

Aplicación Android nativa para calcular costos y cotizar trabajos de corte y grabado con xTool D1 10W.

## Alcance
Este repositorio contiene exclusivamente la aplicación Android Laser Cost. No incluye proyectos PWA, Shopify ni otras aplicaciones.

## Funciones
- Calculadora de corte, grabado y corte + grabado.
- Materiales y espesores separados, con costo por cm².
- Amortización editable de la máquina.
- Costos operativos, mano de obra, costos directos e indirectos.
- Margen sobre precio neto, IVA configurable.
- Resultados en CLP.
- Persistencia local.
- Compilación de APK mediante GitHub Actions.

## Valores iniciales
- xTool D1 10W; inversión $1.000.000 CLP.
- Recuperación: 24 meses; uso: 20 horas mensuales.
- Amortización: $34,72 CLP/minuto bajo esos supuestos.
- Desperdicio: 15%; operación: $10/min; mano de obra: $5.000/h.
- Gastos indirectos: 10%; margen: 35%; IVA: 19% activado.

Los valores de referencia son editables y no constituyen tarifas de mercado verificadas. La amortización es recuperación de inversión, no precio comercial por minuto.

## Fórmulas
- Área plancha = ancho × alto.
- Costo/cm² = precio plancha / área plancha.
- Material = costo/cm² × área rectangular pieza × cantidad × (1 + desperdicio).
- Tiempo valorizado = minutos de láser del pedido + minutos de preparación.
- Amortización = tiempo valorizado × amortización/minuto.
- Operación = tiempo valorizado × costo operativo/minuto.
- Mano de obra = tiempo valorizado × valor hora / 60.
- Costo directo = material + amortización + operación + mano de obra + otros.
- Indirectos = costo directo × porcentaje indirecto.
- Costo total = costo directo + indirectos.
- Precio neto = costo total / (1 − margen).
- IVA = precio neto × 19%, si está activado.
- Precio total = precio neto + IVA; precio unitario = precio total / cantidad.

El margen debe ser inferior al 100%. El tiempo de láser se interpreta como tiempo total del pedido. El área rectangular puede sobreestimar piezas irregulares; el desperdicio es una estimación proporcional, no optimización real de anidamiento.

## Compilación
GitHub Actions ejecutará Gradle para generar el APK de depuración y publicarlo como artefacto descargable.
