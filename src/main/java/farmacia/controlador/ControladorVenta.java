
public class ControladorVenta {
    package com.mycompany.proyectfinal.controlador;

import com.mycompany.proyectfinal.modelo.*;
import com.mycompany.proyectfinal.modelo.dao.*;
import com.mycompany.proyectfinal.vista.FrmVentas;
import com.mycompany.proyectfinal.modelo.excepciones.ErrorAccesoDatosExceptions;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class ControladorVenta implements ActionListener {
    private FrmVentas vistaVentas;
    private VentaDAO ventaDAO;
    private DetalleVentaDAO detalleDAO;
    private ClienteDAO clienteDAO;
    private MedicamentoDAO medicamentoDAO;
    
    private Venta ventaActual;
    private List<DetalleVenta> detallesVenta;
    
    public ControladorVenta(FrmVentas vistaVentas, VentaDAO ventaDAO, 
                           DetalleVentaDAO detalleDAO, ClienteDAO clienteDAO, 
                           MedicamentoDAO medicamentoDAO) {
        this.vistaVentas = vistaVentas;
        this.ventaDAO = ventaDAO;
        this.detalleDAO = detalleDAO;
        this.clienteDAO = clienteDAO;
        this.medicamentoDAO = medicamentoDAO;
        
        // Inicializar nueva venta
        inicializarNuevaVenta();
        
        // Configurar listeners
        this.vistaVentas.btnAgregar.addActionListener(this);
        this.vistaVentas.btnFinalizarVenta.addActionListener(this);
        this.vistaVentas.btnNuevaVenta.addActionListener(this);
    }
    
    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == vistaVentas.btnAgregar) {
            agregarMedicamentoAVenta();
        } else if (e.getSource() == vistaVentas.btnFinalizarVenta) {
            finalizarVenta();
        } else if (e.getSource() == vistaVentas.btnNuevaVenta) {
            inicializarNuevaVenta();
        }
    }
    
    private void inicializarNuevaVenta() {
        ventaActual = new Venta();
        detallesVenta = new ArrayList<>();
        
        // Establecer fecha actual
        String fechaActual = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        ventaActual.setFecha(fechaActual);
        
        // Limpiar la tabla y campos
        limpiarTablaDetalles();
        actualizarTotalesEnVista();
        
        vistaVentas.txtFecha.setText(fechaActual);
        vistaVentas.txtClienteId.setText("");
        vistaVentas.txtMedicamentoId.setText("");
        vistaVentas.txtCantidad.setText("1");
    }
    
    private void agregarMedicamentoAVenta() {
        try {
            // Obtener datos del formulario
            int medicamentoId = Integer.parseInt(vistaVentas.txtMedicamentoId.getText());
            int cantidad = Integer.parseInt(vistaVentas.txtCantidad.getText());
            
            // Buscar el medicamento
            Medicamento medicamento = medicamentoDAO.buscarPorId(medicamentoId);
            if (medicamento == null) {
                JOptionPane.showMessageDialog(vistaVentas, "Medicamento no encontrado.");
                return;
            }
            
            // Verificar stock
            if (medicamento.getStock() < cantidad) {
                JOptionPane.showMessageDialog(vistaVentas, 
                    "Stock insuficiente. Stock disponible: " + medicamento.getStock());
                return;
            }
            
            // Crear detalle de venta
            DetalleVenta detalle = new DetalleVenta(
                0, // ventaId se asignará al guardar
                medicamentoId,
                cantidad,
                cantidad * medicamento.getPrecio() // subtotal calculado
            );
            
            // Agregar a la venta actual
            ventaActual.agregarDetalle(detalle);
            detallesVenta.add(detalle);
            
            // Actualizar la tabla y totales
            actualizarTablaDetalles();
            actualizarTotalesEnVista();
            
            // Limpiar campos
            vistaVentas.txtMedicamentoId.setText("");
            vistaVentas.txtCantidad.setText("1");
            
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(vistaVentas, "Por favor ingrese valores numéricos válidos.");
        } catch (ErrorAccesoDatosExceptions ex) {
            JOptionPane.showMessageDialog(vistaVentas, "Error al buscar medicamento: " + ex.getMessage());
        }
    }
    
    private void finalizarVenta() {
        try {
            // Validar que haya detalles
            if (detallesVenta.isEmpty()) {
                JOptionPane.showMessageDialog(vistaVentas, "Debe agregar al menos un medicamento a la venta.");
                return;
            }
            
            // Validar cliente
            String clienteIdText = vistaVentas.txtClienteId.getText().trim();
            if (clienteIdText.isEmpty()) {
                JOptionPane.showMessageDialog(vistaVentas, "Debe especificar un cliente.");
                return;
            }
            
            int clienteId = Integer.parseInt(clienteIdText);
            ventaActual.setClienteId(clienteId);
            ventaActual.setDetallesVenta(detallesVenta);
            
            // Guardar la venta (esto también calculará automáticamente todos los totales)
            int ventaId = ventaDAO.insert(ventaActual);
            
            if (ventaId > 0) {
                // Actualizar stock de medicamentos
                actualizarStockMedicamentos();
                
                // Mostrar resumen de la venta
                mostrarResumenVenta(ventaActual);
                
                // Inicializar nueva venta
                inicializarNuevaVenta();
                
                JOptionPane.showMessageDialog(vistaVentas, 
                    "Venta finalizada exitosamente. ID de venta: " + ventaId);
            } else {
                JOptionPane.showMessageDialog(vistaVentas, "Error al guardar la venta.");
            }
            
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(vistaVentas, "ID de cliente debe ser un número válido.");
        } catch (ErrorAccesoDatosExceptions ex) {
            JOptionPane.showMessageDialog(vistaVentas, "Error al guardar venta: " + ex.getMessage());
        }
    }
    
    private void actualizarStockMedicamentos() throws ErrorAccesoDatosExceptions {
        for (DetalleVenta detalle : detallesVenta) {
            Medicamento medicamento = medicamentoDAO.buscarPorId(detalle.getMedicamentoId());
            if (medicamento != null) {
                medicamento.setStock(medicamento.getStock() - detalle.getCantidad());
                medicamentoDAO.update(medicamento);
            }
        }
    }
    
    private void actualizarTablaDetalles() {
        DefaultTableModel modelo = new DefaultTableModel();
        modelo.addColumn("Medicamento ID");
        modelo.addColumn("Cantidad");
        modelo.addColumn("Precio Unit.");
        modelo.addColumn("Subtotal");
        
        try {
            for (DetalleVenta detalle : detallesVenta) {
                Medicamento medicamento = medicamentoDAO.buscarPorId(detalle.getMedicamentoId());
                double precioUnitario = medicamento != null ? medicamento.getPrecio() : 0.0;
                
                modelo.addRow(new Object[]{
                    detalle.getMedicamentoId(),
                    detalle.getCantidad(),
                    String.format("%.2f", precioUnitario),
                    String.format("%.2f", detalle.getSubtotal())
                });
            }
        } catch (ErrorAccesoDatosExceptions ex) {
            JOptionPane.showMessageDialog(vistaVentas, "Error al cargar detalles: " + ex.getMessage());
        }
        
        vistaVentas.tablaDetalles.setModel(modelo);
    }
    
    private void limpiarTablaDetalles() {
        DefaultTableModel modelo = new DefaultTableModel();
        modelo.addColumn("Medicamento ID");
        modelo.addColumn("Cantidad");
        modelo.addColumn("Precio Unit.");
        modelo.addColumn("Subtotal");
        vistaVentas.tablaDetalles.setModel(modelo);
    }
    
    private void actualizarTotalesEnVista() {
        if (ventaActual != null) {
            vistaVentas.lblSubtotal.setText(String.format("%.2f", ventaActual.getSubtotal()));
            vistaVentas.lblImpuestos.setText(String.format("%.2f (%.0f%%)", 
                ventaActual.getImpuestos(), Venta.getIVA() * 100));
            
            if (ventaActual.aplicaDescuento()) {
                vistaVentas.lblDescuento.setText(String.format("%.2f (%.0f%% - Aplicado)", 
                    ventaActual.getDescuento(), ventaActual.getPorcentajeDescuentoAplicado()));
                vistaVentas.lblDescuento.setForeground(java.awt.Color.GREEN);
            } else {
                vistaVentas.lblDescuento.setText(String.format("0.00 (Mín: %.2f)", 
                    Venta.getMontoMinimoDescuento()));
                vistaVentas.lblDescuento.setForeground(java.awt.Color.RED);
            }
            
            vistaVentas.lblTotal.setText(String.format("%.2f", ventaActual.getTotal()));
        } else {
            vistaVentas.lblSubtotal.setText("0.00");
            vistaVentas.lblImpuestos.setText("0.00");
            vistaVentas.lblDescuento.setText("0.00");
            vistaVentas.lblTotal.setText("0.00");
        }
    }
    
    private void mostrarResumenVenta(Venta venta) {
        String resumen = String.format(
            "=== RESUMEN DE VENTA ===\n" +
            "ID Venta: %d\n" +
            "Fecha: %s\n" +
            "Cliente ID: %d\n" +
            "Subtotal: $%.2f\n" +
            "Impuestos (%.0f%%): $%.2f\n" +
            "Descuento: $%.2f\n" +
            "TOTAL: $%.2f\n" +
            (venta.aplicaDescuento() ? "¡Descuento aplicado!" : "Sin descuento"),
            venta.getId(),
            venta.getFecha(),
            venta.getClienteId(),
            venta.getSubtotal(),
            Venta.getIVA() * 100,
            venta.getImpuestos(),
            venta.getDescuento(),
            venta.getTotal()
        );
        
        JOptionPane.showMessageDialog(vistaVentas, resumen, "Venta Completada", 
            JOptionPane.INFORMATION_MESSAGE);
    }
}
   

