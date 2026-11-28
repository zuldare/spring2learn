CREATE TABLE athlete (
    id       BIGINT AUTO_INCREMENT PRIMARY KEY,
    name     VARCHAR(80) NOT NULL UNIQUE,
    division VARCHAR(10) NOT NULL
);

CREATE TABLE wod_result (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    athlete_id BIGINT NOT NULL REFERENCES athlete (id),
    wod        VARCHAR(40) NOT NULL,
    seconds    INT NOT NULL
);
