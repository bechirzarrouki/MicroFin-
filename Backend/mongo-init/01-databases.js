for (const name of ['scoring_db', 'fraud_db', 'notification_db']) {
  db.getSiblingDB(name).createCollection('_bootstrap');
}
