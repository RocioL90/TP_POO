
public class ScriptSql {
    -- Script SQL para agregar funcionalidad de impuestos y descuentos
-- Compatible con tu estructura existente

-- Actualizar tabla venta para agregar campos de totales
ALTER TABLE venta ADD COLUMN subtotal DECIMAL(10,2) DEFAULT 0.00;
ALTER TABLE venta ADD COLUMN impuestos DECIMAL(10,2) DEFAULT 0.00;
ALTER TABLE venta ADD COLUMN descuento DECIMAL(10,2) DEFAULT 0.00;
ALTER TABLE venta ADD COLUMN total DECIMAL(10,2) DEFAULT 0.00;

-- Verificar que la tabla detalle_venta tenga la estructura correcta
-- (Esta tabla ya debería existir en tu proyecto)
-- Si necesitas crearla desde cero, usa este código:
/*
CREATE TABLE IF NOT EXISTS detalle_venta (
    id INT AUTO_INCREMENT PRIMARY KEY,
    venta_id INT NOT NULL,
    medicamento_id INT NOT NULL,
    cantidad INT NOT NULL,
    subtotal DECIMAL(10,2) NOT NULL,
    FOREIGN KEY (venta_id) REFERENCES venta(id) ON DELETE CASCADE,
    FOREIGN KEY (medicamento_id) REFERENCES medicamento(id)
);
*/

-- Crear índices para mejorar el rendimiento
CREATE INDEX IF NOT EXISTS idx_detalle_venta_venta_id ON detalle_venta(venta_id);
CREATE INDEX IF NOT EXISTS idx_detalle_venta_medicamento_id ON detalle_venta(medicamento_id);
CREATE INDEX IF NOT EXISTS idx_venta_fecha ON venta(fecha);
CREATE INDEX IF NOT EXISTS idx_venta_cliente_id ON venta(cliente_id);

-- Procedimiento para actualizar totales de ventas existentes
-- (Ejecutar solo si tienes ventas previas que necesites actualizar)
/*
UPDATE venta v 
SET 
    subtotal = (
        SELECT COALESCE(SUM(dv.subtotal), 0) 
        FROM detalle_venta dv 
        WHERE dv.venta_id = v.id
    ),
    impuestos = (
        SELECT COALESCE(SUM(dv.subtotal), 0) * 0.21 
        FROM detalle_venta dv 
        WHERE dv.venta_id = v.id
    )
WHERE v.subtotal IS NULL OR v.subtotal = 0;

UPDATE venta 
SET 
    descuento = CASE 
        WHEN (subtotal + impuestos) >= 5000.0 
        THEN (subtotal + impuestos) * 0.10 
        ELSE 0.00 
    END,
    total = subtotal + impuestos - 
        CASE 
            WHEN (subtotal + impuestos) >= 5000.0 
            THEN (subtotal + impuestos) * 0.10 
            ELSE 0.00 
        END
WHERE total IS NULL OR total = 0;
*/
    
}
