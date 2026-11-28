package supermaxi;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ProveedorDAO {

    // código que devuelve PostgreSQL cuando se viola una restricción UNIQUE
    private static final String RUC_DUPLICADO = "23505";

    // CREATE
    public int crear(Proveedor p) throws SQLException {
        String sql = "INSERT INTO proveedor (ruc, razon_social, telefono, correo) "
                   + "VALUES (?, ?, ?, ?) RETURNING id";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, p.getRuc());
            ps.setString(2, p.getRazonSocial());
            ps.setString(3, p.getTelefono());
            ps.setString(4, p.getCorreo());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                p.setId(rs.getInt(1));
                return p.getId();
            }
        } catch (SQLException e) {
            // si dos personas registran el mismo RUC a la vez, la BD deja pasar solo a una
            if (RUC_DUPLICADO.equals(e.getSQLState())) {
                throw new IllegalStateException(
                        "Ya existe un proveedor con el RUC " + p.getRuc());
            }
            throw e;
        }
    }

    // READ
    public Proveedor buscarPorId(int id) throws SQLException {
        String sql = "SELECT * FROM proveedor WHERE id = ? AND activo = TRUE";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapear(rs) : null;
            }
        }
    }

    public List<Proveedor> listar() throws SQLException {
        List<Proveedor> lista = new ArrayList<>();
        String sql = "SELECT * FROM proveedor WHERE activo = TRUE ORDER BY razon_social";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(mapear(rs));
            }
        }
        return lista;
    }

    // UPDATE con control optimista: solo guarda si nadie cambió la versión
    public void actualizar(Proveedor p) throws SQLException {
        String sql = "UPDATE proveedor SET razon_social = ?, telefono = ?, correo = ?, "
                   + "version = version + 1 WHERE id = ? AND version = ?";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, p.getRazonSocial());
            ps.setString(2, p.getTelefono());
            ps.setString(3, p.getCorreo());
            ps.setInt(4, p.getId());
            ps.setInt(5, p.getVersion());

            if (ps.executeUpdate() == 0) {
                throw new ConflictoConcurrenciaException(
                    "Otro usuario modificó este proveedor mientras usted lo editaba. "
                    + "Recargue los datos e intente de nuevo.");
            }
            p.setVersion(p.getVersion() + 1);
        }
    }

    // DELETE lógico: el proveedor tiene productos e ingresos, no conviene borrarlo de verdad
    public void eliminar(int id, int version) throws SQLException {
        String sql = "UPDATE proveedor SET activo = FALSE, version = version + 1 "
                   + "WHERE id = ? AND version = ?";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.setInt(2, version);
            if (ps.executeUpdate() == 0) {
                throw new ConflictoConcurrenciaException(
                    "El proveedor fue modificado o eliminado por otro usuario.");
            }
        }
    }

    private Proveedor mapear(ResultSet rs) throws SQLException {
        Proveedor p = new Proveedor();
        p.setId(rs.getInt("id"));
        p.setRuc(rs.getString("ruc"));
        p.setRazonSocial(rs.getString("razon_social"));
        p.setTelefono(rs.getString("telefono"));
        p.setCorreo(rs.getString("correo"));
        p.setVersion(rs.getInt("version"));
        return p;
    }
}
