IF DB_ID('lavanderia') IS NULL
    CREATE DATABASE lavanderia;
GO

USE lavanderia;
GO

IF OBJECT_ID('usuario', 'U') IS NULL
CREATE TABLE usuario (
                         id_usuario INT IDENTITY(1,1) PRIMARY KEY,
                         username   VARCHAR(50)  NOT NULL UNIQUE,
                         password   VARCHAR(100) NOT NULL,
                         rol        VARCHAR(20)  NOT NULL
);
GO