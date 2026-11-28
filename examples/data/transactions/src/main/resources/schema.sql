CREATE TABLE wallet (
    athlete VARCHAR(80) PRIMARY KEY,
    balance DECIMAL(8, 2) NOT NULL
);

CREATE TABLE membership (
    athlete VARCHAR(80) PRIMARY KEY,
    months  INT NOT NULL
);
