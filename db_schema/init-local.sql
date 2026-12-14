-- Inferred schema for local MySQL 8. Import into an empty local database.
CREATE DATABASE IF NOT EXISTS train_control CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE train_control;

CREATE TABLE IF NOT EXISTS `tb_user` (
  id INT NOT NULL AUTO_INCREMENT,
  user_name VARCHAR(191) NOT NULL,
  password VARCHAR(255) NOT NULL,
  identity INT NOT NULL DEFAULT 0,
  display_name VARCHAR(191) NULL,
  is_delete INT NOT NULL DEFAULT 0,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_user_login (user_name, is_delete)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `tb_daily_routine_inspection` (
  id INT NOT NULL AUTO_INCREMENT,
  step INT NULL,
  step_name VARCHAR(255) NULL,
  content TEXT NULL,
  ar_guidance TEXT NULL,
  judgement TEXT NULL,
  evidence TEXT NULL,
  photo_url TEXT NULL,
  PRIMARY KEY (id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `tb_cabinet` (
  cabinet_id INT NOT NULL AUTO_INCREMENT,
  fan_cabinet INT NULL,
  nameplate INT NULL,
  device_connection INT NULL,
  cabinet_door_panel INT NULL,
  cable_fastening INT NULL,
  grounding_unit INT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  previous_task_id INT NULL,
  previous_task_type INT NULL,
  task_type INT NULL,
  user_id INT NULL,
  remark TEXT NULL,
  photo_url TEXT NULL,
  is_delete INT NOT NULL DEFAULT 0,
  PRIMARY KEY (cabinet_id),
  KEY idx_user_status (user_id, is_delete),
  KEY idx_previous_task (previous_task_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `tb_electric` (
  electric_id INT NOT NULL AUTO_INCREMENT,
  electric_plug INT NULL,
  voltage_value INT NULL,
  overheating_phenomenon INT NULL,
  electric_fan INT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  previous_task_id INT NULL,
  previous_task_type INT NULL,
  task_type INT NULL,
  user_id INT NULL,
  remark TEXT NULL,
  photo_url TEXT NULL,
  is_delete INT NOT NULL DEFAULT 0,
  PRIMARY KEY (electric_id),
  KEY idx_user_status (user_id, is_delete),
  KEY idx_previous_task (previous_task_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `tb_host` (
  host_id INT NOT NULL AUTO_INCREMENT,
  host_light INT NULL,
  maintenance_software INT NULL,
  fiber_communication_status INT NULL,
  network_communication_status INT NULL,
  security_communication_status INT NULL,
  responder_communication_status INT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  previous_task_id INT NULL,
  previous_task_type INT NULL,
  task_type INT NULL,
  user_id INT NULL,
  remark TEXT NULL,
  photo_url TEXT NULL,
  is_delete INT NOT NULL DEFAULT 0,
  PRIMARY KEY (host_id),
  KEY idx_user_status (user_id, is_delete),
  KEY idx_previous_task (previous_task_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `tb_network` (
  network_id INT NOT NULL AUTO_INCREMENT,
  switch_light INT NULL,
  indicator_light INT NULL,
  optical_port INT NULL,
  electrical_light INT NULL,
  wiring INT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  previous_task_id INT NULL,
  previous_task_type INT NULL,
  task_type INT NULL,
  user_id INT NULL,
  remark TEXT NULL,
  photo_url TEXT NULL,
  is_delete INT NOT NULL DEFAULT 0,
  PRIMARY KEY (network_id),
  KEY idx_user_status (user_id, is_delete),
  KEY idx_previous_task (previous_task_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `tb_experiment` (
  experiment_id INT NOT NULL AUTO_INCREMENT,
  preparation_status INT NULL,
  counter_label INT NULL,
  automatic_switching INT NULL,
  equipment_diagram INT NULL,
  device_connection INT NULL,
  alarm_window INT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  previous_task_id INT NULL,
  previous_task_type INT NULL,
  task_type INT NULL,
  user_id INT NULL,
  remark TEXT NULL,
  photo_url TEXT NULL,
  is_delete INT NOT NULL DEFAULT 0,
  PRIMARY KEY (experiment_id),
  KEY idx_user_status (user_id, is_delete),
  KEY idx_previous_task (previous_task_id)
) ENGINE=InnoDB;
