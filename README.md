# PDD4 – Control de concurrencia en un inventario tipo Supermaxi

Proyecto de la **Tarea 1 – Unidad 4** de *Persistencia de Datos* (Universidad Politécnica Salesiana).

La idea es mostrar con código real cómo se controla la concurrencia cuando varias personas usan el mismo sistema de inventario al mismo tiempo, tomando como referencia la bodega de un supermercado como Supermaxi. Es una simulación académica: no es el sistema real de Corporación Favorita.

Incluye dos casos:

1. **Create de inventario**: registrar productos en el catálogo, agregar proveedores y registrar ingresos de mercadería sin que se pierdan unidades cuando dos bodegueros trabajan a la vez.
2. **CRUD de proveedores**: crear, consultar, actualizar y eliminar proveedores evitando que un administrador pise los cambios de otro.

---

## Tecnologías

| Herramienta | Versión usada |
|---|---|
| Java (OpenJDK) | 24 |
| PostgreSQL | 18 |
| Driver JDBC de PostgreSQL | 42.7.7 |
| IntelliJ IDEA | 2025.3 |
| pgAdmin | 4 |

---

## Estructura del proyecto

```
PDD4/
├── script_bd.sql                  -> crea las tablas en PostgreSQL
├── lib/
│   └── postgresql-42.7.7.jar      -> driver JDBC (se agrega como librería)
└── src/supermaxi/
    ├── Conexion.java                       -> datos de conexión a la base
    ├── Proveedor.java                      -> clase modelo del proveedor
    ├── ConflictoConcurrenciaException.java -> error cuando otro usuario se adelantó
    ├── ProveedorDAO.java                   -> CRUD de proveedores (control optimista)
    ├── InventarioDAO.java                  -> registro de productos e ingresos (bloqueo pesimista)
    └── PruebaConcurrencia.java             -> simula a dos bodegueros al mismo tiempo
```

---

## ¿Qué hace cada parte?

### Base de datos (`script_bd.sql`)

Tiene tres tablas:

- **proveedor**: datos del proveedor. El `ruc` es `UNIQUE` y tiene una columna `version` para el control optimista y `activo` para el borrado lógico.
- **producto**: catálogo de productos. El `codigo_barras` es `UNIQUE` y el `stock` no puede ser negativo.
- **ingreso_inventario**: historial de cada ingreso de mercadería, con el usuario y la fecha.

### `InventarioDAO.java`: bloqueo pesimista

El problema es que dos bodegueros ingresan el mismo producto a la vez. Si los dos leen stock = 100 y cada uno suma por su lado, el resultado queda en 150 o 130 en lugar de 180 (**actualización perdida**).

Así se resuelve en `registrarIngreso()`:

1. Abre una transacción manual (`setAutoCommit(false)`) en nivel **Read Committed**.
2. Bloquea la fila del producto con `SELECT stock ... FOR UPDATE`. Si otro bodeguero ya la tiene, espera.
3. Guarda el movimiento en `ingreso_inventario` y actualiza el stock.
4. Hace `commit()`, que libera el bloqueo. Si algo falla, hace `rollback()` y no queda nada a medias.

`registrarProducto()` se apoya en el `UNIQUE` del código de barras: si dos personas registran el mismo producto a la vez, PostgreSQL rechaza al segundo (código de error `23505`) y el sistema muestra un mensaje claro.

### `ProveedorDAO.java`: control optimista

El problema es que dos administradores abren la ficha del mismo proveedor. Uno cambia el teléfono y guarda; el otro, que tenía la pantalla abierta desde antes, cambia el correo y al guardar regresa el teléfono al valor viejo.

Así se resuelve:

- **crear**: `INSERT` con validación de RUC duplicado.
- **buscarPorId / listar**: devuelven solo proveedores activos.
- **actualizar**: solo guarda si nadie cambió la versión:
  ```sql
  UPDATE proveedor SET ..., version = version + 1
  WHERE id = ? AND version = ?
  ```
  Si no se modificó ninguna fila, lanza `ConflictoConcurrenciaException` y pide recargar los datos.
- **eliminar**: borrado lógico (`activo = FALSE`) con la misma verificación de versión, para no perder el historial de productos e ingresos.

Aquí no se bloquea la fila porque una persona puede dejar un formulario abierto varios minutos y bloquearía a todos los demás.

### `PruebaConcurrencia.java`

1. Crea un proveedor de prueba y un producto ("Leche entera 1L").
2. Lanza **dos hilos al mismo tiempo**: `bodeguero_carlos` ingresa 50 unidades y `bodeguera_maria` ingresa 30.
3. Muestra el stock final. Gracias al bloqueo siempre da **80**.

---

## Pasos para ejecutarlo

### 1. Clonar el repositorio

```bash
git clone https://github.com/itsneicer69/PDD4.git
```

Ábrelo en IntelliJ IDEA con **File → Open**.

### 2. Crear la base de datos

En pgAdmin:

1. Clic derecho en **Databases → Create → Database…**, con el nombre `supermaxi_inventario`.
2. Selecciona esa base y abre **Tools → Query Tool**. Arriba debe decir `supermaxi_inventario/postgres@...`.
3. Pega el contenido de `script_bd.sql` y ejecútalo con **F5**.
4. Comprueba que en **Schemas → public → Tables** aparezcan las 3 tablas.

### 3. Agregar el driver JDBC

En IntelliJ: **File → Project Structure → Libraries → + → From Maven…** y escribe la coordenada **con versión**:

```
org.postgresql:postgresql:42.7.7
```

Otra opción es descargar el `.jar` desde [jdbc.postgresql.org](https://jdbc.postgresql.org/download/), copiarlo en `lib/` y darle clic derecho → **Add as Library…**

### 4. Configurar la contraseña

En `Conexion.java` cambia la clave por la de tu usuario `postgres`:

```java
private static final String CLAVE = "tu_contraseña";
```

### 5. Ejecutar

Abre `PruebaConcurrencia.java` y dale **Run**. La salida esperada es esta (el orden de los bodegueros puede cambiar):

```
bodeguero_carlos ingresó 50 -> stock: 50
bodeguera_maria ingresó 30 -> stock: 80
Stock final: 80
```

### 6. Volver a probar desde cero

Si lo ejecutas otra vez, saldrá *"Ya existe un proveedor con el RUC…"*. Eso es el `UNIQUE` funcionando. Para limpiar las tablas, ejecuta esto en pgAdmin:

```sql
TRUNCATE ingreso_inventario, producto, proveedor RESTART IDENTITY;
```

---

## Errores comunes

| Error | Causa | Solución |
|---|---|---|
| `No suitable driver found for jdbc:postgresql://...` | Falta el driver JDBC | Paso 3 |
| `password authentication failed for user "postgres"` | Contraseña incorrecta en `Conexion.java` | Paso 4 |
| `database "supermaxi_inventario" does not exist` | No se creó la base | Paso 2 |
| `relation "proveedor" does not exist` | El script se ejecutó en otra base | Repetir el paso 2 en `supermaxi_inventario` |
| `Ya existe un proveedor con el RUC...` | Ya se ejecutó antes | Paso 6 |

---

## Autor

[Nombres y apellidos] – Persistencia de Datos, Universidad Politécnica Salesiana.
