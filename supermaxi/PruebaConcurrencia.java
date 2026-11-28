package supermaxi;

import java.math.BigDecimal;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

// Simula a dos bodegueros registrando ingresos del mismo producto al mismo tiempo
public class PruebaConcurrencia {

    public static void main(String[] args) throws Exception {
        ProveedorDAO proveedores = new ProveedorDAO();
        InventarioDAO inventario = new InventarioDAO();

        Proveedor proveedor = new Proveedor("1799999999001", "Lácteos del Valle S.A.",
                                          "022345678", "ventas@lacteosvalle.ec");
        int proveedorId = proveedores.crear(proveedor);
        int productoId = inventario.registrarProducto("7861001234567",
                "Leche entera 1L", new BigDecimal("1.05"), proveedorId);

        ExecutorService bodega = Executors.newFixedThreadPool(2);
        bodega.submit(() -> ingresar(inventario, productoId, 50, "bodeguero_carlos"));
        bodega.submit(() -> ingresar(inventario, productoId, 30, "bodeguera_maria"));
        bodega.shutdown();
        bodega.awaitTermination(10, TimeUnit.SECONDS);

        // con el bloqueo el resultado siempre es 80; sin él podría quedar en 50 o en 30
        System.out.println("Stock final: " + inventario.consultarStock(productoId));
    }

    private static void ingresar(InventarioDAO inv, int productoId, int cant, String usuario) {
        try {
            int stock = inv.registrarIngreso(productoId, cant, usuario);
            System.out.println(usuario + " ingresó " + cant + " -> stock: " + stock);
        } catch (Exception e) {
            System.out.println(usuario + " no pudo registrar: " + e.getMessage());
        }
    }
}
