-- SalesFlow | one-shot installer.  From the Database folder run:
--   mysql -u root -p --default-character-set=utf8mb4 < 00_run_all.sql
-- Set SKIP sample data by deleting the 04 line below.
SOURCE 01_create_database.sql;
SOURCE 02_create_tables.sql;
SOURCE 03_reference_data.sql;
SOURCE 04_sample_data.sql;
SOURCE 05_procedures_and_triggers.sql;
