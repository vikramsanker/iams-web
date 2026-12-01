-- Creates the IAMS database and its login in the local SQL Server container. Safe to run again.
IF DB_ID('IAMS') IS NULL CREATE DATABASE IAMS;
GO
IF SUSER_ID('iams_app') IS NULL CREATE LOGIN iams_app WITH PASSWORD = '$(APP_PASSWORD)', CHECK_POLICY = OFF;
GO
USE IAMS;
IF USER_ID('iams_app') IS NULL CREATE USER iams_app FOR LOGIN iams_app;
ALTER ROLE db_ddladmin  ADD MEMBER iams_app;
ALTER ROLE db_datareader ADD MEMBER iams_app;
ALTER ROLE db_datawriter ADD MEMBER iams_app;
GO
PRINT 'IAMS database and iams_app login are ready.';
