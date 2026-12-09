CREATE DATABASE IF NOT EXISTS bibliotheque_novatech
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE bibliotheque_novatech;

CREATE TABLE IF NOT EXISTS livre (
  id BIGINT NOT NULL AUTO_INCREMENT,
  titre VARCHAR(100) NOT NULL,
  auteur VARCHAR(60) NOT NULL,
  annee_publication INT NOT NULL,
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
