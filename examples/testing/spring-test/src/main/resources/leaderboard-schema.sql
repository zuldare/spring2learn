CREATE TABLE result (
    id      BIGINT AUTO_INCREMENT PRIMARY KEY,
    athlete VARCHAR(80) NOT NULL,
    wod     VARCHAR(40) NOT NULL,
    seconds INT NOT NULL
);
