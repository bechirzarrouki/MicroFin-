#!/bin/sh
set -eu
for db in kyc_db wallet_db loan_db; do
  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres -c "CREATE DATABASE $db"
done
