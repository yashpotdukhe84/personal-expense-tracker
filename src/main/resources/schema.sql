CREATE TABLE IF NOT EXISTS expenses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(80) NOT NULL,
    category VARCHAR(30) NOT NULL,
    amount DECIMAL(12,2) NOT NULL CHECK (amount > 0),
    spent_on DATE NOT NULL
);
CREATE TABLE IF NOT EXISTS budgets (
    month_key CHAR(7) PRIMARY KEY,
    amount DECIMAL(12,2) NOT NULL CHECK (amount > 0)
);
