package supermaxi;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class InventarioDAO {

    // CREATE de un producto nuevo en el catálogo
    public int registrarProducto(String codigoBarras, String nombre,
                                 BigDecimal precio, int proveedorId) throws SQLException {
        String sql = "INSERT INTO producto (codigo_barras, nombre, precio, proveedor_id) "
                   + "VALUES (?, ?, ?, ?) RETURNING id";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, codigoBarras);
            ps.setString(2, nombre);
            ps.setBigDecimal(3, precio);
            ps.setInt(4, proveedorId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {
                throw new IllegalStateException("El código de barras " + codigoBarras
                        + " ya está registrado en el catálogo");
            }
            throw e;
        }
    }

    // CREATE de un ingreso: guarda el movimiento y suma al stock en una sola transacción
    public int registrarIngreso(int productoId, int cantidad, String usuario)
            throws SQLException {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor a cero");
        }

        try (Connection con = Conexion.obtener()) {
            con.setAutoCommit(false);
            con.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);

            try {
                int stockActual;
                // FOR UPDATE bloquea la fila: si otro bodeguero está ingresando
                // el mismo producto, esta consulta espera a que él termine
                String bloqueo = "SELECT stock FROM producto WHERE id = ? FOR UPDATE";
                try (PreparedStatement ps = con.prepareStatement(bloqueo)) {
                    ps.setInt(1, productoId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalArgumentException(
                                    "No existe el producto " + productoId);
                        }
                        stockActual = rs.getInt("stock");
                    }
                }

                String movimiento = "INSERT INTO ingreso_inventario "
                                  + "(producto_id, cantidad, usuario) VALUES (?, ?, ?)";
                try (PreparedStatement ps = con.prepareStatement(movimiento)) {
                    ps.setInt(1, productoId);
                    ps.setInt(2, cantidad);
                    ps.setString(3, usuario);
                    ps.executeUpdate();
                }

                int nuevoStock = stockActual + cantidad;
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE producto SET stock = ? WHERE id = ?")) {
                    ps.setInt(1, nuevoStock);
                    ps.setInt(2, productoId);
                    ps.executeUpdate();
                }

                con.commit();   // recién aquí se libera el bloqueo
                return nuevoStock;

            } catch (SQLException | RuntimeException e) {
                con.rollback(); // si algo falla no queda ni el ingreso ni el stock a medias
                throw e;
            }
        }
    }

    public int consultarStock(int productoId) throws SQLException {
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT stock FROM producto WHERE id = ?")) {
            ps.setInt(1, productoId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }
}
