-- Run against the Azure SQL banking database before the first deployment.
-- The application uses Hibernate ddl-auto=validate in Azure and never mutates production schema.

CREATE TABLE dbo.app_users (
    id BIGINT IDENTITY(1,1) PRIMARY KEY,
    full_name NVARCHAR(120) NOT NULL,
    email NVARCHAR(190) NOT NULL,
    password_hash NVARCHAR(100) NOT NULL,
    enabled BIT NOT NULL,
    created_at DATETIME2 NOT NULL,
    CONSTRAINT uq_app_users_email UNIQUE (email)
);

CREATE TABLE dbo.user_roles (
    user_id BIGINT NOT NULL,
    role_name NVARCHAR(50) NOT NULL,
    CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES dbo.app_users(id),
    CONSTRAINT pk_user_roles PRIMARY KEY (user_id, role_name)
);

CREATE TABLE dbo.accounts (
    id BIGINT IDENTITY(1,1) PRIMARY KEY,
    account_number NVARCHAR(20) NOT NULL,
    account_name NVARCHAR(100) NOT NULL,
    currency NVARCHAR(3) NOT NULL,
    balance DECIMAL(19,2) NOT NULL,
    status NVARCHAR(20) NOT NULL,
    owner_id BIGINT NOT NULL,
    created_at DATETIME2 NOT NULL,
    version BIGINT NULL,
    CONSTRAINT uq_accounts_account_number UNIQUE (account_number),
    CONSTRAINT fk_accounts_owner FOREIGN KEY (owner_id) REFERENCES dbo.app_users(id),
    CONSTRAINT ck_accounts_balance CHECK (balance >= 0)
);

CREATE TABLE dbo.bank_transactions (
    id UNIQUEIDENTIFIER PRIMARY KEY,
    reference NVARCHAR(80) NOT NULL,
    transfer_group_id NVARCHAR(100) NOT NULL,
    type NVARCHAR(30) NOT NULL,
    amount DECIMAL(19,2) NOT NULL,
    balance_after DECIMAL(19,2) NOT NULL,
    currency NVARCHAR(3) NOT NULL,
    description NVARCHAR(200) NOT NULL,
    account_id BIGINT NOT NULL,
    created_at DATETIME2 NOT NULL,
    CONSTRAINT uq_transactions_reference UNIQUE (reference),
    CONSTRAINT fk_transactions_account FOREIGN KEY (account_id) REFERENCES dbo.accounts(id)
);

CREATE TABLE dbo.audit_events (
    id UNIQUEIDENTIFIER PRIMARY KEY,
    actor_email NVARCHAR(190) NOT NULL,
    action NVARCHAR(80) NOT NULL,
    resource_type NVARCHAR(80) NOT NULL,
    resource_id NVARCHAR(100) NULL,
    outcome NVARCHAR(30) NOT NULL,
    details NVARCHAR(500) NULL,
    created_at DATETIME2 NOT NULL
);

CREATE INDEX ix_accounts_owner_id ON dbo.accounts(owner_id);
CREATE INDEX ix_transactions_account_created ON dbo.bank_transactions(account_id, created_at DESC);
CREATE INDEX ix_audit_actor_created ON dbo.audit_events(actor_email, created_at DESC);
