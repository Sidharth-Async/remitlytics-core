ALTER TABLE tenants ADD COLUMN IF NOT EXISTS webhook_url VARCHAR(255);
ALTER TABLE webhook_delivery_logs ADD COLUMN IF NOT EXISTS last_error_message TEXT;
