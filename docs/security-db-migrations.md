# PostgreSQL security migration

Validated December 31, 2026 in isolated local databases.

- Flyway V1 creates the legacy schema; V2 adds clinics, staff accounts, roles and ownership constraints.
- Migrations are opt-in via PETSAAS_MIGRATIONS_ENABLED=true. Hibernate validates the schema.
- V2 refuses populated legacy databases until explicit ownership mapping is provided. The original database remains untouched.
- StaffProvisioningCli provisions sandbox accounts using encoded passwords and transactional inserts. No default passwords or credentials are committed.
- Fresh database and empty legacy upgrade verified on PostgreSQL.
- Two fictional clinics demonstrated isolated access and role permissions.
- Live HTTP: anonymous access 401, foreign customer 404, forbidden clinical access and direct error route 403.
- All 81 automated backend tests passed.

Production migration, account administration and secure React login remain future work.
