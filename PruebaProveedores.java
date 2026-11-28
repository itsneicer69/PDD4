package supermaxi;

// Prueba del CRUD de proveedores y del control optimista con dos administradores
public class PruebaProveedores {

    public static void main(String[] args) throws Exception {
        ProveedorDAO dao = new ProveedorDAO();

        // CREATE
        Proveedor nuevo = new Proveedor("1799999998001", "Distribuidora Andina Cía. Ltda.",
                                        "022876543", "pedidos@andina.ec");
        dao.crear(nuevo);
        System.out.println("CREATE  -> " + nuevo);

        // READ
        System.out.println("READ    -> proveedores activos: " + dao.listar().size());

        // los dos administradores abren la misma ficha (versión 0)
        Proveedor fichaAna = dao.buscarPorId(nuevo.getId());
        Proveedor fichaLuis = dao.buscarPorId(nuevo.getId());

        // UPDATE: Ana guarda primero
        fichaAna.setTelefono("022999111");
        dao.actualizar(fichaAna);
        System.out.println("UPDATE  -> Ana cambió el teléfono a " + fichaAna.getTelefono()
                + " (v" + fichaAna.getVersion() + ")");

        // Luis intenta guardar con la versión vieja
        fichaLuis.setCorreo("ventas@andina.ec");
        try {
            dao.actualizar(fichaLuis);
        } catch (ConflictoConcurrenciaException e) {
            System.out.println("CONFLICTO -> Luis: " + e.getMessage());
        }

        // Luis recarga la ficha y ahora sí guarda, sin perder el cambio de Ana
        fichaLuis = dao.buscarPorId(nuevo.getId());
        fichaLuis.setCorreo("ventas@andina.ec");
        dao.actualizar(fichaLuis);
        System.out.println("UPDATE  -> Luis recargó y guardó: tel " + fichaLuis.getTelefono()
                + ", correo " + fichaLuis.getCorreo() + " (v" + fichaLuis.getVersion() + ")");

        // CREATE con RUC repetido
        try {
            dao.crear(new Proveedor("1799999998001", "Copia de prueba", null, null));
        } catch (IllegalStateException e) {
            System.out.println("DUPLICADO -> " + e.getMessage());
        }

        // DELETE lógico
        dao.eliminar(fichaLuis.getId(), fichaLuis.getVersion());
        System.out.println("DELETE  -> proveedor desactivado. Activos ahora: " + dao.listar().size());
    }
}
