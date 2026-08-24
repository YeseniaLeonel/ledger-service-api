# AI Collaboration & Engineering Notes

Este documento detalla la colaboración con inteligencias artificiales (Gemini y Kiro) durante el desarrollo, diseño e implementación del servicio backend de transacciones, así como las correcciones y criterios de negocio aplicados por el equipo de ingeniería.

## 1. Uso de Asistentes de IA
* **Agente Gemini:** Utilizado como copiloto de arquitectura para investigar patrones de diseño críticos (como **Transactional Outbox**, **Idempotencia** y **Partida Doble**), comprender su implementación conceptual y generar la estructura base del código inicial.
* **Agente Kiro:** Utilizado para la generación de la estructura inicial de pruebas unitarias para los componentes del microservicio.

## 2. Errores Detectados y Correcciones sobre las Propuestas de la IA
Durante la revisión del código generado por los agentes, se identificaron y corrigieron deficiencias técnicas importantes:
* **Falta de paginación en el Job de Reconciliación:** El agente propuso utilizar un `findAll()` plano para leer los registros del ledger y las cuentas. Ante un escenario de alta volumetría de transacciones, esto representaba un riesgo crítico de rendimiento y desbordamiento de memoria (`OutOfMemoryError`), por lo que se refactorizó implementando **paginación**.
* **Proceso de conciliación manual vs. automático:** El agente sugirió exponer la lógica de conciliación a través de un endpoint REST manual. Se modificó el diseño para que opere como un **Job programado en segundo plano (`@Scheduled`)**, garantizando que la reconciliación sea un proceso autónomo, síncrono y transparente sin intervención humana.

## 3. Criterios Propios y Casos de Prueba
* **Definición de criterios de conciliación:** Debido a que las reglas de negocio específicas para la conciliación no estaban detalladas explícitamente en el requerimiento inicial (PDF), los agentes no generaron una lógica funcional para este apartado. Se definieron e implementaron formalmente los criterios de validación cruzada entre los movimientos del libro mayor (`ledger_entries`) y los saldos de las cuentas (`accounts`).
* **Casos de prueba adicionales:** Se diseñaron e implementaron escenarios de prueba robustos para asegurar el correcto comportamiento ante fallas de red, concurrencia (bloqueo optimista), validación estricta de saldos insuficientes mediante excepciones HTTP y control de idempotencia.