-- Base de datos del módulo de inventario (PostgreSQL)
CREATE TABLE proveedor (
    id            SERIAL PRIMARY KEY,
    ruc           VARCHAR(13)  NOT NULL UNIQUE,
    razon_social  VARCHAR(120) NOT NULL,
    telefono      VARCHAR(15),
    correo        VARCHAR(100),
    activo        BOOLEAN NOT NULL DEFAULT TRUE,
    version       INT     NOT NULL DEFAULT 0
);

CREATE TABLE producto (
    id             SERIAL PRIMARY KEY,
    codigo_barras  VARCHAR(20)   NOT NULL UNIQUE,
    nombre         VARCHAR(120)  NOT NULL,
    precio         NUMERIC(10,2) NOT NULL CHECK (precio > 0),
    stock          INT NOT NULL DEFAULT 0 CHECK (stock >= 0),
    proveedor_id   INT NOT NULL REFERENCES proveedor(id)
);

CREATE TABLE ingreso_inventario (
    id           SERIAL PRIMARY KEY,
    producto_id  INT NOT NULL REFERENCES producto(id),
    cantidad     INT NOT NULL CHECK (cantidad > 0),
    usuario      VARCHAR(50) NOT NULL,
    fecha        TIMESTAMP NOT NULL DEFAULT NOW()
);
