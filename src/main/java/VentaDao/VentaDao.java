
public class VentaDao {
    @Override
    public Venta buscarVentaPorId(int id) throws ErrorAccesoDatosExceptions {
        String sql = "SELECT * FROM venta WHERE id=?";
        try {
            con = Conexion.getConnection();
            ps = con.prepareStatement(sql);
            ps.setInt(1, id);
            rs = ps.executeQuery();
            if (rs.next()) {
                Venta venta = new Venta(
                        rs.getInt("id"),
                        rs.getString("fecha"),
                        rs.getInt("cliente_id")
                );
                
                // Cargar detalles de venta usando tu método existente
                List<DetalleVenta> detalles = detalleVentaDAO.listaDetallesDeVenta(id);
                venta.setDetallesVenta(detalles);
                
                return venta;
            }
        } catch (SQLException e) {
            throw new ErrorAccesoDatosExceptions("[ALERT]: Hubo un error al buscar datos de venta.", e);
        }
        return null;
    }
    
    @Override
    public List<Venta> listaDeVentas() throws ErrorAccesoDatosExceptions {
        List<Venta> listaV = new ArrayList<>();
        String sql = "SELECT * FROM venta ORDER BY fecha DESC";
        try {
            con = Conexion.getConnection();
            ps = con.prepareStatement(sql);
            rs = ps.executeQuery();
            while (rs.next()) {
                Venta venta = new Venta(
                        rs.getInt("id"),
                        rs.getString("fecha"),
                        rs.getInt("cliente_id")
                );
                
                // Cargar detalles para cada venta
                List<DetalleVenta> detalles = detalleVentaDAO.listaDetallesDeVenta(venta.getId());
                venta.setDetallesVenta(detalles);
                
                listaV.add(venta);
            }
        } catch (SQLException e) {
            throw new ErrorAccesoDatosExceptions("[ALERT]: Hubo un error al buscar lista de ventas.", e);
        }
        return listaV;
    }
    
    // Método para obtener ventas por rango de fechas
    public List<Venta> buscarVentasPorFecha(String fechaInicio, String fechaFin) throws ErrorAccesoDatosExceptions {
        List<Venta> listaV = new ArrayList<>();
        String sql = "SELECT * FROM venta WHERE fecha BETWEEN ? AND ? ORDER BY fecha DESC";
        try {
            con = Conexion.getConnection();
            ps = con.prepareStatement(sql);
            ps.setString(1, fechaInicio);
            ps.setString(2, fechaFin);
            rs = ps.executeQuery();
            while (rs.next()) {
                Venta venta = new Venta(
                        rs.getInt("id"),
                        rs.getString("fecha"),
                        rs.getInt("cliente_id")
                );
                
                List<DetalleVenta> detalles = detalleVentaDAO.listaDetallesDeVenta(venta.getId());
                venta.setDetallesVenta(detalles);
                
                listaV.add(venta);
            }
        } catch (SQLException e) {
            throw new ErrorAccesoDatosExceptions("[ALERT]: Hubo un error al buscar ventas por fecha.", e);
        }
        return listaV;
    }
}package com.mycompany.proyectfinal.modelo.dao;

import com.mycompany.proyectfinal.modelo.conexionDB.Conexion;
import com.mycompany.proyectfinal.modelo.Venta;
import com.mycompany.proyectfinal.modelo.DetalleVenta;
import com.mycompany.proyectfinal.modelo.excepciones.ErrorAccesoDatosExceptions;
import java.sql.*;
import java.util.*;
import com.mycompany.proyectfinal.modelo.interfaces.IVenta;

public class VentaDAO implements IVenta {
    private Connection con;
    private PreparedStatement ps;
    private ResultSet rs;
    private DetalleVentaDAO detalleVentaDAO;
    
    public VentaDAO() {
        this.detalleVentaDAO = new DetalleVentaDAO();
    }
    
    @Override
    public int insert(Venta v) throws ErrorAccesoDatosExceptions {
        String sql = "INSERT INTO venta(fecha, cliente_id, subtotal, impuestos, descuento, total) VALUES(?,?,?,?,?,?)";
        try {
            con = Conexion.getConnection();
            con.setAutoCommit(false); // Iniciar transacción
            
            ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, v.getFecha());
            ps.setInt(2, v.getClienteId());
            ps.setDouble(3, v.getSubtotal());
            ps.setDouble(4, v.getImpuestos());
            ps.setDouble(5, v.getDescuento());
            ps.setDouble(6, v.getTotal());
            ps.executeUpdate();
            
            rs = ps.getGeneratedKeys();
            int ventaId = -1;
            if (rs.next()) {
                ventaId = rs.getInt(1);
                v.setId(ventaId);
                
                // Insertar detalles de venta
                for (DetalleVenta detalle : v.getDetallesVenta()) {
                    detalle.setVentaId(ventaId);
                    detalleVentaDAO.insert(detalle);
                }
            }
            
            con.commit(); // Confirmar transacción
            return ventaId;
            
        } catch (SQLException e) {
            try {
                if (con != null) {
                    con.rollback(); // Revertir cambios en caso de error
                }
            } catch (SQLException rollbackEx) {
                rollbackEx.printStackTrace();
            }
            throw new ErrorAccesoDatosExceptions("[ALERT]: Hubo un error al insertar datos de venta.", e);
        } finally {
            try {
                if (con != null) {
                    con.setAutoCommit(true); // Restaurar auto-commit
                }
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
        }
    }
    
