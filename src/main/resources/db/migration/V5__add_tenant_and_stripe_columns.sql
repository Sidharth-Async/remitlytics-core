ALTER TABLE webhook_delivery_logs ADD COLUMN IF NOT EXISTS tenant_id UUID;
ALTER TABLE organizations ADD COLUMN IF NOT EXISTS stripe_account_id VARCHAR(255);
