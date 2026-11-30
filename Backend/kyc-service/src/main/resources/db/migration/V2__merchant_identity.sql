CREATE UNIQUE INDEX uq_merchant_keycloak_user_id ON merchant (keycloak_user_id)
WHERE keycloak_user_id IS NOT NULL;