    // Método para insertar venta básica (mantiene compatibilidad con tu código original)
    public int insertBasico(Venta v) throws ErrorAccesoDatosExceptions {
        String sql = "INSERT INTO venta(fecha, cliente_id) VALUES(?,?)";
        try {
            con = Conexion.getConnection();
            ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, v.getFecha());
            ps.setInt(2, v.getClienteId());
            ps.executeUpdate();
            
            rs = ps.getGeneratedKeys();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new ErrorAccesoDatosExceptions("[ALERT]: Hubo un error al insertar datos de venta.", e);
        }
        return -1;
    }
    
    // Método para actualizar solo los totales
    public boolean actualizarTotales(Venta v) throws ErrorAccesoDatosExceptions {
        String sql = "UPDATE venta SET subtotal=?, impuestos=?, descuento=?, total=? WHERE id=?";
        try {
            con = Conexion.getConnection();
            ps = con.prepareStatement(sql);
            ps.setDouble(1, v.getSubtotal());
            ps.setDouble(2, v.getImpuestos());
            ps.setDouble(3, v.getDescuento());
            ps.setDouble(4, v.getTotal());
            ps.setInt(5, v.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new ErrorAccesoDatosExceptions("[ALERT]: Hubo un error al actualizar totales de venta.", e);
        }
    }
    
    @Override
    public Venta buscarVentaPorId(int id) throws ErrorAccesoDatosExceptions {
        String sql = "SELECT * FROM venta WHERE id=?";
        try {
            con = Conexion.getConnection();
            ps = con.prepareStatement(sql);
            ps.setInt(1, id);
            rs = ps.executeQuery();
            if (rs.next()) {
                Venta venta = new Venta(
                        rs.getInt("id"),
                        rs.getString("fecha"),
                        rs.getInt("cliente_id")
                );
                
                // Cargar detalles de venta
                List<DetalleVenta> detalles = detalleVentaDAO.buscarPorVentaId(id);
                venta.setDetallesVenta(detalles);
                
                return venta;
            }
        } catch (SQLException e) {
            throw new ErrorAccesoDatosExceptions("[ALERT]: Hubo un error al buscar datos de venta.", e);
        }
        return null;
    }
    
    // Método para buscar venta completa con todos los datos calculados
    public Venta buscarVentaCompleta(int id) throws ErrorAccesoDatosExceptions {
        String sql = "SELECT * FROM venta WHERE id=?";
        try {
            con = Conexion.getConnection();
            ps = con.prepareStatement(sql);
            ps.setInt(1, id);
            rs = ps.executeQuery();
            if (rs.next()) {
                Venta venta = new Venta(
                        rs.getInt("id"),
                        rs.getString("fecha"),
                        rs.getInt("cliente_id")
                );
                
                // Cargar detalles de venta
                List<DetalleVenta> detalles = detalleVentaDAO.buscarPorVentaId(id);
                venta.setDetallesVenta(detalles);
                
                return venta;
            }
        } catch (SQLException e) {
            throw new ErrorAccesoDatosExceptions("[ALERT]: Hubo un error al buscar datos completos de venta.", e);
        }
        return null;
    }
    
    @Override
    public List<Venta> listaDeVentas() throws ErrorAccesoDatosExceptions {
        List<Venta> listaV = new ArrayList<>();
        String sql = "SELECT * FROM venta ORDER BY fecha DESC";
        try {
            con = Conexion.getConnection();
            ps = con.prepareStatement(sql);
            rs = ps.executeQuery();
            while (rs.next()) {
                Venta venta = new Venta(
                        rs.getInt("id"),
                        rs.getString("fecha"),
                        rs.getInt("cliente_id")
                );
                
                // Cargar detalles para cada venta
                List<DetalleVenta> detalles = detalleVentaDAO.buscarPorVentaId(venta.getId());
                venta.setDetallesVenta(detalles);
                
                listaV.add(venta);
            }
        } catch (SQLException e) {
            throw new ErrorAccesoDatosExceptions("[ALERT]: Hubo un error al buscar lista de ventas.", e);
        }
        return listaV;
    }
    
    // Método para obtener ventas por rango de fechas
    public List<Venta> buscarVentasPorFecha(String fechaInicio, String fechaFin) throws ErrorAccesoDatosExceptions {
        List<Venta> listaV = new ArrayList<>();
        String sql = "SELECT * FROM venta WHERE fecha BETWEEN ? AND ? ORDER BY fecha DESC";
        try {
            con = Conexion.getConnection();
            ps = con.prepareStatement(sql);
            ps.setString(1, fechaInicio);
            ps.setString(2, fechaFin);
            rs = ps.executeQuery();
            while (rs.next()) {
                Venta venta = new Venta(
                        rs.getInt("id"),
                        rs.getString("fecha"),
                        rs.getInt("cliente_id")
                );
                
                List<DetalleVenta> detalles = detalleVentaDAO.buscarPorVentaId(venta.getId());
                venta.setDetallesVenta(detalles);
                
                listaV.add(venta);
            }
        } catch (SQLException e) {
            throw new ErrorAccesoDatosExceptions("[ALERT]: Hubo un error al buscar ventas por fecha.", e);
        }
        return listaV;
    }
}
    

