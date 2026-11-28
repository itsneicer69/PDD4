package supermaxi;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class Conexion {

    private static final String URL = "jdbc:postgresql://localhost:5432/supermaxi_inventario";
    private static final String USUARIO = "postgres";
    private static final String CLAVE = "123456"; // cambiar por la clave de su PostgreSQL

    public static Connection obtener() throws SQLException {
        return DriverManager.getConnection(URL, USUARIO, CLAVE);
    }
}
