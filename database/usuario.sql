CREATE LOGIN lavanderia_user WITH PASSWORD = 'Lavanderia123*', CHECK_POLICY = OFF;
GO
USE lavanderia;
GO
CREATE USER lavanderia_user FOR LOGIN lavanderia_user;
ALTER ROLE db_owner ADD MEMBER lavanderia_user;
GO