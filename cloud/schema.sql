CREATE TABLE IF NOT EXISTS accounts (
    username VARCHAR(32) PRIMARY KEY,
    password_hash VARCHAR(100) NOT NULL
);
CREATE TABLE IF NOT EXISTS expenses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    account_name VARCHAR(32) NOT NULL,
    title VARCHAR(80) NOT NULL,
    category VARCHAR(30) NOT NULL,
    amount DECIMAL(12,2) NOT NULL CHECK (amount > 0),
    spent_on DATE NOT NULL
);
CREATE TABLE IF NOT EXISTS budgets (
    account_name VARCHAR(32) NOT NULL,
    month_key CHAR(7) NOT NULL,
    PRIMARY KEY(account_name, month_key),
    amount DECIMAL(12,2) NOT NULL CHECK (amount > 0)
);
