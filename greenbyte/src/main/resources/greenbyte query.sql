-- Selecciona la base de GreenByte en tu cliente MySQL antes de ejecutar este archivo.
-- Si trabajas en local y la base todavia no existe, puedes crearla con:
-- CREATE DATABASE IF NOT EXISTS greenbyte CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
-- USE greenbyte;

CREATE TABLE IF NOT EXISTS `user` (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(255) NOT NULL,
    telefono VARCHAR(255) NOT NULL,
    acceso VARCHAR(1) NOT NULL DEFAULT 'U',
    correo VARCHAR(255) NOT NULL,
    clave VARCHAR(255) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT UKcfni1glonbptcoriulia0886e UNIQUE (correo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS Categoria (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(50) NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS Producto (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(255) NOT NULL,
    descripcion VARCHAR(1000) NOT NULL,
    precio DECIMAL(10,2) NOT NULL,
    imagen VARCHAR(1000),
    stock INT NOT NULL,
    idCategoria BIGINT NOT NULL,
    PRIMARY KEY (id),
    CHECK (stock >= 0),
    CONSTRAINT FKclu8sffkue5l900b02xrnulk9 FOREIGN KEY (idCategoria) REFERENCES Categoria (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS Campania (
    id BIGINT NOT NULL AUTO_INCREMENT,
    titulo VARCHAR(80) NOT NULL,
    mensaje VARCHAR(240) NOT NULL,
    inicio DATE NOT NULL,
    fin DATE NOT NULL,
    activa BIT(1) NOT NULL DEFAULT b'1',
    categoria_id BIGINT,
    PRIMARY KEY (id),
    CONSTRAINT FKp0os03ubxa68g9wd7oh1l7fna FOREIGN KEY (categoria_id) REFERENCES Categoria (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS FichaPlanta (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(80) NOT NULL,
    tipo VARCHAR(50) NOT NULL,
    descripcion VARCHAR(240) NOT NULL,
    luz VARCHAR(120) NOT NULL,
    riego VARCHAR(160) NOT NULL,
    notas VARCHAR(240) NOT NULL,
    activa BIT(1) NOT NULL DEFAULT b'1',
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS Venta (
    id BIGINT NOT NULL AUTO_INCREMENT,
    cliente_id BIGINT NOT NULL,
    codigoCompra VARCHAR(36) NOT NULL,
    fecha DATETIME(6) NOT NULL,
    total DECIMAL(18,2) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT UKa8mey7rbh18y5aetln8q88r03 UNIQUE (codigoCompra),
    CONSTRAINT FK32jxigsqtlakv14nb87olwd99 FOREIGN KEY (cliente_id) REFERENCES `user` (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS DetalleVenta (
    id BIGINT NOT NULL AUTO_INCREMENT,
    venta_id BIGINT NOT NULL,
    -- El detalle conserva los datos del producto aunque se retire del catalogo.
    productoId BIGINT NOT NULL,
    nombreProducto VARCHAR(255) NOT NULL,
    cantidad INT NOT NULL,
    precioUnitario DECIMAL(10,2) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT FK38byf05tgmqxo303i2ajaja6 FOREIGN KEY (venta_id) REFERENCES Venta (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
